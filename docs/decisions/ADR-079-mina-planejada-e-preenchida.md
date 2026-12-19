# ADR-079 — A mina planejada inteira na abertura, debaixo da terra e preenchida com rocha de mina

**Estado:** aceita pelo autor em 2026-12-11, com os itens 7 e 8. Origem: escolha 🅲 do jogo da 0.4.223, com quatro
respostas (tudo nasce na abertura, só os buracos são preenchidos, proporções do jogo pela altura, a mina fica debaixo
da terra) e a descida como escadaria circular larga, igual em toda mina, de onde saem os salões (degraus de 3, pilar no
meio, um nível a cada 24 blocos, quatro salões por nível). Regras 465 a 468. Feita em quatro etapas; cada uma é
candidata até o jogo. Etapa 1 no core; etapa 2 na 0.4.224; anel maior e descida reta na 0.4.225; luz fora da mina (etapa 3, parte 1) na 0.4.226; caminho a pé da escadaria desde o 1º nível na 0.4.227. Substitui a escada reta da Regra 426 e o caracol quadrado dos níveis e dos ramais; emenda as
Regras 127 e 427 e as ADR-076 e ADR-077; abre uma exceção à ADR-028 e respeita a ADR-034 (lava nunca).

## Contexto

No jogo da 0.4.223 (`docs/testing/relatorios/jogo-20261211-0002.md`) a mina parou no 1º nível nos três biomas, e a
vila ficou sem pedra:

- **taiga:** o anel de luz da tocha da colônia (`ColonyTorchBlock.lightRing`, Regra 127) pôs `minecraft:light` no vão
  de um degrau; o bloco tem dureza -1 e `MineStepDown.dig` desiste ("it cannot break … with what it holds");
- **planície:** a boca nasceu no alto de um morro, e a escada reta (Regra 426) saiu pela encosta para o campo aberto;
  nenhum lado aceita o degrau seguinte ("no side lets it dig the next step down", 90×). Nota do autor: "precisa
  aprofundar mais a mina antes de abrir a primeira zona";
- **deserto:** a mina abriu numa caverna com lago (y=61–62), e o mineiro caiu sem conseguir subir.

O autor pediu: "todo espaço planejado da mina e toda casca dessa zona devem nascer blocos padrão de mina, com as
proporções vanilla, resolvendo sempre ter o que minerar e garantir a casca dos caminhos da mina".

## Decisão

1. **A escadaria circular (Regra 468).** Toda mina, em todo bioma, desce primeiro reta e depois por uma única
   escadaria circular. A boca desce reta, 3 x 3, um bloco para a frente e um para baixo, de 8 a 24 degraus: o menor
   número com que todo o anel da escadaria, no primeiro degrau dela, tem 4 blocos de rocha acima da altura livre
   (`MinePlan.run`). A escadaria tem um pilar de pedra maciço de 7 blocos de diâmetro no meio e, em volta dele,
   degraus de 3 blocos de largura com 3 de altura livre (diâmetro por fora: 13). É o menor anel em que, com 24 setores
   por volta, duas colunas vizinhas nunca ficam a mais de um bloco de altura: com o pilar de 5 e diâmetro 11 (0.4.224),
   a faixa de dentro tinha degraus de 2 (`MineStairWalkTest`). A cada 24 blocos de descida a escadaria tem um patamar plano de 300°,
   e dele saem quatro salões, um por lado (norte, sul, leste e oeste), por uma passagem 3 x 3 de 3 blocos; cada salão
   tem a rede fixa da ADR-076. Um patamar de uma volta inteira não cabe numa escada que gira sem sair do lugar: a volta
   de baixo passaria a 1 bloco do patamar. Por isso cada nível dá duas voltas (12 setores de 15° descendo, 4 planos, 12
   descendo e 20 planos, o patamar), e o vão de 60° sem patamar fica a nordeste, entre duas saídas. A escadaria segue
   abaixo do patamar até o fundo. Não há caracol por ramal: o ramal de cada mineiro é um dos quatro salões de um
   nível.
2. **O plano inteiro na abertura (Regra 465).** Ao abrir a mina, o mod calcula de uma vez a escadaria até o fundo e a
   rede dos quatro salões de todos os níveis (`MinePlan`, core). O plano é salvo com a mina. O mineiro abre a
   escadaria primeiro, depois cada salão e a rede dele, na ordem da ADR-076.
3. **Debaixo da terra (Regra 465).** A escadaria não sai do lugar, então nunca sai por uma encosta. Um nível só ganha
   salões se toda coluna das passagens e dos salões tiver pelo menos 4 blocos de rocha acima da altura livre (mapa de
   alturas sem folhas); senão o patamar fica sem salões e a escadaria continua até um nível que sirva. A rede de cada
   salão é cortada onde a cobertura não chega a 4. Assim a primeira zona
   aberta fica funda o bastante.
4. **Só os buracos são preenchidos (Regra 466).** Na abertura, cada célula do plano (passagem e casca de 1 bloco em
   volta) que é ar de caverna, água, lava ou bloco de luz vira um bloco da mistura da mina daquela altura. A rocha e o
   minério naturais ficam. Nunca muda: a superfície e o que está acima dela, o que a colônia, a vila ou o jogador
   puseram (`BlockProtection.mayBreak`), bloco com conteúdo, leito de rocha e a célula onde há alguém (fica para a
   passada seguinte). Assim a casca sempre fecha os caminhos, e todo caminho planejado tem o que minerar.
5. **A mistura da mina pela altura (Regra 466).** `MineMix` (core) sorteia, fixo pela posição, o bloco de cada célula
   com os pesos dos minérios do jogo 1.21.1 (`data/minecraft/worldgen/placed_feature/ore_*.json`): peso = quantidade
   por chunk x tamanho do veio x densidade na altura (uniforme ou trapézio). Entram carvão, ferro, cobre, ouro,
   redstone, lápis e diamante; esmeralda só em bioma de montanha e ouro extra só em badlands, como no jogo. O fundo é
   pedra acima de y=8, ardósia abaixo de y=0 e a transição entre os dois; granito, diorito e andesito nas faixas do
   jogo e tufo abaixo de y=0. Fica de fora o que cai, fere ou engana: cascalho, terra, argila, magma e pedra infestada.
   O minério vem em grupos de 2 x 2 x 2 para parecer veio.
6. **Em segundo plano, sem carregar chunk.** O preenchimento anda por chunk, só nos carregados, com um teto de células
   por tique; o que falta fica salvo com a mina. Antes de o mineiro cortar uma célula de chunk ainda não preenchido,
   aquele chunk é preenchido primeiro.
7. **Minas já abertas.** Ao carregar o mundo, toda mina antiga é replanejada a partir da boca como escadaria circular
   e recebe o preenchimento; o que já foi cavado (escada reta, caracol, salões) fica como está, e o vão antigo que
   cruza o volume novo vira buraco preenchido.
8. **O bunker (emenda da ADR-077).** Com um nível a cada 24 blocos, o bunker passa a ficar a cada 2 níveis (48 blocos,
   o mais perto dos 36 de hoje), numa das paredes do salão do lado norte.
9. **Luz fora da mina (Regra 467).** O anel de luz da tocha da colônia não põe bloco de luz dentro do volume planejado
   de nenhuma mina, e o mineiro trata bloco de luz como vão (sai na hora, sem ferramenta).
10. **Exceção à ADR-028.** A rocha e o minério do preenchimento surgem sem origem física; cada lote vai ao log como
   `VC_SUPPLY exception=MINE_FILL` com a contagem por bloco. Lava nunca nasce (ADR-034): o preenchimento a remove.
11. **Registro.** `VC_MINE_PLAN` (níveis, primeiro nível com salões, cobertura mínima, células) e
   `VC_MINE_FILL` (chunk, células preenchidas por bloco, quanto falta).

## Consequências

- A mina não para mais em luz, encosta nem caverna; a pedra volta a chegar à obra, ao pedreiro e ao fundidor.
- O volume do plano é grande (estimativa: cerca de 12 mil células por nível, 150 mil por mina); por isso o trabalho é
  repartido por chunk e por tique, e o custo entra no `VC_COST`.
- A mina passa a mudar blocos do mundo longe do mineiro, dentro do volume planejado; o que é da vila e do jogador fica.
- A rede de cada salão da ADR-076 não muda de forma; muda a descida (escadaria circular), o número de salões por
  nível (quatro) e o que existe nas células antes do corte.
- O caracol quadrado, a escada reta da boca e o código que os traça (`MineShaft.opening`, a escada aberta da boca da
  Regra 356) saem; os testes deles são refeitos para a escadaria.

## Etapas

1. `MinePlan` (escadaria circular, patamares, quatro salões, cobertura) e `MineMix` no core, com testes de unidade.
2. O mineiro abre a escadaria e os salões pelo plano (troca do caracol e da escada reta), com GameTests.
3. Preenchimento por chunk, a luz fora da mina e o mineiro que atravessa bloco de luz, com GameTests.
4. Minas já abertas replanejadas e o bunker a cada 2 níveis, com GameTest.

## Emenda de 2026-12-19 — pedregulho nos níveis de rocha comum e cavernas fechadas (Regras 564 e 566, opção B do autor)

No jogo da 0.4.276, 2.975 de 2.981 pedras cavadas eram ardósia. A ardósia não conta para o pedido de pedregulho, e
nenhuma tarefa fechava.

- O fundo da escadaria segue como está, para o minério. Com a mina já abaixo de y 0, o pedido de pedregulho é cavado nos
  quatro salões e nas redes dos níveis acima dela.
- O teto e o chão da escadaria e dos salões circulares também viram parede onde a mina cruzou uma caverna. Com alguém
  perdido a até 16 blocos, o vão espera, para ninguém ficar preso do lado de fora.
