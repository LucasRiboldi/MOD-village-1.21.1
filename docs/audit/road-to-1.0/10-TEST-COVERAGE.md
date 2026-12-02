# 10 — Testes, cobertura e Sentinela

**Fase 8 da Operação Road to 1.0.** Data: 2026-12-02. Escolha do autor: 🅲. Código de produção igual ao de `5c807933`.

## Rodada medida nesta fase

`python scripts/test_lab.py full`, com o Minecraft fechado. Rodada `reports/test-runs/20261202T021923Z`
(HEAD `47cffa99`, que só difere de `5c807933` em `docs/` e `scripts/audit/`).

| Suite | Resultado | Duração |
|---|---|---:|
| `unit` | PASS | 82,7 s |
| `property` (jqwik) | PASS | 3,4 s |
| `gametest` | PASS, 1.308 de 1.308 | 243,7 s |
| `gametest-audit` | PASS | 94,6 s |
| `mutation` (PIT, `core.*`) | PASS: **85%** (4.046 de 4.778 mutantes mortos; força de teste 87%; 133 sem cobertura) | 828,5 s |

[FATO] É a **primeira rodada `full` completa registrada localmente**. Antes dela, a auditoria e o PIT só tinham rodado
no CI ([tests/infraestrutura-e-instabilidade.md](tests/infraestrutura-e-instabilidade.md)).

**O PIT passa no limite exato.** Pela conta, 4.046 / 4.778 = 84,68%, e o PIT arredonda para 85, que é o limiar.
O CI já reprovou com 84 e com 83 (rodadas `45945574125` e `45942000952`). [INFERÊNCIA] Qualquer acréscimo de código no
`core` sem teste forte derruba o CI (VC-TEST-0007).

Classes com mais mutantes sobreviventes: `GradePlan` 55, `VillageBlend` 41, `RoadLines` 39, `CityStreets` 27,
`RoadRouting` 24, `VillageSurface` 22, `VillageBounds` 18, `RoadThinning` 18. Ficam todas em `core.construction.model`,
no terreno e nas ruas.

## Cobertura (JaCoCo da bateria de GameTest, rodada `full`)

Total: **81,3% das linhas e 68,7% dos ramos**.

| Pacote | Linhas | Ramos | Leitura |
|---|---:|---:|---|
| `client`, `client/modmenu`, `client/network`, `client/mixin` | 0% | 0% | esperado: a bateria roda no servidor; **o lado do cliente não tem teste algum** |
| `fabric/mixin` | 0% | 0% | o JaCoCo não conta o código do mixin, que é costurado na classe do Minecraft; a cobertura real é indireta (VC-TEST-0002) |
| `fabric/network` | 45,6% | 20,0% | |
| `fabric/command` | 53,1% | 25,7% | |
| `fabric/overlay` | 54,1% | 35,6% | |
| **`data/save`** | **58,6%** | **36,9%** | o save é o ponto mais fraco da bateria de jogo; os testes unitários do save não entram nesta conta |
| `fabric/event` | 73,7% | 55,3% | o ciclo da colônia |
| `fabric/work` | 82,5% | 68,7% | 18.930 linhas |
| `fabric/integration` | 85,8% | 73,7% | |
| `core/*` | 73–97% | 30–85% | |

## Qualidade dos testes

Detalhe em [tests/qualidade-assercoes.md](tests/qualidade-assercoes.md). Foram cerca de 63 testes lidos nos 15 pontos
quentes do 09.

- **Cerca de 40 estão bons.** Por exemplo, os de `StrandedEscape`, `WaitingWork`, `MineFluid` e `BiomeConstructionSupply`.
- **9 têm asserção fraca:** testam só `> 0` ou `< 32` em vez do valor exato.
- **5 podem passar sem executar o cenário.** Exemplos: `MineLooseGameTest.java:53` também passa quando a mina não
  devolve alvo; `FarmerGameTest.java:597` e `ShepherdGameTest.java:202` não distinguem "respeitou a regra" de "nunca
  agiria".
- **5 dependem de ordem ou ambiente.** Exemplo: `ColonyDetectionGameTest.java:71` usa `runCycleNow`, que pode adotar a
  arena vizinha.
- **6 classes têm ramos sem teste.** Entre eles os ramos de `ShepherdHerding.step` (curral não fechado, `losesPatience`,
  `WALK_LIMIT` na fase EXIT). `ShepherdWork` e `BuilderWork` não têm teste unitário.
- **Registro limpo:** nenhum teste com `@Disabled`, `@Ignore` ou `assume*`, nenhum `required = false`, e as 337 classes
  de GameTest estão todas no `fabric.mod.json`.

## Instabilidade

Detalhe em [tests/infraestrutura-e-instabilidade.md](tests/infraestrutura-e-instabilidade.md). A base são 218
relatórios locais.

- **Só 77% das baterias inteiras saem limpas** (116 de 151). Quase todas as falhas são de **pastor, curral e animal**.
- Os mais instáveis em bateria inteira são `ShepherdRoundGameTest...StrayHeCannotReach` (7,2%, fora da tabela de
  instáveis do `STATE.md`), KF-012 `PenAccessGameTest...FourGates` (4,0%), KF-015 (3,6%) e
  `ShepherdRoundGameTest...InsideAKnownPen` (3,6%).
- O KF-011 (`GroundPickup`), que o `STATE.md` dá como 23%, caiu para 0,7%.
- **KF-012 isolado:** 20 rodadas só da classe, **0 falhas**. Isso combina com interferência da bateria, mas ainda não prova: 20 rodadas limpas a 4% têm cerca de 44% de chance só por sorte. Detalhe em [tests/kf012-isolado.md](tests/kf012-isolado.md).

## CI e Sentinela

| Verificação | CI | Sentinela |
|---|---|---|
| `build`: Error Prone, NullAway, PMD, ArchUnit | sim | **não** |
| `python -m unittest` | sim | **não** |
| `git diff --check` (espaço em branco) | sim | **não** |
| `test`, `propertyTest`, `runGametest` | sim | sim |
| auditoria de GameTest e PIT | em PR, `main` e disparo manual | só no `full` |
| simulação de biomas (`longo`) | não | sim |

Nas 40 últimas rodadas do CI: **23 falhas**. As causas lidas:

- **4 por espaço em branco** em relatórios de jogo e no `Development-Log`;
- **3 pelo PIT abaixo de 85**;
- 1 pelo `GameTestRegistryTest`;
- **5 por GameTest**, sem o nome do teste identificado no log.

[INFERÊNCIA] Metade das quedas do CI vem de coisas que a Sentinela não confere (espaço em branco, limiar do PIT).
Um verde local não garante um verde no CI (VC-TEST-0005).

## Testes que faltam

Detalhe em [tests/testes-que-faltam.md](tests/testes-que-faltam.md): **38 especificações**, cobrindo as 12 descobertas
S2 e 26 S3. São 25 GameTests e 11 unitários; 15 de custo baixo e 21 médios. Oito são **testes de caracterização**:
congelam uma decisão do autor e mudam de lado se ele decidir diferente.

Os seis mais baratos e de maior valor:

1. VC-CONFLICT-0012, fusão com duas obras abertas (unitário; `ColonyMergeTest:139` só cobre uma).
2. VC-BUG-0021, `reserveOne` só tenta a primeira tarefa (unitário).
3. VC-BUG-0004, ordem das capacidades (unitário).
4. VC-SAVE-0004, `saveVersion` regravado como 1 (unitário).
5. VC-BUG-0007, o construtor teleporta o jogador (GameTest; `BuilderShoveGameTest` só usa aldeão).
6. VC-BUG-0016, areia e cacto sem teto (GameTest, no molde de `ClayOnRequestGameTest:69`).
