# 15 — Critérios de lançamento da 1.0

**Fase 17 da Operação Road to 1.0.** Data: 2026-12-02. Cada critério é **verificável**: diz o comando, o teste ou a
observação que o prova. A coluna "Hoje" mostra a medida desta auditoria. Nenhum critério está aprovado sem evidência.
Os limiares são propostas, sujeitas ao autor. As metas que já existem no projeto não foram reduzidas (PIT 85% no `core`).
Revisado em 12-02 com as decisões do autor ([20](20-DECISION-REGISTER.md) § Escolhas do autor): G1, G4, G5, P3 e R3
mudaram; G6 e C5 são novos.

## Qualidade

| # | Critério | Como verificar | Hoje |
|---|---|---|---|
| Q1 | Zero descobertas S0 e S1 abertas | `08-FINDINGS.md`, contagem | ✅ 0 |
| Q2 | Zero S2 abertas, ou cada uma aceita por escrito pelo autor | 08 e 20 | ❌ 7 abertas |
| Q3 | As 11 decisões de produto tomadas e registradas | 20 § Escolhas do autor | ✅ 11 de 11 em 12-02 (mais DEC-103a e DEC-104a) |
| Q4 | Nenhuma regra `contraditoria` ou `obsoleta` no `RULES.md` | `python -I scripts/audit/rules_matrix.py` depois de reclassificar | ❌ 8 e 9 |
| Q5 | Dívida restante declarada (WON'T do 14) | 14 §2 | ✅ declarada |

## Testes

| # | Critério | Como verificar | Hoje |
|---|---|---|---|
| T1 | Sentinela `full` verde no commit da candidata, e CI verde no mesmo SHA | `python scripts/test_lab.py full`; `gh run list --commit <sha>` | ✅ `full` verde em `47cffa99`; ❌ o CI do commit publicado falhou |
| T2 | 10 baterias inteiras seguidas sem falha, ou instáveis em quarentena declarada com causa | `test_lab.py fast --repeat 10` | ❌ 77% limpas no histórico |
| T3 | PIT do `core` ≥ 85% com folga de 1 ponto (≥ 86%) | perfil `full`, `mutations.xml` | ❌ 84,68% |
| T4 | Cobertura de jogo de `data/save` ≥ 75% das linhas | JaCoCo da bateria | ❌ 58,6% |
| T5 | Teste de regressão para cada S2 corrigida, que falhava antes | 10 §Testes que faltam; commit da correção | — |
| T6 | As 6 sondas de save passando como testes da bateria | `bash scripts/audit/check-save-integrity.sh` | ❌ 3 de 6 falham (de propósito) |

## Jogo

| # | Critério | Como verificar | Hoje |
|---|---|---|---|
| G1 | Regra 51 recalculada (DEC-103): ócio + bloqueio + falhas ≤ 15% em todo ofício, sem contar o "sem demanda" (DEC-103a), que aparece em indicador próprio; trabalho efetivo ≥ 70%, deslocamento profissional ≤ 15% e atividade de outro ofício 0% como metas iniciais calibráveis; em 3 biomas, em 2 playtests seguidos da candidata | `python scripts/time_ledger.py` com os estados novos | ❌ 1 de 9 ofícios (régua velha; medir de novo na F1a) |
| G2 | Construção autônoma: nenhuma obra parada mais de 2 dias de jogo; nenhum lote recusado mais de 3 vezes | `game_report.py`, `action_report.py` | ❌ sem prazo no código |
| G3 | Crescimento: a colônia termina pelo menos 5 obras em 5 dias de jogo, em cada bioma suportado | `biome_sim.py --all --days 5` | 2 obras em 2 dias (planície e deserto) |
| G4 | Nenhum aldeão encalhado mais de 5 minutos; nenhuma morte por afogamento em resgate; 0 teletransporte ou empurrão sem registro; 0 teletransporte só por distância; 100% dos resgates com diagnóstico (DEC-104, DEC-104a) | `game_report.py` e o registro de resgates | ❌ 1 construtor afogado no jogo da 0.4.155; só a cama registra |
| G5 | Blocos, baús e aldeões do jogador preservados: baú só entra marcado (DEC-106); aldeão com nome, troca destravada ou no cercado do jogador não é adotado (DEC-107); tronco sem copa nunca cortado (DEC-109) | roteiro de jogo, `block_report.py`, GameTests | ❌ baú nomeado adotado |
| G6 | Geração assistida rastreada (DEC-102): 100% dos itens gerados com registro persistente, nenhum acima da demanda, nenhum pedido repetido | registro da geração assistida; GameTest | ❌ não há registro |

## Persistência

| # | Critério | Como verificar | Hoje |
|---|---|---|---|
| P1 | Roteiro de save R1–R7 jogado sem perda nem duplicação | [tests/roteiro-save.md](tests/roteiro-save.md) | — pendente com o autor |
| P2 | Save de uma versão publicada anterior abre sem aviso | fixture `.dat` em teste | ❌ não existe teste |
| P3 | Nenhum estado gravado sem versão de esquema, inclusive os registros novos da DEC-102 e da DEC-104 | `UnversionedStatesProbe` | ❌ 5 estados |

## Desempenho

| # | Critério | Como verificar | Hoje |
|---|---|---|---|
| D1 | Ciclo longo p95 ≤ 50 ms e máximo ≤ 100 ms, com 1 colônia de cerca de 20 aldeões, numa sessão de 4 horas | `cost_ledger.py` | ❌ 151 / 207 ms |
| D2 | Parte do mod ≤ 10% da thread do servidor | JFR (`jfr_hotspots.py`) ou Spark | ❌ 12% a 16% |
| D3 | Nenhum aviso "Can't keep up" atribuído ao mod numa sessão de 4 horas | Spark do autor | — pendente |
| D4 | Sem crescimento de memória: heap estável em 24 horas de simulação | `biome_sim.py` com JFR, sessão longa | — não medido (meta inicial do pedido) |

## Compatibilidade

| # | Critério | Como verificar | Hoje |
|---|---|---|---|
| C1 | Cliente com o mod, servidor integrado e dedicado | roteiro C1, C4, C5 | — pendente com o autor |
| C2 | Cliente sem o mod recusado com mensagem clara | roteiro C2, C3 | — pendente |
| C3 | `fabric.mod.json` com Minecraft 1.21.1 exato e o Loader testado | ler o arquivo | ❌ `~1.21.1`, `>=0.16.0` |
| C4 | Limitações documentadas (mods não testados) | README | ❌ |
| C5 | Subcomandos `/vc` `salvar`, `blocos`, `log`, `bioma` e `dados` exigem nível 2 sempre (DEC-110) | GameTest de permissão | ❌ livres |

## Publicação

| # | Critério | Como verificar | Hoje |
|---|---|---|---|
| R1 | README de jogador, manual de instalação e de uso, em inglês e português | leitura | ❌ |
| R2 | CHANGELOG da 1.0 e lista de problemas conhecidos | leitura | ❌ |
| R3 | Declaração de uso de IA; `NOTICE` com a procedência de toda textura, ícone e estrutura; `small_house.nbt` fora do JAR (DEC-111) | leitura; listar o JAR | ❌ |
| R4 | Release publicada só pelo `release.yml`, com o JAR do CI do mesmo SHA e `.sha256` anexado | `gh release view` | ❌ |
| R5 | JAR final instalado num `.minecraft` limpo e jogado 30 minutos sem erro | roteiro do autor | — |
| R6 | Aprovação final do autor | registro em 20 | — |
