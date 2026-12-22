# Playtest 0.4.289 — Savana e Taiga

21 de dezembro de 2026, horário de Brasília. A auditoria recuperou as **13 notas escritas no jogo**, seis da Savana e sete da Taiga. Os dois saves rodaram a mesma 0.4.289, no Minecraft 1.21.1 com Fabric Loader 0.17.2.

## O histórico de terreno ficou fora da versão instalada

O log de carregamento identifica a 0.4.289 na linha 95 de `latest.log`. Às 21h46min33s, o jogo respondeu “Argumento incorreto no comando” a `/vc terreno_historico medir` (linhas 15881–15882). O JAR ativo, SHA-256 `F9429102C5A711DEFABBE6F881F43FEB535E8CC9695E973B0266CF4072DB0E5C`, não contém a classe que registra os comandos. Isso explica por que `ligar` e `medir` ficaram indisponíveis. A classe está no JAR separado `0.4.286-terreno.1`, desenvolvido no commit `70bd8df1` e enviado ao [PR #169](https://github.com/LucasRiboldi/MOD-village-1.21.1/pull/169).

A verificação da área inteira depois do nivelamento segue pendente nos dois saves. A 0.4.289 ainda salva as fotos de superfície anteriores. O relatório automático dessas fotos arredondou o alcance para 0% nos dois mundos, enquanto o diagnóstico no jogo encontrou 49/49 pontos conhecidos na Savana e 28/28 na Taiga. As medidas têm escopos e pontos de partida diferentes. Nenhuma delas certifica que toda a área caminhável está conectada nem identifica todos os degraus de dois blocos ou mais.

## Savana — `Novo mundo`, colônia `58e34bc3`

| Hora | Posição da nota | Nota e avaliação |
|---|---|---|
| 20:14:25 | `367,70,259` | **Água da horta escorre. Confirmado.** O save final tem uma fonte (nível 0) nesse bloco e água de níveis 1 e 2 nos dois vizinhos a leste. |
| 20:16:15 | `367,70,259` | **Proposta do autor.** Na primeira ronda do dia, o fazendeiro confere se a água escapou e fecha a borda com terra arada. É uma decisão de produto a avaliar com teste de contenção. |
| 20:20:13 | `367,79,289` | **Proposta do autor.** Hortas geradas na encosta precisam nascer com a água contida. Há uma fonte perto da nota, em `367,72,290`, e o diário registrou o jogador mexendo em água e terra na encosta, por exemplo em `376,71,287`. A água escorrendo está confirmada na primeira horta. O save final não reconstrói sozinho o vazamento original de cada fonte da encosta. |
| 21:02:45 | `277,72,283` | **Entorno da estrutura. Houve alteração depois da geração.** Antes da nota, o diário conta 1.270 mudanças de `mod:plano_alturas` no quadrado de 21×21 centrado no ponto, além de obra e outras ações. Em `281,73,292` e `281,72,292`, o mod registrou ar, com grama ficando em `281,71,292`. Isso confirma corte de terreno nas imediações. O ponto exato visto pelo jogador também fica perto de obras distintas. A causa da borda vista na nota continua aberta. |
| 21:40:29 | `280,-13,249` | **Mineiro bloqueado ao buscar carvão. Confirmado.** O diário mostra devolução da tarefa, nova tentativa e abandono por 400 tiques de trabalho sem progresso no caminho para `313,-13,244`. O log registrou recálculo de rota e espera do alvo. A última janela ficou com 0% de trabalho e 41% de bloqueio. |
| 21:41:24 | `259,-13,248` | **A mina parou de avançar em profundidade nesta partida.** Houve dois avanços, às 20:24:33 e 20:33:26. Depois ocorreram frentes encerradas como bloqueadas. Às 21:40:06 uma delas terminou bloqueada em `307,-13,246`, e a mina terminou ainda no segundo nível. Os logs confirmam a sequência. Falta isolar qual condição impediu a próxima descida. |

O retrato final das 21:41:28 mostra 24 aldeões, 30 camas, 32 obras prontas e 15 aldeões com ofício. Houve uma ocorrência de `VC_BED_LOST` às 21:05:49, em um morador sem ofício, com cama presente em `377,63,238`. Esse caso merece acompanhamento. O recorte não mostra perda de cama do mineiro.

## Taiga — `Novo mundo (1)`, colônia `83412ac1`

| Hora | Posição da nota | Nota e avaliação |
|---|---|---|
| 21:43:10 | `249,68,-645` | **A fazenda cresceu enquanto a vila construía outra coisa. Confirmado.** O diário registra a obra do fundidor aberta nesse período. |
| 21:43:48 | `250,65,-638` | **Qual regra criou a área?** A emenda 31 de 28/10 permite ao fazendeiro abrir um canteiro de 9×9 ao lado de uma roça quando falta trabalho de plantio ou colheita. A rotina `FarmerTill` usa `FarmPlots` para escolher o lugar, colocar a fileira de água e arar. A fila oficial de obras não aprova essa expansão. |
| 21:43:55 | `242,64,-651` | **Expansão em outro ponto. Confirmado.** O save mostra a faixa adicional a oeste da fazenda grande. |
| 21:44:48 | `242,71,-653` | **Dois fazendeiros na mesma atividade. Confirmado.** Os dois adubavam e colhiam na mesma janela. Em torno da nota, seis posições receberam adubo dos dois trabalhadores. Nessa amostra, as colheitas foram em posições distintas. O terreno arado por cada um também ficou em posições distintas. |
| 21:45:25 | `250,71,-652` | **Dois canteiros sem obra escolhida. Confirmado.** A fazenda grande oficial começou em `248,64,-660` e terminou às 21:38:47. A inspeção final encontrou **três** áreas adicionais de 9×9, a oeste e ao sul. Entre 21:39:37 e 21:46:25, o log contou 217 ações de arar em 216 posições únicas. |
| 21:45:49 | `247,71,-645` | **A expansão continuou. Confirmado.** O fundidor já estava pronto e outros blocos foram arados até 21:46:25. A atividade também ocorre enquanto a fila está sem obra aberta. |
| 21:49:06 | `289,8,-748` | **Casca da escada em espiral. Abertura física confirmada no trecho.** Nessa altura há uma faixa de piso e teto de pedregulho em `x=289..291, z=-748`. Nos dois lados, na altura livre `y=8..10`, essa faixa abre para ar que continua por vários blocos. A Regra 427 prevê parede junto ao corte, com exceções. A Regra 580 impede fluxo natural de água e lava no interior registrado. Ainda falta identificar se a abertura foi tratada como passagem prevista ou se a parede ficou ausente, e em que momento isso ocorreu. A inspeção consultou só os blocos físicos do trecho e os diários. |

O retrato final das 21:49:20 mostra 24 aldeões, 28 camas, 7 obras prontas e 15 aldeões com ofício. A fazenda grande oficial foi concluída. O save registra 6 tarefas de mineração concluídas e 4 devolvidas. O trecho da casca exige um teste próprio, ainda que o minério tenha sido extraído e entregue em outras tarefas.

## Tempo útil registrado

Percentual de expediente classificado como trabalho direto. Há 87 janelas na Savana e 17 na Taiga, incluindo uma parcial em cada. Os mundos têm idades e obras diferentes, então as diferenças servem para escolher o que observar no próximo jogo.

| Ofício | Savana | Taiga |
|---|---:|---:|
| Construtor | 29,09% | 14,35% |
| Carpinteiro | 19,77% | 25,30% |
| Fazendeiro | 38,61% | 47,18% |
| Zelador | 13,92% | 19,95% |
| Lenhador | 8,18% | 8,64% |
| Pedreiro | 19,32% | 14,77% |
| Mineiro | 61,12% | 43,66% |
| Pastor | 11,20% | 18,22% |
| Fundidor | 17,86% | 13,68% |

O mineiro da Savana trabalhou bastante no acumulado e travou no fim. Os fazendeiros da Taiga tiveram 47,18% de trabalho direto, intervalo que inclui atividade em áreas adicionais e adubação repetida. Os dois exemplos mostram por que duração, resultado e lugar da ação precisam ser lidos juntos. A proteção contra água dentro da mina e a saída pela escada antiga não tiveram cenário de confirmação identificado nesta rodada.

## Evidências e retomada

- [Notas completas com hora, posição e texto](../../../reports/playtests/20261221-04289-savana-taiga/notas.csv). Foram lidos os JSONL de análise dos saves. Três notas iniciais da Savana aparecem nesse arquivo do mundo fora do recorte de `latest.log` disponível.
- [Profissões](../../../reports/playtests/20261221-04289-savana-taiga/profissoes.csv), [aldeões](../../../reports/playtests/20261221-04289-savana-taiga/aldeoes.csv), [janelas](../../../reports/playtests/20261221-04289-savana-taiga/janelas.csv) e [ações](../../../reports/playtests/20261221-04289-savana-taiga/acoes.jsonl.gz). Os diários somam 70.651 eventos. Há 48 moradores no cadastro final com eventos e 15 identificações adicionais apenas no histórico. [Manifesto das fontes](../../../reports/playtests/20261221-04289-savana-taiga/manifesto.json).
- Relatórios automáticos de [Savana](../../../reports/playtests/20261221-04289-savana-taiga/jogo-savana.md) e [Taiga](../../../reports/playtests/20261221-04289-savana-taiga/jogo-taiga.md). O log compartilhado tem as duas partidas fora de ordem. Os recortes da Savana começam durante a sessão. Foram conferidos com o diário e os retratos de cada save. O diário de lotes da Savana atingiu o limite de 100.000 linhas e registrou 9.061 descartes. Não foram localizadas capturas de tela na instância.
- Verificações executadas com `game_report.py`, `profession_audit.py`, leitura das regiões dos saves em modo somente leitura e inspeção do conteúdo do JAR. A auditoria preservou saves, instalação e código. GameTests ficam para a etapa de reprodução.

Próxima decisão sugerida. Integrar o histórico como diagnóstico complementar à linha 0.4.289. Depois reproduzir em GameTests separados a expansão fora da área aprovada, a adubação repetida, a água da horta, o bloqueio da mineração e a abertura lateral da escada. Para a Savana, registrar o terreno antes e depois de preparar a mesma obra. Para a Taiga, verificar que a fazenda oficial continua funcionando com a condição aprovada para novos canteiros e que a escada mantém as passagens previstas.
