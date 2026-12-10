# Roteiro de jogo: reabrir o mundo (fase 9)

Para o autor jogar. Estes cenários exigem fechar e abrir o mundo de verdade, o que o GameTest não faz. Use um **mundo
novo de teste**, nunca o mundo de jogo. Antes de cada fechamento, rode `/vc salvar` e anote a hora. Depois de cada
abertura, rode `/vc dados` e `/vc log` e deixe uma nota com `/vc bioma nota <texto>` dizendo o que viu.

Sem trapaça de tempo além do necessário: `/time set` muda o relógio global e pode mascarar a regra do expediente.

## Cenários

| # | Montagem | Ação | O que conferir ao reabrir | Descoberta |
|---|---|---|---|---|
| R1 | Vila com o construtor no meio de uma obra (BUILDING, com peças já postas) | Fechar o mundo pelo menu (salvar e sair) | A obra volta no mesmo lugar; as peças já postas não são postas de novo; nenhum bloco some; o construtor volta a trabalhar depois de 1 minuto com você perto | VC-SAVE-0005, `ConstructionResume` |
| R2 | Obra parada esperando material (WAITING_RESOURCES; `/vc log` mostra a espera) | Fechar e reabrir duas vezes | A obra continua esperando; o limite de 5 falhas por peça e as 3 voltas recomeçam do zero (o esperado hoje); a vila não abre outra obra | VC-BUG-0018, VC-SAVE-0006 |
| R3 | Duas vilas a menos de 64 blocos, cada uma com obra aberta | Esperar a fusão (`/vc log`: "merged"), salvar e reabrir | Quantas obras abertas a vila tem antes e depois; alguma sumiu? | VC-CONFLICT-0012 |
| R4 | Um aldeão carregando item (pegou no baú, ainda não pôs) | Fechar no meio da ida | O item está no inventário do aldeão, no baú ou sumiu? | CF-SAVE-06 (falso positivo esperado) |
| R5 | Mineiro na mina, em profundidade | Fechar e reabrir | A mina continua do mesmo nível; o mineiro volta pelo caminho; nenhum túnel novo começa do zero | VC-SAVE-0006, `MineSave` |
| R6 | Vila funcionando | Fechar, **matar um aldeão com `/kill` num chunk descarregado** (ou ir longe e voltar), reabrir | O trabalhador some do registro ou fica "fantasma"? A vaga do ofício volta? | CF-SAVE-08, `PhantomWorkerLog` |
| R7 | Vila funcionando com o JAR atual | Abrir o **mesmo mundo** com um JAR mais velho (ex.: 0.4.150) e depois de novo com o atual | O mundo abre sem erro; colônias, obras e minas continuam; `/vc log` sem `WARN` de leitura | VC-SAVE-0004 |
| R8 | Pastor conduzindo animal para o curral | Fechar no meio da condução | O animal fica preso ao poste ou solto? O pastor recomeça a ronda? | `PenTether` |

## O que mandar de volta

O `latest.log` da sessão e as notas `VC_BIOME_NOTE`. Com eles, a próxima sessão roda `python scripts/game_report.py`
e cruza com a tabela acima.
