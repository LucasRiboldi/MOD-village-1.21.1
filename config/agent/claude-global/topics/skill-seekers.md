# Geração de skills/RAG a partir de fontes (Skill_Seekers)

Ferramenta CLI `skill-seekers` (sob demanda, NÃO como MCP residente — economia de contexto).
Use quando precisar **ingerir uma fonte externa** (site de docs, repo GitHub, PDF, vídeo, notebook)
e transformá-la em skill empacotada ou pipeline RAG.

| Necessidade | Ferramenta |
|---|---|
| Criar skill **do zero** (sem fonte) | `skill-creator` (plugin oficial) |
| Converter docs/repo/PDF em skill ou RAG | `skill-seekers` (CLI) |
| Buscar doc de lib **ao vivo** numa pergunta pontual | `context7` (MCP) |

Comandos: `skill-seekers create <url|owner/repo>` → `skill-seekers package output/<x> --target claude` → `skill-seekers upload`.
Tarefa de ingestão/empacotamento é mecânica: rode na faixa Ollama / `claude-local`, não gaste Claude com isso.
