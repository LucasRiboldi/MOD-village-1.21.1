# Continuidade da 0.4.293

> Histórico. O índice vivo é o da [0.4.343](continuidade-0.4.343.md).

Comece pelo [HANDOFF](../../HANDOFF.md). Este índice liga cada etapa aos seus registros.
O [changelog](../../CHANGELOG.md) descreve cada versão. O [diário de desenvolvimento](../archive/technical/Development-Log.md) reúne a reprodução, os testes e as decisões.

## Histórico e provas

| Versão | Trabalho registrado | Evidência |
| --- | --- | --- |
| 0.4.280–0.4.286 | Resgate e perda de cama, prazos e caminhos da mina, rua impossível, árvore bloqueada, guarda de travamento, estoque e coleta, portão do curral | [Plano](../technical/Plano-0.4.280-opcao-C.md), [GameTests por regra](regras-e-testes.md) e [jogo da 0.4.286](relatorios/jogo-20261220-1608-04286-auditoria.md) |
| 0.4.287 | Mineiro e pedreiro refazem o caminho e conservam a reserva da cama válida | [Reprodução e correção](relatorios/jogo-20261220-1608-04286-camas.md), Sentinela `20261220T211705Z` com 1.593 GameTests. Commit original `c6738e5b`, reaplicado em `17fac94b`. |
| 0.4.288 | Água e lava ficam fora do interior registrado. Saída pela escada antiga após mudar a boca | [ADR-089](../decisions/ADR-089-seguranca-na-troca-da-mina.md) e GameTests da mina no [HANDOFF](../../HANDOFF.md) |
| 0.4.289 | Diário por save e melhorias nas nove profissões | 1.604 GameTests na rodada `20261221T045636Z`. [Auditoria em jogo](relatorios/jogo-20261221-2011-04289-savana-taiga-auditoria.md) |
| 0.4.290 | Histórico complementar do terreno, irrigação, expansão da roça, adubação e retomada da mina | [ADR-090](../decisions/ADR-090-historico-e-simulacao-da-superficie.md) e 1.610 GameTests na rodada `20261222T012134Z` |
| 0.4.291 | Construtor adia a peça sem acesso e coloca outra na mesma obra | `BuilderRefusedSpotGameTest` e 1.611 GameTests na rodada `20261222T020846Z` |
| 0.4.292 | Lenhador mantém o pedido e troca de árvore quando perde a passagem | `LumberjackDetoursGameTest` e 1.612 GameTests na rodada `20261222T023705Z` |
| 0.4.293 | Pastor deixa uma ovelha em espera, tosquia outra e entrega a lã | `ShepherdGameTest` e 1.613 GameTests na rodada `20261222T112934Z`. A rodada `20261222T112354Z` aprovou 2.232 unitários e 5 testes de propriedades. |

A [cobertura do Sentinela](sentinela-local-coverage.md) detalha as suítes. O SHA-256 do JAR local instalado está no [HANDOFF](../../HANDOFF.md). A publicação do GitHub registra o SHA-256 do seu próprio JAR e o CI do commit publicado.

## Dados para comparar

- **0.4.287, cinco saves.** Quatro tiveram colônia ativa. Foram registrados 98.375 eventos de diário e 123 janelas. O quinto, no Prado, ficou sem amostra de trabalho. [Tabela por ofício, bioma e arquivos da extração](relatorios/jogo-20261220-1945-04287-cinco-saves.md)
- **0.4.289, Savana e Taiga.** Foram 87 e 17 janelas de expediente e 55.556 e 15.095 registros de diário, respectivamente. Houve 3.335 registros sem aldeão identificado. Preserve esse limite ao comparar por trabalhador. [Trabalho, caminhada, perda, entregas e causas dos nove ofícios](relatorios/levantamento-profissoes-20261221-04289.md)
- **Beta 0.5.0.** A meta atual é até 40% de perda com demanda em cada ofício, em dois biomas, por dois playtests seguidos. Na 0.4.289, Construtor, Lenhador e Pastor passaram de 40% nos dois. Mineiro e Fundidor passaram na Taiga. A última avaliação formal dos [35 critérios da 1.0](../audit/road-to-1.0/15-RELEASE-CRITERIA.md) foi na 0.4.287.

## Próximo playtest

1. Abra os mesmos saves da Savana e da Taiga na 0.4.293. Anote a versão, o bioma e o intervalo da sessão. Siga a lista do [TODO](../../TODO.md).
2. Em uma vila ativa, use `/vc terreno_historico ligar` com permissão de operador. Depois do nivelamento, use `/vc terreno_historico medir`. Compare as entradas, os caminhos de ida e volta, as áreas líquidas, as colunas sem amostra e os desníveis de dois blocos ou mais. O resultado se refere à superfície medida. [Comandos, quadro e simulação visual](../../README.md#histórico-do-terreno-por-save)
3. Acompanhe Construtor, Lenhador e Pastor. Confira se o mesmo aldeão conserva o pedido, deixa o alvo bloqueado em espera e entrega em outro alvo. Registre também o material que ainda falta, as devoluções e o tempo perdido com demanda.
4. Use `/vc salvar` e preserve o diário em `<save>/villagecolony/actions/`, as janelas `VC_TIME v2`, o log e as notas da sessão. Gere a extração local com `scripts/profession_audit.py`. Versione um relatório resumido por rodada. Os arquivos de extração ficam em `reports/playtests/`. [Roteiro de coleta e comandos](prompt-auditoria-pos-playtest.md#histórico-por-aldeão-e-ofício)
5. Em jogo posterior, confira no Deserto a volta à cama, a escada antiga e o fluxo de água e lava. Preserve o limite aprovado da mina. Use os eventos e o cenário visível, sem consultar as medições do grafo da mina.
