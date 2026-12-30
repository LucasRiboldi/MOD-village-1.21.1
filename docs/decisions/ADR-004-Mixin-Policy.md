# ADR-004-Mixin-Policy.md

# Architecture Decision Record 004

# Village Colony Mixin Policy

**Status:** Accepted
**Date:** 2026-08-06
**Accepted:** 2026-08-06
**Decision Type:** Architecture / Vanilla Integration
**Blocks:** Phase 9 onwards (Lumberjack, Manufacturer, Builder)

---

# 1. Context

Nenhum dos documentos originais menciona **Mixin**.

Isso é uma omissão arquitetural, não um detalhe de implementação.

---

## O problema

`PROJECT_CONSTITUTION.md §4` exige preservar a IA Vanilla e diz que o mod
"estende o comportamento".

Mas o MVP exige que aldeões:

* encontrem uma árvore e **quebrem** blocos de log;
* **coloquem** blocos de construção;
* retornem à casa e **depositem** em um baú.

Nenhum desses comportamentos existe em `VillagerEntity`.

---

## Por que não é trivial

O aldeão em 1.21.1 **não usa `Goal`**.

Ele usa:

```text
Brain

├── Activity
├── Schedule
├── MemoryModuleType
└── Task / MultiTickTask
```

Para adicionar comportamento é necessário injetar tasks no Brain.

**A Fabric API não expõe API pública para isso.**

Não existe evento, registro ou hook oficial.

---

## Conclusão

Mixin é obrigatório.

Portanto precisa de política.

---

# 2. Decision

Usar Mixin, com escopo **mínimo e declarado**.

---

# 3. Superfície de Mixin permitida

Apenas as classes abaixo.

Qualquer adição exige nova ADR.

---

## Mixin 1 — VillagerEntityMixin

Alvo:

```text
net.minecraft.entity.passive.VillagerEntity
```

Método:

```text
initBrain
```

Tipo:

```text
@Inject(at = @At("TAIL"))
```

Objetivo:

Registrar a `Activity` da colônia no Brain.

---

## Mixin 2 — VillagerEntityMixin (mesma classe)

Método:

```text
onDeath
```

Tipo:

```text
@Inject(at = @At("HEAD"))
```

Objetivo:

Notificar a colônia da morte do worker.

Alternativa preferida:

`ServerLivingEntityEvents.AFTER_DEATH` da Fabric API.

Se o evento for suficiente, **este mixin não deve existir**.

Vanilla First aplica-se também ao Fabric API.

---

## Mixin 3 — VillagerDataMixin (mesma classe alvo) — ADR-029, 2026-09-30

Alvo:

```text
net.minecraft.entity.passive.VillagerEntity
```

Método:

```text
setVillagerData
```

Tipo:

```text
@ModifyVariable(at = @At("HEAD"), argsOnly = true)
```

Objetivo:

Trabalhador da colônia com profissão não recebe ofício Vanilla. Delega a
`VanillaProfessionGuard.filter`; nada é cancelado.

---

## BiomeHatMixin (só cliente) — ADR-086, 2026-12-18

Alvo: `VillagerClothingFeatureRenderer.render`, com `@ModifyExpressionValue` na segunda chamada de `getHatType`.

Objetivo: o chapéu do bioma não aparece debaixo do chapéu da profissão do mod (Regra 537). Delega a
`ProfessionClothing.dresses`; nada é cancelado.

---

# 4. Regras de Mixin

---

## Regra 1 — Nunca @Overwrite

Proibido:

```text
@Overwrite
```

Motivo:

Quebra qualquer outro mod que toque a mesma classe.

Permitido apenas:

```text
@Inject

@ModifyVariable   (com justificativa)
```

---

## Regra 2 — Nunca cancelar comportamento Vanilla

Proibido:

```text
ci.cancel()
```

em métodos de IA do aldeão.

O aldeão Vanilla deve sempre poder concluir sua rotina.

---

## Regra 3 — Mixin não contém lógica

O mixin apenas **delega**.

Correto:

```text
VillagerEntityMixin

↓

ColonyBrainInitializer

↓

Core Service
```

Incorreto:

```text
VillagerEntityMixin

↓

lógica de colônia inline
```

Conforme `CODE-STANDARDS.md §12`.

---

## Regra 4 — Falha isolada

Todo mixin deve degradar com segurança.

Se a colônia não existir:

```text
Não fazer nada
```

Nunca lançar exceção dentro de um método Vanilla.

---

# 5. Prioridade da Activity da Colônia

O ponto crítico da Constituição §4.

---

## Registro

```text
Activity: villagecolony:colony_work
```

---

## Prioridade

Abaixo de:

```text
CORE

PANIC

RAID

HIDE
```

Acima de:

```text
IDLE
```

Ao mesmo nível de:

```text
WORK
```

porém só ativa quando existir memória de task.

---

## Memórias customizadas

```text
villagecolony:current_task

villagecolony:task_target

villagecolony:home_storage
```

---

## Cessão imediata

Quando a task termina ou é cancelada:

```text
Limpar memória

↓

Activity desativa

↓

Brain retorna ao Schedule Vanilla
```

Isso implementa literalmente `PROJECT_CONSTITUTION.md §4`.

---

# 6. Conflito com profissão Vanilla

Um aldeão já possui profissão Vanilla ligada a uma workstation.

O Brain o envia para lá durante `WORK`.

---

## Regra

A profissão da colônia **não altera** a profissão Vanilla.

Nunca chamar:

```text
setVillagerData
```

---

## Resolução do conflito de agenda

A Activity da colônia só assume durante `WORK`.

Fora de `WORK`:

```text
O aldeão dorme, socializa e come normalmente.
```

Um aldeão sem workstation Vanilla é o candidato preferencial a receber
profissão de colônia.

Motivo: não há agenda concorrente.

---

# 7. Compatibilidade

---

## Risco

`VillagerEntity.initBrain` é o ponto de conflito nº 1 com outros mods
de aldeão.

---

## Mitigação

* usar apenas `@Inject` em `TAIL`;
* nunca remover tasks existentes;
* nunca assumir índice fixo de lista;
* documentar incompatibilidades conhecidas no README.

---

# 8. Arquivos necessários

```text
src/main/resources/villagecolony.mixins.json
```

Referenciado em:

```text
fabric.mod.json → "mixins"
```

Pacote:

```text
com.villagecolony.fabric.mixin
```

Conforme ADR-006.

---

# 9. Alternativas rejeitadas

---

## NPC customizado

Rejeitado por `ADR-001 §15`.

---

## Substituir o Brain inteiro

Rejeitado.

Quebra Vanilla e todos os mods de aldeão.

---

## Usar apenas Fabric API

Rejeitado.

Não existe hook de Brain. Foi verificado.

---

# 10. Final Statement

O mixin é a porta, não a casa.

Ele apenas deixa a colônia entrar.

Toda a inteligência permanece no Core.

---

# 11. Implementação — dois desvios, 2026-08-08

A ADR foi escrita antes do código. O mixin foi implementado como está
no §3, sem exceção. Dois pontos do §5 mudaram de lugar, e ficam
registrados aqui porque o efeito em jogo é o descrito na ADR — o que
mudou foi onde a regra vive.

---

## Desvio 1 — CORE em vez de Activity própria

Previsto:

```text
Activity villagecolony:colony_work, ao nível de WORK
```

Feito:

```text
uma task em Activity.CORE, prioridade 5
```

Motivo: quem escolhe a Activity ativa em 1.21.1 é a `Schedule`, por uma
task Vanilla de CORE. Uma Activity que a Schedule não conhece nunca
seria escolhida, e fazê-la ser escolhida exigiria justamente uma task de
CORE chamando `doExclusively` a cada tick — mais peça para o mesmo
efeito.

As duas condições que a Activity daria estão dentro da task: ela só age
com destino posto, e só no horário de trabalho da agenda Vanilla.

Uma consequência do §6 pesou aqui: a Activity `WORK` de Vanilla exige
memória de `JOB_SITE`, e o candidato preferencial a trabalhador da
colônia é o aldeão **sem** workstation. Amarrar o trabalho a `WORK`
ativa deixaria justamente ele parado. A task pergunta à `Schedule` que
horas são, não ao Brain que Activity está ativa — e cede na hora para
pânico e incursão.

---

## Desvio 2 — sem memórias customizadas

Previsto:

```text
villagecolony:current_task
villagecolony:task_target
villagecolony:home_storage
```

Feito:

```text
WorkTargets — um mapa do mod, UUID → BlockPos
```

Motivo: um Brain só guarda memórias declaradas na lista estática
`VillagerEntity.MEMORY_MODULES`, e `Brain.setMemory` ignora em silêncio
qualquer tipo fora dela. Registrar a memória exigiria um segundo mixin,
sobre um campo estático, para reescrever uma lista imutável de Vanilla —
mais superfície de conflito do que o §7 aceita, e para guardar um dado
que não precisa ser salvo no aldeão.

O destino é intenção do momento, como a tarefa, que também não é
persistida. Ao reiniciar o servidor ele se perde, e o ciclo seguinte o
repõe.

Se algum dia um dado da colônia precisar viajar dentro do save do
aldeão, a memória customizada volta à mesa — e com ela o segundo mixin,
que exige nova ADR.

## Emenda de 2026-11-24 — socialização no expediente

O expediente da Regra 18 torna os profissionais da colônia inelegíveis para aproximação social,
conversa e troca de itens entre aldeões. A regra vale para quem inicia e quem recebe a interação.
Ao fim do expediente, os aldeões voltam a participar dessas tarefas Vanilla.

O jogo não oferece evento para filtrar os participantes nestas tarefas. São autorizadas três
injeções que delegam a decisão a `WorkHours`:

- `FindEntityTaskMixin` acrescenta a condição aos predicados da busca de `INTERACTION_TARGET`
  entre aldeões em IDLE e PLAY.
- `MeetVillagerTaskMixin` acrescenta a condição à seleção de um parceiro junto ao sino.
- `GatherItemsVillagerTaskMixin` verifica a dupla ao iniciar ou continuar uma conversa, inclusive
  quando o alvo foi escolhido antes do começo do expediente.

As tarefas e as atividades Vanilla permanecem registradas no Brain. O filtro incide nos
participantes das tarefas sociais e respeita a reprodução, o comércio com jogadores e as
atividades de sobrevivência. A navegação do pastor com guia usa o mixin de custo já existente
em `LandPathNodeMaker` para excluir portas do trajeto durante a condução.

## Emenda de 2026-12-09 — conversa só na reunião, cada povo com o seu (Regra 429)

Pedido do autor (09-12): o aldeão da colônia conversa só no encontro da praça; fora dele não aceita ir encontrar outro
aldeão e fica no trabalho; o aldeão que não é do mod age como no Vanilla, mas só com os que também não são do mod.

As três injeções da emenda de 2026-11-24 continuam as mesmas e passam a perguntar a `WorkHours.mayMeet`: os dois do
mesmo povo (os dois registrados como trabalhadores da colônia, ou os dois de fora) e, se forem da colônia, só na reunião
(`WorkClock.isGatheringTime`, das 10.000 às 11.000). Na busca de `INTERACTION_TARGET` o Vanilla testa quem procura antes
dos parceiros, no mesmo tique e na mesma linha (`FindEntityTask.create`, Yarn 1.21.1); `WorkHours.canSeek` guarda quem
procura para `canBeSought` comparar o povo. Nenhum mixin novo.

## Emenda de 2026-12-16 — a trava de interação usa o gancho que já existe (Regra 501, ADR-084)

O `@Inject` do `VillagerEntityMixin` no começo do `mobTick` (ADR-080) passa a chamar também `WorkFocus.beforeBrain`, que
larga o que aponta para outro aldeão no expediente. Não cancela nada e nenhum mixin é novo.

## Emenda de 2026-12-30 — o caminho da caminhada comum (Regra 804, ADR-113)

O `MoveToTargetTaskMixin`, que já existia, ganha um `@Inject` no começo do `keepRunning`, com `@Shadow` do caminho que a
tarefa seguia. Ele chama `PathKeeper.keep`, que devolve o morador da colônia ao caminho em que ia quando uma pergunta do
próprio jogo trocou o destino guardado. Não cancela nada e nenhum mixin é novo.
