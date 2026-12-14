# Auditoria do playtest — 12/12/2026, até 20:47:48

## Identificação e limites

Minecraft Fabric 1.21.1, Village Colony **0.4.233** confirmada no log. Mundo `Novo mundo`, deserto, colônia `f6dd01c8-1050-4050-bc06-1364ddeef9b8`. Fundação às 19:52:55. Corte: retrato de 20:47:48, tick 486183. Dados de turnos são tempo de aldeão agregado, não minutos de relógio.

Fontes: `logs/latest.log`; diários `villagecolony-actions-20261212-195133.jsonl`, `villagecolony-blocks-20261212-195133.jsonl` e `villagecolony-lots-20261212-195133.jsonl`; fotos `villagecolony-terrain-f6dd01c8-*.json.gz`; `saves/Novo mundo/villagecolony/analytics/snapshot-20261212-204748.txt`; `HANDOFF.md`, `TODO.md` e auditoria da 0.4.231. Não foram encontrados anexos recentes. O jogo e os arquivos não foram modificados.

Relatórios auxiliares: [detalhes por aldeão, tarefas e tempo](jogo-20261212-2047-detalhes.md), [terreno](jogo-20261212-2047-terreno.md), [mapa](jogo-20261212-2047-terreno.png). O relatório automático é uma triagem: classificações e números precisam do contexto abaixo. A foto de terreno `last` informa dia 1; dias do jogo foram reiniciados ou reusados no registro, portanto os nomes dayN não formam cronologia monotônica. Não comparar sua contagem de estruturas diretamente com outra métrica do retrato.

## Prioridade 0 — segurança

- **Duas mortes por sufocamento**, sete a oito segundos após fundar a vila: às 19:53:02 `VC_VILLAGER_DEATH ... worker=0c08006d prof=SHEPHERD cause=inWall at=91, 76, 846`; às 19:53:03 `worker=9dc89e51 prof=GROUNDSKEEPER cause=inWall at=87, 83, 859`. A origem exata dos blocos e a relação com a correção de `SiteSmoothing` da 0.4.232 são **EVIDÊNCIA_INSUFICIENTE**. Verificar fundação, terreno e posição dos aldeões antes de atribuir causa. O caso antigo da 0.4.231 também era `inWall`, mas em outro mundo e circunstâncias.
- O usuário observou laterais abertas no bunker `69,6,915` às 20:45:43. Pede recinto fechado com uma única porta; mais espaço e decoração são propostas. Às 20:47:21 pediu regra: mineiros **nunca** mineram blocos do bunker. São requisitos a implementar e validar, não prova de que os blocos já foram minerados.
- O log confirma `VC_MINE_BUNKER ... at=68,6,915 side=NORTH` e atribuições `VC_MINE_BUNKER_BED` para mineiros. A atribuição foi observada, mas não prova quatro camas, saída infantil, rota de fuga, porta livre, persistência ou funcionamento com duas minas. A reutilização de slots em horários distintos não prova conflito simultâneo.

## Mina

- Nota às 20:19:51 em `70,36,878`: “mineiros fora do grafo da mina, travados”. O diário de ações registra **44 tomadas, 2 conclusões, 39 liberações e 3 ainda abertas**, referentes a tentativas e não a tarefas únicas. O relatório por tarefa identifica **13 pedidos COLLECT_STONE**, com 2 feitos e 4 soltos. O log também mostra `VC_ACTIVITY ... MINER ... ERROR reason=WORK_STALLED` às 20:45:29. Há trabalho real, mas a causa das liberações e a conexão causal com o relato do grafo precisam de rastreamento por aldeão, posição e tarefa.
- Tempo de trabalho agregado dos mineiros: 39,3% trabalhando, 26,8% deslocando, 31,4% ociosos e 2,6% em falha de navegação. Um retrato instantâneo de zero presos não invalida o episódio anterior.
- `VC_MINE_SHAPE` às 20:44:14 mostra `open3x3=34` de 34 e `torches=6/6`; às 20:45:21 mostra 21 de 26 e 4/5. Pode ser trecho em expansão; falta observação posterior para declarar defeito persistente.
- A 0.4.231 teve 36 tomadas, zero conclusões e 35 liberações, em outra colônia. Os números sugerem melhora de resultado nesta amostra, sem demonstrar causalidade nem encerrar a correção.

## Terreno, construção e grafo

- Às 20:35:55 o autor não viu a ponta azul do grafo enquanto a vila crescia para os lados. Não há evidência suficiente para separar falha visual, distância de renderização, ausência de extensão ou planejamento. Identificar qual grafo estava ativado e repetir próximo da ponta, registrando posição e foto.
- Às 20:41:30 o autor apontou uma mina com casa que não deve constar da lista do construtor. Confirmado: `villagecolony:colony/desert/mine_camp_south` foi concluída às 20:40:26 em `46,100,948`, com 117 de 118 peças no mundo. Investigar seleção de moldes e responsabilidade; a remoção é mudança solicitada, não foi executada.
- Diário de blocos: 437 posições alteradas por jogador e mod. `player_report.py` identifica seis posições em que o jogador refez algo desfeito pelo sistema `mundo`; cada uma exige inspeção porque o marcador não explica sozinho a intenção ou o mecanismo. A fotografia de terreno registra 79% de colunas alcançadas e 3.999 degraus >1 na área atual; isso é indicador de superfície, não prova de bloqueio em cada estrutura.
- Diário de lotes: 100.000 candidatos registrados, 164 aceitos; recusas frequentes incluem `TOO_CLOSE`, `NOT_NATURAL_GROUND` e `ROAD`. Candidatos podem repetir posições e recusas são esperadas; não equivalem a 99.836 defeitos. Investigar custo e seleção antes de mudar critérios.

## Profissões, rebanho e P4

Percentuais de `VC_TIME v2` durante expediente, agregados por profissão; categorias sem demanda não são automaticamente defeito.

| Profissão | Trabalho | Deslocamento profissional | Ócio | Sem demanda |
|---|---:|---:|---:|---:|
| Construtor | 34,3% | 12,5% | 52,5% | 0% |
| Carpinteiro | 10,2% | 4,9% | 58,8% | 26,1% |
| Fazendeiro | 57,5% | 38,4% | 2,8% | 0% |
| Zelador | 4,7% | 54,9% | 40,0% | 0,4% |
| Lenhador | 5,7% | 56,8% | 36,8% | 0% |
| Pedreiro | 7,0% | 1,7% | 50,7% | 40,6% |
| Mineiro | 39,3% | 26,8% | 31,4% | 0% |
| Pastor | 7,8% | 15,8% | 75,1% | 0,7% |
| Fundidor | 9,2% | 0% | 39,2% | 51,6% |

- **Pastor:** 75,1% de ócio agregado; `VC_FLOCK_EVENT ... BREED_WAIT ... reason=no_reachable_ready_pair` se repete para vaca, galinha e coelho. O relatório por pedido mostra quatro pedidos de lã, nenhum concluído, um solto por trabalhador preso. Não concluir que todos os animais estão inacessíveis ou que ócio decorre somente disso.
- **Bosque:** às 20:44:15 e 20:45:27 `VC_LUMBER_HOME ... 0 of 17 grove trees around the home`. Quatro dos cinco pedidos de madeira foram soltos por não se aproximar da árvore. Diferenciar terreno impróprio, recuperação do bosque, busca e navegação; não está demonstrado que a mesma causa explica tudo.
- **P4:** carpinteiro, pedreiro e fundidor permanecem com ócio relevante, porém 26,1%, 40,6% e 51,6% de seu tempo respectivamente foram registrados como sem demanda. A Regra 330 proíbe fazer serviço de outra profissão como alternativa ociosa. É necessário identificar demanda real, rotas e escolhas de trabalho próprias antes de definir a solução. O retrato de cinco minutos inclui trabalhadores fora do turno e não é comparável diretamente aos totais de expediente.
- Fazendeiro: 11 pedidos de alimento soltos por não alcançar a lavoura; verificar acesso. Zelador e lenhador apresentam muito deslocamento, sem prova de uma única causa comum.
- No retrato, 49 de 53 pontos acessíveis e quatro baús não alcançáveis: `93,75,846`, `90,75,847`, `92,89,899`, `109,81,924`. Conferir rota e inventário físico.

## Suprimento e desempenho

- `VC_SUPPLY_ERROR` registrou falhas de rota e colocação, inclusive `lectern ... gap=NO_ROUTE`, `bookshelf ... gap=NO_ROUTE` e lanternas com cinco tentativas. `MISSING_PIECE` contabiliza 91 unidades nesta sessão. Exceções como farinha de osso da fazenda (10.336) e do bosque (896) possuem regras próprias; números são quantidades registradas, não contagem de falhas. Investigar se rotas e exceções seguem as regras vigentes antes de chamar todo suprimento de criação indevida.
- Amostras de custo: 81, média 23,03 ms, p95 60,32 ms, máximo 83,40 ms. São custos medidos do relatório, não TPS ou tempo integral do servidor. A sessão 0.4.231 tem outra amostra e cenário; diferença não prova melhora de desempenho.
- Três pacotes de recursos apresentaram erro ZIP na inicialização e dois avisaram metadados de formato. Não há evidência de que sejam causa dos defeitos do mod.

## Pendências de validação

Reproduzir mortes e correlacionar blocos da fundação; bunker fechado, protegido e com única porta; quatro camas, crianças, fuga, duas minas e recarga; navegação por tarefa; recuperação de árvores; ciclos do pastor; prioridades próprias do P4; expansão e visualização do grafo; construção do acampamento; suprimento físico, baús e terreno. Não houve alteração de código, testes, build ou JAR nesta auditoria. Evidência em jogo não substitui teste reproduzível.

## Próxima decisão

A. Investigar e corrigir diretamente o caso de sufocamento na fundação, após obter reprodução.
B. Investigar as duas mortes, rastrear os blocos e a causa, corrigir com teste e verificar em jogo.
C. Avaliar proteção estrutural de fundação e construção para todas as operações que possam prender aldeões; exige evidência e eventual decisão arquitetural.
Cada caminho depende da escolha e do OK do autor antes de implementar.
