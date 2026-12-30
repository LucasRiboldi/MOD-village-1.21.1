# ADR-108 — Os ofícios dividem um limite de tempo por tique

**Estado.** Aceita. Opção C escolhida pelo autor em 2026-12-29, no ponto 1 de `docs/technical/Alternativas-0.4.343-dez-pontos.md`. Entregue
na 0.4.344 (Regra 777), junto das Regras 776 e 778, que tiram a causa das duas maiores travadas.

## Problema

Nos dois jogos da 0.4.343 o servidor parou por segundos: um tique do Mineiro chegou a 4,4 s e um do nivelamento, a 12,9 s. Um tique tem 50 ms.
Cada ofício decidia sozinho quanto procurar, e nada somava o que os outros já tinham gasto no mesmo tique.

## Decisão

- **Um limite só.** `core/coordination/TickBudget` soma o tempo dos ofícios no tique. Passados 15 ms, o trabalho que ainda não começou espera
  o tique seguinte.
- **Ninguém espera para sempre.** Quem esperou 40 tiques, dois segundos, começa mesmo sem tempo. O primeiro ofício que ficou sem tempo abre o
  tique seguinte, para a vez não ser sempre dos primeiros da lista.
- **Quem entra.** Os oito ofícios do `TickWork`, a passada do Zelador e dos ajudantes, as ajudas de quem está à toa e as partes do
  `StrandedEscape` que podem esperar. A saída de quem está preso, no curral ou se afogando não espera.
- **O que começou vai até o fim.** O limite não corta uma busca no meio. A busca que sozinha passa do limite precisa ficar mais barata, como nas
  Regras 776 e 778, ou ser dividida em pedaços (`TickSlices`, Regra 739).
- **Nos GameTests o limite fica desligado.** Dezenas de vilas dividem o mesmo servidor de teste. O limite tem teste próprio, com relógio falso.

## Alternativas recusadas

- **Só baratear as duas buscas.** Conserta o que foi medido e deixa a próxima busca cara parar o jogo de novo.
- **Um limite por ofício.** Oito ofícios no limite deles ainda somam mais que um tique.
- **Pôr os ofícios em outra linha de execução.** O mundo do Minecraft só pode ser lido e mudado na linha do servidor.

## Consequências

- Com o servidor lento, os aldeões trabalham mais devagar em vez de travar o jogo.
- O relógio decide quem trabalha em cada tique, então duas rodadas iguais podem dar a vez em ordem diferente.
- O número a olhar no próximo jogo é o pior tique de cada nome na `VC_COST_TICK`.
