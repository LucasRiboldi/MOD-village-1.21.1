"""Pontos quentes: o que muda muito no git e é complexo (fase 5 da auditoria Road to 1.0).

Só lê. Junta `git log --numstat` de `src/main/java` com `machine-readable/classes.csv` (inventory.py) e grava
`machine-readable/hotspots.csv`, com, por arquivo de produção:
- commits que o tocaram (todos e os de correção), linhas somadas e removidas, primeiro e último commit;
- complexidade da classe (soma e maior método), linhas de código, fan-in;
- testes que citam o nome;
- `score` = commits × soma da complexidade, a mesma ideia do Code Maat (frequência de mudança × complexidade).

Commit de correção = mensagem que começa por `fix`, `P0.` ou `P0-` ou cita "corrige", "bug" ou "regressão".
Renomeações são seguidas pelo `--follow` implícito do `--numstat` com `-M` (só o caminho final conta).

Uso: python -I scripts/audit/hotspots.py [--since AAAA-MM-DD]
"""
from __future__ import annotations

import csv
import re
import subprocess
import sys
from collections import defaultdict
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / 'docs' / 'audit' / 'road-to-1.0' / 'machine-readable'
FIX = re.compile(r'^(fix|P0[.\-])|corrig|\bbug\b|regress', re.I)
RENAME = re.compile(r'^(.*)\{(.*) => (.*)\}(.*)$')


def final_path(path: str) -> str:
    m = RENAME.match(path)
    if m:
        return (m.group(1) + m.group(3) + m.group(4)).replace('//', '/')
    if ' => ' in path:
        return path.split(' => ')[1]
    return path


def main(argv: list[str]) -> int:
    since = argv[argv.index('--since') + 1] if '--since' in argv else None
    cmd = ['git', 'log', '-M', '--numstat', '--format=@@%h|%ad|%s', '--date=short']
    if since:
        cmd.append(f'--since={since}')
    cmd += ['--', 'src/main/java']
    log = subprocess.run(cmd, cwd=ROOT, capture_output=True, text=True, encoding='utf-8', check=True).stdout

    stats: dict[str, dict] = defaultdict(lambda: {'commits': 0, 'fixes': 0, 'added': 0, 'removed': 0,
                                                  'first': '', 'last': ''})
    current = None
    for line in log.splitlines():
        if line.startswith('@@'):
            sha, date, subject = line[2:].split('|', 2)
            current = (date, bool(FIX.search(subject)))
            continue
        parts = line.split('\t')
        if len(parts) != 3 or current is None:
            continue
        added, removed, path = parts
        path = final_path(path)
        if not path.endswith('.java'):
            continue
        s = stats[path]
        s['commits'] += 1
        s['fixes'] += current[1]
        s['added'] += int(added) if added.isdigit() else 0
        s['removed'] += int(removed) if removed.isdigit() else 0
        s['last'] = s['last'] or current[0]  # o log vem do mais novo para o mais velho
        s['first'] = current[0]

    with (OUT / 'classes.csv').open(encoding='utf-8') as fh:
        classes = {r['path']: r for r in csv.DictReader(fh)}

    rows = []
    for path, c in classes.items():
        if c['kind'] == 'package-info':
            continue
        s = stats.get(path, {'commits': 0, 'fixes': 0, 'added': 0, 'removed': 0, 'first': '', 'last': ''})
        complexity = int(c['sum_complexity'] or 0)
        rows.append({'path': path.replace('src/main/java/com/villagecolony/', ''), **s,
                     'sum_complexity': complexity, 'max_complexity': int(c['max_complexity'] or 0),
                     'code_lines': int(c['code_lines'] or 0), 'fan_in': int(c['fan_in'] or 0),
                     'tests': int(c['unit_tests'] or 0) + int(c['gametests'] or 0),
                     'score': s['commits'] * complexity})
    rows.sort(key=lambda r: -r['score'])

    fields = ['path', 'score', 'commits', 'fixes', 'added', 'removed', 'first', 'last', 'sum_complexity',
              'max_complexity', 'code_lines', 'fan_in', 'tests']
    with (OUT / 'hotspots.csv').open('w', newline='', encoding='utf-8') as fh:
        w = csv.DictWriter(fh, fieldnames=fields)
        w.writeheader()
        w.writerows(rows)

    for r in rows[:25]:
        print(f"{r['score']:6} c={r['commits']:3} fix={r['fixes']:3} cx={r['sum_complexity']:4}/{r['max_complexity']:3} "
              f"t={r['tests']:3} {r['path']}")
    return 0


if __name__ == '__main__':
    sys.exit(main(sys.argv[1:]))
