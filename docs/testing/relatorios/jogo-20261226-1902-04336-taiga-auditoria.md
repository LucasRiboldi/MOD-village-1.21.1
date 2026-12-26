# Auditoria do jogo da 0.4.336 (26-12, 19:02 a 19:32, taiga)

## Nota: 67 de 100

| Parte | Taiga 0.4.335 | Savana 0.4.335 (anterior) | Taiga 0.4.336 | Vale |
|---|---:|---:|---:|---:|
| Terreno | 19,0 | 19,7 | 19,2 | 23 |
| Aldeões | 12,2 | 15,6 | 17,6 | 27 |
| Vila | 10,0 | 12,0 | 11,0 | 14 |
| Peso no jogo | 8,8 | 8,3 | 9,1 | 10 |
| Blocos com origem | 0,0 | 2,2 | 0,5 | 4 |
| Mina | 0,0 | 8,0 | 8,0 | 8 |
| Notas do autor | 12,7 | 12,7 | 1,3 | 14 |
| **Nota** | **63** | **78** | **67** | 100 |

Contra a taiga, que é o mesmo bioma, a nota subiu 4. Contra o último jogo gravado, que foi na savana, caiu 11. Quase toda a queda
vem das notas do autor: cinco defeitos confirmados, três deles criados por versões nossas. **Sem as notas, a taiga foi de 50 para
66 em 86 pontos.**

Os cinco defeitos: paredão na borda da praça, buracos onde havia árvore, folhas nas casas, placa longe da parede e terra dentro da
casa. Os três criados por versão nossa: o paredão, os buracos e a placa.

### O que piorou

| Medida | Antes | Agora | Causa |
|---|---:|---:|---|
| Degrau maior que 2 perto das casas | 0,8% (taiga) e 0,3% (savana) | 1,3% | o plano nivela até a praça e deixa a praça alta (achado 1) |
| O mesmo, do começo ao fim deste jogo | 0,5% | 1,3% | a mesma |
| Defeitos nas notas | 1 | 5 | achados 1 a 5 |
| Lenhador perdido | 32% | 50% | sem pedido de tora e sem outra tarefa do ofício |
| Obras por dia | 2,26 (savana) | 1,93 | 812 s de jogo sem obra aberta (achado 7) |
| Blocos surgidos por aldeão e hora | 69 (savana) | 132,7 | farinha de osso: 6.576 |

### O que melhorou

| Medida | Taiga 0.4.335 | Taiga 0.4.336 |
|---|---:|---:|
| Tempo com a escada da mina parada | 49,4% | 0% |
| Mineiro perdido | 96% | 7% |
| Obras prontas por dia | 1,30 | 1,93 |
| Tempo perdido da vila | 40,8% | 20,5% |
| Ciclo da vila, 95% abaixo de | 103 ms | 81 ms |
| Paradas por aldeão e hora | 4,2 | 3,7 |

## Resumo para o jogador

- **A mina funcionou.** Desceu três níveis, até y=-31, com bunker em cada um. A casca foi posta em 19 cavernas. Nenhuma parada.
- **As fazendas grandes estão inteiras.** 192 de 192 canteiros arados em cada uma, sem mato.
- **Os paredões de 3 blocos das suas notas foram feitos pelo próprio nivelamento.** O morro da praça descia de 1 em 1 quando o mundo
  nasceu. O Zelador cavou o chão em volta até a altura das casas novas e deixou a praça onde estava.
- **Fora da praça e da mina, o terreno melhorou muito:** de 70 para 12 degraus de 2 ou mais perto das casas.
- **As folhas ficam porque o mod confunde a parede da casa com a rua.**
- **Lenhador, pedreiro e fundidor passaram a maior parte do dia sem o que fazer.**

## Fontes e cobertura

- **Versão carregada: 0.4.336.** A 0.4.337 foi instalada às 19:32, depois do jogo. As Regras 751 e 752 não foram testadas aqui.
- Um mundo novo, `Novo mundo`, vila `c63be03a`, 166 minutos de jogo (dia 10) em 30 de relógio. Sem erro do mod, sem queda e sem morte.
- Log inteiro, diários de ações, blocos e lotes, 173 fotos do terreno e o mundo salvo, conferido bloco a bloco.
- A causa do paredão foi reproduzida rodando `GradeSides` sobre o chão com que este mundo nasceu.

| Vila | Começo | Fim |
|---|---:|---:|
| Aldeões | 13 | 33 (17 com ofício) |
| Camas | 17 | 30 |
| Construções prontas | 3 | 19 |
| Construções ligadas a pé | | 19 de 19 |

## Notas do autor

| # | Hora e lugar | Nota | Veredito |
|---|---|---|---|
| 1 | 19:14:03, -328, 68, -11 | "expandir a area de perimetro das medições [...] no maximo 1 bloco de altura buscando a base da estrutura naquela direção" | **Pedido novo.** Hoje cada lado vai só até 16 blocos (Regra 685). Achado 6 |
| 2 | 19:16:02, -328, 68, -11 | "todos blocos acima da base de uma estrutura ate a proxima estrutura devem ser retirado" | **Pedido novo.** Hoje o corte tem limite (Regra 556). Achado 6 |
| 3 | 19:18:35, -322, 77, -10 | "estudo profundo para deixar tudo plano" | **Pedido novo.** Achado 6 |
| 4 a 6 | 19:19:48 a 19:20:16, -297, 68, 27; -301, 68, 34; -322, 69, 31 | "as alturas aqui de 3 ou mais blocos sao inaceitaveis" | **Confirmadas, uma causa só:** a borda da praça. Achado 1 |
| 7 a 9 | 19:21:23 a 19:21:36, -412, 64, 20; -406, 64, 18; -417, 64, 18 | "buracos devem ser tapados" | **Confirmadas.** Eram pés de árvore. O Zelador tapou cerca de um dia de jogo depois. Achado 2 |
| 10 | 19:21:45, -390, 64, 21 | "buracos devem ser tapado aqui" | **Confirmada.** Em -391, 21 o chão continua em 63, um abaixo do vizinho. Achado 2 |
| 11 a 17 | 19:22:14 a 19:22:59, sete lugares de -373, 24 a -347, 21 | "folhas tocando a estrutura" | **Confirmadas, uma causa só.** Achado 3 |
| 18 | 19:28:49, -292, 68, 21 | "placa deste estrutura esta voando" | **Confirmada.** Mais quatro iguais na vila. Achado 4 |
| 19 | 19:29:19, -292, 67, 25 | "terra dentro da estrutura especifica" | **Confirmada.** Achado 5 |
| 20 | 19:31:27, -254, 67, 16 | "verificar todos blocos criados automaticos, faltandes, bloqueados, travados e como corrigir" | **Respondida** na seção "Blocos criados, faltantes, bloqueados e travados" |

## Achados

1. 🔴 **P0. O nivelamento abre um paredão em volta da praça** (notas 4 a 6).
   - Perto das casas, degraus de 3 ou mais entre colunas vizinhas foram de 17 para 74: **46 na borda da praça, 22 na mina e 6 em
     outros lugares.** Todos os 74 estão no próprio alvo do plano. O Zelador fez o que o plano mandou.
   - **Como foi:** em z=24 o chão nasceu 70, 69, 68, 67, de um em um. No tique 41.431 o plano baixou x=-299 e -298 para 67, a altura
     da casa nova, e x=-300, dentro da praça, ficou em 70.
   - **Causa:** a caixa da praça (`taiga_meeting_point_1`) conta como peça protegida da vila, e não como rua
     (`GroundSmoothing.isGround`). `GradeGround` marca a coluna protegida como fora do plano e também como lugar onde não se anda.
     Para o plano ela é uma parede, igual à de uma casa, e não precisa de degrau do lado.
   - **Prova:** o mesmo cálculo, sobre o chão com que o mundo nasceu, dá 51 degraus de 3 ou mais com a praça como parede e **5** com a
     praça como chão pisado que ninguém mexe. Os 5 já existiam quando o mundo nasceu.
   - **Mina:** a folga de 8 blocos da boca não muda de altura, e o chão em volta foi nivelado. A parte da mina não foi reproduzida
     por cálculo.
2. 🟠 **P1. Buraco no lugar da árvore demora a ser tapado** (notas 7 a 10).
   - O plano aterrou em volta do tronco até 64 e o pé ficou em 63. A árvore saiu entre os tiques 93.420 e 117.419. O buraco só foi
     tapado entre 156.920 e 157.320, cerca de dois dias de jogo depois.
   - **Causa:** o lado pronto descansa três dias (Regra 690) e só reabre quando nasce construção perto (Regra 691). Tirar uma árvore
     não reabre o lado.
3. 🟠 **P1. Folha encostada na casa não sai** (notas 11 a 17).
   - Restam 71 folhas dentro ou coladas nas caixas de cinco casas da vila gerada, e 4 na casa grande da colônia, que podem ter nascido depois da última volta. **As 51 que encostam num bloco da casa estão todas dentro da
     caixa de uma peça de rua.** As outras 20 não tocam bloco nenhum da casa.
   - **Causa:** `StructureLeaves.touchesStructure` ignora o bloco que está na rua. A caixa da rua tem 15 blocos de altura e passa por
     cima das casas, então a parede da casa é lida como rua.
4. 🟡 **P2. Placa a meio bloco da parede** (nota 18).
   - Cinco de 20 placas estão assim. A tocha da entrada ocupa o lugar, e a placa é posta na frente dela (Regra 732), a 0,55 bloco da
     parede. O bloco logo acima está livre e tem parede atrás.
   - **Causa:** `HomeDisplays.findFacade` aceita o primeiro lugar acima da porta, mesmo com tocha.
5. 🟠 **P1. Terra dentro da casa** (nota 19).
   - `taiga_medium_house_1` tem o piso abaixo da rua. O preparo do lote enche tudo até a base. A planta diz que ali é ar, mas o leitor
     da planta joga o ar fora, e ninguém cava. Sobraram relva e terra no quarto, e o autor tirou à mão.
   - A casa foi dada como pronta com 275 de 277 peças.
   - **Correção de 26-12:** a causa acima está incompleta. A porta desta casa fica abaixo do encaixe da rua, e a vila a assentava pela
     porta, dois blocos alta demais. É a única planta do jogo assim. Corrigida na 0.4.338 (Regra 758).
6. 🔵 **Pedido novo. A vila inteira plana entre as estruturas** (notas 1 a 3).
   - Hoje cada lado de cada construção é nivelado até 16 blocos, com limite de corte. O pedido é ir até a próxima estrutura, tirar o que
     estiver acima da base e ligar alturas diferentes por escadaria. É mudança de regra e pede ADR nova.
7. 🟠 **P1. 812 segundos de jogo sem obra** (19:22:53 a 19:25:02).
   - A busca de lote parou por limite de tempo antes de responder, várias vezes seguidas, com faltando camas para os moradores.
   - **Correção de 26-12:** a causa acima está errada. A busca responde em 100 a 400 tiques. A roça recusada por ficar longe do
     fazendeiro voltou à frente da casa duas vezes seguidas, e o lote achado às 19:23:15 esperou o lenhador cortar cinco troncos até a
     manhã seguinte. No jogo todo, oito lotes esperaram 23,7 mil tiques pelo lenhador, 12% do tempo. Vai para a 0.4.339.
8. 🟠 **P1. Três ofícios sem o que fazer.** Fundidor sem pedido em 75% do expediente, pedreiro em 66% e carpinteiro em 42%. O
   lenhador ficou 50% parado: o estoque de tora já passava da reserva, e não há outra tarefa do ofício.
9. 🟡 **P2. A vila pede bloco que não é do bioma.** Tábua de carvalho parou o construtor por 342 s, e muro de arenito travou o pedreiro
   em três ciclos. Nenhum dos dois é da taiga.
   - **Correção de 26-12:** a parte da tábua está errada. `BUILD:OAK_PLANKS` é o nome fixo da tarefa de obra no relatório, e os 342 s são a
     espera por qualquer peça da planta. O muro de arenito travava porque a bancada pedia seis arenitos e a oficina fazia um por vez.
     Corrigido na 0.4.339 (Regra 762).
10. 🟡 **P2. Pastor.** 7 de 20 tarefas fechadas. Oito foram largadas sem progresso e quatro sem ovelha com lã. Ele passou 921 s
    buscando e guiando o rebanho.
11. 🟡 **P2. Zelador anda 78% do expediente.** 29 trechos de caminho sem acesso.
12. 🟡 **P2. 16 dos 33 aldeões sem ofício**, e um fazendeiro 2.192 s sem cama.
13. ⚪ **P3. Baú do lenhador cheio:** 58 vezes a tora foi para o chão.

## Trabalho das profissões

Parte do expediente: trabalho / andando / perdido / sem pedido. Perdido é ócio, bloqueio e falha.

| Profissão | Taiga 0.4.335 (sem a última) | Taiga 0.4.336 | Avaliação |
|---|---:|---:|---|
| Mineiro | 3 / 1 / 96% | 67 / 26 / 7 / 0% | 🟢 a maior melhora |
| Fazendeiro | 85 / 14 / 1% | 85 / 8 / 7 / 0% | 🟢 bom |
| Construtor | 28 / 28 / 44% | 50 / 14 / 36 / 0% | 🟡 melhorou, ainda espera material e lote |
| Carpinteiro | 41 / 14 / 39% | 23 / 19 / 16 / 42% | 🟡 faz tudo o que pedem, falta pedido |
| Pedreiro | 27 / 12 / 30% | 23 / 4 / 8 / 66% | 🟡 faz tudo o que pedem, falta pedido |
| Fundidor | 21 / 17 / 62% | 11 / 6 / 8 / 75% | 🟡 não trava mais, falta pedido |
| Pastor | 15 / 67 / 17% | 13 / 54 / 19 / 14% | 🟠 anda muito e larga tarefas |
| Zelador | 8 / 85 / 7% | 11 / 78 / 11 / 0% | 🟠 quase só anda |
| Lenhador | 17 / 52 / 32% | 14 / 36 / 50 / 0% | 🔴 metade do dia parado |

### O que cada ofício produziu em 166 minutos

| Profissão | Produção |
|---|---|
| Construtor (1) | 2.210 blocos postos, 18 de 21 pedidos |
| Carpinteiro (3) | 250 de 250 pedidos |
| Fazendeiro (3) | 2.991 colheitas e 6.616 farinhas de osso |
| Zelador (2) | 621 caminhos e 113 nivelamentos |
| Lenhador (1) | 9 de 10 pedidos |
| Pedreiro (2) | 228 de 228 pedidos |
| Mineiro (3) | 6.812 pedras (a taiga anterior deu 185) |
| Pastor (1) | 94 tosquias, 7 de 20 pedidos |
| Fundidor (1) | 108 de 111 pedidos |

### Para ficarem mais ativos

1. **Lenhador:** sem pedido, tirar folha das casas e plantar muda.
2. **Pedreiro e fundidor:** adiantar as peças da próxima obra enquanto não há pedido.
3. **Zelador e pastor:** juntar trabalhos vizinhos numa saída só, e largar cedo o trecho sem acesso.
4. **Sem ofício:** abrir uma segunda vaga de construtor. Há um para 33 moradores, e faltam camas.
5. **Construtor:** começar a busca do próximo lote antes de a obra atual acabar.

## Terreno

Medido por `scripts/terrain_evolution.py` na vila toda e, na segunda tabela, só no chão que existe nas duas fotos.

| Até 16 blocos das construções, nas quatro direções | Começo | Fim |
|---|---:|---:|
| Desnível de 2 | 115 (1,2%) | 68 (0,6%) |
| Desnível maior que 2 | 51 (0,5%) | 134 (1,2%) |
| Chão a que se chega a pé | 99,9% | 99,8% |

| Pares de colunas vizinhas, mesma área nas duas fotos | Começo | Fim |
|---|---:|---:|
| Degrau de 2 ou mais, tudo | 88 | 104 |
| Degrau de 2 ou mais, fora da praça e da mina | 70 | 12 |
| Degrau de 3 ou mais, tudo | 17 | 74 |

## Blocos criados, faltantes, bloqueados e travados (nota 20)

### Criados sem produção

| Bloco | Quantidade | Regra | Como corrigir |
|---|---:|---|---|
| Farinha de osso da roça | 6.576 | 310 | composteira com a sobra de semente e trigo, e osso como segunda fonte |
| Terra arada, lavoura e relva do nivelamento | 894 | 69 | o fazendeiro ara e semeia o que o nivelamento mexeu |
| Aterro do lote da obra | 335 | 90 | tirar do estoque de terra que o corte do próprio nivelamento dá |
| Lã branca por espera longa | 122 | 128 | o pastor fechar as tarefas de tosquia (achado 10) |
| Corantes | 87 | 41 e 272 | já saem de flor quando há flor por perto |
| Farinha de osso do bosque | 32 | 354 | a mesma composteira |
| Animais da fundação | 24 | 102 | aceito: só no começo da vila |
| Composteira e baú | 2 | 51 e 96 | aceito: peça que faltava ao trabalhador |

### Faltantes, bloqueados e travados

| Bloco | O que aconteceu | Como corrigir |
|---|---|---|
| Tábua de carvalho | construtor parado 342 s | pedir a madeira do bioma quando a planta aceita qualquer uma |
| Muro de arenito | pedreiro preso em três ciclos | não pedir peça sem cru no bioma |
| Alto-forno | fundidor 263 s sem insumo | pedir ferro e pedra lisa antes de abrir o pedido |
| Laje de pedregulho | pedreiro esperando cru | reservar pedregulho para a laje da obra aberta |
| Areia da superfície | 13 buscas, nenhuma achada: não existe no raio | ir direto à areia moída pelo pedreiro, que fez 584 |
| Baú | um pedido não coube | é o baú cheio do achado 13 |

## Veredito das Regras 748 a 752

| Regra | Assunto | Veredito |
|---|---|---|
| 748 | Casca da mina na caverna | **confirmada:** 19 cavernas, 10 delas na escada, nenhuma parada |
| 749 | Canteiro arado sem mato | **confirmada:** 384 de 384 colunas aradas e plantadas |
| 750 | Chão da vila só nos 5 blocos de cima da mina | sem problema visto; sem prova separada |
| 751 e 752 | Guarda única e segunda mina | **não jogadas:** são da 0.4.337 |

## Placar

- **Resolvidos e confirmados em jogo (3):** mina parada na caverna, casca da mina, mato na fazenda grande.
- **Candidatos, esperam jogo (1):** a 0.4.337.
- **Abertos com causa conhecida (5):** achados 1 a 5. No achado 1, falta reproduzir a parte da mina.
- **Pedido novo (1):** achado 6.
- **Abertos sem causa fechada (7):** achados 7 a 13.

## Próxima decisão

- **A. Direta, uma versão (0.4.338), risco baixo.** Só os cinco defeitos: praça como chão pisado, árvore tirada reabre o lado, folha
  da casa sob a rua sai, placa no lugar livre e quarto enterrado sem terra. Não toca o tempo dos ofícios nem o pedido das notas 1 a 3.
- **B. Causa e verificação, duas versões, risco médio.** 0.4.338: a opção A, mais uma conferência do plano que recusa degrau de 3 que
  ele mesmo criaria, na praça, na mina e onde for. 0.4.339: bloco do bioma certo, busca de lote que continua de onde parou, e tarefa
  própria para lenhador, pedreiro e fundidor sem pedido.
- **C. Estrutural, três versões, risco médio a alto (recomendada).** A opção B, e a 0.4.340 com o pedido das notas 1 a 3: um plano só
  para a vila, plano de uma estrutura até a próxima, com escadaria entre alturas diferentes. Pede ADR-106. A recomendação vem de o
  nivelamento já ter recebido correção em quase todos os jogos, sempre por um pedaço, e de o autor ter pedido o estudo completo.

Modelo para as três: Opus, esforço alto.

## O que ver no próximo jogo

- Volta da praça descendo de 1 em 1 até as casas.
- Nenhum buraco onde havia árvore depois de um dia de jogo.
- Casas da vila sem folha encostada e placas rentes à parede.
- Casa com piso abaixo da rua sem terra no quarto.
- Na 0.4.337: casca da mina e, se a escada parar, a segunda mina.
