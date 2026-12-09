# ADR-073 — O mineiro nunca para de minerar

**Estado:** aceita pelo autor em 2026-12-08 (opção C do M1). Regras 421 e 422. Emenda as Regras 54, 119 e 348 e a
ADR-042. Candidata até o próximo jogo. Emendada pela ADR-074 (M3): a escada não desvia de lado, e a ronda de espera é
a ronda dos salões já abertos.

## Contexto

No jogo da 0.4.184 (08-12, taiga, colônia 7e6bb4cf) os 5 mineiros ficaram 98,8% do expediente parados. Não faltava
pedido: a fila teve de 9 a 21 tarefas `COLLECT_STONE` abertas o jogo inteiro, e a meta de pedra tem piso de 64.

Às 00:30:57 o primeiro lance da escada do topo bateu numa pedra que segurava água
(`the only stair is waiting at 640, 47, -367 (holds back water at 640, 47, -368)`). No topo a mina tem uma descida só
(Regra 348). O desvio seco de um painel (`MineStairBypass`, opção C da 0.4.184) não serve na boca. Por isso a escada
passou a esperar a água sumir, e a água não some. Enquanto a escada espera, a fila não entrega coleta de pedra a nenhum
mineiro (`MinerWork.accessAllows`). O log repetiu `assigned 0 tasks` até o fim do jogo, às 03:13.

Havia uma segunda trava. A meta autônoma de pedra (`MineSupply`) só pedia uma pilha por dia e zerava com qualquer obra
aberta, mesmo que a obra não pedisse pedra.

Pedido do autor (08-12): "o mineiro nunca para de minerar [...] ele só ganha a prioridade do material que a obra pede,
mas mesmo sem obra ele segue minerando". Ao escolher a opção C ele acrescentou: "a escolha de um lugar no grafo para
adicionar mais um caminho de grafo tem de ter o comprimento de 3 blocos encostando em uma parede do grafo (para não
criar um segmento por onde só passa um aldeão), sempre mantendo todos os caminhos da mina com 3x3".

## Decisão do autor (opção C)

1. **A escada do topo não espera a água.** Diante da pedra que segura líquido, a ordem é:
   - o desvio seco de um painel (ADR-042, mantido);
   - sem desvio, a vedação da nascente. O enchimento da mina (`MineFill`, que surge sem gastar recurso da vila,
     Regra 54) tapa o líquido fora da passagem, e o líquido dentro da passagem sai. Depois a pedra é cortada;
   - só quando a vedação não resolve a escada espera. Isso acontece com água da vila ou da colônia (Regra 3), ou depois
     de 3 vedações na mesma pedra.
2. **A fila não trava o mineiro.** Enquanto a escada espera, o mineiro cava uma **ronda de espera**: galerias planejadas
   a partir do painel aberto mais perto da pedra travada e, quando ela acaba, dos painéis acima, de 3 em 3 blocos de
   altura. A coleta só fica suspensa quando nenhuma ronda de espera tem pedra.
3. **Boca de 3, sempre** (Regra 422). Toda galeria nova da mina nasce com boca de 3 blocos de largura e 3 de altura,
   encostada inteira numa parede de uma passagem já aberta. Não se abre caminho que encoste na passagem por um bloco só.
   A escada girada no subsolo gira na mesma entrada e não salta para um ponto desligado da mina (`MineStairPoints`).
4. **Sem teto diário.** A meta de pedra pede o que cabe nos baús dos mineiros, com ou sem obra aberta. A obra só dá
   prioridade ao material que pede (Regra 40). O teto de uma pilha por dia (`MineSupply`) sai.
5. **Telemetria.** `VC_MINE_STAIR_SEAL` (pedra, faces vedadas, resultado), `VC_MINE_STAIR_WAIT` (ao começar a espera) e
   `VC_MINE_ROUND ... status=waiting`.

## Consequências

- Uma escada única com água encostada desce, em vez de travar a mina inteira.
- Galerias saem dos patamares e salões, onde há parede aberta de 3; um painel no meio do lance não abre galeria lateral.
- Com os baús dos mineiros cheios, a coleta ainda para, porque não há onde guardar. Quem resolve isso são o
  transbordo (ADR-033) e o M2.
- O teste `theFirstCutWithWaterBehindItIsNotServed` passa a provar a vedação no lugar da espera.

## Verificação

`MineStairSealGameTest` (vedação, água protegida, ronda de espera e fila), `MineGalleryMouthGameTest` (boca de 3), o
`MineFluidGameTest` revisto e os unitários de `MineStairPoints`. No jogo: `VC_MINE_STAIR_SEAL`, nenhum
`assigned 0 tasks` longo com coleta de pedra aberta, e a parcela de trabalho do mineiro no `time_ledger.py`.
