"""Inventário do repositório para a auditoria Road to 1.0 (docs/audit/road-to-1.0).

Só lê; não altera nada fora da pasta de saída. Produz:

- files.csv     todo arquivo versionado (git ls-files), com categoria e linhas;
- classes.json  cada tipo Java de produção: pacote, camada, tipo, herança,
                métodos, complexidade, estático mutável, dependências internas
                (para e de), acesso a Minecraft/Fabric, testes que citam o nome
                e Regras citadas no fonte;
- classes.csv   o mesmo, achatado, para planilha;
- summary.json  totais por categoria, camada e pacote.

Método e limites (registrados em 02-PROJECT-INVENTORY.md):
- sem AST: tipos e métodos vêm do `scripts/assess/java_metrics.py` (mesma régua
  das avaliações anteriores) e de expressões regulares;
- dependência interna = import de classe do mod + nome simples de classe do
  mesmo pacote citado no código sem comentário. O grafo por bytecode (jdeps)
  confere isso em 04-DEPENDENCY-MAP.md;
- "teste associado" = arquivo de teste que cita o nome simples como palavra.
  É indício, não prova de cobertura (cobertura real: JaCoCo).

Uso: python -I scripts/audit/inventory.py <pasta-de-saída>
"""
from __future__ import annotations

import csv
import json
import re
import subprocess
import sys
from collections import Counter, defaultdict
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / 'scripts' / 'assess'))
import java_metrics as jm  # noqa: E402

PROD = 'src/main/java/'
TEST_DIRS = ('src/test/java/', 'src/gametest/java/', 'src/propertyTest/java/')
TYPE_DECL = re.compile(
    r'^\s*(?:(?:public|protected|private|static|final|abstract|sealed|non-sealed|strictfp)\s+)*'
    r'(class|interface|enum|record|@interface)\s+(\w+)'
    r'(?:<[^{]*?>)?(?:\s*\([^)]*\))?'
    r'(?:\s+extends\s+([\w.<>, ?]+?))?(?:\s+implements\s+([\w.<>, ?]+?))?'
    r'(?:\s+permits\s+[\w., ]+)?\s*\{', re.M)
# (?!\d) impede que "Regra 2026-11-02" (data) vire as Regras 202, 6, 11 e 2.
RULE_REF = re.compile(r'Regras?\s+((?:\d{1,3}(?!\d)(?:\s*(?:,|e|–|-|a)\s*)?)+)')
ADR_REF = re.compile(r'ADR-(\d{3})')
WORD = re.compile(r'\b[A-Z]\w+\b')


def categorize(path: str) -> str:
    p = path.lower()
    if p.startswith(PROD):
        return 'java-producao'
    if p.startswith('src/gametest/'):
        return 'gametest'
    if p.startswith('src/test/') or p.startswith('src/propertytest/') or p.startswith('tests/'):
        return 'teste'
    if p.endswith('.nbt'):
        return 'estrutura-nbt'
    if p.endswith(('.png', '.jpg', '.gif')):
        return 'imagem'
    if '/lang/' in p:
        return 'traducao'
    if p.startswith('src/') and p.endswith('.json'):
        return 'recurso-json'
    if p.startswith('docs/archive/'):
        return 'documentacao-historica'
    if p.endswith(('.md', '.txt', '.html')) and not p.startswith(('.claude/', '.codex/', '.agents/')):
        return 'documentacao'
    if p.startswith(('.claude/', '.codex/', '.agents/')) or p == 'skills-lock.json':
        return 'agentes-e-skills'
    if p.startswith(('.github/', '.githooks/')):
        return 'ci-e-hooks'
    if p.startswith(('scripts/', 'sentinela/')) or p.endswith(('.py', '.sh', '.cmd', '.ps1')):
        return 'script'
    if p.endswith(('.gradle', '.properties', '.toml', '.xml', '.yml', '.yaml', '.json', '.cfg')) \
            or 'gradle' in p:
        return 'configuracao'
    return 'outro'


def line_count(path: Path) -> int:
    try:
        return len(path.read_bytes().splitlines())
    except OSError:
        return 0


def rules_in(text: str) -> list[int]:
    found: set[int] = set()
    for m in RULE_REF.finditer(text):
        nums = [int(n) for n in re.findall(r'\d{1,3}', m.group(1))]
        found.update(nums)
        # "Regras 377–380" ou "Regras 377 a 380": intervalo explícito.
        if len(nums) == 2 and re.search(r'\d\s*(?:–|-|a)\s*\d', m.group(1)) and nums[1] - nums[0] < 30:
            found.update(range(nums[0], nums[1] + 1))
    return sorted(n for n in found if 1 <= n <= 999)


def main(out: Path) -> int:
    out.mkdir(parents=True, exist_ok=True)
    tracked = subprocess.run(['git', 'ls-files'], cwd=ROOT, capture_output=True, text=True,
                             check=True).stdout.splitlines()

    # 1. Arquivos
    rows = []
    for rel in tracked:
        rows.append({'path': rel, 'category': categorize(rel), 'lines': line_count(ROOT / rel)})
    with (out / 'files.csv').open('w', newline='', encoding='utf-8') as fh:
        w = csv.DictWriter(fh, fieldnames=['path', 'category', 'lines'])
        w.writeheader()
        w.writerows(rows)

    # 2. Tipos Java de produção
    prod_files = [r['path'] for r in rows if r['category'] == 'java-producao']
    classes: dict[str, dict] = {}
    texts: dict[str, str] = {}
    for rel in prod_files:
        path = ROOT / rel
        text = path.read_text(encoding='utf-8', errors='replace')
        texts[rel] = text
        code = jm.strip_code(text)
        fm = jm.analyze_file(path, ROOT)
        pkg_m = re.search(r'^package\s+([\w.]+);', text, re.M)
        pkg = pkg_m.group(1) if pkg_m else ''
        decl = TYPE_DECL.search(code)
        kind, extends, implements = ('desconhecido', '', '')
        if decl:
            kind = decl.group(1)
            extends = (decl.group(3) or '').strip()
            implements = (decl.group(4) or '').strip()
        name = path.stem
        if name == 'package-info':
            kind = 'package-info'
        fqn = f'{pkg}.{name}' if pkg else name
        imports = fm.imports
        classes[fqn] = {
            'fqn': fqn, 'path': rel, 'package': pkg, 'name': name, 'layer': fm.layer,
            'kind': kind, 'extends': extends, 'implements': implements,
            'lines': fm.lines, 'code_lines': fm.code_lines, 'comment_lines': fm.comment_lines,
            'methods': len(fm.methods),
            'max_method_lines': max((m.lines for m in fm.methods), default=0),
            'max_complexity': max((m.complexity for m in fm.methods), default=0),
            'sum_complexity': sum(m.complexity for m in fm.methods),
            'mutable_statics': fm.mutable_statics,
            'minecraft_access': any(i.startswith(('net.minecraft', 'com.mojang')) for i in imports),
            'fabric_access': any(i.startswith('net.fabricmc') for i in imports),
            'is_mixin': '@Mixin' in text,
            'nested_types': max(0, len(TYPE_DECL.findall(code)) - 1),
            'rules': rules_in(text),
            'adrs': sorted({int(a) for a in ADR_REF.findall(text)}),
            '_imports': imports,
            '_words': set(WORD.findall(code)),
        }

    # 3. Dependências internas (import + mesmo pacote)
    by_pkg: dict[str, list[str]] = defaultdict(list)
    for fqn, c in classes.items():
        by_pkg[c['package']].append(fqn)
    for fqn, c in classes.items():
        deps = set()
        for imp in c['_imports']:
            if imp in classes:
                deps.add(imp)
            elif imp.rsplit('.', 1)[0] in classes:  # import de tipo aninhado
                deps.add(imp.rsplit('.', 1)[0])
        for other in by_pkg[c['package']]:
            if other != fqn and classes[other]['name'] in c['_words']:
                deps.add(other)
        c['depends_on'] = sorted(deps)
    used_by: dict[str, set[str]] = defaultdict(set)
    for fqn, c in classes.items():
        for d in c['depends_on']:
            used_by[d].add(fqn)

    # 4. Testes que citam o nome
    test_words: dict[str, set[str]] = {}
    for r in rows:
        if r['path'].startswith(TEST_DIRS) and r['path'].endswith('.java'):
            t = (ROOT / r['path']).read_text(encoding='utf-8', errors='replace')
            test_words[r['path']] = set(WORD.findall(t))
    for fqn, c in classes.items():
        c['used_by'] = sorted(used_by[fqn])
        c['fan_in'] = len(c['used_by'])
        c['fan_out'] = len(c['depends_on'])
        tests = [p for p, ws in test_words.items() if c['name'] in ws]
        c['unit_tests'] = sum(1 for p in tests if not p.startswith('src/gametest/'))
        c['gametests'] = sum(1 for p in tests if p.startswith('src/gametest/'))
        c['test_files'] = sorted(tests)
        del c['_imports'], c['_words']

    (out / 'classes.json').write_text(json.dumps(list(classes.values()), separators=(',', ':'), ensure_ascii=False),
                                      encoding='utf-8')
    flat_keys = ['fqn', 'path', 'layer', 'package', 'kind', 'lines', 'code_lines', 'methods',
                 'max_method_lines', 'max_complexity', 'sum_complexity', 'mutable_statics', 'fan_in',
                 'fan_out', 'minecraft_access', 'fabric_access', 'is_mixin', 'unit_tests', 'gametests']
    with (out / 'classes.csv').open('w', newline='', encoding='utf-8') as fh:
        w = csv.DictWriter(fh, fieldnames=flat_keys + ['rules'])
        w.writeheader()
        for c in classes.values():
            w.writerow({**{k: c[k] for k in flat_keys}, 'rules': ' '.join(map(str, c['rules']))})

    # 5. Resumo
    cat = Counter(r['category'] for r in rows)
    cat_lines = Counter()
    for r in rows:
        cat_lines[r['category']] += r['lines']
    pkg_counts = Counter(c['package'] for c in classes.values())
    summary = {
        'tracked_files': len(rows),
        'by_category': {k: {'files': v, 'lines': cat_lines[k]} for k, v in cat.most_common()},
        'production_types': len(classes),
        'production_lines': sum(c['lines'] for c in classes.values()),
        'production_code_lines': sum(c['code_lines'] for c in classes.values()),
        'by_layer': dict(Counter(c['layer'] for c in classes.values())),
        'by_kind': dict(Counter(c['kind'] for c in classes.values())),
        'packages': len(pkg_counts),
        'by_package': dict(pkg_counts.most_common()),
        'without_any_test_reference': sum(1 for c in classes.values()
                                          if c['unit_tests'] == 0 and c['gametests'] == 0),
        'over_500_lines': sorted(c['path'] for c in classes.values() if c['lines'] > 500),
        'mixins': sorted(c['fqn'] for c in classes.values() if c['is_mixin']),
        'rules_cited_in_production': len({n for c in classes.values() for n in c['rules']}),
    }
    (out / 'summary.json').write_text(json.dumps(summary, indent=1, ensure_ascii=False), encoding='utf-8')
    print(json.dumps({k: summary[k] for k in ('tracked_files', 'production_types', 'production_lines',
                                              'packages', 'without_any_test_reference',
                                              'rules_cited_in_production')}))
    return 0


if __name__ == '__main__':
    if len(sys.argv) != 2:
        print(__doc__)
        sys.exit(2)
    sys.exit(main(Path(sys.argv[1]).resolve()))
