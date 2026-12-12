# Compreensão de codebase (Understand-Anything)

Plugin `/understand*`. Mais pesado que `eco-explorer` — só escale para ele quando precisar do
que o eco-explorer NÃO entrega: **grafo visual interativo, onboarding guiado ou análise de impacto de diff**.

| Necessidade | Ferramenta |
|---|---|
| Resumo rápido de fluxo/dependências (caminho:linha) — DEFAULT | `eco-explorer` (haiku) |
| Grafo visual navegável do código | `/understand` + `/understand-dashboard` |
| Onboarding / tour por dependências | `/understand-onboard` |
| Impacto de uma mudança antes de aplicar | `/understand-diff` |
| Q&A semântico sobre a base | `/understand-chat` |

Não rode `/understand` (análise completa) por reflexo: é varredura ampla, custa contexto.
Para "onde está / como funciona" continue usando `eco-researcher`/`eco-explorer`.
