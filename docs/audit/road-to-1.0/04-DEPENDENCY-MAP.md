# 04 — Mapa de dependências (bytecode)

**Fase 2.** Data: 2026-12-01. O bytecode veio de `build/classes/java/main`, compilado pela Sentinela de
`20261201T165745Z` no commit `5c807933`.

```bash
jdeps -verbose:package -filter:none -q build/classes/java/main > build/audit/jdeps-package.txt
python -I scripts/audit/arch_graph.py build/audit/jdeps-package.txt docs/audit/road-to-1.0/machine-readable/package-graph.json
```

## Resultado

| Medida | Valor |
|---|---:|
| Pacotes com classe compilada | 40 |
| Arestas entre pacotes do mod | 173 |
| Pacotes `core` | 23 |
| `core` → pacote fora do `core` | **0** [FATO] |
| `core` → Minecraft, Fabric ou Mojang | **0** [FATO] |
| Componentes cíclicos | 1 |

**Domínios do `core`** (regra da AGENTS.md: um domínio do `core` não importa outro, exceto `core/coordination`):

| Origem → destino | Arestas |
|---|---:|
| colony, construction, movement, resource, storage, task, worker → `type` | 1 a 2 cada |
| `coordination` → colony, construction, resource, task, type, worker | 1 a 2 cada |
| Qualquer outro domínio → outro domínio | **0** [FATO] |

A regra de camadas e de domínios vale no bytecode.

## O ciclo

[FATO] Há um componente fortemente conexo com **10 pacotes**: `com.villagecolony` (raiz), `fabric.brain`,
`fabric.command`, `fabric.content`, `fabric.event`, `fabric.integration`, `fabric.network`, `fabric.overlay`,
`fabric.work` e `fabric.world`.

```mermaid
flowchart LR
  ROOT[com.villagecolony<br/>VillageColonyMod] -->|onInitialize registra| W[fabric.work, integration, event, command...]
  W -->|lê COLONIES, WORKERS, TASKS, BUILDINGS...| ROOT
  W <-->|chamadas cruzadas| I[fabric.integration]
  W <--> E[fabric.event]
```

[INFERÊNCIA] O ciclo nasce de duas coisas:

1. **Registros estáticos globais na raiz.** `VillageColonyMod` registra os handlers de `fabric.*`, e esses handlers leem os 8
   registros estáticos da raiz. O `VillageColonyMod` tem 320 dependentes (inventário, §3).
2. **`fabric.work` e `fabric.integration` sem fronteira de direção.** Os dois pacotes somam 477 tipos e se chamam
   nos dois sentidos.

O ciclo já existia e é tratado como dívida, não como quebra de regra: o `arch_graph.py` relata o ciclo e não reprova
por ele. Nenhuma regra do projeto proíbe ciclo dentro de `fabric`. A fase 5 avalia o custo: impacto de mudança,
testabilidade e o fato de que o GameTest é a única forma de testar `fabric.work`.

## Próximo nível (pendente)

- Dependências por classe (`jdeps -verbose:class`) para medir o acoplamento entre `fabric.work` e `fabric.integration`
  e achar o subconjunto que mais prende o ciclo. Fica para a fase 5.
- Os dados por classe que já existem estão nos campos `depends_on` e `used_by` de
  `machine-readable/classes.json`, contados por import e por nome.
