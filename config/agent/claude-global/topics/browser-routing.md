# Roteamento de Automação de Browser

Use a ferramenta certa conforme o contexto:

| Ferramenta | Quando usar |
|---|---|
| `browser-use` (MCP) | Sites externos, automação autônoma, scraping, login em sites de terceiros, tarefas descritas em linguagem natural |
| `playwright` (plugin) | Testes do próprio app local (`localhost`), verificação de UI, testes automatizados, CI |
| `chrome-devtools-mcp` (plugin) | Debug, inspeção de DOM/rede/performance, DevTools, auditoria a11y, LCP, memory leaks |

Nunca use os três para a mesma tarefa. Se a tarefa é sobre um site externo → `browser-use`. Se é sobre seu app em desenvolvimento → `playwright`. Se é sobre inspecionar/debugar → `chrome-devtools-mcp`.
