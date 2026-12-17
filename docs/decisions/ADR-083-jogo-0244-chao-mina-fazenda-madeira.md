# ADR-083 — Chão na linha, um mineiro por arco, fazenda em quartos e madeira dos armazéns

**Estado:** decisão do autor em 2026-12-16, opção B do jogo da 0.4.244 ("Tudo, mais as causas").
Regras 488 a 498. Emenda o item 6 da ADR-043 e as Regras 186, 233, 241, 242, 289, 316, 325, 390, 421, 427, 440 e 481.

## Evidência

Jogo da 0.4.244, 101 dias (`docs/testing/relatorios/jogo-20261216-0848.md`) e o mundo salvo:

- 21 aldeões morreram soterrados pelo nivelamento.
- As duas minas pararam: o aterro do acampamento tapou a escada de uma, e a água encheu a da outra. Só um arco tinha
  mineiro em cada momento.
- A vila passou de 400 blocos de lado e o plano de alturas deixou de ser feito.
- De 900 a 1.022 caminhos ficaram fora da linha do grafo, e o Zelador trocava de 1 a 16 por dia.
- As fazendas grandes tinham só trigo.
- 844 toras paradas em armazéns e casas. O carpinteiro encerrou 161 pedidos com "no logs left in the colony chests", e
  o lenhador ficou sem pedido do dia 53 em diante, porque a meta de madeira contava essas toras.
- Um tronco de 12 toras pendurado no ar, sem folha, com as 3 de baixo cortadas.

## Decisão

1. **O aterro não soterra (Regra 488).** A coluna com gente espera.
2. **A mina abre e fica aberta (Regras 489 e 490).** O aterro não cobre a escada, e a escada alagada seca inteira.
3. **Um mineiro por arco (Regra 491).** Vale antes do limite por pedra guardada da Regra 233.
4. **A rua do grafo fica reta (Regras 492 a 494).** As alturas saem da rede inteira, com nós e cruzamentos, e não de
   cada trecho. Só a frente das portas é fixa. Na vila larga, o plano cobre a área em volta do centro. A linha guardada
   acompanha o chão de hoje.
5. **Caminho fora da linha volta ao solo do bioma (Regra 495).** Também o da vila gerada, que a Regra 316 e o item 6 da
   ADR-043 preservavam. Fica o que o jogador pôs. Quem está no turno de nivelamento ajuda.
6. **A fazenda grande em quartos (Regra 496).** Composteira na borda, duas tochas em quinas opostas e quatro lavouras em
   partes iguais.
7. **A madeira guardada é usada (Regra 497), e a árvore cai inteira (Regra 498).**

## Consequências

- A rua de três blocos da vila gerada vira rua de um, na linha do grafo.
- O tronco que não encosta em nada é tratado como sobra de corte, mesmo com mais de 8 toras. O enfeite de tora que o
  jogador deixar flutuando, mais alto que largo e sem outro bloco encostado, também cai.
- O pilar no chão, a viga encostada numa obra e a parede continuam intocados (Regra 3).
- O efeito em jogo só o próximo mundo novo mede.

## Emenda de 2026-12-17 — Regra 514

Pedido direto do autor, que muda o item 5. O caminho sem o grafo por cima vira relva em todo bioma, também na neve, e
arenito no deserto. Só o Zelador troca, por enquanto: o turno de nivelamento deixa de ajudar nisso.

No jogo da 0.4.248 a vila tinha 760 caminhos fora da linha no primeiro dia e nenhum foi trocado nos dois primeiros, por
causa da espera de dois dias. Ela passa a valer só para o que a colônia calçou: sem ela, a rua que muda de lugar seria
tirada e calçada de novo, como no jogo da 0.4.150. O caminho da vila gerada sai logo.
