# ADR-089 — Interior seco e saída antiga na troca da entrada da mina

**Estado:** aceita como candidata na 0.4.288 (Regra 580, opção C).

## Contexto

No deserto, entrou água perto da cama. A entrada da mina mudou com um mineiro no túnel antigo. Ele recebeu a boca nova como destino e continuou no subsolo, apesar de a escada antiga estar aberta.

## Decisão

- O fluxo de água e lava respeita as células internas registradas da mina, incluindo galerias, bunkers e anexos. O servidor prepara uma cópia só de coordenadas antes dos tiques de fluido. Na verificação do fluxo, o mixin delega à consulta dessa cópia. A regra funciona sem medições, comandos ou relatórios do grafo.
- Ao substituir uma planta ativa, a mina guarda a planta e os marcos da saída anterior no save. Tarefas continuam vinculadas à mina ativa. Diante de um minerador ainda no túnel antigo, a navegação confere o chão e segue a escada aberta em trechos curtos antes de dirigir o trabalhador à frente nova.
- A água e a lava de fora continuam a se mover normalmente. A regra cobre a propagação natural. O selamento e a drenagem existentes continuam responsáveis pela água que já estiver dentro.
- Saves antigos continuam válidos. Só é possível guardar as plantas anteriores que ainda são conhecidas no momento da troca.

## Verificação

`MinePlaytestGameTest` usa água e lava reais perto de um bunker e um aldeão que sobe a escada antiga de 40 degraus. `MineSaveTest` confere se duas trocas sucessivas preservam as saídas e o abrigo após reabrir o mundo.
