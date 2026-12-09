# STATE — 2026-12-08

> Arquivo de estado vivo. **Sobrescreve, não acumula; teto de 150 linhas.** Consulte o [STATE de 13-11, candidatas 0.3.58–0.4.74](docs/archive/technical/Historico-2026-11.md) e os históricos de [outubro](docs/archive/technical/Historico-2026-10.md) e [setembro](docs/archive/technical/Historico-2026-09.md).
>
> **Retomada por outro agente:** comece por `HANDOFF.md`.

## Onde o projeto está
- **Candidata 0.4.186 (mesma branch, sem push).** M1 do jogo da 0.4.184, opção C (ADR-073): o mineiro nunca para. A escada única do topo, diante de água, tenta o desvio seco, veda a nascente e só espera água da vila ou da colônia; enquanto espera, o mineiro cava a ronda de espera e a fila não trava (Regra 421). Sem teto diário de pedra: a meta pede o que cabe nos baús dos mineiros. Toda galeria nova nasce com boca de 3 pistas encostada na passagem, e a escada girada no subsolo fica na mesma entrada (Regra 422). Testes: `MineFluidGameTest` (2 revistos), `MineWaitingRoundGameTest` (2), `MineStairPointsTest`. Sentinela fast `20261209T003702Z` PASS (1.380 GameTests). JAR SHA-256 `F64E08B2…CB2E` instalado. Espera jogo: `VC_MINE_STAIR_SEAL`, `VC_MINE_ROUND depth=wait`, mineiro trabalhando no `time_ledger.py`. Fila: M3, M2, M4, V2.
- **Candidata 0.4.185 (branch `fix/vila-parada-e-grama`, sobre a `codex/mina-segura-04184`, sem push).** Jogo da 0.4.184: a vila parou depois da 1ª hora porque toda busca de lote exigia porta a até 3 blocos de uma rua. Opção B do autor: o lote livre abre a própria rua (Regra 420, ADR-072); sem lote de frente para rua, o mapa aceita o retângulo livre cuja porta chega à rua andando até 32 passos pelo chão, e o ramal sai do grafo. Inclui a grama do jogador preservada na escada da mina (emenda da 334). Testes: `FreeGroundFarTest` (3), `FreeZoneFarLotGameTest` (vermelho sem a passada longe). Sentinela fast `20261208T232759Z` PASS (1.377 GameTests). JAR SHA-256 `E6DB13F3…1520` instalado. Espera jogo: `VC_FREE_MAP ... reach=far`, `FREE_MAP_FAR` no `lot_report.py` e a vila crescendo depois da 1ª hora. Fila do autor: M1, M3, M2, M4, V2 ([TODO](TODO.md)).
- **Candidata 0.4.184, opção C do playtest.** A escada da mina registra o desvio seco de um painel 3 × 3, conserva seus degraus e mantém a rocha que segura água ou lava (ADR-042). Sem passagem segura, a coleta espera até a frente poder avançar. As devoluções agora registram a causa efetiva. Sentinela fast `20261206T165311Z` PASS (1.374 GameTests). A validação no mundo do autor está no [TODO](TODO.md).

- **0.4.183 alpha, acesso da mina e pastores (opção C).** A descida mira o espaço livre acima do apoio que a 0.4.182 passou a proteger. Os formatos das rondas e a escolha de paredes com minério continuam disponíveis. Cada animal fica reservado para um pastor durante a coleta, e a amarração usa poste externo isolado. Um aldeão desceu 72 blocos e voltou pelo grafo depois de três expansões. Sentinela fast `20261206T072216Z` PASS (1.372 GameTests). JAR local instalado no TLauncher, SHA-256 `087644FB…FF37`. O [registro de release](docs/releases/v0.4.183.md) descreve a versão do GitHub. Teste no mundo do autor em [TODO.md](TODO.md).
- **Candidata local 0.4.179, opção C do playtest.** Sobre a 0.4.178, com a limpeza de lotes e as medições preservadas. A casa do lenhador procura espaço para 12 árvores na área seca; casas prontas podem recuperar o bosque vazio. O mineiro espera o ramal ocupado sem devolver a tarefa, e o construtor considera a altura ao trocar de cama. A fila da fornalha pula os pedidos sem insumo livre e soma as entregas parciais (Regras 128, 249, 308, 376 e 409). Sentinela fast 20261205T224058Z PASS, com 1.364 GameTests. O próximo playtest está no TODO.
- **Varredura incremental, partículas e entrada da mina (candidata 0.4.176).** A leitura reaproveita as colunas, agrupa as plantas e filtra a posição antes de conferir o lote. O comando `/vc lotes ligar` mostra o progresso, e a terraplanagem preserva a entrada da mina. Sentinela fast `20261205T074830Z` PASS, com 1.354 GameTests. Aguarda confirmação visual no jogo. Os testes pendentes da casa do mineiro (0.4.175) estão no TODO.
- **Colheita com baú cheio (candidata 0.4.174).** O fazendeiro usa o baú do ofício e os públicos (Regra 143). Sem espaço para todo o rendimento após separar a muda (Regra 7), a planta permanece madura e ele tenta de novo. O `FarmRoundGameTest` reproduziu a perda e confirmou a retomada. Sentinela `20261205T045916Z` PASS (1.350 GameTests). JAR instalado com SHA-256 `C39B99D6…408C`. Aguarda playtest.
- **Margem natural da vila (ADR-063, decisão 4, opção 2).** A geração arredonda a borda em volta das peças, preserva a base de casas e ruas e faz uma rampa submersa até o leito. O teste reproduziu o canto quadrado e os 27 GameTests focados passaram. A candidata local 0.4.173 inclui a segunda mina e o rebanho das candidatas anteriores. Sentinela fast 20261205T023625Z PASS, com 1.349 GameTests. JAR instalado, SHA-256 B71BCE59…FD27. Falta confirmar o visual numa vila recém-gerada.
- **Candidata 0.4.172 instalada, com rebanho, expansão de currais e segunda mina.** A entrega pausa os moradores até fechar a porteira e soltar a guia. Criação e abate usam quatro adultos por espécie e por curral. O segundo curral grande é devido com 20 construções prontas e o terceiro com 40, com mais de 100 blocos dos demais e até 10 de uma casa. Sentinela `20261205T015338Z` PASS com 1.347 de 1.347 GameTests. SHA-256 `A3B4C299…BC4B` igual no build, em `downloads/` e no TLauncher. Falta confirmar o comportamento em um mundo no jogo.
- **Candidata 0.4.171 (`codex/segunda-mina`).** Regra 419: um segundo arco com casa passa pela fila de obra após 26 construções prontas, com piso sólido em toda a abertura. A entrada fica na divisa e o mineiro da casa usa a própria frente. Unitários e testes de propriedades passaram no Sentinela `20261205T005422Z`. A repetição `20261205T010032Z` passou os 1.346 GameTests. JAR SHA-256 `5C42DDE2…A7CC` instalado no TLauncher. Aguardando confirmação no jogo com `VC_SECOND_MINE`, `VC_SECOND_MINE_RESIDENT` e `/vc salvar`.
- **Candidata 0.4.170 (branch `fix/pastor-e-curral`, sobre a `feat/mapa-zonas-livres`; publicada como `v0.4.170-alpha`, PR para a `main` com 0.4.165–0.4.170).** Grupo C, escolhas N1-B1, 4B (raio 8), 8C e 9C. A cerca do curral fica inteira: a obra tira planta e chão natural do lugar da cerca, cerca de curral nunca é riscada sem estar de pé e a ronda do pastor repõe o que falta (Regra 416). A porteira fica fechada no pulo e abre com o pastor dentro, depois de afastar os animais a até 8 blocos; fecha após 5 s sem entrada (Regra 417). O animal preso na corda salta a cada 10 puxadas e, após 3 saltos sem avançar, vai para o lado do pastor (Regra 418). A escada de gelo (nota 9) espera o jogo. Testes: `PenFenceGameTest` (3), `PenGateGameTest` (3), `HerdHopGameTest`. Sentinela `20261204T065327Z` PASS (1.345/1.345 GameTests, mutação 85%). JAR SHA-256 `4E68F245…BE98` instalado (a 0.4.169 ficou `.disabled`). Espera jogo: `VC_PEN_REPAIR`, `VC_PEN_FENCE_GAP`, `VC_PEN_GATE_CLEAR`, `GATE_RETRY`, `VC_HERD_HOP`, nenhum `EXIT` durante a entrega.
- **Candidata 0.4.169 (branch `feat/mapa-zonas-livres`, sobre a `feat/lotes-e-lenhador`, sem push).** Regra 415 (ADR-071, opção B): a busca de lote começa pelo mapa de zonas livres. No jogo da 0.4.167 o quadrado do `/vc lotes` testava lotes em cima do grafo; a busca da beira testou 40.492 lotes e aceitou 2. Agora uma leitura em paralelo marca grafo, construções com folga, peças da vila, água e chão ruim; a busca testa só retângulos livres de frente para rua, e a beira fica de reserva. Testes: `FreeGroundTest` (20), `FreeZoneMapGameTest`. Sentinela `20261204T043101Z` (1.338/1.338 GameTests) e mutação `85%` na repetição. JAR SHA-256 `069B7D3C…A97F` instalado (a 0.4.168, `7500CA4A…5095`, foi instalada antes e ficou `.disabled`). Espera jogo: `VC_FREE_MAP` (livres, `ms=`), buscas `FREE_MAP` no `lot_report.py`, grade ciano em `/vc lotes ligar`.
- **Candidata 0.4.168 (branch `feat/lotes-e-lenhador`, sem push).** Regra 414 (ADR-070, opção C): a casa grande nasce perto das casas da vila. No jogo da 0.4.166 ela nasceu a ~105 blocos, num lote plano; em 18 fundações, 6 passaram de 60 blocos. A busca agora prefere a faixa de distância de 16 anéis mais perto antes do plano e do mato, grava no diário (`BIG_HOUSE`) e escreve `VC_BIGHOUSE_LOT`. Testes: `FoundationLotSearchTest` (2 novos), `BigHouseLevelGameTest`. Espera jogo.
- **Candidata 0.4.167 (branch `feat/lotes-e-lenhador`, sem push).** Regra 413 (ADR-069, opção C): a área da vila contém toda estrutura que nasceu nela. No jogo da 0.4.166 (03-12, 20:55) a primeira medida foi em volta da casa grande, a ~140 blocos do sino, e o sino e a vila do jogo ficaram fora. Agora a medida parte do sino, o arco e o pátio da mina fazem a área crescer e `VC_AREA` confere tudo no fim da fundação. Testes: `VillageMeasureGameTest`, `VillageAreaGameTest` (3), `VillageGrowthTest`. Espera jogo: ler `VC_AREA ... outside=0`.
- **Candidata 0.4.166 (branch `feat/lotes-e-lenhador`, sem push).** Jogo da 0.4.165 (mundo novo, 2 vilas, 3,3 min): a casa do lenhador não nasceu em nenhuma — busca de um ponto só, 8 blocos para dentro, e lote fora da caixa descartado (diário dos lotes). Escolha do autor: lote na borda, até 10 blocos para fora, depois para dentro, nunca no centro nem a menos de 4 blocos das peças da vila (Regra 411, ADR-068). Pedido do mesmo jogo: o arco da mina e a casa do mineiro nascem juntos, de um molde só (`mine_camp`), no mesmo nível e colados (Regra 412, opção 2B). Confirmar num mundo novo.
- **Candidata 0.4.165 (branch `feat/lotes-e-lenhador`, sobre a `main` com 0.4.156–0.4.164, sem push).** Jogo da 0.4.164: a casa do lenhador da Regra 387 nasceu a 82 blocos do centro, junto de uma árvore solta; o autor pediu ver por que lotes perto da vila são recusados. Escolhas "a1 e lenhador, b-a" (ADR-067): diário de lotes e `lot_report.py` (Regra 407), `/vc lotes ligar` (408), casa do lenhador e 12 árvores na fundação (409), lenhador corta o bosque dele primeiro (410); a 387 sai. Para conferir no jogo: **mundo novo** (a 409 só vale na fundação), `VC_LUMBER_HOME`, `/vc lotes ligar` e a seção "Lotes" do `game_report`.
- **Candidata 0.4.164 (branch `fix/casa-do-lenhador`, sobre a `fix/pastor-lenhador-mineiro`, sem push).** Jogo da 0.4.163: a casa do lenhador não surgiu porque a Regra 387 estava só na `wip/k7-casa-do-lenhador`. Opção 3 do autor: a regra entra e `VC_LUMBER_HOME` diz árvore, distância, borda e desfecho. Varredura das branches: só a 387 faltava. Sentinela `20261203T162140Z` PASS. JAR SHA-256 `BAAC4E93…8883`. Falta jogar: a linha `VC_LUMBER_HOME` e a casa na borda do lado da árvore longe.
- **Candidata 0.4.163 (branch `fix/pastor-lenhador-mineiro`, PR #118).** Revisão da regra da ovelha (opção 3, depois C): a copa de árvore acima da porteira não esconde o curral, e `VC_PENS covered_gates=` conta as porteiras sob telhado (Regra 406). O `ShepherdRoundGameTest` força o próprio chão, o que derrubava a CI do PR #118. Sentinela `20261203T142237Z` PASS. JAR SHA-256 `66156FD2…5118`. Falta jogar: currais sob árvore lidos no `VC_PENS`; `covered_gates` acima de 0 só com curral real sob telhado. Escada e boca da mina passaram para 0.4.165 e 0.4.166.
- **Candidata 0.4.162 (mesma branch, publicada como `v0.4.162-alpha`).** Grupo 2 do jogo da 0.4.160, escolhas 4A, 5A e 6C (6C em três versões; esta traz a 6A): pastor com animal na corda segue até o curral de noite (Regra 403), lenhador corta a árvore mais perto dele com a obra pedindo tora (404), mineiro contratado dorme junto da mina e escada diz onde está a água (405). Sentinela `20261203T081448Z` PASS. JAR SHA-256 `50D9FB63…5506`. Falta jogar: pastor sem entrar em casa com animal; lenhador sem idas de 100+ blocos com a obra pedindo tora; `VC_MINE_STAIR_BLOCKED source=`; mineiros na casa do mineiro. Escada e boca da mina passaram para 0.4.164 e 0.4.165.
- **Candidata 0.4.161 (branch `fix/coleira-e-areia`, sobre a `fix/colunas-soltas-de-rua`, sem push).** Grupo 1 do jogo da 0.4.160, opção C: coleira pela área da vila (Regra 399), pedreiro faz areia com terra (400), `VC_HIRED` por contratado (401), mapa de alcance fora do sino (402), tábua de telhado fora da rua (emenda da 398). Falta jogar: fazendeiro e pedreiro sem `VC_LEASH` dentro da vila; `VC_REACH` sem `cells=1`. Na 0.4.160 o jogo confirmou G1, G3 e G4.
- **Candidata 0.4.160 (branch `fix/colunas-soltas-de-rua`, sobre a `fix/porta-dupla-casa-grande`, sem push).** G5 🅰️ do jogo de 12-02: os pedaços soltos de 1 bloco do grafo eram, em 6 de 7, o piso de tábua no meio de casas da vila gerada; o piso coberto deixou de ser rua (Regra 398). Falta jogar: `VC_ROAD_GRAPH` sem os `part:1` no meio das casas. G1–G5 do jogo de 12-02 feitos.
- **Candidata 0.4.159 (branch `fix/porta-dupla-casa-grande`, sobre a `fix/contratacao`, sem push).** G4 🅱️ do jogo de 12-02, com o pedido do autor: a casa grande nova tem porta dupla (cada folha abre para um lado), hall livre atrás dela e os baús do A e do carpinteiro longe da entrada (Regra 397). A casa já de pé não muda. Falta jogar: uma casa grande nova e o aldeão entrando sem travar. G5 na fila.
- **Candidata 0.4.158 (branch `fix/contratacao`, sobre a `fix/degraus-no-save`, sem push).** G3 🅲 do jogo de 12-02: o nitwit não conta para nascimentos e vagas, e `VC_HIRING` mostra o ofício que falta (Regra 396). Falta jogar numa vila nova com nitwit. G4 e G5 na fila.
- **Candidata 0.4.157 (branch `fix/degraus-no-save`, sobre a `fix/centro-no-sino`, sem push).** G2 🅲 do jogo de 12-02: degraus de fuga no save, desvio não termina em telhado e diário da pedra criada (Regra 395). Falta jogar: `VC_STONE_CREATED` e `VC_DETOUR_ROOF_REFUSED` no log, nenhum degrau novo que fique. G3, G4 e G5 na fila.
- **Candidata 0.4.156 (branch `fix/centro-no-sino`, sem push).** G1 🅳 do jogo de 12-02: o centro da vila é o lugar do sino e não muda mais (Regra 393, ADR-066), e o telhado fica fora do mapa de alcance (Regra 394). Falta jogar: `VC_BELL_CENTER` uma vez, nenhum `VC_ROOF_LOOP`. G2 espera escolha; G3, G4 e G5 na fila.
- **Candidata 0.4.155, na `main` (PR #114, merge `582baa45`) e publicada como `v0.4.155-alpha`.** Casas de ofício `majest_` iguais à do mineiro, com quadro do ofício acima da porta (Regra 392). Sentinela `20261127T032921Z`: 1.308/1.308. JAR SHA-256 `9D468C96…73BB` instalado. O CI ganhou 75 minutos e o PIT voltou a 85% (PR #115, `443c1b31`).
- **Candidata 0.4.154 (branch `fix/areia-que-cai`, sem push).** L3 (Regra 391): o plano de alturas é a única régua, e o Zelador nivela ao lado da coluna, uma por passada. Sentinela `20261127T031402Z`: 1.307/1.307. JAR SHA-256 `9571C784…277F` instalado. Próximo: etapa 4 da ADR-065 (um modo só) e os outros trabalhos do chão ainda de longe.
- **Candidata 0.4.153 (branch `fix/areia-que-cai`, sem push).** ADR-065 etapa 2 (Regra 390): Zelador só calça o travado no modo `vizinhanca`; a limpeza só tira o caminho da colônia, depois de 2 dias, com o Zelador ao lado e o diário. Sentinela `20261127T023821Z`: 1.305/1.305. JAR SHA-256 `D8513081…9654` instalado. Próximo: L3 (plano de alturas como única régua) e a etapa 4 da ADR-065 (um modo só).
- **Candidata 0.4.152 (branch `fix/areia-que-cai`, sem push).** Malha de cidade no modo `vizinhanca` (Regra 389, M1 🅲, emenda da ADR-065): ruas nos eixos, ramais retos, nunca linha ao lado, rua cresce pela volta sem lote. Sentinela `20261127T021821Z`: 1.304/1.304. JAR SHA-256 `71C0434E…4368` instalado. Próximo: etapa 2 da ADR-065 (L1, L2).
- **Candidata 0.4.151 (branch `fix/areia-que-cai`, sem push).** ADR-065 etapa 1 (Regra 388): no modo `vizinhanca`, cada ligação do grafo tem traçado e estado, a falha fica guardada com motivo, a fila sai como `queued=` e tudo vai para o save. Sentinela `20261127T010956Z`: 1.304/1.304. JAR SHA-256 `D558BE05…9325` instalado. Próximo: etapa 2 (Zelador só calça travada; limpeza com 2 dias, sem o caminho do jogador, com diário — L1 e L2), depois de jogar no modo `vizinhanca`.
- **Candidata 0.4.150 (branch `fix/areia-que-cai`, sem push).** Do jogo da 0.4.148: ofício travado e `VC_PROFESSION_CHANGE` (383), diário dos blocos do jogador e do mod (384), mudas espaçadas, longe das construções e até 64 do centro (385), caminho da casa do mineiro à mina ligado à linha mais perto até 128 (386). Sentinela `20261126T204416Z`: 1.303/1.303. JAR SHA-256 `062B21B4…CD4D` instalado. Fica para depois: o Zelador um bloco por vez (resto do K3) e a casa do lenhador (K7, na branch `wip/k7-casa-do-lenhador`).
- **Candidata 0.4.149 (branch `fix/areia-que-cai`, sem push).** Do jogo da 0.4.148: coleira sem Zelador, pastor e construtor e sem teletransporte (emenda da 372), areia e cacto sob pedido (381), plantação devida espera e nasce em qualquer lote (emenda da 374), casa do fazendeiro perto da plantação grande (382). Sentinela `20261126T192212Z`: 1.300/1.300. JAR SHA-256 `78A94966…BEC9` instalado. Próximo: K3, K4, K5 e casa do lenhador.
- **Candidata 0.4.148 (branch `fix/areia-que-cai`, sem push).** Regras 377–380 (degrau de fuga some, galho e copa, água do curral, casal de animais e abate só com 6). Sentinela `20261126T154745Z`: 1.299/1.299. Falta: casa do lenhador na borda (J4) e cama nova do construtor (J7), com escolha do autor.
- **Candidata 0.4.147 (branch `fix/areia-que-cai`, sem push).** Do jogo da 0.4.145: obras voltam a sair (Regra 373), curral e plantação grandes primeiro e plantação a cada 10 obras (374), `VC_LOT_REFUSALS` (375), construtor perto da obra (376). Sentinela `20261126T150816Z`: 1.296/1.296. JAR SHA-256 `4DA15F1A…D84A` instalado. J4–J6 na fila.
- **Candidata 0.4.146 (branch `fix/areia-que-cai`, sem push).** Do jogo da 0.4.145: entrada da mina e portas perto dela no grafo e só a porta mais baixa da casa (Regra 371, emenda da 335), coleira de 48 blocos da cama (Regra 372). Sentinela `20261126T144357Z`: 1.295/1.295. JAR SHA-256 `AE94A675…3C9C` instalado. J2, J4–J7 na fila.
- **Candidata 0.4.145 (branch `fix/areia-que-cai`, sem push).** H5, etapa 1 das casas de ofício: a casa grande refeita, andável por dentro (Regra 369), e baú novo que não tira o acesso à cama (370). Sentinela `20261126T050808Z`: 1.291/1.291. JAR SHA-256 `8457CAB5…64BA` instalado. Etapas 2 e 3 (casas `majest_`) esperam o jogo.
- **Candidata 0.4.144 (branch `fix/areia-que-cai`, sem push).** Do jogo da 0.4.143: muda só a céu aberto (Regra 365), nó na frente da porta que olha para fora (366), toda entrada liga ao grafo sem esperar a vez (367), sem vala em volta da obra e covas de 2 enchidas (368). Sentinela `20261126T025138Z`: 1.289/1.289. JAR SHA-256 `078A88B2…0079` instalado. H5 espera escolha.
- **Candidata 0.4.143 (branch `fix/areia-que-cai`, sem push).** A obra nova volta a alisar em volta na abertura (Regra 297). JAR SHA-256 `BB287785…9226` instalado. Sentinela `20261125T233800Z`: 1.285/1.285.
- **Candidata 0.4.142 (branch `fix/areia-que-cai`, sem push).** Do jogo da 0.4.141: composter não é telhado (Regra 362), aterro com o chão do bioma e o Zelador devolve a areia (Regra 363), só o Zelador muda o terreno e só chão natural (Regra 364). Sentinela `fast` `20261125T232035Z`: 1.285/1.285. JAR SHA-256 `709A9613…B926` instalado. Detalhes no [HANDOFF](HANDOFF.md).
- **Candidata 0.4.141 (branch `fix/areia-que-cai`, sem push).** Foto do terreno da vila e relatório do terreno (Regra 361, ADR-064 etapa 1); nada muda no jogo. Sentinela `fast` `20261125T221026Z`: 1.279/1.279. JAR SHA-256 `8FA52E0D…DCED` instalado. Detalhes no [HANDOFF](HANDOFF.md).
- **Candidata 0.4.140 (branch `fix/areia-que-cai`, sem push).** Do jogo da 0.4.139: o Zelador nivela e limpa a porta mesmo calçando (Regra 358), a boca da mina nasce no chão aberto e alcançado a pé (Regra 359), e o nó de entrada fica na frente da porta e no meio do lado da plantação (Regra 360). Sentinela `fast` `20261125T211453Z`: 1.278/1.278. JAR SHA-256 `AE735405…22EB` instalado. E3 (lote no morro) em pesquisa. Detalhes no [HANDOFF](HANDOFF.md).
- **Candidata 0.4.137 (branch `fix/areia-que-cai`, sem push).** Do jogo da 0.4.136 no deserto, G2 🅲: o nivelamento não corta debaixo de construção nem tapa a boca da mina, o pátio não sela a escada, o Zelador limpa porta e escada tapadas e aterra o vão sob a construção da colônia (Regra 356). Sentinela `fast` `20261125T170427Z`: 1.272/1.272. G5 virou a ADR-063: fases 1 e 2 na 0.4.138 (plano lido, `VC_GRADE`), fase 3 na 0.4.139 (o Zelador executa, Regra 357); G1, G3 e G4 na fila. Detalhes no [HANDOFF](HANDOFF.md).
- **Candidatas 0.4.134 a 0.4.136 (PR #111).** Pulo maior na batida seguinte (Regra 171); `VC_HOME_CHEST_STAY` e o teste do baú na borda corrigido; teste da fusão guiado por `WorkTargets`; o pastor que tosquia dentro do cercado não é tirado pelo socorro por até 30 s (Regra 355, `VC_PEN_WORKING`). Sentinela `fast` `20261125T031151Z`: 1.886 unitários, propriedades e 1.266/1.266 GameTests. JAR 0.4.136 instalado, SHA-256 `AC31A265…E74C`. Detalhes no [HANDOFF](HANDOFF.md).
- **Candidata 0.4.133, instalada (Regras 151 e 160).** Resgate de telhado sem queda perigosa e trecho da rede de ruas só sobre chão de rua ou natural, mais o baú na borda do chunk (PR #106). JAR SHA-256 `FAC43A023956DF59C615BD3039DD9281113AAC6D31C2DBE14547682B1AAB3998`. PR #107 mesclado em `codex/piso-curral-grande` (`c76aadc5`); pré-release adiada até os testes instáveis (PenEscape, N05, N26, ChestPlacer na borda, que o PR #108 não estabilizou) ficarem verdes. Aguarda [playtest](docs/technical/Playtest-0.4.122-2026-11-23.md) perto de `338,86,1414`. Detalhes no [HANDOFF](HANDOFF.md).
- **Candidata local 0.4.131.** Obras novas ou retomadas do curral grande moldam o piso de circulação em grama no terreno natural do bioma. Água e canteiros seguem a planta. O item 9 aguarda o [playtest](HANDOFF.md#candidata-local-04131-2026-11-24).
- **Entrega preparada.** O código e os documentos estão na branch `codex/piso-curral-grande`. PR, CI, merge e `v0.4.131-alpha` ainda são etapas de integração; o roteiro está no topo de [`HANDOFF.md`](HANDOFF.md) e a lista viva no topo de [`TODO.md`](TODO.md).
- **Desde a 0.4.130.** Placas externas acompanham as camas atribuídas. Quadros de baús em casas pequenas preferem o centro. Baús residenciais com recibo de colocação podem migrar para uma parede livre. Os itens 7 e 8 aguardam o [playtest](HANDOFF.md#candidata-local-04130-2026-11-24).
- **Candidata local 0.4.129.** O pastor evita portas com animal na guia. Trabalhadores ficam fora de conversas entre aldeões no expediente. Falta confirmar o item 6 no [jogo do deserto](HANDOFF.md#candidata-local-04129-2026-11-24).
- **Grafo na 0.4.128.** A rua Vanilla de arenito entra no grafo desde a primeira leitura. BigHouseMOD e casa do mineiro pedem releitura após a fundação. O [handoff](HANDOFF.md) contém o roteiro do deserto. Os seis currais médios de grama e a prioridade do curral grande vieram da 0.4.127 e seguem em validação no [TODO](TODO.md).
- **Candidata local 0.4.126.** N10 prioriza a porta voltada ao centro com rua transitável no mesmo lote. N14 preserva as vagas de criação de baús quando uma tentativa falha. Os GameTests de moradia e baú passaram. O [roteiro da moradia](docs/technical/Plano-Playtest-0.4.115-2026-11-21.md#n10-e-n14--roteiro-da-moradia) aguarda confirmação em jogo.
- **Candidata local 0.4.125.** O aldeão tenta o pulo padrão antes do maior; colisão horizontal confirmada, encalhe e saída de curral liberam o pulo maior. Os 6 GameTests focados passaram. A candidata anterior de rebanho e telhado segue aguardando [playtest](docs/technical/Playtest-0.4.122-2026-11-23.md).
- **Altura das entradas (N12/N28).** O grafo preserva o piso válido da porta quando há uma rua acima na mesma coluna. Os 17 GameTests focados passaram. A mina e a casa do mineiro aguardam [confirmação em jogo](docs/technical/Plano-Playtest-0.4.115-2026-11-21.md).
- **Jogo da 0.4.118:** [seis notas](docs/technical/Playtest-0.4.118-2026-11-22.md). A 0.4.119 trata a condução lateral de galinha e protege animais abrigados.
  A queda na contagem do curral grande e a atividade do lenhador na obra seguem em investigação. Os demais itens estão no [plano da 0.4.115](docs/technical/Plano-Playtest-0.4.115-2026-11-21.md).
- **Candidata 0.4.122 com N26.** A condução lateral passou localmente e nas duas rodadas do CI de `1a841653`. A primeira falhou na tosquia (N05). A segunda passou a tosquia e falhou na travessia entre redes após fusão de colônias. O [jogo com o JAR anterior](docs/technical/Playtest-0.4.122-2026-11-23.md) registrou três mortes de fazendeiros após resgate de telhado e a entrada do mineiro ainda solta (N28).
- **Qualidade:** nota 5,0/10 pela ISO/IEC 25010 (`docs/audit/2026-11-13-avaliacao-qualidade.md`), com a meta de uma
  1.0 pública. Seis dimensões bloqueiam a 1.0: regras de negócio, save, desempenho, compatibilidade, experiência do
  jogador e publicação.
- **Fase do cronograma:** F0, sinal limpo (documentos nos tetos, instáveis declarados, ferramentas de régua corrigidas).
  Depois vêm F1 (a vila trabalha) e o portão Beta 0.5.0.
- **Modo:** correção por playtest (`CLAUDE.md` §0.2.2).

## Candidatas que esperam jogo

Cada uma tem teste que falha sem ela; nenhuma foi vista em jogo.

| Versão | Regra | O que muda |
|---|---|---|
| 0.4.69 | 263 | o fundidor funde onde está, também com baú em casa da vila original |
| 0.4.70 | 264, 265 | o grafo nunca passa sobre a água (sem ponte); a linha planejada sai da construção erguida depois |
| 0.4.71 | 266 | uma casa do mineiro pronta basta, mesmo com a boca da mina mudada |
| 0.4.72 | 267 | a plantação grande sai em todo bioma com o fazendeiro parado |
| 0.4.73 | 268 | o bosque do lenhador acha o chão em qualquer altura |
| 0.4.74 | 269 | o prazo do pastor cresce com a distância; o animal largado fica amarrado na cerca |
| 0.4.75 | 270 | sem ofício do mod fica fora de toda análise de profissão (tempo, Regra 51, selos, relatórios) |
| 0.4.76 | 271 | a muda do bosque surge (também no deserto), em terra enraizada, declarada no `VC_SUPPLY` |
| 0.4.77 | 272 | o pastor colhe flor no ócio e faz corante; cor sem flor, falha ou demora fazem o corante surgir |
| 0.4.78 | 273 | a vila contrata no máximo um construtor (uma obra aberta por vez), também em mundo salvo |
| 0.4.79 | 274 | o construtor sem trabalho medido conta a obra aberta como trabalho na troca de cama. Sentinela `fast` da 0.4.79 verde de primeira: 1.117 GameTests; JAR instalado |
| 0.4.80 | 275–278 | do jogo da 0.4.75/0.4.79 (taiga): soleira de casa não é curral; alçapão em pé se pula e o caminho o evita; o lenhador só derruba encostado no tronco; água só sem caminho seco (custo 256). Sentinela `fast` PASS |
| 0.4.81 | 279, 280 | solto da fuga de encalhe só quem saiu do lugar; a árvore em cima da coluna do caminho sai de onde o calçador estiver (ramal da mina na mata). Sentinela `fast` PASS |
| 0.4.82 | 281, 282 | todo tronco posto pelo mod sai no log (`VC_LOG_PLACED`, com quem pôs); só a rede do grafo reserva chão contra lote (trilha fora da rede não). Sentinela `fast` PASS |
| 0.4.83 | 283 | o pastor só recolhe animal dentro da caixa da vila (sem a folga de 10 blocos); GameTests do pastor, da tosquia e da taiga sem depender dos vizinhos. 1.127/1.127 três vezes, Sentinela `fast` PASS |
| 0.4.84 | 284 | o animal atravessa o portão do curral amarrado a 2 blocos do destino (`PenTether`); GameTests do mineiro, da vaca solta, do canal de água e dos portões sem depender dos vizinhos. 10/10 baterias verdes, Sentinela `fast` PASS |
| 0.4.85 | 285, 286 | aldeão preso na água vai à margem e, se não sair, pisa no gelo sob o pulo; o mineiro novo dorme na casa junto da mina assim que ela sobe; diagnósticos `loose=` (grafo), `VC_SMOOTH` e `VC_LOT_EDGE` (terreno). Sentinela `fast` PASS; tosquia instável registrada (KF-015) |
| 0.4.86 | 287 | a tora deitada é chão do caminho (a borda da plantação grande fechava o miolo ao fazendeiro); a visão do canteiro vazio mira o lugar da planta. 1.137/1.137, Sentinela `fast` PASS |
| 0.4.88 | 289–294 | escolhas G1–G7 da ADR-056: plantação grande semeada, 2 fazendeiros e semente que surge; tronco inteiro e folha natural quebrada no caminho; grafo na tábua de rua e na frente de toda porta; sem torre de minério e sem ar protegido no alisamento; pátio de pedra na boca da mina; ociosos tiram bloco solto e toco. 1.156/1.156, Sentinela `fast` PASS |
| 0.4.113 | 346, 349–354 | relatório da sessão, travas de estoque, diagnóstico de fazendeiro e pastor, substituição da terracota, iluminação na mina e bosque |
| 0.4.112 | 348 | uma descida por arco: dois níveis sem braço, sem escada girada e sem cavar fora do desenho; pedra com solto em cima fora da escolha |
| 0.4.111 | 347 | o miolo da vila segue a forma das peças: sem chão quadrado, lago e morro entre peças afastadas ficam |
| 0.4.110 | 346 | `/vc salvar`: todas as análises da vila num arquivo só |
| 0.4.109 | 345 | conflito com o jogador: `VC_PLAYER_EDIT`, `VC_PLAYER_UNDO`, `VC_MOD_OVERRIDE` e a reafirmação `VC_PLAYER_INSIST`; `player_report.py` |
| 0.4.108 | 344 | telemetria: tarefa com número, linha do tempo de cada aldeão, balanço dos itens, falhas por item, dia do aldeão e relatório único (`game_report.py`) |
| 0.4.107 | 343 | medida das travas de cru: `VC_KEEP` diária e `stock_report.py` |
| 0.4.106 | 342 | registro de blocos: `VC_BLOCKS` diária e `/vc blocos` |
| 0.4.105 | 341 | o contratado perde o ofício e a roupa Vanilla na hora; conferência a cada ciclo; `VC_VANILLA_JOB` |
| 0.4.104 | 340 | reserva por classe de bloco (cru 256, fabricado 4, vila 12, especial 1), sem a tora guardada; bancada do mod fora da fabricação (ADR-062) |
| 0.4.103 | 339 | o fundidor solta o pedido sem cru em nenhum baú; a oficina barrada pela tora não recebe o mesmo pedido na hora; `VC_TIME_WAIT` |
| 0.4.102 | 338 | a BigHouseMOD nasce na altura das casas da vila (faixa de 8), com a busca partindo do meio delas e indo até 128 |
| 0.4.101 | 337 | na geração, a coluna da peça fixa da vila fica livre acima do piso: nada do morro solto em cima da casa que desce |
| 0.4.100 | 336 | a descida cavada: o mineiro com o alvo da descida no pé ou na rocha cava o degrau de 3 por 3 e desce por ele; piso de pedra no vão de caverna (ADR-061) |
| 0.4.99 | 335 | só a porta do térreo vira entrada do grafo; a porta solta sai no `VC_ROAD_GRAPH` com o chão lido em volta; `VC_KEEPER` no lugar do `VC_GROUND` do Zelador |
| 0.4.98 | 334 | o chão que o jogador cavou ou pôs fica: nivelamento e calçada não mexem na coluna dele (marca no save) |
| 0.4.97 | 332, 333 | ADR-060: o pasto do curral não é roça; sem tarefa de comida, o fazendeiro faz a ronda da roça e, sem nada a fazer, a vila pede a plantação grande |
| 0.4.96 | 330, 331 | ADR-059: o Zelador, dono do chão (sem bancada, nono adulto); só ele calça, devolve ao solo, nivela e tira neve, com `VC_KEEPER` diária; o grafo atravessa o feno e o Zelador o leva |
| 0.4.95 | 327–329 | jogo da 0.4.93 em planície, ADR-058: o curral é um lugar (porteira aberta não o desfaz, animal de dentro não é levado de novo); o pastor larga por 5 min o animal que não alcança; ronda diária com `VC_ROUND` e separação do misto 1× por dia |
| 0.4.94 | 326 | jogo da 0.4.93 em planície: a árvore tirada do caminho ou da obra sai com galho e tronco ligados (carvalho grande deixava tronco) |
| 0.4.93 | 315–325 | simulações de 3 dias da 0.4.92: fazendeiro semeia a terra comum; rua da vila gerada fica; `changes=` no grafo; três modos do grafo (ADR-057, `/vc grafo modo`); porta do jogador é entrada; só se calça aresta estável; terreno da vila inteira por fila (`VC_TERRAIN`); lenhador tira a folha do carvalho baixo; plantação grande arada e semeada inteira pelo molde. 1.197/1.197, Sentinela `fast` PASS |
| 0.4.92 | 313, 314 | jogo da 0.4.91: depois do degrau da porta (escada do encaixe do molde), a entrada e o patamar ficam no chão, com o solo no topo; a BigHouseMOD e a casa do mineiro nascem com caminho rente ao chão na porta. 1.187/1.187 duas vezes, Sentinela `fast` PASS |
| 0.4.91 | 305–312 | jogo da 0.4.90: a entrada da casa e um patamar de 2 em volta nascem no piso; só a aresta inteira de rosa a rosa fica fixa; telhado não é chão do grafo; a fundição para na quantidade pedida e a argila só surge para a obra; o pastor leva o animal ao curral sem prazo; o fazendeiro põe pó de osso em volta (surge sem composteira nem baú acima de 16); o pedreiro mói a areia da obra antes; o mineiro preso cava a subida rumo à borda. 1.184/1.184 duas vezes, Sentinela `fast` PASS |
| 0.4.90 | 299–304 | jogo da 0.4.89: o abate não leva o animal na corda e a corda só solta no portão; a porta sozinha se junta ao caminho e as partes soltas voltam ao rodízio (corrige a 295); a argila aparece na hora pedida; o nó da mina fica sob o arco; a frente da porta nasce no piso dela; casa da vila não fica sem solo. 1.170/1.170 duas vezes, Sentinela `fast` PASS |
| 0.4.89 | 295–298 | jogo da 0.4.88: a coluna recusada pelo calçador bloqueia a busca da ligação e a pedra dentro da colônia vira caminho; as peças da vila nascem no solo suavizado; o chão em volta da obra nova é suavizado numa janela de 12; a fundação só completa 8 adultos e a sobra fica sem ofício (Regra 134 retirada). 1.160/1.160 duas vezes, Sentinela `fast` PASS |
| 0.4.87 | 288 | na geração, a água dentro da vila vira chão com o solo seco do chunk, e a peça fixa sobre água ganha base até o piso (só em mundo novo). 1.139/1.139, Sentinela `fast` PASS |

Da 0.4.54 à 0.4.67 (Regras 243 a 261) também não houve confirmação escrita em jogo; a 0.4.68 trouxe as que o jogo de
12-11 viu funcionar: oito ofícios na fundação, casa do mineiro e mina com arco, patamar com tocha e curral achado.

## 🔴 P0 — a vila não trabalha sozinha (F1)

Nos jogos, a maior parte do expediente é espera, bloqueio ou ócio: 11% de trabalho na 0.4.43; na 0.4.68, fundidor
80% parado e fazendeiro 0%. **Aceite do Beta:** dois playtests seguidos, em dois biomas, com todo ofício abaixo de 40%
parado (espera + bloqueio + ócio + encalhe) e nenhum travado; a meta da 1.0 é a Regra 51 (≤ 15%) em três biomas.

## O que o próximo jogo precisa mostrar

Vila nova com a 0.4.100; os itens 1 a 6 vêm da 0.4.74 e seguem sem medida. Depois de jogar: `time_ledger.py`, `action_report.py`, `cost_ledger.py` e o Spark (§0.4).

| # | Item | Sinal |
|---|---|---|
| 1 | Fundidor (Regra 263) | `SMELTED` no diário dos três; `SMELT_MATERIAL` sai de `RESERVED` |
| 2 | Grafo (Regras 264 e 265) | `python scripts/save_read.py map`: nenhuma linha sobre `~`; nenhum `PAVED bridge` |
| 3 | Fazendeiro (Regra 267) | a plantação grande abre como obra; fazendeiro acima de 0% de trabalho |
| 4 | Bosque (Regra 268) | linhas `near the village at ... (grove N of M)`; lenhador andando menos de 67% |
| 5 | Pastor (Regra 269) | "into the pen"; nenhum animal largado solto |
| 6 | Poste de luz (Regra 261) | `VC_LAMP_POST` quando o construtor fica ocioso (na 0.4.68 nunca ficou) |
| 7 | Terreno (Regra 323) | `VC_TERRAIN`: `levelled` acima de 0 todo dia e `isolated` caindo |
| 8 | Lenhador (Regra 324) | `CLEARED_LEAVES` no diário; nenhum `released` do guarda de 300 tiques |
| 9 | Plantação grande (Regra 325) | a plantação entregue inteira semeada, com as quatro lavouras |

## Instáveis declarados

Medidos e não corrigidos; registro com evidência em `docs/behavioral-tests/known-failures.md`. Um vermelho só deles
na bateria não reprova a entrega, mas tem de ser dito; qualquer outro vermelho reprova.

| Teste | Taxa medida | Registro |
|---|---|---|
| `GroundPickupGameTest.workerCollectsWhileWalkingPast` | 23% das baterias inteiras (histórico local) | KF-011 |
| `PenAccessGameTest.animalsWalkInThroughEachOfTheFourGates` | 12% das baterias inteiras | KF-012 |
| `ShepherdPensGameTest.eachSpeciesGetsItsOwnPen` | 1 em 3 baterias de 13-11 (estourou 40 tiques) | KF-013 |
| `BiomeBlueprintsGameTest.theTaigaLargePenHasSpruceFencesAndTheOakOneStillStands` | 1 em 3 baterias de 13-11 | KF-014 |
| `LumberjackGameTest.theStallGuardReturnsTheTaskAndForgetsTheTree` | caiu no CI da `main` (11 a 13-11) | KF-004 |

## Aberto que não é código

- **Branches locais de outras linhas** (as sessões paralelas): cada uma fecha a própria; não apagar a de outra sessão.
- **Publicação:** declaração de uso de IA, procedência do ícone, das texturas e da `big_house_mod.nbt` (F5).

## Dívida conhecida

- Camada fabric num ciclo só, presa aos serviços estáticos de `VillageColonyMod` (259 arquivos); `fabric/work` com
  250 classes, 146 num ciclo. Não bloqueia a 1.0; está em "Depois da 1.0" na avaliação.
- NullAway só no `core`; `data/save` sem checagem de nulos é o primeiro a cobrir (F2).
- Teto de 500 linhas virou meta: 44 arquivos entre 450 e 500, 5 em exatamente 500.
- `MinerProbe`, `EnduranceReport` e `VillageInventoryObserver` estão em `src/main` só como sonda dos GameTests; mover
  para o conjunto de teste exige separar os unitários que os usam.
- `runGametest` não filtra por teste; use `scripts/gametest_focus.py` e restaure antes de commitar.

## Como avaliar e investigar

- **Avaliação de qualidade:** `docs/audit/2026-11-13-avaliacao-qualidade.md` e os anexos em
  `docs/audit/avaliacao-2026-11-13/`; refaça as notas a cada portão.
- **Sentinela:** `python scripts/test_lab.py fast`, depois `python scripts/sentinel_analysis.py`, com o Minecraft
  fechado; `python scripts/rule_coverage.py` quando mudar regra ou teste. Não rode `./gradlew.bat --stop` com outra
  sessão usando o Gradle.
- **Instrumentar antes de consertar**; montar a linha do tempo antes de declarar impasse; ler o save quando o log não
  basta (`scripts/save_read.py graph` e `map`).

| Ferramenta | Para quê |
|---|---|
| `scripts/time_ledger.py`, `scripts/action_report.py`, `scripts/cost_ledger.py` | Regras 50 e 51, diário de ações, custo do ciclo |
| `scripts/spark_decode.py` | TPS, picos e métodos do mod num perfil do Spark |
| `scripts/save_read.py` | grafo de ruas e blocos do save, sem abrir o jogo |
| `scripts/analyze_village_log.py`, `scripts/verdict.py` | assinaturas no log; veredito por item pendente |
