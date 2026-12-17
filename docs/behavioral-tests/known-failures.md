# Falhas conhecidas

Falha conhecida é falha **medida e não corrigida**. Nenhuma entra aqui sem
número de execuções e evidência; nenhuma sai daqui sem correção verificada.

---

## KF-019 — `LampPostGameTest.theBuilderRaisesThePostWithTheColonyTorchOnTop` caiu uma vez na bateria inteira

**ABERTO.** 10-12, branch `feat/escolhas-1210` (0.4.221, 1.428 GameTests): caiu 1 vez em 3 baterias no mesmo código,
com "Regra 261: as duas cercas não subiram"; isolado, passou 2 em 2. O commit só mexia no namoro do aldeão. Não
diagnosticado.

## KF-018 — `PublicChestPlacementGameTest.aVillageWithoutAPublicChestGetsOneInAHouse` caiu uma vez na bateria inteira

**CANDIDATA A FECHADA.** 10-12, branch `feat/escolhas-1210`: caiu 1 vez em 3 baterias locais (0.4.221) e de novo no CI do
PR #148, com "a vila sem baú público não ganhou um". No log do CI o `ensure` saiu sem nenhuma linha "no public chest":
ele já via um baú público na caixa da vila do teste — um baú que outra arena deixou ali. Com um baú plantado na caixa, o
teste cai com a mesma frase. Correção: o teste tira da caixa todo baú que não é o do ofício antes de começar e confere
que a caixa está sem baú público. Fecha quando a bateria e o CI passarem algumas vezes sem a queda.

## KF-017 — `MineRoundGameTest.aVillagerWalksDownAndBackAfterThreeExpansions` caiu uma vez na bateria inteira

**ABERTO.** 09-12, branch `fix/vila-parada-e-grama`, Sentinela `fast` `20261209T040835Z` (1.387 GameTests): "parou na
perna 2 de 37", descendo um bloco no primeiro lance do caracol. A mesma árvore passou na rodada anterior
(`20261209T040153Z`) e na de 0.4.189 (`20261209T033435Z`); isolado (classe focada) passou 3 de 3. O teste usa a escada em
caracol e a navegação Vanilla entre pontos; a parte 1b da ADR-076 não muda o caracol. A área do teste (48 x 48, 72 de
fundo) é a maior da bateria: interferência de arena vizinha, como na KF-008, é hipótese, não medida.

---

## KF-016 — `BuilderGameTest.theProjectThatRanOutOfMaterialWakesWhenTheChestIsFilled` caiu uma vez no CI

**ABERTO.** 19-11, CI do PR #89 em `d0eb4a6e` (0.4.93, 1.197 GameTests): caiu 1 vez; o commit só mexia em testes de
unidade, e o mesmo GameTest passou no CI anterior e na repetição do job. Não rodado isolado nem diagnosticado.

## KF-015 — `ShepherdGameTest.theShepherdShearsOverTheFenceWithoutGoingIn` cai quando muda a vizinhança dos lotes

**ABERTO.** 14-11, branch `fix/jogo-0484` (0.4.85): 0 quedas em 8 baterias na `main` (0.4.84); com os 3 GameTests novos
da branch registrados, cerca de 1 em 4 (6 em 24); sem eles, 0 em 8; com o teste da água sem relógio, sem ofício e mais
curto, 1 em 8. Duas formas vistas, pelo histórico na mensagem de falha: o pastor anda desde o tique 20 para um destino
fora da arena (-18, 10, -7) e encalha fora do curral; ou fica parado onde nasceu, ocioso, com a tarefa reservada. Nenhum
código da branch manda o pastor andar. Causa provável, não provada: interferência entre lotes que rodam juntos num mundo
só — os testes novos mudam quem é vizinho de quem. A correção estrutural (lote sequencial ou área isolada para testes de
aldeão e animal) está no `TODO.md`.

## KF-014 — `BiomeBlueprintsGameTest.theTaigaLargePenHasSpruceFencesAndTheOakOneStillStands` caiu uma vez na bateria inteira

**ABERTO.** 13-11, `main` em `ac2f1977` (0.4.74, 1.112 GameTests): caiu 1 vez em 3 baterias no mesmo commit (avaliação de
qualidade, bloco B). Não rodado isolado. Hipótese, não medida: o bioma posto pelo teste (`fillbiome`) volta ao original
antes da leitura, como na memória do `fillbiome` em GameTest (limite e chunk forçado).

## KF-013 — `ShepherdPensGameTest.eachSpeciesGetsItsOwnPen` estoura os 40 tiques na bateria inteira

**ABERTO.** Visto na 0.4.47 (passou 3 de 3 isolado), em 12-11 e em 13-11 (1 de 3 baterias no mesmo commit, `ac2f1977`).
Hipótese, não medida: o prazo de 40 tiques é curto quando a bateria cheia atrasa o passo dos animais, o mesmo padrão
do KF-012.

## KF-012 — `PenAccessGameTest.animalsWalkInThroughEachOfTheFourGates` cai na bateria inteira

**ABERTO.** 12% das baterias inteiras no histórico local do Sentinela (avaliação de 13-11); caiu nas 4 baterias da 0.4.50,
2 em 12 rodadas e 0 em 7 isolado. Na falha pega, a vaca estava a 9 blocos do portão perto do prazo. O mesmo sintoma
apareceu em jogo na 0.4.68 ("the cow did not walk into the pen"), tratado pela Regra 269 só no lado do pastor.

## KF-011 — `GroundPickupGameTest.workerCollectsWhileWalkingPast` cai na bateria inteira

**ABERTO.** 23% das baterias inteiras no histórico local do Sentinela (avaliação de 13-11); 1 em 12 e 1 em 5 nas medidas
anteriores. O aldeão para a 1 bloco do item e o item some sem chegar ao baú. Suspeita, não provada: relógio global fora
do expediente (Regra 194).

---

## Interferência por colônia de outro cenário (22-10, 0.3.91)

**ColonyDetection.aVillageBecomesAColony** caía até no CI, que começa limpo. O log diz: *"Bed cluster … (3
beds) is part of colony e4d68248 — NEAR_ITS_BUILDINGS; no new colony"*.
- A colônia `e4d68248` era a do vizinho `aClusterBesideAColonyBuilding`, montada ao mesmo tempo no mesmo lote.
- **Corrigido:** o teste ganhou um lote próprio (`colony_detection_alone`).

**Crafting.theCycleOpensTheCraftingTaskByItself (KF-006)** caía sempre com
`-PgametestOnly=ColonyDetection,Crafting`.
- O `runCycleNow` do teste chama a detecção de vila, que adotava as camas das arenas vizinhas como colônia
  nova (7 adultos, casa fundadora), e ela tomava aldeões e baús perto do teste.
- **Corrigido:** o teste roda só o ciclo das colônias (`runColonyCycleNow`). Com o filtro, 29/29 ×3.

**Mundo guardado entre baterias:** o `runGametest` reaproveitava `build/gametest/world` ("Loaded 8
colonies" na abertura), o que somava sobras de rodadas antigas. Agora ele apaga o mundo antes de cada
bateria, como o CI.

Aberto: outros cenários que chamam `runCycleNow` na arena podem adotar camas vizinhas do mesmo jeito.

---

## KF-010 — `MinerCautionGameTest.underARoofTheBeachHasNoWayOff` caiu uma vez na bateria inteira

**ABERTO.** 27-10, 0.3.94 (864 testes): caiu 1 vez em 4 baterias (as outras três 864/864). A mudança da
0.3.94 (Regra 113) não toca o mineiro nem a água; o teste é da 0.3.89 (água proibida só debaixo da terra).
Hipótese, não medida: interferência do arranjo das arenas, como KF-007 a KF-009.

---

## KF-009 — `MineReturnGameTest.aStrandedMinerGoesBackUpTheMineStairsAndLeavesTheVillageGroundWhole` caiu uma vez na bateria inteira

**ABERTO.** 22-10, 0.3.89 (853 testes): caiu 1 vez em 4 baterias. O mineiro parou no passo 12 de 13 do
rastro, 6 blocos acima do fundo, esperando sem ganho até o tempo acabar. Isolado (`-PgametestOnly=MineReturn`)
passou 4 de 4. O `MineReturn` não muda desde o `62501caf` (0.3.88), que deu 846/846. Na 0.3.89 mudou o
`MinerCaution` (a água é livre ao ar livre), e vários cenários novos rodam a y 40 e a y 120. Todos eles se
desfazem no fim. Hipótese, não medida: interferência do arranjo das arenas, como KF-007 e KF-008.

---

## KF-008 — `ShepherdHerdingGameTest.theShepherdLeadsALooseCowToTheFence` caiu uma vez na bateria inteira

**ABERTO.** 22-10, branch `fix/deserto-a1-c1-b1-d2` (846 testes): caiu 1 vez em 2 baterias, sem exceção
(tempo esgotado). Isolado (`-PgametestOnly=ShepherdHerding`) passou 4 de 4. A classe de produção
(`ShepherdHerding`) não muda desde o `984f321f` (0.3.80), e nenhuma mudança da rodada toca o pastoreio.
Mesmo padrão da KF-007: interferência que depende do arranjo das arenas. Hipótese, não medida.

---

## KF-007 — `MinerDirectPathGameTest.theMinerWalksStraightWhenTheGameFindsTheWay` cai na bateria inteira

**22-10, 0.3.92: corrigido** pelo `navigation().stop()` antes da prova e depois da parede. A causa está na
memória do projeto: o aldeão passeia, e o `findPathTo` devolve o caminho em curso. A mesma correção estava no
`c281eecb`, numa branch que nunca foi mesclada. Depois dela: 4/4 sozinho e bateria 857/857 ×2.

**ABERTO.** 21-10, branch `fix/deserto-a1-c1-b1-d2`. A navegação do jogo não chega ao lugar de pé
aberto: *"aldeão em x+1, alvo x+8, caminho termina em x+7, chega=false"*. Isolado
(`-PgametestOnly=MinerDirectPath`) passa 6 de 6. Na bateria inteira, medido por código em 22 baterias:
`main` (824 testes) 0/3; só o C1 (824) 0/3; A1+B1 (830) 1/7; código do D2 sem os seus testes (830) 1/3;
branch completa (832) 2/3. Nenhuma das mudanças toca a navegação; a ordem dos lotes é a mesma em toda
rodada (vizinhos `walk_legs` e `lumber_bare_stump`) e, com o mesmo código, uma rodada passa e a seguinte
cai. Hipótese, não medida: o teste põe chão até x=9 e parede em z −3…5, fora da arena vazia, e depende
do que a arena vizinha deixa ali. A memória registrava ~1/3 de queda já no `690dee98`.

---

## KF-006 — `CraftingGameTest.theCycleOpensTheCraftingTaskByItself` cai na bateria inteira

**ABERTO.** 21-10, depois de duas classes novas de GameTest mudarem o arranjo das arenas: 2 quedas
em 3 baterias ("o ciclo devia ter aberto uma tarefa de tábua, abriu 0"); isolado
(`-PgametestOnly=CraftingGameTest`) 3 de 3. O mesmo arranjo expôs duas interferências que foram
corrigidas levando os testes para fora da arena: `ColonyDetectionGameTest.aClusterBesideAColonyBuilding…`
(a varredura `runCycleNow` consertava a fundação da colônia do teste vizinho e punha a casa fundadora
em cima da árvore de) `TreeFellingGameTest.aTaskEndingMidTree…`. Este não pode sair da arena: a segunda
fase exige o aldeão trabalhando, e fora da arena o chunk não processa entidade. Hipótese, não medida:
o mesmo `runCycleNow`, ou os baús da arena vizinha atendendo a meta de tábua. Medir: com a queda, ler
as tarefas e os baús da colônia do teste.

**22-10 (0.3.89 e 0.3.90):**
- Com `-PgametestOnly=ColonyDetection,Crafting`, cai 2 de 2 nas duas versões, com outra mensagem: "a
  tarefa que o ciclo abriu não virou tábua nenhuma" (segunda fase).
- Na 0.3.90 a bateria inteira deu 853/853 uma vez em 3 rodadas, e nas outras caiu este teste. Em uma
  delas caiu junto o `ColonyDetectionGameTest.aVillageBecomesAColony` (1×).
- Esse filtro é a forma reproduzível de medir a hipótese acima.

---

## KF-005 — `MinerGameTest.theCoalInTheGalleryReachesTheChestAndTheVeinIsFollowed` cai na bateria inteira

**ABERTO.** 21-10, código da 0.3.79/0.3.80: 3 quedas em 7 baterias ("o carvão da escada não chegou
ao baú"); isolado (`-PgametestOnly=MinerGameTest`) passou 4 de 4. Na queda o mineiro do teste não
deixa nenhuma linha no log em 320 tiques — nem pegou alvo. Duas baterias da 0.3.78 passaram.
Hipótese, não medida: o mesmo mecanismo do KF-001 (`MinerWork.SEARCHES_PER_TICK` = 1 para o
servidor inteiro, dividido entre os cenários de mineiro da bateria). Medir: contar as buscas que o
mineiro do teste recebe numa queda e numa passada.

17-12, código da 0.4.248: nova queda na bateria `20261217T044050Z`, com outra mensagem ("só veio um carvão"): desta vez o
mineiro pegou alvo e o prazo de 320 tiques venceu no meio da veia. As baterias vizinhas passaram.

---

## KF-004 — `LumberjackGameTest.theStallGuardReturnsTheTaskAndForgetsTheTree` caiu uma vez

**ABERTO.** 07-10, tarde: 1 queda em ~6 baterias ("o guarda devolveu a tarefa e não esqueceu a
árvore"), nas outras passou; a mudança da hora (mineiro não larga o ofício) não toca o lenhador.
Medir com o script antes de investigar.

## KF-003 — duas intermitentes de fabricação vistas em 2026-10-06

> **Causa achada em 07-10 (ADR-039 A1, `1e55cb9e`):** o tique do servidor de teste rodava a fusão
> de colônias a cada 600 tiques, e colônias de cenários vizinhos viravam uma no meio do teste
> (7 a 11 fusões por bateria). A absorvida perdia a mina (fundidor: `mina=Optional.empty`) e
> carpinteiro e pedreiro passavam a dividir baús (tijolo no baú do carpinteiro). Depois da
> correção: 6 baterias seguidas 644/644 com 0 fusões. **Fica aberto até ~30 baterias limpas**;
> o texto abaixo é o histórico da caça.

Branch `integra/linhas-2026-10-06`. Em **10 baterias completas** no dia (612 ou
611 testes cada), 2 falharam, cada uma num teste diferente, e as repetições
passaram:

| Teste | Mensagem | Vezes |
|---|---|---|
| `BuilderGameTest.theBuilderMakesTheDoorTheWorkIsWaitingFor` | o que sobrou da fabricação tinha de ficar no baú, e ficaram 1 | 1 / 10 |
| `CraftingGameTest.theCarpenterStocksTheWholeRemainingStairDemand` | a obra pede 12 escadas, mas a carpintaria parou com 8 | 1 / 10 |

A da porta já estava no `TODO.md` desde 02-10 ("1 porta no baú em vez de 2"),
com suspeita de interferência entre cenários no mundo único. A das escadas é
nova no registro. As duas falhas aconteceram em rodadas cuja mudança não toca
fabricação (salvamento e medição de JaCoCo), então **não foram causadas por
elas** — mas a causa das duas é **NÃO CONFIRMADA**. Próximo passo: rodar
`-PgametestOnly=Crafting,Builder` repetidas vezes para medir a taxa isolada e
separar "interferência entre cenários" de "defeito do mecanismo".

**Atualização (mesmo dia, tarde):** numa bateria completa do item 6 da ADR-036
caíram também `CraftingGameTest.theCarpenterLeavesTheMasonryAlone` e
`theMasonMakesWhatTheCarpenterSkipped` (lote `craft_family`, já citado na
memória como instável). As duas baterias seguintes passaram 616/616. E o
filtro `-PgametestOnly=CraftingGameTest,BuilderGameTest` derruba sempre dois
testes de fabricação, com ou sem a mudança: esses dependem do resto da bateria.

**Atualização (06-10, noite, itens 9 e 15 da ADR-036):** o lote `craft_stock`
caiu **inteiro** (as escadas, "parou com 4", e `theWorkPieceMadeByTheCarpenterStaysInTheChest`)
em 2 de ~16 baterias; as outras passaram, e 5 seguidas não reproduziram. A saída
da carpintaria é o baú próprio, que o teto de 3 compartimentos não aperta neste
cenário (1 pilha de tábuas e 1 de escadas). Causa **NÃO CONFIRMADA**; a linha de
base sem as mudanças passou 3/3, amostra pequena demais para descartá-las.
Na mesma noite, uma vez em 5 baterias do item 20: `FarmPlanGameTest.theFirstBuildOfAVillageIsAlwaysAHouse`
("a primeira passagem não abriu obra nenhuma"; chama o planejador direto, fora
do caminho da reunião) e uma em 3 do item 19: `SmelterGameTest.theOreInTheMineMouthChestIsCountedAndSmelted`
(já no `TODO.md`). Causa **NÃO CONFIRMADA**.

**Atualização (07-10, manhã) — folga de tempo, causa provável, não confirmada.** Os testes caídos
mediam num tique fixo bem antes do limite: escadas no 180 (a carpintaria faz 1 lote a cada
20 tiques, e de 4 para 12 são 2 lotes depois de receber a tarefa e chegar), composteira e
`craft_family` no 120, fundidor da boca no 150. Os quatro passaram a medir perto do limite
(280 de 300; 190 de 200). No negativo do `craft_family` (o carpinteiro não lavra tijolo) a
medida tardia é **mais** exigente. Depois disso: **9 baterias seguidas, 638/638**. Com a taxa
antiga (~1 em 8–10) isso ainda acontece por acaso em ~35% das vezes: **o KF-003 continua aberto**
até ~30 baterias limpas. `FarmPlanGameTest` não é de tempo (chama o planejador direto) e segue
sem causa.

**Regra que saiu daqui (A2):** `batchId` novo muda a disposição das arenas da bateria e já
derrubou `BuildSite` e `Lumberjack`. Teste novo vai para um lote que já existe.

---

## KF-002 — o aldeão de coleta some entre o `spawnEntity` e o tique 1

> **07-10:** não reapareceu em ~27 baterias. Causa provável: o cenário fica a 65–97 blocos da
> arena, em terreno sorteado. Correção recomendada na ADR-039 (item 2): cenário dentro da arena.
> Medir com `python scripts/gametest_battery.py 30`.

**ABERTO.** Medido em **2026-09-16**, commit `c76b96b`, mesma máquina, mesma
sessão.

**Classificação:** P4 (comportamento inconsistente do cenário) — com o mesmo
efeito P0 do KF-001 sobre a rede de segurança: **a bateria não é
confiavelmente verde**, e "335/335 passaram" de uma rodada é um sorteio.

| lote de execuções | resultado |
|---|---|
| 4 execuções | 2 falhas |
| 5 execuções | 0 falhas |
| 6 execuções | 1 falha |
| **total 15** (em `c76b96b`) | **3 falhas (~20%)** |
| 6 execuções em `e209e1f` | **1 falha** |

**Os testes que caem**, todos com a **mesma** mensagem:

- `SurfaceGatheringGameTest.farmerGathersDirtOutsideTheSoilProtectedRadius`
  *(renomeado em 2026-09-21; era `smelterGathersDirtOutsideTheProtectedVillageRadius`)*
- `SurfaceGatheringGameTest.smelterGathersGrassOutsideTheProtectedVillageRadius`
- `LumberjackGameTest.aBlockReplacedMidHarvestIsLeftAlone` (uma vez)

```text
(-488275, -60, 7471660) fundidor criado no setor não está registrado no ServerWorld
```

**O que o cenário faz.** Cria o aldeão com `world.spawnEntity` num setor
devolvido por `FarthestVillageSector.farthestLoadedSector`, e no
`runAtTick(1)` confere `world.getEntity(uuid) == villager`. A asserção que
falha é essa — **antes** de o comportamento sob teste rodar. Não é o
trabalhador que erra: é o cenário que perde a entidade.

**É pré-existente, e isso foi medido, não suposto.** Seis execuções em
`e209e1f` — o commit anterior, que só mexeu em documentação — deram uma
falha. A instrumentação do E46 não introduziu a instabilidade.

⚠️ **É o mesmo sintoma do AUD-001** (`TODO.md`): *"a perda do aldeão entre
`spawnEntity` e o tick 1 ainda não tem causa determinística"*. As
coordenadas do erro são absurdas (`-488275`, `7471660`), o que aponta para o
setor escolhido, e não para o spawn em si — **a primeira coisa a medir é o
que `farthestLoadedSector` devolve quando falha**.

**Consequência prática:** para afirmar que uma mudança está boa, repita a
bateria e diga o número honesto com o nome do que caiu. Para acusar ou
inocentar um commit, rode também no commit **anterior**.

---

## ~~KF-001~~ — `MinerGameTest.aFrozenMinerGivesUpLongBeforeTheStallGuard` era instável

**FECHADO em 2026-09-09, à tarde.** A causa está no fim desta entrada. O que
vem antes fica como estava escrito, inclusive a hipótese errada: é o registro
de uma investigação que passou duas vezes ao lado da resposta.

**Classificação:** P4 (comportamento inconsistente) — mas com efeito P0 sobre a
rede de segurança: **a bateria não é confiavelmente verde**, e isso corrói toda
afirmação de "269/269 passaram".

**Medido em 2026-09-09**, commit `3e367d5`, mesma máquina, mesma sessão:

| lote de execuções | resultado |
|---|---|
| 9 execuções | 1 falha |
| 3 execuções | 2 falhas |
| **total 12** | **3 falhas (~25%)** |

Sempre o mesmo teste. Nenhum outro falhou em nenhuma das 12.

**O que o teste promete.** Um mineiro emparedado por seis faces deve ter a tarefa
devolvida pelo guarda de imobilidade (`STILL_LIMIT` = 300 tiques) muito antes do
guarda de travamento (`STALL_LIMIT` = 2400). Ele afirma no tique 360, com
`tickLimit` 400.

**A evidência do mecanismo.** Duas execuções lado a lado, mesmo aldeão, mesmas
paredes — o que muda é a **velocidade com que o contador anda**:

```
bateria que passou:   still 280/300
bateria que falhou:   still  99/300
```

Não é o guarda que oscila. É **quando ele começa a contar**: o contador só anda
quando o mineiro tem alvo, e ganhar alvo custa uma busca. A busca é um
**orçamento global do servidor** — `MinerWork.SEARCHES_PER_TICK` é 1 para todas
as colônias juntas — e a bateria monta 18 cenários de mineiro. Sessenta tiques de
margem contra uma fila global é pouco.

**Hipótese testada e REFUTADA.** Aumentar a folga (asserção 360 → 700,
`tickLimit` 400 → 800) **piorou**: 2 falhas em 6. A razão provável é que 700
passa da fronteira do ciclo da colônia (600 tiques), e o ciclo **re-reserva** a
tarefa que o guarda havia liberado — a asserção então encontra `RESERVED` de
novo. A folga não pode crescer para além do ciclo, e abaixo dele não há espaço
suficiente. Revertido.

**Por que não foi corrigido.** As duas saídas óbvias são ruins: aumentar a folga
esbarra no ciclo (medido acima), e afrouxar a asserção mascararia o defeito, que
é o que a Regra 33 proíbe. A correção real provavelmente exige desacoplar o teste
do orçamento global — dar alvo ao mineiro sem passar pela busca disputada, ou
isolar o cenário num lote sem outros mineiros. Nenhuma das duas foi tentada.

**Segunda investida, 2026-09-09 — não reproduzida.** Depois de instrumentar o
teste, **18 execuções seguidas passaram**:

| tentativa | execuções | falhas |
|---|---|---|
| descoberta | 12 | 3 |
| com sonda incondicional | 14 | 0 |
| com instrumento condicional | 4 | 0 |
| **total** | **30** | **3, todas nas 12 primeiras** |

A 25%, dezoito verdes seguidos têm ~0,6% de chance. Duas leituras possíveis, e
não há dado para escolher entre elas: ou a instrumentação perturbou o cenário
(Heisenbug), ou as três falhas dependeram de **carga da máquina** — elas
aconteceram durante uma sequência de builds encadeados, e não voltaram no laço
estável.

**Estado: aberto, não corrigido.** Nenhuma alteração de produção foi feita, e a
causa segue sem prova. O que mudou é que a próxima falha vai deixar rastro.

**O que ficou no lugar.** A mensagem de uma asserção de gametest **não aparece no
log da bateria** — o console imprime só o nome do teste. Era por isso que as três
falhas não puderam ser diagnosticadas depois. O teste agora escreve um `WARN` com
`task`, expediente e o relatório do mineiro **quando, e só quando**, a asserção
está prestes a falhar. Bateria verde continua silenciosa.

**Próxima investida, quando ela reaparecer:** ler o `WARN`. Se `task` vier
`RESERVED`, a hipótese é re-reserva pelo ciclo da colônia; se vier `AVAILABLE`
com expediente `false`, é o relógio; se o relatório mostrar `still` baixo, é a
fila global de buscas. As três levam a correções diferentes, e é essa escolha que
faltou hoje.

**O que NÃO fazer:** marcar o teste como ignorado, aumentar `tickLimit` sem
entender, ou reexecutar a bateria até dar verde e chamar isso de aprovação.

---

### A causa, terceira investida — 2026-09-09, à tarde

**O teste media um estado que não era só dele, e a produção nunca esteve
errada.**

A afirmação lia `task.state()` **no tique 360**. Estado de tarefa é global, e
quem mais o escreve é o ciclo da colônia: `runColonyCycles` → `ColonyCycle.run`
→ `WorkAssignment.assign` → `takeOneTask`. A **2ª passagem** desse método
devolve a tarefa ao trabalhador em descanso quando não há mais nada da profissão
dele — é deliberada, está documentada e tem teste que a afirma
(`WorkAssignmentTest.theRestNeverLeavesTheWorkerIdle`).

Então: o guarda de imobilidade devolvia a pedra por volta do tique 305, como
prometido; se a fronteira do ciclo caísse entre esse instante e o tique 360, a
tarefa era **reservada de novo para o mesmo mineiro** e a afirmação encontrava
`RESERVED`. O teste reprovava a produção por ter feito exatamente o que ele
promete medir.

**Por que a taxa era ~10%.** `VillageDetectionHandler.tickCounter` é do servidor
inteiro e dispara a cada 600 tiques. A fase dele quando este lote começa depende
de quantos tiques a bateria gastou nos lotes anteriores — que muda com a carga
da máquina, com quanto cada teste demorou, com tudo. A janela vulnerável tem
umas cinco dezenas de tiques em 600: **3 falhas em 30**, que é a medida.

**As duas leituras anteriores caem por terra:**

| o que se disse | o que era |
|---|---|
| o orçamento global de buscas (`SEARCHES_PER_TICK` = 1, 18 cenários de mineiro) | `miner_stillness` é lote de **um teste só**, e lote roda um de cada vez — o log diz `Running test batch 'miner_stillness:0' (1 tests)`. A busca única do tique era sempre dele |
| `still 280/300` numa bateria e `still 99/300` noutra provam que o contador anda em velocidades diferentes | as duas linhas são o `MinerReport` que o **ciclo da colônia** imprime, e o ciclo cai em fases diferentes. Eram amostras de instantes diferentes, nunca comparáveis. O `99` é ainda melhor que isso: é o contador de um `Job` **novo**, criado depois da re-reserva |
| a folga de 700 piorou por passar do ciclo | **certo**, e era a resposta inteira olhando para o lado. A 700 a fronteira do ciclo é atravessada sempre; a 360, só às vezes |
| 18 verdes seguidos a 25% dão 0,6%, então é Heisenbug | a taxa é **3/30 = 10%**, não 25% — o 25% saiu das mesmas 12 execuções que produziram as falhas. A 10%, dezoito verdes têm 15% de chance. Nunca houve o que explicar |

**Reproduzido sob demanda**, que é o que faltava nas duas investidas anteriores:
forçado o ciclo dentro da janela (`WorkAssignment.assign` no tique 340), a
falha sai com a assinatura exata da que se via — `task=RESERVED`, contador
zerado, `stall 46/2400, still 45/300`.

**Correção — no teste, porque o defeito era dele.** O que se guarda agora é o
**instante em que a tarefa voltou**, registrado no tique em que acontece
(`runAtEveryTick`), e não o estado num tique escolhido. Devolver é evento, e
nada o desfaz depois. E o ciclo passou a ser forçado de propósito no tique 340:
o que era sorteio virou parte do que o teste afirma.

**Fase vermelha conferida.** Com `WorkStall.LIMIT` em 3.000 a bateria acusa
**exatamente um** teste — `minergametest.afrozenminergivesuplongbeforethestallguard`.

**Fica aberto, e é do autor decidir:** em jogo, o descanso de quatro ciclos que
o `giveUp` marca é anulado no ciclo seguinte pela 2ª passagem, sempre que a
colônia não tem outro trabalho da profissão. É o cenário real — mineiro que
larga a pedra e recebe a mesma tarefa de volta —, e é o problema que a ADR-010
existia para tratar. Não foi mexido: a 2ª passagem é decisão de projeto, com
teste que a afirma.
