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
| DEC-006 | 12-01 | O roadmap proposto no pedido (0.5 beta … 1.0) e o cronograma F0–F5 da avaliação de 13-11 | O pedido manda preservar o roadmap existente. A fase 16 compara os dois e leva a escolha ao autor. | **autor, aprovado em 12-10**: roadmap revisto do [14](14-RELEASE-ROADMAP.md), escopo, condições suportadas, critérios do [15](15-RELEASE-CRITERIA.md) e congelamento de regra nova |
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
| DEC-104 | 12-02 | 🅳 (opção nova do autor) | Navegação natural com resgate emergencial controlado: teletransporte só para tirar de encalhe comprovado ou de perigo, para a posição segura mais próxima, sempre com registro; nunca por distância, atalho ou produtividade. Texto abaixo. |
| DEC-104a | 12-02 | 🅱 | O construtor continua empurrando 1 bloco para o lado qualquer ser vivo no lugar do bloco da obra, **inclusive o jogador** (`BuilderApproach.java:99`). Cada empurrão passa a gerar registro, como os resgates da DEC-104. |
| DEC-105 | 12-02 | 🅱 + cor | O padrão do mundo novo passa a ser `vizinhanca` já; `atual` e `regioes` ficam até a etapa 4 da ADR-065 e continuam acessíveis por `/vc grafo modo`. A aresta do `vizinhanca` passa a ser **amarela** (hoje é roxa; ADR-057 item 3). Nota: amarelo hoje é a cor do `atual`; enquanto ele existir, a auditoria sugere trocar as duas cores (o `atual` fica roxo), salvo objeção do autor. |
| DEC-106 | 12-02 | 🅰 ⭐ | Baú posto pelo jogador é dele por padrão: a colônia só saca, guarda ou adota se o jogador marcar (placa ou comando). O nome na bigorna passa a proteger também na adoção, e o alívio de baú cheio só mexe em baús da colônia. Fecha VC-FEATURE-0001 e VC-CONFLICT-0018; emenda as Regras 45, 143 e 243. Feita na 0.4.353, com a placa "vila" (Regra 809); o comando ficou de fora. |
| DEC-107 | 12-02 | 🅰 ⭐ | A colônia não adota aldeão com nome dado pelo jogador, com troca já destravada (experiência acima de zero) ou dentro de um cercado do jogador; o resto continua adotado. Fecha VC-FEATURE-0004. Feita na 0.4.353 (Regra 810). |
| DEC-108 | 12-02 | 🅲 | O fundidor passa a andar até a fornalha e usá-la, sem gastar combustível. Dá trabalho próprio ao ofício mais parado (89%, DEC-103) sem criar cadeia de carvão. Fecha VC-FEATURE-0003. É comportamento novo: o roadmap (14 §2) precisa tirá-lo do WON'T e pôr na F1. |
| DEC-109 | 12-02 | 🅳 (proposta do autor: "cortar de baixo para cima") + 🅰 ⭐ das folhas | O lenhador corta tronco por tronco, da base ao topo, com tempo por bloco (hoje `TreeHarvester.breakAll` tira árvore e copa num tique só). As folhas não são arrancadas: decaem como no Vanilla, e o lenhador recolhe do chão as mudas e maçãs perto da árvore. Sem copa arrancada, a vizinha não vira toco; o limite de 8 (`BARE_TRUNK_LIMIT`) sai e tronco sem copa nunca é cortado (Regra 3 fica absoluta). Fecha VC-FEATURE-0005. Comportamento novo: entra na F1 do roadmap. Os tocos que já existem nos mundos de hoje ficam. |
| DEC-109, emenda | 23-12 | Nota do autor no jogo da 0.4.295 | O lenhador corta o tronco isolado sem copa. Sai desta decisão a frase "tronco sem copa nunca é cortado"; valem as Regras 504, 553 e 594: tronco nascido de terra, sem nada encostado além de chão, planta e folha do mundo, fora de coluna mexida pelo jogador e sem folha em cima. O resto da DEC-109 continua. |
| DEC-110 | 12-02 | 🅱 | Os subcomandos `/vc salvar`, `blocos`, `log`, `bioma` (inclusive `bioma nota`) e `dados` exigem nível de permissão 2 sempre, também em mundo de um jogador. Emenda a Regra 346 ("`/vc salvar` é comando de jogador"). Consequência: o mundo de playtest do autor precisa ter comandos liberados (cheats, ou "Abrir para LAN" com comandos). Fecha VC-SEC-0001. |
| DEC-111 | 12-02 | 🅰 ⭐ | Declarar no README o uso de IA; fazer o inventário de procedência das 67 texturas, do ícone e das estruturas `majest_`; decidir antes da beta o que refazer; o `small_house.nbt` (cópia byte a byte da Mojang) sai do JAR, trocado por estrutura própria ou lido do jogo. Fecha VC-REL-0004 e VC-LIC-0001. Em 26-12 o autor decidiu que `big_house_mod.nbt`, cópia editada de uma casa do jogo, fica no JAR. |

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
   ≤ 15%; ócio + bloqueio + falhas ≤ 20% na 1.0 e ≤ 30% até lá (Regra 51; era 15% até 30-12); falha de navegação perto de 0%;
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

#### DEC-104 — texto do autor (12-02), resumido sem mudar o sentido

**Opção 🅳 — Recuperação progressiva com teletransporte emergencial controlado.** O texto entregue diz "proposta para
aprovação"; foi dado como resposta à pergunta da DEC-104 e está registrado como escolha. Princípio: *o teletransporte é
um seguro contra falhas, nunca uma habilidade profissional do aldeão.* Mesmo padrão da DEC-102: a contingência garante o
funcionamento, e o registro alimenta a correção da causa.

1. **Movimento natural.** Teletransporte não serve para transporte habitual, tarefa, volta para casa nem produtividade.
2. **Regra 372 revista.** A coleira da cama só direciona a volta a pé. Distância não justifica teletransporte; o
   deslocamento excessivo vai para a moradia dinâmica (DEC-103).
3. **Recuperação progressiva:** detectar falta de progresso (preso, não só longe) → recalcular a rota → manobras (recuar,
   mudar de direção, saltar, outra passagem) → ponto intermediário seguro → registrar obstáculo estrutural e pedir
   manutenção → resgate → registro. Em perigo imediato o resgate pula as etapas.
4. **Resgate local:** para a posição segura e válida mais próxima (colisão, altura, piso, perigos, dimensão); nunca para
   o destino da tarefa. Depois o aldeão recalcula e segue a pé. O raio pode crescer se não houver posição segura perto.
5. **Os casos atuais:** cama — só resgate local; curral — reconhecer portões, resgate para perto da entrada, repetição
   pede revisão da planta; telhado — procurar descida sem dano, resgate para perto da obra, investigar como subiu;
   buraco ou parede — saltar, recuar, saída alternativa, pedir manutenção ao Zelador quando o terreno for a causa;
   construtor — rever o mecanismo; a posição do jogador nunca é destino de resgate.
6. **Central de resgate** (nome sugerido `VillagerRescueManager`): todos os mecanismos pedem resgate a ela, que valida,
   executa e registra. Integração progressiva.
7. **Registro persistente de cada resgate:** identificador, aldeão, profissão, motivo, construção, posição de origem e de
   destino, distância, tentativas, tempo encalhado, estratégia, ocorrências semelhantes, causa provável e situação da
   correção. Forma um catálogo de deficiências de navegação (IA, navegação, terreno ou planta).
8. **Prevenção:** detectar locais com encalhe recorrente, pedir manutenção (dentro da DEC-101), achar entradas ruins,
   evitar rotas problemáticas e reavaliá-las depois de obras, pedir melhoria de ruas e escadas, apontar plantas a
   corrigir. Mapa de calor de encalhes como evolução.
9. **Proibido:** acelerar ida ao trabalho ou volta para casa, transportar material, compensar distância, melhorar
   produtividade, levar até o jogador, concluir tarefa. **Permitido:** tirar de encalhe comprovado, evitar morte por
   falha de navegação, tirar de dentro de bloco, recuperar quem não tem saída segura.
10. **Indicadores:** o tempo encalhado conta como falha de navegação (DEC-103) e o resgate não o apaga nem reduz.
    Metas: 0 teletransporte sem registro; 0 para acelerar viagem; 100% dos resgates com diagnóstico; resgates caindo
    de versão para versão.
11. **Parâmetros experimentais** (não existem no mod): 60 s sem progresso para declarar encalhe, 3 tentativas naturais
    com 10 s entre elas, raio inicial de 10 blocos, 60 s entre resgates do mesmo aldeão, exceção para emergência,
    registro persistente ligado.
12. **Prioridades para a 1.0:** P0 — manter os resgates de emergência, corrigir o caso do construtor, impedir
    teletransporte só por distância, registrar todo teletransporte, validar a posição segura; P1 — centralizar,
    recuperação progressiva, detectar obstáculo recorrente; P2 — manutenção automática, mapa de calor, navegação
    adaptativa.

**Notas da auditoria (fatos do código, conferidos depois da escolha):**

- O caso do construtor não é o que a pergunta descreveu. `BuilderApproach.java:99` **não move o construtor**: quando o
  bloco da obra vai num lugar ocupado, ele empurra para o lado, 1 bloco, **qualquer ser vivo** que esteja ali —
  aldeão, animal ou **o jogador**. Foi feito por causa do bug da 0.3.53 (84 peças adiadas, construtor 97% bloqueado).
  O P0 "corrigir o caso do construtor" passa a ser decidir se o jogador pode ser empurrado (DEC-104a).
- Há mais dois pontos que mudam a posição do aldeão e não estavam entre os 5: `DetourWalker.java:334` devolve o mineiro
  ao meio do próprio bloco (menos de 1 bloco) quando o corpo dele invade o degrau; `VillageFoundation.java:135,165`
  põe o aldeão em pé na fundação da vila. A auditoria trata os dois como ajuste de posição, fora do resgate, salvo
  decisão contrária do autor.
- O resgate da cama já grava algo: `BedTeleport.java:192` escreve no log e `:201` no diário da vila (`teleport`). Os
  outros quatro não gravam nada.
