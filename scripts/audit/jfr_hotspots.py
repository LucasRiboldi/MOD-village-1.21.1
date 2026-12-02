"""Onde o servidor gasta tempo, a partir de uma gravação JFR (fase 10 da auditoria Road to 1.0).

Só lê. Roda `jfr print --events jdk.ExecutionSample` sobre o arquivo e conta, só na thread do servidor
(`Server thread`):

- a parte das amostras que tem algum quadro do mod (`com.villagecolony`) na pilha;
- o quadro do mod mais próximo do topo (custo "próprio" do mod, sem contar o Minecraft que ele chama);
- o quadro do mod mais próximo da raiz (o ponto de entrada: qual handler de tick ou qual mixin começou o trabalho).

A amostragem do perfil `profile` do JFR é a cada 10 a 20 ms por thread em execução: é uma fração do tempo, não uma
medida exata. Compare frações, não milissegundos.

Uso: python -I scripts/audit/jfr_hotspots.py <arquivo.jfr> [<arquivo.jfr> ...]
"""
from __future__ import annotations

import re
import subprocess
import sys
from collections import Counter

MOD = 'com.villagecolony.'
FRAME = re.compile(r'^\s+([\w$.<>]+)\(')


def samples(path: str):
    out = subprocess.run(['jfr', 'print', '--stack-depth', '96', '--events', 'jdk.ExecutionSample', path],
                         capture_output=True, text=True, encoding='utf-8', errors='replace', check=True).stdout
    for block in out.split('jdk.ExecutionSample')[1:]:
        thread = re.search(r'sampledThread = "([^"]*)"', block)
        frames = [m.group(1) for line in block.splitlines() if (m := FRAME.match(line))]
        yield (thread.group(1) if thread else ''), frames


def short(frame: str) -> str:
    return frame.replace(MOD, '')


def main(paths: list[str]) -> int:
    for path in paths:
        total = server = with_mod = 0
        top_own, entry, mc_top = Counter(), Counter(), Counter()
        for thread, frames in samples(path):
            total += 1
            if thread != 'Server thread':
                continue
            server += 1
            mod = [f for f in frames if f.startswith(MOD)]
            if not mod:
                mc_top[frames[0] if frames else '?'] += 1
                continue
            with_mod += 1
            top_own[short(mod[0])] += 1
            entry[short(mod[-1])] += 1
        print(f'== {path}')
        print(f'amostras: {total}; thread do servidor: {server}; com o mod na pilha: {with_mod} '
              f'({100 * with_mod / max(1, server):.1f}% do servidor)')
        print('-- ponto de entrada do mod (quadro mais perto da raiz), % das amostras do servidor')
        for f, n in entry.most_common(15):
            print(f'  {100 * n / server:5.1f}%  {f}')
        print('-- quadro do mod mais perto do topo (custo próprio), % das amostras do servidor')
        for f, n in top_own.most_common(20):
            print(f'  {100 * n / server:5.1f}%  {f}')
        print('-- sem o mod: topo da pilha, % das amostras do servidor')
        for f, n in mc_top.most_common(8):
            print(f'  {100 * n / server:5.1f}%  {f}')
    return 0


if __name__ == '__main__':
    if len(sys.argv) < 2:
        print(__doc__)
        sys.exit(2)
    sys.exit(main(sys.argv[1:]))
