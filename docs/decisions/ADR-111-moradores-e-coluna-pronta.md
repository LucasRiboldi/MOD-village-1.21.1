# ADR-111 — O adulto sem ofício é morador, e a coluna pronta descansa

**Estado.** Aceita. Escolhas do autor de 2026-12-29 nos pontos 4 (opção A) e 8 (opção B) de
`docs/technical/Alternativas-0.4.343-dez-pontos.md`. Entregue na 0.4.347 (Regras 788 a 790). Substitui a Regra 697 e as partes das Regras 153
e 220 que davam serviço a quem não tem ofício.

## Problema

- Mais da metade dos adultos fica sem ofício (48 de 77 na taiga, 43 de 78 no deserto). A cada segundo o mod os procurava para nivelar, carregar
  e recolher, e os contava como ociosos. Quem tem ofício já sobra: de 29 na taiga, o serviço ocupa 16.
- No nivelamento, 4.514 colunas da taiga subiram e desceram, 23% das mexidas.
- Em três casas da taiga o morador ficava preso na própria porta quase toda noite. O plano pedia o chão da frente um bloco abaixo do piso: a
  folga de um bloco que a rua tem ao lado da casa valia também para a frente da porta, depois de calçada. A medida das portas estava certa.

## Decisão

- **Morador.** O adulto registrado sem ofício não entra em `IdleWorkers.isFree` nem no turno de nivelamento, e o `WorkTime` não o conta. Ele
  passeia, dorme e procria. Continua podendo receber um ofício quando abre vaga.
- **O carreto é da vila.** O baú da boca da mina vai para os baús públicos uma vez por minuto, sem depender de alguém parado.
- **A frente da porta não tem folga.** `GradeSides` a mantém na altura do piso, calçada ou não.
- **A coluna pronta descansa três dias**, como o lado pronto (Regra 690). Acordam antes: a frente de porta, o degrau que corta a rua, a coluna
  que outro mexeu e a que fica a até 16 blocos de uma obra nova.

## Alternativas recusadas

- **Abrir mais vagas** (opção B do ponto 4). O autor preferiu só tirar os moradores da conta.
- **Guardar o descanso da coluna no mundo.** São dezenas de milhares de colunas. A memória da sessão basta: ao abrir o mundo o plano é lido de
  novo, e o lado pronto já fica guardado.

## Consequências

- O nivelamento perde a ajuda dos moradores. Ficam os Zeladores e até quatro ajudantes com ofício (Regra 778). O próximo jogo mede se basta.
- A nota do jogo passa à régua 4: o degrau contando a diagonal volta, com 4 dos 23 pontos do terreno.
