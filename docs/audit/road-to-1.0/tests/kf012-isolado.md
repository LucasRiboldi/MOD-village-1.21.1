# KF-012 isolado

**Fase 8.** Data: 2026-12-02. Código igual ao de `5c807933`.

## Pergunta

O `PenAccessGameTest.animalsWalkInThroughEachOfTheFourGates` falha em 4,0% das baterias inteiras (6 de 151; 15 de 207
contando as baterias parciais). Das quatro hipóteses do 07 (CF-IA-18, `modules/prof-pastor.md` §10), a hipótese (b)
diz que estado estático compartilhado (`FencedIn.OPENED`, os `clearAll()` dos testes vizinhos) atrapalha o teste.
Se for isso, ele não deveria falhar rodando sozinho.

## Como foi feito

- Worktree descartável a partir de `47cffa99`, apagado depois. O checkout do autor não foi tocado.
- `python scripts/gametest_focus.py com.villagecolony.fabric.work.PenAccessGameTest`: só os 6 GameTests da classe.
- 20 rodadas de `./gradlew.bat runGametest --rerun-tasks -q`, cada uma com o relatório apagado antes.

## Resultado

| Rodadas | Saída do Gradle diferente de 0 | Testes com falha |
|---:|---:|---|
| 20 | 0 | nenhum (20 × 6 testes verdes) |

## Leitura

[INFERÊNCIA] O resultado **combina** com a hipótese (b), interferência de outros testes da bateria, mas **não a prova**.
Com a taxa de 4% da bateria, a chance de 20 rodadas limpas só por sorte é 0,96²⁰ ≈ 44%. Com a taxa de 7,2% de todos
os relatórios, é cerca de 22%.

Para ficar a 5% de erro seriam precisas cerca de 75 rodadas isoladas, umas 2 a 3 horas. O próximo passo mais barato é
rodar a bateria com o lote do `PenAccessGameTest` sozinho no mesmo mundo dos testes que chamam
`FencedIn.clearAll()`, o que separa a hipótese (b) da (d).

A hipótese (a), a vaca com IA ligada, **não dá para testar desligando a IA**: o teste depende da navegação, e sem IA
o animal não anda.
