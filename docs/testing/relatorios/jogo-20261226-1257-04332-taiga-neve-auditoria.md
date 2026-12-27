# Auditoria do jogo da 0.4.332 (26-12, 12:10 a 12:57, taiga e planície nevada)

## Nota corrigida: 57 na taiga e 59 na neve, contra 70 na 0.4.329

**Correção de 26-12, feita ao preparar a 0.4.334.** A primeira entrega dizia 50 e 59 contra 67. A medida contava também o desnível de quina, em diagonal. Uma ladeira perfeita, de 1 em 1, aparecia como degrau de 2, e o aldeão não anda na diagonal entre quinas. Nas quatro direções em que se anda, até 16 blocos das construções:

| Medida | Taiga, começo | Taiga, fim | Neve, começo | Neve, fim |
|---|---:|---:|---:|---:|
| Degrau de 2 | 4,5% | 2,0% | 6,9% | 6,1% |
| Degrau maior que 2 | 2,2% | 2,4% | 5,2% | 6,8% |
| Os dois juntos | 6,7% | 4,4% | 12,1% | 12,9% |

**O chão da taiga melhorou, e o da neve piorou pouco.** A causa do que piorou também é mais precisa: a cada leitura o plano criava alguns degraus novos, e na leitura seguinte eles já contavam como relevo de sempre. Dos 600 degraus novos da neve, 490 eram pedidos pelo próprio plano. As notas dos quatro jogos foram refeitas com a régua 2 de `scripts/playtest_score.py`: 71 na 0.4.326, 67 na 0.4.329 (70 sem as notas do autor), 57 e 59 na 0.4.332. O texto abaixo é o da primeira entrega, com a régua 1.

## Primeira entrega: 50 na taiga e 59 na neve, contra 67 na 0.4.329

O autor não deixou notas neste jogo. Os 15 pontos de "Notas do autor" ficaram fora da conta nos três jogos. Por isso a 0.4.329, que valia 65 na régua inteira, aparece aqui com 67.

| Parte | 0.4.329 savana | 0.4.332 taiga | 0.4.332 neve | Vale |
|---|---:|---:|---:|---:|
| Terreno | 19,3 | 6,0 | 9,4 | 25 |
| Aldeões | 18,5 | 16,1 | 17,2 | 30 |
| Vila | 13,1 | 11,4 | 12,1 | 15 |
| Peso no jogo | 3,8 | 6,6 | 8,5 | 10 |
| Blocos com origem | 2,7 | 2,8 | 3,0 | 5 |

Cálculo de `scripts/playtest_score.py`, régua 1. As duas sessões estão em `docs/testing/notas-playtest.json`.

**Limites da comparação.** São três mundos diferentes. A taiga e a neve já nasceram mais íngremes que a savana, e parte da queda do terreno é do lugar. O que a vila piorou está separado na seção Terreno. A régua também não enxerga o custo do lenhador (achado 1), porque só mede o ciclo da vila.

### O que piorou

| Medida | 0.4.329 | Taiga | Neve | Causa |
|---|---:|---:|---:|---|
| Degrau de 2 perto das casas | 2,7% | 12,8% | 28,2% | na encosta a escada de terra não cabe e vira muro; nasceu com 7,8% e 22,0% |
| Degrau maior que 2 perto das casas | 0,6% | 3,7% | 10,4% | a mesma; nasceu com 4,3% e 8,9% |
| Chão da vila a que se chega a pé | 92,2% | 84,0% | 98,7% | a taiga nasceu com 83,9%: é do lugar |
| Tempo perdido | 19,0% | 26,1% | 20,8% | lenhadores da taiga sem pedido; construtor sem material e sem alcance |
| Ofícios acima de 15% de perda | 66,7% | 88,9% | 88,9% | oito dos nove ofícios em cada mundo |
| Obras prontas por dia | 2,38 | 1,66 | 1,88 | um construtor só; obra que atravessa a noite leva de 14 a 19 minutos, contra 2 a 4 |
| Trabalho do lenhador no servidor | sem medida | até 138 s em 236 s | até 48 s numa janela | busca de árvore repetida a cada tique |

### O que melhorou

| Medida | 0.4.329 | Taiga | Neve |
|---|---:|---:|---:|
| Ciclo da vila, média | 95,1 ms | 85,7 ms | 45,1 ms |
| Ciclo da vila, 95% abaixo de | 353,7 ms | 141 ms | 108,9 ms |
| Tempo andando, todas as profissões | 46,9% | 40,0% | 46,6% |
| Tempo andando do fazendeiro | 71% | 40% | 55% |
| Camas para cada 100 aldeões | 94,1 | 94,3 | 97,0 |

Paradas (4,1 e 3,7 por aldeão e hora, contra 4,3) e blocos surgidos (66 e 59, contra 70) são estimativas; ver Fontes.

## Resumo para o jogador

- **O nivelamento piorou o chão perto das casas nos dois mundos** (corrigido no topo: só na neve, e pouco). Em morro, ele faz um pátio plano em volta da casa e joga todo o desnível na beira. Fica um barranco.
- **O lenhador pesou no jogo.** Sem árvore para cortar, ele procura de novo a cada instante, sem descanso. Na taiga isso tomou mais da metade do tempo do servidor nos últimos quatro minutos medidos.
- **Um lenhador da neve não entrou em casa por sete noites.** O chão na frente da porta dele ficou 1 bloco abaixo da soleira. É a única das 77 portas dos dois mundos assim.
- **Os fazendeiros da neve tentaram 21 vezes pegar a mesma planta numa cova.**
- **Um aldeão morreu sufocado no nascimento da vila da neve.** A causa não está provada.
- **Funcionaram:** placa logo acima da porta nas 19 casas conferidas, bunker em cada nível da mina, boca de caverna fechada, roça dividida e travadas menores do ciclo da vila.

## Fontes e cobertura

- Versão 0.4.332 confirmada nos dois mundos. Sem erro nem queda do mod.
- **Os dois mundos rodaram ao mesmo tempo, em dois Minecraft abertos.** Os dois gravaram no mesmo `latest.log`, e um apagou partes do outro. Restam 63% das linhas da taiga e 57% das da neve, medidos pelas linhas `VC_COST_ROADS`.
- Os diários de ações e de blocos, os retratos, o histórico do terreno e os dados do save são separados por mundo e estão inteiros. O tempo por profissão, o terreno, as obras e o ciclo vêm deles ou das linhas que restaram.
- Paradas e blocos surgidos foram divididos pela parte que restou. São estimativas.
- Com dois jogos abertos, os picos de tempo podem estar inflados.
- **Notas: nenhuma.** Não há `VC_BIOME_NOTE` no log, nos saves nem nos diários, e o histórico de comandos não tem `/vc bioma nota` nesta sessão. Também não há imagens.

| | Taiga | Neve |
|---|---|---|
| Mundo e colônia | `Novo mundo`, `6bb9bf9d` | `Novo mundo2`, `99711f44` |
| Centro | -223, 63, -344 | 119, 124, -165 |
| Tempo de jogo | 205 min, dia 10 | 234 min, dia 12 |
| Aldeões no fim (com ofício) | 35 (20) | 33 (17) |
| Camas e construções | 33 e 20 | 32 e 25 |
| Lugares ligados a pé | 76 de 76 | 82 de 84 |

## Achados

1. 🔴 **P1. A busca de árvore sem resultado não descansa.** Na taiga, `VC_COST_TICK` deu `LumberjackWork=137823471:876166:6000`: 138 s somados e pico de 876 ms entre 12:52:15 e 12:56:11. Na neve houve janelas de 48 s, 29 s e 8,6 s. Nas outras janelas o custo fica abaixo de 1,5 s.
   - Das 12:54 às 12:56 dois lenhadores aparecem "looking for a tree", com 0 toras.
   - **Causa:** `TreeFelling.noTreeInReach` devolve `SEARCHED` quando ele ainda não cortou nada, e o tique seguinte busca de novo. A Regra 596 limita a uma busca por tique, mas não dá pausa. Cada busca roda duas vezes, uma pela espécie da obra e outra por qualquer árvore.
   - A Regra 741, da própria 0.4.332, somou a cada passada uma leitura de até 33 × 33 colunas em volta dele (`TreeScanner.beside`). **Provável agravante nosso;** não há medida do lenhador antes da 0.4.332 para provar quanto.
2. 🔴 **P1. O nivelamento em encosta troca rampa por barranco.** Detalhe em Terreno.
3. 🔴 **P1. Porta com o chão 1 bloco abaixo.** `1a9e0155` foi levado à cama nas noites dos dias 5 a 11, sempre de 109, 117 a 119, -102. A porta da casa fica em 109, 118, -101, e o chão da frente em 116, um abaixo da soleira.
   - No tique 125.980 o plano de alturas tirou o bloco da frente. A primeira noite preso é a desse dia.
   - **Causa:** a Regra 652 aceita a frente até 1 bloco abaixo do piso. O aldeão tem 1,95 de altura e o vão da porta tem 2. Pulando o degrau, a cabeça dele bate na verga. As alturas 118 e 119 dos resgates são de quem estava pulando.
   - O plano e a limpeza da porta também discordam da coluna seguinte, 109, -103: um tira e o outro repõe, seis vezes.
4. 🟠 **P2. Fazendeiros voltam ao mesmo alvo sem alcance.** A planta em 151, 94, -83 está numa cova de 4 blocos. Foram 21 desistências, do dia 0 ao 11, por três fazendeiros. A espera do alvo vence e ele volta à lista. Dois ficaram presos em 148, 96, -84.
5. 🟠 **P2. Construtor sem alcance e sem material.** Na neve, 42 vezes sem alcançar o bloco e 18 sem material. Ele ficou 943 s bloqueado na neve e 601 s na taiga.
6. 🟠 **P2. Encosta sem saída na neve.** Três moradores foram levados à cama de 186 a 188, 113, -193 a -191, num barranco natural perto da plantação grande. O mineiro `794ed6d0` foi levado sete noites da mina.
7. 🟡 **P3. Baús de masmorra contados como baús da vila.** Os dois baús sem caminho, em 196 e 199, 112, são de uma masmorra com gerador de monstros em 197, 112, -210. Dois moradores sem ofício ficaram parados ao lado dela.
8. 🟡 **P3. Pedido impossível em laço.** `SANDSTONE_WALL` aparece 22 vezes em `VC_LOOP`, em mundos sem arenito. O pedreiro ficou bloqueado nele. O alto-forno repete o caso 4 vezes.
9. 🟡 **P3. Lugar para bosque procurado sem achar.** Na taiga foram 21 buscas sem nenhuma árvore plantada, 927 lugares cada, de 44 a 125 ms.
10. ⚪ **Morte no tique 358 da neve.** Fundidor `7a306729`, `inWall`, em 75, 107, -178, dentro de um iglu da vila original. O diário não mostra bloco do mod ali. `EVIDÊNCIA_INSUFICIENTE`: gerar o mesmo mundo com e sem a Regra 731 separaria o erro do jogo do nosso.
11. ⚪ **Golens na água.** 31 resgates na taiga, 14 deles do mesmo golem.

## Terreno

Medido por `scripts/terrain_evolution.py`, até 16 blocos das construções. **Veredito nos dois mundos: piorou** (com a diagonal; ver a correção no topo).

| Medida | Taiga, começo | Taiga, fim | Neve, começo | Neve, fim |
|---|---:|---:|---:|---:|
| Colunas com desnível de 2 | 678 (7,5%) | 1.245 (12,4%) | 3.947 (22,8%) | 4.918 (28,3%) |
| Colunas com desnível maior que 2 | 437 | 355 | 1.580 | 1.818 |
| Colunas resolvidas | | 413 | | 1.668 |
| Colunas novas com desnível | | 904 | | 3.033 |
| Blocos mexidos por coluna resolvida | | 19 | | 15 |
| Colunas que subiram e desceram | | 608 | | 1.424 |

Para cada coluna resolvida, a vila criou cerca de duas. Na 0.4.329 foram 510 resolvidas e 346 novas.

**Causa.** Em `GradeSides`, a casa pede um chão plano de 3 a 8 blocos (Regra 727) e só depois a escada de um bloco por coluna. Entre duas construções em alturas diferentes, sem espaço para a escada, cada uma faz a sua até o meio e a diferença vira muro (Regra 687). Nada compara o resultado com o morro que já existia.

- Na neve, `VC_GRADE` foi de 8 para 1.039 colunas em conflito e de 294 para 1.365 de muro, entre os dias 0 e 11.
- Em 116, -268 o plano subiu o chão de 134 para 143 e deixou um paredão de 8 blocos a três colunas da casa.
- Em 129, -284 ele desceu de 139 para 133, ao lado de uma coluna em 137.

| Pior lugar novo | Colunas | Construção |
|---|---:|---|
| Neve, 130, 140, -277 | 205 | plantação grande |
| Neve, 160, 115, -177 | 140 | `snowy_armorer_house_1` |
| Taiga, -236, 63, -392 | 97 | `taiga_tool_smith_1` |

## Aldeões e profissões

Parte do expediente. Perdido é ócio, bloqueio e falha.

| Profissão | Taiga: trabalho / andando / perdido | Neve: trabalho / andando / perdido | Perdido na 0.4.329 |
|---|---:|---:|---:|
| Construtor | 45 / 22 / 33% | 40 / 31 / 29% | 36% |
| Carpinteiro | 19 / 16 / 20% | 32 / 11 / 21% | 13% |
| Fazendeiro | 32 / 40 / 28% | 29 / 55 / 16% | 1% |
| Zelador | 20 / 59 / 21% | 24 / 55 / 22% | 21% |
| Lenhador | 9 / 40 / **52%** | 11 / 63 / 26% | 21% |
| Pedreiro | 19 / 14 / 23% | 27 / 12 / 28% | 4% |
| Mineiro | 63 / 29 / 8% | 78 / 19 / 3% | 9% |
| Pastor | 22 / 63 / 15% | 16 / 58 / 23% | 39% |
| Fundidor | 11 / 11 / 42% | 18 / 20 / 18% | 12% |

O lenhador da taiga ficou 3.570 s sem pedido porque a vila tinha até 706 toras guardadas. O estoque só caiu a 109 no último dia.

**Para ficarem mais ativos:**

1. **Lenhador:** com madeira de sobra, replantar e desbastar as árvores do próximo lote, que é serviço do ofício.
2. **Construtor:** escolher outro bloco da mesma obra quando o da vez está sem alcance ou sem material.
3. **Fazendeiro:** deixar de lado até o fim do jogo o alvo que já falhou três vezes, e ir ao seguinte.
4. **Pedreiro, carpinteiro e fundidor:** adiantar peças das próximas obras em vez de insistir na que não tem matéria-prima no bioma. Ficam cerca de metade do tempo sem pedido.

## Veredito das Regras 731 a 741

| Regra | Assunto | Veredito |
|---|---|---|
| 731 | Altura da casa pela rua da planta | sem caso de escada própria conferido; 76 das 77 portas com a frente rente ao piso |
| 732 | Placa acima da porta | confirmada: 19 de 19 no bloco logo acima |
| 733 | Chão do canteiro com água | sem caso; é da savana |
| 734 e 735 | Roça dividida | confirmadas: dos seis pares, cinco nunca ficaram a até 6 blocos; o sexto, em 17% de 24 leituras |
| 736 | Pastor confere a volta | agiu 17 vezes; perda do pastor de 39% para 15% e 23% |
| 737 | Boca de caverna fechada | agiu nos dois mundos, em cerca de seis bocas |
| 738 | Bunker em todo nível | confirmada: alturas 47, 23, -1 e -25 na taiga; 68, 20 e -4 na neve |
| 739 | Leitura em pedaços | melhorou: 95% dos ciclos abaixo de 141 e 109 ms, contra 354 |
| 740 | Custo de cada ofício no log | confirmada: foi ela que mostrou o achado 1 |
| 741 | Próximo alvo ao lado | parcial: fazendeiro anda menos; na busca de árvore, provável custo novo |

## Blocos surgidos sem produção

Nas linhas que restaram do log:

- **Taiga:** farinha de osso 2.464; bosque 704; chão nivelado 282; lote 132; lã 33; bambu 1.
- **Neve:** chão nivelado 1.035; farinha de osso 992; lote 229; neve e gelo azul 172; lã 169.

## Placar

- **Resolvidas, confirmadas em jogo:** Regras 732, 734, 735, 738 e 740.
- **Candidatas:** Regras 731, 733, 736, 737, 739 e 741.
- **Abertas com causa conhecida:** achados 1, 2, 3, 4 e 7.
- **Abertas sem causa fechada:** achados 5, 6, 8, 9, 10 e 11.

## Próxima decisão

- **A. Correção direta, uma versão, risco baixo.** 0.4.333: a busca de árvore descansa quando não acha nada, a frente da porta fica rente ao piso e o fazendeiro larga o alvo que já falhou. O terreno em encosta continua como está.
- **B. Corrigir a causa, duas versões, risco médio (recomendada).** A 0.4.333 da opção A, mais a 0.4.334: o nivelamento só muda um trecho quando sobra menos degrau do que havia; onde a escada não cabe, o pátio encolhe e o morro fica natural; o lote que obrigaria a fazer muro é recusado.
- **C. Estrutural, três ou quatro versões, risco alto.** B, mais a vila em patamares: ruas e casas de cada faixa do morro na mesma altura, com escada entre as faixas, já na criação do mundo. Pede ADR e mexe em lotes, ruas e nivelamento.

Modelo para as três: Opus, esforço alto.

## O que ver no próximo jogo

- Um Minecraft aberto por vez, para o log ficar inteiro.
- Linha `LumberjackWork` do `VC_COST_TICK` abaixo de 1,5 s por janela.
- Nenhum resgate noturno em frente de porta.
- Menos colunas novas com desnível do que resolvidas, num mundo em morro.
