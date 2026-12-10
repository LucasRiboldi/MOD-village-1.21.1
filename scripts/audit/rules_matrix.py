"""Junta a classificação das regras (fase 4 da auditoria Road to 1.0) com o catálogo automático.

Lê `docs/audit/road-to-1.0/rules/rules-*.md` (uma tabela por faixa de IDs, escrita por leitura) e
`machine-readable/rules.csv` (o catálogo de `rules_catalog.py`), e grava `machine-readable/rules-matrix.csv`:
regra → classe → código → teste → seção do RULES.md → citações. Também confere a forma: ID repetido, ID faltando,
classe fora da lista, `validada` sem código ou sem teste com arquivo:linha.

Uso: python -I scripts/audit/rules_matrix.py
Sai 1 se a forma estiver errada.
"""
from __future__ import annotations

import csv
import json
import re
import sys
from collections import Counter
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
BASE = ROOT / 'docs' / 'audit' / 'road-to-1.0'
CLASSES = ('validada', 'sem-validacao', 'parcial', 'nao-implementada', 'contraditoria', 'obsoleta',
           'substituida', 'duplicada', 'ambigua', 'sem-evidencia')
ROW = re.compile(r'^\|\s*(\d{1,3})\s*\|(.*)\|\s*$')
# Observação que admite parte sem teste: a regra conta como "validada com ressalva".
RESERVATION = re.compile(r'sem asser|n[ãa]o conferid|n[ãa]o cobre|s[óo] cobre|n[ãa]o testad|n[ãa]o lid|sem teste', re.I)
# Arquivo com linha; a estrutura .nbt é binária e vale sem linha.
FILE_LINE = re.compile(r'[\w/.\-]+\.(?:java|py|json|md)\s*:\s*~?\d+|[\w/.\-]+\.nbt\b')


def main() -> int:
    classified: dict[int, dict] = {}
    problems: list[str] = []
    for path in sorted((BASE / 'rules').glob('rules-*.md')):
        for line in path.read_text(encoding='utf-8').splitlines():
            m = ROW.match(line)
            if not m:
                continue
            n = int(m.group(1))
            cells = [c.strip() for c in m.group(2).split('|')]
            if len(cells) < 4:
                problems.append(f'{path.name}: regra {n} com {len(cells)} colunas')
                continue
            klass = cells[0].strip('` *').lower()
            if n in classified:
                problems.append(f'{path.name}: regra {n} repetida')
            if klass not in CLASSES:
                problems.append(f'{path.name}: regra {n} com classe "{klass}"')
            if klass == 'validada' and not (FILE_LINE.search(cells[1]) and FILE_LINE.search(cells[2])):
                problems.append(f'{path.name}: regra {n} validada sem arquivo:linha de código e de teste')
            classified[n] = {'class': klass, 'code': cells[1], 'test': cells[2], 'note': cells[3] if len(cells) > 3 else '',
                             'file': path.name}

    with (BASE / 'machine-readable' / 'rules.csv').open(encoding='utf-8') as fh:
        catalog = {int(r['id']): r for r in csv.DictReader(fh)}

    for n in range(1, max(catalog) + 1):
        if n not in classified:
            problems.append(f'regra {n} sem classificação')

    out = BASE / 'machine-readable' / 'rules-matrix.csv'
    fields = ['id', 'class', 'reservation', 'title', 'sections', 'state', 'adrs', 'code', 'test', 'note', 'prod_classes', 'tests']
    with out.open('w', newline='', encoding='utf-8') as fh:
        w = csv.DictWriter(fh, fieldnames=fields)
        w.writeheader()
        for n in sorted(classified):
            c, k = classified[n], catalog.get(n, {})
            w.writerow({'id': n, 'class': c['class'],
                        'reservation': 'sim' if c['class'] == 'validada' and RESERVATION.search(c['note']) else '',
                        'title': k.get('title', ''), 'sections': k.get('sections', ''),
                        'state': k.get('state', ''), 'adrs': k.get('adrs', ''), 'code': c['code'], 'test': c['test'],
                        'note': c['note'], 'prod_classes': k.get('prod_classes', ''), 'tests': k.get('tests', '')})

    counts = Counter(c['class'] for c in classified.values())
    reserved = sum(1 for c in classified.values() if c['class'] == 'validada' and RESERVATION.search(c['note']))
    summary = {'classified': len(classified), 'by_class': dict(counts.most_common()),
               'validated_with_reservation': reserved, 'problems': problems}
    (BASE / 'machine-readable' / 'rules-matrix-summary.json').write_text(
        json.dumps(summary, indent=1, ensure_ascii=False), encoding='utf-8')
    print(json.dumps({k: v for k, v in summary.items() if k != 'problems'}, ensure_ascii=False))
    for p in problems:
        print('PROBLEMA:', p)
    return 1 if problems else 0


if __name__ == '__main__':
    sys.exit(main())
