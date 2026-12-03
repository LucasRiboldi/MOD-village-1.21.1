# ADR-066 — O centro da vila é o lugar do sino, e o telhado fica fora do alcance

**Estado:** aceita pelo autor em 2026-12-02 (G1, opção 1D do jogo de 12-02 na 0.4.155, "sim aprovo, desenvolva").
Emenda a ADR-003 (Emenda 10) e a Regra 141. Regras 393 e 394. Candidata até o próximo jogo.

## Contexto

No jogo de 12-02 (mundo "Novo mundo", colônia f0823b3b), a primeira medida da caixa (Regra 141) levou o centro para o
meio da caixa, com a altura antiga: 1398,70,243, dentro de um morro, debaixo de uma construção de pedregulho musgoso da
vila gerada. A cadeia que se seguiu:

1. `ReachMap.startOf` não achou chão a ±2 blocos do centro e caiu no topo do mapa de alturas: o telhado, na altura 85.
2. O mapa de alcance dizia "0 de 13 lugares alcançáveis" — falso alarme.
3. `MineAccess.nearestReachable` escolheu uma célula do telhado como acesso da mina.
4. O mineiro foi até lá; o `DetourWalker` pôs degraus de pedregulho (46 + 41 colunas novas no terreno), e o
   `RoofDescent` registrou 5 `VC_ROOF_LOOP`.

O sino já existia: dois, em 1361,71,251 e 1369,71,251 (registros `MEETING` do arquivo de POI). Das 32 peças de centro das
vilas do Minecraft 1.21.1, 31 têm sino; só a `taiga_meeting_point_2` (zumbi) não tem, e duas têm dois.

## Decisão do autor

1. **O centro é o lugar do sino** (Regra 393). Na adoção, antes da primeira medida, o centro vai para o sino e fica
   marcado como fixo (`Colony.anchorAtBell`); a medida e a sonda não o movem mais. Se o jogador quebrar o sino, o centro
   fica onde estava.
2. **Com dois sinos**, vale o mais perto do meio das camas (`BellCenter.bellFor`), a até 32 blocos.
3. **Sem sino**, o mod põe um no chão natural ou na rua livre a céu aberto mais perto do meio das camas, a até 12 blocos
   (`BellCenter.placeBell`, `VC_BELL_PLACED`). É exceção à Regra 364, como a casa fundadora.
4. **Migração uma vez:** a colônia gravada antes desta regra lê `bellCenter = false` e é ancorada na próxima adoção
   (`VillageBoundsSave`, `VC_BELL_CENTER`).
5. **O telhado nunca é origem nem célula do mapa de alcance** (Regra 394): `ReachMap.isRoof` = céu aberto e
   `RoofDescent.onARoof`. A queda do `startOf` não aceita telhado, e o passo do mapa não entra nele.

## Consequências

- O centro deixa de andar com a caixa; o alcance da obra (Regra 141, `ConstructionPlanner.reachOf`) continua contando do
  centro ao canto mais longe da caixa.
- Uma passarela artificial suspensa a céu aberto, com queda em volta, conta como telhado e fica fora do mapa de alcance.
  Rua sobre chão, doca rente à água e piso interno não mudam.
- Os degraus que já estão no mundo (memória só da sessão, Regra 377) não somem com esta regra: isso é o G2, ainda sem
  escolha.

## Verificação

- `ColonyBellCenterTest` (5 casos), `BellCenterGameTest` (3), `ReachMapGameTest` (2 novos). Sem a correção, 2 unitários e
  3 GameTests falham.
- No jogo: `VC_BELL_CENTER` uma vez por colônia, `moved=true` na migração; nenhum `VC_ROOF_LOOP`; o mapa de alcance sem
  "0 de N".

## Emenda — os degraus do desvio (G2 🅲, 2026-12-02, Regra 395)

1. A lista dos degraus de fuga (Regra 377) vai para o save do Overworld (`TemporaryStepsSavedData`); ao abrir o mundo,
   volta para a memória, e o degrau de antes sai depois do dia como os outros.
2. O desvio (`DetourWalker.plan`) recusa o plano que termina num telhado, ou que passa por um saindo do chão
   (`VC_DETOUR_ROOF_REFUSED`). Quem já está no telhado passa por ele para descer. O "chão" é o do telhado da Regra 394,
   não "só chão natural": o piso de pedregulho da mina e a tora do lenhador continuam destinos.
3. Toda pedra criada sem sair do baú (desvio e piso da descida) vai para o log (`VC_STONE_CREATED`, com sistema, motivo
   `no_chest` ou `chest_empty` e total) e para o diário dos blocos (`StoneCreated`).
4. "A céu aberto" no `ReachMap.isRoof` passou a ser nada acima no mapa de alturas: a luz do céu só se atualiza depois, e
   um corredor recém-tampado ainda parecia aberto.

Os degraus que já estavam no mundo antes da 0.4.157 não estão no save e ficam.
