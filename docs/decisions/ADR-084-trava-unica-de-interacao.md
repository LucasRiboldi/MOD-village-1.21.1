# ADR-084 — Trava única de interação no expediente, com interruptor

**Estado:** decisão do autor em 2026-12-16, opção C ("aplicar o C, mas preparar um futuro gatilho de desligar esta
ação"). Regra 501. Emenda a Regra 219 e completa as Regras 429 e 464. Aplica a ADR-004.

## Evidência

Leitura do código em 16-12, a partir da pergunta do autor: "é garantido que nenhum aldeão interage com outro aldeão
durante o horário de trabalho?". Não era:

- `IdleRoutine` (Regra 219) mandava o ocioso visitar o vizinho mais próximo e olhar para ele, contra o pedido de 09-12
  de que ninguém vá encontrar outro fora da reunião.
- `LookAtMobTask` do jogo vira a cabeça para aldeões a até 8 blocos, também em WORK. Em IDLE (0 a 2.000), o
  `GoTowardsLookTargetTask` anda até quem está sendo olhado.
- A conversa e o namoro já eram barrados na busca, mas cada um no seu lugar.

## Decisão

1. **Uma trava, antes do cérebro.** `WorkFocus.beforeBrain` roda no começo do `mobTick` e larga o que aponta para outro
   aldeão: `LOOK_TARGET`, `WALK_TARGET`, `INTERACTION_TARGET` e `BREED_TARGET`. O olhar posto num tique é largado no
   seguinte, antes de a cabeça virar e antes de a caminhada o ler.
2. **Nenhum mixin novo.** A chamada entra no `@Inject` que o `VillagerEntityMixin` já tem no `mobTick` (ADR-080). Um
   mixin por tarefa do jogo foi recusado: cobriria só as tarefas conhecidas, e não o que outro mod escrever.
3. **Quem:** o adulto da colônia, dos dois lados. O de fora também não procura quem trabalha. Crianças entre si e os de
   fora entre si seguem o jogo.
4. **Quando:** no expediente (`WorkClock.isWorkTime`, 0 a 10.000). A conversa continua só na reunião (Regra 429).
5. **O interruptor é a regra de jogo `villageColonyWorkFocus`**, ligada de fábrica e salva no mundo pelo próprio jogo.
   `WorkFocus.isOn` é o único lugar que a lê. Um botão, comando ou evento futuro só precisa mudar essa regra de jogo.
   Desligada, olhar, visita, conversa e namoro voltam a qualquer hora. Continuam valendo, ligada ou não, "cada povo com
   o seu" (Regra 429) e a proibição de namoro na mina (Regra 475).

## Fora do escopo

- O jogador, os golens e os animais: a venda, a cura do clérigo e o rebanho não mudam.
- Disputa e cessão de bancada do jogo (`WorkStationCompetitionTask`, `TakeJobSiteTask`): mexem no posto de trabalho, sem
  um aldeão ir até o outro.
- Empurrão de corpo e passagem pela mesma porta: é física, não interação.

## Consequências

- O passeio do ocioso tem três destinos: bancada, baú e rua.
- A busca do jogo por alguém para olhar repete mais vezes. O efeito no `VC_COST` só o próximo jogo mede.
