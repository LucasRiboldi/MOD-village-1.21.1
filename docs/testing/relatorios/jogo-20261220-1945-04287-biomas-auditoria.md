# Playtest da 0.4.287 em quatro biomas

## Resumo para o jogador

A vila cresceu nos quatro biomas que deixaram registros. O teste gerou cinco colônias, porque a planície nevada teve duas que se uniram. A Savana fica sem medição nesta rodada. As vilas terminaram 53 obras durante o jogo.

1. **A mina do deserto precisa de atenção primeiro.** Houve escavação, mas os mineiros devolveram as 27 tarefas que pegaram. Um mesmo pedido foi entregue aos mineiros 20 vezes e voltou 20 vezes. Também houve água perto do abrigo subterrâneo.
2. **O comportamento variou até dentro da neve.** Em uma colônia, o mineiro passou 91,3% do expediente registrado trabalhando. No grupo que recebeu a outra colônia, o valor foi 30,7%. Isso ajuda a buscar o que mudou no caminho e nos pedidos.
3. **Mais leve nas amostras, ainda acima da meta de filas e pausas.** O p95 do tempo dos tiques caiu nos quatro biomas medidos em relação à 0.4.237. Em cada colônia ainda houve ofícios acima do limite da beta de 40% de tempo parado, bloqueado ou em falha quando havia trabalho.

O [caderno de métricas](jogo-20261220-1945-04287-biomas-metricas.md) traz o tempo, as tarefas, as entregas e os episódios registrados por aldeão e por ofício. A [releitura dos cinco saves](jogo-20261220-1945-04287-cinco-saves.md) acrescenta os dados por arquivo e o diário completo.

## Fontes e cobertura

Minecraft 1.21.1, Fabric Loader 0.17.2, Village Colony 0.4.287 confirmado na linha 95 de `latest.log` e na análise persistida. Código local em `c6738e5b`. Horários locais de 20/12/2026. Obras são eventos de conclusão durante os recortes.

| Bioma e colônia | Mundo | Janela local | Aldeões / empregados / camas no último registro | Obras nesta sessão | Nós / ligações de rua |
| --- | --- | --- | ---: | ---: | ---: |
| Planície `ac7a10d1` | Novo mundo | 19:45:52–20:54:31 | 13 / 10 / 19 | 19 | 62 / 56 |
| Taiga `8a0e5a1a` | Novo mundo (1) | 20:02:06–20:55:20 | 19 / 12 / 21 | 7 | 38 / 37 |
| Deserto `fb64e6cc` | Novo mundo (2) | 20:07:13–21:08:13 | 26 / 20 / 31 | 22 | 78 / 77 |
| Nevada A `cf0070f3` | Novo mundo (3) | 20:41:49–21:01:28 | 12 / 9 / 15 | 2 | 39 / 37 |
| Nevada B `763e7900` | Novo mundo (3) | 20:57:50–21:09:46 | 34 / 19 / 45 | 3 | 99 / 91 |

- Em `%APPDATA%/.minecraft/saves/<mundo>/villagecolony/analytics/`, foram conferidos 516 registros persistidos, quatro retratos de `/vc salvar` e cinco notas. A Nevada A tem registro contínuo, sem retrato manual próprio. Às 21:01:36, `VC_ROAD_MERGE` confirma sua incorporação pela Nevada B. O registro de fusão informa 12 aldeões, nove tarefas, uma obra aberta, cinco construções e uma mina transferidos.
- Em `%APPDATA%/.minecraft/logs/`, os quatro conjuntos de diários de 19:45:00, 20:00:47, 20:03:46 e 20:24:40 preservaram 98.375 eventos de ações, 69.512 linhas de alteração de blocos, 213.261 registros de terrenos candidatos e 39 levantamentos de terreno. Os recortes usam o ID de colônia e os tiques do jogo. As janelas de relógio se sobrepõem e têm pausas, por isso a duração real entre a primeira e a última linha serve apenas para localizar eventos.
- `game_report.py` e `time_ledger.py` rodaram para os cinco recortes. `biome_report.py` encontrou `IndexError: no such group` ao ler o formato de tempo atual. A comparação foi reconstruída com análise persistida, retratos, diários e dados do mundo lidos com `save_read.py`. Sem anexo visual localizado.
- O candidato a quinto teste, `Novo mundo (4)`, tem estado salvo sem colônia, mina ou ruas do mod. Às 20:53:02, o jogo registrou `Failed to create access for Novo mundo (4)`, com erro de arquivo ocupado. Depois registrou um salvamento desse mundo. Nenhuma fonte desta sessão identificou uma colônia na Savana.
- Base recente em outros mapas na [0.4.286 da taiga e do deserto](jogo-20261220-1608-04286-auditoria.md). Base de cinco biomas na [0.4.237](jogo-20261213-144121-5-biomas-auditoria.md), com outros terrenos, populações e quantidades de trabalho. As diferenças entre sessões são observadas, com causa ainda aberta.

### Cobertura do mod nesta sessão

| Sistema | Resultado e limite da observação |
| --- | --- |
| Instância e persistência | **Funcionou** nos quatro mundos com registro do mod. Os dados de aldeões, obras, minas e ruas chegaram ao save. **Falhou** uma tentativa de acesso a `Novo mundo (4)`. Retomada controlada de obra após fechar e reabrir ficou sem dados. |
| Colônia, população e saúde | **Funcionou** nas contratações e na fusão das duas Nevadas. **Falhou** a retenção de duas camas livres por aldeões sem ofício. Três mortes registradas, com causas descritas abaixo. |
| Coordenação e navegação | **Falhou** em pedidos repetidos da mina do deserto. **Funcionou** no fechamento de três dos quatro pedidos observados do mineiro da Nevada A. |
| Terreno, lotes e ruas | **Funcionou** na aceitação de lotes e persistência das ruas. **Falhou a meta** de custo e percentual de traçados na taiga. O suposto nó dentro de bloco segue inconclusivo. Apoios, canais e proteção de blocos do jogador seguem sem inspeção em todos os lotes. |
| Obras e reparos | **Funcionou** na conclusão de obras em todos os biomas medidos. **Falhou** a cadeia de materiais em pedidos de carvalho, arenito e cana. Acabamentos de cada molde e cinco obras nos primeiros cinco dias de cada bioma seguem sem verificação. |
| Mineiro | **Funcionou** a escavação nos quatro biomas. **Falhou** a conclusão das tarefas no deserto e na Nevada B. Água chegou perto do abrigo antigo do deserto. De quem partiu a abertura e se o abrigo foi quebrado pelo mineiro ainda estão em investigação. |
| Lenhador | **Funcionou** o corte e houve 22 conclusões em 27 atribuições na taiga. **Falhou a meta** de devolução no deserto, com 7 em 9. Proteção de árvore do jogador e replantio após corte ficaram sem verificação dirigida. |
| Pedreiro | **Funcionou** a fabricação e reposição na taiga. **Falhou** o fluxo do vaso no deserto, com espera registrada por ingrediente. |
| Fundidor | **Funcionou** o depósito de produtos. **Falhou** parte da fila de arenito por falta de insumo no deserto. Política de carvão e recuperação após baú lotado seguem inconclusivas. |
| Carpinteiro | **Funcionou** a fabricação com depósito. **Falhou** a obtenção de carvalho para parte dos pedidos de obra na planície. |
| Fazendeiro | **Funcionou** a colheita. **Falhou** a obtenção da cana para a obra do deserto. Exaustão de sementes e retomada com baú liberado ficaram sem teste dirigido. |
| Pastor e currais | **Funcionou** o trabalho com rebanho observado no diário. **Inconclusivo** o fechamento do portão em cada entrada, a disputa de reservas e o caminho do Zelador no curral pequeno vazio. Saltos registrados foram do pastor. |
| Zelador e construtor | **Funcionou** no chão e nas colocações de obras. **Inconclusivo** o teste de uma rua impossível após obra distante e após editar o ponto exato. |
| Estoque e economia | **Funcionou** a produção física de vários materiais, incluindo a areia natural no deserto. **Falhou** a entrega normal em 46 eventos que acionaram suprimento excepcional. |
| Interface | **Funcionou** `/vc salvar` e `/vc bioma nota`. **Inconclusiva** a correspondência visual das marcações de lotes e mina. Permissões e multiplayer ficaram **não exercitados**. |
| Desempenho e telemetria | **Funcionou** a série de tempo e o registro de custo dos tiques. **Falhou** o leitor automático de biomas e houve sobreposição no log principal. Perfil por fase com Spark ou JFR e casos de carga longa ficaram **não exercitados**. |

## Aldeões, tempo e desempenho

| Colônia | Trabalho do mineiro no expediente | Tempo improdutivo do mineiro com demanda | Ofícios acima de 40% com demanda | Tempo por tique em ms, n / mediana / p95 / máximo |
| --- | ---: | ---: | ---: | --- |
| Planície | 27,1% | 42,2% | 5 de 9 | 56 / 8,0 / 11,1 / 13,5 |
| Taiga | 26,3% | 45,4% | 3 de 9 | 43 / 9,5 / 15,6 / 23,3 |
| Deserto | 34,7% | 46,6% | 6 de 9 | 46 / 9,9 / 13,0 / 18,3 |
| Nevada A | 91,3% | 1,1% | 4 de 9 | 14 / 10,3 / 13,6 / 13,6 |
| Nevada B | 30,7% | 60,3% | 4 de 9 | 8 / 7,8 / 9,8 / 9,8 |

O p95 indica o valor abaixo do qual ficaram 95% das amostras pelo método de posto mais próximo. Na 0.4.237, foi 23,2 ms na planície, 27,6 na taiga, 24,6 no deserto e 18,4 na nevada. A Nevada B teve só oito amostras. Os 42 registros diários da auditoria interna reportaram zero problemas no que ela mede. Os diários detalhados ainda mostram encalhes, devoluções e faltas de material.

### Ritmo de crescimento

A tabela alinha as colônias pelo primeiro retrato automático. Cada faixa de 60.000 tiques corresponde a 50 minutos de jogo à taxa nominal. O tempo real e o estágio inicial das vilas variaram. Uma faixa incompleta mede somente os tiques registrados. A Nevada B recebeu aldeões, obras e uma mina durante o recorte.

| Colônia | Aldeões no primeiro e no último retrato | Obras nos primeiros 60.000 tiques | Obras de 60.001 a 120.000 | Obras no restante |
| --- | --- | ---: | ---: | ---: |
| Planície | 10 para 13 | 4 | 4 | 11 |
| Taiga | 13 para 19 | 1 | 0 | 6 |
| Deserto | 12 para 26 | 4 | 5 | 13 |
| Nevada A | 11 para 12 | 2 | 0 em faixa parcial | — |
| Nevada B | 20 para 34 | 3 | 0 em faixa parcial | — |

A taiga teve o intervalo mais longo sem conclusão. Passaram 135.241 tiques entre a primeira e a segunda obra concluída. Nos mesmos 120.000 tiques iniciais de exposição, a planície concluiu oito obras, o deserto nove e a taiga uma.

## Achados por prioridade

| ID | Prioridade e evidência | Observação, impacto e próxima prova |
| --- | --- | --- |
| M1 | **P1, ciclo confirmado** | Nota das 20:37:26 no deserto, t145.204, `(-196,17,-321)`. O autor viu mineiros travados na descida. Houve escavação local depois. No trecho antigo, `446b3303` acumulou 13 tentativas de refazer caminho e 14 pausas no mesmo alvo `(-193,18,-320)`. O pedido `421db39f` circulou 20 vezes, dez perto do acesso novo. Às 20:57:20 surgiu outro arco em `(-310,69,-444)`. O diário posterior mostra `f7433434` ainda no subsolo antigo, com destino no acesso novo. O registro confirma a troca de destino e o ciclo. O gatilho exato da troca e o estado da escada na hora da nota continuam em aberto. |
| M2 | **P1, água confirmada, dano pelo mineiro inconclusivo** | Notas do deserto às 21:05:00, t264.105, em `(-195,41,-335)`, e às 21:05:51, t268.470, em `(-199,41,-332)`. O diário do mundo registra água na galeria antes das notas e o save ainda contém água perto de cama e porta em `(-199,42,-339)`. Há remoção de pedra pelo jogador mais tarde em `(-198,42,-340)`, seguida de nova entrada de água. No recorte perto da segunda nota não há ação de escavar atribuída ao mineiro que demonstre dano à parede. Falta reproduzir a chegada da água e fotografar a primeira abertura. Regra 557, `MineBunkerCare`. |
| M3 | **P1, ciclo confirmado na colônia nevada** | Nota das 21:09:28, t134.391, `(1387,18,-689)`. Na Nevada B, seis de oito tarefas do mineiro foram devolvidas, algumas após 400 tiques, e nenhuma fechou. Os ciclos de `3cfdf4e7` e `f647a19b` aparecem antes da nota. `9a5e58f5`, da mina incorporada, tinha entrado em sono no bunker no t133.680. O aldeão que o autor viu no ponto exato ainda precisa ser identificado. |
| R1 | **P2, pedido do autor, ocorrência histórica inconclusiva** | Nota das 20:11:15 na planície, t186.961, `(281,76,-460)`. O autor pediu que nenhum nó do grafo fique dentro de blocos. O save final tem ar nessa posição e o grafo não contém nó ali ou a até oito blocos de distância de Manhattan. Uma imagem do marcador e um retrato na hora distinguiriam nó físico de marca de outro grafo ou de um estado já modificado. |
| R2 | **P2, metas de rua falharam na taiga** | No recorte disponível, 155 de 685 traçados falharam (22,6%) e a montagem teve média de 168,1 ms em 95 registros. Na 0.4.286, a taiga teve 20 de 2.862 (0,7%) e 56,9 ms. O deserto atual teve 10 de 1.359 (0,7%) e 88,5 ms em 169 registros, ambos dentro das metas. Os terrenos diferem. O teste de editar o ponto bloqueado segue necessário. |
| S1 | **P2, faltas confirmadas** | O deserto tem 203 unidades de arenito liso marcadas `STALLED`, além de 42 de arenito cortado. O pedreiro registrou 4.391 s de bloqueio por ingrediente de vaso e o fundidor 1.998 s esperando insumo de arenito. Na planície ficaram 291 troncos de carvalho supridos. A taiga instalou seis vidraças e ainda precisou de três do suprimento por `NO_ROUTE` apesar da produção local. |
| C1 | **P2, perda confirmada em dois aldeões sem ofício** | `VC_BED_LOST` às 20:04:41 na taiga (`1de2bf20`, cama `348,97,-4`) e às 20:58:05 na nevada (`8f6e1659`, cama `1373,63,-585`). As duas camas estavam livres e presentes. O log disponível da 0.4.287 não trouxe o marcador para mineiro. Os diários mostram mineiros e pedreiros dormindo nas duas áreas previstas. O caso de passagem bloqueada que reabre com a reserva intacta segue provado apenas no GameTest da Regra 579. |
| H1 | **P2, mortes registradas** | Zelador `d3dca83c` caiu na planície às 19:52:38 em `(345,23,-570)`. Na nevada, `6f5df3dc`, sem ofício, morreu dentro de bloco às 21:09:04 em `(1316,63,-733)`. As causas de movimento ou terreno que levaram às duas mortes seguem abertas. O deserto registrou `player` como causa da morte de `446b3303` às 21:06:04. |
| T1 | **P3, diagnóstico da instância** | O log mostrou três pacotes ZIP com `invalid CEN header`, dois registros de metadados sem `pack_format`, falha de OpenAL com som desativado e uma leitura de dados de atualização expirada. O erro de acesso do quinto mundo e a sobreposição do log limitam a auditoria. A relação desses erros com a navegação não foi demonstrada. |

Os 72 teletransportes da análise persistida têm motivo escrito. Foram 49 por falta de caminho até a cama à noite, 12 por aldeão parado à noite com caminho existente, 10 para iniciar na moradia do ofício e um por falta de degrau natural. A contagem cobre os eventos gravados. Falta observar um aldeão distante ainda capaz de voltar a pé para testar essa condição de resgate.

### Suprimento excepcional a esclarecer

A trilha do diário registra 46 entregas excepcionais, com 652 unidades, e 11 erros `VC_SUPPLY_ERROR` no log textual disponível. Cada linha abaixo agrupa as entregas persistidas por colônia. A Regra 51 e os limites de suprimento das ADR-028 e ADR-034 orientam a revisão do fluxo.

| Colônia | Eventos / unidades | Itens com entrega excepcional |
| --- | ---: | --- |
| Planície | 31 / 346 | 291 troncos de carvalho, 48 argilas, 4 estantes, 1 mesa de cartografia, 1 mesa de arquearia, 1 atril. |
| Taiga | 1 / 3 | 3 vidraças sem rota. |
| Deserto | 10 / 253 | 207 arenitos lisos, 42 cortados, 2 canas, 1 pepino-do-mar, 1 mesa de cartografia. |
| Nevada A | 4 / 50 | 30 cercas de pinheiro, 12 sementes de trigo, 4 portões de pinheiro e 4 tochas no fim de obra. |
| Nevada B | 0 / 0 | Sem evento no registro da sessão. |

## Evolução desde a última rodada

| Correção | Resultado observado nesta rodada | Prova que falta |
| --- | --- | --- |
| **0.4.280, perdas de cama e resgate** | A 0.4.286 registrou sete perdas em quatro mineiros. Agora há duas em aldeões sem ofício no trecho retido. O registro da cama presente funciona. Os recortes têm cobertura e populações diferentes. | Conferir o resgate em falta real de camas e o motivo de cada ajuda. |
| **0.4.281, saída do ciclo do mineiro** | A taiga passou de 52,4% para 26,3% de trabalho registrado. O deserto teve 27 devoluções em 27 atribuições. A Nevada A foi o melhor caso, com três conclusões e 91,3% trabalhando. | No mesmo mapa, pedir que refaça a rota ou libere o túnel no prazo e que o próximo mineiro produza. |
| **0.4.282, entrada mais alta** | Na taiga, o arco a +28 blocos recebeu `reached=true` e a mina registrou 2.939 escavações. No deserto, os dois arcos da rodada foram marcados acessíveis. Surgiu o caso de um mineiro no subsolo antigo com destino ao arco novo. | Acompanhar a mesma tarefa até a entrada 40 blocos acima e testar a troca de arco durante trabalho subterrâneo. |
| **0.4.283, rua impossível** | A taiga ficou acima de 20% de traçados com falha e 100 ms médios. O deserto ficou abaixo de ambos. A planície teve 54 falhas em 873 traçados (6,2%) e 39,6 ms em 132 custos. | Provocar a falha, construir longe e depois mexer no ponto bloqueado. |
| **0.4.284, árvore sem caminho** | Há `VC_LUMBER_TREE_WAIT` com pausa de 600 tiques. No deserto a devolução caiu de 11/13 para 7/9, ainda longe do alvo abaixo de 25%. Na taiga passou de 14/46 para 5/27. | Rastrear o mesmo pedido da árvore em espera até corte e entrega por outra árvore. |
| **0.4.285, detecção de travamento** | O aviso disparou desvios e espera no ponto difícil. Nos registros da Nevada B, sono e avisos de ciclo pertencem a momentos distintos. No deserto, houve desvio seguido de nova devolução em vez de conclusão. | Repetir o caso controlado e conferir retomada útil e silêncio durante a pausa normal. |
| **0.4.286, pedreiro, cana, areia e curral** | Taiga com reposição, 42 de 42 tarefas de fabricação de areia concluídas, e seis vidraças instaladas. Deserto com oito coletas naturais de areia concluídas em oito atribuições, 128 unidades, e sete atribuições de cana devolvidas, sem entrega normal. | Refazer a reposição com obra aguardando vaso. Repetir com cana e areia disponíveis perto da obra. Observar o Zelador usar o portão no curral pequeno vazio. |
| **0.4.287, reserva de cama** | Mineiros e pedreiros chegaram a dormir na taiga e no deserto. Dois aldeões sem ofício perderam camas válidas. | Registrar a reserva do mesmo aldeão antes do bloqueio, durante a nova rota e ao dormir na mesma cama. |

A sessão teve ganhos de produção, melhor tempo de processamento nas amostras e sinais de retrabalho importantes. A beta ainda precisa de **dois playtests seguidos** com **cada ofício em até 40% de tempo improdutivo com demanda em dois biomas**. Também seguem abertas as verificações da saída de currais, da retomada de obras e do motivo dos resgates. [Critérios da beta e da 1.0](../../audit/road-to-1.0/15-RELEASE-CRITERIA.md#o-que-bloqueia-a-beta-050).

## Próxima decisão

- 🅰️ **Proteger o abrigo do deserto.** Reproduzir a água perto da cama e testar a vedação com um GameTest. É a menor mudança e deixa os pedidos repetidos para outra etapa. GPT-6.2 Sol, esforço médio.
- 🅱️ ⭐ **Corrigir a proteção do abrigo e o ciclo da mina.** Reproduzir em testes separados a entrada de água e o mineiro que recebe um novo acesso ainda no túnel antigo. Conferir que o abrigo fica seco e que o mineiro conclui a tarefa ou libera outro para trabalhar. Abrange os dois riscos que apareceram no deserto. GPT-6.1 Sol, esforço alto.
- 🅲 **Rever como as minas mudam de entrada e como os caminhos são guardados.** Incluir colônias que se unem, galerias antigas, reservas, retorno e registros por mundo. Pode evitar outros casos parecidos e exige mais cenários para proteger o funcionamento atual. GPT-6.2 Astra, esforço alto.

## Próximo playtest

1. **Deserto.** Perto do arco antigo, ligue `/vc mina grafo ligar`. Acompanhe um mineiro desde a descida até a entrega no baú. Se a entrada da vila mudar, registre o ponto em que ele estava e o destino. Perto da cama, anote a primeira água com `/vc bioma nota <texto>`, guarde uma imagem da parede e faça `/vc salvar` antes de editar o bloco.
2. **Taiga.** Siga o mineiro e um pedreiro no descanso. Anote a cama e a passagem difícil. Em seguida, siga um pedido de cana e areia até a coleta, fabricação ou entrega automática. Guarde o resultado mesmo que a obra conclua.
3. **Planície.** Ao ver um nó enterrado, guarde uma imagem com o marcador ativo, anote a coordenada e salve antes de mexer no chão. Ligue `/vc lotes ligar` para acompanhar um lote recusado. Observe se uma obra longe aciona nova tentativa e se mexer no ponto exato libera o pedido.
4. **Nevada.** Salve cada colônia antes de elas se unirem e salve a resultante depois. Compare quais pedidos e minas continuam disponíveis. Quando aparecer repetição, anote o aldeão, posição, tarefa e se ele chegou à cama ou entregou algo.
5. **Savana.** Abra um mundo por vez. Faça `/vc salvar` perto do sino e confira a mensagem de criação do retrato antes de sair. Acompanhe as mesmas condições iniciais nos cinco biomas e conte as obras de cada vila até o quinto dia de jogo.
