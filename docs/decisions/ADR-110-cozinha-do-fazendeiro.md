# ADR-110 — A cozinha do Fazendeiro e o registro de comida

**Estado.** Aceita. Pedido do autor de 2026-12-29, no ponto 6 de `docs/technical/Alternativas-0.4.343-dez-pontos.md`: "fazer os fazendeiros
produzirem mais comida", com fila de procura do ingrediente, e "criar um registro que salva tudo de comida colhida e fabricada do mod, tempo e
quantidade". Entregue na 0.4.346 (Regras 784 a 787).

## Problema

Na taiga da 0.4.343 as quatro lavouras chegaram a 640 e pararam. O Fazendeiro só fazia pão, ficava 44% do tempo parado, e nenhum registro dizia
quanto a vila colhia, comia ou deixava de fazer.

## Decisão

- **Cardápio** (`KitchenMenu`, com as receitas do jogo): batata assada, sopa de beterraba, ensopado de cogumelo, de coelho e suspeito, biscoito,
  bolo, cenoura dourada e maçã dourada. O pão continua na `FarmerBakery`. Cada prato tem uma meta pequena, de 1 a 16.
- **Quando.** Um prato por minuto e por vila, no baú do Fazendeiro, com 100 tiques de preparo. O prato da vez é o que está mais longe da meta.
- **O que não se gasta.** Oito trigos, dezesseis de cada outra lavoura, o par do rebanho e o que a obra aberta pede.
- **O que se faz no caminho.** A tigela, o açúcar, a pepita, a batata e o coelho assados saem do cru no próprio preparo. O balde do bolo volta.
- **Quem come.** A ceia serve o prato antes da carne, e a tigela volta ao baú. A cenoura e a maçã douradas ficam guardadas.
- **O que falta** (`PantrySearch`). O ingrediente entra numa fila da vila. O Fazendeiro colhe do mato cogumelo, cana e flor. O Pastor ordenha a
  vaca ao lado dele. Ovo, coelho, maçã e ouro chegam pelo que os ofícios já guardam. Depois de um dia sem chegar, o ingrediente aparece no baú do
  Fazendeiro, pela lista de exceções da Regra 111. Lavoura e tábua nunca aparecem.
- **Registro** (`FoodLog`). Colhido, feito, comido, faltou, chegou e apareceu, com quantidade, tempo e motivo. Sai no log (`VC_FOOD`) e num
  arquivo por dia em `<mundo>/villagecolony/food/`. `scripts/food_report.py` resume, e o relatório único do jogo traz a seção.

## Emenda da 0.4.348

No jogo da 0.4.347 o Fazendeiro largava a roça: andava até o baú por um prato e até 100 blocos por uma cana ou flor. A roça passa a vir antes.
A mais de 16 blocos do baú ou do ingrediente, ele só vai sem nada para colher, semear ou adubar. Ao lado do baú, prepara até seis pratos
seguidos, para a caminhada render.

## Alternativas recusadas

- **Uma bancada de cozinha.** Pediria bloco novo, lugar na casa e mais caminhada. O baú do Fazendeiro já fica na casa dele.
- **Cozinhar sem limite.** A comida encheria os baús e tiraria o Fazendeiro da roça. A meta por prato resolve.
- **Fazer o ingrediente aparecer na hora.** Esconderia o gargalo que o autor quer medir. O dia de espera deixa o motivo no registro.

## Consequências

- O cacau só existe na selva, onde não há vila: ele sempre aparece, uma unidade por vez.
- O leite que aparece usa os baldes guardados. Sem balde, ele traz o dele, e a vila ganha três baldes, uma vez.
- A lista de itens da vila passa de 735 para 755 (Regra 714).
