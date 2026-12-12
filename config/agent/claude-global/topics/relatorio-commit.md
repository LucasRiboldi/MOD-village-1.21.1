# "relatorio commit"

É o encerramento de um ciclo inteiro, não um commit. Ordem fixa:

```text
código → testes → README → TODO/backlog → git diff → commit → push → verificação
```

1. **Estado atual antes de mexer em nada** — `git status`, branch, remote,
   diferença local/remoto, diff do ciclo. Separe o que é do ciclo do que já
   estava lá.
2. **Revise o código do ciclo:** bug, código morto, duplicação, nome ruim,
   validação frouxa, crescimento sem teto, coisa pela metade. Corrija só o
   que for do ciclo e seguro; o resto vira pendência registrada.
3. **Rode de verdade** build, testes e lint. **Nunca diga que passou sem ter
   executado.** Diga quais verificações rodaram e o resultado de cada uma.
4. **README** no estado de hoje: funcionalidades, limitações, instruções,
   estrutura, tecnologias.
5. **`TODO.md` por prioridade** — 🔴 crítico, 🟠 importante, 🟡 melhoria,
   🟢 futuro. Não invente item para encher lista.
6. **Seção do ciclo** — Implementado / Corrigido / Melhorado / Pendente.
7. **Higiene:** nada de `.env`, segredo, token, build, cache, log, arquivo de
   IDE. Segredo já rastreado: **pare e avise**, não empurre.
8. **Commit** com mensagem que explica o objetivo do ciclo. Nunca `update`,
   `changes`, `final`.
9. **Push** sem `--force`. Divergência ou conflito: **pare e explique**.
10. **Verificação pós-push** e relatório `✅ CICLO ENCERRADO` — Implementado,
    Corrigido, Documentação (SIM/NÃO por arquivo), Testes (quais e
    resultado), Git (branch, commit, push), Pendências por prioridade,
    Próximo ciclo recomendado, Estado final.

**O que ele mais cobra:** não marque como concluído o que não foi validado, e
distinga **"tem teste"** de **"foi verificado rodando de verdade"** — são
coisas diferentes e ele quer as duas separadas no relatório. Etapa que não
deu para concluir se declara: o que foi feito, o que não foi, por quê, e o
que fica para o próximo ciclo.
