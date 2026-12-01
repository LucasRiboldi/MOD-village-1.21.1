# 01 — Baseline

**Fase 0 da Operação Road to 1.0.** Data: 2026-12-01, horário de Brasília.
Ambiente: Windows 11 Pro 10.0.26300, host local do autor, Git Bash e PowerShell.

## Repositório

| Item | Valor |
|---|---|
| Branch da auditoria | `docs/road-to-1.0`, criada de `origin/main` |
| Commit analisado | `5c8079331d927ceede36157553aee29481bd9671` (merge do PR #117) |
| Versão do mod | `0.4.155` (`gradle.properties`); tag `v0.4.155-alpha`, publicada |
| Branches | 111 locais e 109 remotas |
| Branches locais fora da `main` | 14, entre elas `wip/k7-casa-do-lenhador`, `docs/plano-vila-agua` (PR #113 aberto) e `codex/*` antigas |
| Tags | 24; as últimas são `v0.4.155-alpha`, `v0.4.122-alpha` e `v0.4.118-alpha` |
| PRs abertos | 1 (#113, `docs/plano-vila-agua`) |
| Arquivos não rastreados | `.serena/` e `reports/`, que não foram tocados |
| CI | o último verde na `main` foi em 2026-11-27; a rodada de 2026-12-01 16:27 na `main` ainda estava em andamento na consulta |

## Ferramentas

| Ferramenta | Versão |
|---|---|
| Java | 21.0.12 LTS (`JAVA_TOOL_OPTIONS=-Djava.net.preferIPv6Addresses=true`) |
| Gradle (wrapper) | 9.6.1 |
| Fabric Loom | 1.17.18 |
| Minecraft / Yarn / Loader / Fabric API | 1.21.1 / `1.21.1+build.3` / 0.19.3 / `0.116.15+1.21.1` |
| Mod Menu | 11.0.5 (`modCompileOnly`) |
| JUnit / jqwik / ArchUnit | 5.12.2 / 1.9.3 / 1.5.1 |
| Error Prone + NullAway / JSpecify | plugin 5.1.1 + NullAway 0.14.2 / 1.0.0 |
| PMD | 7.28.0 |
| PIT | plugin `info.solidsoft.pitest` 1.19.0 |
| JaCoCo | plugin do Gradle |
| Python | 3.13.17 |
| graphify | instalado; grafo em `graphify-out/` de 2026-11-24, defasado em relação ao commit analisado |

Todas as versões de dependência no `gradle.properties` são fixas: não há `latest`, `+` nem SNAPSHOT. [FATO]

## Estado dos testes, medido nesta sessão

Execução oficial: `python scripts/test_lab.py fast`, com o Minecraft fechado.
Rodada `reports/test-runs/20261201T165745Z`, commit `5c807933`.

| Suite | Resultado | Duração |
|---|---|---:|
| `unit` | PASS | 101,1 s |
| `property` | PASS | 50,5 s |
| `gametest` | **FAIL**: 1.307 de 1.308 | 255,8 s |

A falha foi `PenAccessGameTest.animalsWalkInThroughEachOfTheFourGates`: "a vaca não entrou andando pelo portão".
O STATE já registra esse teste como instável (KF-012, 12%). Nos 218 relatórios locais em `reports/test-runs/` ele
falhou 15 vezes, cerca de 7%. [FATO] **A falha não é regressão desta sessão**, porque nenhum código mudou. A suíte, porém,
**não é verde de forma confiável**. Registro: VC-TEST-0001.

O perfil `fast` não roda PIT nem o relatório de cobertura por pacote. O último PIT registrado está no STATE: 85%,
PR #115. PIT e JaCoCo ficam para a fase 8.

## Métricas disponíveis

Ver [02-PROJECT-INVENTORY](02-PROJECT-INVENTORY.md): 2.711 arquivos versionados; produção com 784 arquivos, 753 tipos,
127.155 linhas (72.198 de código), 42 pacotes e 12 mixins; 391 regras numeradas.

## Limitações da baseline

- O CI remoto foi só consultado (`gh run list`). Nenhum log de CI foi lido.
- `build/libs/` guarda cerca de 250 JARs locais. O JAR instalado no TLauncher não foi conferido, porque esta operação não
  gera nem instala versão.
- O `./gradlew.bat tasks --all` não foi rodado. As tarefas usadas são as que o `test_lab.py` já chama.
