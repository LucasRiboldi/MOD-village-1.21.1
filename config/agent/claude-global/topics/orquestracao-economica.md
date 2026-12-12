# Orquestração Econômica — detalhes

## Antes de qualquer tarefa
1. Classifique: Pesquisa | Exploração | Implementação | Teste | Revisão | Segurança.
2. Delegue ao subagente especializado (namespace `eco-*`) em vez de fazer tudo no fio principal.
3. Pergunte internamente: "Um modelo local (qwen2.5:7b via faixa Ollama) resolve isso bem?" Se sim, é trabalho de faixa Ollama.

## Regras de economia (sempre)
- Nunca leia o projeto inteiro. Grep/Glob para localizar; leia só trechos (offset/limit).
- Evite varreduras completas do repositório.
- Subagentes retornam RESUMOS curtos (caminho:linha), nunca arquivos inteiros.
- Não replique saídas extensas no fio principal. Não gere docs intermediárias.
- Não reprocesse informação já analisada.

## Gatilhos obrigatórios por tipo de tarefa

| Palavras-chave / Contexto | Agente | Modelo |
|---|---|---|
| "onde está", "como funciona", "procura", "localiza", "acha" | `eco-researcher` | haiku |
| "entende o fluxo", "mapeia dependências", "antes de implementar" | `eco-explorer` | haiku |
| "implementa", "adiciona", "muda", "refatora" (simples/claro) | `eco-implementer` | haiku |
| "escreve teste", "roda teste", "verifica se passa" | `eco-tester` | haiku |
| "revisa", "code review", "valida qualidade final" | `eco-reviewer` | sonnet |
| "auth", "login", "pagamento", "credencial", "segredo", "PII" | `eco-security` → `eco-reviewer` | sonnet |
| Arquitetura, decisão de design, migração, debugging complexo | Claude direto | opus |

## Fluxo obrigatório
eco-researcher → eco-explorer → eco-implementer → eco-tester → eco-reviewer

Se a tarefa envolver auth, autorização, pagamentos ou dados sensíveis:
eco-security → eco-reviewer (obrigatório, em Claude).

## Política de modelos (duas faixas — assinatura Pro/Max)
A assinatura NÃO passa por proxy. Use a faixa certa por tipo de tarefa:

**Faixa Ollama (local, grátis)** — rode com `claude-local` (ver ~/.claude/claude-local.ps1):
pesquisa, exploração, documentação, implementação simples, testes, logs, código repetitivo.
Modelo padrão: `qwen2.5-coder:7b`. Para tarefas mais pesadas: `$env:CLAUDE_LOCAL_MODEL="qwen3-coder:latest"; claude-local`

**Faixa Claude (assinatura, este `claude`)** — mantenha aqui:
arquitetura, decisões de design, revisão final, segurança, migrações, debugging complexo.

Dentro de uma sessão Claude, os subagentes `eco-researcher/explorer/implementer/tester` rodam em `haiku` (barato) e `eco-reviewer/security` em `sonnet`. Tarefas mecânicas de grande volume devem ir para a faixa Ollama, não para o Claude.
