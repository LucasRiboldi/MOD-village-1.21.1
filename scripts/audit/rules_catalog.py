"""Catálogo das regras do autor para a auditoria Road to 1.0 (fase 4).

Só lê. Cruza cada linha de `docs/RULES.md` com o código de produção e com os testes:

- a seção do RULES.md em que a regra aparece (ativas, provisórias, emendadas, revogadas…), todas as vezes;
- data, estado e a coluna "Implementação" da primeira linha da regra;
- as ADRs citadas no texto da regra;
- as classes de produção que citam "Regra N" (campo `rules` de `machine-readable/classes.json`);
- os testes que citam a regra, pela mesma conta do `scripts/rule_coverage.py`.

Citar não prova implementação: o catálogo diz **onde olhar**. A classificação (implementada, parcial…) é feita por
leitura, em `rules/`.

Uso: python -I scripts/audit/rules_catalog.py <pasta machine-readable>
Exige `classes.json` gerado antes por `scripts/audit/inventory.py`.
"""
from __future__ import annotations

import csv
import json
import re
import sys
from collections import defaultdict
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / 'scripts'))
import rule_coverage as rc  # noqa: E402

RULES = ROOT / 'docs' / 'RULES.md'
ROW = re.compile(r'^\|\s*(\d{1,3})\s*\|(.*)\|\s*$')
ADR = re.compile(r'ADR-(\d{3})')
DATE = re.compile(r'\b(\d{2}-\d{2})\b')


def short(text: str, size: int = 110) -> str:
    text = re.sub(r'\*\*|`', '', text).replace('|', '/').strip()
    return text if len(text) <= size else text[:size - 1].rstrip() + '…'


def title_of(cell: str) -> str:
    bold = re.match(r'\s*(?:~~)?\*\*(.+?)\*\*', cell)
    return short(bold.group(1) if bold else cell, 90)


def main(out: Path) -> int:
    section = ''
    rows: dict[int, dict] = {}
    for line in RULES.read_text(encoding='utf-8').splitlines():
        if line.startswith('## '):
            section = line[3:].strip()
            continue
        m = ROW.match(line)
        if not m:
            continue
        n = int(m.group(1))
        cells = [c.strip() for c in m.group(2).split('|')]
        entry = rows.setdefault(n, {'id': n, 'sections': [], 'text': '', 'date': '', 'state': '', 'impl': '',
                                    'adrs': set()})
        entry['sections'].append(section)
        entry['adrs'].update(int(a) for a in ADR.findall(m.group(2)))
        if not entry['text']:
            entry['text'] = cells[0]
            entry['date'] = next((c for c in cells[1:] if DATE.fullmatch(c.strip())), '')
            entry['state'] = cells[-2] if len(cells) >= 4 else ''
            entry['impl'] = cells[-1] if len(cells) >= 3 else ''

    classes = json.loads((out / 'classes.json').read_text(encoding='utf-8'))
    prod = defaultdict(list)
    for c in classes:
        for n in c['rules']:
            prod[n].append(c['fqn'].replace('com.villagecolony.', ''))

    tests = rc.read_tests(ROOT)
    cited = rc.citations(tests)

    catalog = []
    for n, e in sorted(rows.items()):
        catalog.append({
            'id': n,
            'title': title_of(e['text']),
            'sections': ' / '.join(dict.fromkeys(e['sections'])),
            'date': e['date'],
            'state': short(e['state'], 60),
            'implementation': short(e['impl'], 140),
            'adrs': ' '.join(f'ADR-{a:03d}' for a in sorted(e['adrs'])),
            'prod_classes': len(prod[n]),
            'prod_examples': ' '.join(sorted(prod[n])[:4]),
            'tests': len(cited.get(n, ())),
            'test_examples': ' '.join(sorted(cited.get(n, ()))[:4]),
        })

    fields = list(catalog[0].keys())
    with (out / 'rules.csv').open('w', newline='', encoding='utf-8') as fh:
        w = csv.DictWriter(fh, fieldnames=fields)
        w.writeheader()
        w.writerows(catalog)

    ids = {r['id'] for r in catalog}
    summary = {
        'rules': len(catalog),
        'max_id': max(ids),
        'missing_ids': [n for n in range(1, max(ids) + 1) if n not in ids],
        'by_first_section': {},
        'no_prod_citation': sum(1 for r in catalog if r['prod_classes'] == 0),
        'no_test_citation': sum(1 for r in catalog if r['tests'] == 0),
        'neither': sum(1 for r in catalog if r['prod_classes'] == 0 and r['tests'] == 0),
        'in_more_than_one_section': sum(1 for r in catalog if ' / ' in r['sections']),
    }
    for r in catalog:
        first = r['sections'].split(' / ')[0]
        summary['by_first_section'][first] = summary['by_first_section'].get(first, 0) + 1
    (out / 'rules-summary.json').write_text(json.dumps(summary, indent=1, ensure_ascii=False), encoding='utf-8')
    print(json.dumps(summary, ensure_ascii=False))
    return 0


if __name__ == '__main__':
    if len(sys.argv) != 2:
        print(__doc__)
        sys.exit(2)
    sys.exit(main(Path(sys.argv[1]).resolve()))
