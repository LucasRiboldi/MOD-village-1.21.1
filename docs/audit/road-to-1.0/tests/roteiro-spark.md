# Roteiro: medir com Spark (fase 10)

Para o autor. O Spark já está na pasta `mods` (`spark` aparece na lista do `latest.log`). Os dois perfis guardados em
`config/spark/` são de 11-10 e não valem mais.

## Por que

No jogo da 0.4.155 (`latest.log` de 27-11) o servidor avisou **219 vezes** que estava atrasado ("Can't keep up"),
**com atraso mediano de 3,9 s**. Todos os avisos caíram entre 6h e 8h. O ciclo da vila medido (`VC_COST`) não
acompanha: ele custou mais entre 10h e 14h (97 ms em média), quando não houve nenhum aviso. A causa do atraso não
aparece nos números do mod. Só um perfil mostra.

## Como

1. Abra o mundo de jogo, ou um de teste, com a vila já crescida. Fique dentro da vila.
2. Quando o jogo começar a engasgar, ou logo de cara se não engasgar:

   ```text
   /spark profiler start --timeout 600 --thread *
   ```

   Ele para sozinho em 10 minutos e imprime um link `https://spark.lucko.me/...`.
3. Em seguida, para ver memória e paradas do coletor de lixo:

   ```text
   /spark health
   /spark gc
   ```

4. Mande os links e o `latest.log`. A análise segue o padrão do projeto (memória "Spark com action_report"): o perfil é
   lido junto com o `action_report.py` do mesmo período.

## O que o perfil vai responder

- Quanto do tick é do Village Colony e quanto é de outros mods. O jogo tem 89 mods, entre eles Sodium, Iris,
  Litematica e os mapas do Xaero.
- Quais handlers de tick do mod pesam mais. Mais de 30 deles ficam fora do `CycleCost` (VC-PERF-0001).
- Se o `WorldChunkBlockChangeMixin`, que roda em todo bloco mudado, aparece (VC-PERF-0002).
- Se o atraso entre 6h e 8h é do servidor do jogo ou do gravador do mundo (save, geração de chunk).
