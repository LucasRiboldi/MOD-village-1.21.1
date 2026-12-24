# STATE — 2026-12-24

> Arquivo de estado vivo. **Teto de 150 linhas.** Comece pelo [HANDOFF.md](HANDOFF.md) e use o [índice de continuidade da 0.4.293](docs/testing/continuidade-0.4.293.md) para localizar métricas, provas e pendências. Consulte os históricos de [novembro](docs/archive/technical/Historico-2026-11.md), [outubro](docs/archive/technical/Historico-2026-10.md) e [setembro](docs/archive/technical/Historico-2026-09.md).

## Onde o projeto está

- **0.4.302, estoque (Regras 432, 433 e 627–630), candidata sem jogo e sem push; última das quatro versões da opção C ([plano](docs/technical/Plano-0.4.299-opcao-C.md)).** Baú de ofício só do ofício, barril de comida, 10 pilhas por item na vila, armazém em corredor e meta de carne. Sentinela `fast` `20261224T163215Z`: 2.290 unitários, 7 testes de propriedades e 1.677 GameTests, sem falha. SHA-256 `d730506a69ae8480202e0bcad8309254b1c60c075bd379b89ff98ee5b701e3ae`. [Registro](docs/releases/v0.4.302.md). Em seguida: jogo das quatro versões num mundo novo. **0.4.301, profissões (Regras 619–626), candidata sem jogo e sem push.** Dois construtores a partir de 40 moradores, árvore cortada de longe, desvio do mineiro, 256 lãs, reservas maiores, ajuda no chão em 30 segundos e vaga só com fila. Sentinela `fast` `20261224T160135Z`: 2.282 unitários, 7 testes de propriedades e 1.667 GameTests, sem falha. SHA-256 `ef443d2973572fbb0b23ee40ccb0ad05f1e0eda34b91dd8da73c81bf040f7866`. [Registro](docs/releases/v0.4.301.md). **0.4.300, terreno e ruas (Regras 611–618, ADR-091), candidata sem jogo e sem push.** Setor por trabalhador, 3 blocos planos em volta das estruturas, rua só de caminho, árvore inteira, obra na altura do plano, porta sem caminho na frente da fila e histórico a cada 5 minutos. Sentinela `fast` `20261224T152733Z`: 2.279 unitários, 7 testes de propriedades e 1.655 GameTests, sem falha. SHA-256 `D3B5A2647B34B91671D1DFE9747A0E4B3CF7E8DE3F2BDC075070DC9DC3F6C743`. [Registro](docs/releases/v0.4.300.md). **0.4.299, mina e sono (Regras 604–610, ADR-091), candidata sem jogo e sem push.** Arco livre, segunda mina a partir do chão do centro, mina que cresce para os lados, bunker seco e com camas, folga até a noite e cama com um dono. Sentinela `fast` `20261224T145421Z`: 2.271 unitários, 7 testes de propriedades e 1.647 GameTests, sem falha. SHA-256 `B47220EDAC1F055D854406D7C2093FFC0A98E9F0226082D493FCA6A3CE8EB7A1`. [Registro](docs/releases/v0.4.299.md). **0.4.298, terreno do centro para fora (Regras 597–603, ADR-063), jogada em 24-12 na taiga, 19 notas** ([auditoria](docs/testing/relatorios/jogo-20261224-0109-04298-auditoria.md)); SHA-256 `E5AD227320FBEC2EB5CAD878167DA851FA9D48C5E33CD0673F6CC4C0C8DACFA7`.
- **0.4.297, patamares entre as casas, tronco sem copa e vez dos lenhadores (Regras 592–596), jogada em 23-12 na taiga, sem push.** Degraus de 2 ou mais perto do centro de 11% para 5%; os dois lenhadores cortam. SHA-256 `AD369829F6CE063FE1AE8938A43523F7FEF285226957787F7A0716A10B475D2F`. [Auditoria](docs/testing/relatorios/jogo-20261223-1944-04297-auditoria.md). **0.4.295, terreno em degraus de 1 (Regras 586–591), jogada em 23-12, sem push.** `walls=0` e a fila de nivelamento de 2.085 para 905 colunas; ruas e vãos ainda ondulados, corrigidos na 0.4.296. SHA-256 `BFB5902F59CE87D8CA270ED6816DD03FA9ADF2110BE348F4500C2DD9BEEB1440`. [Auditoria](docs/testing/relatorios/jogo-20261223-0115-04295-auditoria.md). **0.4.294 alpha, opção C (Regras 532 emendada, 584 e 585), publicada como `v0.4.294-alpha`.** Fornalha da vila sem gasto de carvão, reserva de 16 e comandos de análise só com comandos liberados.
- **0.4.291 a 0.4.293 alpha (Construtor, Lenhador e Pastor), opção B.** Cada um deixa o alvo sem acesso em espera e segue com outro ao alcance, com o mesmo pedido. Falta medir na Savana e na Taiga. [Cobertura](docs/testing/sentinela-local-coverage.md).
- **Candidata anterior 0.4.290, opções B e C da Savana e Taiga.** Histórico de superfície por save, ligado pelo jogador, com comparação após nivelamento (ADR-090). Ampliação da roça segue obra aprovada. Os fazendeiros reservam os pés para adubar. A irrigação recebe contenção onde há apoio e a escada já aberta recebe reparo lateral. Uma ronda de mineração bloqueada volta à verificação. O Sentinela `fast` passou em 1.610 GameTests, unidades e propriedades. Falta repetir nos dois saves. [Cobertura](docs/testing/sentinela-local-coverage.md).
- **Candidata anterior 0.4.289, nove profissões.** 1.604 GameTests e as suítes de unidade e propriedades passaram. A Savana e a Taiga têm linha de base em jogo. A oficina prioriza a camada atual. Fazenda, rua, bosque e curral escolhem alvos mais próximos ou alcançáveis. O diário de ações vive em `<save>/villagecolony/actions/` e a auditoria lê os registros automaticamente. [GameTests do Sentinela](docs/testing/sentinela-local-coverage.md) e [roteiro de comparação dos saves](docs/testing/prompt-auditoria-pos-playtest.md#histórico-por-aldeão-e-ofício).
- **Candidata anterior 0.4.288, opção C (Regra 580, ADR-089).** Água e lava escoam do lado de fora e ficam fora dos espaços internos registrados. A troca de entrada preserva a planta e a saída da mina anterior. O mineiro subiu os 40 degraus do cenário com a tarefa reservada. Os três testes da mina passaram no Sentinela. Um teste da areia do fundidor falhou na bateria geral e passou na repetição focada. Falta repetir no deserto em jogo. [Decisão](docs/decisions/ADR-089-seguranca-na-troca-da-mina.md)
- **Candidata 0.4.287, opção B do jogo da 0.4.286 (Regra 579).** No descanso, o trabalhador tenta novamente e mantém a reserva da cama válida. Sentinela `fast` `20261220T211705Z` passou em unidades, propriedades e 1.593 GameTests. Jogada em quatro biomas, com sono de mineiros e pedreiros observado. A reserva diante de passagem bloqueada segue sem prova em jogo. O deserto registrou tarefas da mina devolvidas em ciclo e água perto do abrigo. A Savana ficou sem amostra. O quinto save registrou um prado nas posições verificadas e nenhuma colônia do mod. [GameTest da cama](docs/testing/relatorios/jogo-20261220-1608-04286-camas.md), [auditoria de biomas](docs/testing/relatorios/jogo-20261220-1945-04287-biomas-auditoria.md) e [histórico dos cinco saves](docs/testing/relatorios/jogo-20261220-1945-04287-cinco-saves.md).
- **0.4.280 a 0.4.286 (Regras 572–578).** O pedreiro repõe seu estoque, a busca de cana e areia vem antes da contingência e o Zelador usa o portão do curral vazio. As cinco suítes do Sentinela da 0.4.286 passaram em duas rodadas, com 1.590 GameTests gerais. O resgate sem cama e `VC_BED_LOST` vêm da 0.4.280. [Playtests do ciclo](TODO.md)
- **Candidatas 0.4.277 a 0.4.279, a causa de cada nota do jogo da 0.4.276 (opção B do autor; Regras 559–571), na `main` pelo PR da `fix/limite-de-corte`.** Cavalo solto, caminho enterrado em paz, nenhuma obra sob o arco (0.4.277). Pedregulho nos níveis onde a pedra conta, volta da caverna à mina, teto fechado (0.4.278). Trabalho só na área ativa, pastor que sai do curral sem alarme, árvore mais perto do lenhador, motivo da espera do Zelador e contagem das ruas (0.4.279). Sentinela `full` `20261219T121653Z` PASS: 1.574 GameTests. JAR `9F0CF941…` instalado, sem jogo.
- **Candidatas 0.4.275 e 0.4.276, o bunker livre e a mina que recolhe tudo (opção B do autor; Regras 557 e 558, ADR-087), na `main` pelo PR da `fix/limite-de-corte`.** A porta fechada é passagem, ninguém põe bloco no bunker nem na frente de porta, e o que entupiu a sala sai (0.4.275). A estrutura do jogo que a mina toca entra no mapa dela, e o mineiro leva tudo aos baús da vila, do gerador de monstros ao carrinho (0.4.276). Sentinela `full` `20261219T053754Z` PASS: 1.563 GameTests. Jogadas em 19-12. [Jogo da 0.4.274](docs/testing/relatorios/jogo-20261219-0101-bunker-e-estruturas.md)
- **Candidata 0.4.274, o nivelamento não abre mais crateras (opção A do autor, só limitar o corte; Regra 556), na `main` pelo PR da `fix/limite-de-corte`.** O plano da vila, o lote da obra e o preparo da obra param na altura do chão em volta. Não enche ravina. Sentinela `full` `20261219T034410Z` PASS: 1.555 GameTests. Jogada em 19-12: sem crateras. [Jogo da 0.4.273](docs/testing/relatorios/jogo-20261218-2349-crateras.md)
- **Candidatas 0.4.269–0.4.273, a causa de cada nota do jogo da 0.4.268 na taiga (opção B do autor; Regras 538–555), na `main` (PR #165).** Estrutura da vila nasce no chão, sem relva, sem água e sem canteiro que prende (0.4.269). Lote só onde se chega a pé (0.4.270). Rua inteira nivelada, cova ao lado da casa enchida, Zelador que termina a volta (0.4.271). Ninguém se afoga sob beirada, mineiro preso só sobe, boca da mina perto, sem emprego do jogo e sem noite na rua (0.4.272). Placa acima da porta com nome brasileiro, tronco sem copa achado de uma vez, lampião pendurado, cana para a estante (0.4.273). Sentinela `full` `20261219T013533Z` PASS: 1.552 GameTests, sem falha (a primeira rodada teve uma queda do cenário do pastor, cujo pedaço do mapa era solto por outro lote; o teste agora o segura). JAR 0.4.273 `935FA926…` instalado; não jogada.
- **0.4.268 alpha, na `main` com as 0.4.258–0.4.267 (PR #163): cada profissão com a sua roupa (opção B do autor; Regra 537, ADR-086).** Camada no cliente por cima da roupa do bioma, com algo na cabeça nos 9 ofícios; o chapéu do bioma some debaixo. Conferida num cliente de produção isolado, com e sem Iris, Sodium e shader ([imagem](docs/research/2026-12-18-visual-das-profissoes.png)). Sentinela `full` `20261218T181658Z` PASS: 1.541 GameTests; mutação do núcleo em 85%, reaproveitada do histórico, sem teste refeito. JAR `71940B0C…` instalado. Espera jogo.
- **Candidatas 0.4.261–0.4.267, as bancadas servem à vila (revisão das bancadas, escolhas do autor de 18-12; Regras 529–536).** Base A: as passivas valem sem o jogador perto e só para a vila; sai o encanto do que o jogador fabrica (0.4.261). Carpinteiro e pedreiro ficam na bancada enquanto se aproximam; o buraco de rua gasta pedregulho (0.4.262). O cortador do pedreiro corta a peça de pedra que a obra espera (0.4.263). O fundidor funde na forja acesa; a fornalha da vila pega carvão do baú (0.4.264). Bosque do lenhador e folha solta; toda plantação e compostagem posta na roça (0.4.265). Animal solto volta ao curral; lã tingida para a obra (0.4.266). Obra apressada a cada 20 s; pedra da mina ao pedreiro (0.4.267). O mineiro B já existia (minério da parede e veio inteiro). Sentinela `full` `20261218T171345Z`: PASS nas 5 suítes, 1.540 GameTests. Na `main` (PR #163).
- **Candidatas 0.4.258–0.4.260, nivelamento mais rápido e mais plano (opção B do autor; Regras 525–528).** O Zelador nivela o que está ao alcance da mão, uma coluna atrás da outra, e larga em 20 s a coluna de que não se aproxima (0.4.258). O chão livre vai ao patamar em volta quando a diferença é de até 2 blocos, e o vão entre estruturas da mesma altura fica reto (0.4.259). A linha `VC_GRADE` conta as portas tapadas, `blocked=` (0.4.260). Sentinela `full` `20261218T145403Z`: unitários, propriedades e 1.527 GameTests sem falha; a mutação caiu duas vezes numa quebra da JVM (C2 em `RoadSimplify::inFullSquare`, código da 0.4.256). Opção C do autor: o PIT roda só com o C1 (`build.gradle`), sem a lista de exclusões; rodada completa em 483 s (496 s antes), 4.961 de 5.810 mutantes mortos. Sentinela `full` `20261218T154024Z`: PASS nas 5 suítes. Na `main` (PR #163).
- **Candidatas 0.4.253–0.4.257, correções do jogo da 0.4.252 na taiga e no deserto (opção B do autor; Regras 519–524).** Casa de ofício só em chão seco; o A* das ruas poda a chegada vencida e volta ao custo da 0.4.251; a limpeza da escada da mina não gasta a vez do Zelador trocar caminho; a rede de ruas fica simples (canto da imagem de 7 para 2 nós) e amarela; o lenhador limpa o centro da vila (20 blocos). [Auditoria](docs/testing/relatorios/jogo-20261218-taiga-deserto-auditoria.md). Sentinela `full` `20261218T123630Z`: 1.523 GameTests, sem falha. Pendente: por que a ilha do deserto recusa lotes (falta o print do `/vc lotes`). Na `main` (PR #162).
- **Candidata 0.4.252, grafo sem ponto único de falha (opção B da [avaliação do grafo](docs/audit/2026-12-17-avaliacao-grafo.md); Regras 516–518).** A rua não nasce numa ilha ao lado do centro; a fila de ligações dobra quando há entrada esperando; o A* guarda a direção, e a rua principal tenta a reta exata primeiro. Linha nova `VC_COST_ROADS`. Sentinela `full` `20261218T015834Z`: 1.520 GameTests, sem falha. Na `main` (PR #162).
- **Candidata 0.4.251, o centro a pé sai do telhado do sino (escolha B do autor; Regra 515).** No jogo da 0.4.250 na taiga o sino ficava sob o telhado de um poço, a rua e o alcance nasceram em cima dele e o grafo ficou vazio. Agora partem do chão livre mais perto do sino, nas 16 peças de centro Vanilla. Na `main` (PR #162).
- **Candidata 0.4.250, caminho sem o grafo por cima vira relva, ou arenito no deserto (pedido do autor; Regra 514, ADR-083).** Só o Zelador troca. O da vila gerada sai logo, o da colônia espera dois dias. Sentinela `full` `20261217T123933Z`: 1.519 GameTests, sem falha. A 0.4.249 está na `main` (PR #160).
- **Candidata 0.4.249, correções do jogo da 0.4.248 (opção C do autor; ADR-085, Regras 502–513).** Porta livre, arco sem folhas e troncos que sobravam; casa do ofício reservada; bunker no primeiro salão; rua sem lomba e ligada ao arco; o lenhador limpa a vila sem pedido e derruba o lote antes da obra; o aldeão segue o caminho inteiro até a cama; o log diz qual pedido travava o ofício. A causa do pedreiro parado espera o jogo. Sentinela `fast` `20261217T065147Z`: unitários e 1.518 GameTests, sem falha.
- **Candidata 0.4.248, ninguém da colônia interage com outro aldeão no expediente (opção C do autor; ADR-084, Regra 501).** A regra de jogo `villageColonyWorkFocus` desliga a trava. Sentinela `fast` `20261217T010138Z`: unitários e 1.505 GameTests, sem falha. A rodada anterior teve uma queda antiga da fundação, sem relação com a trava (`TODO.md`).
- **0.4.246 e 0.4.247 alpha:** o clérigo cura quem está perto (Regra 499); o golem de ferro pula 2 blocos e sai da água com gelo (Regra 500). Não jogadas.
- **Candidata 0.4.245, correções do jogo da 0.4.244 (opção B do autor; ADR-083, Regras 488–498).** O nivelamento não soterra ninguém; as duas minas abrem e cada arco tem mineiro; a rua do grafo fica reta e a vila grande é nivelada; o caminho fora da linha vira solo do bioma; a fazenda grande tem composteira, duas tochas e quatro lavouras; a tora do armazém é usada e o tronco pendurado cai. Sentinela `fast` `20261216T130349Z`: unitários e 1.494 GameTests, sem falha.
- **Candidata 0.4.244, oficinas sem espera (P4, opção C do autor; ADR-082, Regras 483–487).** O artesão esperava em geral um ciclo inteiro para começar o pedido. Agora começa na hora, o pedido sem material não segura a fila, cada artesão tem o seu pedido e a tora não é serrada à toa. A medição de demanda mudou. Sentinela `fast` `20261216T024648Z`: unitários e 1.483 GameTests, sem falha. Depois dele só mudaram um import repetido e o teste do marcador, conferidos com `gradlew.bat build` e seis rodadas focadas. Conferir em mundo novo, nesta versão: ócio de carpinteiro, pedreiro e fundidor, espaço dos baús e estoque de ferro.
- **0.4.243 alpha, publicada em 14-12.** Jogada em 14-12 (01:38, planície nevada, uma nota) e em 15-12 (00:24), sem auditoria completa. O Marcador de Entrada da Vila liga um piso do jogador ao grafo por até 32 passos secos. O ramal perde a ligação com piso interrompido ou água sob o tabuleiro. Inclui bosque e construção da 0.4.242. Sentinela local aprovou 2.030 unitários, 4 testes de propriedades e os 1.473 GameTests na repetição. [Registro da entrega](docs/releases/v0.4.243.md)
- **Candidata 0.4.239 auditada no deserto.** Chegada à boca, descida a Y=53, uma subida normal e depósito direto de 17 carvões confirmados. Uma volta exigiu resgate e a mina terminou sem patamar. A rua segue fisicamente desconectada do arco. O log atribuiu o baú do mineiro também ao Zelador. [Auditoria da mina](docs/testing/relatorios/jogo-20261213-185544-mina.md).
- **Incluído da 0.4.237, terreno e fazenda.** [Cinco biomas auditados](docs/testing/relatorios/jogo-20261213-144121-5-biomas-auditoria.md). A Savana ficou sem grafo publicado. Os outros quatro mundos registraram quatro pontas no plano. Conferir a ligação física, a seleção de ressaltos e a sequência de colheita, depósito e plantio dos frutos. A Nevada ficou sem patamar de mina.
- **Histórico da série 0.4.209–0.4.230.** A 0.4.230 foi publicada em 11-12. Consulte o [histórico de dezembro](docs/archive/technical/Historico-2026-12.md) e o [CHANGELOG](CHANGELOG.md).
- **Último playtest auditado:** 0.4.279 em 19-12, dois mundos (deserto e taiga): Regras 560 a 562, 564 e 567 a 571 confirmadas; cinco causas principais achadas; o autor escolheu a opção C. [Causas](docs/testing/relatorios/jogo-20261219-1320-causas.md)
- **Em curso:** o plano da opção C do autor (19-12), versões 0.4.280 a 0.4.286. Itens 1 a 6 implementados. Ficam pendentes o programa das profissões travadas e a mina circular da ADR-079 (Regra 466 e etapa 4). [Plano](docs/technical/Plano-0.4.280-opcao-C.md) e [ADR-088](docs/decisions/ADR-088-guarda-unica-de-travamento.md)

## Candidatas anteriores que esperam jogo

| Versão | Regra | O que muda |
|---|---|---|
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

Nos jogos, a maior parte do expediente é espera, bloqueio ou ócio: 11% de trabalho na 0.4.43; na 0.4.68, fundidor 80% parado e fazendeiro 0%. **Aceite do Beta:** dois playtests seguidos, em dois biomas, com todo ofício abaixo de 40% parado (espera + bloqueio + ócio + encalhe) e nenhum travado; a meta da 1.0 é a Regra 51 (≤ 15%) em três biomas.

**F1a (#121), em revisão.** `VC_TIME v2` separa os oito estados do expediente. `time_ledger.py` e `game_report.py` aplicam a Regra 51 da DEC-103/103a e mostram o tempo sem demanda. Falta medir a linha de base no playtest do autor.

## O que o próximo jogo precisa mostrar

Mundo novo com a 0.4.230. Depois de jogar: `game_report.py`, `time_ledger.py`, `action_report.py`, `cost_ledger.py`, `stock_report.py` (§0.4 do `CLAUDE.md`).

| # | Item | Sinal |
|---|---|---|
| 1 | Mina sem luz dentro (Regra 467) | nenhum bloco de luz no volume da mina; mineiro sem `got no closer` |
| 2 | Escadaria a pé (0.4.227) | o mineiro vai da boca ao salão e volta, sem `dug way down` |
| 3 | Cru da obra (Regras 469 e 470) | menos `SET_ASIDE no material` de pedregulho e tora; `CRAFTED cobble for the build` |
| 4 | Base da obra (Regra 471) | nenhuma `refused: the base` em obra já começada; casa do deserto termina sem peças surgidas |
| 5 | Casa do ofício (Regra 472) | `VC_TRADE_HOME ... starts in the home` para MINER e LUMBERJACK |
| 6 | Bosque (Regras 473 e 474) | `17 of 17 grove trees`; `VC_GROVE_SAPLING` no dia 7, 14... |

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

- **Avaliação de qualidade:** `docs/audit/2026-11-13-avaliacao-qualidade.md` e os anexos em `docs/audit/avaliacao-2026-11-13/`; refaça as notas a cada portão.
- **Sentinela:** `python scripts/test_lab.py fast`, depois `python scripts/sentinel_analysis.py`, com o Minecraft fechado; `python scripts/rule_coverage.py` quando mudar regra ou teste. Não rode `./gradlew.bat --stop` com outra
  sessão usando o Gradle.
- **Instrumentar antes de consertar**; montar a linha do tempo antes de declarar impasse; ler o save quando o log não
  basta (`scripts/save_read.py graph` e `map`).

| Ferramenta | Para quê |
|---|---|
| `scripts/time_ledger.py`, `scripts/action_report.py`, `scripts/cost_ledger.py` | Regras 50 e 51, diário de ações, custo do ciclo |
| `scripts/spark_decode.py` | TPS, picos e métodos do mod num perfil do Spark |
| `scripts/save_read.py` | grafo de ruas e blocos do save, sem abrir o jogo |
| `scripts/analyze_village_log.py`, `scripts/verdict.py` | assinaturas no log; veredito por item pendente |
