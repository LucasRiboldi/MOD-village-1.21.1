# Regra: medir antes de otimizar

- Periodicamente (ou ao perceber custo alto), rode `/context` para ver o que está carregado e `/usage` para ver o consumo real.
- Se um servidor MCP não estiver sendo usado na tarefa, sugira desativá-lo (`/mcp`); as definições de ferramentas MCP ocupam contexto em todo turno.
- Se o `CLAUDE.md` ou um arquivo de regras estiver grande, mova o detalhamento para `~/.claude/topics/` (ou para uma skill carregada sob demanda).
- Não gaste tempo otimizando resumos automáticos de sessão: o custo é tipicamente abaixo de US$ 0,04 por sessão.
