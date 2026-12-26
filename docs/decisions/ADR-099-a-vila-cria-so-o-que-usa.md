# ADR-099 — A vila cria só o que usa

**Estado.** Pedido do autor em 2026-12-25, depois das notas sobre prismarinho, magma, caixa de shulker, TNT, favo e lanterna marinha no jogo da
0.4.318. Entregue na 0.4.323. Emenda a ADR-028 (o que surge) e a ADR-062 (reserva por classe).

## Problema

A Regra 707 tirou das oficinas os blocos de mar, Nether e End. Ficaram peças que nenhuma vila usa: porta de cerejeira, escada de mangue,
tijolo rachado, bloco de cobre, vela, vidro e lã de todas as cores. No jogo da 0.4.318 as oficinas guardaram 303 tipos de item. Cada
produtor tinha a sua própria conta do que valia a pena fazer, e não havia lugar para conferir.

## Decisão

- **Uma lista única.** `village_items.json` tem 317 itens com o motivo de cada um: `village` (bloco das vilas do jogo), `structure` (peça das
  estruturas do mod, na madeira e na pedra de cada bioma), `ingredient` (o que as receitas deles pedem) e `upkeep` (comida, adubo,
  ferramenta do ofício e muda do bosque).
- **Nomes da 26.3, jogo na 1.21.1.** A lista guarda o nome mais novo. O que mudou de nome fica em `renamed`, e o item que a 1.21.1 não tem
  leva `since`. `VillageItems` aceita os dois nomes.
- **Quem produz por conta própria pergunta à lista:** estoque das oficinas, produtos do tempo livre, fundidor, pastor, corante e drop que
  surgem, e a troca de estoque.
- **A obra não pergunta.** Ela pede só as peças da planta. O teste `everyPieceOfEveryPlanAndItsRecipeIsOnTheList` prova que toda peça de
  toda planta dos cinco estilos está na lista.
- **Recolher não é criar.** Minério, flor, animal e bloco achado na mina continuam indo para o baú.

## A lista e a próxima versão do jogo

As vilas da 26.3 usam os mesmos blocos das vilas da 1.21.1. A única troca de nome é `chain`, que virou `iron_chain`. As madeiras novas,
carvalho pálido e álamo, entram só como tora e tábua, porque a receita do baú e do graveto aceita qualquer tábua.

Para refazer a lista com outra versão, rode `python scripts/village_items.py <jar novo> <jar da 1.21.1> <pt_br.json>`. Se um nome da
lista não existir na versão nova, o programa para e diz qual, e o nome novo vai em `RENAMED`.

## Limites

- Planta nova do mod com bloco fora da lista: o teste falha até a lista ser refeita.
- O que já está guardado nos baús de um mundo começado fica lá.
- A muda do bosque segue a escolha de 27-10 (uma em cada dez de outra espécie) e por isso traz árvores que a vila não usa em construção.

## Alternativas recusadas

- **Proibir por nome o que o autor apontou:** cada jogo mostrava um item novo.
- **Tirar a comida e a ferramenta:** o aldeão come para ter filhos (Regra 217) e a ferramenta mostra o ofício. Não são peça de vila, e por isso
  ficam num grupo separado.
- **Tirar também da obra:** uma peça que faltasse na lista pararia a construção.
