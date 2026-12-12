# Higiene de cache de prompt

- Defina modelo e effort no início da sessão/tarefa e **não os altere no meio**.
- Se precisar mudar, avise que o cache será invalidado e que o próximo turno custará mais; troque só numa fronteira natural (fim de tarefa, antes de `/clear` ou `/compact`).
- Evite alternar entre "planejar" e "executar" na mesma sessão se isso implicar troca de modelo.
- Evite edições cosméticas no `CLAUDE.md` no meio de uma sessão: elas não se aplicam à sessão atual e podem quebrar o prefixo do cache.
- Em conflito, a regra do projeto e o escalonamento por falha valem: troque de modelo e avise o custo.
