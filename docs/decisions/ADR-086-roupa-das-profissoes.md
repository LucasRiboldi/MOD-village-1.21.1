# ADR-086 — A roupa de cada profissão é uma camada do cliente

**Estado:** decisão do autor em 2026-12-18, opção B da pesquisa `docs/research/2026-12-18-visual-das-profissoes.md`.
Regra 537. Emenda a ADR-004 §3 (um mixin de cliente).

## Evidência

O trabalhador do mod tem ofício Vanilla `NONE` (ADR-029), e por isso o jogo só desenha a roupa do bioma nele. Ninguém
distinguia um mineiro de um pastor sem ler o painel. O cliente já recebe a profissão de cada trabalhador a cada segundo,
no retrato do painel (`OverlaySnapshotPayload`).

## Decisão

1. **Camada pela Fabric API.** `ProfessionClothingLayer` entra no desenhista do aldeão por
   `LivingEntityFeatureRendererRegistrationCallback` e desenha uma textura de 64 × 64, no molde do aldeão, por cima da
   roupa do bioma. Nenhum pacote novo: a profissão vem do painel.
2. **Um mixin de cliente.** `BiomeHatMixin` troca, em `VillagerClothingFeatureRenderer.render`, o tipo de chapéu do ofício
   por `FULL` quando o aldeão usa roupa do mod. O próprio jogo esconde então a cabeça da roupa do bioma. Nada é cancelado
   nem copiado, e a decisão mora em `ProfessionClothing.dresses`.
3. **As texturas saem de script.** `scripts/make_profession_clothes.py` desenha, e `scripts/preview_profession_clothes.py`
   mostra sobre o modelo. Ajuste de arte se faz no script.

## O que não foi escolhido

- **`VillagerProfession` própria:** o jogo desenharia sozinho, mas tiraria o ofício de quem não tem estação de trabalho e
  desfaria a ADR-029.
- **Dado preso ao aldeão, peças 3D e roupa do zumbi (opção C):** API experimental e mais arte, sem ganho que a B não dê.

## Consequências

- O jogador sem o mod continua vendo só a roupa do bioma.
- O aldeão que vira zumbi perde a roupa do ofício.
- Conferido em 18-12 num cliente de produção isolado, com e sem Sodium 0.8.13-beta.2, Iris 1.8.14-beta.1 e o shader
  Complementary Reimagined r5.9.3 com Euphoria Patches: ver a imagem na pasta da pesquisa.
