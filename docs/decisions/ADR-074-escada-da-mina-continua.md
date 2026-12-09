# ADR-074 — A escada da mina é contínua e nunca é destruída

**Estado:** aceita pelo autor em 2026-12-08 (opção C do M3). Regra 423. Emenda a Regra 254, a Regra 421, a ADR-042
(D1 e as rondas das D2/D7) e a ADR-073. Candidata até o próximo jogo.

## Contexto

Pedido do autor no jogo da 0.4.184 (08-12): "as escadarias nunca podem ser destruídas, e as curvas e laterais precisam
ser criadas só 2 blocos depois do fim da escada, de modo que a escada seja contínua e toda ela, do início ao fim, tenha
3 blocos de largura".

O código fazia três coisas contra isso:

1. **Galerias no meio da escada.** A cada 20 blocos de descida a ronda saía de um painel aberto da escada
   (`MineRounds.next`, `MineRound.INTERVAL`) e cortava a parede dela. A ronda de espera da Regra 421 fazia o mesmo.
2. **Curvas estreitas.** O patamar de cada dobra do caracol (Regra 254) vinha no fim da ordem do ramal, depois do salão.
   Até lá, cada dobra tinha menos de 3 de largura.
3. **Desvio de lado.** Diante de água, a escada desviava um painel para o lado (`MineStairBypass`, ADR-042 D1/D5/D9),
   e o caminho deixava de ser uma escada reta.

## Decisão do autor (opção C)

1. **Galerias só do salão.** A ronda sai do meio de uma parede de salão aberto do ramal zero, para fora dele, uma parede
   de cada vez, na ordem de `Side.values()`. Nenhuma ronda sai de degrau. Nenhuma célula de galeria fica a menos de
   2 blocos de célula de escada na mesma altura (`MineStairZone.CLEARANCE`). A boca de 3 da Regra 422 continua valendo.
2. **Patamar logo depois do lance.** Antes do lance seguinte, o mineiro abre o patamar da dobra que o lance já passou
   (`MineStairKeeper.dueLanding`). A numeração da mina não muda: o patamar só sai da fila mais cedo.
3. **Sem desvio de lado.** A escada única veda a nascente e segue reta (Regra 421). Os desvios gravados em saves antigos
   continuam valendo pelo `MineGraph`, mas nenhum novo é planejado.
4. **Escada protegida e consertada.** A cada 200 tiques a escada já cavada é conferida (`MineStairKeeper.check`). O degrau
   sem piso (ar ou líquido) recebe o enchimento da mina (Regra 54). O bloco de rocha que surgiu no caminho vira o próximo
   corte do mineiro, antes de qualquer outro.
5. **Telemetria:** `VC_MINE_STAIR_CHECK mine= floors= filled= blocked= rule=423` quando acha algo;
   `VC_MINE_ROUND depth=hall ... rule=423` para cada ronda de parede.

## Consequências

- A ronda de espera da Regra 421 passa a ser a ronda dos salões já abertos. Nos dois primeiros níveis, enquanto a
  escada espera no primeiro caracol, não há salão acima e o mineiro fica parado. Isso só acontece com água da vila ou da
  colônia, porque a outra água a escada veda.
- Cada salão dá até 4 galerias, uma por parede, de até 18 blocos. O M2 (mais área minerada) parte daqui.
- A ronda deixa de existir nos ramais 1 a 3 e nos degraus; só o ramal zero tem salões com ronda.
- Testes: `MineStairKeeperGameTest` (patamar e conserto), `MineRoundGameTest`
  (`onlyTheOpenHallStartsARoundAwayFromTheStair`, `aGalleryStopsTwoBlocksShortOfTheStair`), `MineFluidGameTest`
  (`theStairSeals*InPlaceInsteadOfShifting`) e `MineWaitingRoundGameTest`.
