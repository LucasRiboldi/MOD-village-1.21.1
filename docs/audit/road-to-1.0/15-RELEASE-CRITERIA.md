# 15 — Critérios de lançamento da 1.0

**Fase 17 da Operação Road to 1.0.** Critérios definidos em 2026-12-02, com o [roteiro aprovado](14-RELEASE-ROADMAP.md).
Evidência atualizada em 2026-12-20 para a **0.4.287** (`c6738e5b`). Os critérios e as metas seguem o roteiro aprovado.

**Cumprido** exige prova do critério inteiro. **Parcial** indica prova de parte dele. **Em aberto** indica uma
exigência ainda descumprida. **A confirmar** indica que faltam dados da candidata. As evidências de versões
anteriores trazem a versão ou a data.

O Sentinela `fast` `20261220T211705Z` aprovou unidades, propriedades e **1.593 GameTests** com a 0.4.287
carregada. A rodada executou as alterações locais e registrou a base `7cfd2b3c` antes do commit `c6738e5b`.
O teste da cama passou para mineiro e pedreiro. O [playtest usado nessa avaliação](../../testing/relatorios/jogo-20261220-1608-04286-auditoria.md)
é da **0.4.286**. A [reprodução e correção da cama](../../testing/relatorios/jogo-20261220-1608-04286-camas.md)
registram o que foi comprovado em GameTest.

A continuidade de 2026-12-22 conserva as classificações dos 35 critérios da 0.4.287.
O [índice da 0.4.343](../../testing/continuidade-0.4.343.md) reúne as provas posteriores e o próximo playtest.

## Qualidade

| # | Critério | Como verificar | Evidência até a 0.4.287 |
|---|---|---|---|
| Q1 | Zero descobertas S0 e S1 abertas | `08-FINDINGS.md`, contagem | **A confirmar.** A lista da 0.4.155 tinha zero nessas duas gravidades. Falta atualizar a triagem para a candidata. |
| Q2 | Zero S2 abertas, ou cada uma aceita por escrito pelo autor | 08 e 20 | **Em aberto.** A lista original tinha sete. A espera de obra sem material e a saída do pastor ainda têm caminhos de código sem encerramento garantido. Falta reclassificar os demais casos com prova. |
| Q3 | As 11 decisões de produto tomadas e registradas | 20 § Escolhas do autor | **Cumprido.** As 11 escolhas de 12-02 estão [registradas](20-DECISION-REGISTER.md#escolhas-do-autor), além de DEC-103a e DEC-104a. |
| Q4 | Nenhuma regra `contraditoria` ou `obsoleta` no `RULES.md` | `python -I scripts/audit/rules_matrix.py` depois de reclassificar | **Em aberto.** A Regra 346 foi alinhada à DEC-110 na 0.4.294 (Regra 585). Os 8 casos contraditórios e 9 obsoletos são da matriz antiga. |
| Q5 | Dívida restante declarada (WON'T do 14) | 14 §2 | **Cumprido.** A lista de itens fora da 1.0 consta na seção 2 do [roteiro aprovado](14-RELEASE-ROADMAP.md). |

## Testes

| # | Critério | Como verificar | Evidência até a 0.4.287 |
|---|---|---|---|
| T1 | Sentinela `full` verde no commit da candidata, e CI verde no mesmo SHA | `python scripts/test_lab.py full`; `gh run list --commit <sha>` | **Parcial.** O `fast` local passou com a 0.4.287 antes do commit. Falta provar `full` e CI verdes sobre o mesmo commit da candidata. |
| T2 | 10 baterias inteiras seguidas sem falha, ou instáveis em quarentena declarada com causa | `test_lab.py fast --repeat 10` | **A confirmar.** Há uma rodada completa do perfil `fast` da 0.4.287. Falta a série de dez ou a lista de testes instáveis com causa e quarentena. |
| T3 | PIT do `core` ≥ 85% com folga de 1 ponto (≥ 86%) | perfil `full`, `mutations.xml` | **A confirmar.** O último resultado desta linha de trabalho foi 85% (`20261220T173838Z`, antes do commit da 0.4.287). O `fast` não executa a mutação. |
| T4 | Cobertura de jogo de `data/save` ≥ 75% das linhas | JaCoCo da bateria | **Em aberto.** O XML de GameTests de `20261220T211705Z` cobriu **724 de 1.204 linhas (60,1%)**. |
| T5 | Teste de regressão para cada S2 corrigida, que falhava antes | 10 §Testes que faltam; commit da correção | **Parcial.** A perda da cama foi reproduzida na 0.4.286 e o teste passou na 0.4.287. O ciclo também tem testes de rua bloqueada e de travamento. Falta ligar cada S2 fechada ao seu teste antes e depois. |
| T6 | As 6 sondas de save passando como testes da bateria | `bash scripts/audit/check-save-integrity.sh` | **A confirmar.** A sonda antiga falhava em 3 de 6 casos. A bateria atual contém testes de salvamento, mas falta comprovar os seis casos na 0.4.287. |

## Jogo

| # | Critério | Como verificar | Evidência até a 0.4.287 |
|---|---|---|---|
| G1 | Regra 51 recalculada (DEC-103): ócio + bloqueio + falhas ≤ 20% em todo ofício (autor, 30-12; antes 15%), sem contar o "sem demanda" (DEC-103a), que aparece em indicador próprio; trabalho efetivo ≥ 70%, deslocamento profissional ≤ 15% e atividade de outro ofício 0% como metas iniciais calibráveis; em 3 biomas, em 2 playtests seguidos da candidata | `python scripts/time_ledger.py` com os estados novos | **Parcial.** A 0.4.286 mediu os ofícios e separou situações sem demanda. A tabela de trabalho efetivo não mede diretamente o limite G1, e o deserto teve só uma janela textual. Faltam os playtests da 0.4.287 com a métrica de aceite. |
| G2 | Construção autônoma: nenhuma obra parada mais de 2 dias de jogo; nenhum lote recusado mais de 3 vezes | `game_report.py`, `action_report.py` | **Parcial.** O pedido de material de uma obra espera no máximo dez ciclos, cinco minutos de jogo (`SupplyArrivals.LONGEST_WAIT`); vencido o prazo, o que falta surge no baú do Construtor. Só com todos os baús cheios a obra continua esperando, e a entrega é tentada a cada ciclo. A obra pedida pelo jogador espera de propósito (Regra 213). Na 0.4.353 o Construtor não perde mais a tarefa no meio da obra (Regra 814). Falta comprovar em jogo os dois dias e as três recusas de lote. |
| G3 | Crescimento: a colônia termina pelo menos 5 obras em 5 dias de jogo, em cada bioma suportado | `biome_sim.py --all --days 5` | **Parcial.** Os retratos da 0.4.286 mostram 25 obras concluídas na taiga e 19 no deserto. Falta conferir a janela de cinco dias em cada bioma suportado na candidata. |
| G4 | Nenhum aldeão encalhado mais de 5 minutos; nenhuma morte por afogamento em resgate; 0 teletransporte ou empurrão sem registro; 0 teletransporte só por distância; 100% dos resgates com diagnóstico (DEC-104, DEC-104a) | `game_report.py` e o registro de resgates | **Parcial.** Os GameTests cobrem o retorno à cama, água sob beirada e a detecção de vai e volta. Na 0.4.286, houve 7 perdas de cama, 4 com resgate imediato. Falta comprovar a cobertura dos registros e os limites em jogo. |
| G5 | Blocos, baús e aldeões do jogador preservados: baú só entra marcado (DEC-106); aldeão com nome, troca destravada ou no cercado do jogador não é adotado (DEC-107); tronco sem copa só cai quando é sobra de árvore (DEC-109 emendada, Regras 504, 553 e 594) | roteiro de jogo, `block_report.py`, GameTests | **Parcial.** A 0.4.353 cobre os baús (Regra 809: só com a placa "vila") e os aldeões (Regra 810), com GameTests de cada caso. A DEC-109 foi emendada pelas Regras 504, 553 e 594. Falta o roteiro de jogo. |
| G6 | Geração assistida rastreada (DEC-102): 100% dos itens gerados com registro persistente, nenhum acima da demanda, nenhum pedido repetido | registro da geração assistida; GameTest | **Parcial.** `supply-gaps.jsonl` guardou 6 entregas excepcionais na taiga e 16 no deserto na 0.4.286. Falta demonstrar a cobertura de todas as origens e o limite por pedido, sem repetição. |

## Persistência

| # | Critério | Como verificar | Evidência até a 0.4.287 |
|---|---|---|---|
| P1 | Roteiro de save R1–R7 jogado sem perda nem duplicação | [tests/roteiro-save.md](tests/roteiro-save.md) | **Parcial.** `SaveDuringPlayGameTest` cobre o salvamento automático. Falta jogar os sete cenários de fechar, reabrir e conferir itens e obras. |
| P2 | Save de uma versão publicada anterior abre sem aviso | fixture `.dat` em teste | **Parcial.** `SaveMigrationTest` usa dados montados pelo teste, inclusive um caso de versão futura. Falta abrir um `.dat` real de versão publicada e conferir avisos. |
| P3 | Nenhum estado gravado sem versão de esquema, inclusive os registros novos da DEC-102 e da DEC-104 | `UnversionedStatesProbe` | **Parcial.** O teste de migração verifica a versão dos dados centrais da colônia. A sonda antiga encontrou cinco outros estados sem versão. Falta repetir o inventário, incluindo os registros de geração e resgate. |

## Desempenho

| # | Critério | Como verificar | Evidência até a 0.4.287 |
|---|---|---|---|
| D1 | Ciclo longo p95 ≤ 50 ms e máximo ≤ 100 ms, com 1 colônia de cerca de 20 aldeões, numa sessão de 4 horas | `cost_ledger.py` | **A confirmar.** Os 151/207 ms vêm da auditoria antiga. Falta medir quatro horas nas condições do critério com a candidata. |
| D2 | Parte do mod ≤ 10% da thread do servidor | JFR (`jfr_hotspots.py`) ou Spark | **A confirmar.** Os 12% a 16% são da auditoria antiga. Falta medir a parte do mod no tempo de processamento do servidor atual. |
| D3 | Nenhum aviso "Can't keep up" atribuído ao mod numa sessão de 4 horas | Spark do autor | **A confirmar.** Falta o relatório de uma sessão de quatro horas para atribuir os avisos à origem correta. |
| D4 | Sem crescimento de memória: heap estável em 24 horas de simulação | `biome_sim.py` com JFR, sessão longa | **A confirmar.** Falta uma execução de 24 horas com medição de memória. |

## Compatibilidade

| # | Critério | Como verificar | Evidência até a 0.4.287 |
|---|---|---|---|
| C1 | Cliente com o mod, servidor integrado e dedicado | roteiro C1, C4, C5 | **Parcial.** O jogo da 0.4.286 prova o cliente em mundo local. A instalação da 0.4.287 foi registrada no TLauncher. Falta verificar o cliente com a nova versão em jogo local e em servidor dedicado. |
| C2 | Cliente sem o mod recusado com mensagem clara | roteiro C2, C3 | **A confirmar.** Falta a tentativa de conexão sem o mod e a mensagem vista pelo jogador. |
| C3 | `fabric.mod.json` com Minecraft 1.21.1 exato e o Loader testado | ler o arquivo | **Feito na 0.4.294.** Minecraft `1.21.1` exato e Loader `>=0.17.2`, o mais antigo jogado; `ModMetadataTest`. |
| C4 | Limitações documentadas (mods não testados) | README | **A confirmar.** Há registro de teste visual com Iris e Sodium na 0.4.268. Falta a lista pública de combinações suportadas e não testadas para a 1.0. |
| C5 | Subcomandos `/vc` `salvar`, `blocos`, `log`, `bioma` e `dados` exigem nível 2 sempre (DEC-110) | GameTest de permissão | **Feito na 0.4.294.** Regra 585; `OperatorCommandsGameTest`. |

## Publicação

| # | Critério | Como verificar | Evidência até a 0.4.287 |
|---|---|---|---|
| R1 | README de jogador, manual de instalação e de uso, em inglês e português | leitura | **Parcial.** O README atual explica instalação e uso em português. Falta o conjunto de guias de jogador nos dois idiomas. |
| R2 | CHANGELOG da 1.0 e lista de problemas conhecidos | leitura | **Parcial.** O changelog inclui a 0.4.287. Faltam a entrada da 1.0 e sua lista de problemas conhecidos. |
| R3 | Declaração de uso de IA; `NOTICE` com a procedência de toda textura, ícone e estrutura; `small_house.nbt` fora do JAR (DEC-111) | leitura; listar o JAR | **Parcial.** `small_house.nbt` saiu do JAR na 0.4.294. Falta a declaração de uso de IA e o inventário das texturas, do ícone e das estruturas. `big_house_mod.nbt`, cópia editada de uma casa do jogo, fica no JAR por decisão do autor em 26-12; o inventário diz a origem dela. |
| R4 | Release publicada só pelo `release.yml`, com o JAR do CI do mesmo SHA e `.sha256` anexado | `gh release view` | **Cumprido na 0.4.294.** O `release.yml` publicou a [v0.4.294-alpha](https://github.com/LucasRiboldi/MOD-village-1.21.1/releases/tag/v0.4.294-alpha) no commit `61172ab3`, com o JAR do CI desse commit e o `.sha256` ([execução](https://github.com/LucasRiboldi/MOD-village-1.21.1/actions/runs/51158781008)); `test_release_workflow_file.py`. Conferir de novo na 1.0. |
| R5 | JAR final instalado num `.minecraft` limpo e jogado 30 minutos sem erro | roteiro do autor | **A confirmar.** A instalação local da 0.4.287 está registrada. Falta o teste de 30 minutos com o JAR final em uma instalação limpa. |
| R6 | Aprovação final do autor | registro em 20 | **A confirmar.** O roteiro foi aprovado na DEC-006. A aprovação do lançamento depende da candidata final. |

## O que bloqueia a beta 0.5.0

O [roteiro F0–F1b](14-RELEASE-ROADMAP.md#3-roadmap) é o critério para abrir a beta. A meta de **20% em três
biomas** pertence à 1.0. Para a beta, o limite é **40% em cada ofício, em dois biomas, em dois playtests seguidos**.

1. **Medir dois jogos completos.** Repetir na 0.4.293 os saves da Savana e da Taiga usados na
   [0.4.289](../../testing/relatorios/levantamento-profissoes-20261221-04289.md). Separar a perda com trabalho
   disponível do tempo sem demanda. Cinco ofícios ultrapassaram 40% em pelo menos um bioma na 0.4.289.
   Faltam dois resultados consecutivos dentro da meta.
2. **Garantir saída para obra e curral.** A obra sem material precisa voltar a andar ou liberar a fila. Um lote
   recusado precisa ficar em espera até algo relevante mudar. O pastor precisa conseguir sair mesmo quando
   a primeira passagem falha. O teste de rua bloqueada cobre a rua. A saída do Zelador pelo portão no deserto
   serve como verificação do ciclo, além do cenário de saída do pastor.
3. **Conferir caminhos e registrar toda ajuda.** Repetir a volta à cama do mineiro e de um trabalhador da
   superfície. Comprovar que todo teletransporte de resgate tem motivo registrado e que distância sozinha não
   dispara resgate. Na taiga, seguir um pedido com cana e areia acessíveis até a coleta ou a entrega de
   emergência. A reposição do pedreiro e o vidro de areia produzida na vila apareceram na 0.4.286.
4. **Conferir o trabalho de cada ofício previsto na fase.** Confirmar que terra vai a quem consegue obtê-la,
   que a fornalha segue a decisão sobre combustível e que o lenhador corta de baixo para cima sem arrancar a copa
   nem cortar tronco sem copa. Medir também os deslocamentos longos. A forja já funciona, e desde a 0.4.294 a Regra 532
   segue a DEC-108: a fornalha da vila não gasta combustível.
5. **Fechar as pendências de preparação.** Resolver as regras conflitantes da F0 e comprovar que a rotina local
   e a do GitHub verificam o que o roteiro pede. Completar o inventário da arte e confirmar o que precisa ser
   trocado antes da beta, conforme a DEC-111. `small_house.nbt` saiu na 0.4.294.
