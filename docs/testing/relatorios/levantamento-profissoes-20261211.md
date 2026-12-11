# Levantamento das profissões — últimas 10 partidas (06-12 a 11-12)

Fontes: `latest.log` e `logs/*.log.gz` do TLauncher (linhas `VC_TIME`), diários `villagecolony-actions-*.jsonl`
e notas `VC_BIOME_NOTE`. Ferramentas: `scripts/time_ledger.py`, `scripts/action_report.py`.

| # | Partida | Versão | Log | Formato `VC_TIME` |
|---|---|---|---|---|
| 1 | 11-12 09:42 | 0.4.225 | `latest.log` | v2 |
| 2 | 11-12 02:52 | 0.4.224 | `2026-12-11-2` | v2 |
| 3 | 10-12 23:00 | 0.4.223 | `2026-12-10-3` + `2026-12-11-1` | v2 |
| 4 | 10-12 09:17 | 0.4.209 | `2026-12-10-2` | v2 |
| 5 | 09-12 22:17 | 0.4.199 | `2026-12-09-2` | v2 |
| 6 | 09-12 21:21 | 0.4.199 | `2026-12-09-1` | v2 |
| 7 | 08-12 00:28 | 0.4.184 | `2026-12-08-1` | v1 |
| 8 | 06-12 15:59 | 0.4.184 | `2026-12-06-6` + `2026-12-07-1` | v1 |
| 9 | 06-12 05:44 | 0.4.183 | `2026-12-06-4` | v1 |
| 10 | 06-12 02:19 | 0.4.182 | `2026-12-06-3` | v1 |

**Cuidado na leitura.** O formato v1 (até a 0.4.184) separa caminhada, espera, bloqueio e encalhe; o v2 separa
deslocamento profissional, falhas de navegação e "sem demanda". As colunas abaixo juntam os dois:
deslocamento = `walk` ou `professional_travel + logistics_travel`; bloqueio = `blocked` ou
`productive_blocked + navigation_failure + behavior_failure`. Usa-se a **mediana por partida**, para as sessões de
6 a 8 horas não dominarem a média.

## Mediana das 10 partidas (% do expediente)

| Profissão | Trabalho | Deslocamento | Sem demanda | Ócio | Bloqueio | Regra 51 (≤ 15%) | Sem trabalhar | Regra 51 estourada |
|---|---|---|---|---|---|---|---|---|
| Fazendeiro | **68** | 21 | 0 | 3 | 2 | **9** | 9 | 3/10 |
| Construtor | 33 | 9 | 0 | 52 | 2 | 54 | 54 | 10/10 |
| Carpinteiro | 11 | 5 | 22 | 64 | 0 | 64 | 85 | 10/10 |
| Mineiro | 10 | 18 | 0 | 61 | 0 | 61 | 64 | 8/10 |
| Zelador | 9 | 51 | 0 | 37 | 1 | 40 | 40 | 9/10 |
| Pastor | 8 | 32 | 0 | 50 | 2 | 57 | 62 | 10/10 |
| Lenhador | 6 | 46 | 0 | 45 | 0 | 47 | 47 | 9/10 |
| Pedreiro | 4 | 3 | 14 | 75 | 0 | 75 | 92 | 10/10 |
| Fundidor | 4 | 0 | 27 | 63 | 0 | 63 | 93 | 9/10 |

## Trabalho efetivo por partida (%), da mais antiga à mais nova

| Profissão | 0.4.182 | 0.4.183 | 0.4.184a | 0.4.184b | 0.4.199a | 0.4.199b | 0.4.209 | 0.4.223 | 0.4.224 | 0.4.225 |
|---|---|---|---|---|---|---|---|---|---|---|
| Fazendeiro | 71 | 47 | 66 | 83 | 70 | 59 | 80 | 82 | 20 | 62 |
| Construtor | 32 | 6 | 10 | 9 | 50 | 37 | 35 | 40 | 48 | 27 |
| Mineiro | 4 | 0 | 1 | 1 | 9 | 15 | 30 | 11 | 34 | 62 |
| Zelador | 18 | 22 | 47 | 29 | 2 | 6 | 3 | 4 | 7 | 10 |
| Carpinteiro | 6 | 3 | 5 | 4 | 12 | 10 | 14 | 15 | 15 | 13 |
| Fundidor | 4 | 0 | 1 | 1 | 2 | 11 | 5 | 7 | 12 | 22 |
| Pedreiro | 3 | 2 | 1 | 1 | 5 | 6 | 4 | 8 | 8 | 13 |
| Pastor | 1 | 0 | 0 | 1 | 14 | 6 | 12 | 11 | 10 | 10 |
| Lenhador | 5 | 2 | 2 | 1 | 8 | 9 | 6 | 10 | 9 | 6 |

## Tarefas e motivos (diários de ação, somados)

| Profissão | Pegas | Fechadas | Soltas | Motivos mais frequentes |
|---|---|---|---|---|
| Mineiro | 1967 | 21 (1%) | 1922 | encalhado 594×; descida cavada parou 491×; sem progresso 341×; "got no closer" 204× |
| Pastor | 351 | 112 (32%) | 215 | **cercado (`fenced in`) 817×**; não alcança a ovelha 92×; aproximação esgotada 73× |
| Lenhador | 441 | 181 (41%) | 252 | não chega à árvore 183×; parado 65×; travou duas vezes no mesmo ponto 21× |
| Construtor | 555 | 401 (72%) | 144 | andou sem chegar 2159×; sem material 1558×; sem lugar para ficar 417× |
| Zelador | — | — | — | caminho inalcançável 891×; terreno mudou ou protegido 287× |
| Fazendeiro | 596 | 0 | 166 | cancelada no fim do expediente 379×; não alcança a plantação 155×; cercado 76× |
| Fundidor | 2170 | 2032 (94%) | 131 | nada no raio 50×; sem argila nos baús 24× |
| Carpinteiro | 2686 | 2671 (99%) | 5 | — |
| Pedreiro | 2609 | 2597 (100%) | 2 | — |

## Leitura por profissão

- **Fazendeiro:** o único dentro da Regra 51. A tarefa de colher nunca "fecha", só é cancelada no fim do expediente:
  é a contabilidade da tarefa contínua, não falta de trabalho. A queda para 20% na 0.4.224 foi numa partida de 5 minutos.
- **Mineiro:** melhora contínua (de 0–4% para 62% na 0.4.225), mas 98% das tarefas são soltas: encalhe, descida cavada
  e "got no closer". A 0.4.227 ataca a descida cavada e o caminho; falta confirmar no jogo.
- **Construtor:** ócio de 52% e "andou sem chegar" ou "sem material" milhares de vezes. Fica sem obra alcançável.
- **Artesãos (carpinteiro, pedreiro, fundidor):** fecham 94–100% das tarefas em 16–30 s; o ócio vem de falta de
  pedido (22–27% "sem demanda" mais 63–75% de ócio). A cadeia de alternativas da Regra 51 (manutenção do próprio ofício)
  não os ocupa.
- **Zelador:** metade do tempo andando; "caminho inalcançável" 891×. O trabalho caiu de 18–47% (v1) para 2–10% (v2):
  pode ser a troca de formato da medição ou uma perda real; precisa de checagem.
- **Pastor:** "cercado" 817× é o maior bloqueio isolado de uma profissão; metade das tarefas de lã é solta.
- **Lenhador:** 46% andando e 6% cortando; árvores longe ou inalcançáveis.

## Notas do autor ligadas às profissões

| Partida | Nota | Profissão |
|---|---|---|
| 0.4.225 | fazendeiro e zelador pulando em cima da casa | fazendeiro, zelador (no `TODO.md`) |
| 0.4.209 | árvores da taiga ficam pela metade; o lenhador deve tirar primeiro as de dentro da vila | lenhador |
| 0.4.209 | o nivelamento do zelador deixa blocos sem corrigir | zelador |
| 0.4.199 | bloco pisado no caminho pode ser tirado pelo zelador para nivelar (7×) | zelador |
| 0.4.199 | pastor travado, segurando animal à noite | pastor |
| 0.4.199 | mineiros não entraram ou não continuaram na mina | mineiro |

As notas de 0.4.199 e 0.4.209 foram tratadas nas versões 0.4.200–0.4.215 segundo o registro; a confirmação no jogo
continua pendente.

## Análise estatística do tempo perdido (diários de ação das 10 partidas)

Base: registros `STATE` (o estado anterior, o motivo e quanto durou), `TASK_TAKEN` → `TASK_DONE`/`TASK_RELEASED`,
falhas repetidas no mesmo bloco e ações repetidas no mesmo bloco. Fora do expediente (`OFF`, `SLEEP`) não entra.
"Mediana" é por partida; "partidas" conta em quantas a fatia passou de 5% do expediente.

### Maiores fatias do expediente sem trabalho

| Profissão | Estado e motivo | Mediana | Partidas ≥ 5% | Horas somadas |
|---|---|---|---|---|
| Fundidor | parado, sem motivo registrado | 88% | 10/10 | 92 |
| Pedreiro | parado, sem motivo registrado | 66% | 10/10 | 93 |
| Lenhador | andando | 58% | 10/10 | 30 |
| Pastor | parado | 36% | 9/10 | 19 |
| Carpinteiro | parado, sem pedido aberto | 35% | 10/10 | 43 |
| Mineiro | parado | 33% | 10/10 | 49 |
| Construtor | parado | 29% | 10/10 | 32 |
| Mineiro | andando (74% dessa caminhada termina em espera) | 26% | 9/10 | 63 |
| Construtor | travado na tarefa de obra (rótulo `BUILD:OAK_PLANKS`; causa: não chega à peça) | 21% | 8/10 | 8 |
| Zelador | parado esperando calçamento | 11% | 8/10 | 11 |
| Pastor | travado conduzindo o animal | 10% | 6/10 | 20 |

### Tempo de tarefa pega e depois largada

| Profissão | Até fechar | Até largar | Perdido |
|---|---|---|---|
| Mineiro | 1,4 h | 280,5 h | 99% |
| Pastor | 1,7 h | 22,2 h | 93% |
| Lenhador | 17,6 h | 45,2 h | 72% |
| Construtor | 26,8 h | 22,2 h | 45% |
| Carpinteiro, pedreiro, fundidor | 195 h | 0,5 h | 0% |
| Fazendeiro | — | — | tarefa contínua: só fecha no fim do expediente (contabilidade, não perda) |

### Laços: o mesmo aldeão falha 3 ou mais vezes no mesmo bloco

| Profissão | Laços | Falha |
|---|---|---|
| Construtor | 115 | sem material |
| Construtor | 104 | andou sem chegar |
| Pastor | 84 | cercado |
| Mineiro | 64 | descida cavada parou (sem lado para o próximo degrau) |
| Mineiro | 24 | "got no closer" |
| Zelador | 22 | caminho inalcançável |
| Lenhador | 19 | não chega à árvore |

### Esperas cruzadas: o construtor sem material × o fornecedor

**Correção (11-12):** `BLOCKED BUILD:OAK_PLANKS` é o rótulo da tarefa de obra (tipo e material principal), não a causa.
Não há espera cruzada por tábua; o carpinteiro tinha tábua e a gastou em escada de valor (Regra 133).

O que veio antes de cada tempo travado do construtor (horas somadas): andou sem chegar à peça 3,5 h; esperou sem
trabalhar 2,2 h; sem material 0,8 h. As peças postas de lado por falta de material: tora de carvalho 654, pedregulho 624,
madeira e tora de abeto 154.

| Falta | Peças de lado | O fornecedor naquele instante |
|---|---|---|
| Pedregulho | 624 | mineiro **parado 58%**, andando 20%, fora do expediente 19% |
| Tora de carvalho | 654 | lenhador andando 80%, **parado com pedido esperando quem o pegue 14%** |

Obra sem construtor, recusada por "base com buraco de mais de 1 bloco ou com água": 0.4.225 30% das linhas de estado,
0.4.209 14%, 0.4.199b 15%, 0.4.182 12%.

O carpinteiro fechou 31 pedidos sem fazer nada porque a obra reservava o cru ("the open build still needs …"),
repetidos a cada 30 s.

### Trabalho repetido no mesmo bloco

- **Zelador:** 27% dos nivelamentos repetem um bloco já nivelado. Na 0.4.184 foram 1699 "nivelamentos" da mesma peça
  da vila em 10 s de intervalo; nas versões novas sobra pouco, mas na 0.4.225 ele limpou a frente da porta ou da escada
  da mina em (-253, 85, 217) 5 vezes em 3 min: algo põe o bloco de volta.
- **Fazendeiro:** farinha de osso e colheita repetem nos mesmos canteiros (ciclo esperado). A farinha de osso surge sem
  origem (1552 na 0.4.225), já registrada no `TODO.md`.
- **Mineiro:** 5% das quebras repetem um bloco já quebrado.
