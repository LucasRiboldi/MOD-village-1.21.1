# Auditoria dos jogos da 0.4.355 (31-12, deserto 08:14 a 08:51 e taiga 08:59 a 10:06)

## Nota: deserto 69, taiga 73 (régua 4)

| Parte | Taiga 0.4.347 | Deserto 0.4.355 | Taiga 0.4.355 | Vale |
|---|---:|---:|---:|---:|
| Terreno | 18,9 | 16,2 | 18,7 | 23 |
| Aldeões | 13,4 | 12,7 | 14,0 | 27 |
| Vila | 13,6 | 10,9 | 12,3 | 14 |
| Peso no jogo | 5,5 | 9,6 | 7,3 | 10 |
| Blocos com origem | 2,6 | 2,0 | 1,6 | 4 |
| Mina | 8,0 | 8,0 | 7,8 | 8 |
| Notas do autor | 4,0 | 10,0 | 11,3 | 14 |
| **Nota** | **66** | **69** | **73** | 100 |

O jogo imediatamente anterior é a taiga da 0.4.347. A taiga sobe 7 no mesmo bioma. O deserto sobe 3 contra ela e 10 contra o último
deserto (59, na 0.4.343, em outra régua e com 846 minutos de jogo).

Os defeitos contados são três no deserto (achados 1, 4 e 6) e dois na taiga (achados 3 e 5). Pedido novo não conta.

### O que piorou

| Medida | Antes | Deserto | Taiga | Causa |
|---|---:|---:|---:|---|
| Chão a que se chega a pé | 96,5% | 93,4% | 88,4% | os dois mundos já nasceram assim (93,3% e 88,3%) |
| Tempo perdido | 24,6% | 29,1% | 21,9% | arenito e lã no deserto (achados 1 e 2) |
| Ofícios acima de 15% de tempo perdido | 55,6% | 88,9% | 77,8% | os mesmos |
| Obras prontas por dia | 2,83 | 1,94 | 2,53 | obra parada por arenito liso no deserto; na taiga, sem causa localizada |
| Camas para cada 100 aldeões | 107,7 | 89,7 | 90,3 | nascem mais aldeões do que camas (achado 8) |
| Blocos surgidos por aldeão e hora | 53,2 | 76,8 | 90,4 | farinha de osso: 3.136 e 2.256 |
| Degrau maior que 2 perto das casas | 0,9% | 1,3% | 0,5% | só no deserto |
| Degrau de 2 perto das casas | 0,6% | 0,9% | 0,3% | só no deserto |
| Escada da mina parada | 0% | 0% | 0,5% | só na taiga |

### O que melhorou

Tempo andando (40,8% para 35,5% e 34,8%), paradas por aldeão e hora (9,47 para 5,5 e 6,84), ciclo da vila (102 ms para 32 e 62 ms) e
nenhum defeito criado por versão nossa.

### Meta de 30% de tempo perdido

| | Dentro | Fora |
|---|---|---|
| Deserto | Carpinteiro, Fazendeiro, Zelador, Lenhador | Construtor 31, Pedreiro 32, Mineiro 32, Fundidor 39, Pastor 60 |
| Taiga | os outros sete | Zelador 32 e Pastor 30 (Lenhador no limite, 30,0) |

## Fontes e cobertura

- Deserto: vila `21a536c8`, centro 49, 73, −163, 10 dias, de 11 a 39 aldeões. Taiga: vila `f14f956b`, centro −336, 64, 279, 8 dias, de 13
  a 31 aldeões. Versão carregada nos dois: 0.4.355.
- Logs, ações, blocos, lotes, comida, fotos do terreno, cópia dos dois mundos e perfis do Spark `XTOTn5je0z` e `iNnU5Om2cb`.
- Sem crash. As exceções do log são de pacotes de recursos. Não houve imagem anexa.

## Notas do autor

| Lugar | Nota | Classe | Achado |
|---|---|---|---|
| Deserto 90, 85, −119 | árvore cresceu dentro da obra | defeito confirmado | 4 |
| Deserto 76, 74, −137 | organizar os itens do armazém por tipo | pedido novo | 10 |
| Deserto 123, 5, −227 | faltam tochas na mina | defeito confirmado | 6 |
| Deserto 112, 5, −211 | um mineiro na escadaria e os outros um em cada andar | pedido novo | 9 |
| Deserto 69, 87, −175 | proporção de currais e fazendas por habitante | pedido de cálculo | 8 |
| Deserto 51, 86, −164 | velocidade de crescimento da população | pedido de cálculo | 8 |
| Deserto 63, 89, −123 | o que mais sobra e o que mais falta | pergunta | "Sobra e falta" |
| Deserto 22, 85, −185 | fundidores andando longe | defeito confirmado, parte do arenito | 1 |
| Taiga −394, 69, 263 | ociosos colhem baga, mel, melancia e abóbora | pedido novo, muda regra | 11 |
| Taiga −371, 73, 257 | raposas e lobos que matam o rebanho | pergunta | 7 |
| Taiga −348, 68, 286 e −300, 65, 270 | casa um bloco acima, com grama embaixo | defeito confirmado | 3 |
| Taiga −302, 64, 270 | casa pequena só com cama | pedido novo | 12 |
| Taiga −353, 67, 288 | telhado nas casas das profissões | pedido novo | 12 |
| Taiga −353, 67, 288 | placa só com quem tem cama na casa | defeito confirmado | 5 |
| Taiga −307, 73, 279 | armazém sem placa e com telhado próprio | pedido novo | 10 |
| Taiga −391, 34, 255 | bunker em cada patamar | retirada pelo autor | |
| Taiga −374, 84, 272 | vila grande e jogo longo pesam | defeito medido | 2b |

## Tempo por ofício (% do expediente)

| Ofício | Deserto: trabalho / andando / ocioso / bloqueado | Taiga: trabalho / andando / ocioso / bloqueado |
|---|---|---|
| Construtor | 56 / 12,5 / 31 / 0 | 73 / 11 / 16 / 0 |
| Carpinteiro | 38 / 19 / 9 / 5 (30 sem demanda) | 34 / 30 / 9 / 0 (26 sem demanda) |
| Fazendeiro | 39 / 48 / 12 / 0 | 44 / 39 / 15 / 0 |
| Zelador | 27 / 48 / 24 / 0 | 24 / 44 / 32 / 0 |
| Lenhador | 13 / 69 / 18 / 0 | 24 / 46 / 30 / 0 |
| Pedreiro | 54 / 8 / 7 / 21 | 45 / 12 / 5 / 6 (32 sem demanda) |
| Mineiro | 43 / 25 / 32 / 0 | 63 / 25 / 11,5 / 0 |
| Pastor | 6 / 34 / 24 / 35 | 14 / 56 / 24 / 5 |
| Fundidor | 42 / 15 / 9 / 27 | 42 / 12 / 8 / 8 |

Recusas mais frequentes (`action_report.py`): Fundidor sem arenito, 85; Fundidor sem cru livre, 54; Zelador com caminho inalcançável, 36 e
14; Pastor sem ovelha com lã, 33; Lenhador que não chega mais perto, 16; Fazendeiro que não alcança a lavoura, 9 e 11.

## Achados

### 1. 🔴 A obra do deserto espera arenito e os Mineiros não são chamados

Nos dias 7 a 9 a vila pedia 146 arenitos lisos e a obra estava parada. O arenito cru zerou: entraram 1.564, saíram 1.564.

- `FurnaceFeed.askTheMason` pede oito arenitos por vez ao Pedreiro, que mói pedra em areia, quatro areias por arenito. Como ele responde
  que consegue, nenhum outro caminho é tentado.
- **Corrigido em 31-12, ao implementar:** o pedido de arenito cru existia. Ele ficava na fila porque cada Mineiro segurava um pedido de 16
  ferros por até três dias, e o pedido na fila não crescia com a falta. Quando um Mineiro ficou livre, entregou 64 em 25 a 35 segundos.
- Os Fundidores pegaram e largaram o mesmo pedido 139 vezes e ficaram 1.773 s bloqueados. Os Mineiros ficaram até 484 s seguidos sem pedido.
- É a parte principal da nota "fundidores andando longe". Eles buscavam de quatro em quatro areias em −11, 64, −136, a uns 60 blocos do centro.
  O lugar está dentro da caixa da vila, que cresceu até x −9, e a busca ainda aceita 40 blocos além dela (`ClayNearby.SEARCH_MARGIN`).

### 2. 🔴 O Pastor procura lã com 195 lãs guardadas

A reserva de lã branca é 48. O baú tinha 195 no deserto e 184 na taiga. Mesmo assim o pedido era de 79.

`StandingWork.widen` define a meta como "o que já existe mais o que cabe no baú do pastor". A meta sobe junto com o estoque e nunca acaba.
Com quatro a seis ovelhas, quase sempre tosquiadas, ele fica 2.295 s bloqueado e devolve a tarefa 33 vezes. Não falta lã: sobra pedido.

### 2b. 🔴 O registro do terreno é o que mais pesa no mod

| | Deserto | Taiga |
|---|---:|---:|
| Tique médio | 8,1 ms | 7,6 ms |
| Maior pico | 313 ms | 1.914 ms |
| Mod inteiro | 2,00 ms por tique | 1,57 ms por tique |
| `TerrainChronicle` | 0,75 ms | 0,55 ms |
| `StrandedEscape` | 0,25 ms, pico de 627 ms | 0,17 ms, pico de 146 ms |
| `RoadGraphRefresh` | 0,19 ms | 0,12 ms |

O `TerrainChronicle` só mede: não ajuda a vila. Ele relê a caixa inteira duas vezes, 64 colunas por tique, e recomeça dez segundos depois.
Na vila do deserto são 33.000 colunas, uns 1.030 tiques de leitura para 200 de descanso: 84% do tempo relendo chão já lido. O custo por
tique é fixo; o que cresce com a vila é a volta, e ele passa a nunca parar.

O maior pico de fase do mod é o `ColonyCycle`, 521 ms no deserto e 1.046 ms na taiga, os dois na abertura do mundo.

### 3. 🔴 As casas pequenas nascem um bloco afundadas

Confirmado no mundo salvo: `taiga_small_house_3` em −350, 67, 284 e `taiga_small_house_2` em −304, 63, 266 e −311, 63, 276. O piso está na
mesma altura da grama em volta, e a escada da porta ficou enterrada no nível da rua.

`StreetLayer.of` põe a rua uma camada abaixo da porta. Nesses moldes essa camada já é o piso, com escada de entrada, muro e samambaia em
cima do chão: a rua está uma camada mais abaixo. O sinal está no molde: encaixe da entrada na camada 0, virando escada. Vale para
`taiga_small_house_2`, `3` e `5` e `plains_small_house_1`, `2`, `3`, `4` e `7`. A regra atual vem do pedido de 26-09 ("o chão e a porta na
altura da rua"); a nota de hoje a emenda para as casas que trazem o próprio degrau.

### 4. 🔴 A muda volta perto demais da próxima obra

`TreeReplanting` só recusa a muda a três blocos de construção já pronta. A copa da acácia e do carvalho grande passa disso, e o lote da
próxima obra não conta. A muda de 82, 73, −125 foi replantada às 08:21 e o Construtor teve de arrancá-la da obra às 08:33 e às 08:34. Outra
foi replantada em 82, 73, −111 às 08:42, a cinco blocos da casa do Lenhador. Cada plantio usa uma distância: 3, 4, 6 e 8 blocos.

Não achei no log qual árvore entrou na construção de 90, 85, −119.

### 5. 🔴 A placa mostra quem não tem mais cama na casa

Na taiga, "Bia" e "Mineiro" aparecem na casa de −346, 70, 285, que tem uma cama ocupada, em −348, 68, 288. A casa do Mineiro, também de uma
cama, mostra "Joana" e "Mineiro". No deserto acontece em 48, 75, −216.

O Mineiro passa a dormir no bunker da mina. `HomeDisplays.reconcile` não acha construção em volta dessa cama e pula o aldeão sem dizer que
ele saiu. A placa entende que ele só está longe e guarda o nome. A cama de cima já é de outro.

### 6. 🟡 Faltam tochas na mina

`VC_MINE_SHAPE` registra 4 de 5 e 3 de 5 em galerias já abertas. A tocha só entra se a rocha de trás estiver inteira. Quando um minério ou
outra galeria abriu essa parede, o lugar fica sem tocha e não há segunda opção. Provável pelo código; não vi cada lugar.

No salão da nota as quatro tochas existem, com a mais longe a uns cinco blocos. O escuro fica no fim das galerias, em 125..127, 5,
−250..−243, e no andar de y 29.

### 7. 🔵 Quem mata o rebanho dentro do curral é o Pastor

As 15 mortes do deserto e as cinco da taiga dentro do curral são abate do próprio Pastor (`genericKill`, com a carne recolhida). Nenhuma foi
de raposa ou lobo. A vila guarda quatro adultos de cada espécie e abate o que passa.

Fora do curral o mod não registra a causa da morte. Na taiga as galinhas foram de 5 para 1 enquanto as raposas foram de 0 para 6. É um
indício forte contra as raposas, sem prova. Existe só um curral por vila até a vigésima construção.

### 8. 🔵 População, currais e roças em números

| | Deserto | Taiga |
|---|---:|---:|
| Aldeões | 11 → 39 em 8,1 dias | 13 → 31 em 5,6 dias |
| Aldeões novos por dia | 3,5 | 3,2 |
| Camas novas por dia | 1,4 | 2,7 |
| Sem ofício no fim | 18 de 39 | 13 de 31 |
| Currais grandes / plantações grandes | 1 / 2 | 1 / 2 |
| Pães feitos / comidos | 361 / 97 | 229 / 5 |
| Comida por adulto (12 bastam) | 14 | 33 |

A vila cresce mais depressa do que constrói. Os nascimentos vêm em levas de cinco ou seis, porque quem está feliz tem a espera cortada
pela metade. A comida sobra: a roça está no tamanho certo ou acima. O que falta é curral. Hoje a conta é por construções (um curral a cada 20
e uma plantação a cada 10), e não por habitantes.

Proposta de conta: uma plantação grande a cada 20 habitantes, um curral grande a cada 20 habitantes, e nascimento só com cama livre, no
máximo dois por dia.

### 9. 🔵 Mineiros por andar

No dia 6 os quatro Mineiros do deserto cavaram quase só o andar de y 0 a 7. Na taiga já se separaram: um em y 32, um em y 8 e um em y −16.
Cada um tem uma galeria só dele, e não um andar só dele.

### 10. 🔵 Armazém

`StorageShelves` empilha baús e põe no quadro o item que cada um mais guarda. Nada separa por tipo: há baú de botão de carvalho ao lado de
vidro amarelo e de muda de acácia. O armazém do mod não recebe placa de morador. Na taiga nenhum armazém foi construído. O lugar da nota,
−307, 73, 279, é uma casa pequena com o quadro do Pedreiro no baú. A placa que incomodou é a dessa casa.

### 11. 🔵 Colheita do mato

Só o Fazendeiro colhe (Regra 662): 61 bagas e 11 abóboras na taiga. Liberar para quem está sem tarefa muda a regra "cada profissão só faz a
sua atividade".

### 12. 🔵 Móveis e telhado

As casas pequenas do jogo original trazem só a cama e, em algumas, um baú ou uma bancada. A colônia copia o molde. As casas de ofício têm
5×5×5 com teto de laje reta.

### 13. 🟡 Outros

- Taiga: há 254 colunas de degrau maior que 2 em −382, 68, 245, a três blocos da casa do Mineiro.
- Um aldeão ficou 1.592 s sem cama na taiga, e um Fazendeiro 91 s encalhado em 73, 76, −211 no deserto.
- `VC_KEEPER_PICK` tem 4.199 e 3.351 linhas de log.

## Sobra e falta

| | Deserto | Taiga |
|---|---|---|
| Sobra | tora de carvalho 628, granito 398, pedra 256, cobre cru 225 (nenhum usado), trigo 209, lã 195, vidros de 16 cores | tora de abeto, pedregulho, colheita 756, sementes, lã 184 |
| Falta | arenito 0, arenito liso, areia, argila | areia, bambu, grama |
| Cozinha sem | cacau, cogumelo, leite, cana, ouro | os mesmos |

Para equilibrar: parar de pedir lã acima da reserva, trocar o Pedreiro pelo Mineiro no arenito e não juntar peça decorativa sem obra que use.

**Surgiram sozinhos.** Deserto: farinha de osso 3.136, terra arada 396, plantas 384, grama 212, argila 126, arenito liso 71. Taiga: farinha de
osso 2.256, terra arada 396, plantas 384. Nos dois: poucos corantes, ouro, leite, cacau, cogumelo e cana.

## Placar

- **Confirmados com causa:** 1, 2, 2b, 3, 5. **Causa provável:** 4, 6. **Pedidos do autor sem fazer:** 7 a 12. **Em aberto:** 13.
- **Na 0.4.356 (Regras 821 a 827), candidatas até o próximo jogo:** 1, 2, 3, 4, 5 e 6, mais a moagem de granito e pedra pedida pelo autor.
  Abertos: 2b (peso, 0.4.357) e 7 a 13.
