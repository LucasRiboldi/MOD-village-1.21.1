# 05 — Regras de negócio

**Fase 4 da Operação Road to 1.0.** Data: 2026-12-01. Commit: `5c807933`. Escolha do autor: 🅱, catálogo e classificação.

## Como foi feito

1. **Catálogo automático.** `python -I scripts/audit/rules_catalog.py docs/audit/road-to-1.0/machine-readable` gera
   `machine-readable/rules.csv`. Para cada regra ele registra a seção do `docs/RULES.md`, a data, o estado declarado,
   as ADRs, as classes de produção que citam a regra e os testes que a citam.
2. **Classificação por leitura.** Cinco subagentes leram as regras por faixa de ID, seguindo os critérios de
   [rules/_CRITERIOS.md](rules/_CRITERIOS.md): até cerca de 3 leituras de código por regra e uma asserção de teste.
   As tabelas de cada faixa estão em [rules/](rules/).
3. **Junção e conferência de forma.** `python -I scripts/audit/rules_matrix.py` gera `machine-readable/rules-matrix.csv`.
   O script verifica se faltou algum ID, se há ID repetido, se alguma classe saiu da lista e se toda regra `validada`
   tem arquivo:linha de código e de teste. Resultado: 392 linhas, contando a 387 ausente, e nenhum problema.
4. **Conferência por amostra.** O orquestrador abriu no fonte cerca de 10 linhas: as asserções das Regras 348 e 370,
   o `HOUSE_SURPLUS` da 164, o `PAVERS` da 125, o `TYPE_CAP` da 42, o despacho de modo da 225 e a classe inexistente
   da 149. Todas conferem com o que a tabela diz.

**O que `validada` quer dizer aqui.** Existe código que faz o que a regra diz e existe um teste com asserção da
**cláusula principal** da regra. Não quer dizer que cada parte da regra tem teste, nem que o efeito foi visto em jogo.
O rigor variou entre os subagentes: dois deles usaram a linha do comentário "Regra N" como ponteiro do código.
**34 regras validadas dizem na observação que alguma parte ficou sem teste** (coluna `reservation` da matriz).
Por isso `validada` é [INFERÊNCIA forte], não prova.

## Números

| Classe | Regras | % de 391 |
|---|---:|---:|
| `validada` | 302 (34 com ressalva) | 77% |
| `substituida` | 26 | 7% |
| `sem-validacao` | 20 | 5% |
| `parcial` | 17 | 4% |
| `obsoleta` | 9 | 2% |
| `contraditoria` | 8 | 2% |
| `sem-evidencia` | 7, mais a 387, que não existe | 2% |
| `duplicada` | 1 | — |
| `ambigua` | 1 | — |
| `nao-implementada` | 0 | — |

**Nenhuma regra foi classificada como não implementada**, e 7 ficaram sem evidência por falta de leitura. O problema principal não é regra esquecida: é **texto de regra que ficou para trás do código**.

## Listas por classe

| Classe | IDs |
|---|---|
| `contraditoria` | 18, 59, 125, 151, 156, 294, 364, 381 |
| `obsoleta` | 13, 39, 42, 49, 54, 78, 149, 155, 164 |
| `ambigua` | 372 |
| `duplicada` | 175 (só remete às Regras 211 e 214) |
| `parcial` | 16, 17, 29, 88, 90, 100, 103, 106, 107, 127, 132, 135, 146, 153, 154, 159, 376 |
| `sem-validacao` | 33, 40, 47, 53, 84, 89, 118, 129, 133, 136, 162, 167, 170, 179, 188, 190, 192, 193, 194, 195 |
| `sem-evidencia` | 92, 93, 104, 124, 150, 152, 318; 387 (ausente) |
| `substituida` | 4, 5, 25, 28, 32, 52, 70, 131, 134, 174, 184, 187, 201–205, 215, 220, 242, 247, 248, 257, 309, 320, 323 |
| `validada` com ressalva | 7, 21, 51, 64, 65, 75, 94, 98, 139, 168, 182, 211, 219, 232, 265, 281, 285, 317, 321, 330, 333, 340, 343, 344, 354, 356, 360, 361, 369, 374, 384, 385, 389, 392 |

## As 8 contradições

| Regra | O que diz | O que vale no código | Natureza |
|---|---|---|---|
| 18 | "o dia inteiro é expediente" | o expediente termina em 10.000 ticks (`WorkClock.java:25`, Regra 195) | emenda implícita pela 195 |
| 59 | carpinteiro e pedreiro ajudam a obra | só o construtor pega obra e só o Zelador calça (`HelperReach.java:31`, `BuilderPaving.java:57`); a regra temporária de 02-11 suspende a 59, mas a linha da 59 ainda diz "feita" | suspensa sem marca |
| 125 | pedreiro, carpinteiro e fundidor calçam | `PathPaving.PAVERS` só tem o GROUNDSKEEPER (`PathPaving.java:49`, Regra 330) | emenda implícita pela 330 |
| 151 | o nó de água custa 48 | `WATER_COST = 256` (`ColonyPathing.java:52`, Regra 278) | emenda implícita pela 278 |
| 156 | o pedreiro alisa o chão | o Zelador alisa (`GradeWork.walk`, Regra 330) | emenda implícita pela 330 |
| 294 | o ocioso de qualquer ofício tira a sobra da vila | contraria a 364 ("só o Zelador muda o terreno") e a regra de 02-11 (`StrayBlocks.java:264`) | **conflito real**: decisão do autor |
| 364 | só o Zelador muda o terreno | o pedreiro (`BenchUpkeep.java:186`, Regra 132), a mina (Regra 302) e o `StrayBlocks` (Regra 294) também mudam | **conflito real**: decisão do autor |
| 381 | areia e cacto aparecem sob pedido | a ADR-034 §9 diz que areia só vem das profissões e não foi emendada | regra sem ADR: decisão do autor |

Cinco das oito (18, 59, 125, 151, 156) são **emendas implícitas**: uma regra nova mudou o comportamento e a antiga
não foi marcada. As obsoletas (13, 39, 42, 49, 54, 78, 149, 155, 164) mostram o mesmo padrão: constantes e classes
mudaram e o texto ficou. Exemplos: Regra 42 fala em 256, `TYPE_CAP = 192`; Regra 49 e Regra 164 falam em
"adultos + 4", `HOUSE_SURPLUS = 6`; Regra 149 cita `StreetGaps`, classe que não existe.

## Regras que dependem do modo de ruas

O modo padrão é `atual` (`GraphModeSavedData.java:19`). Parte das regras de rua só vale em um modo:

| Vale em | Regras |
|---|---|
| só `atual` | 225 e 306 (trava de 10 dias, `RoadGraphBuilds.java:53`), 234 (trecho verde) |
| `atual` e `regioes` | 214, 224 |
| os três modos | 229, 230, 391 |
| só `vizinhanca` | 388, 389, a parte "calçar só o travado" da 390 |

[INFERÊNCIA] A etapa 4 da ADR-065 ("um modo só: `vizinhanca`") **apagaria a trava de 10 dias** (225 e 306), que
foi um pedido do autor. Hoje, no padrão, as regras mais novas (388–390) não rodam. Qualquer saída exige decisão
(VC-CONFLICT-0011).

## Invariantes (propostas, não aprovadas)

Propostas para formalizar como testes de propriedade ou GameTest. Nenhuma foi aprovada pelo autor.

| Invariante | Estado hoje | Ligação |
|---|---|---|
| Um trabalhador tem no máximo um ofício e uma colônia | sustentado pelo `WorkerService` (`assignMissing` só atribui sem ofício) | fase 7 |
| Uma tarefa tem no máximo um executor | sustentado por `Task.reserveFor` e `isHeld` | VC-BUG-0003 |
| Uma tarefa é liberada quando o executor deixa de existir | só vale para morte e conversão; descarregar o chunk não libera | VC-BUG-0002 |
| Reiniciar não duplica itens nem trabalhadores | não verificado; tarefas não são salvas | fase 9 |
| A colônia não mexe em bloco do jogador | vale por `BlockProtection`, com o limite do tronco de até 8 | VC-FEATURE-0005 |
| Item da natureza nunca aparece do nada | **quebrado**: a guarda não está ligada | VC-CONFLICT-0005 |
| Só o Zelador e a obra nova mudam o terreno | **quebrado** pela 294, pela 302 e pela 132 | VC-CONFLICT-0003 e 0007 |
| A ordem das decisões não depende da execução | **quebrado** pela ordem das capacidades | VC-BUG-0004 |
| Nenhum item some sem registro | **quebrado** com o baú cheio | VC-BUG-0005 |

## Fora desta fase

A matriz inversa (comportamento do código → regra que o autoriza) era a opção 🅲 e não foi feita. Alguns comportamentos
sem regra já apareceram na fase 3: teleporte de jogador pelo construtor, fundição sem fornalha, adoção de aldeão de
trading hall. Eles estão no [08](08-FINDINGS.md).
