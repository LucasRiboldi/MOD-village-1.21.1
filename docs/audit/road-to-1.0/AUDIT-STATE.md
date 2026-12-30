# AUDIT-STATE — Operação Road to 1.0

> Continuidade atualizada em 2026-12-30. Avaliação formal dos 35 critérios registrada na 0.4.287.

## Continuidade na 0.4.352

- Sentinela `fast` `20261230T115252Z`: 2.482 unitários, 7 testes de propriedades e 1.947 GameTests, sem falha.
- Mutação do núcleo: 85,71%, medida na 0.4.351. O `core/` não mudou na 0.4.352. O critério T3 pede 86%.
- Último jogo: 0.4.347 na taiga, nota 66. As versões 0.4.348 a 0.4.352 têm testes, sem jogo.
- Os 35 critérios não foram reavaliados depois da 0.4.287. A contagem abaixo é daquela versão.
- Provas e notas no [índice de continuidade](../../testing/continuidade-0.4.343.md).

## Continuidade na 0.4.343

- Sentinela `fast` `20261227T045246Z`: 2.461 unitários, 7 testes de propriedades e 1.901 GameTests, sem falha.
- Mutação do núcleo: 85,66%, medida na 0.4.342. O `core/` não mudou na 0.4.343. O critério T3 pede 86%.
- Jogo da versão: taiga e deserto, notas 61 e 59.
- Provas e notas no [índice da 0.4.343](../../testing/continuidade-0.4.343.md).

## Continuidade na 0.4.293

- Sentinela local registrado com 1.613 GameTests, 2.232 unitários e 5 testes de propriedades. Mudanças e rodadas constam no [índice de continuidade](../../testing/continuidade-0.4.293.md).
- O último jogo comparável foi na [0.4.289, na Savana e na Taiga](../../testing/relatorios/levantamento-profissoes-20261221-04289.md). Cinco ofícios superaram 40% de perda com demanda em pelo menos um bioma. O teste em jogo da 0.4.293 está aberto.
- A contagem e a cobertura abaixo pertencem à avaliação da 0.4.287.

## Prontidão da 0.4.287

| Indicador | Valor |
|---|---|
| Candidata analisada | 0.4.287, commit `c6738e5b` |
| [Critérios da 1.0](15-RELEASE-CRITERIA.md) | 2 cumpridos, 12 parciais, 9 em aberto e 12 a confirmar (35 ao todo) |
| Testes existentes | Sentinela `fast` `20261220T211705Z` com a 0.4.287 antes do commit. Unidades, propriedades e 1.593 GameTests aprovados. |
| Cobertura de salvamento nos GameTests | 724 de 1.204 linhas (60,1%). Meta de 75%. |
| Próximo marco | [Beta 0.5.0](15-RELEASE-CRITERIA.md#o-que-bloqueia-a-beta-050). O registro formal de 20-12 usou a evidência da 0.4.286. |

## Linha de base da auditoria de 2026-12-02

| Indicador | Valor |
|---|---|
| Fase na linha de base | **Auditoria concluída** (fases 0 a 17). As escolhas iniciais foram registradas em 12-02. |
| Commit analisado | `5c807933` (`origin/main`, 0.4.155) |
| Branch | `docs/road-to-1.0`, local, sem push |
| Fases concluídas | 0 a 17 (18 de 18) = 100% da auditoria de leitura e medição local |
| Arquivos inventariados | 2.711 de 2.711 (100%) |
| Fichas de subsistema | 20 em `modules/` (12 subsistemas + 7 profissões + Zelador dentro de terreno) |
| Tipos de produção revisados por faixa | ≈ 300 de 753 (≈ 40%, estimado pelas fichas) |
| Regras identificadas / rastreadas | 391 / 391: validada 302 (34 com ressalva), substituída 26, sem validação 20, parcial 17, obsoleta 9, contraditória 8, sem evidência 7, duplicada 1, ambígua 1 |
| Descobertas | 108 abertas após a revisão independente: 90 confirmadas, 18 hipóteses, 15 aguardam o autor; **S2: 7**, S3: 69, S4: 32; S0/S1: 0; 11 grupos de causa comum |
| Falsos positivos | 5 no 08 (2 da revisão independente: VC-CONFLICT-0011, VC-BUG-0016), mais 3 explicados e 19 da fase 6 |
| Testes executados | Sentinela `full` `20261202T021923Z`: tudo PASS (1.308 GameTests, auditoria, PIT 85% no limite); KF-012 isolado 0/20; 77% das baterias inteiras históricas limpas |
| S2 identificadas na 0.4.155 | 7 (VC-BUG-0009, 0018, 0019; VC-CONFLICT-0012, 0018; VC-FEATURE-0007; VC-PERF-0004) |
| Decisões do autor | DEC-101 a DEC-111 tomadas em 12-02, mais DEC-103a e DEC-104a ([20](20-DECISION-REGISTER.md) § Escolhas do autor). DEC-006 (roadmap) aprovada em 12-10. Pendente: DEC-004 (skills) |

O [relatório final](21-FINAL-REPORT.md) preserva a análise feita sobre a 0.4.155. A tabela acima registra a evidência
disponível para a 0.4.287 e exige nova triagem de gravidade para fechar Q1.

## Próximo passo

1. Jogar a 0.4.352 em mundo novo e dar a nota. O autor começa um mundo a cada versão.
2. Fechar os bloqueios de obra, curral, trabalho e registro em F0–F1b, uma causa por ciclo no fluxo do `CLAUDE.md` §0.2.2.
3. Rodar os roteiros de salvamento, desempenho e cliente para os marcos seguintes.
