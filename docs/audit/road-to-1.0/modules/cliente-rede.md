# Ficha — Cliente, interface e rede

**Fase 3 da Operação Road to 1.0.** Commit `5c807933`. Autor da ficha: subagente de leitura; conferência por amostra
registrada em `../19-AUDIT-COVERAGE.md`. Caminhos relativos a `src/main/java/com/villagecolony/`.
Etiquetas: [FATO] (visto no código, com arquivo:linha), [INFERÊNCIA], [HIPÓTESE], [NÃO VERIFICADO].

## 1. Identificação
Nome: Cliente, interface e rede (S2C/C2S, overlays, Mod Menu, conteúdo registrado).
Pacotes: `client/` (14 arquivos), `fabric/network/` (5), `fabric/overlay/` (4), `fabric/content/ModContent`,
recursos `src/main/resources/assets/villagecolony/`.
Classes principais:
- Cliente: `VillageColonyClient` (`client/VillageColonyClient.java:12`), `ClientOverlayState`,
  `ProfessionOverlayRenderer`, `ConstructionOverlayRenderer`, `RoadMapRenderer`, `OverlayDrawing`, `OverlaySprites`,
  `PixelPanelLayout`, `network/ClientProfessionPolicies`, `mixin/WorkerNameplateMixin`.
- Mod Menu: `modmenu/VillageColonyModMenu`, `ProfessionMenuScreen`, `ProfessionDetailScreen`.
- Rede: `ProfessionPolicyNetworking` + 3 payloads + `ProfessionPolicyPayloadCodec`; `OverlaySync`,
  `OverlaySnapshotPayload`, `RoadMapSync`, `RoadMapPayload`.
- Conteúdo: `ModContent` (8 bancadas, `sand_path`, tocha e tocha de parede, 1 BlockEntity, 9 POIs).
Total: ~25 tipos Java + 3 lang + 11 blockstates/modelos + 51 texturas de bloco [FATO por `ls`].

## 2. Objetivo e responsabilidade
Mostrar ao jogador o que a vila faz (painel da profissão sobre o aldeão, estado, obras, mapa de ruas), deixar o
operador ajustar a política de profissões, e registrar os blocos/POIs próprios do mod. **Não é dele:** nenhuma regra de
jogo roda no cliente; o cliente só apresenta (`ClientProfessionPolicies` é "espelho somente de apresentação",
`client/network/ClientProfessionPolicies.java:10`).

## 3. Arquitetura interna
```mermaid
flowchart LR
  S[Servidor] -- OverlaySnapshotPayload 40 tiques --> CO[ClientOverlayState]
  S -- RoadMapPayload por jogador observador --> RM[RoadMapRenderer]
  S -- ProfessionPolicySyncPayload no JOIN --> CP[ClientProfessionPolicies]
  CP -- Request/Update C2S --> S
  CO --> PR[ProfessionOverlayRenderer]
  CO --> CR[ConstructionOverlayRenderer]
  MM[Mod Menu] --> CP
```
Registro dos payloads: `VillageColonyMod.java:197-200` (overlay e mapa, S2C) e `ProfessionPolicyNetworking.java:20-22`
(política, S2C + 2 C2S) [FATO]. O cliente liga os receptores em `VillageColonyClient.java:14-17` [FATO].

## 4. Métodos relevantes
| Método (arquivo:linha) | Quem chama | O que faz | Efeito colateral |
|---|---|---|---|
| `OverlaySync.tick` (`fabric/overlay/OverlaySync.java:~27`) | `END_SERVER_TICK` | A cada `EVERY_TICKS` monta snapshot (workers+badge, obras abertas) e envia a quem `canSend` (:41) | Rede S2C |
| `RoadMapSync.tick` (`fabric/overlay/RoadMapSync.java:~86`) | `END_SERVER_TICK` (:70-74), a cada 40 tiques (:44) | Para cada observador com `canSend`, calcula mapa em volta e envia só se mudou (:99-104) | Rede S2C |
| `RoadMapSync.set` (:~76) | `/vc mae mostrar` | Liga/desliga observador | Envia `NOTHING` ao desligar |
| `ProfessionPolicyNetworking.applyUpdate` (`:32`) | receptor C2S (:28) | Recusa se `!hasPermissionLevel(2)` (:34); senão grava e reenvia a todos | Altera `ProfessionPolicySavedData` |
| `ProfessionPolicyNetworking.sendSnapshot` (`:~49`) | `JOIN` (:24), request C2S | Envia a política **sem** `canSend` (:50) | Rede S2C |
| `ClientOverlayState.replace` (`client/ClientOverlayState.java:~21`) | receptor do cliente | Troca mapas imutáveis de profissão, badge e obras | Só memória do cliente |
| `ClientOverlayState.drawsNameOf` (:~49) | `WorkerNameplateMixin` (`client/mixin/WorkerNameplateMixin.java:~22`) | Esconde a plaquinha Vanilla se o painel desenha o nome | `@ModifyReturnValue` em `LivingEntityRenderer.hasLabel` |
| `ModContent.register` (`fabric/content/ModContent.java:~108`) | `VillageColonyMod.onInitialize` | Registra blocos, itens, BlockEntity da forja, POIs, abas do criativo | Mexe em registros sincronizados |

## 5. Estados
- Cliente: três mapas voláteis em `ClientOverlayState` (profissões, badges, obras), `RoadMapRenderer` com o último mapa,
  `ClientProfessionPolicies.policies` (anulado no `DISCONNECT`, :23) [FATO].
- **`ClientOverlayState.clear()` existe (:54) mas não tem chamador no repositório** (grep) [FATO]. O estado de
  overlay e o mapa de ruas só se renovam no próximo snapshot do próximo servidor.
- Servidor: `RoadMapSync.WATCHERS` (mapa UUID→último payload), `OverlaySync.ticks`; ambos registrados em `ServerMemory`
  (`RoadMapSync.java:41`).

## 6. Entradas e saídas
- Servidor→cliente: `OverlaySnapshotPayload` (lista de workers e obras; `readVarInt` do tamanho vira `new ArrayList<>(size)`
  sem teto, `OverlaySnapshotPayload.java:26-28`), `RoadMapPayload`, `ProfessionPolicySyncPayload`.
- Cliente→servidor: `ProfessionPolicyRequestPayload`, `ProfessionPolicyUpdatePayload` (só aceito de nível ≥2).
- Recursos: `assets/villagecolony/{blockstates,models,textures,lang}`; `lang` com `en_us`, `pt_br`, `pt_pt`, 95
  linhas cada (`grep -c`) [FATO].

## 7. Dependências
Depende de: Fabric API (`networking`, `rendering`, `registry`, `item-group`, `object-builder`), Mod Menu
(`modCompileOnly` e `modLocalRuntime`, `build.gradle:45-46`; `fabric.mod.json` só `suggests`), `core` (política),
`data/save` (política, modo do grafo). Dependem dele: `fabric/command` (`RoadMapSync.set`), `fabric/work` (POIs de bancada).

## 8. Regras
- Regra 3 / ADR-004 §4 (nome sobre a cabeça pelo painel): citada em `WorkerNameplateMixin.java:~15` [FATO].
- Regra 129 (cor do estado): `WorkTime.badgeOf` alimenta o `badge` (`OverlaySync.java:~35`); a pintura no cliente
  [NÃO VERIFICADO].
- Regra 176 (sinalizador `/vc mae mostrar`, operador): `MaeCommand.java:56` com `requires(2)` [FATO].
- AUD-11 (política só por operador): `ProfessionPolicyNetworking.java:12-13,34` [FATO].
- Regra 127 (tocha da colônia): `ModContent.java:~85` [FATO].
- ADR-001..: Mixin novo exige ADR (AGENTS.md); ADR do `WorkerNameplateMixin` = ADR-004 §4 [FATO por javadoc].

## 9. Testes
Unitários: `client/OverlaySpritesTest`, `client/PixelPanelLayoutTest`, `fabric/overlay/RoadMapRunsTest`.
GameTests: `fabric/network/ProfessionPolicyPermissionGameTest`, `fabric/overlay/RoadMapSyncGameTest`.
**Não cobertos [NÃO VERIFICADO]:** renderizadores (`ProfessionOverlayRenderer`, `ConstructionOverlayRenderer`,
`RoadMapRenderer`), telas do Mod Menu, `ClientOverlayState`, codec de `OverlaySnapshotPayload`, `OverlaySync`.
Nada roda um cliente real: os GameTests são de servidor.

## 10. Riscos, problemas e conflitos
1. **Servidor dedicado sem o mod no cliente [INFERÊNCIA].** `fabric.mod.json:19` usa `"environment": "*"`. O mod registra
   blocos e itens próprios (`ModContent.java:~175-176`, `Registries.BLOCK`/`ITEM`), um `BLOCK_ENTITY_TYPE` (:129), POIs e
   payloads. O Fabric sincroniza registros: um cliente Vanilla não deveria ter os ids dos blocos do mod. Conclusão: o
   mod **deve ser instalado no cliente** para entrar sem erro; não há "modo servidor puro". Nenhum teste nem doc que li
   confirma o comportamento exato (kick vs. blocos desconhecidos) [NÃO VERIFICADO em jogo].
2. **Cliente com o mod, servidor sem:** `OverlaySync` e `RoadMapSync` usam `canSend` (`OverlaySync.java:41`,
   `RoadMapSync.java:84,96`), logo são seguros. `ProfessionPolicyNetworking.sendSnapshot` envia sem `canSend`
   (:50), mas só roda em servidor que tem o mod [FATO]. Já cliente Vanilla que passe pelo handshake e receba
   `ProfessionPolicySyncPayload` no `JOIN` [HIPÓTESE, S4] só chegaria a isso se a sincronização de registro permitir.
3. **Estado do cliente não é limpo ao sair do mundo:** `ClientOverlayState.clear()` sem chamador; `RoadMapRenderer`
   idem [FATO]. Efeito: painéis/obras do mundo anterior podem aparecer até o primeiro snapshot do novo [HIPÓTESE, S4].
4. **Payload sem teto de tamanho:** `readVarInt` → `ArrayList(size)` (`OverlaySnapshotPayload.java:26-28`); como é S2C de
   servidor confiável, o risco é baixo, mas servidor malicioso alocaria memória [HIPÓTESE, S4].
5. **Segurança do C2S:** a recusa por nível 2 existe (:34) e tem GameTest; `Request` não exige nível (só devolve
   o que `JOIN` já devolve) [FATO]. Sem limite de taxa para `Request` [HIPÓTESE, S4].
6. **Mixin client-only** (`villagecolony.client.mixins.json`, `required: true`, `defaultRequire: 1`): se o alvo
   `hasLabel` mudar, o cliente quebra na carga; sem teste de cliente [INFERÊNCIA].
7. **Localização:** três `lang` com a mesma contagem (95 linhas) mas não conferi se as chaves são idênticas
   [NÃO VERIFICADO]. Mensagens de comando (`/vc`) são `Text.literal` em português, fora do `lang`
   (`BlockCommand.java:45-71`, `SnapshotCommand.java:96-121`) [FATO]. Logo um cliente `en_us` vê texto em pt-BR.
8. **Texturas:** as 8 bancadas têm 6 faces cada (48 PNG) + `colony_torch` + 2 de `sand_path`; modelo de item
   `colony_wall_torch` não existe (e não deveria, item único) [FATO por `ls`]. Falta verificar blockstate × textura
   um a um [NÃO VERIFICADO].
9. Mod Menu opcional: `suggests` em `fabric.mod.json`; a tela só abre com Mod Menu instalado [FATO].
   Não existe outro atalho de UI para a política [INFERÊNCIA por ausência em `client/`].

## 11. Limitações desta ficha
Não li os renderizadores nem as telas por dentro (só tamanho e entrada). Não abri `OverlayDrawing`, `OverlaySprites`,
`PixelPanelLayout`. Não conferi chaves de `lang`. Não testei cliente Vanilla em servidor com o mod. O comportamento do
Fabric registry sync com cliente sem o mod é inferência de conhecimento geral, não observação.

## 12. Critérios de aceitação para a 1.0 (proposta)
1. Documentar no README se o mod é exigido no cliente; teste manual: cliente Vanilla 1.21.1 em servidor dedicado com o mod,
   resultado registrado em `docs/`.
2. `ClientOverlayState.clear()` e o mapa de ruas são limpos ao sair do mundo (`ClientPlayConnectionEvents.DISCONNECT`),
   conferido em playtest.
3. `en_us`, `pt_br` e `pt_pt` têm o mesmo conjunto de chaves (script de comparação em `tests/`).
4. `ProfessionPolicyPermissionGameTest` continua verde e cobre também `Request` de jogador sem permissão.
5. Teto de elementos no codec de `OverlaySnapshotPayload` e `RoadMapPayload`, com teste unitário de payload truncado.
