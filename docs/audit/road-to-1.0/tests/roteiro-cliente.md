# Roteiro: cliente e servidor dedicado (fase 11)

## Já medido (sem o autor)

[FATO] O servidor dedicado com o mod sobe e roda. A simulação de bioma usa o servidor de desenvolvimento dedicado
(`runBiomeSim`, sem jogador). Nas duas rodadas de 2026-12-02, planície e deserto, ele subiu em 5,8 s e 6,7 s e rodou 2
dias de jogo cada, **sem nenhuma exceção Java no log**. Os únicos `ERROR` são linhas de telemetria do próprio mod
(`VC_ACTIVITY ... outcome=ERROR reason=WORK_STALLED`) e dois avisos `VC_SUPPLY_ERROR`
(`run/biome-sim/reports/*/latest.log`).

O que **não dá para automatizar aqui** é um cliente entrando no servidor. Isso exige o jogo aberto com uma conta.

## Para o autor

Use um mundo de teste. O servidor dedicado pode ser o do TLauncher ou o
`run/biome-sim`, aberto pelo `biome_sim.py` com o jogador conectando em `localhost`.

| # | Cliente | Servidor | O que conferir | Descoberta |
|---|---|---|---|---|
| C1 | Fabric **com** o Village Colony | dedicado com o mod | entra sem erro; as bancadas e a tocha da colônia aparecem com textura; os overlays (`/vc`, mapa de ruas) aparecem | VC-COMPAT-0003 |
| C2 | **Vanilla** (sem Fabric) | dedicado com o mod | entra ou é recusado? Se entra, como aparecem as bancadas (bloco desconhecido)? O jogo fecha ao chegar perto da vila? | VC-COMPAT-0003 |
| C3 | Fabric **sem** o Village Colony | dedicado com o mod | a Fabric API recusa com mensagem clara (sincronização de registro)? | VC-COMPAT-0003 |
| C4 | Fabric com o mod, **jogador sem permissão de operador** | dedicado | `/vc salvar`, `/vc blocos`, `/vc log` funcionam? Cada `/vc salvar` grava um arquivo no disco do servidor? `/vc grafo modo` e `/vc mae` são recusados? | VC-SEC-0001, 0002 |
| C5 | Dois jogadores perto da mesma vila | dedicado | a vila funciona igual; o overlay de um não aparece para o outro | VC-COMPAT-0003 |
| C6 | Modpack do autor (89 mods: Sodium, Iris, Litematica, Xaero…) | integrado | a vila anda e constrói como sem os outros mods; nenhuma mensagem de mixin no log (`Mixin apply failed`, `InvalidInjectionException`) | VC-COMPAT-* |

Mande de volta o `latest.log` do servidor e o do cliente, e uma nota com `/vc bioma nota <texto>` para cada linha.
