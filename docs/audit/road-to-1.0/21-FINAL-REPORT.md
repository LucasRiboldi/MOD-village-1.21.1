# 21 — Relatório final da Operação Road to 1.0

**Data:** 2026-12-02. **Commit analisado:** `5c807933`, a versão 0.4.155; o código de produção não mudou até o fim da
auditoria. **Branch:** `docs/road-to-1.0`, local, sem push. Nenhum código de produção, teste ou build foi alterado.
Os números abaixo vêm dos documentos citados; este relatório não acrescenta fato novo.

## 1. Resumo executivo

O Village Colony 0.4.155 é um mod grande (784 arquivos, 127 mil linhas) com uma base de engenharia sólida:

- `core` isolado do Minecraft;
- 391 regras rastreadas, 302 delas com teste da cláusula principal;
- 1.309 GameTests e uma Sentinela `full` toda verde;
- nenhum defeito crítico ou alto encontrado.

**O que separa o mod da 1.0 não é falta de código, é o centro do produto:**

- a vila ainda não trabalha sozinha: 8 de 9 ofícios violam a Regra 51;
- obras e trabalhadores entram em estados sem saída;
- o ciclo longo passa do orçamento de um tick;
- a publicação está bloqueada pela procedência dos assets.

A nota de qualidade pela mesma régua de 13-11 foi de **5,0 para 4,7** ([17](17-QUALITY-ASSESSMENT.md)). Isso é mais
efeito de medir do que de piorar.

## 2. Estado real do projeto

[01-BASELINE](01-BASELINE.md) e [02-PROJECT-INVENTORY](02-PROJECT-INVENTORY.md).

- 2.711 arquivos versionados.
- Produção dobrou desde 06-10.
- Sentinela `full` verde no código atual.
- PIT em 84,68% (limiar 85).
- `v0.4.155-alpha` publicada fora do workflow de release.

## 3. Arquitetura recuperada

[03](03-ARCHITECTURE-MAP.md), com diagramas de contexto, camadas, inicialização, tick e ciclo, estados, Brain e
persistência.

## 4. Inventário de subsistemas

[modules/](modules/README.md): 20 fichas (12 subsistemas e 7 profissões).

## 5. Mapa de dependências

[04](04-DEPENDENCY-MAP.md): `core` limpo no bytecode; um ciclo de 10 pacotes em `fabric`.

## 6. Catálogo de regras

[05](05-BUSINESS-RULES.md): 391 regras. 302 validadas (34 com ressalva), 26 substituídas, 20 sem teste, 17 parciais,
9 obsoletas, 8 contraditórias, 7 sem evidência. Nenhuma ficou sem código.

## 7. Matriz de rastreabilidade

[06](06-TRACEABILITY-MATRIX.md) e `machine-readable/rules-matrix.csv`. A matriz inversa, do comportamento para a
regra, era a opção 🅲 da fase 4 e **não foi feita**.

## 8. Matriz de conflitos

[07](07-CONFLICT-MATRIX.md): 79 blocos em 5 grupos, 22 estados com dono definido e a ordem dos 39 handlers de tick.

## 9. Bugs confirmados

[08](08-FINDINGS.md), linhas VC-BUG. Os principais:

- obra em espera nunca abandonada (0018);
- lote recusado escolhido de novo (0019);
- pastor sem prazo nem resgate (0009);
- ordem das capacidades não determinística (0004);
- item perdido com baú cheio (0005);
- terra roteada para fabricação (0024).

## 10. Hipóteses pendentes

18 descobertas em H no 08, entre elas o VC-PERF-0005 (219 avisos de atraso, causa desconhecida).

## 11. Dívida técnica

[09](09-TECHNICAL-DEBT.md):

- 194 métodos complexos;
- 870 imports sem uso;
- NullAway só no `core`;
- 386 estáticos mutáveis;
- 6 classes no limite de 500 linhas.

## 12. Pontos quentes

[09 §Pontos quentes](09-TECHNICAL-DEBT.md) e `machine-readable/hotspots.csv`. `BuilderWork` lidera o ranking. As áreas
que mais concentram mudança e complexidade são o pastor, o mineiro e o construtor. 45% dos commits de produção são
correções.

## 13. Desempenho

[11](11-PERFORMANCE.md):

- ciclo longo com p95 de 151 ms e máximo de 207 ms no jogo;
- o mod usa de 12% a 16% da thread do servidor na simulação;
- `RoadGraphRefresh` é o maior custo fora da medição do mod.

## 14. Persistência

[12](12-SAVE-INTEGRITY.md). Quatro defeitos confirmados por sonda: versão futura rebaixada, fusão que perde obra,
`resetAll` interrompido e estados sem versão. Nenhuma duplicação de item.

## 15. Compatibilidade

[13](13-COMPATIBILITY.md):

- os 17 alvos de mixin existem no 1.21.1;
- o servidor dedicado roda;
- o cliente e os outros mods não foram testados;
- o jogador usa o Loader 0.17.2, e os testes usam o 0.19.3.

## 16. Segurança

[16](16-SECURITY.md):

- nenhum segredo no git;
- release fora do workflow e JAR recompilado;
- procedência dos assets não registrada;
- comandos sem permissão e diários sem teto de disco.

## 17. Testes

[10](10-TEST-COVERAGE.md):

- cobertura de jogo de 81%, com o save em 59%;
- 5 testes que passam sem executar o cenário;
- 38 testes que faltam, especificados.

## 18. Sentinela

[10 §CI e Sentinela](10-TEST-COVERAGE.md). A Sentinela não repete o CI (falta `build`, `unittest` e o teste de espaço em
branco). A primeira rodada `full` local foi feita nesta auditoria.

## 19. Qualidade

[17](17-QUALITY-ASSESSMENT.md): **4,7 de 10** na média ponderada. Seis dimensões bloqueiam a 1.0: D2, D3, D4, D7, D8 e D12.

## 20. Cobertura real da auditoria

[19](19-AUDIT-COVERAGE.md):

- 100% dos arquivos inventariados;
- cerca de 40% dos tipos lidos por faixa;
- 391 regras classificadas;
- 37 descobertas conferidas por um revisor independente.

## 21. Limitações

- Quase tudo veio de leitura. As medidas vêm de **uma** sessão de jogo do autor, num bioma, e de simulações de vilas
  pequenas (7 a 14 aldeões).
- Não houve medida de escala (25 a 100 aldeões, várias colônias) nem teste de 24 horas.
- Nada foi testado com cliente, com outros mods ou com multijogador.
- Os três roteiros para o autor (Spark, save e cliente) ainda não foram jogados.
- A matriz inversa de regras não foi feita.
- As 71 descobertas fora da amostra da revisão independente não foram conferidas por outro revisor.

## 22. Funcionalidades essenciais

[14 §1](14-RELEASE-ROADMAP.md): nascer e organizar funcionam; **produzir e construir** são as distâncias grandes.

## 23. Funcionalidades incompletas

- a Regra 376 em parte;
- a etapa 4 da ADR-065;
- `/vc config` e pausa;
- guia do jogador;
- mensagens em inglês;
- 11 estruturas que só ficam de pé pela rede genérica de "aparecer".

## 24. Escopo recomendado da 1.0

[14 §2](14-RELEASE-ROADMAP.md): MUST, SHOULD, COULD e WON'T, mais o congelamento de funcionalidade.

## 25. Bloqueadores de lançamento

As 7 descobertas S2 que a revisão manteve:

- VC-BUG-0009, 0018 e 0019;
- VC-CONFLICT-0012 e 0018;
- VC-FEATURE-0007;
- VC-PERF-0004.

Além delas, os critérios que estão vermelhos no [15](15-RELEASE-CRITERIA.md).

## 26. Ordem recomendada de correção

[14 §3](14-RELEASE-ROADMAP.md): decisões → F0 → F1 (grupo G3, pastor, Regra 51) → beta → F2 (G1, G8, ciclo) →
candidata → F5. A F3 e a F4 correm em paralelo.

## 27. Roadmap

[14 §3](14-RELEASE-ROADMAP.md). Preserva o F0–F5 de 13-11 e não dá prazo em semanas antes de medir o ritmo de um ciclo.

## 28. Critérios de aceitação

[15](15-RELEASE-CRITERIA.md): 35 critérios verificáveis depois das decisões de 12-02. Hoje 3 estão verdes (Q1, Q3, Q5).

## 29. Decisões pendentes do autor

[20 § Escolhas do autor](20-DECISION-REGISTER.md): DEC-101 a DEC-111 **tomadas em 12-02**. Pendentes: DEC-004
(skills externas) e DEC-006 (aprovação do roadmap revisto no 14).

## 30. Recomendação de continuidade

1. O autor toma as 11 decisões. Elas mudam o que é defeito.
2. O autor joga os três roteiros. O Spark decide o VC-PERF-0005.
3. A correção começa pela F0 e pela F1, uma descoberta por ciclo, com o processo da seção 30 do pedido e do `CLAUDE.md`
   §0.2.2. Cada ciclo começa pelo teste de caracterização especificado no `tests/testes-que-faltam.md`.
4. Ao fim de cada fase da correção, as sondas e os scripts desta auditoria refazem as medidas:
   - `check-save-integrity.sh`;
   - `chain_sim.py`;
   - `rules_matrix.py`;
   - `hotspots.py`;
   - `jfr_hotspots.py`;
   - Sentinela `full`.

## Definition of Done da auditoria

| Item do pedido (§33) | Situação |
|---|---|
| Arquivos inventariados e cobertura demonstrada | ✅ |
| Subsistemas, arquitetura e fluxos | ✅ |
| Regras catalogadas e rastreabilidade | ✅ direta; ❌ inversa (não escolhida) |
| Conflitos, testes, persistência, desempenho e compatibilidade avaliados | ✅, com as limitações do §21 |
| Descobertas críticas revisadas por revisor independente | ✅ (não há S0/S1; as 7 S2 foram revisadas) |
| Bloqueadores, escopo, roadmap e critérios | ✅ propostos; dependem do autor |
| Pendências do autor registradas | ✅ |

**A auditoria está concluída como auditoria de leitura e medição local.** Ficam três medidas que dependem do autor
jogar (Spark, save e cliente) e duas que exigem mais tempo de máquina (escala e 24 horas).
