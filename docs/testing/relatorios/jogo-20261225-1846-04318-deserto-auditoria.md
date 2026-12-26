# Auditoria do jogo da 0.4.318 (25-12, 18:47 a 19:43, deserto)

## Resumo para o jogador

- **Prismarinho, magma, TNT, favo, caixa de shulker e lanterna marinha não foram achados no mundo.** As oficinas têm a regra de guardar 16 de cada bloco que sabem fazer. O ingrediente que só vem de bicho ou de estrutura distante aparece sozinho no baú.
- **O bunker nasceu tarde.** Ele deveria estar no primeiro nível com salões, em y 46. Nasceu em y -2, um minuto e meio depois da nota.
- **A descida da segunda mina ficou tapada** porque a caixa do acampamento da mina protegia a areia acima do degrau, e o mineiro se recusa a cortar a pedra embaixo dela.
- **A vila gastou cerca de 257 troncos em 2.058 lajes que já tinha.** Ela decide com uma contagem velha dos baús.
- **Uma casa nasceu com a porta contra a parede da vizinha** e prendeu um mineiro por dias de jogo.
- **Deu certo:** a população foi de 11 para 42 moradores, e a mina chegou ao fundo.

## Fontes e cobertura

- Versão 0.4.318 confirmada no log. Mundo novo `Novo mundo`, deserto, colônia `50a71556`, centro em 42, 97, 286.
- Cerca de 251 minutos de jogo em 56 minutos reais, com o jogo acelerado e a hora posta em 1000 cerca de 17 vezes. O contador de dias volta a cada comando, por isso as contas usam tiques.
- Lidos: log da sessão, diários de ações, blocos e lotes, 276 quadros do histórico do terreno, retrato final, relatório único, tempo, estoque, custo, suprimento, lotes, blocos e os blocos do save. Recortes em `reports/playtests/20261225-1846-04318` (só neste computador). Não há imagens.
- O arquivo de lotes chegou ao teto de 100.000 linhas; as recusas do fim do jogo não estão nele.
- Sem erro nem queda do mod no log.

## Notas do autor

### Notas 1 a 7: de onde vieram os blocos raros

> "me explique daonde foi arrnajado o prismarinho da vila", "o magma", "o caixa chucker", "o tnt", "o favo de mel", "o bloco de lanterna marinha", "o bloco casco de chucker" (18:49 a 18:54)

🔵 **Explicado, com causa no código.** São duas regras que se somam:

1. **Um pouco de tudo.** `ItemStock.read` lista as peças das plantas, os ingredientes delas, todas as peças de madeira do jogo e todo bloco fabricável de pedra e metal (pedidos do autor de 11-10, 12-10 e 31-10). A oficina sem pedido faz até 16 de cada. Foram 629 pedidos de 303 itens diferentes.
2. **Ingrediente que surge** (Regra 41). O que só cai de bicho ou vem de estrutura aparece no baú quando a receita pede (`ColonySupply.appear`), 629 vezes neste jogo.

| Bloco da nota | Pedido de estoque | Ingrediente que surgiu |
|---|---|---|
| Prismarinho, lanterna marinha | 18:48:25 | fragmento de prismarinho 997, cristal de prismarinho 80 |
| Magma | 18:48:55 | creme de magma 64 |
| Caixa e casco de shulker | 18:49:01 | casco de shulker 44 |
| TNT | 18:49:03 | pólvora 80 |
| Favo de mel | 18:49:07 | favo 228 |

Esses itens não servem a nenhuma casa do deserto. Eles também gastam material de verdade: a TNT leva areia, a caixa de shulker leva um baú.

### Nota 8: salões e bunker antes de descer

> "abrir os saloes na mina e colocar o bunker, só depois continuar a descer a escada" (1, 8, 329)

🔴 **Confirmado, com causa no código.** O bunker vai no 1º, no 4º e no 7º nível. `MineBunkers` e `MineStairFirst` contam também o patamar que não tem salão por falta de rocha acima (Regra 465).

| Nível | Conta | O que aconteceu |
|---|---:|---|
| y 70 | 1º, com direito a bunker | sem salões: menos de 4 blocos de rocha acima |
| y 46 | 2º | passou direto (Regra 692) |
| y 22 | 3º | passou direto |
| y -2 | 4º | primeiro bunker, 19:00:41 |

O direito ao bunker se perdeu no patamar sem salões. A Regra 507 pede o bunker no primeiro salão e não foi cumprida.

A nota também muda a escolha de 25-12 (Regra 692, ADR-096), que manda a escada primeiro ao fundo. Sem um limite, voltar a abrir todos os salões de cada nível repete o defeito anterior: a mina da savana parou em y -16 por 25 dias. A leitura proposta é abrir os salões e o bunker no primeiro nível com salões e depois descer até o fundo.

### Nota 9: descida da mina com bloqueios

> "decida da mina eastava com bloqueios" (120, 101, 367)

🔴 **Confirmado, com causa no código.** É a segunda mina, aberta às 19:24:36 em 115, 106, 367. A conferência da escada achou 5 e depois 6 pontos tapados. O mineiro foi até eles e largou 119, 104, 366 a 368 duas vezes: "something loose hangs above it".

`MinerHands` consulta `MineSettling.looseAbove` antes de cortar. A areia colada no alvo é endurecida e não impede o corte, a não ser que alguém a proteja. Ali a proteção era a do próprio acampamento da mina: a caixa dele vai de y 105 a 110 e cobre a areia de y 105, logo acima do degrau. A Regra 489 já tirava dessa proteção os degraus, mas não o que está por cima deles. A recusa vale 6.000 tiques. O autor quebrou os três blocos às 19:29:30, a areia de cima caiu na escada (ele a quebrou em y 102), e a escada desceu até o bunker de y 74 às 19:31:20.

Correção de 25-12, ao implementar: a primeira versão deste relatório dizia que a areia estava de 2 a 8 blocos acima, pelo ar. O save mostra que ela estava colada.

Contribuiu, sem prova de quanto: o morador escolhido estava no fundo da primeira mina, ficou preso no caminho e só chegou no dia seguinte.

## Achados sem nota

1. 🔴 **A vila decide com contagem velha dos baús.** `ColonyChestSurvey` promete uma leitura por minuto (1.200 tiques), mas lê 8 baús por ciclo de 600 tiques. Com 82 baús são 11 ciclos, e qualquer baú novo ou dono novo recomeça a volta. A contagem mudou a cada 6.000 tiques em média, e uma vez ficou 22.320 tiques parada (18:58:46 a 19:02:22). Enquanto isso, `TaskChain` repete o pedido porque `LastShortage` só muda com a contagem.
   - 2.058 lajes de carvalho em 343 pedidos seguidos, com o baú cheio, até a madeira zerar.
   - 666 lajes de arenito liso em 111 pedidos seguidos, cerca de 333 arenitos lisos.
2. 🔴 **Casa com a porta tapada.** `desert_small_house_4`, em 14, 94, 289, ficou colada na casa original da vila (13 a 17, 284 a 288). A porta em 16, 95, 289 dá para a parede dela. `LotSpacing` e `FreeZoneMap` guardam 3 blocos entre construções do mod, mas nenhum das casas originais. O mineiro `a10247aa` ficou preso ali de 19:28 a 19:39, até o resgate de um dia inteiro. Das 40 portas da vila, só essa está tapada.
3. 🟠 **Obra sem arenito liso.** 550 peças deixadas de lado, 468 delas entre 19:10 e 19:20, com arenito e areia zerados. O fundidor largou 210 pedidos. A laje repetida gastou parte desse material; quanto ela pesou é hipótese.
4. 🟠 **Moradores presos no vale do rio.** 138 resgates na água, 90 deles de um só morador sem ofício, em -24, 62, 315, uns 30 blocos abaixo da vila. Pelo menos cinco moradores foram levados à cama a partir de -16, 73, 313. Eles descem e não acham caminho de volta; o motivo da descida não está provado.
5. 🟠 **Pedreiro parado pelo vaso de flor.** 5.614 s sem o tijolo do vaso, num deserto sem argila.
6. 🟡 **Fazendeiro e mineiro presos.** O fazendeiro `5ef48b74` em 52, 95, 275 por 827 s; o mineiro `f44fcf55` em 158, 88, 319 por 429 s. Causa não encontrada.
7. 🟡 **Dez pedidos de suprimento com erro**: lã, cana, mesa de cartografia, púlpito, estante e um cacto que não coube.

## Terreno

Medido por `scripts/terrain_evolution.py`, do minuto 1 ao 251.

| Medida | Começo | Fim |
|---|---:|---:|
| Desnível maior que 2, vila inteira | 2.542 | 2.349 |
| Desnível maior que 2, perto das construções | 597 | 431 |
| Desnível de 2, vila inteira | 2.808 | 3.022 |
| Desnível de 2, perto das construções | 923 | 1.095 |

- **Perto das casas o degrau alto caiu 28%**, mas o de 2 blocos subiu 19%. No todo, 641 colunas foram resolvidas e 672 apareceram.
- **Retrabalho:** 1.212 colunas subiram e desceram. Foram 18.918 blocos mexidos pelo plano.
- **O autor nivelou à mão.** 2.620 blocos quebrados, quase todos areia e arenito, entre 19:12 e 19:42. Foram 2.035 colunas, 87% com um bloco só, e a faixa mais comum fica de 4 a 8 blocos das construções. O plano aceita degrau de 1; o autor tirou esses degraus. É o terceiro jogo assim: 2.447 colunas na 0.4.304 e 1.465 na 0.4.306, quase sempre baixando 1. Que ele quer o chão reto ali é leitura, falta confirmar.
- **Onde:** hortas em 46, 368 e 44, 336, acampamento da segunda mina, cartógrafo em 0, 298 e casa grande.
- **Defeitos do leitor:** `--mundo` com o caminho inteiro do save não acha o histórico e usa as fotos sem avisar; a medida "a pé do centro" parte do centro da vila, que no deserto é a fonte, e deu 0%.

## Aldeões e profissões

Perdido é ocioso, bloqueado e encalhado; o limite da Regra 51 é 15%. O jogo anterior foi na savana, então a comparação é só uma pista.

| Profissão | Trabalho | Andando | Perdido | Sem pedido | Perdido na 0.4.312 |
|---|---:|---:|---:|---:|---:|
| Mineiro | 55,9% | 24% | 20% | 0% | 4% |
| Construtor | 43,3% | 14% | 42% | 0% | 49% |
| Carpinteiro | 40,8% | 12% | 18% | 29% | 33% |
| Fazendeiro | 36,7% | 43% | 21% | 0% | 23% |
| Pedreiro | 30,9% | 4% | 64% | 1% | 8% |
| Zelador | 17,3% | 46% | 36% | 0% | 29% |
| Pastor | 12,9% | 29% | 17% | 40% | 23% |
| Fundidor | 12,4% | 5% | 43% | 40% | 19% |
| Lenhador | 11,5% | 27% | 62% | 0% | 33% |

Sem contar o tempo sem pedido, o perdido sobe para 71% no fundidor, 29% no pastor e 25% no carpinteiro.

Motivos principais: lenhador, 2.291 s esperando árvore, com 498 árvores sem caminho; pedreiro, o vaso de flor; fundidor, 2.990 s sem arenito e 1.517 s do alto-forno; construtor, arenito liso; mineiro, 1.609 s sem chegar.

**Para ficarem mais ativos:** pedreiro que larga o vaso onde não há argila e segue para outra peça; fundidor com areia e arenito reservados antes das lajes; lenhador que planta e usa o bosque perto da casa quando as árvores soltas não têm caminho.

## Veredito das versões 0.4.313 a 0.4.318

| Regra | Assunto | Veredito |
|---|---|---|
| 685, 689, 690 | Nivelar por lado de construção | funcionou: 160 lados, 126 em descanso no fim |
| 686 a 688 | Base, meio do vão e porta | parcial: só uma porta tapada, por outra causa; degrau de 2 aumentou |
| 691 | Cor dos dias no mapa | não observado no log |
| 692 | Mina vai primeiro ao fundo | confirmado: última descida, para y -50, às 19:03:37; muda com a nota 8 |
| 693 | Pedido na altura do minério | não conferido: entraram ferro e diamante, mas a altura de cada pedido e o revezamento não foram medidos |
| 694 | Margem natural | não se aplica ao deserto |
| 695 | Segundo lenhador | houve segunda contratação; o motivo não ficou provado |
| 696 | Cama do filho em toda a vila | confirmado: 22 camas dadas, 11 para 42 moradores |
| 697 | Sem ofício ajuda a nivelar | confirmado: 270 registros de turno, quase toda coluna escolhida foi mexida |
| 698, 699 | Água | resgates de 328 para 138, em bioma diferente; o vale do rio segue aberto |
| 700 | Casca da escada | funcionou onde a escada abriu: 108 blocos trocados nas duas minas |
| 701 | Quem mexeu em cada coluna | confirmado: 1.388 do jogador, 4.076 da vila, 705 dos dois |

## Blocos surgidos sem produção

Farinha de osso 8.272; fragmento de prismarinho 997; terra arada 780; plantação 768; aterro de lote 431; favo 228; bloco de grama 212; lã branca 155; linha 93; cana 90; cristal de prismarinho 80; pólvora 80; corantes 66; creme de magma 64; mudas 52; casco de shulker 44; arenito liso 18; cacto em vaso 18; água 17; estante 5.

## Placar

- **Confirmadas em jogo:** Regras 692, 696, 697 e 701.
- **Abertas com causa conhecida:** bunker no patamar errado; areia solta sobre a escada; contagem velha dos baús; folga das casas originais; itens raros no estoque; dois defeitos do leitor do terreno.
- **Abertas sem causa provada:** moradores no vale do rio; fazendeiro e mineiro presos; peso da laje na falta de arenito liso; degraus de 1 e 2 perto das construções.

## Próxima decisão

**O autor escolheu a C.**

- **A. Correção direta, uma versão, risco baixo.** 0.4.319, mina e porta: o primeiro nível com salões abre os quatro salões e o bunker antes de a escada seguir ao fundo; a areia solta acima da escada vira pedra da mina antes do corte; casa nova a 3 blocos das casas originais, com a frente da porta livre.
- **B. Corrigir a causa, duas versões, risco médio (recomendada).** A mais a 0.4.320, estoque: a contagem de todos os baús cabe em um minuto e um baú novo não a recomeça; a oficina confere o baú antes de repetir um pedido; o estoque guarda só o que as construções da vila usam e as peças de madeira, sem itens de mar, Nether e End.
- **C. Estrutural, quatro versões, risco alto.** B mais a 0.4.321, terreno: chão reto na faixa em volta das construções e menos retrabalho, com o leitor corrigido; e a 0.4.322, aldeões: pedreiro sem argila, fundidor sem areia, lenhador sem árvore e volta do vale do rio.

A nota 8 emenda a Regra 692 e a ADR-096 em qualquer opção.

## Causas confirmadas durante a correção (0.4.322)

- **Vale do rio:** quem nivela descia por causa de pedidos de corte numa vala atrás do chão que o autor nivelou à mão, 317 das 742 colunas pendentes (Regra 709). O morador sem cama não era resgatado porque o vale fica dentro da caixa da vila (Regra 711).
- **Vaso de flor:** a obra pedia o vaso e não pedia os três tijolos dele. Não era falta de argila no deserto (Regra 710).
- **Obra sem arenito liso:** as devoluções do fundidor vieram entre os tiques 117.600 e 232.800, quando quase não se fazia peça de estoque. O peso da laje, posto como hipótese, não se confirma. Ninguém buscava areia enquanto houvesse 2 pedregulhos para o britador (Regra 713).
- **Bosque do lenhador:** nasceram 5 das 17 árvores, e o lugar das cortadas não aceitava outra (Regra 712).
- **Sem causa encontrada:** o fazendeiro em 52, 95, 275, o mineiro em 158, 88, 319 e os 1.517 s do fundidor à espera do alto-forno.

## Próximo playtest

Mundo novo com a versão da opção escolhida. Conferir o bunker no primeiro nível com salões, a descida livre no deserto e se a contagem dos baús acompanha as oficinas.
