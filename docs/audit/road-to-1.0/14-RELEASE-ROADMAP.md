# 14 — Escopo da 1.0 e roadmap

**Fases 15 e 16 da Operação Road to 1.0.** Data: 2026-12-02. **Revisado em 12-02 depois das 11 decisões do autor**
([20 § Escolhas do autor](20-DECISION-REGISTER.md)). **Aprovado pelo autor em 12-10 (DEC-006).**
O roadmap **preserva** o cronograma F0–F5 de 13-11 (`docs/audit/2026-11-13-avaliacao-qualidade.md` §5) e só o reordena
com o que a auditoria mediu e com o que as decisões pedem. O versionamento real não muda até o autor aprovar.

## 1. A proposta de produto, confrontada

O pedido propõe: *"uma vila capaz de nascer, organizar trabalhadores, produzir recursos, construir, expandir e preservar
seu progresso de maneira estável e autônoma, dentro das condições oficialmente suportadas"*.

Confrontada com a visão do autor (`CLAUDE.md`: "o jogador acha a vila e vai embora"; constituição: "estender o Vanilla
sem substituir") e com o princípio que as decisões de 12-02 firmaram: **a contingência garante o funcionamento, o
registro alimenta a correção da causa** (DEC-102 para material, DEC-104 para encalhe), e **a vila se adapta aos
trabalhadores, não o contrário** (DEC-103).

| Parte da proposta | Hoje | Distância |
|---|---|---|
| nascer | a adoção funciona; falta a dimensão da colônia (VC-BUG-0006) e proteger o aldeão do jogador (DEC-107) | pequena |
| organizar trabalhadores | 9 ofícios atribuídos; especialização vira política permanente (DEC-103) | pequena |
| **produzir** | **8 de 9 ofícios violam a Regra 51** (VC-FEATURE-0007); a régua muda com a DEC-103 e a DEC-103a, e precisa ser medida de novo | **grande** |
| **construir** | 23 de 34 plantas sem ajuda (a rede de socorro fica, DEC-102); obra parada para sempre; lote recusado de novo (G3) | **grande** |
| expandir | ruas em três modos (DEC-105); fusão perde estado (G1); moradia dinâmica é nova (DEC-103) | média a grande |
| **preservar o progresso** | ida e volta íntegra; 4 defeitos confirmados por sonda (G8) | média |
| estável | ciclo de 150 ms no p95; 77% das baterias limpas | média |
| condições suportadas | ainda não declaradas | a definir |

**Condições suportadas propostas para a 1.0:** Minecraft **1.21.1 exatamente** (não `~1.21.1`), Fabric Loader e Fabric
API nas versões testadas, cliente **com** o mod, servidor integrado e dedicado, os 5 biomas com vila Vanilla (planície,
deserto, savana, neve, taiga), 1 a 4 colônias, até cerca de 30 aldeões por colônia. **Fora:** compatibilidade
garantida com Lithium, C2ME e mods de aldeão (testar, mas não prometer).

## 2. Escopo (MoSCoW)

### MUST — sem isto não há 1.0

| Item | Descobertas que fecha | Decisão |
|---|---|---|
| **Medir certo:** estados do expediente separados (trabalho, deslocamento profissional e logístico, bloqueio, ócio, falha de navegação e de comportamento, sem demanda) e os indicadores novos no `time_ledger` e no `game_report` (DEC-103 etapas 1–3) | base de VC-FEATURE-0007 | DEC-103, DEC-103a |
| **A vila trabalha:** Regra 51 recalculada cumprida em 3 biomas; deslocamento excessivo detectado (etapa 4) | VC-FEATURE-0007, VC-BUG-0024, VC-BUG-0020, VC-CONFLICT-0025 | DEC-103 |
| Fundidor na fornalha, sem combustível | VC-FEATURE-0003 | DEC-108 |
| Lenhador corta da base ao topo, sem arrancar copa; tronco sem copa só cai quando é sobra de árvore (Regra 594) | VC-FEATURE-0005 | DEC-109 |
| Obra nunca parada para sempre e lote recusado lembrado (prazo e memória de fracasso, G3) | VC-BUG-0018, 0019, 0001, 0009, 0022, 0023 | — |
| Pastor sem trava no curral | VC-BUG-0009, VC-TEST-0001, VC-TEST-0010 | — |
| **Geração assistida rastreada:** registro persistente de todo item gerado (material, quantidade, quem pediu, obra, bioma, motivo) e limite à demanda | VC-CONFLICT-0005, 0006, 0023; VC-FEATURE-0006 | DEC-102 |
| **Resgate controlado (P0 da DEC-104):** todo teletransporte e todo empurrão do construtor registrados; posição segura validada; nenhum teletransporte só por distância (a coleira da cama e o `ClimbPolicy.giveUp` hoje levam de volta para a cama ou a vila) | VC-CONFLICT-0009 | DEC-104, DEC-104a |
| Fusão de colônias completa (G1) | VC-CONFLICT-0012, 0013; VC-SAVE-0003 | — |
| Save: versão futura preservada, estados com versão (inclusive os registros novos da DEC-102 e da DEC-104), `resetAll` isolado (G8) | VC-SAVE-0001, 0004; VC-BUG-0012 | — |
| Ciclo longo com p95 ≤ 50 ms | VC-PERF-0004 | — |
| Baú do jogador só entra marcado; aldeão do jogador não é adotado | VC-CONFLICT-0018, VC-FEATURE-0001, 0004 | DEC-106, DEC-107 |
| Publicação: IA declarada, procedência dos assets, `small_house.nbt` fora do JAR, release amarrada ao CI | VC-REL-0001, 0002, 0004; VC-LIC-0001 | DEC-111 |
| Regras sem contradição: emendar a Regra 364 (exceções), a Regra 372 (coleira sem teletransporte), a Regra 346 (nível 2), a ADR-034 §9 (geração assistida) e consolidar a regra de 02-11 como política de especialização | VC-DOC-0005, VC-CONFLICT-0003, 0007, 0008, 0009 | DEC-101 a DEC-104, DEC-110 |

### SHOULD — importante, pode escorregar para a 1.0.x

- **Moradia dinâmica, P1 da DEC-103:** transferir para casa existente mais perto do trabalho (etapa 5), abrigo
  subterrâneo do mineiro (etapa 6), placa da mina com os alojados (etapa 7), moradia periférica do lenhador (etapa 8),
  com os controles da DEC-103 §7.
- **Resgate, P1 da DEC-104:** central de resgate única, recuperação progressiva antes do teletransporte, detecção de
  obstáculo recorrente.
- Etapa 4 da ADR-065 (só `vizinhanca`): VC-FEATURE-0002. O padrão já muda na F0 (DEC-105).
- Um árbitro único do destino do aldeão (G2): VC-CONFLICT-0002, 0010, 0019, 0020, 0021.
- Reserva de tarefa com prazo (G9): VC-BUG-0002, 0021.
- Mensagens em chaves de idioma com inglês, guia curto do jogador, `/vc config` com pausa (D8 da avaliação de 13-11).
- Comandos `/vc` com nível 2 sempre (DEC-110 🅱) e teto de disco dos diários: VC-SEC-0001, 0004.
- `fabric.mod.json` fixo em 1.21.1 e no Loader testado: VC-COMPAT-0005, VC-REL-0003.

### COULD — se sobrar tempo

- NullAway em `data/save` e `fabric/adapter` (VC-DEBT-0006).
- `EditLedger` em todo escritor de bloco (VC-DEBT-0004).
- Os 38 testes que faltam, além dos que entram junto com as correções acima.
- Matriz de compatibilidade com Lithium, FerriteCore e ModernFix (VC-COMPAT-0004).

### WON'T — fica fora da 1.0

- Desmontar o ciclo de pacotes de `fabric` e os registros estáticos (VC-ARCH-0001, VC-DEBT-0001): dívida declarada.
- **P2 da DEC-103:** moradia otimizada dos demais ofícios (etapa 9) e expansão territorial inteligente (etapa 10).
- **P2 da DEC-104:** manutenção pedida automaticamente, mapa de calor de encalhes, navegação adaptativa.
- Combustível na fundição (DEC-108 escolheu fornalha sem combustível).
- Multiversão do Minecraft.
- Profissões novas.

**Congelamento proposto (revisto):** do aceite deste roadmap até a 1.0.0, nenhuma regra nova que acrescente
comportamento **fora da lista fechada que as decisões de 12-02 pedem** (DEC-102 a DEC-110, itens MUST e SHOULD acima).
Fora dela, só emendas que corrigem, fecham contradição ou cumprem a Regra 51.

## 3. Roadmap

Mantém as fases F0–F5 de 13-11, põe na frente o que a auditoria mostrou que é bloqueador e acrescenta uma fase para o
comportamento novo das decisões. **Nenhum prazo em semanas**: cada fase depende de playtests do autor, e o ritmo real de
um ciclo (jogo → correção → JAR) só se mede fazendo. O tamanho vai em P (até 1 dia), M (2 a 4 dias) e G (uma semana ou
mais), como em 13-11.

| Marco | Versão proposta | Objetivo | Entra | Tamanho | Critério de saída |
|---|---|---|---|---|---|
| **F0 — Sinal limpo** | 0.4.x | regras em dia e sinal confiável | ~~decisões do autor~~ (feitas em 12-02); emendas das Regras 364, 372, 346, ADR-034 §9 e da regra de 02-11 (VC-DOC-0005); `STATE.md` ≤ 150; Sentinela igual ao CI (VC-TEST-0005); release amarrada ao CI (VC-REL-0001, 0002); `vizinhanca` como padrão com aresta amarela (DEC-105) | M | regras sem contradição; CI e Sentinela com a mesma lista; release só pelo workflow |
| **F1a — Medir certo** | 0.4.x | a régua nova antes de corrigir | estados do expediente e indicadores (DEC-103 etapas 1–3, DEC-103a); registro persistente da geração assistida (DEC-102) e dos resgates e empurrões (DEC-104 P0, DEC-104a); testes de caracterização das S2 | M | um playtest do autor medido com a régua nova; a linha de base de cada ofício registrada |
| **F1b — A vila trabalha** | 0.5.0 (beta) | ciclo fundamental | G3 (prazo e memória de fracasso), pastor, VC-BUG-0024, fornalha (DEC-108), corte da base ao topo (DEC-109), deslocamento excessivo detectado (DEC-103 etapa 4), resgate local sem teletransporte por distância (DEC-104 P0) | G | ócio + bloqueio + falhas ≤ 40% em todo ofício (régua nova), em 2 biomas, 2 playtests seguidos; nenhum S2 de G3 aberto; 0 teletransporte sem registro |
| **F2 — Save e desempenho** | 0.6.0 | integridade | G1 (fusão), G8 (save, inclusive os registros novos), ciclo longo repartido entre ticks, `RoadGraphRefresh` medido no `CycleCost`; sondas de save viram testes da bateria | G | as 6 sondas passam; ciclo p95 ≤ 50 ms com 1 colônia de cerca de 20 aldeões; roteiro de save R1–R7 jogado sem perda |
| **F2b — A vila se reorganiza** (SHOULD) | 0.7.0 | moradia e resgate | DEC-103 P1 (etapas 5–8: casa existente, abrigo do mineiro, placa da mina, moradia periférica); DEC-104 P1 (central de resgate, recuperação progressiva, obstáculo recorrente) | G | deslocamento profissional ≤ 15% no lenhador e no mineiro; resgates caindo entre dois playtests |
| **F3 — Servidor e compatibilidade** | 0.8.0 | rodar em servidor | roteiro de cliente C1–C6, comandos com nível 2 (DEC-110), teto de disco, `fabric.mod.json` fixo, matriz mínima de mods | M | servidor dedicado com 2 jogadores por 30 min sem erro; C1–C6 registrados |
| **F4 — Experiência do jogador** | 0.9.0 (candidata) | o jogador entende e controla | chaves de idioma, guia, `/vc config` e pausa, baú marcado e aldeão protegido (DEC-106, DEC-107) | M a G | guia em inglês e português; nenhum `Text.literal` voltado ao jogador |
| **F5 — Publicação** | 1.0.0-rc.1 → 1.0.0 | publicar | IA declarada, procedência dos assets e `small_house.nbt` fora do JAR (DEC-111), páginas nas plataformas, canais beta e estável | M | critérios do [15](15-RELEASE-CRITERIA.md) todos verdes |

### Caminho crítico

```mermaid
flowchart LR
  F0[F0 Sinal limpo<br/>emendas, CI, vizinhanca] --> F1a[F1a Medir certo<br/>estados, registros]
  F1a --> F1b[F1b A vila trabalha<br/>G3, pastor, fornalha, corte]
  F1b --> B{{Beta 0.5.0<br/>2 playtests}}
  B --> F2[F2 Save e desempenho<br/>G1, G8, ciclo]
  B -.SHOULD.-> F2b[F2b A vila se reorganiza<br/>moradia, resgate]
  F0 -.paralelo.-> F3[F3 Servidor e compat.]
  F2 --> RC{{Candidata 0.9.0}}
  F2b -.não bloqueia.-> RC
  F3 --> RC
  F0 -.paralelo.-> F4[F4 Experiência]
  F4 --> RC
  RC --> F5[F5 Publicação] --> V[1.0.0]
  F0 -.DEC-111 inventário.-> F5
```

[INFERÊNCIA] O caminho crítico é **F0 → F1a → F1b → beta → F2 → candidata**. Quatro pontos o moldam:

1. **A F1a vem antes de qualquer correção de fluxo.** A DEC-103 muda a régua da Regra 51, e a DEC-103a tira o "sem
   demanda" da conta. Os números de 0.4.155 (1 de 9 ofícios cumpre) foram medidos com a régua velha; sem medir de novo,
   não dá para saber o tamanho real da F1b.
2. **Os registros da DEC-102 e da DEC-104 nascem na F1a**, porque a F1b precisa deles para provar que um resgate ou uma
   geração não esconde o defeito. São `PersistentState` novos: nascem com versão de esquema (critério P3).
3. **A F2b é SHOULD e não bloqueia a candidata.** Se a moradia dinâmica e a central de resgate não ficarem prontas, a
   1.0 sai com os P0 da DEC-103 e da DEC-104 e a F2b vira 1.1. A decisão final é do autor (DEC-006).
4. A F3 e a F4 tocam sistemas diferentes e podem correr em paralelo com a F1, desde que sigam a regra de uma linha de
   trabalho por sistema (ADR-035 §2). O inventário de assets (DEC-111) começa já, porque o que precisar ser refeito
   tem de aparecer antes da beta.

### Ordem dentro da F1a e da F1b (proposta)

1. Testes de caracterização das descobertas S2 (os 6 baratos, 10 §Testes que faltam).
2. Estados do expediente e indicadores novos; registros da geração assistida e dos resgates. Playtest e linha de base.
3. G3: prazo na obra em espera, memória do lote recusado, prazo no `JUMP_OUT` e nos resgates.
4. Resgate local: a coleira e o `ClimbPolicy.giveUp` deixam de levar o aldeão até a cama ou a vila.
5. VC-BUG-0024 (terra roteada para fabricação), fornalha (DEC-108) e corte da base ao topo (DEC-109).
6. Playtest em 2 biomas e `time_ledger` com a régua nova.

### Riscos das decisões para o roadmap

| Risco | Efeito | Mitigação |
|---|---|---|
| A régua nova muda os números de todos os ofícios | a F1b pode ser maior ou menor que o previsto | F1a separada, com playtest de linha de base |
| "Sem demanda" fora da Regra 51 (DEC-103a) | a vila pode cumprir a regra e continuar parecendo parada | indicador próprio no relatório; o autor julga no playtest |
| Corte da base ao topo deixa a copa no ar até decair | por alguns segundos a árvore parece flutuar; mudas caem no chão | o lenhador recolhe o que cai perto; GameTest de decaimento |
| Comandos com nível 2 sempre (DEC-110) | o autor perde `/vc bioma nota` em mundo sem cheats | mundo de playtest com comandos liberados |
| Moradia dinâmica é a maior funcionalidade nova desde a ADR-065 | pode atrasar a candidata | SHOULD, fase própria (F2b), não bloqueia |
