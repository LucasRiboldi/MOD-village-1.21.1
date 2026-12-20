# Plano da opção C — do jogo da 0.4.279 às versões 0.4.280 a 0.4.286

- **Decisão do autor (2026-12-19):** opção C, a solução estrutural: todos os nove achados, mais a guarda única da
  [ADR-088](../decisions/ADR-088-guarda-unica-de-travamento.md).
- **Estado:** itens 1 a 7 implementados (Regras 572 a 578). Os itens 2 a 7 receberam a opção B do autor. A confirmação no próximo playtest tem cenários no [TODO](../../TODO.md). A perda da memória `HOME` segue em investigação com `VC_BED_LOST`.
- **Evidência:** [causas](../testing/relatorios/jogo-20261219-1320-causas.md), números do
  [deserto](../testing/relatorios/jogo-20261219-1320-deserto.md) e da [taiga](../testing/relatorios/jogo-20261219-1320-taiga.md).
- **Modelo:** Opus 5.5 com esforço alto, ou o equivalente da tabela do Codex. O `CLAUDE.md` §0.2.2 pede o "ok" do autor na troca
  de etapa.

## Como trabalhar

1. Branch nova a partir da `main` atualizada. Uma versão por item, na ordem abaixo, um commit por versão.
2. Para cada item: teste que falha pela causa certa, correção, teste verde, versão nova, regra nova no `docs/RULES.md`
   (a próxima livre é a **578**) e `CHANGELOG.md`.
3. Antes de editar, rode `./gradlew.bat build`. Depois de cada item, rode os GameTests do sistema. No fim, rode o Sentinela `full`.
4. As guardas mexem com a hora do mundo: use `Arena.holdWorkTime` nos GameTests longos e desligue a IA de quem não é do teste.

## 1. Ninguém fica preso por não ter cama — 0.4.280

**Causa provada.** `NightHome.check` desiste com `bed.isEmpty()` e com `WorkTargets.isLeadingAnimal`. `ShepherdHerding.step` não tem
prazo nem expediente quando `toPen` é verdadeiro (Regra 309).

- À noite, quem não tem cama e está parado fora da vila vai a lugar seguro (`BedTeleport.toSafety`, que já cai no centro).
- A fase `LEAD` ganha prazo. Vencido, o animal fica amarrado na cerca mais perto e o pastor volta a ser resgatável.
- **Investigar antes de corrigir:** por que a memória `HOME` some. No save, seis dos sete presos do deserto não têm cama, com 27
  aldeões para 23 camas. Suspeitas: o jogo apaga a casa quando a cama está ocupada por outro; duas pessoas com a mesma cama; troca de
  casa em `HomeMove`, `MineWorkSites` ou `BuilderHome`. Registre cada perda com motivo (`VC_BED_LOST`) e só corrija a causa provada.
- **Teste:** aldeão sem cama, murado longe do centro, sai na primeira noite; pastor com a ovelha na corda numa beirada sem caminho
  larga no prazo.
- **Aceite no jogo:** ninguém parado no mesmo lugar por mais de um dia.

## 2. O mineiro não fica em laço — 0.4.281

**Causa provada.** Em `MinerSteps.step`, `down.isPresent()` zera `job.lease` e `job.stalled`, e o outro lado zera `job.descent`. Com
um degrau de 2 blocos, de cima vale um lado e de baixo vale o outro; nenhum prazo vence. Lugar do caso: -12, 76 a 78, 404 a 411.

- Um prazo só, que continua contando quando a ordem muda de descer para ir à pedra.
- Corredor entupido por areia ou cascalho que caiu é limpo antes de seguir; degrau de 2 blocos vira degrau de 1.
- O ramal de quem não avança é liberado. Hoje `Mine.branchesOpenNow` devolve 1 nesse nível, e os outros dois mineiros esperam.
- **GameTests:** areia e cascalho saem da passagem, um degrau de pedra baixa quando há espaço previsto no desenho, e o segundo mineiro recebe o único ramal quando o primeiro alterna as ordens sem progredir.
- **Aceite no jogo:** mineiro do deserto acima de 60% de trabalho. Na taiga, ele já está em 85,8%.

## 3. A mina do alto tem caminho — 0.4.282

**Causa provada.** As entradas (-10, 114, 407) e (-4, 114, 406) estavam sem ligação no grafo salvo. Na bancada, a rua não traçava o
degrau nem reconhecia o pátio da mina depois que ela descia de nível. No meio da subida, a altura também podia fazer o mineiro
receber uma ordem para o subsolo enquanto ainda caminhava ao ar livre.

- A Regra 573 mede a caminhada até a boca. A Regra 574 liga a casa e o arco à rua. O Zelador pode baixar um degrau de terra com
  piso firme e o mineiro sobe em trechos caminháveis.
- **GameTest:** arco 40 blocos acima da vila. O mapa registra a falta de acesso antes do calçamento. Quando a bancada calça a rua,
  o aldeão segue pela superfície e chega com a mesma tarefa.
- **Pendente:** verificar o calçamento pelo Zelador em jogo e cobrir a escolha de outra boca quando nenhuma ligação é possível.

## 4. Rua impossível não é tentada de novo à toa — 0.4.283

**Causa provada.** `CityStreets.link` guarda a falha, mas a repete quando qualquer quadrado sujo cruza a caixa da busca. No braço da
ponta, a caixa cobre quase a vila inteira, então toda obra ou nivelamento a suja. E cada ponta que falha tenta ainda os desvios de
lado (`linkArm` com `offset`), por isso as falhas vêm em grupos de 16 (94 das 203 montagens com falha no deserto, 98 de 256 na
taiga).

- A Regra 575 guarda a coluna recusada mais perto da chegada. A rua e os desvios só voltam a tentar se o chão observado mudar
  ou no próximo dia do jogo.
- **GameTest:** uma mudança distante gera zero buscas novas. Uma mudança no mesmo quadrado do mapa deixa as buscas falhas
  em repouso se o obstáculo continua igual. A vila tenta outra vez no dia seguinte e quando o muro abre no mesmo dia.
- **Aceite no jogo:** `VC_ROAD_TRACES` com menos de 20% de falhas, e `VC_COST_ROADS` abaixo de 100 ms em média.

## 5. O lenhador só recebe árvore aonde chega — 0.4.284

- Opção B, Regra 576. Antes da reserva do tronco, confere um lado de corte ou o primeiro trecho de uma viagem longa. Sem caminho, deixa o tronco inteiro em espera por 600 tiques e mantém o pedido para a próxima árvore.
- No deserto, as árvores ficavam a 82 blocos do centro em mediana. O lenhador busca uma árvore madura do bosque próximo antes de iniciar uma caminhada longa.
- `LumberjackDetoursGameTest` reproduz a escolha da árvore isolada. Confere a pausa do tronco todo e a reserva da outra árvore pelo lado acessível com o mesmo pedido.
- **Aceite no jogo:** menos de 25% das tarefas largadas (eram 42 de 46).

## 6. A guarda única — 0.4.285

A opção B do autor aplica a [ADR-088](../decisions/ADR-088-guarda-unica-de-travamento.md) em duas partes.

1. Reproduzir o vai e volta e conferir que `VC_STUCK` registra o travamento e respeita uma pausa normal de sono.
2. Agir só no mineiro. Refazer o caminho e, se continuar preso, deixar o alvo em espera com a tarefa ainda reservada.

**Teste.** `VillagerStuckGameTest` cobre o vai e volta, o sono, a chegada pelo caminho refeito e a pausa do alvo bloqueado. O playtest no deserto orienta a próxima profissão e os demais degraus.

## 7. Serviço para quem está sem pedido — 0.4.286

- **Pedreiro:** sem pedido que ande, prepara estoque do próprio ofício até a reserva (Regra 340). O pedido de vaso de flor sem tijolo
  não aparece como bloqueio se não há argila.
- **Taiga:** estante espera cana-de-açúcar e vidro espera areia. Achar a fonte no bioma ou declarar o surgimento em `VC_SUPPLY`.
- **Curral pequeno vazio** (-24, 85, 342 no deserto): o Zelador não entra nele, ou sai pelo portão na primeira vez.
- Nenhuma profissão assume serviço de outra.

## Fim do ciclo

1. Sentinela `full`, `sentinel_analysis.py`, `rule_coverage.py`, `rules_to_readme.py` e `python -m unittest discover -s tests`.
2. `remapJar`, `bash scripts/install-mod.sh`, cópia em `downloads/` e SHA-256 igual nas três cópias, com o Minecraft fechado.
3. Atualizar `STATE.md` (teto de 150 linhas), `HANDOFF.md`, `TODO.md` e `CHANGELOG.md`.
4. PR para a `main`. O autor já pede Auto-fix em todo PR e autoriza o merge com a CI verde; release só com pedido.
5. Pedir o jogo em **um mundo por vez**: dois jogos abertos juntos gravam no mesmo `latest.log`.

## Prompt para o próximo agente

```text
Continue o Village Colony em C:\Users\lucas\Desktop\MOD-village-1.21.1. Responda em português simples.
Leia HANDOFF.md (primeira seção), docs/agentes/Como-trabalhar-com-o-autor.md, STATE.md (60 linhas),
docs/technical/Plano-0.4.280-opcao-C.md e docs/decisions/ADR-088-guarda-unica-de-travamento.md.
O autor escolheu a opção C para o ciclo em 19-12-2026. A 0.4.286 fecha as correções previstas.
Retome pelo teste de jogo da candidata, conforme o estado em HANDOFF.md. Cruze `VC_BED_LOST`
com as notas e o save antes de corrigir a causa da perda da cama. Não apague branches nem stashes
e deixe o .mcp.json local fora dos commits.
```
