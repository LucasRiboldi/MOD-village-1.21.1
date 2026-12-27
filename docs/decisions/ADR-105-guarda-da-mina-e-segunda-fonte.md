# ADR-105 — Uma guarda só para a casca da mina, e a segunda mina quando a primeira para

**Estado.** Aceita. Opção C escolhida pelo autor em 2026-12-26, sobre a auditoria do jogo da 0.4.335
(`docs/testing/relatorios/jogo-20261226-1558-04335-savana-taiga-auditoria.md`). A 0.4.336 entrega o conserto da escada (Regras 748 a 750) e
a 0.4.337, esta decisão (Regras 751 e 752).

## Problema

1. **A casca tinha seis donos.** Quem cortava a pedra cercava o que cortava. O salão, a galeria, a escada aberta, a travessia da caverna na
   galeria e a travessia na escada tinham cada um a sua parte, com regras próprias. O que ficava entre duas partes ficava aberto: a célula da
   escada que já era ar não tinha dono, e a mina da taiga parou no primeiro minuto, dentro de uma caverna.
2. **A conferência dependia do mineiro.** Ela só andava quando ele procurava pedra. A mina parada, a que mais precisava, era a menos olhada.
3. **Uma mina parada parava a vila.** Fundidor, carpinteiro, pedreiro e construtor esperaram pedregulho por 9 dias. A segunda mina só abria
   com 26 construções prontas ou com a primeira esgotada (Regras 605 e 606), e uma escada parada não é nem uma coisa nem outra.

O autor pediu, na nota da taiga, que a casca exista "em volta de todo grafo da mina, permitindo sempre o mineiro percorrer ela".

## Decisão

- **Uma regra de casca** (`MineCasing`, Regra 751) para escada, patamar, salão, corredor, galeria e bunker. O piso fecha sempre. O teto
  fecha, menos na descida reta da boca, que pode ser a céu aberto. Os lados fecham; no salão, só o vão que dá numa caverna, porque o que o
  mineiro alargou de propósito fica aberto (Regra 193). A rocha natural dos lados e do teto vira a pedra da mina em toda a mina, e não só na
  escada (Regra 700). O bunker já mobiliado só tem os vãos fechados.
- **Uma guarda** (`MineGuard`) que percorre o mapa gravado da mina, no nível de agora e nos de cima. Ela anda com o ciclo da vila e com a
  busca do mineiro, no máximo a cada 200 tiques. A escada vai inteira em cada conferência; salões e galerias, em pedaços de 768 células.
- **Quem cava pede a mesma casca antes do passo** (Regra 748): na célula da escada que já era ar e na fileira da galeria que cruza um vão.
- **A mina parada abre a segunda** (Regra 752, `MineStopped`). A escada recomeça no mesmo lugar a cada 600 tiques (Regra 668). Dez recomeços
  seguidos sem descer um degrau, meio dia de jogo, dizem que ela não passa dali. O canteiro da segunda mina entra na próxima vaga de obra, com
  mineiro próprio (Regra 720). A primeira segue tentando.
- **A nota do jogo mede a mina** (régua 3 de `scripts/playtest_score.py`): o tempo com a escada parada vale 8 pontos de 100.

Saem `MineCeilings`, `MineCaveCrossing`, `MineNetworkKeeper`, `MineStairCrossing` e `MineShell.finishStairWalls`. A `MineShell` fica com o
material da parede, com o que não se toca e com a casca em volta da pedra que o mineiro tira.

## Alternativas recusadas

- **Pedra que surge no baú quando a mina para.** A ADR-028 e a ADR-034 não deixam: a pedra tem de vir de um lugar.
- **Pedra exposta em volta da vila.** Na taiga e na savana quase não há, e cavar a encosta é proibido (Regra 53).
- **Trocar a boca da mina parada.** A Regra 668 mantém uma escada só sob o arco. A segunda mina tem arco e casa próprios.

## Consequências

- Um defeito de casca passa a ter um lugar só para ser procurado, e o log diz quem fechou (`VC_MINE_CASING by=guard` ou `by=step`).
- A mina tem mais pedra trocada que antes: até 64 blocos por conferência, agora também em salão e galeria. O custo aparece em `VC_COST`.
- A vila pode ter a segunda mina mais cedo, com um mineiro a mais.
