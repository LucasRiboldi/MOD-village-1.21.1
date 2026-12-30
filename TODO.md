# TODO

Organizado pelo cronograma da avaliação de qualidade (`docs/audit/2026-11-13-avaliacao-qualidade.md`, seção 5): uma
seção por fase, prioridade dentro dela (🔴 bloqueia o portão, 🟠 importante, 🟡 melhoria). Só o que está aberto: feito
sai daqui e vai para o commit e o `CHANGELOG.md`. Tamanho: P até 1 dia, M 2 a 4 dias, G uma semana ou mais.

- Os 214 abertos do TODO antigo foram triados em 13-11: 139 fechados com o motivo e 75 trazidos para cá; o registro
  está em `docs/technical/TODO-herdado-2026-11-13.md`.
- O TODO antigo inteiro, por jogo, está em `docs/archive/technical/TODO-ate-2026-11-13.md` (`grep`).

- [ ] 🔴 **Jogo da 0.4.347 (29-12, taiga), nota 66 contra 59: o autor escolheu a opção C (0.4.349 a 0.4.351, com ADR-112)** — [Auditoria](docs/testing/relatorios/jogo-20261229-2149-04347-taiga-auditoria.md)
  - [x] Sete filhotes mortos em arbustos de fruta doce colados numa casa (achado 1): 0.4.349, Regra 792.
  - [x] Moradores sem ofício presos no telhado, em cima dos altos-fornos da casa do armeiro (achado 2): 0.4.349, Regras 550 e 793.
  - [x] A plantação da vila ficou num paredão de cinco blocos: o nivelamento não a tratava como construção (achado 3): 0.4.350, Regra 794.
  - [x] A altura da porta foi medida em cima da abóbora de enfeite, e o chão subiu um bloco (achado 4): 0.4.350, Regra 795.
  - [x] Pedido novo: o enfeite de alçapão da taiga pode ser destruído para nivelar (achado 5): 0.4.350, Regra 796.
  - [x] O Fazendeiro larga a roça para cozinhar e o Mineiro do deserto não sai do bunker (achado 6): 0.4.348, Regras 780, 785 e 786.
  - [x] A pedreira do deserto trocava de lado da vila quando a caixa crescia, e o Mineiro andava 134 blocos: 0.4.351, Regra 803.
  - [x] Altura das casas lida do molde, a mesma conta no nascimento e no nivelamento: 0.4.351, Regra 797, ADR-112.
  - [x] O baú antigo do Fundidor, ao lado de uma cama, sumiu do estoque com 37 fornalhas e 200 vidros: 0.4.351, Regra 798.
  - [x] Reserva de 48 para baú e fornalha gastava o pedregulho: 74 fornalhas e 109 baús feitos. Agora são quatro: 0.4.351, Regra 799.
  - [x] Pastor, Lenhador e Zelador parados ou andando demais: 0.4.351, Regras 800 a 802.
  - [x] Trabalhador que dá meia-volta no meio do caminho, em todos os ofícios: 0.4.350, Regra 804.
  - [ ] 🟡 A mesma troca de destino à noite, no caminho de casa (`NightHome`), não foi medida.
  - [ ] 🟠 **O Pastor trava dentro da casa do pastor da taiga** (`taiga_shepherds_house_1`), em 265,73,263 e 265,73,265, com ovelha no quintal murado
    (`VC_SHEEP_WAIT reason=stationary`). Repetiu nas três simulações da 0.4.350 e da 0.4.351; na última, quatro resgates para o mesmo Pastor.
  - [ ] 🟡 Fundidor mais ocioso no deserto simulado (14% para 26% do expediente) com a reserva de quatro peças (Regra 799). Uma rodada só: conferir em jogo.
  - [ ] 🟡 Deserto simulado (0.4.351): três obras esperaram arenito, arenito liso e tora de carvalho até a peça surgir.
  - [ ] 🟠 **O lote limpo durante a obra não é o que a obra seguinte usa (Regra 761).** Na taiga simulada (0.4.350, quatro dias), nenhum dos sete
    lotes adiantados foi o escolhido, e quatro obras esperaram 374 s pelo corte das árvores, 20% do expediente do Construtor. No jogo da 0.4.347, sete
    esperas somaram 220 s de relógio. Causa: `LotAhead` procura no mapa de zonas livres (`BuildSiteScanner.freeLot`) e no começo da obra; `LotSeeking` procura
    por `findForFootprints`, com a fila já mudada pela obra pronta.
  - [ ] 🟡 Blocos surgidos sem fabricação: farinha de osso 880, chão moldado 828, chão de fundação 79, corantes 77, ingredientes de cozinha 12, baú 3.
- [ ] 🔴 **Jogar a 0.4.347 (29-12): os dez pontos da 0.4.343 estão feitos (Regras 776 a 791)** — [o que olhar](docs/releases/v0.4.347.md) · [Alternativas e escolhas](docs/technical/Alternativas-0.4.343-dez-pontos.md) · [Auditoria](docs/testing/relatorios/jogo-20261227-0238-04343-taiga-deserto-auditoria.md)
  - [ ] 🔴 Confirmar em vila de mais de 20 dias que o Mineiro e o nivelamento não travam mais (Regras 776 a 778).
  - [ ] 🟠 Conferir se o nivelamento anda sem os moradores sem ofício (Regra 788, no lugar da 697).
  - [ ] 🟡 O trecho a pé do Mineiro até a pedreira da superfície (Regra 780) não tem teste próprio.
  - [ ] 🟡 Desvio repetido do Mineiro, Zelador parado com rua por calçar e log grande demais (achados 11 a 13).
  - [ ] 🟡 Blocos surgidos sem fabricação: farinha de osso (30.656 e 11.152), terra arada, lavoura, relva, arenito liso (215), tora de carvalho (60), corantes, bambu e ferro cru (21).
- [ ] 🔴 **Pontos abertos depois da 0.4.336, opção C do autor (26-12): 0.4.341 a 0.4.343 prontas, esperam jogo.** Base: a 0.4.340 em quatro vilas simuladas de 4 dias ([comparação](docs/testing/relatorios/simulacao-20261227-04342-contra-04340.md)).
  - [x] Aldeões sem ofício: 16 de 33. A rua por arrumar abre vaga de Zelador (Regra 768, ADR-107).
  - [x] Fazendeiro sem cama: a troca de cama deixava uma livre para outro morador (Regra 767).
  - [x] Pastor fecha 7 de 20 tarefas, e a lã branca surgia no baú (Regra 769).
  - [x] Zelador passa 78% do dia andando (Regra 770). Na simulação: planície 72% para 38%.
  - [x] O preparo do terreno desfaz o bloco que o jogador colocou (Regra 771).
  - [x] Travadinhas de até 104 ms ao recalcular as ruas: ruas em pedaços e lote recusado fora por um minuto (Regra 772).
  - [x] Fundidor do deserto insistia na areia do mesmo barranco, 40 vezes na bancada (Regra 774).
  - [ ] 🟡 Plantação grande longe da pequena: na taiga simulada caiu a 25 blocos, e o fazendeiro anda entre as duas (trabalho 33% contra 62% com elas juntas). Falta o autor escolher se o lote da plantação deve puxar para perto da outra.
  - [x] Construtor preso longe da obra por dois dias (taiga simulada): a troca de peça zerava os prazos de caminhada (Regra 775).
  - [ ] 🟠 Pastor e Lenhador também ficam parados num canto, por até 3 minutos, e o Pastor da taiga perde 38% a 42% do dia (simulação). Falta achar a causa.
  - [ ] 🟠 Lenhador perde mais tempo na savana (26% para 32%) e no deserto (8% para 16%): desiste da árvore sem caminho e fica cerca de 75 s parado. Falta tora de acácia por mais tempo. Conferir no próximo jogo.
  - [ ] 🟡 Picos que ficaram fora deste ciclo: `BenchUpkeep` (717 ms na planície), `GroundKeeper` na primeira janela do mundo (até 514 ms), `IdleHelps` (180 a 300 ms, procura de tronco solto), `ColonyCycle_lumberjack` (173 ms) e `BedChoice` ao amanhecer (115 ms).
  - [ ] 🟡 `scripts/biome_report.py` quebra ao ler o `VC_TIME` versão 2 (`IndexError: no such group`): a leitura e a régua ainda usam os estados antigos.
  - [ ] 🟡 Três cactos de `desert_small_house_7` não acham apoio e seguram a obra por até um dia (bancada). Prioridade baixa.
  - Decisões do autor em 26-12: `big_house_mod.nbt` fica no JAR; o lugar dos cavalos espera; dos itens que surgem, só a lã branca passa a ser produzida.
  - [ ] 🟡 Criança parada embaixo da escada interna da casa grande (2 casos em 10 dias simulados), a dois blocos da cama. O resgate da noite funciona. Prioridade baixa.
- [ ] 🔴 **20 notas do jogo da 0.4.336 (26-12, taiga), nota 67 contra 63 na taiga anterior; opção C: 0.4.338, 0.4.339 e 0.4.340 prontas (Regras 753 a 766, ADR-106), esperam jogo** — [Auditoria](docs/testing/relatorios/jogo-20261226-1902-04336-taiga-auditoria.md).
  - [x] O nivelamento abre paredão de 3 em volta da praça: o plano a trata como parede de casa (notas 4 a 6). Conferir também a folga da mina.
  - [x] Árvore tirada deixa buraco por cerca de dois dias: o lado pronto só reabre com construção nova (notas 7 a 10).
  - [x] Folha encostada na casa fica: a caixa da rua passa por cima da casa (notas 11 a 17).
  - [x] Placa a meio bloco da parede quando há tocha na entrada (nota 18).
  - [x] Terra no quarto de casa com piso abaixo da rua: a casa era assentada pela porta, dois blocos alta demais, e o vão não era cavado (nota 19).
  - [x] Pedido novo: vila plana de uma estrutura até a próxima, com escadaria do próprio chão (notas 1 a 3; Regras 765 e 766, ADR-106).
  - [ ] Playtest 0.4.340: chão plano entre as casas desde o nascimento, degraus de 1 no meio do vão, e o Zelador dando conta do trabalho.
  - [x] 812 s sem obra: a roça recusada voltava antes da casa, e o lote esperava o corte das árvores (Regras 760 e 761).
  - [x] Muro de arenito travado, e pedreiro, fundidor, carpinteiro e lenhador sem pedido (Regras 762 a 764).
  - [ ] Playtest 0.4.339: tempo sem pedido desses quatro ofícios contra 66%, 75%, 42% e 50%; tempo entre uma obra e a seguinte.
  - [ ] 🟡 Pastor larga 12 de 20 tarefas; 16 de 33 adultos sem ofício.
  - [ ] Blocos surgidos sem fabricação (nota 20): farinha de osso 6.608, terra arada, lavoura e relva 894, aterro de lote 335, lã branca 122, corantes 87.
  - [x] Playtest 0.4.336: mina com casca em 19 cavernas, sem parada, e fazendas grandes 384 de 384 aradas.
- [ ] 🔴 **Jogo da 0.4.335 (26-12, savana e taiga no morro), notas 76 e 68; opção C pronta: 0.4.336 jogada e confirmada, 0.4.337 (Regras 751 e 752, ADR-105) espera jogo** — [Auditoria](docs/testing/relatorios/jogo-20261226-1558-04335-savana-taiga-auditoria.md).
  - [x] A escada da mina que cruza uma caverna fica sem piso e sem parede, e a retomada confere zero degraus: 152 tentativas iguais, 185 pedras no jogo inteiro (nota do autor, taiga).
  - [x] Mato sobre canteiro já arado da plantação grande não sai: 74 canteiros da savana sem planta (nota do autor).
  - [x] A mina parada para fundidor, carpinteiro, pedreiro e construtor: não há segunda fonte de pedra.
  - [ ] 🟡 14 adultos sem ofício na savana; dois moradores a dois blocos da cama sem entrar. (O item "o plano desfaz o que o jogador preenche" era leitura invertida de `VC_PLAYER_UNDO`; o caso real é o preparo do lote, Regra 771.)
- [ ] 🔴 **Jogo da 0.4.332 (26-12, taiga e neve), notas 57 e 59 contra 70 (régua 2); opção C pronta nas 0.4.333 a 0.4.335 (Regras 742 a 747, ADR-104), espera jogo** — [Auditoria](docs/testing/relatorios/jogo-20261226-1257-04332-taiga-neve-auditoria.md).
  - [x] 0.4.333: busca de árvore sem resultado repetia a cada tique: até 138 s de servidor em 236 s.
  - [x] 0.4.334: o plano abria degrau novo na encosta (Regras 745 e 746).
  - [x] 0.4.333: frente da porta 1 bloco abaixo do piso prendia o morador à noite.
  - [x] 0.4.333: alvo sem alcance voltava sempre à lista do fazendeiro.
  - [x] 0.4.335: a vila em morro nasce em patamares (Regra 747).
  - [x] Playtest 0.4.335: patamares agiram nos dois mundos (4 e 7 faixas) e todas as construções estão ligadas a pé.
  - [x] Playtest 0.4.334: degrau perto das casas caiu nos dois mundos, e houve lote nos dois.
- [ ] 🔴 **10 notas do jogo da 0.4.329 (26-12, savana), nota 65 de 100; opção C escolhida, em três versões** — [Auditoria](docs/testing/relatorios/jogo-20261226-0855-04329-savana-auditoria.md).
  - [x] 0.4.330: a casa com escada própria usa o pé da escada, em todas as plantas, Regra 731 e ADR-103.
  - [x] 0.4.331: cada dono com a sua metade da plantação e roça solta com um fazendeiro por vez, Regras 734 e 735.
  - [x] 0.4.330: placa logo acima da porta, mesmo com tocha, Regra 732.
  - [x] 0.4.330: chão na altura da terra arada até 3 blocos da fonte do canteiro, Regra 733.
  - [ ] Playtest 0.4.330 (mundo novo): casas com escada sem muro em volta, placa acima da porta, chão reto em volta dos canteiros com água.
  - [x] 0.4.331: bunker em todo nível da mina com salões, Regra 738.
  - [x] 0.4.331: o pastor confere a volta antes de ir, e a boca de caverna perto das casas é fechada, Regras 736 e 737.
  - [ ] Playtest 0.4.331 (mundo novo): fazendeiros separados, pastores na superfície, bunker em cada altura da mina. Medir o tempo parado do fazendeiro.
  - [x] 0.4.332: leitura do plano de alturas, relatório e foto do terreno em pedaços de até 8 ms por tique, Regra 739. A travada vinha da releitura do plano, e não da busca de lote.
  - [x] 0.4.332: custo de cada ofício e rotina no log (`VC_COST_TICK`), Regra 740.
  - [x] 0.4.332: fazendeiro, lenhador e Zelador fazem primeiro o que está a até 16 blocos, Regra 741.
  - [ ] Picos que a medida nova achou, na simulação da savana: `RoadGraphRefresh` até 104 ms, `StrandedEscape` até 90 ms e `ColonyCycle` até 89 ms num tique. Passar para pedaços (Regra 739).
  - [ ] Playtest 0.4.332 (mundo novo): soluço ao abrir e terminar obra, tempo andando dos três ofícios (era 71%, 67% e 62%) e os maiores picos do `VC_COST_TICK`.
  - [ ] Sem causa provada: fase `workers` mais pesada com a vila grande (medir no `VC_COST_TICK`), alto-forno sem material (748 s), lenhador na água.
  - [ ] Blocos surgidos sem fabricação: farinha de osso 3.904, lã branca 180, corantes 102, baú 5.
- [ ] 🔴 **5 notas do jogo da 0.4.326 (26-12, savana); opção C escolhida, em três versões** — [Auditoria](docs/testing/relatorios/jogo-20261226-0345-04326-savana-auditoria.md).
  - [x] 0.4.327: água da vila com parede, poça pequena tapada, dia da colônia, corte que respeita a água e Zelador sem cota, Regras 722 a 726 e ADR-102.
  - [x] Playtest 0.4.327: confirmadas em jogo as Regras 722, 723, 724 e 726. A 725 não teve caso.
  - [x] 0.4.328: faixa reta de 8 blocos na encosta e entre vizinhas, piso de tora em pé como chão e anel reto nas peças pequenas, Regras 727 a 729.
  - [ ] Playtest 0.4.328: Regra 727 confirmada. Falta o entorno dos canteiros (729) e zerar as paradas dentro da `savanna_small_house_7` (728: de 23 para 11).
  - [x] 0.4.329: chão em volta das casas nasce reto, até 8 blocos, na criação do mundo, Regra 730.
  - [x] Playtest 0.4.329 (mundo novo): o chão nasce reto, mas na altura errada nas casas com escada própria.
  - [ ] Blocos surgidos sem fabricação: farinha de osso 1.536, lã branca 213, tora de acácia 17, corantes 6.
- [ ] 🔴 **4 notas do jogo da 0.4.323 (26-12, taiga); opção B escolhida, em duas versões** — [Auditoria](docs/testing/relatorios/jogo-20261226-0050-04323-taiga-auditoria.md).
  - [x] 0.4.325: folha longe das construções, madeira certa na receita, pouso no chão e busca de árvores numa passada, Regras 716 a 719 e ADR-100.
  - [ ] Playtest 0.4.325: obra sem esperar carvalho com outra madeira no baú. As folhas (718) e a busca de árvores (719) foram confirmadas no jogo da 0.4.326.
  - [x] 0.4.326: mina nova com dono próprio e níveis abertos de cima para baixo pelos ajudantes, Regras 720 e 721 e ADR-101.
  - [ ] Playtest 0.4.326: `reason=mine_owner` no começo da obra do segundo arco; dono dormindo na casa do arco; salões de cima completos com dois mineiros.
  - [ ] Sem causa provada: carpinteiro à espera do defumador (1.640 s), casa do armeiro com 77 de 86 peças, morte por sufocamento na casa do cartógrafo.
  - [ ] Blocos surgidos sem fabricação: farinha de osso 12.256, lã branca 151, corantes 127, cama branca 7, baú 3.
- [ ] 🔴 **9 notas do jogo da 0.4.318 (25-12, deserto); opção C escolhida, em quatro versões** — [Auditoria](docs/testing/relatorios/jogo-20261225-1846-04318-deserto-auditoria.md).
  - [x] 0.4.319: bunker no primeiro nível com salões, areia solta sobre a escada da mina e casa nova a 3 blocos das originais, Regras 702 a 704 e ADR-098.
  - [ ] Playtest 0.4.319: quatro salões e bunker no primeiro nível; escada que não para embaixo da areia; nenhuma casa nova encostada nas originais.
  - [x] 0.4.320: contagem dos baús em um minuto, oficina que para na meta e estoque só do que a vila usa, Regras 705 a 707.
  - [ ] Playtest 0.4.320: laje de carvalho parando perto de 48; nenhum item de mar, Nether ou End no baú sem obra que o peça; ócio do pedreiro e do fundidor.
  - [x] 0.4.321: chão reto na altura da porta a até 8 blocos de cada construção, Regra 708.
  - [ ] Playtest 0.4.321: nenhum degrau a até 8 blocos das casas em chão plano, depois de 2 a 4 dias; contar de novo as colunas mexidas à mão.
  - [x] 0.4.322: vala atrás do chão do jogador (709), tijolo do vaso (710), morador sem cama no vale (711), bosque replantado na areia (712), fundidor busca areia (713).
  - [x] 0.4.323: lista única dos itens que a vila cria, com os nomes da 26.3 (714, ADR-099).
  - [x] 0.4.324: toda variação de madeira, pedra e cor que sai do que a vila recolhe (715, emenda da ADR-099).
  - [ ] Playtest 0.4.324: baús com peças das árvores e pedras recolhidas e camas de várias cores; nenhum baú cheio só de variação; obra sem esperar material gasto em variação.
  - [ ] Playtest 0.4.323: nenhum item fora de `docs/technical/Itens-da-vila.md` feito pelas oficinas; nenhuma obra parada por peça.
  - [ ] Playtest 0.4.322: sem vala ao lado do chão nivelado à mão; ninguém no fundo do vale de manhã; vaso com planta posto; bosque replantado; pedreiro e fundidor com menos de 15% de ócio e bloqueio.
  - [ ] Fazendeiro parado em 52, 95, 275 (827 s) e mineiro parado em 158, 88, 319 (429 s) no jogo da 0.4.318: causa não encontrada.
  - [x] `terrain_evolution.py`: aceitar o caminho do save em `--mundo` e medir o chão a pé a partir de uma rua.
  - [ ] Blocos surgidos sem fabricação: farinha de osso 8.272, itens de criaturas e do mar cerca de 1.590, lã branca 155, cana 90, corantes 66, arenito liso 18.
- [ ] 🔴 **Playtests do ciclo da opção C do autor (19-12)** — [plano](docs/technical/Plano-0.4.280-opcao-C.md), [ADR-088](docs/decisions/ADR-088-guarda-unica-de-travamento.md), [causas](docs/testing/relatorios/jogo-20261219-1320-causas.md). Uma versão por item:
  - [x] 0.4.280: aldeão sem cama é resgatado, pastor com animal na corda tem prazo e `VC_BED_LOST` registra a perda da memória (Regra 572).
  - [ ] Playtest 0.4.280: confirmar o resgate no deserto com falta real de camas.
  - [x] 0.4.281: o mineiro desobstrui a passagem ou libera o ramal quando o prazo vence (Regra 573).
  - [ ] Playtest 0.4.281: confirmar a passagem no deserto e medir o trabalho do mineiro. O aceite do plano é superar 60%.
  - [x] 0.4.282: boca da mina e casa do mineiro ligadas à rua, com teste de subida de 40 blocos na mesma tarefa (Regra 574).
  - [ ] Playtest 0.4.282: confirmar que o Zelador conclui o calçamento da encosta e o mineiro chega ao arco. Cobrir o cenário sem ligação possível em teste próprio.
  - [x] 0.4.283: rua que falhou espera mudar o chão no ponto bloqueado ou virar o dia do jogo (Regra 575).
  - [ ] Playtest 0.4.283: medir menos de 20% de falhas no `VC_ROAD_TRACES` e média de montagem abaixo de 100 ms no `VC_COST_ROADS`.
  - [x] 0.4.284: lenhador confere o acesso, põe a árvore sem caminho em espera e busca outra com o mesmo pedido (Regra 576).
  - [ ] Playtest 0.4.284: medir menos de 25% de tarefas de madeira largadas no deserto e conferir as pausas em `VC_LUMBER_TREE_WAIT`.
  - [x] 0.4.285: `VC_STUCK` distingue o vai e volta do sono. Só o mineiro refaz o caminho e põe o alvo em espera se ainda estiver travado (Regra 577, ADR-088).
  - [ ] Playtest 0.4.285: cruzar `VC_STUCK` com os diários no deserto. Conferir se o mineiro chega pelo caminho refeito ou trabalha em outra pedra, e se as pausas normais ficam fora do registro.
  - [ ] ADR-088: decidir as próximas profissões e os degraus de devolução da tarefa e resgate após a evidência em jogo.
  - [x] 0.4.286: o pedreiro repõe a reserva, a coleta de cana e areia ganha tempo e o Zelador usa o portão do curral (Regra 578).
  - [ ] Playtest 0.4.286: reposição do pedreiro e vidro com areia produzida na taiga observados. Ainda falta ver a reposição com obra esperando o vaso, a coleta de cana e areia perto da obra e o Zelador atravessando o portão do curral pequeno vazio no deserto. [Auditoria](docs/testing/relatorios/jogo-20261220-1608-04286-auditoria.md)
  - [x] 0.4.287: o mineiro e o pedreiro refazem o caminho e dormem na mesma cama sem soltar a reserva (Regra 579, `MinerBedLossGameTest`).
  - [ ] Playtest 0.4.287: mineiros e pedreiros dormiram na taiga e no deserto. Falta seguir a reserva durante uma passagem bloqueada que reabre. Dois aldeões sem ofício perderam uma cama intacta e livre. [Auditoria](docs/testing/relatorios/jogo-20261220-1945-04287-biomas-auditoria.md#achados-por-prioridade)
- [ ] 🔴 **Playtest da 0.4.295, terreno em degraus de 1 (opção C, Regras 586–591)** — em mundo novo, de preferência em montanha: andar pela vila inteira subindo 1 bloco por vez; casas vizinhas com rampa entre elas; árvore sem pedestal nem raiz no ar; nenhuma cratera de novo (Regra 556). No `VC_GRADE`, `walls=` perto de zero e `pending=` caindo todo dia (na 0.4.294 foi de 7.303 para 5.053). Contar as recusas `STEEP` no `/vc lotes`: se faltar lote na montanha, subir o corte de um quarto da Regra 590.
- [ ] 🔴 **Mineiro trava na descida e larga a tarefa (jogo da 0.4.294)** — em y≈88, 8 de 16 `COLLECT_STONE` largadas e 293 `VC_STUCK`. Pedido do autor: minerar sempre e, chegando ao fundo, ir para o lado e voltar minerando para cima.
- [ ] 🟠 **Bunker em cada área aberta da mina (pedido do autor no jogo da 0.4.294)** — antes de descer de novo, a área aberta ganha o seu bunker.
- [ ] 🟠 **Defumador feito sem parar (jogo da 0.4.294)** — 108 linhas `The colony made 1 minecraft:smoker`, cada uma gastando 4 troncos e 1 fornalha, entre 21:42 e 23:00. Achar quem pede de novo e para onde vão as peças.
- [ ] 🟡 **Área cercada fora do plano de alturas** — na simulação, 22 de 27 portas ficaram ligadas a pé, com ou sem a rampa. As outras 5 parecem cercadas por áreas fora do plano; conferir em jogo.
- [ ] 🟠 **Playtest da fornalha e do carvão na 0.4.294** — criar ou abrir o mundo com comandos liberados. Pôr ferro cru na fornalha de uma casa da vila, sem combustível, e ver se ela acende e termina. Conferir se o estoque de carvão para em 16 e se ainda saem tochas para as obras. Se faltar tocha por causa da reserva (`above the reserve of 16` no log), baixar o número da Regra 584.
- [ ] 🟡 **Procedência da arte (DEC-111)** — declarar o uso de IA no README e inventariar texturas, ícone e estruturas. O autor decidiu em 26-12: `big_house_mod.nbt`, cópia editada de uma casa do jogo, fica no JAR, e o inventário diz de onde ela veio.
- [ ] 🔴 **2 notas do segundo jogo da 0.4.312 (25-12, savana, 35 dias); opção C escolhida, em quatro versões** — [Auditoria](docs/testing/relatorios/jogo-20261225-1415-04312-savana-auditoria.md). A mina só desce depois de cavar o nível inteiro; a margem nasce com faixa de areia de 1 a 4 blocos.
  - [x] 0.4.315: escada da mina até o fundo, minério na altura dele e margem natural, Regras 692 a 694 e ADR-096.
  - [ ] Playtest 0.4.315: a escada chega ao fundo antes dos salões; ferro, ouro e diamante nos baús; margem do lago sem faixa de areia posta pela vila.
  - [x] 0.4.316: segundo lenhador quando a obra espera madeira, Regra 695.
  - [ ] Playtest 0.4.316: `VC_HIRED ... trade=LUMBERJACK` com a obra parada por madeira; os dois lenhadores em árvores diferentes.
  - [x] 0.4.317: cama do filho na vila inteira, sem ofício no nivelamento e volta a seco, Regras 696 a 699 e ADR-097.
  - [ ] Playtest 0.4.317: moradores acompanham as camas (`VC_CHILD_BED`); quem está sem ofício trabalha no chão; menos resgates na água.
  - [x] 0.4.318: casca em toda a escada da mina e histórico do terreno com quem mexeu em cada coluna, Regras 700 e 701.
  - [ ] Playtest 0.4.318: escada com a pedra da mina até o fundo; `/vc terreno_historico medir` conta as colunas que o jogador mexeu.
  - [ ] Dois baús fora do alcance.
- [ ] 🔴 **13 notas do jogo da 0.4.312 (25-12, deserto), foco no nivelamento; opção B escolhida, em duas versões** — [Auditoria](docs/testing/relatorios/jogo-20261225-1057-04312-auditoria.md). Nivelar por lateral de estrutura, base nunca cavada, registro de 3 dias, quadrados coloridos, histórico com edições do jogador, casca na escada da mina e mina abaixo de y 39.
  - [x] 0.4.313: base inteira, escada até a vizinha, nada além de 16 blocos e frente da porta, Regras 685 a 688.
  - [ ] Playtest 0.4.313: chão reto colado em cada casa, também depois de uma obra ao lado; nada mexido longe das construções.
  - [x] 0.4.314: registro por lado, um trabalhador por lado e quadrados coloridos, Regras 689 a 691.
  - [ ] Playtest 0.4.314: quadrados vermelhos, laranja e brancos com `/vc grafos ligar`; dois aldeões nunca no mesmo lado; `resting=` no `VC_GRADE_SIDES` subindo a cada dia.
  - [ ] Das 13 notas, ainda sem correção: histórico do nivelamento com as edições do jogador, casca na escada da mina e mina abaixo de y 39.
- [ ] 🔴 **1 nota do jogo da 0.4.310 (25-12, taiga); opção B escolhida, em duas versões** — [Auditoria](docs/testing/relatorios/jogo-20261225-0308-04310-auditoria.md).
  - [x] 0.4.311: abate dos porcos, visita ao curral, lã nos baús da vila e raposa fora do curral, Regras 676 a 679.
  - [ ] Playtest 0.4.311: perto de quatro adultos de cada espécie a partir do terceiro dia; `VC_CULL` no log; mais carne assada que moradores; nenhuma raposa no curral.
  - [x] 0.4.312: mineiros presos na caverna, queda na rota de fuga, Lenhador no teto de troncos e nivelamento que chamava mineiro, Regras 680 a 684.
  - [ ] Playtest 0.4.312: nenhum mineiro parado embaixo do primeiro nível; `VC_DETOUR_FLOAT` no log; nenhum tronco no chão com 640 guardados.
- [ ] 🔴 **7 notas do jogo da 0.4.308 (25-12, planície nevada); opção B escolhida, em duas versões** — [Auditoria](docs/testing/relatorios/jogo-20261225-0002-04308-auditoria.md).
  - [x] 0.4.309: mina no lago, mineiros à espera da escada e mineiros presos na mina velha, Regras 668 a 670.
  - [ ] Playtest 0.4.309: a boca da mina fica no lugar quando a escada passa por um lago; mais de um mineiro cavando; ninguém embaixo da mina velha.
  - [x] 0.4.310: notas 1, 2, 3 e 5, madeira descascada e arenito liso, Regras 671 a 675 e ADR-094.
  - [ ] Playtest 0.4.310, na neve: poços da fazenda e curral sem gelo nem neve; chão limpo por igual em volta da tocha; casas sem neve dentro; abóboras recolhidas; madeira descascada feita na oficina.
  - [ ] Dois aldeões sufocados.
  - [ ] Blocos surgidos sem fabricação: neve (730), camada de neve (432), gelo azul (42), gelo compactado (41), madeira de pinheiro descascada (207).
  - [ ] A tabela de alcance do `terrain_report.py` marca uma coluna só quando o centro da vila não é pisável.
  - Notas 4, 6 e 7 (fornalha transparente): conflito entre os pacotes Redstone Tweaks e Nautilus3D, fora do mod.
- [ ] 🔴 **12 notas do jogo da 0.4.306 (24-12, deserto em morro); opção B escolhida, em duas versões** — [Auditoria](docs/testing/relatorios/jogo-20261224-1934-04306-auditoria.md).
  - [x] 0.4.307: chão e mina (2 a 6, 8, 10 a 12 e os baús altos), Regras 655 a 661.
  - [ ] Playtest 0.4.307: chão sem planta no ar, feno nem vaso; muda que acompanha o chão; degrau de arenito no deserto; escada da mina sem buraco; galeria e salão fechados onde cruzam caverna; nenhum baú armadilhado novo no estoque.
  - [x] 0.4.308: ruas (7 e 9), colheita do mato (1), Pastor preso, madeira da obra e árvore mais perto, Regras 662 a 667.
  - [ ] Playtest 0.4.308 (25-12: quatro lados com rua, árvores a 47 blocos em média, Pastor de 57% para 14% de tempo perdido): falta ver o Fazendeiro colhendo cacto, bambu, bagas e mel, na taiga ou no deserto.
  - [ ] Conferir com o autor a troca de árvore a 40 blocos (16 com a obra pedindo tora) e a colmeia de bancada fora da colheita: escolhas do agente.
  - [ ] Achados sem nota: animais que fogem; 8.685 blocos nivelados em lote quando a obra abre; Mineiro que dorme por teleporte; cinco ofícios acima de 15% de tempo perdido.
  - [ ] Blocos surgidos sem fabricação: farinha de osso 7.760, itens de criaturas cerca de 1.560, tronco de carvalho 193, lã branca 38, corantes 168.
- [ ] 🔴 **7 notas do jogo da 0.4.304 (24-12, deserto); opção B escolhida, em duas versões** — [Auditoria](docs/testing/relatorios/jogo-20261224-1617-04304-auditoria.md).
  - [x] 0.4.305: material e pedidos curtos (1 a 4, 7 e a falta de arenito), Regras 641 a 649.
  - [ ] Playtest 0.4.305 (24-12: arenito não faltou, armazém de 5 baús usado, nenhum gato no curral; falta conferir velas e árvores de fora): obra de arenito sem parar por material depois de y 0, areia cavada a mais de 12 blocos das casas, gato fora do curral, até 4 velas por cor, armazém novo com pilhas de 5 baús, 16 árvores de fora da vila.
  - [ ] Conferir com o autor a quantidade de árvores de fora: 2 de cada espécie foi escolha do agente.
  - [x] 0.4.306: portas e chão (5 e 6), Regras 650 a 654, ADR-093.
  - [ ] Playtest 0.4.306 (24-12: vai e volta em 80 de 6.001 colunas; uma porta ainda acusada no fim): cavar na frente de uma porta sem o chão em volta descer, chão plano que não sobe e desce perto de obra, entrar em toda casa a pé, `closed=` do `VC_GRADE` igual à conta da medição do terreno.
  - [ ] Vila mais plana: no jogo da 0.4.304 o autor mexeu em 2.447 colunas, quase sempre baixando 1. A 0.4.306 não trata disso. No jogo dela foram 1.465 colunas, ainda quase sempre baixando 1; decidir com o autor.
  - [ ] Blocos surgidos sem fabricação: arenito liso 805, lã branca 199, tronco de carvalho 132, itens de criaturas 2.516, corantes 46.
- [ ] 🔴 **9 notas do jogo da 0.4.302 (24-12, deserto); opção B escolhida, em duas versões** — [Auditoria](docs/testing/relatorios/jogo-20261224-1405-04302-auditoria.md).
  - [x] 0.4.303: mina (8, 9), Regras 631 a 633.
  - [x] Playtest 0.4.303 (24-12): a mina foi de y 34 a y -14. Critério: mineiros sem vai e volta no nível mais fundo, galeria com piso onde cruza caverna, mais pedidos entregues que largados.
  - [x] 0.4.304: vila (1 a 7) e barris, Regras 634 a 640, ADR-092.
  - [ ] Playtest 0.4.304: jogada em 24-12 sem reincidência; falta exercitar o barril de comida e o piso das casas. Critério: areia que não cai, piso das casas do deserto, baú na parede, casa sem água, acácia inteira, grafo em cima do chão, barril só com comida.
  - [ ] Achados sem nota: 360 recusas do Construtor sem lugar de pé; sete ofícios acima de 15% de tempo perdido.
- [ ] 🟡 **Blocos que surgiram sozinhos no jogo da 0.4.302: buscar fabricação** — farinha de osso 5.568, terra arada 588, mudas 576, arenito liso 230, grama 212, tronco de carvalho 57, lã branca 39, corantes 28. Sem rota e parando a obra: atril, estante, mesa de flechas, mesa de cartografia e pepino-do-mar. [Auditoria](docs/testing/relatorios/jogo-20261224-1405-04302-auditoria.md).
- [ ] 🟡 **`scripts/time_ledger.py` quebra no console do Windows** — `UnicodeEncodeError` no sinal de maior ou igual sem `PYTHONIOENCODING=utf-8`.
- [ ] 🔴 **19 notas do jogo da 0.4.298 (24-12, taiga); opção C escolhida, [plano](docs/technical/Plano-0.4.299-opcao-C.md)** — causas e soluções na [auditoria](docs/testing/relatorios/jogo-20261224-0109-04298-auditoria.md).
  - [x] 0.4.299: mina e sono (Regras 604 a 610).
  - [ ] Playtest 0.4.299: arco livre, segunda mina, bunkers com cama e sem água, todos dormindo. Antes era: Mina e sono (3, 4, 5, 8, 15, 17): bloco no vão do arco (`MineFloor.patch`), segunda mina que nunca abre (`SecondMineCamp` parte de cima do poço), mina terminada sem ramal novo e com mineiro novo, água pela fuga no bunker, bunker sem cama, folga que troca de cama de noite.
  - [x] 0.4.300: terreno e ruas (Regras 611 a 618).
  - [ ] Playtest 0.4.300: aldeões espalhados, 3 blocos planos, rua só de caminho, portas a pé, `medir 5`. Antes era: Terreno e ruas (1, 6, 7, 10, 14, 16, 19): faixa plana de 3 blocos e escada reta em volta das estruturas e do curral grande, setor por trabalhador, só bloco de caminho na linha do grafo, árvore inteira quando o lote rebaixa o chão (`LotTerraform.cutRing`), histórico periódico, a porta -3018, 76, 3388.
  - [x] 0.4.301: profissões (Regras 619 a 626).
  - [ ] Playtest 0.4.301: dois construtores com 40 moradores, artesãos no chão, até 15% de tempo perdido por ofício, árvore cortada de longe, tábua suficiente para a primeira casa.
  - [x] Estoque (9, 11, 12, 13, 18): armazém da Regra 433, barril para comida, baú de ofício só com itens do ofício, tipos juntos, teto da Regra 432 e meta de carne. Feito na 0.4.302 (Regras 432, 433 e 627 a 630).
  - [ ] Playtest 0.4.302: baú de ofício sem item alheio depois de um dia, comida nos barris e abaixo de 640 de cada, armazém em corredor empilhando, uma carne por morador.
  - [ ] Achados sem nota: 7.257 perdas de cama (`VillageFoundation.giveHome` grava cama ocupada), 1.329 blocos no vai e volta entre rotinas, um construtor só para 76 moradores, vagas acima da demanda, `LotTerraform` e lenhador fora do diário de blocos.
- [ ] 🟡 **Blocos que surgiram sozinhos no jogo da 0.4.298: buscar fabricação** — farinha de osso 104.416, terra moldada 2.737, ferro cru 666, argila 568 e bola de argila 384, trigo 320, fragmento de prismarinho 303, carvão 265, lã branca 263, corantes 210, favo 158, bambu 85. O ferro e o carvão surgem porque a mina acabou. [Auditoria](docs/testing/relatorios/jogo-20261224-0109-04298-auditoria.md).
- [x] **Profissões e materiais, pontos 9 a 14 já escolhidos em 23-12** — feitos na 0.4.301 (Regras 619 a 625). [Escolhas](docs/testing/relatorios/jogo-20261223-1944-04297-auditoria.md#escolhas-do-autor-23-12).
- [ ] 🟡 **Paredão na beira de vale longe das casas** — a Regra 598 não aterra o vale, e a simulação deixa 2.599 degraus de 2 ou mais no plano, contra 1.430 com aterro. Conferir em jogo se algum fica no caminho. [Auditoria](docs/testing/relatorios/jogo-20261223-1944-04297-auditoria.md).
- [x] **O construtor larga peça durante a viagem até a obra (jogo da 0.4.297)** — 71 peças; `BuilderWork` conta 200 tiques mesmo quando ele se aproxima. Corrigido na 0.4.301 (Regra 619). [Auditoria](docs/testing/relatorios/jogo-20261223-1944-04297-auditoria.md).
- [ ] 🟠 **O animal sobre a horta do curral não conta como dentro (jogo da 0.4.297)** — 1.403 das 1.623 linhas `GATE_RETRY`; e lã de sobra aparece como bloqueio do pastor. [Auditoria](docs/testing/relatorios/jogo-20261223-1944-04297-auditoria.md).
- [ ] 🟠 **Lenhador repete árvore sem acesso (jogo da 0.4.297)** — duas árvores que cresceram de novo somam 181 das 329 esperas. [Auditoria](docs/testing/relatorios/jogo-20261223-1944-04297-auditoria.md).
- [ ] 🟠 **Mineiro solta a tarefa a poucos blocos do ponto seguinte (jogo da 0.4.297)** — falta registrar o bloco que impede o passo. [Auditoria](docs/testing/relatorios/jogo-20261223-1944-04297-auditoria.md).
- [ ] 🟡 **Alto-forno surge do nada com o ferro chegando, e tocha sem carvão acima da reserva (jogo da 0.4.297)** — [Auditoria](docs/testing/relatorios/jogo-20261223-1944-04297-auditoria.md).
- [ ] 🟡 **Blocos que surgiram no jogo da 0.4.297** — buscar fluxo: farinha de osso 6.800, trigo 192, corantes 112, lã branca 103, cana 32, tocha 9, bambu 6, argila 4, vidraça 1, alto-forno 1.
- [ ] 🟡 **`terrain_report.py` mede acesso a partir de um ponto fechado** — no jogo da 0.4.297 o centro caiu num pedaço de 25 colunas e o relatório deu 0%.
- [ ] 🟠 **Fazendeiro parado longe da plantação (jogo da 0.4.295)** — 27 tarefas soltas por um só; onze delas parado em -5386, 70, -1341. Falta evidência da causa. Bloco surgido sozinho neste jogo a trocar por produção: farinha de osso 2.656, lã branca 132, corantes 57.
- [ ] 🟠 **O plano do terreno muda quando o mundo reabre** (achado em 24-12, no código desde a 0.4.298). A memória do plano (`GradeMemory`, Regra 588) some ao fechar o mundo, e o plano refeito sobre o chão já nivelado ainda quer mexer em algumas colunas de 1 bloco: aconteceu nas 16 posições possíveis da grade de 4 em 4 (Regra 599), quase sempre fora do vão entre casas. Dentro do vão só na posição 0,1, com 3 colunas; era o que derrubava `GradeTerraceGameTest.theSlopeBetweenTwoHousesBecomesTwoTerraces` de vez em quando. A arena do teste agora nasce sempre no canto da grade, então o teste **não cobre** esse caso. Conferir no jogo se o `pending` do `VC_GRADE` sobe depois de reabrir o mundo.
- [ ] 🟠 **Playtest de terreno e fazenda na 0.4.293** — gravar o primeiro quadro com `/vc terreno_historico ligar` e outro após o nivelamento com `/vc terreno_historico medir`. Conferir a irrigação ao amanhecer e a retomada do carvão na Savana. Na Taiga, observar se a horta só cresce com obra aprovada, se os dois fazendeiros adubam pés distintos na mesma rodada e se a escada permanece com a passagem livre. [Auditoria da 0.4.289](docs/testing/relatorios/jogo-20261221-2011-04289-savana-taiga-auditoria.md)
- [ ] 🟠 **Playtest do Pastor na 0.4.293** — na Savana e na Taiga, acompanhar uma tosquia com uma ovelha bloqueada e outra acessível. Conferir se o mesmo Pastor entrega a lã e conserva o pedido. Cruzar `VC_SHEEP_WAIT` com `SHEARED` no diário e medir as devoluções e o tempo bloqueado com demanda. [Linha de base](docs/testing/relatorios/levantamento-profissoes-20261221-04289.md)
- [ ] 🟠 **Playtest do Lenhador na 0.4.293** — na Savana e na Taiga, seguir um lenhador que perdeu o acesso depois de reservar a árvore. Conferir se ele deixa a primeira em pé, se corta outra com o mesmo pedido e se volta a considerar a primeira quando o caminho abre e a espera termina. Cruzar `VC_LUMBER_TREE_WAIT`, `FELLED_TREE`, devoluções da tarefa e tempo bloqueado com demanda. [Linha de base](docs/testing/relatorios/levantamento-profissoes-20261221-04289.md)
- [ ] 🟠 **Playtest do Construtor na 0.4.293** — nos mesmos saves da Savana e da Taiga, acompanhar uma obra com peça sem acesso. Conferir se o mesmo Construtor deixa a peça em espera e avança nas que alcança. Comparar os adiamentos `SET_ASIDE` e a perda com demanda no `VC_TIME`. [Linha de base](docs/testing/relatorios/levantamento-profissoes-20261221-04289.md)
- [ ] 🟠 **Playtest das nove profissões após a 0.4.289** — Savana e Taiga já têm linha de base. Repetir as medições nessas colônias na 0.4.293 e coletar dados nos demais biomas com colônia ativa. Guardar o diário e os recortes de `VC_TIME v2`. [Levantamento](docs/testing/relatorios/levantamento-profissoes-20261221-04289.md)
- [ ] 🟠 **Playtest da mina na 0.4.288** — no deserto, conferir a água e a lava do lado de fora e seguir um mineiro pela escada antiga quando o arco mudar. Na nevada, acompanhar as tarefas devolvidas após a fusão e identificar quem continuou no túnel. [Auditoria de biomas](docs/testing/relatorios/jogo-20261220-1945-04287-biomas-auditoria.md#achados-por-prioridade)
- [ ] 🟡 **Suprimento excepcional da 0.4.287 (Regra 51)** — rastrear 652 unidades em 46 eventos, com foco no carvalho da planície (291), no arenito liso (207) e cortado (42) do deserto e nas vidraças sem rota da taiga (3). [Lista completa](docs/testing/relatorios/jogo-20261220-1945-04287-biomas-auditoria.md#suprimento-excepcional-a-esclarecer)
- [ ] 🟡 **Suprimento excepcional da 0.4.289** — rastrear o fluxo físico de 78 unidades na Savana pela Regra 51 e 310 na Taiga pela Regra 128. Conferir pedido, coleta, produção e entrega. [Itens e quantidades](docs/testing/relatorios/levantamento-profissoes-20261221-04289.md#outros-sinais-que-merecem-correção-ou-nova-medição)
- [ ] 🟡 **Beta 0.5.0, medir dois playtests seguidos** — na 0.4.289, Construtor, Lenhador e Pastor passaram de 40% de perda com demanda na Savana e na Taiga. Mineiro e Fundidor também passaram na Taiga. Repetir com a 0.4.293 e guardar o retrato de cada colônia. [Métricas](docs/testing/relatorios/levantamento-profissoes-20261221-04289.md#o-que-falta-para-a-beta)
- [ ] 🟡 **Suprimento excepcional da 0.4.286 (Regra 51)** — rastrear o fluxo físico dos pedidos. Taiga: 6 bambus, 7 abóboras, 1 cana e 1 mesa de cartografia. Deserto: 47 troncos de carvalho, 1 pepino-do-mar, 37 lãs brancas, 314 arenitos lisos e 60 cortados. [Evidência](docs/testing/relatorios/jogo-20261220-1608-04286-auditoria.md#suprimento-excepcional-a-esclarecer)
- [ ] 🟡 **Blocos que surgiram nos jogos da 0.4.279** — buscar fluxo: farinha de osso 10.768, terra arada 396, plantação 334, relva 226, trigo 204, ferro bruto 128, carvão 64, lã branca 37, areia 32, bambu 29, caminho 23, botão de selva 16, água 9, granito 7, corantes 59.
- [ ] 🟡 **Falta ver das 0.4.277 a 0.4.279** — os dois jogos de 19-12 confirmaram a maior parte. Sem caso ainda: cavalo solto (559), caminho tirado pelo jogador (563) e volta da fenda (565); teto da caverna parcial (566).
- [ ] ⚪ **Lugar próprio para os cavalos** — fora do escopo por ora, decisão do autor em 26-12 (nota 1 do jogo da 0.4.276).
- [ ] 🟡 **Blocos que surgiram no jogo da 0.4.276** — buscar fluxo: farinha de osso 6.304, terra arada 192, plantação 171, tijolo de pedra 76, areia 64, bambu 28, tronco descascado 16, corantes 45.
- [ ] 🟠 **Pastor preso em cercado** — 22 vezes no jogo da 0.4.274 e 31 no da 0.4.276; 20 das 31 no próprio curral, tratadas pela Regra 568. Conferir no próximo jogo as que sobram.
- [ ] 🟡 **Blocos que surgiram no jogo da 0.4.274** — buscar fluxo: farinha de osso 3.440, bola de argila 80, argila 48, lã branca 43, areia 32, tronco descascado 16, corantes 41.
- [ ] 🟡 **Playtest da 0.4.274, sem crateras (opção A, Regra 556)** — [jogo da 0.4.273](docs/testing/relatorios/jogo-20261218-2349-crateras.md). Em mundo novo com ravina ou gruta perto da vila: nenhum buraco aberto por `nivelamento`, `plano_alturas` ou `entorno_obra`; morro pequeno, paredão e entrada de casa na encosta ainda nivelados. Sem cratera nova nos jogos da 0.4.274 e da 0.4.276, ambos no mundo antigo; falta um mundo novo.
- [ ] 🟠 **Juntar áreas isoladas com aterro (nota 2 do jogo da 0.4.273)** — o autor pediu mais blocos na altura do solo para expandir o terreno, e escolheu por ora só limitar o corte. Ravina, gruta e poço natural perto da vila continuam abertos. A cova dentro da ravina ainda é ancorada no fundo dela (`GradeHoles.fill`).
- [ ] 🟠 **Zelador repete o lote recusado** — no jogo da 0.4.273, 95 passadas em duas janelas (105,181 e 86,180) sem mexer em nada, por falta de apoio embaixo.
- [ ] 🔴 **Playtest das 0.4.269–0.4.273, a causa de cada nota do jogo da 0.4.268 (opção B, Regras 538–555)** — [auditoria](docs/testing/relatorios/jogo-20261218-1930-auditoria.md). Em mundo novo de taiga, conferir:
  - Nascimento: nenhuma casa voando na praça, canteiro sem alçapão que prende, forja sem relva, casa do pescador sem água (a água fica nos poços, fontes e fazendas).
  - Lotes: nenhum curral nem casa em ilha sem chegada a pé.
  - Ruas: rua torta sem lombada, cova nem degrau duplo; buraco largo enchido; Zelador acima dos 5,6% de trabalho (`time_ledger.py`).
  - Aldeão perdido: nenhuma morte `drown` em `VC_VILLAGER_DEATH`; ninguém no telhado do armeiro; mineiro de volta à noite, e a boca nova a até uns 100 blocos do sino; todos na cama.
  - Acabamento: placa acima da porta e nome brasileiro; nenhum tronco sem copa (`VC_LEFT_TRUNK_KEPT` diz o motivo do que ficar); dois lampiões no abrigo da mina; estante, atril e mesa de cartografia sem `VC_SUPPLY_ERROR` com cana por perto.
  - Nota 21: comparar os tempos por profissão com o jogo da 0.4.268.
- [ ] 🟠 **Playtest da 0.4.268, roupa das profissões (Regra 537)** — em mundo novo: os 9 ofícios se reconhecem de longe, sem dois chapéus; a ferramenta na mão combina com a roupa; o recém-contratado veste em cerca de 1 s e o dispensado tira; dizer que cores ou peças ajustar (arte em `scripts/make_profession_clothes.py`).
- [ ] 🔴 **Playtest das 0.4.261–0.4.267, bancadas (Regras 529–536)** — em mundo novo, com as oito bancadas postas: carpinteiro, pedreiro e fundidor trabalham ao lado da bancada (a forja acende); muda do bosque do lenhador cresce e a fora dele não; folha solta perto da bancada cai; a plantação longe da bancada do fazendeiro cresce e o log de compostagem mostra `spread on the farms`; animal fora do curral volta pelo portão e o portão fecha; lã colorida no baú com corante; obra mais rápida; pedra da mina no baú do pedreiro (`Miner bench sent`). Conferir se a fornalha do jogador ficou fora e se o pedreiro não enche o baú dele de pedra.
- [ ] 🔴 **Playtest das 0.4.258–0.4.260, nivelamento (opção B, Regras 525–528)** — em mundo novo: `pending=` do `VC_GRADE` caindo todo dia (no jogo da 0.4.252, o deserto foi de 1.463 a 869 em 9 dias e a taiga ficou parada em 2.385); `VC_KEEPER_PICK kind=grade` com `distance` mediana até 3 e várias colunas seguidas sem andar (era p50 10 e p90 96 no deserto); `blocked=0` no `VC_GRADE` desde o segundo dia; chão reto entre casas da mesma altura e nenhum degrau maior que 1 (`steps=`). Vigiar o trabalho do Zelador no `time_ledger.py` (era 4,6%) e o `VC_COST` do plano: o patamar mexe mais colunas.
- [ ] 🔴 **Playtest das 0.4.253–0.4.257, correções do jogo da 0.4.252 (opção B, Regras 519–524)** — [auditoria](docs/testing/relatorios/jogo-20261218-taiga-deserto-auditoria.md). Em mundo novo de taiga e de deserto, conferir: nenhuma casa de ofício com água dentro ou embaixo (`VC_LUMBER_HOME stands at`); `VC_COST_ROADS` com `build_ms` perto do da 0.4.251 (15 a 40 ms); no deserto, `trimmed` subindo no `VC_KEEPER` mesmo com `VC_MINE_STAIR_CLEAR`, e a areia de caminho fora da linha virando arenito; grafo amarelo, sem nós colados nem ruas paralelas a poucos blocos (`/vc grafos`); nenhuma árvore a até 20 blocos do centro depois de dois dias (`VC_TREE_ORDER` com árvores do centro primeiro).
- [ ] 🔴 **Ilha do deserto recusa lotes (jogo da 0.4.252)** — as recusas se concentram a até 10 blocos do sino (`TOO_CLOSE`, `NOT_NATURAL_GROUND`, `ROAD`), com 7.922 colunas livres e 3.781 de água no `FREE_MAP`. Falta o print do `/vc lotes` do autor para separar as hipóteses (`EVIDÊNCIA_INSUFICIENTE`).
- [ ] 🟡 **Duna sobre a boca da mina** — no deserto da 0.4.252, a limpeza do céu da escada (Regra 359) tirou 16 blocos em 49 passadas, em 631 colunas de areia entre x756–768 e z669–684. A 0.4.255 impede que isso tire a vez do Zelador; falta decidir se a boca da mina deve evitar duna.
- [ ] 🔴 **Playtest da 0.4.252, grafo sem ponto único de falha (Regras 516–518)** — em mundo novo: `VC_ROAD_GRAPH` em todas as releituras, nunca `VC_ROAD_GRAPH_EMPTY`; `VC_ROAD_HUB_MOVED` só quando o centro for ilha; `VC_ROAD_GRAPH_HELD` bem abaixo dos 38% do jogo da 0.4.244; ruas principais retas. Rodar `python scripts/cost_ledger.py` e olhar o p95 de `build_ms` com a vez em 48: acima de 50 ms, baixar o teto da Regra 517.
- [ ] 🟡 **Entradas soltas encostadas viram rua falsa** — a contração do grafo (`RoadLinesGraph.of`, Regra 214) põe toda entrada como nó, e duas ou três entradas `closed` lado a lado se ligam entre si numa peça fora do centro. Achado pelo `RoadGraphContractProperties` (semente -226, meia-largura 8). Não calça nada, porque o calçamento lê as colunas da rede, mas aparece no mapa e no `/vc grafos`.
- [ ] 🔴 **Playtest da 0.4.251, centro a pé (Regra 515)** — em mundo novo, de preferência taiga com o poço no centro: `VC_WALK_CENTER` no chão ao lado do sino, `VC_ROAD_GRAPH` em vez de `VC_ROAD_GRAPH_EMPTY`, e `VC_REACH` com os baús alcançados. O jogo da 0.4.250 ([relatório](docs/testing/relatorios/jogo-20261217-2123.md)) não pôde provar as Regras 508, 509 e 514, porque o grafo ficou vazio: conferi-las no mesmo jogo.
- [ ] 🔴 **Playtest da 0.4.250, caminho sem o grafo por cima (Regra 514)** — em mundo novo, conferir que a rua larga da vila vira uma linha só já no primeiro dia, com relva em volta (arenito no deserto), e que nenhum bloco é tirado e calçado de novo no mesmo lugar (`mod:limpeza` e `mod:calcada` na mesma coluna). No `VC_KEEPER`, `offLine` deve cair todo dia e `trimmed` subir desde o dia 0. Vigiar se `toPave` e `levelled` caem, porque agora só o Zelador troca.
- [ ] 🔴 **Playtest da 0.4.249, correções do jogo da 0.4.248 (opção C, ADR-085, Regras 502–513)** — [auditoria](docs/testing/relatorios/jogo-20261217-0047-auditoria.md). Em mundo novo de taiga, conferir: toda porta com saída a pé; nenhum tronco sem copa dentro da vila depois de dois dias; arco inteiro e sem folha; rua sem lomba de um bloco e ligada ao arco; mineiro dormindo no primeiro salão, sem `VC_EVENT teleport`; lenhador na casa dele por três noites, limpando a vila sem pedido (`VC_TREE_ORDER`) e derrubando o lote antes da obra (`VC_LOT_FELLING`); fazendeiro acima de 55% de trabalho.
- [ ] 🟠 **Pedreiro e fundidor com pedido e sem produzir** — o jogo da 0.4.248 não registrou qual pedido esperava, então a causa ficou em aberto. A 0.4.249 tira da conta a areia do britador e registra o motivo em `VC_TIME_BLOCKED` (Regra 512). Ler `python scripts/time_ledger.py` depois do próximo jogo. Suspeito: o muro de arenito na taiga, pedido três vezes e sem areia bastante.
- [ ] 🟡 **Folha posta por jogador ou muda dentro da vila** — a limpeza do lenhador (Regra 510) não tira folha persistente, e a casa da mina não espera a derrubada do lote (Regra 511).
- [ ] 🟡 **Blocos que surgiram no jogo da 0.4.248** — buscar fluxo de fabricação: farinha de osso 2.192 (Regras 310 e 354), fragmento de prismarinho 251, favo 102, linha 70, pólvora 20, cristal de prismarinho 20, corantes 22, argila 4, alto-forno, mesa de cartografia, baú e muda de cerejeira (1 cada).
- [ ] 🟠 **Playtest da 0.4.248, ninguém interage no expediente (Regra 501)** — em mundo novo, olhar de dia dois trabalhadores próximos: a cabeça de um não acompanha o outro, e o ocioso não para ao lado do vizinho. Na reunião (10.000 a 11.000) eles conversam. Conferir `/gamerule villageColonyWorkFocus false` e comparar o `VC_COST` com o da versão anterior.
- [ ] 🟠 **Playtest da 0.4.247, golem que pula e sai da água (Regra 500)** — em mundo novo, ver o golem subir um degrau de 2 blocos e levar um até um lago fundo: em cerca de 20 s ele deve pôr gelo e sair (`VC_WATER_RESCUE golem=`, `VC_WATER_ICE golem=`). Conferir que o golem cercado pelo jogador continua no cercado.
- [ ] 🟠 **Playtest da 0.4.246, clérigo que cura (Regra 499)** — em mundo novo, ficar ferido e com fome a até 5 blocos de um clérigo com a roupa do ofício, e levar um golem ou animal ferido até ele. Conferir se a vila tem clérigo: o aldeão contratado pela colônia perde o ofício do jogo (Regra 44).
- [ ] 🔴 **Playtest da 0.4.245, correções do jogo da 0.4.244 (ADR-083)** — em mundo novo, conferir: nenhuma morte `inWall` perto do nivelamento (`VC_VILLAGER_DEATH`); os dois arcos com mineiro e a escada aberta e seca (`VC_MINE_STAIR_SEAL`, `drained=`); rua sem subida que volta ao mesmo nível; queda diária dos caminhos fora da linha no `VC_KEEPER`; fazenda grande com composteira, duas tochas e quatro lavouras, inclusive depois do replantio; `no logs left in the colony chests` só com os baús sem tora; `VC_LEFT_TRUNK` e nenhum tronco no ar. Vigiar `VC_COST` do plano de alturas em vila larga.
- [ ] 🔴 **Playtest da 0.4.244, oficinas sem espera (P4)** — em mundo novo, rodar `time_ledger.py` e `action_report.py`. Esperado: mediana entre receber e começar o pedido de oficina perto de 20 tiques (era 517 a 597); sem série de `INPUT_MISSING` para o mesmo item; carpinteiro sem zerar a tora. Vigiar: baús cheios de peças de estoque, ferro disponível e `VC_COST`. O que sobrar como `no_demand` é decisão nova do autor (Regras 483–487, ADR-082).
- [ ] 🟠 **Auditar os dois jogos da 0.4.243** — 14-12 01:38 (`deeaf5a3`, planície nevada) e 15-12 00:24 (`57d46a2f`). Nota do autor em `301,84,108`: construção no gelo deve trocar a neve do chão por pedra ou grama. Há trabalho não commitado sobre isso na worktree do Codex `codex/base-sem-neve`.
- [ ] 🟠 **Playtest da 0.4.243 alpha** — em mundo novo, confirmar a versão no log. Colocar o Marcador de Entrada da Vila na ponta de um tabuleiro seco conectado fisicamente à vila. Verificar o nó no mapa, a travessia do aldeão e `VC_ROAD_MARKERS` ao abrir e reparar um vão. Usar `/vc salvar` e guardar as notas para a auditoria. [Registro da versão](docs/releases/v0.4.243.md)
- [ ] 🟡 **Casos de ligação do marcador** — reproduzir desvio seco quando o marcador coincide com rua planejada que perdeu a ligação. Conferir se a ordem das coordenadas muda o resultado com dois marcadores que dependem um do outro.
- [ ] 🟠 **Bosque e construção da 0.4.242, incluídos na 0.4.243** — em mundo novo da Savana, cruzar a tarefa do lenhador, o depósito de toras de acácia e o assentamento das peças adiadas. Conferir as vagas repostas em `VC_LUMBER_HOME`, o acesso alternativo à árvore e à zona da obra e a baixa das peças físicas no `VC_AUDIT`. No Deserto, verificar se a reposição encontra espaço seguro e se o despacho de peças equivalentes funciona.
- [ ] 🟠 **Guia do pastor, trocas e nivelamento da 0.4.241, incluídos na 0.4.243** — verificar a guia curta e a entrega a currais em biomas diferentes. Cruzar `VC_STOCK_EXCHANGE`, `VC_LEVEL_SHIFT`, os baús e a retomada do ofício após 12 minutos de servidor. [Auditoria da 0.4.241](docs/testing/relatorios/jogo-20261213-210654-auditoria.md)
- [ ] 🔴 **Escada e patamar da mina** — [playtest do deserto na 0.4.239](docs/testing/relatorios/jogo-20261213-185544-mina.md). Usar a primeira recusa em `293,73,1781` como referência para conferir vedação e casca (Regras 421 e 427). Na 0.4.243, validar a subida pela escada para um pedido de areia e a chegada ao patamar sem resgate.
- [ ] 🔴 **Calçamento até o arco** — a 0.4.240 seleciona colunas próximas do Zelador entre todos os passos oferecidos. Em mundo novo, medir quais colunas o Zelador alcança e conferir piso contínuo entre a rua e o vão do arco (Regras 295, 386 e 458).
- [ ] 🟠 **Exclusividade do baú do mineiro, 0.4.239** — o depósito direto de carvão e arenito foi confirmado. Mineiro e Zelador reivindicaram `313,73,1788`. Reproduzir a atribuição dupla quando o segundo baú é encontrado junto da cama. O pedido de ferro ficou em 0/64 e ainda pede amostra de extração.
- [ ] 🔴 **Pendências do playtest da 0.4.237 em cinco biomas** — [auditoria](docs/testing/relatorios/jogo-20261213-144121-5-biomas-auditoria.md) e [métricas](docs/testing/relatorios/jogo-20261213-144121-5-biomas-metricas.md).
  - [ ] Mina. Reproduzir 3.122 vedações secas e zero patamar na Nevada. Rastrear o carvão no Deserto e a posição de trabalho na Savana. Determinar a causa da pedra na passagem da Taiga. Medir devoluções e conclusões por pedido.
  - [ ] Ruas e Zelador. Recuperar publicação da Savana. Conferir a linha visual da Taiga, as quatro pontas onde houver passagem segura, a escolha de ressaltos e os alvos inalcançáveis da Nevada.
  - [ ] Construção. Rastrear 257 unidades de acácia sem tarefa na Savana e as rotas ausentes no Deserto. Reproduzir colocação com material, alcance e apoio. Reconciliar as 17 peças que já estavam no mundo nas quatro microauditorias. Deliberar sobre entrada de animais e outros aldeões em obras ativas.
  - [ ] Bunker. O Deserto confirmou casca sólida, uma porta, quatro camas e alocação de cama. Exercitar proteção em corte junto à casca, fuga, proteção infantil, segunda mina e recarga em mundo de teste novo.
  - [ ] Profissões. P4 acima da Regra 51 nos cinco mundos. Investigar separadamente falta de insumo, reserva e retomada. Rastrear aproximação e guia do pastor, capacidade e entrega do bosque e a sequência colheita, depósito e plantio dos frutos pelo fazendeiro.
  - [ ] Telemetria. Corrigir a falha do `biome_report.py` com tempo v2 e preservar `VC_TIME_WAIT` por mundo.
- [ ] 🔴 **Jogo da 0.4.234 na savana** — [auditoria](docs/testing/relatorios/jogo-20261213-1126-auditoria.md) e [métricas](docs/testing/relatorios/jogo-20261213-1126-metricas.md).
  - [ ] Mina. Delimitar a casca incompleta da Regra 466. Definir limites para o pedido de aproveitar estruturas Vanilla. O cenário de obstrução visto em `183,40,246` ganhou GameTest e correção na 0.4.236. Medir no playtest acima.
  - [ ] Construção. Regra 51 entregou 132 madeiras e 119 toras de acácia em 17 ocorrências `NO_TASK`. Regra 148 colocou 75 peças em `savanna_small_house_8` após recusa de acesso. Reproduzir assentamento com apoio e material. Verificar as 10 e 12 peças já colocadas que o `VC_AUDIT` marcou como pendentes. Rastrear as 91 unidades da Regra 88.
  - [ ] Pastor. O alvo repetido `70,65,328` levou o pastor abaixo do solo. Houve 639 s em bloqueio de condução, dois pedidos de lã devolvidos e 136 lãs brancas pela Regra 128. Cruzar rota, tosquia, estoque e entrega.
  - [ ] Bosque. A base teve 3 de 17 árvores e 240 unidades de farinha de osso pela Regra 354. O lenhador devolveu 11 tentativas, oito sem se aproximar e três sem cortar. Verificar local de plantio, alvo e depósito.
  - [ ] P4. Regra 51 com demanda marcou 77% no carpinteiro, 95% no pedreiro e 92% no fundidor. Cruzar insumo, reserva e retomada do próprio ofício antes de mudar a política de ócio.
  - [ ] Ferramenta de auditoria. `biome_report.py` falha na leitura de tempo v2 com `IndexError: no such group`.
- [ ] 🔴 **Mina herdada da 0.4.233** — conferir quatro camas e `VC_MINE_BUNKER_BED`, saída infantil, fuga e porta livre. Comparar espera em expediente, rotas, devoluções sem corte (21 na 0.4.231), depósitos do item pedido e conclusões por tarefa (zero na 0.4.231). Incluir duas minas e recarga.
- [ ] 🔴 **Aterro herdado da 0.4.232** — conferir o aterro na abertura de obras (Regra 297). Cruzar `VC_SITE_EDGE`, `mod:entorno_obra` e `VC_VILLAGER_DEATH` por posição e tique. Verificar se sobra aldeão preso na depressão.
- [ ] 🟠 **Construção e suprimento no deserto da 0.4.233, item 6** — [auditoria](docs/testing/relatorios/jogo-20261212-2047-auditoria.md).
  - [ ] Regra 51: 91 unidades em 12 entregas. `NO_ROUTE` (35): 19 toras de carvalho, 9 estantes, 2 pepinos-do-mar, 1 bancada de ferraria, 1 alto-forno, 1 mesa de cartografia, 1 bancada de flecheiro, 1 púlpito. `NOT_FOUND` (53): 35 lãs brancas e 18 bolas de argila. `STALLED`: 3 bigornas. A 0.4.235 corrige a perda de rota equivalente provada por GameTest. Comparar as faltas do próximo mundo, incluindo as buscas vazias de lã e argila.
  - [ ] Regra 148: `majest_mason` fechou com 98 de 100 peças, 75 postas pelo fechamento automático (34 arenitos, 25 lajes de arenito, 12 arenitos cortados, 1 porta, 1 cama, 1 baú e 1 tocha). Reproduzir as recusas de acesso precedentes. Os quatro baús inalcançáveis do retrato precisam de verificação própria.
  - [ ] Apoio: duas lanternas faltaram em `storage_majest` (604/606) e uma em `mine_camp_south` (117/118). Confirmar o estado do apoio no molde processado e separar tentativas de colocação das falhas de percurso.
  - [ ] Acampamento da segunda mina: a nota das 20:41:30 pede tirar a casa da fila do construtor. Definir quem monta a estrutura e quando a segunda mina abre antes de emendar a Regra 419.
- [ ] 🔴 **Jogo da 0.4.231 (deserto, 12-12)** — auditar as rotas das peças excepcionais, incluindo 64 lãs brancas, quatro tochas, duas toras e um alto-forno. Ver demais achados e limites em [auditoria completa](docs/testing/relatorios/jogo-20261212-1650-completa.md).
- [ ] 🔴 **Jogo da 0.4.230 (deserto, 12-12)** — plano de pesquisa completo, com arquivos, hipóteses e testes, em
  [`docs/research/2026-12-12-jogo-0230-plano-de-pesquisa.md`](docs/research/2026-12-12-jogo-0230-plano-de-pesquisa.md); relatório `docs/testing/relatorios/jogo-20261212-0035.md`. O autor decidiu (12-12) que a escolha da opção e o desenvolvimento ficam com outro agente de IA (A, B ou C). Itens:
  - [ ] P1 🟡 frentes independentes na 0.4.233, aguardando comparação com a espera pelo único ramal (nota do autor "por que o mineiro espera carvão?"): `Mine.branchesOpenNow` = 1 no nível do topo, `waiting for a branch` 439×, mineiro 57% parado;
  - [ ] P2 🟠 bosque do lenhador no deserto: 1 de 17 árvores; muda do dia 7 "no safe place" (`VC_GROVE_SAPLING` só aparece no `.gz`);
  - [ ] P3 🟠 lenhador não chega à árvore (navegação 20%, 8 tarefas soltas) e um morreu afogado em (102, 61, 573);
  - [ ] P4 🟠 carpinteiro 81%, pedreiro 82%, fundidor 91% parados (Regra 51; decisão do autor sobre o que fazem sem pedido);
  - [ ] P5 🟡 zelador 63% andando e 6% trabalhando (medição v2 ou perda real); pastor 54% parado, lã sem ovelha;
  - [ ] P6 🟡 aldeões sem cama (6.297 s, 3.402 s, 434 s) com 28 camas para 24 aldeões;
  - [ ] P7 🟡 construtor: `smooth_sandstone` sem rota e lanterna sem lugar; jogador refez 1× o que o mundo desfez;
  - [ ] P8 🟡 conferir no jogo as Regras 467, 469–470 e a escadaria a pé (472 e 471 já vistas);
  - [x] Roadmap 1.0: [atualizar a evidência dos 35 critérios](docs/audit/road-to-1.0/15-RELEASE-CRITERIA.md) e o [estado da auditoria](docs/audit/road-to-1.0/AUDIT-STATE.md) com a candidata 0.4.287.
- [ ] 🔴 Jogo da 0.4.223 em três biomas (11-12, `docs/testing/relatorios/jogo-20261211-0002.md`): a mina não passa do 1º nível — bloco de luz da tocha no degrau (taiga), escada saindo pela encosta (planície, nota do autor), mineiro no lago de caverna (deserto). Sem pedra, obra/pedreiro/fundidor param. Peças surgidas sem rota: taiga 3, planície 28, deserto 16 (buscar fluxo de fabricação). Espera escolha do autor. Escolha 🅲 do autor → ADR-079 (escadaria circular, mina planejada e preenchida), 4 etapas; etapa 1 (`MinePlan`, `MineStair`, `MineMix` no core) e etapa 2 (0.4.224, a mina nova desce em escadaria circular com salões cobertos) e a emenda da 0.4.225 (descida reta 3 x 3 e anel de 13 sem degrau de 2) e a etapa 3 parte 1 (0.4.226, luz fora da mina, Regra 467) e o caminho a pé da escadaria desde o 1º nível (0.4.227, jogo da 0.4.225) feitas em `feat/mina-circular`; falta da etapa 3 o preenchimento (Regra 466); etapa 4 pendente.
- [ ] 🟡 Programa C das profissões travadas (autor 11-12, `docs/testing/relatorios/levantamento-profissoes-20261211.md`), uma versão por item:
  - [x] cru da obra antes do produto de valor e pedregulho do pedreiro (0.4.228, Regras 469–470) — medir no jogo: `SET_ASIDE no material` de pedregulho e tora;
  - [x] base com buraco ou água deixando a obra sem construtor (12–30% em 4 de 10 partidas) — causa: botão substituto na camada da rua da casa de ferramenteiro do deserto; a base só é julgada antes da primeira peça (0.4.229, Regra 471) — medir no jogo: nenhuma linha `refused: the base` em obra começada;
  - [ ] pastor `fenced in` (823×, 84 laços);
  - [ ] lenhador: não chega à árvore (72% do tempo de tarefa perdido) e fica parado com pedido sem dono (14%);
  - [ ] artesãos sem pedido: manutenção do próprio ofício (Regra 51);
  - [ ] indicador de tempo perdido no `game_report` (tarefa pega e largada, laços, esperas cruzadas);
  - [ ] depois do indicador: construtor que não chega à peça (3,5 h).
  - [ ] construtor larga a tarefa por "esperou sem trabalhar" (2,2 h);
  - [ ] pastor travado conduzindo o animal ao curral (`BLOCKED HERD_PHASE=LEAD`, 19,5 h, 6 de 10 partidas);
  - [ ] mineiro parado enquanto a obra espera pedregulho (58% das 624 faltas; medir depois da 0.4.227);
  - [ ] carpinteiro pega o pedido do defumador e fecha vazio a cada 30 s porque a obra reserva a tora (31×);
  - [ ] zelador refaz bloco já nivelado (27% dos nivelamentos; frente da escada da mina 5× em 3 min na 0.4.225);
  - [ ] zelador "caminho inalcançável" (891×, 22 laços no mesmo bloco);
  - [ ] zelador: trabalho caiu de 18–47% para 2–10% desde a 0.4.199 — medição v2 ou perda real;
  - [ ] fundidor: pedido sem argila nos baús (24×) e "nada no raio" (50×);
  - [ ] telemetria: o código de bloqueio grava o rótulo da tarefa (`BUILD:OAK_PLANKS`), não a causa;
  - [ ] telemetria: a tarefa contínua do fazendeiro só fecha no fim do expediente e aparece como 100% perdida;
  - [ ] ferramentas: `time_ledger.py` quebra no Windows sem `PYTHONIOENCODING`; `action_report.py` não lê `.gz` nem acha o diário de cada partida.
  - [ ] bosque do lenhador: depois do corte, o replantio do bosque vazio (`LumberjackHomeFoundation.recoverGrove`) achou 0 de 12 lugares 6 vezes no jogo da 0.4.225 (`VC_LUMBER_HOME ... 0 of 12`); conferir na 0.4.230 com 17 e com a muda semanal (Regra 474).
- [ ] GameTest instável: `VillageMealsGameTest.supperLeavesAPairOfTheFlocksFood` deixou 0 cenouras (esperava 2) no Sentinela `fast` de 11-12 (`20261211T172003Z`); passou na bateria completa antes e no Sentinela seguinte. Suspeita: lote paralelo com outra colônia ou porco fora do alcance.
- [ ] 🟡 Jogo da 0.4.225 (deserto, `docs/testing/relatorios/jogo-20261211-0957.md`): nota do autor "fazendeiro e zelador pulando em cima da casa" (-251, 88, 217) — sem evidência no log do que os atrai; o fazendeiro estava sem trabalho e os baús deles ficam em (-261/-263, 84, 222). Investigar no próximo jogo.
- [ ] Blocos surgidos no jogo da 0.4.225 sem rota de fabricação: lã branca 55 (`MISSING_PIECE`, o pastor não achou ovelha), farinha de osso 1776 (fazenda e bosque), prismarinho 36 (`AUTOMATIC_DROP`). Buscar fluxo de fabricação.
- [ ] GameTest que vaza terra: algum lote deixa um bloco de terra 40 acima da arena (achado em 11-12 no `ConstructionZoneGameTest.aSaplingBesideTheRoadIsClearedAndNothingIsPlantedThere`, que agora limpa o céu da própria arena). Achar o teste que não limpa.
- [ ] GameTest instável: `BiomeBlueprintsGameTest.theTaigaLargePenHasSpruceFencesAndTheOakOneStillStands` caiu no Sentinela `20261211T063012Z` (curral da taiga saiu de carvalho) e passou na bateria inteira e 2/2 isolado. Suspeita: bioma do `fillbiome` voltando (ver memória de chunk forçado); investigar.
- [ ] **`StripLotOpeningGameTest` instável na suíte cheia** (09-12): "a faixa pendente não abriu obra" em 2 de 6 rodadas do Sentinela fast (0.4.197 e 0.4.198); isolado passa 3/3. Investigar a interferência entre lotes.
- [ ] **Blocos que surgiram no jogo da 0.4.199** (09-12, planície, `docs/testing/relatorios/jogo-20261209-2116-auditoria.md`): `oak_log` ×91 em 8 entregas com o lenhador esperando, `stonecutter` ×1, `blast_furnace` ×1, `clay_ball` ×4. Buscar o fluxo de fabricação.
- [ ] **Blocos que surgiram no deserto da 0.4.199** (09-12, `docs/testing/relatorios/jogo-20261209-2212-deserto-auditoria.md`): `white_wool` ×48, `torch` ×6, `smoker`, `smithing_table`, `blast_furnace`, `stonecutter` ×1 cada; mais 212 `grass_block` postos pela obra no deserto (A8). Buscar o fluxo de fabricação.
- [ ] **`ShepherdLooseFlockGameTest` instável na suíte cheia** (09-12): "o pastor não alimentou as soltas" em 1 rodada do Sentinela fast da 0.4.199; isolado passa 3/3.
- [ ] **Calçada mais lenta com o revezamento** (bancada da 0.4.198, 09-12): o Zelador nivela 19 colunas por dia (era 0) e calça 40 (eram ~78); o plano do deserto tem ~830 colunas pendentes para um Zelador. Medir no jogo se a vila precisa do segundo Zelador (`GradeCrew`, Regra 441).

## Jogo da 0.4.199 na planície e no deserto (2026-12-09)

Escolha do autor: opção C e todos os achados, uma versão por achado, a mesma solução nos dois biomas. Auditorias em
`docs/testing/relatorios/jogo-20261209-2116-auditoria.md` e `jogo-20261209-2212-deserto-auditoria.md`.

- [x] 🔴 A2/A5: rua lisa e linha nivelada antes da calçada em todo bioma (Regra 443, candidata 0.4.200).
- [x] 🔴 A3: uma ponta azul por lado, só no extremo da vila (Regra 444, candidata 0.4.201).
- [x] 🔴 A1: os mineiros extras descem pela escada aberta (Regra 445, candidata 0.4.202; causa provável, conferir no jogo).
- [x] 🟠 A9: construtor do deserto sem lugar para ficar de pé, 404 vezes (Regra 446, candidata 0.4.203; causa suspeita).
- [x] 🟠 A8: grama do preparo do entorno no deserto (Regra 447, candidata 0.4.204).
- [x] 🟡 A8b — feita na 0.4.218 (Regra 461, escolha 🅲: o pastor colhe, replanta e alimenta na ronda). Decisão final do autor (10-12): todo curral grande é igual em todo bioma, com chão de grama, água,
  plantação de trigo e capim que nasce todo dia, para todo animal ter comida dentro do curral; e uma vez por dia o
  pastor alimenta os animais com o que há nos baús da vila. A grama do curral no deserto fica.
- [ ] 🟡 Mina: tochas, descida e corredores 3×3, bunker (depois dos achados).

Jogo da 0.4.209 na taiga e no deserto (10-12), relatório `docs/testing/relatorios/jogo-20261210-0909.md`. Escolhas
do autor, uma versão por grupo:

- [x] 🔴 G1 C+B (0.4.210, Regra 453, ADR-078): estudo em `docs/research/2026-12-10-estudo-do-grafo.md`; a entrada fica
  com o ramal guardado sem vez para o novo, e o grafo só troca inteiro (`VC_ROAD_GRAPH_HELD`). Aberto: o pisca-pisca de
  uma aresta no deserto e o braço refeito a cada dia (estudo §6).
- [x] 🔴 G2 B (0.4.212, Regra 455): o pé sobre o vão conta do chão, e o primeiro degrau segue a escada aberta que desce.
- [x] 🔴 G3 B (0.4.215, Regra 458): coluna por Zelador, trabalho ao chegar, `VC_KEEPER_PICK` e `VC_KEEPER_IDLE`. O aparo
  (`PathTrim`) ainda guarda um alvo por colônia: medir pelas linhas novas antes de mexer.
- [x] 🟠 G4 C (0.4.214, Regra 457): árvore de dentro da vila antes do bosque do lenhador; a folha vizinha no lote leva a
  árvore inteira. T2 (árvores pela metade) segue sem evidência: nota parado ao lado de uma delas fecha a dúvida.
- [x] 🟠 G5 B (0.4.213, Regra 456): lotes de frente para a rua e longe dela numa ordem só, por faixa de 16 blocos do sino.
- [x] 🟠 G6 C (0.4.211, Regra 454): o braço contorna antes de encurtar; a linha que acaba solta sai do grafo até o
  primeiro cruzamento.

Escolhas do autor de 2026-12-10 sobre `docs/research/2026-12-10-pendencias-sem-escolha.md` (uma versão por item):

- [x] 1A (0.4.207, Regra 450): o curral mantém a grama e ganha tufos de capim baixo para a ovelha comer.
- [x] 2C (0.4.209, Regra 452): o pastor só pega o animal com caminho até o portão (longe: rua do grafo na frente dele);
  o animal parado 30 s perto do curral salta para dentro. Virar o portão para a rua não foi feito: os moldes não giram
  (decisão de arquitetura); a rua já vai até o portão (Regra 178).
- [x] 3C+B: linha `VC_LUMBER_DEMAND` feita (0.4.206, Regra 449); a tora de outra espécie já servia na parede. O bosque (3C) já existe: 12 árvores na casa do lenhador (Regras 409–410), bosque perto da vila com a muda da madeira do bioma, que é a dos moldes, e 1 em 10 de outra espécie (Regras 154, 271, 354), replantio do que corta. Nada novo; o próximo jogo diz, pela `VC_LUMBER_DEMAND`, por que o lenhador parou.
- [x] 4B (0.4.205, Regra 448): tochas a cada 6 blocos nos corredores e galerias da rede da mina e linha `VC_MINE_SHAPE` (0.4.205).
- [ ] 5A: só a madeira, pelo item 3.
- [x] 6C (0.4.208, Regra 451): segundo Zelador quando a vila passa de 20 construções, de quem está sem ofício.
- [x] 7B: `MineRoundGameTest` com arena fechada e caminho refeito a cada 20 tiques parado (falha da PR #146: parado na quina do degrau, perna 19 de 37). Conferir no CI.

## Escolhas do autor de 2026-12-09

Respostas às 12 perguntas das correções sem escolha. Ordem de trabalho: L4 etapa 4 (feita na 0.4.193), ruas paralelas e
pontas (0.4.199), Regra 432, Regra 433, bunker, e o resto.

- [x] 🟠 Ruas paralelas a cada 24 blocos (quarteirões) e uma ponta por lado do quadrado da vila crescendo 1 bloco por dia,
  sempre (Regra 442, candidata 0.4.199; conferir no jogo).
- [x] Regra 432: teto de 10 espaços de baú por item na colônia. Feita na 0.4.302.
- [x] Regra 433: armazém em corredor. Feita na 0.4.302.
- [x] 🟠 Bunker M4-C (ADR-077): etapa 1 na 0.4.222 (Regra 434), etapa 2 na 0.4.223 (Regra 435: frente e folga com ícone). Conferir no jogo.
- [ ] 1B: o mineiro preso só cava dentro da área da mina (Regras 312 × 364).
- [ ] 2: só a água das plantações da vila não congela; diagnosticar por que a das outras estruturas do mod não congela.
- [ ] 3B: a casa do mineiro fica com 1 cama; o bunker abriga os mineiros.
- [ ] 4C: na fazenda grande, só a composteira no molde (sem poste).
- [ ] 5: nomes brasileiros só na placa da casa (`HomeDisplays`, no lugar de "Morador xxxx").
- [ ] 6: tirar a terra que nasce em cima do arco da mina e da casa do mineiro na criação deles.
- [ ] 7C: baú do arco da mina no chão, ao lado do arco.
- [ ] 8B: porta das casas Vanilla ligada ao grafo; o Zelador calça a frente.
- [ ] 10B: o Zelador calça e nivela bloco a bloco.
- [ ] 11B: pesquisa da montanha em pirâmide, depois do bunker.
- [ ] 12B: fechar o item do portão do curral (Regra 417); o resto junta ao diagnóstico das fugas pela cerca do barranco.
- [x] `MineRoundGameTest`, `PenTetherGameTest` e `CraftingGameTest` caíam só na bateria inteira: o fim de um lote solta os
  pedaços forçados de todos, e o bicho fica até 200 tiques sem ser atualizado. `Arena.alive` e `Arena.holdGround` (19-12).
- [ ] `MinerGameTest` falha só na bateria inteira: conferir se é a mesma causa.
- [ ] Limpar as entradas que o grafo planejado não usa mais (`PlannedPaths`, `PathProposals`, `RoadShape.rings` e
  `pendingGrowth`, campos sem uso de `RoadGraphBuilds.Input`).

## Jogo da 0.4.184 (2026-12-08)

Colônia 7e6bb4cf, taiga, sem notas. Relatório: `docs/testing/relatorios/jogo-20261208-1912.md`. A vila parou depois da
1ª hora (9 obras em 2h45): toda busca de lote exige porta virada para rua a até 3 blocos, inclusive o mapa de zonas
livres (882 `no_candidates` com 12.435 colunas livres). O rebanho ficou na meta (4/4/4/3, 53 saídas). Escolhas do autor:

- [x] Grama do jogador sobre a escada da mina apagada 28 vezes: a limpeza da escada e do céu da boca respeita a Regra 334
  (`MineStairPlayerGroundGameTest`, commit `f8858329`). Candidata.
- [x] V1 (opção B) — lote livre abre a própria rua: sem lote de frente para rua, o mapa de zonas livres aceita o
  retângulo livre cuja frente da porta chega a uma rua andando até 32 passos pelo chão; o ramal sai do grafo (Regra 420,
  ADR-072, `FreeGroundFarTest`, `FreeZoneFarLotGameTest`). Candidata 0.4.185: conferir no jogo `VC_FREE_MAP ... reach=far`
  e buscas `FREE_MAP_FAR` no `lot_report.py`, e se a vila volta a crescer depois da 1ª hora.
- [x] V2 — taiga: tronco que sobrava no mundo (Regra 431, 0.4.192). No jogo da 0.4.184 um abeto em 627,71,-391 recusou
  o mesmo lote 1.297 vezes (`VC_LOT_TREES ... protected_or_unverified_trunk`) até o autor derrubá-lo à mão: uma folha
  da copa dentro de área protegida anulava a árvore inteira. Agora a folha protegida fica e o tronco sai inteiro
  (`TreeProtectedLeafGameTest`). Conferir no jogo: nenhuma recusa repetida no mesmo `at=` e nenhum tronco solto.
- [x] M1 (opção C) — o mineiro nunca para de minerar (Regras 421 e 422, ADR-073). Causa no jogo: a escada única do topo
  esperou água em 640,47,-367 das 00:31 às 03:13 e a fila suspendeu a coleta de todos; e a meta de pedra tinha teto de
  uma pilha por dia. Agora: desvio seco, vedação da nascente, ronda de espera, boca de 3 em toda galeria e sem teto
  diário (`MineFluidGameTest`, `MineWaitingRoundGameTest`, `MineStairPointsTest`). Candidata 0.4.186: conferir
  `VC_MINE_STAIR_SEAL`, nenhum `assigned 0 tasks` longo com coleta de pedra aberta e o trabalho do mineiro no
  `time_ledger.py`. Fica de fora: carvão e ferro mantêm a meta antiga (piso 64 + obra); baú cheio ainda para a coleta.
- [x] M2 (opção C ampliada, ADR-076) — rede da mina planejada, salva, revestida e protegida (0.4.189–0.4.192, PR #144).
  - [x] Parte 1a: rede por parede de salão, salva no mapa da mina, em todo salão de ramal (Regra 425, 0.4.189).
  - [x] Parte 1b: a primeira descida é uma escada reta de 10 blocos; o desenho desce até o fundo do mapa (Regra 426, 0.4.190).
  - [x] Parte 2: casca de pedras mescladas antes do miolo; bloco que cai vira o firme; minério da casca recolhido (Regra 427, 0.4.191).
  - [x] Parte 3: guarda da rede inteira (bloco que surge vira corte, buraco tapado) (Regra 428, 0.4.192).
- [x] M3 (opção C) — a escada da mina é contínua e nunca é destruída (Regra 423, ADR-074). Galerias só das paredes dos
  salões, a 2 blocos da escada; patamar logo depois do lance; sem desvio de lado; conferência e conserto da escada a
  cada 200 tiques (`MineStairKeeperGameTest`, `MineRoundGameTest`, `MineFluidGameTest`). Candidata 0.4.187: conferir
  `VC_MINE_ROUND depth=hall`, `VC_MINE_STAIR_CHECK` e a escada inteira em jogo. Fica de fora: nos dois primeiros níveis,
  com a escada esperando água da colônia no primeiro caracol, não há salão acima e o mineiro para.
- [x] Regra da lava (opção 2 do autor, 08-12): na área de nascimento da vila, em nenhuma profundidade ou altura nasce
  lava. Feito na 0.4.188 (Regra 424, ADR-075), só chunks novos; espera jogo num mundo novo.
- [ ] 🟠 M4 — a cada 30 blocos de descida, na próxima zona que não seja escada, num canto qualquer, um quarto com porta e
  cama para o mineiro dormir e voltar a ele, sem subir a escada toda todo dia.
  Decisão do autor (10-12): o quarto é um bunker escondido, aberto a partir da parede de uma das zonas abertas da
  mina. O mineiro dentro da mina se vincula à cama livre mais perto dele; essa cama não entra nas regras das camas da
  vila (`BedChoice`): é só a salvaguarda do mineiro, contra monstros e para dormir à noite. Junta com o bunker M4-C
  (ADR-077); a ADR nova registra a separação das camas.
- [ ] 🔵 Nota de 06-12 (neve): a água das estruturas do mod (curral grande, fazenda) nunca congela.

## Teste em jogo da 0.4.184

- [ ] Reabra o Minecraft com a 0.4.184 e entre no save da 0.4.183. Perto da mina, rode `/vc mina grafo ligar`. Acompanhe o trecho antes bloqueado pela água em `(-28,42,51)`. Confira se o mineiro mantém o piso, desce e volta com recursos.
- [ ] Quando a vila atingir 26 construções concluídas, confira o segundo arco na divisa, o piso sólido na abertura e se o segundo mineiro usa a casa e a mina associadas.
- [ ] Use `/vc salvar` perto do sino. Compare `VC_MINE_STAIR_BYPASS`, `VC_MINE_STAIR_BLOCKED` e os motivos de devolução com os de encalhe físico no playtest anterior.

## Pendências registradas no GitHub

- [ ] [#139](https://github.com/LucasRiboldi/MOD-village-1.21.1/issues/139) — playtest da 0.4.183: mina, grafo e rebanho.
- [ ] [#140](https://github.com/LucasRiboldi/MOD-village-1.21.1/issues/140) — plano do Zelador: remover blocos isolados e nivelar o grafo.
- [ ] [#141](https://github.com/LucasRiboldi/MOD-village-1.21.1/issues/141) — gerar JAR 0.4.183 e publicar Release pós-merge.

## Jogo da 0.4.180 — taiga (2026-12-05)

- [ ] Mineiros: `COLLECT_STONE` abandonada com `WORK_STALLED`, 0% de trabalho e 33% de encalhe na janela final. Investigar a descida, o retorno e os pontos de coleta separadamente.
- [ ] Alcance e ruas: `VC_REACH` visitou uma célula e marcou 0 de 33 destinos. A leitura começou sobre uma tora. O grafo listou três pontos isolados. Verificar se o zero vem do ponto de partida e quais trajetos realmente falham.
- [ ] Pastor: coleta abandonada por falta de progresso, 78% de caminhada e 2% de trabalho. Houve perda de guia, uma entrega seguida de saída e reprodução adiada por falta de par pronto e alcançável. Verificar contenção e rota em separado.
- [ ] Produção e obra: 9 lacunas de suprimento, 2 pedregulhos no estoque e casa com 10 peças pendentes. Conferir esperas rotuladas como `DIRT` no carpinteiro e fundidor, areia e vaso no pedreiro, e ócio do lenhador. O rótulo de espera não comprova falta de estoque.
- [ ] Fazenda: `SWEEP_INCOMPLETE` e `NO_TARGET` repetidos, apesar de 86% de trabalho na janela final. Medir retrabalho antes de alterar a varredura.
- [ ] Lotes: conferir amostras de `NOT_NATURAL_GROUND` e colunas laranja em `/vc lotes ligar`. Contagens de recusas e de colunas com árvores não comprovam erro nem mostram quantas árvores distintas existem.

## Teste em jogo da 0.4.183

- [ ] Feche e reabra o Minecraft, entre no mesmo mundo e rode `/vc mina grafo ligar` perto do arco. Confira se o mineiro passa por baixo do arco e usa os degraus para descer e voltar depois das expansões.
- [ ] Acompanhe dois pastores perto de um animal solto e de uma casa com cerca. Confira se apenas um recolhe o animal e se a amarração, quando necessária, usa um poste externo.
- [ ] Gere o relatório com `/vc salvar` perto do sino. Verifique no log a versão, os motivos `no side` da mina e os eventos `VC_FLOCK_EVENT` para o animal observado.
- [ ] Investigar o suprimento físico que faltou em 06/12 (Regra 51). Os 11 eventos somaram 178 unidades. Foram 116 toras de carvalho, 59 pedregulhos, uma bancada de ferraria, um alto-forno e uma mesa de cartografia. [Evidência](docs/testing/relatorios/jogo-20261206-122225-auditoria.md#p1-05--suprimento-excepcional).

## Teste em jogo da 0.4.182

- [ ] Reabra o mundo e, perto do arco, rode `/vc mina grafo ligar`. Confira as curvas e os novos corredores quando uma ronda abrir. Em um salão largo, compare a parede escolhida com os minérios próximos.
- [ ] Acompanhe o mineiro descendo e voltando por três etapas. Reabra o mundo e confira se os degraus continuam no grafo. Termine com `/vc mina grafo desligar` e `/vc salvar`.

## Teste em jogo da 0.4.181

- [ ] Reabra o Minecraft e entre na vila. Perto do arco, digite `/vc mina ` e procure a sugestão `grafo`. Rode `/vc mina grafo ligar` e confirme as partículas. Rode `/vc mina grafo desligar` e confira que elas param.
- [ ] Acompanhe uma mina que avance 20 blocos abaixo da entrada. Confira se o mineiro abre uma ronda antes de descer de novo e se o desenho reaparece ao reabrir o mundo. No fundo escavável, confira se a rampa sobe para além da vila e termina em terra firme.

## Teste em jogo da 0.4.180

- [ ] Reabra a vila e acompanhe um mineiro com coleta em andamento. Se a descida estiver bloqueada, observe se ele tenta outro caminho. Quando não houver passagem, confira se ele para de pegar o mesmo pedido imediatamente. Abra a passagem e acompanhe a próxima tentativa.
- [ ] Em obra com várias peças, acompanhe uma peça inacessível. Confira se o construtor tenta outro ponto para se apoiar e pode avançar nas peças acessíveis. Depois desobstrua a área e acompanhe a retomada.
- [ ] Peça arenito com e sem areia livre. Compare o que entrou no baú com os motivos do diário. Observe uma ronda do fazendeiro e uma entrega do pastor. Rode `/vc salvar` perto do sino no fim do teste.

## Teste em jogo da 0.4.179

- [ ] Reabra a vila costeira do deserto e fique perto da casa do lenhador em `-275,63,-7`. Aguarde até 5 minutos com a vila ativa. Confira se a casa permanece no lugar e o bosque aparece nos trechos secos. Em uma vila nova, compare a posição da casa com a margem e conte as 12 árvores.
- [ ] Acompanhe um turno na mina. Quando outro mineiro ocupar o único ramal, confira se o pedido fica com quem espera e se a coleta retoma quando a passagem abre. Com obra aberta e uma cama livre na superfície, confira onde o construtor dorme na noite seguinte.
- [ ] Acompanhe a fundição de arenito liso. Confira se o pedreiro produz arenito quando só há areia livre e se o fundidor pega outro pedido quando o primeiro está sem insumo. Use `/vc salvar` perto do sino depois do teste.

## Teste em jogo da 0.4.178

- [ ] Reabra o mundo da nota e use `/vc lotes ligar`. Em uma obra nova com árvore no lote, confira que o tronco e a copa saem antes de o construtor começar. Na grade de pontos, ciano é chão livre, verde-lima é vegetação removível e laranja é árvore ou madeira protegida.
- [ ] Se algo ficar no lugar, use `/vc bioma nota <texto>` perto da obra. Use `/vc salvar` ao terminar para registrar o teste.

## Teste em jogo da 0.4.176

- [ ] Em uma vila em expansão, use `/vc lotes ligar` e confira o avanço na barra acima da hotbar. As faíscas mostram uma amostra da leitura perto do jogador.
- [ ] Com uma obra nascendo ao lado da mina, confira se a passagem da entrada continua livre. Em seguida, use `/vc salvar` para guardar o diagnóstico.
- [ ] Em vila recém-gerada junto da água, confira a margem arredondada e a transição em degraus abaixo da superfície. Em um curral, acompanhe uma entrega com a guia e verifique se o rebanho espera até o fechamento da porteira.

## Teste em jogo da 0.4.175

- [ ] Em uma vila recém-fundada, confira se a casa junto ao arco está com o interior e a frente da porta livres. Em uma vila que alcançar 26 construções prontas, faça a mesma conferência quando surgir o segundo arco.

## Teste em jogo da 0.4.171 (2026-12-04)

- [ ] Em vila com pelo menos 26 construções prontas, conferir um segundo arco na divisa, solo contínuo sob o vão e um mineiro dormindo na casa e entrando na nova mina. Usar `/vc salvar` para conferir as duas bocas e salvar o diagnóstico.

## Jogo da 0.4.173 (2026-12-05)

- [ ] 🧪 Opção 3, candidata 0.4.174. Confirmar que o fazendeiro mantém a planta madura quando os baús estão cheios e volta a colher ao liberar espaço no baú dele ou em um baú público. O log do jogo anterior registrou 29 itens perdidos em 16 avisos.

## Jogo da 0.4.160 (2026-12-03)

- [x] Grupo 1, opção C (0.4.161, Regras 399–402 e emenda da 398): coleira pela área da vila, terra vira areia, `VC_HIRED`, mapa fora do sino, tábua de telhado fora da rua. Candidata.
- [x] Grupo 2, 4A/5A/6A (0.4.162, Regras 403–405): pastor com animal na corda segue até o curral de noite, lenhador corta a árvore mais perto dele com a obra pedindo tora, mineiro contratado dorme junto da mina, escada diz onde está a água. Candidata.
- [ ] 🔴 Grupo 2, resto do 6C: escada da mina refeita com o pedido 11 (0.4.163; confirmar "+3 degraus") e boca da mina com o pedido 10 (0.4.164). Descida parou 2 vezes: degrau 3 blocos abaixo do mineiro.
- [ ] 🟡 Portão do curral grande aberto durante toda a entrega (9 fugas; a mesma ovelha entregue 3 vezes): opção 5B não escolhida, fica para depois.
- [ ] 🟡 Pedreiro e fundidor 74% sem trabalhar; carpinteiro e fundidor esperando "terra" como material (anomalia, investigar).
- [ ] 🔵 Pedidos: degraus de no máximo 1; placa da casa grande mais alta; anel de caminho e nivelamento na altura do chão em volta do curral e da plantação grandes, plantio em volta da água; boca da mina só com arco e baú e nivelada em raio 6, casa do mineiro de frente e refeita; escada da mina com +3 degraus por lance e curvas 3×3×3 (confirmar); borda da água natural; casa do lenhador na borda com 2 árvores de cada tipo.
- [ ] 🟡 Blocos que surgiram sozinhos nas 2 sessões (VC_SUPPLY), buscar fluxo de fabricação: farinha de osso 1.328 (Regras 310 e 354), terra/grama/plantação 314 (69), lã branca 140 e pedregulho 86 (128), areia 32 (381), corante 24 (272), tora 10 e cerca 7 (51), muda 6 (271), animais 24 (102), baú 1 (96), drops 46 (41).

## Jogo da 0.4.155 no "Novo mundo" (2026-12-02)

Colônia f0823b3b, roteiro do Spark. O centro foi para dentro de um morro (Regra 141) e o mineiro subiu no telhado, pondo degraus de pedregulho. Escolhas do autor:

- [x] G1 🅳 (0.4.156, Regras 393–394, ADR-066) — centro fixo no sino; telhado fora do mapa de alcance. Candidata.
- [x] G2 🅲 (0.4.157, Regra 395) — degraus no save, desvio não termina em telhado, `VC_STONE_CREATED`. Candidata. Os degraus de antes da 0.4.157 ficam no mundo.
- [x] G3 🅲 (0.4.158, Regra 396) — os 2 sem ofício eram nitwits, contados como adultos na fundação e nas vagas; `VC_HIRING` mostra o que falta. Candidata.
- [x] G4 🅱️ (0.4.159, Regra 397) — porta dupla na BigHouseMOD, folhas abrindo para lados opostos; baús do A e do carpinteiro foram para o lado da cabeceira; hall de 2 blocos livre. Só casas novas. Candidata.
- [x] G5 🅰️ (0.4.160, Regra 398) — investigado: 6 dos 7 `part:1` eram piso de tábua no meio de casas da vila gerada, lido como tábua de rua; o piso coberto deixou de ser célula. O 7º (1367,68,251) é caminho de verdade da rua gerada e fica. Candidata.
- [ ] 🟡 Regra 312 (`ClimbOutward`) contra a Regra 364 (só o Zelador muda o terreno): decidir.

## Jogo da 0.4.155 na planície (2026-11-27)

Colônia 364fc303, 9 notas, grafo no modo `atual`. Relatório: `docs/testing/relatorios/jogo-20261127-1409.md`. As 7 casas de ofício ficaram prontas com o quadro (Regra 392). Escolhas do autor: N1 🅱️, N2 🅲, pedidos só registrados.

- [x] N1 🅱️ — curral grande dado como pronto com 283 de 297 peças (flor no lugar da cerca, "skips ... dandelion is in the way"): Regra 416 na 0.4.170 — a obra tira planta e chão natural do lugar da cerca, cerca de curral nunca é riscada sem estar de pé (`VC_PEN_FENCE_GAP`) e a ronda do pastor repõe a cerca que falta (`VC_PEN_REPAIR`). Conferir no jogo.
- [ ] 🟠 N2 🅲 — 39 aldeões para 37 camas, aldeões na rua à noite: investigar quem são e por que não acham cama, antes de corrigir.
- [ ] 🟡 P1 — a fazenda grande planta todo tipo de semente.
- [ ] 🟡 P2 — a placa da casa mostra a profissão de quem mora nela e muda com o morador.
- [ ] 🟡 P3 — casa do mineiro um pouco maior, com 2 camas e 2 baús.
- [ ] 🟡 P4 — a mina e o mineiro tratam o bloco que cai (cascalho) como a areia.
- [ ] 🟡 P5 — composteira e poste com a tocha do mod na borda da fazenda grande, no modelo.
- [ ] 🟡 P6 — aldeões comuns com nomes brasileiros comuns e sem repetir, nunca "Morador 397c".
- [ ] 🟡 P7 — contorno natural da vila junto à água (opção 2, ADR-063, decisão 4): a margem contorna casas e ruas e desce em degraus submersos. Falta conferir o desenho visto de cima e ao nível da água numa vila recém-gerada de planície e noutra de deserto.

## Jogo da 0.4.150 na planície (2026-11-26)

Colônia 18cd007a, 6 notas. Relatório: `docs/testing/relatorios/jogo-20261126-2045.md`. Ofício travado, mudas espaçadas e K5 confirmados.

- [x] L1 🅲 (0.4.153, Regra 390; plano de alturas ainda de longe) — caminho vira grama sem registro (266 de 509 do mod, 86 de 174 do jogador): `PathTrim` e `GradeWork` registram no diário; caminho do jogador nunca sai; o Zelador anda e troca um bloco por vez; a limpeza espera dias de linha parada.
- [x] L2 (0.4.153, Regra 390) — o Zelador só calça caminho travado em definitivo.
- [x] L3 🅱️ (0.4.154, Regra 391) — nivelamento oscila (158 trocas num bloco): o plano de alturas é a única régua; `BuildingGaps` obedece a ele.
- [ ] 🟠 L4 — grafo de 3 modos num só (etapas 1–4 feitas; a 4 na 0.4.193, Regra 436; falta a 5, perfil longo): pesquisa em `docs/research/2026-11-26-grafo-de-um-modo.md`; ADR-065 aceita (árvore que cresce, ponta por recusa de lote, aresta com estado); 5 etapas, a 1ª: estado por aresta e traçado no save.

## Jogo da 0.4.148 na planície (2026-11-26)

Colônia df5db219, 20 notas. Relatório: `docs/testing/relatorios/jogo-20261126-1550.md`.

- [x] K1 🅰️ — coleira chamava Zelador, pastor e construtor e teletransportava: emenda da 372 na 0.4.149; areia e cacto sob pedido, Regra 381.
- [x] K2 🅱️ — obras paradas pela plantação devida: emenda da 374 na 0.4.149; casa do fazendeiro perto da plantação grande, Regra 382.
- [ ] 🟠 K3 🅲 — feito na 0.4.150: ofício travado e aviso no log (Regra 383), diário dos blocos do jogador e do mod (Regra 384). Falta: o Zelador andar até o bloco e mexer em um por vez, com o tempo de quebrar (mexe nos 8 sistemas do chão; pede desenho).
- [x] K4 🅱️ — mudas a 5 de outra muda ou tronco e a 8 de construção; anel da borda até 64, podendo sair da vila: Regra 385 na 0.4.150.
- [x] K5 🅱️ — caminho da porta da casa do mineiro à entrada da mina, ligado à linha mais perto até 128 blocos: Regra 386 na 0.4.150.
- [x] K7 — casa do lenhador: a da borda (Regra 387, 0.4.164) abriu a casa a 82 blocos do centro; na 0.4.165 a casa nasce com a vila, com 12 árvores (Regras 409 e 410, ADR-067). Conferir num mundo novo.
- [x] Jogo da 0.4.165 lido (03-12): a casa do lenhador não nasceu; na 0.4.166 ela vai para a borda (Regra 411, ADR-068). Conferir num mundo novo, com `/vc lotes ligar` e `VC_EDGE_LOT`.
- [x] Lotes perto do centro: no jogo da 0.4.165 a busca das ruas testou 8.434 lotes e aceitou 4; na 0.4.167, 40.492 e 2. Mapa de zonas livres (Regra 415, ADR-071, 0.4.169). Conferir num mundo novo: `VC_FREE_MAP`, buscas `FREE_MAP` no `lot_report.py` e a grade ciano em `/vc lotes ligar`.
- [x] Arco da mina e casa do mineiro num molde só, no mesmo nível e colados (Regra 412, ADR-068, 0.4.166). Conferir num mundo novo, inclusive em morro (sem lugar, a casa vira obra: `VC_MINE_HOME ... no mouth where the arch and the miner home fit`).
- [x] K7 (antigo) — casa do lenhador na borda: entrou na 0.4.164 (Regra 387, branch `fix/casa-do-lenhador`), com `VC_LUMBER_HOME`. No próximo jogo, ler o desfecho da linha e ver se a casa sai na borda do lado da árvore.
- [x] Área da vila contém toda estrutura que nasceu nela (Regra 413, ADR-069, 0.4.167): primeira medida pelo sino, arco e pátio da mina crescem a área, `VC_AREA` na fundação. Conferir num mundo novo: `VC_AREA ... outside=0`.
- [x] Casa grande longe das casas (Regra 414, ADR-070, 0.4.168): faixa de distância antes de plano e mato; diário `BIG_HOUSE` e `VC_BIGHOUSE_LOT`. Conferir num mundo novo: `ring` em `VC_BIGHOUSE_LOT` e `lot_report.py`.
- [ ] 🟠 Notas dos jogos 0.4.166 e 0.4.167 (03-12), sem triagem de correção:
  1. casa do mineiro cercada de terra, entrada tapada;
  2. casa do mineiro sem área nivelada e segura em volta;
  3. baú do arco da mina voando: tem de colar no arco;
  4. porta do ferreiro Vanilla sem bloco de caminho na frente;
  5. lenhador nasce na casa dele, com cama e baú;
  6. mineiro nasce na casa dele, com cama e baú;
  7. margem plana com suavização em volta do arco e da casa do mineiro;
  8. ✅ pastor: animal preso depois de 10 puxadas salta 3 blocos — opção 8C, Regra 418 na 0.4.170 (`VC_HERD_HOP`); conferir no jogo;
  9. ⏸️ pastor: escada de gelo temporária (500 tiques) para subir paredão — opção 9C do autor (04-12): adiada até ver o item 8 no jogo.
- [x] Porteira aberta durante o pulo do pastor (jogo da 0.4.160: 9 fugas, ovelha entregue 3 vezes): Regra 417. Conferir no jogo a pausa dos moradores até fechar a porteira e soltar a guia.
- [ ] Verificar no jogo a primeira expansão de curral grande aos 20 prédios prontos, a criação e a reserva de quatro adultos por espécie em cada curral.
- [ ] Diagnosticar outras fugas do curral (`EXIT`): localizar a abertura, incluindo cerca no barranco, antes de corrigir.
- [ ] 🟡 Números do jogo da 0.4.167: ciclo dos trabalhadores média 83 ms, p95 146 ms; lenhador 50% encalhado e um lenhador 2.400 s sem cama; construtor 100% ocioso.
- [ ] Pesquisa pedida pelo autor (03-12): regras de escolha e construção só para terreno de montanha em forma de pirâmide, sem mexer nas outras.
- [ ] ⚪ K6 — chão em áreas retangulares com degrau de 1 (etapa 3 do ADR-064), adiado pelo autor.

## Jogo da 0.4.145 no deserto (2026-11-26)

Colônia 07e212d1, 15 dias, 33 notas. A casa grande nova não teve queixa. Relatório: `docs/testing/relatorios/jogo-20261126-1040.md`.

- [x] J1 🅱️ — fundidor preso a 150 blocos: coleira de 48 da cama, Regra 372 na 0.4.146.
- [x] J3 🅲 — mina e casa do mineiro fora do grafo, nó do cartógrafo: Regra 371 e emenda da 335 na 0.4.146.
- [x] 🟠 J3 🅲 (autor, 10-12), feito na 0.4.217 (Regra 460), candidata — a porta do açougue dá para o quintal murado e continua solta (Regra 360). Regra geral
  para estrutura Vanilla com quintal: o grafo entra pelo vão do muro mais perto da porta, e o Zelador calça o quintal do
  vão até a porta.
- [x] J2 🅲 — obras paradas, curral e plantação primeiro, plantação a cada 10, motivo diário: Regras 373 a 375 na 0.4.147.
- [x] J7 — o construtor se muda para perto da obra (cama livre ou troca com adulto sem profissão): Regra 376 na 0.4.147.
- [ ] 🟠 J7 — falta pôr cama e baú numa casa sem cama quando não há cama livre nem adulto sem profissão perto da obra.
- [ ] 🟠 J4 🅱️ — blocos de fuga somem depois de 1 dia; o lenhador pede casa na borda quando a árvore fica a mais de 30.
- [ ] 🟡 J5 🅱️ — o lenhador corta galhos soltos e folhas da árvore.
- [ ] 🟡 J6 🅲 — água do curral fora do caminho do portão; a vila nasce com um casal de cada; o pastor traz sempre os animais em volta; sem abate antes de 6 de cada.

## Jogo da 0.4.143 no deserto (2026-11-25)

Colônia 33439c4e, 17 notas. Confirmou a 0.4.143: a obra nova alisou o chão em volta nas 6 aberturas (`VC_SITE_EDGE maxStep=1`). Relatório: `docs/testing/relatorios/jogo-20261125-2210.md`.

- [x] H3 🅰️ — muda dentro da mina: Regra 365 na 0.4.144.
- [x] H2 🅱️ — nó de entrada atrás da casa: Regra 366 na 0.4.144.
- [x] H1 🅲 — entradas soltas do grafo: Regra 367 na 0.4.144. Conferir a mina e a casa do mineiro no `VC_ROAD_GRAPH` (motivo Br/Bu/Bb/Bm/Bo).
- [x] H4 🅱️ — vala em volta da obra e covas de 2: Regra 368 na 0.4.144.
- [x] H5 — o pastor preso na casa grande: casa grande refeita (Regra 369) e baú que não tira o acesso à cama (Regra 370) na 0.4.145.
- [ ] 🟠 H5 etapas 2 e 3 (0.4.155: cópias da casa do mineiro e quadro, Regra 392; falta modelo próprio por ofício e mudança garantida) — casas `majest_<ofício>` com cama, baú, decoração e placa, e a mudança do titular (desenho de 2026-11-26).
- [ ] 🟡 Revisão da 0.4.145: Regra 370 com a cama em outro andar; `ChestPlacer.repairSlot` sem a Regra 370; centro da vila 1 bloco abaixo.
- [x] 🟠 H5 🅲 feita na 0.4.219 (Regra 462): peças de ofício viram recurso do carpinteiro e do fundidor, adiantadas até a reserva. (autor, 10-12) — manutenção do fundidor (sem manutenção ativa, 78% parado) e do carpinteiro (a da Regra 221 é proibida com obra aberta, 59% parado). Sem tarefa, os dois produzem
  para o estoque os itens que hoje surgem sozinhos (cortador de pedra, defumador, tocha e outros, lista dos blocos
  surgidos), até o teto da Regra 432; o item passa a ter origem física (DEC-102).

## Jogo da 0.4.141 no deserto (2026-11-25)

Colônia 1577f7f0, 30 min, 4 notas e 4 fotos do terreno. Confirmou a 0.4.140: o plano nivelou 660 colunas (pendente 353 → 98) e a boca da mina nasceu no chão aberto (`reached=true`).

- [x] N1 e N3 — terra no deserto: G1 🅲, Regra 363 na 0.4.142.
- [x] N2 🅲 — arenito liso copiado para o alto pelo Zelador; só o Zelador muda o terreno, e só chão natural: Regra 364 na 0.4.142.
- [x] N4 🅲 — fazendeiro preso no composter (32 pulos): Regra 362 na 0.4.142.
- [ ] 🟡 Construtor 51% sem trabalhar (38% travado) e carpinteiro 51%: olhar no próximo jogo.

## Jogo da 0.4.139 no deserto (2026-11-25)

Dois mundos no mesmo `latest.log`: mundo 1 (16:10–16:25, colônia f6350e62, deserto na montanha) e mundo 2 (16:25–17:12,
colônia 5bbe35c7). Spark F6a96gp9tG e tvlhbPHSc9. Escolhas do autor: E1 🅰️, E2 🅲, E3 pesquisar, E4 🅱️.

- [x] E1 🅰️ — o Zelador calçou o jogo inteiro e o plano de alturas rodou 3 vezes (pendente 1.972 → 2.137): Regra 358 na
  0.4.140. Conferir `VC_GRADE` caindo e linhas `VC_DOOR_CLEAR` no próximo jogo.
- [x] E2 🅲 — boca da mina no oco da caverna (406,127,326, topo em ~149): Regra 359 na 0.4.140. Conferir `VC_MINE_MOUTH`
  com `reached=true` e o arco visível.
- [x] E4 🅱️ — notas "nó na frente da porta" (563,67,56) e "fazenda no meio do lado" (595,70,69): Regra 360 na 0.4.140.
- [x] 🟠 E3 — feito na 0.4.216 (Regra 459), candidata; conferir num jogo em montanha. Mundo 1: nenhum lote coube no morro (544 portas, 0 lotes, sem caminho de até 32); construtor 100% parado e
  a casa do mineiro sem lote. Pesquisa em `docs/research/2026-11-25-lote-no-morro.md`. Escolha 🅱️ (autor, 10-12):
  o lote vale com 2 lados ou mais acessíveis por degrau de 1, sendo um o da entrada, com aterro até 4 e corte até 8,
  só com o chão do bioma (pesquisa, "Como a regra fica").
- [ ] 🟠 Programa 🅲 do chão (ADR-064): etapa 1 feita na 0.4.141 (foto do terreno e `terrain_report.py`, Regra 361);
  falta conferir as fotos no próximo jogo. Depois: etapa 2 (banco de terrenos no `core`), etapa 3 (lote pelo plano, ADR
  própria, com 2 lados acessíveis e a volta inteira), etapa 4 (fases 4 e 5 da ADR-063). Um jogo do autor entre elas.
- [ ] 🟡 E5 — pico de 8,3 s no começo do mundo 2 em `BigHouseFoundation.findSafeOrigin` (TPS mínimo 8,25).
- [ ] 🟡 E6 — fundidor d852b6e9 sufocado em parede em 396,136,375 um minuto depois do início, sem casa. Evidência
  insuficiente.
- [ ] 🟡 E7 — ócio no mundo 2: fundidor 53% à toa (sem pedra nem minério; a trava `smelter_raw` barrou 1.427 de 1.429),
  pastor sem alcançar ovelha 5×, 3 sem ofício sem cama por 1.659 s, construtor 223 s sem tábua com o carpinteiro sem tora.
- [ ] 🟡 Blocos que surgiram sozinhos no mundo 2 (buscar fluxo de fabricação): bone_meal 928, grass_block 212,
  farmland 12, wheat 12, oak_sapling 9, granite 7, clay 1, acacia_sapling 1, os corantes (gray, light_blue, lime, magenta,
  orange, pink, white, yellow) 1 cada; mundo 1: jungle_sapling, oak_sapling e os corantes light_blue, magenta, orange, white.

## Jogo da 0.4.136 no deserto (2026-11-25)

Triagem: `docs/testing/relatorios/jogo-20261125-1320.md`; imagens locais em `reports/imagens-autor/2026-11-25/jogo-0136/`.
Escolhas do autor: G1 🅲, G2 🅲, G3 🅱️, G4 🅲, G5 🅲; ordem G2 → G5 → G1 → G3 → G4, depois a pesquisa dos pontos sem escolha.

- [x] G2 🅲 — areia que cai: Regra 356 na 0.4.137 (candidata). Conferir em jogo: porta do mineiro (-185,64,148) livre, mina
  (-189,?,148) alcançável, `VC_DOOR_CLEAR` e `VC_MINE_STAIR_CLEAR` no log, fazenda de -202,70,150 sem vão embaixo.
- [ ] 🟠 G5 🅲 — vila inteira em degraus de 1 (curral grande com faixa de solo do bioma): pesquisa em
  `docs/research/2026-11-25-plano-de-alturas.md`, com as 4 decisões do autor (🅲 em todas: orçamento pelo atraso, rampa e
  depois escada, peças da vila e paredão, praia com contorno natural) e na ADR-063, em 5 fases. Fases 1 a 3 feitas (0.4.138 e 0.4.139, Regra 357: o Zelador
  executa o plano); faltam a rampa e a escada (fase 4) e a praia (fase 5). Conferir no jogo a curva de `VC_GRADE`
  (colunas a mexer caindo, degraus, conflitos, `keepers=`, ms) e se a porta do curral grande ficou acessível. Os degraus maiores que 1 subiram de 518 para 1.909 no jogo.
- [x] G1 🅲 — feito na 0.4.142 (Regra 363). Era: terra e grama no deserto: `GroundSmoothing.column` e `fillGap` aterram com terra sob areia;
  `MineYard.fillBelow` também; a geração usa grama quando o chunk é todo água (`VillageSoil.GRASS`).
- [ ] 🟠 G3 🅱️ — obra fechada pela metade: `desert_farm_2` em -318,63,152 com 18 de 66 peças (48 pulos "sand/sandstone is in
  the way"); a obra só fecha com 95% das peças e o construtor tira o chão natural da peça.
- [ ] 🟠 G4 🅲 — obras longe: o socorro em bairro (`MaeRescue`, Regras 222/226) ancora na obra anterior e subiu de z 118 a 15.
- [ ] 🟡 G6 — casas e fazenda sem nó no grafo (notas em -221,63,191 e -229,63,167): investigar depois da G2.
- [ ] 🟡 Dois carpinteiros afogados no mesmo ponto (-217,61,160); mineiro morto por queda em -216,63,171.
- [ ] 🟡 Árvore cortada sem o lenhador encostar (nota em -300,63,176); golem deve boiar e pular (pedido novo).
- [ ] 🟡 Ócio acima de 60% em construtor, carpinteiro, lenhador, pedreiro, pastor e fundidor (92%, sem minério).
- [ ] 🟡 Blocos surgidos sozinhos a buscar fluxo de fabricação: farinha de osso 40.144, arenito liso 592, trigo 506,
  ferro cru 469, arenito 392, grama 198, carvão 161.

## Estado de integração — 0.4.134 (2026-11-24)

- [ ] Conferir em jogo a Regra 355 (0.4.136): `VC_PEN_WORKING state=started` seguido da tosquia, e quantas vezes sai `state=expired`. Se fazendeiro ou lenhador aparecerem em `fenced in` com trabalho dentro do cercado, avaliar a regra geral (opção B do N05).
- [ ] Observar `ShepherdHerdingGameTest.theClosestStrayCanBeCollectedEvenWithAnAdultSurplus`, que caiu 1 vez numa rodada conjunta local (3/3 sozinho).
- [ ] PR #111 (`fix/pulo-grande-todo-tique`) para a `main`, CI verde e pré-release. Saída do curral (0.4.134) e baú na borda do chunk (0.4.135) corrigidos; Sentinela `20261125T010329Z` 1.265/1.265.
- [ ] Conferir em jogo que o trabalhador sai do curral pela cerca com um pulo padrão perdido, não dois (Regra 171).

## Estado de integração — 0.4.133 (2026-11-24)

- [ ] CI verde em `codex/piso-curral-grande` e pré-release `v0.4.133-alpha` (o PR #108 entrou, mas não estabilizou o `ChestPlacerGameTest.repairsAProvenChestAcrossAChunkBorder`).

## Estado de integração — 0.4.131 (2026-11-24)

- [ ] Publicar a candidata na `main`: a branch `codex/piso-curral-grande` contém o código e a documentação da 0.4.131; falta PR, CI verde, merge e release `v0.4.131-alpha`.
- [ ] Playtest do item 9 no deserto: conferir grama no piso de circulação do curral grande, os 12 blocos de canteiro e água nas posições da planta. Retomada de obra iniciada também precisa ser observada após reabrir o mundo.
- [ ] Depois do playtest, registrar versão efetivamente carregada, notas `/vc bioma nota`, `/vc salvar`, `VC_PENS`, `VC_ROUND`, `VC_FLOCK_EVENT` e `VC_FLOCK_HARVEST` no próximo relatório.

## F0 — Sinal limpo (1 semana)

- [x] DEC-006: roadmap do 1.0 aprovado pelo autor (10-12), `docs/audit/road-to-1.0/14-RELEASE-ROADMAP.md` na branch
  `docs/road-to-1.0`: fases F0–F5, escopo, condições suportadas, critérios do doc 15 e congelamento de regra nova
  fora da lista de 12-02. As escolhas de 10-12 (A8b, M4, J3, H5, E3, N23) são do autor e entram como correção,
  Regra 51 ou DEC-103 etapa 6.
- [ ] Registrar a DEC-006 no `20-DECISION-REGISTER.md` e levar a branch `docs/road-to-1.0` à `main` por PR.
- [x] ADR-024 (índice físico do armazém): já retirada em 13-11, código fora; nada a decidir (10-12).
- [x] `.fabric` 🅰️ (autor, 10-12): `fabric install` rodado; o `CLAUDE.md` importa `.fabric/AGENTS.md`, que existe
  nesta máquina (pasta local, fora do git). O `.mcp.json` com o caminho do servidor fica só local.
- [ ] 🟡 Ferramenta Fabric sem loja de escrita: `fabric store switch-write` pede uma loja compartilhada (remoto git)
  montada antes (`fabric install --url=<remoto>`); falta o autor indicar o remoto.

## Varredura de falhas 12-11

Registro, fila e método em [`docs/audit/2026-11-12-varredura-de-falhas.md`](docs/audit/2026-11-12-varredura-de-falhas.md).
Nenhum crítico. A VF-004 (jogar a 0.4.68) foi feita.

- [ ] 🟠 VF-001: primeiro ciclo depois de abrir o mundo leva 471 a 1.212 ms; a linha `VC_COST_PHASES` reparte a fase
  `planner` por colônia — falta ler no próximo jogo (P)
- [ ] 🟠 VF-002: `workerCollectsWhileWalkingPast` — a colônia de teste deixou de ser dada como abandonada (722f7ec5), mas o
  teste ainda caiu em baterias de 14-11 (P)
- [ ] 🟡 `RoadLines.components` e `RoadLines.groundOf` não têm quem os chame no mod — decidir se saem (P)
- [ ] 🟠 GameTests de aldeão e animal interferem entre si porque os lotes rodam juntos num mundo só (KF-011 a KF-015 e os
  oito casos corrigidos em 14-11: relógio, raio estático, vila gerada, arena vizinha, ponto de partida do A*, IA da vaca,
  bicho do vizinho, tosquia). Correção estrutural: lote sequencial próprio ou área que nenhum outro teste alcança.
  Sobe a nota de D5 (G)
- [ ] 🟡 A* do jogo e água (Regra 278): no cenário do canal, o aldeão que parte de (0, 2, 0) nada sempre e o que parte
  de (0, 2, 1) vai pelo seco (31 nós). O teste passou a partir de onde o aldeão nasce. Suspeita não provada:
  `PathNodeNavigator` reescreve `pathLength` antes de conferir melhora e poda a volta pelo alcance de 48. Investigar se
  aparecer em jogo (aldeão nadando com caminho seco ao lado) (M)
- 🟡 VF-005 a VF-014 e 🟢 VF-015 a VF-020: só no registro

## F1 — A vila trabalha (3 a 5 semanas) → portão Beta 0.5.0

### Pendências do playtest do deserto 0.4.127

- [ ] **Confirmar o grafo desde a 0.4.128.** Colônia `ea1997ba`. A rua Vanilla usa arenito (12:45:34, `873,75,309`); as entradas soltas foram anotadas em `845,63,319` (13:47:54) e na BigHouseMOD em `885,64,272` (13:48:25). Conferir as ligações na vila existente e a primeira leitura em vila nova.
- [ ] **Investigar a boca da mina fechada.** Às 12:47:11, o mineiro entrou, mas a escadaria parecia fechada (`905,68,326`). Às 13:47:19 o fechamento reapareceu (`905,68,335`), e a descida registrou `WORK_STALLED` em `901,59,329`. Verificar a abertura visível e a interrupção da descida.
- [ ] **Confirmar o item 6 na 0.4.129.** Às 12:49:58, o pastor entrou com a vaca numa casa e encostou em outro aldeão (`874,64,275`). Confira o desvio pela rua com a guia, a entrega pela porteira e o bloqueio de conversas entre aldeões quando um deles trabalha. O relato de contato físico não identifica a causa.
- [ ] **Validar placa externa do item 7 na 0.4.130.** Na casa de `847,64,298`, confira uma placa na fachada com os moradores das camas da estrutura. Confira a atualização após troca de cama e ao reabrir o mundo.
- [ ] **Validar quadro e baú do item 8 (N14) na 0.4.130.** Na casa pequena de `878,63,245`, confira o quadro voltado para o centro quando a face está livre. O log registra a atribuição do baú antigo ao mineiro, com origem indeterminada. Para validar a migração automática, use uma cópia do mundo e um baú criado a partir desta versão, com itens e posição segura junto à parede no mesmo cômodo (o chunk vizinho também vale).
- [ ] **Validar o item 9 na 0.4.131.** O autor encontrou areia no curral grande (`897,66,272`, 13:50:29). Construa um novo no deserto ou retome uma obra em andamento. Confira grama na circulação, os 12 blocos de canteiro e a água nas posições da planta. A opção 1 vale para obras novas ou retomadas.

### Pendências do playtest 0.4.122-alpha

- [ ] **Prioridade em jogo.** Confirmar na candidata 0.4.133 se o aldeão sai vivo do telhado, volta à escala e não retorna ao mesmo telhado (Regras 151 e 160). O resgate coloca o aldeão direto no piso se a queda excede a distância segura; o trecho da rede de ruas não para mais no topo de chaminé, muro ou telhado. No log, `338,87,1412` não deve voltar como destino. As sete notas e o roteiro estão no [relatório da 0.4.122](docs/technical/Playtest-0.4.122-2026-11-23.md).
- [ ] **Validar salto progressivo na 0.4.126.** Em degraus e cercas, o aldeão deve tentar o pulo padrão primeiro; o pulo maior só após colisão horizontal. Encalhe e saída de curral seguem exceções.
- [ ] **Verificar a travessia após fusão.** A segunda tentativa de [CI do PR #104](https://github.com/LucasRiboldi/MOD-village-1.21.1/actions/runs/45117483717/attempts/2) falhou em `aVillagerWalksBetweenTheTwoOldRoadNetworks`. N26 e a tosquia passaram nessa tentativa.

- [ ] **Verificar em jogo.** Três colunas do grafo com piso sobreposto, arco da mina (N12) e casa do mineiro (N28), incluindo recarga do mundo.
- [ ] **Verificar em jogo.** Tosquia e condução (N05, N26, N27), reserva de abate por espécie e curral, e orientação da placa do baú (N14).
- [ ] **Confirmar N26 no desnível lateral.** A vaca parava na fase `LEAD` com a guia presa. O pastor agora usa o lado oposto da abertura para manter a condução. O GameTest passou na bateria local completa após o ajuste.
- [ ] **Investigar a instabilidade de N05.** `theShepherdOnlyShearsAfterReachingTheSheep` falhou na bateria local e na primeira rodada do CI, mas passou no teste focado e na repetição do CI. Registrar a posição, o destino e a duração da tarefa na próxima falha.
- [x] **Investigar a coleta na bateria completa.** Causa: o GameTest só força os chunks da estrutura, e a busca de entidades não vê o animal a 26 blocos quando a arena vizinha não deixa aquele chunk ativo. O teste agora força o próprio chão e espera as entidades ativas antes de montar o curral (2026-12-03, PR #118).
- [x] **Curral sob árvore (A2).** Confirmado por GameTest e corrigido na 0.4.163 (Regra 406): a leitura ignora folhas.
- [ ] **Curral sob telhado.** No próximo jogo, ler `covered_gates=` no `VC_PENS`. Se passar de 0 com curral de verdade, levar ao autor a opção B (procurar a porteira em toda a altura da vila, medindo o custo em `VC_COST`).
- [ ] **Validar os currais temáticos na 0.4.127.** Conferir os seis lotes, piso 10×10 nivelado, porteira livre, entrada no grafo e circulação. Observar o destino de cada grupo quando a entrada do curral grande está indisponível, inclusive a passagem de cavalos, lhamas e cabras. Comparar contagens, nascimentos, fugas e abates em `VC_PENS` e `VC_ROUND`.
- [ ] **Validar o crescimento do rebanho em jogo.** Na 0.4.127, conferir quantos adultos e filhotes entram, nascem, saem ou morrem em cada curral e se a vila acumula animais antes de abater. Cruzar `VC_PENS`, `VC_FLOCK_EVENT` e `VC_FLOCK_HARVEST` no próximo jogo. A causa da queda observada na 0.4.122 segue em investigação.
- [ ] **Investigar ou corrigir.** Lenhador na obra e pendências de terreno e acesso do Lote A. Conferir as evidências no [plano de 28 notas](docs/technical/Plano-Playtest-0.4.115-2026-11-21.md).
- [ ] **Deliberar.** Proposta de N24 (N23 escolhida em 10-12: 🅲).

- [ ] 🔴 [Jogo da 0.4.118](docs/technical/Playtest-0.4.118-2026-11-22.md) (22-11). Validar na 0.4.126 a reserva de abate por curral, a proteção
  de animais em recintos, os dois saltos, o fechamento antes da soltura e o desvio dos demais aldeões. Investigar a queda na contagem do curral grande com os
  novos eventos. Reproduzir a entrada da vaca a partir do desnível lateral. Confirmar as três colunas de entrada do grafo e rastrear a atividade do lenhador na obra.
- [ ] 🔴 Jogo da 0.4.115 (21-11): 28 notas e seis imagens no [plano integral](docs/technical/Plano-Playtest-0.4.115-2026-11-21.md).
  Lote B implementado na candidata 0.4.116: tosquia junto da ovelha e condução pela porteira (N05, N26, N27); aguarda jogo.
  Lote A, N12/N28: a 0.4.117 trata a recusa após mudar a passagem. A 0.4.122 preserva a altura do piso da entrada. Confirmar reconexão da mina e da
  casa do mineiro em jogo e após reabrir o mundo. Os outros pontos do Lote A e os lotes C (implantação/moradia),
  D (regras/experiência) e E (fluxo/custo) continuam abertos. Preservar os sucessos N01–N04 e N06.
  Decisões arquiteturais pendentes exigem deliberação.
- [ ] 🟠 N10: confirmar na 0.4.126 que a casa nova olha para o centro quando a rua é acessível no mesmo lote. Conferir um lote bloqueado e recarregar uma obra em andamento (P).
- [ ] 🟠 N14: confirmar na 0.4.126 o baú na primeira varredura elegível com espaço disponível. Registrar separadamente a atribuição da cama, a criação do baú e a orientação da placa em casas novas e existentes (P).
- [x] N23 🅲 feita na 0.4.220 (Regra 463: cor por estado, motivo embaixo do nome, `/vc legenda`). (autor, 10-12): uma cor por estado do `time_ledger` (trabalho, caminhada, espera, bloqueio, à toa,
  encalhe, sono, fora do expediente), legenda em `/vc`, e uma linha curta com o motivo embaixo do nome
  ("esperando tábua").
- [ ] 🟠 Jogo da 0.4.114: conferir se a candidata 0.4.115 impede o retorno ao mesmo telhado após o resgate;
  a memória de caminhada persistente foi reproduzida em GameTest, mas sua relação com o retorno ainda depende do jogo (P)
- [ ] 🔴 Ciclos de playtest até todo ofício ficar abaixo de 40% parado em dois biomas, dois jogos seguidos (G)
- [ ] 🔴 Conferir em jogo as candidatas 0.4.69 a 0.4.74 (lista no `STATE.md`) (por jogo)
- [ ] 🔴 Jogo da 0.4.79 (13-11): no próximo jogo, conferir `lots_ok` acima de 0 (Regra 282) e ler as linhas
  `VC_LOG_PLACED` para achar a origem dos troncos que o autor viu (Regra 281) (por jogo)
- [ ] 🟠 Regra 283 (0.4.83): conferir no jogo que o pastor ainda recolhe o animal solto perto do curral; a folga de
  10 blocos em volta da caixa saiu (por jogo)
- [ ] 🔴 Jogo da 0.4.84 (14-11), à espera dos dados do próximo jogo (0.4.85):
  - grafo: ler `loose=` no `VC_ROAD_GRAPH` e escolher entre tábua de carvalho como caminho (nota 3), entrada da
    plantação no nível do bloco da plantação (nota 7) e entrada de estrutura em solo de pedra (nota 8) (M);
  - terreno: ler `VC_SMOOTH` (motivo de cada coluna recusada; suspeita: flor dentro de peça original da vila sai
    `protected:`) e `VC_LOT_EDGE` (degrau em volta do lote), e escolher a correção dos muros (nota 1) (M);
  - lagos isolados dentro da vila: a Regra 288 (0.4.87) aterra toda água dentro da vila na geração; conferir em
    mundo novo (por jogo);
  - mineiro (Regra 286): conferir se dorme na casa junto da mina; a água (Regra 285) resgatou 10 vezes no jogo da
    0.4.85 sem precisar de gelo (por jogo)
- [ ] 🔴 Jogo da 0.4.85 (15-11, planície, Spark `CxCKzJmQ5r`), achados da triagem ainda sem correção:
  - lenhador 46% parado (`has not moved a block` 18×) e tora de baixo deixada na árvore (nota em -238,68,212) (M);
  - degrau de 2 blocos no meio da vila (nota em -217,68,221); `VC_LOT_EDGE` com `maxStep` até 6 e
    `VC_SMOOTH` recusando por `protected:air` (M);
  - portas soltas do grafo: `loose=door@-242,68,210` e `door@-175,70,234` (casa do mineiro) em quase todo ciclo (M);
  - blocos sem origem: bloco solitário (-228,64,272) e tronco (-232,67,256) (P);
  - plantação grande: arar toda a estrutura e plantar sementes variadas dos baús, surgindo se faltar (nota) (M);
  - pedidos novos: arco da mina com piso de pedra de raio 6, baú ao pé e céu livre; casa do mineiro com luz
    externa e telhado medieval (M);
  - construtor 42% parado (24% bloqueado), pastor 25%, ferreiro 29% (Regra 51) (M)
- [ ] 🔴 Jogo da 0.4.88 (15-11, mundo novo em montanha, Spark `b28MY9TPEA`), escolhas 1A a 5A do autor:
  - grafo oscilando, peças em pilar, parede em volta da obra e fundação com 16 adultos: Regras 295 a 298 na 0.4.89
    (candidatas; o jogo da 0.4.89 mostrou 1 por ofício, `maxStep` ≤ 2 em volta das obras e 37 peças assentadas);
  - atividade por profissão: mineiro 39% e construtor 32% parados (61 `SET_ASIDE`); fazendeiro 1% sem plantação
    grande na vila nova (5A) (M)
- [ ] 🔴 Playtest da 0.4.113 em mundo novo — as nove escolhas de 21-11 (A8, A7, A9, A6, A2, A3a, A4, A5, R1)
  estão no [plano do ciclo](docs/technical/Proximo-ciclo-0113.md). Rodar `/vc salvar` antes de sair e conferir o arquivo (G)
  - Sessão de 21-11, 04:41–05:10, `VC_SUPPLY`: pedregulho ×127 (`MISSING_PIECE`, 3 entregas alternativas),
    pó de osso ×144 (9 lotes para o bosque), mudas ×8, fundação ×87 (79 de lote e 8 de talude) e caminho de terra ×1.
    Buscar fluxo físico de pedregulho e pó de osso. Distinguir os 52 drops declarados (16 corantes, 20 cristais e
    16 fragmentos de prismarinho) e os 48 animais iniciais das peças da obra.
- [ ] Jogo da 0.4.114: acompanhar o motivo da espera e a retomada por aldeão, a posição da pedra
  que a escada espera para cavar e o trânsito entre as duas redes após uma união. Salvar com `/vc salvar`.
- [ ] 🔴 Jogo da 0.4.111 (20-11, planície, colônia e8ee5291, 106 min), análise em
  `docs/audit/2026-11-21-analise-jogo-0111.md`:
  - mina com muitas aberturas e o laço do bloco solto: Regra 348 na 0.4.112 (candidata; conferir no próximo jogo);
  - o mineiro morreu para um zumbi no salão do primeiro nível (A2) (G);
  - cadeia da tora: 124 peças postas de lado, tora em estoque 0, carpinteiro e pedreiro esperando (A3) (G);
  - fazendeiro 0 colheitas entregues e pastor 6 de 6 tarefas soltas: diagnósticos A4 e A5 esperam jogo (M);
  - fundidor 71% parado: argila não achada 9× (A6, Regra 352 candidata), nenhum minério de ferro (A1) (M);
  - terra 868 no estoque, 314 recusadas (A7); travas `smelter_raw`, `bone_meal`, `value_raw`, `mine_fill` seguram
    demais, `ingot` e `wool` não agem (A8); grama espalhando conta como "o mod desfez o jogador" (A9) (P);
  - o `/vc salvar` não traz mina, grafo, obras, mortes, laços nem o jogo inteiro (R1) (M);
  - blocos que surgiram (`VC_SUPPLY`): pó de osso ×736 (`BONE_MEAL_FOR_THE_FARM`, declarado), lã branca ×117
    (`WAITED_TOO_LONG`), argila ×72 e tora ×64 (`MISSING_PIECE`), argila em bola ×32 (`CLAY_ON_REQUEST`), terracota
    branca ×10 (`APPEARING_PIECE`) — buscar o fluxo de fabricação da lã, da argila e da tora (M)
- [ ] 🔴 Jogo da 0.4.89 (15-11, mundo novo, Spark `hYkEcERV1A`, 39 min), triagem:
  - casa sem solo, frente da porta, nó da mina, curral vazio, porta solta e argila: Regras 299 a 304 na 0.4.90
    (candidatas; conferir no próximo jogo);
  - nivelamento ao longo do grafo: o pedreiro aplica a suavização da Regra 297 aos trechos do grafo (opção C) (M);
  - blocos que surgiram (`VC_SUPPLY`): argila ×240 e argila em bola ×8, cerca de carvalho ×40 e tora ×25
    (`MISSING_PIECE`); terracota branca ×47 (`APPEARING_PIECE`); prismarinho ×144 (`AUTOMATIC_DROP`) — buscar o
    fluxo de fabricação de cada um (M)
- [ ] 🔴 Jogo da 0.4.93 (19-11, montanha, colônia b66aecbf, Spark `0SMEEkMLGP`, ~35 min), triagem e escolhas do autor:
  - a vila foi medida em 175 × 152 com y de 82 a 173; o centro ficou em 195, 133, 57, no ar, e a BigHouseMOD em
    124, 149, 5, uns 60 blocos acima das casas (y 87 a 90). A boca da mina (151, 136, -18) nunca foi alcançada
    (`VC_REACH unreached`), a casa do mineiro ficou 41 min sem lote e saiu em 141, 160, -17; mineiro 0% de trabalho,
    10 `NO_PATH`. Escolha A refeita (B-1): a BigHouseMOD nasce na altura das casas, Regra 338 na 0.4.102 (candidata); o
    centro em x e z já caía no meio das casas, e o y dele quase não pesa (G);
  - blocos de terreno voando acima das casas (print do autor): o save ao sair não tem nenhum pedaço de terreno solto
    na caixa da vila; causa: a casa desce ao solo suavizado e a coluna dela não era cortada acima do piso. O autor trocou a D (linha
    `VC_FLOAT`) por limpar na geração: Regra 337 na 0.4.101 (candidata; conferir no próximo jogo em montanha);
  - Regra 51 em todos os ofícios: mineiro 73%, fundidor 55% esperando, fazendeiro 40%, construtor 31%, pastor 22%
    (12% bloqueado), pedreiro 20%, lenhador 19% (76% andando) (M);
  - blocos que surgiram (`VC_SUPPLY`): pó de osso ×672 (`BONE_MEAL_FOR_THE_FARM`, declarado), pedregulho ×36, tora
    descascada ×30 e tora ×10 (`MISSING_PIECE`), terracota branca ×31 (`APPEARING_PIECE`), pedra ×16
    (`WAITED_TOO_LONG`) — buscar o fluxo de fabricação do pedregulho, da tora descascada e da pedra; o pó de osso
    ×672 em 35 min pede teto (M); nenhuma nota `VC_BIOME_NOTE`
- [ ] 🔴 Regra 44 vazou (autor 20-11): o trabalhador do mod ganhou roupa de ofício Vanilla. Causa: a varredura
  limpava antes de contratar e só via 64 blocos do centro. Regra 341 na 0.4.105 (candidata); conferir no
  próximo jogo que `VC_VANILLA_JOB` não mostra `stripped` repetido do mesmo aldeão (M)
- [ ] 🟠 Telemetria da interferência do jogador (F1–F9) e a **reafirmação** (F3b: o jogador refaz o que o mod desfez,
  ponto de atenção que vira item a corrigir): plano em `docs/research/2026-11-20-telemetria-dos-aldeoes.md` §4 (M)
- [ ] 🟡 Próximas telemetrias A–E (movimento, fila, produção, mundo, a própria medida): mesmo plano, §4 (M)
- [ ] 🟢 Roupa própria das profissões do mod: análise em `docs/research/2026-11-20-skins-das-profissoes.md` (viável,
  caminho S1: camada no cliente com a profissão sincronizada; texturas por script Pillow com prévia) (G)
- [ ] 🔴 Jogo da 0.4.93 (19-11, planície, colônia ccac8347, Spark `AYGQ78wh44`, TPS 20, ~3 h), triagem:
  - o calçador sem ofício deixava tronco do carvalho grande no caminho: Regra 326 na 0.4.94 (candidata);
  - o pastor levava de novo o animal já no curral e ficava travado com nome vermelho: Regras 327 a 329 na 0.4.95
    (ADR-058, candidatas);
  - a terra tirada pelo jogador voltava: Regra 334 na 0.4.98 (candidata);
  - o nó da casa do mod fora do grafo (410, 65, -199): a Regra 335 (0.4.99) tira porta de cima, mas o teste com a
    BigHouseMOD real em chão plano liga a entrada; a causa no terreno da vila sai da porta solta no `VC_ROAD_GRAPH`
    (`door@...:g...[...]`) do próximo jogo (M);
  - fazendeiro 66% sem trabalhar (29× "could not reach the crop" no trigo do curral, 17× "fenced in"): Regras 332 e
    333 na 0.4.97 (ADR-060, candidatas); fardo de feno e culturas novas (opção C) ficam para depois (M);
  - Regra 51: mineiro 33% (27% era descanso de 13 desistências, 11 com o alvo da descida no pé ou na rocha): Regra 336
    na 0.4.100 (ADR-061, candidata; conferir no próximo jogo); fundidor 48% e carpinteiro 42% sem trabalhar: Regras 339, 340, 342 e 343 na 0.4.103 a 0.4.107 (as 4 fases do plano de
    ofícios e reservas: depois reserva por classe de bloco com a ADR-062, `VC_BLOCKS` e `/vc blocos`, e a medida
    das travas pequenas com `VC_KEEP` e `stock_report.py`) (M);
  - o caracol girado com degrau cavado (ADR-037 M1) recomeça a escada; com a Regra 336 o mineiro desce cavando, mas
    a escada antiga fica (G);
  - `dirt_path` sem receita e posto como `SHAPED_GROUND` (Regra 69, declarado)
- [ ] 🔴 Simulação de 3 dias da 0.4.92 (18-11, planície, modo `vizinhanca`, colônia 58cb0273), achados:
  - fila do terreno, lenhador encostado no tronco e plantação grande: Regras 323 a 325 na 0.4.93 (candidatas);
  - fila do terreno parada no dia 1 (`levelled=0`): ninguém chegou à fila (M);
  - lenhador 59% andando e 26% ocioso; `STRANDED` "fenced in" 10× num curral; espera "no task open for it" depois de
    cada soltura (M);
  - pastor 53% bloqueado (M)
- [ ] 🔴 Jogo da 0.4.91 (17-11, mundo novo, Spark `pkfBfAxYsv`, 6 min), triagem e escolhas do autor:
  - bloco de caminho alto na frente das portas (15 de 17 portas no save) e BigHouseMOD sem caminho na porta: Regras 313
    e 314 na 0.4.92 (candidatas; só em vila gerada depois);
  - jogo curto: sem `VC_TIME`; as Regras 305 a 312 seguem sem medida em jogo;
  - blocos que surgiram (`VC_SUPPLY`): pó de osso ×16 (`BONE_MEAL_FOR_THE_FARM`, declarado) e terra arada ×9
    (`SHAPED_GROUND`) — nenhum novo a buscar fabricação (P)
- [ ] 🔴 Jogo da 0.4.90 (16-11, Spark `91TxnT5c0X`, 248 min), triagem e escolhas do autor:
  - entrada da casa (`doors:0`), aresta fixa, telhado como chão, argila em laço, curral vazio, fazendeiro parado,
    construtor sem areia e mineiro encalhado 14 vezes: Regras 305 a 312 na 0.4.91 (candidatas; conferir no próximo jogo);
  - blocos que surgiram (`VC_SUPPLY`): areia ×127 (`MISSING_PIECE`, para vidro), tora ×18 e pedregulho ×6
    (`MISSING_PIECE`), argila ×225 e bola de argila ×149 (`CLAY_ON_REQUEST`), terracota branca ×47
    (`APPEARING_PIECE`), grama ×87 (`SHAPED_GROUND`) — buscar o fluxo de fabricação da tora e do pedregulho (M)
- [ ] 🔴 Jogo da 0.4.86 (15-11, planície, Spark `GHWvjlPaPs`, 37 min, 8 notas), achados da triagem:
  - casas e lampião sobre o lago (notas 10:15 e 10:24): Regra 288 na 0.4.87, candidata; conferir em mundo novo (por jogo);
  - fazendeiro 0%: faltava semente em baú; Regra 289 (candidata) — obra semeada, semente que surge, terra arada,
    2 fazendeiros por plantação grande;
  - grafo e tábua: Regra 291 (candidata); a casa do mineiro a cerca de 80 blocos do centro, fora da caixa, segue
    solta (`door@-278,67,-205`): o caminho fora da caixa só conta se encostar no de dentro (Regra 224) (M);
  - torres e `protected:air`: Regra 292 (candidata) — a torre era minério na coluna; conferir em mundo novo e com o
    pedreiro em mundo antigo;
  - arco da mina: Regra 293 (candidata) — pátio de pedra de raio 6, céu livre, nó de entrada à frente do arco;
  - lenhador 71% parado (`NO_PROGRESS` 7×), construtor 40% (`SET_ASIDE: no material` 132×) (M);
  - contagem dos blocos que surgiram sozinhos não feita na triagem (P)
- [ ] 🟠 Estado e implementação nas 81 regras de `docs/RULES.md` que não têm essas colunas (M)
- [ ] 🟠 Número próprio para o teto de 15% de ócio; "Regra 51" hoje tem dois sentidos (P)
- [ ] 🟠 Fechar os conflitos C-12, C-13 e C-15 de `docs/audit/RULE-RECONCILIATION.md` (P)
- [ ] 🟠 Estado "confirmada em jogo" nas regras e no `STATE.md`, com as já vistas marcadas (P)
- [ ] 🟡 "Recurso que surge" reduzido a exceções declaradas e medidas por jogo (M). No jogo da 0.4.68: trigo ×467,
  lã ×144 (`WAITED_TOO_LONG`); tora ×43, tábua ×20, pedra lisa ×8 e bancadas (`MISSING_PIECE`); terracota ×47
  (`APPEARING_PIECE`); prismarinho ×144, favo ×20 e corantes (`AUTOMATIC_DROP`)
- [ ] 🟠 ADR-055 item 12: segunda frente de mina (com 3 ou mais mineiros, desce três níveis pela mesma escada e cava lá); pede ADR nova antes do código (G)
- [ ] 🟡 **Item MAE:** primeira obra pedida em jogo pela fila do construtor (`/vc mae obra <modelo>`, `VC_MAE_SITE` de
  `queued` a `done`), obra longe da vila, socorro (Regra 222) e a recusa que só mostra o motivo do último lote
- [ ] 🟡 **Nascimentos:** 0 em 63 min na 0.4.43 com 28 camas para 19 aldeões; conferir nascimentos por dia e `UPKEEP`
  no diário, e se a manutenção tira tábua da obra
- [ ] 🟡 **Grafo:** `Corridor` e `StripLot` ainda traçam caminho próprio antes de pedir ao grafo (ADR-048);
  `LINKS_PER_READ`=1 e a ligação que falha gasta a vez das outras partes; obra demolida não solta o ramal fixo
- [ ] 🟡 **Velas:** o carpinteiro faz 16 velas de cada uma das 17 cores para o estoque, e nada as usa
- [ ] 🟡 **Guarda de laço:** cobre oficina e fornalha; a coleta (lenhador, superfície) segue só com os prazos de sempre
- [ ] 🟡 **Reserva da mina:** reserva exclusiva por bloco e frente exclusiva por mineiro (dois mineiros no mesmo túnel)
- [ ] 🟡 **Chegada física:** caminho calculado que não vira chegada em 140 tiques, mesmo com `WorkTargets` ativo;
  separar geometria, tolerância de chegada e interferência do Brain antes de mexer
- [ ] 🟡 **Medida do diário:** trabalho auxiliar sem marca ainda conta como espera no `time_ledger`; medir `NO_PATH` e
  `NO_PROGRESS` por ofício
- [ ] 🟡 **Entrega física da obra:** medir no save a entrega de `CALCITE` pelo mineiro contra as inserções instantâneas;
  bloco sem catálogo ganha cadeia de profissão ou fica no recurso terminal; reserva sem retirada não deve impedir
  outra profissão de atender a peça
- [ ] 🟡 **Biomas** (jogos de bioma do portão Beta):
  - taiga: casa presa no último bloco por tronco natural no volume e por peça sem apoio (`UNSUPPORTED`);
  - deserto: mineiros andando 36% da vila alta até a mina do lago; `storage_majest` pedindo deepslate, calcita, folha de
    acácia e pinheiro; fundidor e fazendeiro esperando 41–42%;
  - rotas que travam na execução (`STALLED`): arenito liso, cortado e comum no deserto; bloco e camada de neve;
    vidraça e terracota colorida na savana;
  - terraplanagem fase 2 (subida de 1 em 1) para ermos e taiga nevada;
  - lavoura e viveiro com camada de neve em cima do chão;
  - reserva de madeira onde não há árvore (lenhador 85–88% bloqueado no deserto);
  - mineiro com alvo alto demais e sem onde pisar (`TOO_HIGH`, `NO_STANDING_POSITION`);
  - `NO_TASK` de tronco e madeira de acácia na savana; melancia sem rota

## F2 — Save e desempenho (3 a 4 semanas, em paralelo com a F1)

- [ ] 🔴 Cópia de segurança do `villagecolony_colonies.dat` antes de gravar, ou leitura de recuperação que não grava o
  estado vazio quando o arquivo existia e falhou (M)
- [ ] 🔴 Saves de 2 ou 3 versões publicadas lidos num teste; GameTest de parar e reabrir o servidor (M)
- [ ] 🔴 Ciclo da colônia repartido entre tiques, com orçamento de tempo e retomada (hoje até 93 ms com 1 vila e
  458 ms com 4 ou mais) (G)
- [ ] 🟠 Versão de esquema nos outros 4 arquivos que o mod grava (P)
- [ ] 🟠 NullAway em `data/save` e `fabric/adapter` (P/M)
- [ ] 🟠 Overlay recortado pela vila do jogador ou pela distância (hoje manda todos os trabalhadores a todo jogador) (P)
- [ ] 🟠 Gravação dos ledgers e do diário fora da thread do servidor (P)
- [ ] 🟡 Perfil "carga" no Sentinela, com N vilas e teto de custo por tique (M)
- [ ] 🟠 **Estado só em memória:** o plano do caminho (`PlannedPaths`) e as bocas antigas da mina (`MineEdge.PAST`) se
  perdem ao reiniciar o jogo
- [ ] 🟡 **Custo do MAE:** cada `/vc mae obra` travava o servidor cerca de 2,5 s (`MaeSites.start`) e a
  `MaeGenerationEvidence.onChunkGenerate` custava 6,4% do servidor (Spark `btHEJgIYWb`); medir de novo
- [ ] 🟡 **Estoque sem teto:** pedregulho de 554 a 13.579 em 16 min na 0.4.42 e 2.256 na 0.4.68; ver se falta teto de
  produção ou se é leitura de baús
- [ ] 🟡 **Testes do expediente:** `WorkClockTest`, `WorkHoursGameTest`, `OffHoursReleaseGameTest` e
  `BuildProgressGameTest` usavam o expediente antigo; `TaskLoopGuard` e `MineSideWork` sem teste
- [ ] 🟡 **Bateria de escassez** (R-158): falta total de madeira, água, semente, animal, combustível, ferramenta, baú
  livre e lote; esperado: alternativa válida ou bloqueio explícito

## F3 — Servidor e compatibilidade (2 semanas) → portão versão candidata 0.9.0

- [ ] 🔴 `ColonyTorches` fora da geração de mundo ou seguro entre threads (`HostileSpawnMixin` em `CHUNK_GENERATION`
  usa `HashMap` estático nas threads `Worker-Main`) (P)
- [ ] 🔴 Servidor dedicado com 2 clientes por 30 minutos, com Spark e `cost_ledger` (M)
- [ ] 🔴 Matriz mínima com Lithium, FerriteCore, ModernFix e um mod de aldeão: o jogo sobe e o mundo abre (M)
- [ ] 🟠 **Flowing Fluids** (instalado no jogo do autor, `flowing_fluids 1.0.8`): água finita com deslocamento. No jogo de 13-11 o bloco posto num buraco de água empurrou a água para cima ("enableDisplacement": true); não é defeito do Village Colony, mas ele muda a água que a horta, a plantação grande e a mina esperam. Desativado no jogo do autor em 13-11 (JAR renomeado para `.disabled`, decisão dele); volta na matriz de compatibilidade (M)
- [ ] 🟠 Permissão de op em `/vc bioma nota` e `/vc dados`, com limite no texto (P)
- [ ] 🟠 Teto ou rotação do diário e dos ledgers; interruptor das linhas `VC_*` em produção (P)

## F4 — Experiência do jogador (2 a 3 semanas)

- [ ] 🔴 Todas as mensagens em chaves de idioma, com inglês (hoje 49 em `Text.literal` e 25 traduzíveis) (M)
- [ ] 🔴 `/vc config` com interruptor por vila e pausa da colônia (M)
- [ ] 🔴 Guia curto do jogador em inglês e português: o que acontece, o que dá para fazer, como parar (M)
- [ ] 🟠 README de jogador separado do de desenvolvimento; capturas e GIF (P)
- [ ] 🟡 **Mensagem do fundidor:** "none of N colony chests had" mente quando o cru existe e a reserva impede

## F5 — Publicação (1 a 2 semanas) → portão 1.0.0

- [ ] 🔴 Declaração de uso de IA no README e nas páginas (o Modrinth exige desde 08-2026) (P)
- [ ] 🔴 Procedência do ícone, das texturas e das estruturas; `NOTICE` com a `big_house_mod.nbt` (cópia editada da
  Mojang); decidir refazer ou declarar (P/M)
- [ ] 🔴 Páginas no Modrinth e no CurseForge com descrição em inglês, ícone, galeria e changelog (M)
- [ ] 🔴 Release que roda os testes e publica o mesmo JAR jogado, amarrada ao CI do mesmo SHA (M)
- [ ] 🟠 Versão semântica a partir do corte de funcionalidades; canais beta e estável (P)
- [ ] 🔴 Fechamento: dois playtests limpos na candidata e Regra 51 (≤ 15%) em três biomas (G)

## Depois da 1.0 (dívida declarada)

- [ ] Contexto por servidor no lugar dos serviços estáticos de `VillageColonyMod` (G)
- [ ] `fabric/work` em grupos por profissão com dependência num só sentido (G)
- [ ] NullAway em toda a camada fabric (G)
- [ ] Nenhum método acima de complexidade cognitiva 25; teto por complexidade no lugar do de 500 linhas (M)
- [ ] Comentários datados abaixo de 300 (contínuo, ADR-035 §6)
- [ ] PIT estendido a pacotes puros de `fabric/work`; 10 a 20 propriedades jqwik nos sistemas com mais sobreviventes (M)
- [ ] Migração da fronteira da mina entre formas, em vez de descartá-la (G)
- [ ] `doMobGriefing` ou gamerule própria para o trabalho que altera terreno (M)
- [ ] **Regras provadas só por classe:** subir as ~95 regras em que o teste só usa a classe indicada para um teste que
  cita a regra (`docs/testing/regras-e-testes.md`); provas parciais das Regras 178, 172 e 171; sem teste próprio as
  Regras 220, a desistência da obra pedida, `MaeSites.move`, a busca de lote pela rede, o fundidor nas ajudas de chão, a
  pedreira em `MineDigging`, o teto de pastor, o diário com produto, a zona que cresce na ponta e o registro de cada
  suprimento (Regra 111)
- [ ] **Frutos de caule:** melancia, abóbora e jarro fora da plantação grande até o fazendeiro saber colher
- [ ] **Quarteirões:** o grafo só fecha retângulo pelo anel, pelas retas e pela ponta; sem busca própria
- [ ] **Sentinela futuro:** camada visual de cliente em spike isolado, publicação Allure entre máquinas, laboratório
  serial de carga com JFR (`docs/superpowers/plans/2026-11-02-sentinela-futuro.md`); bancada de bioma mais fiel
- [ ] **Contratos de tarefa:** ausência com invalidação por evento (R-021/R-027), prazo e critério de sucesso na `Task`
  (R-047/R-050), estados de disponibilidade (R-019), animal inacessível fora do plantel (R-107)
- [ ] **Sistemas novos, sem decisão:** transporte físico de itens (R-140 a R-142), itens de outros mods (R-026),
  adaptador para versões futuras do Minecraft (R-003/R-163)
- [ ] **Estilo do bioma vizinho** para biomas fora da tabela (ermos, picos de gelo, selva, floresta escura, cerejeira)
- [ ] **Cobertura:** `fabric.command` em 27% e o cliente em 0% (AUD-11); imports não usados (AUD-15)

## Regra de teste

Todo teste novo ou alterado: **o commit diz a mutação feita e que o teste caiu com ela**. Teste que passa com a regra
desligada não entra como prova. Cenário fora da arena de 8x8 bate na barreira da borda.

## Decisões do autor que faltam

Nenhuma: as 14 de 13-11 estão na ADR-055.

## Decidido, não fazer

- Obra antiga fica como está: mudanças valem daqui para frente (casas antigas sem piso não são refeitas).
