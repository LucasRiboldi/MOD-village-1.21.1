# 14 — Escopo da 1.0 e roadmap

**Fases 15 e 16 da Operação Road to 1.0.** Data: 2026-12-02. Esta é uma **proposta**: o escopo e a ordem dependem das
11 decisões do autor ([20 § Decisões de produto](20-DECISION-REGISTER.md)). O roadmap **preserva** o cronograma F0–F5
de 13-11 (`docs/audit/2026-11-13-avaliacao-qualidade.md` §5), como pede o DEC-006, e só o reordena com o que a
auditoria mediu. O versionamento real não muda até o autor aprovar.

## 1. A proposta de produto, confrontada

O pedido propõe: *"uma vila capaz de nascer, organizar trabalhadores, produzir recursos, construir, expandir e preservar
seu progresso de maneira estável e autônoma, dentro das condições oficialmente suportadas"*.

Confrontada com a visão do autor (`CLAUDE.md`: "o jogador acha a vila e vai embora"; constituição: "estender o Vanilla
sem substituir"):

| Parte da proposta | Hoje | Distância |
|---|---|---|
| nascer | a adoção funciona; falta a dimensão da colônia (VC-BUG-0006) | pequena |
| organizar trabalhadores | 9 ofícios atribuídos; a troca de ofício é código morto por regra | pequena |
| **produzir** | **8 de 9 ofícios violam a Regra 51** (VC-FEATURE-0007) | **grande** |
| **construir** | 23 de 34 plantas sem ajuda; obra parada para sempre; lote recusado de novo (G3) | **grande** |
| expandir | ruas em três modos; fusão perde estado (G1) | média |
| **preservar o progresso** | ida e volta íntegra; 4 defeitos confirmados por sonda (G8) | média |
| estável | ciclo de 150 ms no p95; 77% das baterias limpas | média |
| condições suportadas | ainda não declaradas | a definir |

**Condições suportadas propostas para a 1.0:** Minecraft **1.21.1 exatamente** (não `~1.21.1`), Fabric Loader e Fabric
API nas versões testadas, cliente **com** o mod, servidor integrado e dedicado, os 5 biomas com vila Vanilla (planície,
deserto, savana, neve, taiga), 1 a 4 colônias, até cerca de 30 aldeões por colônia. **Fora:** compatibilidade
garantida com Lithium, C2ME e mods de aldeão (testar, mas não prometer).

## 2. Escopo (MoSCoW)

### MUST — sem isto não há 1.0

| Item | Descobertas que fecha | Depende de decisão |
|---|---|---|
| A vila trabalha: Regra 51 cumprida em 3 biomas | VC-FEATURE-0007, VC-BUG-0024, VC-BUG-0020, VC-CONFLICT-0025 | DEC-103 |
| Obra nunca parada para sempre e lote recusado lembrado (prazo e memória de fracasso, G3) | VC-BUG-0018, 0019, 0001, 0009, 0022, 0023 | — |
| Pastor sem trava no curral | VC-BUG-0009, VC-TEST-0001, VC-TEST-0010 | — |
| Fusão de colônias completa (G1) | VC-CONFLICT-0012, 0013; VC-SAVE-0003 | — |
| Save: versão futura preservada, estados com versão, `resetAll` isolado (G8) | VC-SAVE-0001, 0004; VC-BUG-0012 | — |
| Ciclo longo com p95 ≤ 50 ms | VC-PERF-0004 | — |
| Baús e aldeões do jogador protegidos | VC-CONFLICT-0018, VC-FEATURE-0001, 0004 | DEC-106, DEC-107 |
| Publicação: IA declarada, procedência de assets, release amarrada ao CI | VC-REL-0001, 0002, 0004; VC-LIC-0001 | DEC-111 |
| Regras sem contradição | VC-DOC-0005, VC-CONFLICT-0003, 0007, 0009 | DEC-101, DEC-104 |

### SHOULD — importante, pode escorregar para a 1.0.x

- Um modo de ruas só (etapa 4 da ADR-065): VC-FEATURE-0002 (DEC-105).
- "Aparecer" reduzido a uma lista fechada e plantas sem bloco órfão: VC-CONFLICT-0005, 0006, VC-FEATURE-0006 (DEC-102).
- Um árbitro único do destino do aldeão (G2): VC-CONFLICT-0002, 0010, 0019, 0020, 0021.
- Reserva de tarefa com prazo (G9): VC-BUG-0002, 0021.
- Mensagens em chaves de idioma com inglês, guia curto do jogador, `/vc config` com pausa (D8 da avaliação de 13-11).
- Permissões dos comandos e teto de disco: VC-SEC-0001, 0004 (DEC-110).
- `fabric.mod.json` fixo em 1.21.1 e no Loader testado: VC-COMPAT-0005, VC-REL-0003.

### COULD — se sobrar tempo

- NullAway em `data/save` e `fabric/adapter` (VC-DEBT-0006).
- `EditLedger` em todo escritor de bloco (VC-DEBT-0004).
- Os 38 testes que faltam, além dos que entram junto com as correções acima.
- Matriz de compatibilidade com Lithium, FerriteCore e ModernFix (VC-COMPAT-0004).

### WON'T — fica fora da 1.0

- Desmontar o ciclo de pacotes de `fabric` e os registros estáticos (VC-ARCH-0001, VC-DEBT-0001): dívida declarada.
- Fundição com fornalha e combustível de verdade (DEC-108, se o autor escolher 🅰).
- Multiversão do Minecraft.
- Profissões novas (congelamento de funcionalidade, abaixo).

**Congelamento proposto:** do aceite deste roadmap até a 1.0.0, nenhuma regra nova que acrescente comportamento. Só
emendas que corrigem, fecham contradição ou cumprem a Regra 51.

## 3. Roadmap

Mantém as fases F0–F5 de 13-11 e põe na frente o que a auditoria mostrou que é bloqueador. **Nenhum prazo em
semanas**: cada fase depende de playtests do autor, e o ritmo real de um ciclo (jogo → correção → JAR) só se mede
fazendo. O tamanho vai em P (até 1 dia), M (2 a 4 dias) e G (uma semana ou mais), como em 13-11.

| Marco | Versão proposta | Objetivo | Entra | Tamanho | Critério de saída |
|---|---|---|---|---|---|
| **F0 — Sinal limpo** | 0.4.x | decidir e limpar | as 11 decisões do autor (DEC-101 a 111); `STATE.md` ≤ 150; texto das regras em dia (VC-DOC-0005); Sentinela igual ao CI (VC-TEST-0005); release amarrada ao CI (VC-REL-0001, 0002) | M | decisões registradas; CI e Sentinela com a mesma lista; release só pelo workflow |
| **F1 — A vila trabalha** | 0.5.0 (beta) | ciclo fundamental | G3 (prazo e memória de fracasso), pastor, VC-BUG-0024, DEC-103 aplicada, os 6 testes baratos de maior valor (10 §Testes que faltam) | G | Regra 51 ≤ 40% parado em todo ofício, em 2 biomas, 2 playtests seguidos; nenhum S2 de G3 aberto |
| **F2 — Save e desempenho** | 0.6.0 a 0.7.0 | integridade | G1 (fusão), G8 (save), ciclo longo repartido entre ticks, `RoadGraphRefresh` medido no `CycleCost`; sondas de save viram testes da bateria | G | as 6 sondas passam; ciclo p95 ≤ 50 ms com 1 colônia de cerca de 20 aldeões; roteiro de save R1–R7 jogado sem perda |
| **F3 — Servidor e compatibilidade** | 0.8.0 | rodar em servidor | roteiro de cliente C1–C6, permissões (DEC-110), teto de disco, `fabric.mod.json` fixo, matriz mínima de mods | M | servidor dedicado com 2 jogadores por 30 min sem erro; C1–C6 registrados |
| **F4 — Experiência do jogador** | 0.9.0 (candidata) | o jogador entende e controla | chaves de idioma, guia, `/vc config` e pausa, baús e aldeões do jogador (DEC-106, DEC-107) | M a G | guia em inglês e português; nenhum `Text.literal` voltado ao jogador |
| **F5 — Publicação** | 1.0.0-rc.1 → 1.0.0 | publicar | IA declarada, procedência dos assets (DEC-111), páginas nas plataformas, canais beta e estável | M | critérios do [15](15-RELEASE-CRITERIA.md) todos verdes |

### Caminho crítico

```mermaid
flowchart LR
  D[Decisões do autor<br/>DEC-101..111] --> F0[F0 Sinal limpo]
  F0 --> F1[F1 A vila trabalha<br/>G3, pastor, Regra 51]
  F1 --> B{{Beta 0.5.0<br/>2 playtests}}
  B --> F2[F2 Save e desempenho<br/>G1, G8, ciclo]
  F0 -.paralelo.-> F3[F3 Servidor e compat.]
  F2 --> RC{{Candidata 0.9.0}}
  F3 --> RC
  F0 -.paralelo.-> F4[F4 Experiência]
  F4 --> RC
  RC --> F5[F5 Publicação] --> V[1.0.0]
  D -.DEC-111.-> F5
```

[INFERÊNCIA] O caminho crítico é **decisões → F1 → beta → F2 → candidata**, como em 13-11. Duas coisas o encurtam:

1. As decisões DEC-101, 102, 103 e 111 vêm **antes de qualquer correção**, porque mudam o que é defeito.
2. A F3 e a F4 tocam sistemas diferentes e podem correr em paralelo com a F1, desde que sigam a regra de uma linha de
   trabalho por sistema (ADR-035 §2).

### Ordem dentro da F1 (proposta)

1. Testes de caracterização das descobertas S2 (os 6 baratos, 10 §Testes que faltam).
2. G3: prazo na obra em espera, memória do lote recusado, prazo no `JUMP_OUT` e nos resgates.
3. VC-BUG-0024 (terra roteada para fabricação) e DEC-103 (ócio).
4. Playtest em 2 biomas e `time_ledger` contra a Regra 51.
