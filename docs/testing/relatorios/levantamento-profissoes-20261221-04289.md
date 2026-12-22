# Trabalho das nove profissões e correções candidatas

Levantamento de 21/12/2026. A Savana e a Taiga foram jogadas na **0.4.289**. A **0.4.290** está instalada no TLauncher e ainda aguarda playtest. Usei os dois saves atuais como referência para medir o que mudar no próximo jogo. [Auditoria e notas dos saves](jogo-20261221-2011-04289-savana-taiga-auditoria.md)

## Como ler os números

- A Savana tem 87 janelas de expediente e 55.556 registros no diário. A Taiga tem 17 janelas e 15.095 registros. Em cada colônia, o último retrato mostra 24 aldeões, 15 com profissão. O conjunto contém 3.335 registros que o diário não atribuiu a um aldeão.
- **Trabalho** e **caminhada** são parcelas do expediente. Trabalho inclui movimentos que a régua já classifica como parte da execução. **Perda com demanda** reúne o tempo ocioso, bloqueado ou gasto em falhas quando havia trabalho. A caminhada profissional é medida à parte. A falta de demanda fica fora do cálculo dessa perda. As duas primeiras colunas usam o expediente inteiro. A terceira usa apenas o tempo com demanda.
- Cada par de números segue a ordem **Savana / Taiga**. As ações são ocorrências registradas. Uma mesma área ou alvo pode aparecer mais de uma vez. [Planilha por profissão](../../../reports/playtests/20261221-04289-savana-taiga/profissoes.csv) · [Planilha por aldeão](../../../reports/playtests/20261221-04289-savana-taiga/aldeoes.csv) · [Janelas](../../../reports/playtests/20261221-04289-savana-taiga/janelas.csv) · [Notas](../../../reports/playtests/20261221-04289-savana-taiga/notas.csv)

## O que cada profissão fez

| Profissão | Trabalho (%) | Caminhada (%) | Perda com demanda (%) | Entregas e registros |
| --- | ---: | ---: | ---: | --- |
| Construtor | 29,09 / 14,35 | 8,0 / 4,6 | **62,87 / 81,01** | 41 / 4 tarefas concluídas. 3.681 / 323 colocações. |
| Carpinteiro | 19,77 / 25,30 | 7,4 / 7,9 | 37,96 / 31,75 | 1.021 / 318 tarefas concluídas. Nenhuma devolução registrada. |
| Fazendeiro | 38,61 / 47,18 | 56,8 / 31,1 | 4,56 / 21,75 | 5.330 / 1.010 ações de colheita. 8.415 / 2.045 ações com farinha de osso. |
| Zelador | 13,92 / 19,95 | 52,9 / 55,7 | 33,14 / 23,63 | 906 / 268 ações de pavimentação. 3.008 / 466 ações de nivelamento. |
| Lenhador | 8,18 / 8,64 | 48,7 / 43,2 | **43,09 / 48,16** | 252 / 61 registros de derrubada. 17 / 3 tarefas devolvidas por falta de avanço. |
| Pedreiro | 19,32 / 14,77 | 15,9 / 4,0 | 22,51 / 34,22 | 310 / 106 tarefas concluídas. Nenhuma devolução registrada. |
| Mineiro | 61,12 / 43,66 | 19,4 / 15,1 | 19,48 / **41,19** | 12.237 / 4.110 registros de mineração. 18 / 4 tarefas devolvidas. |
| Pastor | 11,20 / 18,22 | 43,1 / 36,2 | **45,53 / 44,02** | 209 / 42 ações de tosquia. 26 / 2 tarefas devolvidas. |
| Fundidor | 17,86 / 13,68 | 14,0 / 3,5 | 31,60 / **54,18** | 201 / 77 tarefas concluídas. 12 / 11 devolvidas. |

A régua marcou falta de demanda em 56,3% / 51,4% do expediente do Carpinteiro, 54,6% / 71,5% do Pedreiro e 53,4% / 62,5% do Fundidor. O registro de tarefas concluídas não cobre todos os tipos de trabalho. O diário mostrou colheita e nivelamento mesmo em janelas sem esse registro.

### O que corrigir ou conferir

1. **Construtor.** Maior perda nos dois biomas. Das 406 peças adiadas na Savana, 287 tiveram problema de aproximação e 118 de material. Houve dois avisos envolvendo acácia e uma tarefa que citava carvalho. Conferir o tipo de madeira antes de atribuir a causa. Testar uma peça bloqueada ao lado de outra acessível e a chegada do material certo.
2. **Lenhador.** As 20 devoluções dos dois biomas registraram falta de avanço. Testar que ele deixa a árvore inacessível em espera, escolhe outra e reavalia a primeira quando a passagem abre.
3. **Pastor.** Na Savana, 10 devoluções citaram ovelha sem acesso e outras 10 citaram falta de ovelha com lã no raio. O teste deve separar espera pela lã de portão bloqueado. Com uma ovelha acessível e outra bloqueada, confirmar que ele tosquia a acessível.
4. **Fundidor.** Na Taiga, a perda chegou a 54,18%. O log soma 243 s de bloqueio em alto-forno, 209 s em fornalha e 63 s em arenito liso. Testar se ele atende um pedido pronto enquanto outro espera matéria-prima e se retoma o pedido quando ela chega.
5. **Mineiro.** Na Savana, o bom desempenho total esconde o fim do expediente sem mineração. Na Taiga, a perda passou de 40%. Repetir no jogo a retomada do carvão, a passagem pela escada e a entrega no depósito. A 0.4.290 já tem prova em GameTest para a retomada e o reparo seguro da passagem. A análise usou diário, retratos e log de trabalho.
6. **Fazendeiro.** Caminhar ocupou 56,8% do expediente da Savana. A sessão também registrou água escapando e 21 tarefas devolvidas por acesso à plantação. Na Taiga, o diário registrou crescimento da horta e alvos de adubo compartilhados. Conferir em jogo as correções de irrigação, expansão aprovada e divisão do adubo da 0.4.290. Depois medir o trajeto entre linhas próximas.
7. **Zelador.** Caminhar ocupou mais da metade do expediente nos dois biomas. Na Savana, houve 64 registros de rota inválida e 27 de terreno alterado ou protegido. Medir se concluir trechos vizinhos na mesma ida reduz caminhada. Conferir se ele alcança a entrada e preserva áreas protegidas.
8. **Carpinteiro.** As entregas ocorreram em ambos os biomas. Na Savana, há registro de espera por defumador e tábuas. Rastrear o item da oficina à obra quando a espera ocorrer, verificando a prioridade já adotada para a etapa em andamento.
9. **Pedreiro.** O log da Taiga registra 97 s de bloqueio ligado ao ingrediente de tijolos de pedra. Verificar se a chegada do insumo repõe o estoque e atende a obra que espera.

## Outros sinais que merecem correção ou nova medição

| Área | O que apareceu | Próxima prova |
| --- | --- | --- |
| Suprimento da Savana | Regra 51, 78 unidades em sete ocorrências. Foram 46 lãs brancas, 16 troncos de acácia, 14 bambus e 2 canas. A Regra 148 registrou outras 283 unidades no fechamento de obras. | Seguir do pedido até coleta, produção, depósito e consumo. Anotar em qual ponto cada item ficou. |
| Suprimento da Taiga | Regra 128, 310 unidades por espera longa. Foram 192 trigos e 118 lãs brancas. | Rastrear as entregas do Fazendeiro e do Pastor aos pedidos que dispararam o suprimento. |
| Terreno e entradas | Último `VC_GRADE` da Savana apontou 2 portas bloqueadas, 5.440 pendências e 1.731 desníveis marcados. Na Taiga foram 0, 1.389 e 225. | Usar `/vc terreno_historico ligar` e `/vc terreno_historico medir` na 0.4.290, antes e depois do nivelamento. Conferir água, desníveis e caminhos entre entradas. Os pontos já testados cobrem apenas parte da vila. |
| Camas e travamentos | Um `VC_BED_LOST` na Savana atingiu aldeão sem profissão, com cama ainda válida e livre. Houve 903 / 151 registros `VC_STUCK`, incluindo várias etapas do mesmo travamento. | Rastrear a reserva desse caso e contar travamentos por ocorrência e alvo. Conferir pausa, tentativa de refazer o caminho e recuperação. |
| Desempenho | Em 106 ciclos amostrados de uma colônia, 95% ficaram em até 154,50 ms. Em 1.006 construções do grafo de ruas, 95% ficaram em até 225,76 ms. | Repetir na 0.4.290 com população próxima. Medir atualização dos trabalhadores e das ruas em separado. As amostras registram duração dessas rotinas no servidor. |

## O que falta para a beta

A 0.4.289 ultrapassou o limite de **40% de perda com demanda** em cinco profissões. Construtor, Lenhador e Pastor passaram do limite nos dois biomas. Mineiro e Fundidor passaram na Taiga. A beta exige todos os ofícios com até 40% em dois biomas, por dois playtests seguidos. A rodada de testes automatizados da 0.4.290 registrou 1.610 GameTests aprovados. Ainda falta medir o expediente real com a 0.4.290. [Critério da beta](../../audit/road-to-1.0/14-RELEASE-ROADMAP.md) · [Verificação e instalação da candidata](../../../HANDOFF.md)

A 0.4.287 ajuda a identificar casos recorrentes, como tarefas devolvidas na mina e falta de arenito na fundição no Deserto. Os saves, as colônias e os períodos de trabalho variam entre as rodadas. Uma comparação de evolução precisa acompanhar as mesmas colônias em condições próximas. [Auditoria dos cinco saves](jogo-20261220-1945-04287-cinco-saves.md)

## Escolhas para o próximo ciclo

| Opção | O que muda | Prova e esforço |
| --- | --- | --- |
| A | Corrigir primeiro o acesso do Construtor às peças da obra. | GameTest com peça bloqueada e outra acessível. Esforço médio e mudança localizada. |
| **B ⭐** | Trabalhar em três etapas, começando pelo Construtor, seguido por Lenhador e Pastor. Repetir em jogo os casos de fazenda e mina já corrigidos na 0.4.290. | Um GameTest por causa e nova medição das duas colônias. Esforço alto. Cada correção pode ser medida separadamente. |
| C | Criar uma regra comum para registrar por que uma tarefa parou e reavaliá-la quando a passagem ou o estoque mudar. Aplicar aos poucos, incluindo a fundição. | Testar caminhos, materiais e retomadas por profissão. Esforço muito alto e alcance maior sobre as filas de trabalho. |
