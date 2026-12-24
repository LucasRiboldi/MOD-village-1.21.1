# ADR-091 — Setores de trabalho e rede de estoque

**Estado.** Opção C escolhida pelo autor em 2026-12-24, sobre a auditoria do jogo da 0.4.298
(`docs/testing/relatorios/jogo-20261224-0109-04298-auditoria.md`). Entregue em etapas, da 0.4.299 em diante.

## Problema

Cada ofício escolhe o próximo bloco sozinho e reserva só esse bloco. Dois trabalhadores andam até o mesmo canto, e quem
termina atravessa a vila. O estoque tem o mesmo defeito: cada rotina guarda no baú mais perto e ninguém sabe onde cada
item mora, então os baús se enchem de tudo e as peças que faltam ficam sem lugar.

## Decisão 1 — um distribuidor de setores

- O chão da vila é dividido em setores de 16 × 16 blocos, alinhados à grade do mundo. Uma tabela em memória
  (`core/coordination`), por colônia, diz quem trabalha em cada setor e em que ofício.
- Um setor tem no máximo um trabalhador por ofício. Quem o tem escolhe primeiro dentro dele, e só o larga quando acaba o
  trabalho dali, quando muda de ofício, morre, ou fica um prazo sem render.
- O distribuidor não decide **o que** fazer: cada ofício continua dono da própria fila e das próprias regras (ordem do
  centro para fora, Regra 597). Ele só responde se o ponto está livre para este trabalhador.
- Quando há mais trabalhadores que setores com trabalho, dois podem ficar no mesmo setor com pelo menos 6 blocos entre os
  pontos. Ninguém fica à toa por causa do setor.
- Vale para o nivelamento, com a ajuda dos artesãos no chão, e o corte de árvores. A calçada já tem um calçador por vila de cada vez. A mina já reserva ramal por
  mineiro (`MineClaims`), e o campo já tem dono (`FarmOwners`): os dois seguem como estão.
- A tabela não vai para o save. Ela se refaz do mundo em um ciclo.

## Decisão 2 — uma rede de estoque

- Todo item da vila tem uma **classe de depósito**: comida, material de ofício, material de obra ou reserva geral. A
  classe diz a ordem dos lugares onde ele é guardado.
- O baú de um profissional guarda só o que o ofício dele consome, produz ou usa como ferramenta. O resto vai para os
  depósitos públicos.
- Entre os depósitos públicos, o item vai primeiro para onde já existe o mesmo item, depois para o lugar vazio. O barril é
  depósito só de comida.
- Uma passada de arrumação, com orçamento por ciclo, leva o que está fora do lugar e junta as pilhas do mesmo tipo. O item
  só sai de um baú depois de caber inteiro no outro: nada some, nada é criado.
- O teto por item (Regra 432) é da vila inteira. Quem produz um item no teto passa ao que falta no próprio ofício.
- O item parado pelo teto volta quando sobra menos de uma pilha. O pedido de 09-12 dizia "até não restar nenhum", mas a
  reserva dos ofícios (Regra 340) e o par de comida do rebanho nunca deixam zerar: o item ficaria parado para sempre.
- O conteúdo dos baús no mundo continua sendo a única verdade. A rede só guarda a leitura do ciclo.

## Alternativas recusadas

- Corrigir cada rotina em separado (opção B): resolve as notas, mas deixa cada ofício novo com a mesma falha.
- Gravar setores e depósitos no save: criaria um segundo estado para o mundo desmentir (invariante do projeto).
- Um planejador central que dá a tarefa pronta a cada aldeão: exigiria reescrever oito ofícios de uma vez.

## Consequências

- Duas tabelas novas em `core/coordination`, sem import de Minecraft, com testes de unidade.
- A escolha do bloco passa a custar uma consulta a mais por candidato; o custo é medido em `VC_COST`.
- O diário ganha o motivo `grade_sector_taken`, para a auditoria separar "sem trabalho" de "setor de outro".

## Etapas

| Versão | Entrega |
|---|---|
| 0.4.299 | Mina e sono: arco livre, segunda mina, ramais novos, bunker seco e com camas, folga à noite |
| 0.4.300 | Setores no nivelamento e no corte; faixa plana, ruas e árvores |
| 0.4.301 | Escolhas de 23-12 para as profissões, segundo construtor, vaga pela fila |
| 0.4.302 | Rede de estoque, barris, armazém, teto por item e carne |
