# ADR-076 — A rede da mina: planejada, salva, revestida e protegida

**Estado:** aceita pelo autor em 2026-12-09 (M2, opção C ampliada). Regra 425. Emenda a ADR-042 (rondas), a Regra 423
(ronda só do ramal zero) e a ADR-074. Feita em partes; cada parte é candidata até o jogo.

## Contexto

No jogo da 0.4.184 o autor pediu "caminhos da mina muito maiores e mais áreas mineradas". O registro do jogo de 06-12
mostrou 5 rondas, uma galeria cada, de 3, 4, 5, 12 e 12 blocos: a galeria reta parava em 6 ou 10 blocos (18 com minério),
e nada saía da ponta dela. O autor escolheu a opção C (rede planejada por nível) e a ampliou (09-12):

- todo caminho fica salvo, conhecido de todos os mineiros, protegido contra bloco que aparece, e o buraco é tapado;
- em volta do miolo 3 x 3 vai uma casca de pedras mescladas, posta antes de o miolo abrir, para água, lava e caverna
  não entrarem; atravessando água ou caverna, o caminho vira tubo fechado;
- bloco que cai (areia, cascalho) vira o parecido firme;
- o minério que a casca troca é recolhido;
- a primeira descida é uma escada reta de 10 blocos;
- o desenho desce até o fundo do mapa.

Pesquisa: `docs/research/2026-12-09-rede-da-mina-revestida.md`.

## Decisão

1. **Rede por parede de salão (`MineSpine`).** Do meio de cada parede de salão sai um corredor 3 x 3 de até 32 blocos;
   a cada 6 blocos do corredor saem duas galerias 3 x 3, uma de cada lado, de até 16 blocos além da parede do corredor.
   Entre duas galerias ficam 3 blocos de rocha. O desenho é fixo pela posição; cada fileira que chegaria a 2 blocos de
   escada (Regra 423), entraria em célula planejada deste nível ou do seguinte, ou no piso de uma, é cortada ali. Corredor
   com menos de 3 blocos não é rede; a parede guarda uma peça vazia.
2. **Salva e de todos.** Cada peça é uma `MineRound` gravada no `MineGraph`, agora pelos pés da peça (várias por piso),
   e salva com o mundo (`MineGraphSave`). A passagem gravada é protegida das mãos do mineiro (`MineRoute`, Regra 119).
3. **Todo salão de ramal.** O salão do nível é do ramal zero; o salão de cada ramal é do mineiro daquele ramal.
4. **Ordem.** A escada vem antes (Regra 423); depois a rede do salão aberto, parede por parede, o corredor antes das
   galerias, do salão para fora; depois a descida.
5. **Escada reta na boca (Regra 426, parte 1b).** O primeiro nível de mina nova é `MineShaft.opening`: 10 degraus
   retos no rumo da descida e duas fileiras planas, com o mesmo número de células do caracol (108); o salão fica no fim,
   entrando pela pista do meio, e é aberto fileira a fileira a partir dela. Os ramais e todos os níveis de baixo seguem o
   caracol. A forma (`straight`) é salva com a mina e com a escada guardada. A escada aberta da boca (Regra 356) segue a
   forma da mina que nasceu nela; boca antiga ou sem mina conhecida fica no caracol, para o Zelador nunca abrir uma vala
   reta onde a mina era em caracol.
6. **O nível alcança a rede.** O alcance do nível (`MineEntrance.LEVEL_REACH`) passa a cobrir a escada reta (30 blocos
   da boca até o salão mais longe, com folga de 4), e a pedra ou o mineiro dentro de uma peça gravada da rede, não acima
   da entrada do nível, estão no nível: da superfície o mineiro vai à boca e desce, em vez de cavar direto para a pedra.
7. **A casca** (parte 2, Regra 427): quando o mineiro começa uma pedra que é passagem planejada de alguma mina
   (escada, patamar, salão, rede), cada vizinho de face que não é passagem vira parede antes do corte
   (`MineShell.wrap`, chamado em `MinerHands.mine` antes da recusa por líquido). A pedra da parede é sorteada fixo pela
   posição: acima de y=0 pedra, pedregulho e andesito; abaixo, ardósia, pedregulho de ardósia e tufo. O bloco que cai
   vira o parecido firme (`MineFill.compacted`); o que não tem parecido (areia suspeita, pó de concreto) fica. O minério
   trocado sai como a picareta o tiraria e vai para o baú do mineiro. Ficam: a superfície e o que está acima dela (mapa
   de alturas), o que a colônia, a vila ou o jogador puseram (`BlockProtection.mayBreak`), bloco com conteúdo, leito de
   rocha, a casca da vila, o vão onde há alguém e o bloco que não é cheio nem vão (tocha, escada de mão, trilho). Só as
   seis faces: líquido só passa por face.
8. **A guarda da rede** (parte 3, Regra 428): a conferência da escada (`MineStairKeeper.check`, a cada 200 tiques)
   cobre também as fileiras abertas de cada galeria gravada (`MineNetworkKeeper.openedFloors`): o chão furado recebe o
   enchimento da mina, e o bloco que surgiu no vão entra na fila de conserto, antes de qualquer outro corte. Fileira
   aberta é a do começo da galeria em diante enquanto ela é túnel: o meio livre nos pés e na cabeça, com parede dos dois
   lados e teto. A primeira que não é encerra a galeria, para a caverna ou o céu que cruzam uma galeria por abrir não
   virarem conserto nem aterro.

## Consequências

- A rede de cada salão tem até 4 x (32 + 10 x 16) fileiras de 9 blocos: o nível fica muito maior e a descida para o
  nível seguinte demora mais.
- As paredes que já tinham ronda num save antigo ficam com ela (a peça na parede vale como corredor).
- Corredores de salões diferentes podem se cruzar; o cruzamento é passagem.
- Mina que já existia segue em caracol até recomeçar; se recomeçar na mesma boca (`MineRestart`), a escada nova é a reta, e
  as dobras do caracol antigo ficam como estão.
- A casca muda o subsolo em volta da passagem: a pedra natural vizinha vira uma das três da mistura, e o minério
  encostado na passagem sai junto. A escada e a rede antigas recebem a casca só quando uma pedra delas é cortada de novo.
- O corte de degrau do `MineStepDown` (descida de emergência) não põe casca; a guarda confere o vão, não a parede.
- O alcance maior do nível também vale para os níveis em caracol: o mineiro a até 34 blocos da entrada, abaixo dela,
  conta como dentro do nível.
