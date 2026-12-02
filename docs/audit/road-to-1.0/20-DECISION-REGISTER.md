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

### Escolhas do autor

| ID | Data | Escolha | O que passa a valer |
|---|---|---|---|
| DEC-101 | 12-02 | 🅰 ⭐ | A Regra 364 continua e ganha uma lista fechada de exceções: o mineiro no chão da mina (Regra 302), o pedreiro tapando buraco de rua (Regra 132) e o ocioso recolhendo sobra (Regra 294). Qualquer outro escritor de terreno passa a ser defeito. |
| DEC-102 | 12-02 | 🅱 modificada | Geração assistida com registro obrigatório e evolução produtiva progressiva. Texto completo do autor abaixo. A rede genérica fica como contingência; o VC-CONFLICT-0005 e o VC-FEATURE-0006 deixam de ser defeito; o que falta passa a ser o registro persistente e o limite por demanda. |
| DEC-103 | 12-02 | 🅳 (opção nova do autor) | Especialização profissional mantida (a regra de 02-11 vira política permanente), Regra 51 recalculada com estados separados e moradia dinâmica por local de trabalho. Texto abaixo. |
| DEC-103a | 12-02 | 🅲 | Complemento da DEC-103 para os ofícios parados por falta de serviço (fundidor, pedreiro, pastor, Zelador, carpinteiro): novo estado "sem demanda", fora da conta da Regra 51. Pelo princípio da própria DEC-103 §2 (o que sai da conta tem de aparecer), o "sem demanda" ganha indicador próprio no `time_ledger` e no `game_report`. A auditoria avisou que a vila pode continuar parecendo parada; o autor manteve a escolha. |

#### DEC-102 — texto do autor (12-02)

> **Decisão:** Opção B modificada. **Prioridade:** garantir o funcionamento integral das construções e a estabilidade da
> versão 1.0.
>
> - A rede genérica de geração de recursos permanece ativa como mecanismo de contingência, para que construções e
>   atividades essenciais não fiquem paradas para sempre por falta de material.
> - A ADR-034 continua valendo como princípio e objetivo de autossuficiência da vila, e admite a geração assistida como
>   exceção controlada.
> - Antes de gerar qualquer recurso, o sistema prioriza os estoques, a coleta, a fabricação e os abastecimentos legítimos.
> - Toda geração artificial produz um **registro persistente**: material, quantidade, atividade que pediu, construção,
>   bioma e motivo da falta, quando identificável.
> - Os registros formam um **catálogo de deficiências produtivas**, base para planejar as próximas funcionalidades.
> - A geração fica limitada à quantidade necessária para a demanda, sem duplicação, pedido repetido ou abastecimento
>   ilimitado.
> - As exceções das Regras 28, 132, 148, 363 e 381 são documentadas e monitoradas uma a uma.
> - Não é obrigatório mudar as plantas só porque falta uma cadeia produtiva.
> - Conforme surgirem novas capacidades de coleta e fabricação, os materiais migram aos poucos da geração assistida para
>   o abastecimento legítimo.
> - A rede de socorro continua disponível como contingência mesmo depois que as cadeias evoluírem.
>
> **Objetivo final:** uma vila cada vez mais autossuficiente, sem comprometer a estabilidade, a funcionalidade ou a
> identidade visual.

**Consequências para a correção:** emendar a ADR-034 §9 (ou criar ADR nova) com a geração assistida; conferir se o
despacho de hoje (`ConstructionSupplyDispatches`, `TaskProgressWatch.supplyMissing`) já grava algo persistente e já se
limita à demanda; o `chain_sim.py` serve de primeira versão do catálogo de deficiências.

#### DEC-103 — texto do autor (12-02), resumido sem mudar o sentido

**Opção 🅳 — Otimização profissional e territorial.** Princípio: *adaptar a vila às necessidades dos trabalhadores, em vez
de adaptar artificialmente os trabalhadores às limitações da vila.*

1. **Especialização.** O aldeão dedica o expediente ao próprio ofício. Fazer atividade de outro ofício para compensar ócio
   não é permitido. A regra temporária de 02-11 vira política permanente de especialização.
2. **Regra 51 revista.** O expediente passa a ter estados separados:

   | Estado | Classe |
   |---|---|
   | executando a atividade do ofício | produtivo |
   | transportando material do ofício | produtivo |
   | procurando recurso natural | produtivo |
   | caminhando até o local de trabalho | deslocamento profissional |
   | voltando para abastecer o estoque | deslocamento logístico |
   | aguardando matéria-prima | bloqueio produtivo |
   | caminhando sem objetivo; parado sem atividade | ocioso |
   | preso em obstáculo | falha de navegação |
   | repetindo caminho sem progresso | falha de comportamento |
   | dormindo ou descansando fora do expediente | não contado |

   Indicadores independentes, configuráveis e calibrados por teste: trabalho efetivo ≥ 70%; deslocamento profissional
   ≤ 15%; ócio + bloqueio + falhas ≤ 15% (o limite da Regra 51 continua como referência); falha de navegação perto de 0%;
   atividade de outro ofício 0%. Tirar o deslocamento do ócio não basta: um aldeão que anda 90% do dia tem de aparecer.
3. **Moradia dinâmica.** O sistema acompanha os trajetos, acha a área de trabalho predominante, detecta deslocamento
   excessivo recorrente, procura casa livre mais perto e transfere o aldeão; sem casa adequada, pede a construção de
   moradia ou abrigo profissional; registra e acompanha o ganho. A distância percorrida e o tempo pesam mais que a
   distância em linha reta.
4. **Abrigo subterrâneo do mineiro.** Parâmetros iniciais: 50 blocos de profundidade em relação à entrada, 50 blocos ou
   mais de caminho até a frente, excesso em 3 expedientes seguidos; capacidade conforme os mineiros ativos, exclusivo ou
   compartilhado. Tem camas, luz, baú, bancada, proteção contra hostis, acesso seguro à frente e placa na entrada da mina
   com o número de mineiros alojados. É residência oficial, não cama temporária; reavaliado quando a frente avança.
5. **Moradia periférica.** Lenhador (e outros com trabalho recorrente longe) pode ganhar casa perto da área produtiva,
   considerando densidade e renovação da floresta, segurança e frequência de uso.
6. **Local preferido por ofício** (preferência, não obrigação; só muda com ganho real): mineiro na entrada da mina ou
   abrigo; lenhador na floresta produtiva; fazendeiro perto das plantações; pastor perto dos currais; pedreiro na
   oficina e estoque de pedra; fundidor nas fornalhas; carpinteiro na oficina e estoque de madeira; construtor no
   centro ou onde há obras; Zelador no centro.
7. **Controles:** histórico de deslocamento (não decidir por um dia), tempo mínimo entre mudanças, reserva de camas,
   reaproveitar moradias, abrigos compartilhados, validação de segurança, ganho mínimo de produtividade, limite de
   expansão territorial e registro das decisões.
8. **Construção e abastecimento:** o aldeão só *pede* a moradia; quem constrói é o sistema de construção autorizado
   (DEC-101). O material segue a DEC-102, com registro do que for gerado.
9. **Etapas:** P0 — 1 corrigir o cálculo de ócio, 2 identificar os estados, 3 registrar o deslocamento, 4 detectar
   deslocamento excessivo; P1 — 5 transferir para casa existente, 6 abrigo subterrâneo, 7 placa da mina, 8 moradia
   periférica; P2 — 9 demais ofícios, 10 expansão territorial inteligente.

Ressalva do autor: 50 blocos, 3 expedientes, metas percentuais e prioridades são parâmetros iniciais, a validar no
código e em partidas.

**Notas da auditoria (fatos, não decisão):**

- O `WorkTime` de hoje já separa `WALK` de `IDLE` (`fabric/work/WorkTime.java:55`), e a Regra 51 já conta só ócio,
  bloqueio e encalhe. No jogo da 0.4.155 ([11](11-PERFORMANCE.md) §1) o deslocamento explica o lenhador (66% andando,
  28% parado), mas não o pedreiro (83% parado), o fundidor (89%), o pastor (74%), o Zelador (69%) e o carpinteiro (59%):
  esses estão parados de fato. A moradia dinâmica não resolve esse grupo; fica uma pergunta aberta ao autor.
- As etapas P1 e P2 acrescentam comportamento novo; o congelamento proposto no [14](14-RELEASE-ROADMAP.md) §2 precisa
  abrir espaço para elas ou empurrá-las para depois da 1.0. Decide-se na aprovação do roadmap.
- No resumo de 12-02 o autor chama a DEC-101 de "🅰 modificada"; o registro mantém a lista ⭐ escolhida.
