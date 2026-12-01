# 20 — Registro de decisões e conflitos de instrução

Cada linha tem um ID permanente. "Autor" quer dizer que a decisão é dele.
"Resolvido" quer dizer que uma regra superior já decide e nada precisa ser perguntado.

| ID | Data | Conflito ou decisão | Regra que vale | Estado |
|---|---|---|---|---|
| DEC-001 | 12-01 | O pedido diz para não pedir autorização a cada etapa. O `CLAUDE.md` §0.2.2 exige "ok" com modelo e força antes de cada etapa. | `CLAUDE.md`. Um "ok" por **fase**, não por passo pequeno de leitura. | resolvido |
| DEC-002 | 12-01 | Escopo da sessão | O autor escolheu 🅱: fases 0, 1 e 2, com parada para aprovação, em Opus 5.5 / Alto. | autor, decidido |
| DEC-003 | 12-01 | O pedido sugere uma árvore de 20 documentos. O projeto já tem `SYSTEM-MAP`, `RECOVERY-*`, `RULE-RECONCILIATION`, `TEST-STRATEGY` e a avaliação de 13-11. | `CLAUDE.md` raiz: "uma fonte de verdade por tema". Os documentos são criados sob demanda em `docs/audit/road-to-1.0/`; os antigos são citados, não copiados. | resolvido |
| DEC-004 | 12-01 | O pedido lista skills externas para instalar (engineering-skills, trailofbits, danielcherubini e outras). | O pedido exige autorização para instalações externas. As equivalentes locais já existem (`java-static-analysis`, `java-architecture-review`, `fabric-persistence-migration`, `minecraft-performance-profiling`, `git-workflow-audit`, superpowers, graphify). Nada é instalado até o autor pedir. | autor, pendente para a fase 5 |
| DEC-005 | 12-01 | O texto colado termina no item 16 da seção 34 ("Continue as demais fases respe…"). | Suposição: seguir as fases na ordem do próprio pedido. | resolvido por suposição, aceita pelo autor ao escolher 🅱 |
| DEC-006 | 12-01 | O roadmap proposto no pedido (0.5 beta … 1.0) e o cronograma F0–F5 da avaliação de 13-11 | O pedido manda preservar o roadmap existente. A fase 16 compara os dois e leva a escolha ao autor. | autor, fase 16 |
| DEC-007 | 12-01 | O pedido manda rodar a Sentinela. A Sentinela exige o Minecraft fechado. | `CLAUDE.md` §2.8. Perfil `fast` rodado com o jogo fechado. | resolvido |
