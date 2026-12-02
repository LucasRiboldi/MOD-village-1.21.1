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

## Decisões de produto que a auditoria deixa para o autor (fase 15)

As 15 descobertas marcadas **D** no [08](08-FINDINGS.md), juntadas em 11 decisões. Cada uma tem 3 caminhos; a ⭐ é a
recomendação técnica. Nenhuma foi tomada: a correção só começa depois da escolha.

| ID | Decisão | Descobertas | 🅰 | 🅱 | 🅲 |
|---|---|---|---|---|---|
| DEC-101 | Quem pode mudar o terreno | VC-CONFLICT-0003, 0007 | ⭐ Emendar a Regra 364 com uma lista fechada de exceções: superfície da mina (302), pedreiro tapando buraco de rua (132), ocioso tirando sobra (294) | Passar tudo para o Zelador | Manter como está (as regras se contradizem) |
| DEC-102 | Item que aparece sem origem física | VC-CONFLICT-0005, 0006; VC-FEATURE-0006 | ⭐ Emendar a ADR-034 §9 com a lista fechada que existe hoje (Regras 28, 132, 148, 363, 381) e trocar nas plantas `majest_` e nos currais os blocos sem rota (deepslate, tufo, caldeirão com água) | Manter a rede genérica, que faz qualquer item aparecer, e só documentar | Cortar o "aparecer" e aceitar obras paradas |
| DEC-103 | Regra 51 contra a regra temporária de 02-11 | VC-CONFLICT-0025, 0008; VC-FEATURE-0007 | ⭐ Encerrar a regra de 02-11 e definir por regra que ajuda vale (ex.: carregar material da obra) | Manter a regra de 02-11 e subir o teto da Regra 51 para 40% | Dar trabalho próprio a cada ofício ocioso (custo G) |
| DEC-104 | Teletransporte | VC-CONFLICT-0009 | ⭐ Reescrever a Regra 372 dizendo que a coleira não teletransporta, e listar os 5 resgates que podem | Proibir todo teletransporte | Deixar como está |
| DEC-105 | Modo de ruas | VC-FEATURE-0002 | ⭐ Concluir a etapa 4 da ADR-065 (só `vizinhanca`) antes da beta | Mudar o padrão para `vizinhanca` já e manter os outros dois modos até a etapa 4 | Manter `atual` como padrão na 1.0 |
| DEC-106 | Baús do jogador | VC-FEATURE-0001 | ⭐ Saída explícita: o baú do jogador só entra se ele marcar (placa ou comando), e o nome na bigorna passa a valer também na adoção | Manter o uso e documentar a bigorna como saída | Nunca usar baú que o jogador pôs |
| DEC-107 | Aldeão do jogador | VC-FEATURE-0004 | ⭐ Não adotar aldeão com nome, com troca já destravada ou dentro de um cercado do jogador | Adotar todos e documentar | Adotar só os que nascem na vila |
| DEC-108 | Fundição sem fornalha | VC-FEATURE-0003 | ⭐ Aceitar como abstração e documentar | Exigir fornalha e combustível de verdade | Exigir fornalha, sem combustível |
| DEC-109 | Tronco do jogador | VC-FEATURE-0005 | ⭐ Manter o limite de 8 e documentar | Proteger todo tronco perto de construção do jogador | Proteger todo tronco sem copa |
| DEC-110 | Comandos `/vc` em servidor | VC-SEC-0001 | ⭐ Exigir nível 2 em servidor dedicado para `salvar`, `blocos` e `dados`, e deixar livre em mundo de um jogador | Exigir nível 2 sempre | Deixar livre e pôr só um limite por jogador |
| DEC-111 | Publicação e assets | VC-REL-0004; VC-LIC-0001 | ⭐ Declarar o uso de IA no README, fazer o inventário de procedência (texturas, ícone, `majest_`) e decidir antes da beta o que refazer | Publicar só no GitHub na 1.0, sem Modrinth nem CurseForge | Adiar a decisão para a candidata |
