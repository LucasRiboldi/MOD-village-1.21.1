# Alternativas para os dez pontos da 0.4.343

Pesquisa de 27 a 29-12 sobre os dois jogos da 0.4.343 (taiga e deserto). A numeração é a da resposta ao autor; o número da
[auditoria](../testing/relatorios/jogo-20261227-0238-04343-taiga-deserto-auditoria.md) vem entre parênteses. Nenhum código foi alterado.
⭐ marca a recomendação. "Estimativa" é conta feita sobre os números medidos, ainda sem teste.

**Fontes:** registros e diários dos dois jogos, os dois perfis do Spark, os dois mundos salvos (somente leitura), o código da 0.4.343 e as
receitas do JAR do Minecraft 1.21.1.

## Escolhas do autor (29-12)

| Ponto | Escolha | O que vale |
|---|---|---|
| 1 Mineiro | 🅲 | lista pronta, anotação de nível esgotado e limite de tempo por tique para todos os ofícios (ADR-108) |
| 2 Nivelamento | 🅱️ | quatro ajudantes, descanso e leitura partilhada |
| 3 Ferro | 🅱️ | lotes de 16, alturas 0 a 24, descanso depois de 2.000 blocos |
| 4 Sem ofício | 🅰️ | são moradores: fora das buscas de trabalho e da conta de ócio, sem vaga nova |
| 5 Cama | 🅱️ | cama sem saída não vale |
| 6 Colheita | 🅱️ e cozinha | ver abaixo |
| 7 Lã branca | 🅱️ | tinge a lã em falta e pinta ovelhas até metade do rebanho |
| 8 Degraus | 🅱️ | medida certa e coluna pronta parada por três dias |
| 9 Presos | 🅱️ | limite da subida na descida, próximo lance guardado, superfície por trechos |
| 10 Arenito | 🅲 | pedidos de 64, na frente do ferro, reserva de 128 e nível só de arenito na mina do deserto (ADR) |

**Pedido a mais no ponto 6, nas palavras do autor:** "tambem fazer os fazendeiros produzirem mais comida como: pao biscoito bolo todos
ensopados cenorura dourada e maça dourada. os ingredientes podem entrar em fila de procura e fabricação, se nao conseguir o item aparece e
registra tudo isso. criar um registro que salva tudo de comida colhida e fabricada do mod , tempo e quantidade, para poder medir no futuro,
tempo do fazendeiro fazendo comida, o que faltou e por que faltou, indentificando gargalos de quantidades e demais erros nesse tramite."

## 1. O Mineiro trava o jogo (achado 1)

- **Medido:** 8.903 s nos dois mundos, pico de 4,4 s. É 59,7% do tique no deserto e 63,1% na taiga. A pergunta "este bloco é protegido?"
  sozinha ocupa 54,0% e 57,5%.
- **Causa provada:** a pergunta é feita duas vezes por bloco, antes de olhar se o bloco é ar, e percorre todos os trechos da mina (259 e 283
  na mina maior de cada mundo). Um nível esgotado não fica anotado, e a busca se repete.
- 🅰️ Olhar o ar primeiro e perguntar uma vez só. Estimativa: corta ao menos metade da pergunta, e o Mineiro cai de 63% para cerca de 35% do tique.
- 🅱️ ⭐ A opção A, mais uma lista pronta das posições protegidas e a anotação de nível esgotado, desfeita quando a mina muda. Estimativa: de
  63% para menos de 10%. Risco médio: anotação velha esconder pedra; pede teste próprio.
- 🅲 A opção B, mais um limite de tempo por tique para todos os ofícios (ADR-108). Protege de travadas futuras, mexe em todos os ofícios.

## 2. O nivelamento trava por até 13 s (achado 2)

- **Medido:** 4.428 s, pico de 12,9 s. A fila tem 1.200 a 5.200 colunas e é percorrida até sete vezes por escolha, por mais de 40 ajudantes.
- O rendimento caiu de mais de 1.000 colunas em cinco dias para 60 a 280.
- 🅰️ No máximo quatro ajudantes por vez, e descanso quando a resposta é "nenhuma". Estimativa: de cerca de 50 buscas por rodada para 7 (−85%).
- 🅱️ ⭐ A opção A, mais uma leitura única da fila por rodada, partilhada por todos. O custo deixa de crescer com a população.
- 🅲 A opção B, com a leitura dividida em pedaços por tique. Tira também o pico da leitura única. Mais código e mais estados a testar.

## 3. O pedido de ferro consome a mina (achado 6)

- **Medido:** 48.603 blocos para 352 lingotes na taiga (138 por ferro) e 38.661 para 386 no deserto (100 por ferro).
- **Altura:** de y 0 a 24 há 4,5 a 6,7 ferros por 1.000 blocos; em y 40, 1,8; em y 48 ou mais, 1,3 ou menos. Os ajudantes cavam de cima para
  baixo (Regra 721), fora da faixa boa. Só 16 e 13 ferros ficaram à vista nas paredes, então eles pegam o que veem.
- **Limite teórico:** um túnel de 3 por 3 mostra cerca de 21 blocos para cada 9 tirados. Na melhor faixa, cerca de 70 blocos por ferro.
- 🅰️ Pedir de 16 em 16 em vez de 64. Um pedido cai de cerca de 9 mil blocos para 1.600 a 2.200.
- 🅱️ ⭐ A opção A, mais todo Mineiro com pedido de ferro indo aos níveis de y 0 a 24 (emenda a Regra 721), e descanso de um dia ao passar de
  2.000 blocos num pedido. Estimativa: 70 a 100 blocos por ferro, até metade do gasto da taiga.
- 🅲 A opção B, mais a conta do ferro que a vila de fato usa por dia no lugar do piso fixo de 64. Risco: faltar ferro numa obra grande.

## 4. Mais da metade sem ofício (achado 8)

- **Medido:** 48 de 77 na taiga e 43 de 78 no deserto.
- **Os ofícios atuais sobram:** dos 29 com ofício na taiga, a soma do tempo dá 7,7 pessoas trabalhando, 8,6 andando e 12,7 sobrando. No
  deserto, de 35: 8,5, 8,4 e 18,1. Abrir vagas iguais só aumenta a sobra.
- 🅰️ Assumir que são moradores: saem das buscas de trabalho e da conta de ócio. Só arruma desempenho e medida.
- 🅱️ ⭐ A opção A, mais vagas onde há trabalho parado: Zelador (rua por calçar e fila de nivelamento), Fazendeiro quando há roça sem dono e
  Pastor pelo rebanho. Estimativa: 5 a 8 vagas a mais por vila.
- 🅲 A opção B, mais nascimento contido enquanto os adultos sem ofício passarem de metade. A vila cresce mais devagar.

## 5. As 16 mortes na cama enterrada, taiga (achado 3)

- **Causa provada:** a casa inteira está debaixo da terra em -424..-422, 94..96, 255..259: camas, baú, degraus e a porta. Só a chaminé e a
  cerca aparecem. À noite a criança é levada para a cama; ela cabe num vão de um bloco, não sai, cresce e sufoca. A cama vaga e outra
  criança a recebe. O adulto não cabe, vai parar na superfície e é levado de novo dezenas de vezes por noite.
- **Quem enterrou não foi provado:** o diário não tem mudança do mod ali.
- 🅰️ A viagem para a cama só acontece se um adulto couber e puder sair. As mortes param, a cama continua contando como cama.
- 🅱️ ⭐ A opção A, mais cama sem saída fora da conta de camas, sem dono e registrada no log. A vila deixa de contar com cama que não serve.
- 🅲 A opção B, mais desenterrar a casa. Devolve a casa, mas o mod passa a cavar em casa de vila gerada, que hoje é protegida.

## 6. Colheita parada no teto, taiga (achado 7)

- **Medido:** as quatro lavouras chegaram a 640 e só voltam abaixo de 64 (Regra 432). Os Fazendeiros ficam 44% parados.
- **Ritmo de gasto:** batata e beterraba quase não saem (644 e 642 por semanas). A cenoura perde cerca de 13 por dia: 31 dias até 64, 11 dias
  até 320. O trigo perdeu 445 num dia.
- **Conclusão:** voltar na metade ajuda a cenoura e o trigo, e não resolve batata nem beterraba.
- 🅰️ Voltar a colher em 320, metade do teto.
- 🅱️ ⭐ A opção A, mais trocar a lavoura: a roça de item cheio é colhida e semeada com o que está mais baixo.
- 🅲 A opção B, mais composto com a sobra. São cerca de 10 itens por farinha de osso: 320 batatas dão 31. É pouco perto das 30.656 farinhas
  que surgiram sozinhas.

## 7. A lã branca acabou, taiga (achado 10)

- **Medido:** depois do dia 30 nenhuma ovelha branca foi tosada: 216 lãs cinza e zero branca. Sobraram 549 lãs cinza no baú.
- **No jogo sem mods:** uma farinha de osso dá um corante branco; um corante e uma lã de outra cor dão uma lã branca. O mesmo corante pinta a
  ovelha inteira, que passa a dar lã branca sempre.
- 🅰️ Tingir a lã de outra cor que está no baú. As 549 cinzas viram 549 brancas, com 549 farinhas.
- 🅱️ ⭐ A opção A para a falta de agora, mais o Pastor pintar ovelhas de branco até metade do rebanho. Gasta uma farinha por ovelha, uma vez.
- 🅲 A opção B, mais escolher o par na criação para manter as cores que as obras pedem. Mais regra, ganho pequeno agora.

## 8. Degraus e portas, taiga (achado 9)

- **Medido perto das casas:** os degraus maiores que 2 caíram de 4,5% para 3,3% e os de 2, de 7,3% para 3,8%. Contando a diagonal, os de 2
  subiram de 17,4% para 26,4%.
- 4.514 colunas subiram e desceram (23% das mexidas). São 21 blocos movidos para cada coluna resolvida.
- **As portas:** o registro dá sete sem caminho e mostra cinco. No mundo salvo, quatro dessas cinco têm caminho a pé: **a medida erra**. A quinta
  é a da casa enterrada do ponto 5. As outras duas não aparecem no registro.
- **Correção, ao implementar (29-12):** a medida das portas estava certa. Em três das quatro casas o morador fica preso na própria porta quase
  toda noite, do dia 10 ao 39, porque o chão calçado da frente está 1 bloco abaixo do piso e ele bate a cabeça na verga ao pular. O plano pedia
  essa altura. O conserto foi no chão da frente (Regra 789), e não na medida.
- 🅰️ Corrigir a medida das portas e somar a diagonal na nota. Não muda o terreno.
- 🅱️ ⭐ A opção A, mais coluna pronta não ser mexida de novo por três dias, salvo por obra nova. Estimativa: até 23% menos trabalho perdido.
- 🅲 A opção B, mais o plano nivelar também a diagonal. Mais blocos movidos e mais custo por leitura; só depois do ponto 2.

## 9. Mineiros presos, deserto (achado 4)

- **A mina está inteira:** no mundo salvo, a pé, a boca alcança todos os pontos em que eles param, na ida e na volta.
- **Causa provada na conta, falta o teste em jogo:** a busca do próximo lance na descida para em 256 posições (`MineCircleLegs.SEARCH_LIMIT`).
  Com os salões abertos, o lance só aparece depois de 525 a 2.392 posições. A subida já usa 8.192. Sem achar, o Mineiro recebe o marco cru e fica
  no patamar. Os quatro patamares (y 38, 14, -10 e -34) somam 196 paradas registradas.
- **Outra parte:** 234 travas têm o alvo na superfície, a 100 a 170 blocos. São os pedidos de arenito.
- 🅰️ Usar na descida o mesmo limite da subida. Conserta os patamares e gasta mais por busca.
- 🅱️ ⭐ A opção A, com o próximo lance guardado enquanto a mina não muda, e o arenito da superfície andado por trechos.
- 🅲 A opção B, mais resgate: parado tempo demais, ele volta ao último ponto bom. Pode esconder outro defeito de caminho.

## 10. Falta arenito liso, deserto (achado 5)

- **Medido:** 1.016 peças diferentes esperaram material, 903 de arenito liso. A fornalha fez 2.572 lisos no jogo todo.
- Os Mineiros tiraram só 258 blocos com pedido de arenito, quase sempre de oito em oito, a 100 blocos ou mais da vila.
- A caixa da mina tem 307.342 blocos de arenito, a maior parte de y 51 a 69. A Regra 643 parte de que a mina não dá arenito.
- 🅰️ Pedido de 64 em vez de 8, e na frente do ferro quando há obra esperando. As 903 peças passam de 113 viagens para 15.
- 🅱️ ⭐ A opção A, mais tirar o arenito junto da boca da mina, de y 51 a 66, e reserva de 128 lisos no deserto. Emenda a Regra 643.
- 🅲 A opção B, com um nível só de arenito na mina do deserto. É o mais farto, e muda o desenho da mina (ADR).

## Ordem das versões

| Versão | Pontos | Por quê |
|---|---|---|
| 0.4.344 | 1, 2 e 5 | tira as travadas e as mortes |
| 0.4.345 | 9, 3 e 10 | Mineiro anda, ferro na altura certa, arenito para as obras |
| 0.4.346 | 6 | colheita, cozinha do Fazendeiro e registro de comida |
| 0.4.347 | 7, 4 e 8 | lã, moradores e terreno |
