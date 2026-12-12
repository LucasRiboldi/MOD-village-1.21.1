# Configuração do agente

Cópia versionada do que antes só existia na máquina do autor, para que outro agente trabalhe do mesmo modo.
O guia que explica tudo é [`docs/agentes/Como-trabalhar-com-o-autor.md`](../../docs/agentes/Como-trabalhar-com-o-autor.md).

| Pasta ou arquivo | O que é | Onde vai parar |
|---|---|---|
| `claude-global/CLAUDE.md` | regras globais do autor: formato das respostas, "commit push", "relatorio commit", modelo e esforço | `~/.claude/CLAUDE.md` |
| `claude-global/topics/` | o detalhe de cada regra global | `~/.claude/topics/` |
| `external-skills.txt` | skills de plugin que o projeto cita | instalar o plugin indicado |
| `../../.claude/skills/model-effort-router/` | roteador de modelo e esforço (licença MIT, de terceiro) | `~/.claude/skills/model-effort-router/` |

Instale com `bash scripts/agent_setup.sh --apply`; sem `--apply` ele só mostra o que faria.

Mudou uma regra global na máquina do autor? Copie de novo para cá no mesmo PR que a usa. As regras do **projeto**
continuam no `CLAUDE.md` da raiz, que vence estas em caso de conflito.
