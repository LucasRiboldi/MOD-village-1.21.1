# Jogo da 0.4.274, bunker tapado e estruturas debaixo da terra

- **Sessão:** 19-12-2026, 01:01 a 01:29, 137 minutos de jogo, versão carregada 0.4.274.
- **Mundo:** o mesmo da 0.4.273 (planície, colônia `9eeb488a`), continuado. O que já estava cavado ou entupido veio da versão anterior.

## Notas do jogo

| # | Lugar | Nota | Estado |
|---|---|---|---|
| 1 | 138, 22, 11 | bloco posto dentro do bunker, na frente da porta; nada pode ser posto ali, nem tapar passagem de porta | aberta, causa achada |
| 2 | 138, 3, 2 | os mineiros acharam uma mina abandonada; o grafo da mina deve absorver essa e outras estruturas, para minerar | aberta, pedido novo |
| 3 | 142, -2, -6 | os mineiros recolhem todo tipo de bloco: madeira, carrinhos, trilhos, baús e o conteúdo | aberta, pedido novo |
| 4 | 136, -2, 3 | o mesmo para estruturas de metal, masmorras, fortalezas e outras | aberta, pedido novo |

Nenhuma nota sobre crateras.

## Crateras (Regra 556)

Alturas comparadas com a foto final do jogo da 0.4.273, pela mediana do chão a 12 blocos.

| Medida | 0.4.273 | 0.4.274 |
|---|---|---|
| Blocos tirados por `entorno_obra` | 1.980 | 33 |
| Blocos tirados por `nivelamento` | 1.996 | 13 |
| Blocos tirados por `plano_alturas` | 1.120 | 832 |
| Corte mais fundo de uma vez | 13 | 3 |

Das 626 colunas cortadas, 14 ficaram 2 blocos abaixo do terreno em volta e nenhuma passou disso. O plano pôs 3.266
blocos, quatro vezes o que tirou. O jogador desfez 108 blocos do plano de alturas, 100 deles postos pelo plano (caminho, relva e cascalho).
As obras deste jogo não são as mesmas do anterior, então a queda do preparo e do lote não vem só da regra.

## Causa da nota 1

1. **A porta fechada é parede para o mapa a pé da mina.** `MineWalk.reachable` só passa por célula sem colisão
   (`BuilderApproach.passable`), e a porta fechada tem colisão. Entrar no bunker tem tratamento próprio
   (`MineRefuge.enter` abre a porta); sair, não. O mineiro acorda lá dentro sem rota e é dado como preso.
2. **A fuga põe bloco no bunker.** Depois de 5 tentativas, `ClimbOutward` (Regra 312) põe terra ou pedregulho debaixo
   dos pés ou à frente. `mayPlace` só pergunta se o lugar está vazio: não consulta o bunker. A proteção do bunker
   (Regra 434) só vale para quebrar.
3. **O aterro fecha a saída de vez.** Com um bloco no corredor, em 138, 22, 13, quem sobe nele bate a cabeça na pedra
   acima da porta. O mineiro 8834e0bd ficou preso ali em todos os dias, desde a primeira noite do bunker (18-12, 23:57).

O bloco voltou 7 vezes depois de o autor tirá-lo. `ClimbOutward` não assina o que põe, por isso o diário mostra `mod?natural`.
Quando o autor limpou a sala e pôs uma porta, os mineiros não encalharam mais ali. A porta original já não existia
nessa hora; o registro não mostra quem a tirou.

## Causa das notas 2 a 4

- `MineRock.isRock` só aceita cubo cheio que sai na picareta ou na pá, e deixa de fora o tijolo de pedra. Tábua,
  tronco, cerca, trilho, teia, baú e grade contam como espaço aberto: o mineiro passa por eles e nunca os tira.
- O grafo da mina não conhece estrutura do jogo. Baú e carrinho com baú não são abertos por ninguém.
- **Perto desta mina, no mapa salvo:** uma mina abandonada de 181 peças (y -13 a 10, x 47 a 211), uma câmara de provação
  (trial chamber) de 237 peças (y -48 a 2, x 129 a 225) e quatro masmorras a até 80 blocos.
- Depois do bunker, os mineiros encalharam dentro dos corredores da mina abandonada (124, -2, 7 e 130, -10, 52).

## Tempo das profissões

| Profissão | Trabalho | Andando | Ócio, bloqueio e falha | O que mais pesa |
|---|---|---|---|---|
| Fazendeiro | 89% | 6% | 5% | dentro da meta |
| Construtor | 60% | 9% | 31% | 43 peças largadas por não chegar nelas |
| Carpinteiro | 23% | 9% | 9% | 60% sem pedido |
| Pedreiro | 21% | 20% | 23% | vaso de flor sem argila |
| Pastor | 15% | 40% | 45% | preso em cercado 22 vezes, espera lã |
| Fundidor | 15% | 5% | 75% | 49 pedidos soltos por falta de pedregulho |
| Lenhador | 10% | 74% | 16% | árvores a 64 a 120 blocos |
| Zelador | 8% | 54% | 38% | caminha muito, espera calçamento |
| Mineiro | 5% | 14% | 80% | 39% sem achar caminho; nenhuma das 33 tarefas fechada |

O mineiro parado é a causa provável da espera do fundidor: sem pedregulho nos baús, 49 pedidos de pedra voltaram para a fila.

## Blocos que surgiram sozinhos

Farinha de osso 3.440, bola de argila 80, argila 48, lã branca 43, areia 32, tronco descascado 16, corantes 41, mesa de
cartografia 1.
