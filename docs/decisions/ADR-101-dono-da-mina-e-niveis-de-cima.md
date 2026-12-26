# ADR-101 — A mina nova tem dono, e os ajudantes abrem os níveis de cima

**Estado.** Opção B escolhida pelo autor em 2026-12-26, sobre a auditoria do jogo da 0.4.323
(`docs/testing/relatorios/jogo-20261226-0050-04323-taiga-auditoria.md`), notas 3 e 4. Entregue na 0.4.326 (Regras 720 e 721). Emenda a
ADR-096 (mina ao fundo primeiro).

## Problema

1. **O dono da mina nova chegava tarde e desfalcava a velha.** Ele era escolhido depois da obra pronta, entre os mineiros que já
   trabalhavam. No jogo, deu o primeiro golpe cerca de 4.000 tiques depois, com 37 moradores sem ofício na vila.
2. **Os níveis de cima ficavam pela metade.** Pela Regra 693 cada pedido vai à altura do minério dele, e ninguém voltava ao primeiro nível
   para acabar os salões e as redes.

## Decisão

- **O dono é contratado quando a obra do segundo arco começa,** entre os moradores adultos sem ofício. A escolha não passa pela fila comum
  de vagas, porque é da mina, e não da falta de material.
- **A casa do arco é dele.** Quem pegou a cama e o baú antes dele perde os dois e procura outros, como quem chega à vila.
- **Do segundo mineiro em diante, os níveis prontos são abertos por inteiro de cima para baixo,** com qualquer pedido.
- **O primeiro mineiro segue a ADR-096:** escada, minério na altura dele e dia do ouro e do diamante.

## Limites

- Com um mineiro só na mina, nada muda: os níveis de cima esperam o segundo.
- O pedido de ferro de um ajudante é cavado no nível em que ele está, e pode demorar mais.
- Quem é o dono não é gravado. Depois de recarregar o mundo, ele é reconhecido pela cama na casa do arco ou no bunker. Se o mundo for
  recarregado com a obra em curso, a mina fica com o mineiro mais perto, como antes.

## Alternativas recusadas

- **Escolher o dono pela fila comum de vagas:** a vaga de mineiro só abre com pedido em aberto (Regra 626), e a mina esperaria.
- **Mandar também o primeiro mineiro aos níveis de cima:** a mina deixaria de chegar ao fundo, que é o defeito da ADR-096.
- **Contratação por fila de cada ofício e segunda obra (opção C):** o autor escolheu a B.
