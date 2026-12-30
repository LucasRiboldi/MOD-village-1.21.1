# ADR-113 — Pergunta de caminho em navegação própria, e o lote limpo guardado para a obra seguinte

**Estado.** Aceita. Escolha do autor de 2026-12-30 (opção C, estrutural, depois da 0.4.351). Entregue na 0.4.352 (Regras 804, 807 e 808).
Emenda a Regra 761 e acrescenta uma injeção ao `MoveToTargetTaskMixin`, que já existia (ADR-004).

## Problema

**Caminho.** A navegação do bicho no jogo guarda como destino a última busca que deu caminho, mesmo a que só perguntava se há um. Quando um bloco
muda perto do caminho, ela refaz o caminho até esse destino. O mod fazia nove perguntas dessas na navegação de quem estava andando, e o jogo faz
outras, como a da cama e a da profissão. A Regra 804 desfazia a troca, mas só no expediente e só para quem tinha destino de trabalho.

**Lote.** O lenhador limpava, durante a obra, o lote que a vila escolheu para depois (Regra 761). Terminada a obra, a vila procurava outro. Nas
simulações da 0.4.350 e da 0.4.351, nenhum lote limpo foi usado. A escolha adiantada não contava a obra em curso: durante o curral, ela separava
lugar para outro curral, e a vez seguinte era da roça.

## Medição

Dois dias simulados com a 0.4.351, contando cada caminho refeito que terminava mais longe do destino do morador:

| Vila | No trabalho | Fora do trabalho, de dia | À noite |
|---|---|---|---|
| Taiga | 197 | 151 | 200 |
| Deserto | 60 | 110 | 25 |

A coluna do trabalho inclui trocas que a Regra 804 desfazia no tique seguinte. As outras duas não tinham quem as desfizesse. É uma contagem de fora:
ela não separa a troca causada por uma pergunta de outra mudança de trecho.

## Decisão

- **Quem pergunta usa `PathQuestion`** (`fabric.brain`), uma navegação de sondagem com as portas e a água do aldeão. Só quem vai andar pelo caminho
  achado busca na navegação do próprio bicho. Um teste de arquitetura guarda a lista de quem pode.
- **Quem anda é guardado pelo `PathKeeper`** a qualquer hora, para todo morador da colônia. Ele roda no começo de cada tique da tarefa do jogo que
  anda até o destino, pelo `MoveToTargetTaskMixin`, e desfaz a troca vinda das perguntas do próprio jogo. Nada é cancelado.
- **O lote limpo é da obra seguinte.** A escolha adiantada conta a obra em curso como pronta, com as camas dela. Quando a vila vai abrir a próxima
  obra, ela pergunta primeiro pelo lote guardado; se a planta da vez não couber nele ou o mundo não o aceitar mais, procura como sempre.

## Alternativas recusadas

- **Guardar e devolver o destino em volta de cada pergunta.** O campo é privado na navegação do jogo: pediria um mixin novo, e cada pergunta nova
  poderia esquecê-lo.
- **Só estender a Regra 804 à noite.** Desfaz a troca depois de feita, com uma busca a mais por vez, e não impede a próxima pergunta.
- **Reservar o lote no registro de construções.** Lote guardado não é construção, e o registro vai para o mundo salvo.

## Consequências

- A pergunta feita com um caminho em curso para o mesmo destino não reaproveita mais esse caminho: ela busca de novo.
- Quem leva animal na corda, está na água, sai de um curral ou anda pelo caminho longo da cama à noite fica fora do `PathKeeper`.
- O lote guardado é perguntado uma vez. Sem servir, a vila não volta a ele.
