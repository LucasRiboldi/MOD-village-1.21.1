# Auditoria do jogo da 0.4.268: taiga, 18-12-2026, 18:45 a 19:30

Versão confirmada no log (`mod=0.4.268`). Colônia `16caf493`, taiga, sino em `-413,64,135`, 19 dias de jogo (ticks 4.916 a 457.900), 31 notas do autor. Relatório automático: [jogo-20261218-1930.md](jogo-20261218-1930.md). Não há imagens desta sessão. O mundo foi lido em cópia.

Não houve queda nem exceção do mod. A vila terminou com 27 construções, 20 aldeões e 25 camas.

**Graus de certeza.** *Provada*: o mundo salvo, o log e o código contam a mesma história. *Provável*: o código explica, falta uma prova direta. *Aberta*: a evidência não basta.

## Achados das notas

| N | Nota do autor | Causa | Certeza |
|---|---|---|---|
| 1 | Casa voando em `-413,65,128` | A `taiga_small_house_5` nasceu dentro da caixa da praça. `VillageBlend.settle` faz toda peça que cruza outra já assentada herdar o deslocamento dela, mas o chão foi feito na altura da praça (62) e a casa ficou no 64. 62 das 63 colunas têm 2 blocos de ar embaixo. O poste (`-415,66,131`) e a pilha de abóboras (`-413,68,141`) têm a mesma causa. | Provada |
| 2 | Alçapões decorativos prendem bichos e aldeões (`-465,67,154`) | A `taiga_masons_house_1` tem canteiros de 1 por 1 fechados por 4 alçapões em pé, vazios por dentro. A Regra 276 só desvia o aldeão com registro de trabalhador; bicho e os outros moradores entram. | Provada |
| 3 | Placa tapa a porta; nomes de verdade para quem não tem ofício do mod | `HomeDisplays.findFacade` põe o texto ao lado da porta, com cerca de 1,5 bloco de largura, e por isso ele cobre a porta. `label()` escreve "Morador" e 4 letras do código. | Provada |
| 4 | Curral sem ligação com o grafo (`-352,64,177`) | O curral está numa ilha: 1.398 colunas secas, sem passagem a pé até a vila. O grafo respondeu certo (`closed`). O erro é aceitar o lote: `LotAccess.reachableSides` confere só a beirada do lote, e não a chegada até a vila. | Provada |
| 5 | Aldeões pulando no telhado (`-428,69,181`) | Há dois altos-fornos dentro da `taiga_armorer_house_1` (`-430,64,180` e `181`). Os aldeões vão até eles atrás de emprego do jogo; `VanillaProfessionGuard.filter` barra o ofício só na chegada, e a memória `potential_job_site` fica. O destino no alto da coluna vira o telhado (`-430,70,181`, 60 registros). Dois aldeões foram salvos com essa memória, um deles no telhado. | Provada; a forma da subida é provável (o aldeão da colônia sobe 2 blocos) |
| 6 | Casa do lenhador numa ilha (`-373,63,136`) | Mesmo erro do 4, em `EdgeLotSearch`: ilha de 120 colunas. Daí os resgates da água repetidos do lenhador `271b12fe`. | Provada |
| 7 | Nivelamento não age na rua da praça (`-421..-427`, z 138 a 140) | `GradeSurvey` prende na altura de hoje todo caminho fora da linha do grafo (Regra 364), e o chão em volta desce a partir dele. A altura-alvo foi igual à atual nos 19 dias. | Provada |
| 8 | Relva dentro da forja (`-451,66,153`) | `StreetLayer.of` usa a altura do encaixe quando a planta não tem porta. Na `taiga_armorer_2` ele fica uma camada acima do piso, então o lote é nivelado um bloco alto e nada cava o que sobra. A `taiga_weaponsmith_2` tem o mesmo desenho. | Provada |
| 9 | Dois degraus na rua (`-467,66,139`) | Mesma do 7. | Provada |
| 10 | Buraco ao lado da casa do mineiro (`-478,63,125`) | `GradeHoles` enche cova de uma coluna com 3 paredes no plano. Esta tinha cerca de 5 por 4 e encosta no que fica fora do plano. | Provável |
| 11 | Relva encostada acima da base (`-481,67,123`) | A área guardada da mina fica fora do plano, e nenhuma regra corta o chão acima da base de uma estrutura pronta. | Provável |
| 12 | Quatro troncos inteiros sem copa | Três têm os lados livres e cumprem a Regra 504, e mesmo assim nunca foram cortados (43 outros foram). O log não diz por que `LeftTrunks.find` os pulou. O de `-460,112` tem relva encostada, o que a regra recusa. | Aberta para três, provada para um |
| 13 | Carpinteiro na rua de noite (`-461,65,129`) | O carpinteiro `21605cde` passou a noite fora da cama e ao amanhecer estava em `-467,65,132`, na `taiga_tool_smith_1`, que tem alçapões na altura da cabeça. Saiu depois que o autor os tirou. O resgate da noite não agiu nem deixou motivo no log. | Provável |
| 14 | Lombada na rua (`-400,64,175`) | Mesma do 7: o plano manteve 64 com a rua a 63. | Provada |
| 15 | Cova na rua (`-521,63,130`) | Mesma do 7. No último dia o plano já pedia 64, e o Zelador não chegou. | Provada |
| 16 | Água dentro de estrutura (`-512,65,139`) | A `taiga_fisher_cottage_1` traz 28 blocos de água no desenho do jogo. As fazendas também trazem (2 a 6), e ali a água rega a plantação. | Provada |
| 17 | Mineiro fez blocos de fuga (`-514,68,133`) | A mina chegou ao fundo e mudou para uma boca nova em `-583,77,207`, a cerca de 185 blocos do sino e sem rua. O mineiro `ba9df2fb` estava no fundo da mina antiga, ficou 300 tiques sem andar, foi dado como preso e subiu cavando e pondo pedregulho. | Provada |
| 18 | Mineiro não voltou de noite | O mineiro `a388655c` ficou preso do dia 8 ao fim. `ClimbOut` o sobe (do 38 ao 52) e `MineReturn` tenta a trilha de volta e o leva para baixo, a cada poucos segundos. Nenhum dos dois ganha. | Provada |

## Achados que o autor não anotou

| N | Achado | Causa | Certeza |
|---|---|---|---|
| 19 | Três aldeões afogados no mesmo lugar (`-372,61,83`): dois pastores e um lenhador | O lago tem uma beirada de terra por cima. `WaterRescue` só vale a céu aberto: debaixo da beirada, ele dá o aldeão como salvo (`out=true`) e esquece dele, ainda na água. | Provada |
| 20 | O Zelador anda 71% do tempo e trabalha 5,6%. As colunas por nivelar foram de 994 para 3.028 | A vila cresceu e há rua sem caminho a pé (`path unreachable`, 71 vezes). Na 0.4.252 eram 4,6% de trabalho e 54% andando: a 0.4.258 não resolveu. | Provável |
| 21 | Parados acima do limite de 15%: pedreiro 62%, mineiro 53%, construtor 51%, fundidor 47%, lenhador 41%, pastor 39%, carpinteiro 35%, Zelador 23% | Parte vem dos achados 4, 5, 6, 17 e 18. O pastor ficou 1.872 s preso com o animal na corda, com o curral na ilha. Fazendeiro em 7%, dentro do limite. | Provável |
| 22 | Quinze peças que surgiram sem fabricação: estante, mesa de cartografia, atril, lanterna | Falta rota de fabricação (`VC_SUPPLY_ERROR`). | Provada |

## Confirmado como bom

- Nenhuma nota contra as roupas (Regra 537) nem contra as bancadas (Regras 529–536). Isso não as confirma: falta o autor dizer que viu.
- Nenhuma outra casa da vila nasceu com vão embaixo.

## Placar

Corrigidos: 0. Candidatos: 0. Abertos: 22 (16 com causa provada, 5 com causa provável, 1 em aberto). Nenhum código foi alterado.

## Famílias de causa

1. **Nascimento e planta**: 1, 2, 8, 16.
2. **Lote sem chegada a pé**: 4, 6, e parte do 21.
3. **Nivelamento que respeita a rua torta**: 7, 9, 10, 11, 14, 15, 20.
4. **Aldeão que se perde**: 5, 13, 17, 18, 19.
5. **Acabamento**: 3, 12, 22.
