# ADR-107 — A rua por arrumar abre vaga de Zelador, até três

**Estado.** Aceita. Opção C escolhida pelo autor em 2026-12-26, sobre a lista de 18 pontos abertos depois da auditoria do jogo da 0.4.336
(`docs/testing/relatorios/jogo-20261226-1902-04336-taiga-auditoria.md`). Entregue na 0.4.341 (Regra 768).

## Problema

No jogo da 0.4.336 a vila tinha 33 aldeões e 17 com ofício. A vila simulada da 0.4.340 na planície, com quatro dias, tinha 9 dos 19
moradores sem ofício e um Zelador só, com cerca de 1.350 blocos de caminho fora da linha e mais de cem por calçar. Ele arrumava de 23 a 124
por dia. Havia trabalho de um lado e gente parada do outro.

As vagas de Zelador olhavam outras coisas: uma por vila (Regra 330), a segunda com mais de 20 construções prontas (Regra 451) ou com o plano
de alturas parado por 3 dias (Regra 357). Nenhuma olhava a rua.

## Decisão

- **A rua por arrumar abre vaga.** Rua por arrumar é o que falta calçar mais o caminho que está fora da linha do grafo, na última leitura.
  Cada 150 blocos pedem um Zelador, até três por vila (`GradeCrew.STREET_PER_KEEPER`, `MAX_KEEPERS`).
- **Só entra quem está sem ofício, e sobra um.** A vaga aberta pela rua exige dois adultos livres: um vira Zelador e o outro continua à
  disposição do próximo ofício. As vagas das Regras 357 e 451 continuam com a conta delas.
- Quando a rua fica em dia, ninguém perde o ofício. A vaga só deixa de abrir.

## Alternativas recusadas

- **Ajudante sem ofício calçar a rua.** A Regra 330 dá a calçada só ao Zelador, e a ajuda temporária vale para o nivelamento (Regra 481).
  Dois donos para a mesma rua já produziram calçada desfeita e refeita.
- **Vagas novas de fazendeiro ou de mineiro para todo adulto livre.** O fazendeiro e o mineiro dependem de canteiro e de ramal livres; a
  gente a mais esperaria a vez.
- **Sem limite de Zeladores.** A vila pequena gastaria todos os adultos na rua dos primeiros dias.

## Consequências

- A calçada continua com uma vez por colônia. Os outros Zeladores trocam caminho antigo e nivelam enquanto isso.
- O efeito só se confirma em jogo: o tempo de cada ofício no próximo playtest (`time_ledger.py`) e o número de moradores sem ofício.
