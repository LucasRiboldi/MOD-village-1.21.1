# 12 — Integridade do save

**Fase 9 da Operação Road to 1.0.** Data: 2026-12-02. Escolha do autor: 🅲, que inclui o relatório, as sondas executadas
e um roteiro de jogo. Código de produção igual ao de `5c807933`.

## Como foi feito

1. **O que já se sabia:** a ficha [modules/persistencia.md](modules/persistencia.md) (o que vai para o save, o que é
   reconstruído do mundo e o que se perde) e [conflicts/persistencia-dono.md](conflicts/persistencia-dono.md) (13
   cenários de save e o dono de 22 estados).
2. **Sondas executadas.** Seis testes de auditoria ficam em `scripts/audit/probes/save/` e não entram na bateria. Um
   subagente os escreveu e rodou num worktree descartável. Depois o orquestrador rodou de novo, no repositório principal:

   ```bash
   bash scripts/audit/check-save-integrity.sh   # relatório em build/audit/save-integrity.txt
   ```

   O script copia as sondas para `src/test/java/com/villagecolony/audit/save/`, roda `gradle test` e apaga a pasta na
   saída. Ele segue o mesmo padrão do `check-nbt-migration.sh`. Sonda que prova um defeito falha de propósito, e o
   script sai 0 quando a falha é a esperada.
3. **Roteiro de jogo** para os casos que exigem fechar e abrir o mundo: [tests/roteiro-save.md](tests/roteiro-save.md).

## Resultado das sondas (execução independente, 2026-12-02)

| Sonda | Descoberta | Espera | Resultado |
|---|---|---|---|
| `SaveVersionProbe` | VC-SAVE-0004 | falhar | **[CONFIRMADO]** Um save de versão futura (`saveVersion = 2`) regravado volta como **1**, e o **campo desconhecido é apagado**. Abrir um mundo novo com um JAR velho destrói o que o JAR novo gravou |
| `MergeTwoOpenProbe` | VC-CONFLICT-0012 | falhar | **[CONFIRMADO]** Depois da fusão a sobrevivente fica com **2 obras abertas**, o que o `register()` proíbe, e **uma obra pendente some sem registro nem aviso** (esperado 2, veio 1) |
| `ResetAllProbe` | VC-BUG-0012 | falhar | **[CONFIRMADO]** Um resetter que lança impede os seguintes, e `resetAll` propaga a exceção. Estado estático do mundo anterior pode passar para o próximo |
| `RoundTripProbe` | caracterização | passar | **passou.** Colônias, trabalhadores com e sem ofício, obra pendente com peça adiada, construções terminadas e inacabadas, mina e traços voltam iguais. Só o `lifecycle` volta sempre DORMANT, de propósito (`ColonySaveReader:261`) |
| `UnversionedStatesProbe` | VC-SAVE-0001 | passar | **passou.** Os 5 estados sem versão não lançam: com NBT vazio voltam ao padrão. Mas uma **chave desconhecida some ao regravar** e um **tipo errado vira o padrão em silêncio**, sem nenhum aviso |
| `MineShapeProbe` | caracterização | passar | **passou.** Com outra versão de forma (`SHAPE` diferente de 9), a mina volta e só os cortes zeram (`cuts = [0, 0, 0, 0]`). A chave antiga `cut` fica no NBT e é ignorada |

**Limites das sondas.** Elas exercitam a leitura e a escrita do NBT e a fusão em memória, sem mundo. Não provam o
efeito em jogo. Em especial, não verificam se uma fusão com duas obras abertas acontece no jogo real; isso é o cenário
R3 do roteiro.

## Mapa de riscos

| Risco | Tipo | Quando | Estado | Descoberta |
|---|---|---|---|---|
| Versão futura rebaixada e campos apagados | perda | abrir o mundo com JAR mais velho | **CONFIRMADO** por sonda | VC-SAVE-0004 |
| Obra pendente da colônia absorvida some | perda | fusão de colônias com obra | **CONFIRMADO** por sonda | VC-CONFLICT-0012 |
| Duas obras abertas na mesma colônia | estado inválido | fusão | **CONFIRMADO** por sonda | VC-CONFLICT-0012 |
| Estado estático do mundo anterior vaza para o seguinte | estado inválido | exceção num resetter ou na cópia ao fechar | **CONFIRMADO** (resetter); H (fechar) | VC-BUG-0012, VC-SAVE-0002 |
| Chave desconhecida e tipo errado viram padrão sem aviso | perda silenciosa | mudar o formato de `WorkMarks`, `ProfessionPolicy`, `GraphMode`, `DemandRetry` ou `WorkMemory` | **CONFIRMADO** por sonda | VC-SAVE-0001 |
| Fila de tarefas, reservas e janela do `WorkTime` perdidas | perda **por desenho** | todo reinício | FATO (não são salvas) | `modules/persistencia.md` |
| Tudo desde o último autosave | perda | crash | FATO (a cópia só ocorre em `BEFORE_SAVE` e ao fechar) | — |
| Limites "por sessão" (`deferrals` da obra, tentativas da mina) | progresso refeito | todo reinício | FATO | VC-SAVE-0006 |
| Trabalhador fantasma (aldeão sumiu sem morrer) | referência inválida | aldeão removido por comando ou outro mod | FATO, medido de propósito | CF-SAVE-08 |
| Obra descartada no `ConstructionResume` sem remover o prédio inacabado | estado inválido | retomada com recusa | H | VC-SAVE-0005 |
| Item na mão do aldeão durante o save | duplicação ou perda | fechar no meio da ida | **falso positivo**: não há item em trânsito | CF-SAVE-06 |
| Contador de "aparecer" duplicando depois de reabrir | duplicação | reabrir | **falso positivo**: depende do conteúdo do baú | CF-SAVE-07 |

**Nenhuma duplicação de item foi encontrada.** As perdas confirmadas são de **estado do mod**: obra pendente, campos de
versão futura e chaves que o código não conhece. Não são perdas de item do jogador.

## Critérios propostos para a 1.0 (persistência)

1. As seis sondas de `scripts/audit/probes/save/` passam todas, inclusive as que hoje falham. Elas viram testes da bateria.
2. Gravar um save de versão futura preserva a versão e os campos desconhecidos, ou recusa a gravação com aviso.
3. Os 5 estados sem versão ganham versão de esquema, ou um aviso (`WARN`) ao descartar uma chave ou um tipo inválido.
4. A fusão de colônias nunca deixa mais de uma obra aberta e nunca descarta uma obra pendente sem registrar.
5. Os cenários R1, R2, R3, R5 e R7 do [roteiro](tests/roteiro-save.md) jogados sem perda.
