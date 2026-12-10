# 13 — Compatibilidade

**Fase 11 da Operação Road to 1.0.** Data: 2026-12-02. Escolha do autor: 🅲. Código igual ao de `5c807933`.
Segurança, supply chain e publicação ficam no [16](16-SECURITY.md).

## Mixins contra o Minecraft 1.21.1

Detalhe em [evidence/2026-12-02-mixins-1211.md](evidence/2026-12-02-mixins-1211.md).

- [FATO] **As 17 injeções dos 12 mixins existem no 1.21.1** com o descritor certo. Foram conferidas por `javap` no JAR
  Yarn `1.21.1+build.3`, uma a uma, incluindo o `@At` (INVOKE, HEAD, RETURN, TAIL). O orquestrador repetiu a conferência
  em duas delas: `MeetVillagerTask.method_47116` e `LandPathNodeMaker.getJumpOnTopNode`.
- O MCP `validate-mixin` acusou 4 métodos como "não encontrado": `getSuccessors`, `setVillagerData`, `loot` e
  `setBlockState`. Os quatro existem no JAR, então é falso positivo da ferramenta. A memória do projeto já registrava
  esse limite.
- Cada `@At` por INVOKE casa com exatamente uma chamada no método alvo.
- O `latest.log` do jogo da 0.4.155 não tem nenhum erro de mixin.
- `method_47116` é um lambda sintético. É estável no 1.21.1, mas **muda de número em outra versão do Minecraft**.
- Todos os mixins usam `required: true` e `defaultRequire: 1`. Se outro mod remover o alvo, o jogo **não abre**:
  `InvalidInjectionException` na carga.

## Conflito com outros mods (INFERÊNCIA, sem teste)

| Risco | Mods | Alvo |
|---|---|---|
| O cache de caminho do Lithium pode ignorar o `setReturnValue` no RETURN | Lithium | `LandPathNodeMaker.getNodeType` e `getJumpOnTopNode` |
| Geração em paralelo exige que `VillageGround.shape` e `RoadRegionEvents.changed` sejam seguros entre threads | C2ME, ModernFix | `ChunkGenerator.generateFeatures`, `WorldChunk.setBlockState` |
| `@ModifyVariable` em HEAD reescreve o dado do aldeão antes de outros mods lerem | MCA e mods de aldeão | `VillagerEntity.setVillagerData`, `initBrain`, `loot` |
| `setReturnValue(false)` em HEAD esconde a chamada de mods de spawn | mods de spawn | `HostileEntity.canSpawnInDark` |
| Mixins de caminho agem em todo mob | qualquer mod de mob | `MoveToTargetTask`, `LandPathNodeMaker` |

O jogo do autor tem 89 mods, dos quais 15 são principais. **Nenhum é dos de risco alto** (não há Lithium, C2ME, ModernFix
nem mods de aldeão). Litematica e malilib têm risco médio-baixo porque mexem em `WorldChunk.setBlockState`.

## Versões

- [FATO] O jogo do autor roda o **Fabric Loader 0.17.2**. O projeto compila e testa com o **0.19.3**. O `fabric.mod.json`
  aceita `>=0.16.0` (VC-REL-0004). A versão que o jogador usa de fato não passa pela bateria.

## Servidor dedicado e cliente

- [FATO] **O servidor dedicado com o mod sobe e roda.** As duas simulações de 2026-12-02 (planície e deserto) usam o
  servidor dedicado de desenvolvimento. Subiram em 6 s e rodaram 2 dias de jogo **sem nenhuma exceção Java**.
- [INFERÊNCIA] **O mod é obrigatório no cliente.** Ele registra 9 blocos com item, 2 tochas, um BlockEntity e 9 POIs.
- **Não automatizado:** um cliente entrando no servidor (Vanilla, Fabric sem o mod, Fabric com o mod), jogador sem
  permissão de operador e dois jogadores. Roteiro para o autor em [tests/roteiro-cliente.md](tests/roteiro-cliente.md).
