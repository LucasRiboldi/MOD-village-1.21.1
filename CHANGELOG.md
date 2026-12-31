# Changelog

Mudanças que chegam ao JAR ou à forma de verificar o mod. O formato segue o
[Keep a Changelog](https://keepachangelog.com/pt-BR/1.1.0/).

Até 03-10 a versão ficou em **0.3.0 alpha**, republicada a cada entrega. Desde
então cada JAR ganha número próprio. As entradas de 0.3.1 a 0.3.23 foram
reconstruídas em 11-10 (AUD-14), e as de 0.3.51 a 0.3.85 em 27-10, a partir do
commit que trocou a versão, citado em cada título; o SHA-256 de cada JAR
publicado está no histórico do `STATE.md`
(`docs/archive/technical/Historico-2026-10.md`, `scripts/release_manifest.py`). O histórico anterior a
2026-09-24 está em [`docs/archive/technical/Development-Log.md`](docs/archive/technical/Development-Log.md)
e [`docs/archive/technical/Historico-2026-09.md`](docs/archive/technical/Historico-2026-09.md).

## Não publicado — verificação

- O PIT roda só com o compilador C1 (`-XX:TieredStopAtLevel=1`, `build.gradle`): com o agente de cobertura, o C2 do Java 21.0.12 quebrava a JVM ao compilar `RoadSquares.inASquare`, `VillagePathPlanner.section` e, desde a 0.4.256, `RoadSimplify.inFullSquare`, e a rodada de mutações caía antes de mutar. Sai a lista `config/pitest/compile-commands.txt`. Rodada completa local: 483 s com o C1, 496 s com o C2 e a lista, 4.961 de 5.810 mutantes mortos nas duas.
- O appender de captura do `LumberjackGameTest` (guarda de travamento) criava uma configuração do logger do mod sem repasse ao logger raiz, e todo o log do mod sumia no resto da bateria. Agora repassa e é desfeita no fim. A análise do Sentinela acusa `LOG_SILENCED` quando o log do mod emudece mais de 30 s antes do fim dos GameTests.
- `Arena.holdWorkTime` segura o expediente até o fim do teste e registra cada reposição em `VC_TEST_CLOCK_RESET` (teste e hora achada). Usada em 33 GameTests longos que acertavam a hora só no início e nos 3 que a repunham à mão.

## [0.4.359] — candidata de 2026-12-31

- **Carvão para a tocha.** A oficina que só tem o carvão guardado pede carvão vegetal ao Fundidor; na quarta tentativa sem conseguir, ele surge e fica
  registrado (Regra 839).
- **Tocha da obra.** O pedido volta a andar com o carvão guardado, como a Regra 624 manda.

## [0.4.358] — candidata de 2026-12-31

- **População.** Filho só com cama sobrando para todos, e até dois por dia (Regra 832). Um curral grande e uma plantação grande para cada 20 moradores (Regra 833).
- **Armazém.** Um tipo de item por baú (Regra 834) e telhado próprio no armazém pequeno (Regra 835).
- **Mina.** Um Mineiro na escadaria e cada um dos outros em um andar (Regra 837).
- **Defesa.** O golem da vila ataca raposa, lobo e urso (Regra 831), e o log diz quem matou o rebanho solto (Regra 836).
- **Mato.** Uma ronda por semana colhe baga, mel, melancia e abóbora mesmo com a roça cheia (Regra 838).
- Decisões na ADR-115.

## [0.4.357] — candidata de 2026-12-31

- **Peso do mod.** O registro do terreno e a procura de tronco sem copa releem só as colunas trocadas (Regra 828); o Fazendeiro sem nada a colher espera um segundo (Regra 829); a conta de baús, a lista das minas e a forma da escada são feitas uma vez por procura (Regra 830). Na simulação do deserto o peso caiu de 1,42 para 0,58 ms por tique (ADR-114).
- `scripts/biome_sim.py --terrain` liga o registro do terreno na simulação.

## [0.4.356] — candidata de 2026-12-31

- **Arenito da obra.** O pedido de arenito passa à frente do ferro, e um Mineiro por vez larga o ferro para atendê-lo (Regra 821).
- **Lã.** O Pastor para de tosquiar quando a vila tem 64 lãs brancas guardadas (Regra 822).
- **Moagem.** O Pedreiro faz arenito, areia e argila com granito e pedra (Regra 823).
- **Casas, placas, mudas e tochas.** A casa com degrau próprio não nasce mais afundada (Regra 824); quem dorme fora sai da placa (Regra 825); a muda guarda distância de casa e obra (Regra 826); a tocha da mina muda de parede quando a dela é aberta (Regra 827).

## [0.4.355] — candidata de 2026-12-30

- **Meta de tempo perdido.** Cada ofício pode perder até 30% do expediente agora e até 20% na versão 1.0; antes o limite era 15%. O `/vc log` e os relatórios marcam quem passa de 30%, e o `time_ledger.py` avisa também quem fica entre 20% e 30%. Os aldeões trabalham igual.

## [0.4.354] — candidata de 2026-12-30

- **Mineiro no bunker.** Quem dorme no bunker e trabalha mais fundo sai pela porta ao acordar, em vez de voltar à beira da cama (Regra 820).

## [0.4.353] — candidata de 2026-12-30

- **Baús do jogador.** A vila não mexe mais no baú que você pôs. Para emprestá-lo, encoste nele uma placa com a palavra "vila" (Regra 809).
- **Aldeões do jogador.** A vila não adota o aldeão com nome, o que já fez troca com você nem o preso num cercado seu (Regra 810).
- **Mundo salvo.** Os arquivos da vila ganham cópia de segurança ao abrir o mundo, e o estragado volta dela (Regra 812). As tochas são lidas sem risco pela geração de terreno (Regra 811).
- **Deserto.** O Mineiro esgota o trecho de areia em que está, em vez de dar a volta na vila a cada camada (Regra 813).
- **Construtor.** Não perde mais a tarefa no meio da obra, e o material que falta sai da vez de uma só vez (Regras 814 e 815).
- **Fundidor.** Desiste da areia de que não se aproxima e trabalha na forja também nas peças da reserva (Regras 816 e 817).
- **Fazendeiro e Lenhador.** O mato longe da roça espera uma ronda por dia (Regra 818). O Lenhador deixa a árvore sem acesso e segue com o mesmo pedido (Regra 819).

## [0.4.352] — candidata de 2026-12-30

- **Pastor.** O caminho não passa mais embaixo de uma viga onde o tapete ergue a cabeça até ela (Regra 805): ele ficava preso na casa do pastor da taiga. E ele não tenta mais ir à ovelha que subiu num telhado, aonde não se chega a pé (Regra 806).
- **Obra.** A obra seguinte abre no lote que o Lenhador já limpou durante a anterior (Regra 807, ADR-113).
- **Todos os moradores.** Perguntar "há caminho até lá?" não mexe mais no caminho de quem anda, e a proteção que existia no expediente vale também na folga e à noite (Regras 804 e 808, ADR-113).

## [0.4.351] — candidata de 2026-12-29

- **Altura das casas.** O nascimento do mundo e o nivelamento usam a mesma conta, lida do molde da casa (Regra 797, ADR-112).
- **Estoque.** O baú que um trabalhador deixou cheio ao lado de uma cama volta a contar (Regra 798), e a vila guarda quatro de cada peça de oficina, em vez de 48 (Regra 799).
- **Pastor.** Traz para o curral a ovelha solta que acabou de tosquiar (Regra 800).
- **Lenhador.** Sem pedido, poda a folha baixa em cima da rua (Regra 801).
- **Zelador.** Não fica parado esperando pela rua que outro vai calçar (Regra 802).
- **Pedreira do deserto.** Continua onde parou quando a vila cresce (Regra 803).

## [0.4.350] — candidata de 2026-12-29

- **Todos os ofícios.** Uma pergunta "há caminho até lá?" não muda mais para onde o trabalhador anda: ele dava meia-volta quando uma porta abria ou um bloco mudava perto (Regra 804).
- **Plantações da vila.** O nivelamento trata a plantação como construção, na altura do chão dela, e o paredão em volta some (Regra 794).
- **Frente da porta.** Abóbora, feno, alçapão, fogueira e vaso não contam como chão da entrada, e a altura medida em cima de um objeto é refeita quando ele sai (Regra 795).
- **Enfeite de alçapão da taiga.** É desmontado e o chão dele é nivelado; o do jogador fica (Regra 796).

## [0.4.349] — candidata de 2026-12-29

- **Arbustos de fruta doce.** Saem de perto das casas e das ruas, e o que prende um aldeão sai na hora (Regra 792).
- **Moradores no telhado.** O morador sem ofício não segue mais a vaga de emprego do jogo (Regra 550) e desce do telhado depois de dez segundos (Regra 793).

## [0.4.348] — candidata de 2026-12-29

- **Fazendeiro.** A roça vem antes da cozinha: longe do baú ou do ingrediente, ele só vai sem nada para colher, semear ou adubar (Regras 785 e 786).
- **Mineiro do deserto.** Sai pela escada antes de ir à pedreira da superfície e segura cada ponto da subida até chegar nele. Antes, trocava de destino a cada bloco e não saía do bunker (Regra 780).

## [0.4.347] — candidata de 2026-12-29

- [Registro da versão](docs/releases/v0.4.347.md), com evidências e o que olhar no próximo jogo. Inclui a 0.4.344, a 0.4.345 e a 0.4.346, que não tiveram JAR.

- **Travadas (pontos 1 e 2).** O Mineiro e o nivelamento usam listas prontas, e os ofícios dividem um limite de 15 ms por tique (Regras 776 a 778, ADR-108).
- **Ferro (ponto 3).** Pedido de 16, cavado entre y 0 e 24, que descansa um dia depois de 2.000 blocos (Regra 781).
- **Moradores (ponto 4).** O adulto sem ofício sai das buscas de trabalho e da conta de ócio, e aparece como "morador" (Regra 788, ADR-111).
- **Cama (ponto 5).** Cama de que um adulto não sai a pé não vale (Regra 779).
- **Cozinha (ponto 6).** O Fazendeiro faz batata assada, ensopados, biscoito, bolo, cenoura e maçã douradas, além do pão. A lavoura cheia volta em 320 e dá lugar à que falta. O ingrediente que falta entra numa procura e, em um dia, aparece (Regras 784 a 786, ADR-110).
- **Registro de comida (ponto 6).** Colhido, feito, comido, faltou, chegou e apareceu, com quantidade, tempo e motivo. Resumo em `scripts/food_report.py` (Regra 787).
- **Lã branca (ponto 7).** Faltando branca, o Pastor tinge a lã guardada e pinta ovelhas até metade do rebanho (Regra 791).
- **Terreno (ponto 8).** A frente calçada da porta fica rente ao piso, e a coluna pronta descansa três dias (Regras 789 e 790). A nota do jogo passa à régua 4, que conta também o degrau na diagonal.
- **Mina (ponto 9).** O Mineiro procura o próximo lance da escada até 8.192 posições e guarda o caminho (Regra 780).
- **Arenito (ponto 10).** A mina do deserto ganha salas de arenito perto da superfície, com pedido de 64 e reserva de 128 do liso (Regras 782 e 783, ADR-109).

## [0.4.343] — candidata de 2026-12-27

- [Registro da versão](docs/releases/v0.4.343.md), com evidências e o que olhar no próximo jogo.

- O Construtor preso longe da obra vai ao centro da vila, e quem não chega solta a tarefa (Regra 775).

## [0.4.342] — candidata de 2026-12-27

- [Registro da versão](docs/releases/v0.4.342.md), com evidências e o que olhar no próximo jogo.

- A lã branca só vem da ovelha (Regra 769).
- O Zelador escolhe o trabalho mais perto e larga o canto fora de alcance até o dia seguinte (Regra 770).
- O preparo do terreno respeita o bloco do jogador (Regra 771).
- Ruas, lotes, baús e volta para casa são calculados em pedaços (Regra 772).
- A peça sem corpo não espera quem está no lugar (Regra 773).
- Fracassos vizinhos aumentam a área que o coletor deixa de fora (Regra 774).

## [0.4.341] — candidata de 2026-12-26

- [Registro da versão](docs/releases/v0.4.341.md), com evidências e o que olhar no próximo jogo.

- A rua por arrumar abre vaga de Zelador, até três por vila (Regra 768, ADR-107).
- A cama trocada entre dois moradores continua reservada (Regra 767).

## [0.4.340] — candidata de 2026-12-26

- [Registro da versão](docs/releases/v0.4.340.md), com evidências e o que olhar no próximo jogo.

- O chão é plano de uma construção até a próxima, com escadaria no meio do vão (Regra 765, ADR-106).
- O vão entre as casas já nasce plano, sem paredão em volta (Regra 766).

## [0.4.339] — candidata de 2026-12-26

- [Registro da versão](docs/releases/v0.4.339.md), com evidências e o que olhar no próximo jogo.

- A roça que só cabe longe cede a vez à casa na mesma passagem (Regra 760).
- O lenhador corta as árvores do lote seguinte durante a obra (Regra 761).
- A oficina faz a peça inteira, e o estoque guarda areia para o vidro (Regra 762).
- O pedido rápido não acaba com o turno de nivelamento, e a caminhada longa não para entre os trechos (Regras 763 e 764).

## [0.4.338] — candidata de 2026-12-26

- [Registro da versão](docs/releases/v0.4.338.md), com evidências e o que olhar no próximo jogo.

- O terreno ao lado da praça e da boca da mina vai em degraus de 1, sem paredão (Regras 753 e 754).
- A árvore que sai devolve o lado da casa à fila do nivelamento (Regra 755).
- A folha encostada na casa sai também debaixo da caixa da rua, e a placa fica rente à parede livre (Regras 756 e 757).
- A casa rebaixada da taiga nasce na altura certa e sem terra dentro (Regra 758).
- O plano de alturas recusa o degrau de 3 ou mais que ele mesmo criaria (Regra 759).

## [0.4.337] — candidata de 2026-12-26

- [Registro da versão](docs/releases/v0.4.337.md), com evidências e o que olhar no próximo jogo.

- Uma guarda só cuida da casca da mina inteira, com a mesma regra em escada, salão, galeria e bunker, mesmo sem mineiro (Regra 751, ADR-105).
- A mina com a escada parada abre a segunda mina (Regra 752).
- A nota de 0 a 100 mede o tempo com a escada da mina parada (régua 3).

## [0.4.336] — candidata de 2026-12-26

- [Registro da versão](docs/releases/v0.4.336.md), com evidências e o que olhar no próximo jogo.

- A escada e o salão da mina ganham casca na caverna antes de o mineiro seguir, e a conferência vale para a escada recomeçada (Regra 748).
- O canteiro já arado com mato em cima é limpo e semeado (Regra 749).
- O chão da vila é medido em cada coluna: a mina debaixo do morro volta a ter casca (Regra 750).

## [0.4.335] — candidata de 2026-12-26

- [Registro da versão](docs/releases/v0.4.335.md), com evidências e o que olhar no próximo jogo.

- A vila em morro nasce em patamares de 4 em 4 blocos, com degraus de 1 do próprio chão entre eles (Regra 747, ADR-104).

## [0.4.334] — candidata de 2026-12-26

- [Registro da versão](docs/releases/v0.4.334.md), com evidências e o que olhar no próximo jogo.

- O nivelamento não cria degrau onde o chão não tem (Regra 745, ADR-104).
- O lote que pediria muro é recusado (Regra 746).
- O degrau perto das casas é medido nas quatro direções em que se anda, e as notas dos jogos foram refeitas.

## [0.4.333] — candidata de 2026-12-26

- [Registro da versão](docs/releases/v0.4.333.md), com evidências e o que olhar no próximo jogo.

- O lenhador que não acha árvore descansa entre as buscas (Regra 742, ADR-104).
- O chão colado à porta fica na altura do piso (Regra 743).
- A planta a que ninguém chega sai da lista de todos os fazendeiros por um dia (Regra 744).

## [0.4.332] — candidata de 2026-12-26

- [Registro da versão](docs/releases/v0.4.332.md), com evidências e o que olhar no próximo jogo.

- O plano de alturas, o relatório e a foto do terreno são lidos em pedaços, sem parar o servidor (Regra 739, ADR-103).
- A linha `VC_COST_TICK` do log mostra o custo de cada ofício e rotina do mod (Regra 740).
- Fazendeiro, lenhador e Zelador fazem primeiro o que está a até 16 blocos (Regra 741).

## [0.4.331] — candidata de 2026-12-26

- [Registro da versão](docs/releases/v0.4.331.md), com evidências e o que olhar no próximo jogo.

- Cada dono fica com a sua parte da plantação, e a roça solta é de um fazendeiro por vez (Regras 734 e 735, ADR-103).
- O pastor não vai aonde não há volta a pé (Regra 736).
- A boca de caverna perto das casas é fechada, sem ninguém dentro (Regra 737).
- Todo nível da mina com salões tem bunker (Regra 738).

## [0.4.330] — candidata de 2026-12-26

- [Registro da versão](docs/releases/v0.4.330.md), com evidências e o que olhar no próximo jogo.

- A altura da casa é a da rua na planta dela; a casa com escada própria não nasce mais cercada (Regra 731, ADR-103).
- A tocha acima da porta não manda mais a placa para o telhado (Regra 732).
- O chão em volta do canteiro com água fica na altura da terra arada, até 3 blocos da fonte (Regra 733).

## [0.4.329] — candidata de 2026-12-26

- [Registro da versão](docs/releases/v0.4.329.md), com evidências e o que olhar no próximo jogo.

- O chão em volta das casas nasce reto, até 8 blocos, na criação do mundo (Regra 730, emenda das Regras 305 e 347, ADR-102).
- A flor sobre o chão não deixa mais um buraco na vila recém-criada (Regra 730).

## [0.4.328] — candidata de 2026-12-26

- [Registro da versão](docs/releases/v0.4.328.md), com evidências e o que olhar no próximo jogo.

- O chão fica reto a até 8 blocos das casas também na encosta (Regra 727, emenda da Regra 708, ADR-102).
- O piso de tora em pé das casas é chão do caminho: ninguém fica preso na casinha da savana (Regra 728, emenda da Regra 287).
- O bloco colado em postes, poços, montes, canteiros de rua e na folga da mina fica reto (Regra 729).

## [0.4.327] — candidata de 2026-12-26

- [Registro da versão](docs/releases/v0.4.327.md), com evidências e o que olhar no próximo jogo.

- Toda fonte de água das peças da vila tem parede, e a poça pequena perto das casas vira chão (Regras 722 e 723, ADR-102).
- O dia da colônia vira quando a hora é posta de volta por comando (Regra 724).
- O corte do chão não abre a água ao lado, e o Zelador nivela sem cota do dia (Regras 725 e 726).

## [0.4.326] — candidata de 2026-12-26

- [Registro da versão](docs/releases/v0.4.326.md), com evidências e o que olhar no próximo jogo.

- A mina nova tem dono próprio, contratado quando a obra começa (Regra 720, ADR-101).
- Do segundo mineiro em diante, os níveis são abertos por inteiro de cima para baixo (Regra 721, emenda da Regra 693).

## [0.4.325] — candidata de 2026-12-26

- [Registro da versão](docs/releases/v0.4.325.md), com evidências e o que olhar no próximo jogo.

- Folha natural não encosta em construção da vila (Regra 718, ADR-100).
- A receita usa a madeira que dá para a conta (Regra 716), e o morador sem cama pousa no chão ao lado do poço (Regra 717).
- A busca de lugar para árvores é uma passada só (Regra 719).

## [0.4.324] — candidata de 2026-12-26

- [Registro da versão](docs/releases/v0.4.324.md), com evidências e o que olhar no próximo jogo.

- A vila faz toda variação de madeira, pedra e cor que sai do que ela recolhe; a lista passa a 735 itens (Regra 715, ADR-099).
- O pastor faz cama e estandarte, um de cada cor. O favo não surge mais sozinho.
- A procura por receita usa um índice pelo produto.

## [0.4.323] — candidata de 2026-12-25

- [Registro da versão](docs/releases/v0.4.323.md), com evidências e o que olhar no próximo jogo.

- A vila cria só os itens das vilas do jogo, das estruturas do mod e das receitas deles, por uma [lista única](docs/technical/Itens-da-vila.md) com os nomes do Minecraft 26.3 (Regra 714, ADR-099).
- O minério não solta mais ferramenta, e o pastor usa só as cores das vilas.

## [0.4.322] — candidata de 2026-12-25

- [Registro da versão](docs/releases/v0.4.322.md), com evidências e o que olhar no próximo jogo.

- O terreno ao lado do chão nivelado à mão desce em degraus de um bloco, sem vala (Regra 709).
- O morador sem cama e sem caminho até o centro volta à noite, também de dentro da vila (Regra 711).
- A obra pede os tijolos do vaso de flor (Regra 710), e o fundidor busca areia quando a pedra guardada não rende a que falta (Regra 713).
- O bosque do lenhador replanta o lugar da árvore cortada na areia (Regra 712).

## [0.4.321] — candidata de 2026-12-25

- [Registro da versão](docs/releases/v0.4.321.md), com evidências e o que olhar no próximo jogo.

- O chão fica reto, na altura da porta, a até 8 blocos de cada construção, e a 3 na encosta (Regra 708).
- O leitor da evolução do terreno aceita o caminho do save e mede o chão a pé a partir de uma rua.

## [0.4.320] — candidata de 2026-12-25

- [Registro da versão](docs/releases/v0.4.320.md), com evidências e o que olhar no próximo jogo.

- Todos os baús são contados em um minuto, e um baú novo não recomeça a contagem (Regra 705).
- A oficina confere o baú e para na meta antes de repetir um pedido (Regra 706).
- O estoque guarda só o que as construções da vila usam e as peças de madeira (Regra 707).

## [0.4.319] — candidata de 2026-12-25

- [Registro da versão](docs/releases/v0.4.319.md), com evidências e o que olhar no próximo jogo.

- O primeiro nível da mina com salões abre inteiro, com o bunker, antes de a escada seguir (Regra 702, ADR-098).
- A areia e o cascalho acima do corte viram pedra, também sob o acampamento da mina (Regra 703).
- A casa nova fica a 3 blocos das casas originais da vila (Regra 704).

## [0.4.318] — candidata de 2026-12-25

- [Registro da versão](docs/releases/v0.4.318.md), com evidências e o que olhar no próximo jogo.

- A escada da mina já aberta ganha a casca nas paredes e no teto (Regra 700).
- O histórico do terreno diz quem mexeu em cada coluna: o jogador, a vila ou o mundo (Regra 701).

## [0.4.317] — candidata de 2026-12-25

- [Registro da versão](docs/releases/v0.4.317.md), com evidências e o que olhar no próximo jogo.

- O filho pode ter a cama em qualquer lugar da vila (Regra 696, ADR-097).
- O adulto sem ofício ajuda no nivelamento (Regra 697).
- A caminhada longa contorna a água, e duas quedas na mesma água largam o destino (Regras 698 e 699).

## [0.4.316] — candidata de 2026-12-25

- [Registro da versão](docs/releases/v0.4.316.md), com evidências e o que olhar no próximo jogo.

- A obra que espera madeira chama o segundo lenhador, e a madeira dela passa na frente do estoque (Regra 695).

## [0.4.315] — candidata de 2026-12-25

- [Registro da versão](docs/releases/v0.4.315.md), com evidências e o que olhar no próximo jogo.

- A mina desce direto ao fundo, e os salões abrem depois (Regra 692, ADR-096).
- Cada pedido é cavado na altura do minério dele, com dias de ouro e diamante (Regra 693).
- A grama da vila chega à água, com a areia em manchas (Regra 694).

## [0.4.314] — candidata de 2026-12-25

- [Registro da versão](docs/releases/v0.4.314.md), com evidências e o que olhar no próximo jogo.

- Quem nivela fica num lado de uma construção até terminar, um trabalhador por lado (Regra 689).
- O lado pronto é guardado com o mundo e só é avaliado de novo no terceiro dia (Regra 690).
- A obra nova reabre os lados em volta, e `/vc grafos ligar` mostra o dia de cada lado em vermelho, laranja e branco (Regra 691).

## [0.4.313] — candidata de 2026-12-25

- [Registro da versão](docs/releases/v0.4.313.md), com evidências e o que olhar no próximo jogo.

- O nivelamento só trabalha a até 16 blocos de uma construção; mais longe, só a rua (Regra 685).
- O chão colado na construção fica inteiro na altura da entrada, e uma obra ao lado não o cava (Regra 686).
- Onde a escada entre duas construções não cabe, o degrau alto fica no meio do vão (Regra 687).
- O plano e a limpeza da porta pedem a mesma altura (Regra 688).

## [0.4.312] — candidata de 2026-12-25

- [Registro da versão](docs/releases/v0.4.312.md), com evidências e o que olhar no próximo jogo.

- O buraco entre a mina e uma caverna funda fecha mesmo com um mineiro caído nele (Regra 680).
- O mineiro que boia na água de uma caverna sai pelo degrau vizinho (Regra 681).
- A rota de fuga dá a volta em quedas de quatro blocos ou mais (Regra 682).
- Quem está na mina não é chamado para nivelar o chão da vila (Regra 683).
- O lenhador para de derrubar a espécie que já tem 640 troncos guardados (Regra 684).

## [0.4.311] — candidata de 2026-12-25

- [Registro da versão](docs/releases/v0.4.311.md), com evidências e o que olhar no próximo jogo.

- O pastor abate de uma vez toda a sobra ao alcance, a começar pela espécie que mais sobra (Regra 676).
- O pastor livre vai ao curral com sobra antes de buscar outro animal (Regra 677).
- A lã que não cabe no baú do pastor vai para os baús da vila (Regra 678).
- A raposa que pula a cerca do curral volta para fora (Regra 679).

## [0.4.310] — candidata de 2026-12-25

- [Registro da versão](docs/releases/v0.4.310.md), com evidências e o que olhar no próximo jogo.

- O curral, a plantação e tudo o que a tocha da colônia ilumina não congelam nem recebem neve, e o que estava gelado derrete (Regra 671, ADR-094).
- A casa pronta fica sem neve sob o telhado (Regra 672).
- O fazendeiro recolhe a abóbora e a melancia soltas na vila (Regra 673).
- A oficina descasca a tora também para o pedido e o estoque (Regra 674).
- Resto de cru não abre reserva de fornalha (Regra 675).
- A subida da mina velha à noite segue pela memória de destino do aldeão, e o passeio do jogo não a interrompe mais (Regra 670).

## [0.4.309] — candidata de 2026-12-25

- [Registro da versão](docs/releases/v0.4.309.md), com evidências e o que olhar no próximo jogo.

- A escadaria circular que encontra um lago veda, seca e segue; barrada, não muda de boca (Regra 668).
- Quem espera a escada cava os salões, as redes e as extensões dos níveis prontos (Regra 669).
- O mineiro acha a saída da mina velha de qualquer galeria, também à noite, e não volta a dormir no bunker dela (Regra 670).

## [0.4.308] — candidata de 2026-12-24

- [Registro da versão](docs/releases/v0.4.308.md), com evidências e o que olhar no próximo jogo.

- O Fazendeiro sem roça a cuidar colhe cacto, bambu, baga e mel do mato, e deixa a planta viva (Regra 662).
- A rua contorna a borda do poço e não nasce nela (Regra 663).
- Cada lado do centro ganha rua também em encosta, e o lado sem rua sai no log com o motivo (Regra 664).
- O animal que o Pastor larga três vezes fica um dia fora da coleta, e o Pastor preso não recebe animal (Regra 665).
- O tronco que a obra vai pôr não vira tábua, baú nem defumador de estoque (Regra 666).
- O Lenhador corta a árvore ao lado dele antes da que custa uma volta longa (Regra 667).

## [0.4.307] — candidata de 2026-12-24

- [Registro da versão](docs/releases/v0.4.307.md), com evidências e o que olhar no próximo jogo.

- Feno solto, vaso em buraco e planta sem apoio saem do chão da vila antes do nivelamento (Regra 655).
- A muda da vila sobe ou desce com o chão (Regra 656).
- O degrau da porta sai na pedra do bioma (Regra 657).
- O bloco de fuga que virou piso da mina vira enchimento, e a escada é conferida em qualquer ramal (Regra 658).
- Túnel e salão que dão em caverna ganham parede (Regra 659).
- O baú armadilhado só é feito para a obra (Regra 660).
- O baú do alto da pilha conta como alcançado do pé dela (Regra 661).

## [0.4.306] — candidata de 2026-12-24

- [Registro da versão](docs/releases/v0.4.306.md), com evidências e o que olhar no próximo jogo.

- A altura de cada casa é decidida uma vez: cavar na frente da porta não baixa mais o chão em volta (Regra 650, ADR-093).
- O chão que o Zelador já acabou não volta atrás quando uma obra abre ou fecha perto (Regra 651).
- O chão da frente sobe até a porta quando está fundo demais para entrar (Regra 652).
- O plano de alturas e a medição do terreno conferem as mesmas portas, com o chão debaixo do beiral (Regra 653).
- O degrau de 2 ou mais na linha da rua é nivelado antes do resto (Regra 654).

## [0.4.305] — candidata de 2026-12-24

- [Registro da versão](docs/releases/v0.4.305.md), com evidências e o que olhar no próximo jogo.

- O britador usa a ardósia e trabalha para a obra que pede arenito (Regra 641); no deserto, o pedido de arenito sai da superfície, a 12 blocos ou mais da vila (Regra 643).
- A mina respeita o teto de 10 pilhas por item (Regra 642), e o estoque que gasta pedregulho espera o arenito da obra (Regra 644).
- O gato não conta como criação e sai do curral pulando a cerca (Regra 645).
- O arbusto seco não volta depois do nivelamento (Regra 646).
- Reserva de 4 velas por cor (Regra 647).
- Armazém pequeno com 7 de altura e pilhas de 5 baús, 50 no total (Regra 648).
- A vila nasce com mais 16 árvores do lado de fora, 2 de cada espécie (Regra 649).

## [0.4.304] — candidata de 2026-12-24

- [Registro da versão](docs/releases/v0.4.304.md), com evidências e o que olhar no próximo jogo.

- Três camadas de arenito sob a areia da vila, também sobre vão (Regra 638, ADR-092).
- O piso de areia das casas do deserto volta quando cai, e o vão embaixo é enchido com bloco que não cai (Regra 639).
- O baú encosta em parede, e não em móvel; o que já estava num móvel muda de lugar com o conteúdo (Regra 640).
- O pepino-do-mar sai do molde das casas, e com ele a água (Regra 541).
- A limpeza de tocos deixa a árvore que segue na diagonal para o Lenhador (Regra 636); a muda não volta onde ele não chega (Regra 637).
- O desenho do grafo segue o chão de verdade (Regra 634), e a porta do bunker sai do grafo (Regra 635).
- O barril não recebe mais a sobra dos baús de ofício, e o que não é comida sai dele (Regra 628).

## [0.4.303] — candidata de 2026-12-24

- [Registro da versão](docs/releases/v0.4.303.md), com evidências e o que olhar no próximo jogo.

- O mineiro só escolhe pedra que alcança a pé, e larga na hora a que perde o caminho (Regra 631).
- A galeria lateral espera o corredor chegar nela (Regra 632).
- A galeria que cruza uma caverna ganha piso, teto e parede (Regra 633).

## [0.4.302] — candidata de 2026-12-24

- [Registro da versão](docs/releases/v0.4.302.md), com evidências e o que olhar no próximo jogo.

- O baú de ofício só guarda o que é do ofício, e o mesmo item se junta num baú só (Regra 627).
- O barril guarda só comida, e a colheita vai primeiro para ele (Regra 628).
- Cada item para em 10 pilhas na vila inteira (Regra 432).
- Armazém pequeno em corredor, com baús empilhados e quadro do item (Regra 433).
- Meta de uma carne por morador e carne assada na ceia (Regras 629 e 630).

## [0.4.301] — candidata de 2026-12-24

- [Registro da versão](docs/releases/v0.4.301.md), com evidências e o que olhar no próximo jogo.

- O construtor que se aproxima não larga a peça, e a vila com 40 moradores tem dois na mesma obra (Regras 619 e 620).
- Tosquia até 256 de cada lã; a horta do curral conta como dentro dele (Regra 621).
- Na terceira falha de caminho a árvore cai de longe (Regra 622).
- O mineiro tenta um desvio curto antes de largar a tarefa (Regra 623).
- A peça da obra só surge quando o material para de chegar; a tocha da obra usa o carvão guardado (Regra 624).
- Reservas maiores dos artesãos e ajuda no nivelamento em 30 segundos (Regra 625).
- Vaga nova só com fila de pedidos (Regra 626).

## [0.4.300] — candidata de 2026-12-24

- [Registro da versão](docs/releases/v0.4.300.md), com evidências e o que olhar no próximo jogo.

- Cada Zelador e cada lenhador trabalha num setor próprio (Regra 611).
- Curral grande com 3 blocos livres e rua no nível dele; 3 blocos planos em volta de cada estrutura (Regras 612 e 613).
- Na linha da rua só entra bloco de caminho (Regra 614).
- A obra leva a árvore inteira e deixa o chão na altura do plano do Zelador (Regras 615 e 616).
- A porta sem caminho a pé passa para a frente da fila (Regra 617).
- O histórico de terreno grava a cada 5 minutos, com resumo (Regra 618).

## [0.4.299] — candidata de 2026-12-24

- [Registro da versão](docs/releases/v0.4.299.md), com evidências e o que olhar no próximo jogo.

- O vão do arco da mina fica livre, e a segunda mina procura lugar a partir do chão do centro (Regras 604 e 605).
- A mina que chegou ao fundo alonga os corredores; esgotada, para de pedir mineiro e libera a segunda (Regra 606).
- A fuga não abre passagem para a água, e o tampão fecha todos os furos (Regra 607).
- Cada bunker fica com as camas dele, e a folga do mineiro acaba na hora de dormir (Regras 608 e 609).
- A cama tem um dono só: corrige o laço que causou 97% das perdas de cama do jogo da 0.4.298 (Regra 610).

## [0.4.298] — candidata de 2026-12-24

- [Registro da versão](docs/releases/v0.4.298.md), com evidências e o que olhar no próximo jogo.

- O Zelador nivela em anéis de 16 blocos do centro para fora, em camadas de 1 bloco, sem criar degrau de 2 (Regras 597 e 600).
- O vale a mais de 12 blocos das casas não é aterrado, e as bordas do terreno seguem uma grade de 4×4 (Regras 598 e 599).
- Flor, baga, cogumelo e muda solta saem e voltam na altura nova; antes travavam a coluna (Regra 601).
- A limpeza da mina para de desfazer o nivelamento a mais de 8 blocos da boca (Regra 602).
- O chão que o jogador mexeu muda só onde um degrau de 2 ou 3 impede a passagem (Regra 603).

## [0.4.297] — candidata de 2026-12-23

- [Registro da versão](docs/releases/v0.4.297.md), com evidências e o que olhar no próximo jogo.

- Os lenhadores revezam a única busca de árvore do tique: quem não tem árvore por perto não deixa mais os outros parados (Regra 596).

## [0.4.296] — candidata de 2026-12-23

- [Registro da versão](docs/releases/v0.4.296.md), com evidências e o que olhar no próximo jogo.

- Entre estruturas a até 12 blocos, o chão vira patamares na altura das entradas, com os degraus juntos no meio e até 3 blocos de corte ou aterro por coluna (Regra 592).
- A rua do grafo passa lisa por cima dos patamares (Regra 592).
- O Zelador faz ruas, volta das casas e vãos antes da margem distante (Regra 593).
- O lenhador sem tarefa só trata como sobra o tronco sem copa (Regra 594) e larga em 20 segundos o tronco de que não chega mais perto (Regra 595).

## [0.4.295] — candidata de 2026-12-22

- [Registro da versão](docs/releases/v0.4.295.md), com evidências e o que olhar no próximo jogo.

- O plano de alturas fecha em rampa de 1 em 1: o chão ao lado do corte travado sobe até ele (Regra 586), e a faixa da estrutura cede quando duas construções ficam em alturas diferentes (Regra 587).
- O alvo de cada coluna fica de um dia para o outro; só o que mudou em volta é planejado de novo (Regra 588).
- O chão ao lado do tronco fica no máximo 1 abaixo da base da árvore (Regra 589).
- O lote em encosta forte é recusado com o motivo `STEEP`, visível no `/vc lotes` (Regra 590).
- As casas da vila gerada nascem com espaço para a rampa entre elas; só em chunks novos (Regra 591).
- `VC_GRADE` mostra `walls=`, os degraus maiores que 1 que o plano deixou.

## [0.4.294] — alpha de 2026-12-22

- [Registro da versão](docs/releases/v0.4.294.md), com evidências e testes em jogo por fazer.

- A fornalha da vila acende sozinha e não gasta combustível, com ou sem bancada do fundidor. A solta, posta pelo jogador, continua como no jogo (Regra 532, emenda).
- O mineiro segue guardando carvão. A fabricação só gasta o que passa de 16 nos baús (Regra 584).
- `/vc salvar`, `/vc log`, `/vc bioma`, `/vc blocos` e `/vc dados` pedem permissão de operador, também em mundo de um jogador (Regra 585).
- O mod exige Minecraft 1.21.1 exato e Fabric Loader 0.17.2 ou mais novo.
- `small_house.nbt`, cópia de um arquivo da Mojang, saiu do JAR.
- O workflow Release publica o mesmo JAR que o CI compilou e testou no commit, com o arquivo `.sha256`.

## [0.4.293] — alpha de 2026-12-22

- [Registro da versão](docs/releases/v0.4.293.md), com histórico, evidências e testes em jogo por fazer.

- O Pastor deixa a ovelha sem acesso em espera por pelo menos 600 tiques e procura outra com caminho livre. Ele conserva o pedido de lã e registra a espera em `VC_SHEEP_WAIT` e no diário do save.

## [0.4.292] — candidata

- O Lenhador que perde o caminho depois de escolher uma árvore tenta outra conhecida por perto. Se encontrar acesso, mantém o pedido de madeira e deixa a primeira em pé por pelo menos 600 tiques.

## [0.4.291] — candidata

- O Construtor deixa em espera a peça sem acesso quando já esgotou as aproximações e avança em outra ao alcance na mesma obra.

## [0.4.290] — candidata

- Histórico opcional da superfície por save. Registra alturas, água, lava, estruturas, áreas, entradas e desníveis. Compara quadros após o nivelamento e simula passagens sem editar o mundo (ADR-090).
- A irrigação é contida onde há apoio. A roça cresce apenas com obra aprovada e cada fazendeiro reserva os pés que aduba.
- A escada já aberta ganha reparo lateral seguro. Uma ronda de mineração bloqueada volta à fase de verificação.

## [0.4.289] — candidata

- A oficina atende primeiro a camada da obra em andamento. O diário mede a espera do carpinteiro a partir da confirmação dos insumos.
- O fazendeiro procura outra colheita quando uma fica em espera. O Zelador segue pelo trecho de rua que começou.
- O lenhador tenta outra árvore conhecida quando o caminho falha e procura árvores maduras perto de casa antes de andar longe. O Pastor escolhe o curral equivalente mais próximo do animal.
- Cada save guarda o diário das sessões de jogo. O Sentinela cobre as nove profissões e a gravação do diário.

## [0.4.288] — candidata

- Água e lava ficam fora do interior registrado da mina. Na troca de entrada, a saída e a escada anterior são preservadas para o mineiro que ficou no subsolo (ADR-089).

## [0.4.287] — candidata

- À noite, quem estoura o prazo para chegar à cama tenta o caminho novamente e mantém a reserva se a cama estiver intacta e desocupada (Regra 579).

## [0.4.286] — candidata

- O pedreiro livre repõe seu estoque sem gastar materiais de outros pedidos. Se faltar argila para os tijolos do vaso, o pedido espera sem marcar o ofício como bloqueado.
- A vila dá tempo para a coleta de cana da estante e areia do vidro. Se precisar de suprimento automático, registra a entrega em `VC_SUPPLY`.
- O Zelador volta a conferir a saída do curral pequeno mesmo quando está parado e usa o portão quando pode (Regra 578).

## [0.4.285] — candidata, 2026-12-20

- A guarda registra em `VC_STUCK` quando um aldeão insiste em andar sem sair de uma área pequena. O sono e outras pausas previstas ficam fora da contagem. Só para o mineiro, a guarda pede outro caminho e, se ele continuar travado, deixa a pedra em espera. O pedido fica com o mineiro (Regra 577, ADR-088).

## [0.4.284] — candidata, 2026-12-20

- O lenhador verifica o acesso antes de reservar a árvore. Pode usar outro lado do tronco ou deixar a árvore em espera por 30 segundos e procurar outra com o mesmo pedido. O bosque próximo com árvore madura ganha vez antes de uma caminhada longa (Regra 576).

## [0.4.283] — candidata, 2026-12-20

- Quando uma rua falha, a vila aguarda uma mudança no ponto bloqueado ou o próximo dia do jogo. Uma obra distante deixa de disparar a busca da rua e dos desvios de lado (Regra 575).

## [0.4.282] — candidata, 2026-12-20

- A rua liga a vila à casa do mineiro e à entrada no alto. Quando a encosta exige, o Zelador baixa um degrau de terra. O mineiro sobe por trechos que consegue andar e mantém a tarefa ao chegar ao arco (Regra 574).

## [0.4.281] — candidata, 2026-12-20

- O mineiro remove areia ou cascalho da passagem e pode reduzir um degrau alto quando o desenho da mina permite. Alternar entre descer e ir à pedra mantém a mesma contagem. Sem avanço no prazo, o ramal fica livre para outro mineiro (Regra 573).

## [0.4.280] — candidata, 2026-12-19

- À noite, o trabalhador parado fora da vila e sem cama volta ao centro. A condução do pastor ao curral tem prazo pela distância. Ao vencer, a ovelha fica no poste externo mais próximo com vaga, ou solta se não houver poste (Regra 572).
- `VC_BED_LOST` registra a perda observada de `HOME`, com a última cama lembrada, ocupação, outra memória de trabalhador para a mesma cama e vagas do ponto de interesse quando disponíveis.

## [0.4.279] — candidata, 2026-12-19

- Os aldeões só escolhem trabalho dentro da área que o jogo mantém em movimento; antes paravam na borda (Regra 567).
- O pastor sai do próprio curral sem virar encalhado e sem perder a tarefa (Regra 568).
- Fora do centro da vila, o lenhador corta a árvore mais perto dele (Regra 569).
- O registro mostra o motivo real da espera do Zelador (Regra 570) e quais ruas são traçadas de novo (Regra 571).

## [0.4.278] — candidata, 2026-12-19

- O pedido de pedregulho é cavado nos níveis de cima da mina, onde a pedra conta; o minério continua no fundo (Regra 564).
- O mineiro que caiu numa caverna ou fenda volta para a mina pelo caminho mais curto (Regra 565).
- O teto e o chão da mina fecham onde ela cruzou uma caverna (Regra 566).

## [0.4.277] — candidata, 2026-12-19

- O pastor não recolhe mais cavalos, e a vila não constrói curral de cavalo (Regra 559).
- Caminho enterrado sob terra natural não conta como rua, e o Zelador não espera em cima dele (Regra 560).
- O Zelador larga em 200 tiques a coluna que não alcança e só volta a ela no dia seguinte (Regra 561).
- Nenhuma construção nasce na área do arco da mina (Regra 562).
- O nivelamento não repõe chão onde o jogador tirou caminho (Regra 563).

## [0.4.276] — candidata, 2026-12-19

- **A mina absorve as estruturas que encontra (Regra 558, ADR-087).** Mina abandonada, masmorra, fortaleza e câmara entram no mapa da mina. O mineiro desmonta tudo ali e leva para os baús da vila: madeira, trilho, teia, grade, carrinho, baú e conteúdo. O gerador de monstros sai primeiro.
- A tábua que servia de chão vira pedra, e a saída para caverna é fechada. Pedregulho comum, o que o jogador pôs e o bunker ficam.
- Linha nova no log, `VC_MINE_ANNEX`, a cada trecho de estrutura que a mina ganha; cada bloco recolhido sai no diário como `SALVAGE`.

## [0.4.275] — candidata, 2026-12-19

- **O bunker da mina fica livre (Regra 557).** O mineiro sai pela porta fechada em vez de ser dado como preso. Nenhum aldeão põe bloco no bunker nem na frente de uma porta. A terra e a pedra que já entupiam a sala saem para os baús, e a porta que sumiu volta.
- Os blocos da fuga e do tampão da fuga entram no diário de blocos com o nome do sistema (`fuga`, `tampao_da_fuga`, `bunker`).

## [0.4.274] — candidata, 2026-12-19

- O nivelamento não abre mais crateras: o Zelador, os ajudantes e o preparo de obra não cavam abaixo do chão em volta, e o fundo de uma ravina não puxa a vila para baixo (Regra 556).

## [0.4.273] — candidata, 2026-12-18

- A placa da casa fica acima da porta, e quem não tem ofício da colônia aparece com um nome brasileiro curto (Regra 552).
- O lenhador sem tarefa acha de uma vez todo tronco sem copa da vila (Regra 553).
- O lampião do teto fica pendurado na obra (Regra 554), e a estante, o atril e a mesa de cartografia pedem cana ao fazendeiro em vez de surgir no baú (Regra 555).

## [0.4.272] — candidata, 2026-12-18

- O aldeão debaixo da beirada de um lago sai da água, e quem fica sem ar é posto na margem (Regra 547).
- O mineiro preso não é mais levado de volta ao fundo, não cava a vila quando já está na superfície e não fica preso mais de um dia (Regra 548). A boca nova da mina fica perto da vila (Regra 549).
- O trabalhador não sobe mais no telhado atrás do alto-forno (Regra 550), e quem fica parado à noite vai para a cama (Regra 551).

## [0.4.271] — candidata, 2026-12-18

- A rua inteira fica lisa: degrau, lombada e cova saem também fora da linha do grafo, com o caminho em cima (Regra 543).
- A relva acima da base da casa do mineiro, colada na mina, é cortada (Regra 544), e a cova ao lado das construções é enchida rente ao chão (Regra 545).
- O Zelador termina o que há em volta antes de atravessar a vila, e larga de uma vez o trecho de rua aonde não chega (Regra 546).

## [0.4.270] — candidata, 2026-12-18

- Casa e curral não nascem mais em ilha nem na outra margem: o lote só vale quando se chega dele à vila a pé, sem água no meio (Regra 542).

## [0.4.269] — candidata, 2026-12-18

- A casa, o poste e a pilha que nascem da rua dentro da caixa da praça pisam no chão dela, e não flutuam mais (Regra 538).
- A forja aberta, o curral e a roça sem porta ficam na altura da rua, sem relva nos vãos (Regra 539).
- Os canteiros de alçapão da taiga nascem cheios e não prendem mais bicho nem aldeão; na obra da colônia, o alçapão em pé fica em pé (Regra 540).
- Nenhuma estrutura da vila nasce com água dentro, fora a plantação, o poço e a fonte (Regra 541).

## [0.4.268] — alpha, 2026-12-18

- Cada profissão do mod tem a sua roupa, com algo na cabeça, por cima da roupa do bioma; o chapéu do bioma some debaixo dela (Regra 537, ADR-086). As texturas saem de `scripts/make_profession_clothes.py`.
- Ao sair do mundo, o cliente esquece o painel e a roupa dos aldeões daquele mundo.

## [0.4.267] — candidata, 2026-12-18

- A bancada do construtor apressa a obra a cada 20 s, no lugar de um minuto. Com a bancada do mineiro, a pedra que sobra da mina vai direto ao baú do pedreiro (Regra 536).

## [0.4.266] — candidata, 2026-12-18

- O animal do rebanho solto perto da bancada do pastor anda de volta ao curral da espécie dele, e o portão abre só com ele na frente. A lã branca recolhida sai na cor que falta à obra, com o corante do baú (Regra 535).

## [0.4.265] — candidata, 2026-12-18

- A bancada do lenhador faz crescer só as mudas do bosque dele, onde quer que fique, com dois passos por muda; a folha sem tronco perto da bancada cai na hora (Regra 533).
- A bancada do fazendeiro faz crescer toda plantação da vila, onde quer que esteja, e a farinha de osso da compostagem vai direto às plantas; só a sobra vai ao baú (Regra 534).

## [0.4.264] — candidata, 2026-12-18

- O fundidor anda até a forja e funde ao lado dela, com o fogo aceso. A fornalha da vila parada com o que fundir e sem combustível pega um carvão dos baús (Regra 532).

## [0.4.263] — candidata, 2026-12-18

- A bancada do pedreiro corta, uma vez por minuto, uma peça de pedra que falta à obra (escada, laje, tijolo) com a pedra dos baús, pela receita do cortador (Regra 531).

## [0.4.262] — candidata, 2026-12-18

- O carpinteiro e o pedreiro vão até a bancada enquanto chegam mais perto dela; só fabricam fora dela depois de 10 s sem se aproximar. Antes desistiam aos 10 s de caminhada. O buraco de rua tapado pela bancada do pedreiro gasta um pedregulho do baú (Regra 530).

## [0.4.261] — candidata, 2026-12-18

- As passivas das bancadas valem com a vila carregada, mesmo sem o jogador dentro dela, e servem só à vila: o conserto pula o jogador, a forja acelera só as fornalhas da vila (ela mesma, as das casas da colônia e as da vila original) e o que o jogador fabrica na vila não sai mais encantado (Regra 529).

## [0.4.260] — candidata, 2026-12-18

- A linha diária `VC_GRADE` conta as portas térreas tapadas, `blocked=` (Regra 528).

## [0.4.259] — candidata, 2026-12-18

- O chão livre vai ao patamar em volta quando a diferença é de até 2 blocos, e o vão entre estruturas da mesma altura fica reto (Regras 526 e 527).

## [0.4.258] — candidata, 2026-12-18

- O Zelador nivela o que está ao alcance da mão, uma coluna atrás da outra, e larga em 20 s a coluna de que não se aproxima (Regra 525).

## [0.4.257] — candidata, 2026-12-18

- O lenhador corta primeiro as árvores a até 20 blocos do centro da vila, mesmo perto do baú ou do bosque dele, e não planta muda ali. Na taiga da 0.4.252 o bosque da casa do lenhador alcançava o centro e protegia essas árvores (Regra 524).

## [0.4.256] — candidata, 2026-12-18

- A rede de ruas fica simples: a porta liga à linha mais perto, a rua colada a outra vira uma só, a volta curta sobrando sai e o quadrado cheio vira canto. Na rede do jogo da taiga, o canto da imagem foi de 7 para 2 nós (Regra 522).
- O grafo aparece amarelo no mapa: aresta amarela e cruzamento amarelo-ouro (Regra 523).

## [0.4.255] — candidata, 2026-12-18

- O Zelador troca o caminho sem o grafo por cima (arenito no deserto, relva no resto) também enquanto abre a escada da mina. Antes, cada passada de limpeza da boca da mina gastava a vez do chão; no deserto da 0.4.252 foram 49 passadas e só 2 trocas (Regra 521).

## [0.4.254] — candidata, 2026-12-18

- A montagem do grafo volta ao custo da 0.4.251. O A* com direção relia o terreno de cada coluna até quatro vezes; agora a chegada que já perdeu por uma curva é descartada sem mudar o caminho achado (Regra 520). No jogo da 0.4.252 cada montagem levava meio segundo de mediana.

## [0.4.253] — candidata, 2026-12-18

Opção B do jogo da 0.4.252 na taiga e no deserto ([auditoria](docs/testing/relatorios/jogo-20261218-taiga-deserto-auditoria.md)).

- A casa do lenhador não nasce mais dentro d'água. A busca de lote na borda aceitava o fundo de areia do lago, porque a água conta como espaço livre (Regra 519).

## [0.4.252] — candidata, 2026-12-17

Opção B da avaliação do grafo (`docs/audit/2026-12-17-avaliacao-grafo.md`): medir o grafo e tirar o "tudo ou nada" (Regras 516 a 518).

- A rua não nasce mais numa ilha ao lado do centro, como um telhado ou a tampa de um poço. Ela nasce no chão mais perto de onde se anda a pé pelo menos 32 blocos. A linha `VC_ROAD_HUB_MOVED` avisa quando isso acontece.
- Quando ligações ficam na fila, a montagem seguinte traça o dobro, até 48. No jogo da 0.4.244, 38% das montagens ficavam seguradas esperando a fila.
- O A* das ruas guarda a direção de chegada, então a curva é cobrada certa. A rua principal tenta primeiro a reta exata e só sai do eixo quando precisa. O ramal da porta continua aproveitando o caminho que já existe ao lado.
- Nova linha `VC_COST_ROADS` com o tempo de cada montagem do grafo, e o `cost_ledger.py` passa a resumi-la.
- Novo teste de propriedade do contrato da ADR-065, com 300 terrenos aleatórios: toda entrada ligada ou com motivo, nada sobre água ou construção, degrau de no máximo 1 e uma peça só.

## [0.4.251] — candidata, 2026-12-17

Escolha B do autor no jogo da 0.4.250 na taiga, em que o grafo da vila não se formou (Regra 515).

- O sino do poço da taiga fica pendurado sob um telhado de toras, e a rua e o mapa de alcance nasciam em cima do telhado, sem descida: o grafo ficou vazio a sessão toda e o alcance deu 0 de 18 lugares. Agora os dois partem do chão livre mais perto do sino, até 6 blocos abaixo dele, e só sobem 1 bloco por último.
- O mesmo telhado pegava dois centros da savana e um da neve. O teste novo põe as 16 peças de centro das vilas Vanilla num gramado e exige a partida no chão em todas.
- A linha `VC_WALK_CENTER` diz onde a partida ficou.

## [0.4.250] — candidata, 2026-12-17

Pedido do autor sobre o caminho que sobra na vila (Regra 514).

- Todo bloco de caminho da vila sem o grafo por cima vira relva, em todo bioma, e arenito no deserto. O da vila gerada sai logo; o que a colônia calçou espera dois dias fora da linha. O que o jogador pôs fica.
- Só o Zelador faz a troca. Ele troca até 16 entre duas vezes de calçar e segue direto para o próximo, sem esperar dez segundos.
- Testes: o corredor na duna não depende mais do teto de 50 ms, e o aldeão que anda entre duas vilas não vai mais atrás do atril deixado por um teste que falhou.

## [0.4.249] — candidata, 2026-12-17

Correções do jogo da 0.4.248 (opção C do autor, ADR-085).

- A rua não fecha mais a porta de uma casa, e o Zelador desobstrui a que já estava fechada (Regra 505).
- Os troncos que sobravam dentro da vila caem, também os de pé e sem copa (Regras 502 e 504).
- O arco da mina sobe inteiro, sem folhas (Regra 503), e o primeiro salão da mina já tem bunker (Regra 507).
- A casa do ofício é do titular (Regra 506).
- O ramal chega ao arco da mina e à casa atrás do rio, e a rua que nasceu com a vila perde a lomba de um bloco (Regras 508 e 509).
- O lenhador sem pedido limpa as árvores de dentro da vila, e derruba as do lote antes de a obra começar (Regras 510 e 511).
- De noite, o aldeão procura o caminho inteiro até a cama e segue por ele (Regra 513).
- Linha nova `VC_TIME_BLOCKED` no log: por ofício, o pedido que esperava e a trava que o segurava. A areia que o pedreiro mói não conta mais como bloqueio do fundidor (Regra 512).

## [0.4.248] — candidata, 2026-12-16

- No expediente, o aldeão da colônia não olha, não conversa, não namora e não vai até outro aldeão. A visita do ocioso ao vizinho saiu (Regra 501, ADR-084).
- Regra de jogo nova `villageColonyWorkFocus`, ligada de fábrica: `/gamerule villageColonyWorkFocus false` desliga a trava no mundo.

## [0.4.247] — alpha, 2026-12-16

- O golem de ferro sobe degrau de 2 blocos pulando e não fica mais preso na água: sobe à tona, vai à margem e, se não sair, põe gelo embaixo dele e pula para fora (Regra 500).

## [0.4.246] — candidata local, 2026-12-16

- O clérigo do jogo cura quem está a até 5 blocos dele: o jogador ganha um coração e um ponto de fome por segundo, e golens e animais ficam com a vida cheia (Regra 499).

## [0.4.245] — candidata local, 2026-12-16

Correções do jogo da 0.4.244 (ADR-083).

- O nivelamento não soterra mais aldeão, animal nem jogador (Regra 488).
- O aterro não tapa a escada da mina, e a escada alagada seca inteira (Regras 489 e 490).
- Cada arco de mina tem o seu mineiro (Regra 491).
- A rua do grafo fica reta: saem as subidas que voltam ao mesmo nível em até 4 blocos, e a vila com mais de 512 blocos de lado também é nivelada (Regras 492 a 494).
- O caminho fora da linha do grafo vira solo do bioma, também o da vila gerada. O que o jogador pôs fica (Regra 495).
- A fazenda grande tem composteira na borda, duas tochas em quinas opostas e quatro lavouras em partes iguais (Regra 496).
- O carpinteiro usa a tora dos armazéns, e o lenhador volta a receber pedido (Regra 497).
- Árvore começada cai inteira, e o tronco pendurado no ar é derrubado (Regra 498).

## [0.4.244] — candidata local, 2026-12-15

- A oficina começa o pedido na hora em que o artesão o recebe, sem esperar o ciclo de 30 s (Regra 483, ADR-082).
- O pedido sem material espera na fila, deixa passar o de trás em todo ofício menos na obra, e volta quando o material chega. O estoque não gasta o material que outro pedido espera. A peça entregue à obra conta como pedido com resultado (Regra 484).
- Cada oficina mantém um pedido de estoque por artesão, e o seguinte nasce quando um termina (Regra 485).
- Só o pedido de tábua serra tora, até a quantidade pedida (Regra 486).
- `VC_TIME`: o pedido na mão do colega não conta como demanda; havendo só pedido sem material, o ofício conta como bloqueado (Regra 487). As porcentagens não se comparam diretamente com as das versões anteriores.

## [0.4.243] — alpha, 2026-12-14

- O Marcador de Entrada da Vila registra a extremidade de uma passagem feita pelo jogador. A vila liga a entrada ao grafo quando encontra piso seco e transitável em até 32 passos. A ligação acompanha o estado do piso (Regra 482, ADR-065).
- Em ramal marcado, o próximo trecho da rota longa usa a altura do tabuleiro e a navegação aplica o custo de rua no piso registrado.
- Receita do marcador: uma barra de cobre e um papel, em qualquer posição.

## [0.4.242] — candidata local, 2026-12-13

- O ciclo da vila repõe mudas quando o bosque do lenhador está incompleto. O lenhador procura outro lado acessível da árvore antes de recorrer ao desvio (Regras 409 e 473).
- A obra prioriza as tarefas de suprimento das peças adiadas, inclusive as que dependem de toras de acácia. O construtor procura uma entrada alcançável na área da obra e reconhece peças já assentadas, inclusive os equivalentes aceitos pela planta (Regra 51, ADR-040).

## [0.4.241] — candidata local, 2026-12-13

- O pastor encurta a guia para dois blocos antes de atravessar para o curral. Se a passagem travar, o salto procura um pouso livre dentro do cercado (Regras 452 e 479).
- Faltas de solo, arenito, pedregulho e minerais podem usar trocas 1:1 do estoque físico (Regra 480).
- Profissionais que passam dois minutos livres podem nivelar o terreno em turnos de pelo menos doze minutos (Regra 481).

## [0.4.240] — candidata local, 2026-12-13

- O mineiro abaixo da boca usa os trechos abertos da escadaria circular para sair quando recebe trabalho acima e fora da mina (ADR-080).
- O Zelador inicia cada coluna pela posição em que está. Pode começar pelo trecho próximo do ramal do arco mesmo quando a lista do grafo começa longe. No deslocamento, usa os trechos encontrados pela navegação (Regras 330 e 386).

## [0.4.239] — candidata local, 2026-12-13

- O mineiro se aproxima pelo vão do arco antes dos primeiros cortes da mina, mesmo quando parte de um trecho mais baixo da superfície (Regras 119 e 302).
- O Zelador calça as colunas de pedra do pátio previstas para ligar a rua ao arco. O grafo reconhece o piso assentado na leitura seguinte (Regras 293 e 386).

## [0.4.238] — candidata local, 2026-12-13

- O mineiro percorre faixas conectadas da escadaria circular em trechos curtos, na descida e na volta à superfície (Regras 119 e 468).
- O grafo de ruas planeja o ramal da casa do mineiro ao arco pelo mesmo traçador e com as mesmas regras de calçamento das ruas (Regra 386).

## [0.4.237] — candidata local, 2026-12-13

- Um braço de rua bloqueado pode encontrar sua ponta em um desvio lateral na borda. Pontas soltas no interior continuam sendo podadas.
- O Zelador revalida as colunas que escolhe e recolhe ressaltos compatíveis com o plano do terreno. Um aldeão distante deixa a sobra na fila.
- Fazendeiros colhem melancia e abóbora ligadas à haste e guardam os frutos em baús. Sementes desses frutos são plantadas em canteiros aptos das fazendas prontas.

## [0.4.236] — candidata local, 2026-12-13

- Se um passo do desvio da mina fica bloqueado, o mineiro recalcula dos pés atuais. Uma rota segura mantém o pedido com o mineiro.
- Inclui o despacho de materiais equivalentes da 0.4.235.

## [0.4.235] — candidata local, 2026-12-13

- O despacho da obra considera as rotas dos materiais equivalentes que o construtor pode usar. A demanda de fabricação acompanha a rota escolhida para a peça que bloqueia a obra.
- Receber um equivalente encerra a espera da peça. A contingência do ciclo registra o projeto, um caminho de insumos bloqueado ou as tarefas abertas da rota.

## [0.4.234] — candidata local, 2026-12-13

- O bunker nasce com laterais, cantos, fundo, teto e piso fechados. A única entrada é a porta de madeira do salão.
- A mina verifica a sala inteira antes de abrir a parede. Os mineiros preservam os blocos do bunker, mesmo quando contêm minério ou já eram alvo de uma tarefa.

## [0.4.233] — candidata local, 2026-12-12

- O bunker da frente reserva quatro camas. A primeira verificação funciona também em minas antigas. O mineiro ameaçado procura abrigo e a porta fecha após a passagem.
- Crianças ficam fora da rota de entrada. Adultos na mina não iniciam cortejo.
- Mineiros na mesma mina podem recolher minério exposto em frentes distintas. O caminho usa trechos abertos da galeria. A meta considera o recurso entregue no baú durante o mesmo pedido.

## [0.4.230] — 2026-12-11

Inclui a 0.4.224 a 0.4.229, que não tiveram release própria. As versões 0.4.193 a 0.4.223 chegaram à `main` pelos
PRs #145 a #148 sem entrada aqui; o detalhe delas está no `docs/archive/technical/Development-Log.md` e nos PRs.

- Mina circular (ADR-079): a mina nova desce em escadaria circular de 13 de largura com pilar de 7 e quatro salões por
  nível (Regras 465 e 468, 0.4.224); a boca desce reta 3 x 3 antes de girar (0.4.225); o anel de luz da tocha não cai
  dentro da mina e o mineiro atravessa bloco de luz (Regra 467, 0.4.226); o mineiro desce e sobe a escadaria trecho a
  trecho desde o 1º nível, sem cavar atalho fora do plano (0.4.227).
- A obra vem antes do produto de valor: o pedreiro quebra pedra no pedregulho que falta à obra; todo ofício guarda o cru
  que a obra vai pôr; a reserva geral de cru sobe de 16 para 32 (Regras 469 e 470, 0.4.228).
- A base de uma obra só é julgada antes da primeira peça: o botão substituto da casa de ferramenteiro do deserto não faz
  mais a obra começada ser largada (Regra 471, 0.4.229).
- O mineiro e o lenhador começam na casa do ofício; o bosque do lenhador nasce depois da casa, com 17 árvores sorteadas;
  a cada 7 dias o lenhador planta uma muda em volta da casa, em lugar seguro (Regras 472 a 474, 0.4.230).

## [0.4.192] — candidata local, 2026-12-09

- Não sobra tronco (Regra 431, V2): a folha da copa que encosta numa obra, numa peça da vila ou numa rua fica onde
  está, mas não impede mais que o tronco inteiro seja cortado. Na taiga um abeto assim recusava o mesmo lote sem fim.
- `/vc grafos ligar|desligar` liga ou desliga de uma vez o sinalizador de lotes e zonas livres, o grafo da vila e o
  grafo da mina (Regra 430). Os comandos de cada um continuam.
- Aldeão da colônia conversa só na reunião da praça (Regra 429): das 10.000 às 11.000, e só com outro da colônia. Fora
  disso não vai atrás de ninguém e fica no trabalho. Aldeão que não é do mod conversa como no Vanilla, mas só com outro
  que também não é do mod.
- A guarda cobre a rede inteira da mina (Regra 428, ADR-076, parte 3): a cada 200 tiques, além da escada, as galerias já
  abertas são conferidas; o chão furado é tapado e o bloco que surgiu no caminho é o próximo corte do mineiro. Só conta
  fileira que é túnel, com parede dos dois lados e teto: caverna e céu não são aterrados.

## [0.4.191] — candidata local, 2026-12-09

- A mina tem casca (Regra 427, ADR-076, parte 2). Antes de cada pedra da passagem sair, os vizinhos de fora viram parede
  de pedras mescladas (acima de y=0 pedra, pedregulho e andesito; abaixo, ardósia, pedregulho de ardósia e tufo): água,
  lava e caverna ficam do lado de fora, e o mineiro não larga mais a pedra que tinha água ao lado. Areia e cascalho da
  parede viram arenito e pedregulho. O minério que a parede troca vai para o baú do mineiro. A superfície, os baús, as
  tochas e o que a vila, a colônia ou o jogador puseram ficam como estão.

## [0.4.190] — candidata local, 2026-12-09

- A boca da mina desce por escada reta (Regra 426, ADR-076, parte 1b). Toda mina nova desce da boca por 10 degraus retos,
  3 de largura, para longe da vila; o primeiro salão fica no fim da escada, e os níveis de baixo seguem em caracol até
  o fundo. A forma fica salva. A escada que o Zelador mantém aberta na boca segue a forma da mina: as bocas antigas ficam
  em caracol.
- O nível cobre a rede: a pedra num corredor da rede, longe do salão, ainda é do nível, e o mineiro na superfície vai à
  boca e desce por ela.

## [0.4.189] — candidata local, 2026-12-09

- A mina é uma rede planejada e salva (Regra 425, ADR-076, parte 1a). Do meio de cada parede de salão sai um corredor
  3 x 3 de até 32 blocos, com duas galerias de até 16 blocos a cada 6 blocos dele, 3 blocos de rocha entre galerias.
  Cada peça fica gravada no mapa da mina, salva com o mundo, e todo salão de ramal tem a sua rede. A rede para a 2 blocos
  da escada e antes de toda célula planejada. Log: `VC_MINE_SPINE`.

## [0.4.188] — candidata local, 2026-12-08

- Lava não nasce na área da vila, em nenhuma altura (Regra 424, ADR-075). A área é a da geração da vila: as peças mais
  64 blocos, a coluna inteira. A lava funda do aquífero e das cavernas vira ar (a caverna fica), o lago de lava não nasce,
  e a lava que ainda cair na área na decoração (nascente, lago de fora, portal em ruínas) vira pedra. Só vale para chunks
  novos: o mundo já gerado guarda a lava que tem. Log: `VC_LAVA`.

## [0.4.187] — candidata local, 2026-12-08

- A escada da mina é contínua e nunca é destruída (Regra 423, ADR-074). Nenhuma galeria sai de degrau: a ronda sai do
  meio de uma parede de salão, para fora, e fica a 2 blocos da escada. O patamar de cada dobra abre logo depois do seu
  lance, então a escada tem 3 de largura o tempo todo. A escada não desvia mais de lado diante da água: veda e segue
  reta. A cada 200 tiques a escada cavada é conferida: degrau sem piso recebe o enchimento da mina, e a rocha que surgiu
  no caminho vira o próximo corte. Log: `VC_MINE_STAIR_CHECK`, `VC_MINE_ROUND depth=hall`.

## [0.4.186] — candidata local, 2026-12-08

- O mineiro nunca para de minerar (Regra 421, ADR-073). Diante da pedra que segura líquido, a escada única do topo tenta o
  desvio seco; sem desvio, veda a nascente com o enchimento da mina e corta a pedra. Só espera água da vila ou da colônia.
  Enquanto espera, o mineiro cava uma ronda de espera e a fila segue oferecendo a coleta de pedra. A meta de pedra pede o
  que cabe nos baús dos mineiros, com ou sem obra, sem o teto de uma pilha por dia. Log: `VC_MINE_STAIR_SEAL`,
  `VC_MINE_STAIR_WAIT`, `VC_MINE_ROUND depth=wait`.
- Todo caminho da mina tem 3 de largura desde a boca (Regra 422): a galeria nova só nasce onde as 3 pistas encostam numa
  passagem da mina, e a escada que gira no subsolo fica na mesma entrada.

## [0.4.185] — candidata local, 2026-12-08

- O lote livre abre a própria rua (Regra 420, ADR-072). Sem lote de frente para rua, o mapa de zonas livres faz uma
  segunda passada: aceita o retângulo livre cuja frente da porta chega a uma rua ou linha do grafo andando até 32 passos
  por chão construível (degrau de até 1 bloco). O lote fica no nível do próprio chão, e o ramal do grafo leva a rua até a
  porta. O log diz `VC_FREE_MAP ... reach=far steps=` e o diário dos lotes grava `FREE_MAP_FAR`.
- A limpeza da escada e do céu da boca da mina não apaga mais o chão posto pelo jogador (emenda da Regra 334).

## [0.4.183] — alpha, 2026-12-06

- O grafo da mina guarda as etapas, os degraus e seus apoios. A mina abre rondas a cada 20 blocos, com trechos retos e curvas. Em salões largos, a sondagem prioriza paredes seguras com minério. No fundo escavável, o grafo planeja uma rampa de saída em direção ao exterior da vila. Veja o percurso com `/vc mina grafo ligar`.
- O mineiro usa a passagem livre acima do piso registrado. Ao encontrar um acesso ocupado ou bloqueado, distingue espera, desvio e retomada da tarefa.
- Pastores reservam um animal por coleta e procuram postes externos isolados para amarrá-lo quando necessário.
- A abertura do lote limpa árvores removíveis antes de levantar a obra. A casa do lenhador procura área para o bosque no terreno seco.
- A obra põe peças temporariamente inacessíveis de lado antes de tentar de novo. A fornalha pula pedidos sem material e conta entregas parciais. O diário distingue motivos de espera, produção e tarefas do rebanho e da lavoura.
- O mapa de lotes reaproveita colunas e remove marcas repetidas. As medições e os relatórios mostram fases e motivos de devolução por ofício.

## [0.4.176] — alpha, 2026-12-05

- Atualiza o mapa de lotes por colunas alteradas e testa os formatos de construção compatíveis com o espaço e o acesso pela rua (Regra 415).
- Mostra o progresso da varredura em `/vc lotes ligar`. Pontos de recusa repetidos compartilham a mesma marca, que some em 15 segundos (Regra 408).
- Preserva a passagem da mina ao nivelar o entorno de uma obra (Regra 356).

## [0.4.175] — candidata, 2026-12-05

- Limpa o espaço da casa do mineiro antes de colocá-la. Na abertura das minas, exige apoio seco e passagem livre diante da casa (Regras 412 e 419).

## [0.4.174] — candidata, 2026-12-05

- Mantém a planta madura quando os baús não comportam a colheita. O fazendeiro tenta novamente quando houver espaço.

## [0.4.173] — candidata, 2026-12-05

- Arredonda a margem das vilas geradas junto da água e faz uma transição até o fundo, preservando o piso das casas e ruas (ADR-063).

## [0.4.172] — candidata, 2026-12-05

- Pausa os animais do curral durante a entrega, até o pastor soltar a guia e fechar a porteira. Amplia currais nas marcas de 20 e 40 construções prontas.

## [0.4.171] — candidata, 2026-12-04

- Após 25 construções prontas, permite uma obra na divisa com segundo arco de mina, piso sólido sob a abertura e casa para o mineiro que usa a frente (Regra 419).

## [0.4.170] — candidata, 2026-12-04

### Corrigido
- A cerca do curral fica inteira: flor, folha natural e cogumelo pequeno no lugar de uma peça dão lugar a ela, e sob a cerca e a porteira do curral o chão natural também sai. Cerca de curral nunca é dada como posta sem estar de pé. No jogo da 0.4.155 o curral grande fechou com 283 de 297 peças e ficou aberto ao lado da porteira (Regra 416).
- A porteira fica fechada enquanto o pastor pula a cerca; só abre com ele dentro e o animal na frente, depois de mandar para o fundo os animais de dentro a até 8 blocos dela, e fecha de novo após 5 segundos sem entrada. No jogo da 0.4.160 houve 9 fugas pela porteira aberta durante o pulo (Regra 417).
- O animal que não sai do bloco na corda salta uns 3 blocos para cima, numa diagonal sorteada, a cada 10 puxadas; depois de 3 saltos sem avançar, vai para o lado do pastor. No jogo da 0.4.166 uma ovelha ficou 17 minutos presa na corda (Regra 418).

### Adicionado
- A ronda do pastor repõe a cerca e a porteira que faltam nos currais prontos da colônia; sem peça nos baús, ela surge com registro de falta `PEN_REPAIR` (Regra 416).
- Linhas `VC_PEN_FENCE_GAP`, `VC_PEN_REPAIR`, `VC_PEN_GATE_CLEAR`, `VC_HERD_HOP` e o evento `GATE_RETRY` no diário do rebanho (Regras 416 a 418).

## [0.4.169] — candidata, 2026-12-04

### Mudado
- A busca de lote começa pelo mapa de zonas livres: uma leitura em paralelo marca na caixa da vila as linhas do grafo, as construções com a folga de 3 blocos, as peças da vila gerada, a água e o chão que não serve, e a busca testa só retângulos inteiros livres, de frente para uma rua a até 3 blocos. Sem mapa pronto ou sem lote nele, segue a busca pela beira das ruas. No jogo da 0.4.167 a busca antiga testou 40.492 lotes e aceitou 2 (Regra 415, ADR-071).

### Adicionado
- `VC_FREE_MAP` ao selar o mapa (livres e por que o resto não) e a cada lote achado por ele; diário dos lotes `FREE_MAP`; grade ciano das zonas livres em `/vc lotes ligar` (Regra 415).

## [0.4.168] — candidata, 2026-12-03

### Mudado
- A casa grande nasce perto das casas da vila: depois da faixa de altura, a busca prefere a faixa de distância mais perto, de 16 em 16 anéis, e só dentro dela o lote plano e sem mato. No jogo da 0.4.166 ela nasceu a ~105 blocos das casas (Regra 414, ADR-070).

### Adicionado
- A busca da casa grande grava no diário dos lotes (`BIG_HOUSE`: as 500 recusas mais perto, o aceito e o separado por água) e escreve `VC_BIGHOUSE_LOT` com a distância escolhida (Regra 414).

## [0.4.167] — candidata, 2026-12-03

### Corrigido
- A primeira medida da vila parte do sino: soma a vila gerada que alcança o sino, o meio das construções, as construções com a folga de cada uma e o próprio sino. No jogo da 0.4.166 a caixa foi medida em volta da casa grande, a 140 blocos, e o sino e a vila do jogo ficaram fora (Regra 413, ADR-069).

### Adicionado
- O arco da mina e o pátio dele fazem a área da vila crescer, sem folga (Regra 413).
- `VC_AREA` no fim de cada fundação: confere se o sino, as construções, o arco e o pátio da mina e a vila gerada cabem na área, e lista o que ficou fora (Regra 413).

## [0.4.166] — candidata, 2026-12-03

### Mudado
- O arco da mina e a casa do mineiro nascem juntos, de um molde só (`mine_camp`, montado por `scripts/compose_mine_camp.py`): a casa colada no arco, do lado oposto ao baú, com o piso no nível do chão do arco e a porta na fileira dele. A boca da fundação só nasce onde a casa cabe ao lado; sem lugar, a casa segue como obra (Regra 412, ADR-068). No jogo da 0.4.165 a casa ficou 3 e 7 blocos abaixo da boca, a 10–12 blocos dela.
- A casa do lenhador nasce na borda da vila: o lote é procurado da beira da caixa até 10 blocos para fora, a começar pelo meio do lado mais longe da mina, e só sem lugar ali para dentro, até a metade do caminho para o centro; nunca no centro nem a menos de 4 blocos de casa, rua ou poço da vila (`EdgeLotSearch`, `VC_EDGE_LOT`, Regra 411, ADR-068). Antes a busca partia de um ponto 8 blocos para dentro da borda e descartava todo lote que saísse da caixa: no jogo da 0.4.165 a casa não nasceu em nenhuma das duas vilas.

## [0.4.165] — candidata, 2026-12-03

### Adicionado
- O diário dos lotes: cada lote que a vila testa vai para `logs/villagecolony-lots-<sessão>.jsonl` com a busca e de onde ela partiu, o canto, o tamanho, o desfecho, a coluna que decidiu, o bloco dela e o detalhe. `scripts/lot_report.py`, também no `game_report.py`, lista os problemas a partir das recusas perto do centro (Regra 407).
- `/vc lotes ligar` e `/vc lotes desligar`: partículas, só para quem liga, mostram o último lote testado, a partida da busca, cada recusa recente na coluna culpada com a cor do motivo e os lotes aceitos em verde (Regra 408).
- A casa do lenhador nasce com a vila: na fundação, pronta, com cama e baú, dentro da caixa no lado mais longe da mina, com 12 árvores em volta sem copa tocando copa nem a casa; o lenhador dorme nela (Regra 409).
- O lenhador corta primeiro as árvores do bosque da casa dele (Regra 410).

### Removido
- A casa do lenhador pedida por árvore longe da cama (Regra 387): abria a casa a 82 blocos do centro, junto de uma árvore solta. Substituída pela 409.

## [0.4.164] — candidata, 2026-12-03

### Adicionado
- A casa do lenhador na borda: quando a árvore em curso fica a mais de 30 blocos da cama dele, a vila abre uma casa na borda do lado dessa árvore, e ele passa a dormir nela (Regra 387, feita em 26-11 e até agora fora do JAR).
- `VC_LUMBER_HOME`: árvore longe, distância até a cama, ponto da borda e desfecho da busca da casa, só quando muda (Regra 387).

## [0.4.163] — candidata, 2026-12-03

### Corrigido
- A copa de uma árvore acima da porteira não esconde mais o curral: os animais de dentro deixam de virar desgarrados (Regra 406).

### Mudou
- `VC_PENS` ganha `covered_gates=`: quantas porteiras sob telhado a leitura dos currais não alcança (Regra 406).

### Verificação
- `ShepherdRoundGameTest` força o próprio chão e espera as entidades ativas antes de montar o curral; a ovelha de fora deixava de ser achada quando a arena vizinha não mantinha o chunk ativo.

## [0.4.162] — candidata, 2026-12-03

### Corrigido
- O pastor com um animal na corda segue até o curral também de noite, e a noite não o leva para a cama com o animal (Regra 403).
- O mineiro contratado passa na hora para a cama junto da mina, sem esperar o amanhecer (Regra 405).

### Mudou
- Com a obra aberta pedindo tora, o lenhador corta a árvore mais perto dele, e não a do miolo (Regra 404).
- A escada da mina que espera por líquido diz qual líquido e em que bloco (Regra 405).

## [0.4.161] — candidata, 2026-12-03

### Corrigido
- O fazendeiro e o pedreiro não são mais chamados de volta dentro da vila: a coleira conta da área da vila, com 8 blocos de margem e 16 além dela, e não mais 48 blocos da cama (Regra 399).
- O mapa de alcance não parte mais de cima do sino (Regra 402).
- A tábua no alto de um telhado não entra mais no mapa de ruas (emenda da Regra 398).

### Mudou
- O pedreiro faz areia com a terra que sobra nos baús, duas para uma, antes de moer pedregulho; 64 terras ficam para o Zelador (Regra 400).
- Cada contratação gera uma linha `VC_HIRED`: quem, qual ofício, o ofício Vanilla de antes e o motivo (Regra 401).

## [0.4.160] — candidata, 2026-12-03

### Corrigido
- O piso de tábua dentro das casas não entra mais no mapa de ruas. No jogo de 12-02, o meio de 6 casas da vila gerada aparecia como pedaço de rua solto (`part:1` no `VC_ROAD_GRAPH`). Nada muda no mundo (Regra 398).

## [0.4.159] — candidata, 2026-12-02

### Mudou
- A casa grande nova (`BigHouseMOD`) tem porta dupla: duas folhas lado a lado, cada uma abrindo para um lado. Os dois blocos atrás da porta ficam livres; o baú do aldeão A e o do carpinteiro foram para o lado da cabeceira, contra a parede. Continuam 7 camas e 7 baús. A casa que já está de pé não muda (Regra 397).

## [0.4.158] — candidata, 2026-12-02

### Corrigido
- A vila com nitwits ganha os 8 ofícios na fundação: o nitwit não conta como adulto para os nascimentos nem para as vagas (Regra 396). No jogo de 12-02 a vila ficou sem construtor e sem fazendeiro.

### Mudou
- `VC_HIRING` diz quais dos 8 ofícios faltam quando não há candidato, só quando a falta muda (Regra 396).

## [0.4.157] — candidata, 2026-12-02

### Corrigido
- Os degraus de pedregulho do desvio saem depois de um dia também quando o mundo foi fechado e reaberto: a lista vai para o save (Regra 395, emenda da Regra 377).
- O desvio não termina mais num telhado (`VC_DETOUR_ROOF_REFUSED`, Regra 395).

### Mudou
- Toda pedra criada sem sair do baú vai para o log (`VC_STONE_CREATED`) e para o diário dos blocos (Regra 395).

## [0.4.156] — candidata, 2026-12-02

### Mudou
- O centro da vila é o lugar do sino e não muda mais (Regra 393, ADR-066). Com dois sinos, vale o mais perto do meio das camas; vila sem sino ganha um no chão livre a céu aberto. A colônia gravada antes é ancorada uma vez (`VC_BELL_CENTER`, `VC_BELL_PLACED`).

### Corrigido
- O telhado não é mais origem nem lugar alcançável do mapa de alcance (Regra 394): o mineiro não escolhe acesso da mina no telhado nem põe degraus até ele, e o aviso "0 de N alcançáveis" não aparece por causa do centro dentro de um morro.

## [0.4.155] — candidata, 2026-11-27

H5, item 6 (casas de ofício, mínimo de esforço). Regra 392.

- Lenhador, pedreiro, fundidor, carpinteiro, fazendeiro, pastor e Zelador têm a casa `majest_<ofício>`, cópia da casa do mineiro em todo estilo; entra na vaga da casa de ofício, que aceita `majest_` ao lado de `trade_` (`TradeHouseModelsTest`).
- A casa pronta ganha o quadro com o ícone do ofício na parede de fora, acima da porta (`TradeHouseSignGameTest`, `VC_TRADE_HOUSE_SIGN`).
- O titular dorme nela só pela troca de cama da Regra 74; cada casa terá modelo próprio depois.

## [0.4.154] — candidata, 2026-11-27

L3 🅱️ do jogo da 0.4.150 (o chão que subia e descia). Regra 391, emenda da Regra 357.

- O plano de alturas é a única régua: o vão entre as casas não mexe na coluna que o plano cobre (`BuildingGapsGameTest`).
- O Zelador anda até a coluna do plano e a nivela, uma por passada de 10 segundos, só quando não está calçando; escolhe a mais perto dentro da mesma prioridade da fila, e desiste depois de 1 minuto sem chegar (`GradeWorkGameTest`).
- No diário dos blocos, cada nivelador tem seu nome: `plano_alturas`, `vao_casas`, `nivelamento`.
- O plano anda mais devagar: antes eram até 16 colunas por passada, de longe.

## [0.4.153] — candidata, 2026-11-27

ADR-065, etapa 2, do jogo da 0.4.150 (L1 🅲 e L2). Regra 390, emendas das Regras 186 e 242.

- No modo `vizinhanca`, o Zelador só calça ligação travada ou já calçada (`LockedStepsTest`).
- A limpeza só devolve ao solo o caminho que a colônia calçou (as colunas vão para o save, `roadLaid`), e só depois de 2 dias de jogo fora de toda linha; o do jogador e o da vila gerada ficam (`RoadGraphSaveTest`, `PathTrimKeeperGameTest`).
- Quem limpa é o Zelador: ele anda até a coluna e troca um bloco por passada de 10 segundos, só quando não está calçando; cada troca vai para o diário dos blocos como `limpeza`.
- O caminho calçado antes desta versão não está na lista e não é limpo. O plano de alturas ainda troca blocos de longe.

## [0.4.152] — candidata, 2026-11-27

M1 🅲 do jogo da 0.4.151 (linhas duplas lado a lado no modo `vizinhanca`). Regra 389, emenda da ADR-065 e da Regra 320. Vale só no modo `vizinhanca`.

- A malha de cidade: quatro ruas retas saem do centro nos eixos, até a entrada mais distante de cada lado; a que não passa encurta de 8 em 8 (`CityStreetsTest`).
- Cada entrada liga em reta à linha mais perto na mesma coluna ou linha; se a reta não passa, desvia até o mesmo ponto; sem reta, liga ao ponto mais perto da rede.
- Nunca duas linhas lado a lado: no traçado, a coluna da rede custa ×0,1, a encostada de lado +4 e a curva +2 (`StreetRouter`).
- A rua do lado com mais recusas de lote cresce 16 blocos quando a busca dá a volta sem lote, uma vez por dia (`StreetGrowthTest`).
- Saem a vizinhança relativa e a ponta que andava 1 bloco por dia.

## [0.4.151] — candidata, 2026-11-27

ADR-065, etapa 1, do jogo da 0.4.150 (L4). Regra 388. Vale só no modo `vizinhanca` do grafo (`/vc grafo modo vizinhanca`); o modo `atual` segue o padrão até a etapa 4.

- Cada ligação do grafo guarda o traçado e o estado: planejada, travada depois de 3 montagens iguais, calçada quando o mundo tem caminho em toda coluna, ou falhou com o motivo (`closed`, `exhausted`) (`RoadEdgeStateTest`).
- A ligação que falha não é tentada de novo em toda leitura; só quando um bloco muda dentro da caixa da busca. Antes, cada porta sem passagem custava 3 buscas de até 8.000 colunas por leitura.
- A ligação que esperou a vez sai no log como `queued=`, e não como porta solta.
- As ligações vão para o save ao lado do grafo, e reabrir o mundo não as refaz (`RoadGraphSaveTest`, `PlannedGraphReopenGameTest`).
- Pesquisa do grafo (`docs/research/2026-11-26-grafo-de-um-modo.md`) e ADR-065: um modo só, árvore que cresce, ponta por recusa de lote.

## [0.4.150] — candidata, 2026-11-26

Do jogo da 0.4.148 na planície: parte do K3 🅲, K4 🅱️ e K5 🅱️. Regras 383 a 386. O Zelador andar até o bloco e mexer em um por vez (o resto do K3) e a casa do lenhador na borda (K7) ficam para depois; o K7 está guardado na branch `wip/k7-casa-do-lenhador`, sem a suíte inteira rodada.

- O ofício não troca: quem já tem profissão não recebe outra, e a troca que acontecer mesmo assim sai no log como `VC_PROFESSION_CHANGE` (Regra 383, `ProfessionLockTest`).
- O diário dos blocos: cada bloco que o jogador e o mod mudam vai para `logs/villagecolony-blocks-<sessão>.jsonl`, e `scripts/block_report.py` conta por quem e lista os blocos que os dois mexeram (Regra 384, `BlockJournalTest`).
- A muda do viveiro e do bosque nasce a 5 blocos ou mais de outra muda ou tronco e a 8 ou mais de qualquer construção da colônia; o anel da borda vai até o alcance do lenhador, 64 blocos do centro, e pode sair da vila (Regra 385, `NurserySkyGameTest`).
- A porta da casa do mineiro e a entrada da mina ficam ligadas por um caminho, e esse trecho se liga à linha do grafo mais perto, a até 128 blocos. No jogo da 0.4.148 a linha estava a uns 70 blocos, acima do limite de 64, e o caminho que existia foi feito pelo jogador (Regra 386, `MineHomeWayTest`, `MineHomeWayGameTest`).

## [0.4.149] — candidata, 2026-11-26

Do jogo da 0.4.148 na planície: K1 🅰️ e K2 🅱️, que corrigem as Regras 372 e 374. Regras 381 e 382.

- A coleira da cama solta o Zelador, o pastor e o construtor, que trabalham pela vila toda, e ninguém mais é teletransportado. No jogo ela disparou 805 vezes, levou o Zelador 32 vezes para a cama e tirava o pastor da coleta com o animal na corda e a porteira aberta (emenda da Regra 372, `HomeLeashGameTest`).
- A areia e o cacto pedidos para a obra aparecem no baú do ofício, como a argila (Regra 381, `ClayOnRequestGameTest`).
- As obras voltam a sair: a plantação devida da Regra 374 passava pela frente do adiamento da 373; agora espera, e a plantação grande nasce em qualquer lote, sem o alcance do fazendeiro (emenda da Regra 374, `FirstBuildsTest`).
- A casa do fazendeiro nasce perto da plantação grande (Regra 382, `FarmerHomeTest`).

## [0.4.148] — candidata, 2026-11-26

Do jogo da 0.4.145 no deserto: J4 🅱️ (a primeira parte), J5 🅱️ e J6 🅲. Regras 377 a 380.

- O pedregulho que o aldeão põe no desvio para sair de onde ficou preso some depois de um dia de jogo, se ninguém estiver em cima; o que o jogador trocou fica (Regra 377, `TemporaryStepsGameTest`, `VC_ESCAPE_STEPS`). A casa do lenhador na borda ainda espera decisão.
- O lenhador leva o galho solto que ficou no ar e a copa que ia apodrecer da árvore que derrubou; a colheita continua contando só o tronco (Regra 378, `TreeLeftoversGameTest`; o `LumberjackGameTest` da copa de pé mudou junto).
- A água do curral grande fica fora da reta dos quatro portões, em (9, 0, 9), e ainda molha toda a plantação (Regra 379, `test_large_animal_pen`).
- A vila nasce com um casal de vaca, porco, ovelha e galinha a oeste da casa grande, e nenhuma espécie é abatida com menos de 6 adultos (Regra 380, `FoundationAnimalsGameTest`, `FlockHarvestTest`).

## [0.4.147] — candidata, 2026-11-26

Do jogo da 0.4.145 no deserto: J2 🅲 e J7. Regras 373 a 376.

- As obras voltam a sair: a plantação que não tinha lote ao alcance do fazendeiro voltava a cada minuto, achava o mesmo lote longe e apagava o cursor da busca da casa, que recomeçava do centro e nunca acabava — no jogo, 15 dias sem obra com espaço livre. Agora ela espera a busca da casa terminar (Regra 373, `FarmPostponeTest`).
- O curral grande é a primeira obra da vila e a plantação grande a segunda; depois, a cada 10 construções prontas, a vila levanta mais uma plantação grande (Regra 374, `FirstBuildsTest`).
- No fim do expediente, a linha `VC_LOT_REFUSALS` diz por que os lotes do dia foram recusados, com a conta e até 5 lugares de exemplo por motivo (Regra 375, `LotRefusalsDayTest`).
- Com a obra aberta a mais de 30 blocos da cama dele, o construtor passa para a cama livre mais perto da obra, ou troca de cama com o adulto sem profissão que dorme mais perto dela (`VC_BUILDER_HOME`). Pôr cama e baú numa casa sem cama ainda não foi feito (Regra 376, `BuilderHomeGameTest`).

## [0.4.146] — candidata, 2026-11-26

Do jogo da 0.4.145 no deserto: J1 🅱️ (com o raio contado da cama) e J3 🅲. Regras 371 e 372, emenda da 335. J2, J4 a J7 vêm nas próximas versões.

- A coleira da cama: fora o mineiro e o lenhador, ninguém busca recurso de superfície a mais de 48 blocos da própria cama, e quem fica mais longe larga a tarefa e anda de volta; sem chegar mais perto em 3 passadas, é levado até a cama (`VC_LEASH`). No jogo, o fundidor foi buscar areia a mais de 150 blocos e ficou preso lá o jogo todo (Regra 372, `HomeLeashGameTest`).
- A entrada da mina volta ao grafo depois que a mina desce um nível: o pátio da boca era procurado na altura do fundo. A frente de cada porta perto da boca (a casa do mineiro) e as colunas em volta não são folga da boca para o grafo; o caracol da escada continua fechado (Regra 371, `MineYardGameTest`).
- Na casa de meio-andar, só a porta mais baixa vira entrada do grafo: o cartógrafo do deserto tinha um nó da porta de cima (emenda da Regra 335, `DoorFrontsGameTest`).

## [0.4.145] — candidata, 2026-11-26

Do H5 do jogo da 0.4.143 (o pastor preso no térreo da casa grande), etapa 1 do desenho das casas de ofício (`docs/superpowers/specs/2026-11-26-casas-de-oficio-design.md`). Regras 369 e 370.

- A casa grande da vila nova é refeita: 2 blocos mais funda (9 × 12 × 11), piso de tijolo de pedra no lugar do chão com a porta logo acima, escada com o piso de cima aberto sobre os três degraus e sem corrimão, piso de cima inteiro, 4 tochas por dentro e 7 camas e 7 baús, cada baú encostado em parede e tudo alcançável a pé da porta. A planta sai de `scripts/houses/gen_big_house.py`, que só grava se `scripts/houses/house_rules.py` não achar problema. A casa grande já de pé no mundo não muda; a inacabada de um save antigo retoma pela planta nova (Regra 369, `test_house_rules`, `BigHouseModBlueprintGameTest`).
- O baú que o mod põe ao lado de uma cama nunca tira de quem entra pela porta o acesso a uma cama ou à frente de outro baú (Regra 370, `ChestPassageGameTest`).
- Com baú ao lado de cada cama na casa grande, o fazendeiro sem cama passa a ganhar a cama livre de um morador morto; ninguém nasce no lugar do morto (`VillageFoundationGameTest`).

## [0.4.144] — candidata, 2026-11-25

Do jogo da 0.4.143 no deserto: H1 🅲, H2 🅱️, H3 🅰️ e H4 🅱️. Regras 365 a 368. O H5 (o pastor preso e a manutenção do fundidor e do carpinteiro) ficou diagnosticado e espera a escolha do autor.

- O viveiro do lenhador e o bosque só nascem a céu aberto: no jogo, o lenhador plantou carvalho em terra enraizada dentro do túnel da mina (Regra 365, `NurserySkyGameTest`).
- A porta que olha para fora não leva o nó de entrada para trás da casa: a busca anda pelos dois lados da porta e fica com o que sai com menos passos; a laje dupla da parede deixou de contar como degrau (Regra 366, `DoorFrontsGameTest`).
- Toda entrada de construção (porta, plantação, curral, mina) se liga ao grafo em toda releitura, sem esperar a vez da busca cara; com uma busca por releitura, as entradas se revezavam e o grafo trocava de forma. A entrada que fica solta diz o motivo de cada coluna bloqueada em volta (Regra 367, `RoadLinesDoorsTest`).
- A faixa em volta da obra aberta fica na altura do chão em volta, e não na base da planta: o Zelador cavava uma vala de 2 em volta da obra. A cova natural de 2 ou mais perto das construções entra no plano de alturas para ser enchida (Regra 368, `OpenSiteRingGameTest`).

## [0.4.143] — candidata, 2026-11-25

- A obra nova volta a cuidar do terreno dela como antes: o alisamento em volta na abertura (Regra 297) voltou, a pedido do autor antes do jogo. A Regra 364 continua para o Zelador: ele só sobe ou desce chão natural, e a rua e o caminho ficam onde estão.

## [0.4.142] — candidata, 2026-11-25

Do jogo da 0.4.141 no deserto: G1 🅲, N2 🅲 (com a calçada e o lote) e N4 🅲. Regras 362, 363 e 364.

- O composter e os outros blocos de trabalho não contam como telhado, e o fazendeiro não escolhe ficar em cima deles; a terceira descida seguida do mesmo telhado põe o aldeão no chão e solta a tarefa (`VC_ROOF_LOOP`). No jogo, o fazendeiro pulou 32 vezes do composter (Regra 362, `RoofDescentGameTest`).
- Todo aterro usa o chão do bioma: arenito debaixo de areia, terra debaixo de grama; a geração aterra o chunk todo de água com o chão do bioma, e não com grama. O Zelador devolve a areia à terra que ficou no deserto (`VC_SOIL_RESTORE`) (Regra 363, `BiomeSoilGameTest`).
- Só o Zelador muda o terreno depois da geração, além do lote e do corredor da obra; ele só sobe ou desce chão natural, e a rua e o caminho ficam onde estão — antes, o arenito liso da rua era copiado para o alto. A abertura da obra não alisa mais o chão em volta (Regra 364, `StreetKeptGameTest`).

## [0.4.141] — candidata, 2026-11-25

Medição do terreno da vila (ADR-064, etapa 1 do programa 🅲). Regra 361. Não muda nada no jogo.

- A colônia grava uma foto do terreno em `logs/villagecolony-terrain-<colônia>-<rótulo>.json.gz`: ao medir a vila (`start`), no fim do expediente (`day<N>`), em `/vc salvar` e ao fechar o servidor (`last`). Cada coluna da caixa da vila mais 16 leva a altura, o bloco, o tipo, quem mexeu desde que o servidor abriu e a altura-alvo do plano; mais as estruturas, as portas e as bocas da mina (`TerrainSnapshotGameTest`).
- `scripts/terrain_report.py` compara a primeira foto com a última: acesso a pé do centro com degrau de até 1, degraus maiores que 1, lados alcançados de cada estrutura, terra mexida por quem, o que o jogador quis (passagem aberta ou fechada, desnível, mod desfeito, aplainado) e o mapa em PNG. O `game_report.py` ganhou a seção "Terreno (ADR-064)".
- `scripts/research/save_to_terrain.py` faz a foto a partir do save, para os jogos de antes.

## [0.4.140] — candidata, 2026-11-25

Do jogo da 0.4.139 (dois mundos no deserto), escolhas E1 🅰️, E2 🅲 e E4 🅱️. Regras 358, 359 e 360.

- O Zelador que está calçando também limpa a porta tapada e a escada da mina e leva o plano de alturas adiante, no mesmo orçamento do dia. No jogo, o plano rodou 3 vezes em 45 minutos porque a calçada tirava a vez (Regra 358, `GroundKeeperPavingGameTest`).
- A boca da mina nasce no chão aberto para o céu e alcançado a pé da vila: a busca na faixa da borda ficou mais densa (1, 3 e 5 blocos para dentro, a cada 3), olha até 32 acima do centro e pula o oco de caverna com morro por cima. O Zelador tira o chão natural por cima da boca, até 6 acima, sem tocar no arco. `VC_MINE_MOUTH` mostra a altura, os blocos por cima e se foi alcançada a pé (Regra 359, `MineMouthSurfaceGameTest`).
- O nó de entrada da porta sem saída reta (quintal murado ou frente tapada por areia) fica na frente dela, e não no vão do quintal nem ao lado; o da plantação fica no meio do lado mais perto da rua, e não na quina (Regra 360, emenda as Regras 184 e 223; `DoorFrontsGameTest`, `RoadRulesGameTest`).

## [0.4.139] — candidata, 2026-11-25

Plano de alturas da vila (ADR-063), fase 3: o Zelador mexe no chão. Regra 357.

- O Zelador leva cada coluna da caixa da vila à altura do plano, nesta ordem: frente de porta, caminho, faixa em volta das estruturas, calombo e buraco pequenos, o resto. Substitui a fila de quadrados (Regra 323) e o alisamento em volta da casa pronta (Regra 297).
- O plano corta calombos e tapa buracos de até 4 colunas e anda até o chão sem abrir degrau maior que 1 (corte mínimo); fora da caixa da vila nada muda.
- O trabalho do dia cresce com o atraso: 256 colunas mais 1 a cada 4 pendentes, até 1.024. Com o atraso parado 3 dias, a vila abre a segunda vaga de Zelador (`GradeCrew`); a linha `VC_GRADE` mostra `keepers=`.
- `GradeWorkGameTest`: do alto de um paredão de 3 até a porta da casa embaixo, a pé, com degrau de no máximo 1.

## [0.4.138] — candidata, 2026-11-25

Plano de alturas da vila (ADR-063, G5 do jogo da 0.4.136), fases 1 e 2: só lê, nenhum bloco muda.

- `GradePlan` calcula a altura-alvo de cada coluna: envelope das âncoras contornando o que fica fora, degrau de no máximo 1, caminho plano onde cabe e os conflitos entre âncoras (`GradePlanTest`, `GradePlanProperties` com jqwik).
- `GradeSurvey` lê o mundo para o plano: fora a pegada das construções e das peças da vila, a boca da mina, o chão do jogador, a água e o que não é chão; âncora a frente de cada porta, a faixa em volta de cada estrutura (2 blocos no curral grande) e a borda; caminho o bloco de caminho e de rua.
- No fim do expediente sai a linha `VC_GRADE` (colunas, âncoras, portas, fora, caminho, degraus maiores que 1, colunas a mexer, conflitos, ms), e o `game_report.py` ganhou a seção "Plano de alturas".

## [0.4.137] — candidata, 2026-11-25

Do jogo da 0.4.136 no deserto (G2 🅲: fazenda voando, porta do mineiro tapada por areia, boca da mina fechada). Regra 356.

- O nivelamento não corta nem aterra a coluna com construção da colônia acima dela, até 16 blocos (`under_building` no `VC_SMOOTH`). Antes, a conferência só olhava a faixa entre o topo e o alvo da coluna.
- A folga da boca da mina (`mine_mouth`) vale também em volta da boca da superfície, guardada pelo arco e pela escada enquanto a colônia tem mina; o caminho olha só as bocas da própria colônia. As guardas do nivelamento, do terreno e do caminho usavam só a entrada do nível atual, que se afasta da boca quando a mina desce.
- O pátio da boca refeito nunca põe pedra no caracol do primeiro nível. Com areia dentro, a escada não parecia aberta e era selada.
- O Zelador começa o dia limpando a porta térrea tapada por chão natural (altura da porta e da cabeça, 2 colunas de fora, com a areia de cima) e, com a mina abaixo do primeiro nível, o caracol da boca (`VC_DOOR_CLEAR`, `VC_MINE_STAIR_CLEAR`).
- O vão sob a construção pronta da colônia é aterrado como o da peça da vila (Regra 304), de baixo para cima, para a areia não cair.

## [0.4.136] — candidata, 2026-11-25

- O pastor que entrou no cercado para tosquiar não é tirado pelo socorro do curral por até 30 segundos (Regra 355); passado o prazo, ou sem a tosquia reservada, o socorro age como antes. `VC_PEN_WORKING` registra início e fim do prazo. O N05 (`ShepherdGameTest.theShepherdOnlyShearsAfterReachingTheSheep`) caía quando o socorro pegava o pastor recém-pousado no cercado.
- `ShepherdGameTest` registra cada troca de tarefa e de condução do pastor no histórico da falha.
- `MineStepDownGameTest.theMinerDigsTheStairsDownFromTheMouth` repõe o expediente a cada tique e registra hora, expediente, altura e tarefa a cada 100 tiques: com a noite posta por outro lote no meio, o mineiro ficava na boca (mesma falha do CI).
- N26 (`PenTetherGameTest.theAnimalWalksFromASideLedgeThroughTheGate`) mede "dentro do curral" pelo bloco da vaca: `ShepherdPens.isInside` também exige folga da porteira, e a vaca encostada por dentro na porteira fechada contava como fora. A falha registra o primeiro tique sem guia fora do curral fechado.

## [0.4.135] — candidata, 2026-11-24

- `VC_HOME_CHEST_STAY`: o baú residencial que perdeu a parede e não mudou de lugar sai no log com o motivo (lugar ocupado, sem chão, sem ar acima, baú ao lado, sem recibo e outros), uma vez por mudança de motivo. O baú segue a mesma regra de antes.
- `ColonyMergeTriggerGameTest.aVillagerWalksBetweenTheTwoOldRoadNetworks` guia o aldeão pelo destino da colônia (`WorkTargets`), como o jogo, no expediente e sobre chão firme; o teste empurrava a navegação direto e o Brain trocava o caminho no meio. O rastro `VC_TEST_MERGE_WALK` explica a próxima falha.
- `ChestPlacerGameTest.repairsAProvenChestAcrossAChunkBorder` esvazia o volume da casa antes de montá-la: a casa deslocada para cruzar a borda do chunk caía às vezes sob a barreira da arena, e o destino era recusado por não ter ar acima.

## [0.4.134] — candidata, 2026-11-24

- O pulo maior entra no pulo seguinte ao que bateu: a colisão é conferida a todo tique e vale mesmo quando a navegação largou o caminho na queda (Regra 171). Na cerca do curral, um pulo padrão perdido em vez de dois.
- `PenEscapeGameTest.normalFenceNavigationCanLeaveBeforeTheScheduledScan` cobra a saída sozinha pela cerca em até 60 tiques, sem o socorro do curral; o prazo de 39 não cabia com o pulo padrão primeiro.

## [0.4.133] — candidata, 2026-11-24

- O trecho da rede de ruas só para sobre chão de rua, caminho ou chão natural. A coluna coberta por chaminé, muro ou telhado não leva mais o aldeão de volta ao telhado de onde foi resgatado (Regras 151 e 160).
- O baú residencial com recibo pode migrar para uma parede no chunk vizinho, desde que carregado (PR #106).

## [0.4.131] — candidata, 2026-11-24

- Em obras novas ou retomadas do curral grande, o piso de circulação é moldado em grama, inclusive sobre areia e arenito do deserto. Os canteiros e os pontos de água seguem a planta.

## [0.4.130] — candidata, 2026-11-24

- Uma placa externa lista os moradores que têm cama atribuída na casa. A lista muda quando os aldeões trocam de cama.
- Nas casas pequenas, o quadro do baú usa uma face livre voltada ao centro. O mod pode mover um baú residencial que perdeu a parede de apoio quando a origem é comprovada e há destino seguro. A mudança conserva o inventário e a associação do aldeão.

## [0.4.129] — candidata, 2026-11-24

- Com o animal na guia, o pastor recalcula a rota e contorna portas abertas ou fechadas ao levar o animal ao curral.
- Durante o expediente, trabalhadores da colônia não iniciam nem participam de conversas entre aldeões. A tarefa também encerra uma conversa em curso quando começa o expediente.

## [0.4.128] — candidata, 2026-11-24

- O grafo lê o arenito das ruas Vanilla do deserto mesmo com o índice vazio. A identificação usa a peça de rua registrada no mundo e preserva o pavimento existente.
- O registro das casas colocadas inteiras na fundação aciona a releitura do grafo.

## [0.4.127] — candidata, 2026-11-24

- Curral grande prioritário para qualquer espécie, sem limite de animais imposto pelo mod.
- Seis currais médios temáticos com 10×10 de grama plana, porteira única, acesso ao grafo, vegetação, iluminação e alimentação decorativa.
- Currais Vanilla mantêm o manejo padrão. O pastor conta o rebanho de todos os cercados da vila.
- Na entrega de animais largos ao curral grande ou médio, a cerca abre espaço junto à porteira e volta a conectar quando ela fecha.

## [0.4.126] — candidata, 2026-11-23

- Casas novas priorizam a porta voltada ao centro quando a rotação cabe no mesmo lote e há rua transitável diante da porta (N10).
- A varredura de moradores desconta a vaga somente quando cria um baú, evitando que tentativas anteriores sem moradia atrasem o baú de um morador elegível (N14).
- Inclui as mudanças anteriores de rebanho, resgate de telhado e salto progressivo.

## [0.4.125] — candidata, 2026-11-23

- O aldeão tenta o pulo padrão antes de qualquer pulo maior. O modificador maior só entra após colisão horizontal confirmada; resgate de encalhe e saída de curral continuam exceções.
- A regressão de degrau e cerca confirma que previsão de obstáculo não antecipa o pulo maior.

## [0.4.124] — candidata, 2026-11-23

- O pastor usa pares da mesma espécie no mesmo curral para a reprodução de animais de corte. A criação de animais soltos continua disponível antes de haver curral.
- O abate exige adultos da mesma espécie acima da meta da vila (8 ou 16). O curral da vítima precisa de pelo menos três adultos e preserva dois após o abate.
- Os logs registram coleta, entrega, entradas e saídas observadas, alimentação, nascimentos associados aos pares alimentados e mortes nos currais. Os relatórios mostram adultos e filhotes por espécie.
- A candidata inclui o resgate de telhado da 0.4.123. Quando o salto oferece risco de queda, o aldeão desce diretamente para um piso seguro.
- [Roteiro de jogo do rebanho e do telhado](docs/technical/Playtest-0.4.122-2026-11-23.md).

## [0.4.122] — alpha, 2026-11-22

- O grafo preserva o piso da entrada quando uma rua ocupa outro nível da mesma coluna (N12/N28).
- Na aproximação lateral, o pastor atravessa a frente da porteira para manter o animal andando na guia (N26).
- A entrega inclui as mudanças do pastor da série 0.4.119–0.4.121 e o [roteiro de confirmação em jogo](docs/releases/v0.4.122.md).

## [0.4.121] — candidata, 2026-11-22

- O abate exige três adultos da espécie no curral da vítima e preserva dois.

## [0.4.120] — candidata, 2026-11-22

- Na entrega, o pastor salta a cerca, alinha-se por dentro e segue em direção ao centro. O animal cruza a porteira na guia. O pastor libera a guia após o fechamento e salta de volta.
- O bloqueio de navegação no interior do curral também alcança aldeões sem cadastro na colônia.

## [0.4.119] — candidata, 2026-11-22

- A navegação do animal o leva até a frente da porteira enquanto ele continua na guia.
- Animais em recintos cobertos delimitados por porta ficam protegidos da coleta, da separação e do abate.
- `VC_FLOCK_HARVEST` registra espécie, posição, total de adultos da espécie e presença em curral conhecido.
- As seis notas do jogo anterior e o roteiro estão no [relatório da 0.4.118](docs/technical/Playtest-0.4.118-2026-11-22.md).

## [0.4.118] — candidata, 2026-11-22

[Notas da pré-release v0.4.118-alpha](https://github.com/LucasRiboldi/MOD-village-1.21.1/blob/main/docs/releases/v0.4.118.md).

- A placa do baú da moradia prioriza a passagem livre até a porta e pode mudar de face
  em baús antigos (N14). A candidata também inclui a reconexão da 0.4.117 (N12/N28).

## [0.4.117] — candidata, 2026-11-21

- O grafo reconsidera uma coluna recusada pelo Zelador quando o piso, o apoio ou a passagem próxima muda. Uma
  rota seca pode voltar a ligar a mina e a casa do mineiro à rua na releitura (Lote A, N12/N28).
- Água e obstáculos continuam sujeitos às verificações do terreno. A reconexão aguarda confirmação em jogo.

## [0.4.116] — candidata, 2026-11-21

- O pastor precisa chegar junto da ovelha para tosquiar; a caminhada deixa de parar longe dela.
- Na coleta de animais, abre a porteira antes de entrar, conserva a corda até alinhar o animal
  e limpa a caminhada antiga na entrega à travessia. O portão fecha quando o vão fica livre.
- As 28 notas e seis imagens do jogo da 0.4.115 têm um plano integral. Este JAR trata o Lote B
  (N05/N26/N27); os demais lotes continuam pendentes. A correção aguarda o playtest do autor.
- Relatos de jogo acionam `vc-log-driven-fix`; toda nova versão deve atualizar o JAR do TLauncher,
  com comparação de SHA-256 entre build, `downloads/` e `mods/`.

## [0.4.115] — candidata, 2026-11-21

- O resgate de telhado limpa a memória de caminhada anterior antes de parar a navegação.
  A correção aguarda confirmação em jogo para o retorno repetido ao telhado.

## [0.4.114] — candidata, 2026-11-21

- `/vc salvar` mostra as mudanças recentes por aldeão, o motivo do estado encerrado,
  a meta de caminhada quando conhecida e o sono.
- A escada da mina espera na primeira pedra que segura líquido. O relatório mostra
  a posição do bloqueio e o pedregulho nos baús da colônia.
- Na união de colônias, as duas redes de ruas ficam disponíveis de imediato. O
  relatório guarda o evento `VC_ROAD_MERGE` até o mundo fechar.

## [0.4.113] — candidata, 2026-11-21

### Alterado

- Regra 349: pó de osso e cru da fornalha guardam 4 unidades. Pedregulho da mina e cru
  geral dos produtos de valor guardam 16. `ingot` sai do `VC_KEEP`, com o teto de 64
  por lingote mineral em vigor. A trava de lã branca continua em 16.
- Regra 350: ao passar por terra caída, o aldeão deixa a pilha no chão quando os baús da
  colônia já somam 256 unidades daquele tipo.
- Regra 351: transições de grama e caminho sem autor declarado saem da contagem de conflitos.
  O nivelamento do entorno da obra e o reparo do piso da mina identificam suas próprias alterações.
- Regra 352: vilas sem argila disponível usam tijolos de pedra nas partes das obras que pediam terracota.
  Os catálogos de adiantamento e estoque acompanham a troca, e as peças já assentadas ficam de pé.
- Regra 353: o mineiro ilumina a escada, os patamares e os salões com tochas da colônia sem custo.
  As tochas geram o anel de luz e bloqueiam o nascimento natural de monstros nas proximidades.
- Regra 354: o bosque perto da vila mantém cinco mudas por lenhador e usa o estoque primeiro.
  A falta de pó de osso para adubação é suprida em lotes de 16, registrados no `VC_SUPPLY`.
- Regra 346: `/vc salvar` inclui a lista completa de blocos, mina, obras, peças deixadas de lado,
  último grafo, tempo de todas as janelas e eventos registrados desde que o mundo foi aberto.
- O diário registra as posições e o motivo quando fazendeiro e pastor desistem de se aproximar.

## [0.4.112] — candidata, 2026-11-20

Regra 348; nada visto em jogo.

### Corrigido

- Uma descida por arco: nos dois primeiros níveis a mina não gira a escada, não muda de ponto, não abre os
  outros três ramais e o mineiro só cava células do desenho, na descida cavada e no desvio. Os braços abrem do
  terceiro nível para baixo.
- O mineiro não volta à pedra com areia, cascalho ou líquido pendurado em cima até o solto sair.

## [0.4.111] — candidata, 2026-11-20

Regra 347; nada visto em jogo.

### Corrigido

- O chão da vila deixa de nascer quadrado: o miolo plano, onde a água vira chão, é a soma das peças com 4 blocos de
  folga, e não o retângulo que cerca todas. Lago, mar e morro entre peças afastadas ficam no cenário, e a mistura
  suave parte da beira de cada peça. Só em mundo novo.

## [0.4.110] — candidata, 2026-11-20

Regra 346; nada visto em jogo.

### Adicionado

- `/vc salvar`: roda os comandos `/vc` de leitura e as linhas de análise do dia e grava tudo num arquivo só,
  na pasta de análise do mundo.

## [0.4.109] — candidata, 2026-11-20

O conflito entre o jogador e o mod (telemetria F1 a F3b). Regra 345; só registra.

### Adicionado

- `VC_PLAYER_EDIT`: cada edição do jogador na vila, com o alvo.
- `VC_PLAYER_UNDO` (o jogador desfez o mod) e `VC_MOD_OVERRIDE` (o mod desfez o jogador).
- `VC_PLAYER_INSIST`: o jogador refez o que o mod desfez, a reafirmação, no topo do `game_report.py` como
  "Para corrigir — o jogador insistiu".
- `scripts/player_report.py`.

## [0.4.108] — candidata, 2026-11-20

A telemetria dos aldeões e dos itens (plano T1 a T6). Regra 344; só registra, nada muda no comportamento.

### Adicionado

- T1: número da tarefa no diário de ações e `scripts/task_report.py`.
- T2: linha `STATE` no diário (a mudança de estado firmada de cada aldeão) e `scripts/villager_timeline.py`.
- T3: balanço diário dos itens nos baús, `VC_FLOW`, e `scripts/flow_report.py`.
- T4: tentativas e falhas por item no `action_report.py`.
- T5: `VC_VILLAGER_DAY` (expediente, sono, acordado, sem cama, vida) e `VC_VILLAGER_DEATH`.
- T6: `scripts/game_report.py`, o relatório único de cada jogo.

## [0.4.107] — candidata, 2026-11-20

Fase 4, a última, do plano de ofícios e reservas. Regra 343; nada visto em jogo.

### Adicionado

- Regra 343: a linha diária `VC_KEEP` mede cada trava pequena de cru (consultas, barradas, menor estoque).
- `scripts/stock_report.py`: lê `VC_BLOCKS` e `VC_KEEP` e sugere o que fazer com cada reserva e cada trava.

## [0.4.106] — candidata, 2026-11-20

Fase 3 do plano de ofícios e reservas. Regra 342; nada visto em jogo.

### Adicionado

- Regra 342: o registro de blocos. A linha diária `VC_BLOCKS` diz, por bloco, a classe, a reserva, o estoque
  nos baús e o que a obra pôs, esperou e viu surgir no dia; o comando `/vc blocos` mostra a tabela na hora.

## [0.4.105] — candidata, 2026-11-20

O autor viu um trabalhador do mod ganhar roupa de ofício Vanilla. Regra 341; nada visto em jogo.

### Corrigido

- Regra 341: o aldeão que pegou ofício Vanilla antes de ser contratado pela colônia perde o ofício e a roupa
  logo depois da contratação (a varredura limpava antes de contratar), e todo trabalhador do mod é conferido a
  cada ciclo, em qualquer lugar do mundo (a varredura só via 64 blocos em volta do centro).

### Adicionado

- Linha `VC_VANILLA_JOB` (`blocked` e `stripped`).

## [0.4.104] — candidata, 2026-11-20

Fase 2 do plano de ofícios e reservas, ADR-062. Regra 340; nada visto em jogo.

### Mudado

- Regra 340: a reserva de cada bloco nos baús segue a classe dele: CRU até 256, FABRICADO 4, VILA (10 ou mais
  nas vilas geradas) 12 e ESPECIAL (menos de 10) 1. Substitui o "um pouco de tudo" de 16, os produtos de valor
  até 16 e o teto de 64 do fabricado. As bancadas do mod nunca entram na fabricação das profissões.
- Sai a tora guardada (Regras 5 e 248) e a reserva de metade do cru da fornalha (a exceção da Regra 257 vira a
  regra): a tora vira tábua até a reserva da tábua, e o cru vai inteiro à fornalha.

### Corrigido

- O pedido de fornalha da obra vence o adiantamento já posto na meta (`FurnaceGoals`): o vidro pedido pela obra
  ficava no número do adiantamento.

### Adicionado

- `scripts/village_block_counts.py` e `data/villagecolony/stock/` (contagem das vilas e naturais com receita).

## [0.4.103] — candidata, 2026-11-20

Do jogo da 0.4.93 em planície (fundidor 48% e carpinteiro 42% sem trabalhar) e das opções O1 e O4 escolhidas pelo
autor. Regra 339; nada visto em jogo.

### Corrigido

- Regra 339: o fundidor solta o pedido sem o cru em nenhum baú (segurou o de ferro sem minério ~28 mil tiques), e a
  oficina parada pela tora guardada ou pela falta de tora não recebe o mesmo pedido de volta na hora (63 reaberturas
  no jogo). Livres, os dois fazem o que o ofício já faz sem tarefa.

### Adicionado

- Linha `VC_TIME_WAIT`: a espera de cada ofício por motivo; o `time_ledger.py` mostra os 3 mais longos.

## [0.4.102] — candidata, 2026-11-20

Do jogo da 0.4.93 em montanha (BigHouseMOD e mina uns 60 blocos acima das casas) e da escolha B-1 do autor. Regra
338; nada visto em jogo.

### Corrigido

- Regra 338: a busca do lote da BigHouseMOD parte do meio das casas da vila gerada e prefere o piso a até 8 blocos da
  altura delas; o platô plano no alto do morro só vence sem lote nenhum nessa faixa. A busca vai até 32 além da vila,
  com teto de 128 (antes 16 e 96). Linha nova `VC_BIGHOUSE_SEARCH`.

## [0.4.101] — candidata, 2026-11-20

Do jogo da 0.4.93 em montanha (blocos de terreno voando acima das casas, no print do autor). Regra 337; nada visto em
jogo.

### Corrigido

- Regra 337: na geração, a coluna da casa (e de toda peça fixa da vila) fica livre acima do piso antes de a peça ser
  posta. A casa desce ao solo suavizado (Regra 296), e na montanha o morro acima do piso ficava solto em cima dela:
  pedra, terra, caminho, árvore. A base da peça saiu do `VillageGround` para o `PieceGround`.

## [0.4.100] — candidata, 2026-11-20

Do jogo da 0.4.93 em planície (mineiro com 33% do expediente sem trabalhar) e da escolha A3 do autor. Regra 336 e
ADR-061; nada visto em jogo.

### Corrigido

- Regra 336: a descida cavada. O mineiro que tem o alvo da descida no próprio pé, embaixo dele ou dentro da rocha cava
  o próximo degrau, de 3 pistas por 3 de altura, e desce por ele, em vez de ficar parado até devolver a pedra. O degrau
  sobre caverna ganha piso de pedra dentro da montanha. No jogo, 11 das 14 desistências do mineiro eram esse caso, e
  cada uma custava 2.400 tiques de descanso.

## [0.4.99] — candidata, 2026-11-20

Do jogo da 0.4.93 em planície (a entrada da BigHouseMOD solta nas 212 leituras do grafo) e da regra do autor. Regra 335;
nada visto em jogo.

### Mudado

- Regra 335: o grafo nunca busca porta do andar de cima. Só a porta do térreo vira entrada, na construção da colônia,
  na peça da vila gerada e na porta do jogador.
- A porta solta sai no `VC_ROAD_GRAPH` com o chão lido nela e nas 4 vizinhas, para achar a causa no próximo jogo.
- A linha diária do Zelador passa a se chamar `VC_KEEPER`; `VC_GROUND` era o nome da linha da geração do solo.

## [0.4.98] — candidata, 2026-11-20

Do jogo da 0.4.93 em planície (4 notas de terra tirada pelo jogador que voltou) e das escolhas A e C do autor. Regra
334; nada visto em jogo.

### Corrigido

- Regra 334: o chão que o jogador cavou ou pôs fica como ele deixou. O Zelador e todo nivelamento da vila não tapam o
  buraco nem cortam o calombo do jogador, e a calçada passa ali sem aterrar. A marca vai ao save.

## [0.4.97] — candidata, 2026-11-19

Do jogo da 0.4.93 em planície (fazendeiro entre 0% e 2% de trabalho) e da escolha do autor, o pacote B da ADR-060.
Regras 332 e 333; nada visto em jogo.

### Corrigido

- Regra 332: a lavoura no chão de um curral é pasto do rebanho e fica fora da busca do fazendeiro, que mirava o trigo
  do curral grande, não chegava e ficava cercado.

### Adicionado

- Regra 333: a ronda da roça. Sem tarefa de comida na fila, o fazendeiro colhe, ara, semeia, composta e põe pó de osso
  na roça dele; sem nada a fazer, a vila pode pedir a plantação grande, e ele descansa 1 minuto.

## [0.4.96] — candidata, 2026-11-19

Escolha do autor depois do jogo da 0.4.93 em planície: o pacote B da ADR-059, uma profissão própria para o chão da vila.
Regras 330 e 331; nada visto em jogo.

### Adicionado

- Regra 330: o **Zelador**, sem bancada e com uma vaga por vila (o nono adulto). Só ele calça e cuida do chão: a linha
  do grafo, o caminho fora da linha de volta ao solo, o chão entre as construções, a fila do terreno e a neve, nessa
  ordem. A linha diária `VC_GROUND` mede o que falta e o que ele fez. Ícone no overlay e nome nas três línguas.
- Regra 331: o grafo atravessa o fardo de feno no chão, e o Zelador o leva para os baús ao calçar a coluna.

### Mudado

- Pedreiro, carpinteiro, fundidor, construtor e o adulto sem ofício deixam de calçar, nivelar e tirar neve (revoga a
  parte do chão das Regras 215, 220, 242 e 247).
- A fundação faz nascer só os oito ofícios, como antes; o Zelador sai do adulto que passa deles.

## [0.4.95] — candidata, 2026-11-19

Do jogo da 0.4.93 em planície (pastor travado e curral que não enchia) e da escolha do autor, o pacote B da ADR-058.
Regras 327 a 329; nada visto em jogo.

### Corrigido

- Regra 327: o curral é um lugar. A porteira aberta não o desfaz na leitura, e o animal de dentro, mesmo no meio do
  curral grande, não é levado de novo.
- Regra 328: o pastor desiste do animal que não alcança (30 segundos sem chegar mais perto, ou 3 entradas que falharam
  rumo ao curral) e o deixa 5 minutos fora da coleta; com o animal na corda, segue sem prazo (emenda a Regra 309).

### Adicionado

- Regra 329: a ronda do pastor, uma vez por dia. Ele passa pelos currais, conta o rebanho, fecha a porteira deixada
  aberta e registra a linha `VC_ROUND`. A separação do curral misto (Regra 72) acontece no máximo uma vez por dia.

## [0.4.94] — candidata, 2026-11-19

Do jogo da 0.4.93 em planície (19-11, colônia ccac8347) e da escolha do autor "tronco por ligação". Regra 326 em
[`docs/RULES.md`](docs/RULES.md); nada visto em jogo.

### Corrigido

- Regra 326: a árvore tirada do caminho ou da zona da obra sai inteira. O tronco que encosta num tronco ou numa folha
  já aceitos dela sai junto, mesmo sem folha no topo; no carvalho grande a copa saía e ficavam galho e tronco. O
  GameTest `PathTreeClearingGameTest` corta carvalho, carvalho grande e bétula gerados pelo Vanilla.

## [0.4.93] — candidata, 2026-11-18

Das simulações de 3 dias da 0.4.92 (perfil longo do Sentinela) e das escolhas do autor de 18-11. Regras 315 a 325 e
ADR-057 em [`docs/RULES.md`](docs/RULES.md); nada visto em jogo.

### Adicionado

- ADR-057, Regras 318 a 320: três modos de montar o grafo de ruas, um ligado por vez (`atual`, o padrão; `regioes`,
  refeito só nos quadrados de 16 × 16 que mudaram; `vizinhanca`, nascido das entradas com A*). `/vc grafo modo` mostra
  e troca o modo; a aresta sai no overlay com a cor do modo.
- Regra 317: `VC_ROAD_GRAPH` sai só quando o grafo muda e traz `changes=`, as mudanças do dia.
- Regra 323: o terreno da vila inteira é arrumado por fila de quadrados de 16 × 16, buraco e bloco isolados primeiro,
  até 256 colunas por dia; a linha diária `VC_TERRAIN` mede a fila (quadrados, isolados, passos, nivelados no dia).
- Sentinela: perfil longo, simulação de 3 dias comparada com a base da 0.4.92, indicativo (reprova só com `--strict`);
  a bancada roda cada modo do grafo e compara com a base do alvo.

### Corrigido

- Regra 315: o fazendeiro semeia a terra comum até o fim, e o alvo recusado fica de lado por 30 s (na simulação ele
  ficava 55% travado na planície e 70% na taiga).
- Regra 316: a rua de 3 da vila gerada não é sobra do grafo e não volta ao solo.
- Regra 321: a porta do jogador é entrada do grafo, em todos os modos.
- Regra 322: só se calça a aresta que ficou igual em 3 releituras seguidas, em todos os modos.
- Regra 324: no carvalho de copa baixa, o lenhador tira a folha da coluna encostada no tronco e corta dali (antes o
  lugar caía a 2 blocos, a Regra 277 não deixava cortar e o guarda de 300 tiques soltava a tarefa).
- Regra 325: a plantação grande sai arada e semeada inteira pelo molde, cada canteiro com a lavoura que a vila tem
  menos; o fazendeiro ara o canteiro do molde que voltou a ser grama (emenda a Regra 289).

### Verificado

- `runGametest` 1.197/1.197; Sentinela `fast` PASS; 181 testes Python.
- Simulação de 3 dias na planície, modo `vizinhanca`, antes das Regras 324 e 325: a fila do terreno nivelou 19, 0 e 256
  colunas por dia (no dia 1 ninguém chegou à fila); lenhador 5% trabalhando e 59% andando, pastor 53% bloqueado.
- Instável visto: `ShepherdGameTest.theShepherdShearsOverTheFenceWithoutGoingIn` (1 rodada, passou no Sentinela).

## [0.4.92] — candidata, 2026-11-17

Do jogo da 0.4.91 (17-11, Spark `pkfBfAxYsv`). Nada visto em jogo.

### Corrigido

- Regra 313: depois do degrau da porta (a escada da soleira nasce de um encaixe do molde), a entrada e o patamar ficam no
  chão, um abaixo do piso, com o solo no topo — antes ficava um bloco de caminho sozinho, um acima do chão.
- Regra 314: a BigHouseMOD e a casa do mineiro nascem com caminho rente ao chão na porta.

### Verificado

- `./gradlew.bat build` verde; `runGametest` 1.187/1.187 em duas rodadas seguidas; Sentinela `fast` PASS.

## [0.4.91] — candidata, 2026-11-17

Do jogo da 0.4.90 (16-11, Spark `91TxnT5c0X`). Regras 305 a 312 em [`docs/RULES.md`](docs/RULES.md); nada visto em
jogo.

### Mudado

- Regra 305: a entrada de cada porta nasce no primeiro bloco fora da estrutura, no piso e sem nada acima; a casa ganha
  um patamar de 2 colunas no piso em volta.
- Regra 306: só a aresta inteira de rosa a rosa fica fixa; ponta azul, entrada e lado de L nunca.
- Regra 307: telhado sobre a frente da porta não é chão do grafo.
- Regra 308: a fundição para na quantidade pedida; a argila só surge para a obra, até 64 guardadas.
- Regra 309: o pastor leva o animal até o curral sem prazo e só o solta dentro.
- Regra 310: o fazendeiro põe pó de osso em cada pé, uma volta por vez; o pó vem da composteira, dos baús acima de 16
  e, sem nenhum, surge (`BONE_MEAL_FOR_THE_FARM`).
- Regra 311: o pedreiro mói a areia que a obra vai gastar antes de ela pedir.
- Regra 312: o mineiro preso 5 vezes no mesmo lugar cava a subida rumo à borda da vila, pondo bloco onde falta piso.

### Verificado

- `./gradlew.bat build` verde; `runGametest` 1.184/1.184 em duas rodadas seguidas; Sentinela `fast` PASS.

## [0.4.90] — candidata, 2026-11-16

Do jogo da 0.4.74 ao da 0.4.89 (mundos novos em planície e em montanha, Sparks `GHWvjlPaPs`, `b28MY9TPEA` e
`hYkEcERV1A`). Inclui da 0.4.75 à 0.4.89. O detalhe por versão está no
[`Development-Log.md`](docs/archive/technical/Development-Log.md), as decisões do autor na ADR-056 e a lista
de regras em [`docs/RULES.md`](docs/RULES.md). Nada disto foi visto em jogo além do que a seção "Verificado" diz.

### Mudado

- 0.4.75 a 0.4.79 (Regras 270 a 274): sem ofício fora das análises; muda do bosque surge; corante das flores; um
  construtor por vila; obra conta como trabalho do construtor.
- 0.4.80 a 0.4.87 (Regras 275 a 288): soleira não é curral, alçapão em pé, lenhador encosta, água só sem caminho seco,
  tora deitada é chão do caminho, água com margem e gelo sob o pulo, mineiro novo na casa junto da mina; nenhuma
  estrutura da vila nasce sobre água (Regra 288).
- 0.4.88 (Regras 289 a 294, ADR-056): plantação grande semeada com 2 fazendeiros e semente que surge; tronco inteiro e
  folha natural quebrada no caminho; grafo na tábua de rua e na frente de toda porta; sem torre de minério; pátio de
  pedra na boca da mina; os ociosos tiram bloco solto e toco.
- 0.4.89 (Regras 295 a 298): a coluna que o calçador recusou bloqueia a busca da ligação e a pedra dentro da colônia
  vira caminho; as peças da vila nascem no solo suavizado (`VillagePieces`); o chão em volta da obra nova é suavizado
  numa janela de 12 blocos (`SiteSmoothing`, `VC_SITE_EDGE`); a fundação só completa 8 adultos e a sobra fica sem
  ofício (a Regra 134 sai).
- 0.4.90 (Regras 299 a 304):
  - o abate do excedente não leva o animal na corda ou em coleta, a coleta não escolhe o próximo do abate e a corda só
    solta no portão (`HerdCandidates`);
  - a porta sozinha se junta em reta ao caminho de qualquer parte, e a busca da maior parte solta não conta no limite
    da releitura (corrige a Regra 295);
  - a argila e a bola de argila aparecem no baú do fundidor na hora do pedido (`ClayOnRequest`, `CLAY_ON_REQUEST`);
  - o nó de entrada da mina fica no chão sob o arco, com bloco de caminho (`MineYard.underTheArch`);
  - a frente de cada porta da vila gerada nasce no piso da porta, com caminho (`DoorFronts`);
  - a coluna sob cada peça fixa é aterrada em chão seco, e o pedreiro ocioso preenche o vão sob as casas do mundo
    atual (`UnderPieceFill`).

### Verificado

- `./gradlew build` e a bateria `runGametest` verdes (1.170/1.170 duas rodadas seguidas na 0.4.90); Sentinela `fast`
  PASS em cada regra. Os GameTests `PenAccessGameTest` (VF-010) e `ShepherdGameTest` são instáveis e caíram em
  rodadas intermediárias, também na linha de base.
- Visto em jogo (0.4.89): Regras 297 (`maxStep` de 1 a 2 em volta das obras) e 298 (8 ofícios, 1 adulto nascido).
  As Regras 296 e 299 a 304 são candidatas, sem confirmação em jogo; 296, 298, 303 e 304 (geração) só valem em vila
  gerada depois delas.

### Pendente

- Nivelamento ao longo do grafo pelo pedreiro (ponto 2 do jogo da 0.4.89); atividade por profissão (mineiro e
  construtor); casa do mineiro medieval (G8).

## [0.4.74] — candidata, 2026-11-13

Correções do jogo da 0.4.68 (planície cercada de água, Spark `El42EuZ5w9`, análise em
`docs/audit/2026-11-13-jogo-0468.md`) e regra nova do autor para o grafo. Inclui da 0.4.69 à 0.4.73.

### Mudado

- 0.4.69: o fundidor funde onde está (Regra 263); sai a exigência de estar em construção registrada (`SmelterLocation`).
- 0.4.70: o grafo de ruas nunca passa sobre a água (Regra 264, revoga a 174): sai a ponte (`BridgeDeck` e o terreno de
  ponte do `WorldPathTerrain`), o trecho planejado sem chão seco sai na releitura e o calçador recusa coluna sobre a água.
  O mesmo filtro tira a linha planejada que uma construção cobriu depois (Regra 265).
- 0.4.71: uma casa do mineiro pronta basta, mesmo com a boca da mina mudada (Regra 266, emenda a 211).
- 0.4.72: a plantação grande sai em todo bioma com o fazendeiro parado (Regra 267, emenda a 241).
- 0.4.73: o bosque do lenhador lê o chão pelo topo do terreno, em qualquer altura (Regra 268).
- 0.4.74: o prazo da coleta do pastor soma 20 tiques por bloco de caminho, e o animal largado fica amarrado na cerca mais
  perto (Regra 269, `HerdDeadline`).

### Testes

- `SmelterGameTest.aSmelterOutsideTheBuiltAreaSmeltsWhereItStands`; `RoadLinesTest.aLinkNeverCrossesWater` e
  `aPlannedColumnOverWaterLeavesTheLine`; `GraphStabilityGameTest.aPlannedStretchUnderABuildingLeavesTheLine`;
  `StructureEntrancesGameTest.oneReadyMinerHomeIsEnoughWhenTheMouthMoves`;
  `LargeFarmGameTest.anIdleFarmerOutsideTheDesertAsksForTheLargeFarm`;
  `VillageGroveGameTest.theGroveFindsGroundHighAboveTheCentre`; `ShepherdHerdingGameTest.aFarPostGivesTheShepherdMoreTime` e
  `aDroppedAnimalIsTiedToTheNearestFence`. Sai `BridgeDeckGameTest` (Regra 174 revogada). Todos falharam antes da correção.

## [0.4.68] — candidata, 2026-11-12

### Adicionado

- Cada estrutura do mod na versão do bioma da vila (Regra 262, troca automática escolhida pelo autor): ao erguer arco da mina,
  currais, plantação grande, celeiro e as demais estruturas do mod sem arquivo do estilo, a madeira do arquivo vira a madeira da
  vila e o pedregulho ou o arenito vira a pedra da paleta das casas, na mesma forma. Um arquivo serve todos os biomas; o arquivo
  do estilo, onde existe (casa do mineiro, armazém), vale como está.

### Mudado

- A conferência do que está de pé (arco da mina, reparo, retomada da obra, peça da colônia, peça já no lugar) compara o papel
  da peça: a estrutura de outra madeira, de antes desta versão, segue reconhecida e não é trocada.

### Testes

- `BiomeBlueprintsGameTest` (2 GameTests: o arco no deserto sai da madeira da vila e segue reconhecido, também o antigo de
  pinheiro; o curral grande na taiga pede cerca de pinheiro, o de carvalho já de pé conta como de pé e o arquivo do estilo da
  planície fica de carvalho) e `BiomeBlockSwapTest`. Duas mutações pegas: troca desligada e conferência sem papel.

## [0.4.67] — candidata, 2026-11-12

### Adicionado

- Poste de luz nas ruas fixas (Regra 261, opção B do autor): pedra do bioma, duas cercas da madeira do bioma e a tocha da colônia
  no topo, erguido pelo construtor com material dos baús quando a busca de lote termina sem obra. Ao lado da linha fixa do grafo,
  na linha do solo, com 2 blocos livres de estrutura, céu aberto e 30 blocos de outro poste. Log `VC_LAMP_POST`.

### Testes

- `LampPostGameTest` (4 GameTests: linha fixa e lado da linha; 2 blocos e céu aberto; 30 blocos de tocha e de poste; construtor
  ergue o poste com a tocha da colônia no topo) e `LampPostPlanTest`.

## [0.4.66] — candidata, 2026-11-12

### Mudado

- A casa do mineiro surge com a vila: na fundação, a mina é aberta na boca escolhida pela regra do mineiro, com o arco, e a casa
  do mineiro fica pronta ao lado da boca, sem obra e sem material (Regra 260). A escolha da boca saiu do `MineDigging` para o
  `MineOpening`, sem mudar o mineiro.

### Testes

- `theMinerHomeStandsBesideTheMouthOnFoundation`, `theStampedHomeMatchesTheTurnedPlanInEveryTurn`.

## [0.4.65] — candidata, 2026-11-12

### Mudado

- A vila nova nasce com um aldeão de cada profissão: a fundação faz nascer os adultos que faltam para os oito ofícios
  (Regra 259). Antes nasciam sete, um por cama, e o fazendeiro só vinha com o crescimento da vila.

### Testes

- `aNewVillageGetsOneVillagerOfEveryProfession`.

## [0.4.64] — candidata, 2026-11-12

### Mudado

- O adiantamento dos artesãos lê todas as estruturas que a vila ergue — casas de ofício, armazém, casa do mineiro, curral
  grande e plantação grande —, e não só as casas do jogo; cada peça segue no teto de 64 (Regra 258).

### Testes

- `theAdvanceReadsEveryStructureOfTheVillage`.

## [0.4.63] — candidata, 2026-11-12

### Corrigido

- O fundidor assa areia, argila e bola de argila sem a reserva de metade; os outros crus seguem com ela (Regra 257).

### Testes

- `sandAndClayAreSmeltedWhole`.

## [0.4.62] — candidata, 2026-11-12

### Mudado

- A boca da mina ganha um arco de tora de pinheiro descascada, com degrau e lampião nas pontas da viga e baú à direita
  (Regra 256). O portão de pedra deixa de ser erguido e segue reconhecido onde já está.

### Corrigido

- O grafo reconhece o arco pelas peças na boca da mina, e não só pelo topo; o lenhador só corta tronco com folha natural.
  No jogo da 0.4.57 ele derrubou o topo do portão, e a mina perdeu a entrada no grafo.

### Testes

- `theArchStandsAndIsKnownByTheMouth`, `aLogWithoutNaturalLeavesIsNotATree`; testes do portão e do lenhador atualizados.

## [0.4.61] — candidata, 2026-11-12

### Corrigido

- O animal na corda vai para o curral (Regra 255): com curral na vila, o pastor não amarra mais animal em cerca, e o já
  amarrado é recolhido antes do solto. Quando o curral não serve, o log diz por quê (`found no pen for the ...`).

### Testes

- `aShepherdDoesNotTieWhileTheVillageHasAPen`, `aTiedAnimalGoesToThePenBeforeALooseOne`.

## [0.4.60] — candidata, 2026-11-12

### Mudado

- A escada da mina ganha patamar nas dobras (Regra 254, ADR-053): cada dobra do caracol tem um patamar de 3 x 3 na altura do
  último degrau e uma tocha de parede. Só nos níveis abertos a partir desta versão; o nível em curso termina sem patamar.

### Testes

- `everyLandingIsLevelWithTheLastStepAndBesideIt`, `theWallBehindEveryLandingTorchIsNeverDug`,
  `aLevelOpenedBeforeTheRuleKeepsItsShape`, `theLandingShapeSurvivesTheRoundTrip`, `theLandingTorchHangsOnTheRockBehindIt`.

## [0.4.59] — candidata, 2026-11-12

### Corrigido

- O curral leva terra no solo (Regra 253): o piso de grama da planta de curral sobre pedra do terreno era dado como chão
  pronto (`BuriedPieces.heldByTheGround`) e a pedra ficava; no jogo da 0.4.57 eram 15 de pedra em 169 células do curral grande.

### Testes

- `aPenFloorOnStoneIsNotHeldByTheGround`.

## [0.4.58] — candidata, 2026-11-12

### Corrigido

- Flor e muda no topo não seguram mais a coluna do solo da vila (Regra 251): a coluna ficava de pé, uma torre, e a rua nascia sobre ela.
- O acessório da vila gerada (`plains_accessory_1`) não recebe entrada no grafo (Regra 252).

### Testes

- `aFlowerOnTheTopDoesNotHoldTheColumnUp`, `anAccessoryPieceIsAnOrnament`.

## [0.4.57] — candidata, 2026-11-11

### Corrigido

- A rua da vila nasce no chão novo (Regra 250): o solo da vila cortava e aterrava as colunas, mas a altura de geração que
  a rua do Vanilla segue ficava a de antes, e 275 de 1.303 colunas de caminho do jogo da 0.4.56 ficaram no ar. Só vale
  para chunks gerados depois desta versão.

### Testes

- `theStreetHeightFollowsTheShapedGround`.

## [0.4.56] — candidata, 2026-11-11

### Corrigido

- A fundição sem cru chama o pedreiro sozinha (Regra 249): no jogo da 0.4.53 o arenito liso ficou aberto 78 minutos com
  405 areias nos baús, porque o pedido de arenito ao pedreiro só saía da mão do fundidor, e a trava do cru não deixava o
  fundidor pegar a tarefa.

### Testes

- `aSmeltNobodyCanTakeAsksTheMasonForItsRaw`.

## [0.4.55] — candidata, 2026-11-11

Escolhas do autor sobre o jogo da 0.4.53 (`docs/audit/2026-11-11-jogo-0453.md`).

### Mudado

- Baú de qualquer lugar (Regra 243): o baú do trabalhador e o da boca da mina valem mesmo fora da caixa da vila; o
  aldeão guarda e tira sem andar até ele. Baú em chunk descarregado segue de fora.
- Cama longe vem para perto (Regra 245): sem trabalho medido e com a cama a mais de 128 blocos do centro, o centro
  conta como trabalho na troca de camas do amanhecer.
- Construtor sem obra nivela o chão da vila (Regra 247).
- Um terço da madeira fica em tora, e não metade (Regra 248).

### Corrigido

- Aldeão fora da simulação de entidades não conta mais como congelado (Regra 244): o fazendeiro ficou 60 min "preso"
  num chão plano porque o chunk dele estava carregado sem simular entidades.
- Arrumar o chão da vila conta como trabalho no `WorkTime` (Regra 246): pedreiro, carpinteiro e fundidor apareciam
  77% a 88% ociosos enquanto nivelavam.

### Testes

- `aWorkersChestOutsideTheVillageIsStillTheColonys`, `aWorkerOutsideTheSimulationIsNotFrozen`,
  `aFarSleeperWithoutMeasuredWorkMovesTowardTheCenter`, `aWorkerWhoLevelledTheGroundThisMinuteIsWorking`,
  `theIdleBuilderLevelsTheVillageGround`, `theReserveIsAThirdOfTheLogsMeasuredAgainstThePlanksAlreadyMade`.

## [0.4.54] — candidata, 2026-11-11

### Corrigido

- A plantação grande do mod é construída de verdade: no jogo da 0.4.53 ela foi dada como pronta com 0 de 256 peças, porque a
  areia do deserto ficava "no caminho". A planta da pasta `colony/` que termina em `_farm` agora é roça, e a base dela toma o
  lugar do chão (Regra 241).

### Testes

- `theLargeFarmReplacesTheSand`: a borda de tora entra no lugar da areia.
- `aNewDoorLinksToAFixedStretch`: a porta nova liga ao trecho travado do grafo (Regras 224 e 225).

## [0.4.53] — candidata, 2026-11-11

### Corrigido

- O chão entre duas construções de bases diferentes não é mais cortado e aterrado sem fim: a rampa do vão fica fora do anel de 2 blocos de cada construção (Regras 178 e 242). No jogo da 0.4.52 isso mexeu em cerca de 14.800 colunas em 2 h 40 min.

## [0.4.52] — candidata, 2026-11-11

### Mudado

- Nenhum bloco de caminho muda sozinho: o caminho coberto vai para a fila de quem arruma o chão (Regras 180 e 242).
- Pedreiro, carpinteiro e fundidor sem tarefa calçam a linha do grafo, devolvem ao solo o caminho de dentro da caixa sem marca do grafo, tapam buraco e nivelam o vão de até 8 blocos entre construções em rampa de uma base à outra, cortando ou aterrando até 4 (Regra 242).

## [0.4.51] — candidata, 2026-11-11

### Adicionado

- Plantação grande do mod, 16x16, com toda a terra arada molhada; no deserto, o fazendeiro parado a pede como obra urgente (Regra 241).

### Mudado

- O pastor cria toda espécie que procria com comida sem doma, 15 no total; no deserto a vila nasce com coelhos (Regra 239).
- O pastor sem tarefa transforma a lã acima de 16 em tapete e lã tingida, de cor sorteada entre as que dá para fazer (Regra 240).

## [0.4.50] — candidata, 2026-11-11

### Mudado

- O pastor só ganha vaga nova com 16 animais da vila por pastor, e sempre há vaga para 1 (Regra 235).
- No deserto, o mineiro sem ramal livre raspa areia e arenito da superfície fora da caixa, a até 32 blocos dela (Regra 236).
- A composteira do fazendeiro guarda uma semente por canteiro da roça, e não 32 fixas: na roça pequena ela volta a rodar (Regra 237).
- Com 32 ou mais da comida da espécie nos baús, o rebanho cresce até 16 adultos por espécie (Regra 238).

## [0.4.49] — candidata, 2026-11-11

### Mudado

- O sinalizador dos caminhos pinta de verde o trecho da linha que já travou (10 dias sem mudar), coluna a coluna; o resto segue amarelo (Regra 234).

## [0.4.48] — candidata, 2026-11-10

### Mudado

- O grafo lê o caminho debaixo de laje, telhado ou degrau quando restam 2 blocos livres em cima; com menos, ele vira solo (Regras 180 e 231).
- A ponta azul fica só na extremidade do grafo no lado dela e aponta para fora; a ponta entre linhas, no meio da vila, sai (Regra 231).

## [0.4.47] — candidata, 2026-11-10

### Mudado

- A obra manda no artesão: com a obra parada esperando material, o estoque de enfeite espera e cede a bancada (Regra 232).
- O item de estoque que não se consegue fazer sai do rodízio por uma hora, e não por 5 minutos (Regra 232).
- Com comida em falta, o fazendeiro vem primeiro na contratação; com pedra sobrando, o mineiro não ganha vaga nova (Regra 233).

### Corrigido

- O lenhador que se aproxima da árvore longe não larga mais a tarefa por "made no progress" (Regra 232).
- O diário grava o produto feito pelo artesão, e não o alvo da tarefa (`dirt`).

## [0.4.46] — candidata, 2026-11-10

### Mudado

- Uma ponta azul por lado da vila, que cresce 1 bloco por dia para fora, até 128 blocos; antes eram as 2 mais distantes, por quadrante, na direção da linha (Regra 229, ADR-052).
- A zona da vila alcança a ponta calçada que sai 7 blocos da caixa (Regra 230).

## [0.4.45] — candidata, 2026-11-10

### Corrigido

- O socorro do MAE só dispara quando nem casa cabe, e não quando falha um tipo de oficina (Regra 226).
- `/vc mae obra` sem lote diz cada motivo de recusa e quantos lotes recusou (Regra 226).

### Adicionado

- O socorro forma um bairro: a obra seguinte fica do mesmo lado e colada na anterior (Regra 226).
- A obra pedida pelo jogador aterra lago e poça da zona interna da vila; mar e rio aberto recusam (Regra 227).
- A ruína de obra MAE de save antigo sai do mundo; só sai o bloco igual ao da planta (Regra 228).
- `VC_MAE_SITE` mede em `ms` cada pedido e cada recusa.

## [0.4.44] — candidata, 2026-11-10

### Adicionado

- Toda parte solta do caminho liga em reta ao ponto mais perto da linha, todas na mesma releitura (Regra 224).
- O caminho de até 32 blocos fora da caixa que encosta no de dentro entra no grafo (Regra 224).
- Trecho que passa 10 dias de jogo sem mudar fica fixo (Regra 225, ADR-050).
- `VC_ROAD_GRAPH` mostra `offLine`, `capped` e `fixed`.

### Corrigido

- Com mais de 6.000 colunas de caminho o grafo deixava de ser publicado, sem log; agora ficam as mais perto do centro.

## [0.4.43] — candidata, 2026-11-07

### Corrigido

- Marcador branco colado na porta, e não no primeiro chão fora da caixa da peça; porta de quintal marca a abertura do quintal (Regra 223).
- Poste, poço e chafariz sem marcador branco, nada marcado dentro de curral fechado, e a quina da plantação só sem rua a até 2 blocos.
- O ramal que perdeu a entrada sai do grafo e do chão, com o nó do encontro; a linha segue o caminho que já sai da porta.
- A rua não forma mais quadrado de nós.

## [0.4.42] — candidata, 2026-11-06

### Adicionado

- O socorro do MAE: sem lote depois de 2 voltas inteiras, a vila pede sozinha uma obra a até 24 blocos da caixa, longe da água, e avisa no chat (Regra 222, ADR-049).

## [0.4.41] — candidata, 2026-11-06

### Corrigido

- A ceia assa o trigo de qualquer baú: havia 201 trigos e 35 comestíveis nos baús, e só 3 a 5 adultos por dia ficavam dispostos a procriar (Regra 217).
- A busca de lote sem nada a levantar deixa de dizer "o jogo não tem o que se pede" e passa a dizer "a vila tem o que precisa por enquanto" (Regra 218).

### Mudado

- A vila continua construindo: com um de cada tipo de pé, cada 5 adultos dão direito a mais uma obra repetida, e o teto de camas sobe de 4 para 6 acima dos adultos (Regra 218).
- Quem não tem ofício calça a rede e tira neve (Regra 220).

### Adicionado

- Rotina à vista: quem está sem tarefa vai à bancada, ao baú, a um vizinho e à rua, e isso continua contando como ócio (Regra 219).
- A vila gasta o que produz: comida por adulto, desgaste de ferramenta e manutenção das construções (Regra 221).

## [0.4.40] — candidata, 2026-11-06

### Mudado

- Todo caminho nasce do grafo: extensão de rua, corredor do lote e falha de rua só pedem, e os aldeões calçam (Regra 214).
- O que precisa saber das ruas ouve o grafo, inclusive a busca de lote (Regra 216).
- Toda vila usa o sistema atual, inclusive as de saves antigos.
- O pedreiro ocioso nivela o chão; o construtor fica com a obra e a calçada (Regra 215).
- A obra MAE usa a régua de lote do construtor (Regra 213). O curral grande tem um modelo só, de 4 portões.
- A ligação do grafo cruza água com ponte quando não há saída a seco.

### Removido

- A prova de geração, que pesava em chunk novo sem ninguém ler o resultado.
- A escrita própria do MAE, as regiões reservadas, `/vc mae soltar`, o traçado antigo pela porta, as bordas da rua de 3 e rotinas sem uso.

## [0.4.39] — candidata, 2026-11-06

### Mudado

- Grafo: toda entrada aparece na hora, com o marcador branco, mesmo antes de ter caminho (Regra 214).
- Em vila nova só o grafo traça caminho; o traçado antigo pela porta fica para a vila antiga (Regra 214).
- O pedreiro ocioso ajuda a calçar o caminho, no rodízio com o construtor (Regra 215).

### Corrigido

- O caminho traçado não é mais esquecido quando uma releitura deixa de pedi-lo (Regra 214).

## [0.4.38] — candidata, 2026-11-06

### Mudado

- A obra MAE entra na fila do construtor e é a próxima dele: quem a levanta é o aldeão, bloco a bloco, com material dos baús (Regra 213, ADR-047).
- O mundo vivo não para mais a obra MAE, e ela não deixa blocos soltos: só o jogador a encerra.
- A obra MAE confere o lote com folga de 3 blocos, e não a região de 12, e o grafo não congela enquanto ela anda.

## [0.4.37] — candidata, 2026-11-06

### Novo

- Grafo: toda estrutura da vila gerada e do mod tem entrada com o marcador branco de porta, sem porta nova no mundo; sem porta nem portão, é o lado que parece aberto (Regra 210).
- Grafo: o portão da mina é lido do mundo e vira entrada, do lado de onde se chega (Regra 210).

### Mudado

- A casa do mineiro acompanha a boca em uso da mina, até uma por mineiro (Regra 211).
- A ligação da boca da mina parte da superfície, e não do nível atual da escada, que dava `no path` a 44 de altura.

### Removido

- O carpinteiro não põe mais a tocha da colônia sozinho pelo chão da vila; o jogador continua podendo fazê-la e pô-la (Regra 212).

### Corrigido

- Vela e tocha soltas não recusam mais o lote, e saem quando a obra abre (Regra 212).
- A mesma rua dava grafos diferentes a cada releitura, porque a ordem dos nós vinha da identidade do objeto.

## [0.4.36] — candidata, 2026-11-06

### Mudado

- Grafo: plantação sem anel, com uma entrada ligada à rua; o caminho antigo colado nela sai do grafo e volta ao solo quando a rede continua inteira (Regra 208). O chafariz mantém o anel, sem quina fixa (Regra 183).
- Grafo: porta de quintal fechado só é entrada se for a única saída da casa (Regra 209).

### Corrigido

- As quinas fixas dos anéis seguravam pontas azuis no centro da vila, que a Regra 206 não podia cortar.

## [0.4.35] — candidata, 2026-11-05

### Mudado

- Grafo: no máximo 4 pontas azuis, a mais distante do centro em cada quadrante; os trechos mortos saem (Regra 206).
- Grafo: toda porta térrea vira entrada, pelo lado de fora, passando por degrau e escada (Regra 207).

### Corrigido

- `PathLinks.entranceOf`: no empate entre os dois lados da porta, ficava o lado de dentro da casa.

## [0.4.34] — candidata, 2026-11-05

### Corrigido

- MAE: grama e flor em lote plano paravam a obra em `occupied_structure_target`; a peça agora escreve por cima (Regra 204).
- MAE: a obra falha segurava a região e congelava o grafo e o índice de ruas; sem escrita por confirmar, ela volta para a vila
  (Regra 205).

## [0.4.33] — candidata, 2026-11-05

### Corrigido

- MAE: a obra do curral grande parava em `protected_volume` quando atrasava, porque a água escorria antes de as vizinhas entrarem.
  A água e as quatro vizinhas agora são uma escrita só (Regra 203).

## [0.4.32] — candidata, 2026-11-05

### Corrigido

- Pastor: com a folga de 7 blocos ele ia e voltava sem levar o animal. Agora volta aos 9, e quem já chegou amarra ou entra sem
  voltar ao animal (Regra 196).

### Testes

- Bateria em dia com as Regras 182 a 202: 1123 GameTests, verdes em 2 rodadas seguidas, e 1745 unitários. Os testes novos das
  Regras 196 a 202 foram vistos falhando com as regras desligadas.

## [0.4.31] — candidata, 2026-11-05

### Corrigido

- MAE: a reserva recusava quase todo lote com `changed_generation_evidence`, porque o recibo da geração sai antes de a água
  correr e de a folha se ajustar. A prova agora começa na reserva (Regra 202), e a limpeza da Regra 200 passa a poder rodar.

## [0.4.30] — candidata, 2026-11-05

### Mudado

- MAE: a obra limpa árvore natural, folha e mato alto da região antes de reservar, com o tronco caindo como item (Regra 200).
- MAE: o lote aceita o chão natural do bioma e minério (Regra 201).

## [0.4.29] — candidata, 2026-11-05

### Corrigido

- Pastor: portão com `dirt_path` na saída deixava de contar como acesso, e os currais ficavam vazios (Regra 196).

### Mudado

- Pastor: animal amarrado também vai para o curral; poste só sem curral ou com todos lotados. Curral longe vai por pernas
  (Regra 196).
- Todo aldeão corta a folha natural que trava o caminho (Regra 197).
- Lenhador: interior da vila primeiro, por faixas a partir do centro (Regra 198); sem muda a até 3 blocos de estrutura
  (Regra 199).

## [0.4.28] — ofícios sem laço e reunião do fim do dia (2026-11-05, candidato)

### Corrigido
- Pedido de oficina ou fornalha que fecha sem resultado entra em espera de 1, 2, 4 até 30 min, com a linha `VC_LOOP`, em vez de
  voltar a cada ciclo (Regra 191).
- Só o carpinteiro converte tora em tábua; os outros ofícios fecham a tarefa e ficam livres (Regra 192).
- Pastor não abate e ninguém cata item do chão fora do expediente (Regra 194).

### Alterado
- Mineiro que espera ramal alarga o salão do nível, sem cortar degrau nem encostar em fluido (Regra 193).
- O expediente acaba em 10000 tiques, e não em 11000 (Regra 195).

### Adicionado
- Reunião do fim do dia, de 10000 a 11000, no sino da vila ou no centro; a linha `VC_GATHER` diz quantos chegaram (Regra 195).

 — menos trabalho perdido nos ofícios (2026-11-05, candidato)

### Corrigido
- Pedido de peça de obra só abre quando o baú não cobre o que falta: 709 de 874 tarefas terminavam com 0 peça, cerca de 354
  min de aldeão no jogo da 0.4.24 (Regra 188).
- Fundidor não fica parado na fornalha quando o cru está nos baús e a reserva não deixa assar: 6.887 repetições em 5 h no
  mesmo jogo (Regra 190).

### Alterado
- O lenhador pega a árvore conhecida mais perto dele, dentro da zona de prioridade, em vez da mais perto do centro: a mediana
  era de 55 blocos entre uma árvore e a seguinte (Regra 189).
- Quem está sem ofício vira lenhador quando a obra espera madeira, mesmo sem vaga aberta (Regra 189).

 — obra MAE entrega a região, liga pelo grafo e retoma (2026-11-05, candidato)

### Corrigido
- A primeira obra MAE parava para sempre a releitura do grafo e o índice de ruas da dimensão, e o caminho comum não entrava
  na região. Em vila nova, obra pronta agora entrega a região à vila (Regra 187, emenda da ADR-045 item 10).
- Reserva sem nenhuma escrita não fica presa quando a obra falha ou é recusada ao começar.
- Obra MAE interrompida por reiniciar o jogo continua da etapa em que estava, quando o chão dela carrega.

### Alterado
- Em vila nova a porta da obra MAE entra no grafo novo pela releitura, com o construtor calçando, sem `road_v2`.
- `VC_MAE_SITE` registra as escritas reais (`applied`) e se a região foi entregue (`handedOver`).

### Adicionado
- `/vc mae soltar`: entrega à vila as regiões paradas; a de escrita sem confirmação fica.

 — volta para casa, mina por dentro e rua de um bloco (2026-11-05, candidato)

### Corrigido
- O caminho do aldeão da colônia pulava 2 blocos embaixo de teto: o nó fora da rua escapava da conferência de cabeça do
  jogo. Na casa principal todos paravam em frente à escada e pulavam no lugar até o teletransporte (Regra 181).

### Alterado
- A mina não abre boca nova ao fim da escada: abre um ramal a partir de um salão que já existe, sem cortar degrau. Boca
  nova só depois de 50 falhas ou com tudo o que resta na água, e nunca perto de outra boca (Regra 182).
- A rua é uma linha de um bloco: o pedreiro devolve o caminho ao lado da linha ao solo do bioma (Regra 186).
- O nó central fica no encontro de linhas a até 3 blocos, sem nó colado.

### Adicionado
- Anel de caminho em volta do chafariz e das plantações, com as quinas fixas no grafo (Regra 183).
- A quina da plantação mais perto do centro vira entrada a partir da terceira releitura (Regra 184).
- As pontas mais distantes do grafo avançam um bloco por dia (Regra 185).
- Linha `VC_PENS` com os cercados achados e os portões que não fecham cercado.

 — caminho coberto vira terra e MAE fora da vila (2026-11-05, candidato)

### Adicionado
- `/vc mae obra <modelo> fora`: lote na faixa fora da vila original, perto do jogador. Dentro da vila o MAE recusa com
  `original_structure`, e a mensagem agora explica.

### Alterado
- Caminho com bloco em cima vira terra, ou areia no deserto, na releitura do grafo (Regra 180).
- `toResourceType` sem exceção: 0,6% do servidor no Spark `t6c9nJYaLy`.

 — saída em caminho, acesso livre e zona limpa (2026-11-05, candidato)

### Alterado
- Casa principal: sem velas, com uma tocha comum por fora, acima da porta.
- O chão em frente a toda porta e portão vira caminho, com ramal reto de até 16 blocos até a linha (`RoadLines`).
- Todo portão de cerca é nó branco do grafo (`ShepherdPens`).
- A rota do grafo corta o que está acima do chão: árvore e chão natural, até 5 blocos, sem abrir túnel (`canCut`,
  `TreeClearing.openColumn`). O construtor corta ao calçar.
- Zona da obra nova: todo bloco natural acima do piso sai, além da vegetação, só em obra sem nenhuma peça (`clearZone`).

### Adicionado
- O pedreiro limpa o anel de 2 blocos em volta das construções e nivela o vão entre construções do mesmo nível a até 5
  blocos, em calombo de até 3 blocos; o resto fica com o alisamento (`BuildingGaps`, Regra 178).

 — grafo de caminhos como mapa de trilhos (2026-11-05, candidato)

### Alterado
- O grafo da vila nova sai da linha do meio da rua: uma linha só por corredor, retas, nó só onde linhas se encontram,
  sem nó a até 3 blocos de outro, e degrau de no máximo um bloco (`RoadLines`, `RoadMask`, `RoadThinning`, `RoadChains`,
  `RoadRouting`). Vão de até 2 blocos e buraco cercado de até 25 blocos entram na rua.
- As partes separadas se ligam à principal pelo caminho mais curto, uma por releitura; a que não se liga fica fora do grafo.
- Entradas viram nós brancos: porta, portão de curral e o lado de roça, cada uma com um ramal até a linha.
- O sinalizador usa as cores do desenho do autor: linha amarela, nó rosa, entrada branca.

### Adicionado
- Releitura do caminho da vila a cada 5 minutos (`RoadGraphRefresh`), e `/vc mae reler`: pega o que o jogador mudou na mão.
- O construtor calça o que o grafo pede: vãos, buracos e ligações, 64 colunas por plano.

### Corrigido
- Tronco sem copa dentro da zona da obra sai também (nota do autor no jogo da 0.4.21).
- A casa do mineiro pronta não volta a ser pedida (`VC_MINE_HOME` repetido).

 — só região nova (2026-11-05, candidato)

### Alterado
- Terra sob caminho (`PathSupport`), ponte, ligação da boca da mina e limpeza ampliada de árvores (`TreeClearing`) só
  valem em vila gerada com a política atual (`NewVillage`, plano mestre do MAE §0.2). Vila antiga mantém o comportamento
  anterior. Escolha do autor, 05-11.

## [0.4.20] — sinalizador dos caminhos, casa do mineiro e velas (2026-11-04, candidato)

### Adicionado
- `/vc mae mostrar ligar|desligar` (operador): desenha o que a vila guarda como caminho, a até 192 blocos do jogador. Rua
  principal ciano, secundária amarela, coluna só do índice cinza; nó central vermelho, entrada verde, junção magenta.
- Casa pequena do mineiro (`colony/miner_house`, um modelo por estilo, `scripts/gen_miner_house.py`): cama, baú e tocha,
  ao lado da boca da mina, sem exigir rua ao lado do lote. Antes, a busca exigia rua e terminava sem lote.
- A boca da mina entra na rede de caminhos como uma porta, a partir da borda da folga da escada.
- Velas acesas na casa principal: 4 por dentro e 6 por fora.

### Alterado
- O traçado de caminho cobra mais por curva, para sair em linhas retas onde der.

## [0.4.19] — notas do jogo da 0.4.18: pulo, água, árvores, caminho, pastor e ponte (2026-11-04, candidato)

### Adicionado
- Ponte da vila: sem caminho a seco na zona da vila, o construtor atravessa a água, até 64 colunas,
  com eixo de tábua, largura 3 onde o lado é água e cerca nas beiras, gastando dos baús (`BridgeDeck`).
- Com mais de 5 blocos de água à frente, todo aldeão anda cerca de 5× mais rápido que no Vanilla (`VillagerMoves`).

### Alterado
- O pulo do aldeão é o padrão; o maior só com obstáculo, cerca, encalhe ou saída de curral (`VillagerMoves`).
- A casa principal prefere lote ligado à vila a seco (`DryLand`).
- Pastor busca animais antes de escolher a próxima ovelha: a demanda de lã não o prende mais à tosquia.

### Corrigido
- Toda vegetação da zona da obra sai em todas as alturas, com tronco e folha encostados, até 16 blocos além
  da zona e 2.000 blocos (`TreeClearing`).
- Caminho com vão de até 6 blocos embaixo ganha terra até o chão (`PathSupport`).

## [0.4.18] — encalhado solto sem sair do lugar (2026-11-04, candidato)

### Corrigido
- Encalhado solto "after 0 steps" e marcado de novo no mesmo ponto fica na fuga até sair
  dali: a altura do terreno em volta não prova que ele anda (E47). O `ClimbOut` passa a
  agir e o prazo de tentativas o leva a um lugar seguro. No playtest da 0.4.17 o construtor
  ficou 50 min em `-1584, 102, 3565`, solto e marcado de novo a cada 2 min.
- `BedTeleport.toSafety` não usa a cama quando ela está no mesmo lugar do encalhe: vai ao
  chão do centro da vila (Regra 114).
- Fazendeiro: colheita guardada conta como progresso; a tarefa de trigo não vence mais aos
  300 s colhendo, nem recebe trigo criado do nada na segunda falha (0 de 24 na 0.4.17).
- Curral (Regra 122): o chão é bloqueado para quem não é pastor e está fora; quem entra por
  portão aberto sai por ele e mantém a tarefa.

### Alterado
- Linhas por bloco do mineiro e do baú público (`took`, `settle`, `gallery really ends`,
  `public chests`) passam a DEBUG: eram 65% do `latest.log`.

## [0.4.17] — comando e fim do plano MAE (2026-11-04, candidato)

### Adicionado
- Comando `/vc mae obra <modelo> [rotação|busca]`, `/vc mae estado` e `/vc mae parar`
  (operador): dispara o fluxo supervisionado `MaeStructureSite` na posição do jogador
  ou num lote nivelado próximo, com no máximo 4 obras simultâneas e aviso no chat.
- Ligação da entrada da obra à rua MAE (`road_v2`): semente perto do centro ou ligação ao
  grafo publicado; a obra seguinte reaproveita a região da colônia para a rua se ligar.
- Vaso com planta no MAE: `flower_pot` e a planta saem juntos dos baús (`contract=2`);
  casa desert e oficina taiga passam a ser aceitas. A prova de acesso aceita alpendre
  entre a porta e o lado de fora.
- Curral grande no MAE: água, solo arado e trigo surgem no local como no legado
  (`SHAPED_GROUND`, `contract=2`); a água vem antes das vizinhas para não escorrer.
- Placa, baú, barril e fornalha entram vazios no MAE: o conteúdo do template é
  descartado, nunca copiado. Casa taiga, oficina savanna e oficina snowy passam a ser aceitas.

### Alterado
- Depósito grande (`storage_majest`, seis estilos) recriado com porta térrea no vão leste,
  patamar na escada e lados fechados com o bloco da parede; vale também para o fluxo automático.
  Barril com `facing` horizontal gira junto com a obra.
- Pastor: o animal entra e sai do curral andando pelo portão aberto, em vez de teleporte de
  um bloco; o portão fecha assim que o animal o libera. Sem conseguir em 200 tiques, a coleta desiste.

## [0.4.16] — obra supervisionada MAE `structure_v3` (2026-11-04, candidato)

### Adicionado
- Contrato `structure_v3` (ADR-046, P1–P4 aprovadas): envelope `maeWork` v3,
  material exato dos baús, cursor em ordem estrita e retirada antes da escrita.
  Passo interrompido nunca se repete; a retomada bloqueia com causa.
- Conclusão só depois de a prova de acesso passar nos blocos reais; o edifício
  entra no registro uma vez e a obra concluída não reconstrói após recarga.
- `MaeStructureAccess.beginFor` deriva circulação e destino útil da planta.
- `MaeStructureSite` conduz terreno → prova de acesso → obra numa região
  reservada; terreno já plano entra por prova sem mudança (escolha do autor).
- GameTests com casa, oficina, curral e depósito reais nas quatro rotações e
  tabela do que o contrato 1 aceita em 14 modelos representativos.

### Corrigido
- Conversão de `ColonyPos` em `MaeStructureModel` fora do adaptador (ADR-005 §4).

### Limites
- Nenhuma obra MAE é disparada em jogo: não há comando nem fila automática.
- Lote e origem ainda vêm do chamador; sem playtest.

## [0.4.15] — conservação da rota da mina (2026-11-03, candidato)

### Corrigido
- Pisos naturais da geometria ativa e apoios do rastro salvo deixam de ser alvos de mineração e desvio.
- A quebra revalida o apoio para impedir que uma tarefa já aberta retire a rota de retorno.
- Passagens abertas próximas do mineiro recebem até um apoio por chamada, mediante geometria,
  cursor avançado, dois blocos livres acima e vazio no apoio; água e blocos existentes permanecem.

### Adicionado
- Regressões de proteção, reparo, preservação de laje/água, cursor inicial e rastro salvo,
  na classe MineAccessGameTest já registrada para o Sentinela Local.

## [0.4.14] — origem do mapa de alcance no chão (2026-11-03, candidato)

### Corrigido
- Origem prefere rua indexada com pavimento, apoio e passagem válidos no mundo.
- Sem rua válida, procura chão até quatro blocos do centro e dois de diferença vertical.
  A superfície pelo heightmap permanece como último recurso.

### Adicionado
- Quatro GameTests de regressão na suíte existente do Sentinela Local: preferência por rua,
  chão sob telhado, índice desatualizado/passagem bloqueada e preservação do fallback.

O playtest da 0.4.13 confirmou origem sobre telhado com apenas 38 posições e nenhum destino
alcançado. Esta correção do diagnóstico não comprova acesso real à mina nem resolve tarefas de profissões.

## [0.4.13] — diagnóstico do mapa de alcance (2026-11-03, candidato)

### Adicionado
- Registro da origem, piso e contagem de verificações bloqueadas da busca periódica.
- Amostra limitada dos primeiros 64 bloqueios e aviso periódico quando não há origem válida.

As contagens representam verificações, não posições únicas. A causa do alcance reduzido
continua pendente de confirmação no próximo playtest.

## [0.4.12] — busca local da casa do mineiro (2026-11-03, candidato)

### Corrigido
- Busca perto da mina tem cursor próprio, sem recentrar o índice da vila,
  descartar a varredura geral ou alterar as pontas de extensão de rua.
- Após uma volta local completa sem lote, o planejador pode tentar outras
  construções. O pedido da casa permanece e volta a ser procurado depois.
- Busca incompleta informa orçamento esgotado, em vez de afirmar ausência de lote.

Mantém recusas físicas e proteções existentes. Testes locais suspensos nesta
entrega; compilação e revisão não substituem o próximo playtest.

## [0.4.11] — início do MAE Fase 3 (2026-11-03, candidato)

### Adicionado
- Contrato experimental que deriva a entrada da planta e recusa portas
  inconsistentes ou superfícies sem o ponto de acesso.
- GameTests focados para rotações, casa vanilla e recusas; auditoria da Fase 3.

Ainda não integra obras ou caminhos. O acesso físico e o playtest seguem pendentes.

## [0.4.10] — MAE Fase 2 (2026-11-03, candidato)

### Adicionado
- Planejamento local de terreno com corte/aterro até dois blocos, apoio duplo,
  vegetação baixa controlada, circulação conectada e âncora de rua somente lida.
- Operação de rua com prova encadeada desde a geração, diário de materiais,
  publicação após confirmação e exclusão persistente de seções compartilhadas.
- Cobertura focada integrada às suites existentes do Sentinela; tutorial atualizado.

### Alterado
- Sete entradas legadas de pavimentação recusam seções MAE antes dos efeitos;
  redescoberta de metadados é adiada na dimensão com reservas supervisionadas.
- `maeWork` admite v1/v2; promoção somente ao aceitar reserva explícita de terreno.
- Regra 90 e `FOUNDATION_GROUND` abrangem células MAE aprovadas de corredor e transição.

Não ativa obras no jogo nem altera saves legados.

## [0.4.9] — segurança de região MAE (2026-11-02, candidato)

### Adicionado
- Evidência persistente somente em chunks recém-gerados; carga de terreno
  legado ou marcador de origem da vila não autoriza lote.
- Reserva supervisionada e aprovação individual usando os limites de `Building`,
  com proteção de estruturas, edificações, ruas, minas, água e blocos ativos.
- Escrita MAE com pré-condições, orçamento global por mundo, pausa, retomada
  explícita e histórico limitado de estados anteriores e posteriores.
- Casos focados de geometria, persistência e GameTest integrados às suites
  existentes do Sentinela Local; instruções em `Sentinela/TUTORIAL.md`.

### Alterado
- `ColonySavedData` preserva a seção opcional `maeWork`; conteúdo futuro permanece
  opaco. A ausência da seção não cria permissões nem reconstrói provas antigas.
- Base de API da Fase 1; construtores legados, terreno e grafo não passam a usar
  o novo serviço nesta entrega. Sem comando de ativação, migração física ou release.

### Verificação
- 35 unitários focados, seis de dependências/memória e 25 GameTests passaram.
- Sem PIT, bateria completa ou playtest; custo sob carga real permanece pendente.

## [0.4.8] — alternativas restritas ao ofício (2026-11-02, candidato)

### Corrigido
- Pedreiro não recebe mais terraplanagem auxiliar; fundidor não recebe mais
  transporte de minério ou iluminação de ruas pelo despacho `VillageHelpers`.
- Reparos de terreno continuam com construtores; alimentação com pastores;
  transporte auxiliar com adultos sem profissão. Filas de produção preservadas.

### Verificação
- Revisão dos chamadores e do diff. Testes suspensos por ordem do autor.
- `remapJar` passou em 3min25s. Manifesto interno 0.4.8 conferido.
- Build, `downloads/` e TLauncher conferem SHA-256
  `ABDD780E8B026F9C9BFE1CC6C0018E4ABE60ED465F2861E1C1BF81A861D20C8B`.
- Playtest pendente; demais itens do plano de 02-11 continuam abertos.

## [0.4.7] — análise local e métricas do Sentinela (2026-11-02, pendente)

### Adicionado
- Analisador manual de evidências preservadas, com JSON, Markdown e painel HTML
  em `reports/sentinel-analysis/`, sem iniciar Gradle.
- Métricas locais por suite para CPU, RAM, processos Java e GPU NVIDIA opcional.
- Ação `Analisar relatórios` na janela e frase `analisar Sentinela Local`.

### Alterado
- Falhas compartilhadas de compilação são agrupadas; JSON inválido, XML ausente
  e relatório `RUNNING` são apontados como lacunas, sem abortar a análise.

### Verificação
- Testes Python focados e compilação Python passaram. As baterias Java e o JAR
  permanecem suspensos/pendentes por ordem do autor.

## [0.4.6] — Observatório local do Sentinela (2026-11-02, pendente)

### Adicionado
- Seleção de suites do perfil, repetições de larga escala e orçamento em minutos
  que encerra com segurança antes da próxima suite.
- `dashboard.html` local e autocontido por execução, com resultados XML,
  assinaturas de falha agrupadas, casos lentos, logs e histórico local.
- Desenho aprovado e plano futuro para publicação compartilhada e laboratório
  de desempenho, sem adicionar dependência ou carga automática.

### Alterado
- A janela Windows do Sentinela expõe suites e limite de tempo, preservando a
  retomada e o orquestrador único.
- Tutorial operacional versionado em `Sentinela/TUTORIAL.md`; toda alteração do
  Sentinela passa a exigir sua atualização no mesmo commit.

### Verificação
- Sintaxe/importação Python e simulações secas aprovadas durante a suspensão
  das baterias Java. `remapJar` gerou o JAR local 0.4.6; build, downloads e
  TLauncher conferem SHA-256
  `FD5BDA43D752E9E70AB0CC7701E7A9CB8D4913791C16097B985F996E47C9D37B`.

## [0.4.5] — aplicativo local do Sentinela (2026-11-02, pendente)

### Adicionado
- `Sentinela/Abrir-Sentinela.cmd`: atalho por duplo clique para uma janela
  local que executa a varredura sem agente de IA.
- Tela Tkinter sem dependências extras para escolher perfil, repetição,
  simulação ou retomada, acompanhar a saída e abrir os relatórios.

### Verificação
- Pendente de revisão do PR. No modo temporário de correção por playtest não
  foram iniciadas baterias Java; a validação limita-se à sintaxe/importação da
  janela e à simulação seca do orquestrador. `remapJar` sem testes gerou o JAR
  local 0.4.5; build, downloads e TLauncher conferem SHA-256
  `6D180AE9701125CE26B39CAA10B37A6BA1588664AE58C8D055A785A6DA23FA53`.

## [0.4.4] — fechamento rastreável de entregas (2026-11-02, pendente)

### Adicionado
- `FECHAR-RAPIDO`: pré-voo local que confere versão em CHANGELOG, README e
  STATE, além das regras geradas, antes de abrir o PR.
- `REGISTRO-RELEASE`: evidência versionada de mudanças, validação, playtest,
  pendências, commit e SHA-256 para a descrição da release.

### Alterado
- Push em branches não executa a bateria completa duplicada; o PR e a `main`
  seguem como portas de validação completa.
- O workflow de release recusa publicar enquanto o registro da versão estiver
  incompleto ou marcado como pendente.

### Verificação
- Pendente de revisão do PR. O modo temporário de correção por playtest não
  executa baterias Java para esta alteração de ferramentas. `remapJar` gerou o
  JAR local 0.4.4 e o manifesto confirmou as cópias de build, downloads e
  TLauncher com SHA-256 `5DFAB711B431FB9A693F991ABA4A3434235528E60DBC1C96E34EB205A1D64891`.

## [0.4.3] — rede, curral e trabalho (2026-11-02, JAR local)

### Adicionado
- Watchdog persistido de progresso: libera tarefa sem efeito após cinco minutos
  e, na segunda falha diária, repõe fisicamente a demanda no baú da profissão.
- Casa do mineiro próxima ao pórtico da mina e modelo único de curral grande,
  limitado a um por vila nova e a 20 animais.
- Ativação compatível do grafo de ruas para vilas novas, preservando o índice e
  as ruas legadas das vilas existentes.

### Alterado
- Mineiro sem demanda mantém frente planejada e estoque diário de pedra; fundidor
  ocioso produz somente lingotes físicos disponíveis até 64. Nenhuma profissão
  troca de ofício.
- Curral grande passa a incluir água, 12 cultivos, grama, portão e tochas;
  currais pequenos e cercados existentes permanecem válidos.

### Corrigido
- Fixtures de GameTest não usam mais pilha inválida de 96 lingotes em um único
  slot de baú Vanilla.

### Verificação
- A última validação registrada antes do empacotamento é o Sentinela Local full
  de 02-11-2026: 1.691 unitários e 977 GameTests aprovados. O empacotamento 0.4.3
  executou somente `remapJar`, sem rodar testes.

## [0.4.2] — Sentinela Local (2026-11-02, JAR local)

### Adicionado
- Sentinela Local: orquestrador manual de `quick`, `fast` e `full`, com logs,
  XMLs e resumo isolados por execução.
- Retomada de execução interrompida e detecção por hash de artefatos que mudam
  sem alterar tamanho ou horário.
- Wrappers PowerShell e POSIX; dois testes Python de persistência do orquestrador.

### Alterado
- O comando conversacional `rodar Sentinela Local` solicita o perfil completo,
  sem agendar tarefas, alterar o CI ou abrir o jogo automaticamente.

## [0.4.1] — correções e diagnóstico após o jogo da 0.4.0 (2026-11-01, JAR local)

### Adicionado
- Relatório priorizado de falhas conhecidas, com evidência, limites e critérios de fechamento.
- GameTest de árvore alta: oito toras entregues sem abandonar a base durante o corte.
- Patch diagnóstico reproduzível para investigar chegada física na arena forense da mina;
  permanece fora da bateria obrigatória até diagnóstico e correção. A falha continua aberta.
- Regressão GameTest para o fundidor fora da área construída: ele deve receber o
  destino do baú pessoal antes de iniciar a fundição.

### Alterado
- Estoque dos três ofícios repõe até 16 unidades por tipo fabricável; baús nomeados seguem reservados.
- Pastor atua a até cinco blocos dos animais, preservando seis adultos por espécie;
  currais usam modelo único 15×15 e construção intercalada por espécie.
- Trabalhadores recolhem itens próximos; preparação de novos lotes retira árvores naturais inteiras.

### Corrigido
- Proteções e suporte do terreno, transição em degraus ao redor da obra e ajuda do construtor
  ao terreno sem obra. Terraços integrais de novas vilas e reparos restantes continuam pendentes.
- Desvio por terreno natural quando a rua não é alcançável.
- Teste da descida do mineiro consulta coordenadas corretas e exige escavação e descida física.
  Testes de colheita exigem entrega de todas as toras. Causas dos comportamentos relatados no save
  ainda precisam de reprodução; estas entradas não encerram as falhas de navegação.
- Cenários de fundição agora registram oficina concluída antes de exigir trabalho;
  o controle de área construída é exercitado sem mascarar a produção normal.

## [0.4.0] — roça por fazendeiro, teto de camas na casa de reserva, armazém pequeno (2026-10-31, marco alpha)

Promovida da branch `fix/estruturas-0110` para `main`. Depois do jogo da 0.3.110 (12,3 h, 38 obras, nenhuma roça, 58 camas para 19 adultos).

### Corrigido
- **A vez da roça abria casa:** com `FARM_DEFICIT` o planejador pedia `HousePlans.plansFor`, a lista de casas; agora
  pede as roças da vez (`HousePlans.plansForNext`).
- **Casa de reserva (Regra 164):** sem outro tipo com lote, a casa só sai se for obrigatória ou se as camas ainda
  estão abaixo de adultos + 4 (`ConstructionPriority.fallsBackToAHouse`). Antes o tipo recusado bastava.

### Adicionado
- **Armazém pequeno (Regra 165):** galpão `storage_small` de 7×7 por 5 (179 blocos, 8 baús, porta ao sul), um por
  estilo com os materiais do `storage_majest`, gerado por `scripts/gen_storage_small.py`. Quando a vila precisa de
  armazém, o galpão sai primeiro; o `storage_majest` (11×12, 604 blocos) só depois de um galpão terminado, e aí à
  frente dele. No jogo da 0.3.110 o grande ficou 63× sem lote.

### Alterado
- **Roças (Regra 163, emenda da 67):** vale a maior das contas — uma a cada 15 adultos ou uma por fazendeiro; o
  fazendeiro sem roça põe a roça na frente da fila mesmo antes do 16º adulto.

## [0.3.110] — pulo de 2 e de cerca, construtor no chão, pulo do telhado, cercado livre, comer enche a vida (2026-10-29, JAR local, não jogado)

Branch `fix/playtest-0102`, commits `878d209` e `e92e1fe`. Pedidos do autor depois dos jogos da 0.3.109 e de um JAR
0.3.110 gerado antes da bateria.

### Adicionado
- **Pulo (Regra 159):** o aldeão da colônia sobe 2 blocos de um passo e passa por cima da cerca; força de pulo
  0,42 → 0,62 (`ColonyPathing`, `LandPathNodeMakerMixin`).
- **Descida do telhado (Regra 160):** o encalhado em pé sobre construção se joga rumo ao chão mais perto, até 8
  blocos; depois de 3 pulos sem sair é posto no chão (`RoofDescent`).
- **Comer enche a vida (Regra 161):** quem come ou recebe comida fica com a vida no máximo (`VillagerMeals`). Sem
  teste próprio.
- **Miolo do cercado (Regra 162):** o pedreiro tira o chão natural e a planta de dentro dos cercados da colônia
  (`GroundSmoothing.clearPens`). Sem teste próprio.

### Mudado
- **Construtor do chão (Regra 160):** o lugar de pé que ele procura fica no máximo 1 acima do chão da obra
  (`BuilderApproach`).
- **Mina (emenda da Regra 119):** ao recomeçar, a escada volta à boca que a mina lembra e vira de rumo; boca nova
  nunca (`MineRestart`, `MineEntrance.rememberedMouth`).
- **Alisamento (Regra 162):** não mexe dentro da caixa de construção ou obra da colônia, com 1 de folga.

### Verificação
- 1663 unitários, 939 GameTests com `--rerun-tasks` (rodada final verde; `ShepherdHerding`, `ShepherdFeeding` e
  `Builder ground` falharam uma vez cada nas anteriores), 153 Python.

## [0.3.109] — solo largo em volta da vila, mineiro e cascalho, cama fora da escada (2026-10-29, JAR local, não jogado)

Branch `fix/playtest-0102`. Jogo da 0.3.108 (`docs/research/2026-10-29-jogo-0108.md`) e estudo do solo
(`docs/research/2026-10-29-solo-fora-da-vila.md`).

### Mudado
- **Solo em volta da vila (Regra 152):** na vila, o degrau de 1 de antes; em volta, a mistura suave do nível da vila
  com o terreno natural numa faixa de 4 vezes o desnível, de 16 a 64 blocos — sem escada nem paredão. A vila
  referencia os chunks até 64 além das peças (o jogo, 12), só na geração. A conta parte do topo de verdade de cada
  coluna, e a margem da água fica natural. A árvore em pé sobre chão cortado sai inteira. Na bancada de 6 cenários,
  contra a 0.3.108 (janela de 200 × 200): colunas com chão sobre vão caem em todos (taiga 1532 → 1319, deserto 941 →
  850), o maior degrau fica igual (11 nas montanhas), e os paredões (degrau de 4 ou mais) sobem 8 a 25 % entre 8 e 24
  blocos da vila — o relevo natural que a faixa de 16 aplainava. O plano de uma vila leva 5 a 6 s (era 20 s com a
  primeira versão).

### Corrigido
- **Mineiro soterrado (Regra 157):** não quebra o bloco que tem, acima e pelo ar, cascalho, areia, água ou lava.
- **Aldeões presos na casa de escada de mão (Regra 158):** ninguém dorme no andar de baixo da
  `plains_small_house_5`; quem dorme ali muda de cama uma vez por dia.

### Adicionado
- **Bancada:** `ground_report.py` mede paredão (degrau de 4 ou mais) e o que ficou no ar numa janela de 200 × 200.

### Pendente
- O portão da mina fica ao lado da entrada real da escada (visto no jogo); argila nunca achada; fazendeiro parado;
  construtor sem tronco e tocha; lenhador e pastor sem caminho.

## [0.3.108] — pedreiro alisa a vila, construtor nivela o lote, portão da mina (2026-10-29, JAR local, não jogado)

Branch `fix/playtest-0102`. Pedidos do autor no mesmo dia da 0.3.107.

### Adicionado
- **Pedreiro alisa o chão da vila (Regra 156):** sem tarefa, uma janela de 24×24 por passada varre a caixa da vila;
  buraco tampado, calombo de qualquer tamanho vira rampa de degrau 1, até 32 colunas por passada. Nunca mexe em
  construção, peça da vila, obra ou bloco do jogador, em roça e água, nem a 8 da boca da mina.
- **Construtor nivela o lote (O2):** com a obra parada, alisa o chão da obra aberta e de 6 blocos em volta.
- **Portão da mina (Regra 155):** a estrutura do autor (`mine_entrance.nbt`, 9×7×5) no lugar do arco de
  pedregulho, com as três pistas da escada no centro do vão; baú e barril só de enfeite.
- **Bancada:** `biome_sim.py --all --days 0` mede o solo da vila em 100×100 em todos os biomas de superfície
  (`solo.txt` por bioma, `scripts/ground_report.py`).

### Mudado
- **Solo da geração:** calombo isolado de até 4 colunas é cortado ao nível em volta; o que não é chão (casa,
  árvore, roça) fica fora da conta e não puxa o chão vizinho.
- **CI:** Python 3.13 fixo (o Pillow não tinha pacote para a 3.15).

### Pendente
- O pedreiro ajudar a assentar (O1) e aplainar o canteiro antigo (O7) — o alisamento da vila cobre parte do segundo.

## [0.3.107] — solo suave na geração, materiais que aparecem e ajudas (2026-10-29, JAR local, não jogado)

Branch `fix/playtest-0102`. Pedidos do autor depois do jogo da 0.3.106.

### Adicionado
- **Solo da vila suave na geração (Regra 152):** ao gerar cada chunk da vila, antes das peças, o chão da área mais 16
  é refeito — buraco tampado, degrau de 1, casa e água no lugar, borda até o terreno natural. Só em mundo novo.
- **Ajudas (Regras 153–154):** o sem profissão carrega (boca da mina e baús cheios); o pastor alimenta o rebanho para
  cruzar; o carpinteiro adianta tábua, escada e laje; pedreiro e carpinteiro fazem antes o que a obra pede; o
  fazendeiro faz composto.

### Mudado
- **Materiais (T1, T5):** neve e argila aparecem quando pedidas; o fundidor faz vidraça do vidro; o lenhador busca
  primeiro a espécie pedida.
- **O5, O6:** árvore inalcançável fica de fora um dia; bosque de 4 a 6 da vila; areia e argila buscadas até 40 além
  da borda.
- **CI:** instala o Pillow para os testes dos mapas.

### Pendente
- O2 (construtor com a obra parada), o pedreiro ajudar a assentar (O1), aplainar o canteiro antigo (O7).

## [0.3.106] — trajeto pela rua e o primeiro degrau do ramal (2026-10-28, JAR local, não jogado)

Branch `fix/playtest-0102`. O que ficou pendente da 0.3.105.

### Adicionado
- **Trajeto longo pela rede de ruas (Regra 151):** de 24 blocos para cima, o aldeão da colônia vai à rua mais perto
  (até 8), anda por ela em trechos de até 32 passos até a coluna mais perto do destino e sai dali; vai direto quando a
  rua não liga os dois pontos ou a volta passa de 2× o direto.

### Corrigido
- **Mineiro e o ramal novo:** o primeiro degrau do caracol do ramal novo era recusado como alto demais enquanto ele
  subia o caracol até lá, e a recusa encerrava o ramal (11 no jogo da 0.3.104). O julgamento de perto agora procura
  o caminho a pé antes de recusar.

## [0.3.105] — terreno plano, rua só de caminho, água e portas (2026-10-28, JAR local, não jogado)

Branch `fix/playtest-0102`. Pedidos do autor depois do jogo da 0.3.104 na savana
(`docs/research/2026-10-28-jogo-0104-savana.md`).

### Mudado
- **Rua só de caminho (Regra 138):** a borda é o mesmo caminho do meio; o cascalho, a terra grossa e o arenito
  que a colônia já assentou voltam a ser caminho na passada do pedreiro.
- **Vila gerada em terreno plano:** as cinco vilas do Minecraft geram com `beard_box` (aterra embaixo e corta em
  cima de cada peça). Só em chunks novos.
- **Porta → rua (Regra 123):** caminho de 1 bloco, e as casas da vila original também são ligadas.
- **Canteiro novo (Regra 31):** retângulo 9×9 em chão plano ao lado da fazenda, água na linha do meio.

### Adicionado
- **Trajeto do aldeão da colônia (Regra 151):** a água custa 48 por nó (Vanilla 8), e ele só nada sem volta a pé;
  dentro da caixa da vila, o gramado custa mais que a rua.
- `stuck_map.py` sem argumentos lê o log e o diário da pasta do jogo.

### Pendente
- Trajeto longo (~24+) pela rede de ruas; a recusa do mineiro depois de andar até a pedra 9 acima; T1 (neve, espécie
  de madeira), T5, L3, O1–O8.

## [0.3.104] — decisões do diagnóstico: gelo, pastor, mineiro e mapa de encalhe (2026-10-28, JAR local, não jogado)

Branch `fix/playtest-0102`. Escolhas do autor sobre o diagnóstico da 0.3.103
(`docs/research/2026-10-28-diagnostico-e-decisoes-0103.md`, §3).

### Corrigido
- **Gelo na obra (T1, parte):** gelo, gelo compactado e gelo azul surgem quando a obra os pede (Regra 88); a
  neve continua vindo da pá.
- **Pastor preso no curral (T2, Regra 150):** tosquia a até 4,5 blocos do olho, por cima da cerca, sem entrar.
- **Mineiro recusando pedra em cadeia (T4):** a pedra alta demais ou sem caminho é posta de lado na escolha
  (`SKIPPED` no diário) e a próxima é pedida na mesma passagem, até 4.

### Adicionado
- **Área forçada que cresce (D4):** a simulação e a bancada forçam os chunks da caixa da vila conforme ela
  cresce; `VC_STATE` ganhou `box`.
- **Mapa de encalhe (T3):** `scripts/stuck_map.py` lista e desenha os lugares de teleporte e encalhe.

### Pendente
- T1 (neve na pá, espécie de madeira, madeira equivalente), T5, L3, O1–O8, D1; a recusa depois de andar até a
  pedra 9 acima (doc, §5).

## [0.3.103] — ruas naturais, centro fixo, diário da vila e mina mais rasa por nível (2026-10-28, JAR local, não jogado)

Branch `fix/playtest-0102`. Achados de duas simulações de 10 dias de uma taiga e da auditoria
`PROJECT_AUDIT.md`.

### Adicionado
- **Ruas (Regras 138–140):** chão de rua com mistura gasta (cascalho e terra grossa na borda, arenito na
  areia), protegido de mineração e coleta; lote escolhido pelo mapa de interesse (distância, altura e caminho
  até a rua); rua esticada com 3 de largura, pela ponta mais perto do centro.
- **Diário da vila (Regra 147):** `VC_EVENT` a cada fato (obra aberta e fechada com as peças contadas no
  mundo, caixa, camas, teleporte, nível da mina, morte), `VC_DAY` com o tempo das profissões no dia de jogo e
  `VC_AUDIT` conferindo camas, trabalhadores e peças da obra contra o mundo; `state_report.py` lê os três.
- **Ajudantes (Regra 149):** o pedreiro sem tarefa tapa falhas de até 2 blocos no meio da rua e nivela em
  volta da casa pronta; o fundidor leva o minério da boca da mina aos baús públicos e acende a rua escura.
- **Produtos de valor (Regra 146):** teto 512; o fundidor funde todo minério cru e assa a carne; o pedreiro faz
  degrau, laje e muro de pedregulho, tijolo entalhado e arenito cortado — cada receita na sua proporção.
- **Scripts:** `village_map.py` (a vila vista de cima, antes e depois) e `road_map.py` (só as ruas, as
  ligações e o que a colônia fez); `biome_sim.py --snapshot`.

### Mudado
- **Centro fixo (Regra 141):** a caixa da vila cresce sem mover o centro; a busca de lote mede do centro ao
  canto mais longe; o lote da faixa anexada fica a até 48 blocos do centro, +10 por volta sem lote.
- **Noite (Regra 142):** o caminho de casa é buscado a 128 blocos; só vai à cama quem ficou parado em duas
  conferências seguidas.
- **Camas (Regra 145):** contadas na caixa inteira, não pela sonda de 64 blocos.
- **Mina (Regra 119):** salão de 9 × 9 em vez de 17 × 17 — um nível cava ~1.755 blocos em vez de ~4.875.

### Corrigido
- **Obra largada meio pronta (Regra 148):** a obra sem peça a pôr fecha pelo ciclo da colônia; parada no fim,
  o que falta surge no lugar e vai ao `supply-gaps.jsonl` (`END_OF_BUILD`).
- **Baú público (Regra 143):** sem o teto de 3 compartimentos por item; o lenhador não larga mais toras no
  chão com a vila a 38%.
- **Alvo de coleta inalcançável (Regra 144):** sai da memória por um dia (79 retornos ao mesmo alvo).
- **Carregar o mundo movia o centro fixo** da vila que cresceu para um lado (save).
- **Mina salva antes da 0.3.96** retomava com o cursor da geometria antiga: a forma da mina sobe para 9 e ela
  recomeça do primeiro degrau, pulando o já cavado.
- **A nota do lote** sobrevivia à troca de mundo.
- **A luz da rua carregava chunk:** a busca de luz e o lugar da lanterna não leem nem avisam chunk descarregado.

## [0.3.102] — tocha nova e o retrato da vila para análise (2026-10-28, JAR local, não jogado)

### Adicionado
- **Retrato da vila (`VC_STATE`):** a cada 5 minutos, por vila atendida, um JSON com população, ofícios,
  estado de cada um (Regra 129), tempo por ofício, estoque e baús cheios, obra, tarefas, mina, ruas,
  bancadas, animais e MSPT. Vai para o log e para `<mundo>/villagecolony/analytics/AAAA-MM-DD.jsonl`,
  que fica com o mundo entre sessões.
- **`/vc dados`:** grava o retrato na hora.
- **`/vc log` e `/vc bioma`:** mostram o retrato completo no chat (seção "Estado agora", com os travados
  nomeados).
- **`/vc bioma nota`:** a nota também vai para o arquivo de análise.
- **`scripts/state_report.py`:** a evolução de cada colônia entre sessões e versões.

### Mudado
- **Tocha da Colônia:** textura nova pela referência do autor — cabeça de chama laranja de 3 pixels com o
  centro claro sobre o cabo marrom de duas tonalidades, sem pixels soltos fora do modelo (o ícone do
  item mostrava sobras).

## [0.3.101] — corredor do lote natural na encosta (2026-10-28, JAR local, não jogado)

### Mudado
- **Corredor da obra até a rua (Regra 70, emenda, opção 3 do autor):**
  - tenta primeiro a serpentina pelo terreno (até 6 curvas, degrau de no máximo 1, sem cortar);
  - só sem volta por ela corta, e no máximo 3 de fundo (era 12);
  - os lados do corte descem em talude — 1 degrau por bloco, com a grama de volta no degrau — em vez do
    cânion de paredes retas.

### Limite
- O corredor que corre ao pé de um barranco natural mais alto que o corte deixa o barranco como está.

## [0.3.100] — ociosos e travados do jogo da 0.3.99 (2026-10-28, JAR local, não jogado)

### Mudado
- **Estoque cheio (Regra 133):** baús da vila a 80% pedem o armazém como próxima obra e um construtor a
  mais; lenhador, pedreiro e fundidor sem tarefa fazem produtos de valor (carvão vegetal, tijolo de pedra,
  pedra polida, pedra, vidro, terracota).
- **Sem ofício (Regra 134):** com todas as profissões na meta, o adulto que sobra vai ao ofício que a obra
  espera.
- **Tarefa que não rende não abre (Regra 135):** peça de tábua sem tábua com a tora reservada; lã sem
  ovelha lanuda ou com 64 no baú.
- **Fazendeiro (Regra 136):** alcance de 4,5 blocos com linha livre.
- **Mineiro (Regra 137):** preso acima do nível duas vezes, a escada recomeça na boca de superfície.

### Limites
- O lote de produto de valor é instantâneo e não conta como trabalho no `time_ledger`.
- O construtor a mais só vem com os baús a 80%.

## [0.3.99] — caminho rente ao chão e sem travar o servidor (2026-10-28, JAR local, não jogado)

### Corrigido
- **Blocos altos nascendo do nada (jogo da 0.3.98):** o caminho aterrava até 4 blocos por coluna, e na
  encosta e na depressão levantava paredes de terra. Agora é rente ao chão: troca só o bloco de cima,
  cobre só o buraco de 1 entre vizinhos no mesmo nível ou acima, corta no máximo 1, nunca põe bloco acima
  do terreno e por cima só tira planta; cada coluna de lado segue o próprio chão, e o caminho estreita
  onde ela não cabe.
- **Travão de 12 s:** a vila traçava todas as portas sem ligação no mesmo tique, cada falha olhando
  40.000 estados e relendo o mundo. Agora é um traçado por passagem, o chão de cada coluna lido uma vez
  por traçado, a porta sem saída volta só uma hora depois, e o log diz quantos ms o traçado levou.
- Os aterros já feitos pela 0.3.98 ficam no mundo (escolha do autor).

## [0.3.98] — playtest 0.3.97: obra presa, tocha, mina, horta e as passivas das bancadas (2026-10-27, JAR local, não jogado)

### Corrigido
- **Obra parada 15 min:** a água e a terra arada da horta da própria planta eram lidas como buraco na
  base (`FoundationPreparation`).
- **Horta pedida como material:** terra arada, trigo e água eram pedidos ao carpinteiro e buscados no
  chão; agora são moldados no lugar sem pedido (`AppearingPieces.needsNoStock`).
- **Fundidor parado com 626 pedregulhos:** o cru que também sai da fornalha (pedra) vem antes.
- **Rede de caminhos sem nenhum traçado:** a porta recuada das casas Vanilla não era achada.
- **Tocha da colônia invisível** com pacotes de textura: modelo próprio, versão de parede e item igual
  ao da tocha comum; tabelas de saque.
- **Tocha da mina caía:** agora vai no chão dos salões, numa grade de 12, nunca no degrau.
- **Escada da mina fechada:** o selo de água drena a célula da mina, e o caminho não passa na boca.

### Adicionado
- **Regra 128:** ninguém espera mais de 5 minutos; com 10 minutos, o produto surge.
- **Regra 129:** nome sobre a cabeça na cor do estado.
- **Regra 130:** 5 animais num poste pedem curral com prioridade.
- **Regra 131:** chão nivelado em volta da obra nova (anel de 2 + rampa de 3).
- **Regra 132:** painel das bancadas (shift+clique) e passivas por ofício.
- **Bosque:** uma em cada dez mudas da borda é de outra espécie.
- **Receitas:** bancadas com 1 diamante; tocha da colônia (4 tochas + 1 ouro → 4); caminho de areia pela pá.

## [0.3.97] — os sete pontos abertos: cama, ajudas, tocha, neve, veio, atalho e a rede de túneis fora (2026-10-27, JAR local, não jogado)

### Adicionado
- **Tocha da colônia (Regra 127):** o carpinteiro sem tarefa põe a tocha ao lado do caminho escuro. Ela
  tem luz 15, um anel de luz invisível em volta (área clara cerca de 3 vezes maior) e chama laranja, e
  monstro não nasce sozinho a 30 blocos dela.
- **Ajudas de quem está sem tarefa (Regra 127):** o pastor colhe e replanta a roça, o lenhador cuida do
  bosque e o pedreiro recolhe neve com a pá quando a obra pede.
- **Atalho ao chafariz (D5):** a porta ganha ligação direta quando a rede dá mais de 2 vezes a volta.

### Mudado
- **Cama e tarefa (Regra 74):** a troca de cama vale quando a soma das caminhadas cai 16 blocos, e a
  tarefa vai primeiro a quem mora mais perto do lugar do ofício.
- **Veio (Regra 119):** o veio nunca sobe acima da altura em que começou.

### Removido
- **A rede de corredores da mina (ADR-042)**, parada desde a mina em caracol: cerca de 1.375 linhas.
  O save antigo carrega e ignora as chaves dela.

### Corrigido
- **Teto de 500 linhas:** um commit intermediário (94932be6) saiu com o teste de tamanho falhando; a
  correção veio em 398ddc75.

## [0.3.96] — mina em caracol, rede de caminhos e correções da lista (2026-10-27, JAR local, não jogado)

### Mudado
- **Mina em caracol (Regra 119):** cada nível desce por um caracol de uma volta (4 lances de 3 degraus,
  1 bloco por degrau), abre um salão de 17×17×3 e desce de novo pelos quatro cantos, cada canto até um
  salão próprio; o nível seguinte desce do meio do salão do primeiro canto. Nenhuma célula cavada é chão
  de degrau ou de salão, e a volta é pelo mesmo caminho. A rede de túneis (ADR-042) está desligada.
- **Rede de caminhos (Regras 123 a 125):** cada construção pronta se liga pela porta ao ponto mais
  barato da rede, ou ao centro da vila. O caminho tem 3 de largura, degrau de no máximo um, buraco
  aterrado e caminho de terra; o corte é curto e a subida é em serpentina. Os caminhos se unem e não
  correm colados. Quem assenta são o pedreiro, o carpinteiro e o fundidor sem tarefa, um por vez. Isto
  substitui o corredor de 1 bloco da Regra 70.

### Corrigido
- **Fazendeiro sem tarefa (Regra 121):** a roça conhecida responde antes da varredura do raio.
- **Tarefa do lenhador sem fim (Regra 120):** a tarefa fecha concluída quando o alcance esvazia.
- **Cercados (Regra 122):** o chão do curral fica caro no caminho de quem não é pastor
  (`LandPathNodeMakerMixin`), e quem fica cercado sem portão larga a cama de dentro.

### Adicionado
- **3 blocos entre construções (Regra 124):** o lote mais perto que isso é recusado (`TOO_CLOSE`).
- **Peça colorida branca (Regra 126):** cama, lã, tapete e estandarte de qualquer cor saem brancos.
- **Diário:** os motivos que mais ficavam sem código ganharam código (Regra 112).

## [0.3.95] — ninguém sufoca nem fica preso, e o armazém é do bioma (2026-10-27, JAR local, não jogado)

Correções feitas a partir dos cinco logs da 0.3.93 (23 a 26-10: savana, planície, neve, taiga e deserto).

### Corrigido
- **14 aldeões sufocados ao ir para a cama** (12 na neve, 2 no deserto): o teleporte punha o aldeão em
  pé no colchão sem conferir o teto. Agora ele pousa onde o corpo inteiro cabe; em cama de teto baixo,
  vai para o chão livre ao lado (Regra 114, `SafeLanding`).
- **Preso por horas:** o construtor da savana ficou 4 h e o mineiro da taiga 3,5 h. O preso sem cama
  vai para o chão do centro da vila (`BedTeleport.toSafety`). Quem passa 3 rodadas com todas as saídas
  do cercado falhando é posto logo atrás da cerca (Regra 114, `PenLift`).
- **Armazém nascendo dentro do solo:** o modelo do mod sem porta pisa na camada 0, no nível do chão,
  e o lote é nivelado como o de uma casa (Regra 115).

### Adicionado
- **Um armazém por bioma** (`colony/<estilo>/storage_majest.nbt`, gerado por
  `scripts/storage_variants.py`): cada um usa a madeira e a pedra do seu bioma, e o do deserto usa
  arenito no lugar da madeira. Folhas, alçapões e teias saíram de todos os modelos (Regra 115).
- **Argila na terceira busca vazia**, em todo bioma (Regra 116).
- **Ração do pastor:** quando nenhum baú tem comida da espécie, a ração vem sozinha
  (`VC_SUPPLY` `ANIMAL_FEED`, Regra 117).
- **Bosque do deserto:** o dobro de mudas, espalhadas por pontos sorteados das bordas (Regra 118).

## [0.3.94] — a obra parada em peças de lado não prende a vila (2026-10-27, JAR local, não jogado)

### Corrigido
- **Vila parada duas horas (jogo da 0.3.93 no deserto):** o armazém chegou a "5 blocks left" com as
  cinco peças de lado; o construtor esperou os 5 minutos e soltou a obra, o planejador não reabre
  tarefa quando nada há a pôr, o fechamento de emergência só aceita até 4 peças sem apoio, e nenhuma
  obra nova abria com aquela aberta. Agora, a cada ciclo, toda peça de lado volta à fila e a tarefa
  reabre; depois de 4 voltas a peça surge no lugar (`VC_SUPPLY` `STUCK_PIECE`) e a obra fecha
  (Regra 113, `PieceRescue`, `StuckPieces`).

## [0.3.93] — regras v2 avaliadas (2026-10-22, `8b30c7dc`, JAR local)

### Adicionado
- **Lista declarada de suprimentos (Regra 111):** o que surge sem uma profissão obter está em
  `SupplyException` e deixa a linha `VC_SUPPLY`; `scripts/supply_report.py` soma por exceção e item.
- **Código único de bloqueio (Regra 112):** toda desistência no diário leva um código (`BlockCode`), e o
  `action_report.py` agrupa por código.
- **Cama, porta e baú obrigatórios (C-02, Regra 21):** sem apoio, ganham o chão do bioma embaixo
  (`FunctionalPieces`); só faltam com `VC_FUNCTIONAL_MISSING`.

### Corrigido
- **Troca de cama transacional (Regra 74):** a troca leva o baú junto (remarca o do dono antigo ou
  põe um ao lado da cama nova) e mede a caminhada real pelo mapa a pé (`Walks`).
- **Nada que a colônia corta some (Regra 110):** o que a terraplanagem e o corte do corredor tiram vai
  aos baús públicos; o que não cabe cai no chão (`Cuttings`).

### Documentação
- Avaliação do "Regras Consolidadas v2" e desenho da configuração (`docs/research/2026-10-22-*`).

## [0.3.92] — cama perto do trabalho (2026-10-22, `ac984d41`)

### Adicionado
- **Regra 74:** uma vez por dia, ao amanhecer, cada aldeão passa à cama livre mais perto de onde
  trabalhou de fato (mediana das últimas ações do diário), só com ganho de 16 blocos e quando os dois
  lados de uma troca ganham (`BedPlan`, `BedChoice`).

### Testes
- `ColonyDetection` e `Crafting` não caem mais pela colônia da arena vizinha (`runColonyCycleNow`);
  `MinerDirectPathGameTest` para a navegação antes de cada prova (`navigation.stop()`, KF-007).

### Documentação
- Regras 75–109: 35 lógicas do código registradas; o README traz a tabela completa, gerada por
  `scripts/rules_to_readme.py`.

## [0.3.91] — a busca com corte não trava o servidor (2026-10-22, `0e3baf50`)

### Corrigido
- **Travadas de 3 s na busca do corredor com corte:** memória por passo, teto de 50 ms por busca e
  retomada no ciclo seguinte (`Corridor`, `StripLot`).
- O `runGametest` começa cada bateria com o mundo de teste apagado, como o CI.

## [0.3.90] — o crash da 0.3.89 (2026-10-22, `8c3c4181`)

### Corrigido
- **NPE em `Corridor.plan`:** o estado da busca era `Comparable` de forma inconsistente com `equals` e
  sumia do `HashMap` quando o balde virava árvore; a fila usa um `Comparator` (`CorridorStateTest`).
- Mutação do Core de volta acima do limiar de 85% (testes novos do Core).

## [0.3.89] — fazendeiro, mineiro, corredor, pastor e caminho de areia (2026-10-22, `8028ba7b`)

### Mudado
- O fazendeiro a 3 blocos da planta alcança — o braço inclui a borda.
- O mineiro nada ao ar livre; a água só é proibida debaixo da terra (Regra 71).
- O corredor da faixa corta degraus na duna, num vale de três (Regra 70).
- Pastor: rebanho de até 8 e abate acima de 6; um curral por espécie, lotado pelo tamanho; curral novo
  quando todos estão cheios (Regras 68 e 72).

### Adicionado
- **Caminho de areia**, o caminho exclusivo da vila do deserto (Regra 73).

## [0.3.88] — mineiro em profundidade, acesso cavado, corredor (2026-10-22, `b1844629`)

### Mudado
- O mineiro não constrói caminho para fora da montanha e desce antes de ir de lado (Regra 71).
- Acesso cavado da vila até o nível quando a entrada da mina no alto não se alcança.
- Corredor de um bloco, da porta em linha reta, curvas em ângulo reto (Regra 70).

### Corrigido
- Lote achado em outro lugar não encerra a faixa anexada; a volta sem lote diz por quê.

## [0.3.87] — encalhe, trigo, mina com alcance e lote na faixa (2026-10-22, `7f6fc112`)

### Mudado
- Lote dentro da faixa anexada, com caminho a pé até a rua (A5).
- A escada da mina insiste em outros pontos, e a boca nova precisa ser alcançável a pé.
- Mais trigo para o rebanho: semente da lavoura mais rara e sementes do plantio guardadas.

### Corrigido
- O vaivém de um túnel conta como o mesmo lugar para a cama (encalhe).

## [0.3.86] — A1, C1, B1 e D2 do deserto (2026-10-21, `d7eb0c5f`)

### Mudado
- **A1:** o trecho de rua em crescimento que para diz o que o parou.
- **C1:** quem chega ao lugar de trabalho alcança a pedra.
- **B1:** sem arenito, o pedreiro o faz da areia da vila.
- **D2:** a ceia deixa no baú um par da comida do rebanho.

### Documentação
- KF-007 registrada (`MinerDirectPathGameTest` intermitente).

## [0.3.85] — corredor de 2 blocos em volta da casa no lote aplainado (2026-10-21, `9f4672fc`)

## [0.3.84] — deserto: arenito liso primeiro, ferro que descansa, mina que desce e chão firme (2026-10-21, `84c920a6`)

## [0.3.83] — quem mora abaixo do trabalho muda de casa para a altura dele (2026-10-21, `d4b1c794`)

## [0.3.82] — sem escada fixa e sem subir por pilar — movimentação natural (desfaz parte da 0.3.81) (2026-10-21, `9eae5855`)

## [0.3.81] — as duas alturas da vila — subida para todos, escada fixa, viveiro e roça na areia (2026-10-21, `71abe3ce`)

## [0.3.80] — deserto: mineiro da casa baixa sobe até a mina, grama no curral, viveiro perto do lenhador, terracota/feno/argila aparecem (2026-10-21, `984f321f`)

## [0.3.79] — deserto: fazendeiro chega à roça, caminhada por etapas e grama no poste da ovelha (2026-10-21, `84ae294c`)

## [0.3.78] — deserto: a vila da duna volta a construir; animais na fundação (2026-10-21, `6472ffeb`)

## [0.3.77] — a peça que o construtor não alcança surge no lugar depois de 3 tentativas (2026-10-20, `119fad7e`)

## [0.3.76] — rota própria para os itens do registro de faltas (2026-10-20, `fcf199e9`)

## [0.3.75] — terraplanagem do lote, fase 1 — desnível de até 2 é aplainado até a rua (2026-10-20, `db4bdd64`)

## [0.3.74] — estrutura de teste e registro por bioma — /vc bioma, VC_BIOME, relatório e cobertura (2026-10-20, `24448dbe`)

## [0.3.73] — o mineiro escora o teto de areia em arenito antes de quebrar, e tapa com a pedra do bioma (2026-10-20, `a2725c6d`)

## [0.3.72] — caminho com o bloco natural do bioma, e a obra limpa o lote na mata fechada (2026-10-20, `c74041cd`)

## [0.3.71] — peça que trava a obra aparece no baú do construtor, e a falta fica registrada (G2) (2026-10-20, `6b159f12`)

## [0.3.70] — a casa fundadora limpa o próprio lote (G1) (2026-10-20, `cf97cb9e`)

## [0.3.69] — vila espalhada e vila na borda de bioma viram colônia (2026-10-20, `5c983a27`)

## [0.3.68] — as bancadas funcionam de verdade para o jogador, como a estação Vanilla (2026-10-20, `690dee98`)

## [0.3.67] — os 3 defeitos graves da varredura de 20-10 (bancada, leituras por tique, não-mineiro preso) (2026-10-20, `0d7839f5`)

## [0.3.66] — o artesão vai até a bancada antes de fabricar (mod → vanilla → normal), com salvaguarda (2026-10-15, `4ba40fad`)

## [0.3.65] — cada bloco do mod com os 6 lados diferentes (texturas HD) (2026-10-15, `0ac5a474`)

## [0.3.64] — só o mineiro remodela o terreno para escalar (vila montanhosa) (2026-10-15, `fc11a631`)

## [0.3.63] — bancadas HD, receitas e luz 14, e F3 parcial da mina (2026-10-15, `98a267bb`)

## [0.3.62] — bancada do mod para as 8 profissões, com texturas novas (2026-10-15, `31333436`)

## [0.3.61] — o desvio do mineiro respeita o beco — fecha o P1 numa parede de caverna (2026-10-15, `30f4490f`)

## [0.3.60] — o mineiro desvia para a pedra ao lado antes de largar (P1) (2026-10-15, `34294d97`)

## [0.3.59] — conserto do mineiro (DirectPath) e STATE (2026-10-14, `75130165`)

## [0.3.58] — expansão mais ágil para a vila madura não ficar ociosa (2026-10-14, `b4830e6b`)

## [0.3.57] — a horta da casa surge sem gastar recurso (destrava a obra) (2026-10-14, `1247fb46`)

## [0.3.56] — o pastor aproveita o rebanho (abate excedente, cozinha sem carvão, ovos) (2026-10-14, `d90ccb91`)

## [0.3.55] — percurso por etapas até a boca da mina (MineApproachPath) (2026-10-14, `9ddcb036`)

## [0.3.54] — bancadas na aba Blocos Funcionais; obra destravada do ocupante parado (2026-10-13, `9feb6ab3`)

## [0.3.53] — cercado no nível da rua e aba do criativo para as bancadas do mod (2026-10-13, `5a305b83`)

## [0.3.52] — bancadas exclusivas do mod que dobram a produção da profissão (2026-10-13, `58116a10`)

## [0.3.51] — o enchimento de segurança da mina surge, sem gastar recurso da vila (2026-10-13, `1e6538c7`)


## [0.3.50] — baús se espalham sozinhos, sem viagem (2026-10-13, JAR local, não jogado)

### Mudado
- **Transferência automática e contínua entre baús (pedido do autor):** o depósito do que cada
  profissão cava/colhe/recolhe e a retirada para fabricar já eram automáticos, sem o aldeão andar
  até o baú (sempre foram: o mineiro, o lenhador e o artesão depositam/retiram no instante da ação).
  Agora, a cada ciclo, todo baú de profissão quase cheio (≤ 10 slots livres) espalha o excedente
  para os baús da vila sem profissão — não só quando um depósito transborda (`ProfessionChestOverflow.spread`).

## [0.3.49] — o mineiro reclama a frente de trabalho, não o nó mais raso (2026-10-13, JAR local, não jogado)

### Corrigido
- **Mineiro 336 "looking for stone" contra 12 "digging" (playtest 0.3.48, parado em "11 of 86" por
  33 min):** a reivindicação do nó partia da posição do corpo do mineiro, que sobe para depositar;
  ele pegava sempre o nó mais raso, cavava uma ou duas pedras e voltava. Agora parte do salão do
  nível, então reclama a frente de trabalho e cava vários antes de subir. Era a causa de o fundidor
  e a obra esperarem cobblestone (`NetworkDigging.nextTarget`).

## [0.3.48] — mina M: a frente do túnel anda, sem selar o nó por uma pedra (2026-10-13, JAR local, não jogado)

### Mudado
- **Mina (item 3 / proposta M):** a célula do corredor que o mineiro não alcança é **pulada** — o
  alvo passa para a próxima pedra à frente do túnel, em vez de contar falha e, em 3 falhas, selar o
  nó inteiro. O nó só falha quando **toda** a pedra que falta no corredor está recusada. Some o
  "out of reach" que travava a mina em todo desenho (reanálise de 13-10, C1 da mina).

## [0.3.47] — socorro único contra parada; tabela de regras consolidada (2026-10-13, JAR local, não jogado)

### Mudado
- **F4 — prazo único de socorro:** o ofício que anda sem chegar ao alvo é socorrido em 1 minuto
  (`WorkRescue.LIMIT` = 1200), e não mais em 2 minutos com seis cópias do número. A ação de parada
  de cada ofício fica como estava.

### Documentação
- **docs/RULES.md consolidado** (reanálise de 13-10, §3): a ordem das obras vira uma regra só
  (49, absorve 55 e 60 e o 1A); a mina (54) e a expansão (56) passam a descrever o que o código faz;
  a emenda da 51 (fazendeiro ajuda a obra) é revogada pela 59; regras 63 (F4) e 64 (rede de ruas).

## [0.3.46] — a vila volta a girar (2026-10-13, JAR local, não jogado)

### Mudado (decisões do autor sobre a reanálise estrutural)
- **1A — rodízio casa ↔ outro tipo de volta:** a vez da casa levanta casa enquanto as camas forem
  menos que adultos + 4; falta de cama continua mandando; uma oficina de cada tipo continua.
- **2 — reserva do artesanato:** o adiantamento vai até a maior casa + 32 de cada peça das plantas
  (teto geral de 64 mantido); "um pouco de tudo" sobe de 8 para 16 de cada item.
- **4 — ruas medidas como rede de caminhos conectados:** sem índice de ruas, a busca de lote traça a
  rede a partir do calçamento perto do centro (de bloco em bloco, degrau de 1, até 32 além da caixa)
  e anda direto por ela, em vez da varredura em anéis de ~20 min por volta.

## [0.3.45] — foco num perímetro, lote recuado da rua (2026-10-13, JAR local, não jogado)

### Mudado
- **A vila trabalha com o jogador num perímetro de 48 blocos em volta da caixa** (autor), e não só
  com ele dentro dela.
- **Lote recuado:** além do lote encostado na rua, a busca aceita o lote 3 blocos atrás dela, com os
  3 blocos do meio livres e andáveis; ao abrir a obra, eles viram caminho até a rua. A beira das
  ruas da vila gerada já tem as casas dela, e o terreno vazio de trás nunca era candidato.

## [0.3.44] — a caixa só cresce com rua e obra (2026-10-12, JAR local, não jogado)

### Mudado
- **Sem faixa vazia (pedido do autor):** a vila cheia não anexa mais terreno vazio; escolhe o melhor
  lado aonde uma rua da vila chega e puxa a rua para fora por ele. A caixa cresce com a rua calçada e
  com as obras, como antes da 0.3.37.

### Corrigido
- **Caixa inchada no save do autor:** a regra de medida passou ao modelo 3, e a caixa crescida por
  faixas vazias (0.3.37–0.3.43) é medida de novo no primeiro carregamento — a partir da vila gerada
  achada no meio das construções (o centro tinha andado), mais a folga de cada construção.
- A colônia abandonada na 0.3.42 voltou na 0.3.43 (27 aldeões registrados de novo).

## [0.3.43] — a vila não é mais dada como abandonada (2026-10-12, JAR local, não jogado)

### Corrigido
- **Colônia abandonada com 27 aldeões (playtest 0.3.42):** quatro anexos a leste em cinco minutos
  levaram o centro da caixa a 68 blocos das camas; a sonda, que parte do centro e só aceita vila a
  até 64 blocos, declarou a colônia ABANDONADA e soltou todos os trabalhadores — sumiram as placas,
  o overlay e todo o trabalho. Agora: vila dentro da própria caixa conta como viva; colônia com 3 ou
  mais trabalhadores vivos dentro da caixa não é abandonada; e a colônia gravada como abandonada
  volta sozinha (duas leituras) quando a sonda vê as camas dentro da caixa.
- **Anexo em disparada:** no máximo um anexo a cada 30 minutos, e só no lado aonde uma rua da vila
  consegue chegar (faixa sem rua não dá lote); sem lado assim, não anexa.

## [0.3.42] — a vila volta a construir (2026-10-12, JAR local, não jogado)

### Corrigido
- **Nenhuma obra desde a 0.3.36 (cinco sessões):** com camas sobrando, a vila só tentava a oficina
  que faltava; nenhum lote cabia e nada a tirava da vez. Antes, a casa entrava no rodízio e a vila
  crescia assim mesmo. Agora o tipo que passa uma volta inteira da varredura sem lote fica 30 minutos
  fora da vez e a vila tenta o seguinte; com todos os que faltam recusados, a casa entra no lugar.
  Sem obra, construtor, carpinteiro e pedreiro ficavam parados — era a causa de "todos produzindo menos".

### Mudado
- **Mudas fora da vila:** uma por vila a cada 5 minutos (eram 44 em 21 minutos, uma por lenhador
  ocioso a cada ciclo).

## [0.3.41] — a rua entra na faixa anexada (2026-10-12, JAR local, não jogado)

### Corrigido
- **Faixa anexada sem obra (playtest 0.3.40):** a vila anexou 16 blocos a leste, mas não havia
  ponta de rua virada para lá; a extensão de sempre calçou uma ponta a oeste e a faixa ficou sem
  rua — e sem rua não nasce lote. Agora, ao anexar, a vila acha a rua mais avançada para aquele lado
  (até 24 blocos por dentro da borda) e puxa um trecho dela para dentro da faixa, que o planejador
  calça a cada passagem; a extensão de sempre não passa por cima dele.

## [0.3.40] — profissões paradas (2026-10-12, JAR local, não jogado)

### Corrigido
- **Mineiro preso numa pedra (playtest 0.3.39):** a pedra da parede escolhida para enchimento não
  consultava a marca de fora de alcance — a mesma foi escolhida 53 vezes.
- **Lenhador em laço:** media só o próprio baú; cheio, encerrava a tarefa antes da árvore e a vila
  pedia outra na hora (128 vezes em 21 min). Agora conta também os baús públicos.
- **Vila sem obra por 23 min:** nenhum lote servia (115 mil recusas: faixa reservada da rua e nível
  da rua), e o anexo de terreno pedia 2 voltas da varredura, de 20 min cada. Uma volta completa sem
  lote já anexa a faixa.

## [0.3.39] — baú público, carpinteiro na rua, obra na borda (2026-10-12, JAR local, não jogado)

### Adicionado
- **Baú público:** a vila sem nenhum ganha um dentro de uma casa da colônia — encostado numa
  parede, a mais de 2 blocos de qualquer porta, com chão firme e teto; sai dos baús um baú pronto
  ou 8 tábuas.
- **Obra na borda:** uma em cada 5 obras novas procura lote só na faixa de 16 blocos da borda da
  vila (por dentro ou por fora); sem lote ali, a busca seguinte volta ao normal.
- **Carpinteiro:** guarda um pouco de todas as peças de madeira do jogo (escadas, lajes, cercas,
  portões, portas, alçapões, placas de pressão, botões, placas, escada de mão), não só as do estilo
  da vila; e, sem tarefa, calça as ruas como o construtor.

### Mudado
- **Fazendeiro e pastor não ajudam mais a obra;** só carpinteiro e pedreiro.

### Corrigido
- Baú público contava baú fora da caixa da vila (a varredura lê chunks inteiros).

## [0.3.38] — grama sozinha, árvore inteira, baús públicos, um poste (2026-10-12, JAR local, não jogado)

### Corrigido
- **Obra sem relva alta (playtest 0.3.37):** o construtor deixava a grama de lado por não
  alcançá-la e a casa terminava sem ela. Relva alta, grama e flores da planta agora surgem
  sozinhas a cada ciclo da obra, com as duas metades da planta alta; terra embaixo vira grama.
- **Toras no chão:** 267 toras caíram porque o baú do lenhador estava cheio. O excedente de
  madeira e de pedra crua vai para os baús públicos da vila (os sem ofício), e o mineiro guarda
  neles o que passa do teto por tipo, em vez de descartar.
- **Árvore pela metade:** a tarefa que acaba no meio da árvore derruba os troncos que ficaram.
- **Postes do pastor:** um poste por casa e um por cercado; com um poste solto perto, ele não
  põe outro.

## [0.3.37] — mina sem impasse; expansão do terreno B + C + D (2026-10-12, JAR local, não jogado)

### Corrigido
- **Mineiro 0% (playtest 0.3.36):** o túnel esperava pedregulho para o piso e os baús não tinham
  nenhum (37.297 esperas). Sem enchimento, o mineiro cava a parede do túnel para tirá-lo; o
  enchimento sai primeiro do baú dele; o fundidor guarda 64 de pedregulho para a mina.
- **Obra parada pela bancada de flecheiro:** o sílex não tem rota e nenhuma tarefa nascia, então a
  4ª tentativa nunca chegava. Rota sem caminho nenhum agora conta todo ciclo.

### Adicionado
- **Expansão do terreno (Regra 56):** casa reivindica 16 blocos em volta, oficina e roça 24 (B);
  depois de 2 varreduras sem lote, a vila mede os quatro lados e anexa 16 blocos no de chão mais
  plano e seco, nunca encostando em outra colônia (C); a rua cresce primeiro para esse lado e os
  lotes nascem na beira dela (D).

## [0.3.36] — mina minera; vila planeja por falta (2026-10-12, JAR local, não jogado)

### Corrigido
- **Mina em labirinto (playtest 0.3.35):** 1.411 blocos cavados deram 2 de ferro. A rede passa a
  túneis de ramal 1 × 2 a cada 4 blocos; todo minério ao alcance do braço a partir de um túnel aberto
  vem antes do túnel; a segurança só garante piso, fluido encostado e beirada de queda, e espera sem
  reler os baús quando falta enchimento ([análise](docs/research/2026-10-12-mina-labirinto.md)).
- **O retorno do mineiro subindo nunca quebra as 5 camadas sob a vila.**

### Mudado
- **Uma oficina de cada tipo:** com todas de pé, nenhuma se repete. **Casa só quando faltam camas.**
- **Roça grande primeiro;** a menor só onde a grande não cabe.
- **Fundidor ocioso adianta o cru** que sobra nos baús (8 por ciclo; fica a reserva da obra + 16).
- **Lenhador ocioso planta mudas** de tipos sorteados até 10 blocos fora da caixa da vila.
- **Pastor alimenta com qualquer comida** que o animal aceite, 2 pares por espécie a cada minuto.
- **Grama, capim e flores** da planta aparecem sozinhos; a obra não os pede.

## [0.3.35] — mina em rede (ADR-042) (2026-10-12, JAR local, não jogado)

### Mudado
- **A mina vira rede** depois da escadaria e do salão de cada nível: corredores 3 × 3 ligando nós
  a cada 7 blocos, até 4 nós do salão em cada direção; vários mineiros, um nó cada; o minério da
  parede é seguido primeiro (até 64 blocos); quando o nível acaba, a mina desce; no fundo, abre
  caminhos laterais e volta subindo pela rampa.
- **Mina segura:** a escadaria, o salão e cada corredor pronto têm piso garantido; aberturas para
  caverna e fluido são vedadas com pedregulho dos baús. Nó com água ou lava não se abre.
- **Caminho só pelo que está pronto:** de nó pronto em nó pronto até o corredor em obra.
- O nível em rede é gravado no save.

## [0.3.34] — mineiro destravado; proposta da mina em rede (2026-10-12, JAR local, não jogado)

### Corrigido
- **Mineiro 0% (playtest 0.3.32):** os mineiros desceram por quedas de 3 blocos e não voltavam; a
  perna da mina os mandava para a entrada do nível pelo degrau, e não à pedra que estava a pé.
  Agora, quando a navegação do jogo chega ao lugar de pé da pedra, ele vai direto
  (`MinerDirectPath`).
- **Mina parada com um ramal só aberto:** o nível só descia com os quatro ramais terminados, e o
  ramal cuja pedra ninguém alcança nunca terminava. Três desistências seguidas o terminam.

### Documentado
- Pesquisa da mina (save, MineColonies, Baritone) e proposta ADR-042 "mina em rede", aguardando o
  autor.

## [0.3.33] — obra esperando tijolo (2026-10-12, JAR local, não jogado)

### Corrigido
- **A obra esperava `bricks` para sempre:** a demanda só descia a receita de peça que já era
  recurso declarado, e `bricks` não é. Nenhuma tarefa de `brick` (fundidor) nem de `clay_ball`
  (coleta) nascia, e o suprimento de último caso não contava ciclo sem tarefa. Agora a peça sem
  recurso declarado desce pela receita do jogo até 3 degraus (escada de tijolo → tijolos →
  tijolo assado); lingote e vidro continuam com a conta própria.

## [0.3.32] — playtest da 0.3.31: mina na borda, obra, ócio e overlay (2026-10-11, JAR local, não jogado)

### Mudado
- **Regra 53 — boca da mina só na borda:** com a caixa da vila medida, a boca nasce na faixa
  de até 8 blocos da linha da caixa (também quando a mina recomeça ou muda de lado no fundo).
  Com a mina aberta, o mineiro sem ramal livre não cava mais a encosta em volta da vila.
- **Overlay em pixel:** moldura medieval (madeira, latão, cantoneiras de ferro) com o pixel do
  tamanho do pixel da fonte; ícones 16×16 com contorno para os oito ofícios e os três estados da
  obra; placa da obra em português ("Casa média (planície) 62/292", "Falta: Cama branca ×1");
  `pt_pt.json` (o jogo do autor está em português de Portugal e o overlay saía em inglês).
- **Fazendeiro** com nada maduro e nenhum canteiro vazio ajuda a obra.
- **Tábua e carvão vegetal com teto:** sem obra pedindo, a tora só vira tábua até 64; o fundidor
  não faz nada "para as obras" acima de 64 (o carvão vegetal conta o mineral).
- **Obra com só até 4 peças sem apoio** (tocha de parede sem parede), depois de duas janelas de
  paciência, larga essas peças e fecha (`VC_UNSUPPORTED`), em vez de prender a vaga de obra.
- **Antes de surgir**, o que a vila já tem em outro baú é levado ao baú da profissão.

### Corrigido
- Obra que volta do save voltava girada pela rua nova, por cima dela mesma (292 peças "por pôr",
  27 blocos da própria casa limpos, 120 "no caminho"): volta no giro em que foi levantada.
- Construtor ocioso 85%: a vaga do ajudante contava como a tarefa da obra, e o construtor que a
  largou não recebia outra por 18 min.
- Construtor dentro da mina mandado a uma galeria debaixo do lote.
- Mineiro na superfície andando para a entrada enterrada embaixo dele quando a pedra estava no
  fim do ramal; mineiro 2+ blocos abaixo do destino girando no mesmo buraco (agora sai pela fuga).

## [0.3.31] — pedidos do autor depois do playtest da 0.3.29 (2026-10-11, JAR local, não jogado)

### Mudado
- **O que surge no baú surge na quantidade toda** que a obra ainda pede, e não um por vez.
- **Troca de ofícios desligada:** nem a regra do ócio nem três desistências tiram mais o
  aldeão do ofício. O teto de 15% da Regra 51 continua como medida.
- **Lenhador:** corta a árvore mais perto dele, dentro do alcance da vila, e não mais a do
  centro primeiro (a ordem "do centro para a borda" de 08-10 foi substituída).
- **Pastor:** leva os animais para dentro do cercado com lugar mais perto da casa (até 5 por
  cercado; com mais, tenta outro), entrando pelo portão. Sem cercado com lugar, amarra na cerca
  mais perto, como antes. Sem cerca, põe um poste ao lado da casa com uma cerca do baú e amarra.
  Com cercado com lugar, também leva para dentro quem estava só amarrado.

## [0.3.30] — depois do playtest da 0.3.29 (2026-10-11, JAR local, não jogado)

Playtest de 1h50 (19:26–21:16). TPS 20, mod 3,3%. O Spark falhou ao enviar (sem rede) e
salvou o perfil em `config/spark/`.

### Corrigido
- **Mina:** o degrau de volta da veia que desce não consultava a marca de fora de alcance.
  Os três mineiros ficaram 50 minutos na mesma pedra (30.079 recusas), e a mineração caiu
  de 31 para 13 blocos por minuto.
- **Obra presa na última peça:** a peça posta de lado por alcance só voltava se o apoio
  mudasse. A casa média ficou 25 minutos com 1 bloco faltando e sem tarefa. Agora, sem mais
  nada a pôr, ela volta, e o construtor que segura a obra também a tenta de novo.
- **Ciranda de ofícios:** o ofício parado só cede gente quando outro ofício tem falta para a
  obra. Foram 19 saídas em 90 minutos, de um ofício parado para outro também parado.
- **Fundidor com baú cheio:** o produto vai ao baú da vila com lugar; antes ele largava a
  fundição.

## [0.3.29] — o construtor começa a obra (2026-10-11, JAR local, não jogado)

### Mudado
- Só o construtor pega a tarefa que abre a obra; os outros ofícios entram como ajudantes depois
  (`BuildHelper`), perto da obra. Colônia sem construtor cai na regra do ajudante perto. Na 0.3.26
  o pedreiro tinha pegado a casa nova e o construtor ficou 92% parado.

## [0.3.28] — cobertura de blocos por profissão (2026-10-11, JAR local, não jogado)

Pedido do autor: todo bloco das estruturas da vila, e todo bloco que os produz, com
ofício responsável. Análise e contagens: `docs/research/2026-10-11-cobertura-de-blocos.md`.

### Mudado
- As peças fabricadas vão ao ofício do material: madeira ao carpinteiro; pedra, barro,
  terracota e fornalha ao pedreiro; metal, vidro, gelo e neve ao fundidor; lã colorida,
  tapete, cama e corante ao pastor; papel, livro, farinha de osso e feno ao fazendeiro.
  O carpinteiro tinha 103 dos 187 itens; agora tem 42.

### Novo
- Carpinteiro e fundidor guardam 8 de cada item das plantas da vila e dos ingredientes
  deles, em rodízio, com a obra na frente.
- O fazendeiro colhe flores, grama, samambaia, bambu e cana e replanta; o fundidor
  recolhe gelo e neve.

### Corrigido
- O pedido nominal de peça não é mais encadeado como falta de recurso (o log mostrava
  "chained CRAFT_WOOD_MATERIAL for COBBLESTONE" e o carpinteiro convertia tábua à toa).

## [0.3.27] — depois do playtest da 0.3.26 (2026-10-11, JAR local, não jogado)

Playtest de 6 min (Spark `HGyazYR1VW`): TPS 20, mod 2,5%; a vila ficou 3 min presa numa
vidraça que o pastor pegou e não alcançou, e quase todo ofício parado sem demanda.

### Corrigido
- O ajudante de obra (outro ofício) só pega a obra a até 32 blocos dela e a solta depois de
  30 s andando sem chegar; o construtor mantém os 2 minutos.
- Com só peças de lado faltando, o construtor segura a obra esperando o material (até 5 min)
  e calça a rua enquanto isso, em vez de soltá-la para outro ofício.
- O lenhador larga a árvore depois de 30 s sem chegar mais perto dela; antes eram 2 min, e
  andar até árvore longe também contava.

### Novo
- Teto geral do estoque: 64 para bloco fabricado, 256 para bloco cru, acima só o que a obra pede.
- O carpinteiro e o pedreiro sem tarefa ajudam a obra, como o pastor (até 2 ajudantes).
- O britador é a primeira fonte de areia: enquanto há pedreiro e pedra a moer, ninguém sai
  atrás de areia na natureza e o fundidor sem areia vai ajudar outro ofício.
- A busca de areia volta direto à mancha lembrada mais perto da vila (raio 3 em volta).
- A muda da árvore cortada longe vai para o bosque perto do baú do lenhador (até o dobro).
- O fazendeiro ara canteiro novo na borda da roça, com água perto, quando nada está maduro.
- Aberta a escada da mina, os outros ramais abrem já, pulando a sala comum.

## [0.3.26] — depois do playtest da 0.3.25 (2026-10-11, JAR local, não jogado)

### Corrigido
- A vila decide com a última contagem completa dos baús enquanto a nova rodada de leitura não
  termina; a leitura parcial (8 de 20 baús) fazia o pedreiro produzir laje com 330 no baú.
- A mina nunca fecha por descida travada: um mineiro preso num buraco a 90 blocos fechou a mina
  boa. O ponto fica de castigo e o mineiro cava outro caminho.
- O fundidor parado sem areia solta a fornalha e vai buscá-la; antes os dois seguravam "fundir
  vidro" e a colônia contratou um terceiro só para pegar a areia.
- Fundir sem o cru em baú nenhum não abre vaga de contratação.

### Novo
- O britador do pedreiro entra também quando a obra espera vidro e não há areia nos baús.
- O fundidor guarda 16 areias de reserva; a areia da reserva nunca surge do nada.
- O artesão fabrica onde está: ninguém anda até o baú.
- O ajudante de obra larga a peça que não alcança e a deixa para o construtor.

### Mudado
- O bloco que nenhuma rota entregou surge no baú do construtor depois de 1 minuto (2 ciclos),
  e não 10 (segunda emenda na ADR-040).

## [0.3.25] — autossuficiência (2026-10-11, JAR local, não jogado)

Branch `claude/autossuficiencia`; análise e escolhas em
`docs/research/2026-10-11-autossuficiencia-e-ocio.md`. O aceite é um playtest único.

### Corrigido
- A peça deixada de lado por falta de material voltou a contar na demanda: a vidraça adiada zerava a
  meta de vidro e de areia, e nenhuma areia era coletada.
- Produção antecipada (lajes, escadas, cercas, pedra lisa) tem teto: o que a obra aberta ainda pede
  mais o maior uso numa casa do estilo da vila (antes: 318 lajes e 356 escadas para 15 pedregulhos).
- Peça de estoque e fornalha não gastam o cru que a obra aberta ainda vai pôr.
- Os quatro ramais da mina seguem abertos depois que o ramal zero acaba.
- O mineiro não volta à mesma coluna de caverna: o beco conta as recusas dos últimos 15 minutos.
- Tarefa de fabricação que termina com 0 peça não reabre outra igual.
- A tábua das escadas, lajes e cercas da obra entra na conta da madeira do carpinteiro.
- Fundidor: a reserva do cru é calculada uma vez por cru (era 72% do tempo do mod no Spark).

### Novo
- Britador do pedreiro: sem areia ao alcance, pedregulho vira cascalho e cascalho vira areia (2:1).
- Busca de areia gira de setor a cada varredura vazia; a resposta "há areia" usa a mesma sonda da busca.
- Sem rota para vidro, a vidraça da planta vira cerca de madeira.
- O bloco de pedregulho da planta aceita andesito, granito e diorito.
- Bosque-fazenda: 6 mudas por lenhador, e a árvore madura do bosque é cortada primeiro.
- Lenhador parado no caminho tenta um desvio (cavando) antes de largar a árvore.
- Compostor do fazendeiro: semente acima de 32 vira farinha de osso, usada na lavoura verde.
- Fazendeiro semeia com semente de qualquer baú da colônia.
- Regra do ócio: o titular único parado cede a um ofício em falta para a obra (o construtor nunca).
- O construtor sem tarefa limpa muda, flor alta e arbusto da faixa de construção (6 blocos da rua);
  ninguém planta nessa faixa.
- Planta ou árvore que o jogador tirou não volta naquele lugar (marca salva).

### Mudado
- A peça que surge no baú da obra é último recurso: 10 ciclos (~5 min) sem entrega com a rota
  trabalhando, e não 4 (emenda na ADR-040).

## [Não publicado] — correções do roteiro de 10-10 (2026-10-11, sem JAR publicado)

Nada disto foi visto em jogo; o aceite é o playtest da Fase 2.5 do roteiro.

### Corrigido
- Mineiro: a descida pela boca da mina tem prazo próprio (60 s de expediente sem chegar mais perto
  nem descer mais fundo); antes, quem ia e voltava a caminho de um patamar de pedra maciça segurava
  o único ramal da colônia sem prazo nenhum (roteiro 2.2, RC1).
- Mineiro: a rota até o nível de agora segue a escada cavada. Depois do giro da escada (ADR-037 M1),
  ela era calculada pelo rumo novo, e no save do autor a boca deduzida ficava 50 blocos ao lado da
  real, com patamares de pedra maciça no caminho (roteiro 2.2, RC2).
- Save: uma entrada malformada é descartada com aviso, em vez de apagar todas as colônias (AUD-02);
  o save grava a versão do esquema (AUD-03).
- Regras de profissão do Mod Menu: ordem ruim no save não apaga mais as regras (AUD-11).
- Bateria: `FreeChestCountGameTest` contava os aldeões dos testes vizinhos, que a varredura de 64 blocos
  alcança no mundo compartilhado (2 falhas em 8 rodadas em 11-10); agora conta só os da própria arena,
  com mutação conferida (AUD-21).

### Mudado
- A regra do ócio cede vaga pela soma ocioso + bloqueado + encalhado, a mesma do `time_ledger`
  (ADR-041 #3).
- `/vc log` aberto a qualquer jogador, com o tempo de cada ofício na última janela e a regra do
  ócio (AUD-19).
- O diário de ações grava o motivo de cada tarefa solta; `action_report.py` agrupa por motivo (AUD-25).
- O ciclo avisa, uma vez por aldeão, o trabalhador cujo `Brain` não roda a tarefa da colônia há 10 s,
  sinal de outro mod que trocou a IA do aldeão (AUD-12). `fabric.mod.json` sugere o Mod Menu.
- A fundação BigHouseMOD é colocada com a semente do mundo e do lugar (AUD-22).

### Verificado
- Na RC2: 1442 unitários, 704/704 GameTests em 3 rodadas. PIT não roda: as mudanças são todas em `fabric`.

## [0.3.24] — integração da linha Codex (2026-10-10, sem JAR publicado)

### Adicionado
- Despacho físico de material da obra (ADR-040): a contingência conta despachos de ciclo com tarefa
  aberta na rota, não consultas do construtor.
- Fundidor mantém a tarefa enquanto o cru falta; calcita na meta do mineiro; rota física para material
  de obra sem `ResourceType`; relatório de log separa fallback de estoque.

### Mudado
- O servidor não escreve mais a profissão no nome do aldeão; o painel do cliente com o mod a mostra.
- O texto da profissão no painel é sempre visível (a opção de escondê-lo saiu do Mod Menu).
- Peças adiantadas da obra não gastam mais tentativa de contingência.

### Verificado
- 1402 unitários, 696/696 GameTests em 3 rodadas, 105 Python, PIT 1807/2112 (85,56%). Nada visto em jogo.

### Atenção
- A linha Codex numerou de novo 0.3.7 a 0.3.12 em 09-10 e 10-10 (P0.7, P0.8). Esses números não
  são os das entradas abaixo; o que eles trouxeram entrou aqui, na 0.3.24.

## [Não publicado] — auditoria técnica de 2026-10-10

Nada muda no JAR: a auditoria não alterou código de produção.

### Adicionado
- `scripts/audit/`: oito verificações reprodutíveis (`check-architecture`, `check-tests-green`,
  `check-mutation-threshold`, `check-coverage`, `check-docs-drift`, `check-mixin-safety`,
  `check-nbt-migration`, `check-tick-budget`), as sondas de fuzzing de NBT e as propriedades
  do planejador de desvio (`scripts/audit/probes/`), e um init script de SpotBugs/Checkstyle.
- Skills de auditoria em `.claude/skills/`: `modpack-modsmith` (rdl7999-hub, MIT),
  `java-architecture-review`, `java-static-analysis`, `minecraft-performance-profiling`,
  `fabric-persistence-migration`, `git-workflow-audit`.
- `docs/technical/avaliacao/`: D01–D12, `ACTION-QUEUE.md`, `EXECUTIVE-SUMMARY.md`,
  `agent-setup.md`, avaliação da régua `2026-10-11-b290ed10/`; retrato em
  `docs/archive/technical/Project-Audit-2026-10-10.md`.
- `docs/technical/Roteiro-Correcoes-2026-10-10.md`: roteiro em sete fases (0–6) para os
  achados AUD-01…AUD-25, validado contra o código e as sessões 0.3.22 e 0.3.23 de 10-10.

### Verificado nesta sessão
- 1398 unitários; 690/690 GameTests × 3 rodadas, mais 1 com Fabric API 0.116.17 e Loader 0.19.5;
  104 testes Python; PIT 1804/2106 (85,66%).

### Corrigido (documentação)
- README com as contagens de 03-10 e a frase "GameTests pulados" na 0.3.23.

## [0.3.23] — 2026-10-09 (`fa48cf2c`)
- Obra: fluxos de profissão mais flexíveis (P0.54); a pendência salva de `barn_majest` é descartada
  e a argila é completada (P0.56).
- Fundidor: suprimento corrigido (P0.55). Em jogo, na noite de 10-10, o fundidor ainda soltou 311
  de 311 tarefas (AUD-01).

## [0.3.22] — 2026-10-09 (`3c4a30fb`)
- `barn_majest` sai do rodízio de obras (P0.53).
- O JAR jogado na manhã de 10-10 foi regerado a partir de uma árvore sem commit; não dá para provar
  o que ele trazia (auditoria de 10-10, D2).

## [0.3.21] — 2026-10-08 (`ed92b94f`)
- Regra 52: uma roça por fazendeiro, com dono (P0.52).

## [0.3.20] — 2026-10-08 (`90da1e68`)
- Funil, trilho e vaso aparecem no baú do construtor depois das faltas.
- O pastor procura ovelha com lã onde o rebanho é contado.
- Planta com camada 0 subterrânea assenta no chão.

## [0.3.19] — 2026-10-08 (`2486cb04`)
- Regra 51 no `time_ledger`: ocioso + bloqueado ≤ 15% por profissão.
- Construtor sem obra calça a grama no meio dos caminhos.
- Lenhador: árvore longe por pernas de 24 blocos; bosque de 6 mudas com farinha de osso.

## [0.3.18] — 2026-10-08 (`1a0fc2dd`)
- Lampião e corrente aparecem no baú do construtor depois de três faltas.
- A ajuda do pastor na obra conta pelo menos 10 blocos antes de ele voltar ao rebanho.

## [0.3.17] — 2026-10-08 (`00996e0b`)
- Mineiro: na escada, a próxima entrada é a primeira abaixo dele; a descida não gasta o orçamento
  de caminhada.
- Peça estocada para a obra não diz mais "no recipe" no log.

## [0.3.16] — 2026-10-08 (`103a556c`)
- Fardo de feno no baú do construtor depois de três faltas.
- Bosque de três mudas perto da vila, longe de onde ela vai construir.
- No tempo livre, o pastor ajuda o construtor a pôr blocos.

## [0.3.15] — 2026-10-08 (`1c6c6194`)
- Mineiro: a descida conta a chegada por eixo e mira o lugar de pé da entrada.
- `/vc log`: a mesma profissão esperando pelo mesmo motivo aparece uma vez.

## [0.3.14] — 2026-10-08 (`0f604e5c`)
- O mineiro guarda a boca de superfície da mina, vai até ela e desce nível por nível (`MineEntrance`).
- Lenhador: árvores do centro da vila primeiro, depois as intermediárias, a borda e um pouco fora.
- M2: mapa de alcance a pé da vila (`VC_REACH`, `[ALCANCE]` no `/vc log`).

## [0.3.13] — 2026-10-08 (`4562278b`)
- Fundidor: o pedido de fundir só sai com o cru num baú (`SMELT_INPUT`).
- Mineiro: o E1 escolhe o lugar alcançado mais perto da pedra; pedra acima do teto por tipo não é
  mais tratada como baú cheio.

## [0.3.12] — 2026-10-08 (`02f84a62`)
- Crash "Colony already has an open project" ao retomar obra do save.
- E1–E7: pedra só vira alvo com posição de trabalho alcançável; estado explícito de cada ramal; a
  roça conhecida responde sozinha; forma guardada não é rota de produção; o pastor procria só sob
  déficit do rebanho; `[CADEIA]` no `/vc log`; motivos de recusa no `action_report`.

## [0.3.11] — 2026-10-08 (`f6ac1a91`)
- Diário de ações em JSONL por aldeão (`logs/villagecolony-actions-*.jsonl`) e
  `scripts/action_report.py`.

## [0.3.10] — 2026-10-08 (`4adb6f6d`)
- A peça sem material fica de lado e a obra segue.
- Overlay: nome da profissão dentro do painel, ícones lisos, painel da obra sobre a placa.

## [0.3.9] — 2026-10-08 (`2d9b3451`)
- O funil pede minério de ferro, e o minério é material da obra.

## [0.3.8] — 2026-10-08 (`3696cead`)
- Obra destravada: a roça relida é a planejada, e a trava de reserva diz o que recusa.

## [0.3.7] — 2026-10-07 (`d1821292`)
- Junção e ciclo de vida só na colônia do jogador (ADR-039 item 3, opção B).
- Testes B1–B6 e D2 do plano de testes de 07-10.

## [0.3.6] — 2026-10-07 (`51221f01`)
- Carpinteiro, pedreiro e fundidor adiantam as peças das casas do bioma (ADR-039 item 4).
- O mineiro não perde o ofício por desistência (ADR-039 item 6).
- Carpinteiro e pedreiro guardam o que fazem no baú da profissão (ADR-038 P3c).

## [0.3.5] — 2026-10-07 (`fe32cfc6`)
- Memórias de trabalho escolhidas pelo autor vão ao save (ADR-039 C).

## [0.3.4] — 2026-10-07 (`54de4db6`)
- ADR-039: o tique do servidor de teste não funde mais colônias (KF-003); ramal novo vai para o
  minério que a vila precisa; caminho da rua até a obra longe dela; carpinteiro adianta escada, laje
  e cerca; busca vazia espera de 1 a 5 minutos; a `codex/bighousemod` foi incorporada.

## [0.3.3] — 2026-10-07 (`e684a3ad`)
- ADR-038: ofício parado cede vaga para onde a vila precisa; memória das árvores e mudas da vila;
  o pastor cuida de animal na corda ou em curral; o fundidor adianta vidro e pedra lisa; pedra sem
  lugar de pé ganha o lugar cavado ao lado.

## [0.3.2] — 2026-10-07 (`f6e32557`)
- ADR-037: escada fechada antes do salão não conta como nível (M1); quem vai dormir fecha a porta;
  a reunião doa a comida dos baús; o lenhador busca até a borda + 20; o construtor põe bloco de
  qualquer lugar da zona da obra.

## [0.3.1] — 2026-10-06 (`53a637d1`)
- ADR-036 até o item 12: a peça aparece na 4ª tentativa no baú da profissão; baú da cama em toda
  casa; vila abandonada solta as profissões; a vila só trabalha com o jogador dentro há mais de um
  minuto; Regra 25 desfeita.
- A faixa inclui a ADR-035 e a integração das linhas Claude e Codex de 06-10 (328 commits desde a 0.3.0).

## [0.3.0] — publicação de 2026-10-03, fim da tarde (playtest da manhã)

**Ainda não visto em jogo; a última parte não foi testada** (pedido do autor). JAR SHA-256 `D4FFE0FC…7C99`.

### Corrigido

- Ícones de profissão e de obra trocados: os arquivos de textura estavam com
  os nomes errados.
- Obra parada por peça sem rota uma de cada vez: as tentativas contam para
  todas as peças que faltam no mesmo ciclo.
- Obra com só peças sem apoio sobrando esperava 10 min; agora 1 min.

### Adicionado

- Placa com fundo em pixel art, ícone à esquerda e texto à direita.
- Área da vila marcada com partículas verdes perto do jogador.
- Água e lava lidas uma vez ficam de fora das buscas seguintes (sem teste).

### Alterado

- Base das obras: só a grama fica como chão; a plantação constrói a base
  inteira; bloco que já está no lugar conta como assentado.
- Mina: arco de 5 × 4 com um lampião de cada lado e vão de 3 × 3; salas de
  busca de 3 × 3.

## [0.3.0] — publicação de 2026-10-03, tarde (medida da vila)

**Ainda não visto em jogo.** JAR SHA-256 `00658B2C…92E4`.

### Alterado

- **Medida da vila (ADR-003 Emenda 8):** parte das peças da vila gerada, sem
  a folga de 12 do jogo; 15 blocos em volta de cada obra; só o lado que a obra
  passa avança; lados ímpares, para o centro ser um bloco só.
- **Rua faz a vila crescer só com 10 caminhos conectados fora dela**,
  encostados num caminho de dentro — de quem quer que seja, colônia ou
  jogador. Antes, cada bloco que a colônia assentava empurrava a borda.
- Saves antigos têm a vila medida de novo na primeira visita.

## [0.3.0] — publicação de 2026-10-03, manhã (revisão das profissões)

**Ainda não visto em jogo.** JAR SHA-256 `368A4C4F…FD65`. Relatório em
`docs/research/2026-10-03-paradas-por-profissao.md`.

### Adicionado

- **Arte em pixel nos overlays:** ícone de profissão sobre o aldeão e de
  estado sobre a obra, desenhados no `WorldRenderEvents.LAST` com buffer
  próprio (o cliente com shaders do Iris não mostrava nada).
- **Material que não se acha aparece:** três buscas vazias do alcance da vila
  põem o material no baú de quem o usa (fundidor para areia, argila e cacto;
  construtor para o resto). Vale para material da natureza — revê a decisão
  de 26-09. O castigo entre buscas caiu de 5/10/20 min para 1/2/4 min.

### Corrigido

- Pastor sem ovelha com lã no raio segurava a tarefa calado; agora solta e,
  na 3ª busca, a lã aparece.
- Carpinteiro fechava tarefa de tábua com 0 peça: lia só os baús de
  trabalhador, e a meta todos os da vila.
- Fundidor repetia `stopped — none of … had sand` a cada segundo.

### Retirado

- O atalho que riscava a vidraça na primeira busca vazia de areia (da
  publicação das 02h): com a areia aparecendo, a casa não perde a janela.

## [0.3.0] — publicação de 2026-10-03, 02h (playtest da madrugada)

Correções do playtest de 01:02–01:32 (Spark `r6nErbWNSL`: TPS 20, mod em
1,9% do tick). **Ainda não vistas em jogo.** JAR SHA-256 `D2374106…0615`.

### Corrigido

- **Construtor parado fora da casa fechada:** o lugar de pé que a navegação
  Vanilla marca como inalcançável (`CANT_REACH_WALK_TARGET_SINCE`) é riscado
  em 1 s e ele vai a outro lado; sem nenhum lado alcançável, a peça vai para
  o fim da fila na hora. Antes: 300 tiques parado ou 200 por peça.
- **Vidraça esperando areia que o mundo não tem:** com a varredura de areia
  vazia e nenhum vidro no baú, a barreira da Regra 28 risca a vidraça sem a
  carência de 2,5 min.

## [0.3.0] — publicação de 2026-10-03 (corrigíveis sem jogo)

JAR do commit dos corrigíveis, SHA-256 `923D9769…40C0`, em `downloads/` e em
`.minecraft/mods` (três cópias conferidas). **Nada desta lista foi visto em
jogo.**

### Adicionado

- **Busca de lote mais rápida na vila com jogador dentro** (estudo de 01-10,
  §7-A): uma passagem extra por segundo continua a varredura em curso, com o
  mesmo prazo de 15 ms do ciclo.
- **Encalhado fechado por blocos protegidos** atravessa só a peça da planta
  da própria colônia (o reparo a reconstrói) e, sem saída nem assim, avisa os
  jogadores no chat a cada 5 minutos. Teletransporte continua vetado.
- **Fundidor sem cru** desce um degrau da fornalha: a obra que pede pedra lisa
  põe a pedra na lista, e a pedra sai do pedregulho.
- **Linhas novas no log:** para onde o aldeão ia quando entrou no curral
  (`entered a pen`) e quem mudou as regras de profissão
  (`Profession policy changed by`).
- `scripts/verdict.py` com os itens de 30-09 a 02-10, lendo também os
  `.log.gz` do dia.

### Mudado

- Nenhum arquivo de produção passa de 500 linhas (oito divididos, texto
  movido sem mudança).
- Cobertura JaCoCo da bateria de jogo em `build/reports/jacoco/gametest`.

## [0.3.0] — publicação de 2026-10-02 (consolidação)

JAR do commit da consolidação de 02-10, SHA-256 `AB762691…9FFA`, em
`downloads/` e em `.minecraft/mods` (três hashes conferidos). Junta tudo o que
saiu de 26-09 a 02-10; o detalhe de cada item está no
[`Development-Log.md`](docs/archive/technical/Development-Log.md) e no `TODO.md`.
**Nada desta lista foi visto em jogo depois da consolidação.**

### Adicionado

- **Regras de profissão por mundo** pelo Mod Menu (opcional): ativar,
  limitar, raio de busca e ordem de contratação (ADR-030). A fundação mantém o
  carpinteiro logo depois do lenhador.
- **Sobreposições no cliente:** profissão sobre o aldeão e progresso da obra
  com o primeiro material que falta.
- **Ajudante no tempo ocioso (Regra 48, metade de B-1):** recolhe do chão só
  o item que falta à obra aberta.
- **`/vc log` com as esperas longas (B-5)** e o tempo dos aldeões por
  profissão (Regra 50, linha `VC_TIME`).
- Vila como caixa que cresce e só trabalha com jogador dentro (ADR-003
  Emendas 6 e 7); colônias que se tocam viram uma (ADR-007); rua que cresce
  para fora; pasta de modelos da colônia (Regra 27-e3); ordem das obras
  (Regra 49); índice de árvores (A-2).

### Corrigido

- Aldeão preso no curral (E52), encalhado que não desistia e o retorno pela
  mina (E47), ponta de vila virando colônia nova (E51), tarefa solta voltando
  ao mesmo aldeão (E49), canteiro na grama (E50).
- Obra: carpinteiro fechando tarefa com 0 peça (A-1), piso e base da obra,
  material pedido inteiro (A-3), construtor parando fora do alcance, placa
  órfã, obra que continua longe do jogador.
- Fundidor aceita carvão vegetal onde a obra pede carvão (metade de B-4).

### Mudado

- Ferramenta: velocidade da que ele tem e a melhor do baú (Regras 2-e1,
  37-e1); mina nova na borda, longe da água (A-4); baús da colônia são todos
  os da vila (Regra 45).

## [0.3.0] — entregas de 2026-09-26 a 09-30 (publicadas nos JARs seguintes)

### Corrigido

- **Todo aldeão de profissão tem baú** (decisão do autor). Na sessão longa, o
  lenhador, o mineiro e o pedreiro passaram 4h45 sem baú e, sem baú, sem
  tarefa. Quem não acha baú ganha um ao lado da cama (regra b) ou, sem cama,
  perto do centro; o vínculo é salvo com o mundo.
- **A peça pronta só nasce para bloco de manufatura** (decisão do autor): tora,
  terra, grama, pedra, areia, lã tosquiada, flor e muda vêm da profissão.
- O guarda de alcance não larga mais a obra encostada numa rua só porque o
  índice de ruas ainda não existe.
- A obra que só tem o chão enterrado volta a poder ceder lugar (defeito
  introduzido pela camada da rua).

### Mudado

- **Pastor e fazendeiro trabalham sem depender da obra**, enquanto couber no
  baú deles; a obra continua tendo prioridade.
- O fundidor deixa de perseguir produto de fornalha sem matéria-prima no bioma
  (582 buscas inúteis por arenito numa vila de planície).

## [0.3.0] — publicação de 2026-09-26 (sessões de jogo de 26-09)

JAR do commit `70af4c8`, SHA-256 `9EB559D1…9423`, em `downloads/` e em
`.minecraft/mods` (três hashes conferidos).

### Corrigido

- **A casa nasce com o chão e a porta na altura da rua, sem camada de terra
  na base** (pedido do autor). As casas de vila do jogo gravam uma fundação
  abaixo do piso — na `plains_small_house_5`, uma camada inteira de terra — e
  o mod punha a planta um bloco acima do chão: a casa saía sobre um monte de
  terra, com a porta três blocos acima da rua. Agora a camada em que se pisa
  ao entrar (uma abaixo da porta) vai no chão; o que fica abaixo dela e a
  terra/grama na altura da rua não são construídos, e o piso dessa camada toma
  o lugar da grama. Casas e obras que o mundo já tem não mudam.
- **O viveiro cheio não reconta o terreno a cada chamada.** Com os 10 viveiros
  de pé, cada pedido relia ~166 mil blocos (3º maior custo do mod no spark de
  26-09); agora espera os 5 minutos como quem plantou.

- **O lenhador não é mais expulso enquanto procura árvore.** Na vila sem
  árvore natural, o guarda de imobilidade devolvia a tarefa a cada 300 tiques
  ("while looking for a tree") até ele largar o ofício. Agora os guardas só
  contam com uma árvore escolhida.
- **O tapete verde (e toda peça colorida) não é mais pedido pela receita de
  tingir peça pronta** ("corante + tapete de outra cor", que puxava uma
  corrente de tingimentos que nunca fechava). Tingir lã e misturar corante
  continuam valendo: são produção.
- **A espera por peça sem rota não recomeça ao reabrir o mundo.** O relógio de
  10 ciclos da ADR-022 é salvo com o mundo; na sessão de 26-09 o tapete ia
  chegar 30 s depois de o jogo fechar.
- **O desvio do mineiro:** o próprio corpo parado na beira do bloco não impede
  mais o degrau ("something stood in"); ele volta ao meio do bloco. Quem sai
  do caminho (caiu, foi empurrado) tem o desvio replanejado de onde está, até
  3 vezes, em vez de esperar 100 tiques pelo passo que ficou para trás.

### Mudado

- **Baú das camas da vila vanilla (decisão do autor, regra b):** ao lado da
  cama, encostado numa parede, nunca na frente da porta. A porta deixou de
  decidir se há baú — a regra de 23-09 recusava 3 de 3 camas quando a caixa da
  casa incluía o degrau de fora.
- **O lenhador sem árvore pede um lote de 4 mudas** ao viveiro (no mesmo ritmo
  de 5 min e no mesmo teto de 10), em vez de 1 muda por vez.

## [0.3.0] — publicação de 2026-09-25, tarde (ADR-025, fases 1 e 2)

JAR do commit `a222342`, SHA-256 `8862EC4F…07C0`, em `downloads/` e em
`.minecraft/mods` (os três hashes conferidos pelo `release_manifest.py`).

### Adicionado

- **O mineiro que não chega cava o próprio caminho** (fase 2). Quando fica
  parado, não se aproxima ou anda demais sem chegar, ele planeja um desvio de
  até 16 blocos: abre rocha, põe pedregulho onde falta chão (tirado do baú
  dele) e anda um bloco de cada vez até ter a pedra ao alcance. Só sem desvio
  ele larga a pedra como antes. Log: `takes a detour`, `is through its detour`,
  `its detour failed — …`.
- **O encalhado sem escada natural também desvia.** Onde o E47 desistia com
  "no natural, dry way up", ele procura o nível do terreno cavando e pondo
  bloco; se o raio não basta, anda o trecho que mais se aproxima e tenta de
  novo.
- O desvio nunca cava rocha encostada em líquido nem com areia em cima, nunca
  pisa em líquido, e pergunta de novo antes de cada passo — água que chega
  depois do plano o faz parar.

- **A passagem da mina sai com chão.** Quando a picareta abre uma célula da
  escada ou da sala sobre um vão de caverna que a mina não planejou, o vão
  recebe pedregulho na hora (`The mine floored …` no log). O degrau seguinte e
  a camada de baixo da sala não são tapados; fora da passagem — o veio que o
  mineiro segue — também não.
- **O mineiro não entra na água.** Ele passa a dar a volta seca em vez de
  atravessar nadando (penalidade de água -1 só para ele; lava já era proibida
  no Vanilla).
- A linha de travamento do mineiro traz o estado do cérebro e da navegação
  (`brain: activity …, our walk task …, walk target …, navigation …`), para a
  próxima sessão dizer por que ele para na pedra 553, 39, 158.

### Corrigido

- **O mineiro não quebra mais bloco com líquido atrás** (pedido do autor).
  Nenhuma pedra, minério, areia ou degrau encostado em água ou lava vira alvo;
  a galeria contorna. Antes ele quebrava e vedava depois, e a vedação não
  alcançava a água da vila. Areia de praia colada na água deixa de ser colhida.
- **A pedra recusada volta a ser recusada depois de carregar o mundo.** A
  marca que afasta a pedra inalcançável (E44) é salva
  (`villagecolony_marks.dat`); antes sumia a cada sessão, e o mineiro voltava
  à mesma pedra.

### Ainda não resolvido

- O motivo do travamento em 553, 39, 158: a geometria reconstruída do save é
  andável e a navegação Vanilla chega lá (GameTest forense). Espera a linha
  `brain:` de uma sessão de jogo.

## [0.3.0] — publicação de 2026-09-25, manhã (sessão das 09:13)

### Corrigido

- **A vila presa a templos.** O reparo rodava antes do rodízio casa ↔ outra
  obra e reabria a obra abandonada no mesmo segundo em que a colônia
  desistia dela; ao terminar o templo, a vila reabriu na hora um templo
  abandonado vizinho de 301 blocos. Agora a obra abandonada só volta **na
  vez do tipo dela** (decisão do autor) — nunca logo depois de largada —, e
  a construção terminada que perdeu blocos continua sendo reparada sempre.
  A obra abandonada que o save trouxe aberta também espera a vez.
- A obra retomada e terminada passa a contar como a última tentada no
  rodízio.

### Adicionado

- **O mineiro cava sem parar enquanto os baús dele tiverem espaço**
  (decisão do autor: "galerias novas sem parar"). A meta de pedra passa a
  ser o guardado mais o espaço livre nos baús dos mineiros, como a da
  madeira; a mina continua crescendo sozinha e cada corte segue o minério
  que encontra.

### Ainda não resolvido

- O mineiro empaca sempre na mesma pedra inalcançável (553, 39, 158 no save
  do autor), fica preso e sai da escala até alguém o soltar. A marca que
  afasta a pedra recusada vive só na memória e some ao carregar o mundo
  (E44/E45).

## [0.3.0] — publicação de 2026-09-25, manhã (sessão das 08:31)

### Corrigido

- **A obra que nunca fechava.** O templo da vila ficou aberto por três
  sessões com nove peças "sem apoio" — quatro escadas de mão e cinco tochas
  de parede, todas com pedregulho encostado. A planta não guarda a direção
  do bloco, e as peças do miolo da casa ficavam viradas para o norte,
  procurando apoio num lado onde só havia ar. Agora a peça de parede que não
  se sustenta na direção deduzida se apoia na parede que existe.
- **Peça adiada por uma versão anterior volta à fila** quando já cabe, sem
  esperar a vizinhança mudar. É o que destrava o save em que a obra já está
  presa.
- **A placa conta as peças esperando apoio** ("Obra: 9 blocos · 9 sem
  apoio"), em vez de parecer que a obra voltou atrás.

### Ainda assim

- A direção de verdade (a tocha do lado que o arquivo da estrutura manda)
  continua perdida na leitura da planta: a peça agora se apoia numa parede
  que existe, que pode não ser a do desenho original.
- Peças riscadas (tocha sem carvão pela barreira de teste, bloco no caminho)
  voltam como pendentes a cada carregamento do mundo, porque a retomada relê
  o mundo. Com as peças de parede destravadas a obra fecha; o riscado vira
  lacuna, como antes.

## [0.3.0] — publicação de 2026-09-25, tarde

Correções do que a sessão de jogo de 25-09 (01:19–01:45) mostrou.

### Corrigido

- **Fechar o mundo derrubava a limpeza da memória do servidor**
  (`ConcurrentModificationException` em `ServerMemory.resetAll`): uma limpeza
  carregava outra classe, que se inscrevia no meio da volta, e o resto ficava
  sem limpar. A mesma chamada roda ao abrir o mundo. Agora a volta é sobre uma
  cópia, repetida até ninguém novo aparecer.
- **A placa da obra diz o bloco que realmente falta**, com o nome em
  português que o jogo dá: o do próximo bloco em que o construtor parou, se
  os baús não o têm; senão, o primeiro material em falta; e, sem nada em
  falta, só a contagem de blocos. Antes ela mostrava o primeiro material da
  planta, e no templo de 25-09 podia anunciar o pedregulho (34 no baú)
  enquanto a obra esperava tocha.

### Medido em jogo

- Perfil do spark da sessão: TPS 20 em todos os 22 minutos, MSPT mediano de
  14 a 16 ms. O mod caiu de 4,1% para 0,3% da thread do servidor, e o
  `nearestFirst` de 332 ms para 16 ms — com a ressalva de que o construtor
  passou boa parte da sessão parado esperando tocha.

## [0.3.0] — publicação de 2026-09-25, madrugada

### Adicionado

- Cache de um segundo na varredura dos baús livres da vila
  (`VillageChests`). O perfil do spark de 2026-09-24 apontou
  `ColonyChests.nearestFirst` como o maior custo do mod nos ticks lentos. Baú
  posto ou quebrado invalida o cache na hora; nome, BigHouse e chunk
  carregado são conferidos a cada leitura.
- `ServerMemory`: cada classe com estado de servidor se inscreve sozinha, e o
  ciclo de vida esquece tudo por `resetAll()`. Achou uma limpeza que nunca era
  chamada (`BiomeConstructionSupply`) e duas listas de limpeza divergentes.
- `CHANGELOG.md`.

### Corrigido

- O PIT não rodava desde o `78e7efc`: um teste do `core` que sobe o jogo
  derrubava a rodada inteira, e o CI escondia a falha. O teste saiu da
  rodada do PIT, e o CI agora reprova quando o PIT nem começa.
- `./gradlew javadoc` voltou a passar (tinha 6 links quebrados). Os 32 avisos
  de javadoc do Error Prone foram zerados; vários eram comentários separados
  do método pela divisão de classes.

### Testes

- Mutação (PIT, `core`): de 78% para **87,7%** das mutações mortas (1151 de
  1312), força de teste 95%. `MineShaft`, `Building`, `ColonyCycle`,
  `Worker`, `ProfessionAssigner`, `Mine`, `ColonyGoals`, `BuildingRegistry`,
  `ConstructionProject`, `ColonyRoads`, `VacancyEnforcer` e `HiringLog` ficaram
  sem sobrevivente, ou só com equivalentes.
- Três testes que passavam sem medir nada foram refeitos: o cancelamento de
  pedido no `ColonyCycle`, o adiamento de peça no `ConstructionProject` e o
  recentrar das ruas no `ColonyRoads`.
- GameTest novo para o cache de baús, confirmado por mutação.

### Não verificado

- Nada desta publicação foi visto em jogo. O próximo perfil do spark diz se o
  cache baixou o custo da varredura.
