# Máquina de estados — Curral e pastor (condução, ronda, portão, fuga)

Commit `5c807933`. Caminhos relativos a `src/main/java/com/villagecolony/fabric/work/` salvo indicação. Só leitura.
Etiquetas: [FATO] visto no código com arquivo:linha; [HIPÓTESE] plausível, não provada; [NÃO VERIFICADO] não fechei.

Escopo: `ShepherdHerding` (fases `FETCH`, `EXIT`, `LEAD`, `JUMP_IN`, `ALIGN`, `ENTER`, `JUMP_OUT`), `ShepherdDelivery.cross`, `ShepherdRound`, `FlockHarvest`, `EmptyFlock`, o animal (`FencedIn`, `PenTether`, `ShepherdPens.walkThrough`), o portão (`FencedIn.OPENED`), `ShepherdPenGrace`, `PenEscape`.

## 1. Máquina da coleta (`ShepherdHerding.Herd`, por pastor)

```mermaid
stateDiagram-v2
  [*] --> FETCH: plan escolhe animal solto (HERDS.put)
  FETCH --> EXIT: separacao de curral misto, pastor perto da saida (from != null)
  EXIT --> LEAD: animal fora do curral, corda posta
  EXIT --> [*]: exit_timeout (200 tiques)
  FETCH --> LEAD: animal alcancado, corda posta
  FETCH --> [*]: no_progress (600 tiques sem chegar mais perto)
  FETCH --> [*]: animal_in_shelter
  LEAD --> LEAD: outra coleta no mesmo portao (espera sem prazo)
  LEAD --> JUMP_IN: perto do portao, guia alinhada
  LEAD --> FETCH: leash_lost com destino curral (RETRY)
  LEAD --> [*]: leash_lost sem curral, gate_missing, pen_invalid, no_post
  JUMP_IN --> ALIGN: pastor cruzou a cerca para dentro
  ALIGN --> ENTER: pastor no ponto de dentro
  ENTER --> JUMP_OUT: porteira fechada, guia solta (DELIVER)
  JUMP_IN --> LEAD: 600 tiques sem entrar, ate 3 vezes
  JUMP_IN --> [*]: entry_timeout (3a falha)
  JUMP_OUT --> [*]: pastor cruzou a cerca para fora
  JUMP_OUT --> JUMP_OUT: cross devolve falso (sem prazo)
  FETCH --> [*]: prazo da coleta (so sem destino de curral)
```

### Tabela de transições (pastor)

| de | evento | para | guarda | efeito colateral | arquivo:linha | persistido? |
|---|---|---|---|---|---|---|
| (nenhum) | `plan` escolhe animal | FETCH | pastor da colônia, sem `NEXT_TRY` pendente, em expediente, ronda não devida | `HERDS.put`, `PenLog` | `ShepherdHerding.java:174-200` | sim, só `HERDS` (`save/load` `:96-154`); `from != null` em FETCH não grava (`:109-112`) |
| FETCH | pastor perto da saída do curral de origem | EXIT | `herd.from != null` | `WorkTargets.set` | `:316-324` | fase não persiste (vira FETCH no load, `:137-143`) |
| EXIT | animal fora do curral | LEAD | `ShepherdPens.isOutside` | `PenTether.release`, `takeLeash`, `closeWhenClear(gate)` | `:335-339` | — |
| EXIT | passou `WALK_LIMIT` (200) | fim | `now - walking > 200` | `abort("exit_timeout")`, `NEXT_TRY +1200` | `:340-346`; `ShepherdPens.java:279` | `NEXT_TRY` não |
| FETCH | sem avanço de 1 bloco em 600 tiques | fim | `HerdPatience.losesPatience` | `setAside` do animal por 6000 | `:356-361`; `HerdPatience.java:25,62-77,100-105` | não |
| FETCH | alcançou o animal | LEAD | `reachedOutsideAnimal`, animal não está em abrigo | `takeLeash` | `:363-377` | LEAD persiste (`:105`) |
| LEAD | guia perdida e há curral | FETCH | `toPen` | `delivery.reset`, `PenTether.release` | `:381-390` | — |
| LEAD | guia perdida sem curral | fim | `!toPen` | `abort("leash_lost")` | `:392` | — |
| LEAD | outra coleta no mesmo portão em fase de portão | LEAD | `other.fence.equals(fence)` e `atGate(other.phase)` | retorna `true`, **sem prazo** | `:405-406` | — |
| LEAD | pastor ou animal junto ao portão | JUMP_IN | `holdForDelivery`, alinha o animal | `herd.walking = now` | `:407-416` | no load, JUMP_IN/ALIGN/ENTER voltam a LEAD (`:137-139`) |
| JUMP_IN | `cross(entering=true)` | ALIGN | pastor chegou dentro | — | `ShepherdDelivery.java:40-44,89-99` | — |
| ALIGN | `walkInside` chegou | ENTER | pastor no ponto de dentro | — | `ShepherdDelivery.java:45-49,78-86` | — |
| ENTER | animal dentro e `closeForDelivery` devolve verdadeiro | JUMP_OUT | porteira fisicamente fechada | `detachLeash`, `PenTether.release`, log `DELIVER` | `ShepherdDelivery.java:58-71` | JUMP_OUT persiste (`:139`) |
| ENTER/JUMP_IN/ALIGN | `now - walking > WALK_LIMIT*3` | LEAD ou fim | `HerdPatience.failedEntry` conta 3 | `closeWhenClear`, `PenTether.release`; 3ª vez `setAside` + `abort("entry_timeout")` | `ShepherdHerding.java:418-427`; `HerdPatience.java:28,84-97` | não |
| JUMP_OUT | `cross(entering=false)` verdadeiro | fim | pastor em chão fora do curral | `HERDS.removeIf` | `:302-304`; `ShepherdDelivery.java:89-99` | — |
| JUMP_OUT | `cross` falso | JUMP_OUT | **nenhuma guarda de prazo** | nenhum; `isHerding` bloqueia tosquia e nova coleta | `:302-304`; `ShepherdDelivery.java:100-106`; `ShepherdWork.java:227` | persiste (`:139`) |
| qualquer (exceto JUMP_OUT) | pastor ou animal some, ou prazo (só `!toPen`) | fim | `HerdDeadline.of` = 2400 + 20 por bloco | `abort` | `:307-315`; `HerdDeadline.java:20-38` | — |
| qualquer | curral deixa de estar cercado | fim | `penAt` não cercado ou porteira fora | `abort("pen_invalid")` | `:293-300` | — |

## 2. Máquina da ronda (`ShepherdRound`) e da tosquia

```mermaid
stateDiagram-v2
  [*] --> Devida: DONE(dia) diferente do dia de hoje
  Devida --> Andando: start (DONE.put antes de checar currais)
  Andando --> Visitando: pastor a 3 blocos da frente do curral
  Andando --> Pulado: 600 tiques sem chegar
  Visitando --> Andando: proximo curral
  Pulado --> Andando
  Andando --> Relatorio: acabaram os currais
  Andando --> [*]: fora do expediente ou pastor sumiu (dia perdido)
  Relatorio --> [*]
```

| de | evento | para | guarda | efeito colateral | arquivo:linha | persistido? |
|---|---|---|---|---|---|---|
| Devida | `due` e `start` | Andando | `DONE != dayOf` | `DONE.put(hoje)` **antes** de ler currais | `ShepherdRound.java:84-102` | não |
| Andando | no alcance | Visitando | a 3 blocos da frente | `visit`: conta espécies, `closeIfLeftOpen` | `ShepherdRound.java:131-141,155-166` | não |
| Andando | 600 tiques | Pulado | `now - since > PATIENCE` | `skipped++` | `ShepherdRound.java:143-148` | não |
| Andando | fora do expediente ou pastor descarregado | fim | `!isWorkTime` ou entidade ausente | remove a ronda; **o dia já está marcado como feito** | `ShepherdRound.java:94,120-123` | não |
| Visitando | portão aberto sem dono | portão fechado | `!isHeldOpen`, nenhuma entidade viva na caixa | `setBlockState(OPEN=false)` | `ShepherdRound.java:169-181` | mundo guarda o bloco |

Tosquia (`ShepherdWork`): `run` abre Job por tarefa COLLECT_WOOL (`:139-160`), `tick` pula o Job enquanto há coleta ou ronda (`:226-229`), `step` acha ovelha, anda, tosquia (`:235-288`), sem lã por 600 tiques chama `EmptyFlock.endSearch` que procria, conta busca vazia e na 3ª faz a lã aparecer no baú (`:432-442`; `EmptyFlock.java:28-43`). Abate: `FlockHarvest.step` mata 1 adulto por rodada se sobra acima de `max(meta, 6)` (`FlockHarvest.java:53-58,82-101`).

## 3. Máquina do portão e do animal

```mermaid
stateDiagram-v2
  [*] --> Fechado
  Fechado --> AbertoRegistrado: FencedIn.open (OPENED.put +600)
  Fechado --> AbertoSemRegistro: jogador abre ou OPENED perdido
  AbertoRegistrado --> AbertoRegistrado: holdForDelivery renova +600
  AbertoRegistrado --> PedindoFecho: closeWhenClear ou closeForDelivery (prazo 0)
  PedindoFecho --> Fechado: tick, sem LivingEntity na caixa
  PedindoFecho --> PedindoFecho: LivingEntity no portao, ou chunk descarregado
  AbertoSemRegistro --> Fechado: ShepherdRound.closeIfLeftOpen (1 vez por dia)
```

| de | evento | para | guarda | efeito colateral | arquivo:linha | persistido? |
|---|---|---|---|---|---|---|
| Fechado | `open` | AbertoRegistrado | portão fechado | `OPEN=true`, som, `OPENED.put(+600)` | `fabric/work/FencedIn.java:278-291` | `OPENED` não; bloco sim |
| Aberto | `open` num portão já aberto | igual | `!isClosedGate` | retorna `true` **sem registrar** nem renovar | `FencedIn.java:279-281` | — |
| AbertoRegistrado | `holdForDelivery` | AbertoRegistrado | `open` verdadeiro | renova `+600` | `FencedIn.java:294-296` | não |
| AbertoRegistrado | `closeWhenClear` | PedindoFecho | entrada **existe** | `computeIfPresent(→0)`; sem entrada, nada | `FencedIn.java:312-314` | não |
| PedindoFecho | `tick` (a cada 20 tiques) | Fechado | `now >= prazo`, chunk carregado, nenhum `LivingEntity` vivo na caixa | `OPEN=false`, remove entrada | `FencedIn.java:317-349`; chamado em `StrandedEscape.java:118` | — |
| PedindoFecho | animal ou pastor parado no portão | PedindoFecho | `getEntitiesByClass(LivingEntity)` não vazio | nenhum, sem prazo | `FencedIn.java:333-335` | — |
| AbertoSemRegistro | ronda visita o curral | Fechado | sem entidade na caixa | fecha | `ShepherdRound.java:169-181` | — |

Animal: `walkThrough` abre o portão, amarra o animal a 2 blocos do alvo (`PenTether.hold`, `PenTether.java:23-27`) e navega ou dá o passo direto a menos de 2,5 blocos (`ShepherdPens.java:285-296`); a amarra solta em `PenTether.release` (`abort`, `ENTER` concluído, `EXIT` concluído).

## 4. Fuga do curral (`PenEscape`) e carência (`ShepherdPenGrace`)

```mermaid
stateDiagram-v2
  [*] --> Livre
  Livre --> Cercado: check acha saidas, pastor sem carencia
  Livre --> Livre: pastor em conducao (isHerding), sem saidas, ou na carencia
  Cercado --> Aproximando: Escape criado
  Aproximando --> Pulando: cerca
  Aproximando --> Atravessando: portao
  Aproximando --> Aproximando: proxima saida a cada 400 tiques
  Pulando --> Aproximando
  Atravessando --> Livre: isOut
  Aproximando --> Livre: ultima saida falhou, mede o curral de novo (finish)
  Cercado --> Livre: villager some
```

| de | evento | para | guarda | efeito colateral | arquivo:linha | persistido? |
|---|---|---|---|---|---|---|
| Livre | varredura a cada 20 tiques, 2 grupos | Cercado | cercado, tem saída, `!ShepherdPenGrace.holds`, não está em `HERDS` | `ESCAPES.put`, `WalkOverride.hold`, `StrandedWorkers.strand*` | `PenEscape.java:120-152,182-258` | não |
| Livre | pastor conduz (qualquer fase, inclusive JUMP_OUT) | Livre | `isHerding` | `check` retorna falso: **nunca socorre** | `PenEscape.java:185` | — |
| Cercado | saída falhou (400 tiques ou 3 pulos) | Aproximando | `escape.index++` | próxima saída | `PenEscape.java:293-298,405-443` | não |
| Cercado | todas as saídas falharam | Livre | `index >= exits.size()` | `finish`, `PenLift.failedRound`; mede de novo | `PenEscape.java:414-423` | não |
| Cercado | `isOut` | Livre | no chão, fora do alcance | `finish`, fecha portões | `PenEscape.java:279-291,395-402` | não |
| Livre | carência: pastor com tarefa COLLECT_WOOL RESERVED/EXECUTING dentro | Livre | `since + 600` | `VC_PEN_WORKING started` | `ShepherdPenGrace.java:37-52,73-79` | não |
| Livre | carência vence | Cercado | `now - since > 600` | **remove a entrada**: a próxima chamada abre carência nova | `ShepherdPenGrace.java:53-56` | não |

## 5. Riscos de progresso

| tipo | descrição | arquivo:linha | [FATO]/[HIPÓTESE] | ID do 08 |
|---|---|---|---|---|
| espera sem prazo | `JUMP_OUT` não tem prazo: `step` devolve `!cross(...)` antes das guardas de expediente e prazo; `cross` devolve falso para sempre se `fenceCrossings` volta vazio; o único socorro (`PenEscape`) pula quem conduz. | `ShepherdHerding.java:302-304`; `ShepherdDelivery.java:100-106`; `PenEscape.java:185` | [FATO] no código; [HIPÓTESE] na ocorrência | VC-BUG-0009 |
| deadlock | Dois pastores no mesmo portão: um preso em `JUMP_OUT` (sem prazo) segura o segundo em `LEAD`, que devolve `true` enquanto houver outra coleta em fase de portão, e a coleta ao curral não tem prazo (`!toPen` exclui a guarda). | `ShepherdHerding.java:308-314,405-406` | [FATO] no código; [HIPÓTESE] na ocorrência | novo |
| espera sem prazo | `LEAD` com destino de curral não tem nenhum relógio: `HerdPatience` só roda em `FETCH`, `walking` só é posto ao entrar em `JUMP_IN`, o prazo de `HerdDeadline` e o expediente são ignorados (`!toPen`). Só a perda da guia ou a morte do animal tiram o pastor. | `ShepherdHerding.java:308-314,349-379,419-467`; `HerdDeadline.java:26-34` | [FATO] (decisão da Regra 309); [HIPÓTESE] no efeito | VC-CONFLICT-0020 (parcial) |
| oscilação | `ShepherdPenGrace.holds` expira, apaga a entrada e, na chamada seguinte, `putIfAbsent` abre uma carência nova de 600: o pastor que tosquia dentro alterna "uma passagem de fuga" e 600 tiques de carência. | `ShepherdPenGrace.java:43-56` | [FATO] | novo |
| laço sem progresso | `PenEscape` "nunca dá o aldeão como perdido": esgotadas as saídas, mede de novo e recomeça, com `WalkOverride` preso; o único corte é `PenLift.failedRound`. | `PenEscape.java:47-48,414-423` | [FATO] | VC-TEST-0001 (contexto) |
| estado sem saída | `FencedIn.OPENED` é só memória e a porteira aberta é bloco do mundo: depois de reiniciar o servidor, ou se um teste vizinho chamar `clearAll`, o portão aberto fica sem entrada. `closeWhenClear` vira no-op e só a ronda diária (`closeIfLeftOpen`) o fecha. | `FencedIn.java:73,312-314,352-354`; `ShepherdRound.java:169-181` | [FATO] no mecanismo; [HIPÓTESE] na frequência | VC-TEST-0001 (hipótese 2) |
| oscilação | `FencedIn.open` não renova o prazo de portão já aberto e `tick` fecha quando não há `LivingEntity` na caixa; a vaca a caminho (fora da caixa do portão) vê o portão fechar e a próxima chamada o reabre. | `FencedIn.java:278-284,317-349`; `ShepherdPens.java:285-287` | [HIPÓTESE] | VC-TEST-0001 |
| espera sem prazo | `FencedIn.tick` nunca fecha enquanto houver `LivingEntity` na caixa (o próprio animal ou o pastor parado): sem prazo, o curral fica aberto para o resto do rebanho. | `FencedIn.java:333-335` | [FATO] | novo |
| transição sem validação | `ShepherdRound.start` grava `DONE(hoje)` antes de a ronda andar; se o pastor sai do expediente ou descarrega, a ronda some e o dia fica registrado como feito: ronda perdida até amanhã. | `ShepherdRound.java:94,120-123` | [FATO] | novo |
| item perdido | `FlockHarvest` mata o animal e ignora o retorno de `deposit`; a carne assada pode não caber e a crua já saiu do baú. | `FlockHarvest.java:90-91,116-123,140-147` | [FATO] | VC-BUG-0005 |
| atividade de outro ofício | O pastor assa carne (`cookSurplusMeat`), receita do fundidor. | `FlockHarvest.java:126-147` | [FATO] no código | VC-CONFLICT-0008 |
| transição sem validação | `ShepherdHerding.tick` chama `step` (que altera `herd` e pode chamar `abort`) dentro de `HERDS.entrySet().removeIf`. Hoje `abort` só toca `NEXT_TRY`; qualquer inserção em `HERDS` aí lançaria `ConcurrentModificationException`. | `ShepherdHerding.java:272-283,469-486` | [HIPÓTESE] | fichas (prof-pastor §10) |
| fome | A tosquia fica parada enquanto há coleta ou ronda; coleta sem prazo (acima) significa tosquia sem prazo. | `ShepherdWork.java:226-229` | [FATO] | novo (consequência dos dois primeiros) |
