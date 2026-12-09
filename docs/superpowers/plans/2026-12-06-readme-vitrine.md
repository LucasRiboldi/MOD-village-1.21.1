# README vitrine Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task.

**Goal:** Tornar o `README.md` uma vitrine visual, colorida e didática sem perder precisão técnica.

**Architecture:** Reorganizar apenas a apresentação Markdown. Usar imagens locais ou geradas sob licença clara, Mermaid para fluxos e links existentes para detalhes técnicos.

**Tech Stack:** Markdown do GitHub, Mermaid, imagens raster do repositório, scripts Python de auditoria documental.

**Spec:** `docs/superpowers/specs/2026-12-06-readme-vitrine-design.md`

## Global Constraints

- Não alterar código Java.
- Não inventar status, comandos, versões ou métricas.
- Não adicionar dependências.
- Manter comandos copiáveis e links válidos.
- Usar emojis como sinalização, não como substituto de texto.

## Review Focus

- Imagem ausente ou caminho quebrado: cada imagem deve renderizar ou ter fallback textual.
- Mermaid não suportado em algum visualizador: o texto ao redor deve explicar o fluxo.
- Badge com dado desatualizado: usar somente dados verificáveis no repositório.
- README longo demais: manter resumo inicial e mover detalhes para links.
- Comando alterado: conferir a lista de comandos contra o código e testes de documentação.

### Task 1: Inventário visual e estrutura

**Files:**
- Modify: `README.md`
- Reference: `docs/releases/v0.4.183.md`, `STATE.md`, `TODO.md`

- [ ] Mapear seções atuais, links, comandos e dados verificáveis.
- [ ] Definir ordem final: identidade, estado, instalação, visão do mod, comandos, métricas, testes, pendências e continuidade.
- [ ] Preservar links técnicos e remover apenas duplicação visual.

### Task 2: Camada visual

**Files:**
- Modify: `README.md`
- Use: imagens locais adequadas ou imagens geradas com fonte/licença registrada.

- [ ] Adicionar cabeçalho, badges verificáveis, tabela de navegação e callouts com emojis.
- [ ] Adicionar galeria de screenshots e texto alternativo em português.
- [ ] Adicionar diagramas Mermaid para ciclo da vila, mina e diagnóstico.
- [ ] Destacar comandos em blocos copiáveis e explicar resultado esperado.

### Task 3: Validação e entrega

**Files:**
- Modify: `README.md`

- [ ] Executar `python -m pytest tests/test_rules_to_readme.py`.
- [ ] Executar `git diff --check`.
- [ ] Conferir links locais com busca dirigida.
- [ ] Revisar diff e confirmar que nenhuma métrica ou comando foi inventado.
- [ ] Atualizar `HANDOFF.md` se houver decisão útil para o próximo agente.
