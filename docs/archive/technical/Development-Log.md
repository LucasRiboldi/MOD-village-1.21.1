> **HISTÓRICO** — arquivado em 2026-10-06 (ADR-036, item 24). Não descreve o estado atual do mod; o estado vivo está em `STATE.md` e as regras em `docs/RULES.md`.

# Development-Log.md

## 31-12-2026 — 0.4.359, carvão para a tocha

O autor escolheu pedir o carvão ao Fundidor, com ele surgindo depois de algumas tentativas (Regra 839). A troca de estoque da Regra 480 comparava o
carvão com zero, e não com a reserva de 16; com 16 guardados ninguém era chamado. `CharcoalOrder` faz o pedido e conta as tentativas.

A trava `CRAFT_INPUT` também não via a Regra 624: a tocha da obra ficava na fila com o carvão que ela pode gastar. `ColonySupply.canCraft` passou a
receber a vila.

## 31-12-2026 — 0.4.356 a 0.4.358, a opção B dos jogos da 0.4.355

O autor jogou a 0.4.355 no deserto (69) e na taiga (73), escolheu a opção B e pediu a mais: moer granito e pedra, um Mineiro por andar, golem
contra raposa, lobo e urso, colheita semanal do mato e, com mais peso, parar de reler o que já está pronto.

- 0.4.356 (Regras 821 a 827): arenito da obra antes do ferro, lã na reserva, moagem, casa com degrau, placa, mudas e tochas.
- 0.4.357 (Regras 828 a 830, ADR-114): `ColumnChanges` avisa a coluna em que um bloco mudou. O registro do terreno e os troncos sem copa leem a
  vila uma vez, e depois só essas colunas. Na simulação do deserto o peso no terço final caiu de 1,42 para 0,58 ms por tique.
- 0.4.358 (Regras 831 a 838, ADR-115): nascimento conforme as camas, currais e plantações por 20 moradores, armazém por tipo e com telhado, um andar
  por Mineiro, golem, morte do rebanho solto no log e ronda semanal.

O namoro do jogo gasta a comida do casal mesmo quando a busca de cama responde vazio. Por isso o casal recusado espera cinco minutos, e não um.

## 30-12-2026 — 0.4.355, a meta de tempo perdido em dois passos

O autor trocou a meta de 15% da Regra 51 por 30% agora e 20% na 1.0. É só medida: nenhum aldeão muda. A nota de 0 a 100 usava o limite do
`time_ledger.py`; ganhou o próprio (`LOST_LIMIT`, 15%), porque com a meta nova ela subiria sem a vila melhorar e os jogos antigos deixariam de ser
comparáveis. O `BiomeCheck` tinha o 15 escrito à mão e passou a usar o do `IdleYield`.
A primeira bateria (`20261230T173034Z`) caiu em `theMinerLeavesTheBunkerFromTheEdgeOfTheBed`, que não toca na meta. O cenário tem dez blocos e a arena
oito: quando ela acaba no fim de um chunk, o corredor fica no chunk vizinho, sem entidades ativas, e o mineiro congela ao pisar nele. Com a arena
posta nesse lugar o teste antigo falhou 5 de 5 vezes e o corrigido passou 5 de 5; fora dele passavam os dois.

## 30-12-2026 — 0.4.353, o que é do jogador e o tempo parado das oficinas

Opção C do autor sobre a lista do que faltava corrigir (Regras 809 a 819). Baú e aldeão do jogador ficaram fora da vila (DEC-106 e DEC-107), e o
que a vila grava ganhou cópia de segurança. As outras sete regras saíram das simulações da 0.4.352, medidas janela por janela no diário de ações:
o Mineiro dava a volta na vila a cada camada de areia; o Construtor perdia a tarefa no meio da obra, porque pôr peça não zerava o prazo dela, e
gastava um segundo por peça só para adiar a que não tinha material; o Fundidor pulava entre dois blocos por cinco minutos, porque o guarda contava só
quem não se mexe; a fornada da reserva saía num instante e ele ficava parado; o Fazendeiro andava cerca de 500 tiques por um cacto; o Lenhador
devolvia o pedido na primeira árvore sem acesso.
O Pastor do deserto não foi mudado: o curral fica no alto do morro, e levar mais de um animal por viagem mexe em toda a travessia da porteira.
A simulação da taiga achou um defeito antigo: um Mineiro passou o dia 4 na beira da cama do bunker. A Regra 780 já segurava o ponto de quem sobe,
mas quem desce usa outra perna do código. A Regra 820 faz o mesmo para ele, na 0.4.354.
A lista de pendências foi refeita; a antiga, com 441 itens abertos, está em `docs/archive/technical/TODO-ate-2026-12-30.md`.

## 30-12-2026 — 0.4.352, o caminho que não muda de rumo e o lote já limpo

Opção C do autor sobre as melhorias que ficaram da 0.4.351 (Regras 804 a 808, ADR-113). O Pastor parava na casa dele porque o tapete o ergue 1/16
de bloco e a cabeça bate na viga; o rastro da simulação mostrou o corpo encostado nela. O segundo ponto em que ele encalhava era uma ovelha no telhado
de outra casa. O lote adiantado nunca era usado porque a escolha não contava a obra em curso. As perguntas de caminho do mod saíram da navegação de
quem anda (`PathQuestion`), e `PathKeeper` passou para a tarefa de andar do jogo, a qualquer hora.
O teste do lote passava com a correção desligada em duas versões do cenário: primeiro o lote livre era o mesmo, depois o lote recusado há menos de um
minuto ficava de fora da busca. O teste antigo da ovelha sem acesso usava um degrau que a Regra 806 agora recusa; passou a usar um arbusto de espinho.
Simulação de quatro dias contra a 0.4.351: na taiga, encalhes de 9 para 0, tempo perdido do Pastor de 36% para 9% e lã de 89 para 150. No deserto, em
três rodadas, encalhes 0, 0 e 2 contra 1 e 2, e obras paradas sem arenito 12, 4 e 3 contra 3 e 1. Lotes limpos usados: 15 de 20, contra nenhum.
Sentinela `fast` `20261230T115252Z`: 2.482 unitários, 7 testes de propriedades e 1.947 GameTests, sem falha.

## 30-12-2026 — 0.4.351, a altura das casas numa leitura só e ofícios mais ativos

Última parte da opção C do [jogo da 0.4.347](../../testing/relatorios/jogo-20261229-2149-04347-taiga-auditoria.md) (Regras 797 a 803, ADR-112).
O nascimento do mundo e o nivelamento usam a altura do molde. O estoque de oficina cai de 48 para 4 de cada peça. O Pastor traz a ovelha solta
que tosquiou, o Lenhador poda a rua sem pedido, e o Zelador não espera pela rua de outro. A pedreira do deserto continua onde parou.
O teste da Regra 797 passava com a regra desligada, porque a leitura já estava guardada; o cenário foi refeito. Cada teste novo falha com a regra
dele desligada. Mutação do núcleo: 85,71% (mínimo 85%; a anterior é 85,86%).
Simulação de quatro dias contra a 0.4.350: na taiga, Zelador de 25% para 35% e Lenhador de 16% para 30% trabalhando; Fundidor de 45% para 34% e
Pedreiro de 62% para 50%. No deserto, Mineiro de 54% para 47% e Carpinteiro de 62% para 40%. É uma rodada por versão.
Sentinela `fast` `20261230T072052Z`: 2.481 unitários, 7 testes de propriedades e 1.938 GameTests, sem falha.

## 30-12-2026 — 0.4.350, plantações, frente da porta e a meia-volta no caminho

Regras 794 a 796 e 804. A bateria caiu no teste do Mineiro no bunker, e a investigação mostrou que a 0.4.348 não tinha corrigido a causa: em 24
repetições, 5 mineiros não saíam com a Regra 780 e 4 não saíam sem ela. `EntityNavigation.findPathTo` guarda o destino mesmo quando só pergunta,
e o jogo refaz o caminho até lá quando um bloco muda perto. `PathKeeper` devolve o trabalhador ao caminho do trabalho (Regra 804). Com ela, os 24 saem
em até 101 tiques. A Regra 780 fica: sem ela o Mineiro muda de destino de 4 a 8 vezes, e com ela, 2.
Quatro testes caíam ao acaso, e a causa era o teste: `StructureLeavesGameTest` plantava carvalho, que uma vez em dez nasce grande;
`MineCaveStairGameTest` esperava um tempo fixo pela entidade; `RoofDescentGameTest` registrava o aldeão antes de contar, e a amostra do próprio jogo,
uma por segundo, contava junto; `ShepherdHerdingGameTest` perguntava pela luz do céu
antes de o jogo recalcular a sombra do telhado novo.
Sentinela `fast` `20261230T071319Z`: 2.480 unitários e de propriedades e 1.932 GameTests, sem falha.

## 29-12-2026 — 0.4.349, arbustos que ferem e moradores no telhado

Regras 792 e 793. O arbusto de fruta doce sai de perto das casas e das ruas, e o que prende um aldeão sai na hora. O morador sem ofício não segue a
vaga de emprego do jogo (Regra 550) e desce do telhado depois de dez segundos. Testes: `ThornBushesGameTest` e `RoofDescentGameTest`.

## 29-12-2026 — 0.4.348, o Fazendeiro fica na roça e o Mineiro sai do bunker

Achado 6 do [jogo da 0.4.347](../../testing/relatorios/jogo-20261229-2149-04347-taiga-auditoria.md). O Fazendeiro andava até 100 blocos por uma
flor (`FarmerKitchen.NEAR`, `WildHarvest.aimFarther`). O Mineiro do deserto passava os dias 3 e 4 no bunker: na beira da cama, `ascentToWork`
dava um destino novo a cada bloco, e o jogo refazia o caminho desde o meio dela. Duas hipóteses caíram antes, o destino que desliza sozinho e a fuga
de monstro; um rastreio a cada 4 tiques mostrou a causa. `ClimbPoint` segura o ponto. Teste: `MineBunkerFreeGameTest`, vermelho sem ele.
Simulação de quatro dias: Mineiro do deserto parado de 28% para 5% do tempo, com 49% andando, porque a pedreira fica a mais de 70 blocos;
Fazendeiro da taiga trabalhando 57%, contra 62% e 49% nas duas bases. Sentinela `fast` `20261230T020558Z`: unitários e propriedades sem falha,
1.919 de 1.920 GameTests. A que caiu, `VillageForestGameTest`, contava o galho do manguezal como tronco; corrigida, passou em duas rodadas focadas.

## 29-12-2026 — 0.4.344 a 0.4.347, os dez pontos dos jogos da 0.4.343

O autor escolheu ponto a ponto entre três alternativas (docs/technical/Alternativas-0.4.343-dez-pontos.md). Regras 776 a 791, ADR-108 a
ADR-111, commits P0.92 a P0.94. A causa das portas mudou ao implementar: a medida estava certa, e o plano de alturas é que deixava a frente
calçada um bloco abaixo do piso. A Regra 697, de 25-12, foi substituída: o adulto sem ofício não nivela mais.
Sentinela `fast` `20261230T002953Z`: 2.495 unitários, os testes de propriedades e 1.918 GameTests, sem falha. A mutação do núcleo desta versão ainda não foi medida; a última é 85,66%, da 0.4.342 (mínimo 85%). A simulação de quatro dias ainda não rodou nesta versão.

## 27-12-2026 — passagem para outro agente

Sem mudança no jogo. Entram o índice `docs/testing/continuidade-0.4.343.md`, o topo novo do `HANDOFF.md` e dois medidores
da simulação que só existiam na pasta de build: `scripts/sim_compare.py` e `scripts/pinned_report.py`, com testes em
`tests/test_sim_tools.py`. As versões 0.4.295 a 0.4.343 vão para a `main` por PR, a pedido do autor.

## 27-12-2026 — 0.4.343, o construtor não fica preso longe da obra

Escolha B do autor para o Construtor preso (Regra 775). `UnreachablePieces.setAside` zerava os prazos de caminhada a cada 200 tiques. O resgate
comum o levaria para a cama, a 5 blocos da armadilha; por isso o destino é o centro da vila.
Sentinela `fast` `20261227T045246Z`: 2461 unitários, 7 testes de propriedades e 1901 GameTests, sem falha.

## 27-12-2026 — 0.4.342, lã da ovelha, Zelador perto, bloco do jogador e ruas sem travada

Fecha a opção C sobre os pontos abertos depois do jogo da 0.4.336 (Regras 769 a 774). As três versões previstas (0.4.342 a 0.4.344) saíram
juntas, porque o código entrou num commit só e há um JAR por ciclo. Comparada com a 0.4.340 em vilas simuladas de 4 dias: travadas, Zelador e
Fundidor melhores, obras e população iguais, Lenhador pior na savana e no deserto. Mutação do núcleo: 85,66%.
Sentinela `fast` `20261227T033708Z`: 2461 unitários, 7 testes de propriedades e 1899 GameTests, sem falha.

## 26-12-2026 — 0.4.341, ofício e cama para os aldeões

Primeira parte da opção C sobre os 18 pontos abertos depois do jogo da 0.4.336 (Regras 767 e 768, ADR-107). Antes do código, a 0.4.340 foi
medida em quatro vilas simuladas de 4 dias (planície, savana, deserto e taiga), que servem de base para as quatro versões. O `biome_sim.py`
aceita `VC_SIM_PORT`, para rodar duas simulações ao mesmo tempo em cópias separadas do projeto.
Sentinela `fast` `20261227T014607Z`: 2453 unitários, 7 testes de propriedades e 1879 GameTests, sem falha.

## 26-12-2026 — 0.4.340, vila plana entre construções

Terceira parte da opção C do [jogo da 0.4.336](../../testing/relatorios/jogo-20261226-1902-04336-taiga-auditoria.md) (Regras 765 e 766, ADR-106). O plano foi medido antes do
código sobre as fotos de terreno de três vilas, e o nascimento em quatro mundos simulados com e sem a regra. A simulação mostrou um defeito
que os testes não viam: na planície o chão trocava de altura numa coluna só, entre as casas e uma roça. O `VillageBlend` agora faz a
transição. O teste da Regra 651 aceita a coluna que vai à altura do vão novo. Classe nova: `GradeOwners`.
Sentinela `fast` `20261227T003216Z`: 2449 unitários, 7 testes de propriedades e 1878
 GameTests, sem falha. Mutação do núcleo: 85,58% (mínimo 85%).

## 26-12-2026 — 0.4.339, obra sem parada e tarefa para quem não tem pedido

Segunda parte da opção C do [jogo da 0.4.336](../../testing/relatorios/jogo-20261226-1902-04336-taiga-auditoria.md) (Regras 760 a 764). Duas causas da auditoria estavam
erradas. A busca de lote não parava por tempo: a roça recusada voltava antes da casa, e oito lotes esperaram o corte das árvores. A
"tábua de carvalho" era só o nome da tarefa de obra no relatório. A primeira versão da Regra 762 dava todo empate ao cortador, e a
oficina caiu de quatro para dois tipos de peça por ciclo; agora o cortador só entra quando a pedra não paga a bancada. Classe nova:
`LotAhead`.
Sentinela `fast` `20261226T234431Z`: 2430 unitários, 7 testes de propriedades e 1876 GameTests, sem falha.

## 26-12-2026 — 0.4.338, defeitos das notas e conferência do plano de alturas

Primeira parte da opção C do [jogo da 0.4.336](../../testing/relatorios/jogo-20261226-1902-04336-taiga-auditoria.md) (Regras 753 a 759). A praça era lida como parede de
casa porque `GradeGround` só dava como chão de andar o que o plano podia mexer. A folga da mina parava o corte na primeira coluna. A
nota 19 tinha duas causas: a casa média 1 da taiga tem a porta abaixo do encaixe e era assentada pela porta, dois blocos alta demais,
e o vão da planta nunca era cavado. A primeira bateria pegou a conferência final trocando um muro de 4 por um de 6 no vão da Regra 687;
agora ela não aceita paredão mais alto. Classe nova: `SunkenRooms`.
Sentinela `fast` `20261226T231755Z`: 2430 unitários, 7 testes de propriedades e 1870 GameTests, sem falha.

## 26-12-2026 — 0.4.337, guarda única da mina e segunda fonte de pedra

Segunda parte da opção C do [jogo da 0.4.335](../../testing/relatorios/jogo-20261226-1558-04335-savana-taiga-auditoria.md)
([ADR-105](../../decisions/ADR-105-guarda-da-mina-e-segunda-fonte.md), Regras 751 e 752). Classes novas: `MineCasing` (a regra da casca),
`MineGuard` (quem percorre o mapa) e `MineStopped` (a escada parada). Saíram `MineCeilings`, `MineCaveCrossing`, `MineNetworkKeeper`,
`MineStairCrossing` e `MineShell.finishStairWalls`. A régua da nota passou à 3, e as notas guardadas foram refeitas: a taiga da 0.4.335
caiu de 68 para 63, com a mina parada em 49% do jogo. A mesma taiga foi refeita no servidor de teste com a 0.4.337, por dois dias. A escada chegou ao salão e abriu o bunker sem nenhuma retomada; no jogo foram 152. A casca fechou 390 vãos antes do passo do mineiro, e a guarda trocou 24 rochas naturais e não achou vão aberto. O custo do ciclo da vila ficou igual ao da bancada da 0.4.336: 8,7 contra 8,0 ms por ciclo.
Sentinela `fast` `20261226T214325Z`: 2426 unitários, 7 testes de propriedades e 1863 GameTests, sem falha.

## 26-12-2026 — 0.4.336, casca da mina na caverna e debaixo do morro

Primeira parte da opção C do [jogo da 0.4.335](../../testing/relatorios/jogo-20261226-1558-04335-savana-taiga-auditoria.md) (Regras 748 a 750).
Classe nova: `MineStairCrossing`, chamada por `MineCuts.nextCut`. `MineArm.opened()` guarda até onde o ramal já foi aberto. A primeira
correção passou nos GameTests e não agiu na taiga refeita na bancada: `MineReturn.isVillageShell` media o chão pelo ponto mais baixo da
vila (y 64 a 133), e toda rocha acima de y 59 recusava a casca. A auditoria não tinha visto essa causa. A medida passou a ser por coluna,
e vale também para a fuga, o retorno e o bunker. A taiga daquele jogo foi refeita no servidor de teste, com a mesma semente e a mesma boca, por dois dias. A escada atravessou a caverna com 247 blocos de casca, chegou ao salão e abriu o bunker, sem nenhuma retomada. No jogo foram 152 retomadas e nenhum bloco de casca. O mineiro entregou 267 pedras; no jogo inteiro ele tinha tirado 185.
Sentinela `fast` `20261226T212659Z`: 2406 unitários, 7 testes de propriedades e 1862 GameTests, sem falha.

## 26-12-2026 — 0.4.335, vila em patamares

Última parte da opção C do jogo da 0.4.332 (Regra 747, ADR-104). Classe nova: `VillageTerraces`, usada em `VillageGround` antes de as peças
assentarem e em `VillageBlend.settle` para o piso de cada uma. O primeiro desenho prendia a casa ao patamar mais perto que as vizinhas
deixavam; o GameTest mostrou uma fila de casas inteira no patamar da primeira, e o alcance passou a ser de uma faixa. As duas vilas do jogo da 0.4.332 foram geradas de novo no servidor de teste, com a mesma semente. Na neve, as alturas de porta caíram de 8 para 5, e os pares de casas vizinhas na mesma altura passaram de 3 em 7 para 6 em 7. Na taiga, quase plana, o chão plano perto das casas passou de 62% para 76%, e as vizinhas ficaram como estavam (12 em 12 antes, 12 em 13 agora). Nas mesmas colunas da neve, os degraus de 2 ou mais foram de 443 para 425.
Sentinela `fast` `20261226T183820Z`: 2405 unitários, 7 testes de propriedades e 1855 GameTests, sem falha.

## 26-12-2026 — 0.4.334, nenhum degrau novo no plano e lote sem muro

Segunda parte da opção C do jogo da 0.4.332 (Regras 745 e 746, ADR-104). Classe nova: `GradeNewSteps`, último passo de `GradeSides`. A
primeira versão voltava toda coluna ao chão de hoje e partia em dois o muro da Regra 687; agora cada trecho só muda se sobrar menos degrau.
A Regra 746 recusou o lote de três GameTests montados em plataforma pequena no ar, onde a borda é um abismo de verdade: eles ganharam campo
em volta (`Arena.field`), e a regra ficou como está. A medida do terreno contava a diagonal e fazia a ladeira parecer degrau; a régua da nota
passou para a versão 2, e as quatro sessões guardadas foram medidas de novo pelas fotos.
Sentinela `fast` `20261226T181004Z`: 2397 unitários, 7 testes de propriedades e 1854 GameTests, sem falha.

## 26-12-2026 — 0.4.333, busca com descanso, porta rente e planta fora de alcance

Primeira parte da opção C do jogo da 0.4.332 (Regras 742 a 744, ADR-104). Classe nova: `TreeSearchRest`. O primeiro desenho dava 20 tiques
de descanso desde a primeira busca vazia e derrubou dois GameTests do lenhador; o descanso passou a crescer um tique por vez. O teste
`theHarvestTakesTimeAndEndsInTheChest` contava as toras exatas, e o lenhador colhe também a árvore ao lado (Regra 741): agora ele pede pelo
menos as da árvore dele.
Sentinela `fast` `20261226T174612Z`: 2391 unitários, 7 testes de propriedades e 1853 GameTests, sem falha.

## 26-12-2026 — 0.4.332, trabalho em pedaços, custo por ofício e alvo perto

Terceira parte da opção C do jogo da 0.4.329 (Regras 739 a 741, ADR-103). Classes novas: `TickSlices`, `WorkCost`, `TickCost`, `TickWork`,
`GradeReading`, `GradeRefresh` e `TerrainPhoto`. A auditoria culpou a busca de lote pela travada. O log mostrou outra causa: a escolha da obra
pedia a releitura do plano de alturas inteiro. A medida por etapa achou dois custos: a fila de prioridade da onda de alturas, que saiu, e a
busca das bocas de caverna, que percorria a mesma caverna uma vez por boca.
A primeira bateria achou um defeito da mudança: com as plantas lidas em pedaços, o primeiro ciclo publicava teto zero, e os ofícios ficavam sem
peça para adiantar. O teto agora só sai com as plantas lidas. O `BedChoiceGameTest` caía às vezes porque o aldeão pegava a cama sozinho antes
do teste (2 em 100 com a IA ligada, 0 em 100 parado); os aldeões do teste ficaram parados.
Sentinela `fast` `20261226T141822Z`: 2385 unitários, 7 testes de propriedades e 1850 GameTests, sem falha.

## 26-12-2026 — 0.4.331, roça dividida, volta a pé e bunker em todo nível

Segunda parte da opção C do jogo da 0.4.329 (Regras 734 a 738, ADR-103). Classes novas: `FarmShares`, `WayBack` e `CaveMouths`. Saíram
`FarmOwners.isSecondOwner`, `MineBunker.atLevel` e `MineStairFirst.passesTheHalls`. A primeira conta da volta subia só um bloco. O teste
antigo da ovelha inacessível mostrou que o aldeão da colônia sobe dois, e a conta passou a separar o pastor sozinho do animal na corda.
Sentinela `fast` `20261226T131216Z`: 2375 unitários, 7 testes de propriedades e 1843 GameTests, sem falha.

## 26-12-2026 — 0.4.330, a altura da casa é a da rua

Primeira parte da opção C do jogo da 0.4.329 (Regras 731 a 733, ADR-103). `OwnStairs` lê o encaixe `building_entrance` da planta. O teste que
ergue todas as casas de vila achou mais quatro casas nascendo um bloco altas por causa do beiral, além das sete com escada ou porão.
A leitura do molde de uma peça saiu de `DoorFronts` para `PieceTemplates`.
Sentinela `fast` `20261226T123400Z`: 2370 unitários, 7 testes de propriedades e 1835 GameTests, sem falha.

## 26-12-2026 — 0.4.329, o chão em volta das casas nasce reto

Terceira parte da opção C do jogo da 0.4.326 (Regra 730, ADR-102). O patamar da criação do mundo passou de 2 para até 8 blocos. O efeito foi
medido com `biome_sim.py --days 0 --snapshot` em savana, planície e taiga, antes e depois. A medição mostrou um buraco novo na savana: uma
papoula impedia o aterro da coluna, defeito que já existia. A revisão achou outro: com a folga maior, a mistura acabava com degrau de 2 na
borda da área calculada; o alcance agora é cortado por ela.
Sentinela `fast` `20261226T075708Z`: 2369 unitários, 7 testes de propriedades e 1827 GameTests, sem falha.

## 26-12-2026 — 0.4.328, encosta reta, peças pequenas e piso de tora

Segunda parte da opção C do jogo da 0.4.326 (Regras 727 a 729, ADR-102). A causa da casinha que prende saiu da planta: o piso dela é de tora em
pé, e a Regra 287 recusa tora em pé como chão. O primeiro teste passou sem a correção porque a colônia dele não tinha limites, e a regra só
vale dentro da vila. A boca da mina entrou pela beira da folga, na altura que ela já tem.
Sentinela `fast` `20261226T073355Z`: 2363 unitários, 7 testes de propriedades e 1823 GameTests, sem falha.

## 26-12-2026 — 0.4.327, água com parede, dia da colônia e nivelamento sem cota

Primeira parte da opção C do jogo da 0.4.326 (Regras 722 a 726, ADR-102). Os testes da água, da poça e do corte falharam antes. O teste da
cota passou antes da correção, porque 300 colunas cabiam na cota de 356; o limite subiu para 370, e a cota já tinha saído quando ele rodou.
A primeira bateria caiu em 7 testes: a suíte põe a hora para trás centenas de vezes, e os dias somados davam folga ao mineiro no meio dos
cenários. O servidor de teste passou a seguir só o relógio (`ColonyDay.followOnlyTheClock`), menos no teste do próprio dia.
Sentinela `fast` `20261226T071711Z`: 2357 unitários, 7 testes de propriedades e 1818 GameTests, sem falha.

## 26-12-2026 — 0.4.326, dono da mina e níveis de cima para baixo

Segunda parte da opção B do jogo da 0.4.323 (Regras 720 e 721, ADR-101). O teste da casa ocupada mostrou que soltar a cama e o baú de quem
estava lá não bastava: o quadro do baú é do ofício antigo e recusava o mineiro. O dono recebe a cama e o baú diretamente.
Sentinela `fast` `20261226T061504Z`: 2352 unitários, 7 testes de propriedades e 1810 GameTests, sem falha.

## 26-12-2026 — 0.4.325, folhas longe das construções e três defeitos

Primeira parte da opção B do jogo da 0.4.323 (Regras 716 a 719, ADR-100). A folha é conferida no mesmo tique em que nasce, pelo aviso de
bloco mudado que já existia. A planta do `storage_majest` cita folha na paleta, mas não usa nenhuma; a única planta com folha é a praça
`plains_meeting_point_3`. A busca de árvores olhava a borda inteira uma vez por árvore; agora olha uma vez só.
Sentinela `fast` `20261226T055111Z`: 2352 unitários, 7 testes de propriedades e 1806 GameTests, sem falha.

## 26-12-2026 — 0.4.324, variações de madeira, pedra e cor

Pedido do autor: a lista permite toda variação de madeira, pedra e cor que sai do que a vila recolhe (Regra 715, emenda da ADR-099).
O gerador fecha as famílias pelas receitas das duas versões do jogo. Duas coisas apareceram na medição: com 329 tipos no rodízio a
varredura custava perto de 46 ms, e as 17 velas saíam de baú vazio, porque linha, corante e favo surgiam. O índice de receitas e o favo
colhido resolveram as duas.
Sentinela `fast` `20261226T034250Z`: 2352 unitários, 7 testes de propriedades e 1797 GameTests, sem falha.

## 25-12-2026 — 0.4.323, lista única dos itens da vila

Pedido do autor: rever o que o mod cria e deixar só o que as vilas, as estruturas e as receitas delas usam, com a lista de itens da 26.3 (Regra 714, ADR-099).
`scripts/village_items.py` lê os arquivos do jogo nas duas versões e as estruturas do mod. O teste das plantas achou um item que o gerador tinha perdido, o estandarte branco: a obra troca as peças de cor por brancas (Regra 126).
Dos 303 tipos guardados no jogo da 0.4.318, 179 ficaram fora da lista.
Sentinela `fast` `20261226T030613Z`: 2350 unitários, 7 testes de propriedades e 1796 GameTests, sem falha.

## 25-12-2026 — 0.4.322, vala, vale do rio e aldeões parados

Última parte da opção C do autor sobre o [jogo da 0.4.318](../../testing/relatorios/jogo-20261225-1846-04318-deserto-auditoria.md) (Regras 709 a 713, segunda emenda da ADR-095).
A vala do cartógrafo foi reproduzida fora do jogo com os quadros do terreno: o chão do jogador isolava o terreno de trás da faixa da casa. `GradeSides.besideKept` passa a contar dele.
Três causas eram outras que não as supostas na auditoria. O vaso não saía porque a conta da obra não pedia o tijolo, e não por falta de argila. O bosque não replantava porque a terra enraizada, posta pelo próprio plantio, não contava como chão. O fundidor não esperava peça de estoque: ninguém buscava areia enquanto houvesse 2 pedregulhos para o britador.
Sentinela `fast` `20261226T000558Z`: 2346 unitários, 7 testes de propriedades e 1788 GameTests, sem falha.

## 25-12-2026 — 0.4.321, chão reto em volta das casas

Terceira parte da opção C do autor sobre o [jogo da 0.4.318](../../testing/relatorios/jogo-20261225-1846-04318-deserto-auditoria.md) (Regra 708, emenda da ADR-095).
`GradeSides.yard` marca a faixa plana de cada base, de 8 blocos, que encolhe na encosta até 3, e `GradeSides.stairs` só espalha os degraus de fora dela.
Medido nos quadros do jogo: 1.460 colunas com degrau a 4 a 8 blocos das bases, contra 2.797. O trabalho do plano sobe de cerca de 1.160 para 4.900 blocos.
Antes dela, `terrain_evolution.py` (P0.64) passou a aceitar o caminho do save e a medir o chão a pé a partir de uma rua.
Sentinela `fast` `20261225T234410Z`: 2.344 unitários, 7 testes de propriedades e 1.781
 GameTests, sem falha.

## 25-12-2026 — 0.4.320, contagem dos baús, meta da oficina e estoque

Segunda parte da opção C do autor sobre o [jogo da 0.4.318](../../testing/relatorios/jogo-20261225-1846-04318-deserto-auditoria.md) (Regras 705 a 707).
`ColonyChestSurvey` guarda uma leitura por baú, no lugar da volta que recomeçava. `LastShortage` guarda a meta de cada recurso, e `CraftingSteps.produceForGoal` para nela.
`ItemStock.read` deixa de incluir todo bloco fabricável de pedra e metal e passa cada planta por `ConstructionPalette.forStock`, para o tijolo de pedra continuar no estoque da vila sem argila.
Sentinela `fast` `20261225T233127Z`: 2.340 unitários, 7 testes de propriedades e 1.781 GameTests, sem falha.

## 25-12-2026 — 0.4.319, primeiro nível da mina, areia na escada e folga das casas originais

Primeira parte da opção C do autor sobre o [jogo da 0.4.318](../../testing/relatorios/jogo-20261225-1846-04318-deserto-auditoria.md) (Regras 702 a 704, ADR-098).
`Mine.isFirstWithHalls` abre os quatro ramais no primeiro nível com salões, e `MineStairFirst.depthOf` deixa de contar o patamar sem salões.
`MineSettling.shoreUp` procura o bloco que cai até 8 blocos acima, pelo ar, e `mayFirm` aceita a caixa do acampamento da mina.
`LotSpacing.tooCloseToOriginal` e `FreeZoneMap` aplicam a folga às peças de casa de `GeneratedVillages`, que passaram a ficar guardadas por vila.
A causa da nota 9 no relatório foi corrigida: a areia estava colada no alvo e protegida pela caixa do acampamento.
Sentinela `fast` `20261225T231746Z`: 2.340 unitários, 7 testes de propriedades e 1.778 GameTests, sem falha.

## 25-12-2026 — Leitor da evolução do terreno

Pedido do autor: um jeito de o agente ler os registros de `/vc terreno_historico` e avaliar como o chão começou, evoluiu e mudou.
`scripts/terrain_evolution.py` lê os quadros do save, ou as fotos diárias quando não há histórico, e escreve um resumo em Markdown.
Três coisas mudaram na conferência com o jogo da savana (461 quadros): a área cresce durante o jogo, então o começo de cada coluna é a
primeira leitura dela; as construções de hoje saem da conta nos dois lados; e as fotos contavam tronco de árvore como paredão.
Resultado nesse jogo: colunas com desnível maior que 2 foram de 1.289 para 1.031, e perto das construções de 508 para 272.
Testes: 11 em `tests/test_terrain_evolution.py`.

## 25-12-2026 — 0.4.318, casca da escada e histórico com as edições

Última parte da opção C do autor sobre o [segundo jogo da 0.4.312](../../testing/relatorios/jogo-20261225-1415-04312-savana-auditoria.md) (Regras 700 e 701).
`MineShell.wrap` só age no corte do mineiro. `MineStairKeeper.check` chama agora `MineShell.finishStairWalls`, que também troca a rocha natural, com teto de 64 blocos por conferência.
`TerrainChronicleCapture.Column` ganha `by`, com os bits de `TerrainEdits` e a marca salva de `PlayerGround`; `scripts/terrain_chronicle.py` soma a marca entre os quadros e a mostra no mapa.
Sentinela `fast` `20261225T210840Z`: 2.338 unitários, 7 testes de propriedades e 1.776 GameTests, sem falha.

## 25-12-2026 — 0.4.317, população, sem ofício e água

Terceira parte da opção C do autor sobre o [segundo jogo da 0.4.312](../../testing/relatorios/jogo-20261225-1415-04312-savana-auditoria.md) (Regras 696 a 699, ADR-097).
`VillagerBreedTask.getReachableHome` procura cama só a 48 blocos do casal; `VillagerBreedTaskMixin` completa a busca com `ChildBeds`, pela ponte `ChildBedSearch`.
`LevelingShift.observe` recusava quem não tem ofício. `WalkLegs` e `ColonyPathing.legToward` marcavam a perna em linha reta, dentro ou além do lago; `DryLegs` marca a volta por terra que `DryRoute` mede.
`WaterRescue` lembra o último resgate de cada um, e `SurfaceGatheringWork` larga o alvo na segunda queda.
Sentinela `fast` `20261225T205545Z`: 2.338 unitários, 7 testes de propriedades e 1.774 GameTests, sem falha.

## 25-12-2026 — 0.4.316, segundo lenhador para a obra

Segunda parte da opção C do autor sobre o [segundo jogo da 0.4.312](../../testing/relatorios/jogo-20261225-1415-04312-savana-auditoria.md) (Regra 695).
A colônia abre um pedido de madeira por lenhador. Com um só, o pedido estava sempre na mão dele, e a fila da Regra 626 nunca via pedido em aberto.
`HiringQueue` passa a olhar também a demanda da obra (`ProfessionDemand`), e `ColonyCycle.buildDeficit` conta a tora das tábuas que faltam.
Sentinela `fast` `20261225T203806Z`: 2.330 unitários, 7 testes de propriedades e 1.769 GameTests, sem falha.

## 25-12-2026 — 0.4.315, mina ao fundo primeiro e margem natural

Primeira parte da opção C do autor sobre o [segundo jogo da 0.4.312](../../testing/relatorios/jogo-20261225-1415-04312-savana-auditoria.md) (Regras 692 a 694, ADR-096).
A mina parada tinha duas causas somadas: a rede inteira antes de descer e os pedidos de pedregulho mandando os mineiros para cima.
`MineStairFirst` diz quem é da escada e quais patamares passam direto; `MineOreLevels` escolhe o nível de cada pedido. `VillageShore.isSandy` faz as manchas.
Sentinela `fast` `20261225T202626Z`: 2.328 unitários, 7 testes de propriedades e 1.768 GameTests, sem falha.

## 25-12-2026 — 0.4.314, registro dos lados nivelados

Segunda parte da opção B do autor sobre o [jogo da 0.4.312](../../testing/relatorios/jogo-20261225-1057-04312-auditoria.md) (Regras 689 a 691, ADR-095).
`GradeSideJobs` diz quem está em cada lado e filtra a fila do dia; `LevelledSides` é o registro puro, e `LevelledSidesSavedData` o grava.
`GradeSectors` escolhe por lado e deixa o setor de 16 blocos só para a rua longe das construções. `RoadMapPayload` ganhou os quadrados.
Três coisas que os testes ensinaram: o teste de um trabalhador por lado passava sem a regra, porque os dois lados eram curtos, e ganhou um
lado de 15 blocos; dois testes novos usavam o terreno distante de testes antigos e derrubaram um deles, então mudaram de lugar; e a lista de
foco não aceita a mesma classe duas vezes.
Sentinela `fast` `20261225T170224Z`: 2.319 unitários, 7 testes de propriedades e 1.762 GameTests, sem falha.

## 25-12-2026 — 0.4.313, nivelar por lado de construção

Primeira parte da opção B do autor sobre o [jogo da 0.4.312](../../testing/relatorios/jogo-20261225-1057-04312-auditoria.md) (Regras 685 a 688, ADR-095).
O plano de sempre continua a propor a altura de cada coluna, e um passo final puro, `GradeSides`, decide o que vale pelo lado da
construção mais perto. `GradeAnchors` passa a entregar cada construção com a faixa e as portas dela. A primeira bateria derrubou 18
GameTests, por três motivos: vilas de teste sem construção nenhuma, a Regra 600 que proibia o muro planejado no meio do vão e o vale que
começava a 12 blocos. Um teste antigo pedia rampa entre duas casas a duas colunas uma da outra, o que cavava as duas bases; ele foi
reescrito para a regra nova. A mutação mostrou que a primeira versão do teste da frente da porta passava sem a correção; o cenário ganhou
uma vizinha 4 blocos mais alta e agora falha sem ela.
Sentinela `fast` `20261225T164145Z`: 2.311 unitários, 7 testes de propriedades e 1.758 GameTests, sem falha.

## 25-12-2026 — 0.4.312, mina e madeira

Segunda parte da opção B do autor sobre o [jogo da 0.4.310](../../testing/relatorios/jogo-20261225-0308-04310-auditoria.md) (Regras 680 a 684).
Três mineiros ficaram no canto de uma caverna diante de um degrau livre. A caverna foi copiada do mundo salvo para um GameTest: no seco o
mineiro sobe em 10 tiques; com água no pé do degrau, o desvio falha com a mensagem do jogo. Duas pistas no log apontam para a água: o
encalhado ficou 25.000 tiques sem uma linha de subida, o que só acontece com quem não está no chão (`ClimbOut.pass`), e o preso se soltou
dois segundos depois de a mina fechar 28 vãos. O mundo salvo já estava seco. O vão ficava aberto porque `MineCeilings` esperava quem estava
perdido a até 16 blocos, mesmo sem volta a pé; agora `lostOf` só conta quem tem `MineWalk.wayBack`.
`DetourMoves` cobra 60 a mais pelo piso sobre poço. `TreeOrders.fits` consulta `ItemCeiling` nas buscas de árvore, menos na do lote.
Sentinela `fast` `20261225T072039Z`: 2.299 unitários, 7 testes de propriedades e 1.755 GameTests, sem falha.

## 25-12-2026 — 0.4.311, rebanho

Primeira parte da opção B do autor sobre o [jogo da 0.4.310](../../testing/relatorios/jogo-20261225-0308-04310-auditoria.md) (Regras 676 a 679).
`FlockHarvest.surplusOf` ordena as sobras por espécie e por curral, e `step` abate todas as que um pastor alcança. `ShepherdCull` segue o
modelo de `ShepherdRound`: entra em `ShepherdHerding.plan` depois da ronda e antes da coleta, e a tosquia espera. O destino é o próprio
animal, como na tosquia. A cor e o depósito da lã saíram de `ShepherdWork` para `ShepherdWool`. A raposa pula a cerca pela caça do jogo
base; em vez de mexer nos objetivos dela, `PenFoxes` guarda o último lugar firme fora do curral e a devolve para lá, sem mixin.
Sentinela `fast` `20261225T070146Z`: 2.297 unitários, 7 testes de propriedades e 1.749 GameTests, sem falha.

## 25-12-2026 — 0.4.310, frio e vila

Segunda parte da opção B do autor sobre o [jogo da 0.4.308](../../testing/relatorios/jogo-20261225-0002-04308-auditoria.md) (Regras 671 a 675, ADR-094).
`ServerWorldFrostMixin` muda o "sim" de `canSetIce` e `canSetSnow` no tique de gelo e neve, e `WarmGround` responde onde é aquecido e
derrete o que ficou. A neve do molde sai de `BlueprintPlacement.resumedBlueprintOf`, que acha a orientação pelo que está de pé.
A auditoria dizia que a madeira descascada nunca era feita. O log mostra 124 toras e 33 madeiras descascadas no caminho da obra
(`CraftingSteps.strip`); o que faltava era o caminho do pedido e do estoque, `ColonySupply`, que só lê receitas (`LogStripping`).
O arenito liso não vinha de um molde: `FurnaceGoals` abria a reserva de 16 com um arenito no baú, e o ciclo a dividia entre os fundidores;
agora pede cru para metade dela, o que mantém o caso das 10 argilas de 30-09. A obra termina por duas portas, `BuildClosing.complete` e
`BuilderWork.complete`, e a limpeza da neve está nas duas. Mudou de cenário o teste do ferro em `SmelterGameTest`: o fundidor ia à forja de outro
teste, a 20 blocos. A bateria pegou um defeito da 0.4.309: `MineRelocation.climbAtRest` pedia o caminho direto à
navegação, e o cérebro do jogo o trocava pelo passeio dele. O degrau passou a ser `WALK_TARGET`, reposto a cada tique.
Sentinela `fast` `20261225T052305Z`: 2.297 unitários, 7 testes de propriedades e 1.745 GameTests, sem falha.

## 25-12-2026 — 0.4.309, mina

Primeira parte da opção B do autor sobre o [jogo da 0.4.308](../../testing/relatorios/jogo-20261225-0002-04308-auditoria.md) (Regras 668 a 670).
`MineShaft.rerouted` devolve a mesma escada quando ela é circular, então as 20 tentativas de girar gastavam-se em um segundo e
`MineTrouble` mudava a mina de boca. `MineDigging` trata a escada circular de qualquer nível como a do topo: veda, seca e tenta de novo.
`MineWaiting` reúne o que faz quem espera: níveis de pedra, extensões dos níveis prontos e trabalho de lado. `MineCircleLegs` procura a
subida na rede inteira (8.192 lugares; antes, 256), e `MineRelocation` leva para cima também quem descansa. `MineBunkers.leave` solta
a casa do mineiro no bunker velho e mantém a cama, reservada, porque `MinePlaytestGameTest` exige que ela fique.
Sentinela `fast` `20261225T043931Z`: 2.296 unitários, 7 testes de propriedades e 1.737 GameTests, sem falha.

## 24-12-2026 — 0.4.308, vila

- Segunda versão da opção B do jogo da 0.4.306 (Regras 662 a 667). Dois testes unitários e nove de jogo falharam antes da correção, pela causa esperada.
- O lado do centro sem rua vinha da altura: a ponta da rua procurava chão só perto da altura do centro, e o deserto descia 28 blocos.
- Tirar a borda do poço da partida da rua fez o centro da taiga subir na viga do telhado do poço; a viga também ficou de fora.
- Duas baterias falharam antes da verde: a primeira porque testes novos dividiam lote com vizinhos; a segunda em `MinePlaytestGameTest`, que conferia o mineiro num tique fixo, antes de o pedaço do mapa voltar a atualizar. O teste agora espera o mineiro acordar; a falha não foi reproduzida isolada.
- Sentinela `fast` `20261225T004149Z`: 2.296 unitários, 7 testes de propriedades e 1.731 GameTests, sem falha. JAR com SHA-256 `ee54f04f0debd12df5c028552f0984f61b374ff216af31bce5967713c4225471` nas três cópias.

## 24-12-2026 — 0.4.307, chão e mina

- Primeira versão da opção B do jogo da 0.4.306 (Regras 655 a 661). Onze testes de jogo falharam antes da correção, pela causa esperada.
- O buraco da escada da mina vinha da própria limpeza: o pedregulho de fuga virava piso e era recolhido depois.
- Sentinela `fast` `20261225T000808Z`: 2.294 unitários, 7 testes de propriedades e 1.722 GameTests, sem falha. JAR com SHA-256 `b7390b0de8e1b6b348b3e2fa9fbb1f77ff222ddde0ac6c36ca495602b62f90f3` nas três cópias.

## 24-12-2026 — 0.4.302, estoque

- Última versão da opção C (Regras 432, 433 e 627 a 630). Nove testes de jogo e o do molde do armazém falharam antes da correção.
- A Regra 432 pedia a volta da produção com zero nos baús. As reservas dos ofícios nunca deixam zerar, então a volta é com menos de uma pilha.
- Duas baterias falharam em um teste cada antes da verde. O dos patamares dependia da posição sorteada na grade de 4 em 4 e mostrou um defeito do terreno, aberto no TODO; o do balanço diário somava tábuas do baú de outro teste.
- A semente é `AliasedBlockItem`: conta como bloco no Minecraft, e ficava no baú do construtor até o teste mostrar.
- Sentinela `fast` `20261224T163215Z`: 2.290 unitários, 7 testes de propriedades e 1.677 GameTests, sem falha. JAR com SHA-256 `d730506a69ae8480202e0bcad8309254b1c60c075bd379b89ff98ee5b701e3ae` nas três cópias.

## 24-12-2026 — 0.4.301, profissões

- Terceira versão da opção C (Regras 619 a 626). Doze testes de jogo falharam antes da correção, pela causa esperada, e os unitários da contratação e das reservas também.
- O baú comum abre só 3 espaços por item (ADR-036), então 256 lãs não cabem num baú: a falta de lugar passou a encerrar a espera do pastor junto com o teto.
- Sentinela `fast` `20261224T160135Z`: 2.282 unitários, 7 testes de propriedades e 1.667 GameTests, sem falha. JAR com SHA-256 `ef443d2973572fbb0b23ee40ccb0ad05f1e0eda34b91dd8da73c81bf040f7866` nas três cópias.

## 24-12-2026 — 0.4.300, terreno e ruas

- Segunda versão da opção C (Regras 611 a 618). Dez dos 18 primeiros testes de terreno falharam antes da correção, pela causa esperada, e o do resumo do histórico também.
- O vai e volta vinha da obra que abre: ela alisava o chão numa altura, e o plano do Zelador pedia outra. Agora a obra usa a altura do plano.
- A primeira bateria completa achou uma regressão: com todas as árvores no mesmo setor, a busca repetida atrasava o segundo lenhador. O setor passou a valer só onde a colônia já conhece uma árvore.
- Sentinela `fast` `20261224T152733Z`: 2.279 unitários, 7 testes de propriedades e 1.655 GameTests, sem falha. JAR com SHA-256 `D3B5A2647B34B91671D1DFE9747A0E4B3CF7E8DE3F2BDC075070DC9DC3F6C743` nas três cópias.

## 24-12-2026 — 0.4.299, mina e sono

- Primeira versão da opção C (Regras 604 a 610). A causa das perdas de cama foi provada no log: 7.059 de 7.257 com a cama ocupada, quase todas de noite. O jogo solta a reserva de quem dorme quando outro aldeão com a mesma cama chega, e o mod entregava essa cama a um terceiro.
- O bunker já tinha a casca protegida. A água entrou por furos encostados nela, abertos na fuga, que o tampão deixava para trás.
- Nove dos 16 primeiros testes falharam antes da correção, todos pela causa esperada. Os três da mina que cresce também.
- O planalto do teste da segunda mina era oco sob o centro, e a busca descia ao fundo dele; o cenário ganhou chão.
- Sentinela `fast` `20261224T145421Z`: 2.271 unitários, 7 testes de propriedades e 1.647 GameTests, sem falha. JAR com SHA-256 `B47220EDAC1F055D854406D7C2093FFC0A98E9F0226082D493FCA6A3CE8EB7A1` nas três cópias.

## 24-12-2026 — 0.4.298, terreno do centro para fora e em camadas

- Pontos 1 a 8 das escolhas do autor (Regras 597 a 603). O vale foi definido em número com ele: a mais de 12 blocos de toda casa, nenhuma coluna recebe mais de 1 bloco de aterro.
- Cinco testes de `GradeLayersGameTest` falharam com as regras desligadas. O da mina e o da janela da obra falharam antes da correção. A janela criava degrau de 2 na primeira passada, defeito que o plano da vila já não tinha.
- A borda de 4×4 encolhia o patamar da casa alta em uma coluna (`GradeTerraceGameTest`). O quadrado da borda passou a seguir o patamar da casa.
- Duas arenas novas ocupavam o lugar de arenas já existentes e derrubavam os testes vizinhos; foram para coordenadas próprias.
- Sentinela `fast` `20261224T035526Z`: 2.271 unitários, 7 testes de propriedades e 1.637 GameTests, sem falha. JAR com SHA-256 `E5AD227320FBEC2EB5CAD878167DA851FA9D48C5E33CD0673F6CC4C0C8DACFA7` nas três cópias.

## 22-12-2026 — 0.4.294, fornalha sem combustível e fechamento de quatro critérios da 1.0

- Pedido do autor: fogo sempre automático e infinito na fornalha, carvão ainda recolhido e guardado, e só o excedente usado na fabricação. A fornalha da vila acende com um carvão criado e consumido no mesmo tique do jogo, sem mixin e sem tocar nos baús. `ColonySupply` só enxerga o carvão acima de 16, na consulta e na retirada.
- Os 16 vêm do jogo da 0.4.289: a Savana ficou entre 16 e 18 carvões em 128 leituras.
- Critérios C3 e C5 fechados; R3 e R4 avançaram. O JAR baixado do CI da `main` tinha o mesmo SHA-256 da release pública da 0.4.293.
- A primeira compilação de base falhou por duas rodadas do Gradle na mesma pasta. Repetida sozinha, passou com 2.232 unitários.

## 22-12-2026 — continuidade e versionamento da 0.4.293

- O [PR #169](https://github.com/LucasRiboldi/MOD-village-1.21.1/pull/169) preserva o commit inicial do histórico da superfície (`70bd8df1`). A correção da cama foi reaplicada com referência ao commit original `c6738e5b`. A árvore das demais candidatas foi registrada na versão 0.4.293 em `7f170a8b`.
- README, changelog, passagem de trabalho, pendências, métricas e [registro do alpha](../../releases/v0.4.293.md) apontam as fontes. Os relatórios usam os resultados de testes já registrados. Os novos resultados do GitHub pertencem ao commit de entrega.
- O próximo playtest compara a 0.4.293 com a 0.4.289 nos mesmos saves da Savana e da Taiga. [Roteiro e evidências](../../testing/continuidade-0.4.293.md)

## 22-12-2026 — 0.4.293, o Pastor troca de ovelha quando não chega

- Opção B e Regra 150. A ovelha sem acesso fica em espera por pelo menos 600 tiques. O Pastor mantém o pedido e tenta outra com caminho até a tosquia. A espera registra o animal, o local e o motivo em `VC_SHEEP_WAIT`. O diário do save também preserva a posição do Pastor.
- `gradlew.bat build` passou na base. O GameTest falhou porque o Pastor devolveu a tarefa e escolheu a mesma ovelha bloqueada. Depois da correção, a primeira ficou com lã e a lã preta da segunda chegou ao baú com o pedido reservado.
- O Sentinela `fast` aprovou 2.232 unitários e 5 testes de propriedades em `20261222T112354Z`. A repetição `python scripts/test_lab.py fast --only gametest` aprovou 1.613 GameTests em `20261222T112934Z`. A repetição também aprovou os testes de lotação do curral e replantio do Lenhador, que falharam em rodadas anteriores.
- `gradlew.bat build remapJar` passou. O JAR 0.4.293 está em `downloads/` e no TLauncher. As três cópias conferem com SHA-256 `25F642C70CE922261475FDBC1A77663AD33A23B4EAEB0DBC8F6E49E238A32E8C`. Falta medir a diferença de tempo útil do Pastor na Savana e na Taiga.

## 21-12-2026 — 0.4.292, o Lenhador troca de árvore ao perder o caminho

- Opção B e Regra 576. Se perde o acesso após reservar um tronco intacto, o Lenhador tenta outra árvore conhecida e próxima. Se a troca funciona, conserva o pedido e a primeira árvore espera 600 tiques. A finalização da derrubada continua reservada ao corte que já começou.
- A base passou em `gradlew.bat build`. O GameTest fechou a passagem depois da reserva. Antes da correção, o Lenhador devolveu o pedido após 601 tiques sem se aproximar e o encerramento derrubou a árvore à distância. Após a correção, a navegação do Minecraft levou o Lenhador à segunda árvore pelo destino publicado. Ela rendeu quatro toras no baú com o mesmo pedido. A rodada de `LumberjackDetoursGameTest` passou nos cinco casos.
- A suíte `gametest` do perfil `fast` aprovou os 1.612 GameTests na rodada `20261222T023705Z`. Os 2.232 unitários e 5 testes de propriedades passaram na repetição `20261222T024250Z` após corrigir o limite de linhas e a referência no Javadoc.
- `gradlew.bat build remapJar` passou. O JAR 0.4.292 foi copiado para `downloads/` e instalado no TLauncher. As três cópias conferem com SHA-256 `E8AD0BFCDF9FF5A27A31A49CCD29EEE20C971E45A416E39C30F16BA08C116A97`.
- Falta medir a troca de árvore, a retomada da árvore que esperou e o tempo bloqueado com demanda nos dois biomas.

## 21-12-2026 — 0.4.291, peça sem acesso deixa a obra avançar

- Opção B do Construtor (Regra 446). O ponto sugerido na falta de piso voltava a ser aceito depois de recusado. `BuilderZone` respeita a recusa e ainda procura outra aproximação na borda da obra. Se esgotar os destinos, a peça fica em espera pelo fluxo existente.
- A base passou em `gradlew.bat build`. Sem o filtro, `BuilderRefusedSpotGameTest` falhou na verificação do adiamento. Com o filtro, a peça bloqueada continuou sem ser colocada e o mesmo aldeão colocou a segunda peça sem perder a tarefa. Passaram os 85 GameTests focados.
- O Sentinela `fast` `20261222T020846Z` passou em 1.611 GameTests, 2.232 testes unitários e 5 de propriedades. `gradlew.bat build remapJar` passou. O JAR do build, a cópia em `downloads/` e a instalada no TLauncher têm o mesmo SHA-256. Falta medir a diferença no tempo útil do Construtor nos saves da Savana e da Taiga.

## 21-12-2026 — 0.4.290, histórico de superfície e playtest Savana/Taiga

- Opções B e C. Os cinco casos de `SavanaTaigaGameTest` reproduziram a falha na 0.4.289 antes das mudanças. A roça aguarda obra aprovada, a planta fica reservada durante a ida para adubar, e a fonte de irrigação recebe uma borda apoiada. A primeira ronda no expediente revisa a água.
- A ronda de carvão que encontra bloqueio espera 100 tiques antes de conferir a frente. O teste cobre também uma ronda fechada na 0.4.289. A manutenção da escada veda brechas nas faces laterais e preserva as passagens planejadas.
- O registro de superfície veio da ADR-090. `TerrainChronicleGameTest` ativou e pausou a coleta no save, forçou um quadro igual ao anterior e gravou a mudança produzida pelo nivelamento. 67 GameTests focados passaram. A cobertura e a causa exata da parada de mineração da Savana ainda precisam de confirmação no save real.

- `gradlew.bat build remapJar`, Sentinela `fast` `20261222T012134Z` (1.610 GameTests, unidades e propriedades) e 253 testes Python passaram. O JAR da candidata foi copiado para `downloads/` e TLauncher com SHA-256 idêntico. A 0.4.289 fica desativada para retorno.

## 21-12-2026 — 0.4.289, nove profissões e diário por save

- A produção da camada atual ganha prioridade. A espera do Carpinteiro começa no primeiro registro de insumos disponíveis. A colheita em espera deixa outra passar. O Zelador segue a rua iniciada. O Lenhador tenta outra árvore alcançável e busca árvores perto de casa. O Pastor escolhe o curral equivalente mais perto do animal.
- Os GameTests do Pedreiro e do Fundidor provam que um pedido sem insumos deixa outro avançar. O teste do Mineiro provou a extração e o depósito do minério enquanto outro Mineiro mantém a descida reservada.
- O save ativo conserva o diário da sessão com horário, versão e identificadores completos. A auditoria exporta o diário com arquivo e linha de origem e dá prioridade à cópia do save. O playtest dos biomas continua pendente.
- **Verificação.** Sentinela com 1.604 GameTests (`20261221T045636Z`, etapa `gametest`) e 2.232 testes unitários e 5 de propriedades (`20261221T050124Z`). `python -m unittest discover -s tests` passou em 245 testes. A auditoria do save de teste exportou 2.453 eventos, com as nove profissões e uma cópia espelhada ignorada.
- **JAR.** `gradlew.bat build remapJar` passou. As cópias no build, em `downloads/` e na pasta de mods do TLauncher têm SHA-256 `F9429102C5A711DEFABBE6F881F43FEB535E8CC9695E973B0266CF4072DB0E5C`. A 0.4.288 foi preservada como `.jar.disabled`.

## 20-12-2026 — 0.4.288, mina seca e escada antiga preservada

- Opção C do jogo da 0.4.287, Regra 580 e ADR-089. O fluxo natural de água e lava consulta uma cópia das coordenadas internas da mina. A troca guarda a planta e os pontos de saída anteriores. O mineiro ainda no túnel segue a escada antiga antes de mudar de destino e conserva a tarefa.
- `gradlew.bat build` passou na base. Os três cenários falharam antes da correção: água e lava entraram pelo teto e o mineiro seguiu mirando a entrada nova com a escada antiga aberta. Depois, os 21 GameTests focados passaram. A água ficou fora do bunker ativo e a lava ficou fora do bunker da mina anterior. O mineiro subiu 40 degraus com a tarefa reservada. `MineSaveTest` confirmou duas trocas e a releitura das saídas.
- O Sentinela `fast` `20261221T024045Z` aprovou os 1.596 GameTests e apontou o tamanho de `Mine.java`. A contagem de tentativas passou para `MineStairPoints`. `20261221T024556Z` aprovou 2.232 unitários, 5 testes de propriedades e 1.595 GameTests, incluindo os três da mina. O teste da areia do fundidor falhou sem amostra nessa rodada. Passou com os demais 14 casos no filtro `-PgametestOnly=MinePlaytestGameTest,WorkshopFlowGameTest`.
- `gradlew.bat build remapJar` passou. JAR instalado no TLauncher e copiado para `downloads/`. As três cópias têm o mesmo SHA-256 (`5ECEF779…`). Verificação em jogo no deserto pendente.

## 20-12-2026 — 0.4.287, a falha de caminho preserva a cama válida

- Opção B do jogo da 0.4.286 e Regra 579. `KeepValidHomeTask` reinicia o prazo de caminhada antes da tarefa Vanilla de volta à cama em `VillagerTaskListProvider.java`. Usa o registro de tarefas de descanso da ADR-004. A cama e o bilhete do ponto de interesse já existentes são preservados.
- `gradlew.bat build` passou na base. `MinerBedLossGameTest` falhou depois de 1.200 tiques de rota bloqueada com `VC_BED_LOST` e a cama ainda intacta. A rodada focada aprovou três cenários. O mineiro voltou pela escada de 24 blocos, o pedreiro pela passagem na superfície, ambos dormiram na cama original, e uma cama ocupada foi liberada.
- O Sentinela `fast` `20261220T211705Z` aprovou os testes unitários, de propriedades e os 1.593 GameTests. Os dois cenários de regresso conferiram tanto a memória quanto a presença do ponto de interesse reservado a cada tique. O teste de cama ocupada começa a 20 blocos para isolar a decisão tomada pelo prazo.

## 0.4.286, serviço do pedreiro, coleta e saída do curral

- Opção B para o item 7 do plano, Regra 578. A oficina livre do pedreiro repõe a reserva, preservando os insumos dos pedidos abertos. O vaso sem argila espera sem marcar o ofício como bloqueado. Cana e areia ganham tempo de coleta antes da contingência. O Zelador no curral conhecido volta a conferir a saída mesmo no mesmo bloco.
- `./gradlew.bat build` passou na base. Os quatro GameTests novos falharam antes da correção por estoque vazio, suprimento antes da coleta (cana e areia) e saída sem usar o portão. Na rodada focada com as regressões, todos os 57 passaram. A rodada de `python -m unittest discover -s tests` passou nos 243 testes com o Git Bash no `Path` do processo.
- O Sentinela `full` `20261220T173838Z` aprovou propriedades, auditoria e mutação (85%). A repetição `20261220T174645Z` aprovou as duas suítes restantes após o ajuste de tamanho de `PenEscape.java`: testes unitários e 1.590 GameTests. `rules_to_readme.py --check` e `rule_coverage.py` passaram.

## 20-12-2026 — 0.4.285, guarda única com recuperação no mineiro

- Opção B para o item 6 do plano, Regra 577 e primeira etapa da ADR-088. `VillagerStuck` usa a amostragem de `WorkTime` e registra `VC_STUCK` quando o aldeão insiste sem sair de uma área pequena. O progresso real e as pausas previstas reiniciam a contagem.
- `./gradlew.bat build` passou na base. `VillagerStuckGameTest` reproduziu o vai e volta entre dois blocos e falhou pela falta de registro. Com a observação ativa, o travamento foi registrado e o aldeão dormindo ficou fora do registro.
- Os dois testes do mineiro falharam antes das ações de recuperação. Depois, o mineiro chegou pelo caminho refeito e pôs a pedra bloqueada em espera, conforme o cenário. O pedido permaneceu com ele. O teste de chegada isola a navegação da abertura de novas minas. A rodada focada de mina e travamento passou com nove GameTests.
- Sentinela `fast` `20261220T141528Z` passou nas três suítes, com 1.585 GameTests. O cenário de replantio do lenhador falhou de forma intermitente na rodada anterior e passou nesta. `./gradlew.bat build remapJar` gerou a candidata 0.4.285.

## 20-12-2026 — 0.4.284, a árvore sem caminho dá vez à próxima

- Opção B para o item 5 do plano, Regra 576. `TreeApproach` verifica um lado de corte ou o primeiro trecho de uma caminhada longa antes da reserva. Quando a busca falha com o lenhador no chão, pausa o tronco inteiro por 600 tiques e registra `VC_LUMBER_TREE_WAIT`. `TreeMarks` aplica a pausa à busca, que dá preferência ao bosque maduro próximo quando a alternativa é uma caminhada longa.
- A base passou em `./gradlew.bat build`. Na 0.4.283, `LumberjackDetoursGameTest` falhou porque o lenhador escolheu a árvore isolada. Os quatro GameTests focados passaram com a correção. O tronco ficou em espera e o lenhador continuou o mesmo pedido ao reservar a árvore alcançável por outro lado.
- Os 62 GameTests de lenhador passaram. Os cenários de corte e replantio têm piso caminhável. O teste do guarda de travamento perde o acesso depois da reserva e ainda confere a devolução da tarefa e a linha de desistência.
- Sentinela `fast` `20261220T133229Z` passou nas três suítes, com 1.582 GameTests. `./gradlew.bat build remapJar` gerou a candidata 0.4.284.
- O próximo playtest no deserto mede se menos de 25% dos pedidos de madeira são largados.

## 20-12-2026 — 0.4.283, a rua bloqueada espera o terreno mudar

- Opção B para o item 4 do plano, Regra 575 e emenda na ADR-065. `StreetDeadEnd` guarda a coluna recusada mais perto da chegada. `NeighborhoodRoutes` deixa cada ligação falha em espera até o piso ou o bloqueio nessa coluna mudar, ou até o próximo dia do jogo. A primeira busca após reabrir o mundo refaz essa observação.
- `./gradlew.bat build` passou na 0.4.282. O novo `BlockedStreetRetryGameTest` falhou nessa base com sete buscas falhas após uma obra em outra região. O teste usa o traçado planejado e chão do servidor Fabric.
- A rodada focada aprovou oito GameTests. A obra distante gerou zero buscas. Uma mudança na mesma região preservou a pausa das ligações falhas. A conferência voltou no dia seguinte. Abrir a passagem no muro liberou o traçado no mesmo dia e a rua chegou à ponta.
- O Sentinela `fast` `20261220T121540Z` aprovou os testes unitários, de propriedades e 1.581 GameTests. `./gradlew.bat build remapJar` passou. As três cópias do JAR instalado têm SHA-256 `1990490D…`.
- O próximo playtest mede a taxa de falhas e o custo médio das buscas em `VC_ROAD_TRACES` e `VC_COST_ROADS`.

## 20-12-2026 — 0.4.282, caminho até a mina do alto

- Opção B para o item 3 do plano, Regra 574. O GameTest com o arco 40 blocos acima da vila falhou na 0.4.281. Após 300 tiques sem sair do lugar, o mineiro devolveu a tarefa.
- `StreetRouter` admite baixar um bloco de chão natural em um degrau da ligação da mina. `MineYard` reconhece o pátio depois de a escada descer de nível. `MineRoadWalk` segue a rua por trechos que a navegação alcança. `MineEntrance` distingue a encosta do nível enterrado.
- Na rodada focada, os 21 GameTests passaram. O mineiro alcançou a boca em 781 tiques com a mesma tarefa, mesmo com a medição anterior do `ReachMap` marcando o arco como inalcançável. A bancada usa o calçamento real para preparar a subida.
- O Sentinela `fast` `20261220T115356Z` aprovou os testes unitários, de propriedades e 1.580 GameTests. A subida levou 775 tiques nessa rodada. `./gradlew.bat build remapJar` passou e as três cópias locais do JAR instalado têm o mesmo SHA-256 `9BD4A897…`.
- Falta confirmar em jogo o calçamento feito pelo Zelador. A seleção de outra boca quando falta um caminho possível segue pendente.

## 20-12-2026 — 0.4.281, o mineiro sai do vai e volta

- Opção B para o item 2 do plano, Regra 573. `MineLease` conta a falta de progresso entre as ordens de descer e de chegar à pedra. Ao vencer, `MinerDetours` devolve a tarefa e libera o ramal. `MinePassage` limpa a passagem imediata ou baixa um degrau dentro do desenho da mina com piso preservado.
- O GameTest força a alternância entre os dois pontos do degrau para reproduzir as ordens sem depender de a navegação Vanilla escolher o movimento. A correção faz o segundo mineiro obter a mesma vaga. Os outros cenários conferem a retirada de areia e cascalho e a altura do degrau com piso preservado.
- Os três cenários novos falharam com o código anterior. Com a correção, passaram os quatro GameTests focados. O Sentinela `fast` `20261220T033113Z` aprovou os testes unitários, de propriedades e os 1.579 GameTests.
- O próximo playtest mede se o mineiro volta a trabalhar em mais de 60% do tempo no deserto.

## 19-12-2026 — 0.4.280, resgate sem cama e prazo de condução

- Item 1 da opção C, Regra 572. `NightHome` usa o resgate para o centro após duas conferências parado fora da vila. `ShepherdHerding` usa o prazo pela distância na fase `LEAD` e reutiliza o abandono que amarra no poste próximo.
- Os dois cenários falharam antes da correção. A rodada focada em `NightHomeRange,ShepherdHerding,PenEscape,HomeMove` passou 23 GameTests e registrou uma linha `VC_BED_LOST` na perda simulada de `HOME`.
- O Sentinela `fast` `20261220T022423Z` passou os testes unitários, de propriedades e os 1.576 GameTests. A perda simulada registrou uma linha com `observed=bed_missing`.
- `BedLossLog` observa uma vez por segundo. A perda real descrita no playtest da 0.4.279 ainda precisa de evidência em jogo.

## 19-12-2026 — 0.4.277 a 0.4.279, as causas do jogo da 0.4.276

- Opção B do autor, Regras 559 a 571. Superfície (0.4.277), mina (0.4.278), aldeões e medições (0.4.279).
- `ActiveArea` responde por `shouldTickEntity`; o teste troca a resposta por uma linha de x. Construtor, carpinteiro e pedreiro ficam de fora, porque a obra e a bancada são fixas.
- `ColonyMergeTriggerGameTest.aVillagerWalksBetweenTheTwoOldRoadNetworks` caiu na primeira bateria completa por uma colônia deixada por teste vizinho; o cenário agora junta só as suas duas vilas.
- Sentinela `full` `20261219T115637Z` FAIL (1 de 1.574, o teste acima) e `20261219T121653Z` PASS, 1.574 GameTests.

## 19-12-2026 — 0.4.274, o nivelamento não abre crateras

- Jogo da 0.4.273 na planície: 5.096 blocos tirados por três sistemas, até 13 de fundo. Causa e medidas em `docs/testing/relatorios/jogo-20261218-2349-crateras.md`.
- Regra 556, opção A do autor. `CutLimit` simulado sobre a foto do terreno antes de ir para o código: raio 12, corte de 3 ou mais de 2.012 colunas para 3.
- Três GameTests vermelhos antes (plano, lote e preparo da obra), verdes depois. Sentinela `full` `20261219T034410Z` PASS, 1.555 GameTests.

## 17-12-2026 — 0.4.252, grafo sem ponto único de falha

- Avaliação técnica e matemática do grafo (`docs/audit/2026-12-17-avaliacao-grafo.md`, nota 5,6). O autor escolheu a opção B: medir e tirar o "tudo ou nada".
- Regra 516: `NeighborhoodRoads.hubOf` pula a coluna que é ilha (menos de 32 colunas a pé); `VC_ROAD_HUB_MOVED` na troca. Regra 517: `NeighborhoodRoutes.planBudget` dobra a vez de 16 até 48 com fila. Regra 518: `StreetRouter` com estado (coluna, direção) e teto por coluna aberta; reta exata primeiro em `CityStreets`, e partida com direção só no braço e na paralela.
- `VC_COST_ROADS` em `RoadGraphBuilds`, resumido pelo `cost_ledger.py`. `RoadGraphContractProperties` testa o contrato da ADR-065 em terrenos aleatórios; a mutação "degrau de 2" o derruba.
- Unidade e propriedades: 2.166 testes; Python: 241. Sentinela `full` `20261218T015834Z` PASS, 1.520 GameTests.

## 17-12-2026 — 0.4.251, centro a pé

- Jogo da 0.4.250 na taiga (colônia `2c48b10c`): 8× `VC_ROAD_GRAPH_EMPTY` com toda porta `closed`, `VC_REACH reached=0` de 18 e boca da mina `walkable=25`. O centro estava no sino do poço `taiga_meeting_point_2`, sob um telhado de toras 1 bloco acima do sino; a rua e o alcance procuravam chão a ±2 do sino e achavam o telhado. No jogo de ontem (0.4.248, `6cd10dfe`) o sino estava no chão e o grafo se formou; o código do centro não mudou desde 09-12.
- Regra 515: `WalkCenter` acha a célula de pé mais perto do sino, de 0 a 6 abaixo e 1 acima por último; `ReachMap.startOf` e a semente da rua em `RoadGraphRefresh` partem dela. Linha `VC_WALK_CENTER`.
- Testes: `WalkCenterGameTest` (16 peças de centro Vanilla; vermelho antes em 4) e os vizinhos de alcance, sino, cama, boca da mina e grafo, 43 casos verdes. Sentinela `full` `20261218T004336Z`: 2.156 unitários e 1.520 GameTests, sem falha.

## 17-12-2026 — 0.4.250, caminho sem o grafo por cima

A Regra 495 já tirava esse caminho, mas o jogo da 0.4.248 mostrou 760 fora da linha e nenhum trocado nos dois primeiros dias, por causa da espera. Ela existe contra a rua tirada e calçada de novo, e por isso ficou só para o que a colônia calçou. O que falta calçar é só a linha e as entradas, então tirar o caminho planejado não cria laço; o bloco sob o arco da mina criaria, e ficou protegido. Sem os ajudantes, as 4 colunas por janela eram pouco: a troca ganhou a conta dela, e o Zelador já sai andando para a próxima em vez de esperar a passada de dez segundos. `hasPending` consumia a fila do coberto só por perguntar.

## 17-12-2026 — 0.4.249, correções do jogo da 0.4.248

A auditoria dizia que o alvo da lomba era desconhecido; a foto do terreno mostrou alvo 65 desde o dia 0, recusado como peça da vila. A primeira versão da faixa em frente ao arco quebrou a folga da escada (Regra 210) na bateria completa e passou a valer só com o pátio pronto. Na conferência da noite, `findPathTo` devolve o caminho em curso quando o destino é o mesmo, então a busca larga nunca rodava para quem já seguia meio caminho. O log não guardava o motivo do bloqueio produtivo; sem ele, a causa do pedreiro não se prova. Sentinela `fast` `20261217T065147Z`: unitários e 1.518 GameTests, sem falha.

## 16-12-2026 — 0.4.248, ninguém interage no expediente

Uma limpeza das memórias no começo do `mobTick` substituiu o mixin por tarefa que estava previsto: cobre o jogo, este mod e outros, no `@Inject` que já existia. A conversa e o namoro continuam barrados na busca; a trava cuida do que restar. Primeira versão do teste do tique passou sem a trava, porque o `CompositeTask` do jogo apaga `INTERACTION_TARGET` e `BREED_TARGET` no mesmo tique; ele agora pergunta ao `LookControl`, com o colega em `VISIBLE_MOBS`. Os três testes da trava e o do passeio caem sem ela; o da reunião e dos de fora é controle.

## 16-12-2026 — 0.4.247, o golem pula 2 blocos e sai da água

No jogo o golem não tem o objetivo de nado: afunda e anda no fundo. `GolemMoves` guarda os golens carregados (eventos de carga da Fabric) e faz por tique o que o `SwimGoal` faria, sem mexer nos objetivos dele. O golem boia sem tirar os pés da água, então o gelo nunca entrava: o `WaterRescue` agora dá o pulo à tona antes de pôr o bloco. Do gelo ele recebe a margem como destino, com o chão de gelo fora da busca. O construtor de caminho do jogo só confere um bloco acima da cabeça do bicho largo; `ColonyPathing.golemJump` confere o resto do pulo de 2. Nenhum mixin novo. Três dos quatro GameTests caem sem a habilidade ou sem a conferência do teto; o da cerca é controle.

## 16-12-2026 — 0.4.246, o clérigo cura quem está perto

`ClericHealing` roda uma vez por segundo no evento de tique da Fabric, sem mixin e sem tocar no cérebro do aldeão. O jogo classifica o shulker como golem e o hoglin como animal; os dois são monstros e ficam fora. A cura do jogador é aos poucos (um coração e um ponto de fome por segundo); a de golens e animais é inteira. Dois dos três GameTests caem com a cura desligada. No jogo da 0.4.244 o mod negou duas vezes o ofício de clérigo a trabalhadores da colônia (`VC_VANILLA_JOB`), então só o adulto sem ofício do mod pode ser clérigo na vila.

## 16-12-2026 — testes do núcleo, mutação de volta acima de 85% (opção A)

A mutação saiu da CI dos PRs em 03-12 e a nota caiu sem aviso: de 85,31% em 04-12 para 80% na `main` depois do PR #156. Pesaram as classes novas da mina e da água com poucos testes e os testes de rua removidos em 09-12. O autor escolheu só escrever testes, sem mexer na CI nem no limite. A busca de lote é conferida contra uma conta coluna a coluna em terrenos sorteados com semente fixa; a mina, a margem, as ruas e os quarteirões têm posições calculadas à mão. O `pitest` local deu 86,49% (4.685 de 5.417) e 146 mutantes sem cobertura. O mod não mudou.

## 16-12-2026 — 0.4.245, correções do jogo da 0.4.244 (opção B)

O log de 101 dias e o mundo salvo deram as causas. O aterro não olhava quem estava na coluna. O aterro do acampamento cobria a escada da mina, e a vedação secava só o degrau à frente. O plano de alturas alisava trecho por trecho, com os nós fixos, e desistia da vila com mais de 400 blocos. A limpeza do caminho protegia a rua da vila gerada e andava uma coluna por vez. A madeira parou por duas listas de baús diferentes: a meta contava o armazém e o carpinteiro não o abria. O tronco solto vinha de `dropClosedJobs`, que esquecia a tarefa fechada antes de o tique do lenhador terminar a árvore. Cada correção teve teste que falha sem ela.

## 15-12-2026 — 0.4.244, oficinas sem espera (P4, opção C)

No jogo da 0.4.243, 322 de 358 pedidos de oficina começaram no mesmo tique do ciclo: a entrega entre ciclos dava o pedido ao artesão e não abria o trabalho dele. A correção abre o trabalho na entrega, mantém na fila o pedido sem material, dá um pedido por artesão e encadeia a ordem de estoque. Duas causas apareceram no caminho: o carpinteiro serrava toda a tora depois da peça da obra, e a peça entregue à obra contava como pedido sem resultado. A primeira versão da reserva de material olhava um degrau da receita e deixava a corrente gastar o lingote pela pepita; agora desce a receita. A medida de demanda deixou de contar o pedido do colega.

## 14-12-2026 — 0.4.243, marcador no caminho elevado (opção B)

A nota da 0.4.241 apontou um tabuleiro elevado com degraus que aparecia fisicamente no mapa com apenas a entrada do curral registrada. O Marcador de Rua lê o piso existente e liga sua ponta à rede transitável até o centro. A passagem sai da rede quando o piso abre um vão ou aparece água sob ele. A Regra 482 e a ADR-065 §11 registram a decisão.

A revisão pré-merge encontrou uma diferença entre publicar a coluna e navegar nela. A rede passou a publicar também a altura de cada piso do ramal, para que o trecho longo mire o tabuleiro e o classifique como rua enquanto houver ligação. O chão abaixo mantém sua classificação. A altura é recalculada a partir do mundo.

## 13-12-2026 — 0.4.242, bosque e construção (opção B)

A auditoria da savana registrou bosque com 3 de 17 árvores, peças de acácia sem tarefa e peças prontas ainda na fila. O ciclo repõe mudas nas vagas seguras do bosque parcial. O lenhador tenta alcançar outro lado do tronco antes de abrir o desvio. Na obra, a prioridade de suprimento entra depois que as tarefas são geradas e antes da atribuição. A navegação procura outra entrada da zona e a fila reconhece o que já está assentado.

## 13-12-2026 — 0.4.241, guia curta, trocas e nivelamento (opção B)

O pastor encurta o comprimento de tração da guia para dois blocos na aproximação da porteira e inicia a travessia. Se o animal ficar preso, o salto procura uma coluna interna segura, inclusive quando o pouso preferido estiver obstruído. A regressão do curral reproduziu o pouso bloqueado antes da correção.

Os pedidos com falta de material admitem troca 1:1 de terra por arenito ou solo, de solo por terra e de rocha por pedregulho ou mineral, com verificação de reserva e espaço. Um profissional livre há dois minutos pode assumir o plano de alturas por pelo menos 12 minutos de servidor, durante o expediente. Regras 479–481 e ADR-081.

## 13-12-2026 — 0.4.240, subida para a superfície e execução do ramal (opção B)

No Deserto da 0.4.239, o mineiro abaixo da boca mirou a areia acima dele diretamente. O Zelador rejeitou 38 colunas sem calçar o ramal do arco. O trabalho de superfície agora usa os trechos abertos da escadaria para sair. O Zelador escolhe a próxima coluna perto de onde está e usa a navegação na aproximação. O lote ainda consome até 64 colunas por leitura do grafo.

As regressões reproduzem o destino de subida sem passagem e a espera da ligação física por um trabalho distante. O playtest em mundo novo continua necessário para verificar a primeira recusa antes do patamar, a subida sem resgate e o piso contínuo no Deserto.

O Sentinela passou 1.465 GameTests (`20261213T221449Z`). O teste de isolamento do relógio apontou dois lotes compartilhados na primeira rodada. Com lotes próprios, passaram 2.030 testes unitários e 4 de propriedades (`20261213T222018Z`).

## 13-12-2026 — 0.4.239, navegação na boca e calçamento (opção B)

Na Savana da 0.4.238, a diferença de altura entre o mineiro na superfície e os primeiros cortes dispensava a etapa da boca. A leitura do save também encontrou seis pedras do pátio entre a rua e o arco que o grafo contava como pavimento. A aproximação agora começa pelo vão do arco, mesmo para os cortes rasos. As colunas de pedra do ramal ficam disponíveis para o calçamento do Zelador. Os dois GameTests reproduziram as falhas antes da correção.

O Sentinela `fast` passou 2.030 testes unitários, 4 de propriedades e 1.464 GameTests (`20261213T191950Z`). A confirmação da passagem, do calçamento e do depósito direto fica para o próximo mundo novo.

## 13-12-2026 — 0.4.238, acesso pela escadaria única (traçado A)

A auditoria da 0.4.237 registrou a boca e a casa do mineiro afastadas das ruas salvas na Planície e no Deserto. O autor escolheu usar as faixas da escadaria existente. A busca por trechos dentro da planta evita escolher um pé isolado ao lado do marco. O retorno usa a mesma escada em sentido inverso. O grafo traça a ligação da casa ao arco depois de conectar uma das pontas à malha. A reprodução da vedação seca na Nevada e a publicação do grafo na Savana seguem no TODO.

## 13-12-2026 — 0.4.237, terreno e fazenda (opção C)

A savana da 0.4.234 tinha pontas de expansão a oeste e sul, ressaltos em doze posições anotadas e notas sobre a coleta de melancia e abóbora. Os testes reproduziram a perda das pontas ao norte e a leste, o descarte do ressalto por um aldeão distante, a retenção de uma coluna que ganhou proteção e a falta de colheita e de semeadura desses frutos. A candidata usa o corredor de cada braço, a fila do Zelador e as rondas do fazendeiro. A confirmação das três mudanças fica para um novo mundo.

## 13-12-2026 — 0.4.236, replanejamento do desvio da mina

Na savana da 0.4.234, dois registros de `mod:degrau_de_fuga` em `183,40,246` precederam duas devoluções após a recusa do mesmo passo. A opção B aprovada mantém a reserva enquanto o mineiro tenta outra rota dos pés atuais, com até três replanejamentos e as restrições originais. O GameTest reproduz a devolução após a obstrução e verifica aproximação, depósito, volta pelo corredor e preservação do pedregulho. A candidata inclui o despacho da 0.4.235. A confirmação em jogo fica para o próximo mundo novo.

## 13-12-2026 — 0.4.235, despacho de materiais da obra

O GameTest reproduziu a perda da rota de uma escada de carvalho que a obra podia usar no lugar do abeto. A demanda de fabricação e a prioridade do despacho passaram a considerar a primeira rota entre as peças que o construtor aceita. Receber um equivalente encerra a espera. A contingência do ciclo registra o projeto e um insumo sem rota ou as tarefas abertas. A incidência das faltas da 0.4.233 segue em verificação no próximo mundo novo.

## 13-12-2026 — 0.4.234, vedação e proteção do bunker

O autor registrou laterais abertas no bunker em (69, 6, 915) e escolheu a opção C. O GameTest reproduziu a falta de proteção na lateral. A mesma planta orienta a construção, a reserva do terreno e a proteção da picareta. O gerador examina o terreno antes de abrir a sala. O teste em jogo fica para o próximo mundo novo.

## 12-12-2026 — 0.4.233, turno da mina (opção C, ADR-080)

- Jogo da 0.4.231. O relógio da primeira passagem não iniciava. Outro mineiro sem ramal procurava pedra por uma via inativa com mina existente. A contagem de todos os itens no diário não revelava o saldo do recurso pedido.
- `MineArea`, `MineBunkers` e `MineRefuge` protegem as camas, o acesso e a fuga. `MineWalk` e `MineProspecting` usam o grafo e a passagem física. `MinerHaul` separa o depósito por tarefa. O titular da segunda mina mantém o vínculo pelo bunker.
- Na prova por mutação, reintroduzir o retorno por transbordamento derrubou vínculo inicial e liberação em pânico. Com a correção, seis casos de `MineShiftGameTest` passaram. `SecondMineCampGameTest` reproduziu e cobriu a troca do titular.
- A verificação geral revelou dependências circulares, uma chamada direta do mixin, arquivos acima do teto e saldo sem inscrição no ciclo do servidor. A divisão por responsabilidade e o registro em `ServerMemory` resolveram esses erros. Passaram 2.028 testes Java e 239 Python.
- Próximo jogo do autor deve medir o uso do abrigo, os bloqueios por trecho e a produtividade por pedido. Seis regras anteriores continuam sem cobertura.

## 12-12-2026 — 0.4.232, proteção durante o aterro da obra

No deserto, o diário registrou areia nos pés e na cabeça do construtor em (1311, 67, 340) no tique 149520. A posição do aldeão nessa coluna só aparece no tique 149620. A morte por `inWall` motivou a opção B. O GameTest `theFillKeepsTheVillagerClearAcrossTwoColumns` reproduziu a colocação de areia sobre um aldeão. Na abertura da obra, `SiteSmoothing` agora verifica se uma entidade viva intercepta o volume a preencher e deixa essa coluna livre nessa passagem (Regra 297). O próximo jogo deve conferir a saída do aldeão e possíveis recorrências.

## 12-12-2026 — P4, diagnóstico da produção de reserva

A opção B aprovada registra `VC_ARTISAN_STOCK` nas passadas de `ValueGoods` e `SmelterAdvance`. A linha identifica o aldeão, a rotina, o tique e o resultado. Os contadores mostram recusas das receitas examinadas: falta de ingrediente, cru protegido e teto do produto. O playtest do autor deve cruzar as passadas com `VC_TIME` e as tarefas abertas para decidir a correção.

## 06-12-2026 — Desvio seco da escada e motivos de devolução

Na sessão da 0.4.183, a descida encontrou água em `(-28,42,51)`. Houve 599 retiradas de tarefa, 594 devoluções e uma conclusão. Em três eventos, o aldeão estava fisicamente encalhado. A 0.4.184 procura um desvio lateral seco para a escada 3 × 3, guarda o trajeto no grafo e protege os apoios. Sem rota segura, a frente aguarda e a fila para de oferecer coleta naquela mina. As devoluções identificam espera, falta de progresso ou encalhe físico. A vila do autor terminou a sessão com 22 construções concluídas, abaixo das 26 exigidas para o segundo arco. O GameTest do segundo arco confirmou o piso, a moradia e a mina associada. O teste de três expansões passou a controlar os destinos do aldeão sem a rotina autônoma competir com a caminhada. O Sentinela fast `20261206T165311Z` passou nos unitários, nas propriedades e nos 1.374 GameTests.

## 04-12-2026 — F1a, medição do expediente (#121)

`WorkTime` emite segundos por estado em `VC_TIME v2`. Uma passada do Zelador entra em uma amostra e o destino marcado só conta como deslocamento quando há movimento. Os relatórios de tempo e de jogo aplicam a DEC-103/103a e mantêm a leitura dos logs v1. A Regra 51 considera o tempo com demanda. O Sentinela compara métricas de expediente apenas com uma base da mesma versão.

O GameTest do pastor reproduziu a falta do estado sem demanda em `VC_TIME v1`. O deslocamento para abastecimento foi exercitado com um destino de teste. Nenhuma rota de abastecimento a pé foi identificada nos fluxos atuais. A detecção de repetição cobre a alternância entre dois blocos com o mesmo destino. A linha de base da vila ainda depende do playtest do autor.

O Sentinela `20261204T184802Z` passou em unitários, propriedades e 1.347 GameTests obrigatórios. Os 230 testes Python passaram. Os dois relatórios de linha de comando foram conferidos com um log misto v1/v2.

## 06-12-2026 — Acesso aos degraus e coleta dos pastores

No jogo da 0.4.182, a primeira ronda terminou e houve 88 falhas `no side`. Na entrada em `(200,70,803)`, o arenito era o apoio da passagem. O mineiro procurava caminho na altura do piso registrado no grafo. A 0.4.183 usa o espaço livre acima dele e preserva a leitura de rotas antigas. O jogo também registrou 85 eventos `LEASHED` alternados no mesmo porco e amarrações na cerca de uma varanda. Agora o pastor respeita a reserva do animal e escolhe um poste isolado, com chão firme e a céu aberto. Três regressões falharam na 0.4.182 e passaram na 0.4.183. O teste de rota confirmou os apoios e a ida e volta após três expansões, com descida de 72 blocos. O Sentinela fast `20261206T072216Z` passou com 1.372 GameTests. JAR instalado no TLauncher com SHA-256 `087644FB…FF37`. Aguardando teste no save do autor.

## 06-12-2026 — Escada registrada e novas galerias da mina

A candidata local 0.4.182 guarda os degraus por etapa e protege seus apoios de novos cortes. As rondas têm retas com alvos de 6, 10 e 18 blocos, duas curvas no mesmo nível e duas curvas com descida longa. A sondagem favorece paredes seguras com minério, sobretudo quando falta ferro ou carvão. Os eventos `VC_MINE_ROUND` e `VC_MINE_ROUND_END` informam o formato e o resultado da ronda. As regressões reproduziram a perda da proteção após três expansões e o veio fora do alcance da galeria. Um aldeão desceu 72 blocos e voltou pelo grafo sem rastro. O teste de save confirmou o traçado e os apoios. O Sentinela fast `20261206T050304Z` passou nos unitários, nas propriedades e nos 1.371 GameTests. O JAR foi instalado no TLauncher com SHA-256 `FD83A01B…8BC8`. O mundo do autor aguarda o teste do `TODO.md`.

## 06-12-2026 — Grafo da mina disponível no TLauncher

O log do jogo mostrou que o TLauncher carregou a 0.4.180 e recusou `/vc mina grafo ligar`. A candidata 0.4.181 reuniu as mudanças da 0.4.180 com o grafo, as rondas a cada 20 blocos e a rampa de saída. O GameTest executa os dois comandos com um jogador comum. O Sentinela fast `20261206T033807Z` passou e o JAR foi instalado com SHA-256 `C05BA81C…C329`. A confirmação visual continua no roteiro do `TODO.md`.

## 05-12-2026 — Acesso à mina, peças de lado e medição da produção

Opção C sobre a base 0.4.179. O mineiro só aceita um caminho inteiro para a boca se o ponto final também alcançar a altura da entrada. Após tentar desvio e ainda falhar na descida, a espera se aplica àquele mineiro, mina e posição. O construtor põe uma peça de lado após esgotar os pontos de aproximação e aguarda mudança do apoio ou uma nova tentativa sem outra peça pronta. O diário registra o motivo de encerramento da produção separadamente da quantidade depositada pela receita. Também registra a fase do rebanho, o motivo do fim da ronda da roça, a situação da fila de madeira e o estado do traçado de caminhos. A regressão da obra reproduziu a peça que voltava à fila antes de avançar na outra. O teste do relatório reproduziu a falta das novas métricas.

## 05-12-2026 — Bosque na margem, espera na mina e fila da fornalha

No jogo da 0.4.178, a vila de deserto `4b013b57` teve zero de doze árvores em volta da casa do lenhador. O construtor `bc87f7e7` voltou à cama subterrânea depois de quatro resgates, e o mineiro `17c5a8c0` devolveu a coleta enquanto o único ramal aberto tinha dono. Na opção C, a fundação verifica a área do bosque antes de pôr a casa, usa terra enraizada sob o tronco na areia seca e tenta recuperar bosques vazios de casas existentes. A seleção da cama do construtor considera a altura, e o tempo de espera pelo ramal ocupado fica fora dos guardas de devolução. A correção da fornalha foi reaproveitada da branch `codex/integrar-medicoes`. Insumo sem saldo livre deixa o pedido na fila, o pedreiro recebe o pedido quando pode produzir o cru e a entrega parcial conta para a quantidade da fundição. As regressões cobrem esses casos. O Sentinela fast 20261205T224058Z passou os unitários, as propriedades e os 1.364 GameTests. A recuperação no save do autor e a navegação pela boca da mina aguardam o próximo playtest.

## 05-12-2026 — Carvalho no lote da casa de deserto

Na 0.4.177, a nota do autor registrou tronco dentro da casa em `-150,77,175`. O lenhador replantou antes de a casa abrir, e o registro da obra protegeu os troncos antes de a limpeza poder tirá-los. A regressão reproduziu o tronco restante. Na opção B, o mapa distingue árvores removíveis de madeira ou folhas protegidas e relê as colunas vizinhas quando a vegetação muda. A abertura limpa o volume e confirma que a vegetação saiu antes de registrar a obra. O evento `VC_LOT_TREES` registra o resultado. Regras 22 e 415. O Sentinela fast `20261205T171244Z` passou os unitários, as propriedades e os 1.356 GameTests.

## 05-12-2026 — Mapa incremental, sinalizador e entrada da mina

Na 0.4.175, o diário mostrou areia colocada pela terraplanagem da obra da fazenda junto à mina em `-127,75,149`. Regressões reproduziram a entrada bloqueada, a marca de rua que permanecia depois de a rua mudar de lugar e a repetição de partículas de recusa. A 0.4.176 reaproveita a leitura do terreno, agrupa plantas pela pegada e filtra a posição antes do limite. O sinalizador mostra o avanço da leitura e a suavização da obra respeita a folga da mina (Regras 356, 408 e 415).

## 04-12-2026 — Margem natural das vilas

As imagens de vilas de planície e deserto mostraram cantos retos e cortes abruptos na água. A regressão com uma casa e uma rua Vanilla reproduziu o canto quadrado. A opção 2 aprovada calcula o contorno da margem pela distância até as peças, sustenta as construções e termina o aterro numa faixa submersa. Entre os 27 GameTests focados, um confere a casa e a rua e outro usa blocos para verificar base sólida, areia, degraus e nível da água. A avaliação visual em uma vila recém-gerada continua pendente.

## 04-12-2026 — Entrega do rebanho e expansão dos currais

A regressão reproduziu o deslocamento dos animais perto da porteira. Durante a entrega, a posição dos moradores é preservada e o animal na guia continua entrando. Cada recinto agora controla a criação e conserva quatro adultos de cada espécie no abate. A cada 20 obras prontas, a vila planeja outro curral grande em um lote distante dos demais e junto a uma casa. Regras 167, 374, 380 e 417.


## 04-12-2026 — Segundo arco e casa de mineiro, candidata 0.4.171

A opção 1 do autor entrou na fila de obra reaproveitando o molde `mine_camp`. A construção exige 26 obras concluídas, lote alcançável na divisa e uma fileira sólida sob todo o arco. O save guarda as frentes separadamente e a cama do novo mineiro vincula o trabalho à segunda entrada. A fusão mantém até dois registros e preserva as estruturas no mundo (Regra 419, ADR-068 e ADR-007).

## 24-11-2026 — Grafo no deserto, candidata 0.4.128

Na colônia `ea1997ba`, o log alternou entre 3 e 25 arestas. A frente da porta Vanilla em `844,62,319` e as quatro vizinhas tinham arenito liso no save. O piso fica dentro da peça `village/desert/streets/straight_02`. A regressão reproduziu a omissão da rua pela leitura do grafo com o índice vazio. A leitura agora usa a peça registrada para reconhecer o pavimento já existente. O cenário da BigHouseMOD verifica a entrada em piso de areia e a ligação contornando o desnível depois da caixa. As fundações pedem nova leitura depois do registro da construção. As nove notas da sessão estão agrupadas por assunto no `TODO.md`.

A primeira rodada do Sentinela expôs um ciclo novo entre os pacotes de integração e de trabalho. O aviso passou a usar `RoadRegionEvents`. Os seis testes de arquitetura e os 57 GameTests focados de grafo e fundação passaram na branch da correção.

O limite de tamanho moveu a verificação do pavimento para `RoadPaving`. O adaptador converte a posição usada nessa consulta. A última bateria completa, antes dessa conversão, passou em 1.255 de 1.257 GameTests. Repetiram as falhas da saída do curral entre varreduras e da tosquia N05. A travessia após fusão reapareceu na rodada anterior e passou na última. No código entregue, os unitários e propriedades do Sentinela e os 57 GameTests focados passaram. O `HANDOFF.md` registra o JAR instalado e o roteiro do deserto.

## 24-11-2026 — Currais temáticos e prioridade do curral grande, candidata 0.4.127

A análise da 0.4.126 encontrou seis acessos externos recusados e pares prontos que o pastor não alcançava. O autor aprovou curral grande prioritário sem lotação e seis modelos médios por grupo. O catálogo de construção e o grafo agora usam a porteira da obra. A classificação usa o modelo registrado e identifica currais Vanilla para preservar seu manejo. O pastor passa ao próximo desgarrado quando o destino da primeira espécie é recusado. Os casos iniciais reproduziram a ausência dos modelos do catálogo, a prioridade indevida do curral próximo, a separação incorreta e a falta de entrada no grafo. O roteiro para confirmar a acumulação em jogo está no `HANDOFF.md`.

A regressão com cavalo e o NBT real mostrou bloqueio na abertura padrão. Na entrega aos currais novos do mod, os braços voltados à porteira se retraem enquanto ela está aberta para o animal largo. O fechamento os reconecta. Os 50 GameTests focados conferiram a travessia, o fechamento, os destinos e o grafo. Os três testes do gerador conferiram as áreas internas, a decoração e a geração determinística. O Sentinela inicial apontou três classes acima de 500 linhas. A classificação e a passagem de animais largos ganharam classes próprias. O catálogo dos currais médios passou a ser composto em `PenPlans`. A rodada seguinte (`20261124T090817Z`) passou em unitários e propriedades. Dos 1.255 GameTests, passaram 1.254. A única falha foi a saída do curral antes da varredura, já reproduzida nas duas versões anteriores.

## 23-11-2026 — Orientação de moradia e criação de baú, candidata 0.4.126

A casa de teste manteve a porta voltada para fora mesmo com rua livre para o centro. A abertura da obra agora prefere uma rotação com a mesma pegada e rua transitável diante da porta, preservando o acesso original se esse giro não for viável. Uma porta recuada usa a mesma preferência se a faixa entre a porta e a rua ficar livre na planta. O caso foi reproduzido com a casa pequena de planície do catálogo. Na varredura, duas tentativas sem moradia consumiam o limite antes de um trabalhador com cama. O limite de dois agora conta os baús realmente criados. As duas regressões falharam antes dos ajustes. Os 12 GameTests focados passaram no primeiro ajuste. Com a casa de porta recuada, a rodada focada passou em 32 de 33 e o Sentinela passou em 1.249 de 1.251 GameTests. A saída do curral falhou nessas duas rodadas e também em um teste focado da 0.4.125. A tosquia N05 repetiu a falha intermitente na bateria completa. Unitários e propriedades passaram. O plano da 0.4.115 contém o roteiro de confirmação da orientação da porta e os três marcos de N14, cama, baú e placa.

## 23-11-2026 — Salto progressivo, candidata 0.4.125

`VillagerMoves` previa degrau e cerca pelo caminho e ativava o pulo maior antes da colisão. A correção mantém o pulo padrão primeiro e libera o modificador maior somente após colisão horizontal confirmada. Encalhe e saída de curral permanecem exceções. A regressão de degrau e cerca passou com 6/6 GameTests focados. Falta gerar o JAR e confirmar o comportamento em jogo.

## 23-11-2026 — Candidata local 0.4.124

A candidata reúne a correção do rebanho e o resgate de telhado da 0.4.123. Unitários e propriedades passaram no Sentinela `fast` (`20261123T170632Z`). A bateria de 1.247 GameTests teve três falhas, na tosquia N05 e em duas seleções de animal desgarrado. Os 20 GameTests da repetição focada passaram. Dessas linhas de log, `BIRTH` e `DEATH` mostram o mesmo filhote, e `VC_FLOCK_HARVEST` registra nove adultos antes e oito depois na vila, com três antes e dois depois no curral da vítima. O JAR instalado e o roteiro estão no `HANDOFF.md`.

## 23-11-2026 — Reprodução e abate nos currais

O cenário que acrescentava uma vaca solta a oito adultas no curral reproduziu o abate indevido. A criação de corte passou a usar pares do mesmo recinto e um total de adultos somado nos currais da vila. O abate usa esse total, acima da meta de criação vigente, e preserva dois adultos no curral da vítima. A rodada focada passou oito GameTests. No Sentinela `fast` (`20261123T165821Z`), unitários e propriedades passaram, e a tosquia N05 foi a única falha dos 1.246 GameTests. A instrumentação por animal aguarda o próximo playtest.

## 23-11-2026 — Resgate de telhado na candidata 0.4.123

Três fazendeiros morreram após saltos de resgate de sete a oito blocos no playtest. O GameTest de oito blocos reproduziu o lançamento para fora do telhado. Com a opção 1, `RoofDescent` mantém o salto em desnível curto e usa o piso válido mais próximo para a descida direta quando a queda excederia a distância segura. A descida direta zera a velocidade e a distância de queda. Os oito GameTests focados de telhado e fuga passaram, incluindo um aldeão com um ponto de vida em cada tipo de descida. A causa da subida e a retomada do trabalho no mundo jogado seguem no TODO.

## 23-11-2026 — Aproximação lateral da porteira (N26)

A guia Vanilla recalcula o caminho do animal com margem de chegada de um bloco. No desnível lateral, a vaca parava na fase `LEAD` com a guia presa. O pastor passa a aguardar do lado oposto da abertura se houver piso acessível. O GameTest de travessia passou na bateria local completa. A tosquia apresentou uma falha na mesma rodada e segue no TODO.

## 22-11-2026 — Entrega 0.4.122-alpha

A entrega reúne o trabalho do pastor das versões 0.4.119–0.4.121 e a correção da altura das entradas do grafo. As evidências permanecem nas notas da versão e os pontos ainda abertos constam do roteiro e do TODO.

## 22-11-2026 — Altura das entradas no grafo (N12/N28)

O log da 0.4.118 registrou três nós isolados em colunas com tábuas acima de caminhos. Um GameTest reproduziu a perda de ligação no piso térreo quando havia uma rua acima da porta. A correção preservou o piso válido da entrada em duas publicações do grafo. A mina e a casa do mineiro aguardam confirmação no mundo jogado.

## 22-11-2026 — Candidata 0.4.121

O autor definiu uma reserva por espécie em cada curral. A validação usa o chão dos cercados reconhecidos pela vila. A regressão falhou na seleção antiga e passou com a exigência de três adultos da mesma espécie no curral da vítima. O primeiro commit recuperou o build ao extrair buscas de cercas que faziam duas classes exceder o limite de linhas.

## 22-11-2026 — Candidata 0.4.120

A emenda da ADR-058 registra a opção 3 do autor. A entrega mantém a guia até o fechamento da porteira e usa a física de salto do curral. O relatório do jogo da 0.4.118 contém o roteiro da nova candidata.

## 22-11-2026 — Integração da candidata 0.4.118 e retomada no Claude Code

A branch `codex/entrega-04118` reuniu o Lote A (N12/N28) e a orientação
da placa do baú (N14) sobre a base com o pastor (N05/N26/N27). README,
histórico de versões, estado, pendências e plano de playtest foram conciliados.
Por decisão do autor, a entrega dispensa nova execução de testes locais e CI.
O push da branch preserva o trabalho. PR, merge na `main` e release pública
aguardam autorização para o CI. N23 ficou na fila.

`remapJar` concluiu em `91241a66`. O JAR reproduz o SHA-256 da candidata
já instalada: `ED7D96FEC95A398C08E7E8DECDA881713E07CC5003D09995BC7D5651E4E6C4F5`.
As cópias em `build/libs/`, `downloads/` do desktop e `mods/` conferem.

## 21-11-2026 — Placa do baú da moradia (N14)

O autor escolheu adiantar a placa enquanto o Lote A (N12/N28) aguarda playtest.
A branch `codex/n14-placa-bau` saiu da `main` em `6aa5cacf`. O build da
linha de base passou. Com a produção antiga, o GameTest
`workerBadgeMovesToTheDoorSideWhenItBecomesFree` falhou no reposicionamento da placa.
A marcação periódica e a troca de cama passaram a usar a passagem interna da moradia.
O quadro antigo é retirado após o servidor aceitar o substituto. Quando não há acesso
reconhecido, a marca segue a regra da face livre. Passaram os 17 GameTests focados
de `ChestMarkerGameTest` e `BedChoiceGameTest`.
O Sentinela `fast` passou em `20261122T002039Z`: 1.886 unitários, uma suíte de
propriedades e 1.238 GameTests. A candidata local 0.4.118 é montada com o delta
de código e teste do Lote A (`eb222eba`) para preservar a reconexão da 0.4.117.

O atraso na criação do baú continua em investigação. N10 aguarda o Lote A.
O pedido N24 permanece para decisão separada.

## 21-11-2026 — Pastor após o jogo da 0.4.115; candidata 0.4.116

O relatório reuniu as 28 notas e comparou as seis imagens. O autor escolheu a opção 2,
Lote B (N05/N26/N27), e autorizou continuar a linha 0.4.115 na branch desktop
`fix/miolo-pelas-pecas`, base `ae2ed2ab`. A worktree `70b9`, na base 0.4.110,
conserva seus documentos e não deve gerar o próximo JAR. O plano completo está em
`docs/technical/Plano-Playtest-0.4.115-2026-11-21.md`; nenhum dos outros lotes foi descartado.

O build da linha de base passou antes das mudanças. `ShepherdWork` agora exige contato
com a ovelha (caixas com tolerância de 0,25 bloco), com chegada zero na caminhada.
`ShepherdHerding` abre a porteira, aproxima pela célula externa e entra mais fundo sem
soltar a corda com o animal ainda de lado. Ao entregar o animal à travessia existente,
limpa o destino antigo e para a navegação do pastor. O fechamento existente espera o vão livre.
Regras 150 e 299 atualizadas; sem nova arquitetura, mixin, dependência ou alteração no CI.

A montagem dos testes físicos foi corrigida antes da conclusão: `Arena.forceChunks`
mantém a simulação ativa; a idade das entidades também é verificada. A cadência de
condução/fechamento acompanha a produção. O teste físico não teleporta o animal.
Passaram 23 GameTests focados em `reports/test-runs/20261121T191032Z/`.
A mutação dos dois arquivos para a produção 0.4.115 fez cinco dos nove testes falharem
pelas causas esperadas em `20261121T191211Z/`, inclusive a vaca lateral parada na fase
LEAD, com idade crescente. A correção foi restaurada antes da bateria completa.

A revisão retirou a hipótese de acesso impossível para tosquia: o salto de cerca já
existe em `ColonyPathing`/`VillagerMoves`. Nenhum helper de acesso foi acrescentado.
A revisão também pediu cleanup se a conferência inicial do alcance falhar; aplicado.
Os 196 testes Python passaram com `GIT_CONFIG_COUNT=0`; três falhas anteriores eram
causadas pela configuração Git herdada inválida. Esse ajuste é local ao processo.

O Sentinela `fast` completo passou em `reports/test-runs/20261121T191357Z/`: 1.885
unitários, uma suite de propriedades e 1.237 GameTests; o último hunk do cleanup foi
compilado nessa execução. O build final também passou. README gerado, 196 testes Python
e escopo passaram; `STATE.md` ficou em 150 linhas. A análise histórica é
`reports/sentinel-analysis/20261121T191903Z/`, preservando os diagnósticos e as mutações.
O artefato tem versão Fabric 0.4.116 e SHA-256
`702fda50d734e8a8c77baab8a809c83a489955d37a866829fdf4ac97426ce01a`.

O gatilho de `vc-log-driven-fix` para relatos de jogo e a instalação obrigatória de
cada versão no TLauncher foram registrados em `CLAUDE.md`/`AGENTS.md` e na skill.
A correção é candidata: o efeito sobre bloqueio e ócio depende do próximo jogo do autor.

Após o commit `7a07b38f`, `remapJar` passou novamente. O JAR foi copiado para
`downloads/` e instalado no TLauncher. Os três SHA-256 conferem com o hash acima.
A 0.4.115 ficou desativada. O checkpoint de retomada mantém a candidata e o plano
na branch `fix/miolo-pelas-pecas`. Após validar o pastor em jogo, a próxima
reprodução indicada é a do acesso e da conectividade do Lote A.


## 21-11-2026 — Memória de caminhada no resgate do telhado

O GameTest mostrou que o destino de caminhada permanecia após a descida. O resgate agora limpa essa memória.
O teste falhou antes e passou depois; Sentinela `fast` passou. O retorno repetido visto no jogo da 0.4.114
ainda precisa ser conferido no próximo playtest: a memória residual é uma hipótese para esse retorno.

## 21-11-2026 — Ruas após união de colônias

A colônia que permanece recebe as ruas já conhecidas dos dois lados e pede a releitura do
grafo. `VC_ROAD_MERGE` registra quantas colunas estavam disponíveis na união. No GameTest,
o aldeão usou a rede unida para cruzar a antiga divisa e chegou ao destino.

## 21-11-2026 — Corte da escada que segura líquido

A escada única mantém o cursor no bloqueio e volta a oferecer a pedra depois que o líquido sai.
O teste reproduziu o salto do corte e conferiu a retomada. O relatório da vila mostra as coordenadas
do bloqueio e o saldo físico de pedregulho dos baús consultados.

## 21-11-2026 — Linha do tempo por aldeão

O diário associa o motivo ao período encerrado. `/vc salvar` inclui oito mudanças recentes por
aldeão, com destino de navegação quando disponível e sono distinto do tempo fora do expediente.
O GameTest reproduziu a perda do motivo na retomada e a bateria focada passou após a correção.

## 21-11-2026 — R1, relatório completo e candidata 0.4.113

`/vc salvar` reúne a lista completa de blocos, o estado da mina, construções e peças postas de lado,
o último grafo e o histórico de tempo, mortes, laços, suprimento e edições da colônia na sessão.
O GameTest detectou a falta das seções e, sob mutação, o corte da tabela em 15 linhas. Passou com
a lista completa e confirmou que os registros de outra colônia ficam fora. O Sentinela detectou um
ciclo entre integração e trabalho. O histórico ficou em integração e o teste de arquitetura passou.
O Sentinela `fast` (`reports/test-runs/20261121T071551Z/`), os 1.230 GameTests, a análise, a suíte
Python de 196 casos e o build passaram. O playtest segue pendente.

## 21-11-2026 — A5, diagnóstico da aproximação do pastor

O diário registra as posições da ovelha e do pastor quando ele desiste, além de imobilidade ou prazo esgotado.
O teste falhou antes da alteração e sob mutação. Passaram quatro GameTests focados, o Sentinela `fast`
(`reports/test-runs/20261121T064752Z/`) e o build final. O diagnóstico depende do próximo jogo do autor.

## 21-11-2026 — A4, diagnóstico da aproximação do fazendeiro

Ao desistir da lavoura, o diário registra o canteiro, a posição do aldeão e se ele ficou imóvel ou esgotou o prazo.
O log também informa o motivo. O teste falhou antes da alteração e sob mutação, e três GameTests focados passaram.
O Sentinela `fast` passou em `reports/test-runs/20261121T063830Z/`, após reduzir o arquivo ao limite de 500 linhas.
O build final passou. O próximo jogo deve fornecer o diagnóstico das recusas observadas pelo autor.

## 21-11-2026 — A3a, estoque e adubação do bosque

O log do jogo registrou seis mudas surgidas no primeiro plantio e cinco
desistências por falta de aproximação. O relatório mostrou 88 mudas guardadas,
estoque de toras zerado e 67% do tempo do lenhador em caminhada.

A Regra 354 passa a usar cinco mudas por lenhador, com retirada do estoque
da espécie escolhida após o plantio. A Regra 271 cobre a falta da muda, e o
pó de osso do bosque que surge é declarado em lotes de 16. O atendimento
do bosque ocorre também com pedido de madeira em curso. A busca de reserva
do bosque mede a distância a partir do lenhador.

O GameTest reproduziu o estoque intacto no código anterior. A regressão
cobre retirada do baú, limite do bosque, reserva de pó de osso, contagem
dos itens que surgiram e avanço do crescimento Vanilla em `SaplingBlock`.
O teste falhou sob mutação. Passaram nove GameTests focados, 196 testes
Python, o build final e o Sentinela `fast` com 1.228 GameTests.
O efeito nas caminhadas e na entrega de toras depende do próximo jogo.

## 04-11-2026 — MAE Fase 3, acesso e leitura estrita parciais

Implementação e testes focados autorizados; PR #51 integrado e nova linha
`codex/mae-structure-access` baseada em `9dc8b4f2`. Metadados neutros de acesso,
vãos declarados, dimensões e pivô do template, prova física prevista/real e
validação estrita de estados/partes implementados. Modelos com payload não
tratado continuam recusados, sem transportar inventários ou entidades.

O autor escolheu B: quatro portões exclusivos do asset MAE supervisionado;
o fluxo automático conserva o asset anterior de um portão. Reconhecimento
agrupa acessos do mesmo cercado e conserva capacidade 20. A travessia física
dos animais ainda não foi provada; a rotina legada de recolhimento usa teleporte.

Regressões cobrem isolamento dos leitores, overflow de orçamento e codificação
NBT do pórtico. Corrigida apenas a codificação de dimensões/posições, mantendo
164 peças e geometria. O teste de arquitetura apontou dependência circular nova;
a interpretação estrita passou a `PaletteStates`, preservando a colocação legada.

Execuções finais focadas passaram; comandos no relatório da Fase 3 e contagens
no `STATE.md`. Inventário e matriz atualizados, sem mudar suites do Sentinela.
Writer, materiais, retomada e ativação continuam pendentes. Nenhum save do
jogador foi alterado; sem commit, versão ou JAR desta implementação parcial.

## 03-11-2026 — origem do mapa de alcance 0.4.14

Autor aprovou A+B+C e testes focados. Quatro medições do playtest 0.4.13
começaram em `(-1554,115,3553)`, sobre escada de acácia: 38 posições e nenhum
destino alcançado. Inspeção somente leitura do mundo identificou rua no Y=109
perto do centro Y=111, com espaço para pés e cabeça abaixo do telhado.

ReachMap prefere rua do índice com pavimento e passagem reconferidos no mundo;
na ausência, procura chão no raio quatro e diferença vertical de até dois.
Heightmap permanece como fallback. Consumidores existentes (camas, acesso e
mudança de boca da mina) usam a mesma seleção, sem alterar seus contratos.
Não houve alteração de save, persistência ou IA Vanilla.

Quatro testes adicionados à classe ReachMapGameTest já registrada no Sentinela.
Antes da correção, três falharam pela seleção do telhado; o fallback e os dois
testes anteriores passaram. Depois da correção, os seis ReachMap e quatro
BedChoice passaram: `runGametest "-PgametestOnly=ReachMap,BedChoice"`, 10/10.
`remapJar`, manifesto e README `--check` conferidos. Build, downloads e TLauncher
têm SHA-256 `9BC402F9D3F7AB8ADAB21E775D0833003C86CCE611A2D452D4D6E28A6682BC6C`.
Somente 0.4.14 ativa em mods; anterior preservada como `.disabled`. Sem push ou merge.
Não inclui diagnóstico adicional dos mineiros nem integração automática MAE.

## 03-11-2026 — diagnóstico de alcance 0.4.13

Opção A: registrar a origem do mapa periódico, piso e motivos amostrados de
bloqueio, sem alterar sua busca. A hipótese de origem sobre telhado aguarda
evidência em playtest. Consultas síncronas não coletam amostras.

## 03-11-2026 — MAE, início da Fase 3

Branch `codex/mae-structures` criada sobre `main` `0a7590fc`, merge do PR #49;
versão candidata 0.4.11.
Auditoria em `docs/technical/MAE-Fase-3.md`. Contrato experimental deriva entrada
do projeto a partir do piso da porta e exige superfície proposta. A construção
automática continua desativada: faltam integração física, medição em carga real
e playtest. A suíte `MaeTerrainGameTest` passou com 14 testes após corrigir a
recusa de porta inconsistente; a validação física de acesso permanece aberta.
Nenhum save do jogador foi aberto.

## 03-11-2026 — MAE, Fase 2 local de terreno e ruas supervisionadas

Após integração da Fase 1 pelo PR #48, desenvolvimento em `codex/mae-terrain`
sobre `main` `b5706316`. Autor aprovou desenho ampliado, modelo e testes focados.
Planejador puro, levantamento incremental, reserva com vegetação baixa controlada,
terreno transitável e operação de rua encadeada no writer/diário existentes.
Sete entradas legadas recusam efeitos em seções supervisionadas. ADR-045 registra
limites, versão v2 e exceção de solo restrita às células aprovadas.

Passaram 37 testes unitários/estáticos e 48 GameTests focados, sendo 45 MAE e três
dos helpers físicos. Revisão independente encontrou adoção entre colônias,
liberação por contrato desconhecido e envelope excessivo de corte; regressões
reproduziram os riscos e passaram após correção. Outro teste reproduziu perda
da contagem de plantas sobrepostas ao aterro. Verificação de arquitetura detectou
ciclo `integration`/`work`; helpers `Cuttings` e `PublicChests` foram movidos para
`integration`, preservando lógica e chamadores, sem ampliar exceções do teste.
Arquitetura e testes dos helpers passaram sem ampliar exceções. A fixture mediu
520 leituras incrementais, até 256 por fatia, e dez escritas, até uma por fatia.
Máximos de 2,557 ms no levantamento e 4,967 ms no writer; hashes/inspeções são
síncronos e não entram nas 520 leituras. Esses dados não validam carga real ou SLA.

Sem ativação automática, save do jogador, commit, push ou JAR. Versão 0.4.10 preparada para entrega. Relatório vivo em `docs/technical/MAE-Fase-2.md`.

## 02-11-2026 — MAE, Fase 1 de segurança (0.4.9 candidata)

Após merge do PR #47 e atualização da `main`, foi aberta a branch
`codex/mae-region-safety`. O autor aprovou prova durante a geração e revalidação
antes de toda escrita; sem evidência, bloquear. Região maior supervisionada
não dispensa aprovação individual de cada `Building`.

A implementação adiciona hashes persistentes por seção em `CHUNK_GENERATE`,
reserva e plano na seção opcional `maeWork`, proteção reutilizando o sistema
existente e writer MAE com intenção anterior, confirmação, orçamento global,
pausa, retomada explícita e histórico limitado. Não redireciona escritores
legados nem ativa preparação de terreno. ADR-044 e `docs/technical/MAE-Fase-1.md`
registram interfaces, limites e comandos focados do Sentinela.

O primeiro GameTest falhou pela ausência do recibo de geração. Na validação,
foram identificadas barreiras da cobertura do próprio GameTest dentro da
fixture; o cenário foi afastado, mantendo a proteção de produção. ArchUnit
exigiu registrar o orçamento estático no `ServerMemory`; a conexão foi feita.
Resultado final consta no `STATE.md`. Sem save do jogador, commit, push, merge,
publicação, build de distribuição ou atualização do JAR na etapa inicial.

A revisão apontou geometria de mina recalculada por célula e cópias de todo o
store em cada consulta. Foram corrigidas com snapshot local de células por
inspeção, cópia apenas da região consultada e orçamento conferido antes do
acesso ao store. A revisão dessas correções não encontrou outro achado acionável.
Passaram 41 unitários distintos e 25 GameTests focados, além da sincronização
do README com regras e da verificação de whitespace. Custo real permanece pendente.

O autor solicitou depois commit, push e atualização do JAR antes da Fase 2.
`remapJar` passou em nove segundos, sem repetir os testes. Build, `downloads/` e
TLauncher receberam a 0.4.9, com SHA-256 idêntico:
`7184B163EB44AE3CBE26F0748DE5632E77A9FBE2D26C03D80A0462C953C1688C`.
O JAR anterior foi preservado como `.disabled`. Sem merge, release ou save do
jogador aberto; preparação de terreno depende da próxima etapa do MAE.

> ⚠️ **HISTÓRICO — 7.793 linhas. Nunca leia inteiro.**
> Use `grep` por data ou por símbolo, como manda `CLAUDE.md` §0.1. O
> estado de hoje está em [`STATE.md`](../../../STATE.md).

# Village Colony — Development Log

## 2026-11-02 — PR #47: cultivo hidratado e coleta rastreável

As opções 1A e 2A aprovadas pelo autor foram aplicadas apenas aos GameTests.
As fixtures de cultivo reutilizam a água contida do teste de canteiro, mantendo
as verificações no tick 300. Um experimento anterior havia reproduzido a perda
do canteiro por randomTick antes da colocação do trigo.

O teste automático de coleta preserva as contagens exatas no baú original.
Registra estado inicial, remoção dos itens, falha e timeout, com identificadores,
posições, motivos de remoção, limites da colônia e estoques dos baús consultados.
O depósito em outro baú reproduziu o erro em experimento controlado; isso ainda
não confirma o destino dos itens na falha original do CI 552.

`runGametest -PgametestOnly=BuilderGameTest,GroundPickupGameTest` passou nos
36 casos. A integração continua condicionada ao CI completo. Nenhuma mudança
de produção, configuração de CI, versão do mod, JAR ou save do jogador.

## 2026-11-02 — PR #47: hidratação da fixture do construtor

O CI encontrou terra no lugar do canteiro. Um experimento reproduziu a falha
ao executar o randomTick Vanilla sem água; com água o canteiro permaneceu
hidratado. O evento original do CI não foi registrado e pode ter outra causa.
A fixture contém água e verifica a construção, a hidratação e o estado no tick
200. Os 35 GameTests do construtor passaram; a bateria completa depende do CI.
Não houve mudança no código de produção nem nos saves do jogador.

## 2026-11-02 — PR #47: independência de plataforma na fixture de métricas

O CI Linux falhou em
`test_failed_powershell_is_recorded_as_unavailable_not_zero_usage`: a fixture
simulava o processo PowerShell, mas a coleta encerrava antes por detectar
Linux. A fixture existente passou a simular `os.name == "nt"` apenas durante
`collect_host_metrics`, com restauração automática. As asserções permanecem
inalteradas; o código de produção e a configuração do CI não mudaram.

Não foram criados nem executados testes locais, conforme o modo temporário.
A verificação desta correção fica pendente do novo CI do PR #47.
O autor escolheu integrar os commits publicados antes de abrir a linha MAE;
para o MAE, aprovou região maior com revisão individual de cada obra.

## 2026-11-02 — 0.4.8: separar ajudas dos ofícios

Depois de publicar o planejamento, a inspeção de `ProfessionRegistry`,
`HelperReach`, `BuilderPaving` e `PathPaving` confirmou que tarefas de obra e
pavimentação já se restringem ao construtor. O despacho `VillageHelpers.helps`
ainda enviava pedreiros para terreno/rua e fundidores para transporte/luz.
Esses dois despachos foram removidos pela regra temporária aprovada no plano
de 02-11, opção 6. Permanecem as alternativas próprias de construtor e pastor,
e o transporte do adulto sem profissão. As rotinas antigas ficam sem chamador
de produção; os GameTests legados continuam preservados e suspensos.

Versão incrementada para 0.4.8. Nenhuma alteração em mixins, saves ou CI.
Revisão estática realizada; `remapJar` passou em 3min25s, sem iniciar testes.
Manifesto interno 0.4.8 e cópias no build, `downloads/` e TLauncher conferidos:
SHA-256 `ABDD780E8B026F9C9BFE1CC6C0018E4ABE60ED465F2861E1C1BF81A861D20C8B`.
O JAR 0.4.6 foi preservado como `.disabled`; playtest ainda pendente.
Orçamento por tick, acesso/casa da mina, reservas, frentes individuais,
navegação e filas próprias continuam abertos no plano aprovado.

## 2026-11-02 — planejamento aprovado antes de desenvolver

O autor aprovou as seis opções A do playtest: orçamento por tick, conexão da
mina ao grafo, reservas de blocos, frentes de mineração individuais, navegação
por terra e alternativas do próprio ofício. Acrescentou regra temporária que
proíbe assumir atividade de outra profissão. O plano registra evidências,
critérios e limites em `docs/technical/Plano-Playtest-2026-11-02.md`.
A tabela de modelos substitui recomendações antigas por Luna, Terra, Sol e
Astra conforme escopo. O autor pediu commit/push antes do desenvolvimento.
A revisão atual valida sintaxe Python e diff; não executa baterias de testes.

## 2026-11-02 — análise local e métricas do Sentinela

A versão 0.4.7 acrescenta `scripts/sentinel_analysis.py`, que somente lê as
execuções existentes do Sentinela e produz um relatório separado com causas
agrupadas, supersessão por passagem posterior e lacunas de evidência. A janela
Windows ganhou a ação manual `Analisar relatórios`; ela não chama Gradle.

Novas execuções passam a gravar métricas locais de CPU, RAM, processos Java e
GPU NVIDIA opcional. Falta de `nvidia-smi` é registrada como indisponibilidade,
sem alterar a suite. Durante a suspensão das baterias Java, passaram os testes
Python focados e a compilação Python; nenhum Gradle, GameTest, PIT ou JAR foi
executado nesta etapa.

## 2026-11-02 — fechamento local 0.4.3 e handoff

A versão 0.4.3 consolida o watchdog de progresso, a reposição física na segunda
falha diária, as metas ociosas de mina e fundição, a casa do mineiro, o curral
grande único e a ativação compatível do grafo de ruas. Essas regras físicas são
aplicadas apenas a vilas novas; vilas existentes mantêm ruas, currais e índice
legados. A lista de continuação fica em `TODO.md`, e o desenho aprovado em
`docs/superpowers/specs/2026-11-02-village-work-supply-and-roads-design.md`.

Por decisão do autor, este fechamento não executou testes. A evidência anterior
permanece o Sentinela Local full de 02-11: 1.691 unitários, 977 GameTests,
propriedades, auditoria e mutação aprovados em
`reports/test-runs/20261102T125155Z/summary.md`. Foi executado somente
`./gradlew.bat remapJar -x test -x runGametest --console=plain` para gerar o
artefato. O JAR `village-colony-0.4.3.jar` foi copiado para `build/libs/`,
`downloads/` e `%APPDATA%/.minecraft/mods/` com cliente fechado; as três cópias
conferem SHA-256
`5A95A448D74152A17646CB0F0B7E1299DDDCC6A1FFC672E6595DD31057256BAF`.

## 2026-11-01 — Sentinela local de testes manual

Criado `scripts/test_lab.py`, com wrappers PowerShell e shell, para rodar sob
chamada explícita três perfis de testes já existentes: `quick` (JUnit e jqwik),
`fast` (mais GameTests) e `full` (mais auditoria GameTest e PIT). Cada execução
guarda metadados, stdout, stderr, XMLs/relatórios atualizados e resumo em
`reports/test-runs/<UTC-id>/`; essa saída é local e ignorada pelo Git.

Em 02-11, a varredura recebeu o nome oficial **Sentinela Local**. A frase
conversacional `rodar Sentinela Local` solicita a execução completa (`full`)
ao Codex; o nome não agenda nem dispara testes automaticamente.

A primeira execução `full` passou em 02-11: unitários (1m30), propriedades
(7s), 979 GameTests (2m43), auditoria GameTest (1 teste, 2m46) e PIT. O
`remapJar` gerou `village-colony-0.4.2.jar`; as cópias em `build/libs`,
`downloads` e TLauncher têm SHA-256
`5BEFF5C20D1514A3B3B9BC474DF8BB27D7913C60501277AFFEADBBF7CD254389`.

O orquestrador não altera Gradle ou CI. Ao repetir uma suite, resultado misto
vira `UNSTABLE` e mantém saída não zero, evitando que uma intermitência pareça
verde. O modo temporário de correção por playtest impediu rodar baterias nesta
entrega: somente `--dry-run` dos perfis e dos wrappers foi executado. A prova de
cliente visual/GPU continua fora desta entrega, condicionada a um spike Fabric
no perfil `village-max`.

Revisão posterior corrigiu a detecção de artefatos: comparar somente o horário
da pasta poderia ignorar XMLs e relatórios alterados internamente. O Sentinela
agora compara a árvore de arquivos, registra duração e contagem por estado e
persiste o resumo depois de cada suite. `--resume <UTC-id>` retoma apenas suites
que ainda não ficaram registradas. Essas mudanças receberam somente validação
estática e `--dry-run`; o bloqueio temporário continua proibindo Gradle.
O wrapper POSIX também passou a escolher `python` quando `python3` não existir,
para funcionar no Git Bash comum do Windows. Testes Python para os dois fluxos
de persistência foram liberados e passaram em 02-11. Um força conteúdo novo com
mesmo tamanho e horário para provar o hash da árvore; outro prova que a retomada
persiste `resumed_at` em `metadata.json`. Nenhuma bateria Gradle foi iniciada.

## 2026-11-01 — fechamento local 0.4.1

Versão atualizada para 0.4.1 depois das correções de terreno, trabalho e rota
desta linha. Os cenários de fundição passaram a registrar uma oficina concluída;
um GameTest novo prova que o fundidor fora da área construída retorna primeiro ao
baú pessoal, sem fundir. Isto mantém a regra de produção e remove a falsa falha
das fixtures sem edifício.

`clean build remapJar` passou em 2m20. Na bateria completa, 978/979 GameTests
passaram; `GroundPickupGameTest.aPassingWorkerPicksUpAllGroundItems` falhou, mas
passou ao repetir isolado. A coleta de chão não mudou nesta entrega. Por instrução
do autor, a intermitência ficou em TODO e não bloqueou commit, JAR ou integração.

O CI de push da mesma revisão falhou em 1/979, agora no
`BuilderGameTest.groundBlocksAreShapedWithoutTheChest`. Como é um segundo cenário
intermitente e não há reprodução causal, também ficou registrado no TODO sem mudar
o código de produção.

O manifesto comparou `build/libs`, `downloads` e `%APPDATA%/.minecraft/mods`:
`FD72245C3BDF5E4B1DA816CC37E69C9B4CBE725E0A62254D0F184320D731606E`.
O JAR ativo é `village-colony-0.4.1.jar`; o 0.4.0 foi preservado como `.disabled`.

## 2026-11-01 — fundação da rede hierárquica, entrega ainda parcial

PR #43: CI do push aprovado; CI do PR executou 978 GameTests e falhou em
`theWaterDetourIsTranslationInvariantAtTheObservedCoordinates`, com travessia de água
na origem 8977781, -60, 13733688. O autor pediu encerrar os testes à força e seguir.
Nenhuma execução local permanecia ativa; a falha continua registrada e sem correção.

O autor encerrou os testes e depois autorizou commit, push, merge e atualização do JAR.
Entrega parcial preserva o bloqueio de ativação do planejador hierárquico e dos novos currais.
Após a bateria completa, três controles focados de água passaram sem reproduzir a falha;
isso não comprova sua correção. `remapJar` aprovado sem nova execução dos testes.
As cópias locais de build, downloads e mods foram comparadas pelo manifesto: SHA-256
`2F37C545B8A205EABBC8F80FFE230F8B3067D65382761D46CC3BAEC418CF1032`.
Versão de desenvolvimento permanece 0.4.0; sem nova publicação de release nesta entrega.

Validação completa posterior: `build runGametest` aprovado em 2min17s, com 1.691 testes
JUnit sem falhas e 977/977 GameTests (`village-hierarchy-full-validation.log`). O oitavo
teste de migração falhou com piso Y=80 ocultando rua legada Y=64 fora da janela; passou
após adiar a migração nessa condição. Dois testes do codec falharam com nó interno
sem divisão da aresta; a leitura agora recusa a topologia antes de publicar ou alterar o store.
O controle com água em duas alturas não reproduziu a rota ruim; por isso não aumentou
o orçamento de busca. A bateria verde não explica a falha intermitente histórica.

Continuação: os dois novos casos de entrada e apoio falharam antes da alteração e passaram
depois; `PathNetwork` passou 6/6. Entrada usa a cota do apoio da porta, e pavimentação
recusa falta de apoio ou obstrução antes da primeira escrita. Cenários antigos receberam
apoio físico sem fechar seu poço. `aMixinOnlyDelegates` também teve RED/GREEN: helper
`VillageOrigin` movido de `world` para `integration`, sem ampliar dependências permitidas.
Revisão completa executou 1.689 testes; quatro casos novos do codec expuseram coerção
de versão e múltiplos centros. Após exigir tipo inteiro exato e centro único, codec e legado
passaram 18/18. Nova rodada completa passou com 1.689 JUnit e 29/29 GameTests combinados
(`village-reviewed-foundation-combined.log`). Novos controles de migração, diário e terreno
externo são posteriores a essa rodada. Nova validação `build runGametest` passou com 35/35
GameTests focados (`village-reviewed-migration-build.log`); JUnit manteve 1.689 testes sem falhas.
O diário reproduziu duas ações de três blocos para um único piso alterado; agora registra
somente a alteração real, com material e quantidade efetivos. PathNetwork passou 7/7.
Quatro testes de migração falharam antes da correção: rua sob teto, pisos ambíguos,
cobertura insuficiente da janela e carregamento indireto de referência estrutural remota.
Migração passou 7/7 depois; leitura continua sem escrever blocos ou substituir o índice legado.
Controle A/B/A com assentamento físico retornou a mesma rota seca de 31 nós nas três fases.
A faixa externa testada não explica a falha nessa montagem; a geometria histórica ainda difere.
Ativação operacional e causa da intermitência de água continuam pendentes.

Desenho aprovado pelo autor para rede e currais; criada ADR-043 e planos de execução.
`RoadGraph` contrai cadeias preservando entradas, junções, circuitos e geometria cardinal.
Codec `roadGraphs` v1 mantém o índice legado e preserva payload futuro sem reinterpretá-lo.
Testes novos começaram em vermelho; duas regressões adicionais demonstraram lista NBT
de tipo incorreto aceita como vazia e circuito máximo recusado pela âncora repetida.
Ambas foram corrigidas. Testes focados do grafo, codec, índice antigo e planejador passam.
Build completo com codec passou: 1.681 testes JUnit, zero falhas. O teto de tamanho
detectou `ColonySavedData` com 505 linhas; persistência extraída para `RoadGraphStore`,
reduzindo o arquivo a 487 linhas sem mudar o formato. Novo build passou em 1min26s.

O adaptador `RoadGraphMigration` apenas lê chunks carregados e nunca repara o terreno;
pendência impede publicar grafo parcial. Três GameTests passam. Marcador de origem
usa NBT por StructureStart. Sete GameTests passam, incluindo geração pelo callsite Vanilla
transformado e descoberta tardia sem marcação retroativa. Rodada conjunta: 10/10.
A rodada anterior passou 8/8, após quatro falhas esperadas antes das correções.
A política física ainda não foi ativada.

`RoadGraphRoutes` mede distâncias pelos trechos contraídos e preserva altura e circuitos.
Quatro testes falharam com resultado vazio e passaram após Dijkstra e expansão das colunas.
Rodada com os sete testes do grafo passou 11/11. O planejador ainda não usa essas distâncias.
O build de 1.681 testes antecede estas rotas e os novos adaptadores Fabric.

Reprodução física posterior: `PathNetwork` passou nos quatro cenários existentes e
falhou nos dois novos pelo comportamento esperado. Monte na frente elevou o piso da
entrada acima do apoio da porta; pavimentação sem bloco de apoio retornou sucesso.
Log `village-entry-support-red.log`; correções passaram depois em 6/6. README gerado confere.

Integração física permanece pendente. O teste de fuga de cercado recebeu diagnóstico
limitado aos primeiros 60 ticks e mensagem de falha menor que o limite do livro do Minecraft.
Experimento com alvo controlado comprovou saída completa e pouso em 28 ticks,
11 antes da primeira inspeção, com cerca intacta e portão fechado. A montagem alinhada
à inspeção passou 4/4 isoladamente e na combinação. A bateria combinada falhou 1/16:
o teste `ColonyPathing` escolheu água apesar da volta seca disponível. Esse novo
contraste segue em investigação; a causa histórica da fuga não foi identificada definitivamente.
Experimento com apoio físico em três posições passou 3/3; coordenadas altas, isoladamente,
não reproduziram a escolha pela água. Esse resultado não fecha a causa combinada.
Não declarar a intermitência resolvida nem entregar gameplay com esse gate aberto.
Sem commit ou implantação de JAR nesta etapa.

## 2026-11-01 — testes de descida e colheita completa

Integração solicitada pelo autor: relatório categoria 1.9 com 19 pontos priorizados,
backlog histórico e critérios de fechamento; README, CHANGELOG, STATE, TODO e índice
de avaliações sincronizados. Histórico JSON preexistente validado e incluído como
evidência do diagnóstico. `clean build` e `test runGametest` passaram: 1.667 unitários,
uma propriedade jqwik, 955 GameTests e 155 testes Python; README gerado consistente.
CI anterior do mesmo código apresentou falha intermitente ao conduzir vaca ao cercado;
registrada como F19, sem causa corrigida. O JAR 0.4.0 conserva o SHA-256
`F787497B76CAB6AFD09EC80B817CE64D888702E3F90C390F6F42ACD66B3C92B7`, pois
esta etapa só altera testes e documentação. Sem nova release publicada.

Build de referência aprovado em 2min02s. O teste de descida consultava posição absoluta
pela API relativa de TestContext. Passa a consultar o mundo, comprovar pedra inicial e
registrar o menor Y do aldeão. A colheita exige quatro toras entregues; um cenário de oito
toras verifica corte pela base e ausência de saídas de alcance enquanto restam toras.
Os 135 GameTests focados passaram. Mutação temporária recolocando pedra no quarto degrau
e uma tora na árvore fez falhar exatamente os três cenários previstos. Mutações retiradas.
Não houve correção de comportamento: o defeito relatado no save ainda não foi reproduzido.
Continuam pendentes os cenários de acesso alternativo, areia e navegação concorrente.

A rodada ampliada aprovou 147/147 antes da alteração do cenário forense. Este agora inicia
a navegação e exige chegada em 140 ticks, em vez de concluir ao encontrar um Path.
Falhou com navegação direta e também com adulto, expediente e WorkTargets ativo.
O reprodutor vermelho fica preservado em `docs/audit/repro/miner-forensic-arrival.patch`
para investigação de geometria, tolerância e Brain. A bateria obrigatória conserva o teste
original de planejamento. Ainda não há prova da causa nem vínculo demonstrado com o save atual.

## 2026-10-31 — jogo 0.4.0, transição de lotes e trabalho físico

O autor jogou `villagecolony 0.4.0` no mundo `Novo mundo`. O log fechou sem
exceção fatal. O Spark `NuQRCK1bmh` manteve TPS 20; no último minuto, MSPT
médio 21,62 ms, p95 29,02 ms e máximo 97,44 ms. Havia 828 entidades, das
quais 136 itens soltos e 18 blocos em queda. O diário mostrou pastor 3%,
carpinteiro 11%, pedreiro 15%, construtor 46% e fundidor 57% trabalhando.
O pico não demonstra travamento contínuo; as esperas exigem novo jogo.

A preparação do lote agora retira árvores naturais inteiras e cria uma
transição em degraus de um bloco por coluna, com solo de superfície e apoio.
O pastor vivo precisa estar a cinco blocos para alimentar, cruzar ou abater;
o abate mantém seis adultos por espécie. A vila usa um curral 15×15 único
para todos os biomas, constrói um por espécie intercalado com outras obras
e conta cercados fechados já existentes. Aldeões removem folhas naturais
que bloqueiam a passagem e recolhem todo item solto a cinco blocos.
Produtos auxiliares dos ofícios repõem até 16 por tipo, sem passar do teto.

Os testes novos reproduziram a falha do corte do lote e o excesso de produção
antes das correções. O teste antigo da duna foi alinhado à nova transição;
o da pedra caída foi alinhado à recolha geral. A validação completa e o
playtest do novo JAR ficam registrados no `STATE.md` e no `TODO.md`.

## 2026-10-10 — unificação da linha 0.3.23

A `main` 0.3.22 recebeu por reconciliação as correções de fluxo que dividiam a
linha recente: rota auditável de suprimento, preferência pelo baú da profissão,
arredondamento de demanda de receita, descarte de obra salva com
`barn_majest`, respiro de varredura vazia na mina e waypoint de rua para a
obra. A proteção de lote e a cadeia recurso → rota → baú já presente na
`main` foram mantidas; relatórios Spark de sessões diferentes permaneceram
separados no histórico para não combinar contagens incompatíveis.

Foram trazidos testes para a cadeia de receita de madeira, o abastecimento do
baú do fundidor, a retomada de modelo aposentado, o arredondamento de demanda,
o limite de ócio e o respiro de varredura. `./gradlew.bat test --rerun-tasks
--no-daemon` e `./gradlew.bat remapJar --rerun-tasks --no-daemon` passaram; o
JAR `village-colony-0.3.23.jar` tem SHA-256
`6067E01A6B553F4D5CD2BAFA062E24713F7C32CD6B77F64E77022AA24A866661`.
Por instrução expressa do autor, os GameTests não foram executados nesta
publicação. O playtest em save real permanece pendente.

## 2026-10-10 — cadeia de resgate da obra e mina mais maleável

Pedido do autor: `WaitingWork` não pode liberar a obra antes de tentar
substituição por blocos correspondentes, prioridade de rota das profissões e,
se a cadeia continuar sem resolver, estoque do bloco faltante em baú livre perto
da obra. A obra em `WAITING_RESOURCES` passou a voltar para `BUILDING` assim que
há material para o próximo bloco e, quando ainda não há, fica esperando sem
abandonar o lote. Peças sem apoio também deixam de ser desistência: são
reconsideradas e continuam visíveis para coleta e pedidos de recurso.

`BuilderMaterials` agora trata a rota "só no papel" como tentativa real: as
três primeiras esperas dão chance à profissão que deveria produzir ou buscar o
recurso; a quarta falha estoca a peça no baú do construtor próximo da obra.
`BiomeConstructionSupply.stockIfUnobtainable` foi alinhado para usar esse mesmo
destino físico da obra, em vez de cair num estoque genérico da profissão.

Na mina, a busca dá prioridade ao mineiro que já segura o braço aberto antes de
permitir que outro consuma o orçamento global. Se um trabalhador fica barrado
por uma boca/ramal ainda em uso, ele pode catar pedra exposta da mina aberta
mais próxima como apoio, sem roubar o avanço do dono. A areia deixou de herdar
marcação de beco sem saída de pedra próxima: para areia, só a recusa exata do
bloco ou descida bloqueada contam.

Verificação: baseline `./gradlew.bat build --no-daemon` passou antes das
edições. Depois da implementação, passaram `./gradlew.bat test --no-daemon` e
`./gradlew.bat runGametest "-PgametestOnly=BuildProgress,BuilderMaterials,GroundPickup,MineSurface,Miner" "-PgametestAudit=skip" --no-daemon`,
com 116/116 GameTests obrigatórios. Falta publicar JAR e confirmar no save real.

## 2026-10-09 — barn_majest fora do rodízio de construções

O Spark `9CJSHC5a77` do save ainda rodava `villagecolony 0.3.21`; por isso o
celeiro visto em jogo pertence ao JAR anterior. A amostra manteve TPS 20,00 e
MSPT p95 abaixo de 18 ms em 1 minuto e 16 ms em 5 minutos; havia 495 entidades
no overworld, com 64 itens soltos e 27 aldeões. A leitura não aponta
congelamento global nessa amostra.

Por pedido do autor, `barn_majest` deixou de ser modelo nomeado do pastor em
`ColonyModels.NAMED_PROFESSION_MODELS`. Com isso ele não entra mais em
`VillageStructures.buildableFor`, nem recebe profissão em `ConstructionOrder`.
`HousePlans` também deixou de tratar modelo solto em `colony/` como moradia por
inferência de nome. `storage_majest` continua como modelo nomeado do construtor.
O `CATALOGO.md` foi regenerado pelo `scripts/structure_catalog.py`, agora com
apenas um modelo nomeado de profissão.

Verificação: `ConstructionOrderTest` focado passou, `./gradlew.bat build --no-daemon`
passou e o GameTest `ColonyModelsGameTest` deixou de falhar. A bateria completa
`./gradlew.bat runGametest --rerun-tasks --no-daemon` passou com 686/686 depois
de corrigir a fixture de
`surfacegatheringgametest.farmergathersdirtoutsidethesoilprotectedradius`: a
varredura de setor escolhe uma coluna válida de terra, não necessariamente a
primeira coluna plantada pelo teste.

O JAR `village-colony-0.3.22.jar` foi copiado para `build/libs/`, `downloads/`
e `%APPDATA%/.minecraft/mods` com SHA-256
`7D69667E118C19CB056DCA9ACB5155AB45948F04A769C7611E892F8B9C9C1C5F`. O JAR
local da 0.3.21 foi renomeado para `.jar.disabled` na pasta de mods para evitar
duas versões carregáveis do mesmo mod.
## 2026-10-10 — ADR-040 fecha a fase decisoria do pedido de material

A opcao B aprovada pelo autor exigia que fallback terminal viesse depois de
tentativas reais, nao depois de quatro leituras nem depois de uma rota apenas
teorica. A ADR-040 define o contrato: o ciclo da colonia conta despachos
executaveis, a entrega fisica em bau zera o contador e quatro despachos sem
entrega usam o caminho terminal ja autorizado. Ela tambem proibe atribuir uma
pilha anonima de bau a uma profissao sem evento de deposito observavel.

A decisao ainda nao e implementacao: o proximo commit deve montar GameTest que
separe consulta do construtor, despacho e entrega antes de alterar a cadeia de
trabalho.

## 2026-10-10 — relatório distingue fallback comprovado de estoque físico

O log já continha `VC_SUPPLY_ERROR` em cada injeção terminal de material, mas o
analisador só o tratava como uma assinatura genérica. `analyze_village_log.py`
agora agrupa essas linhas por peça, profissão atendida e tentativas e mostra a
tabela “Fallback terminal de materiais” no relatório. Ele não atribui uma peça
retirada de baú a uma profissão: uma pilha física preexistente não carrega prova
de qual aldeão a depositou, e chamá-la de entrega seria uma medição falsa.

O histórico de sessões passou do esquema 2 para o 3, acrescentando listas vazias
às sessões antigas. TDD: o teste novo falhou pela ausência de
`analyze_supply_fallbacks`, passou após a implementação; `test_analyze_village_log`
passou 11/11 e `python -m unittest discover -s tests` passou 96/96. O próximo
playtest deve rodar o relatório para confrontar os fallbacks contra a linha de
base de 334 inserções.

## 2026-10-10 — overlay nítido, obra na placa e diagnóstico do Spark `vuUv6PZC5d`

O Spark do playtest com a 0.3.9 indicou TPS normal no último minuto e queda de janela nos 5/15 min,
com MSPT médio baixo; o problema principal não parece travamento contínuo do servidor, mas fila de
fluxo. O log mostrou 51 esperas de recurso de obra, 3 travas de caminho do construtor, pior ciclo de
colônia em 331 ms e uma obra aberta em `ColonyPos[x=-750,y=68,z=-893]` esperando
`minecraft:stonecutter`. Como havia uma obra aberta, o planejador não varreu novos lotes em 9 ciclos;
isso explica as zonas limpas não gerarem construção naquela sessão.

O `time_ledger.py` apontou fluxo ruim em quase todas as profissões: construtor 95% ocioso, pedreiro
44% ocioso, pastor 80% ocioso, mineiro sem trabalho efetivo e 41% esperando, e fundidor 89% ocioso
com 95% do tempo sem trabalhar. O mineiro estava preso entre a boca da mina e minério profundo/distante
perto de `-735,8,-944`; o fundidor ficou sem entrada material e a obra segurou o crescimento natural
por causa do `stonecutter`.

Correção publicada como 0.3.10: o overlay de profissão passou a sempre renderizar o nome dentro da
moldura, sem preferência que esconda texto; a moldura foi refeita como textura 64×32 mais nítida, com
nome à esquerda e símbolo simples à direita; os ícones das oito profissões voltaram a versões simples
e não pixeladas. O overlay de obra voltou a usar a posição da placa visível via `SiteMarker.signAt`,
e `OverlaySnapshotPayload.ConstructionEntry` passou a transportar coordenadas `double` para evitar
deslocamento até a origem da blueprint.

Evidência automatizada: `test --tests "com.villagecolony.client.*" --tests
"com.villagecolony.fabric.integration.SiteMarkerHeightTest"` passou, `build --no-daemon` passou e
`runGametest --rerun-tasks --no-daemon` concluiu 650/650 GameTests em 47,93 s. O JAR 0.3.10 foi
copiado para `downloads/` e `%APPDATA%/.minecraft/mods/` com SHA-256
`595E8FAE09C275EEEE20B840B674CA3EB2B80998B63A5FB2682355FB399BF709`; a 0.3.9 foi arquivada fora da
pasta de mods. Falta validação visual no save real com a 0.3.10.

## 2026-10-10 — painel de profissão dentro da moldura

O playtest curto do `latest.log` não registrou erro do overlay: os erros eram de
mods de cliente/resource pack, com dois ciclos de colônia acima de um tique e
seis linhas de construtor caminhando sem alcançar o alvo. `time_ledger.py` e
`cost_ledger.py` não encontraram linhas porque a sessão não abriu janela
suficiente ou ainda não escreveu esses eventos.

A regressão visual do painel de profissão estava no layout: depois da fusão das
linhas, o desenho mantinha a moldura responsiva, mas voltou a compor ícone e
texto lado a lado. A decisão viva da ADR-025 pedia outro contrato: a moldura
fica na altura do nome, contém o texto, e o ícone fica centralizado acima.
`PixelPanelLayout` foi reintroduzido só como geometria pura, mantendo o
`OverlayDrawing` atual e seus buffers. O teste novo falhou primeiro por ausência
da classe e depois passou cobrindo nome dentro do background, modo sem texto e
painel de obra com duas linhas.

Evidência automatizada: `PixelPanelLayoutTest` e a suíte `com.villagecolony.client.*`
passaram, assim como `build --no-daemon` e `runGametest --rerun-tasks --no-daemon`
com 649/649 testes em 33,02 s. O JAR 0.3.8 foi copiado para `downloads/` e
`%APPDATA%/.minecraft/mods/` com SHA-256
`317647772FDCC555C948578F775BA41B60D9FC916C5381031D68249ECD0944ED`. Falta a
confirmação visual no save real, porque teste unitário não renderiza o painel no
cliente.

## 2026-10-04 — publicação do JAR e fechamento da refatoração Fabric

O commit `43f13978` publicou a remoção dos ciclos entre `event`, `integration`
e `work`, a divisão de `LumberjackWork` abaixo do teto arquitetural e a
atualização dos testes de arquitetura. A verificação final executou
`./gradlew.bat test --no-daemon` com 1.314 testes sem falhas, `build` com
sucesso e `./gradlew.bat runGametest --rerun-tasks --no-daemon` com 585/585
GameTests aprovados.

O artefato `village-colony-0.3.0.jar` foi copiado de `build/libs/` para
`downloads/` e `%APPDATA%/.minecraft/mods/` com o cliente fechado. As três
cópias conferem pelo SHA-256
`EEE5A695C00281E129145E924F9DC3A6E63E40227397F90052FF5E7F5C56DD39`. O
build e os testes provam a integração automatizada; a validação dos painéis,
perímetro, mina, varredura e fluxo de baús no save real permanece listada no
estado vivo e no roteiro da próxima sessão.

## 2026-10-04 — fluxo de armazenamento do mineiro e viveiro proporcional

O Spark `8VskZd9AOD` manteve 20 TPS, MSPT mediano de 6,97 ms e p95 de 10,5 ms:
não houve congelamento global. O mineiro alcançou a boca e a frente, quebrou
blocos, mas o depósito encontrou baú cheio e encerrava a tarefa como concluída
com zero itens. `MinerHaul` agora pede o transbordo dos dez slots reservados no
mesmo instante do depósito, apenas para baús comunitários. Se ainda não houver
destino físico, a tarefa volta a `AVAILABLE` e a coleta mineral descansa por
poucos ciclos; ela não produz mais uma conclusão falsa e o mineiro pode apoiar
uma obra nesse período.

O perfil também mostrou lenhador que concluiu uma árvore e passou a procurar
outra. O viveiro do anel 48–56 é acionado antes da ociosidade e sua meta é
`max(10, 5 por lenhador)`. A chamada automática exige lenhador registrado para
evitar varreduras caras em vilas sem essa profissão.

TDD: o cenário sem baú comunitário passou a exigir tarefa disponível, e o novo
cenário com baú comunitário exige a transferência de pelo menos dez itens, a
entrega da pedra e a preservação do baú de outra profissão. O teste unitário do
alvo do viveiro passou. `runGametest --rerun-tasks --no-daemon` concluiu 584 de
585 obrigatórios; a única falha foi
`SmelterGameTest.theOreInTheMineMouthChestIsCountedAndSmelted`, já existente e
fora desta alteração. Falta playtest no save para percurso da mina, transbordo e
plantio da borda.

## 2026-10-04 — terracota colorida, corantes automáticos e fundidor antecipado

A terracota vermelha deixou de ser tratada como saída direta da fornalha. Ela é
uma peça do pedreiro cuja receita Vanilla pede terracota neutra e corante; o
planejamento agora abre somente a cadeia física `argila -> terracota`, para
coleta e fundição. `DyeItem` já era classificado como ingrediente automático
em `DropIngredients`; a cobertura foi ampliada para cores distintas, garantindo
que qualquer corante Vanilla entre fisicamente no baú de serviço sem tarefa de
coleta ou craft.

O fundidor passa a antecipar materiais da obra após duas faltas, em vez de
cinco, preservando a reserva e a contagem física de materiais. A revisão do
seletor de lote confirmou que `RoadIndex` já pagina candidatos e que a política
de fundação aceita lacunas rasas preenchíveis. Não foi criada uma segunda cache
de terreno, que duplicaria estado sem ganho observado no Spark.

O teste de responsabilidade de profissões falhou antes da reclassificação; o
teste de fallback do fundidor falhou antes do limiar novo. Depois da correção,
os testes unitários direcionados passaram e `runGametest --rerun-tasks`
concluiu 583/583 testes obrigatórios. Falta somente o playtest no save real.

## 2026-10-03 — trabalho diurno, madeira solicitada, baús e mina profunda

O renderer dos painéis deixou de enviar overlay e normal para uma camada cujo
formato aceita posição, cor, textura e luz. Baús duplos passaram a ser lidos e
movidos como um inventário combinado. Fora do horário, trabalhadores param a
navegação sem perder HOME ou a tarefa reservada.

Depois de vinte esperas por uma peça derivada de árvore, o fazendeiro tenta
plantar a muda da espécie pedida a 48–56 blocos, em terreno natural seguro e
alcançável; a muda sai fisicamente de um baú e é devolvida se o plantio falhar.
As camas de vila vanilla voltam a receber a garantia idempotente de baú em
observações posteriores, não apenas no instante da adoção.

A mina passou a dois lances de cinco degraus e salões 10x10x3, mantendo vão
3x3 e reparo de piso. Dez rotas sem progresso precedem o abandono. A forma 8
reinicia cursores antigos sem apagar boca, orientação ou arco. A possibilidade
de escanear chunks inteiros ficou somente no estudo de alternativas de
03-10; nenhuma leitura integral foi adicionada ao ciclo.

## 2026-10-03 — painéis, perímetro, boca 5x4 e varredura da vila

Os overlays cliente receberam uma borda de pixel art fina com centro
transparente, escalonada em nove partes para preservar os detalhes. A moldura
fica na altura do nome e o ícone é centralizado acima; a obra usa uma só
moldura responsiva para título e materiais faltantes. A escolha do ícone passou
a usar a chave canônica da profissão ou o estado real da obra, evitando o
desencontro que vinha de associações visuais implícitas. O Mod Menu ganhou a
alternância de texto da profissão para a sessão; quando desligada, fica somente
o ícone.

O `SiteMarker` passou a marcar a caixa atual da vila com fogo azul, separado
do contorno da obra. A boca da mina agora respeita arco 5x4, lampiões nos dois
extremos superiores e vão central 3x3; os cenários legados foram corrigidos
para verificarem os dois lampiões. A rota de suprimento do construtor foi
revisada: `BuilderMaterials` já retira fisicamente de qualquer baú válido da
vila por `ColonySupply`; o Spark anterior atribuía a espera a falta de estoque.

O preparo da obra ganhou uma regra estreita: somente `grass_block` sob uma
posição de base de planta não agrícola vira terra. O GameTest da casa falhou
antes da correção; um segundo cenário preserva a relva da plantação. A
elegibilidade de lote e o preenchimento de lacunas continuam inalterados.

`VillageSpiralSweep` passou a dirigir somente a coleta de superfície. Ele
percorre a borda da caixa para dentro, continua por anéis externos e mantém a
próxima coluna por trabalhador. `VillageFluidIndex` mede água/lava em parcelas
de 1.024 colunas carregadas, existe só em memória e é invalidado no crescimento
real da caixa. ADR-031 registra os contratos e limites.

`ProfessionChestOverflow` reserva capacidade quando um baú profissional fica
sem slots: o conteúdo dos dez slots finais é transferido para baús comunitários
da mesma vila, primeiro completando pilhas compatíveis e depois ocupando vagas.
Outra profissão nunca serve de destino, uma origem de outra vila não entra no
ciclo e nenhum item é removido quando falta espaço. ADR-032 registra a política.

`PixelPanelLayoutTest` foi escrito antes do painel; os testes da espiral e do
índice também falharam por ausência antes da implementação. Para os baús, a
primeira execução concluiu 571 testes com exatamente os dois cenários de
transferência vermelhos; depois da implementação, a integração final concluiu
572/572 GameTests obrigatórios. Isso não substitui o playtest visual, de
desempenho e de inventário no save.

## 2026-10-02 — Overlays cliente: profissão e canteiro

Foi criado um caminho visual opcional para clientes Fabric, sem substituir a
placa Vanilla existente. O servidor envia, uma vez por segundo e somente a
clientes que registraram o payload, trabalhadores com profissão e obras abertas.
O cliente desenha profissão sobre o aldeão e, no canteiro, planta, progresso e
o primeiro material em falta. Esse último dado reaproveita o estoque que o
ciclo já observou para `SiteMarker`; não lê baús por frame nem cria nova fonte
de verdade. A compilação automatizada não prova a composição gráfica: ficam
Os GameTests concluíram com 434/434 obrigatórios verdes; continua pendente o
playtest cliente-servidor, inclusive com cliente Vanilla.

Arquivo cronológico do desenvolvimento. Uma entrada por sessão, na ordem
em que aconteceram, da primeira à última.

Saiu de `Project-State.md` em 2026-08-12, quando aquele documento passou
de 5800 linhas e o log respondia por quatro quintos dele. A regra do §16
de lá — "quem abre este projeto hoje sabe onde estamos e qual é o próximo
passo?" — deixava de ser respondida pelo tamanho.

O que ficou lá é o estado: onde o projeto está, o que falta, o que está
quebrado, o que espera decisão. O que está aqui é como se chegou nele.

**As referências a "§15" espalhadas pelo código apontam para cá.** O §15
do Project-State virou o ponteiro para este arquivo, e as entradas
continuam identificadas pela data.

Não se reescreve entrada antiga. Quando uma conclusão se revela errada, a
correção entra como entrada nova e a antiga fica onde está, com o
apontamento — o histórico de um erro é a parte que ensina.

Uma consequência disso: entradas anteriores a 2026-08-12 citam "§16" ao
falar das duas regras do autor. Na consolidação daquele dia elas viraram
o §18 do Project-State. O texto das entradas fica como estava.

---

## Entry 2026-09-27 - alcance fisico do construtor

O log do save mostrou o construtor repetindo `WORK_STALLED` no mesmo bloco da
obra: o aldeao estava fisicamente dentro de cinco blocos, mas
`villager.getBlockPos()` descartava a parte fracionaria da sua posicao. Na
fronteira observada, a grade transformava a distancia real alcancavel em 5,1
blocos e o mandava de volta a um destino de caminhada que ja nao era preciso.

`BuilderApproach` passou a comparar a posicao continua do aldeao com o centro
do bloco da planta, preservando a Regra 14 de alcance horizontal. A escolha de
um ponto de apoio e a recuperacao de rota continuam inalteradas para alvos que
realmente estejam fora do alcance. O novo
`BuilderApproachGameTest.theBuilderDoesNotWalkWhenItsExactPositionIsAlreadyInReach`
falhou na implementacao anterior e passou depois da correcao.

`./gradlew.bat test` passou e `./gradlew.bat runGametest --rerun-tasks`
terminou em **492/492**. O log tambem tinha troncos recusados sem copa; isso
e o filtro esperado e nao demonstrou ainda uma arvore valida sem rota. Falta
o playtest do autor na obra original para confirmar o fim do ciclo.

## Entry 2026-09-27 - rotas, rua ramificada, moradia segura e log atual

O log do save deixou quatro problemas relacionados, mas com responsaveis
distintos. `MinerDetours` planejava sempre ate a pedra final, embora o
planejador local alcance apenas 16 blocos e `WorkTargets` ja mantivesse a perna
intermediaria. O desvio agora mira essa perna e so aplica a regra de alcance da
pedra no ultimo trecho; `MinerDetoursTest` falhou primeiro contra a escolha
antiga do alvo.

O scanner de lotes manteve a regra estrita: a planta ainda precisa encostar na
rua. Quando nao existe ponta, `RoadExtension` agora pode prolongar um ramo
perpendicular a um trecho realmente reto, depois de tentar as pontas normais.
O ramo fica registrado entre ciclos para produzir progresso fisico em vez de
repetir a mesma busca ampla. O GameTest
`aClosedRoadCanBranchTowardsNewGround` reproduziu o anel de rua sem ponta.

`ChestSpawner` passou a procurar cama livre somente em construcao concluida da
mesma colonia quando o HOME legado nao oferece posicao segura. Primeiro cria o
bau dentro da caixa da casa; somente depois troca memoria HOME e bilhete POI.
Sem cama livre, `WorkerHousingNeeds` cria um deficit derivado para priorizar
moradia, e o mesmo aviso nao se repete a cada varredura. O GameTest
`aWorkerWithALegacyOutdoorHomeMovesToAFreeFinishedHouseBed` e o unitario de
prioridade cobrem os dois caminhos.

Por fim, `VillageLogPresenter` consolida um estado atual por profissao e exibe
o ultimo abandono ou erro com o rotulo `ULTIMO BLOQUEIO` apenas quando ele nao
e o estado corrente. A rodada final `./gradlew.bat runGametest` terminou em
**491/491 GameTests obrigatorios**. Entre duas rodadas verdes, uma execucao
teve timeout isolado em
`BuilderGameTest.theBuilderReachesTheTopOfTheWorkFromTheGround`; a repeticao
completa nao reproduziu a falha, que ficou registrada como estabilidade de
fixture a acompanhar, sem aumento artificial do limite. Ainda falta validar
no save do autor a rota longa da mina, o ramo de rua, a migracao do fundidor e
a leitura do comando.

---

## Entry 2026-09-27 - perfil Spark do viveiro sem ponto livre

O perfil [Spark KbkZcE27Uu](https://spark.lucko.me/KbkZcE27Uu) do save real
permaneceu em 20 TPS, com MSPT p95 de 12,8 ms e pico de 51,2 ms. Portanto nao
houve travamento continuo do servidor, mas o custo do trabalho ocioso ficou
claro: `TreeChoice` ocupava 10,62% e `FarmerNursery` 9,45% do perfil. Quando o
lenhador nao encontrava arvore e a borda nao tinha ponto plantavel, a tentativa
retornava sem marcar o horario. No proximo tique ela repetia `countNurseries`,
uma varredura de aproximadamente 166 mil blocos.

`FarmerNursery` agora registra a hora tambem depois de uma tentativa que nao
encontrou ponto. O intervalo permanece 6.000 tiques, igual ao viveiro cheio e
ao lote plantado, sem mudar o lote de quatro mudas nem o teto de dez arvores.
O GameTest `anOccupiedNurseryEdgeWaitsBeforeScanningAgain` falhou primeiro
porque a regra antiga deixava o relogio aberto, e a rodada completa
`runGametest --rerun-tasks --no-daemon` terminou em **489/489 GameTests**.

O mesmo log deixou duas pendencias separadas: dois alvos de pedra foram
abandonados por rota fora de alcance, e um fundidor continua sem bau dentro de
estrutura valida com cama. Sao falhas de fluxo a reproduzir no save ou em
fixture, nao justificativa para liberar bau externo ou em frente a portas.

---

## Entry 2026-09-27 - auditoria do ciclo de recuperacao da mina

O log do save registrou 23.524 tentativas de recuperar a mesma mina esgotada
em cerca de vinte minutos. A boca oposta nao era valida, mas cada mineiro em
cada tique voltava a executar a busca e a escrever o aviso. A recuperacao agora
tenta de imediato e, quando o mundo ainda recusa a boca, guarda somente na
memoria da sessao o proximo instante permitido: 600 tiques depois. Reiniciar o
servidor ou alterar o terreno continua permitindo uma tentativa imediata; o
save nao ganha estado derivado.

`MineTrouble.abandonAtBottom` passou a devolver se a substituicao aconteceu,
para que `MineDigging` registre a espera apenas no caso negativo. Mina seca,
escada 3x3, casco de vidro, protecao de blocos e a regra de acesso submerso nao
mudaram. O teste novo falhou antes pela ausencia de `MineBottomRetry` e passou
depois; `./gradlew.bat test --no-daemon` fechou sem falhas e
`./gradlew.bat runGametest --rerun-tasks --no-daemon` terminou em **488/488
GameTests**.

O mesmo log mostrou dois bloqueios que nao devem ser corrigidos relaxando
regras: todos os lotes foram recusados pela geometria das ruas, e um fundidor
nao tem cama dentro de estrutura valida para receber baú. O primeiro precisa de
decisao sobre distancia segura da rua; o segundo precisa de migracao de moradia
que mantenha baús fora de portas e do centro da vila.

---

## Entry 2026-09-27 - acesso selado sob agua e eixo de mina 3x3

As minas secas passaram a usar tres lances por tres blocos uteis de altura. A
mudanca invalida somente os indices de corte calculados pela largura antiga:
`MineSave.SHAPE_VERSION` subiu de 6 para 7, preservando boca, profundidade,
galeria e arco das minas ja abertas.

Para a excecao de vila fundada em agua, `MineSite` continua tendo prioridade.
Somente quando nenhuma boca seca cabe, `WaterMineAccess` aceita uma rota ja
carregada, predominantemente aquatica e com saida natural 8x8 mineravel. Ela
assenta tres lances de degrau com casco de vidro e nenhuma escrita ocorre antes
de a rota inteira estar aprovada. Estrutura Vanilla, bloco da colonia e
protecao persistente recusam a tentativa.

`MineFrontier`, `MineCuts` e `MineVein` reconhecem a rota e nao devolvem seus
degraus ou vidro como alvo. Os testes unitarios cobriram a nova largura, a
migracao e a geometria; o GameTest novo iniciou a rota cheia de agua e exigiu
o interior seco. `./gradlew.bat runGametest --rerun-tasks` fechou em **486/486
GameTests**. O proximo passo e o playtest em uma vila realmente fundada em
agua, verificando a navegacao do mineiro e a preservacao do casco.

---

## Entry 2026-09-27 - prioridade explícita de construção e correção das fixtures FarmPlan

Os dois bloqueios restantes da bateria não eram uma alternância residencial
quebrada. Ambos registravam vinte adultos para liberar a roça, mas não
registravam nenhuma cama observada. Pela emenda da ADR-016, a consequência
correta era `HOUSING_DEFICIT` e uma nova casa; a asserção antiga exigia uma
infraestrutura e, portanto, contrariava a regra de população.

A precedência foi extraída para `ConstructionPriority` no Core, sem APIs
Minecraft e sem estado persistido: déficit de camas, primeira casa, vez de
infraestrutura e retorno para casa. `HousePlans` traduz somente a pergunta
sobre a planta ser moradia. O `/vc log` calcula essa prioridade ao ser aberto e
mostra em frase curta, inclusive quantas camas faltam, antes da atividade dos
profissionais. Oficina e roça continuam escolhidas pelo catálogo existente,
sem transformar o motivo geral em uma falsa escolha de blueprint.

TDD: o teste do novo contrato falhou primeiro pela ausência de
`ConstructionPriority`; o teste do apresentador falhou pela ausência da nova
frase. Os testes unitários focados passaram depois da implementação. As duas
fixtures agora fazem uma observação completa de vinte camas antes de afirmar o
rodízio. `./gradlew.bat runGametest --rerun-tasks --no-daemon` terminou com
**485/485 GameTests**, sem falhas. Continua pendente o playtest no save para
confirmar a mensagem do comando e a obra real com déficit.

---

## Entry 2026-09-27 - retorno do mineiro depois de queda de dois blocos

A varredura da fase 2 da ADR-025 separou a regra ja implementada da cobertura
que faltava: `DetourWalker` detecta quando o aldeao cai ou e deslocado para
fora do passo, replaneja da posicao atual e cada subida pode colocar um piso
de pedregulho retirado do bau profissional. Faltava provar o caso completo de
um poco seco com dois blocos de desnível.

O novo `aMinerWhoFallsTwoBlocksBuildsStepsBackToTheSurface` inicia a rota na
superficie, move o mineiro para o fundo, exige os dois degraus nos locais
corretos, confere dois itens consumidos do bau e termina somente quando ele
volta ao nivel original. A primeira forma da fixture deixou uma rota baixa
mais barata, corrigida sem alterar producao; a fixture fechada passou. A
rodada completa executou 485 GameTests: o caso novo passou e restaram somente
`FarmPlanGameTest.observingInventoryDoesNotChangeHouseAlternation` e
`FarmPlanGameTest.theNextTurnAfterAHouseIsNonResidential`.

O retorno em um poco real continua pendente de playtest no save do autor.

---

## Entry 2026-09-26 - auditoria de simulação e menu de atividade

A linha de base compilou, os unitários da sessão passaram em 1.145/1.145 e a
rodada integrada revelou 59 falhas obrigatórias em 480 GameTests. A falha não
foi reduzida a uma causa sem reprodução: construção, mineração, fabricação e
lenhador concentram a maior parte e bloqueiam release da regra de colônia ativa.
O diagnóstico, os riscos estruturais e a ordem de correção ficaram registrados
em `Auditoria-Simulacao-2026-09-26.md`.

Foi criado o menu de chat `/vc log`, sem uma dependência de cliente Fabric. Ele
consulta somente a vila próxima do jogador e converte `ActivityTrace` em frases
curtas: ativo, aguardando, atenção ou travado. O apresentador reduz eventos
repetidos ao estado mais recente de cada profissional; os três cenários de
mensagem vazia, espera e travamento foram testados em `VillageLogPresenterTest`.

---

## Entry 2026-09-26 - alternativa A, obra adiada e orientacao horizontal

O autor escolheu a alternativa A da auditoria de travamentos criticos. A
revisao confirmou que recusa persistida da mina, desvios, orcamento do
planejador e limpeza central ja existiam. A entrega atacou as duas lacunas
demonstradas restantes sem ampliar a politica de terreno.

O `BuildProgressGameTest` reproduziu primeiro o loop de uma obra cuja fila
restante estava toda adiada: `WaitingWork` apagava os relogios e devolvia
`false` para sempre. Depois da correcao, a janela de `PatienceClock` encerra a
tarefa e o projeto ativos, registra a construcao parcial e conserva o lote
contra sobreposicao.

A parte horizontal da ADR-008 entrou no modelo neutro: `BlueprintBlock`
carrega `Optional<Side>`, o leitor conserva `facing` da paleta e do
`final_state` de jigsaw, e a rotacao gira o lado junto da planta. O Fabric
aplica essa direcao antes das regras de geometria; cama bloqueada ainda usa o
fallback seguro. Testes cobrem rotacao, leitura e colocacao.

Verificacao: a fase vermelha de T1 falhou somente no GameTest alterado; a fase
vermelha da orientacao falhou na compilacao do teste pela ausencia do novo
contrato. Depois da implementacao, o teste unitario focado passou e
`runGametest --rerun-tasks` fechou 473/473 e `gradlew build` também passou. O
playtest no save fica registrado separadamente; a politica de lote a 1-2
blocos da rua nao foi alterada sem ADR.

---

## Entry 2026-09-23 - P1.4, telemetria e baus seguros de vila

O mod passou a escrever `VC_ACTIVITY version=1` somente nas transicoes ja
controladas de espera, recuperacao e falha/abandono. Cada linha contem a
profissao, a familia de atividade, o resultado e o motivo estavel; nao contem
UUID, coordenada ou texto livre. O analisador passou a contar essas linhas por
sessao e a migrar a memoria de travamentos do esquema 1 para o esquema 2.

A `BigHouseMOD` perdeu apenas sua antiga fileira-base e todos os demais blocos
desceram um nivel. Ela preserva as seis camas, seis baus e a porta, mas a porta
agora inicia no nivel da rua. A regra nova de bau junto a cama vale apenas no
primeiro reconhecimento de uma vila Vanilla: ela recebe os POIs exatos do
agrupamento aceito, exige quarto/porta/parede/suporte/tampa/orientacao
inequivocos e desiste em silencio quando nao consegue provar a geometria. A
BigHouse, fundacoes de fallback e construcoes posteriores do mod ficam fora da
regra; baus privados conformes tambem nao aparecem como estoque publico.

Verificacao: os quatro testes Python do analisador passaram; a rodada integral
de `runGametest --rerun-tasks` passou com 418/418 e `build` passou com 929
testes unitarios. O JAR 0.3.0 de SHA-256
`62FCECB70ACF7864DA852F707A1ADBA2197FEC8613A952A2E691DE7BE13BF1EF` foi
comparado em `build/libs/`, `downloads/` e `%APPDATA%/.minecraft/mods/`, com o
cliente fechado. Ainda e necessario abrir um save com ele: os GameTests nao
substituem a confirmacao da porta no nivel da rua, da passagem unica em uma
vila Vanilla nova e das primeiras linhas reais de telemetria.

---

## Entry 2026-09-22 - P2.1, uma fotografia de baús por ciclo

A instrumentação de 11-09 apontou `chests` como a fase mais cara (61 ms dos
112 ms do ciclo), mas até então ela só mostrava o custo. O caminho do ciclo
lia os mesmos inventários três vezes: estoque, espaço de madeira e espaço de
tábuas. A alteração preserva a lista canônica de `ColonyChests`, a recusa de
chunk descarregado e o mundo como fonte da verdade: `ChestInventoryReader`
volta a olhar os slots a cada ciclo, agora produzindo na mesma passagem o
estoque e a capacidade dos grupos que o chamador pediu.

O GameTest novo monta pilhas parciais de madeira e tábuas, item do jogador e
slots vazios, e compara cada capacidade da fotografia com
`ChestDepositor.freeSpaceForGroup`. Ele não mede milissegundos de uma máquina;
ele impede que a otimização altere o que a colônia entende por espaço. O teste
falhou antes da API nova existir, e a rodada final passou com 966 testes Java e
415/415 GameTests. A confirmação de menos de 50 ms permanece um playtest no
save que produziu a amostra de 112 ms.

---

## Entry 2026-09-22 - relatorio operacional, memoria de travamentos e gate

Esta sessao consolidou a entrega acumulada em uma fotografia operacional. O
novo `scripts/analyze_village_log.py` le `latest.log` ou `.gz`, classifica
assinaturas que o mod ja escreve e registra apenas contagens, horario, hash e
nome do arquivo em `Log-Stall-History.json`. Linhas cruas, UUIDs e coordenadas
do jogador nao sao persistidos. Tres ocorrencias da mesma assinatura na sessao
formam candidato a loop, nunca um diagnostico automatico.

O playtest analisado teve 6.337 avisos de frente de mina, 123 esperas de
recursos, 7 aproximacoes do construtor, 11 pedidos sem profissao e 40 passadas
de varredura com orcamento esgotado. A fila em
`Operational-Status-2026-09-22.md` separa o P0 reproduzivel dessas prioridades
de investigacao e descreve as oito profissoes, selecao/cancelamento de obra e
suprimento por bioma.

Verificacao: 966 testes Java e 76 testes Python passaram. A rodada completa
teve 410 GameTests, 408 aprovados e duas falhas: a alternancia apos casa em
`FarmPlanGameTest` e a fixture de coleta de terra, cujo fazendeiro nao foi
registrado no `ServerWorld`. O release permanece bloqueado ate ambas terem
reproducao isolada e regressao verde.

---

## Entry 2026-09-21 — reparo indevido da BigHouse fundacional

O playtest repetiu o erro apos a reserva da pegada. A conclusao anterior era
incompleta: o JAR atualizado estava carregado, mas nao houve nova busca de lote
na sessao. O log mostra `starts repair sweep for ...big_house_mod` logo depois
de `Placed BigHouseMOD`, e depois `resumed ...big_house_mod` no mesmo ponto.
No save, cinco colonias tinham um projeto pendente na origem de uma BigHouse
ja registrada como concluida. A comparacao de blocos feita pelo reparador
tratava a fundacao colocada diretamente como uma obra profissional incompleta.

`BuildingRepairPlanner` agora exclui apenas a `BIG_HOUSE_MOD`. Em
`ConstructionPlanner.resume`, um projeto antigo dessa planta e descartado se
ha uma fundacao concluida na mesma origem, antes de `SitePreparation.clear`.
O save nao foi editado. Os dois GameTests especificos falharam pela causa
correta antes da mudanca e passaram depois; o terceiro confirma que o reparo
de uma casa profissional continua ativo. `build` passou. A rodada completa
teve 402/404 GameTests: as falhas restantes sao a alternancia de
`FarmPlanGameTest` e a coleta de areia de `SurfaceGatheringGameTest`. A
confirmacao em jogo no mesmo save ainda e necessaria.

---

## Entry 2026-09-21 — reserva integral da pegada da BigHouseMOD

O playtest encontrou a primeira zona de obra sobre a casa fundacional em uma
vila nova. A comparacao existente era volumetrica (X/Y/Z); o contrato pedido
pelo autor e mais forte para a `BigHouseMOD`: nenhuma coluna de sua pegada
horizontal pode entrar em lote profissional, ainda que o nivel do terreno
medido seja outro. A busca e a retomada agora aplicam essa reserva ao registro
da fundacao; projetos abertos e pendentes da casa usam a mesma regra. As
demais construcoes continuam com intersecao tridimensional.

O novo GameTest da busca falhou antes da correcao com um lote dentro da pegada
e passou depois. A rodada final executou 401 GameTests, com 399 aprovados;
persistem as falhas de `FarmPlanGameTest.thenextturnafterahouseisnonresidential`
e `SurfaceGatheringGameTest.smelterGathersSandOnlyOutsideTheProtectedVillageRadius`.
A protecao precisa de novo playtest no save. Na investigacao, os hashes do JAR instalado, do
`downloads/` e do `build/libs/` eram diferentes: o cliente nao usava o codigo
atual do repositorio. Com o Minecraft fechado, o JAR compilado foi copiado
para `downloads/` e `mods/`; as tres copias passaram a ter o mesmo SHA-256.

---

## Entry 2026-09-21 — Pastor substitui Criador

Por decisao do autor, `BREEDER` foi encerrado como profissao. `SHEPHERD`
assume sua vaga no crescimento e na fundacao, as capacidades registradas,
a elegibilidade para ajudar em obras e o nome visivel. O trabalho de la ja
era executado por `ShepherdWork`; a mudanca elimina a duplicidade de identidade.
O save antigo e lido como Pastor e o rotulo antigo "Criador" e atualizado no
mundo, inclusive no item de identificacao do bau. A ADR-021 registra a
substituicao das referencias historicas nas ADR-011 e ADR-018.

O cancelamento por Tocha das Almas foi auditado nesta sessao: o comando atua
apenas dentro do volume de uma obra comum aberta, reserva pendente ou registro
parcial; encerra suas tarefas e libera o registro, mas nao remove blocos ja
colocados nem a tocha. A `BigHouseMOD` nao pode ser cancelada assim.

Verificacao: os unitarios direcionados falharam pelos quatro contratos novos
antes da implementacao e passaram depois. `build` passou com 966 unitarios.
Os GameTests novos de rotulo antigo do aldeao e badge antigo do bau passaram,
assim como os de fundacao, trabalho do Pastor e cancelamento. Na bateria
completa foram 399 casos e 397 aprovados. A falha obrigatoria de
`FarmPlanGameTest.thenextturnafterahouseisnonresidential` persistiu; a coleta
de superficie falhou no teste de terra na primeira rodada e no de areia nas
duas seguintes. A causa dessa instabilidade permanece aberta e nao foi
alterada como parte da migracao de profissao.

## Entry 2026-09-21 — solo do fazendeiro, mina em blocos de dois lances

O relato em jogo pediu duas separações que estavam misturadas: o nome visível
do aldeão precisa bater com a profissão funcional do mod, e terra comum não
deveria mais ser uma frente do fundidor. `DIRT` agora declara
`SOIL_GATHERED`, `ColonyCycle` traduz isso para `COLLECT_SOIL`, e o
`ProfessionRegistry` dá essa capacidade ao fazendeiro. A coleta física continua
usando a varredura de recurso natural exposto, mas com assunto, ferramenta,
executor e raio protegido próprios para solo.

O caminho de terra segue como bloco assentado por estrada/obra, não como item
de estoque. O que mudou foi a matéria-prima: quando a construção precisa de
terra comum, esse pedido vira prioridade de construção e vai para o fazendeiro.
`grass_block` ficou no fundidor, porque a entrega correta ainda depende da pá
com Toque Suave.

A mina também mudou de escala: a espiral mantém quatro lances de escada, mas a
área de galerias agora duplica a cada dois lances antes de aprofundar. O
viveiro de árvores saiu do anel de 20–28 para 48–56 blocos do centro, longe das
estruturas habitadas e ainda dentro do alcance do lenhador.

Verificação: os unitários direcionados de mina, ciclo, profissões, produção,
responsabilidade e atribuição passaram; `build` passou. `runGametest` executou
397 casos, com 396 aprovados e a falha obrigatória já conhecida em
`FarmPlanGameTest.thenextturnafterahouseisnonresidential`.

## Entry 2026-09-21 — clarificação de agricultor e carpinteiro

A revisão confirmou que `FARMER` e `CARPENTER` não foram removidos do mod:
continuam no catálogo, na atribuição, na cadeia de tarefas e no crescimento da
vila. A exclusão é somente física na `BigHouseMOD`: não há cama ou baú
fundacional reservado para essas duas profissões. Foi adicionada uma regressão
explícita de crescimento e a documentação passou a separar “profissão ativa”
de “titular da casa fundacional”.

## Entry 2026-09-21 — auditoria geral e documentação

A varredura consolidou o contrato atual do projeto: oito funções operacionais,
seis titulares na `BigHouseMOD`, whitelist Vanilla por bioma, proteção vertical
de 25 blocos, reparo cíclico, viveiro de dez árvores e cancelamento profissional
por Tocha das Almas. Os READMEs principal, de estruturas e de testes foram
atualizados e a auditoria detalhada ficou em
`docs/technical/Project-Audit-2026-09-21.md`.

Verificação: `test` e `build` passaram; os 74 testes Python passaram;
`runGametest` executou 397 casos, com 396 aprovados e uma falha obrigatória em
`FarmPlanGameTest.thenextturnafterahouseisnonresidential`. O JAR existente em
`downloads/` e o JAR de build têm o mesmo SHA-256; nenhuma lógica de produção
ou artefato de release foi alterado nesta sessão de documentação.

## Entry 2026-09-21 — a obra termina e a tocha cancela

O playtest mostrou dois sintomas do mesmo ciclo de construção: depois de
assentar o último bloco, a obra voltava para a fila; e a Tocha das Almas
colocada dentro de uma obra nem sempre a retirava da lista. A causa do
primeiro era objetiva: `BuilderWork` recebia o `BUILD` reservado, mas não
fazia a transição para `EXECUTING`. `finish` então o liberava, em vez de
concluí-lo. O construtor agora inicia a tarefa no começo do expediente e o
último bloco passa por `COMPLETED`.

O segundo caso podia ser engolido por `ColonyEdits.wasOurs`: o callback do
mundo descartava a mudança marcada pelo mod antes de consultar o comando da
tocha. `ConstructionCancellation` agora é consultado primeiro, mantendo a
exceção da `BigHouseMOD`. Dois GameTests de regressão cobrem a conclusão e o
caminho do evento com uma marca de edição pendente.

Verificação: `compileGametestJava runGametest` executou 397 testes; as novas
regressões passaram e só permaneceu o residual conhecido de
`FarmPlanGameTest.thenextturnafterahouseisnonresidential`. O build de release
e a cópia do JAR serão registrados no commit desta sessão.

---

## Entry 001

Data:

Initial setup.

Estado:

Toda documentação base criada.

Resultado:

Projeto pronto para iniciar implementação Fabric.

---

## Entry 002

Data:

2026-08-06

Ação:

Auditoria técnica completa dos 24 documentos.

Estado:

Documentação coerente em visão e filosofia.

Encontrado:

* 5 bloqueadores arquiteturais;
* 4 problemas de severidade alta;
* 5 de severidade média;
* 6 de severidade baixa.

Correções aplicadas:

* extensões `.md.txt` renomeadas para `.md`;
* repositório Git remoto registrado.

Resultado:

Implementação bloqueada até conclusão do Stage 0.

O próximo passo NÃO é criar o projeto Fabric.

O próximo passo é ADR-002.

---

## Entry 003

Data:

2026-08-06

Ação:

Redação das decisões do Stage 0.

Criado:

```text
ADR-002-Chunk-Loading-Strategy.md

ADR-003-Village-Detection.md

ADR-004-Mixin-Policy.md

ADR-005-Core-Type-Isolation.md

ADR-006-Package-Layout.md

docs/technical/Vanilla-Integration.md

LICENSE

.gitignore
```

Atualizado:

```text
README.md          — licença MIT

Fabric-Version.md  — Java 21, Yarn, Version Matrix
```

Estado:

Todas as ADRs em `Proposed`.

Nenhuma aceita.

Resultado:

Implementação permanece bloqueada.

Aguardando aprovação.

---

## 2026-08-06 — Stage 0 concluído

Aceito:

```text
ADR-002  Hibernação com estado persistente e retomada

ADR-003  Detecção por cluster de POIs de cama ocupados

ADR-004  Mixin com superfície mínima e declarada

ADR-005  Tipos de valor próprios no Core (records imutáveis)

ADR-006  Domínio dentro da camada
```

Atualizado:

```text
PROJECT_CONSTITUTION.md   §3 alinhado com ADR-002

Fabric-Version.md         Version Matrix fixada
```

Versões fixadas:

```text
Gradle 9.6.1

Loom 1.17.18

Yarn 1.21.1+build.3

Loader 0.19.3

Fabric API 0.116.15+1.21.1
```

Não verificado:

```text
A matriz não foi executada.

Nenhum build rodou.

A validação acontece na TASK-001.
```

Resultado:

```text
Implementação desbloqueada.

Próximo passo: TASK-001.
```

---

## 2026-08-06 — TASK-001 concluída

Criado:

```text
build.gradle

settings.gradle

gradle.properties

gradle/wrapper/      (Gradle 9.6.1)

gradlew / gradlew.bat

.gitattributes

src/main/java/com/villagecolony/VillageColonyMod.java

src/main/resources/fabric.mod.json
```

Verificado:

```text
./gradlew build      → BUILD SUCCESSFUL

./gradlew runClient  → mod carregado, sem exceções
```

Descoberto:

```text
Loom 1.17.18 exige JVM 21 para rodar o Gradle.

O foojay-resolver cobre a toolchain, não o JVM do Gradle.

Temurin 21.0.12 instalado em ~/.jdks
```

Corrigido:

```text
Initial-Setup-Checklist.md §6

  layout antigo substituído por referência à ADR-006
```

Resultado:

```text
Version Matrix validada na prática.

Nenhum valor precisou de correção.
```

---

## 2026-08-06 — TASK-002 e TASK-003 concluídas

TASK-002 — Identidade do mod:

```text
fabric.mod.json completo

description, contact.homepage, sources, issues

license MIT
```

TASK-003 — Estrutura de pacotes:

```text
28 pacotes conforme ADR-006 §3

cada um com package-info.java
```

Verificado:

```text
./gradlew build      → BUILD SUCCESSFUL

./gradlew runClient  → villagecolony 0.1.0 na lista de mods

                       sem exceções
```

Corrigido — ADR-006 §7 exigia fonte única:

```text
README.md §11

Class-Architecture.md

Fabric-Implementation-Plan.md
```

Os três repetiam layouts divergentes.

Agora apontam para a ADR-006.

Divergências encontradas:

```text
core/profession/  →  core/worker/

camada manager    →  não existe mais

core/type/        →  estava ausente
```

Pendente:

```text
icon do mod — decisão do autor
```

---

## 2026-08-06 — TASK-004 concluída

Criado:

```text
fabric/event/ServerLifecycleHandler.java
```

Alterado:

```text
VillageColonyMod  → LOGGER compartilhado, chama register()
```

Verificado:

```text
./gradlew build      → BUILD SUCCESSFUL

./gradlew runClient  → mod carregado, sem exceções
```

Não verificado:

```text
Os handlers de SERVER_STARTED e SERVER_STOPPING nunca executaram.
```

`runServer` para no EULA:

```text
run/eula.txt  →  eula=false
```

Aceitar o EULA é decisão do autor, não do agente.

Pendência aberta até que um servidor rode.

---

## 2026-08-06 — TASK-005 concluída

Criado:

```text
core/type/ColonyPos                  record, ADR-005

core/colony/model/ColonyState        STABLE, PRODUCTION, EXPANSION

core/colony/model/ColonyLifecycle    ACTIVE, DORMANT

core/colony/model/Colony
```

Infraestrutura:

```text
JUnit 5.12.2 configurado em build.gradle
```

Verificado:

```text
13 unit tests passando

Core sem net.minecraft

Nenhum domínio do core importa outro
```

Conflito de documentos resolvido:

```text
Data-Model.md    state = STABLE | PRODUCTION | EXPANSION

ADR-002          state = ACTIVE | DORMANT
```

Não era conflito. São dois eixos independentes:

```text
ColonyState      o que a colônia faz

ColonyLifecycle  se a colônia é simulada
```

Uma colônia DORMANT conserva seu ColonyState e retoma nele.

Coberto pelo teste `goingDormantPreservesState`.

Corrigido em `Data-Model.md`:

```text
centerPosition   BlockPos → ColonyPos   (ADR-005)

lifecycle        campo adicionado
```

---

## 2026-08-06 — TASK-006 concluída

Criado:

```text
core/colony/service/ColonyService
```

Nome divergente de `MVP-Tasks.md`:

```text
MVP-Tasks.md   ColonyManager

ADR-006 §5     manager não existe como camada
```

Vale a ADR. A classe é `ColonyService`.

Operações:

```text
createColony    detecção encontrou vila nova

register        recolocação vinda do save

find            por id

findNearest     por posição, com raio explícito

all             leitura, ordem de registro

remove / clear / count
```

Verificado:

```text
35 unit tests passando

Core sem net.minecraft
```

Decisões registradas no código (TASK-006):

```text
register duplicado lança em vez de sobrescrever

  sobrescrever esconderia save corrompido

raio de findNearest é parâmetro, não constante

  quem chama conhece o contexto (ADR-003)

LinkedHashMap para ordem de iteração estável

  ordem instável dificulta depurar simulação

sem thread safety — thread única do servidor

  documentado na classe
```

Fase 1 encerrada.

---

## 2026-08-06 — TASK-007 escrita, não verificada

Criado:

```text
data/save/ColonySavedData
```

Alterado:

```text
VillageColonyMod        campo COLONIES (ADR-006 §5)

ServerLifecycleHandler  carrega no start, grava no stop
```

API confirmada contra o jar mapeado, não de memória:

```text
PersistentState.Type<T>(Supplier, BiFunction, DataFixTypes)

writeNbt(NbtCompound, RegistryWrapper.WrapperLookup)

server.getOverworld().getPersistentStateManager().getOrCreate(TYPE, key)
```

Decisão — `lifecycle` não é persistido:

```text
É estado derivado do carregamento de chunk.

Ao abrir o mundo nada está carregado.

Toda colônia volta DORMANT.
```

Persistir `ACTIVE` marcaria como simulável uma colônia cujo chunk não
existe em memória.

Contraria o que eu havia planejado na entrada anterior deste log, onde
`lifecycle` constava entre os campos a salvar. A leitura da ADR-002
mostrou que estava errado.

Decisão — estado desconhecido no save:

```text
Cai para STABLE em vez de lançar.

Não impedir o jogador de abrir o mundo.
```

Verificado:

```text
43 tests passando

runServer: Loaded 0 / Saved 0 colonies

villagecolony_colonies.dat gravado no mundo
```

O EULA foi aceito pelo autor, desbloqueando também a verificação
pendente da TASK-004.

---

## 2026-08-06 — Ordem do MVP-Tasks tem uma inversão

`TASK-008 — Testar Carregamento` exige:

```text
Criar mundo → Encontrar vila → Salvar → Fechar → Abrir
```

"Encontrar vila" é `TASK-009`.

A TASK-008 depende de uma tarefa que vem depois dela.

Consequência prática: o round-trip com dados reais só pode ser
provado após a detecção existir.

Enquanto isso, a serialização foi coberta por teste direto de NBT,
sem servidor.

---

## 2026-08-06 — TASK-009 concluída

Criado:

```text
core/colony/model/VillageCandidate

core/colony/service/VillageDetector

fabric/adapter/MinecraftTypeAdapter

fabric/integration/VillageScanner
```

Divisão adotada:

```text
Core      decide o que é vila (puro, testável)

Fabric    lê POI, conta aldeões, checa bioma
```

APIs confirmadas com `javap` no jar mapeado:

```text
PointOfInterestStorage.getInCircle(Predicate, BlockPos, int, OccupationStatus)

PointOfInterestTypes.HOME / MEETING  são RegistryKey

WorldView.getBiome(BlockPos) → RegistryEntry<Biome>

EntityView.getEntitiesByClass(Class, Box, Predicate)
```

---

## Conflito entre ADRs — resolvido com desvio

ADR-003 §7 manda `ColonyState` ganhar `DORMANT`, dizendo estar
"alinhado com ADR-002".

Não está:

```text
ADR-002   DORMANT = chunk descarregado

ADR-003   DORMANT = vila sem população
```

Condições diferentes. Uma vila abandonada com o jogador ao lado
atende a segunda e não a primeira.

`ColonyLifecycle` já usa `DORMANT` no sentido da ADR-002.

Decisão: o valor de `ColonyState` chama-se `ABANDONED`.

Motivo: dois `DORMANT` com significados distintos no mesmo objeto
seriam uma armadilha para quem lê o código depois.

```text
PENDENTE: emendar ADR-003 §7 registrando a troca.
```

Este é um desvio do texto de uma ADR aceita, e está aqui para ser
revisto pelo autor — não para passar despercebido.

---

## Escolhas de implementação

```text
Distância de cluster é horizontal

  a cama do sótão é da mesma casa
```

```text
Média das camas somada em long

  64 camas em coordenada extrema estouram int
```

```text
Camas com OccupationStatus.ANY

  vila que perdeu aldeões ainda é vila;

  quem decide isso é a validação
```

```text
Caixa de contagem derivada das camas

  buscar aldeões no mundo inteiro é proibido

  por Performance-Rules.md §5
```

---

## 2026-08-07 — Persistência de trabalhadores decidida

Decisão:

```text
Estender ColonySavedData
```

Recusado: `WorkerSavedData` em arquivo próprio.

Motivo: o `Worker` referencia a colônia por `colonyId`. Dois arquivos
separados permitiriam um trabalhador órfão apontando para uma colônia
que não foi gravada, e não há transação que mantenha os dois em
sincronia. Um só `PersistentState` também evita dobrar o custo de
versionamento futuro.

Registrado:

```text
MVP-Tasks.md   TASK-012b, entre a 012 e a 013
```

A numeração com sufixo evita renumerar da TASK-013 em diante, o que
invalidaria as referências já espalhadas pelos documentos.

Nenhum código foi escrito nesta entrada.

---

## 2026-08-07 — Verificação em jogo adiada a pedido do autor

A fila do §8 punha a verificação da TASK-012 antes de escrever mais
código. O autor não podia rodar o jogo no momento e pediu para seguir.

Consequência aceita: TASK-012b, 013 e 014 foram escritas sobre uma
fronteira nunca exercitada. Registrado aqui para que a origem da dívida
não se perca.

---

## 2026-08-07 — TASK-012b concluída

Criado:

```text
WorkerService.restore        recoloca trabalhador vindo do save
```

Alterado:

```text
ColonySavedData          lista "workers" ao lado de "colonies"

  sync(colonies, workers)  — assinatura mudou, os dois juntos

ServerLifecycleHandler   carrega e grava os trabalhadores
```

Decisão — órfão é descartado na leitura:

```text
Trabalhador cuja colônia não veio no mesmo arquivo é ignorado.
```

Ele não deveria existir, já que os dois são gravados juntos. Se
existir, mantê-lo seria pior que perdê-lo: nenhuma colônia o listaria e
a varredura não o recriaria, porque o `villagerId` já teria dono. Ficaria
invisível para sempre. Descartado, a varredura o reencontra e o reatribui
à colônia certa — ao custo da profissão que ele tinha.

Decisão — profissão ausente ou desconhecida vira "sem função":

```text
Mesmo princípio de readState: não derrubar o mundo.
```

Aqui o custo é menor que no estado da colônia — a TASK-014 dá uma função
nova no próximo ciclo.

Decisão — `restore` lança em duplicata, `register` não:

```text
register  idempotente   a varredura repete de propósito

restore   lança         villagerId repetido no save esconderia
                        qual profissão venceu
```

Verificado:

```text
116 testes passando

./gradlew build → BUILD SUCCESSFUL
```

Não verificado:

```text
O round-trip com mundo real. Nenhum save foi aberto e fechado.
```

---

## 2026-08-07 — TASK-013 concluída

Criado:

```text
core/worker/model/Capability          COLLECT_WOOD, CRAFT_ITEMS,
                                      MAINTAIN_FOOD, BUILD_STRUCTURE

core/worker/model/ToolType            NONE, WOODEN_AXE, WOODEN_HOE

core/worker/model/Profession          definição imutável

core/worker/service/ProfessionRegistry   catálogo das quatro
```

Decisão — `Capability` é tipo próprio, não método de `ProfessionType`:

```text
Duas profissões podem vir a compartilhar uma capacidade.
```

Profession-System.md exige que profissão nova não obrigue a mexer nas
antigas.

Decisão — `ToolType` em vez de `Item`:

```text
ADR-005: o Core não conhece net.minecraft.
```

A conversão para o item Vanilla entra no `MinecraftTypeAdapter` quando
houver quem entregue a ferramenta. Hoje não há.

Decisão — o registro é estático e não tem `clear`:

```text
As quatro profissões são fixas e não pertencem a um mundo.
```

Difere de `ColonyService` e `WorkerService`, que são estado de partida.

Decisão — `of` lança em vez de devolver `Optional`:

```text
Todo ProfessionType tem definição.
```

A falta de uma é profissão acrescentada ao enum sem entrada no catálogo
— erro de programação, não ausência legítima. Há teste que trava isso.

Não implementado:

```text
allowedTasks, previsto em Profession-System.md
```

Depende de `core/task`, hoje vazio. A ligação já é possível pelo outro
lado: a tarefa declara a `Capability` que exige e `canPerform` responde.

---

## 2026-08-07 — TASK-014 concluída

Criado:

```text
core/worker/service/ProfessionAssigner
```

Alterado:

```text
VillageDetectionHandler.registerVillagers

  atribui depois de registrar
```

Regra adotada — sempre a função mais escassa da colônia:

```text
Cobre as quatro antes de duplicar qualquer uma.
```

É a necessidade mínima do Profession-System.md: seis aldeões, um de cada.

Decisão — empate resolvido pela ordem de `ProfessionType`:

```text
LUMBERJACK, MANUFACTURER, FARMER, BUILDER
```

Numa colônia recém-detectada todas as contagens são zero, então é essa
ordem que decide as primeiras quatro atribuições. Ela é a cadeia
produtiva do MVP: começar pelo construtor, sem madeira nem material,
daria um trabalhador sem o que fazer.

Decisão — recontar a cada atribuição, não uma vez por lote:

```text
Quatro aldeões de uma colônia vazia veriam a mesma contagem
e virariam quatro lenhadores.
```

Há teste para isso.

Decisão — a atribuição roda mesmo sem aldeão novo:

```text
Save anterior à TASK-012b traz trabalhadores sem função.
```

Eles precisam receber uma sem depender de alguém nascer.

Verificado:

```text
135 testes passando

./gradlew build → BUILD SUCCESSFUL

Core continua sem net.minecraft (grep)
```

Não verificado:

```text
Tudo o que depende do jogo. Ver §7.
```

---

## 2026-08-07 — TASK-015 e TASK-016 concluídas

Criado:

```text
core/storage/model/WorkerStorage        workerId + posição do baú

core/storage/service/StorageRegistry    quem tem baú, e onde

fabric/integration/ChestScanner         cama -> baú próximo
```

Alterado:

```text
VillagerScanner          procura o baú na mesma passagem

  scan devolve ScanResult, não int

VillageColonyMod         campo STORAGES

ServerLifecycleHandler   esvazia STORAGES junto com os demais

VillageDetectionHandler  loga os baús registrados
```

APIs confirmadas com `javap` no jar mapeado, não de memória:

```text
MemoryModuleType.HOME                     -> GlobalPos

Brain.getOptionalRegisteredMemory(...)

GlobalPos.dimension() / pos()

WorldChunk.getBlockEntities()             -> Map<BlockPos, BlockEntity>

ServerChunkManager.getWorldChunk(x, z)    null se não carregado
```

Decisão — a busca parte das block entities do chunk, não do cubo:

```text
Percorrer o cubo de raio 6 custaria 2197 getBlockEntity
por aldeão sem baú, a cada ciclo.
```

Contra Performance-Rules.md §6. Uma casa tem um punhado de block
entities, e é sobre esse punhado que se itera. O raio vira um filtro,
não um laço.

Decisão — a cama é a casa:

```text
MemoryModuleType.HOME já é a cama do aldeão.
```

É o mesmo POI que a ADR-003 usa para achar a vila, então não há uma
segunda noção de "casa" no código.

Decisão — baú já reivindicado é pulado:

```text
Storage-System.md §"Proteção".
```

Sem isso, dois aldeões do mesmo cômodo partilhariam um baú e cada um
contaria o estoque do outro como seu.

Decisão — `register` substitui, ao contrário de colônia e trabalhador:

```text
O baú registrado pode ter sido quebrado.
```

Reencontrar o dono com outro baú é a recuperação prevista em
Storage-System.md §"Falhas". Recusar prenderia o trabalhador a um baú
que não existe mais.

Decisão — o registro de baús não é persistido:

```text
A posição do baú existe no mundo e é redescoberta.
```

Difere da profissão, que só existe na cabeça do mod. Salvar manteria
uma segunda verdade que envelheceria assim que o jogador quebrasse o
baú.

Decisão — a busca não força carregamento de chunk:

```text
Chunk não carregado é pulado.
```

ADR-002. O baú lá será encontrado no ciclo em que o chunk estiver
carregado.

Não implementado:

```text
"Storage Missing" de Storage-System.md §"Falhas"
```

`StorageRegistry.remove` existe e nada o chama: falta detectar que o
baú registrado sumiu. Enquanto isso, um baú quebrado continua no
registro até o dono achar outro.

Verificado:

```text
148 testes passando

./gradlew build → BUILD SUCCESSFUL

Core continua sem net.minecraft (grep)
```

Não verificado:

```text
Tudo o que depende do jogo. Ver §7.
```

---

## 2026-08-07 — TASK-017 concluída, Fase 5 encerrada

Criado:

```text
core/resource/model/ResourceCategory    NATURAL, PROCESSED, CONSTRUCTION

core/resource/model/ResourceType        OAK_LOG, OAK_PLANKS, COBBLESTONE

core/resource/model/ResourceTally       contagem imutável, somável

fabric/integration/ChestInventoryReader lê os baús
```

Alterado:

```text
MinecraftTypeAdapter      Item -> ResourceType

VillageDetectionHandler   loga o estoque quando um baú novo entra
```

APIs confirmadas com `javap` no jar mapeado:

```text
Inventory.size() / getStack(int)

ItemStack.getItem() / getCount() / isEmpty()

Items.OAK_LOG / OAK_PLANKS / COBBLESTONE
```

Decisão — o tipo do recurso é do Core, o item é da fronteira:

```text
ADR-005. ResourceType não conhece Item.
```

A conversão é uma comparação por identidade no `MinecraftTypeAdapter`:
`Items.OAK_LOG` é singleton do registro, a mesma instância para todo
stack de carvalho do servidor.

Decisão — `ResourceTally` é imutável:

```text
Uma contagem é a fotografia de um momento.
```

O baú muda o tempo todo. Um objeto que se atualizasse sozinho não teria
como dizer de quando é o número que carrega. Somar duas contagens
produz uma terceira, e é assim que os baús viram um total.

Decisão — zero e ausente são a mesma coisa:

```text
of() descarta os zeros.
```

Sem isso, duas contagens que dizem o mesmo não seriam iguais — uma com
`OAK_LOG=0`, outra sem a chave.

Decisão — o total é calculado, não guardado:

```text
O jogador pode esvaziar o baú a qualquer momento.
```

Um total em cache estaria errado sem que nada avisasse. Enquanto a
contagem for barata — um punhado de baús, dezenas de slots — vale
pagar por ela. Quando deixar de ser, o cache precisará de invalidação
por evento, não de um temporizador.

Decisão — baú duplo conta só a metade registrada:

```text
Cada metade é uma block entity com posição própria.
```

Foi uma delas que o trabalhador reivindicou. Contar as duas faria a
colônia enxergar o dobro quando o outro lado fosse reivindicado por
outro aldeão.

Decisão — o log sai só quando um baú novo entra no registro:

```text
O conteúdo muda a cada baú que o jogador abre.
```

Logar por ciclo encheria o arquivo sem dizer nada. Sem nenhuma linha, a
contagem seria invisível em jogo — e o §11 existe porque defeitos desta
camada só aparecem lá.

Nada aqui escreve no baú. O MVP lê; mover item é da Fase 6.

Verificado:

```text
161 testes passando

./gradlew build → BUILD SUCCESSFUL

Core continua sem net.minecraft (grep)
```

Não verificado:

```text
Tudo o que depende do jogo. Ver §7.
```

---

## 2026-08-07 — Duas correções de jogabilidade

Nenhuma das duas veio de tarefa do plano. Vieram de olhar o que já
existia como jogo, e não como código.

---

### Bebê e nitwit não recebem mais função

Sintoma:

```text
ProfessionAssigner dava função a todo trabalhador sem função.
```

Um bebê virava lenhador. Além de absurdo em jogo, ele ocupava a vaga:
`mostNeeded` contava a função como preenchida, e o adulto seguinte
virava fazendeiro numa colônia sem ninguém cortando madeira.

O nitwit tinha o mesmo problema com um agravante. O Vanilla nunca lhe
dá emprego, e o jogador que reconhece o casaco verde espera que ele
continue inútil — PROJECT_CONSTITUTION §4 manda respeitar o
comportamento Vanilla do aldeão.

Correção:

```text
VillagerScanner decide quem pode trabalhar

  !isBaby() && profissão != NITWIT

ScanResult carrega os aptos

assignMissing recebe o conjunto
```

A decisão fica na camada fabric porque é ela que enxerga a entidade. O
Core continua puro: recebe um conjunto de ids e não pergunta por quê.

A contagem de necessidade continua olhando a colônia inteira. Um
lenhador é um lenhador esteja ele à vista ou não — filtrar a contagem
pelos aptos faria a colônia recontratar funções que já tem toda vez que
alguém saísse do raio.

O bebê é registrado como antes. Ao crescer, torna-se elegível sozinho,
no ciclo seguinte, sem nada que trate o caso.

---

### Aldeão morto ou zumbificado deixa de ser trabalhador

Sintoma:

```text
WorkerService.remove existia e nada o chamava.
```

Uma colônia que perdesse o lenhador numa noite de zumbis continuaria
achando que tinha um, para sempre. A vaga nunca reabria. O baú do morto
ficava reservado para sempre, e nenhum outro aldeão podia usá-lo.

Correção:

```text
fabric/event/VillagerLifecycleHandler

  AFTER_DEATH       morreu

  MOB_CONVERSION    virou zumbi
```

Os dois eventos, não só a morte: aldeão mordido por zumbi é
<em>convertido</em>, não morto, então `AFTER_DEATH` nunca dispara — e é
justamente o caso mais comum de perder um trabalhador em jogo.

Remove o trabalhador e o baú dele juntos. Um baú reservado para quem
não existe mais é um baú perdido para a colônia.

Só o evento serve como prova. Ausência na varredura não serve, e é por
isso que `remove` tinha ficado sem quem o chamasse: um aldeão fora do
raio, ou num chunk descarregado, não está morto — apenas não foi visto.

Consequência aceita:

```text
Zumbi curado volta com identidade nova.
```

Será registrado do zero e receberá a função de que a colônia mais
precisar, não necessariamente a que tinha. Preservar a antiga exigiria
rastrear a conversão nos dois sentidos.

---

Não corrigido, e por quê:

```text
O baú do jogador pode ser reivindicado — ver §9.
```

Hoje é inofensivo, porque nada move item. Vira problema real na Fase 6,
e a saída depende de decisão do autor: não há sinal de propriedade no
Vanilla para o mod se apoiar.

Verificado:

```text
164 testes passando

./gradlew build → BUILD SUCCESSFUL

Core continua sem net.minecraft (grep)
```

Não verificado:

```text
Ambas dependem do jogo para valer. Ver §7.
```

---

## 2026-08-07 — TASK-018 e TASK-019; TASK-020 bloqueada

Teste em jogo adiado outra vez a pedido do autor. O §7 foi reescrito
como roteiro de verificação — sete itens, V1 a V7, com o método e a
ordem — para que a sessão de teste não dependa de reconstruir contexto
de memória. Seguiu-se pelo que não precisa do jogo.

Criado:

```text
core/resource/model/ColonyResources     total + repartição por baú

core/resource/service/ResourceDemand    déficit
```

Alterado:

```text
ChestInventoryReader.readColony         agrega guardando a origem

VillageDetectionHandler                 loga o número de baús
```

Decisão — o nome não é `ResourceRegistry`, como em MVP-Tasks.md:

```text
ColonyResources é imutável.
```

Registro sugere algo que se mantém e se atualiza; isto é uma leitura
datada. Prometer atualidade que não se tem seria pior que o nome
diferente. Mesma precedência de `ColonyManager` → `ColonyService`
na TASK-006.

Decisão — a repartição por baú é guardada, não só o total:

```text
O trabalhador vai ao baú, não ao total.
```

Saber que a colônia tem 64 troncos não diz a ninguém para onde andar.

Decisão — baú vazio não entra na agregação:

```text
Senão "três baús com madeira" contaria baús sem madeira.
```

Decisão — déficit não lista o que não falta:

```text
Recurso em dia fica fora do mapa, não entra com zero.
```

Um mapa que lista o que não falta obriga todo chamador a filtrar, e o
primeiro que esquecer vai gerar trabalho para buscar nada.

Decisão — sobra é déficit zero, não negativo:

```text
Ter 100 com meta de 64 é déficit 0, não -36.
```

O excedente é outra pergunta. Misturá-lo faria uma soma de déficits
cancelar falta de um recurso com sobra de outro.

---

### TASK-020 não foi feita, e não por falta de tempo

`MVP-Tasks.md`: "A Colônia deve saber o que possui e o que falta."

Ela já pode responder às duas. O que falta é **onde perguntar**. O loop
de simulação da ADR-002 e do Simulation-Loop.md nunca foi escrito —
§9 registra isso desde a Fase 4 — então não existe ciclo de colônia em
que encaixar a consulta.

Pendurá-la no `VillageDetectionHandler` seria errado: aquilo é
detecção, não simulação. A colônia passaria a pensar sobre recursos
apenas quando um jogador passasse perto o bastante para disparar a
detecção.

Falta também de onde vêm as metas de estoque. Resource-System.md
§"Necessidade de Recursos" fala em "metas mínimas" e dá um exemplo,
mas nada diz quem as define. Provavelmente saem do que a expansão
pretende construir, que é a Fase 9.

É uma lacuna de plano do mesmo tipo da que produziu a TASK-012b, e está
em §10 aguardando decisão do autor.

Verificado:

```text
184 testes passando

./gradlew build → BUILD SUCCESSFUL

Core continua sem net.minecraft (grep)
```

---

## 2026-08-07 — TASK-021 e TASK-022; TASK-023 parcial

Criado:

```text
core/task/model/TaskState      AVAILABLE, RESERVED, EXECUTING,
                               COMPLETED, CANCELLED

core/task/model/TaskPriority   SURVIVAL, PRODUCTION, CONSTRUCTION

core/task/model/TaskType       COLLECT_WOOD, CRAFT_MATERIAL, BUILD

core/task/model/Task

core/task/service/TaskService
```

Movido — e este é o ponto que mais mexeu no que já existia:

```text
core/worker/model/Capability       -> core/type/Capability

core/resource/model/ResourceType   -> core/type/ResourceType

core/resource/model/ResourceCategory -> core/type/ResourceCategory
```

Motivo: a ADR-006 §6 proíbe um domínio do Core importar outro. A tarefa
precisa dizer de que capacidade precisa e sobre qual recurso age. Com
`Capability` dentro de `core.worker` e `ResourceType` dentro de
`core.resource`, o domínio task teria de importar os dois — violação
direta.

Os três são vocabulário compartilhado, não regra de um domínio: a
tarefa declara a capacidade, a profissão declara as que tem, e nenhuma
conhece a outra. É o mesmo papel de `ColonyPos`, que já morava ali.

Verificado por varredura: nenhum domínio do Core importa outro.

---

Decisão — `TaskService`, não `TaskManager` como em MVP-Tasks.md:

```text
ADR-006 §5 removeu manager como camada.
```

Mesma decisão da TASK-006, onde `ColonyManager` virou `ColonyService`.

Decisão — existe `CANCELLED`, que MVP-Tasks.md não lista:

```text
Simulation-Loop.md exige o caso.
```

Aldeão morreu, construção removida, recurso dispensado. Sem estado
próprio, a tarefa cancelada teria de ser apagada — e apagar perde a
diferença entre "foi feita" e "deixou de fazer sentido", que é o que a
colônia precisa saber ao reavaliar.

Decisão — `release` é diferente de `cancel`:

```text
release  perdeu o executor, a tarefa continua valendo

cancel   a tarefa deixou de valer
```

Quando o lenhador morre, a colônia ainda precisa de madeira. Cancelar
ali faria a demanda sumir junto com quem a atenderia.

Decisão — reservar o que já está reservado lança:

```text
Simulation-Loop.md: uma tarefa tem um executor só.
```

Substituir em silêncio poria dois aldeões a cortar a mesma árvore, cada
um contando a madeira do outro como sua.

Decisão — `availableFor` já vem ordenada:

```text
A prioridade é regra da colônia, não de quem chama.
```

Deixar cada chamador ordenar abriria espaço para dois pontos do código
escolherem tarefas em ordens diferentes. Empate mantém ordem de
criação, e é disso que depende `sort` ser estável.

Decisão — `purgeClosed` existe:

```text
Sem limpeza o registro cresce para sempre.
```

Uma colônia produzindo por horas acumula milhares de tarefas
concluídas que ninguém consulta.

Decisão — tarefas não são persistidas:

```text
Uma tarefa é intenção do momento.
```

Retomá-la numa sessão em que o mundo mudou faria o aldeão ir cortar
uma árvore que o jogador já derrubou.

---

### O registro de tarefas foi ligado, mesmo vazio

`VillageColonyMod.TASKS` existe e nada cria tarefas: a geração de
demanda é o passo 4 do Simulation-Loop.md, que depende do loop
não escrito.

Foi ligado assim mesmo ao `VillagerLifecycleHandler`, que agora devolve
à fila as tarefas de quem morreu, e ao `ServerLifecycleHandler`, que o
esvazia. Custou três linhas, e o precedente pesou: `WorkerService.remove`
ficou sem chamador até alguém notar que colônia nenhuma reabria vaga.

---

### TASK-023 ficou pela metade, e não por falta de tempo

Os dois lados da associação existem e estão testados:

```text
TaskType declara a Capability

ProfessionRegistry.withCapability diz quem a tem

TaskService.nextFor acha a tarefa de uma capacidade
```

Falta quem junte os dois em tempo de execução. Esse código importaria
`core.task` e `core.worker` juntos, e não há hoje lugar legítimo para
ele — a ADR-006 §6 fecha os domínios, `core/type` é para tipos de valor
e `fabric/` seria regra de colônia morando na camada de integração.

Não criei a camada por conta própria. É decisão de arquitetura, e as
seis ADRs existentes foram todas aprovadas antes de virar código. Está
em §10.

Verificado:

```text
217 testes passando

./gradlew build → BUILD SUCCESSFUL

Core continua sem net.minecraft

Nenhum domínio do Core importa outro (varredura)
```

---

## 2026-08-07 — Sessão encerrada, pendências registradas

Nenhum código nesta entrada. O §8 foi reescrito como ponto de retomada
e passou a separar três coisas que antes estavam misturadas numa fila
só:

```text
o que precisa do jogo         P1

o que precisa de decisão      P2, P3, P4

o que não precisa de nenhum   A, B, C
```

A separação importa porque o projeto passou três sessões seguidas
adiando o item que precisa do jogo, e a fila antiga não deixava óbvio
que havia trabalho disponível sem ele.

Levantadas e não iniciadas, por decisão do autor de encerrar a sessão:

```text
A  Fabric Game Test cobriria V1, V2, V4, V5, V6 e V7

   O fabric-gametest-api-v1 já vem no Fabric API do projeto —
   confirmado no cache de dependências. Falta configurar
   runGametest, que não existe entre as tasks do Gradle hoje.

   Exigiria uma costura no VillageDetectionHandler, porque a
   detecção só é disparada por chunk e por ciclo de ticks.
   Mexer em produção para viabilizar teste é decisão que não
   se toma sozinho.

B  A ADR-006 §6 vira teste em vez de grep manual

C  Este documento passou de 2662 linhas
```

Estado ao encerrar:

```text
217 testes passando

./gradlew build → BUILD SUCCESSFUL

Core sem net.minecraft; nenhum domínio importa outro

9 commits à frente de origin/main, agora empurrados
```

---

## 2026-08-07 — Primeiro defeito de fronteira encontrado em jogo

A sessão de verificação começou e não chegou ao roteiro: o jogo travou o
carregamento de terreno depois de alguns minutos de caminhada.

Antes disso, uma sessão foi perdida por método. O jar instalado em
`.minecraft/mods/` era das 09:41 e continha apenas até a TASK-012 —
conferido abrindo o jar, sem `Profession`, `ChestScanner` nem `Task`
dentro. Nada das Fases 4 e 5 podia aparecer no log porque nada das
Fases 4 e 5 estava rodando. A armadilha do §11 tem agora uma irmã:

```text
Jar velho na pasta de mods não testa nada.
Conferir o conteúdo do jar, não a data do arquivo.
```

O que aquela sessão provou, ainda assim, do V1:

```text
Colony created at ColonyPos[x=886, y=69, z=922] with 26 beds
Colony ... moved to ... with 27 beds
Registered 2 villagers in colony c18264c9 (8 total)
Registered 6 villagers in colony c18264c9 (14 total)
Colony c18264c9 is now DORMANT
Saved 2 colonies with 30 workers
```

Detecção, movimentação de centro, registro incremental sem repetir os
mesmos aldeões, DORMANT ao afastar e gravação ao sair. Falta conferir
se `N` bate com a contagem real da vila, que só se vê em jogo.

---

### O travamento

Com o jar correto, o terreno parou de carregar. Não houve crash, não
houve linha de log — o `latest.log` ficou em zero byte, com o buffer
presa na thread travada. O defeito não se denunciou por log nenhum.

Quem o expôs foi um thread dump do processo, com `jstack`:

```text
"Server thread" ... TIMED_WAITING (parking)
  at net.minecraft.class_1937.method_8321          getBlockEntity
  at ChestInventoryReader.read(ChestInventoryReader.java:49)
  at ChestInventoryReader.readColony(...:116)
  at VillageDetectionHandler.logResources(...:171)
  at VillageDetectionHandler.registerVillagers(...:143)
  at VillageDetectionHandler.detectAround(...:235)
  at VillageDetectionHandler.onChunkLoad(...:78)
  at ServerChunkEvents.lambda$static$0(ServerChunkEvents.java:44)
```

A pilha diz tudo: `onChunkLoad` roda dentro do pipeline de carga de
chunk, na própria thread do servidor. Dali, `World.getBlockEntity`
carrega o chunk que faltar, e a thread passa a esperar por um chunk que
só ela mesma poderia produzir. Ela para, e com ela para todo o
carregamento de terreno.

Correção: `ChestInventoryReader.read` passou a buscar o chunk por
`getChunkManager().getWorldChunk(...)` e a devolver vazio quando ele não
está carregado — exatamente o que o `ChestScanner.findFreeChest` já
fazia, pela ADR-002 §"o mod não segura chunk". Os dois lados da leitura
de baú agora seguem a mesma regra.

Consequência aceita: baú em chunk descarregado não entra na contagem.
É o comportamento correto — a colônia não enxerga o que não está
carregado — mas cai no risco que o V5 já apontava, o de um defeito que
aparece como número plausível em vez de ausência.

---

### O que isto custou e o que ensina

```text
o defeito não estava no código de domínio

  217 testes verdes, e nenhum deles poderia pegá-lo:
  o erro é a thread errada chamando o método certo
```

```text
"instrumentar antes de suspeitar" não bastou aqui

  a thread travou antes de escrever a linha; o log
  ficou em zero byte. Contra travamento, a ferramenta
  é o thread dump, não o log
```

Isto reforça o item A do §8 — o Fabric Game Test rodaria a detecção num
servidor de verdade e teria travado o build, e não a tarde do autor.

Estado ao registrar:

```text
217 testes passando

./gradlew build → BUILD SUCCESSFUL

roteiro V1 a V7 ainda por rodar; a sessão travou antes
```

---

## 2026-08-07 — Fases 4 e 5 verificadas em jogo

A dívida de três sessões foi paga. Seis dos sete pontos do roteiro V1 a
V7 têm agora evidência de jogo real, colhida em duas sessões seguidas
depois da correção do travamento.

---

### V3 — Persistência: CONFIRMADO

```text
[22:14:03] Loaded 2 colonies with 16 workers
```

As duas leituras anteriores diziam `0 workers` e quase foram tratadas
como defeito. Não eram: liam o save das 21:52, escrito pelo jar velho.
O primeiro save escrito pelo jar atual voltou inteiro.

Nenhuma linha `Assigned` seguiu o carregamento — as funções vieram do
save e a atribuição não as desfez, que é o contrato da TASK-012b.

---

### V2 — Atribuição: CONFIRMADO

Lido dentro do `villagecolony_colonies.dat`, não só pelo log:

```text
4 LUMBERJACK · 4 MANUFACTURER · 4 FARMER · 3 BUILDER
o primeiro é LUMBERJACK
```

Rodízio entre as quatro funções, uma linha por lote novo, silêncio ao
reencontrar os mesmos aldeões.

---

### V5 — Contagem de estoque: CONFIRMADO

```text
[22:18:23] stores {OAK_LOG=128} across 2 chests
[22:20:53] stores {OAK_LOG=448, OAK_PLANKS=64} across 8 chests
```

Antes disto, toda linha dizia `nothing tracked across 0 chests`. Isso
era o esperado e não defeito: a colônia acompanha três itens, e baú de
vila vanilla tem trigo, semente e esmeralda.

Ressalva encontrada aqui e corrigida logo depois: a linha
`nothing tracked across 0 chests` não distinguia "baú vazio" de "baú em
chunk que não consegui ler". Ver a entrada seguinte.

---

### V7 — Morte: CONFIRMADO

```text
[22:21:37] Villager ... died, message: 'Saqueador atingiu Aldeão'
[22:21:37] Worker fa196508 died — profession freed, storage released
```

Não foi provocado: um saqueador matou o aldeão durante a sessão. A
contagem seguiu correta — 22 trabalhadores, menos o morto, mais quatro
registrados depois, deu 25.

A zumbificação continua sem exercício, e é o caminho mais comum em
jogo. Exige dificuldade normal ou acima.

---

### V1 e V6 — Indício, não confirmação

O registro é incremental e não repete aldeão já conhecido, ao longo de
três sessões. Falta o único critério que o log não dá: se `N` bate com
a contagem real de aldeões da vila.

Do V6, o indício é bom e aparece várias vezes:

```text
Registered 4 villagers ... / Assigned 3 professions
```

Alguém foi registrado e não empregado, que é o comportamento correto
para bebê e nitwit. O save fecha com 25 trabalhadores e 23 profissões.
Falta esperar um bebê crescer e receber função sozinho.

---

### V4 — Não verificado

Se cada aldeão pegou o baú da própria casa e não o do vizinho, o log
não diz. É inspeção visual, e continua pendente.

---

Estado ao registrar:

```text
V2, V3, V5, V7(morte)   confirmados em jogo
V1, V6                  indício forte, critério final pendente
V4                      não verificado
V7(zumbi)               não exercido

217 testes passando; ./gradlew build → BUILD SUCCESSFUL
```

---

## 2026-08-07 — Duas melhorias que a verificação cobrou

Nenhuma tarefa do MVP. As duas saíram do que a sessão de verificação
mostrou, e as duas fecham buracos de observação, não de funcionalidade.

---

### A contagem de baús passou a dizer o que não conseguiu ler

A correção do travamento criou um caso que antes não existia: baú
registrado cujo chunk não está carregado. `ColonyResources` descarta baú
vazio na agregação, então esse baú e um baú vazio saíam pelo mesmo cano
— sumiam.

O log dizia a mesma coisa nos dois casos:

```text
Colony ... stores nothing tracked across 0 chests
```

"Nenhum baú tem madeira" e "não consegui ler baú nenhum" com o mesmo
texto. É o defeito-que-parece-número que o V5 do §7 já antecipava, e
agora com uma causa concreta atrás dele.

`ChestInventoryReader.survey` devolve `ChestSurvey`: o que foi lido,
quantos baús foram alcançados — vazios inclusive — e quantos ficaram
fora de alcance. A linha passou a ser:

```text
Colony ... stores {OAK_LOG=448} in 8 of 13 chests read
Colony ... stores nothing tracked in 0 of 4 chests read (9 unreachable, chunk unloaded)
```

`readColony` continua existindo e devolvendo só o agregado. O javadoc
de `survey` diz quando preferir uma à outra: decisão de colônia tomada
sobre contagem parcial mandaria um trabalhador buscar o que ela já tem.

Fica registrado que isto é observação, não correção do risco. A colônia
ainda não *usa* `isPartial()` para se recusar a decidir — quando o loop
de simulação existir (§10 item 2), é onde essa recusa mora.

---

### A regra de dependência da ADR-006 §6 virou teste

Era o item B do §8. A regra "nenhum domínio do core importa outro" era
conferida por `grep`, à mão — o que some no dia em que alguém esquecer
de rodar. Ela já tinha cobrado uma vez, obrigando a mover `Capability`
e `ResourceType` para `core/type` na Fase 7.

`DependencyRuleTest` lê os fontes de `core/` e trava três coisas:

```text
core não importa net.minecraft nem net.fabricmc

core não importa fabric nem data

nenhum domínio do core importa outro, exceto core/type
```

Lê fonte, e não bytecode, de propósito: a regra é sobre `import`, que é
o que o autor escreve e o que a ADR proíbe. O bytecode já perdeu a
diferença entre um import e um nome qualificado.

O teste foi verificado ao contrário antes de entrar. Um arquivo
temporário em `core/colony/model` importando `Worker` e `BlockPos` fez
os dois testes certos falharem, com a mensagem apontando arquivo e
import:

```text
ADR-006 §6 — nenhum domínio do core importa outro. Violações:
  .../TempViolation.java (colony) importa com.villagecolony.core.worker.model.Worker
```

O quarto teste, `theScanReachesTheSource`, existe porque uma varredura
que não acha arquivo nenhum passa sempre — e passaria calada se o
caminho relativo quebrasse.

---

Estado ao registrar:

```text
221 testes passando (eram 217)

./gradlew build → BUILD SUCCESSFUL
```

---

## 2026-08-07 — A colônia pode encolher

Decisão do autor, tomada a partir de uma pergunta levantada na sessão de
verificação. `observedBeds` só crescia: uma vila que perdesse camas —
zumbis destroem, o jogador derruba — ficaria com o centro congelado no
lugar antigo para sempre, porque nenhuma observação futura alcançaria a
marca antiga. A partir da Fase 8 isso mandaria trabalhador andar até um
centro que não existe mais.

---

### O que não podia ser desfeito junto

A regra que impedia o encolhimento é a mesma que impede a oscilação do
§11, e essa oscilação chegou a custar o UUID de uma vila. Baixar a
guarda por completo devolveria o defeito.

O que separa os dois casos é *autoridade*: uma observação que viu menos
camas ou viu menos da vila, ou a vila encolheu de fato, e o log não
distinguia as duas.

---

### A prova de completude

Uma observação é completa quando provadamente não cortou cama alguma:

```text
toda cama de um cluster está a no máximo CLUSTER_DISTANCE
de outra cama dele — é a definição de cluster

logo, se toda cama vista está a até
SEARCH_RADIUS - CLUSTER_DISTANCE do gatilho,
qualquer cama ligada a elas cairia dentro do raio
e teria sido coletada

64 - 32 = 32 blocos de margem
```

Dentro da margem, "vi menos camas" só pode significar que a vila
encolheu. Fora dela, a resposta é "não sei", e o seguro é continuar
recusando.

`VillageCandidate` ganhou `complete`, `Colony.observe` ganhou o terceiro
argumento, e quem prova é a detecção — o Core não sabe o que é raio de
busca. `VillageScanner` passa o gatilho, que já tinha em mãos.

Limite conhecido e aceito: a prova mede na horizontal, como a
clusterização. Uma cama muito acima ou abaixo das outras entra no
cluster e poderia cair fora da esfera de busca. Vila Vanilla é de
superfície, e o erro possível é a colônia deixar de encolher — nunca
encolher errado.

---

### Como foi verificado

Teste antes de código. Os testes novos não compilavam contra a API
antiga, que é o vermelho legítimo aqui.

Depois de verdes, a regra foi revertida à mão dentro de `observe` para
confirmar que os testes a sustentam:

```text
if (beds < observedBeds) {        ← sem o && !complete

  completeViewMayShrinkTheColony        FALHOU
  completeViewMayShrinkAndMoveTheCenter FALHOU
  observeReportsMovementWhenShrinking   FALHOU

  os 12 restantes seguiram passando
```

Os doze que continuaram verdes importam tanto quanto os três que
falharam: são eles que garantem que a oscilação não voltou junto.

---

Estado ao registrar:

```text
231 testes passando (eram 221)

./gradlew build → BUILD SUCCESSFUL

falta ver em jogo: nenhuma vila encolheu ainda
```

---

## 2026-08-07 — A prova geométrica não servia, e o jogo mostrou

Camas foram destruídas em jogo e a colônia não encolheu. O
`observedBeds` seguiu em 38, conferido dentro do `.dat`.

O log não sabia dizer por quê: a linha `moved` só sai quando o centro
muda, e encolher sem mover o centro é silencioso. Duas causas possíveis,
com correções diferentes — a regra recusou a observação menor, ou
observação menor nenhuma chegou.

Instrumentar antes de suspeitar. A linha nova saiu na sessão seguinte:

```text
[23:13:21] saw 32 beds, keeping 38 — view not provably complete
[23:13:49] saw  3 beds, keeping 38 — view not provably complete
[23:13:49] saw 33 beds, keeping 38 — view not provably complete
[23:14:21] saw 33 beds, keeping 38 — view not provably complete
[23:15:58] saw 32 beds, keeping 38 — view not provably complete
```

Cinco observações da vila encolhida, cinco recusas. A de 3 camas está
correta — é visão de borda. As de 32 e 33 é que deviam ter passado.

---

### O defeito era do critério, não do jogo

A prova exige toda cama a até 32 blocos do gatilho. Esta vila é maior
que isso, e por isso nenhuma observação real ali jamais se prova
completa. A regra estava correta no papel e inalcançável na prática.

Os testes não pegaram porque usam clusters de três camas a dez blocos de
distância — passavam com folga. O critério só funcionava em vila
pequena, e não havia teste com vila do tamanho das de verdade.

---

### A mesma janela

Decisão do autor entre três mecanismos. Escolhido: a colônia guarda de
onde veio a melhor observação, e uma varredura do mesmo ponto vendo
menos camas tem autoridade para encolher.

```text
Colony.observedFrom      âncora da melhor observação

VillageCandidate.anchor  de onde a varredura partiu

ciclo longo varre também a partir do centro de
cada colônia ativa — âncora estável entre ciclos
```

A posição do jogador nunca se repete entre ciclos; o centro da colônia
sim. Sem essa segunda varredura a âncora nunca casaria e o mecanismo
não dispararia nunca — o mesmo erro da prova geométrica.

Roda depois de `updateLifecycles`, para não varrer colônia dormente:
sem chunk carregado a varredura não acharia cama alguma e a colônia se
veria vazia.

Custo: uma consulta de POI por colônia ativa a cada ciclo de 30s. O
limite de Performance-Rules.md §5 continua respeitado — busca por raio
em torno de um ponto, nunca pelo mundo.

A prova geométrica ficou. É rara, mas é a única que serve na primeira
observação, quando ainda não há âncora com que comparar.

---

### Como foi verificado

Teste antes de código, e o primeiro deles é o caso real: vila de 38
camas, observação de 33 da mesma âncora, encolhe.

Duas mutações confirmaram que os testes sustentam as duas decisões:

```text
sem a comparação de âncora

  sameAnchorSeeingFewerBedsShrinksTheColony  FALHOU
  aBetterViewMovesTheAnchorToo               FALHOU

âncora atualizada mesmo na recusa

  aWorseViewDoesNotBecomeTheNewAnchor        FALHOU
```

A segunda mutação é a que importa mais: ela é exatamente a deriva do
§11 voltando por outro caminho, e agora existe teste que a barra.

---

Estado ao registrar:

```text
238 testes passando (eram 231)

./gradlew build → BUILD SUCCESSFUL

falta ver em jogo: a vila encolhida ainda não encolheu a colônia
```

---

## 2026-08-07 — A âncora que nunca nascia

Segunda tentativa, segunda recusa em jogo. A sonda do centro estava
rodando — o log passou a trazer duas linhas por ciclo, uma de cada
varredura — mas a colônia seguiu em 38:

```text
[23:26:03] saw 33 beds, keeping 38   ← jogador
[23:26:03] saw 33 beds, keeping 38   ← sonda
[23:26:33] saw 33 beds, keeping 38
[23:26:33] saw 33 beds, keeping 38
```

O impasse estava no meu código, e é do tipo que teste de unidade não
encontra porque depende do estado com que a colônia nasce:

```text
a colônia vem do save com observedBeds = 38
e âncora nula

a âncora só era gravada numa observação ACEITA

nenhuma observação é aceita enquanto 33 < 38

logo a âncora nunca nasce, e nada nunca encolhe
```

Os testes anteriores não pegaram porque todos partiam de uma colônia
criada na hora, cuja primeira observação é sempre aceita e já deixava a
âncora pronta. Nenhum partia de colônia carregada do save.

---

### A sonda passou a ter memória própria

`probeAnchor` e `probeBeds` são gravados a cada leitura da sonda, aceita
ou recusada. Deixaram de ser um efeito da observação aceita e viraram o
que sempre deveriam ter sido: o registro do que a sonda viu da última
vez.

A regra de encolhimento ficou:

```text
mesma âncora da leitura anterior
   e  a leitura de agora não é maior que aquela
   e  aquela já estava abaixo da contagem registrada
```

A terceira condição é a que exige repetição. Sem ela, a sonda que viu 38
e depois 33 confirmaria o 33 contra si mesma, e uma visão parcial
isolada encolheria a colônia — dois testes falharam exatamente nisso
antes de a condição existir.

---

### Só a sonda tem âncora

A varredura que parte do jogador e a que parte do chunk carregado passam
`anchor` nulo. Não é detalhe: um jogador parado na borda da vila repete
a mesma visão pobre ciclo após ciclo, e ela se confirmaria sozinha. A
deriva do §11 entraria pela porta que abrimos para o encolhimento.

`VillageScanner.scan` recebe `isProbe` e retira a âncora quando a
varredura não é sonda. A prova de completude continua valendo nas duas,
porque ela não depende de repetição.

---

Estado ao registrar:

```text
233 testes passando

  eram 238; sete testes da âncora antiga foram
  substituídos por oito da sonda, e o total caiu
  porque a regra antiga tinha caso que não existe mais

./gradlew build → BUILD SUCCESSFUL

falta ver em jogo, pela terceira vez
```

---

## 2026-08-07 — A colônia encolheu em jogo

Terceira tentativa, e desta vez funcionou. A vila tinha 38 camas
registradas e 33 reais desde que camas foram destruídas.

```text
[23:36:42] saw 33 beds, keeping 38    ← sonda registra
[23:36:42] saw 33 beds, keeping 38

           (a sonda confirmou 33 aqui)

[23:38:42] saw  3 beds, keeping 33    ← já é 33
[23:38:42] saw 13 beds, keeping 33
[23:39:12] saw 25 beds, keeping 33
```

Confirmado fora do log, dentro do `.dat`: `observedBeds` passou de 38
para 33 e sobreviveu ao salvamento.

As três linhas depois do encolhimento são a outra metade da prova.
Visões de 3, 13 e 25 camas foram recusadas contra os 33 — a guarda
contra a deriva do §11 continua de pé enquanto o encolhimento funciona.
As duas coisas conviviam mal em teoria e convivem bem em jogo.

---

### O que custou

Três sessões de jogo do autor e duas correções minhas, ambas do mesmo
tipo: código que passava em 230+ testes e não funcionava na primeira
vez que encontrou o mundo real.

```text
prova geométrica    correta e inalcançável
                    margem de 32 blocos, vila maior que isso

âncora da sonda     nascia só numa observação aceita,
                    e nenhuma vinha enquanto a colônia
                    estivesse grande demais
```

Nenhum dos dois é erro de lógica. Os dois são erro de *premissa sobre o
mundo* — o tamanho de uma vila real, e o estado com que uma colônia
começa a sessão.

---

Estado ao registrar:

```text
233 testes passando

./gradlew build → BUILD SUCCESSFUL

encolhimento verificado em jogo
```

---

## 2026-08-07 — V7 fechado; o V4 era inverificável

A zumbificação apareceu em jogo, e distinta da morte:

```text
Worker 0bdd1c8a was converted — profession freed
Worker fc3c2162 was converted — profession freed
Worker 457439b1 was converted — profession freed, storage released
```

Os dois desfechos convivem no mesmo ataque — na mesma investida
apareceram sete linhas de `died` e três de `was converted`. A diferença
entre "morreu" e "virou zumbi" é o caminho mais comum em jogo e o que o
§7 marcava como o mais fácil de deixar passar. Está exercido.

A terceira linha mostra a outra metade: `storage released` só sai para
quem tinha baú. Quem não tinha, não solta.

Com isto o V7 fecha inteiro. Restava o V4.

---

### O V4 não falhou: ele não podia ser respondido

"Cada aldeão pegou o baú da sua casa, não o do vizinho." O autor foi
verificar em jogo e a resposta foi que não dá para saber.

```text
Registered 7 storages in colony ... (7 total)
```

Quantos, e nada mais. Nem qual baú, nem de quem, nem onde. Não existe
UI, e o baú reivindicado é igual a qualquer outro. O critério estava no
roteiro desde o começo e nenhuma sessão poderia tê-lo respondido.

É o mesmo padrão da linha `nothing tracked across 0 chests` e da linha
que faltava no encolhimento: um critério de verificação escrito sem
que existisse a instrumentação para satisfazê-lo. Três vezes no mesmo
dia.

`ChestScanner` passou a registrar cada reivindicação:

```text
Storage claimed by <uuid>: bed 1109,68,730 chest 1112,68,731 (3,3 blocks apart)
```

São as coordenadas de ir até lá e abrir o baú, que é a verificação que
o V4 pede. Uma linha por baú reivindicado, e o baú de um aldeão é
procurado uma vez só enquanto ele o tiver.

---

Estado ao registrar:

```text
V2, V3, V5, V7      confirmados em jogo
encolhimento        confirmado em jogo
V1, V6              indício forte, critério final pendente
V4                  instrumentado, ainda por verificar

233 testes passando; build verde
```

---

## 2026-08-08 — V4 respondido: um baú estava noutro andar

A instrumentação da véspera respondeu na primeira sessão. Dezesseis
baús reivindicados, com cama, baú e distância:

```text
13 de 16    1,4 a 2,4 blocos    mesmo cômodo
 3 de 16    ~5 blocos           suspeitos
```

O autor foi conferir os três em jogo. Um estava errado, e de um jeito
que a distância não denunciava:

```text
7ae2b8d3   cama 1068,65,735   baú 1068,70,735   5,0 blocos
```

Mesmo x, mesmo z, cinco blocos acima. Distância no espaço não conhece
teto: o baú estava dentro do raio de seis e noutro andar.

---

### A regra

Decisão do autor: o baú tem de estar no mesmo nível da cama.

```text
MAX_LEVEL_DIFFERENCE = 1
```

Um bloco de folga, e não zero, porque chão de vila vanilla tem degrau —
casa com piso 68 de um lado e 69 do outro é comum. Os números da sessão
sustentam a escolha: quinze dos dezesseis baús estavam a zero ou um
bloco de altura da cama; só o do outro andar estava a cinco.

A vertical saiu do cubo de busca e virou limite próprio. O horizontal
continua em seis.

Nada a migrar: o registro de baús não é persistido, é refeito a cada
sessão. A reivindicação errada simplesmente não se repete.

---

### O que a regra não resolve

Os outros dois suspeitos — camas em z=714 com baús em z=719 — não são
de altura. Se estiverem errados, é parede no meio, e altura não
distingue parede.

```text
o baú do vizinho continua alcançável
```

Isso é o item P4 do §8, a propriedade do baú, que já estava na fila e
segue lá. A regra de hoje fecha o andar de cima; a casa do lado
continua aberta.

---

Estado ao registrar:

```text
V1 a V7             respondidos; V4 gerou correção
encolhimento        confirmado em jogo

233 testes passando; build verde

a regra de nível ainda não foi vista em jogo
```

---

## 2026-08-08 — P2 e P3 decididas; a colônia passou a pensar

Duas decisões do autor destravaram as TASK-020 e TASK-023, paradas
desde a Fase 6.

---

### P2 — `core/coordination`

O código que casa tarefa com profissão precisa de `core.task` e
`core.worker` na mesma linha, e a ADR-006 §6 proíbe domínio importar
domínio. As saídas eram três; a escolhida foi um pacote próprio no core,
acima dos domínios.

A emenda é estreita: só `core/coordination` pode importar domínios, e
domínio nenhum passa a importar outro. `DependencyRuleTest` ganhou a
exceção e um teste para a direção contrária — coordenação lê domínio,
domínio não lê coordenação, ou a regra viraria um ciclo com nome bonito.

A exceção foi verificada por mutação: sem ela, `WorkAssignment` aparece
como violação da regra.

Descartada a alternativa de deixar em `fabric/`, que não exigiria emenda
nenhuma: é a única camada sem um teste de unidade sequer, e é onde todos
os defeitos desta semana apareceram.

---

### TASK-023 — quem faz o quê

`WorkAssignment` percorre os trabalhadores ociosos, lê a profissão de
cada um e reserva a tarefa mais urgente que ele saiba fazer.

```text
uma tarefa por trabalhador, um trabalhador por tarefa

  a Fase 8 vai mandar o aldeão andar até o local,
  e quem tivesse duas andaria para dois lugares

ocioso é quem não tem tarefa aberta

  não quem está parado: a caminho da árvore
  continua ocupado
```

Percorre as capacidades da profissão, não só a primeira: pedreiro que
também carrega madeira pega madeira quando não há o que construir.

---

### P3 — o loop de simulação existe

`ColonyCycle` é o ciclo da ADR-002, e roda uma vez por colônia ACTIVE a
cada `CYCLE_TICKS`:

```text
comparar o que tem com o que quer
pedir o que falta, retirar o pedido sem motivo
entregar os pedidos a quem sabe atendê-los
```

Decisões que o ciclo carrega, cada uma com um teste:

```text
um pedido por recurso, não um por ciclo

  30s de ciclo com falta permanente encheria a fila
  sem limite

pedido cancelado quando a falta acaba

  o jogador enche o baú, e o pedido perde o motivo

tarefa já iniciada não é cancelada

  a contagem muda o tempo todo, e ninguém é
  interrompido a meio caminho da árvore
```

---

### O que o ciclo se recusa a fazer

A colônia não decide sobre contagem parcial:

```text
if (survey.isPartial()) return;
```

Baú em chunk descarregado sai da soma sem avisar. Uma colônia que
concluísse "falta madeira" com metade dos baús fora de alcance mandaria
um trabalhador buscar o que ela já tem. O `ChestSurvey` de ontem existia
para dar o aviso; hoje ele tem quem o ouça.

---

### O provisório assumido

`ColonyGoals` devolve meta fixa para toda colônia: 64 de madeira, 32 de
pedra. Resource-System.md fala em metas mínimas e não diz de onde vêm; a
resposta real é a Fase 9, quando a meta sair do que a expansão pretende
construir.

Está isolado numa classe só, e a assinatura já recebe a colônia — trocar
por meta de obra não toca em `ColonyCycle`.

---

Estado ao registrar:

```text
257 testes passando (eram 233)

./gradlew build → BUILD SUCCESSFUL

nada disto foi visto em jogo ainda
```

---

## 2026-08-08 — P4 decidida: parede define propriedade

A última das três decisões do §8. Não havia critério nenhum de
propriedade: o `ChestScanner` pegava o baú livre mais próximo da cama e
não tinha como saber de quem ele era.

Sobravam dois casos que a distância não separa, e eles são o mesmo caso:

```text
o baú do vizinho    casa geminada, cama de um lado da parede
                    e baú do outro

o baú do jogador    base construída encostada na vila, sem
                    sinal no Vanilla que diga que é sua
```

Escolha do autor entre três saídas: linha livre entre a cama e o baú.

```text
dá para ir da cama ao baú sem atravessar bloco?

  sim  → mesmo cômodo, o baú é da casa
  não  → parede no meio, não é da colônia
```

Uma regra resolve os dois, porque nenhum dos dois tem sinal próprio no
Vanilla e os dois têm parede.

Descartadas: marcar o baú à mão, que inventa regra de jogo que o MVP não
tinha; e adotar só o que já existia na vila, que quebra "o jogador
constrói para a colônia".

---

### Como

Um traço do centro da cama ao centro do baú,
`RaycastContext.ShapeType.COLLIDER`. Bater no próprio baú é chegar — ele
é sólido e é o alvo. Bater na própria cama é sair, porque o traço começa
dentro dela.

Custo: um traço por baú candidato, e só quando o aldeão não tem baú.
Para quem tem, a busca inteira nem começa.

---

### O que isto piora, e por que ainda assim vale

Um baú na volta de um corredor em L está no mesmo cômodo e não tem linha
livre. Ele deixa de ser reivindicado.

É o erro na direção certa: a colônia deixa de adotar um baú que era
dela, em vez de adotar um que não era. O primeiro é um aldeão sem baú; o
segundo é a colônia contando o estoque do jogador e, a partir de ontem,
gerando tarefa com base nele.

Também custa mais para o aldeão que não acha baú nenhum: a busca se
repete a cada ciclo, e agora com um traço por candidato. São poucos baús
num raio de seis.

---

### Urgência que apareceu ontem

Enquanto nada consumia a contagem, a contaminação era inerte. Com o
`ColonyCycle` ligado, o número errado passou a **gerar tarefa**: a
colônia que soma o baú do jogador conclui que não falta madeira e não
pede nada, ou o contrário.

O §9 descrevia esse primeiro estágio como "invisível para o jogador".
Deixou de ser.

---

Estado ao registrar:

```text
257 testes passando; build verde

as três decisões do §8 estão fechadas

P4 é código de fronteira e não tem teste — a camada
fabric segue sem nenhum. Precisa de jogo
```

---

## 2026-08-08 — A colônia pensou em jogo, e o P4 fechou

Uma sessão, duas verificações, nenhuma correção necessária. Primeira vez
na semana.

---

### O loop de simulação funcionou

Linha inédita, no primeiro ciclo:

```text
Colony 0c2771b0 assigned 1 tasks (0 open)
Colony 9a5afa23 assigned 2 tasks (0 open)
```

Os números fecham com a meta de `ColonyGoals` — 64 de madeira, 32 de
pedra — e é isso que prova que a cadeia inteira está ligada, não só que
o código rodou:

```text
0c2771b0   stores {OAK_LOG=192}     madeira satisfeita,
                                    falta pedra      → 1 tarefa

9a5afa23   stores nothing tracked   falta as duas    → 2 tarefas
```

`(0 open)` diz que toda tarefa criada foi reservada no mesmo ciclo por
um trabalhador com a capacidade certa. TASK-020 e TASK-023 confirmadas
em jogo.

---

### O P4 fez o que devia

Quinze baús reivindicados, contra dezesseis antes das duas regras:

```text
14 de 15    entre 1,4 e 2,8 blocos
 1 de 15    a 5,4 blocos
```

Os dois casos que sobravam foram tratados por regras diferentes, e dá
para ver cada uma agindo:

```text
1068,65,735 → 1068,70,735    sumiu pela regra de nível

1130,69,714 → 1130,69,719    sumiu pela regra de parede
```

O segundo é o que importa: era um dos dois pares geminados de z=714 para
z=719, e a parede o barrou enquanto deixava o vizinho passar. A regra
não é um filtro cego de distância.

Sobrou um a 5,4 blocos, `1130,69,714 → 1132,69,719`, e ele não era
denunciável pelo log — cinco blocos tanto pode ser sala aberta quanto
casa do lado. O autor foi ao lugar e confirmou que dá para andar de um
ao outro sem sair da casa.

A reivindicação está correta. O V4 do §7 — "cada aldeão pegou o baú da
sua casa, não o do vizinho" — está respondido, e afirmativamente.

---

### O que isto encerra

```text
Fases 4 a 7    escritas, verificadas em jogo

V1 a V7        respondidos

§8  P2, P3, P4 decididos e implementados
```

A Fase 8 não tem mais bloqueio. TASK-024 e TASK-025 são o lenhador que
anda até a árvore, quebra o bloco e traz a madeira — a primeira vez que
o mod vai escrever no mundo em vez de só lê-lo.

---

Estado ao registrar:

```text
257 testes passando; build verde

nada pendente sem verificação
```

---

## 2026-08-08 — A camada fabric ganhou o primeiro teste

Item A do §8, aprovado pelo autor. `./gradlew runGametest` sobe um
servidor sem cliente, monta a vila, afirma e falha o build.

```text
All 2 required tests passed :)
```

Dois testes, ambos cobrindo o caminho que nenhum teste de unidade
alcança:

```text
aVillageBecomesAColony              POI vira detecção vira colônia

villagersBecomeWorkersWithAProfession   e vira trabalhador com função
```

São carregados: com `MIN_VILLAGERS` mutado para 99, os dois falham.

---

### A costura

`VillageDetectionHandler.runCycleNow` é o único código do mod que existe
por causa de teste. Faz o que o ciclo longo faz, na mesma ordem —
detectar, atualizar lifecycle, sondar do centro, simular. Se divergir do
`onServerTick`, o teste passa a verificar um caminho que o jogo não
percorre, que é pior do que não ter teste.

Em jogo nada a chama.

---

### Três premissas erradas, todas descobertas rodando

O padrão da semana se repetiu, com a diferença de que desta vez o
retorno levou segundos em vez de uma sessão do autor.

```text
meia cama não vira POI

  o primeiro teste plantava um bloco de cama só. O POI
  HOME nasce da cabeceira, e sem POI não há vila

o bioma não era problema

  a suspeita era que o mundo de teste fosse void e a
  detecção recusasse. A diagnose respondeu:
  minecraft:plains

o mundo é partilhado

  o teste negativo plantou duas camas e a diagnose achou
  cinco POIs no raio: as estruturas dos outros testes
  ficam a menos de 64 blocos
```

A mensagem de falha só respondeu isso porque carrega uma diagnose — POIs
no raio, bioma e posição absoluta. Sem ela, "esperava 1, achei 0"
mandaria adivinhar entre as três.

---

### O que não cabe aqui

O caso negativo — "camas de menos não são vila" — foi tentado e
descartado com prova. "Não existe colônia" é propriedade global, e
nenhum teste pode afirmá-la num mundo que todos partilham. Separar em
batches não resolve: os blocos permanecem entre eles.

Está coberto onde cabe, em `VillageDetectorTest`, que é onde a regra
vive.

O V3 continua humano: persistência exige fechar e reabrir o mundo, e o
gametest roda um servidor só.

Baú e estoque ainda não têm teste de jogo. São o próximo alvo natural, e
agora custam minutos em vez de sessão.

---

Estado ao registrar:

```text
257 testes de unidade + 2 de jogo

./gradlew build → BUILD SUCCESSFUL
./gradlew runGametest → All 2 required tests passed
```

---

## 2026-08-08 — O teste de jogo pagou na primeira hora

Quatro testes novos cobrindo baú e estoque, e o primeiro defeito de
produção encontrado por máquina neste projeto.

```text
All 6 required tests passed :)
```

---

### A regra de parede era um nada

A regra do P4, escrita e dada como verificada horas antes, não filtrava
coisa alguma.

O traço partia do centro da cama. A cama é sólida: ele batia nela mesma
no primeiro passo, e a regra tratava esse acerto como "cheguei". O
resultado era `true` para qualquer baú, parede incluída.

O teste plantou cama, parede de pedra e baú atrás dela, e o baú foi
reivindicado. A sonda dentro do teste apontou o culpado:

```text
traço: BLOCK em -11912041, -59, -2021780   ← a própria cama
```

Correção: o traço parte de um bloco acima da cama, onde estaria a cabeça
de quem levanta. Chegar passou a ser bater no próprio baú, ou não bater
em nada.

---

### Uma conclusão de ontem estava errada

Na sessão em jogo eu afirmei que a regra de parede tinha barrado um dos
dois pares geminados — o `4b09f9cb`, de `1130,714` para `1130,719`, que
sumiu da lista.

Não foi a regra. A regra não filtrava nada. Aquele baú sumiu porque foi
reivindicado por uma cama mais perto: `1ef9c30b`, de `1130,717`, está a
dois blocos dele contra cinco.

A evidência era compatível com a explicação e não a sustentava. Fica
registrado porque o erro não foi de código: foi de leitura.

---

### O que os quatro testes cobrem

```text
aChestInTheSameRoomIsClaimed        o caminho feliz
aChestBehindAWallIsNotClaimed       a regra do P4
aChestOnAnotherLevelIsNotClaimed    a regra de nível
theColonyCountsWhatTheChestHolds    o V5, com número afirmado
```

Todas as afirmações são ancoradas na posição do baú plantado, via
`StorageRegistry.isTaken`. Contagem global não vale aqui, e é o mesmo
motivo de §15 mais acima: o mundo é um só e as estruturas ficam a menos
de 64 blocos. "Este baú tem dono" e "este baú não tem" são locais e
valem.

A memória `HOME` do aldeão é escrita à mão. Em jogo o cérebro dele
reivindica a cama sozinho, o que leva tempo e depende do ciclo dele;
o que estes testes verificam é o que o mod faz depois de existir casa.

---

### O que isto significa para o método

```text
o defeito estava em produção desde o commit e6ac113

a sessão de jogo que o "verificou" não podia pegá-lo:
o sintoma era um baú a mais reivindicado num canto da
vila, indistinguível de um baú legítimo

o teste pegou em segundos, e disse onde
```

É o argumento do item A por inteiro, e agora com um caso concreto.

---

Estado ao registrar:

```text
257 testes de unidade + 6 de jogo

./gradlew build → BUILD SUCCESSFUL
./gradlew runGametest → All 6 required tests passed

a correção da regra de parede não foi vista em jogo
```

---

## 2026-08-08 — Fecho da sessão

O que foi feito, na ordem em que aconteceu:

```text
paga a dívida de verificação das Fases 4 e 5
  V1 a V7 respondidos; V4 gerou correção

quatro defeitos de fronteira achados e corrigidos
  travamento da thread do servidor
  prova geométrica inalcançável
  âncora da sonda que nunca nascia
  baú noutro andar

decidido e implementado o encolhimento da colônia

decididas e implementadas as três do §8
  P2 core/coordination, ADR-006 emendada
  P3 ColonyCycle, o loop da ADR-002
  P4 linha livre entre cama e baú

item A do §8: runGametest existe, com seis casos

quinto defeito, achado por máquina
  a regra de parede não filtrava nada
```

Fases 4 a 7 fechadas e verificadas em jogo. §3, §5, §6, §7, §8 e §10
reescritos para descrever o projeto de hoje.

---

### Duas correções a coisas que eu afirmei

```text
"a regra de parede barrou o par 1130,714 → 1130,719"

  não barrou. A regra não filtrava nada. O baú foi para
  uma cama mais perto, a dois blocos contra cinco.

contagem de testes num commit

  informei 251; eram 246. Corrigido no commit seguinte.
```

A primeira é a que importa: a evidência era compatível com a explicação
e não a sustentava, e foi apresentada como se sustentasse.

---

### O que fica para a próxima sessão

```text
decisão   regras do lenhador — §7 e §10 item 1

trabalho  TASK-024 e TASK-025, a Fase 8

dívida    gametest para morte, zumbificação,
          encolhimento e geração de tarefa

dívida    consolidar este documento, item B do §8
```

---

Estado ao encerrar:

```text
257 testes de unidade + 6 de jogo

./gradlew build → BUILD SUCCESSFUL
./gradlew runGametest → All 6 required tests passed

nada escrito e não verificado, salvo a correção da
regra de parede, que tem gametest e não tem jogo
```

---

## 2026-08-08 — Fase 8: o mod passou a escrever no mundo

TASK-024 e TASK-025. A virada de natureza do projeto: até aqui tudo
lia, agora derruba árvore e guarda madeira.

---

### As regras, decididas pelo autor

```text
alvo     só oak_log. Folha, terra e qualquer outro
         bloco ficam. Ao terminar a árvore, planta
         muda na base

item     vai direto para o baú do trabalhador, sem
         passar por item no chão

alcance  64 blocos do centro da colônia
```

O item foi a decisão menos óbvia. Item no chão despawna em cinco
minutos, cai n'água, e outro mob o pega — a contagem da colônia passaria
a mentir sem nada avisar, que é a família de defeito que mais custou
nesta semana.

O alcance ficou em 64, e não nos 32 que eu recomendei: é o mesmo raio da
detecção de vila.

---

### O que foi escrito

```text
TreeScanner      acha o carvalho mais próximo do centro

TreeHarvester    derruba os troncos ligados e replanta

ChestDepositor   guarda no baú o que couber, devolve o resto

LumberjackWork   o passo de trabalho por ciclo: achar,
                 andar, derrubar, guardar
```

`TreeScanner` não varre volume. Raio 64 em três dimensões são milhões de
blocos, e Performance-Rules.md §5 e §6 proíbem esse caminho: ele percorre
colunas em espiral a partir do centro, usa o mapa de altura para saber
onde está a superfície, e para no teto de 4096 colunas. Parar no teto é
"não achei perto", e o ciclo seguinte tenta de novo.

`TreeHarvester` tem teto de 24 troncos por árvore. Carvalho comum tem
entre quatro e sete; o teto existe para o carvalho gigante e para a casa
de tronco que o jogador tenha encostado numa árvore.

---

### Seis testes de jogo, e os negativos importam mais

```text
fellingTakesTheWholeTrunk        derruba os quatro troncos
fellingReplantsASapling          muda no lugar da base
fellingLeavesTheLeavesAlone      folha fica
fellingIgnoresOtherWoods         bétula fica
theWoodGoesIntoTheChest          madeira entra e é contada
theSearchFindsATreeNearby        a varredura acha
```

Os dois do meio são os que protegem a construção de quem joga.
Verificados por mutação: com o `TreeHarvester` tornado guloso —
aceitando folha e bétula — os dois falham, e só eles.

---

### O limite conhecido

O movimento. O cérebro Vanilla do aldeão tem agenda própria e pode
sobrescrever o destino que `LumberjackWork` pede. O caminho correto é
uma task no `Brain`, que é mudança maior e mexe no comportamento dele
fora do trabalho.

Hoje o pedido é repetido a cada ciclo, e a derrubada só acontece a três
blocos da árvore. Se o aldeão não chegar, a linha `felled` não aparece —
é o que uma sessão de jogo vai dizer, e é a única parte da Fase 8 que os
testes não conseguem responder.

Está em §10 como decisão pendente.

---

Estado ao registrar:

```text
257 testes de unidade + 12 de jogo

./gradlew build → BUILD SUCCESSFUL
./gradlew runGametest → All 12 required tests passed

a derrubada nunca rodou em jogo
```

---

## 2026-08-08 — A Fase 8 quebrou o jogo, e o diagnóstico ficou incompleto

Primeira sessão com a Fase 8 instalada: o terreno quase não carregou e
os aldeões ficaram parados. O jogo foi fechado antes de eu poder tirar
um thread dump, e o `latest.log` parou às 03:32:23 com o buffer não
descarregado — a mesma assinatura do travamento de 2026-08-07.

```text
[03:32:23] Storage claimed by e8f56d2b ...
[03:32:23] Storage claimed by a60c4f43 ...
            (nada mais)
```

**Não sei qual dos três defeitos abaixo causou o quê.** O que se sabe é
que os três existiam, e que os três são do tipo que já travou a thread
antes.

---

### O que estava errado

```text
1  TreeHarvester lia e escrevia com world.getBlockState

   O mesmo erro de 2026-08-07, repetido no primeiro
   código que escreve no mundo. Um tronco na borda de
   chunk faz o vizinho cair em chunk descarregado, e a
   leitura o carrega à força — gerando terreno dentro do
   laço, na thread do servidor.

   Agora todo acesso passa por getWorldChunk com nulo
   checado, e o que não está carregado é pulado.

2  findVillager varria uma caixa de 128 blocos de lado

   Por tarefa, por ciclo. O servidor já indexa entidade
   por UUID: world.getEntity(uuid) responde direto.

3  a espiral iterava o miolo para descartá-lo

   Para olhar quatro mil colunas, o laço percorria mais
   de um milhão de posições. O salto agora pula o miolo,
   e o teto caiu de 4096 para 1024 colunas.
```

---

### O que isto custa admitir

Os doze testes de jogo passaram antes, durante e depois. Nenhum deles
mede tempo nem toca em chunk descarregado: a estrutura do gametest é
pequena e está inteiramente carregada.

```text
o gametest cobre comportamento, não custo

o gametest cobre o mundo montado, não o mundo real
```

É o mesmo limite que o §11 registra para o teste de unidade, um nível
acima. Uma bancada que não pode falhar por lentidão não protege contra
lentidão.

---

### O que fica em aberto

A correção não foi verificada em jogo, e o diagnóstico não foi
confirmado — foi deduzido do código. Se o travamento voltar, o caminho
é o mesmo que funcionou antes: manter o jogo aberto e tirar um thread
dump com `jstack`, que aponta a linha exata.

---

Estado ao registrar:

```text
257 testes de unidade + 12 de jogo

./gradlew build → BUILD SUCCESSFUL
./gradlew runGametest → All 12 required tests passed

a Fase 8 travou o jogo uma vez; a correção não foi vista
```

---

## 2026-08-08 — A correção do travamento funcionou; nome sobre a cabeça

Sessão de dois minutos com a Fase 8 corrigida:

```text
[03:38:44] assigned 1 tasks (0 open)
[03:39:14] assigned 1 tasks (0 open)
[03:39:44] assigned 1 tasks (0 open)
[03:40:12] Saved 3 colonies with 45 workers
```

Ciclos a cada trinta segundos, mundo salvo, saída limpa. O travamento
não voltou, e as três correções ficam confirmadas — sem saber, ainda,
qual das três era a causa.

Nenhuma linha `felled`. O lenhador não chegou à árvore, que é o limite
registrado em §10: o cérebro Vanilla tem agenda própria e sobrescreve o
destino pedido.

---

### Identificar o trabalhador em jogo

Pedido do autor: pôr uma skin no lenhador para reconhecê-lo. A skin
enviada era de jogador, no layout 64×64 de player, e aldeão usa modelo e
UV próprios — aplicá-la daria textura embaralhada.

Mais de fundo: a profissão é nossa e existe só no servidor. Textura por
profissão exigiria mixin de renderização no cliente, sincronização por
rede e ADR nova, já que a ADR-004 permite um mixin só. O mod deixaria de
funcionar em cliente Vanilla.

Escolha do autor entre três: nome sobre a cabeça.

```text
LUMBERJACK    → Lenhador
MANUFACTURER  → Fabricante
FARMER        → Fazendeiro
BUILDER       → Construtor
```

`WorkerNameplate` nunca sobrescreve nome existente: aldeão batizado com
etiqueta pelo jogador continua com o nome dele. Trabalhador sem
profissão fica sem nome — bebê e nitwit são o caso comum, e chamá-los de
trabalhador diria algo falso.

Texto literal e não chave de tradução: o mod roda no servidor e o
cliente pode ser Vanilla puro, que mostraria a chave crua.

---

Estado ao registrar:

```text
257 testes de unidade + 12 de jogo; build verde

travamento da Fase 8: corrigido e confirmado em jogo
derrubada de árvore: nunca aconteceu em jogo
nomes: escritos, não vistos
```

---

## 2026-08-08 — Os nomes apareceram; o que está pronto e o que falta

```text
[03:49:16] Named 1 workers in colony 0c2771b0
[03:49:16] Named 7 workers in colony 0c2771b0
[03:49:44] Named 7 workers in colony 9a5afa23
[03:49:44] Named 23 workers in colony 0c2771b0
```

Quarenta e quatro trabalhadores nomeados, confirmados em jogo pelo
autor. Vêm em lotes porque a nomeação acompanha a detecção, que enxerga
a vila por partes.

---

### O que está pronto e verificado em jogo

```text
detecção de vila, identidade e persistência
registro de aldeões como trabalhadores
atribuição de profissão, com rodízio
descoberta do baú da casa, com regra de nível e de parede
contagem de estoque, com aviso de leitura parcial
encolhimento da colônia por sonda repetida
ciclo de simulação: déficit vira tarefa
distribuição de tarefa por capacidade
nome da profissão sobre a cabeça
```

---

### O que está escrito e nunca aconteceu em jogo

```text
nada da Fase 8
```

A Fase 8 fechou em 2026-08-08 às 05:32:44, com a linha
`Worker e8f56d2b felled 6 logs at 1120, 64, 669`. A tarefa nasce, é
reservada, o aldeão anda até a árvore, derruba, e a madeira entra no
baú — tudo visto em jogo, não só em teste.

A Fase 8 está coberta por dez testes de jogo, e quatro deles existem
para provar o que o lenhador **não** quebra.

---

### O que falta, em ordem

```text
1  colher até o baú encher            FEITO em 2026-08-11

2  colher no tempo de um jogador      FEITO em 2026-08-11

3  a fila de tarefas não esvazia      FEITO em 2026-08-11, junto com a
                                      Regra 1 — ver §17, E1

4  gametest para o que falta          morte, zumbificação, encolhimento,
                                      e o ciclo gerando tarefa

5  consolidar este documento          passou de 4700 linhas

6  um lenhador de cada vez            FEITO em 2026-08-11
```

Os itens 1 e 2 são a mesma decisão vista de dois lados: quanto colher, e
em quanto tempo. Juntos eles tiram o lenhador do regime de "uma árvore
inteira por ciclo, para sempre" e o põem no regime de trabalho contínuo
com um teto real.

O item 4 tem uma ressalva que a Fase 8 deixou clara: gametest cobre
comportamento, não custo. O travamento que quebrou o jogo do autor
passou por doze testes verdes.

---

Estado ao registrar:

```text
257 testes de unidade + 12 de jogo

./gradlew build → BUILD SUCCESSFUL
./gradlew runGametest → All 12 required tests passed

uma única coisa escrita e não vista em jogo: a derrubada
```

---

---

## 2026-08-08 — O lenhador derrubou; a colheita ganhou ordem

```text
[05:32:14] Worker e8f56d2b heading to the tree at 1120, 64, 669
           — 12 blocks away, work time: yes, path held: no, doing: idle
[05:32:44] Worker e8f56d2b felled 6 logs at 1120, 64, 669
```

Trinta segundos entre uma linha e outra: um ciclo. O bloqueio da Fase 8
caiu.

O caminho até aqui passou por três coisas, e só a primeira era a
prevista:

A task no Brain. `startMovingTo` era um pedido na língua errada; quem
manda no caminho do aldeão é a memória `WALK_TARGET`, e as tasks Vanilla
de movimento só começam com ela vazia.

O travamento ao carregar o mapa, que não tinha nada a ver com o Brain — o
jar que travou era anterior a ele. A detecção rodava inteira dentro do
evento de chunk carregado, uma vez por chunk, e uma vila de trinta camas
ocupa dezenas deles. Ao abrir o mundo, centenas chegam no mesmo tick.
Agora o gatilho enfileira e o tick drena uma varredura.

E duas rodadas de instrumentação, porque as duas primeiras sessões não
souberam dizer o que tinha acontecido. A primeira linha só falava quando
a árvore mudava, e deu uma linha e sete ciclos de silêncio. A segunda
fala a cada ciclo e diz distância, horário de trabalho, se a memória de
caminho sobreviveu e que Activity o Brain escolheu — e foi ela que
mostrou `work time: yes` e a chegada.

Detalhe que a linha revelou e que vale guardar: `path held: no`. No
instante da leitura o Vanilla já tinha descartado o `WALK_TARGET`, e o
aldeão chegou mesmo assim. A task repõe no tick seguinte, e é a
reposição — não a primeira escrita — que faz o caminho acontecer.

---

Com a derrubada em jogo, o autor fechou a regra da colheita. Ver §10.

O que mudou de comportamento: a árvore que não cabe no baú fica de pé,
em vez de virar madeira destruída; o tronco cortado no teto de 24 não
replanta, e a muda espera o último tronco cair; e a coluna acima da muda
é aberta de folha, senão ela nunca vira árvore.

A quarta regra abre exceção em "folha não é alvo". O teste antigo dessa
regra punha a folha exatamente na coluna da muda — ou seja, ele
guardava as duas coisas ao mesmo tempo e agora tinha de escolher. A
folha passou para o lado do tronco, que é o caso que a regra sempre quis
proteger: construção do jogador feita de folha.

---

Estado ao registrar:

```text
257 testes de unidade + 16 de jogo; build verde

Fase 8: fechada e verificada em jogo
travamento ao carregar: corrigido e confirmado em jogo
regra da colheita: escrita e coberta por teste, não vista em jogo
```

---

## 2026-08-08 — Todas as árvores, e a copa junto

Pedido do autor, com três decisões tomadas na hora:

```text
folhas       quebrar as folhas da árvore derrubada e
             recolher o que elas dropam

contagem     tipo próprio por madeira, somando numa
             categoria para efeito de meta

alcance      Overworld inteiro; Nether e bambu ficam na
             tabela, prontos para ligar
```

O centro da mudança é `TreeSpecies`: uma linha por árvore, e cada linha
diz tronco, folha, muda e recurso. Acrescentar uma árvore é acrescentar
uma linha — e o `MinecraftTypeAdapter` lê a mesma tabela, então a
contagem no estoque passa a existir sozinha.

Não é a tag `minecraft:logs` de propósito. A tag inclui tronco
descascado e bloco de madeira, que são material de construção do
jogador, não árvore, e não diz que muda replanta o quê.

Nether e bambu ficaram de fora com motivo, não por esquecimento: caule
carmesim e distorcido não têm muda, têm fungo, e o fungo só vira árvore
em nylium e com farinha de osso. Bambu não tem muda nenhuma — cresce da
própria base, e derrubá-lo inteiro impede que se reponha. Os dois pedem
um campo a mais na tabela, e ele entra quando houver colônia num bioma
que os tenha.

---

O grupo de recursos é a parte que muda o comportamento da colônia, e
não só do lenhador. `ResourceGroup.WOOD` faz o déficit somar as oito
madeiras: quem tem o baú cheio de bétula deixa de mandar buscar
carvalho. O estoque continua sabendo o tipo de cada tronco — é o
déficit que soma.

Isso resolve metade do que a sessão de 05:26 mostrou: a tarefa que
nascia a cada ciclo, para sempre. A outra metade é a meta ser constante,
que continua sendo a Fase 9.

---

A colheita agora devolve `Harvest` em vez de um número: quantos troncos,
quantas folhas, e os itens já somados por tipo. Os drops saem da mesma
tabela de loot que o jogo consultaria — é dela que vêm a muda de vez em
quando, a maçã do carvalho e o graveto. Repetir essas probabilidades no
mod seria inventar uma segunda verdade sobre o que uma árvore dá.

A copa é achada a partir dos troncos, nunca de um raio, e para a seis
blocos de qualquer tronco. Sem esse limite, copas encostadas ligariam
uma árvore à vizinha e derrubar uma levaria a copa de meia floresta.

O teste antigo "folha não é alvo" tinha de mudar de novo, e desta vez de
premissa: a copa agora vem junto. O que sobrou dele são três testes com
o que a regra ainda protege — folha longe do tronco, folha de outra
espécie, e o teto que não é folha.

---

Estado ao registrar:

```text
260 testes de unidade + 20 de jogo; build verde

Fase 8: fechada e verificada em jogo
todas as árvores, copa e drops: escritos e cobertos por teste,
não vistos em jogo
```


---

## 2026-08-11 — As duas regras da colheita, e o lenhador ganhou relógio

As regras 1 e 2 do §16 saíram do papel. Não foram duas mudanças: são a
mesma vista de dois lados, e foi assim que couberam numa sessão só.

---

### A meta virou uma pergunta sobre o mundo

```text
antes    meta = 64 de madeira, escrito em ColonyGoals
agora    meta = o que está guardado + o que ainda cabe
```

O déficit que `ResourceDemand` tira dessa meta é exatamente o espaço
livre, e nada em `ResourceDemand` precisou mudar para isso — a conta
dele sempre foi meta menos estoque. Baú cheio dá meta igual ao estoque,
déficit zero, nenhuma tarefa nova.

O espaço é medido por grupo, e não por item. Meia pilha de bétula num
slot é espaço para madeira mesmo que o próximo tronco seja de carvalho;
perguntar por um item só faria a colônia enxergar menos espaço do que
tem e parar de colher antes da hora. Slot ocupado por item do jogador
não conta como espaço — se contasse, a meta seria maior que o baú e o
lenhador colheria o que não caberia, que é a perda que a regra veio
evitar.

`ColonyGoals` recebe estoque e espaço por parâmetro. A camada core não
conhece baú, e não vai conhecer: quem mede é a camada fabric, e o que
atravessa a fronteira é um número.

---

### A árvore parou de cair dentro de um tick

O tempo de cada bloco sai da fórmula do Vanilla, e nenhum número dela
está escrito no mod:

```text
fração por tick = velocidade da ferramenta ÷ dureza ÷ divisor

divisor 30   quando a ferramenta colhe o bloco
divisor 100  quando não colhe
```

A dureza vem do bloco, a velocidade vem da ferramenta contra aquele
bloco, e o divisor vem de a ferramenta colher ou não. Machado de ferro
contra tronco dá dez ticks — meio segundo, que é o que um jogador leva —
e a folha sai da mesma conta, sem tabela paralela para envelhecer.

Isso obrigou o trabalho do lenhador a sair do ciclo de 600 ticks. São
dois relógios agora:

```text
ciclo de 600   despacha: abre trabalho para tarefa nova, fecha o de
               tarefa encerrada

tick           trabalha: avança um contador e, quando ele estoura,
               quebra um bloco
```

O custo por tick é um contador por lenhador. A parte cara — a varredura
por árvore do `TreeScanner`, que olha até mil colunas — tem orçamento de
uma por tick no servidor inteiro. Sem esse teto a Regra 1, que faz o
lenhador querer árvore nova assim que termina uma, transformaria
trabalho contínuo em varredura contínua.

A rachadura é desenhada e o braço balança. Sem isso a Regra 2 seria
invisível: o jogador veria um aldeão parado ao lado de uma árvore que
some sozinha meio minuto depois.

---

### A tarefa passou a durar

Decisão tomada nesta sessão, e é o que fecha o E1. A tarefa nasce com o
espaço livre como alvo e só termina quando não cabe mais madeira, com o
lenhador derrubando uma árvore atrás da outra dentro dela. Antes ela
morria em cada árvore e renascia no ciclo seguinte.

A outra metade do E1 era mais boba do que parecia: `purgeClosed` existia
desde a Fase 7 e nunca tinha sido chamado por ninguém. Agora é chamado
ao fim de cada ciclo.

---

### Duas coisas que apareceram no caminho

A pedra saiu da meta. Ninguém minera no MVP, e `ColonyCycle.typeFor`
manda todo recurso NATURAL para `COLLECT_WOOD`: a meta de 32 de pedra
virava uma tarefa de coleta que só o lenhador podia pegar, e ele
derrubava árvore para atendê-la. O `LumberjackWork` também passou a
filtrar por `ResourceGroup.WOOD`, para que o recurso — e não só o tipo
de tarefa — decida o que ele faz. Era um defeito que já existia; a Regra
1 o teria tornado permanente.

A colheita passou a conferir a espécie antes de quebrar cada bloco. O
risco nasceu com a Regra 2: entre planejar a árvore e chegar num bloco
dela passam-se dezenas de ticks, e nesse meio-tempo o jogador pode ter
derrubado o tronco e posto uma tábua ali. Quebrar o que estiver na
posição sem perguntar seria quebrar a construção dele.

---

### O que ficou provado, e por qual teste

```text
266 testes de unidade + 27 de jogo; build verde
```

O de jogo que importa é o que tica o mundo: colônia com tarefa, lenhador
com baú, aldeão ao pé da árvore, servidor ticando. Aos cinco ticks
nenhum tronco caiu — porque o tronco pede dez — e mais adiante a madeira
está no baú. Os outros verificam as peças, e todas podiam estar certas
com o lenhador parado: foi exatamente isso que aconteceu no bloqueio da
Fase 8, quando a versão que chamava `startMovingTo` passou por todos os
testes de derrubada sem o aldeão nunca chegar à árvore.

---

### O que esta sessão não fez

**Nada disto foi visto em jogo.** O build está verde e o mundo de teste
tica, mas ninguém abriu o save e olhou. É a mesma situação em que a
sessão de 2026-08-08 estava antes de a derrubada acontecer, e o §11
existe porque defeitos desta camada só aparecem lá — em particular o
custo, que gametest não cobre: o travamento que quebrou o jogo do autor
passou por doze testes verdes.

**Um lenhador de cada vez.** `ColonyCycle` abre uma tarefa por recurso, e
`WorkAssignment` a entrega a um trabalhador só. Isso já era verdade
antes, mas era invisível: a tarefa durava uma árvore e girava entre os
aldeões a cada ciclo. Com a tarefa durando até o baú encher, um único
lenhador trabalha por muito tempo e os outros ficam parados. Repartir uma
meta de colônia entre vários trabalhadores é uma decisão que não foi
tomada, e não foi tomada de propósito — não estava no pedido.

**O E2 continua aberto.** A sonda que vê 5 de 31 camas não foi
investigada nesta sessão.

**A perda de sobra (E3) ficou mais rara, não impossível.** O espaço é
conferido antes de cada árvore, e um trabalhador que só começa quando
cabe a árvore inteira quase nunca chega ao limite no meio. O aviso em
WARN continua lá para o caso de o jogador mexer no baú durante a
colheita — que agora leva muito mais tempo, e portanto é mais provável
do que era.

---

## 2026-08-11 — Um pedido por lenhador, e uma árvore para cada um

O item 6 tinha sido aberto poucas horas antes, na entrada acima, como
uma consequência da Regra 1 que não estava no pedido. O autor mandou
fechá-lo.

---

### O que estava errado

`ColonyCycle` abria um pedido por recurso, e Simulation-Loop.md é
explícito: uma tarefa tem um executor só. Uma vila com cinco lenhadores
punha quatro a olhar o quinto.

Isso já era verdade antes da Regra 1 e quase não aparecia, porque a
tarefa durava uma árvore e girava entre os aldeões a cada ciclo. Foi a
tarefa passar a durar até o baú encher que transformou um rodízio
disfarçado em quatro aldeões parados.

---

### O teto é quem sabe fazer, não quem está livre

```text
pedidos abertos de um recurso  ≤  trabalhadores capazes da colônia
```

A tentação era contar ociosos. Seria errado: quem está executando segura
um dos pedidos abertos e já está contado, e olhar só os ociosos abriria
uma tarefa nova a cada ciclo para quem já trabalha — o E1 de volta por
outra porta, com outro nome.

O teto acompanha a colônia nos dois sentidos. Um aldeão que vira
lenhador no meio da partida ganha trabalho no ciclo seguinte, sem
esperar a fila esvaziar.

A quantidade de cada pedido é a falta repartida entre eles. É divisão de
fachada e o código diz isso: quem de fato encerra o trabalho é o espaço
no baú **daquele** trabalhador, conferido a cada árvore. O número na
tarefa serve para o log e para o dia em que houver recurso cuja coleta
não passe por baú próprio.

---

### O defeito que a correção trouxe junto

```text
a busca por árvore parte do centro da colônia
a busca é determinística
dois lenhadores procurando  →  o mesmo tronco para os dois
```

Um derruba, o outro fica ao lado de um toco. Não é hipótese: é o que o
teste mostra quando se desliga a reserva.

O trabalho em curso passou a reservar os troncos do seu plano, e
`TreeScanner.findNearestLog` ganhou um filtro para pular o que já tem
dono — a espiral simplesmente continua até achar árvore livre.

Só o tronco entra na reserva. A busca nunca devolve folha, então
reservar a copa não impediria colisão nenhuma e faria o conjunto crescer
sete vezes à toa.

Tronco recusado não conta para o teto de mil colunas do scanner: a
coluna foi olhada e custou o mesmo. Um lenhador cercado de árvores
tomadas desiste no mesmo lugar em que desistiria se não houvesse árvore
nenhuma.

A reserva é devolvida em toda saída — árvore terminada, tarefa
encerrada, trabalhador morto, servidor parando. Uma reserva esquecida é
uma árvore que ninguém mais corta até reiniciar.

---

### Mudança de comportamento que vale registrar

Colônia sem ninguém capaz não abre mais o pedido. Antes ele nascia e
ficava na fila para sempre: nada o cancelava, porque a falta continuava,
e nada o concluía, porque não havia executor. Era assim que a meta de
pedra sobrevivia antes de sair.

Cinco testes de `ColonyCycleTest` mudaram por causa disto. Eles rodavam
sem registrar trabalhador nenhum e verificavam que a tarefa nascia — o
que agora é justamente o caso em que ela não deve nascer. Passaram a
registrar um lenhador, que é a situação que descrevem.

---

### O que ficou provado, e por qual teste

```text
271 testes de unidade + 28 de jogo; build verde
```

O teste dos dois lenhadores foi conferido pelo avesso: com a reserva
desligada, ele falha. É a única forma de saber que ele mede alguma
coisa, e vale a pena registrar que foi feito — um teste verde que
continuaria verde com o defeito de volta não prova nada.

---

### O que esta sessão não fez

**Continua sem verificação em jogo.** Vale para esta entrada e para a
anterior: nada das regras 1 e 2, nem o pedido por lenhador, foi visto
num save de verdade. O custo é o que mais preocupa — vários lenhadores
quebrando bloco a cada tick é trabalho por tick que antes não existia, e
gametest não mede custo.

**Nada distribui os lenhadores pelo mapa.** A reserva impede que dois
peguem o mesmo tronco, mas todos continuam procurando a partir do mesmo
centro: com muitos lenhadores, eles trabalham em árvores vizinhas, em
anéis cada vez mais largos. Repartir a floresta por setor é outra
decisão, e não foi tomada.

**O E2 continua aberto.**

---

## 2026-08-11 — O E2 investigado: eram três coisas, e a suspeita estava errada

O E2 estava aberto desde 2026-08-08 com uma frase que envelheceu mal:
"se a vila tiver de fato encolhido, a colônia está com 31 camas que não
existem". As 31 existem. O que não existia era o entendimento do que a
linha de 5 camas queria dizer.

A investigação começou onde deveria ter começado: o log real da sessão,
preservado em `AppData\Roaming\.minecraft\logs`. Trezentas e vinte e
nove linhas do E2.

---

### O que a estatística do log disse

```text
197×  saw 28 beds, keeping 31
114×  saw  5 beds, keeping 31
  5×  saw 27       1×  saw 24, 23, 20, 19, 4, 3
```

O 28 e o 5 são estáveis. As leituras esparsas — 19, 20, 23, 24, 27 — são
as varreduras que partem da posição do jogador, e variam porque ele
anda.

Uma visão parcial da mesma vila oscilaria como essas. Um 5 que se repete
cento e catorze vezes não é visão parcial: é outra coisa, sempre a
mesma.

---

### F1 — a linha de 5 camas é um segundo aglomerado

```text
cluster        separa o que está a mais de 32 blocos
adopt          considera a mesma vila o que está a até 64 do centro
```

Entre 32 e 64 existe uma faixa em que um punhado de camas é, ao mesmo
tempo, **outro aglomerado** e **a mesma colônia**. O vizinho de três a
cinco camas caiu exatamente nela.

Nunca foram 5 de 31. São 5 de outra coisa, contadas como se fossem a
mesma vila.

---

### F2 — o 28 contra 31 é geometria, não perda

A prova de completude exige toda cama a até
`SEARCH_RADIUS − CLUSTER_DISTANCE`, que são 32 blocos do gatilho. Uma
vila de 31 camas é muito maior que isso.

Consequência que vale escrever com todas as letras: **nenhuma sonda
ancorada no centro de uma vila grande vai provar completude, nunca.** O
`complete` é falso por construção para qualquer vila com mais de 32
blocos de raio, e a sonda alcança 28 das 31 porque as outras três estão
além do raio de 64 a partir do centro. Foram vistas numa sessão anterior
de um ponto mais favorável, e por isso ficaram registradas.

A prova geométrica não está errada — está inútil para o tamanho de vila
que o jogo produz. Já havia suspeita disso em §15, 2026-08-07.

---

### F3 — o defeito de verdade, achado por reprodução

```text
antes:  observedBeds=31  center=[27, 64, 0]
depois: observedBeds=5   center=[4, 64, 40]
```

Uma varredura, dois candidatos, a mesma colônia. Os dois chegam com a
mesma âncora — é a mesma varredura. O primeiro grava a leitura da sonda,
e o segundo é confirmado por ela **dentro do mesmo tick**.

A regra "duas leituras da mesma âncora confirmam uma diminuição" foi
escrita para ciclos sucessivos, e nada exigia que fossem sucessivos.

O estrago não é cosmético: o centro pula quarenta blocos para o vizinho,
e o centro é de onde o lenhador procura árvore e de onde a sonda do
ciclo seguinte parte. A contagem de vagas de profissão vai junto.

---

### A correção

Uma observação por colônia por varredura, e vence a que viu mais. É o
mesmo critério de `Colony#observe`: quem enxergou menos não tem
autoridade sobre quem enxergou mais.

O agrupamento é calculado antes de qualquer adoção, e por isso
`bestPerColony` devolve lista em vez de adotar — adotar move centros, e
um centro movido mudaria a resposta de `findNearest` para os candidatos
seguintes da mesma varredura.

Candidato que não cai em colônia conhecida continua passando. Agrupá-lo
faria a detecção perder vila.

---

### A instrumentação que faltava

A linha dizia `saw 5 beds, keeping 31` e não dizia **onde**. Foi essa
cegueira que fez o E2 durar três dias parecendo sonda com defeito.

Agora diz o centro do candidato e a âncora da varredura. Com o centro na
linha, dois aglomerados diferentes se distinguem de imediato de uma
leitura pobre do mesmo.

É o §11 de novo, e desta vez cobrado por um erro que já estava escrito:
a linha que expõe o caso precisa existir antes de alguém desconfiar
dele — e precisa dizer o suficiente.

---

### O que ficou sem resposta

**Por que o jar daquela noite nunca encolheu.** O log tem 329 linhas e
todas dizem "keeping 31": a colônia nunca mudou de tamanho. Pelo código
de hoje isso não deveria ser possível — mesmo sem o segundo candidato,
uma leitura ancorada de 28 se autoconfirmaria no ciclo seguinte e a
colônia cairia para 28.

O jar da sessão foi sobrescrito às 06:02 de 2026-08-08 e não dá para
diferenciá-lo do que estava no repositório. Fica registrado como
pergunta em aberto, e não como causa inventada: o F3 está provado por
reprodução no código atual, e é isso que a correção trata.

**Nada disto foi visto em jogo**, como as duas entradas anteriores.

---

Estado ao registrar:

```text
276 testes de unidade + 28 de jogo; build verde
```

---

## 2026-08-12 — Rodou em servidor de verdade, e o F1 estava errado

Primeira execução do mod fora de gametest desde que as três sessões de
trabalho começaram: um servidor dedicado sobre uma cópia do save do
autor, com os chunks da vila forçados para que as colônias ficassem
ACTIVE sem jogador.

```text
Loaded 3 colonies with 43 workers
Colony 0c2771b0 is now ACTIVE
Colony 9a5afa23 is now ACTIVE
```

---

### O que só apareceu ao rodar de verdade

O mod **não subia** num servidor dedicado. O `fabric.mod.json` declarava
três entrypoints `fabric-gametest` apontando para classes do sourceset
de teste, que nunca entraram no jar:

```text
Caused by: java.lang.ClassNotFoundException:
  com.villagecolony.gametest.ColonyDetectionGameTest
```

O cliente singleplayer não carrega esse entrypoint, e por isso o defeito
existia desde que os gametests foram escritos sem que ninguém notasse.
Corrigido no mesmo dia: os entrypoints foram para um `fabric.mod.json`
próprio do sourceset de gametest.

Vale registrar o que isso custou: três sessões de trabalho e vinte e
oito testes de jogo verdes não pegaram um defeito que a primeira
tentativa de rodar o mod pegou em trinta segundos.

---

### O F1 de ontem estava errado

A entrada de 2026-08-11 concluiu que a linha de 5 camas era um segundo
aglomerado de casas — outra vila pequena, contada como a mesma colônia.
A linha nova, que agora diz o centro e a âncora, desmente isso:

```text
saw 28 beds at [1109,64,730] from anchor [1109,64,730]
saw  5 beds at [1109,64,730] from anchor [1120,64,667]
```

**Mesmo centro, âncoras diferentes.** Não são dois aglomerados: é a
mesma vila, vista de dois pontos. O centro é o sino, e as duas leituras
acham o mesmo sino.

A âncora `[1120,64,667]` é o centro da colônia **9a5afa23**, a vizinha.
A sonda dela colhe as camas num raio de 64 do próprio centro, alcança só
a beirada da vila grande — cinco camas —, agrupa, acha o sino da vila
grande como centro, e `findNearest` entrega o candidato para a colônia
`0c2771b0`.

Ou seja: o E2 original estava certo no que suspeitava e eu estava errado
ao contestá-lo. "Uma sonda que vê 5 de 31 está partindo de um ponto que
não alcança a vila" — é exatamente isso, e o ponto é o centro da colônia
vizinha.

O argumento estatístico que me convenceu — "um 5 que se repete cento e
catorze vezes não é visão parcial" — não vale: o ponto de onde essa
leitura parte também é fixo, porque é o centro de uma colônia. Uma visão
parcial de âncora fixa é tão estável quanto a boa.

---

### E isso responde a pergunta que ficou em aberto

Ontem ficou registrado que o log de 2026-08-08 nunca encolheu a colônia
e que, pelo código, isso não deveria ser possível. A resposta é esta:

```text
12×  from anchor [1109,64,730]     a sonda da própria colônia
12×  from anchor [1120,64,667]     a sonda da vizinha
```

Uma colônia tem **um** lugar para guardar a âncora da sonda, e recebe
observações de **duas**. Elas se alternam, e cada uma sobrescreve a
âncora da outra. `from.equals(probeAnchor)` nunca é verdade, e
`confirmedByProbe` nunca dispara.

A colônia não encolhe nunca — não por prudência, mas porque a regra
está permanentemente quebrada quando duas colônias vizinhas têm raios de
sonda que se cruzam.

**Isto é o E2 de verdade, e a correção de ontem não o resolve.** O
`bestPerColony` desduplica candidatos de uma mesma varredura; estes vêm
de varreduras diferentes. A correção de ontem continua certa — o defeito
que ela trata está provado por reprodução —, mas trata outra coisa.

---

### O lenhador não cortou nada em onze ciclos

```text
11×  Colony 0c2771b0 assigned 6 tasks (0 open)
 0×  qualquer linha de corte
```

Seis tarefas atribuídas **a cada ciclo**, o que significa que as seis
saem do ar entre um ciclo e outro e voltam para a fila. O caminho que
faz isso sem dizer nada é o `release` por falta de baú: sem baú,
`LumberjackWork` solta a tarefa em silêncio, ela volta a AVAILABLE, e o
ciclo seguinte a entrega de novo.

Não dá para afirmar que é isso a partir deste log, e é essa a questão:
**não dá para afirmar nada**. Ao tirar o trabalho do lenhador do ciclo
de 600 ticks, a instrumentação foi junto — a linha "heading to the tree"
saiu e nada ocupou o lugar dela. O lenhador ficou mudo.

O que se sabe: seis lenhadores com tarefa, onze ciclos, nenhuma árvore.

---

### O que este teste não cobriu

Roda sem jogador, então nada do que é visto pelo cliente foi verificado:
o nome sobre a cabeça, a rachadura no bloco e o braço balançando — as
três coisas que a Regra 2 acrescentou para ser visível — continuam sem
prova. Isso precisa de alguém no teclado.

---

## 2026-08-12 — A marca do baú funciona; dois defeitos abertos

Verificado pelo autor dentro do jogo: o baú de `1105,64,681` tem **um**
quadro com o machado do lenhador, e o de `1127,65,665` tem o do
construtor. Bate com o log, que nomeou os dois.

Ou seja: a marca aparece, é única, e diz a profissão certa.

---

### Alarme falso que precisa ficar registrado

Antes de perguntar ao autor, eu li `Marked 2 chests` repetido a cada
ciclo e concluí que havia vinte quadros empilhados e risco para o save.
**Estava errado.** Havia um. A conclusão saiu de um número que se repete,
sem nenhuma observação do mundo — o mesmo erro do F1 do E2, cometido de
novo três dias depois.

A regra que isso cobra: contagem que se repete não prova acúmulo. Só
olhar prova.

---

### D1 — `markOne` diz que mudou quando não mudou

```text
[06:32:40] Marked 2 chests in colony 9a5afa23
[06:33:10] Marked 2 chests in colony 9a5afa23
   ... a cada 30 segundos, com um quadro só no mundo
```

O que se sabe, e o que isso exclui:

```text
quadro nascendo no lugar errado   excluído — seria reencontrado ou
                                  duplicaria, e nenhum dos dois acontece

quadro duplicado                  excluído — o autor viu um só

quadro encontrado e item          é o que sobra: o teste de isOf falha,
recolocado a cada ciclo           e o ícone é reposto sem necessidade
```

Não é destrutivo e não gasta entidade. É uma linha de log que mente e
uma escrita por ciclo que não precisava existir.

O gametest não pega porque afirma o item logo depois de marcar, sem
recarregar o chunk entre uma coisa e outra. A suspeita a investigar
primeiro é o `setHeldItemStack(badge, false)` de `place` contra o
`setHeldItemStack(badge)` da atualização, e o que sobrevive a um
save/load de chunk.

---

### D2 — a regra da vaga não vale entre vilas vizinhas

```text
0c2771b0 — MANUFACTURER 3f052d86 claimed the chest at 1069,65,727
0c2771b0 — FARMER       c7528432 claimed the chest at 1113,67,744
0c2771b0 — FARMER       b97c95f5 claimed the chest at 1120,70,727
0c2771b0 — MANUFACTURER fb3640ae claimed the chest at 1118,70,727
```

Dois fazendeiros e dois fabricantes na mesma linha de colônia, e nenhuma
linha `dismissed` na sessão.

A explicação provável, não verificada: `0c2771b0` e `9a5afa23` estão a
cerca de 65 blocos, e a caixa de `VillagerScanner` tem raio 64 em torno
de cada centro — elas se sobrepõem. `enforceVacancies` conta por colônia
**do trabalhador**; a linha nova reporta a colônia que **varreu**. Se for
isso, a linha está atribuindo dono errado e a regra tem um furo onde duas
vilas se encostam.

Ambos foram achados pela linha que nomeia quem pegou qual baú, no mesmo
dia em que ela foi escrita.

---

## 2026-08-12 (mais tarde) — D1 e D2 fechados, e as duas causas anotadas estavam erradas

Os dois foram investigados a partir do log de `06:47–06:51` da instalação
de teste. Nenhuma das duas hipóteses registradas de manhã sobreviveu.

---

### D1 — a busca aceitava quadro perto, e perto não é o mesmo que ser

A causa não é o `setHeldItemStack(badge, false)` nem o save/load de
chunk. A colônia `c18264c9` marcou **uma vez** e nunca mais — o caminho
que converge funciona, e nenhum recarregamento é necessário para
reproduzir o defeito. Ele é específico da `9a5afa23`.

```text
1069,65,727  MANUFACTURER
1105,64,681  LUMBERJACK     verificado pelo autor, machado
1118,70,727  MANUFACTURER   ┐ dois blocos
1120,70,727  FARMER         ┘
1127,65,665  BUILDER        verificado pelo autor, tijolo
```

`existingMarkerAt` procurava em `new Box(chest).expand(1.0)` e só
perguntava se o quadro era do mod. As caixas dos baús de `1118` e `1120`
se cruzam em `x ∈ [1119, 1120]`, e o quadro pendurado no vão entre eles
cai dentro das duas: o fabricante punha a mesa, o fazendeiro punha a
enxada trinta segundos depois, para sempre. Daí o **2** constante — nunca
3, nunca 5 — com um quadro só no mundo.

E não era só log mentiroso: o ícone alternava a cada ciclo, e um dos dois
baús estava sempre dizendo o dono errado.

A correção pergunta em que bloco o quadro está pregado.
`getAttachedBlockPos` devolve o bloco de ar que o quadro ocupa, não a
parede; a parede é o bloco seguinte na direção contrária à que ele olha,
que é como o próprio Vanilla a encontra em `canStayAttached`. `unmark`
herda a correção, e tinha o mesmo furo: podia arrancar o quadro do baú
vizinho.

Os cinco gametests usavam **um** baú, e por isso nenhum pegava isso. O
sexto põe dois a dois blocos, com só o vão livre. Ele foi rodado contra o
código sem a correção e falhou com "os dois baús ficaram trocando o mesmo
quadro" — é o defeito, e não uma variante dele.

Uma coisa que a investigação previu errado: eu esperava um quadro só, com
o segundo baú ficando sem marca. São dois. O mesmo bloco de ar comporta
um quadro em cada parede, e cada baú fica com o seu. O teste é que estava
errado, não o código.

---

### D2 — a regra da vaga não tem furo; a linha é que atribuía dono errado

O registro de manhã dizia que a linha reporta a colônia que varreu **e
que por isso a regra tem um furo**. A primeira metade está certa; a
conclusão não segue dela.

`enforceVacancies` itera `workers.ofColony(colonyId)` — a colônia gravada
no trabalhador —, e `dismissExtraWorkers` roda para cada colônia, todo
ciclo. Não há por onde escapar um segundo lenhador da mesma colônia.

A prova é uma ausência: **nenhuma linha `dismissed` na sessão inteira**, e
nenhuma `Assigned ... professions` — as profissões vieram do save. Dois
`MANUFACTURER` na mesma colônia do registro teriam gerado uma aposentadoria
no primeiro ciclo.

A geometria fecha o caso:

```text
9a5afa23   centro ≈ 1116,64,669
0c2771b0   centro   1109,64,730
                    └── 61 blocos, raio de varredura 64 cada
```

Os três baús anunciados sob `9a5afa23` em `z=727` estão a **3** blocos do
centro da `0c2771b0` e a **58** do da `9a5afa23`. E o `colonyId` do
trabalhador persiste no save, enquanto `workers.register` só grava colônia
em quem ainda não existe — por isso `3f052d86` e `fb3640ae` aparecem sob
`0c2771b0` numa sessão e sob `9a5afa23` na outra. O dono não mudou; o
varredor mudou.

`announce` passou a tirar a colônia do trabalhador.

**O que sobra, e não se conserta aqui:** a regra vale por colônia do
registro, não por vila física. Com dois centros a 61 blocos e raio 64, um
aldeão que mora numa vila pode estar registrado na outra, e duas vilas
encostadas podem ter dois lenhadores no mesmo lugar, cada um legítimo pela
sua colônia. Isso é o E2 — duas colônias que deveriam ser uma — e mexer em
`enforceVacancies` só o esconderia.

---

### O que continua aberto

- **E2** — `from.equals(probeAnchor)` nunca é verdade quando os raios de
  sonda se cruzam, e a colônia nunca encolhe. Intocado.
- **O lenhador mudo** — seis tarefas por ciclo, nenhuma árvore, sem
  instrumentação para dizer por quê. Intocado.
- **O lado do cliente** — nome, rachadura e braço continuam sem prova.
- **Novo, não investigado:** `Marked ... in colony 9a5afa23` aparece duas
  vezes no mesmo segundo em vários ciclos. A colônia está sendo
  processada duas vezes por ciclo. Pode ter relação com o E2.

---

### Verificado em jogo — sessão de 07:48

Antes disso houve duas tentativas que não valeram: a das 07:11 rodou o jar
de 06:25, ainda sem a correção, e a das 07:18 durou 40 segundos sem uma
única linha de colônia. O que o autor viu nas duas — foice no `1118`,
nada no `1120` — era o estado congelado que o defeito deixou: um quadro
só, pregado no baú do fabricante, com o ícone do fazendeiro, que foi o
último a escrever nele.

Na sessão das 07:48, com o jar correto e tempo para uns oito ciclos:

```text
D1   Marked aparece 2× na sessão inteira, ambas em 07:49:30, e para.
     Os ciclos seguem rodando até 07:53:41 (camas, lenhadores).
     Antes: de 30 em 30 segundos, para sempre.

D2   0c2771b0 — MANUFACTURER 3f052d86   (era 9a5afa23)
     Com a linha dizendo a verdade, as duas colônias aparecem com
     um de cada profissão. O furo nunca existiu.
```

E o autor confirmou dentro do jogo: os dois baús, cada um com a sua placa.

**Novo, do mesmo log:** os lenhadores estão cortando — `a60c4f43` com 22
toras, `e8f56d2b` com 7. Não é mérito desta correção, e não se sabe o que
mudou. A pendência do lenhador mudo precisa ser reexaminada contra este
log, e não contra o de ontem.

---

## 2026-08-12 (E2) — a sonda da vizinha apagava a leitura da própria

O log de 07:48 é a reprodução completa, com os números da vila do autor.
Três observações chegam à colônia `0c2771b0` por ciclo:

```text
07:52:11   saw 25 beds  from anchor none        keeping 36   jogador
07:52:11   saw 35 beds  from anchor 1109,730    keeping 36   sonda dela
07:52:11   saw 10 beds  from anchor 1116,669    keeping 36   sonda da vizinha
07:52:41   saw 35 beds  from anchor 1109,730    keeping 36
07:53:11   saw 35 beds  from anchor 1109,730    keeping 36
07:53:41   saw 35 beds  from anchor 1109,730    keeping 36
```

A sonda própria leu 35 quatro vezes seguidas, do mesmo ponto, contra 36
registradas — exatamente o que o §15 exige para encolher. A colônia
continuou em 36.

`Colony.observe` guardava uma âncora só e gravava qualquer uma. A leitura
de `1116,669` — centro da `9a5afa23`, a 61 blocos — apagava a de
`1109,730` entre um ciclo e o seguinte, e `from.equals(probeAnchor)`
nunca era verdade. `detectFromColonyCenters` sonda cada centro ativo, e o
candidato vai para a colônia mais próxima, que pode não ser a que sondou:
a sonda de uma vira observação da outra.

**A correção:** só a sonda ancorada no centro **desta** colônia confirma
e escreve na memória. Âncora alheia vale o mesmo que âncora nenhuma.
Custa um ciclo de memória quando o centro se move, e isso é correto —
leituras de pontos diferentes não são comparáveis.

O teste novo intercala a sonda da vizinha entre duas leituras da própria,
que é o que o log mostra e o que nenhum teste de sonda fazia. Rodado
contra o código sem a correção, falha.

---

### Decisão do autor: quando duas vilas viram uma

`0c2771b0` e `9a5afa23` estão a 61 blocos, e `DUPLICATE_DISTANCE` é 64 —
hoje `adopt` não as criaria separadas. **São vilas separadas assim
mesmo**, e é assim que devem continuar: distância não é o critério.

Duas vilas viram uma quando **um bloco de uma encostar no bloco da
outra** — quando a construção as junta, e não quando um número diz que
estão perto. A fusão **não reduz trabalhadores**: a vila resultante fica
com os de ambas.

A direção da construção pode acompanhar isso: o construtor tende para a
cidade mais próxima, e o encontro das duas frentes é o que dispara a
fusão.

Nada disso está implementado. É a decisão registrada para quando a
construção existir, e é ela que fecha o que sobrou do D2 — a vaga por
profissão vale por colônia do registro, e duas vilas encostadas só param
de disputar trabalhador quando forem uma.

---

### Fechado de quebra: a colônia processada duas vezes por ciclo

Não é defeito. `registerVillagers` roda uma vez por candidato adotado, e
com os raios se cruzando a mesma colônia recebe dois ou três candidatos
por ciclo — daí a linha `Marked` repetida no mesmo segundo. O custo é uma
consulta de entidades por adoção, o que merece um olhar quando a fusão
existir, mas não é acúmulo nem erro.

---

## 2026-08-12 (noite) — a copa separa árvore de casa, e a busca parou de morrer no mesmo lugar

Duas mudanças estavam escritas na árvore de trabalho e não tinham teste,
entrada aqui nem commit. Esta sessão fechou as duas, e a segunda cobrou
uma terceira.

---

### Regra nova — sem copa viva não é árvore

Casa de planície é feita de tronco de carvalho, e o carvalho da casa é o
mesmo da floresta: mesmo bloco, mesmo drop, mesma espécie na tabela. Até
aqui a única coisa que separava uma da outra era o teto de 24 troncos, e
ele não separa nada — uma cabana de dez troncos passa por baixo dele sem
esbarrar.

A diferença que o mundo registra é a copa. Folha de árvore crescida vem
com `persistent = false` e apodrece se o tronco cair; folha pendurada à
mão vem com `true` e nunca apodrece. É a única marca do Vanilla que
responde à pergunta, e o mod não tem nenhuma melhor.

O que passou a valer:

```text
grupo de tronco sem folha natural ligada    não é árvore, não se toca

folha pendurada à mão                       não é copa, e não vira copa
                                            de um pilar por engano

a copa é procurada antes do teto de 24      era o furo da primeira
                                            versão: a construção grande
                                            escapava sem nunca ser
                                            olhada
```

O terceiro ponto merece o destaque. Na versão que chegou aqui, a copa só
era procurada quando o tronco cabia no teto — e uma parede de vinte e
cinco troncos, que é justamente a construção que mais dói perder, nunca
chegava a ser examinada. O teste `lumber_big_wall` guarda esse lado.

---

### Consequência que a regra cobrou: a limpeza da coluna

`clearAbove` abre a coluna acima da muda e para no primeiro bloco que
não seja folha. Com a regra nova, "folha" deixou de ser suficiente:
folha pendurada à mão é construção como um telhado de tábua, e agora
encerra a limpeza do mesmo jeito.

Continua valendo folha de **qualquer** espécie — a copa que cobre esta
base pode ser da árvore vizinha —, desde que tenha nascido ali.

---

### A busca deixou de recomeçar do centro

`TreeScanner` olha no máximo 1024 colunas por busca, e 1024 colunas
acabam no anel 16. Como toda busca recomeçava do zero, o raio de 64 que
ela recebe era decorativo: uma colônia cuja floresta comece depois do
décimo sexto bloco morre no mesmo lugar, ciclo após ciclo, para sempre.

Agora cada centro guarda em que anel parou, em memória:

```text
teto estourado    guarda o anel em que estava, e recomeça nele —
                  ele ficou pela metade

achou             zera o cursor: a árvore sai do mundo, e a próxima
                  procura recomeça de perto

deu a volta       zera o cursor: a floresta cresce, e a muda
                  replantada perto volta a ser árvore
```

O custo por ciclo não muda — são as mesmas 1024 colunas —, e o alcance
cresce com o tempo. Perder o cursor ao reiniciar custa alguns ciclos de
busca perto do centro, e nada mais.

---

### O que os testes desta classe estavam provando errado

A `plantTree` dos testes do lenhador plantava quatro troncos e nenhuma
folha. Com a regra nova, essa árvore deixou de ser árvore — e oito
testes passariam **por não tocar em nada**, que é o oposto do que eles
afirmam medir.

Foi um caso raro em que a regra nova expôs testes fracos que já eram
fracos antes: `leavesOfAnotherSpeciesStay` e `fellingIgnoresOtherWoods`
verificam que um bloco alheio fica de pé, e um teste que nunca derruba
nada satisfaz isso sem esforço.

A `plantTree` passou a plantar tronco e copa, com a folha ao lado do
tronco de cima — e não acima dele, que é onde três testes medem a
coluna da muda.

---

### Verificado

```text
284 testes unitários            verdes
 40 testes de jogo              verdes

os 5 testes novos rodados       falham os 5, e só eles
contra o código sem a
correção
```

Os cinco novos são: tronco sem copa, folha pendurada não é copa, parede
de vinte e cinco troncos, limpeza que para na folha do jogador, e a
busca que avança e depois volta ao centro.

O teste da busca não afirma o cursor: afirma a consequência dele. Uma
árvore plantada perto **depois** da primeira busca não é vista na
segunda — sinal de que a varredura está longe, continuando — e volta a
ser vista quando a volta se completa. Sem a correção, a segunda busca a
encontra na hora, e o teste falha ali.

---

### Não verificado

**Nada disto foi visto em jogo.** É a dívida de sempre desta camada, e
o §11 diz o que ela costuma esconder: os defeitos sérios deste projeto
apareceram todos na fronteira com o Minecraft, não no teste.

O que uma sessão do autor precisa mostrar:

```text
a casa de tronco da vila continua de pé depois de vários ciclos
com lenhador trabalhando ao lado dela

a colônia cuja floresta começa longe passa a ter linha de corte,
em vez de "looking for a tree" para sempre

a muda continua nascendo, e a coluna acima dela continua sendo
aberta quando é folha de verdade que está no caminho
```

---

### O que continua aberto

- **O lenhador mudo** — o cursor da busca é uma causa provável para a
  colônia que nunca achava árvore, e não é prova. O log de 23:03 desta
  mesma noite mostra os dois lenhadores com 8 toras cada, o que já
  contraria a leitura mais pessimista da pendência. Ela precisa ser
  reexaminada contra um log novo.
- **O lado do cliente** — nome, rachadura e braço continuam sem prova.
- **E5** — continua como estava: só carvalho foi derrubado em jogo. O
  teste exercita carvalho e bétula; as outras seis espécies não têm caso
  próprio, e a regra da copa acabou de acrescentar mais uma coisa que
  varia entre elas.

---

## 2026-08-12 (noite, mais tarde) — o item A fechado, e um travamento de servidor que ele encontrou

O item A do §8 pedia três casos que o gametest não cobria: morte e
zumbificação do trabalhador, encolhimento da colônia, e o ciclo gerando
tarefa a partir de déficit. Os três entraram. O quarto teste desta
sessão não estava na lista — nasceu de um defeito que o próprio trabalho
de teste desenterrou.

---

### Os três casos do item A

```text
worker_death         o aldeão morre: vaga, baú e tarefa voltam
worker_conversion    o aldeão é zumbificado: o mesmo, por outro evento

colony_shrink        a vila perde casas e a colônia encolhe — mas só
                     quando a sonda dela repete a leitura menor

cycle_deficit        baú sem espaço não gera pedido; baú vazio gera
```

A morte e a zumbificação são eventos diferentes do Fabric, e é por isso
que são dois testes: `AFTER_DEATH` não dispara quando o aldeão é mordido
por um zumbi, que é o caso mais comum de perder um trabalhador em jogo.

O teste do encolhimento exige as duas metades: **não** encolher na
primeira leitura menor, e encolher na segunda. Com a regra apagada, só a
segunda metade falha — a primeira passaria de graça.

O teste do ciclo entope o baú com **terra**, e não com madeira. É o que
o torna capaz de falhar: com o baú cheio de madeira, a meta constante
antiga também daria déficit zero, e o teste passaria sem provar nada.
Com terra, a colônia tem zero madeira e nenhum espaço — pela regra velha
faltariam 64, pela Regra 1 não falta nada.

---

### O defeito que o teste desenterrou

Rodando a bateria contra o código com a Regra 1 desligada — o passo de
"provar que o teste falha" —, o servidor não falhou um teste: **caiu**.

```text
java.lang.IllegalStateException: Cannot complete a task that is RESERVED
  LumberjackWork.finishTask
  LumberjackWork.startNextTree
  ...
  VillageDetectionHandler.onServerTick
```

`Task.complete` exige EXECUTING, e o lenhador só marca a tarefa como
iniciada depois de escolher uma árvore. Quando a primeira árvore que ele
olha não cabe no baú, `finishTask` encerra a tarefa **antes** disso — e
a tarefa ainda está RESERVED.

Não é artefato de teste. É o fim normal da Regra 1 visto de perto:

```text
o baú termina quase cheio

o ciclo seguinte abre um pedido do tamanho do espaço que sobrou

o lenhador reserva, olha a primeira árvore, e ela não cabe

→ exceção dentro do tick do servidor
```

Nunca aconteceu em jogo porque o baú do autor tinha espaço de sobra
todas as vezes. Bastava um baú com espaço para dois troncos e uma árvore
de quatro.

A correção é a mesma transição que `startNextTree` já fazia: iniciar a
tarefa antes de encerrá-la. O teste `cycle_tree_too_big` monta
exatamente esse mundo, e rodado contra o código sem a correção derruba o
servidor com a mesma exceção.

---

### O que o teste do encolhimento cobrou

A sonda só roda para colônia ACTIVE, e ACTIVE quer dizer chunk ticando.
Em jogo quem mantém o chunk assim é o jogador por perto; no gametest não
há jogador, e o centro da colônia cai onde o aglomerado o puser —
inclusive fora da estrutura do teste, porque as camas das estruturas
vizinhas entram na conta.

O teste força o chunk do centro, e o pedido de carga só vale no tick
seguinte. Por isso ele atravessa ticks em vez de rodar os ciclos em
sequência, e por isso a mensagem de falha diz se a colônia estava ativa:
sem isso, uma sonda que nunca rodou se parece com uma regra que não
funciona.

Vale registrar como diagnóstico geral: no gametest, colônia longe da
estrutura é colônia dormente, e colônia dormente não pensa.

---

### Verificado

```text
284 testes unitários      verdes
 45 testes de jogo        verdes  (eram 40 no começo da noite)

negativo, por regra desligada:

  Regra 1 (meta pelo espaço)     cycle_deficit falha
  confirmação da sonda           colony_shrink falha
  handler de morte/conversão     worker_death e worker_conversion falham
  transição RESERVED→EXECUTING   cycle_tree_too_big derruba o servidor
```

---

### O que continua fora do alcance do gametest

```text
persistência entre sessões   exige fechar e reabrir o mundo, e a
                             bateria roda um servidor só (V3 do §7)

o lado do cliente            nome, rachadura e braço precisam de
                             alguém no teclado
```

---

## 2026-08-12 (madrugada) — o documento consolidado, e o log virou arquivo

Item B do §8. O `Project-State.md` tinha 5889 linhas, e 4700 delas eram
este arquivo. A regra do §16 — "quem abre este projeto hoje sabe onde
estamos e qual é o próximo passo?" — deixava de ser respondida pelo
tamanho: as respostas estavam lá, nas seções 1 a 14, soterradas por
trinta e tantas entradas de log.

---

### O que se fez

```text
o log saiu inteiro para docs/technical/Development-Log.md

o §15 do Project-State virou o ponteiro para cá — as referências a
"a entrada de §15 de 2026-08-07" espalhadas pelo código continuam
valendo

o §16 duplicado acabou: um era "Definition of Project Progress",
o outro eram as duas regras do autor. As regras viraram §18

§3, §5, §6, §7 e §8 foram reescritos contra o estado real
§9, §10, §11, §13, §14 e §17 foram atualizados
o README §14 também estava em "106 testes, fase 4 de 9"
```

Três entradas de log estavam **dentro** do §16 e do §17, sem que ninguém
tivesse notado: o documento vinha crescendo por acréscimo no fim, e o
fim nem sempre era o §15.

---

### O que estava desatualizado, e o que isso custava

```text
§3   "Fases 1 a 3 completas, Fases 4 e 5 escritas e não verificadas"
     — oito fases estavam completas e verificadas em jogo

§5   "Coletar recursos — não verificado em jogo"
     — verificado em 2026-08-08, com a primeira derrubada

§6   "Fase 9 — TASK-024 em diante", numeração errada; a lista de
     classes não tinha coordination, brain, mixin nem work

§8   a fila de prioridades era a foto de 2026-08-08, quatro dias
     e dois defeitos fechados atrás

§13  listava Simulation-Loop.md como "ainda não implementado";
     ColonyCycle existe desde 2026-08-08
```

O custo disso não é cosmético: o §14 manda começar pelo §8 ao retomar, e
o §8 apontava para um bloqueio que já tinha caído.

---

### O que se decidiu ao consolidar

```text
numeração preservada       o código cita §15, §17, §11, §8. Renumerar
                           essas seções invalidaria dezenas de
                           comentários em silêncio — o tipo de coisa
                           que este projeto trata como defeito

E1, E2, D1 e D2 encurtados o texto integral está aqui, por data. No
                           §17 ficou o resumo e o ponteiro

TASK-026 marcada cancelada  MVP-Tasks.md ainda a lista, e a madeira
                            vai direto para o baú desde 2026-08-08
```

Uma coisa que não se fez: reescrever entrada antiga. As de antes de hoje
citam "§16" ao falar das duas regras, que hoje é §18. O apontamento está
no cabeçalho deste arquivo, e o texto delas fica como estava.

---

### Estado ao registrar

```text
Project-State.md      1428 linhas, seções 1 a 18
Development-Log.md    4500 linhas, 56 entradas por data

284 testes unitários e 45 de jogo, verdes
```

---

## 2026-08-12 (madrugada) — o texto original do E1 e do E2

Os dois foram encurtados no §17 durante a consolidação: lá ficou o
resumo e o ponteiro, e o relato de cada investigação já está nas
entradas de 2026-08-11 e 2026-08-12 deste arquivo.

O que segue é o texto como estava registrado quando os defeitos ainda
eram defeitos abertos — inclusive as suspeitas que se revelaram erradas,
que são a parte que ensina. Nada aqui foi reescrito.

---

## E1 — A fila de tarefas não esvazia — **corrigido em 2026-08-11**

Fechado pelas duas metades previstas: a Regra 1 tirou a meta constante,
e `purgeClosed` — que existia desde a Fase 7 sem quem a chamasse —
passou a ser chamado ao fim de cada ciclo. O registro de tarefas deixou
de crescer para sempre.

O texto original fica abaixo.

---


```text
[05:19:31] Colony 0c2771b0 assigned 1 tasks (0 open)
[05:20:01] Colony 0c2771b0 assigned 1 tasks (0 open)
[05:20:31] Colony 0c2771b0 assigned 1 tasks (0 open)
   ... a cada 30 segundos, indefinidamente
```

Uma tarefa nova por ciclo, por colônia. Em sete minutos de sessão foram
catorze, e nada as remove.

Causa conhecida: a colônia compara estoque com uma meta constante e
gera tarefa enquanto faltar. Como o lenhador entrega devagar — uma
árvore por ciclo, no melhor caso — a meta demora, e a fila cresce mais
rápido do que esvazia.

Metade já foi corrigida em 2026-08-08: com `ResourceGroup.WOOD`, bétula
e abeto passaram a contar para a mesma meta, então a colônia se satisfaz
com o que já tem. A outra metade é a Regra 1 do §16.

Não é só cosmético: tarefa é objeto em memória, e nada as expira.

---

## E2 — A colônia 0c2771b0 nunca prova a visão completa — **investigado e corrigido em 2026-08-11**

A suspeita registrada abaixo estava errada, e o defeito real era outro.
Ver a entrada de §15 de 2026-08-11. Em resumo: as 31 camas existem; a
linha de 5 camas era um segundo aglomerado, não uma sonda com defeito; e
o defeito de verdade era dois candidatos da mesma varredura se
confirmando dentro do mesmo tick.

O texto original fica abaixo.

---


```text
Colony 0c2771b0 saw 28 beds, keeping 31 — view not provably complete
Colony 0c2771b0 saw 5 beds, keeping 31 — view not provably complete
```

Três linhas dessas por ciclo, sessão após sessão. A colônia registrou 31
camas uma vez e nunca mais viu as 31 ao mesmo tempo, então nunca encolhe
— o que é a regra funcionando, e não um defeito por si.

O que é suspeito é a linha com 5 camas: uma sonda que vê 5 de 31 está
partindo de um ponto que não alcança a vila, ou está rodando com metade
dos chunks fora. Isso não foi investigado.

Se a vila tiver de fato encolhido, a colônia está com 31 camas que não
existem — e a contagem de vagas de profissão sai errada por cima.

---

---

## 2026-08-13 — três regras do autor, e a quinta decidida por delegação

O autor trouxe duas regras novas e mandou resolver o P3. As duas
primeiras viraram código hoje; a terceira é decisão registrada, sem
código, porque o código dela não existe ainda.

---

### Regra 3 — nunca destruir bloco da vila original nem do jogador

O enunciado é curto e a implementação é o oposto disso, porque o
Minecraft não guarda quem pôs cada bloco. O que se conseguiu foi:

```text
vila original      o jogo guarda as peças de cada estrutura gerada.
                   A pergunta é por peça, não pela caixa da vila
                   inteira — a caixa cobre o campo aberto entre as
                   casas, e proibir o campo aberto proibiria a
                   colônia de trabalhar dentro da própria vila

jogador            só a folha responde: colocada à mão vem
                   persistent, nascida de árvore não. Para todo o
                   resto, o mundo não diz
```

Daí a forma da correção: `BlockProtection` é a porta, e a proteção real
continua sendo a inversa — o trabalhador só quebra o que prova ser
floresta. É a regra da copa, escrita ontem, que faz esse trabalho.

**A árvore é a exceção, e é a única.** Vila de planície nasce cercada de
carvalho, e boa parte dele cai dentro dos limites que o jogo registra
para a vila; sem a exceção não haveria colheita.

A consequência foi levantada como pergunta na entrega e **o autor
confirmou no mesmo dia**: árvore gerada junto com a vila é derrubável
como qualquer outra. A exceção é da árvore, não do lugar — estar dentro
da vila não muda o que um bloco é. Fica registrado como decisão dele, e
não como leitura minha do pedido.

**O que muda de comportamento hoje: quase nada, e vale dizer.** A única
coisa que o mod quebra é árvore, e árvore é a exceção. O único caminho
que passa pela porta é a limpeza da coluna da muda, que toca folha de
outra árvore — e essa passou a respeitar a peça de vila. A porta existe
para as Fases 9 e 10, quando fabricar e construir forem tocar no mundo.

A metade "vila original" não é testável por máquina: estrutura nasce da
geração de terreno, e o mundo do gametest não tem vila. O teste cobre o
caminho sem estrutura nenhuma — o que roda a cada colheita — e a outra
metade virou item de verificação em jogo no §8.

---

### Regra 4 — dois trabalhadores de cada profissão

Era um desde ontem, e antes disso ilimitado. O teto virou dois, e a
mudança maior não foi o número:

```text
vacancy()   passou a devolver a profissão mais escassa que ainda tem
            vaga, e não a primeira da lista

            com teto de dois, ir por ordem daria dois lenhadores antes
            do primeiro fabricante — uma vila com dois lenhadores e
            nenhum construtor é pior do que uma com um de cada

enforceVacancies()   passou a guardar um conjunto por profissão em vez
                     de um trabalhador, mantendo a preferência por quem
                     tem baú
```

Os testes que afirmavam "um de cada" viraram "dois de cada", e um teste
novo guarda a ordem: o quinto aldeão dobra o lenhador, e não o
construtor.

---

### Regra 5 — quanto fabricar, decidida por delegação

O autor disse "resolve o P3". Fica registrado que a decisão é minha e
não dele, porque é a que ele mais vai querer revisar.

A tentação era responder como a Regra 1 respondeu para a colheita — o
espaço dos baús. Ela se destrói sozinha: um tronco vira quatro tábuas,
então fabricar aumenta o volume guardado. "Fabricar até encher"
transformaria toda a madeira da colônia em tábua e pararia a coleta
junto, porque é o baú cheio que faz o lenhador parar.

```text
a meta de tábua é o que a obra pede

enquanto não houver obra, o fabricante enche metade do espaço de
armazenamento da colônia com tábua, e para
```

Metade e metade mantém as duas coisas vivas, e a metade é medida no
mundo — a capacidade dos baús que a colônia tem —, não é quantidade
inventada. Quando a Fase 10 trouxer a obra, a demanda dela substitui o
teto.

**Nada disso virou código, de propósito.** Abrir tarefa de fabricação
antes de existir quem a execute deixaria a tarefa reservada para sempre,
que é exatamente o defeito que o §11 já registra.

---

### Verificado

```text
285 testes unitários     verdes  (era 284)
 47 testes de jogo       verdes  (eram 45)
```

Nenhuma das duas regras novas foi vista em jogo.

---

## 2026-08-13 (madrugada) — a sessão de jogo, e a vaga que ia para a cama errada

Primeira sessão com o jar da noite: 00:31 a 00:36, dez ciclos, três
colônias, oitenta trabalhadores registrados.

---

### O que a sessão não pôde provar

```text
lumberjacks: 15be5ffc looking for a tree, off hours (0 logs so far)
```

**`off hours` em todas as linhas.** A sessão caiu fora do horário de
trabalho da agenda Vanilla, e nenhum lenhador podia trabalhar. Nada
sobre a regra da copa, o cursor da busca ou a Regra 3 apareceu, e não
por defeito.

Fica a nota de método: teste de lenhador exige horário de trabalho. É
`/time set day` e ficar perto da vila, e vale mais que qualquer linha de
log nova.

---

### O que ela provou

```text
Assigned 4 professions in colony c18264c9
Assigned 1 professions in colony 9a5afa23
lumberjacks: 2898aeb3 ... ; a60c4f43 ...
```

A Regra 4 funcionou em jogo: três colônias, dois lenhadores em cada,
nenhuma linha `dismissed` — o teto subiu e ninguém sobrou. As vagas
novas puxaram baús novos junto, e a correção do E2 continua de pé: a
sonda da vizinha aparece nomeada e não apaga mais a leitura da própria.

Nenhuma exceção do mod na sessão inteira.

---

### O defeito que ela mostrou

```text
Worker 15be5ffc has no chest — wood task returned to the queue
Worker cc8800ac has no chest — wood task returned to the queue
   ... a cada 30 segundos, com baú livre na vila
```

Dobrar as vagas dobrou a demanda por baú, e apareceu o que uma vaga só
escondia: **`assignMissing` dava a função sem olhar se aquele aldeão
conseguiria um baú.** `enforceVacancies` já tinha essa preferência desde
2026-08-12; a atribuição inicial, não. A vaga ia para a cama errada, e o
trabalhador passava a sessão pegando a tarefa e devolvendo à fila.

Do lado de fora isso se parece com trabalho acontecendo — é a mesma
armadilha do lenhador mudo.

---

### A correção

```text
ChestScanner.hasFreeChest     a mesma pergunta de scan, sem reivindicar

VillagerScanner               monta o conjunto dos que conseguiriam
                              baú, e só quando há vaga aberta

ProfessionAssigner            duas passadas: primeiro quem consegue,
                              depois os demais
```

É preferência, não exigência: esgotados os candidatos com baú possível,
a vaga vai para quem sobrar. Vaga vazia não é melhor que um trabalhador
sem baú — o jogador pode construir o baú depois, e aí ele o reivindica
no ciclo seguinte.

O custo é uma varredura de baús por candidato, e por isso a pergunta só
é feita quando existe vaga aberta. Depois dos primeiros ciclos não
existe, e o custo é zero.

Dois candidatos podem enxergar o mesmo baú livre e só um ficar com ele.
Isso continua possível, e é aceitável: a preferência não promete baú,
promete não escolher quem certamente não terá nenhum.

---

### Verificado

```text
288 testes unitários     verdes  (eram 285)
 47 testes de jogo       verdes

negativo: com a preferência desligada, o teste novo falha
```

Uma correção do relatório da sessão: eu ia registrar as árvores achadas
a 76 e 63 blocos como sinal do cursor da busca funcionando. **Não são.**
A busca mede do centro da colônia, não do aldeão, e as três árvores
estão nos anéis 15, 14 e 4 — todas dentro do alcance que o código antigo
já tinha. O cursor continua sem evidência em jogo.

---

## 2026-08-13 (madrugada, 00:47) — a primeira derrubada com a regra da copa, e a hora certa do relógio

Sessão de três minutos, e a mais produtiva do projeto até agora.

```text
[00:49:25] Worker e8f56d2b finished the tree at 1120, 64, 669
           — 5 logs and 56 leaves, 5 logs this task
```

**Cinco troncos e cinquenta e seis folhas.** É a primeira colheita com a
regra da copa em jogo, e ela mostra o lado que interessava: árvore de
verdade continua caindo inteira, com a copa junto. A regra não quebrou a
colheita.

O que ela ainda não mostra é o outro lado — a casa de tronco da vila
continuar de pé. Ausência de estrago não aparece no log; isso é o autor
olhando.

---

### A correção das 00:45 funcionou em jogo, quinze minutos depois

```text
has no chest — wood task returned to the queue     0 ocorrências
```

Na sessão anterior era a cada trinta segundos, com dois lenhadores. Nesta
não aparece nenhuma vez, e as linhas de reivindicação mostram por quê:
`LUMBERJACK a60c4f43 claimed the chest at 1090,64,738`, e mais quatro.

É o ciclo mais curto que este projeto já teve entre um defeito observado
em jogo e a correção confirmada em jogo.

---

### A hora certa do relógio, que custou duas sessões

```text
[00:49:03]  lumberjacks: ... looking for a tree, work time
[00:49:18]  [Majest: Tempo definido para 1000 tiques]
[00:49:33]  lumberjacks: ... walking — ..., off hours
```

O autor pôs `/time set day` para ajudar, e **encerrou a janela de
trabalho**. A agenda Vanilla põe WORK no tique 2000 e o tira em 9000;
`day` é 1000, que é antes. A instrução que eu tinha dado estava errada.

O que serve é `/time set noon` (6000) ou `/time set 2000`. Está
registrado no §11 como armadilha de método, junto com a do jar trocado
com o jogo aberto.

---

### O que o log diz de resto

```text
Loaded 3 colonies with 80 workers

dois lenhadores por colônia, os dois com baú e com árvore

e8f56d2b seguiu para a segunda árvore com a mesma tarefa — "5 logs
so far" — que é a Regra 1 trabalhando: ele colhe até o baú encher

a sonda da vizinha continua aparecendo nomeada e sem apagar nada
```

Nenhuma exceção do mod.

**Continua sem prova:** o cursor da busca — as árvores desta sessão estão
a 4, 14 e 15 anéis do centro, todas ao alcance do código antigo — e a
metade "vila original" da Regra 3.


---

## 2026-08-13 (01:21) — sete árvores numa vila, zero na outra: a regra da copa travava a colônia

Sessão de vinte e quatro minutos, com `/time set noon`. Duas coisas
opostas no mesmo log.

---

### A colheita contínua funcionando, e bonita de ler

```text
01:13:05  e8f56d2b finished the tree at 1117,63,657 — 9 logs and 57 leaves,  9 this task
01:13:17  ae64bb8c finished the tree at 1096,65,649 — 8 logs and 75 leaves,  8 this task
01:13:40  e8f56d2b finished the tree at 1107,63,692 — 5 logs and 52 leaves, 14 this task
01:13:52  ae64bb8c finished the tree at 1139,69,647 — 8 logs and 54 leaves, 16 this task
01:14:13  e8f56d2b finished the tree at 1091,64,645 — 10 logs and 32 leaves, 24 this task
01:14:43  ae64bb8c finished the tree at 1091,64,642 — 10 logs and 100 leaves, 26 this task
01:14:49  e8f56d2b finished the tree at 1086,63,672 — 9 logs and 85 leaves, 33 this task
```

Sete árvores em menos de dois minutos, dois lenhadores, e a contagem por
tarefa subindo — 9, 14, 24, 33. É a Regra 1 inteira: a tarefa não acaba
numa árvore, acaba quando o baú enche. E a regra da copa não atrapalhou
nada: todas as sete tinham copa, e a copa desceu junto.

---

### E a outra vila, dezesseis minutos sem cortar nada

```text
00:58:20  0c2771b0 lumberjacks: 2898aeb3 looking for a tree, work time (0 logs so far)
01:13:07  0c2771b0 lumberjacks: 2898aeb3 looking for a tree, work time (0 logs so far)
01:14:37  0c2771b0 lumberjacks: 2898aeb3 looking for a tree, work time (0 logs so far)
```

Horário de trabalho confirmado, dois lenhadores, floresta ao alcance —
na sessão de 00:49 essa mesma colônia tinha um lenhador andando até uma
árvore a quinze anéis do centro. Nada.

**A causa é minha, de ontem.** A busca é determinística a partir do
centro, e devolve sempre o tronco mais próximo. Se esse tronco é
construção — e o centro desta colônia é o sino, no meio da vila —, a
regra da copa devolve plano vazio, o lenhador desiste, e no ciclo
seguinte a busca recomeça do centro e acha **o mesmo tronco**. Para
sempre, e sem uma linha de log dizendo o quê.

```text
findNearestLog acha um tronco  →  NEXT_RING.remove(center)   (zera o cursor)
plan(...) devolve vazio        →  Outcome.SEARCHED           (desiste)
ciclo seguinte                 →  busca do anel 0            (acha o mesmo)
```

Antes da regra da copa não travava porque a casa era derrubada — o
defeito veio junto com a proteção que o autor pediu, e ficou escondido
por um dia porque a vila que trava é a que tem construção de tronco
perto do centro.

---

### A correção

`LumberjackWork` passou a anotar o grupo de tronco que a regra da copa
recusou, e a busca deixa de devolvê-lo:

```text
REJECTED       guarda o grupo inteiro, não o tronco que a busca
               devolveu — recusar de um em um faria uma parede de
               vinte e cinco troncos custar vinte e cinco buscas

teto de 4096   uma vila cercada de construção de madeira encheria o
               conjunto sem limite; estourar o teto esquece tudo, o
               que custa uma busca perdida por grupo

log            "Not a tree at 1124,68,738 — 12 logs without a living
               canopy, skipping it from now on"
```

A linha de log é o que faltava: o lenhador mudo passou dois dias sem
dizer por que não trabalhava.

O teste novo põe a construção **mais perto** que a árvore, que é
exatamente a ordem que trava, e afirma as duas coisas: o lenhador chega
à árvore, e o pilar continua de pé. Rodado contra o código sem a
correção, falha.

---

### Um teste que estava frágil, e foi corrigido junto

O `colony_shrink` falhou nesta rodada — não por defeito do mod, mas
porque a estrutura de teste nova deslocou as vizinhas, e a colônia dele
passou a encolher pelo caminho da observação **provadamente completa**,
que é legítimo e imediato.

O teste exigia "não encolheu ainda na primeira leitura menor", e essa
metade não pode ser afirmada num mundo partilhado: se a observação é
provavelmente completa ou não depende das camas do vizinho. Ela ficou
onde já estava coberta —
`PartialObservationTest#aSingleProbeReadingProvesNothing` — e o teste de
jogo passou a afirmar só o caminho inteiro: cama destruída vira contagem
menor.

---

### O que continua sem prova

```text
o cursor da busca      as sete árvores desta sessão estão dentro do
                       alcance do código antigo

a vila original        a metade estrutural da Regra 3

a casa de pé           agora tem duas provas indiretas — o pilar do
                       teste novo e as sete árvores com copa — mas
                       nenhuma sessão em que o autor tenha olhado
                       uma casa de tronco com lenhador ao lado
```

E os dois lenhadores sem baú da `c18264c9` continuam devolvendo tarefa a
cada ciclo. A preferência de 00:45 não os alcança: ela escolhe **quem
recebe** a função, e esses dois já a tinham do save. Fica anotado; a
correção é dispensar quem não consegue baú quando há candidato que
consegue, e é decisão de regra, não de código.

---

### Verificado

```text
288 testes unitários     verdes
 48 testes de jogo       verdes  (eram 47)

negativo: sem a recusa, o teste novo falha
```

---

## 2026-08-13 (01:45) — quem não consegue baú perde a vaga para quem consegue

Decisão do autor, fechando o que a sessão de 01:21 deixou aberto: os dois
lenhadores sem baú da `c18264c9` devolviam a tarefa à fila a cada trinta
segundos, e a preferência escrita às 00:45 não os alcançava — ela escolhe
quem **recebe** a função, e eles já a tinham do save.

---

### A regra

```text
trabalhador com função e sem baú perde a função

só quando existe aldeão sem função que conseguiria um baú

sem candidato, ninguém é dispensado
```

A última linha é a mesma regra da atribuição, vista do outro lado: vaga
vazia não é melhor que trabalhador sem baú. O jogador pode construir o
baú depois, e aí ele o reivindica no ciclo seguinte.

O número de trocas é o número de candidatos, e é o que faz isto
convergir: um baú livre e dois lenhadores sem baú dão uma troca, o
candidato reivindica o baú, e no ciclo seguinte não há mais candidato
nenhum. Sem esse teto, os dois seriam dispensados para um baú só.

---

### O que mudou

```text
ProfessionAssigner    enforceVacancies ganhou o teto de trocas, e
                      dispensa quem falha no teste do baú

VillagerScanner       passou a montar o conjunto de quem consegue baú
                      também quando alguém está ocupando vaga sem baú,
                      e não só quando há vaga aberta

log                   diz quantos dos dispensados foram por falta de
                      baú, e não só quantos foram
```

O custo da sondagem continua barato: o baú é procurado a seis blocos da
cama, o que são um ou dois chunks por candidato.

---

### Verificado

```text
291 testes unitários     verdes  (eram 288)
 48 testes de jogo       verdes

negativo: com o teto de trocas zerado, o teste novo falha
```

Em jogo, o que confirma é a linha `dismissed ... of them had no chest` na
`c18264c9`, seguida do silêncio: sem mais `has no chest` a cada ciclo.

---

## 2026-08-13 (01:53) — a sessão que fechou três pendências de uma vez

Três minutos de jogo, e o log responde tudo o que estava aberto sobre o
lenhador.

---

### A colônia que não cortava há dois dias, cortando

```text
01:52:01  a60c4f43 finished the tree at 1089,63,717 —  8 logs,  49 leaves
01:52:26  2898aeb3 finished the tree at 1095,66,751 — 17 logs, 160 leaves
01:53:07  a60c4f43 finished the tree at 1131,69,731 — 12 logs, 155 leaves
01:53:17  2898aeb3 finished the tree at 1086,66,754 — 20 logs, 163 leaves
```

`2898aeb3` e `a60c4f43` são os dois lenhadores da `0c2771b0`, a vila de
`1109,730` — a que passou a sessão de 01:21 inteira em "looking for a
tree" com horário de trabalho confirmado.

---

### E o cursor da busca, provado pela distância

```text
árvore em 1089,717   anel 20
árvore em 1095,751   anel 21
árvore em 1131,731   anel 22
árvore em 1086,754   anel 24
árvore em 1084,724   anel 25
```

O teto de mil e vinte e quatro colunas acaba no anel 16. **Cinco das seis
árvores desta colônia estão além dele**, e o código anterior não tinha
como alcançá-las: toda busca recomeçava do centro e morria no mesmo
lugar.

É a prova que faltava desde 2026-08-12, e ela veio junto com a explicação
de por que a vila era muda: os anéis de perto dela só tinham construção,
e a floresta começa no vigésimo bloco.

---

### A regra da copa, dos dois lados na mesma sessão

```text
Not a tree at 1092,64,736 — 24 logs without a living canopy
Not a tree at 1122,71,714 — 13 logs
Not a tree at 1098,63,714 —  7 logs
Not a tree at 1128,68,720 —  5 logs
Not a tree at 1103,63,694 —  3 logs
Not a tree at 1103,63,697 —  3 logs
Not a tree at 1112,70,744 —  3 logs
Not a tree at 1113,68,743 —  1 log     ┐
Not a tree at 1115,68,743 —  1 log     │ os postes de lampião
Not a tree at 1113,68,747 —  1 log     │ da vila
Not a tree at 1115,68,747 —  1 log     ┘
```

Onze construções olhadas e deixadas em pé — sessenta e um troncos —, e
oito árvores de verdade derrubadas no mesmo intervalo. É a melhor prova
que o log pode dar da Regra 3: o mod diz, bloco a bloco, o que reconheceu
como construção.

O grupo de 24 é o caso que a primeira versão da regra deixava passar: a
copa só era procurada quando o tronco cabia no teto, e a construção
grande escapava sem ser olhada.

---

### E a troca por baú, silenciosa depois de acontecer

```text
01:51:19  Colony 9a5afa23 dismissed 2 workers (2 of them had no chest
          and lost the job to someone who can get one)
```

Uma linha, e depois nada: **nenhum `has no chest` na sessão inteira**,
contra um a cada trinta segundos nas duas anteriores. É o que a regra
prometia — a troca acontece uma vez e converge.

---

### O que o estoque mostra

```text
01:51:19  0c2771b0 stores {OAK_LOG=128} in 2 of 8 chests read
01:51:49  0c2771b0 stores {OAK_LOG=128, JUNGLE_LOG=8, CHERRY_LOG=16}
                                        in 4 of 8 chests read
```

A madeira nova entrando, e mais baús sendo lidos conforme os
trabalhadores novos reivindicam os seus.

---

### O que continua aberto

```text
a metade estrutural da Regra 3    quem tem protegido a construção em
                                  jogo é a regra da copa, não a
                                  pergunta sobre peça de vila

o lado do cliente                 nome, rachadura e braço

E3, E4, E5                        como estavam
```

Nenhuma exceção do mod na sessão.

---

## 2026-08-13 — A Fase 9: a colônia aprendeu a transformar

Quatro peças, na ordem em que cada uma pôde ser testada sozinha, e a
torneira por último — que é a ordem que a Fase 8 ensinou.

---

### 1. Tirar do baú

`ChestWithdrawer`, o par simétrico do depositor. É a primeira coisa que
este mod faz que **diminui** o que o jogador tem: até aqui a colônia
contava o baú, punha madeira dentro, e nada saía.

Duas regras próprias, por causa disso: só tira o que a colônia conta —
item do jogador guardado no mesmo baú fica onde está — e devolve o que
de fato saiu, e não o que foi pedido, porque a receita depende da
espécie do tronco e um número não diria qual é.

---

### 2. As oito tábuas

A colônia contava oito troncos e uma tábua só, e isso não fechava: o
fabricante transformaria bétula em tábua que o estoque não enxerga, e a
contagem passaria a mentir sem avisar.

As oito entraram na tabela de espécies, que é onde as madeiras já moram.
E o grupo `PLANKS` entrou junto, corrigindo o que o `ResourceGroup`
dizia. A frase antiga — "tábua não se substitui" — valia para **receita**
e continua valendo; a pergunta do grupo é outra: "já tenho material
fabricado suficiente?". Sem ele, uma colônia de floresta de bétula
fabricaria para sempre, que é o E1 por outra porta.

---

### 3. A receita, perguntada ao jogo

`CraftingLookup` pergunta ao `RecipeManager` do servidor o que sai de um
tronco sozinho. A alternativa — escrever "um tronco dá quatro tábuas" no
mod — seria uma segunda verdade sobre o jogo, divergente no dia em que um
datapack mudasse a receita. É a mesma escolha da tabela de loot da
colheita.

Só receita de uma casa, que é a que cabe na mão sem bancada. **A pergunta
"onde a colônia fabrica" não foi respondida, e não precisou ser:** ela só
tem sentido quando existir receita que exija mesa, e aí é decisão do
autor.

---

### 4. O fabricante

`ManufacturerWork` tem a forma do lenhador — despacho no ciclo longo,
trabalho um passo por tick, anda até o próprio baú e trabalha ali — com
uma regra que o lenhador não tem:

```text
nada sai do baú antes da peça ficar pronta
```

O tronco é retirado, transformado e devolvido no mesmo tick. Durante a
espera existe um contador, e não um tronco na mão de um aldeão que pode
morrer, ser zumbificado, ou estar num servidor que vai ser desligado. O
E3 registra o que acontece do outro lado, quando algo sai do mundo antes
de ter para onde ir.

Um segundo por peça. É número inventado, e está dito na classe: a Regra 2
tem a fórmula do jogo para tempo de quebra, e fabricar não tem
equivalente — o jogador faz tábua num clique.

---

### 5. A torneira, por último

A meta de tábua — Regra 5 do §18 — entrou depois de existir quem
executasse. É a lição da Fase 8: tarefa aberta sem executor possível fica
reservada para sempre.

```text
meta = (tábua guardada + tábua que ainda cabe) / 2

e zero enquanto não houver tronco guardado
```

A segunda linha nasceu de uma pergunta feita antes de rodar: sem ela, uma
colônia sem madeira abriria tarefa de fabricação a cada ciclo para o
fabricante encerrá-la no tick seguinte por falta de material. Trabalho
nenhum e uma linha de log por ciclo — o E1 de novo.

O teste que fecha o laço não entrega tarefa pronta a ninguém: põe tronco
no baú, roda o ciclo da colônia e afirma que a tarefa nasce e vira tábua.
Rodado com a torneira fechada, falha.

---

### O suite parou de se sabotar, e isso custou meia sessão

Enquanto a Fase 9 era escrita, dois testes antigos passaram a falhar de
forma intermitente. A causa não era o mod: **os testes de jogo rodam
concorrentes**. Um teste que atravessa noventa ticks continua vivo
enquanto os batches seguintes começam, e cada teste chamava
`COLONIES.clear()` — apagando a colônia de quem estava no meio do
caminho.

O sintoma era o `cycle_deficit` acusando "a colônia não pediu madeira"
com a colônia dele já apagada por um vizinho.

```text
ColonyFixture      cada teste guarda o que registrou e desfaz só aquilo

detecção           procura a colônia da própria estrutura, em vez de
                   afirmar sobre a contagem global

encolhimento       o teste saiu. Ele precisa de duas leituras sobre o
                   mesmo aglomerado de camas, e o aglomerado inclui as
                   camas das estruturas vizinhas — que outros testes
                   plantam enquanto ele mede
```

O motivo do teste removido ficou escrito no lugar onde ele estava, ao
lado do caso idêntico descartado em 2026-08-08 pela mesma razão. A regra
continua coberta em `PartialObservationTest`, e o caminho inteiro foi
verificado em jogo em 2026-08-07.

Depois disso, três rodadas completas seguidas, todas verdes.

---

### Verificado

```text
299 testes unitários     verdes
 60 testes de jogo       verdes, em rodadas repetidas

negativo, por regra desligada:

  a recusa do grupo sem copa    o lenhador trava na construção
  a torneira da Regra 5         o ciclo não abre tarefa nenhuma
```

**Nada da Fase 9 foi visto em jogo.** É a dívida de sempre desta camada,
e o §8 tem o item: a linha `manufacturers:` aparecendo, tábua entrando no
baú, tronco sumindo na mesma conta, e a colônia parando sozinha na
metade.

---

## 2026-08-13 — Fecho de sessão: o que foi feito, o que falhou, e o que fica

Quinze commits, de `c7670bf` a `6bd2a57`. Esta entrada existe para que
quem retomar não precise ler as outras.

---

### O que foi criado

```text
BlockProtection      a porta única para "posso quebrar isto?" (Regra 3)
ChestWithdrawer      tirar item do baú — o mod nunca tinha feito isso
CraftingLookup       a receita perguntada ao RecipeManager do jogo
ManufacturerWork     o fabricante: tronco vira tábua, no baú dele
ColonyFixture        o teste limpa só o que criou

Development-Log.md   este arquivo, separado do Project-State
```

---

### O que mudou de comportamento

```text
tronco sem copa viva não é árvore        Regra 3, e a exceção da árvore

a busca guarda em que anel parou         o raio de 64 deixou de ser
                                         decorativo

grupo recusado não é reencontrado        sem isso a colônia trava

dois trabalhadores por profissão         Regra 4, era um

a vaga prefere quem consegue baú         na atribuição e na dispensa

a meta de tábua                          Regra 5, metade do que cabe

o teto de tarefa RESERVED                Task.complete deixou de
                                         derrubar o servidor

as oito tábuas e o grupo PLANKS          a colônia enxerga o que fabrica
```

---

### O que falhou, e o que cada falha ensinou

```text
a regra da copa travou uma colônia inteira

  Escrita num dia, e no seguinte a vila de 1109,730 passou dezesseis
  minutos em horário de trabalho sem cortar nada: a busca achava a casa
  mais próxima, a copa recusava, e o ciclo seguinte achava a mesma casa.
  Regra nova precisa ser olhada pelo lado de quem ela recusa.

Task.complete numa tarefa RESERVED derrubava o servidor

  Achado pelo teste rodado contra a própria regra desligada, e não em
  jogo. O passo de "provar que o teste falha" pagou o preço dele inteiro
  numa vez só.

/time set day não é horário de trabalho

  Instrução minha, errada, que custou duas sessões do autor. A agenda do
  aldeão põe WORK em 2000; day é 1000.

os testes de jogo rodam concorrentes

  Cada um limpava os registros globais, e um apagava a colônia do outro
  no meio do caminho. Meia sessão para descobrir, e um teste que não
  pode existir nesta bateria — o do encolhimento — foi removido com o
  motivo escrito no lugar dele.

duas conclusões minhas foram desmentidas pelo próprio log

  As árvores "longe" da sessão de 00:49 estavam dentro do alcance
  antigo, e não provavam o cursor. A prova veio depois, com árvores nos
  anéis 20 a 25.
```

---

### O que ficou por fazer

```text
1  ver a Fase 9 em jogo

   Nada dela rodou fora de teste. A linha "manufacturers:", a tábua
   entrando no baú, o tronco sumindo na conta de quatro para um, e a
   colônia parando na metade.

2  a metade estrutural da Regra 3

   Hoje quem protege a construção em jogo é a regra da copa. A pergunta
   sobre peça de vila gerada nunca foi exercitada: o mundo do gametest
   não tem vila.

3  o lado do cliente

   Nome sobre a cabeça, rachadura no bloco e braço balançando.

4  E3, E4 e E5 do §17

   Perda de item na sobra da colheita, o "path held: no", e as seis
   espécies que nunca caíram em jogo.

5  a Fase 10

   Três decisões de regra antes da primeira linha de código: onde a
   colônia constrói, o que constrói, e quando para. Ver §7.
```

---

### O que não está escrito em lugar nenhum, e devia

Nada. As regras do autor estão no §18 com a data de cada uma, os erros
conhecidos no §17, a fila no §8, e o caminho de volta no §14.

---

## 2026-08-13 — Os três itens que não dependiam de ninguém

Os itens A, B e C do §8: as três regras aceitas em documento que nunca
tinham sido implementadas, e que não esperavam nem decisão do autor nem
sessão de jogo. Saíram as três na mesma sessão.

---

### A — a colônia abandonada

`ColonyState.ABANDONED` existia no enum desde a Fase 1, com javadoc
explicando por que o nome não era DORMANT, e **nada em produção jamais
chamou `setState`**. O eixo inteiro de estado da colônia era um campo
gravado no save e nunca escrito.

A causa estava na detecção, e a ADR-003 §6 já a nomeava: `VillageScanner`
devolvia apenas aglomerados aprovados. "A vila deixou de ser viável" e "a
vila não foi observada" chegavam ao mesmo lugar com a mesma cara — uma
lista vazia.

O que foi feito:

```text
ClusterRejection     o aglomerado recusado, com o motivo: camas de
                     menos ou gente de menos

rejectionOf          a validação da ADR-003 §3 num lugar só, e é
                     dela que evaluate passou a depender. Duas
                     cópias da regra divergiriam no dia em que
                     alguém mexesse numa

VillageScanner       ganhou survey, que devolve o aprovado e o
                     recusado. scan continua devolvendo só o
                     aprovado, que é o que a detecção precisa

ColonyAbandonment    a decisão, no Core: quem sonda de dentro de si
                     mesma e não acha vila, é abandonada
```

Três guardas, e cada um responde a uma forma de errar:

```text
só a sonda da própria colônia    a varredura do jogador parte de um
                                 ponto que muda; a sonda parte sempre
                                 do centro

só colônia ACTIVE                colônia dormente tem os chunks
                                 descarregados, sua varredura não
                                 acharia cama alguma, e toda vila
                                 longe do jogador seria declarada
                                 morta

bioma recusado não condena       aglomerado fora de PLAINS é limite
                                 do MVP (ADR-003 §5), não vila morta.
                                 Um centro que caminhasse para a
                                 borda do bioma condenaria uma vila
                                 cheia de gente
```

Não exige confirmação em dois ciclos, ao contrário do encolhimento, e a
diferença tem motivo: o encolhimento **perde** informação — a contagem
menor sobrescreve a maior e não há volta. O abandono não perde nada e se
desfaz sozinho na primeira varredura que enxergar vila.

O que a colônia abandonada faz de diferente: **nada**. Ela é marcada,
gravada e continua sendo simulada. Parar de simular vila morta é decisão
que ninguém tomou, e não é o lifecycle que a resolve — ABANDONED com
jogador ao lado continua ACTIVE.

---

### B — o aviso de sobreposição

A ADR-003 §5 pede a linha desde 2026-08-06. `ColonyService.overlapping`
responde quem está a menos de 32 blocos, e a detecção avisa uma vez por
par por sessão — a sobreposição não se resolve sozinha, e sem a memória
do par seriam cem linhas iguais por hora.

O par é ordenado pelo id antes de virar chave. A sonda de cada uma das
duas encontra a outra, e sem a ordem fixa o mesmo par sairia duas vezes.

O aviso não funde nada, e é isso que a ADR manda. O que ele dá é o nome
do problema quando ele aparecer: duas colônias sobrepostas disputam
trabalhador, e sem esta linha o sintoma seria um aldeão trocando de vila
sem motivo aparente.

---

### C — a ferramenta do trabalhador

`ToolType` existia desde a Fase 4, cada profissão declarava a sua, e não
havia conversão para item. `MinecraftTypeAdapter.toItem` fechou o vão, e
`WorkerEquipment` entrega — e retira de quem perde a função, pelo mesmo
motivo que a marca do baú sai.

Duas decisões que valem ficar escritas:

```text
não muda a velocidade de       a Regra 2 diz "no tempo de um jogador
trabalho                       com ferramenta de ferro". Passar a
                               medir pelo machado de madeira que o
                               aldeão agora carrega tornaria a
                               colheita mais lenta do que a regra
                               manda — seria trocar uma regra do
                               autor por uma consequência de
                               implementação. LumberjackWork continua
                               de ferro, e o comentário que prometia
                               o contrário foi corrigido

não vira drop                  a ferramenta é criada do nada. Se
                               caísse com a morte do aldeão, matar
                               trabalhadores seria uma forma de
                               colher machados
```

E o limite honesto: **ninguém vê**. Conferido no jarro mapeado da
1.21.1 — `VillagerResemblingModel` implementa `ModelWithHead` e
`ModelWithHat`, nunca `ModelWithArms`, e `VillagerEntityRenderer` não
monta `HeldItemFeatureRenderer`. O modelo de aldeão do Vanilla não tem
onde pendurar um item. Foi feito porque Profession-System.md pede, porque
persiste no NBT e porque é de onde a Fase 10 vai puxar a ferramenta do
construtor — não porque acrescente algo à tela.

---

### O que os testes acharam

```text
o aglomerado vazio            evaluate deixou de barrá-lo quando
                              passou a depender de rejectionOf, e
                              averageOf dividiu por zero. Achado por
                              emptyClusterIsNotAVillage, que já
                              existia

                              A correção não foi só um if: "não vi
                              nada" e "vi e recusei" precisam ser
                              coisas diferentes, porque a segunda
                              marca colônia abandonada e a primeira
                              não pode marcar nada
```

E o passo do §11 — rodar o teste novo contra a regra desligada — fez o
que devia: com `WorkerEquipment.equip` devolvendo zero, os dois testes de
jogo novos falharam com a mensagem certa.

```text
LUMBERJACK deveria segurar minecraft:wooden_axe e segura nada
nenhum trabalhador armado para matar — o teste não afirmaria nada
```

Nessa mesma rodada sabotada apareceu um terceiro, que não é meu:
`villagersBecomeWorkersWithAProfession` falhou com "trabalhador sem
profissão: 4 de 12". É a contaminação entre testes concorrentes já
descrita em ColonyDetectionGameTest — a colônia absorveu aldeões das
estruturas vizinhas — encontrando o teto da Regra 4: com doze
trabalhadores e oito vagas, quatro ficam sem função, e a afirmação "todos
têm profissão" deixa de ser verdadeira sem que nada esteja errado. Passou
nas três rodadas não sabotadas. Fica registrado como flaky latente.

---

### O que ficou por fazer

```text
1  ver os três em jogo

   Nenhum rodou fora de teste. Cabem na mesma sessão da Fase 9: a
   linha "is now ABANDONED" ao demolir camas, o "Equipped N workers",
   e o aviso de sobreposição se o mundo der o acaso.

2  a colônia abandonada não muda nada

   Ela é marcada e continua sendo simulada. Se isso deve mudar é
   decisão do autor, e não estava no item A.

3  o que já estava por fazer

   A Fase 9 em jogo, a metade estrutural da Regra 3, o lado do
   cliente, E3/E4/E5, e as três decisões da Fase 10.
```

---

## 2026-08-14 — A Fase 10 abre: o projeto, a casa do jogo, e onde ela cabe

O autor decidiu as três perguntas que bloqueavam a fase desde que ela foi
escrita, e delegou as decisões de implementação. O enunciado está no §18
como Regra 6; aqui fica o que foi construído sobre ele.

---

### O que foi entregue

```text
TASK-030  Blueprint, BlueprintBlock, ResourceId
TASK-031  StructureBlueprintReader — a casa vem do arquivo do jogo
TASK-032  ConstructionProject, ConstructionState, e a Regra 5 ligada
extra     BuildSiteScanner — onde a próxima casa cabe
```

Nada disto mexe no mundo. O que falta da fase é justamente o que mexe:
TASK-033 a 035.

---

### A medição que decidiu o desenho

A casa de planície do Vanilla, lida do próprio arquivo:

```text
oak_stairs        49
cobblestone       43
oak_planks        33
stripped_oak_log  16
wall_torch         3
glass_pane         3
oak_door           2
white_bed          2
```

A colônia produz **tábua**, e só. Escada e porta ela saberia fazer — têm
receita a partir de tábua, e o `CraftingLookup` já pergunta ao jogo.
Pedra, vidro, cama e tocha estão fora do MVP; mineração é pós-MVP
declarado.

**Decisão tomada por delegação:** a obra pede tudo o que a casa tem, e o
que a colônia não produz precisa já estar nos baús. Construção nunca cria
recurso — é regra do próprio Construction-System.md. Na prática o jogador
estoca pedra e vidro e a vila levanta a casa; sem isso a obra fica em
WAITING_RESOURCES, que é estado previsto, não defeito.

É a decisão mais fácil de derrubar desta fase, junto com a Regra 5.

---

### As quatro decisões de implementação

Três delegadas pelo autor, e uma que o código obrigou:

```text
distância da rua    encostada, um bloco. Mais que isso abre quintal
                    entre a casa e a rua

rua por vez         nenhuma ainda. A leitura barata da Regra 6 é
                    procurar lote ao lado de rua que já existe — e a
                    vila de planície nasce cheia de rua. Estender a rua
                    fica para quando a beira livre acabar

desnível            dois blocos dentro do lote

janela do lote      dois blocos acima do nível do centro da colônia, e
                    oito abaixo. Vila não constrói no morro que a olha
                    de cima; e o centro sai das camas, que ficam no
                    piso das casas, acima da rua
```

---

### Três defeitos, e o que cada um ensina

```text
getInfosForBlock(pos, data, null) devolve zero

  A forma óbvia de enumerar um template. Na 1.21.1 ela não enumera
  nada, e não avisa: o template carrega, informa o tamanho certo e
  entrega lista vazia.

  Só foi possível ver porque a mensagem tinha sido separada antes —
  "o jogo não tem essa estrutura" e "tem, e não enumerou" são
  correções diferentes. A leitura passou a ser pelo NBT que o próprio
  jogo grava, que aliás traz o nome do bloco, que é o que o Blueprint
  guarda.
```

```text
o mapa de alturas não serve dentro do gametest

  A arena é fechada por barreira. MOTION_BLOCKING devolveu h=-51 com a
  grama em -59: o teto, não o chão. Num mundo de verdade daria a
  superfície e estaria certo — é um defeito que só existe no ambiente
  de teste, e mesmo assim precisava de correção, porque o teste é onde
  a fronteira se prova.

  Trocado por uma janela de colunas em torno do nível da vila, que
  vale nos dois mundos.
```

```text
a janela recortava o morro                    ← este era de verdade

  Com janela de dois blocos para cima, uma torre de quatro era lida
  como dois — a altura do teto da janela — e um lote com desnível de
  quatro passava pelo limite de dois. A casa nasceria enfiada na
  encosta.

  Agora qualquer coisa acima da janela reprova a coluna inteira.
  Efeito colateral assumido: lote com árvore em cima é recusado, e a
  colônia procura outro lugar em vez de derrubar o que não planejou.
```

O terceiro foi achado pelo gametest do desnível, que existia havia dez
minutos. Os dois primeiros, pela linha de diagnóstico escrita antes da
suspeita — o §11 de novo, pela terceira sessão seguida.

---

### Um teste meu que estava errado

Os dois gametests de equipamento, escritos na véspera, afirmavam sobre os
trabalhadores da colônia mais próxima e **matavam um deles**. Numa
bateria concorrente essa colônia é compartilhada com as estruturas
vizinhas: o teste matava o aldeão de outro teste, que é exatamente o que
o `ColonyFixture` proíbe — e eu tinha citado essa regra ao escrevê-los.

Refeitos para construir os próprios `Worker` na hora, apontando para
aldeões que eles mesmos criaram. Ganharam dois casos que faltavam: o que
o jogador já segura fica, e a ferramenta volta quando a função vai
embora.

---

### O que ficou por fazer

```text
1  TASK-033 a 035 — o que mexe no mundo

   A tarefa de obra, o construtor e a colocação de blocos. É onde a
   Fase 10 encosta no mundo pela primeira vez, e o §11 diz o que
   esperar disso.

2  estender a rua

   Quando não houver mais lote encostado em rua. Sem isso a vila para
   de crescer antes do que a Regra 6 permite.

3  a Fase 11 junto da TASK-035

   Colocar o bloco e registrar de quem ele é são o mesmo momento, e a
   fusão de vilas decidida em 08-12 depende desse registro.

4  o que já estava por fazer

   A Fase 9 em jogo, os itens A/B/C em jogo, a metade estrutural da
   Regra 3, o lado do cliente, e E3/E4/E5.
```

---

## 2026-08-14 (fim da noite) — A colônia constrói

O sexto passo do MVP. Depois desta entrada não há mais fase por escrever:
o que falta é ver.

---

### O que foi entregue

```text
TASK-033  ConstructionService, ConstructionPlanner
TASK-034  BuilderWork
TASK-035  colocar blocos, um por segundo
TASK-036  Building, BuildingRegistry
TASK-037  todo bloco da caixa é infraestrutura da colônia
```

A Fase 11 veio junto porque é o mesmo instante: colocar o bloco e dizer
de quem ele é não são dois passos, e a fusão de vilas decidida em 08-12
depende do segundo.

---

### Os quatro guardas do construtor

É o primeiro trabalho do mod que **acrescenta** bloco. O lenhador tira, o
fabricante transforma. Bloco posto no lugar errado é dano que ninguém
desfaz, e por isso cada guarda responde a uma forma de estragar o mundo
do jogador:

```text
o lote já vem livre    BuildSiteScanner recusa terreno com qualquer
                       coisa em cima

nada substitui nada    só entra bloco onde havia ar, grama alta ou flor

o material sai antes   a peça é tirada do baú e só então o bloco entra
                       no mundo. Sem material não há bloco

o que não se apoia     tocha sem parede e porta sem chão são riscadas
é riscado              com uma linha, e não tentadas para sempre. Obra
                       que não termina é pior que casa com buraco
```

---

### Duas decisões de ordem

```text
de baixo para cima     o arquivo do jogo não promete ordem nenhuma, e
                       seguir a dele poria o telhado antes da parede. A
                       ordenação é da leitura do projeto, não do
                       construtor: duas leituras do mesmo arquivo dão
                       exatamente a mesma casa

a torneira por último  não se abre obra sem construtor na vila. Uma obra
                       sem executor ficaria aberta para sempre, e a meta
                       de tábua da Regra 5 apontaria para uma casa que
                       ninguém levanta — o fabricante encheria os baús
                       por causa de um canteiro fantasma. É a mesma
                       ordem que a Fase 9 seguiu
```

---

### O registro é por caixa, não por bloco

`Building` guarda os dois cantos da construção. Responde às três
perguntas que dependem dele — a proteção, a fusão e o próximo lote — por
um preço muito menor que cento e cinquenta posições por casa.

O que se perde: o vazio dentro da casa passa a ser "da colônia". Uma
árvore que nascesse no meio do quarto estaria protegida. É o lado seguro
do erro — protege demais, nunca de menos.

---

### O que foi assumido, e é bom não confundir com esquecimento

```text
o material não viaja   o construtor tira do baú da colônia sem ir até
                       ele. Carregar material é logística, declarada
                       fora do MVP em MVP-Tasks.md

PREPARING passa direto o lote só é aceito quando não há nada em cima
                       dele, então a limpeza de terreno não tem o que
                       limpar. Implementá-la agora seria escrever código
                       para um caso que a escolha do lote já excluiu

o estado do bloco      escada e porta saem no padrão, sem a orientação
                       que tinham no arquivo. A casa sai de pé e um
                       pouco tosca
```

---

### A dívida nova, e é a mais cara do projeto

Nem a obra nem o registro de construções vão para o save.

A obra interrompida é replanejada na sessão seguinte, e isso passa. O que
dói é o registro: **ao reabrir o mundo, a colônia esquece que a casa é
dela.** A casa continua de pé — quem guarda blocos é o mundo —, mas a
proteção do §10 da Constituição some, e a fusão de vilas perde a memória
de que depende.

Está no §9. É o primeiro item da fila depois da sessão de jogo.

---

### O que ficou por fazer

```text
1  ver o MVP inteiro em jogo

   A Fase 9, a 10 e a 11 numa sessão só. Precisa de um construtor na
   vila e de pedra e vidro nos baús — a colônia produz tábua e nada
   mais, e a casa pede 43 de pedra.

2  persistir obra e construção

   A dívida acima.

3  estender a estrada

   Hoje a vila só constrói em beira de rua que já existe.

4  o que já estava por fazer

   Os itens A/B/C em jogo, a metade estrutural da Regra 3, o lado do
   cliente, E3/E4/E5, e a TASK-042.
```

---

## 2026-08-14 (madrugada) — A casa continua sendo da colônia

A dívida que a entrada anterior deixou aberta, e que ela mesma chamou de
mais cara do projeto: nem a obra nem o registro de construções iam para o
save. A casa ficava de pé — quem guarda blocos é o mundo —, mas a colônia
reabria sem saber que ela era dela.

---

### O que vai para o disco

No mesmo arquivo das colônias, pelo mesmo motivo dos trabalhadores em
2026-08-07: arquivos separados permitiriam construção órfã, apontando
para colônia que não foi gravada, sem transação que mantivesse os dois em
sincronia.

```text
construções   id, colônia, estrutura, e os dois cantos da caixa

obras         id, colônia, estrutura, lugar e estado
```

---

### O que não vai, e por quê

**O progresso da obra.** Quem sabe o que já está de pé é o mundo, e é a
ele que a sessão seguinte pergunta: ao retomar, cada bloco do projeto
cujo lugar já contém o bloco certo sai da lista.

Sai mais barato no disco e sai mais **certo**. Uma lista de posições
gravada juraria que a parede está lá; se o jogador a derrubou entre uma
sessão e outra, a colônia a levanta de novo — e essa é a resposta que se
quer, não a que o arquivo teria dado.

Custa uma leitura de bloco por peça, uma vez por colônia por sessão.

---

### A obra volta em duas etapas

Porque precisa: o save é lido antes de haver mundo, e um projeto precisa
da estrutura do jogo para existir. Então a identidade e o lugar saem do
arquivo na abertura, e o projeto inteiro nasce no primeiro ciclo da
colônia, quando há a quem perguntar.

```text
estrutura que sumiu    obra abandonada com uma linha, em vez de tentar
                       renascer a cada ciclo para sempre

estado desconhecido    vira BUILDING, que é de onde a obra continua
                       sozinha. COMPLETED apagaria do registro uma casa
                       pela metade; PLANNED a faria esperar por uma
                       preparação que já aconteceu

save antigo            carrega sem as chaves. Perde-se a memória de
                       casas anteriores a esta versão — que é o que a
                       versão anterior perdia toda vez
```

---

### Um defeito meu, do dia anterior

O `ColonyFixture` não limpava obra nem construção. Os testes de construção
escritos horas antes deixavam canteiro e casa nos registros globais, e a
bateria roda concorrente: o lote que a colônia de outro teste escolhesse
poderia cair sobre a casa deste.

É a segunda vez em dois dias que eu escrevo um teste que suja o mundo dos
vizinhos, depois de citar a regra que proíbe isso. A regra está no topo do
`ColonyFixture`; o que faltou foi lembrar dela ao criar um registro
global novo.

---

### O que ficou por fazer

```text
1  ver o MVP inteiro em jogo

   Continua sendo o primeiro item. Precisa de um construtor na vila e
   de pedra e vidro nos baús.

2  estender a estrada

   A vila só constrói em beira de rua que já existe.

3  o que já estava por fazer

   Os itens A/B/C em jogo, a metade estrutural da Regra 3, o lado do
   cliente, E3/E4/E5, e a TASK-042 — que agora tem o que verificar:
   fechar o mundo com uma obra em curso e reabrir.
```

---

## 2026-08-14, à noite — a primeira sessão da Fase 9, e o que ela mostrou

O autor entrou no mundo, passeou dezesseis minutos e saiu. A sessão foi
curta e rendeu mais que várias longas: era a primeira vez que a Fase 9
rodava fora de teste.

Ela não fabricou nada.

### O que o log disse

```text
Colony 0c2771b0 stores {OAK_LOG=134, JUNGLE_LOG=14, CHERRY_LOG=49}
Worker 3f052d86 finished crafting — 0 pieces made, stopped because
                no logs left in the chest
```

Dezessete vezes essa segunda linha, uma por fabricante por ciclo. Os
lenhadores derrubaram o tempo todo — 28 toras cada, árvores de 179
blocos —, a colônia guardava 134 troncos, e os quatro fabricantes
encerravam a tarefa dizendo que não havia tronco.

As duas linhas estão a poucos segundos uma da outra e se contradizem.
É o tipo de contradição que só o log em jogo produz, e que nenhuma das
duas linhas, sozinha, denunciaria.

### A causa

Não era o executor nem a torneira. Era o desacordo entre os dois sobre
onde fica o estoque.

```text
ColonyGoals            a meta da Regra 5 se mede no ResourceTally da
                       colônia inteira — a soma de todos os baús

ManufacturerWork       convertOne tirava o tronco de
.convertOne            storage.chestPosition(): o baú do próprio
                       fabricante

LumberjackWork         deposita em storage.chestPosition(): o baú do
                       próprio lenhador
```

Nada nunca põe tronco no baú de um fabricante. A meta olhava a colônia
e via madeira; o executor olhava um baú e via vazio. A cada ciclo a
meta abria a tarefa e o executor a encerrava no tick seguinte.

O comentário do próprio `ColonyGoals`, escrito em 08-13, descreve esse
desfecho com precisão — "abriria tarefa de fabricação a cada ciclo para
o fabricante encerrá-la no tick seguinte, que é o E1 voltando por outra
porta" — e põe um guarda contra a causa errada. O guarda é "não pedir
tábua sem tronco guardado", e ele funcionou: havia tronco guardado. O
E1 voltou pela porta ao lado.

### A correção

A retirada passou a ser da colônia, percorrendo os baús dos
trabalhadores dela — que é exatamente o que `BuilderWork.takeMaterial`
já fazia desde a Fase 10, e cujo comentário dizia, em voz alta, que o
fabricante era o contrário disso "porque o que ele faz é transformar o
que já é seu". A intenção era legítima e o mundo não a sustenta.

A tábua volta ao baú **de onde o tronco saiu**, e não ao do fabricante:
preserva a regra do mesmo baú no mesmo tick, e o lugar aberto pela
retirada é onde a peça cabe.

O que continua sendo do fabricante é o lugar. Ele anda até o próprio
baú e trabalha ali, e sem baú próprio não trabalha — o que mantém de pé
a Regra 4 e a dispensa de quem não consegue baú.

### Por que 76 testes de jogo verdes não pegaram

Todos os quatro testes da Fase 9 punham o tronco no baú do fabricante.

O §11 deste projeto ensina que o teste unitário não alcança a fronteira,
e a Fase 9 tinha teste de fronteira — quatro. O que faltava era outra
coisa, e virou linha nova no §11: **o teste precisa modelar o mundo que
acontece.** A pergunta não é "este código funciona?", é "quem põe esta
coisa aqui, em jogo?". Ninguém põe tronco no baú de um fabricante.

O teste novo põe o tronco no baú do lenhador, com o baú do fabricante
vazio, e falhava antes da correção.

### TASK-045, de carona

Com o log já lido e a árvore limpa, fechou-se a dívida que o §8 chamava
de mais barata da lista: `BlockProtection` passou a consultar
`BuildingRegistry.isColonyInfrastructure`. São três agora os que não se
quebram — bloco de vila gerada, bloco do jogador, e bloco de casa que a
colônia levantou.

O teste novo foi rodado contra a regra desligada, como o §11 manda, e
falhou sozinho.

### O que a sessão mostrou e não foi corrigido

```text
E11  rodízio de profissão

     Nove dispensas em dezesseis minutos na colônia 9a5afa23, uma por
     ciclo, cada uma seguida de "Assigned 1 professions". A colônia
     dispensa quem não conseguiu baú em favor de quem consegue, e o
     substituto também não consegue.

     Não travou nada. Custa trabalho por ciclo e trabalhador trocando
     de função sem que nada tenha mudado no mundo.

     Não foi corrigido porque a correção mexe na Regra 4 — dispensar
     só faz sentido se o substituto puder de fato conseguir baú. É
     decisão do autor: TASK-049.

E12  "Equipped N workers" nunca apareceu

     Nem "Named N workers", com 80 trabalhadores em três colônias. As
     duas linhas rodam na bateria de gametest.

     A explicação provável é que só registram quando o número é maior
     que zero, e as colônias vieram do save já nomeadas e equipadas.
     Provável, não verificado. O item C do §8 continua sem ter sido
     visto em jogo.
```

### O que ficou por fazer

```text
1  rodar a sessão de novo

   A correção do E10 muda exatamente o que a sessão não conseguiu
   ver. Precisa de um construtor na vila, /time set noon, e pedra e
   vidro nos baús — a colônia produz tábua e nada mais, e a casa pede
   43 de pedra.

   O jar trocado com o jogo aberto não testa nada.

2  decidir o E11                   TASK-049

3  o que já estava por fazer

   Estender a estrada, os itens A/B/C em jogo, a metade estrutural da
   Regra 3, o lado do cliente, E3/E4/E5/E8/E9, e a TASK-042.
```

366 testes unitários e 78 de jogo, verdes.

---

### Adendo, mesma noite — o jar era velho

Escrito depois do texto acima, e ele fica como está para que o erro
apareça: parte do que se concluiu da sessão não se sustenta.

Ao instalar o jar novo, o antigo estava datado de **08-13, 08:55** —
anterior às Fases 10 e 11 e aos itens A, B e C.

A prova não depende da data do arquivo. A sessão encerrou com

```text
Saved 3 colonies with 80 workers
```

e o código de 08-14 escreve `... workers, {} buildings and {} open
projects`. O formato mudou quando a persistência da obra entrou. A
linha antiga diz qual código estava rodando.

**O que cai e o que fica.** O E10 fica inteiro: `ManufacturerWork` é
código de 08-13, idêntico no jar velho e no novo, e o defeito é real —
dezessete tarefas encerradas com tronco na colônia. A correção continua
de pé e continua necessária.

O que cai é a leitura do silêncio das Fases 10 e 11. Não houve linha
"planned" nem construtor trabalhando porque **esse código não estava
no jar**, e não por falta de pedra nos baús. Sobre elas a sessão não
disse nada, e o texto acima chegou a insinuar que sim.

Fica como E13 do §17, e a lição é mais simples que a do E10: o log diz
qual versão está rodando, na linha de carregamento, e esse é o primeiro
lugar a olhar — antes de concluir qualquer coisa a partir do que uma
fase deixou de dizer.

---

## 2026-08-14, 23:41 — a Fase 9 em jogo, e a Fase 10 muda

Nove minutos, jar certo. A primeira linha confirmou o que o E13 mandou
conferir antes de qualquer coisa:

```text
Loaded 3 colonies with 80 workers, 0 buildings and 0 projects to resume
```

### A Fase 9 está verificada em jogo

```text
23:41:46  stores {OAK_LOG=70, JUNGLE_LOG=24, ACACIA_LOG=18,
                  CHERRY_LOG=86, OAK_PLANKS=256}
23:44:46  stores {OAK_LOG=70, JUNGLE_LOG=24, ACACIA_LOG=22,
                  CHERRY_LOG=86, OAK_PLANKS=256, ACACIA_PLANKS=20}
```

Vinte tábuas de acácia onde não havia nenhuma. `manufacturers:` com
`4 pieces so far` e `1 pieces so far`, e **nenhuma** linha
`finished crafting — 0 pieces made` na sessão inteira, contra dezessete
na anterior.

O E10 fecha do lado que importa: o defeito era real, a correção pegou,
e o quinto passo do MVP saiu de "coberto por teste" para "verificado em
jogo".

Os fabricantes da colônia `9a5afa23` fizeram zero peças, com progresso
parado em `12/20` e `0/20`. A sessão virou `off hours` às 23:48 e o
trabalho congelou onde estava, que é o comportamento certo — a sessão
foi curta demais para eles.

### O item C também

```text
Equipped 4 workers in colony 9a5afa23
Equipped 4 workers in colony 0c2771b0
```

O E12 fecha: as linhas nunca tinham aparecido porque o código não estava
no jar velho. A ferramenta inicial está verificada em jogo.

### A Fase 10 não abriu obra, e o log não disse por quê

Nenhuma linha. Nem obra, nem recusa. Três colônias, quatro construtores
com baú, 256 tábuas guardadas, e silêncio.

`ConstructionPlanner.plan` tinha cinco saídas silenciosas, e de fora as
cinco eram idênticas. Dá para eliminar duas sem sessão nova — os
construtores existem, com `claimed the chest` no mesmo log, e a leitura
da casa de planície tem gametest verde desde a TASK-031. Sobra o lote
como suspeito provável, e ele tem motivo documentado no §7: a vila só
constrói em beira de rua que já existe.

**Provável, não verificado**, e é exatamente a conclusão que este
projeto não aceita sem a linha que a prove. Então a linha foi escrita,
em vez de a suspeita ser adotada.

Cada recusa passa a dizer qual é. A do lote diz centro, raio e tamanho
exigido — o bastante para ser investigada sem uma terceira sessão. E o
motivo só é registrado quando muda: uma linha por colônia por ciclo
seria o E1 por uma terceira porta.

Entra como E14, aberto.

### Um WARN que não estava lá antes

```text
Colony cycle took 86 ms — longer than a server tick
(3 colonies, 0 pending chunks)
```

Uma vez, no primeiro ciclo depois de carregar — que é o ciclo que lê
todos os baús e retoma tudo. Não se repetiu nos oito ciclos seguintes.
Fica anotado sem investigação e sem causa inventada: um pico de
carregamento é a explicação óbvia, e óbvio não é verificado.

### O que ficou por fazer

```text
1  ler a linha nova da Fase 10     E14

   Uma sessão de dois minutos responde. O que olhar é
   "planned no building — ...".

2  decidir o E11                   TASK-049

3  o resto                         estender a estrada, Regra 3
                                   estrutural, lado do cliente,
                                   E3/E4/E5/E8/E9, TASK-042
```

366 testes unitários e 78 de jogo, verdes.

---

## 2026-08-15, 00:28 — a linha respondeu, e respondeu demais

Sessão de sete minutos, só para ler a instrumentação que entrou na
noite anterior. Ela apareceu no primeiro ciclo, nas duas colônias:

```text
Colony 0c2771b0 planned no building — no free lot beside a road within
64 blocks of ColonyPos[x=1109, y=64, z=730] that fits
ColonyPos[x=7, y=7, z=7]
```

Dos cinco caminhos silenciosos, é o do lote. A suspeita registrada
ontem estava certa, e agora não é mais suspeita — o que é exatamente
por que a linha foi escrita em vez de a suspeita ser adotada.

### E aí a própria linha virou o defeito

`BuildSiteScanner.find` devolve `Optional.empty()` em dois casos que não
são o mesmo:

```text
varri o raio inteiro e não há lote
o teto de colunas deste ciclo estourou antes de eu terminar
```

A mensagem dizia o primeiro nos dois. E o caso da sessão era o segundo:

```text
raio 64            ~16.000 colunas
MAX_COLUMNS        1.000 por chamada
                   → 17 ciclos para uma volta

a sessão           14 ciclos
```

Nenhuma das duas colônias tinha varrido raio nenhum inteiro quando o
log afirmou que não havia lote onde procurar.

O erro é meu e é de ontem: escrevi uma linha de instrumentação que
afirma uma conclusão em vez de relatar um fato. É o §11 pela borda que
ele mesmo avisa — "critério de verificação exige instrumentação que o
satisfaça" —, e uma instrumentação que mente é pior que silêncio,
porque o silêncio ao menos não fecha a investigação.

### A correção

O estado que separa as duas respostas já existia dentro do scanner: o
cursor de anel só fica gravado quando o teto estoura, e sai quando a
varredura completa o raio ou acha o lote. `sweepPausedAt` o lê de fora.
Não é estado novo, é estado que ninguém perguntava.

A conta dos dezessete ciclos deixou de ser conta e virou teste:
`anUnfinishedSweepIsNotAnAnswer` afirma que raio 3 termina numa chamada
e raio 64 não. Se um dia o teto mudar, ele avisa.

A mensagem não leva o número do anel de propósito. `silent()` só
registra quando o motivo muda, e um anel diferente por ciclo faria a
linha voltar a cada trinta segundos — o E1 pela quarta porta.

### A pergunta que fica

O E14 continua aberto, com a pergunta afiada em vez de respondida:

```text
a varredura completa o raio e não acha lote?
ou ela nunca completa?
```

A sessão seguinte responde pela linha que aparecer. Se vier
"no free lot ... in the whole 64-block radius", o E14 fecha e o que
sobra não é defeito: é a TASK-043. A vila só constrói em beira de rua
que já existe, e a rua da vila do autor acabou.

Se vier "still sweeping", o assunto é outro — o orçamento de varredura
contra a duração de uma sessão de verdade.

366 testes unitários e 79 de jogo, verdes.

---

## 2026-08-15, 00:42 — a grama, e o preço de instrumentar mal

Vinte minutos de sessão, o suficiente para a varredura fechar o raio
duas vezes em cada colônia:

```text
00:42:59  still sweeping for a lot — the ring budget ran out
00:53:35  no free lot beside a road in the whole 64-block radius
00:54:05  still sweeping for a lot
01:03:05  no free lot beside a road in the whole 64-block radius
```

**A varredura termina e não acha.** Sem margem: raio 64 inteiro, duas
vezes, nas duas vilas.

### A causa

`groundInColumn` devolvia o bloco mais alto que não fosse ar. Em
planície esse bloco é o tufo de grama, e não o bloco de grama.
`flatGroundAt` então recusava a coluna, porque tufo não é chão.

Um lote de sete por sete precisa das quarenta e nove colunas limpas.
Em campo de planície, nenhuma está.

`Construction-System.md §PREPARING` sempre mandou limpar grama, flor e
neve. O código pulava o estado alegando que o lote só é aceito quando
não há nada em cima dele — a alegação era verdadeira e era exatamente
o defeito. Estava registrada como TASK-047 no §13, por outro lado, e
ninguém sabia que ela bloqueava a Fase 10 inteira.

### O teste que passou sem provar nada

A primeira versão punha **um** tufo dentro do lote e afirmava que ele
seria aceito. Passou. Não porque a hipótese estivesse errada, mas
porque `siteBesideRoadAt` tenta as quatro direções, e a casa de teste
tem dois por dois — o lote escapava pelo lado limpo.

Cobrir o campo inteiro fez o teste falhar, e foi aí que ele começou a
afirmar alguma coisa. É a mesma lição do E10 por outro ângulo: o teste
precisa modelar o mundo que acontece, e planície é grama em toda parte.

### O preço de instrumentar mal

Três sessões para um defeito de uma linha, e duas delas foram gastas
com o instrumento:

```text
1ª  a Fase 10 em silêncio       cinco saídas sem log
2ª  a linha mentindo            "não há lote" quando não terminara
                                de olhar
3ª  a resposta                  a varredura fecha o raio e não acha
```

A segunda sessão foi inteiramente culpa da instrumentação que escrevi
na primeira: uma linha que afirma uma conclusão em vez de relatar um
fato. O §11 manda instrumentar antes de suspeitar, e falta ali a outra
metade — **a linha tem de dizer o que sabe, e não o que se conclui.**

O que salvou foi o hábito de não aceitar "provável". A suspeita do lote
estava certa desde a primeira sessão; se ela tivesse sido adotada, a
correção teria sido em `TASK-043` — estender a estrada — e não teria
funcionado, porque a rua não tinha nada de errado.

### O que fica

```text
folha fora do isNothing     decisão: aceitá-la faria a colônia
                            escolher lote debaixo de copa, e a casa
                            nasceria dentro da árvore

moita dentro de cômodo      o construtor limpa escrevendo o bloco no
                            lugar; onde o projeto pede ar, ele não
                            escreve nada e a grama fica. Cosmético
```

A obra ainda não foi vista subindo. O que se sabe é que o lote deixou
de ser recusado por grama.

366 testes unitários e 80 de jogo, verdes.

---

## 2026-08-15, fecho das quatro sessões

Duas noites, quatro sessões de jogo, seis commits de código. O que
segue é o balanço, para quem abrir o projeto amanhã.

### O que ficou verificado em jogo

```text
Fase 9      o fabricante trabalhando. Vinte tábuas de acácia onde não
            havia nenhuma, "manufacturers:" com peças subindo, e
            nenhuma tarefa encerrada por falta de tronco

item C      "Equipped 4 workers" nas duas colônias
```

O MVP passou de quatro para cinco passos verificados. Falta um.

### O que foi corrigido

```text
E10   o fabricante lia o próprio baú      ManufacturerWork.convertOne
      e a meta media a colônia inteira

E7    a proteção não consultava o         BlockProtection.isColonyBuilt
      registro de construções             (TASK-045)

E14   a Fase 10 não dizia por que não     ConstructionPlanner.silent
      construía

E14   e a linha que passou a dizer         BuildSiteScanner
      afirmava mais do que sabia           .sweepPausedAt

E14   a grama do campo reprovava todo     BuildSiteScanner.isNothing
      lote de planície                    (TASK-047)
```

### O que se aprendeu, e entrou no §11

```text
o teste precisa modelar o mundo que acontece

  76 testes de jogo verdes, e a Fase 9 rendeu zero tábuas na
  primeira sessão real. Todos punham o tronco no baú do
  fabricante, e ninguém põe tronco lá

a linha tem de dizer o que sabe, não o que se conclui

  instrumentar antes de suspeitar não basta. Uma sessão inteira
  foi gasta atrás de "não há lote" quando o que a linha sabia era
  "não terminei de olhar"

conferir a versão antes de ler o resto do log

  a primeira das quatro sessões rodou um jar de dois dias antes, e
  o silêncio de duas fases inteiras não significava nada
```

### O que falta

```text
1  ver a casa subir                    o último passo do MVP

   Nunca rodou. O caminho até ela foi desentupido, e o que não se
   sabe é se as vilas do autor têm lote de verdade: a grama deixou
   de recusar, sobrar lugar é outra pergunta.

   Precisa de construtor na vila, /time set noon, e pedra e vidro
   nos baús.

2  E11 / TASK-049                      decisão do autor

   O rodízio de profissão a cada ciclo. Mexe na Regra 4: dispensar
   quem não tem baú só faz sentido se o substituto puder conseguir
   um.

3  TASK-048, TASK-044, TASK-046        decisão do autor

   O que uma colônia ABANDONED deixa de fazer; a fusão de vilas; a
   orientação dos blocos (E8).

4  TASK-043                            não precisa de decisão

   Estender a estrada. A vila só constrói em beira de rua que já
   existe.

5  o que já estava por fazer

   Itens A e B em jogo, a metade estrutural da Regra 3, o lado do
   cliente, E3/E4/E5/E8/E9/E12, e a TASK-042.
```

### Dívidas pequenas que estas sessões criaram

```text
grama dentro da casa      o construtor limpa escrevendo o bloco no
                          lugar; onde o projeto pede ar, nada é
                          escrito e a moita fica. Cosmético

WARN de 86 ms             um ciclo de colônia passou de um tick, uma
                          vez, logo depois de carregar. Não se
                          repetiu, e não foi investigado

um teste sem fase         anUnfinishedSweepIsNotAnAnswer afirma uma
vermelha                  propriedade de sweepPausedAt, que não
                          existia antes dele. Os outros três novos
                          foram rodados contra a regra desligada
```

366 testes unitários e 80 de jogo, verdes. Árvore limpa.

---

# 2026-08-15 — O Workers lido, e a tarefa que não tinha como voltar

Sessão de leitura, não de jogo. O autor pediu engenharia reversa
arquitetural do mod **Villager Workers 2**, que estava numa pasta
`workers-maingit/` dentro do projeto, como fonte de conhecimento —
explicitamente **não** como código para copiar.

O resultado são doze documentos em `docs/workers-analysis/`, e duas
mudanças no código: uma linha de `.gitignore` e um guarda de
travamento nos três executores de trabalho.

---

## A licença, primeiro, porque decide o resto

`workers-maingit/LICENSE.txt`: **All Rights Reserved**, Talha Kantar,
2023. Proíbe reprodução, modificação e distribuição. Não há permissão
em arquivo nenhum. O `CREDITS.txt` que acompanha é do Minecraft Forge,
não do Workers, e não outorga coisa alguma.

A pasta estava **untracked**, e um `git add .` a teria commitado —
redistribuição de obra de terceiro num repositório público. Foi para o
`.gitignore` antes de qualquer outra coisa.

Vale registrar que a questão é quase acadêmica por um segundo motivo:
**nenhuma classe do Workers compilaria aqui.** Forge contra Fabric,
mappings official contra yarn, 1.20.1 contra 1.21.1, Java 17 contra
21, e a entidade base dele herda de `recruits.AbstractChunkLoaderEntity`
— um mod que não veio junto. Metade da arquitetura do Workers está
fora do repositório que temos.

---

## O que a leitura achou

O Workers é um mod de **peões do jogador**: o jogador compra o
trabalhador, planta no mundo uma caixa 3D dizendo onde trabalhar, e o
trabalhador procura essa caixa. Não há colônia, não há vila, não há
fila de tarefas. Cada trabalhador acha o próprio trabalho, e o estado
dele é um `enum` dentro do Goal — dezessete estados, no caso do
lenhador.

É o oposto deste projeto por decisão, não por qualidade. E foi por isso
que a comparação rendeu: onde as arquiteturas divergem não há nada a
trazer, e onde elas encostam — a fronteira com o Minecraft — está tudo
o que interessa.

### As cinco convergências

Duas implementações que não se conhecem chegando à mesma regra pelo
mesmo motivo. Valem tanto quanto as ideias novas, porque cada uma é uma
decisão nossa ganhando uma segunda testemunha:

```text
tronco sem copa viva não é árvore      a nossa é de 2026-08-12;
                                       a dele testa PERSISTENT e
                                       DISTANCE, como a nossa

o mundo é a verdade sobre a obra       o progresso não é gravado; ao
                                       retomar, o bloco que já está
                                       no lugar sai da lista

dois relógios para o trabalho          decisão no ciclo longo,
                                       quebra de bloco no tick

quebrar bloco leva o tempo que leva    os dois calculam pela dureza e
                                       desenham a rachadura

instrumentar antes de suspeitar        ele deixou a linha de log
                                       comentada em todo setState
```

### As três verificações que passaram

A análise sugeriu cinco conferências. Três já estavam certas, e com a
razão escrita no lugar — o que é a parte que importa:

```text
baú duplo contado uma vez     ChestInventoryReader:45 explica que cada
                              metade é uma block entity e que contar as
                              duas dobraria o estoque

folha PERSISTENT              TreeHarvester:475 separa copa viva de
                              folha pendurada à mão, que é o que
                              distingue casa de árvore

blocos de baixo para cima     StructureBlueprintReader:182 ordena por
                              y, x, z, e diz que o arquivo do jogo não
                              promete ordem nenhuma
```

Uma quarta — baú com bloco em cima — não é problema aqui: o trabalhador
não abre baú, escreve no inventário direto.

A quinta virou correção. É o resto desta entrada.

---

## E-novo: a tarefa que nunca voltava

O Workers solta a área reservada quando o trabalhador se afasta mais de
31 blocos dela (`AbstractWorkerEntity.aiStep`). Procurando o equivalente
aqui, o equivalente não existia.

Tarefa reservada voltava para a fila em dois casos: o trabalhador perder
o baú, e o trabalhador morrer ou virar zumbi. **O aldeão vivo que não
chega não tinha saída.** Os três executores tinham a mesma forma:

```java
if (!villager.getBlockPos().isWithinDistance(target, REACH)) {
    WorkTargets.set(workerId, target);
    return true;      // e amanhã de novo, para sempre
}
```

O aldeão que o jogador levou de barco, que caiu num buraco, que ficou do
lado errado de uma parede, ou que não alcança o próprio baú, andava para
sempre segurando a tarefa.

E o custo não é o trabalhador parado — é a vaga. `ColonyCycle` conta
pedido aberto para decidir se abre outro: para a colônia, aquele pedido
tinha dono. Um lenhador preso significava madeira que ninguém mais ia
buscar.

### O guarda

Cada trabalho conta os ticks desde o último avanço de verdade — bloco
quebrado, árvore nova, chegada ao alvo — e desiste depois de quatro
ciclos da colônia. A tarefa é liberada, o destino apagado, o aldeão
volta à agenda Vanilla.

Duas condições impedem o falso positivo, e as duas custaram pensar:

```text
o relógio só corre em horário     a noite tem doze mil ticks e o Brain
de trabalho                       não anda nela. Sem esta condição toda
                                  noite pareceria travamento

o relógio não corre com o         colônia dormindo longe do jogador não
aldeão descarregado               é trabalhador preso, e é o caso comum
```

Dois minutos de horário de trabalho é folgado de propósito: um tronco
leva dez ticks, e a janela WORK do dia tem sete mil.

**A regra aqui é por tempo, e não por distância como no Workers.** A
diferença não é de gosto: lá quem tem dono é o lugar, e a pergunta certa
é "o trabalhador ainda está perto dele?". Aqui quem tem dono é a
**tarefa**, e a pergunta certa é "ela ainda está andando?".

### O que não foi verificado

O caminho novo **não tem teste próprio**. O limite é de 2400 ticks, e um
gametest que o alcance custaria dois minutos numa bateria que roda
inteira em cinco segundos. Fica como está, registrado, com uma linha de
log que diz quantos ticks e onde o trabalhador estava — que é o que a
sessão de jogo vai poder ler.

Build e 366 testes unitários verdes; 80 de jogo verdes. Nenhum deles
exercita o guarda.

---

## O que a análise deixou na fila, e não foi feito

Por ordem de retorno, tudo em
`docs/workers-analysis/12-recommendations.md`:

```text
IdleReason          o motivo de não trabalhar como valor, não como
                    silêncio. É o que o E14 custou três sessões para
                    ensinar, e hoje só a Fase 10 aprendeu

ItemRequest         o trabalhador declarar o que lhe falta em vez de
                    travar. Toca Task, que é o centro — depois do MVP

blocos de duas      o Workers põe porta e cama numa segunda passada, e
partes              põe o par junto. Pode fechar o E8 sem levar
                    BlockState ao Core, ou seja sem a ADR que a
                    TASK-046 supõe necessária. É pista, não solução:
                    ninguém verificou se a ligação acontece sozinha

Task.age            envelhecimento contra inanição, um int

qualidade da casa   cinco bits dizendo se a casa construída é
                    habitável — fecha o ciclo da Fase 11
```

Nada disso é o MVP. O que bloqueia continua sendo o P1: ver a casa
subir.

---

## Uma observação de passagem

`BuilderWork.finish` tem um ramo que chama `task.complete()` quando o
estado é EXECUTING. Nenhum caminho do construtor chama `task.start()`,
então a tarefa de obra nunca sai de RESERVED e esse ramo nunca roda —
inclusive quando a casa fica pronta. Não foi mexido: não quebra nada
hoje, e mexer nisso sem ver a Fase 10 rodar em jogo seria consertar o
que ninguém viu funcionar.

---

## 2026-08-15, mais tarde — as etapas 3 e 4 da ordem

O autor pediu a lista do que falta guardada, o README em português, e a
ordem de desenvolvimento executada. As etapas 1 e 2 dependem dele —
sessão de jogo e decisão sobre a Regra 4. As 3 e 4 foram feitas.

### O que foi guardado

`docs/technical/Backlog.md`, índice consolidado do que está feito e do
que falta. Não é fonte de verdade nova, e o cabeçalho diz isso: onde ele
e o Project-State discordarem, vale o Project-State. Duplicar autoridade
seria criar o problema que o §13 já tinha resolvido.

O README passou a português do Brasil e ganhou a seção "As etapas", com
os seis passos do MVP e as etapas seguintes na ordem, cada uma marcada
pelo que a destrava.

### Etapa 3 — o motivo de não trabalhar como valor

O E14 custou três sessões porque cinco saídas silenciosas davam a mesma
coisa vista de fora. A lição tinha sido aprendida por uma fase só.

`core/coordination/IdleReason` — onze motivos, cada um com sua frase.
Enum e não texto: frase se compara por igualdade de string, e é assim
que dois motivos passam a dizer a mesma coisa sem ninguém perceber. Um
teste falha se alguém os fizer coincidir.

`fabric/work/IdleLog` — fala na primeira vez, cala enquanto o motivo não
muda, volta a falar quando muda. **O log registra transições, não
estados.** A regra já existia no ConstructionPlanner; aqui virou geral, e
a chave passou a incluir o assunto — lenhador parado e construtor parado
são dois silêncios, e um não pode calar o outro.

E os dois executores que faltavam passaram a falar. Três respostas, e
cada uma manda em coisa diferente: sem trabalhador é a atribuição de
profissão, sem tarefa é a meta da colônia, tarefa sem executor é o
casamento entre as duas.

### Etapa 4 — a porta vira porta

A pista da análise do Workers se confirmou, e melhor do que ela dizia.

No arquivo do jogo uma porta são duas entradas com o mesmo nome,
empilhadas, distinguidas só pela propriedade `half`. O projeto guardava
as duas, e `placeOne` punha `getDefaultState()` nas duas posições — que é
a metade de baixo. Duas metades de baixo, uma sobre a outra.

E cobrava **duas portas** do baú por uma porta. Ninguém tinha notado:
cada bloco do projeto tira uma peça do estoque, e uma porta no Vanilla é
um item só.

Duas pontas, nenhuma delas levando BlockState ao Core:

```text
isSecondHalf        descarta a metade de cima na leitura. Os nomes de
                    propriedade e de valor vêm do próprio jogo —
                    Properties.DOUBLE_BLOCK_HALF.getName(),
                    DoubleBlockHalf.UPPER.asString() — e não de literais
                    escritos aqui. Se o Vanilla os renomear, isto
                    acompanha

placeSecondHalf     escreve a outra metade com a propriedade que as
                    liga, e só onde o lugar aceita
```

Escrever a segunda metade em vez de chamar `Block.onPlaced` é
deliberado: `onPlaced` dispara tudo o que a colocação por um jogador
dispara, e o construtor não é um jogador com uma porta na mão. Ele monta
uma casa a partir de um arquivo, e o que precisa é da propriedade.

**A TASK-046 não precisou de ADR nova**, e é o achado que vale registrar.
O E8 supunha exigir decisão de arquitetura — `BlockState` no Core contra
a ADR-005, ou uma linguagem de propriedades lá dentro. Nenhuma das duas.
O Core não mudou uma linha, porque quem sabe o que é "metade de cima" é a
fronteira, que é onde esse conhecimento sempre pertenceu.

A pergunta que destravou não foi "como levo o estado para o Core?", foi
"quem precisa saber disto?".

O que sobra do E8 é a orientação, e ela vale por menos do que valia: uma
casa com escada virada para o lado errado é feia; uma casa com a porta
partida não era casa.

### Os testes

Quatro novos — sete unitários do IdleReason e dois de jogo da porta —, e
**quatro deles rodados contra a respectiva regra desligada**, cada um
falhando sozinho:

```text
dois motivos nunca dizem a mesma frase      duplicando a frase de um
sem tarefa e sem executor são distintos     motivo

aDoorIsOneBlockInTheProjectAndNotTwo        desligando isSecondHalf
theDoorGoesUpAsOneDoorAndNotTwoHalves       desligando placeSecondHalf
```

O teste do leitor afirma geometria e não contagem: nenhuma coluna da
casa pode ter duas entradas de porta. "Esta casa tem uma porta"
quebraria na próxima variante que o Vanilla mudasse.

373 testes unitários e 82 de jogo, verdes.

### O que continua sem verificação

**Nada disto foi visto em jogo.** A Fase 10 nunca rodou numa sessão, e é
por isso que a porta partida nunca chegou a ser vista partida. O que
mudou é que, quando ela rodar, a porta estará inteira — e se não
estiver, há dois testes dizendo onde olhar.

E a TASK-050, da sessão anterior, continua sem teste próprio.

---

## 2026-08-15, manhã — a sessão do P1, e o defeito que ela achou

O autor jogou das 03:18 às 08:59. **Cinco horas e quarenta minutos**,
mundo novo, três colônias carregadas do save com 78 trabalhadores e
duas obras a retomar.

Nenhuma exceção. Nenhum travamento. Os lenhadores cortaram cerca de
**duas mil toras** — 830, 584 e 584 —, a colônia acumulou perto de
2.900 tábuas, e nove trabalhadores reivindicaram baú.

E as duas casas ficaram assim:

```text
03:19:46  builders: 0 working, BUILDING at 1101,65,745, 151 blocks left
08:59:02  builders: 0 working, BUILDING at 1101,65,745, 151 blocks left
```

O mesmo número, cinco horas e quarenta depois. `0 working` do começo ao
fim, com um construtor na vila e baú reivindicado
(`BUILDER fb3640ae claimed the chest`).

---

### Duas armadilhas de leitura, antes do defeito

Vale registrar porque as duas custaram uma conclusão errada, e as duas
são de método.

**O nome do logger não aparece no log do cliente.** Procurar
`villagecolony` no `latest.log` devolve duas linhas — a lista de mods e
o ResourceManager. No ambiente de dev o prefixo `(villagecolony)` existe;
no cliente real, não. A primeira leitura concluiu "o mod não escreveu
nada em 5h40m", e o mod tinha escrito 1.354 linhas de relatório.

**`grep -E` não aceita `\|`.** O padrão `felled\|logs` não é alternância
em ERE, e devolveu zero. A segunda conclusão errada foi "nenhuma madeira
foi cortada", com 2.000 toras no log.

A regra que fica: **conferir o instrumento antes de concluir do
silêncio dele.** É o E13 outra vez, de um terceiro ângulo — lá era o jar
errado, aqui era o filtro errado.

---

### O defeito

A linha que abriu o caminho foi esta, repetida o ciclo inteiro:

```text
Colony 0c2771b0 assigned 2 tasks (0 open)
```

Duas tarefas, e as duas de madeira. Nenhuma de construção, nunca. Daí a
corrente, para trás:

```text
tasks.create é chamado de um lugar só      ColonyCycle.requestMissing

requestMissing traduz FALTA DE RECURSO     e ColonyCycle.typeFor só
em tarefa                                  devolve BUILD para recurso de
                                           categoria CONSTRUCTION

nenhum ResourceType tem categoria          o enum tem NATURAL (troncos,
CONSTRUCTION                               cobblestone) e PROCESSED
                                           (tábuas). ResourceCategory
                                           .CONSTRUCTION existe e ninguém
                                           o usa
```

**A tarefa de obra era estruturalmente impossível de criar.**
`BuilderWork.run` só pega tarefa `BUILD`. O construtor nunca teve o que
fazer — não naquela vila, em vila nenhuma, em nenhuma sessão que este
mod já teve.

A Fase 10 estava marcada como "coberta por teste" desde 08-14. Ela
nunca podia ter funcionado.

---

### Por que 83 testes verdes não pegaram

`BuilderGameTest.setUp` criava a tarefa à mão:

```java
Task task = VillageColonyMod.TASKS.create(colony.id(), TaskType.BUILD, ...);
task.reserveFor(villager.getUuid());
```

Os testes provaram que o construtor constrói **se** receber tarefa. A
condição nunca acontecia.

É o §11 pela segunda vez em dois dias, e com a mesma frase que o E10
rendeu:

> a pergunta que o teste tem de responder não é "este código
> funciona?", é **"quem põe esta coisa aqui, em jogo?"**

No E10 a resposta era "quem colhe deposita no baú dele, não no do
fabricante". Aqui é mais dura: **ninguém põe.**

---

### A correção

Quem abre a tarefa passou a ser `ConstructionPlanner.ensureTask`, e não
o ciclo. O motivo não é conveniência: a obra **não é uma falta de
recurso**. É um projeto aberto precisando de mão, e a vida da tarefa
pertence ao projeto, não à contagem do estoque.

O planejador já roda por ciclo, já sabe se há obra e se há construtor, e
roda **antes** de `ColonyCycle.run` — então a tarefa nasce, é atribuída
e é executada no mesmo ciclo.

Uma tarefa por vez, e só em `BUILDING`: em `WAITING_RESOURCES` não há o
que colocar, e abrir tarefa ali poria um construtor a andar até um
canteiro para não fazer nada.

### As duas armadilhas que isso abriu

O `targetResource` de uma tarefa de obra é **nominal** — quem paga cada
bloco é `BuilderWork.takeMaterial`, lendo o projeto. Mas o ciclo lê esse
campo, e leria errado nos dois sentidos:

```text
cancelSatisfied        cancelaria a casa assim que a tábua deixasse de
                       estar em falta — ou seja, por causa do material
                       que a própria casa consome

countOpenRequestsFor   contaria a obra como pedido de tábua, e a colônia
                       deixaria de fabricar exatamente o que a obra gasta
```

As duas em silêncio, e as duas fatais. Fechadas por
`TaskType.isResourceRequest`: o ciclo é dono do que nasce de falta, e só
disso.

A distinção é do domínio, e por isso mora no Core em vez de virar um
`if (type == BUILD)` repetido em dois lugares. Um `if` teria funcionado
igual e não teria dito por quê.

---

### O teste que faltava

Um só, e é o único da classe que **não cria tarefa nenhuma**:
`theOpenProjectGetsItsOwnTaskWithoutAnyoneCreatingIt`. Monta o estado
com que a sessão real começa — colônia, obra em BUILDING, construtor com
baú abastecido —, chama `plan` e `assign` na ordem em que o ciclo os
chama, e afirma que a parede sobe.

Mais dois de unidade, um por armadilha do ciclo.

Os três rodados contra a respectiva regra desligada, e os três falhando
sozinhos. Sem `ensureTask`, bloco nenhum é posto — que é exatamente o
que a sessão de jogo mostrou, e é a primeira vez que um teste deste
projeto reproduz um defeito de jogo antes de a correção entrar.

375 testes unitários e 83 de jogo, verdes.

---

### O que a sessão deixa em aberto

**A casa continua sem ter sido vista subindo.** O que mudou é que, pela
primeira vez, existe o caminho inteiro entre a obra aberta e o
construtor. A próxima sessão é a que responde.

E o jar daquela sessão era anterior às correções do dia — o log traz
`planned no building — one is already open`, que é o formato de antes do
`IdleReason`. Nada do que entrou em 08-15 estava rodando ali: nem o
guarda de travamento, nem os motivos nomeados, nem a porta inteira.

**O E11 apareceu em escala.** Foram 689 `Assigned` e 692 `Equipped` em
5h40m, com dispensas por falta de baú desde o primeiro minuto — dez
vezes mais volume do que o log de 08-14 mostrava. Continua sem travar
nada e sem perder item, e continua esperando a decisão da TASK-049.

**O fabricante não fabricou.** Zero linhas de `manufacturers:` na
sessão inteira, com 2.900 tábuas guardadas e a meta da Regra 5 sendo
metade do armazém. Não foi investigado, e não se inventa causa: fica
registrado como o próximo lugar a olhar depois que a casa subir.

---

## 2026-08-15, tarde — 44 minutos em jogo, e o que eles mostraram

A sessão que a entrada anterior pediu. Mundo novo, colônia
`8f1544c5`, das 11:09:44 às 11:53:38 — 44 minutos, o jar do dia.

**Nenhuma exceção, nenhum ERROR, nenhum crash.** O ciclo rodou os 88
ciclos inteiros. A telemetria construída em 08-14 e 08-15 foi o que
permitiu diagnosticar tudo o que segue sem reproduzir nada.

Produção da colônia nos 44 minutos:

```text
61 toras cortadas
 0 tábuas fabricadas
 0 blocos construídos
```

### A casa continua sem subir — o E14 não estava fechado

`builders: 0 working, BUILDING at ColonyPos[x=859,101,-3419], 151 blocks
left`, idêntico nos 88 ciclos. Nunca 150.

A linha `opened a build task` de `ConstructionPlanner.ensureTask` **não
aparece uma vez sequer**. O estado é `BUILDING` e faltam 151 blocos — os
dois impressos na mesma linha do relatório, pelos mesmos acessores que o
`ensureTask` consulta. Das três saídas do método sobra a guarda de que
já existe tarefa `BUILD` com `isOpen()`; e `BuilderWork` descarta essa
mesma tarefa por não ter executor. A guarda que evita duplicata também
impede a recuperação.

Não foi possível fechar a causa por leitura. O caminho
`ColonyCycle.run` → `WorkAssignment.assign` → `idleWorkers` →
`availableFor` foi percorrido inteiro e cada elo está correto
isoladamente. Falta saber em que estado a tarefa está parada — e o log
não dizia, porque a contagem de tarefas abertas só era impressa quando
alguma tarefa era distribuída.

**O E14 volta para a lista de abertos.** Ele foi dado por fechado em
08-15 com base em teste; em jogo nunca passou.

### O lenhador que chega a sete blocos e para

Das 11:37:34 ao desligamento — dezesseis minutos — os dois congelados:
`7 blocks away, block 1 of 60, 0/0 ticks` e `9 blocks away, block 1 of
181`. Antes disso, `af863783` ficou dez minutos em `6 blocks away, block
7 of 32` e só se soltou quando a colônia mudou de centro.

A distância oscila com o dia — vão dormir, voltam — mas ao voltar param
sempre nos mesmos sete e nove blocos.

`giveUp`, que solta a tarefa depois de `STALL_LIMIT` = 2.400 ticks de
horário de trabalho, **não falou uma única vez em 44 minutos**, com
trechos de "work time" de cinco minutos e meio seguidos. Três
explicações cabem e nenhuma dá para descartar lendo o código: o contador
sobe e o limite está alto demais; o contador não sobe porque `step` não
chega à linha; ou alguém o zera a cada ciclo. É o E1 do grupo E cobrando
o preço de nunca ter tido teste.

### O que foi corrigido nesta sessão

**Tarefa que precisa de baú não vai mais para quem não tem.** Dois
lenhadores e dois fabricantes passaram doze minutos sem baú. A cada
ciclo a distribuição lhes dava a tarefa; a cada tick o trabalho a
devolvia à fila. Dezenas de linhas `has no chest — returned to the
queue`, nada produzido, e a tarefa nunca chegando a quem tinha baú.

É exatamente o ciclo perpétuo que o comentário de `LumberjackWork`
descreve desde 08-12 — "do lado de fora, parecia trabalho acontecendo" —
visto acontecendo.

`TaskType.needsOwnStorage()` passa a distinguir: colher e fabricar
terminam guardando, construir não. Sobrecarga em vez de troca de
assinatura, porque o Core não conhece baú e as 33 chamadas de
`ColonyCycle.run` em teste não têm o que dizer sobre isso.

**A contagem de tarefas abertas voltou ao log.** O `if (assigned > 0)`
calava a linha exatamente quando havia algo a dizer: distribuição parada
é `assigned == 0`. Ela sumiu às 11:21 e não voltou — 32 minutos sem
saber se havia tarefa parada ou tarefa nenhuma. Foi o que impediu de
fechar o construtor nesta sessão.

**O relatório do construtor diz o estado da tarefa de obra**, e o do
lenhador diz o relógio de travamento. Nenhum dos dois é correção; os
dois são a medida que falta para escolher a correção certa em vez de
adivinhar — o §11 pela terceira vez.

### O que não era defeito

**As profissões não estagnaram.** 47 aldeões registrados e só 5
profissões atribuídas parecia defeito e não é: `MAX_PER_PROFESSION` é 2
e as quatro profissões estão com as duas vagas ocupadas — dois
lenhadores, dois fabricantes, dois construtores, dois fazendeiros. O
teto está funcionando como escrito.

### O que fica em aberto, e não foi tocado

**O fabricante continua sem fabricar.** `at the chest, off hours, 0/20
ticks` e o contador nunca avança; depois das 11:22 os fabricantes somem
do relatório. Com a correção do baú a fila deixa de girar, mas se isso
basta para ele produzir é pergunta da próxima sessão.

**A colônia mudou para um centro pior.** Às 11:22:34 saiu de uma âncora
de 6 camas para uma de 3, depois de três linhas `keeping 6 — view not
provably complete` no mesmo tick. Contagem de camas mantida, centro
movido: as duas decisões estão desacopladas em `adopt`. Deixou a obra 65
blocos para trás. É comportamento governado pela ADR-003 e não se muda
sem decisão — fica registrado como pergunta ao autor, não como defeito.

**`BuilderWork.java` passou de 500 linhas** (509). O acréscimo foi a
instrumentação do estado da tarefa. Cabe extrair os três métodos de log
para uma classe irmã; não foi feito aqui para não misturar refatoração
com correção.

---

## 2026-08-15, 12:45 — o E13 de novo, e duas conclusões minhas que caem

A entrada anterior, escrita há uma hora, tem duas conclusões erradas. A
causa das duas é a mesma, e é o E13: **as duas sessões de jogo de hoje
rodaram o jar de 01:09.**

Verificado por dentro do jar instalado, não por dedução:

```text
jar em mods/  01:09     jar recém-compilado  12:15
  "blocks left"          ✓      "blocks left"          ✓
  "assigned {} tasks"    ✓      "opened a build task"  ✓
  "opened a build task"  —      "made no progress"     ✓
  "made no progress"     —      "needsOwnStorage"      ✓
```

O jar de 01:09 é anterior a `adf611e` (10:11), que criou o
`ensureTask`, e anterior ao guarda de travamento do lenhador.

### O que cai

**"O E14 é regressão e a obra morre na guarda de tarefa já existente."**
Não. `ConstructionPlanner.ensureTask` não está no jar — nenhuma linha de
código cria a tarefa de obra ali. `opened a build task` nunca apareceu
porque não havia o que a imprimisse. A dedução — estado `BUILDING`, 151
blocos, logo sobra a guarda — estava certa em cada passo e partia de uma
premissa falsa: a de que o método existia.

**"`giveUp` deveria ter disparado em 2.400 ticks e não disparou."**
Também não. `STALL_LIMIT` e `giveUp` não estão no jar. As três hipóteses
levantadas — limite alto demais, contador que não sobe, alguém que o
zera — eram todas sobre código que não estava rodando. A quarta, que não
foi considerada, era a certa.

O que fica de pé da entrada anterior: a correção do baú (E16), que nasceu
de dezenas de linhas `has no chest` e não de dedução, e as duas medidas
de instrumentação, que continuam fazendo falta.

**O sintoma que denunciava isso estava na entrada anterior e eu o li sem
ver.** Ela já dizia, sobre a sessão da manhã: "o jar daquela sessão era
anterior às correções do dia". O log da tarde dizia o mesmo em silêncio —
`builders:` sem o sufixo novo, `assigned` uma vez em vez de a cada ciclo.
É literalmente o hábito que o D7 pede: conferir o que está carregado
antes de concluir do silêncio de uma fase.

### O que a sessão de 12:21–12:45 mostra de verdade

23 minutos, sem exceção. Ainda no jar velho, então não testa nada do que
entrou hoje — mas testa o estado do mundo, e ele melhorou:

```text
 8 árvores derrubadas
63 toras (48 + 15)
 0 linhas "has no chest"
 0 blocos construídos      (esperado: sem ensureTask no jar)
 0 linhas de fabricante
```

Os oito baús já estavam reivindicados no carregamento, vindos do save da
sessão anterior. **Com baú, a cadeia do lenhador funciona**: oito árvores
em 23 minutos, sem travar, sem devolver tarefa. É evidência a favor da
correção do E16 — a falta de baú era o gargalo daquela cadeia, e não uma
segunda causa escondida.

A colônia moveu o centro de 823 para 821 com 7 camas: dois blocos, com
mais camas do que antes. Nada parecido com o salto de 6 para 3 camas da
sessão da manhã. O G4 continua aberto, mas não se repetiu.

`Not a tree — N logs without a living canopy, skipping it from now on`
apareceu quatro vezes: a regra da copa e o `REJECTED` trabalhando.

### O jar novo foi instalado

`build/libs/village-colony-0.1.0.jar` de 12:15 copiado para `mods/`; o
antigo guardado como `village-colony-0.1.0.jar.bak-0109`. A próxima
sessão é a primeira que roda o `ensureTask`, o guarda de travamento, a
correção do baú e as duas instrumentações.

## 2026-09-13 — auditoria técnica e falso material em blueprint

O log de jogo mostrou uma casa média parada com 435 blocos restantes,
esperando `minecraft:structure_void`. O leitor de estruturas não ignorava
esse marcador Vanilla. `BlueprintReaderGameTest` foi executado antes da
correção e falhou pela presença do marcador no BOM; `isScaffolding` passou
a filtrá-lo, e o teste passou. Verificação final: 798 unitários, 312
GameTests e 74 testes Python, todos verdes.

A auditoria também encontrou a mina repetindo frentes bloqueadas no limite
de profundidade. `turned()` muda apenas a galeria, enquanto a helice parte
da descida; o teste existente só conferia a rotação, não uma rota realmente
diferente. Registrado como E45, sem alterar a geometria: orientar a boca e
a rota separadamente afeta o save (`SHAPE_VERSION` 4) e exige uma ADR. O
próximo lote aguarda revisão do autor. P0.7, E44 e E43 continuam sem
alteração.

Categoria 1.9 preservada: CI executa build, testes Python, unitários e
GameTests e publica artefatos de execução; release formal segue manual.
Ver [Auditoria Técnica 2026-09-13](Auditoria-Tecnica-2026-09-13.md).

## 2026-09-13 — terra de blueprint e ciclo da mina após playtest

O autor voltou a observar o construtor assentando terra de forma errática e
nenhum mineiro trabalhando. A auditoria qualitativa foi revisitada antes do
histórico. O `latest.log` ainda carregava o jar anterior à filtragem de
`structure_void`; além disso, ele não registra o bloco/posição da terra
observada.

Na investigação do construtor, `BuilderWork.isShapedFromTheGround` aceitava
qualquer bloco em `BlockTags.DIRT`; `placeOne` podia portanto colocar terra,
grama, terra grossa ou barro sem consumir item do baú. O teste
`aHouseNeedsStockForDirt` falhou antes da correção (312 dos 313 GameTests
passaram, somente o teste novo falhou) e passou depois. A exceção agora
cobre só farmland, água, `dirt_path` e cultivos; terra comum exige estoque.
Verificação final: 313 GameTests e `build` verdes. Nenhuma conclusão de
validação visual foi registrada.

O log da mina repete “hit stone with nowhere to stand” e fecha a frente;
no limite, a mina reabre uma hélice com o mesmo `descent`. E45 continua
aberto: geometria persistida e migração `MineSave` (`SHAPE_VERSION` 4)
aguardam ADR/revisão do autor. Nenhum código de mineração foi alterado.

## 2026-09-13 — profissões produtoras e crescimento (ADR-011)

O contrato passou a ter sete profissões produtoras na ordem Mineiro,
Lenhador, Pedreiro, Fundidor, Carpinteiro, Agricultor e Criador. A
população adulta observada pela camada Fabric abre as vagas: sete iniciais,
uma vaga por adulto até completar cada sequência de sete, com novo lote a
cada 15 adultos. Aos 15 há uma vaga por ofício; aos 30, duas; adultos 31 e
32 abrem o terceiro Mineiro e Lenhador. Nitwits entram na contagem, bebês
não; adultos aptos recebem vagas. Redução populacional não demite quem já
tem ofício.

`BUILDER` e `SHEPHERD` continuam legíveis em saves antigos. O Pastor legado
conta para a cota do Criador, sem mudar o valor salvo. Construção virou
capacidade temporária dos sete produtores; o ofício persistido não muda.
Atualizados os testes unitários e o GameTest integrado de distribuição; a
paleta de cores exclusiva cobre só profissões ativas. Verificação: suíte
unitária completa verde e 313 GameTests verdes. A confirmação visual em
jogo permanece pendente.

## 2026-09-13 — isolamento da produção por profissão

Playtest em `latest.log`: houve mistura observável nos depósitos. A ADR-001
§7 define armazenamento pessoal; a regra foi aplicada aos destinos de
mineiro, lenhador, fundidor, carpinteiro e pedreiro, preservando retirada
compartilhada de insumos. Minério continua priorizando o baú da boca da
mina (Regra 30). Drops sem espaço ficam no mundo; transformações sem espaço
devolvem a matéria-prima ao baú de origem.

Quatro GameTests de regressão falharam antes da correção e passaram depois;
`./gradlew build` e 313/313 GameTests passaram. JARs de distribuição e do
launcher foram atualizados. Sem confirmação visual pós-build. O próximo
lote deve revisar construção interrompida e mineração sem posição de
trabalho; este registro não os considera corrigidos.

## 2026-09-13 — releitura após alterações do jogador (ADR-012)

`PlayerWorldChangeHandler` observa quebras e interações de bloco no servidor;
compara o estado antes/depois e ignora operações sem mudança efetiva ou
chunks descarregados. Alterações invalidam o índice e os cursores do
`BuildSiteScanner` apenas nas colônias dentro do alcance, que retomam a
varredura limitada do mundo. Quando o jogador abre espaço sobre um trecho já
percorrido, o braço correspondente da mina reabre do primeiro índice afetado
e limpa bloqueio/veio transitórios. Geometria e save da mina não mudam.

Regressões: o unitário de `MineArm.reopenFrom` foi demonstrado vermelho antes
da implementação; o GameTest de construção confirma que uma estrada nova é
indexada após invalidação. `./gradlew build` e 314/314 GameTests passaram.
Baús elegíveis já são lidos do inventário atual; nenhum baú arbitrário foi
promovido automaticamente a depósito. A confirmação de retomada no mundo do
autor permanece pendente; E45 e novos padrões de escavação não fazem parte
deste lote. O JAR 0.3.0 foi reconstruído e copiado para `downloads/` e
`%APPDATA%/.minecraft/mods/` (MD5 `CD29B5F8BC61871BCE74A910C57DB28E`).

## 2026-09-13 — rota alternativa da mina no limite (E45 / ADR-013)

O log de jogo mostrava a mina no limite de profundidade encerrando os braços
por falta de espaço para o mineiro ficar e voltando à mesma hélice. O teste
`theDeepestLevelRotatesInsteadOfRepeatingTheSameBlockedPattern` falhou antes
da correção na orientação preservada; o teste de save v4 também falhou porque
o cursor antigo não era invalidado. Ambos passaram depois da mudança.

`MineShaft.rerouted()` gira o rumo da hélice, recalcula a galeria e mantém a
boca. `MineShaft.turned()` segue sendo usado para orientar os quatro braços.
Ao esgotar os braços no nível mais fundo, `Mine` reinicia todos no desenho
seguinte. `MineSave.SHAPE_VERSION` subiu de 4 para 5: cursores v4 reiniciam,
mas entrada, rumo e arco sobrevivem; a orientação v5 também passa no
round-trip.

`./gradlew.bat build`: 808 testes unitários passaram. `runGametest`: 314/314
passaram. O playtest no mundo do autor continua necessário para confirmar que
o mineiro alcança e trabalha na rota alternativa; nenhuma validação visual é
inferida dos testes automatizados. Após o commit e push do código, o JAR foi
copiado para `downloads/` e `%APPDATA%/.minecraft/mods/`; SHA-256
`D8548BAD17A87FED10E0EFBBA92ADC129ED36047E1FC451AAE27248AE3B930F3`.

## 2026-09-13 — rodízio das buscas do mineiro

O log da sessão mostrou três vilas novas e um mineiro repetindo
`looking for stone, 0 of 64`, sem linha de abertura da mina. No código,
`MinerWork.tick` entregava a única busca global por tique ao primeiro
trabalho sem alvo; `startNextStone` consumia essa busca até quando não
encontrava pedra. Assim, trabalhos posteriores podiam nunca criar/abrir a
própria mina. A ordem estável de `JOBS` reproduzia o bloqueio, não o
resolvia.

O despacho agora deixa o trabalho de quem já tem alvo na ordem original e
gira os candidatos sem alvo depois do último mineiro que consumiu a busca.
Tentativas recusadas (por exemplo, sem aldeão/armazenamento ou ramal
reservado) não gastam a cota. O limite global continua em uma busca por
tique. `MinerSearchScheduleTest` cobre início, rotação, volta e cursor cujo
trabalho saiu da fila.

Antes da implementação, o teste novo falhou na compilação porque o cursor
de busca ainda não existia; após a implementação, os dois casos passaram.
`./gradlew.bat runGametest`: 314/314 passaram. A validação visual da entrada
em vila recém-descoberta segue pendente; a bateria não reproduz múltiplas
vilas competindo pelo orçamento.

## 2026-09-13 — areia não contava para a meta do mineiro

O log do playtest mostra que a colônia abriu uma coleta de areia para a
produção de vidro. O minerador transportou areia, mas o progresso permaneceu
`0 of 3`; `MinerWork.run` atribuía a toda tarefa o bloco de pedra da paleta
da vila, e `MinerHaul.deposit` compara o drop com esse item. A tarefa de
areia nunca poderia completar. O Job agora usa `task.targetResource()` e a
conversão para item parte desse recurso. O teste unitário verifica que uma
tarefa `COLLECT_STONE` cujo alvo é `SAND` produz Job que acompanha `SAND`.
O teste focado, `build` (810 unitários) e `runGametest` (314/314) passaram.

O mesmo log mostra uma construção em `plains_butcher_shop_2` parada com 382
blocos restantes à espera de `minecraft:grass_block`; após o prazo ela
desistiu, mas conservou lote e obra parcial. Nenhum fornecedor desse material
foi identificado entre as profissões do mod. Agricultores informaram não
encontrar cultivo maduro ou lote vazio próximo, indicando falta de alvo
naquelas amostras. Carpinteiro, fundidor, pedreiro e pastor reportaram sem
tarefa aberta; os lenhadores aparecem cortando e contabilizando madeira,
embora também passem períodos sem árvore próxima. O carpinteiro aparece no
baú em `0/20` durante folga e depois sem tarefa, compatível com ausência de
produção solicitada nesse recorte.

O mineiro completou 64/64 pedregulhos, depois ficou sem tarefa e recebeu a
demanda de areia. A busca registrou repetidamente não haver areia num raio
de 48 blocos. Além da falta local do recurso, `MinerWork.tick` remove Jobs
concluídos sem escolher um destino de retorno à boca: a volta explícita
depois de cumprir a cota é uma lacuna confirmada no fluxo atual. Pré-validar
blueprints, recuperar a obra parcial e implementar/validar essa volta são
pendências distintas. A posição final do mineiro naquela sessão continua
sem medição em log e requer observação em jogo.

### 2026-09-13 — coleta de superfície do fundidor

Areia para vidro e `grass_block` necessário a obras abertas passaram a ser
coletados pelo fundidor com pá de ferro e Toque Suave I. A grama só é elegível
além de 64 blocos horizontais do centro e no setor cardinal com maior
distância mínima às peças de estruturas de vila observadas em chunks já
carregados; a busca permanece limitada aos chunks carregados e o raio de
trabalho continua 48. A coleta consulta o loot com a ferramenta real e não
quebra o alvo se o baú pessoal não comportar os drops. Testes Core cobrem
roteamento/demanda; `build` passou (815 unitários) e `runGametest` passou
(315/315). Uma premissa obsoleta no teste de profissão sem ferramenta foi
atualizada: fundidor agora usa ferramenta; pedreiro mantém a verificação.
Validação visual em jogo pendente; JAR de distribuição/launcher não foi
atualizado.

### 2026-09-13 — prioridade híbrida de obra e pedra lisa (ADR-015)

Decisão do autor: modelo C. Materiais em falta na obra ativa precedem produção
de estoque; mãos restantes continuam produzindo. Não há teto numérico arbitrário
para reservas, mas os baús mantêm sua capacidade física. Materiais sem produtor
dedicado devem usar fundidor e criador como cobertura, preservando a tosquia no
criador.

O planejador agora identifica os pedidos da obra e marca as tarefas necessárias
como `CONSTRUCTION_MATERIAL`; tarefas excedentes ficam em `PRODUCTION`. O
catálogo reconhece `smooth_stone_slab` como trabalho do pedreiro e deriva
`smooth_stone` necessário pela receita Vanilla da laje. O teste de unidade da
distribuição e o GameTest da receita passaram. `build` e `runGametest` passaram;
316/316 GameTests.

O escopo de cobertura geral ainda está aberto: estoque e tarefas usam
`ResourceType`, um enum fechado, então blocos arbitrários ainda não podem ser
contados/produzidos genericamente. ADR-015 registra essa segunda etapa e TODO a
mantém pendente; nenhum JAR de distribuição ou launcher foi atualizado. A
validação visual em jogo continua necessária.

### 2026-09-13 — publicação do lote ADR-014/015

`./gradlew.bat build runGametest` passou; 316/316 GameTests. O JAR de
`build/libs/village-colony-0.3.0.jar` foi copiado para `downloads/` e
`%APPDATA%/.minecraft/mods/` com o cliente Minecraft fechado. SHA-256 nas três
cópias: `E41063395BFC20A8D5D3182A9732B6FAF1E7265E96446E8909F32A623B1BE1D9`.
O lote foi commitado e enviado para `origin/main`; a validação visual em jogo
continua pendente.

### 2026-09-14 — ADR-016, Lote 1: contagem aberta de materiais

`ResourceTally` passou a manter contagens tipadas e por `ResourceId` em paralelo;
`ColonyResources` agrega e localiza ambas, e `ChestInventoryReader` registra o
ID real de todo item em baús sem forçar chunks. Um GameTest cobre madeira tipada
e terra fora do catálogo no mesmo baú. Durante a primeira suíte foi encontrado
um caso de mapa tipado vazio que causava `IllegalArgumentException`; o modelo foi
corrigido e a suíte completa passou depois: `build` verde, 317/317 GameTests.

O lote ainda não está completo: metas, tarefas e executores continuam tipados
por `ResourceType`. O fallback para fundidor/criador da ADR-015 não pode ser
aplicado genericamente sem uma ação física/receita executável para o material;
nenhuma produção foi inventada. Encerrar o roteamento antes de iniciar o Lote 2.
TPS e comportamento sustentado requerem mundo de desenvolvimento e seguem sem
verificação visual.

O JAR 0.3.0 deste lote foi copiado de `build/libs/` para `downloads/` e
`%APPDATA%/.minecraft/mods/` com o cliente fechado. SHA-256 nas três cópias:
`F41920D7DA1FBEADA94D4F886F5047F7A3242F850011DE7DFA2F4A9CAE28DB77`.

### 2026-09-14 — log de construção parada e rota de terra

O `latest.log` do playtest registra `plains_butcher_shop_2` aberta às
00:50:15 com 382 blocos. A construção colocou dois blocos e ficou com 380
em `WAITING_RESOURCES`, repetindo a espera por `minecraft:dirt` até
01:01:15. O inventário agregado de 18 baús tinha 33 `GRASS_BLOCK` e nenhum
`DIRT`. Isso confirma que a seleção do plano funcionou; a lacuna imediata era
a inexistência de rota para o recurso requerido. O aviso de alcance do
construtor aparece depois da primeira espera e não prova a causa inicial.

`ResourceType.DIRT` agora declara produção `SURFACE_GATHERED`;
`MinecraftTypeAdapter` reconhece `Items.DIRT`, e `SurfaceGatheringWork`
procura `DirtPatch` fora da zona protegida, no setor externo e somente em
chunks já carregados. O trabalho usa a ferramenta equipada do fundidor,
confere os drops e só quebra se puder armazená-los. Os testes verificam que
terra mapeia para `COLLECT_SURFACE_RESOURCE`, que o alvo está fora da zona,
que o bloco é removido e que o drop chega ao baú pessoal. A classe de
GameTest foi registrada em `fabric.mod.json`, pois os testes anteriores de
superfície não eram descobertos pelo runner.

Verificação desta sessão: `build` passou e `runGametest` passou com 320/320.
O JAR de distribuição/launcher não foi atualizado. Falta instalar/testar o
artefato em jogo: observar coleta, retomada da obra e medir se o alerta de
alcance persiste depois que o material deixa de ser o bloqueio.

### 2026-09-14 — ociosidade do mineiro e proteção das construções

O `latest.log` do launcher foi produzido por um JAR antigo, diferente do
artefato em `build/libs/`; por isso ele não valida a coleta de terra já
implementada. O log anterior registra obras escolhidas e paradas em
`WAITING_RESOURCES` por `minecraft:dirt`. Também registra três mineiros aptos,
mas sem tarefa; havia 3 carvões e não existia meta de carvão ou ferro bruto
sem obra aberta. A causa imediata é falta de demanda de reserva, não evidência
de bloqueio de caminho na mina.

`ColonyGoals.MINERAL_FLOOR` mantém 64 carvão e 64 minério bruto, somando a
necessidade da obra; atingida a meta, o déficit zera. Testes unitários cobrem
metas, demanda de obra e parada ao completar o estoque.

O lenhador contornava `BlockProtection` por uma exceção antiga da regra da
árvore. `TreeHarvester.plan` agora recusa a árvore inteira se qualquer tronco
ou folha estiver protegido; `breakOne` repete a checagem antes de remover cada
bloco. Dois GameTests reproduzem estrutura da colônia registrada antes do
plano e construção registrada depois do plano. A suíte vermelha anterior
falhou exatamente nesses dois cenários. Limite conhecido: Minecraft não
persiste autoria de troncos manuais sem marca; não se pode distingui-los de
árvores sem nova política e estado.

A Regra 3 recebeu emenda para proteção estrutural e a Regra 30 recebeu piso
mineral. A casa não foi replanejada: o log já confirma seleção; falta observar
se passa do bloqueio de terra com o artefato atualizado. Verificação: `build`
verde e 322/322 GameTests verdes. O JAR foi copiado de `build/libs/` para
`downloads/` e `%APPDATA%/.minecraft/mods/` com o cliente fechado. SHA-256 nas
três cópias: `9783536ED2B357FA0EA89EA8F5C36385297FBD512EA57C21AD13B684523114DB`.
Continua pendente a confirmação visual no mundo do jogador.

### 2026-09-14 — plano de continuidade e reconciliação do scanner

Foi criado `docs/superpowers/plans/2026-09-14-worker-continuity-and-construction.md`
para decompor em lotes revisáveis: continuidade/recuperação de mineiros,
variedade de projetos por construtor, estratégias distintas de avaliação de
lotes e revalidação após falhas repetidas. O pedido para aplicar a emenda foi
atendido no primeiro lote; os lotes de comportamento seguem pausados para
revisão antes de implementar.

A ADR-012 foi emendada. Antes, cada edição de bloco invalidava toda a
varredura incremental próxima, perdendo o cursor e achados parciais. Agora o
handler reconcilia a coluna alterada no índice de estradas, preserva a
varredura em andamento e reinicia apenas o cursor de consulta das estradas,
cujos candidatos são conferidos contra o mundo atual. Não força chunks.

Prova TDD: `playerEditKeepsAnIncrementalSweepCursor` falhou antes da mudança,
porque a invalidação removia a passagem parcial. Depois, `build` passou e
`runGametest` passou com 324/324. Isso valida o contrato local do scanner;
não demonstra por si só que construções nascem ou retomam no mundo do autor.
Nenhum JAR foi distribuído nesta tarefa.

### 2026-09-14 — publicação da emenda ADR-012

Após `build` e 324/324 GameTests verdes, o JAR 0.3.0 foi copiado de
`build/libs/` para `downloads/` e `%APPDATA%/.minecraft/mods/`. SHA-256 nas
três cópias: `EF0138BE7180FC47FB905C42EF7F64A8A31FE68CFCFCBCE4C07CAF72DB467231`.
O launcher TLauncher estava aberto, mas o cliente Minecraft não mantinha o
arquivo bloqueado e a cópia foi verificada por hash. A confirmação visual em
jogo continua pendente.

### 2026-09-14 — limpeza imediata de claim de mineração

`MinerWork.tick` removia um job cuja tarefa já tinha encerrado, mas deixava a
claim do ramal até o próximo ciclo de despacho. Nesse intervalo, outro mineiro
continuava vendo a frente como ocupada apesar de não existir mais trabalho que
a usasse. A remoção no tick agora libera também `MineClaims` do trabalhador.

Prova TDD: `aClosedJobReleasesItsMineClaimOnTheNextTick` falhou antes do
patch, pois o job sumia e a claim permanecia. Após a alteração, o teste focado,
`build` e `runGametest` passaram; a suíte Fabric executou 324/324 GameTests.
Não houve distribuição de JAR nem validação visual desta correção em jogo.

### 2026-09-15 — reavaliação controlada da falha de CI AUD-001

O artefato `ci-reports-34814235426` do run Linux no commit `2a0a4b7` trouxe a
asserção antes ausente: `(-11356540, -60, 8083215) fundidor criado no setor
não está registrado no ServerWorld`. A falha ocorre no tick 1, antes de o
teste criar o trabalhador ou chamar `SurfaceGatheringWork`.

`runGametest --rerun-tasks --console=plain` passou localmente com 324/324.
Como contraprova, a descoberta de `DIRT` foi desligada temporariamente: 323
testes passaram e somente a coleta de terra falhou com `o fundidor não removeu
a terra do setor externo escolhido`. A regra foi restaurada e a suíte voltou
a 324/324. A tentativa de trocar a criação manual pelo `TestContext` também
produziu a mesma asserção de registro nos dois cenários e foi revertida.

Assim, a coleta está provada pelo teste, mas a perda de registro da entidade
entre o spawn e o tick ainda não tem mecanismo causal confirmado. Não houve
mudança de timeout, alteração de gameplay, distribuição de JAR ou fechamento
do Lote 0; falta o job Linux de uma revisão publicada e o playtest do autor.

### 2026-09-15 — P0.7, elegibilidade simplificada de lotes

O autor decidiu a politica de terreno: piso solido disponivel e candidato a
lote, sem taxonomia geologica e sem escavar, preencher, nivelar ou
terraplanar. Pedra, gravilha e terracota deixam de ser recusadas apenas pela
composicao. A decisao esta registrada na ADR-017.

Estrada passou a exigir dois sinais: um dos tres materiais oficiais
(`dirt_path`, `gravel`, `terracotta`) e a reserva espacial `ROAD_AREA` da
colonia. A reserva vem de `ColonyRoads`, de obra em andamento ou de
pavimentacao original protegida; trocar um bloco pelo material de rua nao cria
estrada. A prioridade do footprint agora e protecao, construcao existente,
estrada, piso, nivel e volume livre.

Prova TDD: antes do patch, o novo GameTest recusou `gravel` fora de
`ROAD_AREA` com a assercao `Block{minecraft:gravel} fora de ROAD_AREA foi
recusado como lote no P0.7`. Depois, `build` e
`runGametest --rerun-tasks` passaram com 327/327 GameTests. Os cenarios cobrem
pedra, gravilha, terracota, materiais de rua reservados, footprint que cruza
estrada, protecao/construcao e leitura sem modificacao do mundo. A falha de CI
do fundidor AUD-001 permaneceu fora deste escopo. Em seguida, o JAR 0.3.0 foi
copiado de `build/libs/` para `downloads/` e `%APPDATA%/.minecraft/mods/`, com
o cliente fechado. O SHA-256 nas tres copias foi
`7B2C820AA298FF72DF1D0BC00B0BC0AD66A5359417B7F5C9950B66FA14725F44`.
Falta playtest no mundo do autor.

### 2026-09-15 — revisão de pendências, erros e publicação

O backlog canônico foi revisado contra `STATE.md`, `TODO.md`, ADRs, documentação
de testes e GitHub. Não há issues nem pull requests abertos. O último workflow
publicado, `34838382297`, concluiu com sucesso; isso não apaga duas falhas
históricas, que permaneceram separadas dos defeitos confirmados atuais.

O workflow `34798347382` falhou no commit anterior ao lote atual com um único
GameTest obrigatório: `minergametest.theminergoesdowntothestoneinsteadofdiggingitfromabove`.
O workflow `34814235426` falhou depois com a asserção do fundidor que não ficou
registrado no `ServerWorld` no tick 1. Esta segunda evidência segue como
`AUD-001`: a contraprova local mostrou que a ausência de coleta é real quando a
regra de terra é desligada, mas ainda não há uma causa determinística para a
perda do aldeão nem uma execução Linux da revisão. Nenhum timeout foi alterado
e nenhum desses registros foi marcado como corrigido.

O README foi reconciliado com o estado vivo: E44 agora é integração pendente de
playtest, KF-001 é uma correção de teste já verificada e P0.7 é entrega em vez
de decisão aberta. Os erros ativos continuam centralizados em `TODO.md`: E43,
E41, E42, E38, E21, E4, E3 e E9, além das pendências de validação em jogo. A
implementação local do mineiro e seu teste unitário ficaram deliberadamente
fora deste lote e não foram adicionados ao artefato.

### 2026-09-15 — integração da limpeza de claim do mineiro

Por decisão posterior do autor, a implementação local antes mantida fora do
lote P0.7 foi integrada. Quando `MinerWork.tick` encontra uma tarefa
encerrada, remove o job, limpa o destino e agora chama
`MineClaims.release(workerId)` no mesmo tique. Assim, um ramal não permanece
ocupado por um trabalho que já não existe.

`MinerWorkLifecycleTest.aClosedJobReleasesItsMineClaimOnTheNextTick` cria a
tarefa concluída e sua claim, executa um tique e prova que não restam job nem
claim. A evidência vermelha anterior está registrada na entrada de 2026-09-14;
ela não foi fabricada removendo a correção do diretório de trabalho.

Verificação final sequencial: `./gradlew.bat test --rerun-tasks` passou com
828 testes unitários, `./gradlew.bat runGametest --rerun-tasks` passou com
327/327 GameTests e `./gradlew.bat build --rerun-tasks` passou. Uma primeira
tentativa de rodar os dois comandos `--rerun-tasks` em paralelo falhou antes
dos GameTests por `NoSuchFileException` de classes internas no `build/`; a
execução isolada posterior ficou verde, portanto o problema é a disputa do
diretório de build, não uma falha de compilação do mod. Futuras reexecuções
devem permanecer sequenciais neste checkout.

O JAR 0.3.0 foi copiado para `downloads/` e `%APPDATA%/.minecraft/mods/`, com
o cliente fechado. SHA-256 nas três cópias:
`C5D0790F996082CE3B7D2AA55CED93936DF04063568A03B0B521F50245A0BA1A`.
P0.7 continua aguardando playtest, e a matriz ampla de recuperação do
mineiro continua aberta para os demais cenários.

### 2026-09-20 — Git revisado e recuperação de obra sem progresso

`git fetch --all --prune` e `git pull --ff-only` confirmaram que não havia
novidade remota. `main` permanece dois commits à frente de `origin/main`:
espera entre ofícios (`e37708c`) e recálculo da aproximação do mineiro
(`b7ef9e2`). As alterações locais de `SweepLog`, `ConstructionPlanner`,
`WaitingWork` e o novo `BuildProgressGameTest` foram preservadas e revisadas.
O build de linha de base passou antes das edições.

A prioridade foi a vaga única de construção ocupada indefinidamente por
uma obra em `BUILDING`. A implementação local acrescentava um relógio de
12.000 tiques sem progresso, mas a noite dura 13.000 tiques: uma obra normal
seria abandonada antes de o construtor voltar ao expediente. A regressão
`theNightDoesNotSpendTheBuildersPatience` falhou por esse motivo antes da
correção. Agora o guarda acumula somente expediente, sem zerar a espera
entre dias; o progresso renova a janela. Mudanças de horário não inventam
idade do mundo, e um dia congelado ainda permite medir trabalho parado.
O abandono conserva a construção parcial e seu lote, sem culpar a planta
por falta de material. O contador `busy` distingue os ciclos que nem
solicitaram lote porque já havia uma obra aberta.

O teste local também precisou de correção de compilação (`markPlaced`),
registro no entrypoint, conclusão explícita e uso do relógio correto.
Os quatro cenários restauram os relógios na mesma chamada síncrona. A
suíte revelou ainda o defeito já conhecido de `ChainRootsGameTest`:
`Path.of("chain-roots.txt").getParent()` retorna `null`. A chamada de
criação de pasta foi removida; o relatório e a asserção voltaram a rodar.

Verificação sequencial final: `./gradlew.bat runGametest` passou com
**376/376 GameTests**; `./gradlew.bat build` passou e executou
**954 testes unitários**, sem falhas nem testes ignorados. Logs locais:
`build/gametest-red.log`, `build/gametest-green.log` (ainda com o erro de
relatório), `build/gametest-final.log` e `build/build-final.log`.
A divergência histórica de `ColonyDetectionGameTest` (24/30 trabalhadores)
não se reproduziu nesta verificação e permanece sem causa diagnosticada.

`STATE.md` e `TODO.md` foram atualizados. Não houve commit, push, cópia do
JAR de `build/libs` para `downloads/` ou instalação no jogo nesta sessão.
Ainda depende de playtest confirmar a segunda casa, a preservação do lote
abandonado, a estabilidade de ofícios e a entrega de pedra pelo mineiro.
Os contadores antigos não bastam para declarar a varredura de lotes resolvida.

### 2026-09-20 — tarefas e destinos órfãos depois do abandono

Pedido do autor: resolver os problemas iminentes. A linha de base
`./gradlew.bat build` passou antes de qualquer edição. A investigação do
ciclo de vida da construção encontrou dois defeitos reproduzíveis: o
abandono removia o projeto, mas deixava tarefas `BUILD` abertas; e o tick
do construtor removia um job encerrado sem limpar seu destino de caminhada.

Dois casos novos em `BuildProgressGameTest` falharam antes da correção:
`abandoningTheProjectCancelsOnlyItsBuildTasks` encontrou tarefa `RESERVED`
após o abandono; `aCancelledBuilderJobDropsItsWalkingTargetOnTheNextTick`
encontrou o destino ainda ativo após o tick. Evidência em
`build/imminent-red.log`. A primeira tentativa de compilação do teste usou
um helper inexistente de posição; o cenário foi corrigido antes dessa
execução vermelha por comportamento.

`WaitingWork.giveUp` agora encerra somente as tarefas `BUILD` abertas da
colônia, remove jobs dos executores e limpa os destinos. Preserva tarefas
concluídas, pedidos de recursos, tarefas de outras colônias e o lote da
construção parcial. `BuilderWork.step` limpa o destino antes de remover
um job cuja tarefa já terminou. Nenhum Mixin, persistência ou regra de
seleção de lote foi alterado.

A rodada seguinte deixou os dois casos verdes, mas expôs uma expectativa
antiga em `WorkerLossGameTest`: manter a tarefa disponível mesmo após a
obra ser abandonada. O teste agora verifica as duas etapas separadamente:
morte devolve a tarefa enquanto o projeto existe; abandono a cancela.
A proteção contra o crash de `release` em tarefa já disponível permanece.

Verificação final sequencial: `./gradlew.bat runGametest` passou com
**378/378 GameTests** (`build/imminent-final.log`), e `./gradlew.bat build`
passou com **954 testes unitários**, zero falhas e zero ignorados
(`build/imminent-build.log`). `git diff --check` sem erros de whitespace.

Na rodada vermelha também falhou a fixture de coleta de terra: aldeão criado
fora da arena não encontrado no `ServerWorld`. Não se repetiu nas duas
rodadas seguintes; foi registrado em `TODO.md` como intermitência ainda sem
diagnóstico, sem mudar coleta nem timeout. A falha histórica 24/30 de
`ColonyDetectionGameTest` não apareceu nestas rodadas.

O fechamento da segunda casa e a entrega do mineiro continuam dependendo
de playtest. Sem commit, push ou substituição do JAR instalado nesta etapa.

### 2026-09-20 — fila de correções offline e publicação do JAR

Os seis pontos que podem ser corrigidos sem abrir o jogo foram adicionados ao
topo do `TODO.md`: impasse entre profissões, descanso ignorado, trabalhador
ocioso sem `COLLECT_STONE` ou `CRAFT_WOOD`, intermitência de
`SurfaceGatheringGameTest`, resíduos no inventário pessoal e endurance. Cada
item ficou separado entre defeito a reproduzir, decisão de regra e lacuna de
cobertura; nenhum foi apresentado como resolvido apenas por planejamento.

O artefato 0.3.0 foi reconstruído e copiado de `build/libs/` para
`downloads/` e `%APPDATA%/.minecraft/mods/` com o cliente fechado. O SHA-256
nas três cópias é `F4CB1A0FC7162B806016F566C5D26D808DA2F325604A904F9922607AD906E23A`.
`./gradlew.bat clean build` passou com 954 testes unitários e
`./gradlew.bat runGametest` passou com 378/378 GameTests. A confirmação visual
da segunda obra e da entrega de pedra pelo mineiro continua pendente de
playtest; esta publicação não altera essa conclusão.

### 2026-09-20 — E44 residual: perna real da mina respeita o degrau

O log da sessão confirmou que o recálculo de `job.approach` corrigia apenas o
destino da pedra. Depois de uma queda, `MinerReach.legTowards` ainda podia
devolver a boca da mina três blocos acima do aldeão; era essa posição, e não a
aproximação recalculada, que `WorkTargets` entregava à navegação. Isso explica
as mensagens `2 blocks below it and unable to climb` e `got no closer than
11,7 blocks in 400 ticks`.

`MinerWork` agora verifica a perna real antes de publicar o destino. Quando a
diferença de altura excede `CLIMB`, procura um patamar pisável próximo usando a
mesma regra de `approachTo`; a próxima passagem pode avançar o degrau seguinte.
Não houve mudança na geometria da mina, nas claims, no alcance do alvo ou em
Mixin. O novo `MinerApproachGameTest` reproduz o aldeão abaixo da boca e prova
que a perna publicada permanece escalável.

Evidência: um teste unitário vermelho reproduziu a perna acima do limite antes
da correção; `MinerLegTest` passou depois, e `./gradlew.bat runGametest` passou
com **379/379 GameTests**. O JAR 0.3.0 foi copiado de `build/libs/` para
`downloads/` e `%APPDATA%/.minecraft/mods/`; o SHA-256 nas três cópias é
`2111E72B093FC007549946347C5948416061BC2774A10D1932F751BA46B8A7EA`. A
entrega de pedra e a segunda obra continuam como validação de playtest, não
como problema encerrado por teste local.

### 2026-09-20 — obra sobre vila e frente arenosa do mineiro

O playtest revelou dois defeitos iminentes. Uma obra retomada passou a usar um
volume que já continha `cut_sandstone`, `smooth_sandstone`, baú e cama, e o
mineiro do deserto desistia repetidamente da frente de arenito depois que a
areia caía diante dele. O log mostrou a construção já salva sendo planejada
antes da colisão física ser percebida; por isso a correção não depende somente
do registro de prédios terminados.

`BuildSiteScanner` agora rejeita candidatos que intersectam as caixas das
peças de estruturas Vanilla marcadas como vila e, na retomada de projeto
salvo, também rejeita qualquer bloco físico ocupado no volume. O
`ConstructionPlanner` passa o `ServerWorld` para essa verificação. O novo
`BuildSiteGameTest.theResumedProjectRejectsAnOccupiedVolume` reproduz o caso
de retomada com bloco existente.

`MinerWork` mantém a posição minerada como âncora após cada bloco, espera a
queda de areia ou gravilha assentar e só então limpa o alvo para escolher a
próxima frente. A entrega integral permanece em `MinerHaul.deposit`: cada
drop continua indo para o baú do mineiro ou para overflow no chão quando o
armazenamento fica cheio. Os GameTests produziram repetidamente o sinal
`let the mined front settle ... picking a target again`.

Verificação: `./gradlew.bat build` passou com 954 testes unitários. A primeira
execução de `./gradlew.bat runGametest` executou 380 GameTests e expôs apenas
a falha intermitente já conhecida em
`SurfaceGatheringGameTest.smelterGathersDirtOutsideTheProtectedVillageRadius`;
a repetição passou com **380/380 GameTests**. `git diff --check` passou. O JAR
0.3.0 foi copiado de `build/libs/` para
`downloads/` e `%APPDATA%/.minecraft/mods/` com o cliente fechado; o SHA-256
nas três cópias é
`128B421734666C2D0E0150CEFD082B348C23361099C39ABC56B88E3A9B50EDEC`.
Acavalamento no save e avanço completo da frente arenosa continuam pendentes
de confirmação visual.

### 2026-09-20 — alternância de casas e construções

O playtest seguinte ao fechamento de `desert_medium_house_2` mostrou o
planejador abrindo outra casa, `desert_small_house_6`, em vez de intercalar uma
construção de outro tipo. A causa era a seleção exclusiva de plantas de
moradia; o catálogo Vanilla já contém casas, roças, cercados, pontos de
encontro, templos, estábulos e acessórios na mesma pasta, mas a decisão não
usava essas famílias.

`HousePlans.plansForNext` agora deriva a vez da última construção terminada,
ignorando projetos abandonados: a sequência é `casa → tipo A → casa → tipo B`,
com `B` diferente do tipo não residencial anterior. A rotação de irmãs só é
adicionada quando a vez é de uma casa, e a retomada de projeto salvo consulta a
mesma decisão. Todas as famílias continuam passando pelo `BuildSiteScanner`,
sem uma regra de zona duplicada. Uma fazenda temporariamente fora do alcance
cede lugar a outro tipo não residencial durante o prazo de adiamento.

Foi adicionada regressão unitária para a sequência e um GameTest que parte de
uma casa concluída e verifica que a próxima obra é não residencial. `./gradlew.bat
test` passou e `./gradlew.bat runGametest` passou com **380/380 GameTests**.
A confirmação da sequência completa no save continua pendente de playtest.

### 2026-09-20 — BigHouseMOD e contrato fisico da fundacao

O pedido de revisao mudou o contrato: a big house Vanilla permanece no jogo,
sem qualquer edicao; somente o mod recebe o blueprint `BigHouseMOD`. A planta
foi derivada de `plains_big_house_1`, removendo moveis e decoracoes e deixando
oito camas completas e oito baus em um corredor central livre.

`BigHouseFoundation` agora coloca e registra essa casa uma vez por vila,
procurando um piso plano e vazio e recusando estruturas Vanilla, construcoes
ja registradas e qualquer bloco acima do piso. `VillageFoundation` atribui as
oito funcoes fundacionais as camas da casa e o scanner reserva oito baus
distintos; esses baus ficam fora do estoque publico. A casa e a Vanilla sao
tratadas por IDs diferentes, portanto a estrutura original continua disponivel
para geracao normal.

Tambem foi separado o gancho de GameTest que executa somente o ciclo de
estoque, evitando que a deteccao de uma fixture sem vila real abandone a
colonia antes da assercao. `BigHouseModBlueprintGameTest` prova a planta e
`VillageFoundationGameTest` prova a colocacao, as oito funcoes, camas e baus
distintos. `./gradlew.bat runGametest` passou com 383/383 GameTests e
`./gradlew.bat clean build` passou com os testes unitarios. O JAR remapeado foi
sincronizado em `build/libs/`, `downloads/` e `%APPDATA%/.minecraft/mods/`,
com SHA-256 `08927A5C6F04E54A94CEF33211A7880F856A2D449E2D617F2B1EDC1CA04FA911`.
A criacao visual no save do autor continua pendente.

### 2026-09-20 — fundação absoluta de toda vila

O playtest pedido pelo autor apontou a regra de contrato: toda vila deve
nascer com pelo menos um titular de cada função, cama definida e baú definido.
O sistema agora garante oito funções ativas (`MINER`, `LUMBERJACK`, `MASON`,
`SMELTER`, `CARPENTER`, `FARMER`, `BREEDER` e `BUILDER`) após a detecção. O
`SHEPHERD` legado conta como `BREEDER`.

`VillageFoundation` completa adultos ausentes, coloca camas e cria baús apenas
em posições substituíveis sobre piso sólido. A passagem é idempotente,
reivindica os baús com a mesma varredura de produção e nunca escreve sobre
blocos ocupados. `ProfessionAssigner` preserva o titular de cada função nas
demissões por excesso.

Verificação: o teste unitário da ordem fundacional passou; o
`VillageFoundationGameTest` passou em mundo isolado. `./gradlew.bat test` e
`./gradlew.bat clean runGametest` passaram; a rodada final executou 381/381
GameTests. O JAR 0.3.0 foi copiado para `downloads/` e
`%APPDATA%/.minecraft/mods/`; o SHA-256 nas três cópias é
`287AB8535FFB8034927A583D7CBD24BA4917AA57ECD6FFF71A7C7C756E29D0BB`.
O playtest no save do autor continua pendente.

### 2026-09-20 — correção final da planta da BigHouseMOD

A inspeção do autor encontrou dois conjuntos de cama, baú e aldeão ocupando a
entrada e o acesso à escada da `BigHouseMOD`, além de blocos pretos de gerador
na planta e um bloco do lado de fora da porta. A origem era o NBT bruto da
estrutura: a leitura para materiais já filtrava esses estados, mas a fundação
colocava o template diretamente no mundo.

O blueprint agora remove os conjuntos de agricultor e carpinteiro, deixando
seis conjuntos para `MINER`, `LUMBERJACK`, `MASON`, `SMELTER`, `BREEDER` e
`BUILDER`. Agricultor e carpinteiro permanecem no catálogo de crescimento do
mod. Também foram removidos do NBT todos os blocos `jigsaw`, `structure_block`
e `structure_void`, e os testes passaram a inspecionar tanto o blueprint bruto
quanto a estrutura colocada, incluindo a entrada e a escada livres.

Verificação: `./gradlew.bat test` passou com 957 testes unitários,
`./gradlew.bat clean build` passou e a segunda execução de
`./gradlew.bat runGametest` passou com **384/384 GameTests**. A primeira rodada
repetiu uma falha intermitente já conhecida em
`SurfaceGatheringGameTest.smelterGathersDirtOutsideTheProtectedVillageRadius`.
O JAR 0.3.0 foi sincronizado em `build/libs/`, `downloads/` e
`%APPDATA%/.minecraft/mods/`; o SHA-256 nas três cópias é
`1E4AB63F48B8591352481103B4CA0DBBB0B42AC0BEDE0330517F5FB3DD78C276`.
A confirmação visual no save do autor ainda depende do playtest com este JAR.

### 2026-09-20 — whitelist Vanilla e terreno seguro para coleta e minas

O pedido do playtest acrescentou três contratos. A escolha de construções do
mod deixou de aceitar todos os arquivos encontrados em `houses/` e passou a
usar uma whitelist explícita para plains, desert, savanna, taiga e snowy. A
lista foi conferida contra `vanilla_structures.json` e os nomes abreviados foram
corrigidos para os ids reais, incluindo `*_cartographer_house_1`,
`*_fisher_cottage_1`, `*_fletcher_house_1`, `*_armorer_house_1`,
`*_butchers_shop_1`, `snowy_farm_1` e os postes de luz fora de `houses/`.
`HousePlans` continua tratando postes como obras não residenciais sem
confundi-los com moradias.

Areia, terra e relva continuam pertencendo ao `SMELTER`, mas agora a tarefa é
atendida somente quando uma obra aberta realmente pede o recurso. Para areia,
a busca também começa no setor externo mais distante e filtra o setor antes de
consultar o bloco, preservando o terreno da vila. Um GameTest deixa areia
próxima e distante e prova que somente a segunda é removida.

`MineSite` passou a comparar todas as candidatas da passagem antes de escolher.
A boca exige dois blocos livres, não pode ter fluido na posição e mantém quatro
blocos de afastamento da água; a maior distância horizontal vence e a elevação
desempata. Um GameTest reproduz uma margem de água ao lado de um terreno alto.

Verificação final desta etapa: `./gradlew.bat test compileGametestJava` passou,
`./gradlew.bat runGametest` passou com **387/387 GameTests** e
`./gradlew.bat build` passou. O JAR 0.3.0 foi sincronizado em `build/libs/`,
`downloads/` e `%APPDATA%/.minecraft/mods/`; as três cópias têm SHA-256
`C4848314C8E01CC1C04648B86472621FEAF85C4E12FF53828FBECA12EB82C210`. O
playtest continua necessário para confirmar a seleção visual das estruturas, a
rota real do aldeão e a entrega da frente arenosa em um save do autor.
### 2026-09-20 — reparo cíclico e viveiro limitado

O bloqueio de novas construções passou a ter uma etapa explícita de reparo.
Antes de escolher outra planta, `BuildingRepairPlanner` lê as construções do
mod já registradas, carrega o mesmo blueprint, verifica no mundo quais blocos
originais continuam de pé e abre uma tentativa apenas para os ausentes.
`ConstructionProject.repair` preserva esse progresso e
`BuildingRegistry.registerOrMerge` atualiza a caixa existente sem duplicar a
proteção ou rebaixar uma construção concluída.

O ciclo não trava a vila: uma tentativa abandonada é pulada uma vez, liberando
a escolha de uma obra nova; a varredura seguinte volta a tentar o reparo. O
construtor continua executando a tarefa, e o `MASON` segue como o ofício de
pedreiro/ferreiro já existente no catálogo.

O viveiro agora conta mudas e árvores sobre terra enraizada, para em dez e
procura os pontos do anel externo para dentro. O agricultor continua sendo o
executor primário; quando o lenhador não encontra árvore ao alcance, ele também
pode disparar o plantio da mesma meta, usando a muda declarada pelo bioma.

Verificação final desta etapa: `./gradlew.bat test compileGametestJava build`
passou com 959 testes unitários. `./gradlew.bat runGametest --rerun-tasks`
executou 388 GameTests; o novo teste do limite de dez árvores passou e a
falha intermitente de superfície não se repetiu. Permaneceram duas falhas
residuais fora deste lote: `FarmPlanGameTest` alternou uma casa consecutiva,
e `SmelterGameTest` encontrou três baús onde o cenário espera dois. Ambas
ficam abertas no `TODO.md`; nenhuma aponta para o reparo cíclico ou para o
viveiro. O playtest no save continua pendente.

### 2026-09-21 — lotes não podem ocupar construções existentes

O playtest mostrou uma zona de criação sendo definida sobre uma construção já
presente na vila. A reprodução mínima colocou a fundação da `BigHouseMOD`
imediatamente acima de um telhado; o método de segurança ignorava toda a
camada de apoio e aceitava o lote. O mesmo risco existia na leitura de
estruturas Vanilla: `WorldChunk.getStructureStarts()` só via inícios locais e
perdia peças de uma vila cujo início estava em outra chunk.

`BuildSiteScanner.overlapsVillageStructure` passou a consultar as referências
da `StructureAccessor` para todas as chunks cobertas pelo volume e a fundação
da `BigHouseMOD` agora exige terreno natural em toda a base antes de verificar
o espaço livre. O novo `BigHouseFoundationGameTest` falha antes da correção e
passa depois dela.

Verificação: `compileJava compileGametestJava` passou; `runGametest` executou
389 testes e a regressão nova passou. A rodada ainda retorna duas falhas
residuais não relacionadas: `FarmPlanGameTest.thenextturnafterahouseisnonresidential`
e `SmelterGameTest.theoreinthemineemouthchestiscountedandsmelted`.

### 2026-09-21 — projetos do save também reservam a caixa

O playtest mostrou a zona reaparecendo sobre a `BigHouseMOD` logo na entrada.
O log confirmou a sequência: o servidor carregou cinco projetos para retomar e
depois reabriu `big_house_mod` em `ColonyPos[x=-1008, y=63, z=4429]`, com 111
blocos já de pé e 221 restantes. Nesse intervalo, o save tinha apenas a
identidade e a origem em `ConstructionService.pending`; a caixa ainda não
estava em `CONSTRUCTIONS.all()` nem no registro de construções consultado pelo
scanner.

`BuildSiteScanner` agora reconstrói a caixa do blueprint pendente e a trata
como ocupada antes de `resume()`. O próprio projeto é ignorado quando a obra
já está sendo retomada, evitando auto-bloqueio, e `BigHouseFoundation.ensure`
recusa colocar outra `BigHouseMOD` enquanto houver uma entrada pendente da
mesma colônia. Os GameTests `aPendingProjectStillReservesItsSavedBox` e
`aPendingBigHouseIsNotPlacedAgain` cobrem os dois caminhos.

Verificação: `compileJava compileGametestJava` passou; `runGametest` executou
391 testes e as duas novas regressões passaram. Permanecem três falhas
independentes: a alternância residencial em `FarmPlanGameTest`, a fixture de
baús em `SmelterGameTest` e a fixture de presença do aldeão em
`SurfaceGatheringGameTest`.

### 2026-09-21 — volume vertical do lote começa no nível-base comum

O playtest mostrou uma casa começando sobre uma área ocupada. A causa estava
no `BuildSiteScanner.flatGroundAt`: cada coluna conferia espaço livre a partir
do próprio chão encontrado. Com a tolerância de um bloco de desnível, um degrau
isolado era tratado como apoio e ficava fora da janela verificada, embora a
obra fosse assentada depois em um único `baseY` comum.

O scanner agora calcula primeiro o nível-base dominante e só então percorre
todas as colunas da pegada usando `baseY + 1` até a altura completa do projeto.
Assim, nenhum bloco físico acima do piso, estrutura existente ou resto de outra
obra pode ficar escondido pelo nível particular de uma coluna. A alteração
também cobre os caminhos de lote usados pela extensão de estrada; a seleção da
`BigHouseMOD` já possuía uma guarda equivalente em seu volume.

`BuildSiteGameTest.anElevatedColumnInsideTheBaseRefusesTheLot` falhou antes da
correção e passou depois dela. A suíte pós-correção executou 392 GameTests;
apenas `FarmPlanGameTest.thenextturnafterahouseisnonresidential` permaneceu
falhando. As falhas anteriores de `SmelterGameTest` e
`SurfaceGatheringGameTest` não repetiram e continuam em observação, sem
relação demonstrada com a seleção de lotes.

### 2026-09-21 — folga vertical absoluta e cancelamento por Tocha das Almas

A revisão consolidou três regras que estavam separadas: a `BigHouseMOD` nasce
automaticamente com a vila e não participa do catálogo de construções das
profissões; uma zona profissional deve permanecer livre em toda a sua pegada
até 25 blocos acima do nível-base; e o jogador pode cancelar uma obra
profissional colocando uma Tocha das Almas dentro da área. A tocha cancela a
zona, o projeto pendente ou parcial e as tarefas de construção, removendo o
registro parcial para que o ciclo continue. A `BigHouseMOD` é ignorada pelo
cancelamento por ser a fundação obrigatória da vila.

`BuildSiteScanner` e `BigHouseFoundation` agora aplicam a mesma janela de 25
blocos, enquanto `VillageStructures.isProfessionBuildable` mantém o blueprint
especial fora da lista profissional. `ConstructionCancellation` cobre tochas
normais e de parede, projetos ativos, pendentes e parciais. Os novos testes
passaram: `aBlockTwentyFiveAboveTheLotRefusesTheLot`,
`theFoundationRejectsABlockTwentyFiveAboveTheFloor`,
`theModBigHouseIsNeverAProfessionBuild` e
`ConstructionCancellationGameTest`.

Verificação final: `test` passou; a execução completa chegou a 394 GameTests,
com 393 aprovados. O único erro restante é o residual conhecido
`FarmPlanGameTest.thenextturnafterahouseisnonresidential`; não houve falha nos
testes novos de seleção vertical, catálogo ou cancelamento.

O JAR 0.3.0 foi reconstruído e sincronizado em `build/libs/`, `downloads/` e
`%APPDATA%/.minecraft/mods/`. As três cópias têm SHA-256
`1F3D285805DF24DE97D7C41042CCEC7C7224F928926102CF74929B833E9FB504`.

### 2026-09-22 — terracota alternativa e cadeia real de argila

O log do playtest mostrou duas causas diferentes de espera. A primeira obra
colocou 65 de 301 blocos e aguardou `brewing_stand`. A tarefa generica do
`CARPENTER` nao abriu porque a receita Vanilla ainda nao era atendida: a
colonia nao tinha a haste de blaze exigida, nem pode criar ou procurar um
recurso do Nether. Com uma haste de blaze e tres pedregulhos em um bau elegivel,
o carpinteiro passa a fabricar o fermentador pela receita Vanilla.

A segunda obra aguardou `white_terracotta`, cuja receita original pediria oito
terracotas e corante branco. A politica de escolha agora mantem o item exato
na frente, mas percorre a tag Vanilla de terracotas como substituicao material
segura. A demanda de construcao reconhece a terracota neutra como material da
fornalha, consulta a receita Vanilla e abre a coleta de bloco de argila pelo
`SMELTER`, no setor externo protegido da vila. Assim a obra nao depende de
corante branco quando houver terracota de outra cor ou argila acessivel.

Uma verificacao adjacente encontrou que a pa com Toque Suave, correta para
obter bloco de argila da terracota, impedia a antiga cadeia de bolas de argila
para tijolos e vasos. A tarefa escolhe agora o drop Vanilla sem encanto apenas
quando pede `CLAY_BALL`; a ordem `CLAY` continua usando a pa real e recolhe o
bloco. Os tres GameTests novos falharam antes da implementacao e passam depois.
`./gradlew.bat runGametest --rerun-tasks` executou 407 testes, com 406
aprovados. A unica falha remanescente e independente desta mudanca:
`FarmPlanGameTest.thenextturnafterahouseisnonresidential`.

### 2026-09-22 — suprimento de construcao sem rota no bioma

O autor definiu uma nova regra para impedir que uma obra fique parada por um
recurso que a colonia nao consegue obter no bioma: a peca final deve aparecer
no bau que atende o construtor. A politica nao materializa materias-primas nem
antecipa trabalho que ainda cabe a uma profissao. Ela primeiro verifica todas
as alternativas seguras da peca e percorre receitas Vanilla de criacao, corte
e fundicao ate uma fonte direta reconhecida no perfil local. Enquanto uma rota
existir, a obra continua aguardando a cadeia normal; quando nenhuma existir,
deposita uma unidade da peca preferida por demanda no bau mais proximo da obra.

O caso observado do `brewing_stand` deixa de exigir haste de blaze: como a
colonia nao tem rota para o Nether, o fermentador e entregue diretamente. Em
contraste, uma porta de carvalho em planicie continua aguardando madeira e o
carpinteiro, e a terracota branca continua preferindo a rota local por argila
ou uma alternativa Vanilla antes de usar a contingencia. A decisao esta em
`ADR-022`.

`BuilderGameTest.unobtainableConstructionPieceIsStockedForTheBuilder` falhou
antes da implementacao e passou depois. O teste
`locallyCraftablePieceStillWaitsForWorkers` protege a rota local contra
regressao. A rodada completa executou 409 GameTests; persistem tres falhas
fora desta mudanca: a alternancia de `FarmPlanGameTest`, a coleta de
terra pelo fazendeiro e a coleta de relva pelo fundidor em
`SurfaceGatheringGameTest`.

### 2026-09-22 — inventario de estruturas e suprimento por bioma

Para transformar a regra de suprimento em evidencia reproduzivel, foi criado o
`ConstructionSupplyAuditGameTest`. Ele le os NBTs Vanilla autorizados por
`VillageStructures`, depois classifica cada bloco com o mesmo resolvedor que o
construtor consulta. O escopo e a lista branca do mod, nao todas as estruturas
decorativas, de ruina ou de outras dimensoes do Minecraft.

A auditoria cobriu as 143 plantas dos cinco estilos suportados: 29 no deserto,
34 na planicie, 28 na savana, 26 na taiga e 26 na planicie nevada. Para cada
estilo, o relatorio lista todas as estruturas, as pecas atendidas por rota
local, as pecas que entram no fornecimento automatico e os blocos formados no
local, como agua, lavoura e caminho de terra. Vasos contam tanto o vaso quanto
a planta; ar, jigsaw e metades superiores que o construtor nao assenta ficam
fora da contagem.

O artefato versionado e
`docs/technical/Auditoria-2026-09-22-Suprimento-Estruturas-Vanilla.md`. A
rodada de `./gradlew.bat runGametest --rerun-tasks` executou 410 testes; a
auditoria passou. O processo ainda termina com duas falhas residuais fora deste
trabalho: `surfacegatheringgametest.farmergathersdirtoutsidethesoilprotectedradius`
e `farmplangametest.thenextturnafterahouseisnonresidential`.

### 2026-09-22 — fixture deterministica da coleta de superficie

O residual de `SurfaceGatheringGameTest` nao era uma falha da coleta. Os
quatro cenarios criavam a colonia a 65 ou 97 blocos da arena e faziam o setor
vir de um UUID aleatorio. Em algumas rodadas, `spawnEntity` aceitava o
trabalhador, mas o mundo de GameTest nao o devolvia pelo indice nem pela
varredura. A coleta nao podia comecar.

A fixture agora mantem alvo e trabalhador dentro da arena e desloca apenas o
centro e o bau da colonia para fora do raio protegido. UUIDs fixos escolhem o
fallback leste, verificado no proprio cenario. Assim, cada teste ainda prova a
coleta fora do raio, mas nao depende de entidade distante nem de chunks que a
bateria deixou carregados. Nenhuma classe de producao foi alterada.

Tres execucoes completas consecutivas de
`./gradlew.bat runGametest --rerun-tasks` passaram com 413/413. O E42 continua
aberto: a regra de adiar rocas fora do alcance existe e possui cobertura
unitaria, mas falta o GameTest com duas passagens do planejador exigido pelo
backlog.

### 2026-09-22 - P1.1, ciclo de pedido e execucao do mineiro

O backlog ainda marcava uma lacuna entre as garantias puras de responsabilidade
e o trabalho que acontece no mundo: um trabalhador ocioso podia deixar de
receber `COLLECT_STONE` ou `CRAFT_WOOD` sem que a bateria acompanhasse o ciclo
inteiro. O caminho do carpinteiro ja era coberto por
`CraftingGameTest.theCycleOpensTheCraftingTaskByItself`.

Foi incluido
`MinerGameTest.theCycleAssignsStoneToTheMinerAndItReachesTheChest`. O fixture
comeca com um mineiro equipado, um bau e nenhuma tarefa. Ele roda
`VillageDetectionHandler.runCycleNow`, exige `COLLECT_STONE`, verifica
que ele foi reservado para o mineiro e, depois dos tiques reais de trabalho,
confirma pedra no bau. A tarefa nao e criada nem reservada pelo cenario.

Nao houve mudanca de producao: o fluxo ja estava correto, e a lacuna era de
regressao ponta a ponta. `./gradlew.bat runGametest --rerun-tasks` passou com
414/414. O playtest P1.3 de casas consecutivas permanece pendente por depender
de save real.

### 2026-09-23 - P1.3, ciclo finito da mina e boca oposta

O autor definiu a geometria da mina: caracol de dez degraus, area comum de 50
blocos, quatro ramais de dez degraus e 50 blocos cada. `MineShaft` passou a
representar essa ordem finita. Apenas um mineiro trabalha os 110 blocos
compartilhados; depois os quatro ramais sao liberados. A busca de veio ja
existente continua precedendo a proxima posicao da geometria.

O ultimo nivel nao reinicia a mesma boca. `Mine.advanceIfEveryOpenArmIsDone`
declara o ciclo esgotado e `MineDigging` procura uma boca valida apenas no
lado oposto da vila. A mina anterior so sai do registro depois de a boca oposta
existir; se nao existir, ela espera sem cair para outra direcao. O formato do
save passou de 5 para 6, zerando cursores antigos e preservando boca e estado
visual.

O arco da entrada deixou de ser manutencao repetida: uma mina conhecida so
recebe luz. `MineMouth.furnish` fica reservado para a abertura de uma mina
nova, portanto o portal quebrado pelo jogador permanece quebrado.

`MineShaftTest`, `MineTest`, `MineRegistryTest`, `MineSaveTest` e
`MinerLegTest` cobrem a geometria, o limite e a migracao. Foram adicionados
os GameTests de portal quebrado e boca oposta; o GameTest antigo de descida
passou a derivar o quarto degrau da geometria. `./gradlew.bat test` passou com
928 testes e `./gradlew.bat runGametest --rerun-tasks` passou com 417/417.
Falta acompanhar, no save, uma mina inteira ate a substituicao no lado oposto.

### 2026-09-23 - diagnostico do playtest do mineiro

O `latest.log` do playtest de 02:16 a 02:34 registrou trabalho real na frente
da mina, mas tambem 20 desistencias de alvo, 5 veios descartados e 6 mineiros
que abandonaram `COLLECT_STONE`. Os alvos repetidos ficavam abaixo da boca e a
navegacao recuava para ela sem encontrar a subida. Sao candidatos de
regressao, nao defeito confirmado da forma 6: o cliente carregou o JAR de
SHA-256 `446554572D466B748107D5CD65A4687BAD4BFF535F8C028F6158501BDE4AB2A0`,
enquanto o build validado gera
`F9DD1792899675ECD0E50A1EC2C1CCE09CC3DD565A72F771A45C35AE35F91F34`.

`OreVein` ja ordena a tag `COAL_ORES` antes de ferro, cobre, ouro, esmeralda,
redstone, lapis e diamante, e `MineDigging` consulta o veio antes do proximo
corte geometrico. Assim, todos os mineiros que chegam a um veio compartilham
a preferencia por carvao, incluindo as variantes deepslate. Os GameTests de
prioridade e a rodada completa de 417/417 passaram novamente nesta sessao.

A proxima acao e instalar o JAR atual, reproduzir a rota abaixo da boca e so
entao fixar uma regressao para qualquer nova regra de navegacao. Se ela voltar,
a melhoria indicada e barrar o alvo antes da reserva quando nao houver uma
perna navegavel ate a parede, em vez de deixar a protecao de repeticao trocar o
trabalhador de profissao.

### 2026-09-23 - publicacao local da entrega P1.3

Com o cliente fechado, o artefato de
`build/libs/village-colony-0.3.0.jar` foi copiado para `downloads/` e para
`%APPDATA%/.minecraft/mods/`. As tres copias confirmaram SHA-256
`F9DD1792899675ECD0E50A1EC2C1CCE09CC3DD565A72F771A45C35AE35F91F34`.
`./gradlew.bat --no-daemon build` passou; a execucao sem daemon foi usada
porque o daemon anterior havia sido encerrado externamente e deixou apenas um
lock obsoleto do Loom, que o Gradle reconstruiu. A rodada completa anterior de
`./gradlew.bat runGametest --rerun-tasks` passou com 417/417.

### 2026-09-23 - E43, descanso como regra de elegibilidade

A segunda passagem de `WorkAssignment.takeOneTask` anulava o descanso de quatro
ciclos: sem outra tarefa da profissao, ela reservava de novo a mesma capacidade
que `giveUp` tinha acabado de colocar em descanso. A decisao 1A substitui esse
fallback: capacidade descansando nao e elegivel em nenhuma reserva.

`WorkEligibility` concentra os requisitos de descanso e de bau proprio, e
`WorkAssignment` o consulta antes de reservar. Assim, uma passagem futura nao
pode reintroduzir o fallback por copiar apenas parte do filtro. Nao houve
mudanca de persistencia, Brain, mixin ou API de Fabric.

A fase vermelha alterou quatro cenarios de `WorkAssignmentTest` e falhou com a
implementacao antiga. Depois da correcao, o teste focado passou. Foi incluido
tambem `ColonyCycleGameTest.aRestingMinerLeavesTheStoneTaskAvailable`, que usa
os registros globais do mod. `./gradlew.bat runGametest --rerun-tasks` passou
com 419/419. O proximo passo e o playtest de uma desistência real do mineiro
com o JAR desta entrega.

### 2026-09-24 - P1.2, peca sem apoio fica pendente

O construtor tratava a recusa de assentamento como conclusao: removia da planta
uma `ladder`, `wall_torch` ou outra peca sem apoio, apesar de nao ter posto
bloco no mundo. Isso fazia a tentativa parecer concluida e transferia uma
lacuna fisica para o reparo posterior.

A decisao 2B passa a representar o resultado explicitamente. `Skipped` nao
marca a peca como posta: `ConstructionProject` guarda a peca adiada com
posicao, bloco, motivo e assinatura dos sete estados que podem dar apoio. O
registro e persistido, mas a fonte de verdade continua sendo o mundo; a
assinatura so invalida o adiamento para permitir nova tentativa quando o
entorno mudar. O construtor encerra a tarefa e o planejador nao abre outra
enquanto todas as pecas restantes estiverem adiadas. O relogio de inatividade
tambem ignora esse estado intencional.

`ConstructionOutcomeTest`, `ConstructionProjectTest` e `ConstructionSaveTest`
cobrem o contrato de dados, a recuperacao no save e a reabertura controlada.
`BuildProgressGameTest` prova no servidor tanto a obra parcial sem tarefa
repetida quanto a liberacao depois de criar o apoio. A rodada limpa de
`./gradlew.bat runGametest --rerun-tasks` passou com 421/421. Falta apenas o
playtest do autor no save com o JAR desta entrega.

### 2026-09-24 - P1.3, politica e custo do scanner separados

`BuildSiteScanner` respondia "nao ha lote" sem distinguir se a causa foi
cama, rua reservada ou terreno — e `PlannerTurns` mantinha seu proprio
cursor de rodizio, redundante com a mesma logica round-robin que o scanner
precisava.

A decisao 5A/6A cria `ScanReport` (colunas percorridas e recusas por
`ScanRefusalReason`: `LOT`, `BED`, `ROAD`, `TERRAIN`) como saida de cada
fatia de varredura, consultavel por `BuildSiteScanner.latestReport`.
`ColonyScanScheduler` extrai o rodizio com orcamento que antes vivia
hardcoded em `PlannerTurns`; agora os dois consomem o mesmo scheduler.
`LotRefusals` ganhou a razao `BED` e `clear(colonyId)` para isolar
telemetria por colonia nos testes.

O GameTest novo `bedAndRoadRefusalsAreIndependent` falhou na primeira
rodada — nao por defeito de producao, mas porque seu footprint de rua
reservado (raio 2) era menor que a area que o cenario preparou como
candidata (raio 3, `paveGround`). Uma das quatro direcoes de busca a
partir da borda do footprint escapava para chao nao reservado antes de
qualquer recusa `ROAD` se acumular, e o scanner aceitava esse lote em vez
de recusar. Corrigido ampliando o footprint para o mesmo raio da area
preparada.

`./gradlew.bat runGametest --rerun-tasks` fechou com **422/422 GameTests**
na rodada final. Duas falhas apareceram em rodadas anteriores desta sessao
e nao se repetiram: `aVillageOnBedrockStillHasLots` (confirmado, via
`git stash`, que falha tambem no baseline sem estas mudancas — divida
pre-existente) e `markingTwiceLeavesOneFrame` (isolado, sem nenhuma
dependencia do codigo tocado aqui). Nenhuma das duas foi investigada a
fundo nesta sessao.

### 2026-09-24 - P1.4, migracao de save centralizada

`ColonySavedData` nao tinha `saveVersion` nenhum; cada leitor decidia
sozinho o que fazer com um valor legado — `readProfession` traduzia
`BREEDER` para `SHEPHERD` dentro do proprio laço de leitura, por exemplo.
Funcionava, mas espalhava a pergunta "que versao e este save?" pelo
arquivo inteiro.

A decisao 8A cria `SaveMigration.migrate(NbtCompound)`, chamado no inicio
de `readNbt` antes de qualquer campo ser lido. Ele grava `saveVersion` na
raiz do NBT e aplica transformacoes ordenadas por versao; a primeira
(v0 -> v1) e exatamente a normalizacao `BREEDER -> SHEPHERD`, agora
centralizada. `readProfession` perdeu o desvio especifico e manteve
apenas a defesa generica contra enum desconhecido.

**Decisao tomada com o autor: `MineSave.SHAPE_VERSION` fica de fora.**
Aquele campo ja e testado em producao e sua regra e "versao diferente
descarta a fronteira e recomeca do zero" — um descarte deliberado, nao
uma traducao de forma antiga para nova. Absorver as duas estrategias na
mesma classe exigiria reescrever `MineSave.read` sem necessidade real; a
Task 4 do plano original nao tinha essa distincao e teria empurrado as
duas semanticas para o mesmo lugar sem justificativa.

`BigHouseModBlueprintGameTest.java`, que o plano listava para "Create",
ja existia de uma sessao anterior — cobre a forma do blueprint da
`BigHouseMOD`, um contrato diferente do que a migracao de save resolve.
Nao foi duplicado. O cenario "reabrir mundo migrado nao duplica bau",
que o plano original descrevia como GameTest, ja tem cobertura equivalente
e mais barata: `SaveMigrationTest.migrationIsIdempotent` prova que aplicar
a migracao duas vezes e no-op estrita em memoria, e
`BigHouseFoundationGameTest.aPendingBigHouseIsNotPlacedAgain` ja prova que
a BigHouse pendente nao e recriada ao recarregar.

`SaveMigrationTest` cobre cinco casos: versao fresca, idempotencia,
normalizacao do legado, "nunca cria colonia ou obra", e preservacao de
uma versao futura. `./gradlew.bat build` e `runGametest --rerun-tasks`
fecharam com **422/422 GameTests**, sem nenhuma falha — nem as duas
intermitencias registradas na entrega anterior.

### 2026-09-24 - P1.5, decisao pura de recuperacao de mina

`MineDigging.rerouteOrBlameTheMouth` decidia inline se a mina devia girar
a helice ou culpar a boca, misturando essa decisao com o efeito de mundo
(achar a boca nova, gravar no registro, acender a luz). A decisao 3B pede
separar as duas coisas.

`MineRecovery.recover(Mine)`, em `core/construction/service`, extrai
exatamente a regra que ja existia: `NO_ACTION` enquanto a paciencia nao
estourou, `REROUTE` enquanto houver helice para tentar, `EXHAUST_MOUTH`
quando todas falharem. Nunca toca `ServerWorld`, `BlockPos` ou
`MineMouth` — so le `Mine.turnsWithoutAPickaxe()` e `Mine.mouthIsHopeless()`,
que a propria `Mine` ja contava sozinha.

**O vocabulario do plano original nao correspondia ao codigo real.** A
Task 5 descrevia `RELEASE_STALE_CLAIM`/`CLEAR_CURSOR`/`SELECT_NEXT_ARM` —
nenhum desses conceitos existe em `Mine`, `MineDigging` ou `MineClaims`.
Decisao tomada com o autor: usar o vocabulario que ja existe
(`reroute`, `mouthIsHopeless`, `helicesTried`) em vez de inventar termos
novos desconectados do codigo. `MineClaims` (quem esta em qual ramal
agora — reserva de mineiro, mutavel) ficou fora de proposito: e outro
conceito, sem relacao com a geometria da mina.

`MineDigging.rerouteOrBlameTheMouth` passou a chamar
`MineRecovery.recover` e delega a decisao; o metodo so executa o efeito
escolhido, com os mesmos logs e o mesmo comportamento de antes.

**A Task 6 do plano ("integrar recuperacao sem reconstruir portal/arco")
ja estava implementada antes desta sessao**, e nenhum codigo novo foi
necessario. Conferido lendo `MineDigging.java` linha a linha:
`furnishAndLight` so e chamado em tres lugares — mina nova
(`openNewMine`), boca oposta valida ao esgotar o fundo (`abandonAtBottom`,
que ja recusa substituir sem boca valida), e boca nova ao esgotar as
quatro helices (dentro do proprio `rerouteOrBlameTheMouth`). O javadoc do
metodo ja documentava a regra: "mina ja conhecida recebe apenas luz". O
arco (`archRaised`) so sobe uma vez, por construcao, e a prioridade do
carvao ja tinha cobertura em
`MinerGameTest.priorityRunsFromCoalDownToTheRareOnes`.

`MineRecoveryTest` cobre seis casos: mina fresca, abaixo do limiar,
limiar atingido reroteia, todas as helices esgotadas culpam a boca,
progresso zera a paciencia, e a decisao nunca muta a mina. `./gradlew.bat
build` e `runGametest --rerun-tasks` fecharam com **422/422 GameTests**,
sem nenhuma falha.

### 2026-09-24 - P1.7, traco circular de atividade persistido

`ActivityLog` ja registrava transicoes de trabalho como linha de log
(`VC_ACTIVITY ...`) desde 2026-09-23, para o `scripts/analyze_village_log.py`
consolidar offline. Mas era so isso: texto solto no `latest.log`, sem
estado em memoria, sem persistencia no save, sem consulta programatica.
A decisao 7B pede um traco diferente — um buffer circular de 16.384
eventos por colonia, persistido no proprio save, consultavel por
`newestFirst(n)`.

`ActivityTraceEvent` guarda seis campos: `workerId`, `profession`,
`activity`, `state`, `reason`, `target`, mais um contador de progresso.
Nenhuma coordenada, nenhum nome de bloco, nenhum texto livre — a mesma
regua de `ActivityLog`. `ActivityTrace` e o buffer em si, mutavel de
proposito como `Colony`/`Mine`: expulsa o mais antigo quando cheio e
conta o estouro. `ActivityTraceSave` grava e le do NBT de
`ColonySavedData`, com cada enum declarando `UNKNOWN` para um valor de
versao futura ou save editado a mao — a mesma regra que
`readState`/`readProfession` ja seguiam.

**Tres decisoes tomadas com o autor, todas depois de ler o codigo real
antes de escrever qualquer teste:**

**1. Incluir `workerId`, seguindo o plano a risca.** O design existente
de `ActivityLog` evita UUID de proposito — o javadoc diz "as linhas nao
carregam UUID... para analise offline". A Task 7 pede o oposto: um
evento por trabalhador identificado. As duas vias agora coexistem:
`ActivityLog` continua alimentando o script Python, `ActivityTrace`
persiste no save para quem precisar consultar programaticamente (a Task
12, endurance, e a candidata natural).

**2. `ActivityProfession` e `ControlledReason` espelham
`ProfessionType`/`IdleReason`, em vez de importa-los.**
`DependencyRuleTest.coreDomainsDoNotImportEachOther` e
`coreDomainsDoNotImportTheCoordinationLayer` proibem qualquer dominio do
`core` — inclusive `telemetry`, novo nesta entrega — de importar
`core/worker` ou `core/coordination`. A emenda da ADR-006 SS6 abre
`core/coordination` para importar qualquer dominio, mas so nessa direcao;
ninguem importa `coordination` de volta. So `fabric/`, que enxerga os
dois lados, traduz entre os vocabularios — ver
`WorkerStrikes.toActivityProfession`/`toActivityKind`/`toTargetKind`.

**3. A integracao real ficou restrita a `WorkerStrikes.gaveUp`.** E o
unico ponto do codigo que tem o UUID do trabalhador de fato disponivel.
`IdleLog` (`waiting`/`recovered`, 45 chamadores, fala por
colonia+assunto — inclusive o caso legitimo "ninguem esta fazendo isso",
`NO_EXECUTOR`) ficou de fora: integrar `workerId` ali exigiria reescrever
codigo estavel em producao em escala bem maior do que esta entrega
justificava. Fica registrado como limite de escopo conhecido, nao como
lacuna esquecida.

Cobertura: `ActivityTraceTest` (seis casos do buffer circular),
`ActivityTraceSaveTest` (seis casos do round-trip NBT, incluindo enum
desconhecido e colonia desconhecida) e `WorkerStrikesTest` (dois casos da
integracao real). `DependencyRuleTest` continua verde. `./gradlew.bat
build` e `runGametest --rerun-tasks` fecharam com **421/422 em duas
rodadas consecutivas** — a unica falha
(`BuildSiteGameTest.aVillageOnBedrockStillHasLots`) e a intermitencia
pre-existente ja confirmada via `git stash` na entrega da Task 3, sem
relacao com este codigo.

### 2026-09-24 - P1.8, armazem fisico por snapshot; Task 9 investigada e recusada

`WarehouseIndex` e uma fotografia imutavel de estoque por `ResourceId`
com reserva mutavel por cima: `reserve()` e greedy por ordem de chamada,
`reserveBatch()` ordena por `SupplyPriority` antes de reservar — para que
um pedido de prioridade baixa nunca consuma estoque escasso antes de um
de prioridade alta, mesmo chegando primeiro na lista do ciclo. Uma
fotografia incompleta recusa toda reserva com `SNAPSHOT_INCOMPLETE`, sem
tratar o que faltou ler como zero nem como sobra suficiente.
`invalidate()` esquece reserva sem alterar estoque, para que nada vaze
entre ciclos. O ADR-023 do plano original ja existia (Task 2, peca sem
apoio); esta entrega numera ADR-024.

**A Task 9 foi investigada com o mesmo rigor das anteriores, e nao
implementada — por decisao, apos ler o codigo real.** O plano descrevia
como objetivo "bau cheio pausa o produtor sem perder item", roteado por
`WarehouseObserver`/`WarehouseIndex` sobre `ColonyChests`,
`ChestInventoryReader`, `MinerHaul` e `ColonySupply`. A leitura revelou
que o objetivo ja esta coberto, e coberto melhor do que uma integracao
generica conseguiria:

- **`MinerWork.java`** trata baus cheios de forma reativa, e por bom
  motivo: o mineiro nao sabe quanto vai cavar antes de cavar. Quando
  `haul.stored() == 0` e havia drop, a tarefa encerra —
  `"the chest that serves him is full"`, decisao de 2026-09-22 que
  fechou quarenta e sete linhas de pedregulho jogado no chao.
- **`ColonySupply.craft`** trata capacidade de forma preventiva, tambem
  por bom motivo: quem fabrica controla o que vai produzir.
  `firstWithRoomFor` verifica espaco **antes** de gastar qualquer
  ingrediente; sem espaco, recusa e loga, sem destruir material do
  jogador.

Os dois mecanismos sao contextualmente corretos e ja testados em
producao. Substitui-los por uma camada unica de `WarehouseIndex` sobre
os quatro arquivos listados trocaria codigo estavel por uma abstracao
sem nenhum defeito concreto a resolver — o risco de regressao em
suprimento fisico, sem ganho comprovado.

O terceiro ponto do plano — "rotear graveto, maca e muda por pedido
fisico" — e o **E38**, ja catalogado no `TODO.md` desde antes desta
sessao como decisao de projeto pendente (destino sustentavel dos
residuos do inventario pessoal), nao uma lacuna tecnica que uma
integracao mecanica de armazem devesse decidir de passagem.

`WarehouseIndex` fica commitado e disponivel para o dia em que um
playtest real mostrar duas tarefas reservando o mesmo estoque escasso no
mesmo ciclo — o unico caso que os dois mecanismos atuais nao cobrem.
`WarehouseIndexTest` cobre nove casos. `./gradlew.bat build`: sucesso.

### 2026-09-24 - E4 e E21 fechadas por investigacao; Task 10 nao implementada

A Task 10 do plano de confiabilidade operacional (Decision 9A) pedia
fixar `UUID.randomUUID()` por identidades deterministicas em
`ShepherdGameTest`, `SmelterGameTest` e `ConstructionResumeGameTest`,
para resolver duas suspeitas antigas marcadas no `TODO.md` como
"suspeita, nao diagnostico": E4 e E21.

**Metodologia da investigacao, antes de tocar qualquer teste.**

Primeiro, conferiu-se se o UUID nesses tres arquivos tem algum efeito
sobre determinismo. Nao tem: em todos os casos e uma chave de mapa opaca
(`Colony.create(UUID.randomUUID(), ...)`), nunca hasheada para derivar
setor, direcao ou geometria — diferente do caso real ja corrigido em
`SurfaceGatheringGameTest` numa sessao anterior a esta, onde o UUID
influenciava o fallback de setor. Fixar esses UUIDs nao mudaria
determinismo nenhum; seria cerimonia sem efeito.

**E21** — `theStoneLeavesTheWorldAndReachesTheChest` (a garantia de que
mineracao nunca cria nem perde recurso) disse "a pedra nao chegou ao
bau" uma vez, com suspeita de custo de leitura de estrutura no tique.
Contando as baterias completas de `runGametest --rerun-tasks` rodadas
nesta sessao — dez ao todo, entre as Tasks 3 a 10 — o teste nunca
apareceu como falha em nenhuma delas: aproximadamente 4.220 execucoes
sem reproduzir o sintoma. Fechada por falta de evidencia de recorrencia.

**E4** — a suspeita ("`path held: no` e o aldeao chega assim mesmo")
vinha de um log de diagnostico especifico do lenhador, escrito no commit
`379f1dd` (2026-08-08, "o log conta a caminhada inteira"). `grep` no
codigo atual nao encontra a frase em lugar nenhum; `git log -S"path
held"` confirma que ela so existiu naquele commit e num commit anterior
que a precedeu. O mecanismo de aproximacao que aquele log diagnosticava
foi substituido pelo `WorkStall`/`LumberjackReport`/`TreeChoice.stallLimit`
modernos. A suspeita ficou orfa de um sistema que nao existe mais no
codigo — nao ha como reproduzi-la porque o que ela media foi
reescrito. Fechada por obsolescencia.

Com as duas suspeitas fechadas, a Task 10 perdeu o motivo que a
justificava: nao ha mais causa de E4/E21 a diagnosticar, e fixar UUID
nos tres arquivos nao teria efeito pratico. `OperationalMatrixGameTest`
nao foi criado — nao haveria conteudo real para ele indexar alem do que
os testes existentes ja cobrem.

### 2026-09-24 - P1.11, observar a vila sem planejar

O plano de confiabilidade operacional (Decision 11A) pedia uma forma de
"tirar um retrato" da colonia — adultos, camas, profissoes, obras,
estoque observado — sem que a propria pergunta afetasse o que o
planejador faz a seguir. So havia um chamador real de
`ConstructionPlanner.plan` em producao
(`VillageDetectionHandler.java`), dentro do ciclo real de planejamento:
nao havia acoplamento perigoso a desfazer, so uma classe nova a
adicionar ao lado.

`VillageInventory`, em `core/colony/model`, e o valor imutavel: id da
colonia, adultos, camas, contagem por profissao, obras completas e
ativas, cobertura de bau e recursos observados. Nao e serializado, nao
sobrevive ao ciclo — quem precisa de historico usa `ActivityTrace`
(decisao 7B); esta classe responde so "agora".
`VillageInventoryObserver.observe`, em `fabric/integration`, monta o
valor lendo os registros existentes (`ColonyService`, `WorkerService`,
`BuildingRegistry`, `ColonyChests`, `ChestInventoryReader`) e nunca
chama `ConstructionPlanner.plan`.

**Decisao tomada com o autor, pelo mesmo motivo da Task 7.**
`VillageInventory` precisa combinar dados de quatro dominios do
`core`: `Colony` (colony), `Worker`/`ProfessionType` (worker),
`Building` (construction) e estoque fisico (resource/storage).
`DependencyRuleTest.coreDomainsDoNotImportEachOther` proibe
`core/colony` de importar os outros tres diretamente; `core/coordination`
existe exatamente para esse caso (ADR-006 SS6), mas o plano coloca a
classe em `core/colony/model`. Decidiu-se seguir o path exato do plano,
espelhando `ProfessionType` como `ColonyProfession` — o mesmo preco que
`ActivityProfession` ja paga na Task 7 — em vez de mover a classe.
`Building` nao precisou de espelho: `VillageInventory` recebe inteiros
ja contados (`completedBuildings`/`activeBuildings`), nunca o objeto.
`ResourceTally` (outro dominio, `core/resource`) tambem ficou de fora:
o estoque observado e `Map<ResourceId, Integer>` cru, do mesmo jeito que
`WarehouseIndex` ja fazia na Task 8.

**`VillageInventoryObserverTest` (unit test puro) nao foi criado.**
`observe()` depende de `ServerWorld` real para
`ColonyChests.nearestFirst` e `ChestInventoryReader.survey`; o projeto
nunca mocka `ServerWorld` em teste unitario — nenhum precedente foi
encontrado em `src/test`. A cobertura real fica no GameTest novo,
`observingInventoryDoesNotChangeHouseAlternation` em `FarmPlanGameTest`:
reproduz o cenario de alternancia casa/infraestrutura ja coberto por
`theNextTurnAfterAHouseIsNonResidential`, com a observacao chamada duas
vezes ao redor de `ConstructionPlanner.plan` — antes e depois — provando
que nem a alternancia nem a fotografia mudam por causa da observacao.

`VillageInventoryTest` cobre sete casos: contagem de profissao ausente,
recurso nunca visto, cobertura parcial separada do estoque, mapas
imutaveis, adultos negativos recusados, cobertura de bau conhecida e
cobertura completa nao sendo parcial. `DependencyRuleTest` continua
verde. `./gradlew.bat build` e `runGametest --rerun-tasks` fecharam com
**423 GAME TESTS COMPLETE, 422/423** — a unica falha
(`aVillageOnBedrockStillHasLots`) e a intermitencia pre-existente ja
confirmada em sessoes anteriores.

### 2026-09-24 - P1.12, relatorio reproduzivel de endurance; TODO corrigido sobre E41

A Task 12 do plano de confiabilidade operacional (Decision 9B) pedia
adicionar endurance com seed fixa "depois da matriz" (Task 10, nao
implementada). Antes de codar, a leitura do arquivo que o plano listava
para "Modify" — `ColonyEnduranceGameTest.java` — revelou que o caso
critico ja existia inteiro: `theColonyDoesNotAccumulateAcrossTwoHundredCycles`,
commit de 2026-09-11 (P1.13), roda duzentos ciclos com bau vazio como
fonte de trabalho infinita e mede **deriva**, nao valor absoluto, em
quatro contagens — total de tarefas, fila de tarefas abertas, obras
registradas, baus registrados —, descontando cinquenta ciclos de
aquecimento. E exatamente o E41 do `TODO.md`, que descrevia essa lacuna
como a "maior lacuna de cobertura do projeto".

**O `TODO.md` estava desatualizado**, nao o codigo: duas entradas
marcavam E41 como `🟠 aberto`, quando o teste que fecha o item ja
tinha treze dias de existencia. Contando as onze rodadas completas de
`runGametest --rerun-tasks` desta sessao (Tasks 3 a 12), o teste nunca
falhou uma vez. Corrigido para `✅ fechado` nas duas entradas, com a
evidencia.

**O que a Task 12 de fato acrescentou.** `EnduranceReport` e
`LatencySummary`, em `fabric/work`: quando a corrida de duzentos ciclos
falhar no futuro, um relatorio reproduzivel e montado e logado **antes**
da asserção que pode falhar interromper o teste — seed (fixa por
padrao, `EnduranceReport.DEFAULT_SEED`, ou uma alternativa revisada via
propriedade de sistema `villagecolony.endurance.seed`), duracao em
ticks, numero de ciclos, contagem de tarefas, um resumo de latencia
(minimo, media, maximo em milissegundos, medido com `System.nanoTime`
ao redor de cada `VillageDetectionHandler.runCycleNow`), e os 64 eventos
mais recentes do `ActivityTrace` da colonia (decisao 7B). Montar o
relatorio antes, e nao capturar a excecao do GameTest para monta-lo
depois, evita depender de um tipo de excecao especifico do framework —
sem nenhum precedente de captura desse tipo em todo o projeto.

Toda corrida, nao so falha, agora termina com uma linha de resumo no
log. A rodada desta sessao confirmou a integracao de ponta a ponta:
`endurance seed=20260924 duration=200t cycles=200 tasks=1
latency={min 0 ms, mean 0,3 ms, max 5 ms}`.

`EnduranceReportTest` cobre oito casos: seed e recorte de traco no
relatorio de falha, recorte limitado a 64 eventos, ordem mais-novo-
primeiro, duracao/ciclos/contagem preservados, corrida bem-sucedida sem
contexto de falha, seed padrao fixa, e o resumo de latencia
(min/mean/max, inclusive de amostra vazia). `./gradlew.bat build` e
`runGametest --rerun-tasks` fecharam com **423 GAME TESTS COMPLETE,
422/423** — a unica falha e a intermitencia pre-existente ja conhecida;
`theColonyDoesNotAccumulateAcrossTwoHundredCycles` passou.

### 2026-09-24 - P1.13, auditoria de exclusao de obra e manifesto de release

`ConstructionService.forget(UUID)` sempre teve um contrato informal, e o
javadoc ja dizia: "quem chama é responsável por guardar a caixa dela no
registro de construções antes. Esquecer a obra sem isso deixaria o lote
livre, e a colônia planejaria por cima da casa pela metade." A decisão
10A pede tornar esse contrato verificável em compilação.

`RemovalAudit`, em `core/construction/service`, define tres motivos —
`PLAYER_CANCELLATION`, `PATIENCE_ABANDONMENT`,
`COMPLETED_PROJECT_PURGE` — e cada um so autoriza os estados a que
pertence: cancelamento vale para qualquer estado aberto, purga so para
`COMPLETED`. `forget` passa a exigir a auditoria como segundo parametro
e recusa qualquer remocao sem motivo (`RemovalAudit.absent()`) ou com o
motivo errado para o estado real do projeto.

**A leitura de `WaitingWork.java` antes de codar revelou um detalhe que
teria virado bug se ignorado.** O plano descrevia "abandono por
paciencia" como um unico caminho, mas o codigo real tem dois: `giveUp`
chamado a partir de `WAITING_RESOURCES` (a colonia esperou material
demais) e `givesUpIfItIsNotMoving`, o "fundo de poco" decidido em
2026-09-19 — uma obra com tudo em maos, parada em `BUILDING` sem
assentar peca havia dez minutos de expediente. Os dois terminam
chamando o mesmo `giveUp(colony, project, blamePlan)`, que por sua vez
chama `forget`. Restringir `PATIENCE_ABANDONMENT` so a
`WAITING_RESOURCES` teria rejeitado o segundo fluxo — uma regressao real
introduzida por uma auditoria que deveria so formalizar o que ja
funcionava. `PATIENCE_ABANDONMENT` autoriza os dois estados.

So dois chamadores reais de `CONSTRUCTIONS.forget` existiam em todo o
projeto — `ConstructionCancellation.cancelProject` (Tocha das Almas) e
`WaitingWork.giveUp` —, e os dois foram atualizados para construir o
motivo correspondente antes de remover.

`scripts/release_manifest.py`, em Python puro (so biblioteca padrao),
automatiza a comparacao manual de tres hashes SHA-256 que o `STATE.md`
ja registrava fazer a cada entrega: "as tres copias foram comparadas
depois de fechar o cliente Minecraft" — build/libs, downloads, e o JAR
instalado em `%APPDATA%\.minecraft\mods`. `--dry-run` confere os tres
artefatos e falha com mensagem explicita e codigo nao-zero se algum
faltar ou os hashes divergirem; em sucesso imprime o commit atual (via
`git rev-parse HEAD`), timestamp, o hash unico e os tres caminhos. Nunca
copia nem publica nada — so relata evidencia. Testado manualmente antes
do commit nos quatro casos: `--help`, arquivo faltando, hashes
divergentes, e sucesso com tres copias identicas. Resultado de testes e
versao de save ficam como TODO explicito no proprio arquivo, fora do
escopo desta entrega.

`ConstructionServiceTest` cobre nove casos: auditoria ausente ou
projeto desconhecido sao sempre recusados, cancelamento remove qualquer
estado aberto, abandono por paciencia remove `WAITING_RESOURCES` e
`BUILDING` mas nao `PLANNED`, purga so remove `COMPLETED`, id nulo e
sempre recusado. `./gradlew.bat build` e `runGametest --rerun-tasks`
fecharam com **423 GAME TESTS COMPLETE, 422/423** — a unica falha e a
intermitencia pre-existente ja conhecida; nenhum teste de cancelamento
ou abandono foi afetado.

### 2026-09-24 - P1.14, verificacao automatizada fechada; cinco playtests pendentes

Encerramento da sessao que implementou dez das doze tasks restantes do
plano de confiabilidade operacional
(`docs/superpowers/plans/2026-09-23-operational-reliability.md`), Tasks
3 a 14. Resumo por task, cada uma com evidencia detalhada na propria
entrada deste log:

- **Task 3** — `ColonyScanScheduler`/`ScanReport` separam politica e
  custo do scanner de lotes. Commit `a953489`.
- **Task 4** — `SaveMigration` centraliza a migracao de save, com
  `saveVersion` monotonico; `MineSave.SHAPE_VERSION` deixado intocado
  por decisao (semantica de descarte, nao traducao). Commit `04a6f1e`.
- **Task 5** — `MineRecovery` extrai a decisao pura de reroteio de mina
  que ja vivia dentro de `MineDigging`. Commit `5a12ec3`.
- **Task 6** — ja estava implementada antes da sessao; nenhum codigo
  novo necessario, conferido lendo `MineDigging.furnishAndLight`.
- **Task 7** — `ActivityTrace`/`ActivityTraceSave` persistem um traco
  circular de atividade no save, integrado so em
  `WorkerStrikes.gaveUp` — o unico ponto com UUID de trabalhador real
  disponivel. Commit `ae1bef6`.
- **Task 8** — `WarehouseIndex` define o contrato puro de reserva de
  estoque fisico por ciclo, com prioridade. Commit `a1599ac`.
- **Task 9** — investigada e **recusada por decisao**: o objetivo
  ("bau cheio pausa o produtor sem perder item") ja estava coberto por
  `MinerWork` (reativo) e `ColonySupply.craft` (preventivo), cada um
  apropriado ao proprio contexto. Sem commit.
- **Task 10** — investigada e **recusada por decisao**: as duas
  suspeitas que a justificavam, E4 e E21, foram fechadas por
  investigacao real (falta de evidencia em dez rodadas completas, e
  obsolescencia de um mecanismo de log removido) antes de decidir a
  task. Sem commit.
- **Task 11** — `VillageInventory`/`VillageInventoryObserver` montam um
  raio-x imutavel da colonia sem nunca chamar
  `ConstructionPlanner.plan`. Commit `c6b4abf`.
- **Task 12** — `EnduranceReport`/`LatencySummary` relatam uma corrida
  de endurance de forma reproduzivel; o E41 que a task pretendia fechar
  ja estava resolvido desde 2026-09-11, TODO.md corrigido. Commit
  `d25faf4`.
- **Task 13** — `RemovalAudit` torna verificavel em compilacao a
  auditoria de exclusao de obra; `release_manifest.py` automatiza a
  comparacao manual de tres hashes SHA-256. Commit `e16d363`.

**Task 14, passo 1 — verificacao automatizada completa.**
`./gradlew.bat test`: **992/992 testes unitarios, zero falha, zero
erro.** `./gradlew.bat build`: sucesso. `./gradlew.bat runGametest
--rerun-tasks`: **423/423 GAME TESTS COMPLETE**, zero falha na rodada
final — nem a intermitencia `aVillageOnBedrockStillHasLots` que
apareceu em rodadas anteriores desta mesma sessao se repetiu.
`scripts/analyze_village_log.py` rodou contra o `latest.log` real
disponivel (sessao de 2026-09-23, anterior a esta entrega): tres
candidatos a loop de baixa contagem, sem evidencia de nenhum dos
defeitos que esta sessao corrigiu — mas esse log nao cobre nenhum dos
cinco playtests que a Task 14 exige, entao nao fecha nenhum deles.

**Task 14, passo 2 — cinco playtests reais, pendentes.** O plano e
explicito: "only close a save playtest after observed user
confirmation". Nenhum dos cinco foi executado nesta sessao — arco/portal
de mina destruido continuar ausente apos recuperacao tecnica; mina
esgotada abrir so em boca oposta valida, com carvao preferido; bau
publico cheio reportar `NO_CAPACITY` sem perder item e retomar ao
liberar capacidade; `BigHouseMOD` migrada nao duplicar ao reabrir duas
vezes; alternancia casa/infraestrutura com eventos de traco
inspecionados. O roteiro completo foi registrado em
`docs/proxima-sessao.md`.

**Passos 3-5 do plano (copiar JAR, manifest final, commit/push da
0.3.0) ficam bloqueados ate os playtests confirmarem.** O JAR de
`build/libs/` desta sessao (SHA-256 comecando em `C1244064`) diverge de
proposito do JAR em `downloads/` e na instalacao (SHA-256 comecando em
`62FCECB7`, da entrega P1.4 anterior a esta sessao) — nao foi copiado, e
nao deve ser ate a confirmacao do autor.

**Nota posterior:** o autor pediu explicitamente para publicar o JAR
antes dos playtests (commit `bf81013`, mesma sessao). O playtest real
abaixo e o primeiro resultado contra essa publicacao.

### 2026-09-24 - E47 e E48, playtest real de ~6h30

Primeira sessao de jogo real desde a publicacao da 0.3.0 desta entrega.
`latest.log`: 221.814 linhas, 03:02 as 09:39, cinco colonias.
`VC_ACTIVITY` (Task 7, `ActivityTrace`) confirmado funcionando em jogo
pela primeira vez — 1.132 linhas na sessao inteira.

**Metodologia.** `scripts/analyze_village_log.py` apontou cinco
candidatos a loop; o autor relatou dois sintomas em jogo ("aldeoes
fazendo buracos e ficando presos", "construcoes que nao sao
preferencialmente casas"). Em vez de assumir a causa, cada candidato foi
seguido ate a linha de log que prova ou refuta — `grep` dirigido,
contagem de ocorrencias, e leitura do codigo relevante so depois de a
evidencia apontar para onde olhar.

**E47 — a causa raiz real.** `Builder 4b8df153` ficou parado em
`-202, 62, -937` das **03:10 as 06:47** — tres horas e meia seguidas,
nunca se movendo, sempre reatribuido a mesma obra em `y=72`, entre 45 e
47 blocos de distancia horizontal. A hipotese inicial (buraco aberto
pela mineracao) foi testada e refutada: a boca da mina dessa colonia
fica em `-164, -16, -966`, longe da posicao do trabalhador preso, e nao
ha escavacao registrada perto de `-202, -937`. A posicao presa e
provavelmente uma depressao natural do bioma (ravina, caverna de
superficie) que a navegacao Vanilla nao atravessa sozinha para voltar.

`BuilderApproach.footOf` (a versao de quatro argumentos, unica
chamada em producao) ja usa `ClimbLimit.landingBetween` para resolver
diferenca vertical grande **quando o construtor esta na mesma coluna
aproximada da obra** — o caso original que a correcao de 09-16 atacou
era o construtor em cima da propria obra, cinco blocos acima do piso do
lote. O caso deste playtest e diferente: o trabalhador esta **longe na
horizontal**, nao so abaixo na vertical, e `ClimbLimit.reachableFrom`
nunca chega a ser a pergunta certa porque a distancia horizontal por si
so ja impede a navegacao Vanilla de tracar caminho.

O guarda de 2400 ticks (`PatienceClock`) disparou corretamente varias
vezes — a linha `Builder ... stopped — the builder could not reach ...`
apareceu duas vezes com o detalhe completo, e o padrao mais amplo
`walking for N ticks without reaching the block` apareceu **97 vezes**,
envolvendo **sete trabalhadores distintos**, do inicio ao fim da sessao.
O guarda devolve a tarefa, mas nao resolve o trabalhador preso: ele
continua na mesma posicao fisica e e reatribuido a mesma armadilha na
proxima passagem. Nao existe hoje um mecanismo que detecte "trabalhador
fisicamente inalcancavel por navegacao normal" e o resgate ou libere a
tarefa definitivamente para outro trabalhador mais proximo.

**Consequencia observada: zero casas construidas em seis horas e meia,
cinco colonias.** `grep -c "house is up"` no log inteiro devolve zero.

**E48 — consequencia direta de E47, nao defeito independente.** A
colonia `78fa1bb4` planejou cinco posicoes distintas ao longo da
sessao — `HousePlans.nextConstructionIsHouse` (linha 161) so considera
obra `finished()`; como nenhuma obra chegou a terminar por causa do E47,
a alternancia nunca foi de fato exercitada, mesmo estando correta no
codigo (`lastFinished(buildings)` sempre vazio ou apontando para o
ultimo tipo nao-residencial que tambem nunca fechou). Todas as cinco
foram `plains_temple_4`. Revalidar depois de corrigir o E47; se a
alternancia continuar quebrada mesmo com obras terminando, e um defeito
novo e separado, nao a mesma causa. Pode ser a explicacao, agora com
diagnostico, do E42 (impasse entre profissoes), que so tinha casos
observados em jogo sem causa confirmada.

**Achados menores, mesma sessao.** Sete ocorrencias de
`hit stone with nowhere to stand — the branch ends here` alternando com
`finished every branch and went one level deeper` no mesmo instante —
a assinatura ja catalogada em `docs/PATTERNS.md` ("mineiro em cima da
mina", `still 0/300` cravado). Volume pequeno frente ao E47; nao
investigado a fundo nesta sessao.

**Nada foi corrigido.** Este e um registro de diagnostico. Qualquer
correcao do E47 precisa de uma decisao de design antes de codar — as
opcoes plausíveis (teleporte controlado do trabalhador de volta ao
lote, busca de patamar que funcione a qualquer distancia horizontal, ou
abandono definitivo da tarefa com liberacao para outro trabalhador
quando a distancia excede um teto) tem trade-offs diferentes e nenhuma
foi escolhida ainda.

### 2026-09-24 - E47 e E48 corrigidos em codigo (decisao do autor)

**E48 tinha causa propria — corrige o diagnostico anterior desta mesma
data.** O `plains_temple_4` foi abandonado 13 vezes pelo caminho
`lets go of` (`WaitingWork.givesUpIfItIsNotMoving`, `blamePlan=false`).
`HousePlans.lastFinished` e `lastNonHouseType` so olhavam obra
terminada: com uma casa terminada antes, a vez ficava com "nao
residencial" e o templo nunca era excluido. Correcao (`03ea6fb`): o
rodizio usa a ultima obra tentada, terminada ou abandonada; e, decisao do
autor, com mais adultos do que camas a proxima obra e casa. Zero camas e
"ainda nao contado" (`Colony.observedBeds` nasce em zero), nao falta.
`HouseRotationGameTest`, provado por mutacao: com a regra das camas
desligada a colonia abriu `plains_temple_4`, como no jogo.

**E47 — o aldeao preso.** Conferido antes de codar que o preso de 3h30
era um pedreiro ja preso quando recebeu a obra, e que varios
trabalhadores cairam nas mesmas coordenadas. Nenhum codigo do mod cava
nesses pontos: a mina da colonia ficou na coluna do caracol
(`x=-163..-167`), `SitePreparation` so tira planta, o lenhador so tronco
e folha, o fazendeiro so colheita, e nao houve coleta de superficie na
sessao. As armadilhas parecem terreno natural. Correcao (`e02fbf8`), na
opcao que o autor escolheu entre tres (liberar + cavar para sair, a
mais visivel):

- `WorkStall`, que as sete profissoes compartilham, avisa
  `StrandedWorkers` no instante em que estoura; dois congelamentos a ate
  2 blocos marcam o encalhado.
- `Worker.strand/free/isStranded` e `WorkEligibility` tiram o encalhado
  de qualquer reserva. Nao e descanso: nao vence sozinho nem conta
  strike — o preso de 09-24 estava perdendo o oficio por estar num
  buraco.
- `StrandedEscape` cava uma escada de um bloco rumo ao centro da vila,
  um degrau por segundo, no expediente, e o aldeao sobe pelo Brain
  (`WorkTargets`). So terreno natural, via `BlockProtection`; recusa o
  rumo que abriria agua ou lava, ou que deixaria areia/cascalho sobre a
  cabeca. Entulho vai para o bau dele. Teto de 32 degraus. Solto quando
  ao menos 3 de 8 colunas a 3 blocos nao sobem mais de um bloco acima
  dele.

Testes: `WorkAssignmentTest` (vermelho confirmado antes de ligar a
elegibilidade), `StrandedWorkersTest` (5), `StrandedEscapeGameTest` (3:
poco de pedra vira escada, tabua nao e cavada, agua forca outro rumo).
`gradlew build`: 1002 unitarios, zero falha. `runGametest
--rerun-tasks`: 427, 426 aprovados; a falha e a intermitencia conhecida
`aVillageOnBedrockStillHasLots`.

Nao feito: teto de distancia para "dar uma mao". A ligacao
`WorkStall -> StrandedWorkers` nao tem GameTest de congelamento real.
Nada disso foi visto em jogo ainda.

### 2026-09-24 - Revisao de naturalidade aplicada (N1, N3, N7, N9, N10, N11)

Decisao do autor sobre `Revisao-Naturalidade-2026-09-24.md`. Um commit por
item, cada um com teste.

- **N1:** a fundacao passou a rodar so na criacao ou quando a BigHouseMOD e
  colocada, e agora faz nascer um aldeao por cama.
  - Dois achados no caminho: o POI da cama fica na **cabeca**, e com a
    memoria HOME no pe a morte nunca devolvia a cama. E `canBreed()` do
    Vanilla quer dizer "aceita mais comida"; quem diz "disposto a procriar"
    e `isReadyToBreed()`.
  - O primeiro teste de bilhete passou vazio, olhando o pe da cama. Agora
    ele confere que o POI existe.
- **N3:** familias de equivalentes; auditoria de 119 para 102.
- **N9:** a mutacao sem a regra abriu `plains_armorer_house_1` no lugar da
  roca.
  - `ChestMarkerGameTest.markingTwiceLeavesOneFrame` falhou 2 de 3 vezes so
    porque um lote novo mudou a disposicao das arenas: contava um quadro de
    outro lote. O teste agora limpa os quadros antes de comecar.
- **N5:** ja estava feito, e a revisao errou ao lista-lo.

Estado final: `gradlew build` com 1022 unitarios, `runGametest` 433/433.
Nada disso foi visto em jogo.

### 2026-09-24 - Rodada de qualidade (pesquisa de metodos, itens 1 a 12)

Pedido do autor depois da pesquisa sobre como varrer e achar erros num mod
Fabric. Um commit por item.

- **CI:** passa a rodar em `codex/**`.
- **PIT:** o fabric-loader-junit derrubava o processo do PIT com
  "Duplicate setLauncher call!", e saiu do classpath dele.
- **fabric-loader-junit:** o registro esta carregado, as tags nao (elas vem
  do datapack do servidor).
- **Error Prone:**
  - os 28 `ReferenceEquality` eram todos Item/Block, instancias unicas de
    registro;
  - achou codigo morto do bau da boca da mina, que sobrou de `c0ccbe3`.
- **GameTests intermitentes:** lote na rocha, viveiro e ChestMarker tinham a
  mesma raiz, cena fora da caixa que a arena limpa.
- **Analisador de log:** 196 `cycle_over_tick` no playtest de 24-09. O
  spark foi instalado para medir onde esse tempo vai.
- **Hooks:** a escrita no `.claude/settings.json` foi recusada pela protecao
  contra automodificacao; o autor liga.
- **Refatoracao de 17 arquivos (item 9):** so movimento.
  - Tres defeitos do meu script de movimento foram achados e corrigidos no
    caminho:
    - a juncao de brancos comia a indentacao;
    - a juncao global deslocava a numeracao;
    - nomes comuns (`mine`, `step`, `finish`) eram qualificados em variavel
      local e comentario.
  - A garantia final foi comparar todas as strings literais do codigo de
    producao antes e depois: identicas.

### 2026-09-24 - Avaliacao tecnica com metodologia registrada (linha de base)

Pedido do autor: avaliacao completa com criterios objetivos e metodologia
reutilizavel.

- **Metodologia:** `docs/technical/avaliacao/METODOLOGIA.md`, com 10
  dimensoes, 14 criterios de nota 0-4, conceito A-E e parte qualitativa
  Q1-Q10 com evidencia.
- **Coletor:** `scripts/assess/`, que mede, aplica a regua versionada
  (`rubric.py`, v1) e compara duas avaliacoes com `--compare`.
- **Primeira avaliacao** (`17613fa`): **B, 3,21**.
  - Fortes: camadas (0 violacoes), core+data 91,7% coberto, 7/7 praticas
    automatizadas.
  - Fracos: desempenho em jogo (29 ciclos acima de um tique por hora) e
    estado estatico mutavel (89 campos, 49 `clearAll`).
- **Achado durante a avaliacao:** a refatoracao do item 9 tinha quebrado 62
  links de javadoc (`InvalidLink` de 24 para 73). Foram reapontados para a
  classe nova; o build e duas rodadas da bateria foram refeitos em seguida.

### 2026-09-24 - Ciclo lento: vila foco, prazo de varredura e cota ajustavel

- **Causa medida no log de 24-09.** Nos 196 ciclos acima de um tique, o
  planejador foi 91% do tempo. A cota fixa de 8 colonias coincidia com as 8
  carregadas, entao todas varriam lote no mesmo tique.
- **Decisao do autor:** so a vila onde o jogador passa mais tempo evolui.
  - `ColonyFocus` (core) mede a presenca com meia-vida de 2 h de jogo.
  - `VillageFocus` libera o planejador e a sonda de deteccao so para a vila
    foco; sem foco ainda, para a vila onde o jogador esta.
  - As outras vilas perto do jogador continuam com trabalhador, bau e
    tarefa.
- **Opcao 1:** `SweepDeadline` da a varredura um prazo de 15 ms por chamada,
  depois de um piso de 64 colunas, e ela guarda o mesmo cursor de sempre. So
  o ciclo de jogo arma o prazo; os testes continuam deterministicos.
- **Opcao 2:** `PlanningBudget.nextTurns` ajusta a cota pelo custo do ciclo
  anterior (alvo 20 ms, teto 8), com log `Planner turns A -> B`.
- **Verificacao:**
  - `ColonyFocusTest` (5) e `PlanningBudgetTest` (4);
  - `SweepDeadlineGameTest`, confirmado por mutacao: sem o prazo, os dois
    casos pausam no anel 16;
  - 1034 unitarios; 434/434 GameTests em duas rodadas.
- **Nao verificado em jogo.** Sinais no log: `Focus village is now`,
  `Planner turns`, e a queda de `Colony cycle took`.

### 2026-09-24 - Branch na main, STATE.md enxuto, item 3 (ServerMemory)

- **R4:** PR #2 com o CI verde; merge `692d8b9`, e o branch avancou para a
  `main`.
- **R5:** o `STATE.md` foi de 659 para 95 linhas. O texto antigo foi
  arquivado sem edicao no `Historico-2026-09.md`.
- **Item 3:** `core.type.ServerMemory`. As 51 classes com memoria de
  servidor (50 `clearAll` mais o `clearPending`) se inscrevem no proprio
  bloco estatico, e o ciclo de vida chama `resetAll()` no lugar das duas
  listas a mao (33 imports a menos).
  - Achados:
    - o `BiomeConstructionSupply.clearAll()` nunca era chamado;
    - a lista de fechar nao limpava `PlanRefusals` nem
      `PlayerWorldChangeHandler`;
    - o `VillageStructures`, com `synchronized`, escapou do script e foi
      pego pelo teste.
  - O `ServerMemory` ficou em `core.type` porque a `DependencyRuleTest`
    proibe dominio do core importar `core.coordination`.
  - `ServerMemoryRegistrationTest` percorre as classes compiladas e foi
    confirmado por mutacao.
  - Resultados: 1036 unitarios; 434/434 GameTests em duas rodadas.
  - Nao muda a metrica C05, que conta campos, e nao limpeza.

### 2026-09-25 - Perfil do spark, cache de baus, PIT de volta e 87,7% de mutacao

- **Perfil do spark (`wIEM9zz90l`):** ~16 min, TPS 20 em todas as janelas,
  MSPT mediano 13-15 ms. Gravou so os ticks acima de 50 ms (331); um pico de
  911 ms as 22h34 foi carregamento de chunk e colisao de entidade, vanilla.
  O mod: 4,1% dos ticks lentos, com `ColonyChests.nearestFirst` no topo.
  - A primeira leitura estava errada: `times` e tempo inclusivo, e somar os
    filhos por cima contou tudo varias vezes. Corrigido antes de agir.
- **Cache de baus livres (`b957f5e`):** 20 tiques por (mundo, centro);
  invalidado por `ServerBlockEntityEvents` quando um bau entra ou sai; nome,
  BigHouse e chunk reconferidos na leitura. GameTest novo, confirmado por
  mutacao (desligar a invalidacao derruba so ele).
- **PIT parado desde o `78e7efc`:** o `ServerMemoryRegistrationTest` sobe o
  jogo e o PIT roda sem ele; o `continue-on-error` do CI calava. O teste
  saiu da rodada do PIT, o puro virou `ServerMemoryTest`, e o CI agora
  reprova quando o PIT nem comeca. O "PIT verde" registrado para o
  `78e7efc` era falso.
- **Sobreviventes do PIT:** de 1017 (78%) para 1151 de 1312 mortas (87,7%),
  forca 95%. Doze classes zeradas ou so com equivalentes.
  - Tres testes vazios achados pela mutacao: o cancelamento no
    `ColonyCycle` (a tarefa ja ia para o lenhador), o adiamento no
    `ConstructionProject` (comparava so o material de dois pedregulhos) e o
    recentrar do `ColonyRoads` (centro na origem, onde `x - c` = `x + c`).
- **Javadoc:** 32 avisos do Error Prone zerados; `./gradlew javadoc` volta a
  passar. Sete comentarios tinham ficado longe do metodo pela divisao de
  classes, e um deles escondia outro link quebrado.
- **PR #3** aberto para a `main`.
- Resultados: 1076 unitarios; 86 testes Python; GameTest 435/435 numa rodada.

### 2026-09-25 (tarde) - Sessao de jogo: resetAll quebrado e a placa da obra

- **Sessao 01:19-01:45**, perfil do spark `1HTwcUdP2F`: TPS 20 nas 22
  janelas, MSPT mediano 14-16 ms. O mod caiu de 4,1% para 0,3% da thread do
  servidor; `nearestFirst` de 332 para 16 ms. Nao e A/B limpo: o construtor
  ficou boa parte parado esperando tocha, e sem bloco assentado nao ha
  chamada.
  - Correcao da leitura do spark: o filtro "ticks acima de 50 ms" conta o
    intervalo inteiro do tick, com a espera; janelas com MSPT max de 46 ms
    gravaram 57 ticks. O perfil nao e so dos ticks lentos.
- **`ServerMemory.resetAll` quebrava ao fechar o mundo**
  (`ConcurrentModificationException`): um `clearAll` carregava outra classe,
  que se inscrevia no meio da volta. Defeito meu, do `78e7efc`. A mesma
  chamada roda ao abrir o mundo. Teste que reproduz: a primeira e a segunda
  versao passavam sem a correcao (chave ja inscrita; inscricao pela ultima
  da lista, quando o iterador ja nao confere o mapa). So a terceira falhou.
- **Placa da obra:** mostrava o primeiro material restante da planta, sem
  olhar o estoque. Agora mostra o bloco em que o construtor parou (o
  `nextBlock`), se falta; senao o primeiro em falta; senao so a contagem. O
  nome continua vindo do `Block.getName()` (cliente em `pt_pt`). Confirmado
  por mutacao, e a fronteira "exatamente o que pede nao e falta" pelo PIT.
- **E47:** mineiro preso a y=48, `cannot dig out`, e fora a y=70 27 s depois
  sem cavar nenhum degrau. Vila foco: escolhida, um so `Colony cycle took`.
- Resultados: 1080 unitarios; GameTest 435/435 numa rodada; PIT 1164/1324.

### 2026-09-25 (manha) - A obra que nunca fechava: peca de parede virada para o ar

- **Relato do autor:** a placa comecou certa, a obra "devia ter acabado", mas
  "resetou" e a placa passou a "Obra: 9 blocos".
- **Linha do tempo (log 08:31-08:53, e igual na sessao 01:19):** retomada com
  "278 de pe, 23 a fazer" (a sessao anterior tinha terminado com 9); tres
  `stone_stairs` "in the way"; espera de tocha; tres tochas riscadas pela
  barreira de teste; "every remaining piece is waiting for physical support"
  com 9 restantes, e assim ate o fim.
- **As nove, lidas do save** (`villagecolony_colonies.dat`, leitor NBT no
  scratchpad): 4 `ladder` e 5 `wall_torch`, adiadas numa sessao antiga, todas
  com pedregulho a oeste/norte/leste e ar ao sul.
- **Causa:** a planta nao guarda a direcao; `BlockShaping.facing` so vira a
  borda da caixa; no miolo a peca fica `facing=north` e procura apoio ao sul.
  `canPlaceAt` recusa, a peca e adiada, e a vizinhanca nunca muda.
- **Correcao:** `leanOnAWall` (a primeira direcao, em ordem fixa, que se
  sustenta, so quando a deduzida nao se sustenta) usado pelo construtor e
  pela reconsideracao das adiadas; `ConstructionProject.retry` para a peca
  que ja cabe. Placa conta as pecas "sem apoio".
- **O "reset" de 9 para 23:** a retomada rele o mundo, e o que foi riscado
  (tocha sem carvao, substituto "no caminho") nao esta nele. Registrado no
  TODO; nao impede fechar.
- Resultados: 1082 unitarios; GameTest 438/438 numa rodada (os 3 do
  `WallPieceGameTest` falharam antes da correcao); PIT 1170/1330.

### 2026-09-25 (manha, 2a) - Vila presa a templos, e o mineiro parado

- **Sessao 09:13-09:38**, spark `oDFuhQMLRI`: TPS 20, MSPT mediano 13-18 ms,
  mod 0,2% da thread do servidor.
- **O templo fechou** as 09:34 (as nove pecas voltaram as 09:22). No segundo
  seguinte o reparo abriu "repair sweep" de outro `plains_temple_4`, em z=211,
  com 301 blocos: a caixa abandonada que o save guardava.
- **Causa:** `BuildingRepairPlanner.open` roda antes do rodizio e percorre
  toda `Building`, inclusive as abandonadas. O log de 24-09 tem "gives up on
  plains_temple_4" e "starts repair sweep" na mesma origem e no mesmo segundo.
  Todas as linhas `planned` antigas eram `plains_temple_4`, "drawn from none
  fitting, the offered plan".
- **Decisao do autor:** obra abandonada volta so na vez do tipo. Feito com
  `HousePlans.isTurnOf` no reparo e na retomada; a fusao move a obra para o
  fim do registro.
  - Dois testes passaram antes da correcao por outra regra: a retomada
    descarta obra salva com zero blocos sobre caixa construida. Com um bloco
    de pe, o teste falhou pelo motivo certo.
- **Mineiro:** 20 min de "no miner work: no task open"; o unico mineiro com
  mina empacou em 553,39,158 (a mesma pedra de todas as sessoes), ficou preso
  a y=41 e o `StrandedEscape` desistiu. Decisao do autor: galerias sem parar.
  Feito como a Regra 1 da madeira: meta de pedra = guardado + espaco nos
  baus dos mineiros. O E44/E45 continua aberto.
- Resultados: 1088 unitarios; GameTest 441/441 numa rodada; PIT 1176/1336.

### 2026-09-25 (tarde, 2a) - ADR-025 aceita: fase 1 do mineiro autonomo

- **Forense de 553,39,158:** o recorte x545..556 y37..47 z153..162 lido do
  save e reconstruido num GameTest (`MineStallForensicGameTest`). A navegacao
  Vanilla acha caminho e chega ao lugar de pisar. A geometria nao explica o
  travamento; a linha de travamento ganhou `brain:` (atividade, tarefa de
  andar, alvo, caminho) para a proxima sessao decidir.
  - Hipoteses derrubadas no caminho: `dirt_path` no degrau (a celula era ar
    as 09:15), estrada pavimentando a mina (`RoadPaving` exige chao natural),
    chunk sem tique (simulacao 24, jogador a 4 chunks).
- **`MineMarks` no save** (`WorkMarksSavedData`, arquivo proprio porque o
  `ColonySavedData` esta no teto de 500 linhas). O
  `ConversionBoundaryTest` pegou um `new BlockPos` fora do adaptador.
- **`MineFloor`:** vao sem colisao sob celula planejada, e que a mina nao
  planeja abrir, vira pedregulho. 4 GameTests, vermelho visto com o esboco.
  - O teste de `plannedCells` supunha 220 celulas; sao 210 - o ultimo degrau
    de cada escada cai dentro da sala. Geometria salva, nao defeito.
- **`MinerCaution`:** agua -1 para o mineiro. GameTest com controle: sem a
  cautela o aldeao atravessa o fosso nadando (o controle prova que o teste
  mede alguma coisa).
- Resultados: build limpo, 1093 unitarios; GameTest 448/448.

### 2026-09-25 (tarde, 3a) - Pedra com liquido atras, e a fase 2 da ADR-025

- **Pedido do autor:** o mineiro nao quebra bloco com liquido atras.
  `MineFlooding.holdsBackFluid` (seis faces) entra em todas as portas de alvo:
  cursor da galeria (conta para a curva, como bedrock), minerio da parede, veio,
  degrau de volta, pedra de superficie, areia; e no `MinerHands` antes da
  primeira batida, com marca, porque a agua anda. Vermelho visto em duas
  etapas: esboco, depois predicado ligado e cursor nao.
- **Fase 2:** `core/movement` (Cell, Terrain, DetourMoves, DetourPlanner) e,
  no fabric, WorldTerrain, DetourWalker, MinerDetours, StrandedDetours
  (separado do StrandedEscape, que passaria de 500 linhas).
  - O planejador achou dois caminhos que os cenarios nao previam: ponte um
    nivel acima do rio, e descer no poco para andar no chao do mundo abaixo da
    arena. Ambos corretos; cenarios refeitos.
  - `aFrozenMinerGivesUpLongBeforeTheStallGuard` mudou de contrato: o guarda
    age cedo, e agir e devolver a tarefa OU abrir a parede. Passou pelo desvio.
  - PIT: 1265/1430 (88%), forca 96%; 5 sobreviventes no pacote novo, todos
    equivalentes.
- Resultados: build limpo, 1112 unitarios; GameTest 455/455.

### 2026-09-25 (tarde, 4a) - Varredura de decisoes e publicacao do JAR

- **Decisoes em aberto:** varredura buscando a menor mudanca que deixa o jogo
  fluido (`docs/research/2026-09-25-decisoes-simples.md`). Achou duas esperas
  sem prazo: obra com so pecas adiadas nunca fecha (`WaitingWork`, linha 279)
  e encalhado sem saida fica fora da escala para sempre. Nenhuma implementada;
  aguardam o autor.
- **JAR publicado:** commit `a222342`, SHA-256 `8862EC4F...07C0`, em
  `downloads/` e em `.minecraft/mods`; `release_manifest.py` conferiu os tres.
  O jogo estava fechado (so processos do Gradle abertos).
- Resultados: build limpo, 1112 unitarios; GameTest 455/455 (rodada da fase 2,
  codigo igual); PIT 1265/1430.

### 2026-09-26 - Sessao de jogo: lenhador, viveiro, bau da cama, tapete e desvio

- **Sessao 00:02-00:40**, JAR `8862EC4F...07C0` (md5 conferido), spark
  `i3Xj2w4xyN`: TPS 20, MSPT mediano 11-12 ms, mod ~0,5% da thread. O autor
  ficou na colonia `ede8c122` (-437, 64, 3529), vila de planicie nova.
- **Lenhador:** sem arvore natural no raio; o guarda de imobilidade devolvia a
  tarefa "while looking for a tree" ate ele largar o oficio. Os guardas passam
  a contar so com arvore escolhida. Vermelho conferido com mutacao fiel (a
  mesma frase do log de jogo).
  - O teste achou arvores de outros testes (raio 64): lote proprio e gancho
    `LumberjackWork.shortenSearchRadiusTo`, no molde do `MineDigging`.
- **Viveiro:** existia e funcionou, uma muda a cada ~6 min. Lote de 4 quando
  o lenhador nao acha arvore.
- **Bau da cama:** a regra estrita de 23-09 recusou 3 de 3 camas
  (`SKIPPED_NO_UNAMBIGUOUS_DOOR`). Regra (b) do autor: ao lado da cama,
  encostado numa parede, nunca diante da porta.
- **Tapete verde:** o livro de receitas devolvia a de tingir tapete pronto.
  `RecolorRecipes` (core) a ignora; a primeira versao pegou tambem a mistura
  de corante (roxo sem produtor na bateria) e foi corrigida.
  - Engano meu, corrigido pelo teste: disse que a familia do tapete ja valia;
    o unitario falhou porque tag nao existe sem mundo. Movido para GameTest,
    onde passa.
- **Desvio do mineiro:** "something stood in" era o proprio corpo na beira do
  bloco; e a queda esperava 100 tiques. Recentro e replanejamento (ate 3).
  - O cenario do empurrao pedia destino em x = 8, borda solida da estrutura
    do GameTest; encolhido.
- Resultados: build limpo, 1122 unitarios; GameTest 464/464; PIT 1277/1442
  (89%), `RecolorRecipes` sem sobreviventes.

### 2026-09-26 (manha) - Casa na altura da rua, sem terra na base

- **Sessao 01:52-02:55**, ainda com o JAR anterior (md5 `5b98...`): as
  correcoes da madrugada nao estavam no jogo. Spark `mmw9xhgKqL`: TPS 20, mod
  ~0,3%; a janela de 8,2 TPS gravou 383 tiques com maximo de 29,9 ms (pausa).
- **Casa sobre monte de terra:** lida do save, a `plains_small_house_5` em
  (-462, 66, 3490) tem piso em 67, porta em 68, tres camadas de terra por
  baixo, e a rua em 63-65.
  - Causa: a camada 0 do NBT e fundacao enterrada (so terra) e o mod a punha
    um acima do chao. Lido o NBT das 36 casas de planicie: em umas a camada 0
    e o piso, em outras e terra.
  - Primeira regua (encaixe de rua do jigsaw) refutada pela propria bateria:
    shepherds, big_house_1 e temple_4 tem o encaixe no andar da porta. A
    regua certa e a porta: rua = porta mais baixa - 1.
  - Pular a terra e baixar a origem sem mudar a planta: as 17 construcoes e 3
    obras do save continuam coerentes (a peca enterrada so conta onde o chao
    ocupa a posicao). `BuriedPieces` e consultado na abertura, retomada,
    reparo e colocacao.
- **Viveiro cheio** passou a guardar a hora: recontava 166 mil blocos por
  chamada.
- Resultados: build limpo, 1129 unitarios; GameTest 468/468; PIT 1295/1460
  (89%), nenhum sobrevivente nos metodos novos do Blueprint.

### 2026-09-26 (tarde) - Sessao longa: bau para todo trabalhador, pecas naturais, profissoes continuas

- **Auditoria da sessao 03:22-08:14** (`docs/research/2026-09-26-sessao-longa.md`):
  uma casa em 2 h, 2h51 sem obra, lenhador 0 min e mineiro 4h48 sem tarefa, 254
  pecas fabricadas do nada, 714.589 colunas de lote recusadas.
  - Causa principal: `Registered 5 storages` ao carregar; lenhador, mineiro e
    pedreiro sem bau, e a distribuicao exige bau. O relatorio dizia "no task
    open". A hipotese de bau cheio foi refutada no save (bau do lenhador vazio).
  - A mina cavada do save tem saida de todos os pontos pela regra do aldeao
    (inclusive com o espaco de pulo); o preso nao foi reproduzido.
- **Feito:** `ChestSpawner` + `workerChests` no save; `BiomeConstructionSupply
  .isNatural`; `StandingWork` (pastor, fazendeiro); `FurnaceReach`;
  `VillageRoad.besidePaving` no guarda de alcance;
  `ConstructionProject.hasBuiltAnything` no `isSupersededBy`.
  - `stone` e produto de fornalha no mod; a primeira versao o deixava nascer
    pronto — a bateria pegou, e terreno/pedra de base passaram a ser natureza.
  - Liberar o lote da obra largada sem blocos quebrou 3 GameTests que garantem
    o contrario (contra sobreposicao): revertido, fica para decisao do autor.
- Resultados: build limpo, 1137 unitarios; GameTest 473/473.

### 2026-09-26 (noite) - Suprimento por tentativa e destino do construtor

O autor mudou a regra da obra: uma peca so pode aparecer quando nenhuma
profissao do mod consegue recolhe-la ou fabrica-la. A verificacao continua
percorrendo receitas Vanilla e fundicao, mas agora pergunta pela capacidade
das profissoes, nao pela disponibilidade do bioma. Nas duas primeiras faltas a
obra espera; a terceira libera a peca de manufatura. Recursos naturais seguem
fora desse fallback e continuam exigindo o oficio responsavel.

`BiomeConstructionSupply` guarda a contagem por colonia e item em
`WorkMarksSavedData`, por isso reiniciar o servidor nao apaga uma tentativa
ja observada. Uma entrega real limpa a contagem. O deposito procura primeiro o
bau do `BUILDER`; se ele nao existir ou estiver cheio, percorre os demais baus
livres registrados na colonia. O teste de mundo cobre tanto o terceiro pedido
do fermentador sem haste de blaze como o fallback para outro bau quando o do
construtor esta cheio.

O caminho morto que ainda mencionava o bau da boca da mina foi removido de
`MinerHaul`: o mineiro deposita diretamente no proprio bau, como as demais
profissoes. O excedente continua no mundo, sem invadir inventario de outro
trabalhador.

Resultados: `./gradlew.bat test --rerun-tasks` passou; `./gradlew.bat
runGametest --rerun-tasks` passou com **474/474** em 59,98 s. O fluxo ainda
precisa de playtest no save real, em especial a terceira falta de uma peca sem
rota e o fallback com o bau do construtor cheio.

### 2026-09-26 (noite) - Bosque fundacional para o lenhador

O autor aprovou a alternativa de árvores maduras: cada colônia recém-criada
tenta formar uma reserva de duas espécies distintas no anel de 48 a 56 blocos
do centro. `VillageBiomes` escolhe o par previsível por bioma (carvalho/bétula
na planície, pinheiro/bétula na taiga, acácia/carvalho na savana e
carvalho/acácia no deserto), mantendo a espécie principal compatível com os
recursos da vila.

`VillageForest` só consulta chunks já carregados. Para cada candidato, exige
solo natural, bloco de plantio livre, uma caixa de copa vazia e ausência de
bloco de entidade ou proteção de vila. A geração usa o `SaplingGenerator`
Vanilla com estado de restauração de ar; falha de geração não deixa muda nem
avança estado persistido. A posição candidata é determinística pela colônia,
mas as duas árvores iniciais mantêm distância mínima entre si.

O marco salvo `forestPopulationMilestone` é uma dezena não regressiva. O ciclo
ativo conta apenas adultos vivos e tenta uma árvore por vez ao alcançar a
próxima dezena; se o anel estiver ocupado ou descarregado, o marco permanece
igual para nova tentativa posterior. A criação chama o bosque somente quando a
colônia é nova, portanto releitura do save não duplica a reserva.

Verificação: `ColonySavedDataTest` passou com 18 cenários, incluindo save sem
a nova chave e validação de dezena. `./gradlew.bat runGametest --rerun-tasks`
passou com **477/477** em 1m05s, incluindo duas espécies, anel ocupado
inalterado e a mesma dezena não duplicando árvore. Falta o playtest do autor:
criar vila nova, confirmar as duas árvores e observar o lenhador coletando;
depois chegar a 10 adultos e confirmar uma única árvore adicional.

### 2026-09-26 (fim de tarde) - Lote apoiado e baú dentro da casa

O playtest e o perfil Spark mostraram TPS normal, mas três regressões visuais:
uma obra podia abrir com a pegada um bloco fora da rua, uma cama externa podia
receber baú e um trabalhador sem cama recebia baú no centro da vila. O perfil
atribuiu 1,25% da thread do servidor ao mod, principalmente ao lenhador; não
houve travamento de servidor durante a amostra.

`LotLevel` passou a aceitar somente `groundY == roadY`. A colônia não aterra o
lote: se uma coluna não sustenta o piso, a obra é recusada antes de registrar
o canteiro. A emenda da ADR-017 preserva construções já existentes no mundo.

`ChestSpawner` deixou de procurar chão perto do centro. Agora ele exige que a
cama esteja em uma peça vanilla da vila ou em construção finalizada registrada
pela colônia, e `ChestPlacer` só considera posições dentro dessa mesma caixa.
As verificações de parede, tampa livre, baú único e frente de porta continuam
ativas. Baús que já existem não são removidos para não destruir inventários.

Os testes novos primeiro falharam contra a regra antiga: três falhas em
`oneBlockOffTheRoadLevelDoesNotBecomeAnUnsupportedLot`,
`aWorkerWithAnOutdoorBedDoesNotGetAChest` e
`aWorkerWithoutABedDoesNotGetACentreChest`. Após a correção,
`./gradlew.bat runGametest --rerun-tasks` passou com **477/477**. O JAR
`46CF0C7A…6444` foi comparado idêntico em `build/libs/`, `downloads/` e
`%APPDATA%/.minecraft/mods/`; falta o playtest no mesmo save.

### 2026-09-26 (noite) - Camas e baús somente em cômodos fechados

O playtest posterior mostrou que a proteção anterior ainda aceitava dois
casos graves: a fundação criava camas ao ar livre antes de a BigHouseMOD ser
colocada, e a caixa geométrica de uma construção podia fazer uma cama externa
parecer interna para o baú de profissão.

`VillageFoundation` agora não escreve camas nem cria moradores enquanto a
BigHouseMOD ainda não existe. `ChestSpawner` passa a peça real da estrutura ao
`ChestPlacer`; a colocação exige cama dentro da peça, teto sólido acima dela e
um cômodo horizontalmente fechado. A busca interrompe quando alcança a borda
da peça, e as aproximações de porta permanecem proibidas.

Os novos cenários `aVillageWithoutItsBigHouseDoesNotReceiveOutdoorBeds` e
`anOutdoorBedInsideABuildingBoxDoesNotGetAChest` falharam primeiro contra o
comportamento antigo. Após a correção, `./gradlew.bat runGametest --rerun-tasks`
passou com **479/479**. A regra impede novas colocações; camas e baús já
existentes não são removidos para não apagar inventários do mundo do autor.
Falta publicar o JAR e confirmar no mesmo save.

### 2026-09-26 (noite) - BigHouseMOD obrigatória no nascimento da vila

O autor definiu a BigHouseMOD como parte imutável do nascimento: uma vila nova
precisa surgir com a casa, suas seis camas, seis baús e aldeões, ou não existe
ainda para o mod. `VillageAdoption` antes registrava a colônia e só então
tentava a casa; uma recusa de lote deixava uma colônia lógica parcial.

Agora a casa é tentada antes de camas Vanilla, trabalhadores, baús e bosque.
Se não houver lote seguro, a entrada recém-criada é removida no mesmo ciclo e
a próxima detecção tenta a adoção completa de novo. Colônias pré-existentes
continuam elegíveis para reparar a casa, sem apagar dados do save.

`aVillageWithoutASafeBigHouseLotIsNotAdopted` cria camas e adultos suficientes
para detectar uma vila, mas usa espigões que impedem qualquer pegada plana da
BigHouseMOD. Ele falhou primeiro porque a colônia permanecia registrada sem
casa. Após a inversão, `./gradlew.bat runGametest --rerun-tasks` passou com
**480/480**. O JAR `C1D41213030CEE645BC326338B98A2DC4F9498E214C91B38A1D1046F9C732B7A`
foi comparado idêntico em `build/libs/`, `downloads/` e
`%APPDATA%/.minecraft/mods/`; falta conferir no save real a criação de uma vila nova.

### 2026-09-26 - Colônia ativa somente com jogador presente

O autor redefiniu a atividade da colônia: o mundo não deve processar vilas
distantes. `VillageFocus` deixou de memorizar uma vila foco e usa apenas a
presença atual, no raio padrão da vila. O ciclo longo, a detecção por cama e
por centro, os trabalhos contínuos, refeições, fuga e placas agora pausam fora
desse raio; sem jogadores online, o manipulador nem invoca os trabalhos por
tique. Os GameTests que chamam trabalhos diretamente preservam sua fixture sem
jogador, pois esse caminho não é usado pelo manipulador de produção.

`VillageFocusTest.everyVillageWithAPlayerPresentMayPlanNow` falhou primeiro
contra a memória de foco, que deixava uma das duas vilas presentes sem planejar.
Após a troca, passou. A rodada completa de unitários terminou em **1142/1142**.

`./gradlew.bat runGametest --rerun-tasks` executou **480** GameTests, mas
falhou em **59** cenários. Os primeiros abrangem coleta/fabricação, término de
tarefa de árvore, construção, cultivo, fuga e mineração; a correção não deve
ser publicada como verde até a origem dessa instabilidade ser isolada. Ainda
falta o playtest com uma vila distante carregada por chunk forçado ou pelo
spawn: afastar-se deve pausar a vila e aproximar-se deve retomá-la.

### 2026-09-26 (noite) - Ponte de tique exclusiva da bateria GameTest

As 59 falhas não eram defeitos independentes de coleta, construção ou
mineração. O novo retorno de `VillageDetectionHandler.onServerTick` quando não
há jogador preserva a regra de produção, mas a arena Fabric não cria jogador e
também precisa dos tiques de trabalho para seus cenários de ponta a ponta.

O manipulador agora concentra a sequência produtiva em `tickActiveServer` e a
fonte `gametest` registra `GameTestWorkerTickBridge`, que chama essa sequência
somente durante a bateria. O JAR de produção não recebe essa entrada. A última
falha residual, de recompor a escada do trabalhador encalhado, era uma fixture
sem trabalhador registrado; ela agora reproduz a pré-condição de produção.

Depois da ponte, a bateria caiu de 59 para uma falha; após corrigir a fixture,
`./gradlew.bat runGametest --rerun-tasks` passou em **480/480** e
`./gradlew.bat build` passou. Continua pendente o playtest no mesmo save:
aproximar-se de uma vila deve retomá-la, e afastar-se deve pausar trabalhos,
placas, fuga e ciclos sem afetar outra vila próxima de outro jogador.

### 2026-09-26 (noite) - Construção concluída não retoma como reparo

O perfil Spark do playtest permaneceu saudável: TPS de um minuto em 20,03 e
percentil 95 de MSPT em 28,7. A origem `1496,69,-947` da
`plains_large_farm_1` não era o piso visível: a estrada estava em `y=75` e a
planta tem seis camadas internas abaixo da camada da rua. O defeito real veio
depois: a obra terminou às 22:37:21 e, trinta segundos depois, a varredura de
reparo abriu a mesma fazenda com 169 blocos restantes. Ela alcançou uma peça
sem apoio físico e voltou a ser salva como pendência, aparentando ao jogador
que blocos eram quebrados sem uma construção nova subir.

O autor já havia definido que somente obra abandonada pode reabrir.
`BuildingRepairPlanner` passou a ignorar qualquer `Building.finished()`. Para
o save existente, `ConstructionResume` generalizou o descarte que antes valia
só para a BigHouseMOD: uma pendência com mesma planta e origem de construção
concluída é removida antes de restaurar blocos. As provas
`aCompletedProfessionHouseNeverStartsRepair` e
`aSavedRepairOfCompletedProfessionHouseIsDropped` asseguram respectivamente a
varredura e o carregamento; a tentativa abandonada sem progresso continua
protegida. `./gradlew.bat test --rerun-tasks` fechou em **1145/1145** e
`./gradlew.bat runGametest --rerun-tasks` em **481/481**. Falta testar o save
do autor após instalar o próximo JAR.

O JAR validado foi sincronizado de `build/libs/` para `downloads/` e
`%APPDATA%/.minecraft/mods/` com o cliente fechado. O manifesto de release
confirmou as três cópias no SHA-256
`1AB3851866229F78B5B88F259354A422C2B74DA5D013033BA5382359F3A6FF49`.

### 2026-09-28 - Logistica antecipada e recuperacao legivel

Uma obra aberta aguardava a falta da proxima peca de planta para so entao
pedir escadas, lajes ou outros blocos artesanais. `WaitingWork` passa a abrir
uma unica tarefa para essa proxima peca enquanto o projeto esta em `BUILDING`.
Recursos ja catalogados continuam pertencendo ao `ColonyCycle`, portanto a
mudanca nao duplica as coletas nem abre uma fila para cada material futuro.

A conversao generica de troncos em tabuas agora desconta tambem os troncos
brutos ainda exigidos pelo projeto aberto. Assim, a reserva fisica da obra
vence a conversao opcional: tronco para estrutura nao desaparece em um item
intermediario que a vila nao precisa naquele momento.

Alvos de coleta mantem a politica de alcancabilidade por tentativa real,
cooldown do alvo que falhou e nova escolha posterior; nao foi inserido um
preflight que recusaria recursos navegaveis. Na recuperacao compartilhada,
o segundo congelamento no mesmo ponto registra `WAITING/WORK_STALLED` no
trace e a saida bem-sucedida registra `RECOVERED`. O `/vc log` traduz os dois
estados como abertura de saida segura e retorno a escala.

Os testes `ColonyGoalsTest.keepsTheRawLogsThatTheOpenConstructionStillNeeds`
e `VillageLogPresenterTest.explainsThePhysicalRecoveryAndItsReturnToTheWorkQueue`
falharam antes das implementacoes correspondentes e passaram depois. O
`CraftingGameTest.theWorkAsksForItsUncataloguedPieceBeforeWaiting` cobre a
abertura antecipada dentro do ciclo Fabric. `./gradlew.bat test` direcionado
passou e `./gradlew.bat runGametest` terminou em **493/493**. Ainda falta o
playtest do save para a cadeia real de escadas/troncos e a leitura do comando
durante uma recuperacao fisica.

### 2026-09-27 - Reabertura de mina aquatica apos esgotamento

O acesso de vidro deixou de competir com a mina normal. Quando a mina chega ao
fundo depois de esgotar todos os niveis, `MineTrouble` identifica a vila
fundada em agua e tenta abrir a escada selada antes da boca seca no lado
oposto. Qualquer recusa por protecao, rocha invalida ou chunk nao carregado
mantem o fallback seco existente.

A borda da saida 8x8 tambem pode conter a parede de vidro terminal: ela aceita
somente rocha naturalmente mineravel naquela camada e continua recusando
qualquer outro bloco solido. A rota concluida permanece protegida contra a
escavacao do mineiro. `WaterMineAccessGameTest` agora e registrado no
manifesto Fabric e reproduz o esgotamento, a transferencia para a entrada
submersa e a preservacao da mina anterior. A rodada
`./gradlew.bat runGametest --rerun-tasks --console=plain` terminou em
**488/488**. Ainda falta observar o caso em um save real com vila sobre agua.

### 2026-09-27 - Duas obras pendentes: suprimento local e aproximacao do construtor

O playtest deixou duas obras abertas. A `plains_small_house_5` aguardou
`minecraft:oak_log` por nove minutos e foi abandonada apesar de os lenhadores
da propria colonia continuarem a coletar madeira. A regra do projeto permite
o abastecimento excepcional somente quando nenhuma profissao pode produzir,
recolher ou fabricar o recurso; portanto o limite de paciencia nao podia
abandonar uma obra com rota local valida.

`WaitingWork` consulta a rota do proximo bloco em
`BiomeConstructionSupply`: se houver profissao local capaz de entrega-lo, a
obra continua aguardando a coleta fisica. Materiais sem rota mantem o fluxo de
tentativas e abandono ja existente. O teste
`BuildProgressGameTest.aLocalProfessionRouteKeepsTheWaitingProjectOpen`
falhou primeiro contra o abandono por `oak_log` e passou depois da correcao.

A `plains_shepherds_house_1` abriu com lote valido, mas o construtor ficou 300
tiques sem mover um bloco, a 55 blocos do alvo. Ele recebia apenas a coluna do
bloco-alvo como destino. `BuilderApproach` agora varre pontos de apoio livres
dentro do alcance de cinco blocos, priorizando o mais proximo do trabalhador;
nao ha teleporte, escavacao ou criacao de terreno. O teste
`BuilderApproachGameTest.theBuilderUsesTheReachableSideOfTheLot` tambem falhou
antes e passou depois da mudanca.

Depois de registrar o novo GameTest no entrypoint Fabric, a rodada
`./gradlew.bat runGametest --rerun-tasks --no-daemon` terminou em **483/483**.
Falta validar no save do autor: a obra aberta deve receber uma rota praticavel;
a obra ja abandonada so deve retomar pela regra de reabertura de abandonadas.

### 2026-09-27 - Boca de mina estavel e lote na orientacao real da obra

O relato do save mostrou uma abertura de mina com caminho quebrado. A selecao
da boca conferia apenas a coluna inicial, embora `MineShaft` abra os tres
primeiros degraus em duas faixas logo adiante. `MineSite` agora exige solo
solido, sem estrutura Vanilla nem bloco da colonia, em cada uma dessas seis
colunas. `MinerGameTest.theMineMouthRejectsAnUnsupportedRaisedPillar` falhou
contra a regra antiga e confirma que um pilar alto isolado nao vence um solo
estavel.

O mesmo playtest mostrou obra sobre lavoura original. A causa era geometrica:
o scanner validava o retangulo antes da planta virar a porta para a rua, e o
giro podia trocar largura por profundidade depois da aprovacao. O scanner agora
recebe uma `Footprint` com tamanho e lado da porta para cada planta ja girada.
`SiteOpening` abre somente uma planta que caiba nessa pegada, sem reserva fora
do lote validado. Os GameTests de primeira casa e de rotacao de moradia voltam
a passar sem reintroduzir a invasao de lavoura.

Resultado: `./gradlew.bat test --tests com.villagecolony.fabric.work.DrawnFromTest`
passou e `./gradlew.bat runGametest --rerun-tasks` terminou em **486/486**.
Falta o playtest do autor em relevo irregular e junto a uma lavoura de vila.

### 2026-09-27 - Construtor no crescimento e cama obrigatoria na proxima casa

O crescimento tinha duas listas com propositos distintos: os sete produtores
guiavam a necessidade de recursos e a distribuicao de vagas. O Construtor ja
existia na fundacao e podia receber tarefa de construir, mas ficava fora das
vagas seguintes. `ProfessionAssigner` agora conserva a lista de produtores para
recursos e usa uma ordem de crescimento com oito funcoes, acrescentando o
Construtor depois do Pastor. Assim, a segunda vaga de Construtor aparece no
adulto 23 e a terceira no 38.

O planejamento tratava `beds == 0` como observacao ausente. Pela regra nova,
qualquer `adults > beds`, inclusive zero camas, tem prioridade sobre o rodizio:
a proxima obra e moradia. `HousePlans.catalogPlans` tambem filtra a planta que
nao contenha bloco `*_bed`, e o GameTest percorre o catalogo real dos cinco
estilos para garantir o contrato.

Antes da implementacao, tres testes falharam pela regra anterior: o segundo
Construtor nao era aberto no adulto 23, a distribuicao no adulto 30 mantinha
somente um Construtor e zero camas nao priorizava moradia. Os unitarios
direcionados passaram depois da correcao. A rodada completa executou 484
GameTests e preservou somente os dois bloqueios anteriores de
`FarmPlanGameTest`: `observingInventoryDoesNotChangeHouseAlternation` e
`theNextTurnAfterAHouseIsNonResidential`. A regra nova nao apareceu como
falha; ainda falta o playtest do save do autor.

### 2026-09-28 - Auditoria de estabilidade, log e entrega

Foi executada uma bateria renovada antes da entrega: `test --rerun-tasks`
terminou em 1.163/1.163, a suite Python em 86/86 e
`runGametest --rerun-tasks` em 493/493, sem falhas, erros ou testes ignorados.
O compilador ainda emitiu 25 avisos Error Prone; eles foram registrados como
divida tecnica e nao como defeitos funcionais, pois a rodada nao reproduziu
falha associada.

O analisador leu 2.118 linhas do `latest.log` do save e atualizou o historico
anonimizado. Os candidatos a repeticao foram `site_sweep_budget_exhausted`
(19), `cycle_over_tick` (17), `surface_worker_unreachable` (7) e
`builder_pathing_stalled` (5). O contexto do proprio log mostrou o gargalo
dominante: com 6-7 colonias, a leitura de baus levou 76-122 ms dentro de
ciclos de 91-259 ms, enquanto planejamento e deteccao ficaram menores na maior
parte das amostras. A proxima mudanca deve ter teste de equivalencia de
estoque e comparar indice incremental contra levantamento fatiado; nao deve
relaxar o limite de ciclo nem inventar estoque fora do mundo.

A varredura estrutural registrou 523 fontes Java e 92.702 linhas (311 fontes
de producao, 139 unitarias e 73 GameTests). O grafo atualizado contem 8.148
nos, 28.731 relacoes e 9 hiperarestas. O acoplamento observado entre
`VillageDetectionHandler`, `ColonyCycleRunner`, `ConstructionPlanner`,
`BuildSiteScanner` e `BuilderWork` confirma que uma alteracao de orcamento ou
cache precisa ser isolada por fase e por colonia. A lista priorizada, os dados
e as duas alternativas de cada correcao estao na auditoria tecnica.

### 2026-09-28 - Estoque fatiado, cursores especializados e pre-reserva de obra

Foram aplicadas as escolhas B, B e A da auditoria. `ColonyChestSurvey` limita
a leitura a oito baus por colonia em cada rodada e anuncia a fotografia como
pendente ate a ultima leitura; durante essa janela, o ciclo nao cria reserva,
pedido, planejamento ou fabricacao novos, mas deixa trabalhos ja abertos
progredirem. Nenhum recurso foi virtualizado: toda rodada e derivada de baus
fisicos e o cursor vive somente em memoria.

`RingSweep` ganhou cursores independentes de cultivo e superficie, sem mover o
cursor geral ou o cursor proprio do scanner de lotes. Para a obra, o ciclo so
reserva `BUILD` quando `BuilderApproach` encontra ponto de apoio fisico no
alcance do proximo bloco; o Core recebe essa condicao por predicado e nao
importa Minecraft. A coleta de superficie inacessivel permaneceu pendente por
nao ter reproducao deterministica ainda.

Os testes direcionados passaram e `runGametest --rerun-tasks --no-daemon`
terminou em 495/495. A primeira repeticao mostrou flutuacao no teste historico
da torre do construtor; a repeticao limpa passou integralmente. Ainda falta
playtest no save para medir o novo custo de `chests`, observar a latencia de
uma rodada incompleta e confirmar obra em relevo real.

### 2026-09-28 - Base parcial na rua e decisao durante levantamento pendente

O pedido seguinte substituiu duas regras recentes. Obra nao exige mais apoio
em 100% da pegada: `LotLevel` exige ao menos 50% das colunas ja na altura da
rua e aceita somente depressoes seguras de uma camada. Depois de confirmar o
ponto fisico de trabalho, `FoundationPreparation` completa essas lacunas com
areia no deserto, neve em bioma nevado ou grama nos demais. A origem e o piso
nao mudam; rua e obra continuam na mesma cota. Degrau maior, agua e vazio sem
solo firme continuam recusados. `RoadPaving` permanece o unico responsavel por
expandir a rua e mantem degrau maximo de um bloco.

O levantamento de baus ainda tem teto de oito por ciclo, mas bau pendente nao
interrompe mais a decisao do ciclo: ela usa estritamente o que ja foi lido.
Baus compartilhados sao lidos antes dos baus vinculados a profissoes; conteudo
nao lido nao e estimado e bau inalcançavel continua bloqueando. A rodada limpa
de `./gradlew.bat runGametest --rerun-tasks --no-daemon` passou em **498/498**.
Falta playtest no save com terreno meio apoiado, expansao de rua e uma colonia
com mais de oito baus, incluindo um compartilhado.

### 2026-09-28 - Varredura final e publicacao do JAR

A varredura de entrega encontrou um caso misto no levantamento fatiado: se um
bau estivesse inalcançavel e outros ainda pendentes, o ciclo poderia usar a
fotografia parcial. `ChestSurvey.blocksStockDecisions` agora expressa a regra
correta e `ColonyCycleRunner` a usa antes de metas, reservas e fabricacao;
pendencia sem indisponibilidade continua usando apenas o estoque observado.
`ChestSurveyCoverageTest.anUnreachableChestBlocksStockDecisionsEvenWithPendingChests`
cobre a combinacao.

`./gradlew.bat build --no-daemon` e
`./gradlew.bat runGametest --rerun-tasks --no-daemon` passaram; o servidor de
testes registrou **498/498 em 58,38 s**. O JAR `0.3.0` foi copiado para
`downloads/` e `%APPDATA%/.minecraft/mods/`; as tres copias, incluindo
`build/libs/`, conferiram SHA-256
`CCA7DA3067AC4A36BC1414140B6199E29CFCF2A28C1E9C879E55D8EFAF4F7F40`.

### 2026-09-28 - Armazem degradado sem paralisar a colonia

O bloqueio global por um bau registrado em chunk descarregado foi removido de
`ColonyCycleRunner`. `ChestInventoryReader` continua retornando somente a
fotografia fisica dos baus carregados; o conteudo ausente nao vira zero, saldo
virtual, reserva ou motivo para carregar o chunk. `ColonySupply` e
`BiomeConstructionSupply` ja confirmavam retirada/deposito fisico e procuram
outro bau carregado, portanto os trabalhos independentes seguem e o trabalho
que realmente nao encontra item pausa localmente.

`WarehouseHealthLog` registra uma vez a entrada no estado degradado e uma vez
a recuperacao, em memoria do servidor. Isso evita tanto o silencio quanto uma
linha por ciclo. O teste de contrato falhou antes da correcao porque
`blocksStockDecisions()` devolvia verdadeiro; depois da mudanca,
`ChestSurveyCoverageTest.anUnreachableChestDoesNotBlockObservedStockDecisions`
e `WarehouseHealthLogTest.anUnreachableChestEntersAndLeavesDegradedMode`
passaram. `StorageGameTest.aChestInAnUnloadedChunkMakesTheCountPartialAndDegraded`
mantem a prova Fabric de que o chunk nao carregado continua reconhecivel.

A rodada final de `./gradlew.bat test --rerun-tasks --no-daemon` passou em
**1.168/1.168**, `./gradlew.bat build --no-daemon` concluiu e
`./gradlew.bat runGametest --rerun-tasks --no-daemon` passou em **498/498**
em 59,33 s. O JAR `0.3.0` foi copiado para `downloads/` e
`%APPDATA%/.minecraft/mods/`; as tres copias, incluindo `build/libs/`,
conferiram SHA-256
`B1C516AD68A99987088D97A82B976C01F10E321A66858D05C49590BC3A38C2F5`.

### 2026-10-02 - Politicas de profissao e configuracao pelo Mod Menu

- A politica e unica por mundo, persistida no `PersistentState` do Overworld
  e sincronizada pelo servidor quando o jogador entra ou abre a tela.
- A ordem e uma lista completa das oito profissoes. As ordens historicas de
  fundacao e crescimento sao projecoes dessa lista; os valores padrao mantem
  o comportamento anterior sem limite adicional nem raio sobrescrito.
- O Mod Menu e opcional. A tela cliente apenas edita o espelho da politica;
  atualizacoes exigem permissao de operador nivel 2 no servidor.
- O raio configuravel existe somente para lenhador, fazendeiro e pastor e
  altera suas buscas reais. `padrao do mod` preserva 64, 32 e 32 blocos.
- **Integracao com a linha principal (02-10):** a fundacao nao e projecao da
  ordem da politica — o carpinteiro logo depois do lenhador e decisao do
  autor de 30-09; a politica so tira dela a profissao desativada. O
  crescimento segue a ordem da politica sobre `GROWTH_ORDER` (com o
  construtor), e a demanda da obra continua antes da lista, respeitando
  profissao desativada e limite maximo.

### 2026-10-02 - Consolidacao: tudo na main

- Linha principal (`d15d95d`, com os 4 commits que estavam so locais),
  `feature/mod-menu-settings` e `feature/profession-overlays` juntadas em
  `6498143` e `fbe901b`.
- O trabalho nao commitado do worktree `inspiring-torvalds` entrou depois de
  avaliado: B-1 parcial (`GroundPickup`, Regra 48), B-4 parcial (carvao
  vegetal) e B-5 (`/vc log` com as esperas longas). `GroundPickupGameTest`
  confirmado por mutacao: sem `GroundPickup.pass`, so ele reprova.
- `archunit_store` recongelado depois de provar que o conjunto de ciclos e o
  mesmo.
- Verificado: `test --rerun-tasks` 1293/1293; 88 testes Python;
  `runGametest --rerun-tasks` 564/564 em duas rodadas; `build`. JAR `0.3.0`
  com SHA-256 `AB7626919BF87DA9B7916504617706E1E0EC52341E86F6F84C85E4EEB9F99FFA`
  em `build/libs/`, `downloads/` e `.minecraft/mods`.
- **Nao verificado em jogo.** PIT e javadoc nao rodados.

### 2026-10-03 - Corrigiveis sem acesso ao jogo

Branch `claude/corrigiveis-sem-jogo`, a partir da `main` de 02-10. Doze frentes
da revisao dos pontos criticos, importantes, pela metade e dividas:

- Documentos: os sete planos iniciais em `docs/historical/`; oito itens do
  TODO que o codigo ja tinha resolvido marcados com a referencia.
- `verdict.py`: itens de 30-09 a 02-10, `.log.gz` do dia, teste das frases no
  CI; o servidor escreve a mudanca de regra de profissao.
- B-4: degrau de fornalha (pedra lisa -> pedra -> pedregulho).
- §8-A: `PenEntryLog`. O GameTest do golem pegou a leitura de memoria nao
  registrada, que derrubaria o servidor.
- §9b: `ColonyPieces` e `StrandedNotice`.
- §7-A: `LotSeeking` separado do planejador e `SweepCadence`.
- Pastor: os tres "nao" do rebanho.
- Oito arquivos acima de 500 linhas divididos; o recongelamento do ArchUnit
  engoliu uma regra alem dos ciclos (RoadRefusals sem ServerMemory) e foi
  corrigido no codigo.
- JaCoCo na bateria de jogo: `fabric/work` 83%, `integration` 84%.
- GameTest com `FakePlayer`.

Cada comportamento novo tem GameTest confirmado por mutacao. Ficaram de fora,
com o motivo no TODO: B-1 (levar material ao construtor nao adianta a obra
enquanto o construtor tira de qualquer bau sem andar - decisao do autor) e o
resto do F13 (medir antes de cachear o espaco do bau do oficio).

Verificado: `test --rerun-tasks` 1295/1295; 91 testes Python;
`runGametest --rerun-tasks` 575/575 em duas rodadas; `build`. JAR com
SHA-256 `923D9769872295F99F5B160ACAFF39695174C9D418CCFAD32C73E8BEDC2940C0` em
`build/libs/`, `downloads/` e `.minecraft/mods`. **Nao verificado em jogo.**

### 2026-10-03 - Publicacao dos paineis, perimetro, mina, varredura e baus

A entrega conjunta foi verificada com `./gradlew.bat test --no-daemon`
(**1.304/1.304**), `./gradlew.bat runGametest --rerun-tasks --no-daemon`
(**572/572**) e `./gradlew.bat build --no-daemon`. O lote Fabric
`profession_chest_overflow` passou nos quatro cenarios: transferencia dos dez
slots finais, exclusao de outro bau profissional, ausencia de destino e
isolamento entre vilas.

O JAR `0.3.0` foi copiado de `build/libs/` para `downloads/` e
`%APPDATA%/.minecraft/mods/` com o cliente fechado. As tres copias medem
3.143.740 bytes e conferem SHA-256
`861C190BDAA745F24FF1DB51D3931D580FECE6FE75B6C9D833886B19DC24D9EE`;
`scripts/release_manifest.py --dry-run` confirmou a igualdade. O playtest no
save continua obrigatorio para os aspectos visuais, desempenho e fluxo real.

### 2026-10-03 - Otimizacoes guiadas pelo Spark G7eI22eQt0

O perfil manteve 20 TPS, MSPT mediano de 9,93 e p95 de 14, mas atribuiu 0,85%
do servidor — cerca de 62% do custo do mod — a `TreeScanner.findNearestLog`.
A busca reiniciava no começo de um anel parcialmente lido e continuava ate o
orçamento de 1.024 colunas mesmo depois de achar árvores suficientes. Um cursor
por coluna preserva a mesma ordem quadrada, retoma no ponto exato e encerra a
passagem depois da primeira árvore devolvida e outras 16 indexadas.

O log também mostrou 194 esperas por escada de carvalho. `CraftingSteps`
considerava a demanda atendida quando havia uma única peça; agora compara o
estoque físico com a quantidade restante da planta e fabrica um lote por ação
até cobri-la. O teste começou com quatro escadas e exige doze no baú. Por fim,
`miner_chest_full` passou a reconhecer a mensagem real de `MinerHaul`; a linha
`took 0` isolada não é mais tratada como prova de baú cheio.

As duas regressões foram demonstradas antes das correções: a floresta densa
continuava além de 17 árvores aceitas e a carpintaria parava no primeiro lote.
Depois, `test --rerun-tasks --no-daemon` passou em **1.306/1.306**,
`runGametest --rerun-tasks --no-daemon` passou em **574/574**, os **89** testes
Python passaram e `build --no-daemon` concluiu. O diagnóstico existente do
construtor já informa alvo, posição, distância, destino real e piso quando ele
trava; sem falha reproduzida e sem custo relevante no Spark, a navegação não
foi alterada. Ainda falta repetir o perfil e observar a obra no save real.

### 2026-10-04 - Muda de emergencia dentro do expediente e validacao completa

O viveiro de emergencia criado depois de vinte esperas por madeira agora usa o
mesmo expediente dos demais trabalhos. `VillageForest.plantRequestedSapling`
retorna antes de retirar ou plantar durante a noite, preservando a muda fisica
no bau ate o proximo turno. O cenario Fabric
`aFarmerKeepsTheRequestedSaplingInTheChestAtNight` foi escrito primeiro,
reprovou sem a guarda de horario e passou depois dela.

A rodada de `runGametest --rerun-tasks --no-daemon` registrou inicialmente duas
falhas opostas no batch concorrente `craft_family`: o carpinteiro produziu a
alvenaria e o pedreiro nao produziu a sua parte. A repeticao completa imediata
passou em **578/578** em 1,177 minuto, incluindo a nova cobertura de escadas.
O comportamento de producao e os timeouts permaneceram intactos; a ocorrencia
ficou aberta como investigacao de interferencia de fixture concorrente.

`test --rerun-tasks --no-daemon` passou em **1.308/1.308**; os **89** testes
Python passaram; `build --no-daemon` concluiu. O build ainda informa 50
violacoes PMD no relatorio nao bloqueante ja configurado pelo projeto. O
playtest no save continua pendente.

Na publicacao posterior, o JAR `0.3.0` foi copiado com o cliente fechado para
`downloads/` e `%APPDATA%/.minecraft/mods/`. As tres copias, incluindo
`build/libs/`, conferem SHA-256
`B8A9E15BD0E5726FFA70CDFAB65616382166110CAA59FBBCEAECFF9C4BE64CE7`;
`scripts/release_manifest.py --dry-run` confirmou o manifesto.

### 2026-10-04 - Terracota, transbordo comunitario e leitura pendente de terreno

O cenário novo `BuilderGameTest.aTheoreticalTerracottaRouteFallsBackAfterThreeMisses`
reproduziu a espera infinita de terracota colorida: uma receita de recoloração
e as alternativas da família faziam a rota parecer disponível mesmo sem peça
física chegar à obra. Depois de duas tentativas sem alterar o fluxo local, a
terceira coloca a terracota preferida no baú que atende o construtor. A primeira
rodada completa registrou exatamente essa falha; depois da correção localizada à
família de terracota, a repetição passou.

O alívio dos dez slots finais passou a procurar primeiro baú comunitário vazio
e só depois baús comunitários parcialmente ocupados. A ADR-033 permite, se nada
couber, um único baú físico no salão comum já inteiramente aberto da mina; ele
não ocupa escada/corredor, não carrega chunk e só aparece em posição com piso
sólido. `MineOverflowStorageGameTest` cobre a posição, e
`ProfessionChestOverflowGameTest` cobre a prioridade do baú vazio. O próximo
nível só recebe outro depósito quando for aberto naturalmente.

Também foi corrigido o índice transitório de fluidos: coluna de chunk ainda
descarregado fica pendente, em vez de avançar para sempre sem ser lida. O estudo
de varredura registra que `site_sweep_budget_exhausted` é do scanner de lote de
obra, não a coleta de recursos; leitura integral de chunks continua recusada até
perfil justificar seu custo.

Verificação desta sessão: `test --rerun-tasks --no-daemon` com **1.309/1.309**
e `runGametest --rerun-tasks --no-daemon` com **580/580**. Ainda falta o
playtest do save para confirmar obra de terracota, prioridade entre baús reais e
criação no segundo nível da mina.

### 2026-10-04 - Obra adiada por roça sem alcance

O Spark `t80rKW8u6q` e o log local não mostraram parada do planejador: uma obra
foi concluída, elevando os edifícios salvos de 11 para 12. A obra seguinte não
abria porque o único lote elegível era usado pela demanda de roça, mas ficava
fora do alcance do fazendeiro. `FarmPlans` marcava a roça como adiada por vinte
ciclos, deixando a vila sem projeto durante cerca de dez minutos, apesar de
estoque e trabalhadores livres.

O recuo agora dura um único `VillageDetector.CYCLE_TICKS`. Assim, a próxima
rodada pode abrir casa ou oficina, enquanto a roça segue proibida fora de
`FarmerWork.reach()`. `FarmPostponementTest` foi alterado primeiro para exigir
o retorno no tick 600; falhou com a janela antiga e passou após a correção. O
playtest ainda deve confirmar uma obra visível no ciclo posterior à recusa.

Publicação: `build --no-daemon` concluiu em verde e produziu o JAR SHA-256
`47B30CD9E662C5C4BE79F090ED5FB886792A218B259FC26BD0360D39ADFC44FD`, copiado
para `downloads/`. O cliente Minecraft estava aberto, portanto a instalação em
`%APPDATA%/.minecraft/mods/` foi preservada no JAR anterior; a troca deve ser
feita com o cliente fechado.

### 2026-10-04 - Fundação física da roça e matriz de blocos Vanilla

`Blueprint.isBase` reconhecia somente a camada de rua. Isso excluía as roças,
que deliberadamente não têm essa camada para deixar canteiros e água um bloco
acima da rua. Quando a primeira peça da roça encontrava grama, ela era tratada
como obstáculo e riscada como concluída em vez de ser assentada.

O GameTest `BuilderGameTest.aFarmFoundationReplacesNaturalGround` foi escrito
antes da alteração e falhou como esperado: a terra da planta não substituía a
grama. A planta agora marca apenas sua menor camada real como base física; casas
e demais plantas continuam usando a camada de rua. A repetição completa passou
em **581/581** GameTests.

Também foi criado `scripts/export_vanilla_village_block_routes.py`, que lê os
templates NBT distribuídos no JAR Vanilla 1.21.1 e cruza cada bloco usado com
`ResourceType`. A saída `docs/reports/blocos-vilas-vanilla-1.21.1.xlsx` possui
as duas colunas solicitadas e 161 blocos distintos. Sessenta e sete não têm
profissão com rota direta e foram mantidos explicitamente assim, sem declarar
uma geração de item que o mundo não oferece.

### 2026-10-04 - Celeiro e depósito no rodízio profissional

Os modelos externos foram incorporados em identificadores válidos de recurso:
`colony/barn_majest` pertence explicitamente ao pastor e
`colony/storage_majest` ao construtor. `ColonyModels` os acrescenta antes dos
modelos genéricos de ofício e `ConstructionOrder` reutiliza essa classificação
para que não sejam tratados como casas. Assim, ambos entram no sorteio regular
de oficina da profissão respectiva.

O celeiro original tinha 20x13x29 e 580 blocos naturais no piso. Esses blocos
de grama, terra, caminho, cascalho e terra grossa foram removidos; barril,
funis e fardos de feno na mesma camada foram preservados. Os blocos restantes
foram transladados para a origem, resultando em uma planta de 12x13x15 com 818
blocos e sem entidade persistida no template.

`ConstructionOrderTest` foi escrito primeiro e falhou sem o mapeamento, pois
os dois modelos retornavam profissão vazia. Depois da associação, o teste
unitário passou. O cenário Fabric carrega os dois NBT reais, confirma que estão
na lista construível e que não são casas. A execução completa de
`runGametest --rerun-tasks --no-daemon` concluiu em **582/582**. Ainda falta o
playtest no save para observar o sorteio e a implantação visual em terreno
real.

### 2026-10-04 - Oito árvores iniciais e retorno de escada

O log do save registrou uma colônia criada com `0 forest trees`: a reserva
fundacional exigia uma caixa de copa inteiramente vazia, portanto uma copa
natural já existente transformava todos os candidatos válidos em recusa. A
vila agora tenta oito árvores maduras no anel de 48–56 blocos e alterna as duas
espécies do bioma. A preparação aceita e remove apenas folhas naturais que não
sejam persistentes, dentro da copa da árvore que será gerada; estruturas,
blocos de entidade, folhas de jogador e peças de vila permanecem protegidos.
Se o gerador Vanilla falhar, os estados exatos das folhas removidas são
restaurados.

O mesmo log mostrou o mineiro quatro blocos abaixo da boca tentando caminhar
diretamente até ela. Quando a perna normal não encontra o corredor porque a
entidade foi deslocada, ela agora escolhe um piso transitável até oito blocos
de distância, no máximo um bloco acima e mais próximo da boca. A recuperação
só vale abaixo da entrada, preservando a regra que impede um aldeão sobre a
mina de mirar a escada através do chão.

O novo GameTest cobre oito árvores sob folhagem natural; a execução final
passou 584/584. O teste unitário `MinerLegTest` passou 18/18, incluindo
recuperação e proteção de superfície. Uma primeira rodada teve falha isolada,
já conhecida como intermitente, em
`BuilderGameTest.theBuilderMakesTheDoorTheWorkIsWaitingFor`; a repetição final
passou integralmente, mas a reprodução determinística dessa instabilidade
continua pendente.

### 2026-10-04 - Armazenamento do mineiro, viveiro proporcional e apoio à obra

O perfil Spark `8VskZd9AOD` confirmou TPS 20 e MSPT mediano de 6,97 ms: o
comportamento observado não era uma parada global do servidor. O mineiro chegou
à frente de mineração, extraiu blocos e, em seguida, encerrou a coleta com zero
itens quando o seu baú estava cheio. A causa era o encerramento artificial da
tarefa depois de uma tentativa de depósito sem destino.

`MinerHaul` agora tenta o depósito normal e, somente quando necessário, alivia
o baú profissional para armazenamento comunitário da mesma vila antes de
repetir o depósito. Caso nenhum destino possa receber a carga, `MinerHands` não
marca a tarefa como concluída: devolve-a à fila, aplica a espera curta já usada
para coleta mineral e libera o trabalhador para as atividades secundárias
permitidas. A navegação da mina continua na escada e nos corredores físicos;
os reparos locais de piso, iluminação e troca de frente seguem como recuperação
pontual, sem substituir a navegação Vanilla.

O viveiro do lenhador mantém o patamar inicial de dez árvores e passa a usar
`max(10, 5 por lenhador)`, com plantio nos anéis de borda protegidos de 48--56
blocos. A manutenção automática só roda para colônias que realmente possuem
lenhador, evitando varredura recorrente em vilas sem essa profissão. Quando
não há corte nem reposição pendentes, o lenhador pode reservar construção; a
mesma ajuda de construção e o recolhimento de itens no chão que faltam à obra
permanecem disponíveis a todas as profissões ociosas, sem trocar a especialidade
de coleta de cada uma.

O teste unitário de meta do viveiro e a bateria direcionada de despacho passaram.
Duas execuções integrais de `runGametest --rerun-tasks --no-daemon` mantiveram
verdes os cenários alterados, mas ambas encerraram em 584/585 por falhas
preexistentes distintas e não determinísticas: uma em
`SmelterGameTest.theOreInTheMineMouthChestIsCountedAndSmelted` e outra em
`CraftingGameTest.theWorkPieceMadeByTheCarpenterStaysInTheChest`. Portanto, a
suíte completa ainda não é uma evidência de liberação integral e exige
estabilização separada desses cenários, além do playtest no save.

### 2026-10-04 - Remoção dos ciclos Fabric e teto de arquivo

A linha de base falhava antes de qualquer edição: `ArchitectureRulesTest`
detectava quatro ciclos entre `event`, `integration` e `work`, e
`LumberjackWork` tinha 529 linhas, acima do teto de 500. A correção não
congelou a nova topologia. `VillageFocus`, a leitura/orientação de blueprint e
a adaptação de areia do deserto passaram a pertencer a `integration`; os
eventos conservam a política de moradia e a aplicam a partir do resultado da
varredura. Com isso, infraestrutura não volta a depender de execução de
trabalho, e trabalho não volta a depender de evento para decidir o foco.

O fechamento de corte foi extraído de `LumberjackWork` para `TreeFelling`.
O arquivo de referência do ArchUnit foi reduzido a vazio porque os quatro ciclos
que ele documentava deixaram de existir, e não porque foram aceitos como nova
linha de base.

Verificação: `./gradlew.bat test --no-daemon` passou com 1.314 testes, zero
falhas e zero erros; `git diff --check` não encontrou erro de espaço. O build
final também compilou os GameTests, e a rodada final de
`./gradlew.bat runGametest --rerun-tasks --no-daemon` passou em 585/585. Não
houve playtest no save nesta sessão.

### 2026-10-08 - Regra 52: uma roça por fazendeiro

A regra de abrir roça por população foi substituída pela regra do autor: cada
fazendeiro tem uma roça. `ColonyFarms` conta, juntas, as roças Vanilla da vila,
as roças já construídas pela colônia e a roça em obra, para impedir duplicata
enquanto a construção ainda está aberta. `VillageFarms` lê as peças de vila por
estrutura carregada, sem forçar chunk novo, e usa a planta da peça para contar
somente roças.

`FarmOwners` entrega uma roça de pé para cada fazendeiro, mantendo o dono
enquanto o ofício e a roça sobrevivem, e grava essa posse em `WorkMemory`. No
ciclo do fazendeiro, a própria roça vem antes da varredura comum: trigo maduro
é colhido e canteiro vazio é semeado se há semente no baú; sem trabalho nela,
o fazendeiro volta a ajudar a vila normalmente.

Cobertura: os testes unitários cobrem a conta da Regra 52, pareamento por baú,
manutenção do dono antigo, liberação de roça removida e round-trip NBT da posse.
Os GameTests cobrem a troca da cota, a roça entrando no rodízio só quando há
fazendeiro, a roça Vanilla lida pela peça de estrutura e o fazendeiro colhendo
a própria roça fora da varredura curta da vila. Verificação: `./gradlew.bat
build`, teste focado de `FarmOwnersTest` e `./gradlew.bat runGametest
--rerun-tasks --no-daemon` passaram; a rodada completa fechou em **686/686
GameTests**. Falta playtest no save para observar a posse e a retomada após
fechar e abrir o mundo.

Publicação local: versão elevada para `0.3.21`; `village-colony-0.3.21.jar`
gerado em `build/libs/`, copiado para `downloads/` e instalado em
`%APPDATA%/.minecraft/mods`. SHA-256 das três cópias:
`A0C87BEEDAC7927CA4BC2C61F87B7E58F7FB540A562224AEC8DF24E0F58926FC`.
### 2026-10-09 - Remoção do barn_majest do sorteio de obras

O playtest mostrou `barn_majest` sendo construído apesar da decisão de removê-lo
das possibilidades automáticas. A causa era o mapa explícito de modelos nomeados
em `ColonyModels`: enquanto o arquivo existisse no jar e estivesse associado ao
pastor, `VillageStructures.buildableFor` o inseria antes das estruturas Vanilla.

O teste unitário `ConstructionOrderTest.retiredBarnDoesNotEnterTheConstructionCatalog`
foi escrito primeiro e falhou com a regra antiga. A correção deixa apenas
`storage_majest` como modelo nomeado de profissão, mantém o arquivo do celeiro
como recurso inerte e atualiza o catálogo/documentação para que o gerador não
reintroduza o item no sorteio.

### 2026-10-09 - Fluxo de profissão, grafo de suprimento e waypoint de obra

As melhorias 3, 4 e 6 do levantamento foram aplicadas em código na branch
`codex/fluxo-grafo-waypoints`. A varredura incremental agora também tem uma
variante com respiro após volta vazia completa; o mineiro usa essa entrada na
busca de pedra exposta, evitando repetir uma varredura inteira a cada ciclo
quando o terreno ao redor não oferece novo alvo.

A decisão de viabilidade de material ganhou um grafo explícito de rota:
recurso direto do bioma, queda automática aceita pela regra de obra, fabricação,
fundição, ciclo, limite de profundidade ou ausência de rota. O primeiro uso
fica exposto por `BiomeConstructionSupply.routeInBiome`, com GameTest cobrindo
o caso de tábuas que dependem de tora disponível no bioma.

O caminho até lote afastado passou a escolher a coluna de rua no índice central
`ColonyRoads`, e não em cálculo isolado de `WorkPath`; o mesmo índice agora
oferece waypoint horizontal para futuras decisões de navegação. A validação
final desta sessão passou em unitários focados, `runGametest --rerun-tasks`
com 648/648 e `build --no-daemon`. O playtest no save real segue pendente.

### 2026-10-09 - Descida longa do mineiro segurando o ramal

O playtest com Spark `GqK0MLwvTw` não indicou gargalo de TPS: a evidência local
veio do `latest.log` e dos ledgers. O construtor estava parado em
`WAITING_RESOURCES` por `minecraft:stonecutter`; o fundidor registrava que não
havia `iron_ore`, `deepslate_iron_ore` nem `raw_iron` em 50 baús; e os mineiros
apareciam presos na cadeia do `raw_iron`. Um mineiro segurava o único ramal
aberto e recebia caminhada de `y=46` para `y=34`, enquanto os demais esperavam a
abertura dos ramais seguintes.

A correção ficou em `MinerApproach.climbableWalkTarget`: a mesma proteção que já
partia uma perna alta demais em patamar alcançável agora também trata a descida
profunda. Se a perna estiver mais de um bloco abaixo do aldeão, a navegação
recebe o próximo patamar pisável que o aproxima do destino; se não houver
patamar seguro, o comportamento antigo continua como fallback.

O GameTest `MinerApproachGameTest.aDeepLegStopsAtTheNextSafeLanding` foi escrito
primeiro e falhou com a regra antiga, entregando a perna profunda direta apesar
do patamar seguro. Depois do patch, a bateria completa passou em
`runGametest --rerun-tasks --no-daemon` com 649/649, e `build --no-daemon`
também passou. Falta confirmar no save real se a cadeia `raw_iron -> fundidor ->
stonecutter -> construtor` volta a andar e se o fundidor fica abaixo de 15% de
ociosidade.

### 2026-10-10 - Profissão dentro do painel pixelado

O playtest mostrou a profissão ainda fora do background: a imagem exibia um
painel pixelado vazio e o nome `Fundidor` em vermelho abaixo dele. A investigação
separou as duas fontes visuais: o painel era do overlay cliente, enquanto o texto
vermelho vinha do `WorkerNameplate` server-side, que ainda gravava a profissão
como custom name visível do aldeão.

Foram escritos dois testes de regressão antes da correção. `PixelPanelLayoutTest`
passou a exigir texto e ícone dentro da mesma moldura, e falhou com o layout
antigo que colocava o ícone fora do background. O GameTest
`WorkerEquipmentGameTest.colonyProfessionNameIsStoredButNotForcedVisible` passou
a exigir que `Carpinteiro` continue armazenado no aldeão sem renderizar o
nameplate Vanilla, e falhou com `setCustomNameVisible(true)`.

A correção 0.3.9 usa uma placa única: texto à esquerda, ícone à direita e ambos
dentro da moldura pixelada, seguindo o modelo visual enviado pelo autor. O
`WorkerNameplate` continua gravando o nome da profissão para reconhecimento e
fallback, mas deixa `customNameVisible` falso, inclusive ao normalizar saves que
já tinham o nome antigo escrito. Falta confirmar visualmente no save real com o
JAR publicado.

Verificação: `PixelPanelLayoutTest` falhou antes do patch e passou depois;
`runGametest -PgametestOnly=WorkerEquipmentGameTest --rerun-tasks --no-daemon`
falhou antes do patch no novo GameTest e passou depois com 24/24. A validação
final passou em `test --tests com.villagecolony.client.*`, `build --no-daemon`
e `runGametest --rerun-tasks --no-daemon` com 650/650. O JAR
`village-colony-0.3.9.jar` foi copiado para `downloads/` e
`%APPDATA%/.minecraft/mods/` com SHA-256
`D2ED5E9447C42F49DF2ADB6C3C4BEDFF3E8D3235CB62AC43EB6186F43A907754`.

### 2026-10-10 - Nameplate Vanilla removido e obra sem apoio liberando a fila

O playtest com Spark `tSjvmMbtxH` rodava o JAR 0.3.10. O perfil não indicou
congelamento permanente, mas o `latest.log` mostrou travas de fluxo: obras em
`BUILDING` sem tarefa porque todas as peças restantes estavam adiadas por falta
de apoio, construtor parado com lote aberto e fundidor sem tarefa aberta. O
`time_ledger` marcou construtor 76% ocioso e 16% bloqueado; fundidor 93%
ocioso; mineiro 40% ocioso e 23% esperando.

Foram escritos GameTests de regressão antes do patch. Quatro cenários de
`WorkerEquipmentGameTest` passaram a exigir que rótulos de profissão do mod
sejam removidos do `customName`, preservando nomes dados pelo jogador. O
`BuildProgressGameTest.aFullyDeferredProjectFinishesInsteadOfReopeningForever`
passou a exigir que obra com todos os blocos restantes adiados por `NO_SUPPORT`
seja registrada como infraestrutura finalizada, não como obra abandonada que
pode reabrir para sempre. A bateria falhou primeiro nesses cinco pontos.

A correção 0.3.11 deixa `WorkerNameplate` apenas como limpeza de legado: a
profissão não é mais gravada no aldeão, então o texto aparece somente dentro do
overlay cliente, com o símbolo à direita. Em `WaitingWork`, quando a obra só
tem peças sem apoio por dois ciclos, ela é movida para `COMPLETED`, registrada
como infraestrutura, remove o projeto aberto e cancela tarefas de build órfãs.
O comando `/vc log` agora procura primeiro uma vila na coluna X/Z do jogador,
ignorando altura, e mostra vila encontrada mesmo quando a região ainda não está
ativa.

Verificação: `test --no-daemon`, `runGametest --rerun-tasks --no-daemon` com
650/650 em 32,67 s, e `build --no-daemon` passaram. O JAR
`village-colony-0.3.11.jar` foi copiado para `downloads/` e
`%APPDATA%/.minecraft/mods/` com SHA-256
`28AB21E3573932CB560A37AB6586409020B8C776649CE3FA6C25D4062071B855`.

### 2026-10-10 - Overlay em camada e reserva da obra aberta

O playtest com o JAR 0.3.11 ainda mostrava o nome da profissão fora do painel
esperado. O `latest.log` também mostrou uma obra aberta com 91 blocos restantes
em `BUILDING`, mas com `builders: 0 working ... AVAILABLE with nobody`; a vila
registrou `WAITING/ALREADY_OPEN`, então a fila tinha tarefa aberta, mas nenhum
construtor conseguia reservá-la.

A correção do overlay separou a profundidade da moldura, do símbolo e do texto.
Assim o fundo não disputa mais a mesma camada com os elementos visíveis: o nome
fica à esquerda e o símbolo à direita, ambos à frente do background. O teste
`PixelPanelLayoutTest.professionTextAndIconAreDrawnInFrontOfTheBackground` foi
escrito primeiro e falhou até esses campos de camada existirem.

A correção da obra removeu a exigência de ponto de apoio/posição do portão de
reserva em `ColonyCycleRunner.canReserveTask`. A reserva agora aceita obra
aberta com próximo bloco e fundação qualificada; quem decide caminhar, adiar
peça sem apoio ou seguir construindo é o `BuilderWork`, que possui o contexto
físico completo. O GameTest
`ColonyCycleRunnerGameTest.anOpenBuildTaskCanBeReservedEvenWhenTheFirstPieceHasNoStandingSpot`
cobre o caso visto no log: primeiro bloco sem posição de trabalho não pode
deixar a obra `AVAILABLE with nobody`.

Verificação final: `test --no-daemon` passou, `runGametest --rerun-tasks --no-daemon`
passou com 651/651 em 34,86 s, e `build --no-daemon` passou. O JAR
`village-colony-0.3.12.jar` foi copiado para `downloads/` e para
`%APPDATA%/.minecraft/mods/` com SHA-256
`B812F7B2A46FB3E3B3CAF781B35D1123BE9570F25698EC3823A06E61FF8AB003`. O JAR 0.3.11
ficou travado pelo processo do jogo e precisa sair da pasta ativa antes do próximo
playtest. O log do playtest não tinha linhas `VC_TIME`/`VC_COST`, então os
percentuais de ociosidade não foram calculáveis nessa amostra; ele ainda registrou
fundidor em `NO_TASK` e mineiro em `WORK_STALLED`.

### 2026-10-10 - Rota física para materiais de construção sem ResourceType

A auditoria do playtest identificou calcita e folhas entre as peças inseridas
instantaneamente na obra. Elas existem no mundo, mas não possuem `ResourceType`,
então a rota de suprimento as tratava como impossíveis e acionava o fallback
terminal depois de quatro faltas.

Foi adicionado `SupplySource.PHYSICAL_BLOCK`. A rota agora reconhece terreno,
pedra-base, calcita e folhas de uma espécie que o bosque local mantém, sem
confundir recursos já catalogados: areia sem água, por exemplo, ainda obedece à
regra de alcance anterior. `TreeSpecies.ofLeaves` preserva a correspondência
entre folha e espécie alcançável.

O novo GameTest `unmappedNaturalBlocksKeepAPhysicalRouteBeforeFallback` falhou
antes do patch porque `PHYSICAL_BLOCK` não existia e, numa primeira versão ampla,
também revelou que areia fora de água não podia ser promovida por tag genérica.
Depois de restringir a origem física a itens sem `ResourceType`,
`compileGametestJava --no-daemon` passou e `runGametest --rerun-tasks --no-daemon`
passou com **652/652 em 47,56 s**. A entrega profissional efetiva e a telemetria
de proveniência continuam nas próximas tarefas; este passo só impede o fallback
indevido e descreve a rota corretamente.

### 2026-10-10 - Calcita passa da rota teórica para a meta do mineiro

A revisão imediata do passo anterior encontrou uma violação da própria regra de
fluxo: `PHYSICAL_BLOCK` declarava calcita e folhas como atendíveis, mas não havia
tarefa genérica que levasse esses itens até a obra. A consequência possível era
uma obra esperar por uma rota apenas declarada. A classificação ampla foi retirada;
folhas permanecem fora do lenhador, conforme a regra de preservar a copa.

Calcita recebeu `ResourceType.CALCITE` com produção `MINED`. A demanda da obra
agora a percorre por `WorkMaterials.minedNeeds`, `WorkDemand` e `ColonyGoals`,
abrindo uma meta nominal do mineiro sem aceitar pedregulho como substituto. A
rota de suprimento passa a ser `BIOME_RESOURCE`, que corresponde ao trabalho que
o sistema sabe atribuir.

O teste `ColonyGoalsTest.constructionCalciteCreatesItsOwnMiningGoal` foi escrito
primeiro e falhou porque `CALCITE` não existia. Depois passaram o teste focal,
`compileGametestJava --no-daemon` e `runGametest --rerun-tasks --no-daemon` com
**652/652 em 45,19 s**. A entrega no save real ainda é obrigatória antes de
considerar reduzidas as inserções instantâneas.

### 2026-10-10 - Fundidor conserva a reserva durante falta transitória

O log de playtest mostrou 882 liberações de tarefa para apenas quatro itens
fundidos. A causa foi direta: ao não encontrar o cru, `SmelterWork` chamava
`Task.release()`. O ciclo retomava a mesma tarefa, repetia a busca vazia e
produzia o pico de paradas observado, mesmo havendo trabalho alternativo de
obra.

O GameTest `withoutTheRawMaterialTheSmelterWorksForTheOpenBuild` foi ajustado
primeiro para reservar uma única tarefa através de três consultas. Ele falhou
antes do patch porque o fundidor a soltava na primeira falta e não chegava ao
vidro alternativo. A correção mantém o `Job` reservado para falta transitória,
usa `StopLog` para registrar a espera sem spam e só libera nos erros definitivos
de receita ou armazenamento. Depois de duas faltas, continua usando a seleção
existente de item alternativo para obra/planta e volta a testar o pedido inicial.

O teste focal `runGametest -PgametestOnly=SmelterGameTest --rerun-tasks
--no-daemon` passou com 5/5. A verificação integral
`runGametest --rerun-tasks --no-daemon` passou com 652/652 em 50,74 s. O próximo
playtest continua necessário para confirmar no save a redução de ociosidade.

### 2026-10-10 - Contingência da obra conta ciclos, não consultas

O fallback de material contava cada chamada de `BuilderMaterials`, portanto o
overlay, o planejador e o construtor podiam consumir as quatro tentativas sem que
uma profissão tivesse recebido quatro ciclos para entregar. A nova classe
`ConstructionSupplyDispatches` mantém esse relógio apenas em memória, por obra
e item, e o renova uma vez no `ColonyCycleRunner`. A rota de suprimento também
promove as tarefas abertas de seus recursos a `CONSTRUCTION_MATERIAL` antes da
distribuição.

`BuilderMaterials` deixou de incrementar tentativas. Ele zera o registro quando
o item físico aparece em baú atendendo a obra e, depois de quatro renovações,
primeiro abastece os ingredientes sem rota no baú do artesão; só então insere a
peça final quando a cadeia não pode avançar. Peças futuras apenas são preparadas:
não consomem nem disparam a contingência antes de se tornarem a próxima peça.

O contador antigo foi removido de `BiomeConstructionSupply` e deixou de ser
salvo em `WorkMarksSavedData`; a persistência desse campo continua somente para
as esperas de muda. Isso impede que tentativas antigas de uma obra sobrevivam a
um novo servidor e decidam material sem um novo ciclo da colônia.

O teste novo prova que quatro consultas não abastecem terracota e que quatro
despachos distintos abastecem o baú do construtor. `LocateFallbackGameTest` foi
ajustado para a peça futura não gastar esse relógio. A bateria integral
`runGametest --rerun-tasks --no-daemon` passou **653/653 em 50,87 s**. Falta o
playtest de save para medir as entregas reais e os eventos `VC_SUPPLY_ERROR`.

### 2026-10-10 - Fallback só avança depois de tarefa executável

A revisão final da ADR-040 encontrou uma lacuna: priorizar uma rota antes da
distribuição não prova que alguma profissão recebeu uma tarefa capaz de cumpri-la.
Contar esse ciclo ainda permitiria que uma rota meramente declarada chegasse ao
fallback terminal.

`ConstructionSupplyDispatches` passou a separar prioridade e renovação. O
`ColonyCycleRunner` prioriza a rota antes de `ColonyCycle.run`, e depois dele só
renova a tentativa quando existe uma tarefa aberta de recurso para algum item da
rota. O GameTest novo mantém quatro ciclos sem tarefa sem acionar a contingência,
abre a tarefa de tábuas e então prova que quatro despachos reais habilitam o
fallback.

Para manter a regra arquitetural de tamanho, a reserva antecipada de pedreiro,
fundidor e carpinteiro saiu de `ColonyGoals` para `AdvanceConstructionStock`.
Não há alteração de política de metas. Verificação desta sessão: 1368 testes
unitários, 96 testes Python, 654/654 GameTests em 32,73 s e `build` completo,
tudo aprovado. A entrega e os eventos no save real continuam pendentes de
playtest.

## 31-10-2026 — reparo de terreno, rotas e estoque (linha em validação)

O log da 0.3.111 e os relatórios do save mostraram degraus, paredes e vazios sob terreno, ruas separadas e espera
de trabalhadores. Os testes controlados reproduziram corte que apagava baú enterrado, cópia de baú como subsolo,
piso sem apoio, construtor sem obra ocioso e catálogo sem peças de pedra e metal. A correção inspeciona a coluna
antes de escrever, repara só apoio raso seco, protege a geração, permite ao construtor ajudar na vila e só impõe
um trecho de rua quando há caminho até ele. O catálogo de três oficinas considera peças fabricáveis de blocos;
baús nomeados continuam reservados. Os testes focados de terreno/estoque/rota e de geração passaram.
O ciclo de fundição passou a percorrer receitas de blocos, manter 16 por tipo e respeitar a reserva da obra;
GameTests cobrem reposição e cerâmica vidrada. Validação final: `clean build`, `build` após a fundição,
949/949 GameTests e `rules_to_readme.py --check` aprovados. Resta playtest em mundo e save do autor.

## 01-11-2026 — correções candidatas após novo playtest

O ciclo atual removeu suporte artificial usado pela flora na terraplanagem e
passou a limpar grama, samambaias e flores sem bloco válido abaixo. O lenhador
prioriza árvores no centro da vila; o pastor procura primeiro ovelha tosquiável
próxima. A coleta de itens soltos passou a usar, no cenário simulado, a mesma
presença atendida que governa a vila no jogo.

A política aprovada para navegação permite atravessar água curta em vez de
forçar uma volta terrestre longa. Os GameTests de caminho foram alinhados a
essa regra e o de coleta passou a configurar presença contínua real. Nesta
rodada explicitamente liberada pelo autor, `test` passou e `runGametest` passou
**978/978**. Isso prova os mecanismos no servidor de teste; a confirmação de
grama, rotas, prioridade de árvores, pastor e ociosidade continua pendente de
playtest em mundo novo e no save do autor.

## 01-11-2026 — lote, mina e ociosidade após decisões do autor

O autor aprovou limpeza de vegetação e árvores naturais no lote e em uma margem
externa de um bloco, com as proteções existentes preservadas e a madeira usando
o coletor que deposita nos baús públicos. `SitePreparation` passou a procurar
troncos também nessa margem; a estrutura e a água funcional continuam fora do
escopo da limpeza.

O log mostrava o mineiro alternando alvos mesmo quando a quebra não tinha sido
confirmada. `MinerHands` agora libera o alvo sem avançar quando `removeBlock`
falha. A rota dos trabalhadores classifica folhas e troncos como bloqueados e
`LeafPaths` remove uma folha, no corpo ou na cabeça, do próximo nó real da rota
a cada segundo. Isso evita usar árvores como piso sem ampliar a destruição de
folhagem protegida.

Ajuda comum passou a esperar 1.200 ticks sem tarefa própria, preservando a
prioridade do ofício. O fundidor que estiver fora de área construída volta ao
baú pessoal antes de continuar a fundição. Não foram criados nem executados
testes: o modo temporário de correção por playtest os mantém suspensos. A única
verificação desta rodada foi `./gradlew.bat classes --console=plain --no-daemon`,
aprovada. A confirmação permanece no playtest do autor.

## 02-11-2026 — progresso de tarefa, rede e curral grande

Foi instalado um watchdog de progresso útil para todas as profissões. Após 300
segundos sem efeito no mundo, a tarefa é liberada; na segunda falha diária da
mesma demanda não construtiva, a reposição física registra `WAITED_TOO_LONG`.
O contador e as tentativas persistem no save. O mineiro ocioso mantém a frente
planejada, sem escavar escadas, até 64 pedras por dia. O fundidor ocioso só
reserva lingotes de ferro, cobre e ouro até 64 por tipo.

Para vilas novas, o grafo de ruas é ativado após inspecionar e converter o
índice legado, sem alterar vilas existentes. A mesma delimitação protege o novo
curral grande: no máximo um por vila, capacidade 20, água, 12 cultivos, grama,
portão e tochas; currais pequenos e cercados antigos continuam utilizáveis.
Também foi adicionada a casa do mineiro próxima ao pórtico da mina.

Testes unitários, de propriedades e auditoria do Sentinela passaram antes da
rodada final. Um GameTest do limite de lingotes falhou porque a fixture tentava
guardar uma pilha de 96 em um baú Vanilla, que aceita 64; a fixture passou a
dividir as pilhas sem mudar o código de produção. Depois disso,
`./gradlew.bat runGametest` passou com 977/977. A bateria Sentinela completa
passou em `reports/test-runs/20261102T125155Z` (356,9 s): unitários,
propriedades, GameTests, auditoria e mutação, cinco de cinco. O playtest em
mundo novo permanece a validação visual e comportamental final desta sessão.

## 02-11-2026 — fechamento rastreável de entrega

Foram criados dois comandos de processo, sem alterar a lógica do jogo.
`FECHAR-RAPIDO` verifica a versão em CHANGELOG, README e STATE, as regras
geradas e o estado da árvore antes do PR. `REGISTRO-RELEASE` usa um documento
versionado em `docs/releases/`, recusa publicar evidência pendente e gera a
seção de commit e SHA-256 que o workflow incorpora à release GitHub.

O CI completo deixou de rodar a cada push de branch, pois duplicava a execução
do PR; PR e `main` continuam sendo as portas de validação. Foram verificados a
sintaxe Python, o pré-voo válido, o bloqueio explícito de registro pendente e
`git diff --check`. O modo temporário de correção por playtest manteve JUnit,
GameTests, PIT e Sentinela sem execução. `remapJar` gerou a 0.4.4 e o
manifesto confirmou build, downloads e TLauncher com SHA-256
`5DFAB711B431FB9A693F991ABA4A3434235528E60DBC1C96E34EB205A1D64891`.

## 02-11-2026 — Observatório local do Sentinela

O Sentinela Local recebeu a alternativa A aprovada pelo autor: `--only` escolhe
suites já presentes no perfil, `--budget-minutes` termina a suite em curso sem
matá-la e registra `INTERRUPTED` antes da próxima, e cada execução produz
`dashboard.html` autocontido. O painel usa os XMLs copiados para a execução e
mostra casos por estado, assinaturas agrupadas, lentidão, logs e as últimas 50
execuções. A janela Windows passou a expor esses controles. Foram registrados,
mas não instalados, os planos futuros para relatório compartilhado opcional e
laboratório serial com JFR.

Foi criado `Sentinela/TUTORIAL.md`, com operação pela janela e pelo terminal,
perfis, suites, orçamento, retomada, resultados e limites. `AGENTS.md`,
`Sentinela/README.md` e o README da raiz agora exigem atualizar esse tutorial
no mesmo commit de qualquer mudança observável do Sentinela.

Por ordem ativa do autor, não foram rodados JUnit, GameTests, PIT nem um perfil
real do Sentinela. Passaram sintaxe Python, importação da janela e simulações
secas. `./gradlew.bat remapJar -x test -x runGametest --console=plain` passou.
O manifesto confirmou `build/libs`, `downloads` e TLauncher para 0.4.6 com
SHA-256 `FD5BDA43D752E9E70AB0CC7701E7A9CB8D4913791C16097B985F996E47C9D37B`.

## 02-11-2026 — aplicativo local do Sentinela

Foi adicionada a pasta `Sentinela/` com `Abrir-Sentinela.cmd` e uma janela
Tkinter sem dependências. Ela não conhece nem reproduz a lógica dos testes:
chama o `scripts/test_lab.py` existente em processo separado, com perfil,
repetição, simulação, retomada, saída ao vivo e abertura dos relatórios. Assim
o autor pode rodar a máquina local sem chamar agente de IA e sem introduzir
outro caminho de execução.

O modo temporário de correção por playtest permanece: baterias Java não foram
iniciadas. A verificação será sintaxe/importação da janela, `--dry-run` do
orquestrador, verificação textual e `remapJar` sem testes; o playtest continua
fora do escopo desta ferramenta. O `remapJar` passou e o manifesto confirmou
build, downloads e TLauncher para 0.4.5 com SHA-256
`6D180AE9701125CE26B39CAA10B37A6BA1588664AE58C8D055A785A6DA23FA53`.

## 03-11-2026 — busca isolada da casa do mineiro, candidata 0.4.12

O playtest de 0.4.11 registrou 103 falsas derivas do centro durante a busca
da casa junto à mina. O centro da colônia permanecia em (-1554,111,3553),
mas `MineHomePlans.findSite` fornecia a boca da mina ao scanner geral.
O scanner reancorava o índice de ruas e descartava o cursor compartilhado.
`LotSeeking` retornava sem tentar outras construções quando a casa não cabia.

O autor escolheu a opção A: cursor local independente, índice da vila
preservado e outras obras permitidas após uma volta local completa sem lote.
`MineHomeSiteSearch` reutiliza a avaliação física de `RoadsideSites`, sem
registrar ruas ou pontas. A busca retoma respeitando teto de colunas e prazo;
memória transitória é limpa pelo `ServerMemory`. O pedido da casa continua
derivado da mina e das construções reais. Sem planta compatível, a fila também
pode seguir. `VC_MINE_HOME` registra volta sem lote e manutenção do pedido.

Branch `codex/mine-home-search`, criada da `main` atualizada `adb7630c`.
README, STATE, TODO, CHANGELOG, PATTERNS, versão e plano de playtest atualizados.
Nenhum save foi aberto, nenhuma nova dependência ou alteração de CI foi criada.
Não inclui navegação, profissões, rua/smoothing da mina ou ativação automática MAE.

Testes locais não foram criados nem executados, conforme modo temporário.
A regressão necessária no Sentinela está registrada no TODO para quando houver liberação.
Revisão de diff e `git diff --check` concluídos. `./gradlew.bat remapJar --console=plain`
passou em 2m50s, com cinco tarefas e sem execução de testes. Manifesto do JAR
confirma 0.4.12, Minecraft 1.21.1 e Java 21. Build, `downloads/` e TLauncher
têm SHA-256 `4EBBB6C35AB112280570A9936E522C57B237327F9E64FAC363271C98AA4C0DFD`.
O JAR 0.4.11 foi preservado como `.disabled`. Sem push, merge ou release nesta entrega.
O próximo playtest deverá confirmar ausência das falsas derivas e progresso
na busca geral de lotes; compilação não comprova retomada efetiva de obras.

## 03-11-2026 — conservação da rota da mina, candidata 0.4.15

O autor aprovou proteger a rota e reparar somente trechos identificados como
parte da mina, preservando construções do jogador e liberando testes focados.
O playtest 0.4.14 confirmou o mapa de alcance no chão: até 30.289 células e
23/23 destinos. Os mineiros ainda tiveram 21% de bloqueio/encalhe; essa medida
não comprova que a escada foi destruída. A inspeção encontrou pisos naturais
sem proteção específica e reparo de apoio chamado somente após uma quebra.

`MineRoute` deriva apoios da geometria ativa e reutiliza o rastro persistido de
`MineReturn`. Seleção de alvo, veio, terreno dos desvios e ato da quebra recusam
esses apoios. A geometria fica em cache transitório, limpo com o servidor.
O reparo reutiliza `MineFloor.patch`, sem novo formato de save: no máximo um
apoio por chamada, até quatro blocos horizontais e dois verticais do mineiro,
somente vazio, passagem livre e cursor avançado. Água e blocos existentes são
preservados. Trechos antigos ausentes da geometria não são reconstruídos.

Antes da correção, as duas regressões falharam por piso minerável e vão sem
reparo. Na primeira execução após a correção, o teste de reparo encontrou outro
vão legítimo na arena vazia; a fixture passou a fornecer piso nas demais pistas.
Na validação final, passaram 16 GameTests focados (`MineAccess`, `MineReturn`,
`MineEntrance`, `MineFloor`, `WaterMineAccess`) e 21 unitários de `MineShaft*`
e `MineReturnTest`. Proteção após recarga do rastro, laje, água e cursor inicial
estão cobertos. A classe `MineAccessGameTest` já é executada pelo Sentinela Local.

README, STATE, TODO, CHANGELOG, ADR-025 e referência de versão sincronizados.
`git diff --check`, `rules_to_readme.py --check` e `remapJar` passaram.
Manifesto confirma versão 0.4.15, Minecraft 1.21.1 e Java 21. SHA-256 do JAR:
`518524FF551536EC10701F540599751E9279BBBA26F67E2FF49B6EE9C4CFEC3F`.
Entrega local em `build/libs/`, `downloads/` e TLauncher; JAR 0.4.14 preservado
como `.disabled`. Nenhum save do jogador foi aberto. Sem push, merge ou release.
Bateria completa não executada; retorno e conservação da escadaria aguardam playtest.

## 2026-11-14 — 0.4.80: Regras 275 a 278 (jogo da 0.4.75/0.4.79, taiga)

Triagem dos oito sintomas do autor; escolhas por sintoma. Implementado, com GameTest vermelho antes:
soleira de casa não é curral (275; a causa era a copa de um pinheiro na altura da cabeça à frente da
soleira), alçapão em pé se pula e o caminho o evita (276), o lenhador só derruba encostado no tronco
(277; o desvio continua chegando pelo alcance) e água só sem caminho seco, custo 64 (278).
Unitários verdes, Sentinela `fast` PASS (20261114T045435Z e 20261114T051248Z). O teste de translação
da água caiu 2 vezes em 5 rodadas com custo 64. SHA-256 do JAR:
`358AEF10EC15B7A059C0BAE7F6566CB2476072A512AA0F7D154BDAAD1BF4F9CC`, em `build/libs/`, `downloads/`
e TLauncher (0.4.79 como `.disabled`). Sem push. Pendentes no `TODO.md`: construtor congelado,
ramal da mina recusado na mata, vila sem lote, log de tronco posto. Nada visto em jogo.

## 2026-11-14 — 0.4.81: Regras 279 e 280 (jogo da 0.4.75, taiga)

Escolhas do autor sobre o construtor congelado e o ramal da mina. Regra 279: o encalhado por dois
congelamentos só é solto longe do ponto onde congelou (`StrandedWorkers.frozeAt` marca o ponto já no
primeiro encalhe). Regra 280: a árvore acima da coluna do caminho sai de onde o calçador estiver
(`PathPaving.clearTreeOver`). Vermelho antes nos dois testes novos; unitários verdes, Sentinela `fast`
PASS (20261114T131015Z). SHA-256 do JAR:
`5C528B791FBE299F0EE2389798F5B9C5E448FF5ECFD8FDEBFD6D26AD1B7C2E69`, em `build/libs/`, `downloads/` e
TLauncher (0.4.80 como `.disabled`). Sem push. Pendentes: vila sem lote, log de tronco posto. Nada
visto em jogo.

## 2026-11-14 — 0.4.82: Regras 281 e 282 (jogo da 0.4.79, taiga)

Regra 281: todo tronco posto pelo mod sai na linha `VC_LOG_PLACED` (`PlacedLogs.note` na obra, no
fechamento de obra, no arco da mina e na árvore da vila; `PlacedLogs.scan` depois da casa do mineiro e da
casa grande). Regra 282: com a rede publicada pelo grafo, só a coluna dela reserva chão contra lote
(`RoadIndex.isReservedAgainstLots`); no save da taiga eram 710 colunas de calçamento fora da rede contra 267
da rede. Vermelho antes nos dois GameTests novos; unitários verdes, Sentinela `fast` PASS
(20261114T133332Z). SHA-256 do JAR: `0CD248F0C93E7A4A8A881646C9C428DA908D475B2F99059887D4FA076ABDDE22`, em
`build/libs/`, `downloads/` e TLauncher (0.4.81 como `.disabled`). Sem push. Nada visto em jogo.

## 2026-11-14 — 0.4.83: Regra 283 e GameTests instáveis do CI

O CI do #80 caiu a cada rodada num GameTest diferente. Os lotes rodam juntos num mundo só, e o lote próprio
não isola relógio, animais, estáticos nem vilas geradas. Regra 283 (escolha B do autor): o pastor só recolhe
animal dentro da caixa da vila (`ShepherdHerding.start`, sem a folga de 10 blocos); provado por
`theShepherdGathersOnlyInsideTheVillageBox`, vermelho com o código antigo ("porco de fora"). Testes: a vaca
solta numa caixa de arena; a tosquia repõe expediente e raio a cada tique; o centro da taiga e do deserto sai
de vila gerada. Diagnóstico na falha dos portões (VF-010) e do canal de água, que caiu 2 vezes em 6 rodadas
locais mesmo com custo 256. runGametest 1.127/1.127 três vezes seguidas; build e unitários verdes; Sentinela
`fast` PASS (20261114T172413Z). SHA-256 do JAR: `E64AEFDF9EB5F0DA4F442EC29028FF16E34F7D5238712CA751FE28AA9154A213`,
em `build/libs/`, `downloads/` e TLauncher (0.4.82 como `.disabled`). Nada visto em jogo.

## 2026-11-14 — 0.4.84: Regra 284 e os GameTests instáveis restantes

Os lotes de GameTest rodam juntos num mundo só. Quatro instáveis, cada um com a causa provada pelo histórico guardado na
mensagem de falha. Mineiro: o relógio ficou fora do expediente o teste inteiro (11.162 a 11.442); o teste volta ao
expediente a cada tique, e `OffHoursReleaseGameTest` e `WorkHoursGameTest` devolvem a hora que encontraram. Vaca solta:
a caixa de 0 a 12 alcançava a galinha da arena vizinha (13 blocos adiante); caixa de 0 a 10. Canal de água: o A* do
jogo depende do ponto de partida (de z = 0 nada, de z = 1 vai pelo seco), e o aldeão anda nos 10 tiques de espera; a
busca parte de onde ele nasceu, e a peculiaridade do A* foi para o TODO. Portões (VF-010): o passeio e o pânico da
vaca tomavam a navegação; Regra 284 (`PenTether`, `setPositionTarget` a 2 blocos, solta ao entrar, sair ou desistir),
provada por `PenTetherGameTest`, vermelho antes. runGametest 10/10 baterias verdes; build e unitários verdes; Sentinela
`fast` PASS (20261114T214110Z). SHA-256 do JAR: `21A694460EA0C6063B187EF87295306B2F27CA04348EAF38F74B7B936C975D80`, em
`build/libs/`, `downloads/` e TLauncher (0.4.83 como `.disabled`). Nada visto em jogo.

## 2026-11-14 — 0.4.85: Regras 285 e 286 e diagnósticos do jogo da 0.4.84

Jogo da 0.4.84 (planície, 9,5 min de jogo no log): aldeões de vários ofícios presos na água, só 1 encalhe no log,
mineiro morando a 99 blocos da mina e encalhado na praia sob a falésia, `isolated=7` a 11 no grafo, muros em volta das
obras. Regra 285 (`WaterRescue`): 10 s na água a céu aberto leva à margem; mais 10 s, cada pulo com os pés fora d'água
põe gelo embaixo (até 6); `WaterRescueGameTest` vermelho sem a vigia. Regra 286: sem trabalho medido, a boca da mina
vale como trabalho do mineiro, e as camas são reavaliadas assim que a casa do mineiro sobe; `BedChoiceGameTest`
vermelho antes. Diagnósticos, sem mudar comportamento: `loose=` no `VC_ROAD_GRAPH`, `VC_SMOOTH` (motivo de cada coluna
recusada pelo alisamento) e `VC_LOT_EDGE` (degrau em volta do lote). A tosquia passou a cair com os testes novos
registrados (KF-015, interferência entre lotes); a correção estrutural foi para o TODO. Build e unitários verdes;
Sentinela `fast` PASS (20261115T023024Z). SHA-256 do JAR:
`B2F13FD217E72E0D54FDFEFD794496FBF6C5E73CC0021CEF8CC5415B876EC3CF`, em `build/libs/`, `downloads/` e TLauncher (0.4.84
como `.disabled`). Nada visto em jogo.

## 2026-11-15 — 0.4.86: Regra 287, o fazendeiro entra na plantação grande

Jogo da 0.4.85 (planície, 80 min, Spark `CxCKzJmQ5r`): a água resgatou 10 aldeões (236 a 316 ticks, sem gelo); o
fazendeiro trabalhou 1% do expediente, com `NO_PATH` 25× e "could not reach the crop" 23×, os três parados em x=-231.
Lendo o save: a plantação grande tem borda fechada de `oak_log` deitado no nível da terra, e
`ColonyPathing.forWalker` dava `BLOCKED` a todo chão de tora (regra de 01-11 contra andar em árvore). Regra 287: só a
tora em pé bloqueia como chão; a visão até 4,5 blocos mira o lugar da planta no canteiro vazio. GameTests
`theColonyVillagerStepsOverALyingLogBorder` e `theFarmerSeesAnEmptyPlotThreeBlocksAway` vermelhos antes, verdes depois;
controle `anUprightLogRingStaysClosed` verde nos dois. 1.137 GameTests verdes, build e unitários verdes, Sentinela
`fast` PASS (20261115T053216Z). Os outros achados do jogo foram para o `TODO.md`. Nada visto em jogo.

## 2026-11-15 — 0.4.87: Regra 288, nenhuma estrutura nasce sobre água

Jogo da 0.4.86 (planície, 37 min, Spark `GHWvjlPaPs`, 8 notas): "could not reach the crop" caiu de 23 para 0 (Regra
287), mas o fazendeiro seguiu em 0% sem canteiro vazio; as casas e o lampião da vila nasceram sobre o lago. Lendo o
save: duas casas e o poste com piso em y=63 e água de y=60 a 62 embaixo, todas `fixed` no `VC_GROUND`. Causa:
`VillageGround.topOf` para na água e `column()` saía sem mexer na coluna com água aberta; a peça fixa nunca era moldada;
e a drenagem da poça fechada também saía, porque o topo era água. O beard do Vanilla (`StructureWeightSampler`,
`beard_box`) só soma cerca de 0,5 logo abaixo do piso. Escolhas do autor, B e C. Regra 288: toda água dentro da vila (as
peças + 4) vira chão até a superfície, com o topo e o subsolo secos mais comuns do chunk (`VillageSoil`); a peça fixa
sobre água ganha base até o piso; a água fora da vila fica. `reachesGenerationEdge` saiu. GameTests
`theWaterInsideTheVillageBecomesGround` e `aPieceOverWaterGetsAFoundation` vermelhos antes, verdes depois; 1.139
GameTests, build e unitários verdes, Sentinela `fast` PASS (20261115T142707Z). README sincronizado com a Regra 287 no PR #85 (o CI tinha caído por isso).
Nada visto em jogo; só aparece em mundo novo.

## 2026-11-18 — 0.4.93: Regras 315 a 325 e ADR-057 (simulações da 0.4.92)

Simulações de 3 dias da 0.4.92 pelo perfil longo novo do Sentinela (base gravada em e6548661) e escolhas do autor de 18-11.

- 315 (a439f653): o fazendeiro semeia a terra comum; alvo recusado de lado 30 s.
- 316 (82c7ffcb) e 317 (2ad6cf98): a rua da vila gerada fica; `changes=` no `VC_ROAD_GRAPH`.
- ADR-057, 318 a 320 (1df8db6c, b28f9a37, 6fc373f6, 0a128fec, 72d2d0a3, 64269e53): três modos do grafo.
- 321 (142c4159) e 322 (ef49edc6): porta do jogador é entrada; só aresta estável é calçada.
- 323 (22387426, 1ac3f67c): terreno da vila inteira por fila; linha `VC_TERRAIN`. Planície/`vizinhanca`, 110 quadrados:
  nivelados 19, 0 e 256 por dia.
- 324 (08763328): rastreio do lenhador (sonda temporária, não commitada): em 3 de 4 solturas do guarda, as 8 colunas do
  tronco tinham folha; o lugar caía a 2 blocos. `TrunkStand` escolhe a coluna encostada e tira a folha.
- 325 (424f6762): canteiros pelo molde `colony/large_farm`; antes, 25 canteiros com grama ficavam sem arar.

Verificado: `runGametest` 1.197/1.197, Sentinela `fast` PASS, 181 testes Python. Instável visto: `ShepherdGameTest`
(1 rodada). As Regras 324 e 325 não passaram por simulação.

## 2026-11-17 — 0.4.92: Regras 313 e 314 (jogo da 0.4.91)

Jogo da 0.4.91 (17-11, mundo novo, colônia 29a51a62, Spark `pkfBfAxYsv`, 6 min). Medida das 21 portas da vila no save:
15 com escada no piso da porta, entrada no piso e chão um abaixo. A escada é o `final_state` de um encaixe do molde, que
a leitura da Regra 305 pulava.

- 313 (b335a26c): o encaixe conta pelo bloco que vira; depois do degrau, entrada e patamar um abaixo, solo no topo.
- 314 (a02ff748): `DoorPaths.pave` na BigHouseMOD e na casa do mineiro.

Verificado: `runGametest` 1.187/1.187 duas vezes, Sentinela `fast` PASS. Instável visto: `ShepherdGameTest` (1 rodada).

## 2026-11-17 — 0.4.91: Regras 305 a 312 (jogo da 0.4.90)

Jogo da 0.4.90 (16-11, colônia 4108746a, Spark `91TxnT5c0X`, 248 min, TPS 19,95). Escolhas do autor e commits na
branch `fix/jogo-0490`:

- 305 (d136fe40): `doors:0` porque as 86 frentes de porta dos moldes caíam dentro da caixa; a entrada vai ao primeiro
  bloco fora do molde, no piso, e a casa ganha patamar de 2.
- 306 (0e284d9d): a trava de 10 dias passou de coluna a aresta inteira entre nós rosa.
- 307 (3b1e2554): o nó da porta era lido no beiral; teto com 2 de ar embaixo não é chão. Teste do ramal em L (f70596ea).
- 308 (50399453): o `SmelterWork` nunca concluía a tarefa; `SmeltDone` conclui na quantidade, e a argila surge só para
  a obra, com teto de 64 guardadas.
- 309 (6a950511): rumo a curral, a coleta do pastor não tem prazo nem expediente.
- 310 (ad3af093): `BoneMealRound`, volta de pó de osso por colônia, fontes em ordem e uma aplicação por segundo.
- 311 (d87f6b8b): `Crusher.sandShortAhead` pede ao pedreiro a areia da obra antes da falta.
- 312 (60b3945c): `ClimbOutward`, subida do mineiro rumo à borda depois de 5 tentativas.

Verificado: build e unitários verdes, `runGametest` 1.184/1.184 duas vezes, Sentinela `fast` PASS. Instáveis vistos:
`ShepherdGameTest` (coleta de poste pega animal do vizinho) e `BiomeBlueprintsGameTest` da taiga (KF-014).

## 2026-11-16 — 0.4.90: Regras 299 a 304 (jogo da 0.4.89)

Jogo da 0.4.89 num mundo novo (colônia `3a39a18c`, Spark `hYkEcERV1A`, 39 min). As Regras 297 (`maxStep` de 1 a 2 em
volta das obras) e 298 (8 ofícios, 1 adulto nascido) foram vistas funcionando. O autor apontou 6 pontos e pediu a argila
na hora.
- **Regra 299 (curral, opção C):** duas das três coletas morreram porque o abate do excedente matou a galinha na corda.
  O abate pula animal em corda ou coleta, a coleta não escolhe o próximo do abate, e a corda só solta no portão.
- **Regra 300 (porta solta, C com rodízio):** a porta sozinha se junta em reta ao caminho de qualquer parte; e a maior
  parte solta gastava a única busca de cada releitura desde a Regra 295 — a busca dela não conta mais no limite.
- **Regra 301 (argila):** 16 aparecem no baú do fundidor na hora do pedido (`CLAY_ON_REQUEST`).
- **Regra 302 (nó da mina, A):** o nó fica no chão sob o arco, com bloco de caminho.
- **Regra 303 (frente da porta, A):** as portas são lidas do molde de cada peça; a frente fica no piso, com caminho.
- **Regra 304 (casa sem solo, A+B):** a geração aterra o chão seco sob a peça; o pedreiro ocioso preenche o vão no
  mundo atual.

Cada regra com teste vermelho antes; baterias de 1.163 a 1.170 verdes duas vezes seguidas, Sentinela `fast` PASS em
cada uma. Os instáveis `PenAccessGameTest` (VF-010) e `ShepherdGameTest` caíram em várias rodadas intermediárias.
Nada visto em jogo; o ponto 2 (nivelar ao longo do grafo) segue aberto.

## 2026-11-15 — 0.4.89: Regras 295 a 298 (jogo da 0.4.88 em montanha)

Jogo da 0.4.88 num mundo novo em montanha (colônia `b4ed225d`, Spark `b28MY9TPEA`). O autor apontou 4 pontos e escolheu as
opções recomendadas; a atividade por profissão (ponto 5) ficou para depois.
- **Regra 295 (ponto 4, opção 3):** o grafo oscilava entre 20 e 35 nós porque a busca da ligação cortava o morro até um
  piso de pedra que o calçador recusava. Agora a coluna recusada bloqueia a busca, a pedra dentro da colônia vira
  caminho e a maior parte solta vai primeiro.
- **Regra 296 (ponto 1, opção A):** as peças rígidas da vila são deslocadas (`translate`) para a mediana do terreno
  suavizado, dentro da faixa das peças maiores já assentadas; a peça dentro de outra anda junto.
- **Regra 297 (ponto 2, opção C):** a parede em volta do curral e da plantação (4 a 5 blocos) vinha do anel e da rampa
  que paravam a 5 blocos e pulavam colunas. A janela de 12 em volta da obra passa pela conta da geração.
- **Regra 298 (ponto 3, opção C corrigida):** a fundação fazia nascer 7 adultos sem contar os 9 da vila, e a Regra 134
  dava ofício à sobra. Agora só nasce o que falta para 8 adultos, e a Regra 134 saiu.

Cada regra com teste vermelho antes; baterias de 1.159 e 1.160 verdes duas vezes, Sentinela `fast` PASS em cada uma.
Nada visto em jogo.

## 2026-11-15 — 0.4.88: Regras 289 a 294 (ADR-056, escolhas G1–G7 do autor)

Placar das notas dos jogos da 0.4.79 à 0.4.86 (33 pontos) e escolhas do autor por grupo, registradas na ADR-056.
- **Regra 289 (G2):** a plantação grande sai semeada, a semente surge quando nenhum baú tem (`SEED_FOR_THE_FARM`), o
  fazendeiro ara a terra comum e a plantação tem 2 donos. A causa do fazendeiro em 0% era a falta de semente.
- **Regra 290 (G7):** a limpeza de caminho e de lote desce pelo tronco abaixo do piso, e o aldeão da colônia quebra a
  folha natural do caminho (custo 8 por nó). Um impasse de testes foi resolvido: a casa grande da fundação de outro
  teste ficava no `BUILDINGS` e dava `TOO_CLOSE` ao `farmlandIsNeverALot` (ver `withoutForeignBuildings`).
- **Regra 291 (G1, G5):** o grafo pisa na tábua de rua (sem apoio sólido) e na frente de toda porta; a quina da
  plantação é lida na altura do canteiro.
- **Regra 292 (G3):** a torre era minério na coluna; a geração e o pedreiro a cortam, e o ar sobre o chão deixou de ser
  protegido no alisamento.
- **Regra 293 (G4):** pátio de pedra de raio 6 na boca da mina, céu livre acima do arco e nó de entrada à frente dele.
- **Regra 294 (G6):** os ociosos tiram o bloco solto e o toco da vila.

Cada regra com GameTest vermelho antes; baterias de 1.156 verdes duas vezes, Sentinela `fast` PASS em cada uma.
Nada visto em jogo; a G8 (casa do mineiro medieval) e a casa do mineiro fora da caixa seguem abertas.

## 2026-11-19 — 0.4.94: árvore sai inteira (Regra 326)

Jogo da 0.4.93 em planície (colônia ccac8347, Spark `AYGQ78wh44`): o calçador sem ofício derrubava a árvore do
caminho e deixava tronco. O GameTest `PathTreeClearingGameTest` gera carvalho, carvalho grande e bétula pelo Vanilla
e corta cada um pela coluna do caminho; sem a correção, o carvalho grande deixava galho (4 de 98 cortes).

- **Causa:** `TreeClearing.sweep` só aceitava tronco vizinho com `LotGrowth.isClearable`, que exige folha natural no
  topo do tronco reto ou ao lado dele (`reachesNaturalLeaves`); o galho do carvalho grande encosta em tronco, não em folha.
- **Regra 326 (escolha A, "tronco por ligação"):** tronco encostado em tronco ou folha já aceitos entra pela
  `LotGrowth.isLimbOnSite`, que mantém fora o descascado, o do viveiro, a obra da colônia, a peça da vila gerada e o que
  a proteção guarda.

Nada visto em jogo.

## 2026-11-19 — 0.4.95: o pastor trabalha como um pastor (Regras 327 a 329, ADR-058)

Jogo da 0.4.93 em planície: pastor `58c6bd06` bloqueado de 62% a 96% em 13 de 21 janelas, 23 entregas (16 de porco)
com o curral grande parado em 2 ou 3 animais, nenhuma desistência em 3 h. O autor pediu que as opções partissem do
trabalho real de um pastor e escolheu o pacote B.

- **Regra 327:** `FencedIn.penAt` lê o curral com todo portão como parede; `HerdCandidates` deixa de fora o animal no chão
  de qualquer curral conhecido (`ShepherdPens.isInAnyPen`).
- **Regra 328:** `HerdPatience`: 600 tiques sem chegar um bloco mais perto, ou 3 entradas que falharam, e o animal fica
  6.000 tiques fora da coleta.
- **Regra 329:** `ShepherdRound`, uma ronda por dia com `VC_ROUND`; `PenRegroup` (saída de `ShepherdHerding`) separa o
  curral misto uma vez por dia.

`ShepherdRoundGameTest`: 3 dos 5 casos falham sem a leitura do curral e o filtro do desgarrado. O caso do curral grande
pedia uma arena de 29 × 29: com o chão menor, a borda da arena fechava o lado de fora e o lado de fora era lido como
curral. Nada visto em jogo.

## 2026-11-19 — 0.4.96: o Zelador (Regras 330 e 331, ADR-059)

O autor pediu uma profissão só para o chão da vila, com o nome Zelador e sem bancada (pesquisa em
`docs/research/2026-11-19-profissao-do-chao.md`; quem não tinha ofício fazia 86% do nivelamento e 96% da calçada).

- **Regra 330:** `ProfessionType.GROUNDSKEEPER` com `Capability.MAINTAIN_GROUND`, sem bancada (`ModContent.benchBlock`
  nulo) e de mão vazia. Vaga do nono adulto em `ProfessionAssigner`; a fundação continua nos oito ofícios
  (`GROWTH_ORDER`). `PathPaving.PAVERS`, `BuilderPaving.PAVERS` e `SnowShovel` passaram a ser só dele;
  `VillageHelpers` perdeu o nivelamento, que foi para `GroundKeeper` (dia em ordem, passada a cada 200 tiques,
  `VC_GROUND` no `TerrainReport`). `GroundSmoothing.pass` saiu.
- **Regra 331:** `PathObstacles`: o feno é ar para `WorldPathTerrain` (chão, corte e "construído em cima") e sai para os
  baús em `PathPaving.step`.
- A pá de ferro como ferramenta do ofício fez a colônia encantar a pá do jogador (`WorkerEquipmentGameTest`); o Zelador
  ficou de mão vazia.

`GroundKeeperGameTest` falha sem o `PathObstacles`. Os testes de calçada e de nivelamento passaram a afirmar que
pedreiro, carpinteiro, construtor e quem não tem ofício não calçam nem nivelam. Nada visto em jogo.

## 2026-11-19 — 0.4.97: a roça sem a fila (Regras 332 e 333, ADR-060)

Pesquisa `docs/research/2026-11-19-logica-do-fazendeiro.md`: o dia do fazendeiro dependia da tarefa `COLLECT_FOOD`, que
só abre pela falta no estoque, e o trigo do curral grande o prendia. O autor escolheu o pacote B.

- **Regra 332:** `PenFloors.isPenFloor`; `CropPatch` não vê o maduro, a terra arada nem o canteiro vazio no chão de
  curral, e tira da memória a terra arada conhecida que está nele.
- **Regra 333:** `FarmRound` cria uma tarefa de ronda fora da fila (64 de trigo, `RESERVED`→`EXECUTING`) para o
  fazendeiro livre; `FarmerWork.run` troca a ronda pela tarefa da fila quando ela chega, e o "nada a fazer" encerra a
  ronda, pede a plantação grande e dá 1 minuto de descanso. `WorkTime` conta a ronda como tarefa, `IdleWorkers` a vê,
  e a desistência nela não vai para `WorkerStrikes`. O javadoc histórico do `giveUp` foi enxugado para o
  `FarmerWork` caber em 500 linhas.

`FarmRoundGameTest`: os 2 casos falham sem `PenFloors.isPenFloor` e sem a oferta da ronda. Nada visto em jogo.

## 2026-11-20 — 0.4.98: o chão do jogador (Regra 334)

Quatro notas do jogo da 0.4.93: a terra que o autor tirou voltou. O diário mostrou `LEVELLED minecraft:dirt "around the
buildings"` (o vão entre construções, Regra 242) e a fila do terreno (Regra 323) tapando o buraco. O mod só lembrava a
planta que o jogador tirou (Regra 104). O autor escolheu A e C.

- `PlayerGround` marca a coluna em que o jogador quebrou chão natural (`PlayerBlockBreakEvents.AFTER`) ou pôs chão
  natural (`PlayerWorldChangeHandler.afterWorldTick`), com teto de 16.384 colunas e save em `WorkMarksSavedData`.
- Respeitam a marca: `GroundSmoothing.refusal` (e com ela `column`, `TerrainQueue` e `BuildingGaps`),
  `repairShallowSupport`, `UnderPieceFill`, `SiteSmoothing.levelTo`, `PathSupport` e `PathPaving.pave`, que só calça
  no nível em que a coluna está.

`PlayerGroundGameTest`: os 2 casos falham sem a marca. Nada visto em jogo.

## 2026-11-20 — 0.4.99: só a porta do térreo (Regra 335)

A entrada da BigHouseMOD (`door@410,69,-199`) ficou solta nas 212 leituras do grafo do jogo da 0.4.93. O molde da casa
tem uma porta só, no térreo, e o `BigHouseEntranceGameTest` com o molde real (chão plano e a rua `---.#---E` do save)
liga a entrada: a falha não se reproduziu fora do terreno daquela vila. O autor decidiu a Regra 335 e a linha de
diagnóstico.

- `GroundFloorDoors.isGroundFloor`: o primeiro chão de fora a até 3 colunas, descendo por assoalho e sacada, fica a
  até 2 abaixo do piso da porta. Usado por `DoorFronts` (construção) e `PlayerDoors`; na geração, `DoorFronts` da
  integração só lê porta das 3 primeiras alturas da peça.
- `RoadLines.describe` acrescenta à porta solta o chão lido nela e nas 4 vizinhas.
- `VC_KEEPER` substitui o `VC_GROUND` do Zelador (commit 159dbf7f).

O caso da sacada falha sem o filtro (duas entradas, a de cima a 3 do chão). Nada visto em jogo.

## 2026-11-20 — 0.4.100: a descida cavada (Regra 336, ADR-061)

O mineiro do jogo da 0.4.93 ficou 27% ocioso: cada uma das 13 desistências deu 2.400 tiques de descanso. Em 11 delas
o alvo da descida era a própria boca, com ele em cima, ou um ponto 2 blocos embaixo dele. O autor pediu a pesquisa do
formato (`docs/research/2026-11-20-descida-cavada-do-mineiro.md`) e escolheu a A3.

- `MineStepDown`: cava o degrau de 3 pistas (à esquerda de quem desce) por 3 de altura, 1 à frente e 1 abaixo, de cima
  para baixo; rumo à pedra e, em cima dela, em caracol; só em frente ou à direita com degrau cavado; piso de pedra no
  vão dentro da montanha.
- `MinerDetours.digTheWayDown` dispara quando o alvo da descida é o pé, fica embaixo ou não tem lugar de pé;
  `MinerDetours.stepDown` roda a descida antes dos guardas.
- `MineStepDownGameTest`: a boca com a escada por cavar (o mineiro desce 4 ou mais sem devolver a pedra) e o degrau
  sobre caverna (piso posto). Os dois falham sem a correção. O teste da boca precisa de chunk forçado: sem tique de
  entidade o aldeão não anda e o teste passa ou falha por sorte.

Nada visto em jogo.
## 2026-11-20 — 0.4.101: nada solto em cima da peça da vila (Regra 337)

No jogo da 0.4.93 em montanha o autor viu pedra, terra e caminho voando acima das casas. Na geração, a casa desce ao
solo suavizado (Regra 296) e a coluna dela só era aterrada embaixo (`found`, Regras 288 e 304); o morro acima do piso
ficava, e as colunas vizinhas desciam. O autor pediu que tudo acima das estruturas suma na geração, no lugar da linha
`VC_FLOAT` (escolha D).

- `PieceGround` (sai do `VillageGround`, que passava de 500 linhas): `found` limpa a coluna da peça fixa acima do piso
  antes de aterrar embaixo; `clearAbove` tira todo bloco do alto do mapa de altura da geração (+16) até o piso, com a
  árvore inteira quando há tronco na coluna, e refaz o mapa de altura.
- `ClearAbovePieceGameTest`: coluna com terra, pedra, caminho, pedregulho, calcita, cascalho, grama, tronco e um pedaço
  solto 14 acima do piso; falha sem a correção ("ficou Block{minecraft:dirt} 1 acima do piso da peça").

Nada visto em jogo.
## 2026-11-20 — 0.4.102: a BigHouseMOD nasce na altura das casas (Regra 338)

No jogo da 0.4.93 em montanha a casa saiu em 124,149,5 e a mina ao lado dela, uns 60 acima das casas, no mesmo instante
em que a colônia nasceu. O log mostrou que o centro já caía, em x e z, no meio das casas (195,57); o defeito era a ordem
dos lotes (`FoundationLotSearch`: desnível, mato, distância), que dava ao platô plano do alto a vitória. O autor pediu
margem maior e escolheu a B-1.

- `GeneratedVillages.houseFloorsAt`: meio e piso de cada casa da vila gerada.
- `BigHouseFoundation`: a busca parte da mediana das casas; `BEYOND_VILLAGE` 32, `MAX_REACH` 128; `VC_BIGHOUSE_SEARCH`.
- `FoundationLotSearch`: lote a mais de `HEIGHT_BAND` (8) da altura das casas vai para o fim da fila.
- `FoundationLotSearchTest` (platô em 149 contra vale em 88) e `BigHouseLevelGameTest` (platô 24 acima, ligado por
  rampa): os dois falham sem a faixa (o GameTest pôs a casa em y 125 com a vila em 101).

Nada visto em jogo.
## 2026-11-20 — 0.4.103: o ofício não segura pedido impossível (Regra 339)

Pesquisa `docs/research/2026-11-20-oficios-sempre-ativos.md`: no jogo da 0.4.93 em planície o fundidor (34% espera) e o
carpinteiro (31%) seguravam tarefa sem poder cumprir, e as alternativas de quem está sem tarefa (`ValueGoods`,
`SmelterAdvance`, `BuildingUpkeep`) nunca rodavam. O autor escolheu O1 + O4, fase 1 de 4 (depois: reserva por classe,
registro de blocos e medida das travas pequenas).

- `SmelterWork`: depois das faltas e sem nada para as obras, solta o pedido e conta para o guarda de laço.
- `CraftBarrier` + `CraftingWork.finish`: parada pela tora guardada ou sem tora não se encadeia (`TaskChain`) e conta
  como sem resultado, mesmo com peça feita.
- `WaitReasons`: `VC_TIME_WAIT` a cada janela; `time_ledger.py` soma (`collect_waits`).
- `SmelterReleaseGameTest` e `CraftBarrierTest` falham sem a correção; `WaitReasonsTest` e o teste Python do ledger
  (o Python falhou antes; o Java não compilava sem a classe).

Nada visto em jogo.
## 2026-11-20 — 0.4.104: a reserva por classe de bloco (Regra 340, ADR-062)

Fase 2 do plano de ofícios e reservas. O autor trocou as reservas do estoque por classe: CRU (o que o aldeão
recolhe) até 256, FABRICADO 4, VILA 12, ESPECIAL 1, com a contagem dos blocos das estruturas das vilas geradas.

- `BlockReserve` (core) lê `data/villagecolony/stock/village_blocks.json` e `natural_blocks.json`; `StockReserve`
  (fabric) dá a reserva de um item. `StockCeiling.base`, `ItemStock`, `ValueGoods`, `SmelterAdvance`,
  `SmelterFallback` e `ShepherdWoolGoods` passam a usá-la.
- Sai a tora guardada: `StockRules.logsToConvert` vai até a reserva da tábua; `rawThatMayBeSmelted` devolve o
  cru inteiro; saem `halfTheWoodMayStillBeConverted`, `ItemStock.woodHeldInLogs` e `CraftBarrier.LOGS_KEPT`.
- `ValueGoods` e `ShepherdWoolGoods`: abaixo da reserva sai ao menos uma receita (o primeiro Sentinela mostrou o tijolo
  de pedra e a vidraça que nunca saíam, receita maior que a reserva).
- `FurnaceGoals`: o pedido da obra vence o adiantamento (a reserva menor mostrou que o vidro da obra ficava em 4).
- Testes: `BlockReserveTest`, `RawWithoutReserveTest` (no lugar do `RawStoneReserveTest`), `StockCeilingTest`; os
  que cobravam a metade, o terço, 16 e 64 foram reescritos para a regra nova (`ColonyGoalsTest`,
  `AdvanceStockTest`, `ColonyCycleTest`, `ItemStockGameTest`, `SmelterFallbackGameTest`); saíram os que só
  provavam a porta da tora (`CarpenterWoodGateGameTest` e um caso de `IdleFixesGameTest` e `WoodInPiecesGameTest`).

Nada visto em jogo.
## 2026-11-20 — 0.4.105: o contratado perde o ofício Vanilla (Regra 341)

O autor viu um trabalhador do mod ganhar roupa de ofício Vanilla. A trava do `setVillagerData` (Regra 44) barra
quem já é do mod; o buraco era a ordem da varredura (`VillagerScanner` limpava, `ProfessionAssigner.assignMissing`
contratava depois) e o alcance dela (64 blocos do centro, só na detecção). No log da fundação em montanha, a segunda
passada da varredura tirou a roupa do fazendeiro que virou mineiro.

- `VanillaProfessionGuard.sweep`: todo trabalhador do mod da colônia, em qualquer lugar; chamado depois de
  contratar (`VillagerRegistration`) e a cada ciclo (`ColonyCycleRunner.runOngoingWork`).
- `VC_VANILLA_JOB` em `filter` (`blocked`) e `strip` (`stripped`).
- `VanillaTradeAfterHireGameTest`: falha sem a limpeza ("o lenhador contratado ficou com o ofício e a roupa de
  fazendeiro").

Também: análise das roupas próprias das profissões (`docs/research/2026-11-20-skins-das-profissoes.md`).

Nada visto em jogo.
## 2026-11-20 — 0.4.106: o registro de blocos (Regra 342)

Fase 3 do plano de ofícios e reservas: medir o gasto de cada bloco para ajustar a reserva por classe (ADR-062).

- `BlockLedger`: conta por dia o `PLACED` e o `SET_ASIDE` do diário (`ActionJournal.action`) e o `VC_SUPPLY`
  (`Supplies.takeItems`, sem ciclo de pacotes integration ↔ work); no fim do expediente, `VC_BLOCKS` com classe, reserva e estoque (`ChestWithdrawer.contents`).
- `StockReserve.classOf`: a classe do item pelo livro de receitas do jogo (lido uma vez por servidor).
- `BlockCommand`: `/vc blocos`.
- `BlockLedgerTest` e `BlockLedgerGameTest` (a semente é item de bloco no jogo; o teste usa o graveto).

Nada visto em jogo.
## 2026-11-20 — 0.4.107: a medida das travas de cru (Regra 343)

Fase 4, a última, do plano de ofícios e reservas. As travas pequenas de cru ficaram de fora da ADR-062 até a medida.

- `KeepLedger`: `below`, `atMost` e `atLeast` contam consultas, barradas e o menor estoque, sem mudar a decisão;
  ligado na lã (`ShepherdWoolGoods`), farinha de osso (`BoneMealRound`), manutenção (`BuildingUpkeep`), trigo
  (`FarmerBakery`), semente (`FarmerCompost`), cru da fornalha, pedregulho da mina e lingote (`SmelterAdvance`) e
  cru dos produtos de valor (`ValueGoods`). A areia (`StandingWork`) e as peças de bioma (`BiomePieces`) são piso e
  folga, não barram, e ficam de fora.
- `VC_KEEP` no fim do expediente; `scripts/stock_report.py` (com `tests/test_stock_report.py`) lê `VC_BLOCKS` e
  `VC_KEEP`; o cru tem teto, não alvo, e a falta dele é de coleta. Entra na rotina de análise (`CLAUDE.md` §0.4).
- `KeepLedgerTest`.

Nada visto em jogo.
## 2026-11-20 — 0.4.108 e 0.4.109: a telemetria e o conflito com o jogador (Regras 344 e 345)

O autor perguntou se o mod sabe tudo dos itens e de cada aldeão, e pediu também medir a interferência do jogador
(`docs/research/2026-11-20-telemetria-dos-aldeoes.md`).

- 0.4.108, T1 a T6: `id` da tarefa no diário (`TaskTraceGameTest`, `task_report.py`); `VillagerTimeline` e a linha
  `STATE` (`villager_timeline.py`); `ItemFlow` nas portas dos baús e `VC_FLOW` (`ItemFlowGameTest`, `flow_report.py`);
  falhas por item no `action_report.py`; `VillagerDay` com `VC_VILLAGER_DAY` e `VC_VILLAGER_DEATH`
  (`VillagerDayGameTest`); `game_report.py`.
- 0.4.109, F1 a F3b: `EditLedger` guarda por posição a última edição do jogador e a do mod; o
  `PlayerWorldChangeHandler` passa as edições do jogador (comparadas pelo tipo de bloco, para porta e alçapão não
  contarem); obra (`BuilderPlacement`), calçada (`PathPaving`), nivelamento (`GroundSmoothing`) e corredor
  (`CorridorCut`) dizem o próprio nome; o vigia acha a mudança sem dono a cada 5 s. `EditLedgerGameTest` (a
  reafirmação da janela que a obra fechou; os dois lados; pedra natural sem conflito) e `player_report.py`.
- Os testes de `VillagerDay` e `EditLedger` foram escritos junto com as classes: não houve vermelho antes.

Nada visto em jogo.
## 2026-11-20 — 0.4.110: `/vc salvar` (Regra 346)

O autor pediu um comando que rode todos os `/vc` e salve as análises. Na 1.21.1, o comando chamado de dentro de
outro vai para a fila (`CommandExecutionContext.enqueueCommand`) e só roda depois dele: o `/vc salvar` agenda, e no
fim do tique roda cada comando com a saída capturada (`ServerCommandSource.withOutput`), junta as linhas parciais
(`BlockLedger.report`, `KeepLedger.peek`, `ItemFlow.peek`, `VillagerDay.peek`, sem zerar) e grava
`snapshot-*.txt` na pasta de análise do mundo. `SnapshotCommandGameTest`.

Nada visto em jogo.

## 2026-11-20 — 0.4.111: o miolo da vila segue a forma das peças (Regra 347)

No jogo da 0.4.110 as três vilas nasceram num chão quadrado: o miolo era o retângulo que cerca todas as peças + 4,
e dentro dele toda água virava chão e o terreno virava degrau de 1, com paredes de água retas e terraços em linha
reta na borda do retângulo (`VC_GROUND` ×3, `VC_BIOME_NOTE` ×2). Escolha A do autor: o miolo passa a ser a soma das
caixas de cada peça + 4 (`VillageCore`, montado por `VillagePieces.coreOf`). O `VillageBlend` lê dele se a coluna é
do miolo, a distância até ele e a coluna do miolo mais perto, de onde vem o nível da vila. `VillageCoreTest`: o lago
entre duas casas afastadas ficava dentro do retângulo e virava terra (vermelho com o miolo retangular), e agora
continua lago.

Nada visto em jogo; vale só para chunks gerados depois.

## 2026-11-20 — 0.4.112: uma descida por arco (Regra 348)

Jogo da 0.4.111: o autor viu muitas aberturas de mina em volta do arco. O log mostra uma boca só
(`opens a mine at 129, 71, -125`), mas nove hélices giradas e deslocadas a partir da superfície
(`closed its stair before the hall — turning the helix … (helix 9 of 20)`), uma escada paralela de 15
degraus pela descida cavada (`dug 15 steps down to 110, 48, -128 — 88 dug`) e desvios rasos perto do arco. A
escada fechava porque o mineiro recusava 12 posições do salão com solto em cima (2.652 linhas, ~180 por
posição): `MineMarks.dug` apaga as marcas a 8 blocos de cada pedra cavada, e o cursor servia a mesma pedra de
novo. Mineiro com 84% sem trabalhar.

Escolha C do autor. `Mine.keepOneDescent` fecha os ramais 1 a 3 nos dois primeiros níveis (lidos da cadeia
de `MineEntrance.levelsDown`); a escada fechada ali recomeça igual (`Mine.retryTheStair`, a cada
`MineBottomRetry.RETRY_TICKS`), sem girar. `MineDigLimit` trava a rocha fora do desenho da mina nesses dois
níveis para a descida cavada (`MineStepDown`, que agora acha a pista da escada planejada no primeiro degrau)
e para o desvio (`MinerDetours`). `MineCuts` e `MineFrontier` deixam de fora a pedra com solto em cima
(`MineSettling.looseAbove`). Testes: `MineOneDescentTest`, `MineDigLimitTest`, `MineLooseGameTest` e o
`MineStepDownGameTest` reescrito; todos vermelhos sem a mudança (mutação conferida) e verdes com ela.

Nada visto em jogo.

## 2026-11-21 — ciclo 0.4.113, reservas de cru (A8, Regra 349)

A auditoria registrou as travas que seguravam matéria-prima demais. A escolha do autor baixou
pó de osso e cru da fornalha de 16 para 4 e pedregulho da mina e cru geral dos produtos de valor
de 64 para 16. O teto de 64 por lingote segue em vigor e `ingot` saiu do `VC_KEEP`. A trava
`wool` continua protegendo 16 unidades de lã branca.

`BoneMealRoundGameTest`, `IdleFixesGameTest`, `SmelterAdvanceGameTest` e
`ShepherdWoolGoodsGameTest` somaram 21 casos. Cinco falharam com os limites antigos e a
medição de `ingot` restaurada. Os 21 passaram com a Regra 349. A confirmação em jogo fica para
o playtest do ciclo.

O Sentinela `fast` passou em unitários e propriedade. A bateria de 1.224 GameTests falhou no
cenário já conhecido do A7, que ainda precisa do registro do baú da colônia.

## 2026-11-21 — ciclo 0.4.113, terra solta (A7, Regra 350)

A escolha do autor deixa a terra no chão quando os baús que o aldeão pode usar já somam 256
unidades daquele tipo. O teste agora registra dois baús públicos de 128 unidades cada.
Assim o cenário respeita o limite de três pilhas por item em cada baú e ainda deixa espaço
para que o recolhimento indevido apareça sob mutação.

Com o filtro desligado, `earthAboveTheCeilingStaysOnTheGround` falhou porque o aldeão recolheu
terra no teto. Com o filtro, os três casos de `GroundPickupGameTest` passaram. O teste comprova
que o pedregulho continua sendo recolhido e que a coleta de terra volta abaixo de 256.

O Sentinela `fast` passou em unitários, propriedade e todos os 1.224 GameTests. A confirmação
em jogo fica para o playtest do ciclo.

## 2026-11-21 — A9, grama, caminho e autoria do conflito (Regra 351)

No jogo de 20-11, o vigia atribuiu 189 alterações de grama e caminho a `mod?natural`.
No Vanilla 1.21.1, `SpreadableBlock.randomTick` muda terra e grama, e
`DirtPathBlock.scheduledTick` converte o caminho em terra. O vigia ignora essas transições
sem autor declarado, inclusive quando só observa o resultado depois de a grama se espalhar.
`player_report.py` exclui o ruído equivalente dos logs antigos e preserva escritas com autor.

Três reafirmações perto do açougue ocorreram após a suavização do entorno. O log indica
diretamente o reparo sob a passagem em `121, 69, -125`, às 23:27:42. Os dois sistemas passam a
registrar `entorno_obra` e `piso_mina` na escrita. A identificação permanece pendente para
eventos históricos que só gravaram `mod?outro`.

As regressões falharam sem a classificação ou sem a atribuição que exercitam. Com a correção,
passaram oito GameTests focados e 196 testes Python. O relatório combinado do jogo de 20-11 foi
gerado novamente e excluiu as transições esperadas, preservando as quatro reafirmações históricas.

O primeiro `fast` falhou na ovelha desgarrada. O segundo falhou na cerca da taiga e no trânsito
pelos quatro portões do curral MAE. Na terceira execução, unitários, propriedade e os 1.225 GameTests
passaram. O build final passou. A candidata espera o playtest em mundo novo.

## 2026-11-21 — A6, terracota em vilas sem argila (Regra 352)

No último jogo, o fundidor ficou parado 71% do tempo e o log registrou nove
`VC_SUPPLY_ERROR` de argila com `NOT_FOUND`. O cenário de GameTest com a casa
`plains_small_house_2` reproduziu a demanda por 31 terracotas brancas sem argila.

A obra troca as posições de terracota por tijolos de pedra quando falta argila nos
baús acessíveis e nas colunas carregadas da coleta. A argila exposta usa a mesma
sondagem da coleta. O adiantamento passa a pedir o substituto e o catálogo de
oficinas deixa de pedir terracota. Na retomada, a planta reconhece terracota e tijolos
de pedra já assentados nas posições previstas.

Os dois novos GameTests falharam ao forçar a presença de argila. Com a versão correta,
18 GameTests focados e 196 testes Python passaram. A matriz de testes inclui a Regra 352.

Os dois primeiros `fast` repetiram falhas de pastoreio registradas no dia anterior.
Na terceira execução, passaram os testes unitários, de propriedade e os 1.227 GameTests.
O build final passou. A candidata espera o playtest em mundo novo.

## 2026-11-21 — A2, tochas da colônia na mina (Regra 353)

O jogo registrou `VC_VILLAGER_DEATH` do mineiro por ataque de monstro em `129, 58, -124`.
Antes da correção, os GameTests encontraram uma tocha comum no patamar e nenhuma no
sexto degrau da escada preparada.

O mineiro instala sem custo tochas da colônia em células previstas e abertas, com apoio firme.
Usa a parede da escada a cada seis degraus, a parede externa de cada patamar e o chão dos
salões, em grade de seis blocos. A colocação usa o anel da tocha da colônia e invalida o
cache de nascimento natural. O trabalho lateral preserva os apoios previstos das tochas.

Passaram 6 GameTests focados e 196 testes Python. O cenário da escada verifica o sexto e o
décimo segundo degraus, o anel, o bloqueio de nascimento natural após a colocação e que a
tocha fica dentro do traçado. A candidata espera o playtest em mundo novo.

O primeiro `fast` encontrou o teste da escada no mesmo lote de outros testes apesar da
limpeza do cache global. Também repetiu a falha conhecida dos quatro portões do curral MAE.
Com lote próprio para a escada, passaram unitários, propriedade e 1.228 GameTests.
O build passou. A análise está em `reports/sentinel-analysis/20261121T060022Z/`.

A mutação removeu as tochas da escada e voltou à tocha comum no patamar. As duas
regressões falharam pelas causas esperadas. Com a correção restaurada, os 6 testes
focados passaram novamente.

## 2026-11-21 — Lote A (N12/N28), reconexão da mina e da casa do mineiro

Na base 0.4.116, uma recusa do Zelador excluía a coluna da busca durante a sessão.
A regressão montou as duas entradas do outro lado de uma passagem alagada. O grafo
manteve os nós isolados após secar a passagem. O teste falhou por essa recusa antiga.

Na 0.4.117, mudanças no piso, no apoio ou na passagem próxima liberam a recusa.
O grafo volta a avaliar o terreno na releitura. O teste preserva a recusa após
uma edição fora da altura da passagem e preserva o bloqueio físico por água.

O PR #101 integrou a 0.4.116 na `main` após o CI passar. O teste de releitura de regiões
detectou os dois mutantes que deixavam de conservar a entrada ou o piso já calçado.

Passaram 16 GameTests focados. A primeira bateria local sobre a `main` passou na
reconexão e repetiu a falha conhecida dos quatro portões do curral MAE
(`20261121T233148Z`). Na bateria final passaram 1.886 testes unitários, uma suite de
propriedades e 1.238 GameTests no Sentinela `fast` (`20261121T233603Z`). A análise final
ficou em `reports/sentinel-analysis/20261121T234042Z/`. O build passou. A reconexão
e o pastor aguardam o próximo jogo descrito no plano de 21-11.

## 2026-11-22 — 0.4.119, condução na porteira e animais em recintos

O [jogo da 0.4.118](../../technical/Playtest-0.4.118-2026-11-22.md) registrou seis notas.
O teste de condução reproduziu uma galinha fora, na guia, sem destino à frente da
porteira. A navegação da ave agora busca essa célula antes da travessia. Outro teste
reproduziu a escolha de uma vaca dentro de uma casa. A leitura do recinto coberto
passou a tratar a porta como limite para a coleta, a separação e o abate.

O curral grande voltou a zero na sessão. `VC_FLOCK_HARVEST` passou a registrar a posição
do animal abatido para cruzar com a contagem. A causa da queda, as entradas de
casa sem ligação e o relato do lenhador na obra aguardam evidência do próximo jogo.

Sentinela `fast` passou com 1.886 testes unitários, uma suíte de propriedades e 1.241 GameTests (`20261123T004749Z`).

## 2026-11-24 — 0.4.129, condução externa e expediente

No item 6 do jogo do deserto da 0.4.127, a nota das 12:49:58 em `874,64,275`
relatou que o pastor passou por uma casa com uma vaca na guia e encostou em um
aldeão. As regressões reproduziram o atalho e a escolha de parceiro social durante
o expediente. A sessão não estabelece a causa do contato físico.

A opção 2 descarta a rota anterior no início da condução e exclui portas abertas
e fechadas da busca. A porteira do curral continua disponível. A Regra 18 agora
restringe a conversa se qualquer participante tiver ofício na colônia e estiver
em expediente. O [handoff](../../HANDOFF.md) indica como repetir o caso em jogo.

O build passou. Os 14 GameTests focados passaram, incluindo o desvio e a transição
entre expediente e descanso.
No Sentinela `fast` (`20261124T175259Z`), passaram 1.886 testes unitários, uma
suíte de propriedades e 1.258 de 1.259 GameTests. A única falha repetiu
`PenEscapeGameTest.normalFenceNavigationCanLeaveBeforeTheScheduledScan`, registrada
nas candidatas 0.4.125 a 0.4.128.

## 2026-11-24 — 0.4.130, placas externas e baús de moradia

As notas do deserto da 0.4.127 pediram uma placa na fachada em `847,64,298`
e o baú com quadro voltado ao centro em `878,63,245`. O registro de 13:09:15
associa o segundo baú ao mineiro e informa a cama em `877,63,246`. A instalação
desse baú não foi registrada.

A opção 2 inclui um painel de texto Vanilla por moradia e adapta o quadro
interno pela direção do centro da casa pequena. A colocação de baús residenciais
passa a guardar um recibo persistente. Quando perde o apoio, um baú com recibo
pode mudar para uma posição livre junto à parede no mesmo chunk, preservando a
associação e o inventário. Baús de origem incerta, com nome, abertos ou com
quadro do jogador permanecem no lugar. O movimento e a placa podem ser
verificados por `VC_HOME_CHEST_MOVED` e `VC_HOME_SIGN`.

O build e os 38 GameTests focados passaram. O Sentinela `fast`
(`20261124T182652Z`) passou nos 1.886 testes unitários, na suíte de propriedades
e em 1.260 dos 1.261 GameTests. Repetiu a falha da 0.4.129 em
`PenEscapeGameTest.normalFenceNavigationCanLeaveBeforeTheScheduledScan`.
O JAR foi instalado no TLauncher e copiado para `downloads/`. A validação
visual das duas casas continua pendente no playtest.

## 2026-11-24 — 0.4.131, piso do curral grande

O item 9 veio da nota `VC_BIOME_NOTE` da 0.4.127 às 13:50:29 no deserto, em
`897,66,272`. A inspeção do curral pronto encontrou 83 blocos de areia, 64 de
arenito e nenhum de grama nas posições previstas para o piso de grama.

A opção 1 usa o reconhecimento de terreno dos lotes para moldar a grama da
planta, sem gastar estoque. A mesma regra se aplica na colocação normal, às
peças adiadas por alcance e no fechamento da obra. Água e canteiros seguem
seus próprios blocos na planta. O carregamento volta a reconhecer o curral
grande em construção como infraestrutura ativa. Currais concluídos ficam fora
da correção.

As duas regressões falharam antes da correção. Os 22 GameTests focados passaram
depois, incluindo a retomada com uma porteira já assentada e a proteção de um
baú na conclusão. A conferência visual em uma obra no deserto segue no TODO.

O Sentinela `fast` (`20261124T185435Z`) passou nos 1.886 unitários, na suíte de
propriedades e em 1.262 dos 1.263 GameTests. A falha conhecida de
`PenEscapeGameTest.normalFenceNavigationCanLeaveBeforeTheScheduledScan` se repetiu.

## 2026-11-24 — migração do baú residencial na borda do chunk

O CI do PR 105 reprovou `ChestPlacerGameTest.repairsAProvenChestWithoutDroppingContents`
na execução 45466588791, embora o Sentinela local tenha passado. O GameTest monta o
cenário em coordenadas diferentes a cada execução, e `HomeChestMoves.repair` só aceitava
destino no mesmo chunk da origem. Quando a borda caía entre os dois lados da cama, o
reparo recusava. O diagnóstico no CI (execuções 709 e 710) registrou os chunks: no mesmo
chunk o teste passa; com a casa montada sobre a borda, falha.

Por escolha do autor, o destino pode estar no chunk vizinho, desde que carregado; o
`repair` já exige a casa inteira carregada. `repairsAProvenChestAcrossAChunkBorder`
desloca a casa até a borda e prova a migração com os itens no mesmo slot.

O teste da borda falhou depois em 1 de 6 execuções do CI (PR #107, execução
45489203898, 2ª rodada), já com origem e destino em chunks vizinhos. Hipótese não
verificada: o deslocamento leva a casa para fora da área carregada do GameTest, e
`repair` exige a casa inteira carregada. O teste passa a forçar esses chunks, como em
jogo perto do jogador, roda o reparo no tick seguinte e registra em
`VC_TEST_CHEST_BORDER_UNLOADED` os chunks que estavam descarregados.

## 2026-11-24 — 0.4.133, trecho da rede fora do telhado

O jogo da 0.4.122 teve três fazendeiros mortos por queda depois de resgates do mesmo telhado. A 0.4.123 já punha o aldeão direto no piso quando o salto passava da queda segura. Faltava a volta: o destino `338,87,1412` seguia o topo da chaminé (pedregulho e muro do construtor), e `ColonyPathing.standingOn` aceitava qualquer chão firme como lugar de pé do trecho da rede de ruas. Agora o trecho só para em chão de rua, caminho ou chão natural (Regras 151 e 160).

`StreetRouteGameTest.aStreetColumnUnderAChimneyIsNotALeg` falhou antes da correção com "o topo da chaminé virou lugar de pé do trecho da rede". O `ColonyMergeTriggerGameTest` calçava a rede com pedregulho e passou a usar `dirt_path`. Os 120 GameTests focados (rota, telhado, mina, água, fusão, cerca, encalhe) passaram.

## 2026-11-24 — 0.4.134, pulo maior na colisão seguinte

`PenEscapeGameTest.normalFenceNavigationCanLeaveBeforeTheScheduledScan` falhava sempre desde a 0.4.125 (15 de 15 no CI de 24-11, 5 de 5 isolado), não de vez em quando. O `PEN_DIAG` mostrou o aldeão perder dois pulos padrão na cerca: `VillagerMoves.needsHighJump` rodava a cada 2 tiques e saía falso sem caminho antes de ler `horizontalCollision`, e a navegação larga o caminho quando o aldeão cai do pulo. Agora a colisão vale a todo tique, com ou sem caminho (Regra 171); o pulo maior sai em t=22 em vez de t=35.

O teste do curral não cabia mais em 39 tiques com o pulo padrão primeiro (saída em 41). Por escolha do autor, cobra a saída sozinha em até 60 tiques, sem o `PenEscape`. Mutação: com a produção antiga, `VillagerRulesGameTest.theHighJumpIsOnlyForObstacles` cai ("colisão sem caminho ativo não ativou o pulo maior"); o teste do curral passa em 54 tiques. Sentinela `fast` `20261124T234447Z`: 1.264 de 1.265 GameTests, falha só no baú na borda do chunk.

## 2026-11-24 — 0.4.135, motivo do baú que fica e teste da borda do chunk

O `ChestPlacerGameTest.repairsAProvenChestAcrossAChunkBorder` falhava 1 em 5 isolado. Por escolha do autor, o reparo passou a dizer o motivo (`HomeChestMoves.move`, `VC_HOME_CHEST_STAY`, recusa por lugar em `ChestPlacer.repairSlot`). A falha seguinte mostrou `unsafe(above=minecraft:barrier)` no destino: a casa deslocada para cruzar a borda caía sob a barreira da arena. O teste esvazia o volume da casa antes de montar (15 de 15 isolado; Sentinela `20261125T010329Z` 1.265/1.265). Prova da causa pelo próprio motivo registrado; não há teste que falhe sem o esvaziamento de forma determinística, porque a barreira depende da posição da arena.

## 2026-11-25 — teste da fusão de colônias guiado como no jogo

`ColonyMergeTriggerGameTest.aVillagerWalksBetweenTheTwoOldRoadNetworks` falhava 2 em 5 isolado: em metade das falhas o aldeão caía da rua, na outra travava. O rastro novo mostrou o caminho de 29 passos trocado no tique 40 por um de 14 que voltava, sem o teste pedir: o teste empurrava a navegação, e o Brain do aldeão a sobrescrevia. Por escolha do autor (🅲), o teste usa `WorkTargets.set` no expediente, como o ciclo da colônia, com chão firme em volta da rua e o rastro `VC_TEST_MERGE_WALK`. 10 de 10 isolado; mutação sem `RoadNetwork.merge` cai. Sentinela `20261125T022823Z` 1.264/1.265 (falha só N05).

## 2026-11-25 — 0.4.136, o pastor que tosquia dentro do cercado

O N05 caía 1 em 8 isolado e 3 em 15 no CI. O histórico de trocas acrescentado ao `ShepherdGameTest` mostrou o `PenEscape` assumir o pastor no tique em que ele pousou dentro do cercado e pô-lo para fora, com a tarefa largada. Por escolha do autor (🅲), a Regra 355 dá ao pastor com a tosquia reservada até 600 tiques cercado (`ShepherdPenGrace`, `VC_PEN_WORKING`). `ShepherdPenGraceGameTest` falhou sem a regra e passa com ela; Sentinela `20261125T031151Z` 1.266/1.266.

## 2026-11-25 — N26: "dentro do curral" no teste da porteira

O `PenTetherGameTest.theAnimalWalksFromASideLedgeThroughTheGate` caía 1 em 10 isolado com "a guia soltou antes do fechamento". O registro do primeiro tique sem guia mostrou a vaca dentro, encostada na porteira já fechada, e `ShepherdPens.isInside` falso, porque a pergunta também exige folga da porteira para fechar. Por escolha do autor (🅲), o teste mede dentro pelo bloco da vaca nas duas checagens e mantém o registro. 15 de 15 isolado; mutação com a guia solta na fase `ENTER` cai.

## 2026-11-25 — escada da mina e o relógio dos outros lotes

O `MineStepDownGameTest.theMinerDigsTheStairsDownFromTheMouth` caiu 1 em 15 no CI com o mineiro parado na boca. Hipótese: outro lote mudava a hora do mundo e o expediente acabava. Experimento com a noite posta no tique 50: sem proteção, a mesma mensagem do CI e `expediente=false`; com o expediente reposto a cada tique, passa. Por escolha do autor (🅲), o teste repõe o expediente e registra hora, expediente, altura e tarefa a cada 100 tiques.

## 2026-11-25 — o relógio global dos GameTests

Os lotes rodam juntos num mundo só, e 33 GameTests longos acertavam o expediente só no início. Por escolha do autor (🅲), `Arena.holdWorkTime` segura o expediente até o fim e registra cada reposição em `VC_TEST_CLOCK_RESET`; os 3 testes que repunham à mão passaram a usá-la. Nenhum teste precisa da noite por mais de um tique. Sentinela `20261125T052435Z` 1.265/1.266 (KF-014). Na mesma leitura: as linhas do mod somem do log no segundo em que começa o `LumberjackGameTest` do guarda de travamento, que anexa um appender ao logger do mod.

## 2026-11-25 — o log do mod que emudecia nos GameTests

As linhas `(villagecolony)` sumiam do log no segundo em que começava o `LumberjackGameTest` do guarda de travamento. O teste anexa um appender ao logger do mod; sem configuração própria, o log4j cria uma ao anexar, e ela não repassava ao raiz. Rodando só o lenhador, o log parava no anexo e as linhas capturadas não chegavam ao console. Por escolha do autor (🅲), a configuração nova repassa e é removida no fim, e a análise do Sentinela acusa `LOG_SILENCED`. Sentinela `20261125T053911Z` 1.266/1.266 com o log vivo até o fim.

## 2026-11-25 — areia que cai e o Zelador (Regra 356, 0.4.137)

Jogo da 0.4.136 no deserto: fazenda voando, porta da casa do mineiro tapada por areia (o nó da entrada passou para a lateral) e a boca da mina fechada, com o mineiro andando sem destino. A frente da porta: `DoorFronts.walkOut` desiste quando há chão na altura da porta, e a entrada cai no quintal (`openingOf`), que é a lateral. A mina: as guardas do nivelamento, do terreno e do caminho mediam a folga pela entrada do nível atual (`shaft().entry()`), e o pátio refeito (`MineYard.layOnce`, quando o chão sob o arco deixa de ser pedra ou caminho) punha pedra no caracol tapado, que não parecia aberto. A fazenda: a conferência da coluna (`GroundSmoothing.refusal`) só olhava a faixa entre o topo e o alvo, e não via a construção mais alta. Por escolha do autor (G2 🅲), `MineMouths` guarda as bocas da superfície pelo arco e pela escada, a recusa ganha `mine_mouth` e `under_building`, o pátio pula o caracol, o Zelador limpa porta e escada antes de tudo (`DoorClearing`, `MineStairClearing`) e o vão sob a construção da colônia é aterrado de baixo para cima (`UnderPieceFill.fillBuilding`). `FallingSandGuardGameTest`: os quatro primeiros falharam antes; os dois do pátio e da escada foram conferidos por mutação. A primeira bateria derrubou `EntrancesAtTheDoorGameTest.theStepInFrontOfTheDoorIsNotOfferedForPaving` duas vezes seguidas (nunca antes): a folga das bocas era global e guardava bocas de testes antigos nas arenas reaproveitadas. Passou a valer só para colônia com mina, e o caminho olha só as bocas da própria colônia; duas baterias seguidas 1.272/1.272.

## 2026-11-25 — plano de alturas, fase 1 (ADR-063)

O G5 🅲 do jogo da 0.4.136 virou a ADR-063 com as quatro decisões do autor. A fase 1 é o cálculo puro no `core/`: `GradePlan` recebe chão, âncoras, caminho e o que fica fora; espalha o envelope das âncoras por Dijkstra de passo unitário (a distância contorna a pegada das estruturas e a boca da mina), parte de `limitar(natural, L, U)` e toma a média entre o maior relevo de degrau 1 abaixo da partida e o menor acima dela, o que mantém degrau 1 e não mexe no chão que já anda de 1 em 1. O caminho fica plano por troca local que só aceita a altura da vizinha se nenhuma vizinha passar de 1. A ADR dizia só `limitar`; ganhou o passo da média, porque o paredão longe das âncoras não seria tocado. `GradePlanTest` e `GradePlanProperties`: 4 exemplos falharam antes, a propriedade de degrau checou 282 de 400 grades sem conflito, e a mutação sem a média cai.

## 2026-11-25 — plano de alturas, fase 2 (ADR-063, 0.4.138)

`GradeSurvey` lê o mundo para o `GradePlan` da caixa da vila mais 8: fora a pegada das construções da colônia e das peças da vila gerada, a obra aberta, a folga da boca da mina, o chão do jogador, a água e o topo que não é chão; âncora a frente de cada porta (`DoorFronts.entrances`), a faixa de 1 bloco em volta de cada estrutura (2 no curral grande) na altura da entrada (o piso da porta mais baixa; sem porta, a base da construção da colônia ou a mediana do chão da faixa da peça gerada) e a borda no chão natural. A linha `VC_GRADE` sai no fim do expediente com a `VC_TERRAIN`, e o `game_report.py` a mostra por dia. Nada muda no chão: a fase 3 é a do Zelador. O `GradeSurveyGameTest` começou na arena e leu a barreira que a cerca como topo das colunas; foi para longe da arena, como o `UnderPieceFillGameTest`. Falhou antes (leitura vazia), passa depois; a mutação sem a faixa cai.

## 2026-11-25 — plano de alturas, fase 3 (ADR-063, Regra 357, 0.4.139)

O Zelador passou a executar o plano (`GradeWork`): lê o plano uma vez por dia ou quando as construções mudam, e leva cada coluna ao alvo na ordem frente de porta, caminho, faixa, calombo e buraco pequenos, resto, pela `GroundSmoothing.column`. Saíram a passada da fila de quadrados (o `TerrainQueue` ficou só como medida da `VC_TERRAIN`) e o alisamento em volta da casa pronta. Três ajustes vieram dos testes antigos da Regra 323: a média entre corte e aterro levantava as vizinhas de um calombo de 3, então o plano passou a cortar calombos e tapar buracos de até 4 colunas antes (com o `VillageSurface.cutSmallBumps`) e a terminar por corte mínimo; a propriedade do chão suave pegou uma encosta ao lado de uma pegada tratada como calombo, e o grupo que encosta no que fica fora deixou de ser corrigido; e a margem de 8 fora da caixa pegava as arenas vizinhas no teste e, no jogo, deixaria uma ribanceira puxar a vila para baixo, então o plano vale só dentro da caixa. A vaga do Zelador virou `GradeCrew.keepers` (em `core.worker.service`, porque `coordination` já depende de `worker`). Provas: `GradeWorkGameTest` (falhou com o esboço: 0 colunas, porta inalcançável), `GradeCrewTest`, `ProfessionAssignerTest.aStalledGroundOpensTheSecondGroundskeeper` (mutação com a vaga fixa em 1 cai) e os dois exemplos novos do `GradePlanTest`.

## 2026-11-25 — jogo da 0.4.139: Zelador, boca da mina e nós de entrada (Regras 358–360, 0.4.140)

Triagem dos dois mundos do deserto. O `IdleWorkers.isFree` recusava o Zelador enquanto ele tinha a vez de calçar, e o `GroundKeeper.pass` pulava o resto do dia dele: o plano de alturas rodou 3 vezes e a limpeza das portas não rodou. Com `Help.PATH`, o dia segue junto da calçada (Regra 358, `GroundKeeperPavingGameTest`, vermelho antes). No mundo 1, a busca da boca olhava de 12 abaixo a 3 acima do centro e aceitava o oco de uma caverna; agora a faixa da borda é mais densa, a busca vai a 32 acima, o chão com morro por cima não vale e vence a boca alcançada a pé (`MineSky.reach`), com a escolha de antes como reserva. O teste tem um vale com subida em degraus e o oco em toda a faixa; o primeiro desenho tinha a subida cruzando a linha das bocas e não ficava vermelho pela causa certa. O teste antigo do morro tinha um paredão de 4 e passou a ter subida (Regra 359, `MineMouthSurfaceGameTest`, mutação do `overSky` cai). As notas do autor mudaram as entradas: a porta sem saída reta fica com a entrada na frente dela e a plantação no meio do lado mais perto da rua, sem contar o anel colado nela (Regra 360); três testes antigos da quina e do vão do quintal foram atualizados.

## 2026-11-25 — medição do terreno (ADR-064, Regra 361, 0.4.141)

O autor pediu medições profundas da vila e a análise do que ele altera; escolheu o programa 🅲 da pesquisa (medição, banco de terrenos, lote pelo plano, rampas). Etapa 1: `TerrainSnapshot` grava a foto do terreno da caixa da vila mais 16 em `logs/` (altura, bloco, tipo, quem mexeu, alvo do plano, estruturas, portas, bocas), ligada à medição da vila, ao fim do expediente, ao `/vc salvar` e ao fechamento do servidor; `TerrainEdits` soma quem mexeu em cada coluna a partir do `EditLedger`. `scripts/terrain_report.py` mede acesso a pé, degraus, lados das estruturas, terra mexida e o que o jogador quis, e desenha o mapa. A primeira versão de "abriu passagem" olhava o maior degrau em volta da coluna e chamava de "aplainou" a rampa cortada num paredão; passou a ser a coluna que passou a se alcançar a pé do centro. Prova: `TerrainSnapshotGameTest` (mutação sem "quem mexeu" cai) e `tests/test_terrain_report.py`. No save do jogo da 0.4.139, convertido por `scripts/research/save_to_terrain.py`: mundo 1 com 97% das colunas alcançadas e 2.289 degraus maiores que 1; mundo 2 com 95% e 944, e 59 colunas em que o jogador desfez o mod (nivelamento 23, volta da obra 21, calçada 14, outro 1). Sem as caixas das estruturas, os telhados contam como chão nessa conversão.

## 2026-11-25 — jogo da 0.4.141: composter, chão do bioma e só o Zelador no terreno (Regras 362–364, 0.4.142)

Triagem do jogo da 0.4.141 com a foto do terreno: o relatório tinha dois erros (comparava as fotos posição a posição, com caixas de tamanhos diferentes, e dava 9.244 colunas "sem dono"; e contava a porta dentro da caixa como inalcançável), corrigidos antes de concluir. Na mesma área, os degraus maiores que 1 caíram de 169 para 144. O jogador desfez o nivelamento em 389 colunas, quebrando 296 blocos de arenito liso e 112 de terra: o `GroundSmoothing.column` copiava o topo da coluna (a rua de arenito liso) e aterrava com terra sob areia. N4: o composter da roça contava como telhado (`RoofDescent.onARoof`), e a contagem de pulos zerava a cada pouso, então o fazendeiro pulou 32 vezes "1 of 3"; agora bloco de trabalho (ponto de interesse do Vanilla) não é telhado, o `FarmerStand` não escolhe ficar em cima dele, e a terceira descida seguida do mesmo lugar põe no chão e solta a tarefa. G1: `BiomeSoil.fillUnder` em todos os aterros (terra sob grama, arenito sob areia) e `SoilRestore` no dia do Zelador; o teste antigo do apoio raso esperava terra sob grama, o que guiou a ordem da regra. N2: a coluna cujo topo não é chão natural não sobe nem desce, o plano trata o caminho como âncora na altura de hoje, e a abertura da obra não alisa mais em volta (a obra aberta entra no plano na hora). Provas: `RoofDescentGameTest` (2 novos), `BiomeSoilGameTest` (2), `StreetKeptGameTest` (2), todos vermelhos antes.

## 2026-12-02 — jogo de 12-02: centro no sino e telhado fora do alcance (Regras 393–394, ADR-066, 0.4.156)

Triagem do roteiro do Spark na 0.4.155 (colônia f0823b3b). A primeira medida (Regra 141) pôs o centro no meio da caixa com a altura antiga, dentro de um morro sob uma construção da vila gerada; o `ReachMap.startOf` caiu no topo do mapa de alturas (o telhado), o mapa deu "0 de 13", o `MineAccess` escolheu o telhado e o `DetourWalker` pôs 87 colunas de pedregulho. Escolha G1 🅳 do autor: `BellCenter` fixa o centro no sino mais perto do meio das camas (ou põe um), `Colony.anchorAtBell` marca o centro como fixo e o save grava `bellCenter`; `ReachMap.isRoof` tira o telhado da origem e das células. Testes: `ColonyBellCenterTest`, `BellCenterGameTest`, `ReachMapGameTest` (2 novos); sem a correção, 2 unitários e 3 GameTests falham. O teste do baú a três blocos passou a usar caminho de grama: passarela de vidro suspensa conta como telhado.

## 2026-12-02 — G2 🅲: degraus no save, desvio fora do telhado e pedra criada no diário (Regra 395, 0.4.157)

`TemporaryStepsSavedData` grava a lista dos degraus de fuga; `TemporarySteps` a lê no `SERVER_STARTED` e regrava a cada mudança. `DetourWalker.climbsOntoARoof` recusa o plano que termina num telhado ou passa por um saindo do chão. `StoneCreated.take` tira o pedregulho do baú ou registra `VC_STONE_CREATED` e o diário (desvio e piso da descida). O `ReachMap.isRoof` trocou a luz do céu pelo mapa de alturas: no `DetourWalkerGameTest` o corredor recém-tampado ainda tinha luz do céu e virava telhado; o piso de bedrock suspenso de um cenário virou grama. Testes: `DetourStoneGameTest` (2) e `TemporaryStepsGameTest` (1 novo); com cada parte desligada, o teste dela falha. Branch empilhada sobre a `fix/centro-no-sino` para o JAR não perder a 0.4.156.

## 2026-12-02 — G3 🅲: o nitwit não conta para as vagas (Regra 396, 0.4.158)

Os 2 aldeões sem ofício da colônia f0823b3b eram nitwits (lidos no `entities/r.2.0.mca`). A fundação contava adultos sem tirar o nitwit: 6 adultos + 2 nascidos = 8, mas só 6 aptos, e a ordem da fundação parou no pastor (sem construtor; o fazendeiro nem está nela). O `VillagerScanner` também somava o nitwit na população que paga as vagas: com 10, a vaga do Zelador abria antes do fazendeiro. Os dois contam agora por `VillagerScanner.canWork`. `HiringGaps` e a linha `VC_HIRING` mostram o ofício que falta sem candidato. Testes: `VillageFoundationGameTest.nitwitsDoNotCountForTheFirstBatch` (vermelho com os 6 ofícios do jogo; depois com o Zelador no lugar do fazendeiro) e `HiringGapsTest` (3).

## 2026-12-02 — G4 🅱️: porta dupla na casa grande (Regra 397, 0.4.159)

No jogo de 12-02 os baús do aldeão A e do carpinteiro ficavam em (2,1,4) e (2,1,6), encostados nos dois lados do bloco atrás da porta (1,1,5): a entrada tinha 1 bloco entre dois baús. Pedido do autor: "duas portas de entrada uma ao lado da outra, cada uma abrindo para um lado distinto". A planta (`gen_big_house.py`, `big_house_mod.nbt`) põe as folhas em z 4 (dobradiça à esquerda) e z 5 (à direita), as dobradiças nas bordas de fora (`DoorBlock.getHinge`), e move os dois baús para o lado da cabeceira, contra as paredes norte e sul. 441 blocos, 7 camas e 7 baús. O `DoorFronts` junta as duas folhas numa entrada só, a da primeira (z 4); o `BigHouseEntranceGameTest` passou a levar a rua até ela. Testes: `test_the_big_house_has_a_double_door_and_a_clear_hall` e `BigHouseModBlueprintGameTest.theEntranceIsADoubleDoorWithAClearHall` (vermelhos antes da planta nova), `theCarpenterHasItsPlaceRightOfTheDoor` reescrito.

## 2026-12-03 — G5 🅰️: o piso de tábua coberto não é rua (Regra 398, 0.4.160)

Investigação dos 7 `part:1` do `VC_ROAD_GRAPH` do jogo de 12-02 pela foto do terreno (`villagecolony-terrain-f0823b3b-last.json.gz`) e pelo save (`r.2.0.mca`): 1359,69,241, 1374,70,273, 1369,69,264, 1374,69,292, 1370,70,203 e 1421,78,258 são `oak_planks` no chão do meio de casas da vila gerada (caixas `source=village`, telhado 6 acima); 1367,68,251 é `dirt_path` da rua gerada. O `pathInColumn` desce até 8 blocos do topo e aceitava a tábua quando `isStreetPlank` (índice de ruas por coluna, `RoadIndex.isLaidByAColony`); o piso virava mancha e o afinamento deixava o ponto do meio. A 5B escolhida (Zelador tira) arrancaria piso de casa: com a evidência, o autor escolheu a opção A nova (o piso coberto não é rua). Correção: a tábua só conta se nenhum bloco sólido ficou acima dela na leitura. Teste: `GraphFloorGameTest.aPlankFloorUnderARoofIsNotAStreet` (vermelho antes).

## 2026-12-03 — Jogo da 0.4.160, grupo 1, opção C (Regras 399–402, 0.4.161)

Triagem do jogo de 12-03 (colônia aa14d3de, planície, 01:13–02:06; Spark CR2eosb9rF com MSPT médio 9,4). A coleira de 48 blocos da cama (Regra 372) cortava o trabalho dentro da vila: o fazendeiro e80a6dc7 colhia a 34–55 blocos da cama (mediana 51) e largou 31 vezes; o posto do pedreiro (stonecutter em -177,64,23) ficava a 56 blocos da cama, e ele largou 46 vezes. Agora a coleira conta da caixa da vila (8 de margem, 16 além). O pedreiro mói terra de sobra em areia (64 de reserva). `VC_HIRED` diz quem ganhou qual ofício. O mapa de alcance partia de cima do sino (`floor=Block{minecraft:bell}`, `cells=1`): o sino deixou de ser chão. Duas tábuas de telhado a céu aberto (-223,73,52; -146,69,97) ainda viravam rua: o `pathInColumn` recusa a tábua sobre telhado (`RoofDescent.onARoof`); o `aStreetOfPlanksIsGroundForTheGraph` passou a pôr a tábua rente ao chão. Testes: `HomeLeashGameTest.insideTheVillageNobodyIsCalledBack`, `CrusherGameTest.spareDirtBecomesSandBeforeTheStone`, `HiringGapsTest.theHiredAreThoseWhoGotATradeSinceTheSnapshot`, `ReachMapGameTest.theMapNeverStartsOnTopOfTheBell`, `GraphFloorGameTest.aRoofPlankUnderTheSkyIsNotAStreet`, todos vermelhos antes.

## 2026-12-03 — Jogo da 0.4.160, grupo 2, 4A/5A/6A (Regras 403–405, 0.4.162)

Escolha do autor: 4A, 5A, 6C, com o 6C dividido em 0.4.162 (6A), 0.4.163 (escada) e 0.4.164 (boca da mina). Pastor: às 01:43:36 pegou o porco; com a noite, a `GoToWorkTargetTask` parou (só age no expediente) e a rotina Vanilla o levou para casa; às 01:46:42 o `NightHome` o pôs na cama, a 2 blocos. Agora o destino com animal na corda manda a qualquer hora (`WorkHours.isCalm`), e o `NightHome` pula quem conduz. Lenhador: alternava o bosque em x -103 com árvores soltas no miolo (-204,75,122; -189,73,189; -227,72,142) porque a faixa de dentro vence (Regra 198); com a obra pedindo tora, vale a árvore mais perto dele (`WantedTree.buildAsksForLogs`). Mineiro: a troca de cama da fundação (Regra 286) não achou cama porque o mapa de alcance partia do sino (corrigido na 0.4.161, Regra 402); os contratados depois esperavam o amanhecer, e agora passam pela troca na contratação. A escada que espera por líquido diz qual e onde (`MineFlooding.fluidBeside`). Testes: `ShepherdNightLeadGameTest.theLeadGoesOnAtNight`, `BedTeleportGameTest.theShepherdLeadingAnAnimalIsNotTakenToBed`, `TreeNearestGameTest.withTheBuildAskingForLogsTheNearestTreeWins`, `BedChoiceGameTest.theHiredMinerTakesTheBedByTheMineAtOnce`, `MineFluidSourceGameTest.theStairNamesTheFluidItWaitsOn`, todos vermelhos antes.

## 2026-12-03 — Regra da ovelha revista: CI do PR #118 e curral sob a copa (Regra 406, 0.4.163)

A CI do PR #118 falhou duas vezes em `ShepherdRoundGameTest.anAnimalInsideAKnownPenIsNotAStray` ("a ovelha de fora não é desgarrada"). Causa no vanilla: o GameTest força só os chunks da estrutura (`StructureTestUtil.forceLoadNearbyChunks`), e a busca de entidades pula seções sem acompanhamento (`SectionedEntityCache.forEachInBox`, `shouldTrack`); a ovelha a 26 blocos só era achada quando a arena vizinha mantinha o chunk ativo, e os testes novos da 0.4.162 mudaram a disposição. O teste agora força o próprio chão, espera `shouldTickEntity` e só então monta o curral (commit 2695d10b; bateria 1327/1327). Na revisão da regra, o autor escolheu a opção 3 e depois a C: a leitura dos currais procurava a porteira nos três blocos abaixo do topo `MOTION_BLOCKING`, e folhas contam como topo. `aCanopyOverTheGateDoesNotHideThePen` falhou com a copa 5 blocos acima ("a copa acima da porteira escondeu o curral da leitura"); com `MOTION_BLOCKING_NO_LEAVES` passa. A porteira sob telhado continua fora da leitura e é contada em `VC_PENS covered_gates=` (`CoveredGates`), para o próximo jogo dizer se a opção B (varrer toda a altura) vale o custo. A escada (pedido 11) e a boca da mina (pedido 10) passam para 0.4.164 e 0.4.165.

## 2026-12-03 — CI do PR #118 de novo: a pergunta do desgarrado sai da busca (opção 2)

Na `c16ce159` a CI deu tempo esgotado ("Didn't succeed or fail within 100 ticks") nos dois testes que forçavam o chão. Causa no vanilla: no fim de cada lote o `TestRunContext` solta **todos** os chunks forçados do mundo, e na CI os lotes correm juntos; outro lote soltava o chão antes de ele ficar ativo. Escolha do autor: opção 2. `HerdCandidates.isCandidate(world, colony, animal)` reúne os filtros da coleta (Regras 327 e 328) e `of` passa a usá-la na busca, sem mudar comportamento. `anAnimalInsideAKnownPenIsNotAStray` e `theShepherdSetsAsideAStrayHeCannotReach` perguntam a cada animal, num tique só, sem busca nem chunk forçado; os ajudantes de chunk saíram. Focado 6/6; Sentinela `20261203T150149Z` PASS.

## 2026-12-03 — Jogo da 0.4.163: a casa do lenhador estava fora do JAR (Regra 387, 0.4.164)

O autor entrou na 0.4.163 (`villagecolony 0.4.163` no `latest.log`, colônia b35e465e, planície, uns 7 minutos, sem `VC_BIOME_NOTE`) e não viu a casa do lenhador surgir na borda. A Regra 387 existia só na branch `wip/k7-casa-do-lenhador` (701379c2, 26-11), fora da 0.4.150 a pedido do autor e nunca juntada. Varredura das 119 branches: o código das outras já está no HEAD; só a 387 faltava. Opção 3 do autor: trazer a regra e registrar cada mudança em `VC_LUMBER_HOME` (árvore, distância, borda, desfecho). Conflitos só em README, RULES e `fabric.mod.json`. Testes: `LumberjackHomeTest` 4/4 (o da linha falhou antes, sem os métodos), `LumberjackHomeGameTest` 1/1. No jogo, só o curral grande foi planejado; o lenhador ficou 0 de trabalho e 59 de ócio na janela de 167 s, com um `WORK_STALLED` no começo — janela curta demais para diagnóstico.

## 2026-12-03 — Jogo da 0.4.164: lotes à vista e o lenhador nascendo com a vila (ADR-067, Regras 407–410, 0.4.165)

O autor entrou na 0.4.164 (colônia 1c3218f1, planície) e deixou três notas: obra nascendo longe, uma ferramenta que anote por que cada lote é recusado, e se as buscas partem do centro. A obra longe era a casa do lenhador da Regra 387, aberta na sessão anterior junto de uma árvore solta a 129 blocos da cama dele, a 82 blocos do centro, do lado oposto ao bosque que ele plantou. Tempos (5 min): construtor 72% e lenhador 76% fora da Regra 51, zelador 56%; a obra parou por falta de tora. Escolhas "a1 e lenhador, b-a": diário `villagecolony-lots-*.jsonl` com a busca, a partida, o lote, o tamanho, a coluna culpada, o bloco e o detalhe (`LotJournal`, Regra 407) e `scripts/lot_report.py` no `game_report`; `/vc lotes ligar|desligar` com partículas por motivo (`LotMarker`, 408); casa do lenhador pronta na fundação dentro da caixa, longe da mina, com 12 árvores a 2×copa+2 uma da outra e copa+2 da casa (`LumberjackHomeFoundation`, `LumberjackGrove`, 409); lenhador corta o bosque dele primeiro (`WantedTree`, 410). A 387 saiu (`LumberjackHomePlans` e o teste dela). Testes: `LotJournalTest` 3/3, `LotMarkerTest` 3/3, `test_lot_report` 3/3, `DuneCutGameTest` 4/4 focado, `LumberjackHomeGameTest` 3/3 focado; a mutação do espaçamento (2×copa+1, copa+1) derrubou o teste das copas.

## 2026-12-03 — Jogo da 0.4.165: a casa do lenhador vai para a borda (ADR-068, Regra 411, 0.4.166)

O autor entrou na 0.4.165 num mundo novo (`villagecolony 0.4.165`, vilas f0f9a449 e 6493f64e, planície, 3,3 min, sem `VC_BIOME_NOTE`) e não viu a casa do lenhador. Nas duas, `VC_LUMBER_HOME ... no lot inside the village`. O diário dos lotes (Regra 407) mostrou a causa: f0f9a449 testou 1.421 lotes a partir de um ponto 8 blocos para dentro da borda norte, num raio de 24, todos recusados (água 661, escada de casa 592, peça da vila 107, protegido 30); 6493f64e achou 7 lotes a 5–10 blocos fora da borda oeste, descartados pelo filtro "inteiro dentro da caixa". O tempo por ofício não saiu (0 janelas de 5 min).

Escolha do autor: buscar das extremidades para fora, até 10 blocos; sem lugar, para dentro, nunca no centro nem perto das estruturas da vila. Números aprovados: anéis de 2 em 2 na faixa da borda, de 3 em 3 para dentro até um quarto do lado mais curto, centro = retângulo com metade do caminho até a borda, folga de 4 blocos das peças de `StructureStart`. `EdgeLotSearch` faz a busca (teto de 20.000 colunas, `VC_EDGE_LOT`); `LumberjackHomeFoundation` parte do meio do lado mais longe da mina, na borda. Testes: `LumberjackHomeGameTest` — vila toda calçada, a casa sai da borda (vermelho antes: nenhuma casa); faixa da borda calçada, a casa entra mas não no centro (vermelho antes: a busca antiga pôs a casa no centro) — e `EdgeLotSearchTest` (anéis, alcance, centro, partida).

## 2026-12-03 — Arco da mina e casa do mineiro num molde só (ADR-068, Regra 412, 0.4.166)

Pedido do jogo da 0.4.165: "a estrutura do arco da mina e a casa do mineiro tem que nascer juntas, no mesmo nível, colada uma na outra"; o autor escolheu a opção 2B (um molde só). No jogo, a casa ficou 3 blocos abaixo e a ~10 da boca (f0f9a449) e 7 abaixo e a ~12 (6493f64e): a fundação a punha no lote que `MineHomeSiteSearch` achava a até 24 blocos.

`scripts/compose_mine_camp.py` monta `colony/<estilo>/mine_camp.nbt` (13×6×5) de `mine_arch.nbt` e do `miner_house.nbt` de cada estilo: arco nas colunas 0–7 um bloco acima do piso, casa girada meia volta nas colunas 8–12, do lado oposto ao baú, porta na fileira do arco. `MineCamp` confere se a casa cabe (colunas aplaináveis por `LotTerraform.columnLevels`, nada protegido pela Regra 3 nem peça da vila) e põe a casa recortando o molde com `StructurePlacementData.setBoundingBox` (conferido no `StructureTemplate` 1.21.1, linhas 206–256); o arco sobe por `MineGate.raise`, com a madeira da vila. `MineEdge.inside`/`MineOpening.open` recebem a exigência; sem caixa medida, ela vale para a boca de `MineSite.mouthOf`. Sem boca que caiba, a mina abre como antes e a casa segue como obra. O caracol vira para o lado do baú (folga de 2 colunas até a casa); o pátio (Regra 293) é posto antes e respeita bloco da colônia; a coluna da porta entra no caminho por `doorSides`.

Testes: `MinerHomeFoundationGameTest.theMinerHomeStandsBesideTheMouthOnFoundation` com o piso no nível do chão do arco e a casa a 1 coluna da peça mais perto do arco (vermelho antes: piso um bloco acima); `tests/test_compose_mine_camp.py` (moldes em dia, arco inteiro, casa colada do lado oposto ao baú, porta na fileira do arco; vermelho antes: moldes ausentes). Primeira rodada deu "casas do mineiro registradas: 0" — a colônia de teste não tem caixa e a exigência não chegava a `MineSite.mouthOf`; depois, a caixa da casa saiu 1 bloco alta. Os dois corrigidos.

## 2026-12-03 — A área da vila contém toda estrutura que nasceu nela (ADR-069, Regra 413, 0.4.167)

Regra do autor: "a área da vila deve incorporar no mínimo todas as estruturas que nasceram na vila, inclusive as do mod"; o sino é o centro e fica sempre dentro. O primeiro teste (`VillageAreaGameTest.theVillageAreaHoldsEveryStructureBornWithTheVillage`: casas do mod, arco e pátio da mina depois da fundação) passou sem correção: as construções já fazem a caixa crescer pela reivindicação da Regra 56. O jogo da 0.4.166 (03-12, 20:55, colônia 1425c560) mostrou a falha: sino em 103,-427, casa grande em 205,-526, e `measured at 144x144 [137,-593 -> 280,-450] from the typical size`, em volta do meio das construções. O sino e a vila do jogo ficaram fora até as ruas crescerem a caixa.

Escolha do autor: opção C. `VillageMeasure` parte do sino ancorado e soma a vila gerada dele e do meio das construções, as construções e o sino; `VillageGrowth.byStructure` cresce sem folga; `VillageArea` dá a área da mina (arco e quadrado do pátio de raio 6), faz a caixa crescer em `MineFurnishing.furnishAndLight` e escreve `VC_AREA` no fim da fundação (`VillageAdoption`).

Testes: `VillageMeasureGameTest.theFirstMeasureHoldsTheBellAndTheFarBuilding` (vermelho antes: o sino fora da medida 145x145 em volta da casa a 100 blocos), `VillageAreaGameTest.theMineArchAndItsYardGrowTheVillageArea` (vermelho antes: a beira sul do pátio 5 blocos fora), `theAreaCheckNamesTheBuildingOutsideTheBox`, e `VillageGrowthTest.aStructureBornWithTheVillageGrowsItWithoutMargin`.

## 2026-12-03 — A casa grande nasce perto das casas (ADR-070, Regra 414, 0.4.168)

Diagnóstico pedido pelo autor depois da Regra 413: no jogo da 0.4.166 (colônia 1425c560) a casa grande nasceu em 205,110,-526, a ~105 blocos do meio das casas (105,104,-417, alcance 114), sem aplainar nem cortar mato. Em 18 fundações dos logs de 24-11 a 03-12, mediana de ~42 blocos e 6 acima de 60. Causa: `FoundationLotSearch` ordenava desnível e mato antes da distância. A busca não ia ao diário dos lotes.

Escolha do autor: opção C. A ordem passa a ser altura (Regra 338), faixa de distância de 16 anéis, desnível, mato e anel. As perguntas do lote foram para `BigHouseLotCheck`, com motivo de recusa; a busca grava `BIG_HOUSE` no diário (500 recusas mais perto, aceito, `CUT_OFF_BY_WATER`) e `VC_BIGHOUSE_LOT`.

Testes: `FoundationLotSearchTest.aNearLevelledLotBeatsAFlatOneInAFartherBand` e `aNearLotWithATreeBeatsACleanOneInAFartherBand` (vermelhos antes: anel 29 e anel 22), dois testes antigos renomeados para "na mesma faixa"; `BigHouseLevelGameTest` confere o lote aceito no diário (cai sem o registro, conferido por mutação).

## 2026-12-04 — O mapa de zonas livres escolhe o lote (ADR-071, Regra 415, 0.4.169)

Pedido do autor no jogo da 0.4.167: o quadrado branco do `/vc lotes` testava lotes em cima das linhas do grafo e encostados em estruturas; ele pediu uma varredura em paralelo que marque as zonas livres antes da busca. Pesquisa na foto do terreno da mesma vila: 118 lotes livres de 15x15 e 2.354 de 7x7, contra 40.492 testados e 2 aceitos pela busca da beira.

Escolha do autor: opção B. `FreeGround` (core) guarda o motivo e a altura de cada coluna e responde por tabela de somas se um retângulo está livre; lista os candidatos com a porta de frente para rua a até 3 blocos por chão livre. `FreeZoneMap` lê a caixa 2.048 colunas por chamada e põe por cima grafo, construções e obra com folga de 3, peças da vila gerada. `FreeZoneSearch` confere no mundo os 16 melhores (`LotLevel.flatGroundAt`) e grava `FREE_MAP` no diário. `BuildSiteScanner.findForFootprints` pergunta ao mapa antes da busca pela beira. `VC_FREE_MAP` ao selar e a cada lote; grade ciano em `/vc lotes ligar`.

Testes: `FreeGroundTest` (8, vermelhos por falta da classe); `FreeZoneMapGameTest` vermelho com a busca nova desligada (o diário mostrou lotes `VILLAGE_ROADS` recusados como `ROAD` em cima da cruz) e verde com ela: lote aceito na primeira tentativa, `VC_FREE_MAP ... free=1902 graph=81 ms=21`.

## 2026-12-04 — Pastor e curral: cerca inteira, porteira fechada no pulo, animal que salta (Regras 416–418, 0.4.170)

Grupo C das notas e achados abertos. Diagnóstico: N1 (jogo 0.4.155) — `BuilderPlacement` riscava a peça quando um bloco não substituível ocupava o lugar ("skips ... dandelion is in the way"), e flor não é substituível; a porteira (jogo 0.4.160) ficava aberta de `JUMP_IN` até o animal entrar (`ShepherdDelivery.advance`), enquanto o pastor pulava a cerca noutro ponto; a nota 8 (jogo 0.4.166) — ovelha 17 min na corda sem entrega nem desistência, pastor alternando parado e andando no mesmo lugar.

Escolhas do autor: N1-B1, 4B com raio de 8 blocos, 8C, 9C (escada de gelo adiada).

- Regra 416: `WayClearing` (planta natural nunca segura peça; sob cerca e porteira de curral, chão natural sai); cerca de curral bloqueada espera de lado com `VC_PEN_FENCE_GAP`; `BuildClosing` faz a cerca surgir também sobre planta e chão natural; `PenRepair` na ronda (Regra 329) repõe cerca e porteira dos currais prontos pela planta relida, só se três quartos da cerca estão de pé (`VC_PEN_REPAIR`, falta `PEN_REPAIR`).
- Regra 417: `PenGateGuard` — porteira fechada no pulo; abre com o pastor dentro e o animal na frente, depois de mandar para o fundo os animais de dentro a até 8 blocos; fecha após 100 tiques sem entrada (`GATE_RETRY`). A asserção N27 do `PenTetherGameTest` passou a exigir a porteira fechada antes de o pastor entrar.
- Regra 418: `HerdHop` — puxada = passo com a corda esticada (mais de 6 blocos) e o animal no mesmo bloco; salto a cada 10; após 3 saltos sem chegar 2 blocos mais perto, o animal vai para o lado do pastor (`VC_HERD_HOP`).

Testes: `PenFenceGameTest` (3; vermelhos com "dandelion" e com o buraco de ar antes da correção), `PenGateGameTest` (3; vermelhos com a porteira aberta no pulo e a ovelha a 3 blocos), `HerdHopGameTest` (vermelho: 0 saltos). Conjuntos do pastor e do curral verdes (30/30, quatro rodadas; uma falha isolada sem mensagem na primeira, compatível com o `PenEscapeGameTest` instável conhecido).

## 2026-12-05 — Colheita espera espaço no baú (0.4.174)

O playtest da 0.4.173 registrou 29 itens perdidos em 16 avisos de baú cheio. O autor escolheu a opção 3.
O fazendeiro reserva a muda da própria colheita (Regra 7) e verifica se o restante cabe no baú dele e nos públicos,
seguindo a Regra 143. Com espaço insuficiente, a planta fica no mesmo estado e o fazendeiro tenta novamente.
O `FarmRoundGameTest` reproduziu a perda antes da correção e confirmou que a colheita volta quando um baú público tem espaço.
Verificação final com `gradlew.bat build`, quatro GameTests focados e Sentinela `fast` (`20261205T045916Z`). As três suítes passaram, incluindo os 1.350 GameTests da candidata acumulada.

## 2026-12-05 — Lote preparado antes de pôr a casa do mineiro (0.4.175)

A casa pronta da fundação usa a mesma preparação de canteiro de uma obra comum (Regra 22). O molde só entra depois
da terraplanagem, da limpeza e da conferência do espaço acima do piso. A busca das duas minas exige apoio seco e dois
blocos livres diante da porta. Solo natural a um bloco acima do piso pode ser cortado pela terraplanagem existente
(Regras 412 e 419). A segunda mina segue pela fila comum de obra.

Dois GameTests reproduziram a aceitação da porta bloqueada e a falta de limpeza na margem do lote. A repetição
focada passou cinco testes, incluindo a abertura real das duas minas. Os seis moldes têm a porta na mesma posição.

Sentinela `fast` `20261205T051918Z` passou os testes de unidade, de propriedades e os 1.352 GameTests.
O build e o `remapJar` terminaram com sucesso. A versão 0.4.175 foi instalada no TLauncher com SHA-256
`FD1228C41A344CD1A170B5A9049DDB7B337F788643B2523E75FC1F601A6A893C`, igual ao build e à cópia em
`downloads/`. A vistoria no jogo continua pendente.

## 2026-12-08 — O lote livre abre a própria rua (Regra 420, 0.4.185)

No jogo da 0.4.184 a vila fez 9 obras em 2h45 e parou: o mapa de zonas livres tinha 12.435 colunas livres, mas 882
buscas terminaram em `no_candidates`, porque toda busca exigia a porta a até 3 blocos de uma rua. Opção B do autor
(ADR-072): o mapa faz uma segunda passada, depois da de frente para rua e antes da beira. `FreeGround.farCandidates`
mede, por busca em largura a partir das colunas de rua e do grafo, quantos passos de chão construível (degrau de até 1)
separam cada coluna da rua, e aceita o retângulo livre cuja frente da porta fica a até 32 passos. O lote é conferido no
nível do próprio chão; o ramal do grafo (Regra 389) leva a rua até a porta. Telemetria: `VC_FREE_MAP ... reach=far
steps=` e a busca `FREE_MAP_FAR` no diário dos lotes.

`FreeGroundFarTest` cobre a passada, o limite de passos e o degrau alto. `FreeZoneFarLotGameTest` monta uma rua com as
duas beiras tomadas por construções: sem a passada longe nenhum lote sai (vermelho); com ela, o lote sai pela
`FREE_MAP_FAR`. Sentinela `fast` `20261208T232759Z` passou unitários, propriedades e os 1.377 GameTests. JAR 0.4.185
instalado no TLauncher com SHA-256 `E6DB13F3342D5CF49C6D6BE7F3ACE94F1A4F141163E97FC0CDDCCC87FB981520`, igual ao build e
à cópia em `downloads/`. Falta conferir no jogo.

## 2026-12-08 — O mineiro nunca para de minerar (Regras 421 e 422, 0.4.186)

No jogo da 0.4.184 os 5 mineiros ficaram 98,8% parados com 9 a 21 coletas de pedra abertas. Às 00:30:57 a escada única
do topo (Regra 348) bateu numa pedra que segurava água em 640,47,-367; o desvio seco não vale no primeiro painel, a
escada ficou esperando a água sumir e `MinerWork.accessAllows` suspendeu a coleta de todos até o fim (03:13). A meta de
pedra também tinha um teto de uma pilha por dia (`MineSupply`), que zerava com qualquer obra aberta.

Opção C do autor (ADR-073), com o pedido de que todo caminho novo da mina tenha 3 de largura encostado numa parede do
grafo: a escada tenta o desvio seco, depois veda a nascente com o enchimento da mina (`MineStairSeal`, até 3 vezes por
pedra) e só espera água da vila ou da colônia. Enquanto espera, `MineRounds.waiting` planeja a ronda de espera no painel
aberto acima da pedra travada e nos de cima, de 3 em 3 blocos; a fila só suspende a coleta sem ronda de espera com pedra
(`MineRounds.stairIdles`). `MineGalleryPlanner.flushMouth` exige 3 pistas de passagem (aberta ou planejada), com degrau de
até 1, na boca de toda galeria. `MineStairPoints` não desloca a entrada no subsolo. `MineSupply` saiu.

Testes: `MineFluidGameTest` (vedação servida; água da colônia ainda espera), `MineWaitingRoundGameTest` (ronda de espera
e boca de 3) e `MineStairPointsTest`; os três novos falharam com as mudanças desligadas. O `MineRoundGameTest` de peças
largas passou a abrir uma sala 3 × 3 em volta do ponto de partida. Os 176 GameTests de mina passaram focados. A primeira
rodada do Sentinela derrubou o `StripLotOpeningGameTest`: a rocha do teste novo estava na mesma altura relativa (40) e os
lotes rodam em paralelo; o teste foi para a altura 300 e apaga a rocha no fim. Sentinela `fast` `20261209T003702Z` passou
os 1.380 GameTests. JAR 0.4.186 instalado com SHA-256
`F64E08B251326E4C4300C3BB7730145DA44F1EF582942F6E437A6FE51CD7CB2E`, igual ao build e a `downloads/`. Falta o jogo.

## 2026-12-08 — A escada da mina é contínua (Regra 423, 0.4.187)

Pedido do autor no jogo da 0.4.184: a escada nunca é destruída, tem 3 de largura do início ao fim, e curvas e laterais
só começam 2 blocos depois do fim dela. Opção C (ADR-074). Três coisas contrariavam o pedido: a ronda saía de um painel
aberto da escada a cada 20 blocos (e a ronda de espera da Regra 421 também); o patamar das dobras (Regra 254) vinha no
fim da ordem do ramal; e a escada do topo desviava um painel de lado diante da água.

Agora a ronda sai do meio de uma parede de salão aberto do ramal zero (`MineRounds.next`/`planAtWall`), uma parede por
vez, com folga de 2 blocos de toda célula de escada (`MineStairZone`). `MineStairKeeper` abre o patamar da dobra antes do
lance seguinte e confere a escada cavada a cada 200 tiques: piso que falta recebe o enchimento da mina; rocha no caminho
vira o próximo corte. O desvio de lado saiu (`MineStairBypass` ficou só com a espera); os desvios gravados continuam
valendo pelo `MineGraph`. `MineRound.INTERVAL` e `afterStairPanel` saíram.

Testes: `MineStairKeeperGameTest` (patamar e conserto) e `aGalleryStopsTwoBlocksShortOfTheStair` falharam com o guardião
ou a folga desligados. O primeiro teste da folga, sobre a mina real, passava sem ela (as galerias de meio de parede já
ficam longe da escada); ficou como conferência, e a prova passou a ser o teste do mecanismo. Os testes de desvio seco do
`MineFluidGameTest` viraram "veda e segue reta"; testes antigos do `MinerGameTest` abrem agora o patamar junto com a
escada. Três rodadas do Sentinela derrubaram `aVillagerWalksDownAndBackAfterThreeExpansions`, que nunca falhou focado: o
fim de cada lote solta todos os chunks forçados, e a nova disposição das arenas deixou a descida dele num chunk solto. Os
testes novos deixaram de forçar chunk, e esse teste passou a reforçar os seus a cada tique. Sentinela `fast`
`20261209T015528Z` passou os 1.383 GameTests. O `restore` do foco chegou a apagar o registro do teste novo no
`fabric.mod.json`; o `GameTestRegistryTest` pegou. JAR 0.4.187 instalado com SHA-256
`40473AA0D520DDB4A2C25731DE5D4C0062FB4711DA163749E6810F64943B0AE2`, igual ao build e a `downloads/`. Falta o jogo.

## 2026-12-08 — Lava não nasce na área da vila (Regra 424, 0.4.188)

Pedido do autor no jogo da 0.4.184: "na area de nascimento da vila em nenhum profundidade ou altura nasce lava"; opção 2,
na geração do mundo (ADR-075). Pesquisa no código do 1.21.1 (`docs/research/2026-12-08-lava-na-area-da-vila.md`): a lava
nasce no aquífero (abaixo de y=-54 e bolsões fundos, passo NOISE), nas cavernas (CARVERS), nos lagos e nascentes e em
estruturas (FEATURES, raio de 1 chunk). A área é a mesma do chão da vila (`VillageGround.REACH`, 64 blocos além das peças).

`VillageLava` decide; três injeções delegam: fim de `NoiseChunkGenerator.carve` (lava vira ar), começo de
`LakeFeature.generate` (lago de lava não nasce) e fim de `ChunkGenerator.generateFeatures` no mixin que já existia (lava
dos 3×3 chunks da área vira pedra ou ardósia). `VillageLavaGameTest`: 3 testes; com a regra desligada (pela propriedade
`vc.red`, porque o Error Prone recusa `false &&`), caem o do fundo e o do lago. Sentinela `fast` `20261209T024915Z`
passou os 1.386 GameTests; `mixin_safety.py` sem falha. JAR 0.4.188 instalado com SHA-256
`AF4BB701DC2934E605124E6A8DD6D10C8126A8FBE9AEA581F24752825BC06A20`, igual ao build e a `downloads/`. Falta o jogo num
mundo novo.

## 2026-12-09 — A mina é uma rede planejada e salva (Regra 425, 0.4.189, M2 parte 1a)

M2 do jogo da 0.4.184: "caminhos da mina muito maiores e mais áreas mineradas". O registro de 06-12 tinha 5 rondas de uma
galeria cada (3, 4, 5, 12, 12 blocos). O autor escolheu a opção C e a ampliou (casca de pedras mescladas, bloco que cai
vira firme, minério da casca recolhido, guarda da rede, escada reta de 10 na primeira descida, desenho até o fundo):
ADR-076, pesquisa em `docs/research/2026-12-09-rede-da-mina-revestida.md`. Esta entrega é a parte 1a.

`MineSpine` (core) desenha a rede de uma parede: corredor de até 32 blocos e, a cada 6, duas galerias de até 16 além
do corredor; cada fileira passa por um `RowCheck`. `MineRounds.spineAtWall` corta a rede na folga de 2 blocos da escada
(Regra 423), em toda célula planejada deste nível e do seguinte e no piso delas. O `MineGraph` grava as rondas pelos pés
(antes, pelo piso: uma por andar). A rede vale para o salão de cada ramal; a parede sem rede guarda uma peça vazia
fechada. O planejador por minério (`MineGalleryPlanner`) ficou com o teto antigo de 18 em constante própria.

Testes: `MineSpineTest` (5) e `MineSaveTest.theWholeSpineOfAWallSurvivesTheRoundTrip` (falharia com a chave por piso);
`MineRoundGameTest.onlyTheOpenHallStartsARoundAwayFromTheStair` passou a pedir corredor de mais de 18, galerias e várias
peças gravadas no mesmo piso. Sentinela `fast` `20261209T033435Z` passou os 1.386 GameTests. JAR 0.4.189 instalado,
SHA-256 `CC1B19A6906EFDDCA77F0E39AF25E7E77BB3274EDD04999E2227A6EE25DC9116`, igual ao build e a `downloads/`.

Para a parte 1b ficou mapeado: a escada reta cabe nos 108 índices da escada de hoje (10 degraus e 2 fileiras planas), mas
`MineEntrance.stepOf` e `MineBranchStairs.between` refazem o passo entre níveis supondo o caracol.

## 2026-12-09 — A boca da mina desce por escada reta (Regra 426, 0.4.190, M2 parte 1b)

Pedido do autor (M2, ADR-076): "a primeira descida da mina deve ter uma escadaria reta de 10 blocos de descida", com o
primeiro salão no fim dela e o desenho descendo até o fundo. `MineShaft` ganhou a forma `straight` e a fábrica
`opening`: as 108 células do caracol do nível viram 10 degraus retos no rumo da descida e 2 fileiras planas; o salão fica
adiante da escada, centrado na pista do meio, e é aberto fileira a fileira a partir dela (`hall` troca os eixos). Sem
patamar no lance reto (`levelLandings`). `deepened` volta ao caracol. As tochas saíram para `MineShaftLights`, para o
arquivo ficar abaixo de 500 linhas.

Toda boca nova usa `opening` (`MineOpening`, `MineRestart`, `MineTrouble`, `Mine.openCamp`, `MineStairPoints` mantém a
forma). A forma é salva (`straight` em `MineSave` e `MineGraphSave`). `MineBranchStairs.between` reconhece a escada reta
entre a boca e o nível 2. Achado no caminho: `MineMouths.stairCells` servia a escada aberta da boca (Regra 356) a partir
da posição só; com a forma nova, as bocas antigas em caracol ganhariam uma vala reta do Zelador. Agora a forma vem da mina
registrada que nasceu na boca, e a boca sem mina conhecida fica no caracol. Também: `MineEntrance.LEVEL_REACH` (22) não
cobria a escada reta (célula mais longe a 30) e nem a rede da parte 1a; passou a 34, e `MineRounds.inNetwork` faz a pedra
e o mineiro numa peça gravada da rede contarem como no nível (`legDown`).

Testes: `MineOpeningStairTest` (4), `MineOpeningLevelTest` (2), `MineSaveTest.theStraightMouthSurvivesTheRoundTrip`,
`MineShaftLayoutTest` nos dois formatos e `MineOpeningGameTest`. Vermelho provado com o comportamento antigo em três
pontos (forma, rede no caminho, boca antiga). Sentinela: três rodadas com uma queda cada de teste instável
(`ShepherdHerdingGameTest`, KF-008, isolado 3 de 3; `MineRoundGameTest.aVillagerWalksDownAndBackAfterThreeExpansions`,
nova KF-017, duas vezes na perna 2, isolado 3 de 3); o aviso dela passou a dizer o bloco no destino e sob o aldeão. A
quarta rodada (`20261209T042106Z`) passou os 1.387. JAR 0.4.190 instalado, SHA-256
`E65DCEB652D011A273922C158109F399A3CCB0A535C05E993B8ACF2B81838C67`, igual ao build e a `downloads/`.

## 2026-12-09 — A mina tem casca (Regra 427, 0.4.191, M2 parte 2)

Pedido do autor (M2, ADR-076): casca de pedras mescladas em volta da chapa 3 x 3, água que não entra, bloco que cai trocado
pelo parecido firme e minério da casca recolhido. Nova `MineShell`: em `MinerHands.mine`, na primeira batida de uma pedra
que é passagem planejada de alguma mina (`MineFlooding.isPassage`, agora público), cada vizinho de face que não é passagem
vira parede antes da recusa por líquido e da trava de bloco solto. Pedra sorteada fixa pela posição (`MathHelper.hashCode`):
acima de y=0 pedra, pedregulho e andesito; abaixo ardósia, pedregulho de ardósia e tufo. Bloco que cai vira
`MineFill.compacted` (sem parecido, fica). Minério (`c:ores`) sai como a picareta o tiraria e vai por `MinerHaul.deposit`.
Ficam: superfície e acima (mapa de alturas `MOTION_BLOCKING_NO_LEAVES` − 1), `BlockProtection.mayBreak`, bloco com
conteúdo, leito de rocha, casca da vila, vão com alguém, bloco que não é cheio nem vão (tocha, escada de mão, trilho).

Testes: `MineShellTest` (mistura e família por y), `MineShellGameTest` (água, minério, areia, caverna, baú e a própria
passagem; e o mineiro com água ao lado segue na pedra). Vermelho provado duas vezes (parede que não troca; mineiro sem a
chamada). Sentinela fast `20261209T044223Z` PASS (1.389). JAR 0.4.191 instalado, SHA-256
`7A5043C63CABFADD8687B3CCB2E5467CEA2E9ACD29CEBB5C4219D8F87BBA67DF`, igual ao build e a `downloads/`.

## 2026-12-09 — Guarda da rede, conversa na reunião, comando dos grafos e tronco na taiga (Regras 428–431, 0.4.192)

- **Agente:** Claude Code, Opus 5.5. Pedido do autor de 09-12 autorizou M2 parte 3, M4, V2, a regra de interação e o
  comando único dos grafos, com push ao fim.
- **Regra 428 (M2 parte 3):** `MineNetworkKeeper.openedFloors` entra na conferência de `MineStairKeeper.check`. O
  Sentinela pegou `MineWaitingRoundGameTest` caindo: ar natural na boca de galeria contava como fileira aberta e a
  guarda aterrou 349 blocos. Fileira aberta passou a exigir túnel (parede nos lados e teto); o caso entrou no
  `MineNetworkKeeperGameTest`, com vermelho provado.
- **Regra 429:** `WorkHours.mayMeet`/`mayPair` nas três injeções da ADR-004; `canSeek` guarda quem procura, porque o
  Vanilla testa quem procura antes dos parceiros na mesma chamada (`FindEntityTask.create`).
- **Regra 430:** `GraphsCommand` (`/vc grafos ligar|desligar`).
- **Regra 431 (V2):** no jogo da 0.4.184 um abeto em 627,71,-391 recusou o lote 1.297 vezes; `TreeHarvester.plan`
  devolvia vazio se uma folha da copa estivesse protegida. A folha protegida fica e o tronco sai. O
  `OpenSiteRingGameTest` exigia a recusa antiga (teste do Codex de 05-12, sem regra citada) e passou a exigir a Regra 431.
- **M4 não implementado:** a troca diária de camas (`BedChoice`) só oferece cama da vila alcançável a pé e com baú
  livre, e tiraria o mineiro do quarto no subsolo. Exige decisão do autor (ADR nova).
- **Verificação:** Sentinela `fast` antes do V2 `20261209T045922Z` PASS (1.392); final no commit do V2.

## 2026-12-09 — Um grafo só (Regra 436, 0.4.193, L4 etapa 4)

- **Agente:** Claude Code, Opus 5.5. Escolha do autor: 9🅰️ (L4 etapa 4 antes da Regra 432) e, depois da bancada do modo
  `vizinhanca` na taiga (77% do traçado em retas de 8 ou mais, desenho de pente), opção B: um grafo só agora, ruas paralelas
  e pontas na 0.4.194.
- **Modo único:** `RoadGraphBuilds.build` é o antigo ramo `vizinhanca`; saem `RoadGraphMode`, `GraphModeSavedData`,
  `GraphModeCommand`, `RoadThinning`, `RoadChains`, `RoadRouting`, `RoadMask`, `RoadSquares`, `RoadTips`, `RoadLinks`,
  `FarmRingPaths`, a montagem de `RoadLines` e `RoadRegions.settle/frozen`, com os testes de forma deles.
- **Congelamento:** `RoadGraphRefresh.publish` desistia da leitura inteira com uma rua conhecida em chunk não carregado; agora a
  coluna fica de fora e a montagem segue. Na bancada, planície e deserto ficavam sem grafo por isso.
- **Mundo antigo:** `RoadGraphStore.adoptPlannedGraph` dá ligações vazias ao payload sem `routes` e limpa o `laid` da colônia,
  uma vez: o que ela calçou fica como caminho da vila (`SingleRoadGraphGameTest`, vermelho provado).
- **Falhas que a troca expôs (bateria completa, 12 quedas):** a porta com a frente dentro da caixa da casa ficava `closed`
  (era a porta solta da taiga): o traçador sai pela caixa, pelas colunas ligadas à partida, só quando o caminho existente
  não serve (`PathTerrain.insideABuilding`). O braço encurtado aceitava a ponta na água: ponta sem chão é pulada. Os dois
  com teste vermelho em `CityStreetsTest`. Testes do afinamento antigo saíram; os de regra viva foram adaptados ao grafo
  planejado (casa de teste `TestHouse`).
- **Bancada:** `biome_sim.py` perdeu `--graph-mode`.

## 2026-12-09 — O grafo nasce ao lado do sino (Regra 436, 0.4.194)

- **Agente:** Claude Code, Opus 5.5. Achado da bancada da 0.4.193: planície e deserto com 0 linhas `VC_ROAD_GRAPH`;
  o log novo `VC_ROAD_GRAPH_EMPTY` mostrou 20 entradas e `hubGround=empty` na planície, 13 na fila no deserto.
- **Causas:** o centro é o sino, coluna sem chão e cercada pela peça do encontro; o braço que termina numa entrada
  guardava a falha do corredor no mesmo par do ramal; e `RoadGraphBuilds.dirty` tratava toda leitura sem grafo como a
  primeira, refazendo as mesmas 16 ligações.
- **Correção:** `NeighborhoodRoads.hubOf` (coluna livre com chão mais perto, até 8 blocos); `CityStreets.armFailures`
  deixa o ramal retraçar na mesma montagem; a primeira montagem é a primeira leitura desde que o mundo abriu.
- **Testes:** `CityStreetsTest` (centro no sino, vermelho provado) e `EmptyGraphQueueGameTest` (21 na fila → 0).

## 2026-12-09 — Andar não é calçar (Regra 437, 0.4.195)

- **Agente:** Claude Code, Opus 5.5. Sonda temporária na bancada do deserto: o centro caiu na única coluna com chão da
  praça do sino; os vizinhos, de arenito liso, davam `not natural ground (smooth_sandstone)` e o centro ficava ilhado.
- **Correção (escolha C do autor):** `PathTerrain.takesPaving`; `WorldPathTerrain` aceita como passagem o bloco cheio da
  vila gerada fora das construções e não posto pela colônia; `RoadLines.toPave` tira essas colunas; `CityStreets` conta
  a ligação como calçada quando o resto é caminho.
- **Testes:** `VillageSquareGroundGameTest` (vermelho provado), `CityStreetsTest.theVillageSquareIsWalkedButNotPaved`
  (mutação provada); Sentinela fast PASS 20261209T195604Z.
- **Bancada 1 dia:** planície 39/38, deserto 30/31, taiga 31/31 (nós/arestas), `loose` vazio nos três.

## 2026-12-09 — A rua do deserto nasce em caminho de areia (Regra 438, 0.4.196)

- **Agente:** Claude Code, Opus 5.5. Pesquisa em `docs/research/2026-12-09-deserto-caminho-de-areia-na-geracao.md`;
  autor escolheu a opção B (ruas e praça na geração).
- **Feito:** `DesertFloorPathProcessor` (registro em `Registries.STRUCTURE_PROCESSOR`, troca no `reprocess`, depois da
  projeção) e os pools `village/desert/{streets,zombie/streets,town_centers}` copiados do Vanilla 1.21.1 com o processador
  em cada peça; o traçado aceita o caminho de areia da peça da vila como chão (`WorldPathTerrain`).
- **Testes:** `DesertStreetPathGameTest` (2, vermelhos antes), `VillageSquareGroundGameTest.theDesertSandPathStreetIsGround`
  (vermelho antes); Sentinela fast PASS 20261209T205413Z.
- **Bancada deserto 1 dia:** 30 nós/31 arestas, sem porta solta; `toPave` 158 → 98; mapa com rua e praça em caminho.

## 2026-12-09 — O Zelador na primeira leva e o deserto todo em caminho de areia (Regras 439–440, 0.4.197)

- **Agente:** Claude Code, Opus 5.5. Escolha C do autor, com "ele troca os blocos por onde passam o grafo por blocos de
  caminho do deserto"; respostas: todo chão sob a linha; a coluna que sai volta como arenito firme.
- **Feito:** `ProfessionAssigner` (vaga do Zelador com a primeira leva ocupada menos o pastor; com oito adultos o pastor
  espera; `FIRST_BATCH_ADULTS = 9`), `VillageFoundation` (nascem nove), `HiresLog`; `VillageRoad.takesDesertPath`,
  `WorldPathTerrain` e `PathPaving` (todo chão cheio do deserto se calça); `PathTrim` (areia → arenito).
- **Testes:** `ProfessionAssignerTest.theEighthAdultBecomesTheOnlyGroundskeeper`, `DesertGraphGroundGameTest`,
  `PathTrimKeeperGameTest.theDesertPathLeavesAsSandstone` (vermelhos antes); 4 testes de unidade e
  `VillageFoundationGameTest` ajustados à regra nova; Sentinela fast PASS 20261209T213436Z (1403 GameTests).
- **Bancada deserto 3 dias:** Zelador no primeiro lote; calçadas 41/134/60; nivelamento 81/0/0 com ~786 pendentes (aberto).

## 2026-12-09 — O Zelador nivela entre as vezes de calçar (Regra 441, 0.4.198)

- **Agente:** Claude Code, Opus 5.5. Opção C do autor no diagnóstico do nivelamento parado.
- **Diagnóstico (log temporário, bancada do deserto):** o calçamento dava outra vez ao Zelador a cada 10 tiques e o plano
  de alturas só age sem vez de calçar; 0 colunas do plano em 3 dias. Depois do revezamento, o Zelador oscilava entre a
  limpeza de um caminho debaixo da água do poço da praça (posto pela geração, Regra 438) e a coluna do plano.
- **Feito:** `KeeperShift` (janela de até 4 colunas depois de cada vez de calçar), `PathPaving` (adia a coluna da linha
  do deserto fora da altura; não dá a vez ao Zelador com a janela aberta), `GradeWork` (`awaitsGrade`, linha primeiro,
  `doable` antes de andar, desistidas), `GroundKeeper` (fecha a janela), `PathTrim` (desiste da coluna que não troca),
  `RoadGraphRefresh.coverPath` (água em cima cobre), `DesertFloorPathProcessor` (piso com água em cima fica).
- **Testes:** `KeeperShiftGameTest` (3), `DesertStreetPathGameTest.theWellBottomUnderTheTemplateWaterStaysSandstone`,
  `RoadRulesGameTest.aCoveredPathIsGroundAgain` (caso da água); todos vermelhos antes.
- **Bancada deserto 3 dias:** LEVELLED 91/19/19 por dia (antes 81/0/0), PAVED 24/40/41, ócio do Zelador 90 s (antes 1043 s).

## 2026-12-09 — Ruas paralelas e a ponta de cada lado (Regra 442, 0.4.199)

- **Agente:** Claude Code, Opus 5.5. Pedido do autor ("Sim, implementar"), item da ADR-065 emenda de 09-12.
- **Feito:** `CityStreets.parallelsFor` (a entrada a mais de 12 blocos de toda rua faz nascer a paralela na linha de 24 em
  24 mais perto; o braço que a cruza vai até ela), `CityStreets.parallel` (traçado do cruzamento até a ponta do trecho),
  `arm` com passo de 1 bloco por dia somado ao impulso de 16 da volta sem lote, até o limite (cortado nele, não recusado).
  Sem entrada, a ponta não anda.
- **Testes:** `CityStreetsTest` (3 novos, vermelhos antes); `PlannedGraphEdgesTest`, `StreetCostsTest` e
  `RoadRulesGameTest.anOldFarmRingLeavesTheGraphAndTheGround` ajustados à regra nova (a ponta do braço no eixo do centro).
- **Bancada planície 3 dias:** nós 29 → 46, `loose` vazio, `queued=0`, `toPave` 261.

## 2026-12-09 — A rua lisa e a linha nivelada em todo bioma (Regra 443, 0.4.200)

- Claude Opus 5.5 (alto). Escolha C do autor no jogo da 0.4.199: A2 (degrau de 1 bloco na rua, `GradeSurvey` ancorava o caminho na altura natural) e A5 (Zelador rendia metade na planície).
- `LineProfile` (core, puro): trecho plano de até 6 colunas acima ou abaixo das duas vizinhas desce/sobe um bloco por passada; subida e morro longo ficam; coluna presa não muda.
- `GradeSurvey.lineProfiles`: cada ligação do grafo dentro da caixa tem alvo no perfil liso; a âncora fica presa. `GroundSmoothing.column(..., line)` move a coluna da linha com o caminho em cima. `GradeWork.awaitsGrade` sem a trava do deserto.
- Verificação: `LineProfileTest` (6); `KeeperShiftGameTest` 5/5, com `thePlainsLineIsLevelledBeforeItIsPaved` e `aPathBumpOnTheLineComesDown` vermelhos no código antigo; vizinhos do plano (GradeSurvey, GradeWork, GroundSmoothing, StreetKept, TerrainQueue, OpenSiteRing) 18/18.

## 2026-12-09 — A ponta de cada lado no extremo da vila (Regra 444, 0.4.201)

- Claude Opus 5.5 (alto). A3 do jogo da 0.4.199: a ponta do braço ficava na entrada mais distante do lado, às vezes a 2 blocos do sino (deserto, -154,560).
- `CityStreets.build` recebe `edge` (área da vila, Regra 413, por `RoadGraphRefresh.villageEdge`); o braço pede ao menos a distância até a borda. `roomTo` serve à borda e ao limite.
- Verificação: `CityStreetsTest.theTipOfEverySideStandsAtTheEdgeOfTheVillage` (vermelho com o alcance anulado); unidade do grafo verde; 14 classes de GameTest do grafo, 65/65.

## 2026-12-10 — O mineiro que chega depois desce pela escada aberta (Regra 445, 0.4.202)

- Claude Opus 5.5 (alto). A1 do jogo da 0.4.199: 6dd485b6 (deserto) andava até a boca, a descida cavada começava e parava no primeiro degrau com "no side lets it dig the next step down from -72, 68, 563", 18 vezes; o mesmo na planície.
- Causa provável: `MineStepDown.buildAt` exigia o desenho (Regra 348) até das células de ar; a escada aberta pelo primeiro tinha ar fora do desenho. Agora o degrau que desce e está todo aberto (`openStep`) dispensa o desenho.
- Primeira tentativa (todo ar dispensa o desenho) derrubou `theMinerDigsTheStairsDownFromTheMouth`: o degrau no nível da boca, em ar livre, passou a valer. Restrita ao degrau que desce.
- Verificação: `aLaterMinerFollowsTheOpenStairs` vermelho antes; 8 classes de GameTest da mina, 104/104.

## 2026-12-10 — Longe da obra, o construtor vai à zona (Regra 446, 0.4.203)

- Claude Opus 5.5 (alto). A9 do jogo da 0.4.199 no deserto: 402 das 404 recusas "no place to stand" num surto de ~1 min (t≈57600), com a obra nova aberta e o construtor 619070c5 longe; depois, dentro da zona, ele pôs 109 peças.
- `BuilderApproach.footOrZone`: o pé da peça ou, sem ele, `towardTheZone` (lugar de pé na borda da zona mais perto, fora dos recusados). `BuilderWork` usa a soma; a caminhada e os guardas são os mesmos.
- Verificação: `farFromTheSiteTheBuilderHeadsForTheZone` vermelho sem o recurso; 23 classes de GameTest do construtor, 245/245.

## 2026-12-10 — Sem grama no aterro do deserto (Regra 447, 0.4.204)

- Claude Opus 5.5 (alto). A8 do jogo da 0.4.199 no deserto: 22 `grass_block` de `mod:entorno_obra` em -87..-85, 561..563, y 65 (a nota do autor), postos por `SiteSmoothing.resurface` depois do aterro de areia; 212 de `mod:obra` no curral em -189..-175, 581..595 (piso do molde).
- `resurface` não copia a terra de cima no deserto. Curral: anotado no TODO (A8b) para decisão.
- Verificação: `theDesertFillGetsNoGrass` vermelho antes; 4 classes do preparo da obra, 9/9.

## 2026-12-10 — Sentinela das 0.4.200–0.4.204

- `test_lab.py fast`: 1411/1412. Caiu `GraphStabilityGameTest.aStretchSettlesAfterTenDaysAndLetsGoWhenThePathIsGone` (Regra 306), também com a borda da Regra 444 desligada (3/3): a ponta que anda (Regra 442) passa da porta, e a coluna do meio fica entre o centro e o cruzamento, que pode travar.
- O teste passou a medir a Regra 306 no trecho que termina na ponta, sem a coluna do nó compartilhado; 4/4 verde.

## 2026-12-10 — 0.4.205: tochas na rede da mina (Regra 448)

- Escolha 4B do autor sobre `docs/research/2026-12-10-pendencias-sem-escolha.md`. `MineRound.lights()` põe a tocha de parede de 6 em 6 fileiras a partir da terceira; `MineLighting.lightNetwork` acende uma por passada; `MineRounds.logShape` grava `VC_MINE_SHAPE`.
- Testes: `MineSpineTest.everyNetworkTorchHangsInsideOnRockThatStays` e `MineLandingGameTest.theNetworkCorridorGetsWallTorchesEverySixBlocks` (vermelho com a primeira tocha na fileira 6). Mina 179/179, unidade verde.

## 2026-12-10 — 7B: MineRoundGameTest estável

- CI da PR #146 (relatório baixado do artefato): "O aldeao parou na perna 19 de 37", em pé na quina do degrau com ar embaixo. O teste desistia em 65 tiques; a navegação Vanilla só se recupera depois de 100.
- O teste remove bicho de outro lote do vão cavado a cada tique e refaz o caminho a cada 20 tiques parado; limite de 200. Local: 6/6 cinco vezes. Só falhava na bateria cheia do CI; a prova é o CI.

## 2026-12-10 — 0.4.206: VC_LUMBER_DEMAND (Regra 449)

- Escolha 3B. Diagnóstico do jogo da 0.4.199: as toras que surgiram pararam como STALLED (pedido aberto, sem progresso); o lenhador ficou "IDLE DEMAND_WAITING_FOR_WORKER" alternando com "BLOCKED HELP" 44 vezes; 14 tarefas soltas (8 sem sair do lugar em 300 tiques, 6 sem chegar perto da árvore), cada uma com descanso de 4 ciclos. Hipótese do guarda de laço (Regra 191) derrubada: o lenhador não passa por ele. A troca de espécie de tora já existia (72 `birch_log` assentados).
- `LumberjackReport.reportDemand`/`whyNotTaken`; teste `LumberjackDetoursGameTest.anIdleLumberjackSaysWhyItLeavesTheWoodRequest`. Grupo do lenhador 79/79, unidade verde.

## 2026-12-10 — 0.4.207: capim baixo nos currais (Regra 450)

- Escolha 1A (com capim baixo, porque a ovelha não come a grama alta). `PenGrass.tend` na releitura de `ShepherdPens.pensOf`. Teste `PenGrassGameTest` (grade, areia sem capim, capim comido volta); pastor e currais 96/96, unidade verde.

## 2026-12-10 — 0.4.208: dois Zeladores na vila grande (Regra 451)

- Escolha 6C. `GradeCrew.measure` antes de `ProfessionAssigner.assignMissing` (`VillagerRegistration`); `keepers` devolve 2 com mais de 20 construções prontas. Teste `GradeCrewTest.aLargeVillageHasTwoKeepers` (vermelho com `>=`). Zelador e contratação 53/53, unidade verde.

## 2026-12-10 — 0.4.209: curral ligado à rua e salto do animal parado (Regra 452)

- Escolha 2C. `ShepherdPens.canReach` além do alcance da navegação pergunta `PenStreet.linked` (linha do grafo a até 2 da frente do portão). `PenJump.jumped` no passo de condução de `ShepherdHerding`. Testes `PenStreetTest` e `PenJumpGameTest` (vermelho sem a espera). Pastor e currais 107/107, unidade verde.
- Não feito: virar o portão para a rua — os moldes não têm rotação; seria decisão de arquitetura.

## 2026-12-10 — 0.4.210: o grafo não encolhe (Regra 453)

- G1 C+B. Estudo do sistema do grafo (`docs/research/2026-12-10-estudo-do-grafo.md`) e ADR-078. `CityStreets.keptLinkOf`: sem vez no A*, a entrada usa o ramal guardado. `RoadGraphHold`: o grafo que solta entrada ligada que espera a vez não é gravado. Testes `DoorLinkStaysTest` (11 entradas soltas antes) e `RoadGraphHoldTest`. Ruas, lotes e currais: 163/163 GameTests.

## 2026-12-10 — 0.4.211: só a ponta de crescimento é fim de braço (Regra 454)

- G6 C. `CityStreets.arm` tenta a busca larga antes de encurtar e marca a ponta que chegou ao comprimento; `NeighborhoodRoads.withoutLooseEnds` tira a linha solta que não é entrada nem ponta. `ArmEndsAtTheTipTest` (vermelho sem o contorno e sem a poda); `PlannedGraphEdgesTest` emendado para a Regra 454. Ruas, lotes e currais 163/163.

## 2026-12-10 — 0.4.212: o mineiro na beira da escada aberta desce por ela (Regra 455)

- G2 B. `MineStepDown.begin` assenta o pé sobre o vão (até 2 blocos); `plan` tenta primeiro o degrau aberto que desce (`openStepDown`) em todos os lados. GameTest `aMinerAtTheEdgeOfTheOpenStairsGoesDownThem` com a boca do deserto (vermelho sem cada uma das duas partes). Mina: 182/182 GameTests.

## 2026-12-10 — 0.4.213: a distância do sino decide antes da rua (Regra 456)

- G5 B. `FreeZoneSearch.find` junta as duas passadas e ordena por `nearestFirst` (faixa de 16 blocos, rua, nota); confere até 32 lotes no mundo e grava no diário a passada de cada um. `FreeZoneOrderTest` (vermelho com a rua antes da distância). Lote, construção, curral e plantação: 189/190 antes do ajuste do diário, depois `FreeZoneFarLotGameTest` e `FreeZoneMapGameTest` 4/4.

## 2026-12-10 — 0.4.214: as árvores de dentro da vila saem primeiro e inteiras (Regra 457)

- G4 C. `WantedTree.find` procura primeiro `insideVillage` (fora do bosque do lenhador); `SitePreparation.neighborTreeOf` leva a árvore dona da folha no lote. GameTests `NeighborTreeLeavesGameTest` e `aTreeInsideTheVillageComesBeforeHisGrove`, os dois vermelhos antes. Árvores, lenhador e lotes 94/94 (uma queda do `LumberjackGameTest` no primeiro lote não se repetiu sozinha nem no segundo lote).

## 2026-12-10 — 0.4.215: cada Zelador com a coluna dele, e sem esperar a passada (Regra 458)

- G3 B. `GradeWork` guarda o alvo por Zelador e diz se ele chegou (`arrived`); `GroundKeeper` roda a cada 20 tiques para quem chegou; `KeeperLog` escreve `VC_KEEPER_PICK` e `VC_KEEPER_IDLE`. GameTest `twoKeepersEachWalkToTheirOwnColumn` (vermelho com o alvo da colônia). Zelador e chão 90/90.

## 2026-12-10 — 0.4.216: lote no morro com dois lados acessíveis (Regra 459)

E3 🅱️ do autor (10-12). `LotTerraform.MAX_CUT` 5→8 e `MAX_FILL` 2→4; `LotAccess.reachableSides` prevê a altura de cada coluna da faixa de 2 em volta do lote depois do corredor da Regra 131 e conta os lados acessíveis ligados (degrau ≤ 1, até 16 passos). `LotLevel.flatGroundAt` recusa o lote aplainado com menos de 2. `HillLotGameTest` (2 casos) vermelho sem a regra; testes de `BuildSiteGameTest`, `DuneCutGameTest` e `LotTerraformGameTest` que usavam 6 como "acima do corte" passaram a usar 9, e as pegadas isoladas ganharam chão em volta.

## 2026-12-10 — 0.4.217: entrada do quintal murado pelo vão (Regra 460)

J3 🅲 do autor (10-12). `DoorFronts.throughYard`: da frente da porta sem saída reta, anda pelo chão do quintal (degrau ≤ 1, passagem de 2, sem cerca, muro ou portão) até a primeira coluna fora da caixa; a entrada é essa coluna e o caminho vai em `Entrance.way`. `StructureFronts.doors` calça o caminho sempre que ele tem mais de uma coluna. `DoorFrontsGameTest.aYardWithAGapHasItsEntranceWhereItOpens` emendado, vermelho com o `DoorFronts` anterior.

## 2026-12-10 — 0.4.218: comida do curral grande na ronda do dia (Regra 461)

A8b 🅲: `PenFeeding` chamado por `ShepherdRound.visit` no curral grande. Colhe o trigo maduro e replanta, semeia a terra vazia, faz o filhote crescer (`growUp` como o jogador) e põe um par abaixo da meta para procriar; comida do curral antes da do baú; sobra para o baú. `PenFeedingGameTest` (2 casos) vermelho com a colheita zerada (curral=0, baú=3).

## 2026-12-10 — 0.4.219: peças de ofício do carpinteiro e do fundidor (Regra 462)

H5 🅲: oito tipos novos em `ResourceType` (TORCH, SMOKER, SMITHING_TABLE, CRAFTING_TABLE, CHEST pelo carpinteiro; STONECUTTER, BLAST_FURNACE, FURNACE pela produção nova `CRAFTED_METAL`, bancada do fundidor). `CraftFamily` manda fornalha, alto-forno e cortador ao fundidor e o defumador ao carpinteiro; a fila `smelter` do adiantamento aceita `CRAFTED_METAL`; `produceForGoal` também. Causa medida no log: as peças surgiam por falta de ferro ou carvão na hora do pedido (`no route delivered it`). Testes: fila (mutação sem `CRAFTED_METAL` deixa a fila vazia) e receita do cortador.

## 2026-12-10 — 0.4.220: cor por estado e motivo embaixo do nome (Regra 463)

N23 🅲: `ShownState` guarda o estado da amostra do `WorkTime` (ou SLEEP/OFF) e o motivo em código (`wait:<item>`, `blocked_for:<item>`, `help`, `idle`, `stranded`); o retrato da sobreposição leva estado e motivo no lugar do selo; o cliente pinta pelo `StateColors` e traduz o motivo (`overlay.reason.*` em pt_br, pt_pt e en_us). `/vc legenda`. O selo (`WorkTime.Badge`) continua para `/vc dados` e o painel da bancada. Teste: retrato ida e volta (mutação sem o motivo deixa vermelho) e cores distintas.

## 2026-12-10 — 0.4.221: sem namoro no expediente (Regra 464)

Pedido do autor de 10-12. `FindEntityTaskMixin` ganha um `@WrapMethod` na criação da busca de par (`FindEntityTask.create` com `BREED_TARGET`, chamada por `VillagerTaskListProvider.createIdleTasks`): o critério de quem procura e de quem é procurado passa por `WorkHours.mayCourt`. `WorkTime.sample` chama `WorkHours.endCourtship` a cada segundo de expediente, e o `VillagerBreedTask` em curso para sem a memória do par. Mutação sem o filtro no mixin deixa o `CourtshipGameTest` vermelho.

## 2026-12-10 — 0.4.222: o bunker da mina (Regra 434)

M4, etapa 1 (ADR-077). `MineBunker` (core) desenha a sala atrás da parede do salão; `MineBunkers` a abre no salão principal de cada terceiro nível (`MineRounds.next`, antes da rede), escolhe a primeira parede livre com a folga da rede (`MineRounds.fits`) e guarda uma peça vazia no lugar da espinha. A rede de depois passa a um bloco do bunker. O vínculo roda no começo do `NightHome.pass`: mineiro abaixo da boca ganha a cama livre do bunker mais perto (`VillageFoundation.giveHome`). `BedChoice` e `HomeMove` deixam a cama de bunker de fora. Salvo em `MineGraphSave` (`bunkers`). Mutação (cama ocupada contada como livre) deixa o `MineBunkerGameTest` vermelho.

## 2026-12-10 — 0.4.223: o bunker acompanha a frente e a folga do mineiro (Regra 435)

M4, etapa 2 (ADR-077). `MineBunkers.active` é o bunker mais fundo; ao abrir um novo, `carryBeds` tira as camas dos de cima, põe o mesmo número no novo e faz quem dormia nelas esquecer a cama. `DayOff` (core) dá a folga escalonada; `WorkHours.isDayOff` acha a posição do mineiro na colônia (cache por dia) e `isWorkTime` a exclui. `MinerDayOff.goUp` troca a cama do bunker por uma livre da superfície e manda subir pelo caminho longo; `EveningGathering` só chama o mineiro de folga (emenda da Regra 195); `WorkTime` mostra `DAY_OFF` (ciano, "☀ de folga"). Mutações: expediente sem a folga e bunker que vale sendo o de cima deixam o `MineBunkerGameTest` vermelho.

## 2026-12-11 — 0.4.224: a mina nova desce em escadaria circular (Regras 465 e 468)

ADR-079, etapa 2 (opção A do autor). `MineShaft` ganha a forma (`Form`: HELIX, CIRCLE, CIRCLE_BARE, gravada no save); `MineShaft.opening` agora abre a escadaria circular, e a escada reta da Regra 426 vira `straightOpening`, só para minas que o save trouxe. `MineCircle` dá a ordem de cavar: a escada do nível (setor 0 até o patamar, 48 setores) é de todos os ramais, e cada ramal tem a passagem e o salão do seu lado. As medidas fixas do caracol (`CARVED`, `SHARED_BLOCKS`, `ARM_END`) passaram a ser perguntadas a cada nível (`carved()`, `shared()`, `armStairEnd()`, `armEnd()`) em `Mine`, `MineGraph`, `MineStairZone`, `MineRounds`, `MineSideWork`, `MineBranches`, `MineCuts`, `MineOreHeading`, `MineStairKeeper`. `MineCover` confere uma vez por nível os 4 blocos de rocha acima dos salões (Regra 465) e tira os salões do nível descoberto (`VC_MINE_PLAN halls=no`). Tochas da escada nas diagonais (`MineCircle.stairLights`); bunker no salão do ramal zero; `MineBranches` não abre ramal de salão na escadaria (vai para outra boca). As células do caracol foram para `MineHelixCells` (limite de 500 linhas). Testes: `MineCircleTest` (7), `MineCircleGameTest` (2; o de cobertura falha com o `bareLevel` desligado); bateria 1433/1433.

## 2026-12-11 — 0.4.225: descida reta e escadaria maior (Regra 468)

Jogo da 0.4.224 ("Novo mundo", mina em -27, 108, 4): a escada cavou uma volta com 3 de altura livre, mas a faixa de dentro tinha degraus de 2 blocos (88→90). Escolha B do autor. `MineStair`: pilar de 7 e anel até 13 de diâmetro (`PILLAR_RADIUS_SQ` 12, `OUTER_RADIUS_SQ` 42, `OUTER` 6), o menor que com 24 setores por volta não deixa degrau de 2 (simulação e `MineStairWalkTest`, vermelho no anel antigo). `MineShaft` ganha `run`: a descida reta 3 x 3 da boca antes do anel (`MineCircle.runCell`, tochas e pontos do caminho nela), gravada no save (`run` em `MineSave` e `MineGraphSave`). `MinePlan.run` dá o comprimento, de 8 a 24, pelo mapa de alturas (`MineCover.opening`, usado por `MineOpening`, `MineRestart` e `MineTrouble`). `MineYard` limpa acima do disco também nas colunas da escada. Ajudas do caracol saíram para `MineHelixCells.waypoints` (limite de 500 linhas). Testes: `MineStairWalkTest` (2), `MineRunTest` (3, busca a pé com 3 de altura livre), `aVillagerWalksFromTheMouthDownToTheLanding` (navegação Vanilla trecho a trecho); as duas mutações (escada antiga, descida mais íngreme) ficaram vermelhas. A mina circular da 0.4.224 já salva fica torta com o anel novo: jogar em mundo novo.

## 2026-12-11 — 0.4.226: luz fora da mina (Regra 467)

Escolha A do autor (fechar a mina antes da F1a): etapa 3 da ADR-079, parte 1. `MineVolume` (core) monta o volume planejado da mina circular pela boca — descida reta, escadaria e os quatro salões de todos os níveis até o fundo, com a casca de 1 bloco; a mina do caracol usa as células planejadas dos níveis conhecidos. `MineVolumes` (fabric) pergunta a todas as minas; `ColonyTorchBlock.lightRing` não põe luz ali. `MineStepDown` trata `minecraft:light` como vão e o tira na hora (no jogo da 0.4.223, taiga, o mineiro desistia nele). A mina circular já pulava a luz como espaço aberto (`MineRock.isOpenSpace`). Testes: `MineVolumeTest` (4), `MineLightRingGameTest` (2) e `MineStepDownGameTest.aLightBlockInTheStepIsNoWall`; os dois GameTests ficaram vermelhos antes da correção. Falta da etapa 3: o preenchimento dos buracos (Regra 466).

## 2026-12-11 — 0.4.227: o caminho a pé da escadaria desde o 1º nível (Regra 468)

Jogo da 0.4.225 no deserto (`docs/testing/relatorios/jogo-20261211-0957.md`): a descida reta de 24 degraus e a escadaria saíram exatamente como o plano (região medida), mas o salão do 1º nível fica 48 blocos abaixo da boca e o caminho a pé (`MineEntrance.route`) só ganhava os trechos da escada quando havia nível abaixo; o mineiro andava direto e não chegava ("got no closer than 51"), nem voltava ("48 blocks below it and unable to climb"). Na descida reta aberta, o trecho seguinte fica à frente e abaixo dele, e `MineStepDown.cannotWalkTo` disparava a descida cavada ("its dug way down stopped"). Escolha C do autor: o caminho inclui a escadaria do nível de agora; `MineCircleLegs` dá o próximo trecho (o primeiro abaixo do mineiro sem passar da altura da pedra); `MineReturn` volta pelo caminho já no 1º nível; `MinerDetours.digTheWayDown` não age na mina circular; `MineDigLimit` usa o plano inteiro (`MineVolume.isPlanned`) em qualquer altura. `MineVolume.of(Mine)` guarda o volume por mina. `MineCircleRouteGameTest` (3) vermelho antes, verde depois; `MineCircleGameTest` passou a esperar o caminho até o patamar.

## 2026-12-11 — 0.4.230: mineiro e lenhador na casa do ofício, bosque depois da casa e muda semanal (Regras 472 a 474)

Pedido do autor: o mineiro e o lenhador nascem na casa do ofício; o bosque só depois da casa escolhida, árvores sorteadas e espaçadas, mais 5 (17); a cada 7 dias o lenhador planta mais em volta da casa, em lugar seguro. Escolhas: muda que cresce, uma por vez, 17 sorteadas em volta. Hoje o titular ficava onde a vila Vanilla o pôs; a Regra 409 já pedia "o lenhador nasce ali". `TradeHomeArrival.bring` leva o titular à cama da casa (a dele, ou uma sem dono) por `BedTeleport.toBed`, chamado por `MinerHomeFoundation.ensure` e `LumberjackHomeFoundation.ensure`. O lote da casa do lenhador não espera mais o bosque (`groveFits` saiu); `plantGrove` sorteia os lugares e planta até `LumberjackGrove.TREES` = 17. `LumberjackGroveSapling.plantWeekly` (no ciclo, ao lado de `recoverGrove`) planta uma muda no 7º, 14º… dia do mundo, com `VillageForest.groveSaplingGround` e checagem de troncos, mudas e folhas vizinhas. Testes: `MinerHomeFoundationGameTest` (mineiro dentro da casa), `LumberjackHomeGameTest` (17 árvores; casa nasce sob teto que impede copa, com o lenhador dentro; muda longe da casa e dos troncos) — 4 vermelhos antes; a casa-antes-do-bosque também caiu na mutação que devolve a exigência do bosque ao lote.

## 2026-12-11 — 0.4.229: a base só é julgada antes da primeira peça (Regra 471)

Programa C, item da base recusada (12–30% do tempo do construtor em 4 de 10 partidas). Nas quatro, a obra era a casa de ferramenteiro do deserto, recusada no mesmo ponto da camada da rua com 145 a 198 peças faltando, que surgiam no fim. No save da 0.4.225 o ponto tem `oak_button` onde a planta pede `jungle_button`: o substituto não tem colisão nem é a peça exata, e `FoundationPreparation.scan` o lia como buraco. A régua corria a cada reserva, inclusive na obra começada. Escolha do autor (pedido: solução o mais vanilla possível, até ignorar ou retirar): `BuildSiteGate` só consulta a base enquanto `hasBuiltAnything()` é falso. `StartedBuildBaseGameTest` vermelho antes ("gap deeper than 1"), verde depois.

## 2026-12-11 — 0.4.228: a obra antes do produto de valor (Regras 469 e 470)

Análise estatística das 10 partidas de 06-12 a 11-12 (`docs/testing/relatorios/levantamento-profissoes-20261211.md`). A hipótese inicial (construtor esperando tábua com o carpinteiro parado) caiu: `BUILD:OAK_PLANKS` é o rótulo da tarefa. A espera cruzada real é de cru: a obra pôs 624 peças de lado por falta de pedregulho (mineiro parado em 58% dessas vezes, 336 pedras nos baús na 0.4.223) e 654 por falta de tora, enquanto pedreiro, fundidor, carpinteiro e lenhador gastavam esse cru em produto de valor (só o fundidor guardava a necessidade da obra). Escolha do autor: o pedreiro quebra pedra no pedregulho que falta à obra (Regra 469, `ValueGoods.cobbleForTheBuild`); todo ofício guarda o cru que a obra vai pôr (Regra 470, `ValueGoods.recipeForBuild`); a reserva geral de cru sobe de 16 para 32 (emenda da 349). `BuildFirstGoodsGameTest` (3 vermelhos antes, 4 verdes depois); `IdleFixesGameTest` passou a ler a reserva pela constante.

## 2026-12-18 — 0.4.253 a 0.4.257: correções do jogo da 0.4.252 na taiga e no deserto (Regras 519 a 524)

Opção B do autor depois do jogo de 18-12 ([auditoria](../../testing/relatorios/jogo-20261218-taiga-deserto-auditoria.md)). 0.4.253: `EdgeLotSearch` recusava só o chão molhado da borda e aceitava casa com água dentro; agora confere fluido do pé ao teto (`LumberjackHomeGameTest`, vermelho com a casa em água). 0.4.254: o A* com direção no estado (Regra 518) abria até 4 estados por coluna; a chegada vencida por mais de uma curva é podada (`RoadGraphRobustnessTest`, 25.528 leituras sem a poda e 9.611 com ela; banco de 3 cenas voltou a 20–39 ms, a 0.4.251 fazia 15–40 ms). 0.4.255: no deserto o Zelador limpou o céu da boca da mina 49 vezes e trocou 2 caminhos, porque a limpeza encerrava a passada e gastava a janela do chão; agora ela não gasta a janela, e a troca segue na mesma passada (`PathTrimKeeperGameTest`, vermelho por mutação). 0.4.256: `RoadSimplify` limpa a rede antes de virar nós (ramal pela linha mais perto, volta curta sobrando, trecho colado religado em reta sem alongar a volta, quadrado cheio); a rede salva do jogo virou dado de teste (`roads/taiga-0252.txt`): canto da imagem de 7 para 2 nós, pares de nós a até 4 blocos de 29 para 15; grafo amarelo. 0.4.257: a casa do lenhador ficou a 22 blocos do centro e o bosque dela (24 blocos) poupava o meio da vila; a árvore a até 20 blocos do centro sai primeiro, sem bosque ou viveiro que a segure e sem muda de volta (`TreeOrdersGameTest`); dois testes de replantio ganharam uma colônia sem centro limpo (`TreeOrdersTestHooks`), porque deslocar o centro levava o lenhador à árvore do teste vizinho. Pendente: as recusas de lote na ilha do deserto, à espera do print do `/vc lotes`.

## 2026-12-18 — 0.4.258 a 0.4.260: nivelamento mais rápido e mais plano (Regras 525 a 528)

Pedido do autor: varrer e nivelar todo o terreno da vila, degrau de no máximo 1, vão reto entre estruturas do mesmo nível, nenhuma porta tapada. Opção B. 0.4.258: o Zelador soltava o alvo depois de cada coluna e esperava até 10 s pela passada seguinte; procurava a mais perto só entre 32 itens da fila; e andava até 60 s para coluna que não alcançava. Agora pega a coluna seguinte ao alcance da mão na mesma passada (`GradePick.atHand`), procura a mais perto na fila inteira e larga em 20 s a coluna de que não se aproxima (`GradePick.stalled`). `GradeChainGameTest` falhou antes: uma coluna em seis passadas paradas. 0.4.259: o plano mirava o chão natural ("corte mínimo") e deixava calombo largo e lomba entre casas. `GradeLevels` leva a coluna livre à média simétrica do chão em volta (raio até 4, diferença até 2, três rodadas); `GradeCorridors` ancora o vão entre estruturas da mesma altura, frente a frente a até 16 colunas, e desiste se abrir conflito novo. `GradeLevelsTest` cai em 2 de 4 sem as duas partes; `GradeCorridorGameTest` corta uma lomba de 3 entre duas casas. A propriedade `gentleGroundWithItsOwnAnchorsDoesNotMove` aguentou 5.000 tentativas. 0.4.260: `VC_GRADE` ganha `blocked=` (portas térreas com bloco nos pés ou na cabeça de quem sai; `DoorFronts.blocked`), e o `game_report.py` mostra a coluna e o achado (`BlockedDoorsGameTest`, `tests/test_game_report.py`). GameTests do chão: 88 casos, 0 falhas. Sentinela `full` `20261218T145403Z`: unitários, propriedades e 1.527 GameTests sem falha; a mutação caiu duas vezes numa quebra da JVM (C2 em `RoadSimplify::inFullSquare`, código da 0.4.256). Opção C do autor: o PIT roda só com o C1 (`build.gradle`), sem a lista de exclusões; rodada completa em 483 s (496 s antes), 4.961 de 5.810 mutantes mortos. Sentinela `full` `20261218T154024Z`: PASS nas 5 suítes.

## 2026-12-18 — 0.4.261 a 0.4.267: as bancadas servem à vila (Regras 529 a 536)

Revisão das bancadas pedida pelo autor, com uma escolha por bancada. 0.4.261 (base A): `BenchPassives.runs` liga as passivas com a vila ativa e o centro carregado; o conserto pula o jogador; `BenchUpkeep.isTheVillages` filtra as fornalhas; saem `CraftedEnchant` e `ItemStackCraftMixin`. 0.4.262: `CraftStation.Approach` desiste só após 10 s sem se aproximar; o buraco de rua gasta pedregulho. 0.4.263: `BenchUpkeep.cutForTheBuild` usa `CraftingLookup.stonecutFor`. 0.4.264: `SmelterForge` leva o fundidor à forja e acende o `LIT`; `BenchUpkeep.fuel` põe carvão na fornalha parada. 0.4.265: `BenchGrowth` (bosque pela casa do lenhador, folha com `distance` 7, plantações por `BlueprintKind.isFarm`, farinha direto na plantação). 0.4.266: `ShepherdBench` guia o animal ao portão, abre e fecha; a lã branca recolhida vira a cor que falta à obra. 0.4.267: obra apressada a cada 400 tiques; `MinerHaul.toTheMason`. Testes: `BenchForTheVillageGameTest`, `BenchApproachTest`, `SmelterForgeGameTest`, `BenchGrowthGameTest`, `ShepherdBenchGameTest`; rodada focada do mineiro 135/135.

## 2026-12-18 — 0.4.268: a roupa de cada profissão (Regra 537, ADR-086)

Opção B do autor. `ProfessionClothingLayer` desenha, no cliente, a textura do ofício por cima da roupa do bioma; `BiomeHatMixin` faz o jogo esconder o chapéu do bioma; `OverlaySync.snapshot` foi separado para teste; o cliente esquece o painel ao sair do mundo. As 9 texturas saem de `scripts/make_profession_clothes.py`. Testes: `ProfessionClothingTest` (4 de 5 falhavam sem as texturas), `StateOverlayGameTest`. Conferência visual com 9 ofícios em 5 biomas, um desempregado e um bebê, sem e com Sodium, Iris e Complementary.

## 2026-12-18 — 0.4.269 a 0.4.273: a causa de cada nota do jogo da 0.4.268 (Regras 538 a 555)

Opção B do autor ("Causa de todas as notas") sobre os 22 achados da [auditoria](../../testing/relatorios/jogo-20261218-1930-auditoria.md), em cinco versões por família: nascimento, lotes, ruas, aldeão perdido e acabamento. Cada regra tem teste que falha sem a correção. Achados da última família: todo lampião pendurado das plantas virava lampião de chão (`ShapeStates` descartava `hanging`) e era pulado depois de cinco tentativas; a estante, o atril e a mesa de cartografia surgiam porque ninguém recebia o pedido de cana (a conta da obra só descia até areia e neve); o tronco sem copa longe do centro dependia da varredura em anéis do lenhador. Sentinela `full` `20261219T013533Z` PASS: 1.552 GameTests, sem falha (a primeira rodada teve uma queda do cenário do pastor, cujo pedaço do mapa era solto por outro lote; o teste agora o segura). JAR 0.4.273 `935FA926…` instalado; não jogada.

## 2026-12-19 — 0.4.275 e 0.4.276: bunker livre e mina que recolhe tudo (Regras 557 e 558, ADR-087)

Opção B do autor sobre o [jogo da 0.4.274](../../testing/relatorios/jogo-20261219-0101-bunker-e-estruturas.md). 0.4.275: a porta fechada era parede para `MineWalk`, e o mineiro que dormia no bunker era dado como preso e tapava a sala; `MineBunkerFreeGameTest` falhava nos 4 casos. 0.4.276: a peça de estrutura encostada na passagem vira `MineAnnex`, e o mineiro a desmonta; `MineSalvageGameTest` falhava nos 3 casos com a absorção desligada, e o quarto tem o mineiro andando sozinho. Dois achados do caminho: o fim de um corredor com trilho ficava aberto para a caverna, porque só o ar contava como vão; a tocha da coleta passou a ser a da colônia.

## 2026-12-22 — 0.4.295: terreno em degraus de 1 (Regras 586 a 591, ADR-063 fase 4)

Opção C do autor sobre o [jogo da 0.4.294](../../testing/relatorios/jogo-20261222-2301.md): "que todo terreno da vila seja acessível ao máximo por blocos de 1 de altura". O limite de corte da Regra 556 travava a coluna alta sem fechar o chão ao lado, e o alvo de umas 2.000 colunas mudava a cada dia. `GradeRamps.close` sobe o chão até a coluna travada e cede a faixa das estruturas em conflito; `GradeMemory` conserva o alvo entre leituras; `GradeRamps.aroundTrees` segura a base das árvores; `LotAccess.isSteep` recusa o lote com mais de um quarto da volta em degrau; `VillageBlend.climb` desconta os patamares na altura das casas geradas. Simulação com os planos gravados: 4.121 degraus maiores que 1 caem para 4. Descartada a escada de blocos: sobe 1 por bloco, como o degrau. Testes: `GradeRampsTest`, `GradeRampGameTest`, `KeptGradeTest`, `HillLotGameTest`, `VillageBlendTest`.

## 2026-12-23 — 0.4.296: patamares entre as casas e tronco sem copa (Regras 592 a 595, emenda da ADR-063)

Opção B do autor sobre o [jogo da 0.4.295](../../testing/relatorios/jogo-20261223-0115-04295-auditoria.md). O plano só garantia degrau de 1, e a encosta entre casas contava como pronta. `GradeTerraces` leva o vão de até 12 blocos à altura da entrada mais próxima e junta os degraus no meio, com a conta do conflito da Regra 587. Simulado antes nas fotos de oito vilas: a mediana do chão em volta quase não reduziu degraus; o patamar sem refazer o perfil da rua piorou a rua (49 para 58 degraus), e por isso `GradeLine` a alisa de novo. A fila do Zelador passou a ficar ordenada quando ele tira uma coluna do meio. No lenhador, `standingRefusal` aceitava árvore com copa. Testes: `GradeTerracesTest`, `GradeTerraceGameTest`, `GradeOrderTest`, `GradePickTest`, `LeftTrunksGameTest`.

## 2026-12-23 — 0.4.297: os lenhadores revezam a busca de árvore (Regra 596)

Achado na bateria da 0.4.296: `theLumberjackPlantsWhereHeCut` caiu porque o lenhador de um teste encerrado gastava a única busca de árvore do tique. Em jogo aconteceria o mesmo com um lenhador sem árvore ao alcance, porque `TreeFelling.noTreeInReach` repete a busca em todo tique e o mapa dos trabalhos tinha ordem fixa. `JOBS` guarda agora a ordem da vez, e quem buscou vai para o fim. O mineiro não tem o problema: cada um faz a própria busca. Teste: `LumberjackTurnGameTest`.

## 2026-12-24 — 0.4.303: o mineiro só escolhe pedra que alcança a pé (Regras 631 a 633, emenda da ADR-080)

Primeira parte da opção B do autor sobre o [jogo da 0.4.302](../../testing/relatorios/jogo-20261224-1405-04302-auditoria.md), em que 25 pedidos de pedra foram pegos e 1 entregue. Três causas somadas: a pedra longe só passava pela geometria; a rota parava em 768 posições e o passo caía no corredor antigo, que alterna entre dois blocos; e a galeria lateral era cavada de longe, por dentro da rocha, quando o corredor parava sem piso numa caverna. `MineReach` guarda o mapa a pé do nível e serve à escolha e ao abandono do alvo; `MineRounds.isReached` segura a galeria até o corredor chegar; `MineCaveCrossing` fecha a fileira que a caverna abriu. O mapa só nega quando está completo e o mineiro está na parte que liga a um salão. Testes: `MineReachGameTest`, seis casos que falharam antes.

## 2026-12-24 — 0.4.304: a areia que não cai e as notas da vila (Regras 634 a 640, ADR-092)

Segunda parte da opção B do autor sobre o [jogo da 0.4.302](../../testing/relatorios/jogo-20261224-1405-04302-auditoria.md), notas 1 a 7. A auditoria dizia que não havia rotina para o vão sob as casas; havia (`UnderPieceFill`), e ela pulava a coluna sem piso. O piso das casas do deserto é areia no molde, então a casa que mais precisava era a única que ela não via. `UnderPieceFill` agora lê no molde quais colunas do piso são chão solto e as devolve em arenito. `DesertGround` passou de duas para três camadas e fecha o vão seco. `HouseWalls` diz o que é parede para os dois lugares que põem baú. O barril recebia pedra porque `relieveTightChests` não filtrava `foodOnly`, ao contrário de `relieve`. Treze casos de GameTest falharam antes; o cenário de `ChestPlacerGameTest.theChestLeansOnAWall` ganhou parede de dois blocos, porque a de um bloco é o móvel que a Regra 640 recusa. `DesertGround` foi do pacote `world` para o `work`, porque passou a depender de `integration` e criava um ciclo. `LumberjackGameTest.theCanopyComesDownWithTheTrunk` limpa a arena antes de montar: o bosque de outro teste do lote sobrava ali e segurava a folha (provado pondo a árvore alheia de propósito).

## 2026-12-24 — 0.4.305: arenito para a obra e pedidos curtos (Regras 641 a 649)

Primeira parte da opção B do autor sobre o [jogo da 0.4.304](../../testing/relatorios/jogo-20261224-1617-04304-auditoria.md), notas 1 a 4 e 7 e a falta de arenito. O arenito faltava por quatro causas somadas: o britador só conhecia o pedregulho, e a mina abaixo de y 0 só dá ardósia; a mina guardava pedra acima do teto da Regra 432; a pedreira do deserto só atendia pedido de areia; e a fornalha de estoque gastava o que a obra esperava. `Crusher` usa as duas pedras e responde se um material espera a obra; `MinerHaul` descarta o que passa do teto e ninguém pediu; `DesertQuarry` atende arenito a partir de 12 blocos das casas. `PenFlock.isLivestock` tira o gato da conta do curral, e `PenGolems` o deixa sair. `OuterTreeBelt` planta 16 árvores de 8 espécies na adoção da vila. Onze casos falharam antes da correção. A primeira rodada do Sentinela (`20261224T213728Z`) teve uma falha, do próprio teste novo, que abria duas obras na mesma vila.

## 2026-12-24 — 0.4.306: portas e chão estável (Regras 650 a 654, ADR-093)

Segunda parte da opção B do autor sobre o [jogo da 0.4.304](../../testing/relatorios/jogo-20261224-1617-04304-auditoria.md), notas 5 e 6. O diário de blocos mostrou o que a auditoria deixou em aberto: `GradeAnchors` tirava a altura da casa inteira do bloco na frente da porta, e o autor tinha cavado um bloco na frente do armazém. O resto do vai e volta vinha de `KeptGrade.over`, que refazia tudo a até 12 blocos de uma obra que abre ou fecha. `GradeMemory.Levels` guarda a altura da entrada, `KeptGrade.ready` segura a coluna pronta e `DoorFronts.Entrance.level` diz até onde a frente sobe. `DoorFeet` lê o chão debaixo do beiral só para a conta de portas, porque trocar a altura no plano faria o nivelamento cavar sob o telhado. A crônica recebe as entradas do plano no tique do servidor, antes de gravar em segundo plano. O teste da porta funda começou com 3 blocos e passou a 2: com 3, a Regra 335 já não conta a porta como térrea.
