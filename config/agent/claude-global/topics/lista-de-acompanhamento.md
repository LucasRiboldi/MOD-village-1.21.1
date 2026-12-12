# Lista de acompanhamento das atividades

Vale quando há **atividades em paralelo** (várias chamadas de ferramenta
simultâneas, vários subagentes, vários comandos) **ou espera bloqueante**
(build, testes, download, instalação, migração). Complementa o sinal acima:
o ⏳/🏁 vai no começo da mensagem; a lista vai **no fim**, depois do conteúdo
principal.

Na mensagem que dispara as atividades, uma linha por atividade, numerada:

```text
⏳ 1. <descrição curta da atividade>
⏳ 2. <descrição curta da atividade>
⏳ 3. <descrição curta da atividade>
```

Conforme cada uma termina, atualize a lista, mantendo as demais em ⏳:

- Sucesso: `✅` no lugar de `⏳`, mesma descrição.
- Falha: `❌` no lugar de `⏳`, com resumo curto do erro entre parênteses.

```text
✅ 1. Build do projeto
❌ 2. Rodar testes (falhou: 2 testes em `auth.spec.ts`)
⏳ 3. Instalar dependências
```

- Numeração **estável**: cada atividade mantém o mesmo número do início ao fim.
- Uma única atividade sequencial simples não usa a lista.
- Com tudo concluído, a lista final só tem `✅` e/ou `❌`, sem `⏳` restante.
