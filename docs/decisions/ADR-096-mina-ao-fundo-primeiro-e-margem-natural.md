# ADR-096 — A mina vai ao fundo primeiro, e a margem da vila é natural

**Estado.** Opção C escolhida pelo autor em 2026-12-25, sobre a auditoria do segundo jogo da 0.4.312
(`docs/testing/relatorios/jogo-20261225-1415-04312-savana-auditoria.md`), notas 1 e 2. Entregue na 0.4.315. Emenda a ADR-079 (mina
circular) e a ADR-063 (chão da vila). Emendada pela ADR-098: o primeiro nível com salões abre inteiro antes de a escada seguir. Emendada pela ADR-101: do
segundo mineiro em diante, os níveis são abertos de cima para baixo. Emendada pela ADR-103: todo nível tem bunker, e a
escada abre o salão principal de cada um antes de seguir. Emendada pela ADR-115: cada ajudante cava um andar em que ninguém cava.

## Problema

1. **A mina só descia depois de cavar o nível inteiro.** Cada ramal incluía a rede do salão dele, e o nível em y -16 levou 25 dias de
   jogo. Abaixo de y 0, o pedido de pedregulho, que é quase todo o trabalho, mandava os mineiros para os níveis de cima, e a escada
   ficava só para os poucos pedidos de minério.
2. **O fundo ficava longe.** Os níveis eram de 24 em 24 blocos, e o que sobrava embaixo do último não era usado.
3. **A margem era uma faixa de areia** de 1 a 4 blocos em volta da vila inteira, com ângulos retos: todo aterro perto da água era de
   areia, e o contorno repetia o das casas.

## Decisão

- **A escada primeiro (Regra 692).** Enquanto há nível embaixo, um mineiro é da escada, com qualquer pedido. O patamar passa direto.
  Só os níveis de bunker abrem antes o salão principal, porque o mineiro dorme nele.
- **O último lance se ajusta.** De 12 a 23 blocos, com os mesmos 48 setores: só o descanso do meio cresce. A mina acaba em y -58.
- **Cada pedido na altura do minério (Regra 693).** Ferro perto de y 16, carvão no alto, pedregulho na rocha comum. Ouro e diamante não
  têm pedido próprio na vila, então cada mineiro passa um dia sim, outro não, no nível do que falta mais no baú, até haver 16 de cada.
- **A margem em manchas (Regra 694).** A cor da coluna sai das coordenadas do mundo: grama até a água, com cerca de um terço de areia. A
  largura da faixa seca varia mais, para o contorno não repetir a parede das casas.

## Limites

- A mina de um mundo já começado passa a descer direto, e o nível em que ela está fica para depois.
- O nível de passagem sem salão não tem onde esperar: quem não cava a escada depende dos níveis prontos acima dele.
- A margem é feita quando a vila nasce. A de um mundo já começado não muda.
- O caracol dos saves antigos continua com a regra de antes.

## Alternativas recusadas

- **Descer só quando o salão principal está pronto, sem a rede:** ainda seriam quatro salões por nível antes do fundo.
- **Criar pedidos de ouro e de diamante:** mudaria o estoque, as trocas e a obra, que não os usam hoje.
- **Tirar toda a areia:** a beira ficaria tão uniforme quanto antes, só que verde.
