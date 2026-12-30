# Prompt padrão de auditoria pós-playtest — Village Colony

## Como chamar

Envie esta frase no chat do projeto depois de jogar:

> Entrei no jogo. Execute o prompt padrão de auditoria pós-playtest.

A frase curta **Execute o prompt padrão de auditoria pós-playtest.** também aciona o método. A [skill de playtest](../../.agents/skills/vc-log-driven-fix/SKILL.md) usa este roteiro quando o autor anuncia um teste geral. Se o autor pedir um diagnóstico específico, aplique os recortes pertinentes ao pedido.

## Pedido ao agente

Acabei de testar o Village Colony no Minecraft. Audite a sessão mais recente que puder identificar com segurança. Cruze tudo o que o jogo registrou com o que eu observei. Quero saber o que funcionou, o que falhou, quais aldeões e sistemas foram afetados, por que aconteceu e como confirmar o resultado no próximo teste.

Se informado, use este recorte:

- Mundo, colônia, bioma ou coordenadas:
- Horário aproximado e fuso:
- O que testei e o que esperava ver:
- Notas e arquivos anexados:

Se os campos estiverem vazios, procure os dados locais. Faça perguntas apenas quando faltar informação que bloqueie a identificação da sessão ou a interpretação de um achado.

## 1. Escopo e base de comparação

- Este pedido autoriza o diagnóstico e a gravação do relatório. Preserve código, configurações, instalações, saves e registros originais. Commit, push, deploy e correções ficam para outro pedido.
- Use `vc-log-driven-fix`. Leia `HANDOFF.md`, o início de `STATE.md`, `AGENTS.md`, `CLAUDE.md` §§0.2.2, 0.4 e 2.1 e a parte relevante de `TODO.md`. Consulte o registro da versão, regras, ADRs, código e testes apenas onde a evidência exigir.
- Indique dificuldade, modelo e esforço por etapa segundo `docs/technical/Modelos-Codex.md`. Siga a confirmação manual prevista em `CLAUDE.md` §0.2.2. Informe o modelo ativo só se houver confirmação.
- Identifique instância, log, versão carregada, mundo, dimensão, colônia, bioma, posição do sino e intervalo. Registre apenas os campos disponíveis e como foram comprovados. Determine a versão de cada playtest pelo carregamento registrado no log da instância efetivamente usada.
- Quando possível, associe a versão ao commit ou à tag. Use o código dessa revisão para avaliar o comportamento. Indique quando só houver acesso a uma revisão diferente. O JAR em `mods`, a branch aberta e a última versão do GitHub são verificações auxiliares.
- Preserve os limites entre abertura do jogo, entradas e saídas do mundo, dimensões e colônias. Analise só a janela escolhida. Abra a auditoria anterior da mesma vila antes de interpretar os resultados e aplique a seção 5 para montar a comparação.

## 2. Coleta e cruzamento das fontes

1. Comece pelas notas `VC_BIOME_NOTE`, por `/vc dados`, `/vc bioma`, `/vc log` e pelos anexos. Associe cada nota ao nome original da imagem, posição e horário quando houver. Classifique a nota como confirmação, relato de falha, observação a explicar ou pedido novo.
2. Localize `logs/latest.log` da instância correta. No TLauncher, verifique `%APPDATA%/.minecraft` como caminho inicial e confirme eventual pasta personalizada. Consulte `.log.gz` ou `crash-reports/` quando fizerem parte da mesma sessão, por exemplo, após o jogo reabrir. Busque `villagecolony`, toda a família `VC_*` que apareceu e a cadeia relevante de `WARN`, `ERROR`, `Exception` e `Caused by`. Examine trechos por horário, colônia, aldeão, tarefa e coordenada.
3. Localize o retrato de `/vc salvar` por `VC_SNAPSHOT`, em `<mundo>/villagecolony/analytics/snapshot-*.txt`. Confira a hora, a colônia registrada e quais seções existem. Cruze mina, grafo de ruas, obras, aldeões, tabelas de blocos, estoques, reservas, tempo e eventos com os registros contínuos. Trate a contagem do retrato como foto daquele momento. As linhas parciais têm de ser deduplicadas dos totais já presentes no log.
4. Localize os diários correspondentes `villagecolony-actions-*.jsonl`, `villagecolony-blocks-*.jsonl`, `villagecolony-lots-*.jsonl`, as fotos `villagecolony-terrain-*.json.gz` e outros arquivos do mundo que a versão produziu. Confirme correspondência por horário, colônia e eventos. Aponte limites, deduplicação, janelas parciais, sobreposição e perda de dados.
5. Cruze log, diários, notas e imagens para explicar a sequência. Procure sucessos, falhas silenciosas e ausência de progresso apesar de tentativas. Para o mesmo evento em várias fontes, consolide a evidência e conte uma ocorrência. Para cada fonte, registre caminho, período, colônia, cobertura e lacunas.

### Relatórios do projeto

Comece por `scripts/game_report.py` conforme a Regra 344. Verifique o cabeçalho e os argumentos da revisão em uso. Use caminhos explícitos para impedir que o script selecione o diário mais recente de outra sessão. Se houver arquivos vizinhos de sessões diferentes, coloque somente cópias ou recortes pertinentes numa pasta temporária. O relatório combinado também procura lotes e terreno ao lado do log. Quando faltar diário de ações, use `--journal` sem arquivo para evitar a seleção automática. Grave o relatório intermediário com `--out` em uma pasta temporária.

```powershell
python scripts/game_report.py --log "<log-da-sessao>" --journal "<diario-de-acoes-da-sessao>" --out "<pasta-temporaria>/jogo.md"
python scripts/time_ledger.py "<log-da-sessao>"
python scripts/action_report.py "<diario-de-acoes-da-sessao>"
python scripts/cost_ledger.py "<log-da-sessao>"
python scripts/stock_report.py "<log-da-sessao>"
python scripts/terrain_evolution.py --mundo "<save-da-sessao>" --saida "<pasta-temporaria>/terreno.md"
```

Expanda a análise quando houver a fonte correspondente:

| Dado | Relatórios |
| --- | --- |
| Atividade, ações, tarefas e ordem dos eventos | `activity_report.py`, `action_report.py`, `task_report.py` e a linha do tempo por aldeão no relatório combinado |
| Estoques, cadeia de itens e suprimento excepcional | `stock_report.py`, `flow_report.py`, `supply_report.py` |
| Lotes, blocos modificados e fotos do terreno | `lot_report.py`, `block_report.py`, `terrain_report.py`, `terrain_evolution.py` (começo, linha do tempo e fim do chão, com o que melhorou, o que piorou e os piores lugares). Use `--colony` e `--out` no relatório de terreno quando aplicável |
| Bioma, notas, ações do jogador e estado persistido | `biome_report.py`, `player_report.py`, `state_report.py`. Restrinja mundos e arquivos à sessão |
| Desempenho observado | `cost_ledger.py` para `VC_COST`. Confira `VC_COST_PHASES`, Spark, TPS ou MSPT quando houver medição da mesma sessão |

Registre comandos executados, resultados e relatórios indisponíveis. Verifique se os scripts aceitaram os formatos da versão e se a amostra contém dados antes de usar a saída como prova.

## 3. Cobertura obrigatória

Use a matriz como ponto de partida. Descubra os demais elementos presentes na versão e na sessão pelo mapa de sistemas, regras, comandos e marcadores encontrados. Para cada linha, dê um resultado: **funcionou**, **falhou**, **inconclusivo** ou **não exercitado**. Justifique lacunas. Um sistema fica **funcionou** apenas para cenários com evidência positiva.

| Elemento | O que verificar |
| --- | --- |
| Instância, mundo e persistência | Inicialização, erros Java/Fabric, carregamento de chunks e entidades, fim da sessão, reinício ou reentrada quando ocorreu, retomada de obras e vínculos, dados persistidos e alterações do jogador. |
| Colônia, população e moradias | Adoção, limites e centro da vila, fusão de colônias, contratação e vagas, ofício, casa, cama, local de trabalho, baú, sono e saúde. Identifique mortes, desaparecimentos, quedas, resgates e travessias entre colônias. |
| Coordenação e navegação | Prioridades, pedidos, reservas, atribuição, execução, devolução, retomada e conclusão. Rastreie destino, caminho, ruas, portas, degraus, nós isolados, desvios, encalhes e recuperação. Verifique quem dependia da tarefa. |
| Terreno, bioma, água e lotes | Limites, alturas, apoios, encostas, material por bioma, margem natural e ligação ao leito, canais e passagens. Compare o mapa antes e depois. Verifique área, formatos de lotes e plantas compatíveis, cache de colunas, áreas ocupadas, atualização após edições e troca de chunks, busca de reserva e motivos de recusa. Distinga árvores removíveis, vegetação protegida e blocos do jogador. Cruze `VC_FREE_MAP`, `VC_LOT_TREES`, `VC_SITE_EDGE` e arquivos de lotes, quando presentes. Uma partícula parada pode representar uma marca retida. Use o progresso e os eventos para avaliar a varredura. |
| Obras e reparos | Ordem, motivo da espera, lote e orientação, piso sólido, volume livre, fundação, entrada conectada, paredes, telhado, iluminação e outros itens previstos no molde. Verifique sobreposição, peças inacessíveis ou postas de lado, materiais e retomada. Compare status da obra com blocos reais quando houver captura ou diário suficiente. |
| Mineiro e mina | Acesso na ida e na volta, alvo acima do apoio dos degraus, proteção dos degraus após expansões, escavação e reposição do revestimento, bloqueio de água/lava e iluminação. Cruze o grafo planejado, o aberto e o percurso do mineiro. Examine as rondas a cada 20 blocos na versão aplicável, corredores e curvas, escolha de parede, minério e retorno com carga. Verifique segundo arco, base sólida e vínculo da casa. Procure `VC_MINE_STAIR_BLOCKED`, `VC_SECOND_MINE` e `VC_SECOND_MINE_RESIDENT`. Avalie abrigos, fundo do mundo e subida quando previstos pela revisão e observados no cenário. |
| Lenhador | Casa na borda, espaço e recuperação do bosque, escolha de árvore em relação a pedidos, corte, coleta, replantio, estoque e proteção de árvores do jogador ou da vila. |
| Pedreiro | Pedidos e estoques de blocos minerais, escopo do ofício, fabricação, base da receita e entrega. Para arenito liso ou outra peça em falta, confira a receita e o produtor registrados na revisão e no bioma, inclusive dependência de fundição. |
| Fundidor | Fila de pedidos, matéria-prima livre após reserva, combustível, acesso e uso da fornalha, entrega parcial, saída, baús cheios e retomada após reposição. Após recusa, verifique se outra demanda viável avançou. |
| Carpinteiro | Pedido, madeira livre, bancada, receita, fabricação, transporte e depósito. Verifique conflito por madeira e repetição de encomenda já atendida. |
| Fazendeiro | Plantio, maturidade, colheita, replantio, sementes, alimentos e destino. Verifique baú cheio, perda de rendimento e retomada após liberar espaço. |
| Pastor, animais e currais | Rebanho por espécie e idade, reservas individuais, coleta, guia, disputa entre pastores, poste externo, integridade de cerca, entrada e saída, ordem de fechamento da porteira e soltura da guia, fuga, reprodução, tosquia, alimentação e abate. Cruze `VC_PENS`, `VC_FLOCK_EVENT` e `VC_FLOCK_HARVEST`. |
| Zelador e construtor | Verifique preparo, altura, limpeza, nivelamento e calçamento em relação ao plano de chão e à Regra 330. Para o construtor, confirme a origem e a retirada dos materiais, colocação, peças puladas, conclusão e reparo. Atribua cada ação ao ofício responsável. |
| Estoque, economia e origem dos blocos | Por item, compare coleta, retirada, produção, consumo, entrega, reservas, devoluções, baús e saldo quando as fontes forem completas. Siga matéria-prima → produtor → armazenamento → usuário. Conte separadamente itens ou blocos que surgiram por suprimento excepcional. Cite `VC_SUPPLY` e a regra, ou evidência faltante. Diferencie ações de jogador, mod e mundo no diário de blocos. |
| Interface e ações do jogador | Cheque comandos `/vc` usados, permissões, respostas, dados salvos, gráficos de lotes e mina, overlays e correspondência entre tela e eventos. Registre efeitos das ações do jogador e alterações indevidas. |
| Desempenho e telemetria | Custo por fase, média, p95, máximo e tamanho da amostra, faixa de colônias, repetição de varreduras e de navegação, sobrecarga por tick e erros de instrumentação. Relacione picos ao evento ou coluna. Use TPS/MSPT ou Spark apenas quando medidos, com intervalo e cenário. |

Inclua profissões adicionais registradas na revisão. Registre aldeões sem ofício, mas exclua-os das metas de tempo por profissão. Confirme a política vigente para trabalho entre profissões antes de avaliar ajuda ou coleta comum.

## 4. Medir cada aldeão e localizar retrabalho

1. Liste cada aldeão observado, por identificador ou nome e colônia. Registre profissão, tempo coberto, tarefa ou destino, entregas reais, motivo dominante de espera e evidência. Informe quantos aldeões foram identificados e quantos tiveram amostra utilizável. Indique explicitamente os observados sem série individual e os trabalhadores esperados sem registros.
2. Por profissão, agregue tempo de **trabalho, caminhada, espera, bloqueio, ócio e encalhe** dentro do expediente. Informe o denominador, a quantidade de aldeões, as janelas completas ou parciais e eventuais períodos sem telemetria. Separe sono e tempo fora do expediente. Identifique se segundos são conversão de tiques ou medição de relógio.
3. Aplique `CLAUDE.md` §0.4 e as Regras 50/51 da revisão: **mais de 40%** em espera + bloqueio + ócio + encalhe pede investigação; **mais de 10%** em bloqueio + encalhe indica travamento a investigar; a meta de **até 30%** (até 20% na 1.0) vale para ócio + bloqueio + encalhe por profissão. Sempre explique o que o aldeão esperava. Diferencie espera legítima, falta de atividade registrada e falha confirmada.
4. Reconstrua os casos críticos por sequência: pedido → atribuição → caminho → ação → entrega/devolução → nova tentativa. Conte quantas vezes o mesmo aldeão, tarefa e alvo repetiram o ciclo e quanto tempo isso custou. Informe a base das taxas de conclusão, devolução ou recusa. Diferencie tentativa normal, espera pela mesma dependência, devolução repetida e loop sem progresso.
5. Preencha a tabela comparativa obrigatória para todas as profissões, além da tabela por aldeão. Use uma linha por profissão e indicador, agrupadas por profissão. Inclua ofícios presentes em qualquer uma das duas sessões e marque a cobertura de cada um.

### Histórico por aldeão e ofício

Em toda auditoria, preserve uma pasta de dados por sessão em `reports/playtests/` e vincule-a ao relatório. Leia o cadastro final de cada save e cruze com os aldeões identificados nos diários. Inclua moradores sem ofício e os que mudaram de função, colônia ou morreram. Registre quem aparece só no cadastro e quem tem apenas histórico. Conserve os eventos sem autor com a atribuição em branco.

Use `scripts/profession_audit.py` em Python 3.11 ou posterior para exportar os diários com arquivo e linha de origem, o expediente `VC_TIME v2`, as ações e quantidades, as tarefas e os moradores. Indique a data local de início da sessão e repita `--save` e `--log` para entradas distintas. Use uma pasta de saída nova.

A partir da 0.4.289, o mod grava um diário por sessão em `<save>/villagecolony/actions/`. Cada evento pode trazer o UUID completo do aldeão, da colônia e da tarefa, o horário em UTC e a versão do mod. A auditoria importa os diários do dia indicado nos saves escolhidos. Use `--journal` para diários antigos ou uma sessão que começou no dia anterior. Se receber as duas cópias da mesma sessão, a auditoria usa a do save.

```powershell
python scripts/profession_audit.py --instance "<instância>" --date "AAAA-MM-DD" --save "<pasta-do-save>" --log "<log>" --out "reports/playtests/<sessão>"
```

O diário cobre as ações que a IA registra durante o jogo. Use `VC_TIME v2` para medir a distribuição do expediente. Para o carpinteiro, conte a espera do primeiro registro de insumos disponíveis até o começo do pedido. Deixe o indicador sem dados quando faltar um dos eventos.

Confira os totais contra os arquivos originais, as janelas duplicadas entre log e retrato e a presença dos nove ofícios em cada save. Compare dados do diário e do cadastro pela identidade e mantenha os recortes de ofício e colônia usados no momento da ação. Registre uma fusão no total do save e preserve as colônias em linhas próprias. As transições individuais mostram somente os intervalos registrados. Marque lacunas e anote quais ações, estados, causas e entregas a telemetria conseguiu observar.

### Tabela obrigatória por profissão

| Profissão | Indicador e unidade | Antes | Depois | Diferença | Base de cálculo e fontes | Resultado |
| --- | --- | --- | --- | --- | --- | --- |
| <ofício> | <indicador> | <valor ou lacuna> | <valor ou lacuna> | <depois menos antes> | <amostra das duas sessões> | <melhorou / estável / piorou / inconclusivo> |

Inclua para cada ofício:

- **Cobertura.** Aldeões identificados e com amostra válida, janelas cobertas, expediente em tempo lógico, sono e tempo fora do expediente quando medidos. Registre troca de profissão e entrada ou saída de aldeões.
- **Tempo.** Duração e percentual de trabalho, caminhada, espera, bloqueio, ócio e encalhe. Inclua as três somas das Regras 50/51, os limiares vigentes, os motivos dominantes e os três maiores desperdícios medidos.
- **Tarefas.** Pedidos, atribuições, inícios, conclusões, devoluções, cancelamentos e tarefas em aberto, quando registrados. Informe taxas com numerador e denominador. Registre encalhes físicos, reincidências por tarefa e alvo, motivos de devolução e tempo até conclusão ou devolução quando houver eventos pareados.
- **Resultado do trabalho.** Quantidades coletadas, produzidas, consumidas e entregues por tipo de ação e item, rendimento por hora de expediente e indicadores específicos de cada profissão conforme a seção 3. Registre faltas de material, depósitos bloqueados, retomadas e suprimentos excepcionais quando observados. Distinga indicadores, unidades físicas e ações repetidas.

Informe dados indisponíveis como **sem dados**. Use zero apenas quando uma fonte com cobertura suficiente comprovar a ausência de ocorrências. Para um indicador cuja direção depende do contexto, como tempo de caminhada, justifique a relação com entregas, segurança ou duração do ciclo.

## 5. Comparar sessões e julgar cada correção

1. **Monte a linha de base.** Vincule o relatório imediatamente anterior da mesma vila e identifique o último teste comparável anterior à correção específica. Registre versão carregada, mundo, colônia, cenário, período e fonte. Se a última auditoria já usava a correção, mantenha a comparação com ela e recupere a sessão anterior à mudança quando possível. Sem linha de base, registre a medida atual para uso futuro.
2. **Repita a cobertura.** Inclua todos os elementos e cenários da auditoria anterior, com seus IDs, coordenadas, condições iniciais, comandos, sinais de êxito e condições de falha. Acrescente os elementos novos da sessão. Se um cenário ainda exigir uma condição, como atingir 26 obras, registre **não reexercitado** e diga o que falta. Se foi exercitado com cobertura insuficiente ou condições incompatíveis, registre **inconclusivo**. Para reproduções, priorize condições equivalentes de terreno, população, demanda, estoque e oportunidade de executar a tarefa.
3. **Compare janelas equivalentes.** Registre duração, frequência de amostragem, volume de trabalho, quantidade de aldeões e oportunidades de falha nos dois lados. Use a mesma definição e unidade de cada indicador. Compare percentuais em pontos percentuais, taxas por oportunidade e, quando útil, por hora de expediente ou por aldeão. Preserve os valores brutos e explique mudanças de telemetria. Se o denominador anterior for zero, use diferença absoluta e explique a exposição. Compare também os recortes em que o problema poderia reaparecer.
4. **Julgue cada correção.** Vincule a falha original, a versão da correção, o resultado esperado, a métrica principal e os sinais de efeito colateral. Use o alvo definido no relatório anterior, no teste ou na regra; quando faltar, explicite o critério antes de interpretar a diferença. Registre separadamente a prova em jogo e a prova automatizada. Verifique se a tarefa útil foi concluída e compare também segurança, estoque, desempenho e demais ofícios que possam ter sido afetados. Uma redução de devoluções com menos pedidos concluídos exige investigar perda de trabalho ou transferência de espera.
5. **Dê o veredito em jogo.** Use **melhorou** quando o cenário comparável confirma benefício e os efeitos colaterais relevantes foram verificados. Use **estável** quando houve exposição suficiente e a diferença fica dentro do critério adotado. Use **piorou** para regressão demonstrada e **resultado misto** quando coexistem ganhos e perdas relevantes. Use **inconclusivo** se faltarem dados, comparabilidade ou exposição. Se outras mudanças ou condições puderem explicar o resultado, descreva a melhora observada e indique a atribuição como incerta.
6. **Feche o balanço da versão.** Diga se o mod melhorou **nos cenários exercitados**, quais correções trouxeram ganho, quais ficaram estáveis, onde houve regressão e o que segue aberto. Evite compensar perda de segurança ou de funcionamento com ganhos em contadores. Preserve o relatório anterior e liste os cenários e indicadores que deverão ser repetidos no próximo playtest.

| Elemento e cenário anterior | Correção e versão | Antes | Depois | Diferença | Evidência e comparabilidade | Veredito em jogo e próximo teste |
| --- | --- | --- | --- | --- | --- | --- |
| <ID, condição e indicador> | <mudança ou cenário de controle> | <valor e base> | <valor e base> | <unidade ou lacuna> | <fontes e limites> | <veredito e lacuna, se houver> |

Exemplo de aplicação. Na [auditoria da 0.4.183](relatorios/jogo-20261206-122225-auditoria.md), a água parou a escada em `(-28,42,51)`. Na candidata, repita o trecho e observe descida, preservação do piso, retorno e entrega com carga. Compare também retiradas e devoluções em condições equivalentes. Se o mineiro contornar a água, mas a volta com carga ficar sem observação, registre os dois resultados separadamente.

### Nota de 0 a 100, em toda auditoria

Pedido do autor de 26-12: medir sempre, comparar com a avaliação imediatamente anterior, dar uma nota de 0 a 100 e dizer o que piorou. Depois de julgar as notas do autor, rode:

```powershell
python scripts/playtest_score.py --log "<log-da-sessao>" --defeitos <n> --regressoes <n> --gravar --saida "<pasta-temporaria>/nota.md"
```

- `--defeitos` conta os defeitos distintos das notas que a auditoria confirmou. Pedido novo não conta. `--regressoes` conta quantos deles uma versão nossa criou.
- A régua é fixa e está em `RULER`, no script. Desde a régua 2, o degrau perto das casas só conta nas quatro direções em que se anda: a ladeira de 1 em 1 em diagonal não é degrau. Desde a régua 3, o tempo com a escada da mina parada vale 8 pontos. Desde a régua 4, o degrau contando a diagonal volta, com 4 dos 23 pontos do terreno. A sessão fica guardada em `docs/testing/notas-playtest.json`, e a comparação sai da linha anterior. Para recuperar uma sessão antiga, use `--fotos` e `--colonia`.
- Abra o relatório com a nota, a anterior e a tabela **O que piorou**, com a causa de cada linha. Mostre o que piorou mesmo quando a nota sobe.
- Diferença de até 2 pontos é empate. Diga quando a mudança vem do lugar, como um mundo que já nasceu com mais barranco: o script mostra como o chão nasceu e como ficou.

## 6. Entrega

Salve a auditoria em arquivo Markdown novo em `docs/testing/relatorios/`, seguindo a convenção existente de nome por sessão. Use uma saída distinta para o relatório automático e a análise final. Cite as fontes e recortes no relatório. Se houver suprimento excepcional sem fluxo de fabricação identificado, registre item, quantidade e regra no relatório e siga a orientação de registro em `TODO.md` do `CLAUDE.md` §0.2.2. Preserve os demais registros de estado e pendências.

Organize a entrega nestas seções:

1. **Nota e o que piorou.** A nota de 0 a 100, a anterior, os pontos por parte e a tabela do que piorou com a causa.
2. **Resumo para o jogador.** Versão confirmada, mundo, janela, balanço em relação à versão de referência, os três achados de maior impacto e o que ainda precisa aparecer no jogo.
3. **Fontes e cobertura.** Arquivos realmente analisados, período de cada um, contagem quando verificável, fontes ausentes, matriz de resultados e limitações. Relacione cada nota e anexo do autor ao achado correspondente.
4. **Aldeões e profissões.** Tabela por aldeão e tabela completa antes/depois por profissão, indicadores e três maiores perdas de tempo. Inclua devoluções e encalhes com causa e impacto quando conhecidos.
5. **Achados por prioridade.** Para cada item, informe ID, P0 crítico / P1 alto / P2 médio / P3 baixo, classificação da evidência, fato observado, esperado, trecho decisivo ou imagem, horário, colônia, coordenadas, regra e `arquivo:linha` quando útil. Distinga **CONFIRMADO**, **PROVÁVEL**, **SUSPEITA** e **EVIDÊNCIA_INSUFICIENTE** para a causa. Indique se é novo, recorrente, regressão ou confirmação positiva, com base comparável. Para hipótese aberta, diga qual observação a distinguiria.
6. **Comparação e efeito das correções.** Tabela de todos os cenários anteriores, resultados e lacunas por correção e balanço da versão. Cite as duas sessões e mantenha os indicadores comparáveis para a auditoria seguinte.
7. **Próxima decisão.** Para o primeiro alvo que merece ação, ofereça três opções: **A** direta, **B** que aproveita A e melhora a causa ou a medição, **C** mais abrangente ou de investigação quando a evidência for insuficiente. Em cada opção, mostre evidência, alcance, risco e como verificar. Recomende uma. Peça a escolha antes de implementar. Se nenhum defeito justificar correção, use as opções para escolher o próximo cenário de teste.
8. **Próximo playtest.** Liste o que repetir da matriz anterior para confirmar o efeito das correções. Dê o local, a condição inicial, o resultado esperado e o sinal de falha. Use comandos verificados na versão, como `/vc bioma nota <texto>`, `/vc salvar` perto do sino, `/vc lotes ligar` para observar o mapa e `/vc mina grafo ligar` perto do arco para conferir o caminho. Explique o que observar entre os comandos e quais arquivos ou imagens guardar. Proponha GameTests para futuras correções quando couber. Registre êxito em jogo só quando a sessão demonstrar o resultado.

Responda em português simples com o link do relatório, o que foi verificado, as lacunas e a próxima decisão do jogador. Termine a análise nesse ponto.
