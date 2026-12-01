# Ficha — Profissão Pastor

**Fase 3 da Operação Road to 1.0.** Commit `5c807933`. Autor da ficha: subagente de leitura; conferência por amostra
registrada em `../19-AUDIT-COVERAGE.md`. Caminhos relativos a `src/main/java/com/villagecolony/`.
Etiquetas: [FATO] (visto no código, com arquivo:linha), [INFERÊNCIA], [HIPÓTESE], [NÃO VERIFICADO].

## 1. Identificação
Pacote `fabric/work` (mais `PenFloors`, `CropPatch` em `fabric/integration`). Classes lidas:
`ShepherdWork` (492 linhas), `ShepherdHerding` (498), `ShepherdDelivery` (147), `ShepherdRound` (200),
`FlockHarvest` (161), `EmptyFlock` (44), `PenLog` (213), `ShepherdPenGrace` (80), `ShepherdFlock` (393, só `tend`),
`ShepherdPens` (500, só `walkThrough`, `deeper`), `FencedIn` (só `open`, `tick`), `PenTether`, `PenFloors` (100).
Existe `PenAccess` só como `record Access` dentro de `ShepherdPens.java:70`; não há classe `PenAccess`.
`ProfessionType.SHEPHERD`. Tipos do subsistema: cerca de 40 (`Shepherd*`, `Pen*`, `Herd*`, `FencedIn`, `FlockHarvest`).

## 2. Objetivo e responsabilidade
Tosquiar ovelha, trazer animal solto ao curral da espécie, contar o rebanho e fechar porteira (ronda do dia),
alimentar pares para procriar, abater o excedente, fazer tapete e lã tingida. Guardar no baú dele.
Não é dele: construir o curral (obra, `PenPlans`), andar fora do curral por rotina de aldeão comum.

## 3. Arquitetura interna
```mermaid
flowchart LR
  Run[ShepherdWork.run: ciclo 600] --> Tend[ShepherdFlock.tend: pares + abate]
  Run --> Plan[ShepherdHerding.plan]
  Plan -->|ronda devida| Round[ShepherdRound]
  Plan -->|coleta| Herd[ShepherdHerding.step]
  Herd --> Del[ShepherdDelivery.advance/cross]
  Tick[ShepherdWork.tick todo tique] --> Herd
  Tick --> Round
  Tick --> Shear[step -> findSheep -> shear]
  Tend --> Flock[FlockHarvest.step]
```
Três laços independentes por pastor: tosquia (`JOBS`), coleta (`HERDS`), ronda (`ROUNDS`). A tosquia espera enquanto
há coleta ou ronda (`ShepherdWork.java:226-229`). Estado todo estático em mapas; a coleta é salva
(`ShepherdHerding.java:96-154`, via `WorkMemory.java:34`).

## 4. Métodos relevantes
| Método | Quem chama | O que faz | Efeito |
|---|---|---|---|
| `ShepherdWork.run` (`:139`) | `ColonyCycleRunner:405` | Job por tarefa COLLECT_WOOL; `PenLog.observe`; `tend`; `plan` | cria Job |
| `ShepherdWork.step` (`:235`) | `tick` | acha ovelha, anda, tosquia | `shear` `:341` |
| `ShepherdWork.shear` (`:341`) | `step` | `setSheared`, 1 a 3 lãs direto no baú | deposita; perde a sobra `:365-371` |
| `ShepherdHerding.plan` (`:174`) | `ShepherdWork.run:182` | ronda primeiro (Regra 329), senão coleta | cria `Herd` |
| `ShepherdHerding.start` (`:211`) | `plan` | animal solto mais perto, cercado da espécie | só escolhe |
| `ShepherdHerding.step` (`:291`) | `tick :269` | máquina de fases FETCH, EXIT, LEAD, JUMP_IN, ALIGN, ENTER, JUMP_OUT | corda, portão, pulo |
| `ShepherdDelivery.advance/cross` (`:36`, `:89`) | `step` | atravessa porteira e cerca | velocidade do aldeão |
| `ShepherdRound.step` (`:119`) | `tick :106` | visita cada curral, conta, fecha porteira | `closeIfLeftOpen :169` |
| `FlockHarvest.step` (`:61`) | `ShepherdFlock.tend:141` | abate 1 adulto por rodada | `victim.kill()` `:91`, deposita |
| `EmptyFlock.endSearch` (`:28`) | `ShepherdWork.noWoollySheep:439` | procria por lã, conta busca vazia | solta ou cancela tarefa |
| `ShepherdPenGrace.holds` (`:37`) | socorro do curral (`PenEscape`) | 30 s de prazo para o pastor que tosquia dentro | log `VC_PEN_WORKING` |
| `PenFloors.forWalker` (`:71`) | mixin de caminho | chão do curral fecha para quem não é pastor | tipo de nó |

## 5. Estados
**Ciclo de trabalho (tosquia).** [FATO]
1. `run` (600 ticks): Job por tarefa COLLECT_WOOL em RESERVED/EXECUTING (`:145-160`); remove Job fechado (`:162-171`);
   relata ócio (`:173-177`); `PenLog.observe`, `ShepherdFlock.tend`, `ShepherdHerding.plan` (`:180-182`).
2. `tick`: `ShepherdHerding.tick`, `ShepherdRound.tick` (`:203-204`); por Job, pula se há coleta ou ronda (`:227`).
3. `step`: sem ovelha → `findSheep` (`:246`); ovelha morta ou já tosquiada → `release` (`:252-257`);
   fora do toque → anda, conta `stalled` só em expediente, desiste (`:259-281`); perto → `shear` (`:288`).
4. `findSheep` pega a lã mais perto na `shearingArea` (`:292-332`). Sem lã por 600 ticks, `EmptyFlock.endSearch`
   (`ShepherdWork.java:432-442`): procria para lã, conta a busca vazia, a 3ª vez faz a lã surgir no baú (`LocateFallback`).

**Fases da coleta** (`ShepherdHerding.Phase`, `:53`): FETCH (anda até o animal; paciência da Regra 328 `:356`) → LEAD (leva
na corda) → no portão: JUMP_IN → ALIGN → ENTER (animal entra andando, Regra 299) → fecha portão `:59` → JUMP_OUT
(pastor pula a cerca para sair, `:302`). Separação de curral misto: FETCH(from) → EXIT → LEAD (`:318-350`).
Abandono (`abort :469`): solta corda, `NEXT_TRY = agora + 1200` (`COOLDOWN :47`). `ShepherdRound`: visita em ordem, 600 ticks de
paciência por curral (`:41`), uma ronda por dia do mundo (`DONE`, `:84`). Persistido: só `HERDS`. Em memória: o resto.

## 6. Entradas e saídas
Lê: entidades `AnimalEntity` na caixa da vila, cercas (`FencedIn`), `ShepherdPens.pensOf` (releitura a cada `RESCAN`),
baús, `WorkHours`. Escreve: estado de porteira, corda, `setSheared`, `kill()` de animal, itens nos baús, grama do
poste (`PostGrass`), linhas `VC_PENS`, `VC_ROUND`, `VC_FLOCK_HARVEST`, `VC_PEN_WORKING`, `ActionJournal`.

## 7. Dependências
Depende de: `ShepherdFlock`, `PenFlock`, `HerdCandidates`, `PenRegroup`, `PenEscape`, `ColonyChests`, `BenchYield`
(abate em dobro, Regra 132), `CraftingLookup.smelted` (carne), `fabric/mixin` (nós de caminho via `PenFloors`).
Dependem dele: `VillageMeals` e `FarmerBakery` (trigo e ração), `UrgentPlans` (curral grande primeiro, Regra 374).

## 8. Regras
| Regra | Resumo | Onde o código a cita |
|---|---|---|
| 122 | chão do curral fora do caminho de quem não é pastor | `PenFloors.java:20` |
| 150 | tosquia exige contato | `ShepherdWork.java:64` |
| 167, 238 | abate com 3 adultos no curral; meta 16 com comida | `FlockHarvest.java:25,35` |
| 299 | entrega na porteira, o abate poupa quem está em condução | `FlockHarvest.java:108`, `ShepherdHerding.java:164` |
| 309, 328 | coleta ao curral sem prazo; paciência com o desgarrado | `ShepherdHerding.java:306-307,355` |
| 329 | ronda do dia | `ShepherdRound`, `ShepherdHerding.java:188` |
| 355 | pastor que tosquia dentro do cercado trabalha | `ShepherdPenGrace.java:17,24` |
| 379 | água do curral grande fora da reta dos portões | só no molde `large_animal_pen.nbt`; não citada em Java |
| 380 | nasce com animais; abate só com 6 | `FlockHarvest.java:52-58` |
| 377, 378 | não são do pastor (degrau de fuga, galho do lenhador) | fora do escopo desta ficha |
Nota: o javadoc de `FlockHarvest.java:24-25` diz "três adultos" e o piso real é `MIN_BEFORE_HARVEST = 6` (`:53`).

## 9. Testes
GameTests: `ShepherdGameTest`, `ShepherdFlockGameTest`, `ShepherdHerdingGameTest` (10 testes), `ShepherdRoundGameTest`
(5), `ShepherdPenGraceGameTest`, `ShepherdPensGameTest`, `ShepherdTetherGameTest`, `PenTetherGameTest`,
`PenAccessGameTest`, `PenFloorsGameTest`, `FlockHarvestGameTest` (8), `ShepherdFeedingGameTest`,
`ShepherdLooseFlockGameTest`, `ShepherdWoolDeficitGameTest`, `ShepherdWoolGoodsGameTest`, `ShepherdDyesGameTest`,
`WorkMemoryGameTest` (load da coleta), `LocateFallbackGameTest` (`EmptyFlock`).
Unitários: `FlockHarvestTest`, `ShepherdShearingAreaTest`.
**`ShepherdHerding.step` (`:291-467`, 177 linhas; complexidade 48 em `classes.csv`) não tem teste unitário.** É
exercido por GameTests que fixam `herd.phase` à mão e chamam `step` (`PenTetherGameTest:47-306`,
`ShepherdHerdingGameTest:62,165`, `PenAccessGameTest:313`). Fluxo completo FETCH até JUMP_OUT: `PenTetherGameTest:181-195`.
Ramos de abandono (`pen_invalid`, `gate_missing`, `entry_timeout`, `exit_timeout`, `leash_lost` fora do curral,
`no_post`) não aparecem por nome em nenhum teste [NÃO VERIFICADO por ramo; precisa de JaCoCo por linha].
Teste de carga sem cobertura: `PenFloors.forWalker` com muitos currais.

## 10. Riscos, problemas e conflitos
- [HIPÓTESE] **JUMP_OUT sem prazo.** `step` devolve `!cross(...)` (`ShepherdHerding.java:302-304`). `cross` retorna `false`
  para sempre se `fenceCrossings` vem vazio (`ShepherdDelivery.java:100-106`). Nada aborta. O pastor fica preso
  na coleta (`isHerding` bloqueia tosquia e nova coleta, `ShepherdWork.java:227`, `ShepherdHerding.java:181`). Só o socorro
  do curral (`PenEscape`) o tira [NÃO VERIFICADO]. S3.
- [FATO] **Item perdido.** `shear` descarta a sobra com `warn` (`ShepherdWork.java:365-371`). `FlockHarvest.deposit` e
  `cookSurplusMeat` ignoram o retorno (`:116-123`, `:140-147`): a carne crua sai do baú (`:142`) e o assado pode não caber. S3.
- [HIPÓTESE] **Atividade de outra profissão.** O pastor assa carne (`FlockHarvest.java:125-148`), que é receita do
  fundidor (`ValueGoods.java:75-79`, `SmelterAdvance.java:106`). A regra de 02-11 proíbe. O javadoc (`:29-30`) assume
  "como o fundidor". Pede decisão do autor. S3.
- [FATO] **VC-BUG-0003 em parte:** `giveUp` solta a tarefa sem `isHeld` (`ShepherdWork.java:451`); o fazendeiro tem o guarda.
- [INFERÊNCIA] `ShepherdHerding.tick` chama `step` dentro de `removeIf` (`:274-283`). Se algum chamado inserir em `HERDS`,
  vira `ConcurrentModificationException`. Hoje `abort` só toca `NEXT_TRY`. S4.
- [FATO] `PenLog` guarda `ServerWorld` em `record Watch` estático (`:38`); limpo por `ServerMemory` (`:27`). S4.
- [FATO] `ShepherdWork.tick` faz `Map.copyOf(JOBS)` a cada tique (`:210`). S4, custo sem medição.
- Ócio: sem ovelha com lã por 600 ticks (`EmptyFlock`), sem coleta (`NEXT_TRY` 1200 ticks). Encalhe: `WorkStall`/`STALL_LIMIT`
  na tosquia (`:274`); na coleta, paciência `HerdPatience` e prazo `HerdDeadline`.

### Análise do KF-012 (`PenAccessGameTest.animalsWalkInThroughEachOfTheFourGates`, VC-TEST-0001)
**O que testa.** [FATO] (`PenAccessGameTest.java:129-216`) Monta o curral grande 15x15 do mod (`PenPlans.MODEL`),
força os chunks, cria **uma vaca com IA ligada** fora de cada um dos 4 portões, chama `ShepherdPens.startIn` e depois
`walkThrough` a cada tique até a vaca estar dentro (`:181`). Orçamento: `WALK_LIMIT = 200` tiques por vaca
(`ShepherdPens.java:279`) e `tickLimit = 1200` no total (`:129`). No fim exige todas as vacas dentro e todos os portões
fechados (`:162-165`). Não usa pastor nem `ShepherdHerding`: testa só a travessia do animal.
**Por que pode oscilar.** [HIPÓTESE], nada medido nesta ficha:
1. **IA vanilla concorrente.** Essa é a única vaca do arquivo sem `setAiDisabled(true)` (compare `:81`, `:296`). A
   amarra `PenTether.hold` limita só passeio e pânico a 2 blocos do alvo (`PenTether.java:23-27`); outros objetivos
   do vanilla podem mudar o caminho. O comentário VF-010 (`:196-201`) já lista "quem mais mexe nesta vaca".
   KF-012 relata vaca a 9 blocos do portão perto do prazo, compatível com vaca desviada.
2. **Estado estático compartilhado.** `FencedIn.OPENED` é global (`FencedIn.java:73`). Testes vizinhos do mesmo arquivo
   chamam `FencedIn.clearAll()` e `ShepherdPens.clearAll()` no `finally` (`:119-120`, `:264`). Se rodam em paralelo com
   este, apagam portões marcados abertos. Hoje `open` não renova o prazo de um portão já aberto (`FencedIn.java:278-284`),
   e `tick` fecha o portão se não há `LivingEntity` na caixa dele (`:317-335`). O portão pode fechar na frente da vaca
   até a próxima chamada. A falha só aparece com carga: 0 em 7 isolado, 12% na bateria (KF-012).
3. **Navegação.** `walkThrough` só reinicia a rota se o alvo mudou (`ShepherdPens.java:289`); se o `PathNavigation` falhou, o
   último passo direto só vale a menos de 2,5 blocos (`:291-293`). Vaca parada fora desse raio fica sem comando efetivo.
4. **Fronteira de chunk e entidade.** O teste força chunks (`:133`); fora do que a grade garante, a vaca pode não tiquear
   (comentário `:132`). Sob carga isso piora.
Como separar: rodar o teste 50 vezes isolado com `setAiDisabled(true)` na vaca (hipótese 1) e com lote próprio e sem
`clearAll` vizinho (hipótese 2); gravar a trilha `escapes` que o próprio teste já coleta (`:203-209`).

## 11. Limitações desta ficha
Não li `ShepherdPens` (só `walkThrough`, `deeper`, `isInside`), `PenFlock`, `HerdCandidates`, `PenRegroup`, `PenEscape`,
`PenMoves`, `HerdPatience`, `HerdDeadline`, `ShepherdDyes`, `ShepherdWoolGoods`, `PenGateClearance`. Não rodei teste
nem JaCoCo. A hipótese do KF-012 não foi medida. Relatórios em `reports/test-runs/` não foram abertos.

## 12. Critérios de aceitação para a 1.0 (proposta)
1. `PenAccessGameTest.animalsWalkInThroughEachOfTheFourGates` verde em 20 baterias seguidas do Sentinela `fast`.
2. Teste que prove que `JUMP_OUT` sem cruzamento acaba em abandono em prazo finito (hoje não há prazo).
3. Cobertura por linha de `ShepherdHerding.step` medida; cada ramo de `abort` com ao menos um teste.
4. Colheita de carne e tosquia com baú cheio sem perda de item (teste vermelho antes da correção).
5. Decisão escrita do autor sobre o pastor assar carne frente à regra de 02-11.
