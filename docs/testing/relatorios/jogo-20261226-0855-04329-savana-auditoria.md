# Auditoria do jogo da 0.4.329 (26-12, 08:25 a 08:55, savana)

## Nota: 65 de 100

Antes, na 0.4.326: **66**. É um empate, com ganhos e perdas grandes que se anulam.

| Parte | 0.4.326 | 0.4.329 | Vale |
|---|---:|---:|---:|
| Terreno | 15,8 | 19,3 | 25 |
| Aldeões | 16,8 | 18,5 | 30 |
| Vila | 11,7 | 13,1 | 15 |
| Peso no jogo | 9,2 | 3,8 | 10 |
| Blocos com origem | 1,5 | 2,7 | 5 |
| Notas do autor | 10,5 | 7,5 | 15 |

Cálculo de `scripts/playtest_score.py`, régua 1, com as duas sessões medidas do mesmo jeito. O histórico fica em `docs/testing/notas-playtest.json`.

### O que piorou

| Medida | 0.4.326 | 0.4.329 | Causa |
|---|---:|---:|---|
| Defeitos criados por versão nossa | 0 | 1 | a 0.4.329 fez nascer um muro de terra em volta da casa do cartógrafo |
| Ciclo da vila, média | 35,5 ms | 95,1 ms | a escolha da próxima obra e o trabalho dos aldeões, detalhe abaixo |
| Ciclo da vila, 95% abaixo de | 84 ms | 353,7 ms | a escolha da próxima obra para o jogo por 0,3 a 0,6 s |
| Tempo andando | 34,8% | 46,9% | vila mais larga; fazendeiro, lenhador e Zelador atravessam a vila |
| Chão da vila a que se chega a pé | 99,3% | 92,2% | este mundo já nasceu com 92,0%: é do lugar, e a vila ganhou 0,2 ponto |
| Tempo perdido do pastor | 9% | 39% | preso numa caverna dentro da vila |

### O que melhorou

| Medida | 0.4.326 | 0.4.329 |
|---|---:|---:|
| Degrau de 2 perto das casas | 9,2% | 2,7% |
| Degrau maior que 2 perto das casas | 1,0% | 0,6% |
| Tempo perdido, todas as profissões | 28,5% | 19,0% |
| Obras prontas por dia de jogo | 1,89 | 2,38 |
| Paradas por aldeão e hora | 4,79 | 4,30 |
| Blocos surgidos por aldeão e hora | 105 | 70 |
| Água escorrendo dentro da vila | 170 blocos | 2, na margem de lagos |

## Resumo para o jogador

- **A casa do cartógrafo nasceu cercada por culpa da última versão.** Ela fica sobre estacas, com a porta 3 blocos acima da rua e escada própria. O chão em volta foi feito na altura da porta. O certo é o pé da escada, onde você pisou.
- **Dois fazendeiros andam colados porque são donos da mesma plantação.** Ninguém divide a roça entre eles.
- **A placa sobe para o telhado porque há uma tocha em cima da porta.** Ela só aceita lugar vazio.
- **Os bunkers faltam nas alturas 13 e -11 porque a regra atual pede um a cada três níveis.** Você quer em todos.
- **Os dois pastores passaram boa parte do jogo presos.** Há uma caverna aberta no oeste da vila. Eles descem atrás das ovelhas e não conseguem subir.
- **O jogo dá soluços maiores.** Cada vez que a vila escolhe a próxima obra, o servidor para por 0,3 a 0,6 segundo.

## Fontes e cobertura

- Versão 0.4.329 confirmada no log. Mundo novo `Novo mundo`, savana, colônia `9cfab189`, centro em -204, 65, -1323.
- 151 minutos de jogo, cerca de 30 minutos reais, com o jogo acelerado e a hora posta em 1000 cinco vezes. As contas usam tiques.
- No fim: 51 aldeões, 25 com ofício, 48 camas, 21 construções, 84 de 84 lugares ligados a pé.
- Lidos: log, diários de ações e de blocos, retratos do terreno, 110 quadros do histórico, relatório único, tempo, estoque, custo, suprimento e os blocos do save. Não há imagens.
- Sem erro nem queda do mod no log.
- **Comparação:** a 0.4.326 também foi na savana, mas noutro mundo, com 106 minutos e metade dos aldeões em média (17 contra 32). Paradas e blocos surgidos são por aldeão e por hora por isso. Uma diferença de 1 ponto na nota não prova melhora nem piora.

## Notas do autor

### Notas 1, 2 e 3: a casa com escada própria

> "esta estrutura expecificapmente da savana que esu estou dentro, tem sua entrada oficial na alura do pé de sua escada na rua, isso precisa ser registrada para que o nascimento dela e construção e nivelamento seja corrigido e nao seja criado m" (-198, 66, -1341)

> "esta estrutura: continuando: nao seja criado muros em volta desta estrutura espoecifica" (-198, 66, -1341)

> "continuando: retirei os blocos ao redor para mostrar como deveria ser e estou pisando no local da entrada verdadeira desta estrutura" (-197, 63, -1347)

🔴 **Confirmado, com causa. Defeito criado pela 0.4.329 (Regra 730).**

- É a `savanna_cartographer_1`, de -201, 63, -1346 a -193, 70, -1339. A porta fica 3 blocos acima da rua, e a escada está dentro da planta.
- Na criação do mundo, `VillagePieces.settle` põe o chão em volta na altura da porta mais baixa. Aqui deu 65, e o pé da escada está em 62.
- O nivelamento (`GradeAnchors.levelOf`) e o grafo usam a mesma altura da porta. Por isso o plano refez 7 das colunas que você cavou, antes de parar.
- Outras plantas da vila original têm a porta 2 ou mais blocos acima da rua:

| Planta | Porta | Rua |
|---|---:|---:|
| `savanna_library_1` | 3 | 1 |
| `savanna_butchers_shop_2` | 4 | 1 |
| `savanna_fisher_cottage_1` | 6 | 2 |
| `desert_cartographer_house_1` | 2 e 3 | 0 |
| `snowy_masons_house_1` | 2 | 0 |
| `taiga_medium_house_1` | 1 e 6 | 3 |

**Correção sugerida:** a altura da casa passa a ser a do encaixe da rua na planta, que é o pé da escada. A mesma altura vale na criação, na obra, no nivelamento e no grafo. Um teste percorre todas as plantas.

### Nota 4: histórico do terreno

> "medir o historico do terreno para registro"

🟢 **Registrado.** Chão em volta da casa do cartógrafo, na frente da escada:

| Momento | Altura | Quem mudou |
|---|---:|---|
| Criação do mundo | 65 | patamar da Regra 730 |
| Dia 1 | 65 na frente, 63 do lado oeste | nivelamento |
| Dia 1, às 08:28 | 62 | você cavou |
| Dia 4 ao fim do jogo | 62 | ficou como você deixou |

A evolução da vila inteira está na seção Terreno.

### Nota 5: fazendeiros colados

> "fazendeiros fazendo os mesmos trabalhos no mesmo tempo, andando colados para os mesmos pontos, isso nao pode" (-244, 75, -1353)

🔴 **Confirmado, com causa.**

- `e074a2e3` e `6ad2109d` são donos da mesma plantação grande, em -284, 64, -1341. `FarmOwners` dá duas vagas por plantação.
- Os dois ficaram a até 6 blocos um do outro em 85% a 87% das ações. Nos outros pares o número vai de 1% a 26%.
- Os quatro fazendeiros também correm às mesmas roças soltas da vila. Às 08:40:18 havia três na roça de -230, 63, -1350.
- **Correção sugerida:** cada dono fica com metade da plantação. Roça solta fica com um só fazendeiro, o mais perto, enquanto ele não a larga.

### Nota 6: placa no telhado

> "placa com o nome esta aparecendo no telhado e deveria em em cuima da porta, no bloco imediatamente" (-202, 65, -1357)

🔴 **Confirmado, com causa.** A casa original tem uma tocha de parede no bloco logo acima da porta. `HomeDisplays.findFacade` só aceita bloco vazio e sobe até dois blocos, na beira do telhado. Vale para `savanna_small_house_2`, `7` e `8`.

**Correção sugerida:** a tocha deixa de impedir a placa, que fica logo acima da porta.

### Nota 7: canteiros com água da savana

> "regra especial para a savana, blocos unicos de agua que tenham na sua volta blocos de terra com plantação nela em um raio de 3 de bloco de cada bloco agua : aqui o nivelamento usa o bloco de terra arada." (-146, 65, -1325)

🟡 **Pedido novo.** São os canteiros das ruas `straight_10` e `crossroad_07`, com uma fonte de água no meio. A Regra 729 já prende a coluna da terra arada e a da água, cada uma na altura dela. O chão entre os canteiros e em volta deles segue o plano geral. Neste ponto o plano não mexeu nos canteiros, e o degrau de 63 para 62 ao lado ficou.

**Regra sugerida:** até 3 blocos de cada fonte sozinha com terra arada em volta, o chão fica na altura da terra arada. A volta ao terreno começa depois disso.

### Notas 8, 9 e 10: bunker em cada nível da mina

> "regrageral para mina: nesta altura deve ter um bunker" (-116, 37, -1397; -109, 13, -1383; -114, -11, -1380)

🟡 **Pedido novo.** A mina tem quatro níveis, nas alturas 37, 13, -11 e -35. As Regras 434 e 507 pedem bunker no 1º, no 4º e no 7º nível.

| Altura | Bunker |
|---:|---|
| 37 | existe, em -129, 37, -1389, a cerca de 14 blocos de onde você estava |
| 13 | não existe |
| -11 | não existe |
| -35 | existe |

Dois mineiros foram levados à cama por falta de caminho à noite, nas alturas 13 e -11. Um bunker em cada nível também resolve isso.

## Achados sem nota

1. 🔴 **Caverna aberta dentro da vila prende os pastores.** Ela desce de -314, 68, -1339 até abaixo de 59. Os dois pastores passaram ali 44 das suas 51 paradas, e foram levados à cama à noite nos dias 6 e 11. O caminho deixa descer e não deixa subir. `HerdCandidates` aceita ovelha no fundo de caverna. O nivelamento tapou a boca aos poucos, e no fim ela estava coberta. Efeito: 39% do tempo do pastor perdido e 15 tarefas de lã desistidas.
2. 🟠 **A escolha da próxima obra trava o servidor.** `plan_us` leva de 265 a 566 ms de uma vez. A busca confere muito mais lotes: 120 mil recusas por estar perto demais de outra casa, contra 34 mil no jogo anterior. **Correção de 26-12:** a medida por etapa, feita na 0.4.332, mostrou outra causa. O tempo ia para a releitura do plano de alturas da vila inteira, que a escolha da obra pedia (Regra 739).
3. 🟠 **O trabalho dos aldeões pesa mais a cada dia.** A fase `workers` ficava perto de 35 ms no começo e foi de 42 a 271 ms no fim, com quatro vezes mais aldeões. O log não separa quanto é só do tamanho da vila.
4. 🟠 **Fundidor à espera do alto-forno.** Foram 748 s bloqueados por falta de material para a bancada. No jogo anterior foram 616 s.
5. 🟡 **Lenhador na água.** `cd7b1a19` precisou de resgate várias vezes. Os três lenhadores somaram 9 árvores a que não chegaram.
6. 🟡 **Desníveis novos nas bordas.** O maior fica em -226, 62, -1297, com 72 colunas e degrau de 6.

## Terreno

Medido por `scripts/terrain_evolution.py`, no histórico do save, do minuto 3 ao 153. A nota usa as fotos diárias, que existem nos dois jogos, e por isso traz números um pouco diferentes.

| Medida | Começo | Fim |
|---|---:|---:|
| Desnível maior que 2, vila inteira | 664 | 511 |
| Desnível maior que 2, perto das construções | 300 | 141 |
| Desnível de 2, vila inteira | 726 | 713 |
| Desnível de 2, perto das construções | 410 | 386 |
| Chão a que se chega a pé do centro | 96,6% | 96,6% |

- 510 colunas resolvidas e 346 novas. 15 blocos mexidos por coluna resolvida, contra 10 no jogo anterior: **piorou**.
- 578 colunas subiram e depois desceram.
- A vila nasceu com 410 degraus de 2 perto das casas, contra 951 no jogo anterior. É o efeito do chão que já nasce reto.
- O plano de alturas foi de 974 colunas a mexer no dia 1 para 126 no dia 11, sem cota que o parasse.
- Você desfez o plano de alturas 65 vezes, quase tudo em volta da casa do cartógrafo.

## Aldeões e profissões

Parte do expediente inteiro. Perdido é ócio, bloqueio e falha.

| Profissão | Trabalho | Andando | Perdido | Sem pedido | Perdido na 0.4.326 |
|---|---:|---:|---:|---:|---:|
| Mineiro | 63% | 29% | 9% | 0% | 9% |
| Construtor | 46% | 18% | 36% | 0% | 58% |
| Fazendeiro | 28% | 71% | 1% | 0% | 2% |
| Carpinteiro | 27% | 3% | 13% | 56% | 38% |
| Pedreiro | 24% | 14% | 4% | 58% | 21% |
| Fundidor | 24% | 4% | 12% | 61% | 20% |
| Zelador | 17% | 62% | 21% | 0% | 30% |
| Lenhador | 12% | 67% | 21% | 0% | 30% |
| Pastor | 9% | 40% | **39%** | 13% | 9% |

**Recusas e desistências mais comuns:** construtor sem material, 17 vezes, e sem alcançar o bloco, 17; pastor sem progresso, 12, e sem chegar à ovelha, 8; Zelador sem caminho, 11; lenhador sem chegar à árvore, 9; fundidor sem progresso, 4.

**Para ficarem mais ativos:**

1. Pastor longe de caverna devolve a maior perda do jogo.
2. Fazendeiro com área própria corta a caminhada, hoje em 71%.
3. Lenhador e Zelador com o próximo alvo perto do atual, e não do outro lado da vila.
4. Carpinteiro, pedreiro e fundidor ficam mais da metade do tempo sem pedido. Eles podem adiantar o estoque das próximas obras, até o limite da Regra 432.

## Veredito das Regras 722 a 730

| Regra | Assunto | Veredito |
|---|---|---|
| 722 | Parede nas fontes da vila | confirmada: de 170 blocos escorrendo para 2, na margem de lagos |
| 723 | Poça perto das casas vira chão | confirmada: duas poças tapadas, 12 blocos |
| 724 | O dia vira quando a hora volta | confirmada: cinco viradas |
| 725 | O corte não abre a água ao lado | sem caso neste jogo |
| 726 | Nivelamento sem cota | confirmada: de 974 para 126 colunas a mexer |
| 727 | Chão reto até 8 blocos na encosta | confirmada: degrau de 2 perto das casas de 9,2% para 2,7% |
| 728 | Piso de tora é chão | melhorou: 11 de 346 paradas dentro da casinha, contra 23 de 147 |
| 729 | Anel plano nas peças pequenas | parcial: falta o entorno dos canteiros (nota 7) |
| 730 | Chão em volta da casa nasce reto | parcial: funciona, mas usa a altura errada nas casas com escada própria |

## Blocos surgidos sem produção

Farinha de osso 3.904; terra arada 588; plantação 428; enchimento de lote 240; lã branca 180; corantes 102; bloco de grama 50; terra 32; água 13; trigo 12; baú 5; muda 1. Por aldeão e hora caiu de 105 para 70.

## Placar

- **Resolvidas, confirmadas em jogo:** Regras 722, 723, 724, 726 e 727.
- **Candidatas:** Regras 725, 728, 729 e 730.
- **Abertas com causa conhecida:** casa com escada própria (notas 1 a 3); fazendeiros colados (nota 5); placa no telhado (nota 6); caverna que prende o pastor; escolha da obra que trava o servidor.
- **Pedidos novos:** canteiros com água (nota 7); bunker em cada nível (notas 8 a 10).
- **Abertas sem causa provada:** peso crescente do trabalho dos aldeões; alto-forno sem material; lenhador na água.

## Próxima decisão

- **A. Correção direta, uma versão, risco baixo.** 0.4.330: as casas com escada própria usam o pé da escada, a placa fica logo acima da porta e cada nível da mina ganha bunker. Fazendeiros, canteiros, caverna e peso ficam abertos.
- **B. Corrigir a causa, duas versões, risco médio (recomendada).** 0.4.330: altura certa em todas as plantas, conferida por teste que percorre todas, placa e canteiros com água. 0.4.331: roça dividida entre os fazendeiros, pastor que não entra em caverna sem volta, boca de caverna perto das casas fechada sem ninguém dentro, e bunker em cada nível. Cobre todas as notas.
- **C. Estrutural, três versões, risco alto.** B mais a 0.4.332: a escolha da obra dividida em pedaços para não travar o servidor, a medida que separa o custo do trabalho dos aldeões, e o próximo alvo sempre perto do atual para fazendeiro, lenhador e Zelador. Pede ADR.
