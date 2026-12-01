# Formato do registro de conflito (fase 6)

Cada conflito investigado vira um bloco com este cabeçalho e estes campos. O ID local tem a forma `CF-<grupo>-NN`; a
consolidação no `07-CONFLICT-MATRIX.md` liga cada um a um `VC-CONFLICT-NNNN` do `08-FINDINGS.md`.

```markdown
### CF-<grupo>-NN — <título curto>

- **Sistemas:** A × B
- **Estado compartilhado:** o que os dois leem ou escrevem (bloco do mundo, registro, memória do Brain, baú…)
- **Condições:** quando acontece
- **Fluxo:** passo a passo, com arquivo:linha
- **Evidência:** [FATO] código lido / [HIPÓTESE] / [FALSO POSITIVO] e por quê
- **Impacto:** o que o jogador vê ou o que se perde
- **Severidade proposta:** S0–S4
- **Como reproduzir:** cenário de GameTest ou de jogo (curto)
- **Invariante violado:** qual
- **Quem decide:** código (defeito) ou autor (regra de produto)
- **Correção proposta:** a menor, sem implementar
- **Teste necessário:** o GameTest ou unitário que falharia hoje
- **Já registrado:** VC-… do 08, ou "novo"
```

Regras:

- Toda afirmação com arquivo:linha. Caminhos relativos a `src/main/java/com/villagecolony/`.
- Investigar não é confirmar. Um cenário que o código já protege vira [FALSO POSITIVO], com a linha da proteção.
- Um cenário do pedido que não tem conflito também é registrado, com uma linha dizendo por quê.
