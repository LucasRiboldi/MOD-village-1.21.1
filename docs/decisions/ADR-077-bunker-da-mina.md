# ADR-077 — O bunker da mina e as camas fora da vila

**Estado:** aceita pelo autor em 2026-12-09 (M4, opção C) e 2026-12-10 (quarto escondido, cama vinculada fora das
regras da vila). Regras 434 e 435. Feita em duas etapas; cada uma é candidata até o jogo. Emendada
pela ADR-103 (Regra 738): o bunker é de todo nível com salões, e não de um em cada três.

## Contexto

No jogo de 09-12 o autor anotou "não achei bunker", e o mineiro gastava o dia subindo e descendo a escada inteira para
dormir na casa da superfície. O autor escolheu (09-12, M4 opção C) uma sala na parede de um salão, a cada três níveis,
que acompanha a frente, com uma cama por mineiro, cujos itens aparecem sozinhos (sem cadeia de fabricação), e a folga de
um dia em sete. Em 10-12 acrescentou: o quarto é um bunker escondido, aberto a partir da parede de uma zona aberta da
mina; o mineiro dentro da mina se vincula à cama livre mais perto dele; essa cama não entra nas regras das camas da vila
(`BedChoice`), é só a salvaguarda do mineiro contra monstros e para dormir à noite.

## Decisão

1. **Onde (Regra 434).** No salão principal (do ramal zero) do primeiro nível e de cada terceiro depois dele — 1º, 4º, 7º… (emenda de 17-12, Regra 507; era 3º, 6º, 9º; 36
   blocos de descida entre um e outro, mais que os 30 pedidos) —, numa das quatro paredes, no lugar da espinha da rede
   (`MineSpine`, ADR-076). A parede é a primeira, na ordem de `Side.values()`, ainda sem peça gravada e onde a sala cabe
   com a mesma folga da rede (longe da escada, fora das células planejadas deste nível e do seguinte). A parede do bunker
   guarda uma peça vazia no mapa da mina, para a rede não ser planejada ali. Sem parede livre, o nível fica sem bunker.
2. **A sala.** Atrás da parede: uma porta de madeira no meio, à altura do salão, e uma sala de 3 de largura, 6 de fundo e
   3 de altura, com tocha na parede do fundo e lugar para quatro camas (`Mine.ARMS`), duas de cada lado, com a
   cabeceira para o fundo. Os dois lados da porta e o alto dela continuam rocha: de dentro do salão se vê só a porta.
   A opção C aprovada em 12-12 usa a planta `ROOM_V1` nas quatro orientações. Piso, teto, fundo, cantos e
   laterais formam um contorno contínuo. A única abertura recebe as duas metades da mesma porta.
   Antes de escavar, o gerador verifica todo o volume. Preserva a rocha firme e fecha vãos subterrâneos com pedra.
   Se uma parede conflitar com passagem ou bloco protegido, tenta outra parede do salão. O grafo guarda posição,
   orientação e versão da planta. Mineiros respeitam a área inteira mesmo com um alvo já reservado.
3. **Itens que aparecem.** A sala é aberta e mobiliada de uma vez, como o arco da boca (`MineFurnishing`): a rocha
   some, e a porta, a tocha, as camas e as paredes aparecem sem sair de baú nem de cadeia de fabricação. Nasce com uma
   cama; cada mineiro que chega sem cama livre ganha mais uma, até quatro.
4. **A cama vinculada.** A cada 600 tiques, o mineiro da colônia que está dentro da mina (seis blocos ou mais abaixo da
   boca) e cuja cama não é de bunker se vincula à cama livre do bunker mais perto dele, do jeito do Vanilla (memória
   `HOME` e bilhete do ponto de interesse, `VillageFoundation.giveHome`). A cama da superfície fica livre. O baú dele não
   muda: o minério continua indo ao baú de antes (`MinerHaul`). À noite ele dorme no bunker; sem caminho, o
   `NightHome` o leva para lá.
5. **Fora das regras da vila.** A cama de bunker não é oferecida pela escolha de camas da vila (`BedChoice`, Regra 74)
   nem pela mudança de casa (`HomeMove`), e quem dorme nela não é reavaliado por elas. A contagem de camas da vila
   (`BoxBeds`) já não a vê: ela fica abaixo da faixa de camas da caixa.
6. **A frente (Regra 608, 24-12; antes, Regra 435).** Cada bunker fica com as camas dele. O mineiro dentro da mina se
   vincula à cama livre do bunker mais perto na altura, e só troca por outro ao menos 12 blocos mais perto.
7. **A folga (Regra 435).** Um dia em sete, escalonado pela posição do mineiro entre os da colônia (ordem do id):
   `(dia + posição) mod 7 = 6`, nunca dois no mesmo dia enquanto forem até sete (`DayOff`). No dia de folga ele não
   tem expediente (`WorkHours.isWorkTime`; a amostra do tempo o conta fora do expediente), troca a cama do bunker por
   uma cama livre da superfície (sem nenhuma, fica com a do bunker), sobe pelo caminho longo da volta para casa, vai à
   reunião e dorme lá em cima; o nome mostra "☀ de folga" em ciano (`/vc legenda`). Nos outros seis dias o mineiro
   não é chamado à reunião (emenda da Regra 195). De manhã ele desce e volta à cama do bunker.

## Consequências

- O mineiro deixa de subir a escada toda para dormir. O minério já ia direto ao baú (`MinerHaul.deposit`).
- A cama da superfície do mineiro fica livre, e um bebê pode nascer para ela (escolha 3B de 09-12: a casa do mineiro
  fica com uma cama; o bunker abriga os mineiros).
- A rocha da sala some sem virar item: o bunker é obra de graça, como o arco.
- Uma cama de bunker livre (mineiro que morreu) pode ser tomada pelo Vanilla por um aldeão que a alcance; fica sabido.
- Salvo no mapa da mina (`MineGraphSave`, chave `bunkers`); mina salva antes fica sem bunker nos níveis já passados.
