# Critérios de classificação das regras (fase 4)

Cada regra de `docs/RULES.md` recebe **uma** classe. O ponto de partida é `../machine-readable/rules.csv`, que mostra
as classes de produção e os testes que citam a regra. Citar não prova nada: a classe só sai depois da leitura.

| Classe | Quando usar |
|---|---|
| `validada` | Há código que faz o que a regra diz (arquivo:linha lido) **e** um teste que verifica esse comportamento (arquivo:linha da asserção lida) |
| `sem-validacao` | O código faz o que a regra diz, mas nenhum teste verifica o comportamento; um teste que só cita a regra não conta |
| `parcial` | O código cobre parte da regra; dizer o que falta |
| `nao-implementada` | Nenhum código faz o que a regra diz |
| `contraditoria` | O código faz o contrário, ou a regra contradiz outra regra em vigor; citar as duas |
| `obsoleta` | A regra cita classe, mecanismo ou número que não existe mais |
| `substituida` | O RULES.md a marca como revogada, substituída ou emendada por outra, e o código segue a nova; citar a nova |
| `duplicada` | Diz o mesmo que outra regra; citar qual |
| `ambigua` | O texto permite duas leituras que levam a código diferente |
| `sem-evidencia` | Não deu para decidir dentro do orçamento; dizer o que faltou ler |

Tabela de saída, uma linha por regra e sem pular nenhum ID da faixa (o 387 não existe):

| # | classe | código (arquivo:linha) | teste (arquivo:linha) | observação curta |
