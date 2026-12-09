# F1a Medir certo Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Separar estados do expediente e gerar indicadores DEC-103/103a em `VC_TIME`, `time_ledger.py` e `game_report.py`.

**Architecture:** `WorkTime` continua sendo a fonte única de amostragem. A enumeração de estados será ampliada no mesmo componente, com linha `VC_TIME version=2`; o relatório Python consumirá a versão nova e manterá leitura explícita da versão antiga para logs históricos. Nenhum comportamento de ofício será alterado nesta fase.

**Tech Stack:** Java 21, Fabric/Minecraft 1.21.1, JUnit Jupiter, Fabric GameTests, Python 3.

**Spec:** `docs/superpowers/specs/2026-12-04-medir-certo-design.md`

## Global Constraints

- Mod Fabric para Minecraft 1.21.1 e Java 21.
- `core/` não importa Minecraft, Fabric ou `data/`.
- Não usar `@Overwrite` nem criar Mixin.
- Especialização profissional permanece ativa; não criar ajuda entre ofícios.
- Teste novo deve falhar antes da implementação.
- Alterações em `fabric/` exigem GameTest proporcional.
- Playtest do autor continua necessário; testes verdes não provam linha de base em jogo real.

## Review Focus

- Estado `NO_DEMAND` não entra na Regra 51, mas aparece nos indicadores; teste em `WorkTimeTest` e `time_ledger`.
- Falhas de navegação e comportamento não podem ser inferidas apenas por distância; teste de classificação explícita.
- Linha antiga `VC_TIME version=1` deve continuar legível sem misturar estados; fixture Python.
- Percentuais arredondados não podem perder total nem gerar divisão por zero; testes de ledger.
- `game_report.py` deve reutilizar a mesma régua de `time_ledger.py`; teste de achado/veredito.

### Task 1: Fixar contrato Java dos estados

**Files:**
- Modify: `src/main/java/com/villagecolony/fabric/work/WorkTime.java`
- Test: `src/test/java/com/villagecolony/fabric/work/WorkTimeTest.java`

**Interfaces:**
- Produces `WorkTime.State` com `WORK`, `PROFESSIONAL_TRAVEL`, `LOGISTICS_TRAVEL`, `PRODUCTIVE_BLOCKED`, `IDLE`, `NAVIGATION_FAILURE`, `BEHAVIOR_FAILURE`, `NO_DEMAND`.
- Produces `WorkTime.classify(...)` ou contrato equivalente que receba sinais explícitos para distinguir falha de navegação, falha de comportamento e sem demanda.
- Preserves `badgeFor`, `lastWindowOf` e timeline.

- [ ] Escrever testes falhos para os oito estados, precedência de falha e `NO_DEMAND` fora da conta de ócio.
- [ ] Rodar `./gradlew.bat test --tests com.villagecolony.fabric.work.WorkTimeTest` e confirmar falha pela ausência do contrato novo.
- [ ] Implementar enum, classificação e `idleRuleShare` com a régua DEC-103/103a.
- [ ] Atualizar `describe` para nomes canônicos e `VC_TIME version=2`.
- [ ] Rodar o teste focado e confirmar aprovação.

### Task 2: Integrar sinais existentes à amostragem

**Files:**
- Modify: `src/main/java/com/villagecolony/fabric/work/WorkTime.java`
- Modify: `src/main/java/com/villagecolony/fabric/work/VillagerTimeline.java` somente se o nome/diagnóstico novo exigir ajuste
- Test: `src/gametest/java/com/villagecolony/fabric/work/VillagerDayGameTest.java` ou novo GameTest focado em telemetria

**Interfaces:**
- Consumes: estado novo da Task 1.
- Produces: amostragem que marca somente sinais já comprovados pelo domínio; ausência de diagnóstico não vira falha.

- [ ] Localizar sinais atuais de tarefa profissional, ida ao destino, abastecimento, bloqueio, encalhe e falta de demanda.
- [ ] Adicionar GameTest que exercite ao menos trabalho, deslocamento, bloqueio e sem demanda através da API pública existente.
- [ ] Rodar o GameTest novo antes da implementação e confirmar falha.
- [ ] Integrar a classificação sem alterar seleção de tarefas ou IA Vanilla.
- [ ] Rodar o GameTest e confirmar aprovação.

### Task 3: Atualizar `time_ledger.py`

**Files:**
- Modify: `scripts/time_ledger.py`
- Test: `scripts/test_time_ledger.py` ou teste Python existente equivalente

**Interfaces:**
- Produces `collect(text_lines)` compatível com linhas v1 e v2, com estados normalizados.
- Produces `verdict(profession, pct)` usando trabalho efetivo, deslocamentos, bloqueio, ócio, falhas e sem demanda.

- [ ] Criar fixtures v1, v2, `NO_DEMAND` e janela vazia.
- [ ] Escrever testes falhos para parsing e indicadores DEC-103/103a.
- [ ] Rodar o teste Python e confirmar falha.
- [ ] Implementar parsing versionado sem esconder estado desconhecido.
- [ ] Confirmar que `NO_DEMAND` aparece no relatório e não reprova Regra 51.
- [ ] Rodar testes Python focados e confirmar aprovação.

### Task 4: Reusar a régua em `game_report.py`

**Files:**
- Modify: `scripts/game_report.py`
- Test: `scripts/test_game_report.py` ou teste Python existente equivalente

**Interfaces:**
- Consumes: `time_ledger.collect`, `time_ledger.verdict` e `time_ledger.STATES`.
- Produces: achados de tempo idênticos aos exibidos pelo ledger, incluindo indicador separado de `NO_DEMAND`.

- [ ] Escrever teste falho comparando achados de `findings()` com o veredito do ledger.
- [ ] Rodar teste e confirmar falha.
- [ ] Ajustar apenas integração e texto do relatório; não duplicar fórmula.
- [ ] Rodar teste e confirmar aprovação.

### Task 5: Verificação integrada e documentação de estado

**Files:**
- Modify: `STATE.md`
- Modify: `TODO.md` se o item #121 estiver rastreado ali
- Modify: `docs/archive/technical/Development-Log.md`

- [ ] Rodar `./gradlew.bat test`.
- [ ] Rodar `./gradlew.bat build`.
- [ ] Rodar GameTests proporcionais com `./gradlew.bat runGametest`.
- [ ] Rodar testes Python dos dois scripts.
- [ ] Revisar `git diff` e confirmar ausência de mudança em comportamento de ofício.
- [ ] Registrar que a linha de base ainda depende de playtest do autor.
- [ ] Parar para revisão antes de commit; não publicar JAR nesta etapa.
