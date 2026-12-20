# Plano da opção C — do jogo da 0.4.279 às versões 0.4.280 a 0.4.286

- **Decisão do autor (2026-12-19):** opção C, a solução estrutural: todos os nove achados, mais a guarda única da
  [ADR-088](../decisions/ADR-088-guarda-unica-de-travamento.md).
- **Estado:** itens 1 e 2 implementados (Regras 572 e 573). O item 2 recebeu a opção B do autor. A perda da memória `HOME` segue em investigação com `VC_BED_LOST`. O próximo item é a ligação da mina do alto, na 0.4.282.
- **Evidência:** [causas](../testing/relatorios/jogo-20261219-1320-causas.md), números do
  [deserto](../testing/relatorios/jogo-20261219-1320-deserto.md) e da [taiga](../testing/relatorios/jogo-20261219-1320-taiga.md).
- **Modelo:** Opus 5.5 com esforço alto, ou o equivalente da tabela do Codex. O `CLAUDE.md` §0.2.2 pede o "ok" do autor na troca
  de etapa.

## Como trabalhar

1. Branch nova a partir da `main` atualizada. Uma versão por item, na ordem abaixo, um commit por versão.
2. Para cada item: teste que falha pela causa certa, correção, teste verde, versão nova, regra nova no `docs/RULES.md`
   (a próxima livre é a **574**) e `CHANGELOG.md`.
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

**Causa provada.** As entradas (-10, 114, 407) e (-4, 114, 406) estão sem ligação no grafo salvo. O prazo de quem ainda anda para a
boca mede a distância até a pedra debaixo da terra, então vence antes de ele chegar.

- A caminhada até a boca é medida até a boca.
- A boca e a casa do mineiro ligam-se à rua, com escada cavada na encosta se preciso (`MineAccess` já cava da vila à boca). Se não
  houver ligação possível, a mina escolhe outra boca.
- **Teste:** boca 40 blocos acima da vila; o mineiro que dorme na vila chega sem largar a tarefa.

## 4. Rua impossível não é tentada de novo à toa — 0.4.283

**Causa provada.** `CityStreets.link` guarda a falha, mas a repete quando qualquer quadrado sujo cruza a caixa da busca. No braço da
ponta, a caixa cobre quase a vila inteira, então toda obra ou nivelamento a suja. E cada ponta que falha tenta ainda os desvios de
lado (`linkArm` com `offset`), por isso as falhas vêm em grupos de 16 (94 das 203 montagens com falha no deserto, 98 de 256 na
taiga).

- A falha guarda onde a busca parou e só volta a ser tentada quando o chão mudar ali, ou uma vez por dia.
- Com a ponta reta falhada e nada mudado, os desvios de lado também não se repetem.
- **Teste:** duas montagens seguidas com um quadrado sujo longe do ponto da falha traçam zero ligações falhas; com o chão mudado no
  ponto, a ligação volta a ser tentada.
- **Aceite no jogo:** `VC_ROAD_TRACES` com menos de 20% de falhas, e `VC_COST_ROADS` abaixo de 100 ms em média.

## 5. O lenhador só recebe árvore aonde chega — 0.4.284

- Antes de dar a tarefa, confere o caminho até a árvore. Sem caminho, ela descansa, e os pontos de encosta também.
- No deserto as árvores ficam a 82 blocos do centro em mediana: o bosque do lenhador (Regra 271) passa a ter prioridade quando a
  floresta está longe.
- **Aceite no jogo:** menos de 25% das tarefas largadas (eram 42 de 46).

## 6. A guarda única — 0.4.285

A [ADR-088](../decisions/ADR-088-guarda-unica-de-travamento.md), em duas partes:

1. Só medir: a guarda conta e escreve `VC_STUCK`, sem agir, ao lado das guardas antigas. Compare com os diários da 0.4.279.
2. Agir: a escada de respostas, um ofício por vez, e a retirada das contas repetidas em `IdleWatch` e `TaskProgressWatch`.

**Teste:** um por buraco da tabela da ADR, e um por quem está parado de propósito (dormindo, na bancada, fora da área ativa).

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
O autor já escolheu a opção C em 19-12-2026: não pergunte A, B ou C de novo.
Retome pelo item 3 do plano (0.4.282), conforme o estado em HANDOFF.md, com o GameTest
que falha antes da correção. Uma versão por item, um commit por versão. Não apague branches nem stashes
e deixe o .mcp.json local fora dos commits.
```
