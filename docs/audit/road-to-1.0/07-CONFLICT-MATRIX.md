# 07 — Matriz de conflitos

**Fase 6 da Operação Road to 1.0.** Data: 2026-12-01 e 2026-12-02. Commit analisado: `5c807933` (o `src/` não mudou até
`75fcf13a`). Escolha do autor: 🅲 — cenários, dono de cada estado e ordem dos eventos no tick.

## Como foi feito

Cinco subagentes de leitura, cada um com um grupo e um arquivo próprio, todos no [formato comum](conflicts/_FORMATO.md):

| Grupo | Arquivo | Blocos |
|---|---|---:|
| Espaço (obra, ruas, terreno, mina, lenhador, fusão) | [conflicts/espaco.md](conflicts/espaco.md) | 15 |
| Economia e jogador (estoque, baús, prioridades, cadeias) | [conflicts/economia-jogador.md](conflicts/economia-jogador.md) | 22 |
| IA e navegação (Vanilla, resgate, pastor, chunks) | [conflicts/ia-navegacao.md](conflicts/ia-navegacao.md) | 23 |
| Persistência e dono de cada estado | [conflicts/persistencia-dono.md](conflicts/persistencia-dono.md) | 13 |
| Ordem dos eventos no tick | [conflicts/ordem-do-tick.md](conflicts/ordem-do-tick.md) | 6 |

São **79 blocos**. O orquestrador conferiu no fonte 12 afirmações, entre elas:

- `ColonyMerge.java:103-104` passa as obras sem consultar `openOf`;
- `ConstructionService.java:95` guarda uma pendente por colônia;
- `SaveMigration.stamp` roda em todo `writeNbt`;
- `ClayOnRequest:66` aplica o teto só à argila;
- `ChestScanner.findFreeChest` não lê o nome do baú;
- `TaskPriority.SURVIVAL` não é usado;
- `PenEscape.java:185` sai cedo para o pastor que conduz animais;
- `RoadIndex.isReservedAgainstLots` só protege calçamento já posto;
- `MineMouths.KNOWN` fica só em memória;
- o contador do ciclo e o `forget` do `ClimbOut` a cada tick.

**Escala de severidade.** O subagente de economia usou S0 e S1 para "falso positivo" e "resíduo". Isso inverte a escala
do [08](08-FINDINGS.md). Aqui ela foi normalizada: o falso positivo fica sem severidade e o resíduo vira S4.
A ordem do tick do Vanilla ficou [INFERÊNCIA], porque a ferramenta MCP de código-fonte falhou três vezes.

## Os 15 cenários obrigatórios

| Cenário | Veredito | Onde | Registro |
|---|---|---|---|
| Construtor × Zelador | Obra aberta e plano de alturas são **falso positivo**. Três niveladores no anel da obra é [HIPÓTESE] | CF-ESP-01, 02 | — |
| Ruas × Construções | Lote sobre linha planejada e ainda não calçada: **confirmado**. Obra pendente sem proteção depois de carregar: [HIPÓTESE] | CF-ESP-04, 06 | VC-CONFLICT-0014, 0016 |
| Mineiro × Terreno | Não há colisão com o Zelador. A Regra 364 não cobre a mina. Lote e alisamento não respeitam a boca da mina | CF-ESP-07, 08 | VC-CONFLICT-0003, 0015 |
| Estoque × Profissões | O estoque de ofício come o cru da obra em BUILDING: **confirmado** | CF-ECO-01, 02 | VC-CONFLICT-0004, 0017 |
| Profissões × Vanilla | Guarda de ofício apaga `JOB_SITE`; procriação e pânico disputam com o trabalho | CF-IA-01..05 | VC-CONFLICT-0021, 0022 |
| Navegação × Resgate | Quatro relógios de guarda; resgate sem prazo do pastor; laço de teletransporte | CF-IA-06..13 | VC-CONFLICT-0019, VC-BUG-0017 |
| Save × Construções | Fusão deixa duas obras abertas e o save perde uma; descarte sem remover o prédio inacabado | CF-SAVE-01, 02 | VC-CONFLICT-0012, VC-SAVE-0005 |
| Save × Estoque | **Falso positivo**: não há item em trânsito, e a criação depende do conteúdo do baú | CF-SAVE-05..07 | — |
| Pastor × Navegação | `JUMP_OUT` sem prazo **e sem socorro**; portão global | CF-IA-14..18 | VC-BUG-0009 (agora S2), VC-TEST-0001 |
| Jogador × Colônia | Baú nomeado é adotado; o alívio esvazia baú do jogador; teletransporte do jogador; tronco de até 8 | CF-ECO-08, 09, 16..21 | VC-CONFLICT-0018, VC-FEATURE-0001, 0004, 0005, VC-BUG-0007 |
| Fusão × Ruas | Grafo salvo, rotas, propostas e guarda da boca da mina não migram | CF-ESP-09, 11, 12; CF-SAVE-10 | VC-CONFLICT-0012, 0013 |
| Prioridades × Produção | `SURVIVAL` nunca é usado; a promoção da rota é desfeita antes de atribuir. **Não há laço de dependência entre ofícios** | CF-ECO-11, 12, 14 | VC-DEBT-0010 |
| Lenhador × Construções | **Falso positivo**: `isOpenSite` protege a obra aberta | CF-ESP-10 | — |
| Trabalhadores × Baús | Dois trabalhadores no mesmo baú é **falso positivo**; baú cheio perde item | CF-ECO-05..07 | VC-BUG-0005 |
| Chunks × IA | Tarefa presa em chunk descarregado; falso abandono; obra em chunk descarregado é **falso positivo** | CF-IA-19..22 | VC-BUG-0002, 0010 |

## Matriz subsistema × subsistema

Conta só os conflitos confirmados ou em hipótese. Falsos positivos ficam de fora.

| | Obra | Ruas | Terreno/Zelador | Mina | Estoque | Brain/IA | Resgate | Pastor | Save | Fusão | Jogador |
|---|---|---|---|---|---|---|---|---|---|---|---|
| **Obra** | — | 2 | 2 | 1 | 2 | | | | 2 | 1 | 1 |
| **Ruas** | | — | | | | | | | 1 | 1 | |
| **Terreno/Zelador** | | | — | 1 | | | | | | | 1 |
| **Mina** | | | | — | | | | | 1 | 2 | |
| **Estoque** | | | | | — | | | | | | 3 |
| **Brain/IA** | | | | | | — | 6 | 1 | | | |
| **Resgate** | | | | | | | — | 2 | | | 1 |
| **Pastor** | | | | | | | | — | | | |
| **Save** | | | | | | | | | — | 2 | |
| **Fusão** | | | | | | | | | | — | |

[INFERÊNCIA] Os conflitos se concentram em três pontos:

1. **Brain × resgate.** Vários sistemas escrevem `WALK_TARGET` e soltam tarefa por relógios diferentes.
2. **A fusão de colônias.** Ela move parte do estado e esquece o resto.
3. **O jogador.** Baús e blocos dele entram na economia da colônia.

## Dono de cada estado compartilhado

A tabela completa, com 22 estados, está em [conflicts/persistencia-dono.md](conflicts/persistencia-dono.md).

**Estados com duas fontes de verdade** [FATO]:

| Estado | As duas verdades |
|---|---|
| `WORKERS` | o registro e a entidade no mundo (o trabalhador fantasma não é podado, de propósito) |
| `STORAGES` | a posição salva e o baú no mundo; só o varredor confere |
| `CONSTRUCTIONS` | `pending` e `projects`; a fusão escreve sem `register` |
| `BUILDINGS` | a caixa registrada e os blocos (8 caminhos removem) |
| `MINES` | o registro e os túneis; `MineRestart` apaga e reabre |
| destino do aldeão | `WorkTargets` e `WALK_TARGET` (5 ou mais escritores) |
| casa do aldeão | `HOME`, o ticket do POI e o baú |
| ruas | `RoadIndex` e o grafo salvo |

## Ordem dos eventos no tick (resumo)

Detalhe em [conflicts/ordem-do-tick.md](conflicts/ordem-do-tick.md).

- O mod registra 39 handlers de tick: 26 em `END_SERVER_TICK` e 13 em `END_WORLD_TICK`. Nenhum usa `START`.
- [INFERÊNCIA] O Brain do aldeão roda **antes** de qualquer handler do mod no mesmo tick. O que o mod escreve só é lido
  no tick seguinte.
- Quem tem `WorkTargets` ganha a disputa pelo destino, porque `GoToWorkTargetTask.aim` repõe o alvo no tick seguinte.
  Quem não tem fica com o último handler que escreveu.
- O ciclo longo conta 600 **chamadas** (`tickCounter`). Já `BoxBeds`, `ProfessionWatch` e `BuilderHome` usam
  `world.getTime() % 600`. A fase de um em relação ao outro não é estável (CF-TICK-06).

## Falsos positivos desta fase

Obra aberta × plano de alturas; obra sobre rua calçada; calçada × obra aberta; mineiro × Zelador na colisão; lenhador ×
obra aberta; curral × caminho; nivelamento sob construção (Regra 356); fundidor × britador; dois trabalhadores no mesmo
baú; `HomeChestMoves` perde item; laço entre ofícios; pedidos que nunca são atendidos; POIs do mod × job site;
`WorkStall` × cortar árvore; obra em chunk descarregado; pendente × obra aberta (crash); tarefas não salvas; item na mão
no save; contadores de suprimento duplicando.

**Correção de método.** A ficha [modules/ia-brain.md](modules/ia-brain.md) cita linhas e uma regra desatualizadas
(expediente "o dia inteiro", `WorkHours.java:235`). O código tem `WORK_END = 10000` (Regra 195). Isso vai para o
VC-DOC-0006.
