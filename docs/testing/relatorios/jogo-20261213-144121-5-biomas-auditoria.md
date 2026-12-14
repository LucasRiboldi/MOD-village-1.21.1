# Auditoria conjunta do playtest 0.4.237 em cinco biomas

**13 de dezembro de 2026, horário de São Paulo.** A mina da Nevada foi o bloqueio mais grave. A Savana terminou sem grafo de ruas publicado e com 18 faltas de acácia sem tarefa em execução. A Taiga apresentou a melhor operação da mina, apesar do bloqueio descrito pelo jogador em um ponto da descida. O Deserto confirmou o bunker fechado, mas repetiu a falha de alcance do mesmo pedido de carvão. Planície e Deserto apresentaram lacunas da rede de ruas junto às bocas das minas.

[Métricas por aldeão, ofício, suprimento, lote e mundo](jogo-20261213-144121-5-biomas-metricas.md)

## 1. Sessões e fontes

A versão `0.4.237` consta nos cinco registros de mundo. A cópia instalada no TLauncher tem SHA-256 `626775FCAC79ABA2CD919BE95B3EBB061EF6B8FEAC7E54D8C52C7992083FDD05`. O início é o primeiro registro persistido e o fim é a hora nominal do retrato final. Foram usados o ID da colônia e os diários individuais para preservar a atribuição entre as sessões que se sobrepõem no relógio.

| Mundo e colônia | Hora local | Tique do retrato | Aldeões / empregos / camas | Obras prontas | Baús / ocupação |
| --- | --- | ---: | --- | ---: | --- |
| Planície `339dbcda` | 13:25:51–14:16:09 | 165846 | 15 / 10 / 21 | 10 | 18 / 49% |
| Taiga `9a78359c` | 13:24:45–14:21:20 | 194155 | 18 / 12 / 23 | 17 | 33 / 55% |
| Savana `8b3775e9` | 13:27:15–14:33:21 | 246252 | 19 / 14 / 24 | 20 | 36 / 31% |
| Deserto `2401f961` | 13:32:19–14:37:36 | 246998 | 25 / 19 / 26 | 23 | 37 / 45% |
| Nevada `9e7f1fd1` | 13:49:38–14:41:21 | 270679 | 20 / 14 / 30 | 19 | 30 / 32% |

- Foram cruzados 76.291 registros de ações, 39.385 edições de blocos, 149.001 avaliações de lotes, 651 linhas de análise persistida, 16 notas, 47 microauditorias, 148 janelas `VC_TIME v2` e 55 capturas de terreno. A Savana também tem um retrato intermediário das 14:21:41.
- Fontes locais. `%APPDATA%/.minecraft/logs/latest.log`, respectivos diários `villagecolony-{actions,blocks,lots}-*.jsonl` e terrenos, mais os retratos e `analytics/2026-12-13.jsonl` de cada `saves/<mundo>/villagecolony/`. O abastecimento e as peças inacessíveis estão nos dois JSONL da instalação, filtrados por versão e colônia. O grafo e a mina vieram de `data/villagecolony_colonies.dat`. Os blocos do bunker vieram dos chunks salvos do Deserto.
- O log compartilhado cobre bem o fim do Deserto e da Nevada. A Taiga ficou sem linhas com o ID nesse arquivo, mas seus diários, retrato e save preservaram evidência. A série de espera por motivo é parcial. Horas nominais dos retratos e tiques dos diários podem terminar em instantes diferentes. Em alguns mundos, o dia de jogo reiniciou durante o registro, por isso os tiques são a referência.
- `game_report.py`, `time_ledger.py`, `action_report.py`, `state_report.py`, `terrain_report.py`, `block_report.py` e `lot_report.py` rodaram por mundo. `supply_gaps.py` rodou no recorte combinado. `biome_report.py` abortou em `IndexError: no such group` na leitura de tempo v2. A análise desse recorte saiu dos registros brutos. O relatório de estoque rodou com a série disponível e com o retrato final de cada mundo. As 62 amostras `VC_COST` têm contagem de colônias, sem ID para atribuição individual.
- O recorte exclui mortes do jogo, conforme pedido anterior. O material disponível veio de logs, diários, retratos de texto e saves. A coleta não trouxe imagens sincronizadas com as notas.

O retrato registra 28 aldeões finais sem ofício (5/6/5/6/6). Os cinco diários identificam 74 trabalhadores com ações (10/13/16/19/16) ao longo da rodada. A troca ou saída entre retratos pode mudar a composição da série. Nenhuma colônia reportava aldeão atualmente encalhado no retrato final. Os diários registram os encalhes transitórios nos períodos anteriores. Adoção, crescimento dos limites e vagas de cama aparecem nos registros. Fusão, continuidade da mesma obra depois de recarregar e séries individuais de sono ou saúde para aldeões sem ofício ficaram sem dados suficientes.

## 2. Mina, volta e bunker

| Bioma | Níveis concluídos | Pedidos de pedra/minério pegos / concluídos / soltos | Trabalho com demanda | Regra 51 | Travamento |
| --- | ---: | --- | ---: | ---: | ---: |
| Planície | 1 | 8 / 4 / 4 | 67,4% | 15,7% | 2,5% |
| Taiga | 1 | 4 / 3 / 0 | 81,7% | 1,8% | 0,0% |
| Savana | 3 | 33 / 1 / 30 | 6,8% | 54,7% | 10,9% |
| Deserto | 2 | 8 / 0 / 8 | 62,0% | 21,7% | 0,5% |
| Nevada | 0 | 27 / 1 / 24 | 2,4% | 91,5% | 12,5% |

Pedidos pegados ou soltos incluem novas reservas da mesma tarefa. Ações `MINED` incluem abertura e coleta. Os dois grupos medem coisas diferentes. Houve respectivamente 4.147, 5.572, 732, 5.484 e 376 ações `MINED`. No Deserto, abrir e minerar galerias coexistiu com zero conclusão dos oito pedidos de coleta pegos.

1. **Nevada. A escada repetiu trabalho em posições já secas.** Foram 3.122 `VC_MINE_STAIR_SEAL` em 132 posições. As 3.122 terminaram `result=dry try=1`, 3.101 com `faces=0`. Alguns pontos repetiram 74 ou 75 vezes. O diário marcou 299 `SKIPPED` e 329 ocorrências `NO_PATH` entre os mineiros. O retrato terminou sem nível completo. O recorte de espera atribui 1.267 s a pedregulho e 1.208 s a carvão. Auditar o tique em que a escada avança ou volta a selecionar o mesmo índice e a relação com a passagem livre. A repetição seca está confirmada. A transição exata que impede o avanço segue aberta.
2. **Savana. Escavar níveis funcionou. A coleta solicitada travou.** Houve 72 registros de falta de posição de trabalho e 73 de alvo alto demais. Perto da nota de travamento aparecem 2.260 tiques de caminhada e reuso de alvo. Há cortes sem depósito informado. Separar acesso do local de trabalho, chegada ao alvo e entrega do item.
3. **Deserto. O mesmo pedido de carvão voltou duas vezes.** O mineiro `a74fe17a` soltou `2fc9b0fb` nos tiques 237711 e 245637, a 25,8 e 18,1 blocos do alvo após 400 tiques de trabalho em cada tentativa. Em t236800 ele estava bloqueado junto a `(-45,-10,898)` com alvo em `(-44,-10,899)`. O diário sustenta falha de rota. Ainda falta identificar o primeiro passo recusado e se havia bloco minerável ou protegido na passagem.
4. **Planície. Retorno relatado em folga e falha confirmada em serviço.** O diário não tem mudança do mineiro perto dos tiques das duas notas subterrâneas. Mais tarde, `e1a55434` ficou parado em `(112,38,151)` e soltou o pedido de ferro `f2133ef6`, a 24,7 blocos do alvo em t165659. O grafo de superfície também perdeu o ponto junto à boca. A nota de folga e a trajetória de trabalho precisam de verificações próprias.
5. **Taiga. Descida questionada, com melhor produção do conjunto.** Em `(-239,54,273)` o diário preservou 20 remoções de pedra ou andesito pelo jogador na vizinhança. O recorte local não mostrou reposição pelo mod ou `VC_MINE_STAIR_BLOCKED`. O eixo inicial salvo fica em `(-236,102,301)`. Falta confirmar se a pedra vista pertencia à rota planejada, a um acesso lateral ou ao terreno natural.
6. **Bunker do Deserto confirmado fisicamente.** `ROOM_V1` virado para sul a partir de `(-41,-10,899)`. A leitura dos chunks achou os 144 blocos sólidos previstos na casca, as duas metades da única porta em `(-41,-10,900)` e quatro camas. O mineiro usou a alocação do slot 0 em `(-40,-10,905)` duas vezes. Cortes e coleta têm guardas `MineRoute.protects`, mas o recorte posterior não contém alteração de bloco dentro da sala por mineração. Para provar a proteção em jogo, o cenário precisa oferecer um alvo junto à casca e registrar a recusa. Fuga, fluxo infantil, recarga e segunda mina também ficaram sem prova equivalente.
7. **Desvio da 0.4.236.** Não apareceu `VC_MINE_DETOUR_REPLAN` nas fontes retidas. A rodada confirma que devoluções ocorreram em vários cenários. Falta reproduzir o passo bloqueado dentro do fluxo de desvio para comprovar se a condição que aciona a correção foi atingida.

## 3. Ruas, Zelador, lotes e obras

| Bioma | Nós / arestas salvos | Colunas planejadas | Ações de calçar / nivelar | Regra 51 do Zelador | Registros de peça inacessível / colocada |
| --- | --- | ---: | --- | ---: | --- |
| Planície | 46 / 42 | 537 | 305 / 243 | 39,9% | 0 / 0 |
| Taiga | 48 / 43 | 543 | 176 / 131 | 34,2% | 1 / 0 |
| Savana | 0 / 0 | 0 | 0 / 469 | 42,7% | 247 / 103 |
| Deserto | 67 / 63 | 626 | 270 / 80 | 22,3% | 0 / 0 |
| Nevada | 79 / 77 | 753 | 66 / 127 | 77,4% | 7 / 3 |

- **Savana.** `VC_ROAD_GRAPH_EMPTY` acompanha 15 a 39 frentes nos retratos. Às 14:31:41 havia 39 frentes e 96 posições na fila. O NBT termina sem nós, arestas ou pontas. A análise persistida ainda referencia 795 blocos de via no terreno. O Zelador nivelou 469 alvos, mas registrou zero calçamentos. Rastrear a primeira recusa entre porta, aproximação, candidato e publicação. A coincidência com as falhas da mina e da obra não atribui aos três problemas a mesma causa.
- **Planície e Deserto.** Na Planície, `VC_ROAD_GRAPH_HELD` reteve várias vezes `(115,148)` pela Regra 453 e o diagnóstico final passou a mostrar `door@115,93,148:closed`. A coluna de rota mais próxima do topo salvo fica a 35,5 blocos em 3D. No Deserto a distância equivalente é 19,1 blocos. Na Taiga é 1,4 bloco. As medidas indicam proximidade geométrica e não medem um percurso contínuo.
- **Pontas da 0.4.237.** A camada de rotas registra quatro pontas em cada um dos quatro mundos com grafo. A Savana ficou com zero. A presença das pontas no save confirma o registro do plano em quatro mundos. A confirmação de passagem praticável, uma ponta por direção, depende de cruzar as colunas de pé, a conexão e o calçamento em jogo.
- **Trabalho de terreno.** A Savana registrou duas ações `CLEARED_STRAY`, uma do Zelador e outra sem ofício registrado. A Nevada registrou 133 adiamentos por `path unreachable` e continuou com alto tempo improdutivo do Zelador. Na Taiga, o travamento do Zelador foi 10,6%. O mapa de acesso da Taiga cresceu de 14.027/14.913 para 37.940/40.589 colunas alcançadas a partir do centro, com degrau de até um. Nos outros quatro mundos, o ponto de partida do teste alcançou só a ilha local de 3 a 13 colunas, insuficiente para avaliar a acessibilidade de toda a vila. Na Taiga, `mod:entorno_obra` aparece em 11.434 edições de bloco. Essa origem inclui cortes e aterros.
- **Lotes e execução.** Os diários registraram 209 aceitações de candidatos. A Savana fez 78.355 avaliações, 39.047 recusas `TOO_CLOSE` e 18.451 `ROAD`. A Taiga teve 1.900 `NO_GROUND` e 1.636 `OFF_ROAD_LEVEL`. As aceitações de candidatos e os eventos de obra usam contadores distintos. Houve 72 eventos de obra concluída. O tempo improdutivo com demanda do construtor ficou entre 40,0% e 66,4%. A Planície encerrou sem obra aberta no retrato e com 315 separações por falta de material no diário.
- **Regra 86 e reconciliação física.** Das 255 linhas de peças inacessíveis, 106 trazem `placed=true`. A Savana responde por 103 dessas colocações de contingência e a Nevada pelas outras três. O log compartilhado reteve 105 das 106 colocações. As ocorrências são registros de peça. O fechamento da Regra 148 usa outro evento. O recorte atual não trouxe registros desse tipo para os cinco IDs. Além disso, quatro microauditorias encontraram 17 peças já instaladas ainda entre as pendências. Taiga t72077: 3. Savana t120077 e t168077: 8 e 4. Nevada t261677: 2. Verificar planta, estado de apoio, posição de interação e retirada da fila na mesma execução.
- **Aterro e obra aberta.** O escopo da Regra 297 protege colunas de aterro ocupadas. A nota da Nevada pede controle de entrada em toda obra ativa, com passagem para o construtor e saída de quem já está dentro a definir. Três ações de colocação perto da nota confirmam atividade. Falta uma série de posições de entidades para atribuir entradas específicas ou validar contenção.

## 4. Suprimento, profissões e desempenho

**Suprimento da Regra 51** foi acionado 53 vezes, com 782 unidades somadas conforme os registros. Essa soma pode incluir repetições do mesmo pedido. Planície 13/197, Taiga 1/1, Savana 20/318, Deserto 10/182 e Nevada 9/84. A Savana teve 18 `NO_TASK` somando 257 unidades de acácia e 2 `STALLED` de pedregulho somando 61. O Deserto teve sete `NO_ROUTE`, entre eles 98 toras de carvalho em três ocorrências. Houve também 47 lãs `NOT_FOUND`. No `VC_SUPPLY_ERROR` do Deserto, o mesmo projeto `3f98eb4d` teve três `oak_log:NO_ROUTE` entre 13:39:50 e 13:45:10, convivendo com uma tarefa de tora reservada e depois disponível. Outro projeto teve arenito liso com rota `SMELTING` e tarefa parada. Isso delimita dois problemas diferentes para reproduzir. Na Nevada, 51 unidades de madeira descascada de pinheiro vieram de um `NO_TASK`. O despacho de equivalentes precisa de comprovação ponta a ponta por pedido, da resolução da receita ao consumo pela obra. Os motivos do diário permitem distinguir rota ausente, rota sem tarefa e tarefa parada.

| Tempo improdutivo com demanda | Planície | Taiga | Savana | Deserto | Nevada |
| --- | ---: | ---: | ---: | ---: | ---: |
| Carpinteiro | 84,6% | 76,0% | 77,6% | 80,1% | 80,6% |
| Pedreiro | 69,6% | 92,9% | 93,2% | 92,5% | 94,3% |
| Fundidor | 92,8% | 92,0% | 88,7% | 82,5% | 92,2% |
| Pastor | 40,4% | 67,3% | 36,6% | 63,8% | 59,2% |
| Lenhador | 17,4% | 39,3% | 17,2% | 25,5% | 34,2% |

- **P4.** Os três ofícios ultrapassam o teto de 15% da Regra 51 em todos os biomas. Carpinteiro trabalha de 12,0% a 24,0% do tempo com demanda, pedreiro de 5,7% a 11,9% e fundidor de 7,2% a 17,5%. Há receitas sem insumo, insumo reservado, estoque já no teto e janelas de espera por item. Exemplos observáveis são bancada de ferraria para o carpinteiro na Nevada, arenito cortado para o pedreiro no Deserto e alto-forno para o fundidor. Medir, para o mesmo pedido, disponibilidade física, reserva, prioridade, retomada e depósito. A Regra 330 mantém as atividades próprias de cada ofício.
- **Pastor.** Foram 616 unidades de lã em 304 tosquias registradas. Na Planície houve 49 encalhes em cercas. A Taiga teve 12 devoluções por não alcançar o alvo. Na Nevada foram 17 devoluções do tipo e 16 encalhes em cercas. No Deserto houve 14 encalhes em cercas. As 9 ações `LEAPT` da Savana pertenceram a mineiros e zeladores. Aproximar-se do animal e puxá-lo no cabresto são fases distintas. O ponto da nota da Nevada coincide com falhas de aproximação no recorte, sem comprovar 40 tiques de tração imóvel. No log compartilhado, o Deserto registrou 11 entregas de animais e sete abandonos, quatro ainda na busca. A Nevada registrou quatro entregas e quatro abandonos, três por tempo de entrada na porteira. Houve nascimento nos dois mundos e a coleta de excedente registrada respeitou o alvo de adultos nas linhas observadas. A sequência completa de porteira e soltura da guia fica sem prova nos três mundos cujas séries não foram retidas.
- **Bosque.** Houve 502 ações `FELLED_TREE`. A caminhada profissional tomou de 51,7% a 76,6% do tempo com demanda. Houve 40 devoluções por falta de aproximação à árvore no total. Em Deserto e Nevada, `VC_GROVE_SAPLING` registrou falta de local seguro perto da casa. Os registros permitem distinguir capacidade de plantar, acesso à árvore e entrega do pedido.
- **Fazenda.** Os cinco mundos registraram 6.298 colheitas e 17.205 unidades agregadas como `crop`. A viagem profissional foi de 26,5% a 75,0% do tempo com demanda. A Savana teve 75,0%, com 16,4% de trabalho. O diário de blocos mostra a remoção de uma haste de melancia pelo jogador na Savana. Ficou sem prova a sequência da 0.4.237 sob autoria do fazendeiro, com fruta ligada à haste, colheita, depósito e semeadura.
- **Contabilidade e desempenho.** Os volumes de origem em `VC_SUPPLY`, ações de colheita/corte e edições físicas têm unidades diferentes. O apêndice cruza a contingência da obra, as origens registradas para fazenda, bosque e pastor, as travas de estoque e a autoria das edições. As medianas das amostras persistidas foram 14,0 / 12,2 / 12,7 / 13,0 / 9,1 ms por tique, na ordem dos cinco mundos. O P95 dessas amostras ficou entre 18,4 e 27,6 ms. O log compartilhado teve quatro avisos `Can't keep up` e um máximo de 744 ms nas 62 amostras de custo do ciclo do mod, com amostragem diferente da série persistida. O ciclo do mod teve média de 158,7 ms e P95 de 387,2 ms. Planejamento teve média de 75,7 ms e P95 de 184,7 ms. Trabalhadores tiveram média de 61,0 ms e P95 de 168,1 ms. O tempo máximo não identifica o mundo nem explica uma falha de navegação. Os erros de leitura de dois pacotes de recursos apareceram no cliente. O recorte não trouxe cadeia de exceção do mod.

## 5. As 16 notas do jogador

| Registrada em | Tique e posição | Nota e conclusão |
| --- | --- | --- |
| Planície | 152314 `(104,44,151)` | Mineiro de folga não volta. Observação registrada. O diário não tem transição próxima desse tique. Repetir durante a troca entre expediente e folga. |
| Planície | 154346 `(116,38,140)` | Todos conhecerem todos os grafos. Pedido de mudança. Hoje a rua de superfície e a rota de trabalho subterrânea têm responsabilidades distintas. Definir o trajeto e os usuários desejados. |
| Planície | 165486 `(112,94,150)` | Grafo desconectou da entrada e casa do mineiro. Confirmado o ponto da entrada retido e depois solto no diagnóstico, com 35,5 blocos até a rota a partir do topo salvo. |
| Taiga | 186495 `(-239,54,273)` | Motivo da pedra na descida. Vinte remoções anteriores registradas perto dali. Autoria ou causa do fechamento não determinada. |
| Taiga | 187177 `(-239,54,273)` | Marca da posição anterior. Mesmo ponto. Falta confrontar a pedra observada com a trilha usada pelo mineiro. |
| Savana | 85489 `(379,124,223)` | Linha do grafo falhou na Taiga. O texto se refere à Taiga, embora gravado na Savana. A Taiga salvou 48 nós. A operação visual precisa de evidência própria. |
| Savana | 201540 `(385,86,223)` | Segunda nota sobre a linha na Taiga. Mesmo diagnóstico de cobertura. A Savana teve ausência própria de grafo confirmada. |
| Savana | 219424 `(341,-38,237)` | Mineiro travado. A caminhada longa e a repetição de alvos são confirmadas. Identificar qual posição de trabalho falhou. |
| Savana | 228835 `(331,-3,224)` | Abrir escadas por outros pontos. Pedido estrutural. Avaliar pontos de conexão, tráfego de mão dupla e o risco de perder a saída existente. |
| Savana | 233275 `(326,-23,230)` | Buscar direção rica em minério. Pedido estrutural. Delimitar como o jogo usa apenas informação que o mineiro pode obter legitimamente. |
| Savana | 246122 `(331,-33,253)` | Mineiros sempre minerarem. Houve 54,7% improdutivo com demanda e uma conclusão em 33 reservas. O primeiro alvo é o bloqueio comprovado. Mineração própria ociosa teria de manter os limites de rota e as proteções. |
| Deserto | 226631 `(-46,70,898)` | Casa e boca fora do grafo. Rota salva distante 17,1 blocos da nota e 19,1 do topo da mina. Confirmar as duas conexões físicas separadamente. |
| Deserto | 238376 `(-38,-10,891)` | Mineiro bloqueado no carvão, com sugestão de minerar o caminho. A tarefa voltou duas vezes. Identificar primeiro passo recusado e natureza do bloco antes de liberar corte. |
| Deserto | 246300 `(-45,-10,891)` | Mineiro rodando no mesmo lugar. Mesma ordem de carvão solta pouco antes, sem prova da geometria exata do movimento visto. |
| Nevada | 263222 `(81,69,-129)` | Animal imóvel na corda por 2 s deveria saltar 1,5 bloco e, após três tentativas, 2,5. Pedido novo. `HerdHop` usa teste de tração e posição, salto vertical de 0,75 e último recurso após três tentativas. Reproduzir com cabresto e destino livre. |
| Nevada | 268154 `(45,75,-122)` | Impedir animais e aldeões de entrar em obra ativa. Pedido novo, compatível com verificar circulação de terceiros durante as três colocações próximas. Definir acesso do construtor, saída segura e abertura do perímetro ao concluir ou pausar. |

## 6. Comparação e prioridades

| Verificação | Evidência da 0.4.237 | Referência e situação |
| --- | --- | --- |
| Bunker fechado | Casca, porta única, quatro camas e atribuição no Deserto | Repete a confirmação estrutural da [Savana 0.4.234](jogo-20261213-1126-auditoria.md). Proteção sob corte, fuga, infância e recarga pendentes. |
| Desvio e entregas | Falhas de coleta na Planície, Savana, Deserto e Nevada. Taiga com 3 conclusões em 4 reservas | A [Savana 0.4.234](jogo-20261213-1126-auditoria.md) falhava em outro degrau. Esta rodada ainda não mede a revalidação específica da 0.4.236. |
| Despacho | Savana 18 casos / 257 unidades de acácia `NO_TASK`. Deserto 10 casos / 182 unidades de todos os motivos | Savana 0.4.234 tinha 17 / 251 de acácia. [Deserto 0.4.233](jogo-20261212-2047-auditoria.md) tinha 12 / 91 no geral. É recorrência em mundos e períodos diferentes. Isolar receita equivalente por planta. |
| Obra e acesso | Regra 86 registrou 103 colocações na Savana e 3 na Nevada | Na Savana 0.4.234 houve 75 peças pela Regra 148 em uma única casa. As duas contingências têm gatilhos diferentes. A dificuldade de chegar à peça continua presente. |
| Pontas, ressaltos e frutos | Quatro pontas no plano em quatro mundos. Duas ações de sobra na Savana. Colheita genérica nos cinco | Confirmação parcial da 0.4.237. Verificar ligação em cada direção, rota até o ressalto e autoria de depósito e plantio do fruto. |
| P4, pastor, bosque | P4 muito acima do teto em 15 combinações de ofício e bioma. Manejo e corte ocorrem com falhas de rota | Recorrências já observadas na Savana 0.4.234 e no Deserto 0.4.233. Cruzar causas por pedido e território antes de mudar a rotina. |

**P0.** Abrir a descida da Nevada e demonstrar avanço de patamar sem repetir uma passagem seca. Recuperar a publicação da Savana e verificar um trajeto contínuo até a boca nas duas falhas de conexão. Rastrear o pedido de carvão do Deserto da posição de pé até a entrega, junto do retorno de folga da Planície.

**P1.** Corrigir a rota de acácia por item e planta, verificar as rotas sem fornecedor do Deserto, reproduzir colocação inacessível com material e apoio e reconciliar as peças já presentes. Como verificações associadas, fechar a confirmação de bunker protegido, quatro bordas, ressaltos, frutos e Regra 297.

**P2.** Investigar P4 por demanda e insumo, pastor por aproximação e condução e bosque por capacidade, acesso e entrega. Preservar o `VC_TIME_WAIT` por mundo para ligar a espera aos pedidos.

**Direções para a próxima intervenção.**

- **A. Escada da Nevada.** Reproduzir o índice que repete vedação seca e corrigir a transição local. GPT-6.2 Sol, esforço alto.
- **B. ⭐ Mina ponta a ponta.** Usar a Nevada como primeira reprodução. Em seguida, enfrentar cada falha confirmada de ida, volta ou entrega com um cenário próprio de Savana, Deserto ou Planície. Exigir um nível concluído e um pedido físico entregue na Nevada. Confirmar passagem, alvo, depósito e retorno no Deserto. GPT-6.2 Astra, esforço alto.
- **C. Redesenho de acessos.** Deliberar sobre escadas alternativas e a ligação entre casa, entrada e navegação subterrânea. Validar proteções e o comportamento em folga. GPT-6.2 Astra, esforço muito alto.

As próximas provas em jogo devem usar mundos de teste novos. O relatório registra o comportamento observado da candidata. As mudanças de arquitetura propostas nas notas continuam pendentes de decisão.
