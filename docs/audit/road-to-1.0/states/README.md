# Estados e simulação (fase 7)

Commit analisado: `5c807933` (o `src/` não mudou depois disso). Escolha do autor: 🅲, máquinas de estado, cadeias
produtivas e simulação estática.

| Componente | Arquivo |
|---|---|
| Colônia | [colonia.md](colonia.md) |
| Trabalhador, com os resgates | [trabalhador.md](trabalhador.md) |
| Tarefa e guardas de tempo | [tarefa.md](tarefa.md) |
| Obra e peça | [obra.md](obra.md) |
| Mina | [mina.md](mina.md) |
| Curral e pastor | [curral-pastor.md](curral-pastor.md) |
| Pedido e reserva de recurso | [pedido-recurso.md](pedido-recurso.md) |
| Lote | [lote.md](lote.md) |
| Caminho | [caminho.md](caminho.md) |
| De onde vem cada item | [cadeias-fontes.md](cadeias-fontes.md) e `../machine-readable/chain-sources.json` |
| **A vila progride sozinha?** | [cadeias-simulacao.md](cadeias-simulacao.md) |

Cada arquivo de componente tem o diagrama, as transições (com arquivo e linha, e se a transição vai para o save) e os
riscos de progresso: impasse, laço, fome, oscilação, estado sem saída e espera sem prazo. Os riscos novos foram
consolidados no [08](../08-FINDINGS.md).

## Resposta curta

[INFERÊNCIA a partir da leitura e da simulação]

1. **Materiais: em parte.** 23 das 34 construções saem só do trabalho dos ofícios. As outras dependem da rede que faz
   qualquer item aparecer, e no deserto isso inclui a casa central (VC-FEATURE-0006).
2. **Progresso da obra: frágil.** Uma obra em WAITING_RESOURCES nunca é abandonada, e só cabe uma por colônia. Se o
   "aparecer" falhar, a vila para de construir (VC-BUG-0018). Um lote recusado pode ser escolhido de novo a cada
   ciclo (VC-BUG-0019).
3. **Trabalhadores: há estados sem saída.** Pastor em `JUMP_OUT`, mineiro no fundo da mina sem boca nova, e resgates
   na água e na escalada sem prazo (VC-BUG-0009, 0020, 0022).
4. **Não há laço de dependência entre ofícios.** A rota corta o ciclo e limita a profundidade.

Nada disso foi reproduzido em jogo. Os GameTests que provariam cada ponto estão listados no 08 (fase 8).
