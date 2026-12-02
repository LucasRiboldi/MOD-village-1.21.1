# Conflitos espaciais

Commit `5c807933`. Grupo ESP. Caminhos relativos a `src/main/java/com/villagecolony/`. Só leitura de código: nada foi
executado (nem Gradle, nem jogo). Formato: `_FORMATO.md`. O grafo do graphify está defasado e serviu só para orientar.

Premissa verificada que vale para todos os blocos: o servidor roda numa thread só, então não há corrida de threads; os
conflitos abaixo são de ordem no tempo e de regra que um escritor não consulta. [FATO] Toda a abertura de obra
(`SiteOpening.openPlanned`) roda dentro do ciclo da colônia (`event/ColonyCycleRunner.java:276`), e o Zelador roda no
tique de servidor `GroundKeeper.register` (`fabric/work/GroundKeeper.java:55-67`).

---

### CF-ESP-01 — Obra aberta × plano de alturas e nivelamento do Zelador

- **Sistemas:** Construtor (obra aberta) × Zelador (`GradeWork`, `GroundSmoothing`, `UnderPieceFill`)
- **Estado compartilhado:** blocos do lote e da faixa em volta; `ConstructionService.openOf`
- **Condições:** o Zelador trabalha enquanto a obra está aberta (BUILDING ou WAITING_RESOURCES)
- **Fluxo:** (1) `GradeSurvey.structuresOf` põe a obra aberta como estrutura (`fabric/work/GradeSurvey.java:268`); (2) toda
  coluna dentro da caixa vira `OUT` (`GradeSurvey.java:314`); (3) `GradeWork.stateOf` relê o plano quando a origem da obra
  muda (`fabric/work/GradeWork.java:287,290`); (4) `GroundSmoothing.smoothWindow` exclui a caixa da obra com 1 de folga
  (`GroundSmoothing.java:100`, `footprintsOf:261-273`); (5) `column` recusa por `BlockProtection.isColonyBuilt` em cada
  altura da coluna (`GroundSmoothing.java:397`), e `isColonyBuilt` inclui `isOpenSite` (`BlockProtection.java:145,156-165`);
  (6) `UnderPieceFill` só olha construção `finished` (`fabric/integration/UnderPieceFill.java:59`).
- **Evidência:** [FALSO POSITIVO] Quatro proteções independentes cobrem a pegada da obra aberta (linhas acima). Resíduo em
  CF-ESP-02 (anel em volta) e CF-ESP-06 (obra `Pending`).
- **Impacto:** nenhum observável por este caminho.
- **Severidade proposta:** S4 (sem defeito)
- **Como reproduzir:** GameTest: abrir obra, rodar `GradeWork.apply` e conferir que nenhuma coluna da caixa muda.
- **Invariante violado:** nenhum
- **Quem decide:** n/a
- **Correção proposta:** nenhuma
- **Teste necessário:** o teste acima fixaria a proteção (não há teste que ligue obra aberta e plano de alturas; ficha Terreno §9)
- **Já registrado:** novo (FP)

### CF-ESP-02 — Três niveladores no anel da obra nova

- **Sistemas:** Construtor (`SiteOpening`, `SiteSmoothing`) × Zelador (`aroundTheOpenBuild`, `GradeWork`)
- **Estado compartilhado:** altura das colunas num anel de 1 a 12 blocos em volta da pegada
- **Condições:** obra recém-aberta; depois, quando a porta da obra aparece no mundo
- **Fluxo:** (1) na abertura, `SiteSurroundings.level` suaviza uma janela de 12 blocos até a altura da rua
  (`fabric/work/SiteOpening.java:316`, `fabric/integration/SiteSmoothing.java:30`); (2) o Zelador, na vez dele, chama
  `GroundSmoothing.aroundTheOpenBuild`, que suaviza 6 blocos com outra conta (`VillageSurface.smooth`, `LOT_MARGIN = 6`,
  `GroundSmoothing.java:61,67`; chamado por `GroundKeeper.java:165`, antes do plano de alturas, `:148`); (3) o plano de
  alturas ancora a faixa de 1 bloco em volta da obra aberta na mediana do chão do anel, não na rua
  (`GradeSurvey.java:354`: `colonyBuilt && !open ? minY : median(band)`), e troca para o piso da porta quando a porta existe
  (`:354`, `entrances`). As três contas têm alvos diferentes.
- **Evidência:** [FATO] os três escritores e os alvos distintos estão nas linhas acima. [HIPÓTESE] que isso vire retrabalho
  visível (coluna mexida duas vezes) ou degrau na porta; nada li de log. O javadoc de `aroundTheOpenBuild` diz que quem
  nivela é "o construtor parado", mas a chamada é do Zelador (`GroundKeeper.java:165`): comentário velho (ADR-035 §6).
- **Impacto:** retrabalho de blocos e, se os alvos divergirem, degrau de 1 a 2 blocos em volta da obra até o fim dela.
- **Severidade proposta:** S3
- **Como reproduzir:** GameTest em encosta: abrir obra, rodar `aroundTheOpenBuild` até zerar, depois `GradeWork.apply`; contar
  colunas mexidas nas duas rodadas e a altura final do anel contra a da rua.
- **Invariante violado:** "uma só régua de altura" (Regras 357 e 391 dizem que o plano é a única régua)
- **Quem decide:** autor (qual régua vale em volta da obra aberta: rua, mediana ou porta)
- **Correção proposta:** menor: no plano, usar a altura da rua da planta (`streetLayer`) como âncora da obra aberta, como faz
  `SiteSurroundings.level` (`SiteSurroundings.java:41`); aposentar `aroundTheOpenBuild`.
- **Teste necessário:** GameTest "anel da obra aberta não é mexido duas vezes": falha hoje se a contagem de edições da
  segunda rodada for maior que zero.
- **Já registrado:** novo

### CF-ESP-03 — Obra recusada depois de nivelar (terreno alterado sem obra)

- **Sistemas:** Construtor (`SiteOpening`) × Zelador/terreno
- **Estado compartilhado:** blocos do lote
- **Condições:** `FoundationPreparation.refusal` recusa depois de `LotTerraform.level`, ou a vaga já está ocupada
- **Fluxo:** `clearLightDecor` (`fabric/work/SiteOpening.java:262`) e `LotTerraform.level` (`:267`) escrevem; só depois a
  recusa (`:274`) e a checagem de vaga/`Pending` (`:285-286`); o registro é em `:293`.
- **Evidência:** [FATO] ordem das linhas. Já é VC-BUG-0001. Ligação espacial nova: o terreno alterado fica dentro do plano do
  Zelador na releitura seguinte, que o trata como chão natural comum e pode reler o lote (efeito [HIPÓTESE]).
- **Impacto:** lote aplainado sem casa; o `LotLevel` valida antes, então é raro.
- **Severidade proposta:** S2
- **Como reproduzir:** GameTest com lote que passa no `LotLevel` mas reprova em `FoundationPreparation.refusal`; comparar o
  terreno antes e depois.
- **Invariante violado:** "recusa não escreve no mundo" (a calçada valida tudo antes da primeira escrita, `PathPaving.java:279-296`)
- **Quem decide:** código (defeito)
- **Correção proposta:** mover a validação para antes de `LotTerraform.level`, ou refazer a leitura sem escrever.
- **Teste necessário:** o GameTest acima (ficha Construção §9 confirma que não existe).
- **Já registrado:** VC-BUG-0001

### CF-ESP-04 — Lote aceito sobre rua planejada e ainda não calçada

- **Sistemas:** Ruas (grafo, `PathLinks`, `PlannedPaths`, `RoadNetwork`) × Construções (`BuildSiteScanner`, `LotLevel`)
- **Estado compartilhado:** as colunas da linha do grafo; o chão natural delas
- **Condições:** o grafo traçou uma ligação (Regra 214: "trecho traçado vale até calçar") e a coluna ainda é terra ou grama
- **Fluxo:** (1) `LotLevel` recusa por rua só quando `RoadIndex.isReservedAgainstLots` responde sim
  (`fabric/integration/LotLevel.java:248`); (2) essa função devolve falso logo se o bloco da coluna não é calçamento
  (`fabric/integration/RoadIndex.java:477-479`) e só então consulta a rede publicada (`:480-484`); (3) nenhum arquivo do lote
  consulta `PlannedPaths`, `PathLinks` ou `RoadGraphStore` (grep nos três arquivos de lote: zero ocorrências; esses tipos só
  aparecem em `core/.../PlannedPaths.java`, `fabric/work/PathLinks.java`, `PathPaving.java`, `RoadGraphRefresh.java`);
  (4) `PathProposals.isWanted` só entra em `RoadIndex.isRoadArea` (`:414`), que o lote não usa para recusar.
- **Evidência:** [FATO] a reserva do lote exige bloco já calçado; linha só planejada não reserva nada. Depois que a obra abre,
  `WorldPathTerrain.readBlocked` bloqueia a caixa (`WorldPathTerrain.java:281-287`) e `PathPaving.layStep` recusa
  (`PathPaving.java:258`), que chama `RoadRegionEvents.refused` (`:223`) e a releitura tira a coluna (Regra 295). [HIPÓTESE] a
  frequência: depende de a busca de lote achar a coluna antes de a calçada chegar nela, e de a trava de 10 dias do modo
  `atual` (Regra 225) segurar a linha antiga.
- **Impacto:** a rua que o grafo prometeu é refeita à volta da casa, com trecho calçado cortado ao meio ou ligação desfeita.
- **Severidade proposta:** S3
- **Como reproduzir:** GameTest: publicar uma linha de grafo sobre grama a 10 blocos da rua, rodar `BuildSiteScanner` e ver se
  o lote cai em cima dela.
- **Invariante violado:** Regra 214 (a linha traçada é reservada até calçar) e a reserva de rua da Regra 3
- **Quem decide:** autor (a linha planejada reserva chão contra lote?) e código
- **Correção proposta:** em `isReservedAgainstLots`, aceitar também a coluna em `PathProposals`/rede publicada mesmo sem
  calçamento, quando for linha travada (Regra 390).
- **Teste necessário:** o GameTest acima; hoje o lote é aceito.
- **Já registrado:** novo

### CF-ESP-05 — Obra sobre rua já calçada

- **Sistemas:** Construções × Ruas
- **Estado compartilhado:** colunas de calçada
- **Condições:** coluna com calçamento da colônia, dentro ou fora da rede publicada
- **Fluxo:** dentro da rede, `isReservedAgainstLots` responde sim e o lote é recusado como `ROAD`
  (`RoadIndex.java:480-484`, `LotLevel.java:248-252`); fora da rede (trilha, Regra 282), responde não e o lote pode cobrir.
- **Evidência:** [FALSO POSITIVO] para rua da rede; a exceção da trilha é escolha escrita no javadoc
  (`RoadIndex.java:455-458`: "trilha e caminho fora da rede não seguram chão (Regra 282)").
- **Impacto:** casa sobre trilha solta; `PathTrim` não a devolve ao solo dentro da caixa de construção
  (`PathTrim.java:229`, `insideABuilding`), e `BuildingGaps` só conhece construção `finished` (`BuildingGaps.java:119`), então
  durante a obra aberta a trilha na pegada não é tocada pelo `PathTrim` por outro motivo: a coluna é bloqueada à calçada.
- **Severidade proposta:** S4
- **Como reproduzir:** GameTest com trilha fora da rede sob um lote; ver o lote aceito e a trilha sumir na obra.
- **Invariante violado:** nenhum (regra de produto)
- **Quem decide:** autor (já decidiu, Regra 282)
- **Correção proposta:** nenhuma
- **Teste necessário:** nenhum novo
- **Já registrado:** novo (FP)

### CF-ESP-06 — Calçada × obra aberta, e a janela da obra `Pending`

- **Sistemas:** Ruas (`PathPaving`, `RoadGraphRefresh`) × Construções (`ConstructionResume`, `ConstructionService`)
- **Estado compartilhado:** a caixa da obra; a vaga de obra única
- **Condições:** (a) obra aberta normal; (b) mundo recém-carregado, obra salva ainda `Pending`
- **Fluxo:** (a) `layStep` consulta `terrain.blocked` (`PathPaving.java:258`); `WorldPathTerrain` guarda a obra aberta no
  construtor (`WorldPathTerrain.java:50`) e bloqueia a coluna dentro dela (`:281-287`); (b) `openOf` e `isOpenSite` só olham
  o mapa `projects` (`ConstructionService.java:148-157`; `BlockProtection.java:156-165`), onde a obra salva ainda não está:
  ela entra em `pending` (`ServerLifecycleHandler.java:131`) e só vira projeto em `ConstructionResume.resume` (`:79`), no
  primeiro ciclo da colônia, que roda por último na ordem do tique (`ColonyCycleRunner.java:100-110`).
- **Evidência:** (a) [FALSO POSITIVO], é VC-CONFLICT-0001. (b) [FATO] o mecanismo: durante a janela, a casa pela metade não é
  `isColonyBuilt`, não está em `BUILDINGS` e não entra no plano de alturas nem no `WorldPathTerrain`. A única proteção é
  `LotClearance.overlapsConstructionSite`, que olha `allPending` (`LotClearance.java:122-141`) e vale só para lote novo.
  [HIPÓTESE] que o Zelador ou o calçador atuem nessa janela: `GroundKeeper.register` exige colônia `isActive` e atendida
  (`GroundKeeper.java:62-63`), o mesmo critério do ciclo; a ordem exata entre os dois no primeiro tique não foi medida.
  A coluna pela metade passa em `GroundSmoothing.isGround` se for aterro de terra posto pelo construtor
  (`GroundSmoothing.java:296`).
- **Impacto:** terra de fundação da obra salva cortada ou calçada antes de a obra renascer; o construtor então reencontra o
  mundo mudado e `ConstructionResume` reconstrói do mundo, sem recuperar o que sumiu.
- **Severidade proposta:** S3
- **Como reproduzir:** GameTest: salvar com obra a meio, recarregar, rodar `GroundKeeper.pass` antes de
  `ConstructionResume.resume` e ver se alguma coluna da caixa muda.
- **Invariante violado:** "obra aberta é protegida" (`BlockProtection.java:129-155`)
- **Quem decide:** código (defeito)
- **Correção proposta:** `isOpenSite` e `WorldPathTerrain` aceitarem também `pendingOf`; ou o Zelador esperar a retomada.
- **Teste necessário:** o GameTest acima; falha hoje se houver escrita.
- **Já registrado:** VC-CONFLICT-0001 (a parte FP); a janela `Pending` é nova (ficha Construção §10 só a cita como hipótese)

### CF-ESP-07 — Lote e suavização da obra nova sem guarda da boca da mina

- **Sistemas:** Construções (`BuildSiteScanner`, `LotLevel`, `SiteSmoothing`) × Mineiro (boca, escada, pátio)
- **Estado compartilhado:** o buraco da escada e o pátio de pedra da boca, de raio 6 (`MineYard.java:25`)
- **Condições:** lote de qualquer casa a menos de ~12 blocos da boca (a janela do `SiteSmoothing`, `:30`)
- **Fluxo:** (1) grep de `MineYard`, `MineMouths`, `MineShaft`, `MINE_CLEARANCE`, `MINES` nos arquivos
  `BuildSiteScanner`, `LotLevel`, `LotClearance`, `LotGround`, `RoadIndex`, `SiteSmoothing`, `LotSeeking`: zero ocorrências;
  (2) só a casa do mineiro respeita a folga (`MineHomeSiteSearch.clearOfTheShaft`, `fabric/integration/MineHomeSiteSearch.java:93,103-109`);
  (3) `SiteSmoothing.column` lê a coluna da escada como chão baixo e `levelTo` aterra até `target` (`SiteSmoothing.java:111,
  147`), com `mayDigOut` como única guarda (`:147`), e a mina não é construção (`BuildingRegistry.isColonyInfrastructure`
  não a inclui, `BuildingRegistry.java:118`).
- **Evidência:** [FATO] ausência de qualquer guarda de mina na escolha e na suavização do lote. [HIPÓTESE] que ocorra: as
  ruas respeitam a folga de 8 blocos (`WorldPathTerrain.java:240-246`) e o lote é à beira de rua, o que torna raro um lote a
  menos de 12 blocos da boca, mas não impossível.
- **Impacto:** escada ou pátio aterrados ou cortados na abertura de uma casa; o mineiro perde a entrada (a Regra 356 existe
  justamente para impedir isso no Zelador).
- **Severidade proposta:** S3
- **Como reproduzir:** GameTest: boca de mina pronta, lote com pegada a 10 blocos dela, abrir a obra e conferir as células de
  `MineMouths.stairCells`.
- **Invariante violado:** Regra 356 ("nenhum nivelamento aterra o buraco da escada"), hoje só do Zelador
- **Quem decide:** código (defeito)
- **Correção proposta:** `SiteSmoothing.column` e `LotLevel` recusarem coluna em `MineMouths.isNear` (como
  `GroundSmoothing.refusal:368`).
- **Teste necessário:** o GameTest acima.
- **Já registrado:** novo (parente de VC-CONFLICT-0003)

### CF-ESP-08 — Mineiro × Zelador sobre a mesma superfície

- **Sistemas:** Mineiro (`MineYard`, `MineGate`, `MineSettling`, `WaterMineAccess`, `MineStepDown`) × Zelador (Regras 364 e 356)
- **Estado compartilhado:** superfície em volta da boca; pátio; escada
- **Condições:** Zelador nivela perto da mina
- **Fluxo:** o Zelador recusa `mine_mouth` (`GroundSmoothing.java:368`), exclui 8 blocos em volta da entrada
  (`MINE_GUARD`, `GroundSmoothing.java:44`; usado em `smoothWindow:100-130`) e marca `OUT` no plano (`GradeSurvey.java:314`,
  `nearMine`); a folga é `MINE_CLEARANCE = 3 + 3 + 2 = 8` (`WorldPathTerrain.java:41-42`; `MineShaft.HELIX_SIDE = 3`,
  `STAIR_LANES = 3`), maior que o raio 6 do pátio. A parte de `MineDoorClearing`/`MineStairClearing` é do próprio Zelador.
- **Evidência:** [FALSO POSITIVO] quanto à colisão espacial no caso normal (o Zelador não entra na área do mineiro). O texto
  da Regra 364 não cita a mina (`docs/RULES.md:411`): isso é VC-CONFLICT-0003, lacuna de regra, não colisão de blocos.
  Os escritores do mineiro na superfície seguem sem `EditLedger` (ficha Terreno §6). Os casos em que a guarda some estão em
  CF-ESP-09.
- **Impacto:** nenhum físico; só o texto da regra.
- **Severidade proposta:** S3 (a lacuna de regra)
- **Como reproduzir:** `MinerTerrainGameTest` e `GroundSmoothingGameTest` já exercem parte; falta teste com mina descida.
- **Invariante violado:** Regra 364 diz "só o Zelador e a obra nova"
- **Quem decide:** autor
- **Correção proposta:** escrever a exceção da mina na Regra 364.
- **Teste necessário:** nenhum novo para a colisão
- **Já registrado:** VC-CONFLICT-0003

### CF-ESP-09 — A guarda da boca da mina some na memória (reinício, fusão)

- **Sistemas:** Mineiro × Zelador/Ruas/Lote (`MineMouths`)
- **Estado compartilhado:** `MineMouths.KNOWN`, mapa só em memória por colônia (`MineMouths.java:24`, limpo por `ServerMemory`
  em `:26-28`)
- **Condições:** (a) servidor recém-ligado, antes do arco ou do portão serem relidos; (b) colônia absorvida numa fusão
- **Fluxo:** (1) `nearAny` só vale quando a colônia da chave ainda tem mina (`MineMouths.java:67`); (2) a fusão passa a mina
  para a sobrevivente (`MineRegistry.absorb`, `MineRegistry.java:77-87`, chamado em `ColonyMerge.java:118`) ou a esquece se a
  sobrevivente já tem outra; as bocas continuam guardadas sob o id da absorvida, que já não tem mina, e `isNear` devolve falso;
  (3) quem refaz a lembrança é `MineGates.look/fronts` na varredura do grafo (`MineGates.java:48,65`) e `MineFurnishing`
  (`:77`), e `requestNow` agenda essa varredura (`ColonyMergeTrigger.java:76`).
- **Evidência:** [FATO] para a absorvida cuja mina é esquecida: a boca da superfície e o pátio dela perdem a guarda de todos os
  que usam `MineMouths` (Zelador `GroundSmoothing.java:368`, plano `GradeSurvey`, `WorldPathTerrain`), sem refazer nunca.
  [HIPÓTESE] para os outros casos: a lacuna dura só até a primeira varredura do grafo, e só pesa depois que a mina desceu
  (a entrada do nível atual já está guardada por `MINE_GUARD` em torno de `shaft().entry()`).
- **Impacto:** o nivelamento ou a calçada podem aterrar a escada de uma boca que o mineiro ainda usa.
- **Severidade proposta:** S3
- **Como reproduzir:** GameTest: duas colônias com mina, fundir, e rodar `GroundSmoothing.refusal` na coluna da boca da absorvida.
- **Invariante violado:** Regra 356
- **Quem decide:** código (defeito)
- **Correção proposta:** em `ColonyMerge`/`MineRegistry.absorb`, mover as bocas conhecidas de `from` para `to`; ou guardar a boca
  no `Mine` salvo, e não em memória.
- **Teste necessário:** o GameTest acima; `ColonyMergeTest` hoje só confere a mina (`ColonyMergeTest.java:162-180`).
- **Já registrado:** novo

### CF-ESP-10 — Lenhador × obra aberta (colheita, limpeza do lote, floresta)

- **Sistemas:** Lenhador (`TreeHarvester`, `TreeClearing`, `VillageForest`, `TreeReplanting`) × Construções (`SitePreparation`)
- **Estado compartilhado:** árvores dentro e ao redor da pegada
- **Condições:** árvore tocando a obra aberta; muda plantada perto
- **Fluxo:** (1) a colheita pergunta `TreeShape.mayHarvest` para cada tronco e folha (`TreeHarvester.java:231`), que é
  `BlockProtection.mayBreak` (`TreeShape.java:208-212`), que inclui obra aberta; árvore que toca a obra não é colhida;
  (2) quem limpa as árvores do lote é a preparação da obra (`SitePreparation.java:81`, `clearTrees:109`), antes de BUILDING;
  (3) `VillageForest` recusa chão e quadrado de copa dentro de construção ou obra (`VillageForest.java:254-255,274`);
  `TreeReplanting` também (`:35,125`).
- **Evidência:** [FALSO POSITIVO] três proteções. A causa histórica (tronco de casa colhido, 2026-09-16) está fechada em
  `BlockProtection.isOpenSite`. Resíduo: a obra `Pending` (CF-ESP-06).
- **Impacto:** nenhum observável.
- **Severidade proposta:** S4
- **Como reproduzir:** `TreeHarvester` com tronco dentro da caixa de obra aberta devolve `Plan.nothing()`.
- **Invariante violado:** nenhum
- **Quem decide:** n/a
- **Correção proposta:** nenhuma
- **Teste necessário:** nenhum novo
- **Já registrado:** novo (FP)

### CF-ESP-11 — Fusão de colônias: duas obras abertas sob uma só colônia

- **Sistemas:** Colônia (`ColonyMerge`) × Construções (`ConstructionService`) × Zelador/Ruas (tudo que usa `openOf`)
- **Estado compartilhado:** `ConstructionService.projects` (um mapa único por id de obra, `ConstructionService.java:39`);
  a regra "uma obra aberta por colônia" (`:133-136`)
- **Condições:** as duas colônias que se fundem têm, cada uma, uma obra aberta
- **Fluxo:** (1) `register` lança exceção se a colônia já tem obra aberta (`ConstructionService.java:133-136`); (2) a fusão não
  passa por `register`: `theirProjects.forEach(project -> project.joinColony(to))` (`ColonyMerge.java:105`) troca só o dono;
  (3) `openOf(to)` devolve a primeira em ordem de inserção (`:148-157`, mapa `LinkedHashMap`); a segunda continua aberta e
  só aparece em quem percorre `all()`: `BlockProtection.isOpenSite` (`BlockProtection.java:157`), `LotClearance` (`:110`);
  (4) ficam cegos para ela: `GradeSurvey.structuresOf` (`:268`), `GroundSmoothing.footprintsOf`, `WorldPathTerrain` (`:50`),
  `LotSpacing:36`, `ConstructionPlanner.plan` (`ConstructionPlanner.java:263`), `ConstructionSupplyDispatches:118`;
  (5) o construtor dela segue pela tarefa, por `find(job.projectId)` (`BuilderWork.java:251`); (6) a calçada valida só com
  `mayBuildOver`, que não pergunta por obra aberta (`BlockProtection.java:96-100`; `PathPaving.pave:272-285`), e depende de
  `WorldPathTerrain.blocked` para não pisar na obra, que só enxerga a primeira.
- **Evidência:** [FATO] o desvio da invariante e a cegueira de cada consumidor (linhas acima). O único teste da fusão com obra
  cobre uma obra só (`ColonyMergeTest.java:136-152`). [HIPÓTESE] a frequência: exige duas obras abertas ao mesmo tempo na
  fusão; a fusão ocorre quando duas vilas se tocam (`ColonyMergeTrigger.shouldMerge:112-124`).
- **Impacto:** a segunda obra fica sem material despachado, fora do plano de alturas, e o calçador pode calçar a pegada dela.
- **Severidade proposta:** S2
- **Como reproduzir:** `ColonyMergeTest` com duas obras abertas, uma em cada colônia; conferir `constructions.all()` com 2 abertas
  para o mesmo dono e `openOf` devolvendo só uma.
- **Invariante violado:** "uma só obra aberta por colônia" (`ConstructionService.java:133`)
- **Quem decide:** código (defeito)
- **Correção proposta:** na fusão, se a sobrevivente já tem obra aberta, abandonar a da absorvida pelo caminho de
  `WaitingWork.giveUp`, ou mantê-la como `Pending`.
- **Teste necessário:** o teste acima; falha hoje.
- **Já registrado:** novo

### CF-ESP-12 — Fusão × Ruas: o que a absorvida deixa para trás

- **Sistemas:** Colônia (`ColonyMergeTrigger`) × Ruas (`RoadNetwork.merge`, `RoadGraphStore`, `PathProposals`, `PathLinks`)
- **Estado compartilhado:** índice de ruas em memória, grafo salvo, trava de trecho, rotas, marcas de calçada, propostas
- **Condições:** qualquer fusão
- **Fluxo:** (1) o disparador chama `RoadNetwork.merge` e `RoadGraphRefresh.requestNow` (`ColonyMergeTrigger.java:75-76`);
  (2) `RoadNetwork.merge` junta só as colunas físicas e a rede em memória e apaga as chaves da absorvida em `SweepState`
  (`RoadNetwork.java:161-180`); (3) `RoadGraphStore` guarda grafo, `settled`, rotas e `laid` por colônia
  (`RoadGraphStore.java:30-118`) e nada os move; `laidByAColony` varre todas as colônias (`:118-121`); (4) a obra `Pending`
  da absorvida só passa para a sobrevivente se ela não tem `Pending` (`ColonyMerge.java:107-115`); senão é descartada, e a
  casa a meio fica no mundo sem registro; (5) `ConstructionResume.resume` descarta a salva quando já há obra aberta
  (`ConstructionResume.java:93-101`).
- **Evidência:** [FATO] o que `merge` move e o que não move (linhas acima). [HIPÓTESE] os efeitos: a trava de 10 dias
  (Regra 225) e as rotas do modo `vizinhanca` (Regra 388) da absorvida recomeçam do zero; as propostas de caminho
  (`PathProposals`, indexadas por colônia) da absorvida deixam de reservar. Depois de salvar e recarregar, o grafo e o `laid`
  da absorvida somem (`RoadGraphStore.read` filtra pelas colônias vivas, `:127-146`), e o `PathTrim` deixa de reconhecer o
  caminho que ela calçou (Regra 390, falha para o lado seguro: o caminho fica).
- **Impacto:** retrabalho de grafo e calçada por alguns dias de jogo; casa a meio órfã se as duas têm `Pending`.
- **Severidade proposta:** S3
- **Como reproduzir:** GameTest: duas colônias com grafo e `settled`, fundir, rodar a releitura e comparar `settled` e rotas da
  sobrevivente.
- **Invariante violado:** ADR-007 §4 ("as ruas conhecidas pelos dois lados continuam disponíveis")
- **Quem decide:** código; o prazo de trava é decisão do autor
- **Correção proposta:** estender `RoadNetwork.merge` ao `RoadGraphStore` (`settled`, `routes`, `laid`) e a `PathProposals`.
- **Teste necessário:** o GameTest acima; a fusão não tem teste de grafo (`ColonyMergeTest` não cita `RoadGraph`).
- **Já registrado:** novo

### CF-ESP-13 — Curral × caminho

- **Sistemas:** Pastor (`ShepherdPens`, `PenGateClearance`, `FencedIn`) × Ruas
- **Estado compartilhado:** colunas da cerca e do portão; frente do portão
- **Condições:** curral pronto ao lado da linha do grafo
- **Fluxo:** o curral é obra e depois `Building`: o calçador não pisa na caixa dele (`WorldPathTerrain.java:234,269`); o poste só
  entra em ar (`ShepherdPens.java:477-480`); o portão só muda o próprio bloco (`FencedIn.java:285`, `PenGateClearance.java:53`
  só desliga o braço da cerca); a frente do portão é entrada do grafo (Regra 210) e `DoorClearing` a mantém limpa.
- **Evidência:** [FALSO POSITIVO] por proteção na caixa; leitura parcial dos escritores do pastor (não li `FencedIn` por inteiro).
- **Impacto:** nenhum observado no código.
- **Severidade proposta:** S4
- **Como reproduzir:** GameTest com portão aberto na linha do grafo; conferir que o caminho não o cobre.
- **Invariante violado:** nenhum
- **Quem decide:** n/a
- **Correção proposta:** nenhuma
- **Teste necessário:** nenhum novo
- **Já registrado:** novo (FP)

### CF-ESP-14 — Floresta da vila planta sobre a linha planejada

- **Sistemas:** Lenhador (`VillageForest`, `TreeReplanting`) × Ruas (linha planejada)
- **Estado compartilhado:** colunas da linha do grafo ainda sem calçamento
- **Condições:** marco de população, ou obra esperando madeira (`VillageForest.java:148-163`)
- **Fluxo:** o chão da muda é escolhido por `isNaturalGround`, `mayBreak`, `isColonyBuilt` e `isVillageOriginal`
  (`VillageForest.java:251-256`); a copa, por `hasClearableNaturalCanopy` (`:263-285`). Nenhuma consulta a `RoadNetwork`,
  `PathProposals` ou linha planejada. A calçada derruba a árvore da coluna (Regra 280, `PathPaving.java:152,192`).
- **Evidência:** [FATO] a ausência de consulta de rua; [HIPÓTESE] a frequência, pois a muda nasce nas bordas da vila
  ("at its edges", `:137`).
- **Impacto:** planta e derruba na mesma coluna; árvore que cresce no caminho do pavimentador.
- **Severidade proposta:** S4
- **Como reproduzir:** GameTest com linha planejada e `plantRequestedTrees`.
- **Invariante violado:** Regra 214
- **Quem decide:** código
- **Correção proposta:** recusar chão em `RoadNetwork.of(colonyId)`.
- **Teste necessário:** o GameTest acima.
- **Já registrado:** novo

### CF-ESP-15 — Nivelamento cortando sob construção (Regra 356)

- **Sistemas:** Zelador (`GroundSmoothing.refusal`, `UnderPieceFill`) × Construções prontas e obra aberta
- **Estado compartilhado:** chão sob a casa, até 16 blocos acima da coluna
- **Condições:** corte em coluna sob uma casa em encosta
- **Fluxo:** `refusal` devolve `under_building` se `anythingBuiltInside(low, low + 16)` (`GroundSmoothing.java:375-377`,
  `UNDER_BUILDING_REACH = 16` em `:52`); `UnderPieceFill` aterra o vão sob construção pronta (`UnderPieceFill.java:59,118`).
  A obra aberta não entra em `BUILDINGS`, mas a caixa dela já é `OUT` no plano (`GradeSurvey.java:314`) e a coluna é recusada
  por `isColonyBuilt` (`GroundSmoothing.java:397`).
- **Evidência:** [FALSO POSITIVO] para casa pronta e obra aberta; resíduo na obra `Pending` (CF-ESP-06) e no aterro da
  `UnderPieceFill` sobre vão raso de galeria sob a casa (sem guarda de mina, `UnderPieceFill.java:128-139`, [HIPÓTESE], raro:
  o vão tem de ser ar imediatamente abaixo do piso e menor que 8 blocos).
- **Impacto:** nenhum no caso normal.
- **Severidade proposta:** S4
- **Como reproduzir:** `GroundSmoothingGameTest` já cobre `under_building` (não verificado quais casos).
- **Invariante violado:** nenhum
- **Quem decide:** n/a
- **Correção proposta:** nenhuma
- **Teste necessário:** nenhum novo
- **Já registrado:** novo (FP)

---

## Tabela-resumo

| ID | Sistemas | Status | Severidade | Já registrado |
|---|---|---|---|---|
| CF-ESP-01 | Obra aberta × plano de alturas | FALSO POSITIVO | S4 | novo |
| CF-ESP-02 | Três niveladores no anel da obra | HIPÓTESE (fatos confirmados, efeito não) | S3 | novo |
| CF-ESP-03 | `SiteOpening` nivela e depois recusa | CONFIRMADO | S2 | VC-BUG-0001 |
| CF-ESP-04 | Lote × linha planejada sem calçar | CONFIRMADO no código, frequência HIPÓTESE | S3 | novo |
| CF-ESP-05 | Obra sobre rua calçada | FALSO POSITIVO | S4 | novo |
| CF-ESP-06 | Calçada × obra aberta; janela `Pending` | FALSO POSITIVO (aberta) / HIPÓTESE (`Pending`) | S3 | VC-CONFLICT-0001 (FP); `Pending` novo |
| CF-ESP-07 | Lote e `SiteSmoothing` × boca da mina | HIPÓTESE (ausência de guarda confirmada) | S3 | novo |
| CF-ESP-08 | Mineiro × Zelador na superfície | FALSO POSITIVO (colisão); lacuna de regra confirmada | S3 | VC-CONFLICT-0003 |
| CF-ESP-09 | `MineMouths` some (reinício, fusão) | CONFIRMADO na fusão com 2 minas; HIPÓTESE no resto | S3 | novo |
| CF-ESP-10 | Lenhador × obra aberta | FALSO POSITIVO | S4 | novo |
| CF-ESP-11 | Fusão: duas obras abertas numa colônia | CONFIRMADO (mecanismo), frequência HIPÓTESE | S2 | novo |
| CF-ESP-12 | Fusão × grafo e `Pending` | CONFIRMADO (o que não move), efeito HIPÓTESE | S3 | novo |
| CF-ESP-13 | Curral × caminho | FALSO POSITIVO | S4 | novo |
| CF-ESP-14 | Floresta sobre linha planejada | HIPÓTESE | S4 | novo |
| CF-ESP-15 | Nivelamento sob construção (356) | FALSO POSITIVO | S4 | novo |

## Não verificado

- Frequência real de CF-ESP-04, 07 e 11 (precisa de log de playtest ou GameTest; nada foi rodado).
- A ordem exata, no primeiro tique depois de carregar o mundo, entre `GroundKeeper.pass` e `ConstructionResume.resume` (CF-ESP-06).
- `PathProposals` e `PathLinks` não foram lidos por inteiro; que a fusão não os move vem da leitura de `RoadNetwork.merge`
  e `ColonyMerge.merge`, não de uma busca por chave de colônia.
- `MineFlooding` não existe em `fabric/work` com esse nome (a ficha o cita); os escritores do mineiro foram lidos só em
  `MineSettling:92`, `MineStepDown:379,415`, `WaterMineAccess:127-138`, `MineYard`.
- `FencedIn`, `ShepherdPens` e `MaeClearing` não foram lidos por inteiro.
