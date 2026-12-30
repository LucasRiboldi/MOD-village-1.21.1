# TODO

Só o que está aberto, por ordem de importância para a versão 1.0. O que foi feito sai daqui e fica no commit, no
`CHANGELOG.md` e em `docs/releases/`. Prioridade: 🔴 impede a 1.0, 🟠 importante, 🟡 melhoria. Tamanho: P até 1 dia, M 2 a
4 dias, G uma semana ou mais.

- A lista antiga inteira, jogo por jogo, com 441 itens abertos, está em `docs/archive/technical/TODO-ate-2026-12-30.md`
  (`grep`). Em 30-12 ela foi enxuta assim: saíram os "conferir em jogo" de versões que já foram jogadas de novo e o que
  outra regra já resolveu; os iguais viraram um só. Nenhum item foi dado como feito sem a regra ou a versão que o fez.
- Os critérios da 1.0 e a evidência de cada um: `docs/audit/road-to-1.0/15-RELEASE-CRITERIA.md`.

## Falta jogar

- [ ] 🔴 **Jogar a 0.4.354 num mundo novo** — nada da 0.4.348 em diante foi jogado. O que olhar:
  [0.4.351](docs/releases/v0.4.351.md), [0.4.352](docs/releases/v0.4.352.md), [0.4.353](docs/releases/v0.4.353.md) e
  [0.4.354](docs/releases/v0.4.354.md).
- [ ] 🔴 Jogar com uma vila de mais de 20 dias: o Mineiro e o nivelamento não podem travar (Regras 776 a 778).
- [ ] 🔴 Dois jogos limpos seguidos da candidata, em três biomas, com até 15% de tempo perdido em todo ofício (G1) (G)
- [ ] 🟠 Primeira obra pedida em jogo por `/vc mae obra <modelo>`.
- [ ] 🟠 Flowing Fluids, instalado no jogo do autor: conferir a boca da mina e as fundações com água que se move.

## Tempo dos aldeões

- [ ] 🔴 Tempo perdido acima de 15% (Regra 51). As Regras 814 a 819 atacam Construtor, Fundidor e Lenhador; o efeito
  se prova no próximo jogo (`time_ledger.py`).
- [ ] 🟡 **Fazendeiro da taiga colheu menos na 0.4.354 simulada** (427 e 461 colheitas contra 589 na 0.4.353, sem mudança no trabalho dele). Repetir a
  simulação e, se cair de novo, achar a causa.
- [ ] 🟠 Pastor em vila de morro: na simulação do deserto o curral fica a 70 blocos das casas e 27 acima, e cada animal
  solto custa uma viagem de cerca de 1.700 tiques. Levar mais de um por viagem mexe em toda a travessia da porteira (M).
- [ ] 🟠 Plantação grande longe da pequena: o Fazendeiro anda entre as duas. Falta o autor escolher se o lote da
  plantação deve puxar para perto da outra.
- [ ] 🟡 Desvio repetido do Mineiro e Zelador parado com rua por calçar.
- [ ] 🟡 O trecho a pé do Mineiro até a pedreira da superfície (Regra 780) não tem teste próprio.
- [ ] 🟡 Segunda frente de mina com três ou mais mineiros (ADR-055 item 12): pede ADR nova antes do código (G).

## Obras, terreno e casas

- [ ] 🟠 Ciclo da colônia e obra: comprovar em jogo os limites do G2 (nenhuma obra parada mais de dois dias, nenhum lote
  recusado mais de três vezes).
- [ ] 🟡 Taiga simulada: 3 de 6 lotes limpos não serviram à obra que veio (`VC_LOT_KEPT … does_not_fit`); deserto, 2 de 14.
- [ ] 🟡 Três cactos de `desert_small_house_7` não acham apoio e seguram a obra por até um dia.
- [ ] 🟡 Criança parada embaixo da escada interna da casa grande, a dois blocos da cama; o resgate da noite funciona.
- [ ] 🟡 Quarteirões: o grafo de ruas só fecha retângulo pelo anel, pelas retas e pela ponta.
- [ ] 🟡 Estilo do bioma vizinho para biomas fora da tabela (ermos, picos de gelo, selva, floresta escura, cerejeira).

## Blocos que surgem sozinhos (buscar fabricação)

O autor decidiu em 27-12 que só a lã branca passa a ser produzida (Regra 769); o resto continua surgindo por ora. Maiores
números do jogo da 0.4.347 e da simulação da 0.4.352:

- [ ] 🟡 Farinha de osso (880), chão moldado (828), chão de fundação (79), corantes (77), ingredientes de cozinha (12),
  baú (3); em jogos anteriores, arenito liso, tora de carvalho, bambu, ferro cru e neve.
- [ ] 🟡 Reduzir a lista a exceções declaradas e medidas por jogo (G6) (M).

## Gravação e desempenho

- [ ] 🔴 Mundos de duas ou três versões publicadas lidos num teste; teste de parar e reabrir o servidor (M)
- [ ] 🔴 Ciclo da colônia repartido entre tiques, com orçamento de tempo. Na simulação do deserto o pico ainda passa de
  800 ms, na abertura do mundo (G)
- [ ] 🟠 Picos fora do ciclo: `BenchUpkeep` (até 934 ms), `GroundKeeper` (até 285 ms), `StrandedEscape` (até 222 ms).
- [ ] 🟠 Versão de esquema nos outros arquivos que o mod grava (P)
- [ ] 🟠 Livros de registro e diário gravados fora da linha do servidor (P); teto ou rotação deles e um interruptor das
  linhas `VC_*` em produção (P)
- [ ] 🟠 Estado só em memória: o plano do caminho (`PlannedPaths`) e as bocas antigas da mina (`MineEdge.PAST`).
- [ ] 🟠 Painel do jogador recortado pela vila dele: hoje manda todos os trabalhadores a todo jogador (P)
- [ ] 🟠 NullAway em `data/save` e `fabric/adapter` (M)
- [ ] 🟡 Perfil "carga" no Sentinela, com várias vilas e teto de custo por tique (M)
- [ ] 🟡 Estoque sem teto de pedregulho: conferir na lista de reservas (Regra 432).

## Servidor e outros mods

- [ ] 🔴 Servidor dedicado com 2 clientes por 30 minutos, com Spark e `cost_ledger.py` (M)
- [ ] 🔴 Matriz mínima com Lithium, FerriteCore, ModernFix e um mod de aldeão: o jogo sobe e o mundo abre (M)
- [ ] 🟠 Conferir as tochas da vila (Regra 811) num mundo com geração de terreno em paralelo.

## Experiência do jogador

- [ ] 🔴 Todas as mensagens em chaves de idioma, com inglês (M)
- [ ] 🔴 `/vc config` com interruptor por vila e pausa da colônia (M)
- [ ] 🔴 Guia curto do jogador em inglês e português: o que acontece, o que dá para fazer, como parar, como marcar um baú
  para a vila (Regra 809) e como manter um aldeão fora dela (Regra 810) (M)
- [ ] 🟠 README de jogador separado do de desenvolvimento; capturas e GIF (P)
- [ ] 🟡 Mensagem do Fundidor: "none of N colony chests had" mente quando o cru existe e a reserva o impede.

## Publicação

- [ ] 🔴 Declaração de uso de IA no README e nas páginas (P)
- [ ] 🔴 Procedência do ícone, das texturas e das estruturas, com `NOTICE`. O autor decidiu em 26-12 que
  `big_house_mod.nbt`, cópia editada de uma casa do jogo, fica no JAR (P)
- [ ] 🔴 Páginas no Modrinth e no CurseForge com descrição em inglês, ícone, galeria e lista de mudanças (M)
- [ ] 🟠 Versão semântica a partir do corte de funcionalidades; canais beta e estável (P)

## Regras, medidas e ferramentas

- [ ] 🟠 Estado e implementação nas regras de `docs/RULES.md` que não têm essas colunas (M)
- [ ] 🟠 Número próprio para o teto de 15% de ócio: "Regra 51" tem dois sentidos (P)
- [ ] 🟠 Fechar os conflitos C-12, C-13 e C-15 de `docs/audit/RULE-RECONCILIATION.md` (P)
- [ ] 🟡 `scripts/biome_report.py` quebra ao ler o `VC_TIME` versão 2 (P)
- [ ] 🟡 `scripts/time_ledger.py` quebra no console do Windows sem `PYTHONIOENCODING=utf-8` (P)
- [ ] 🟡 A tabela de alcance do `terrain_report.py` marca uma coluna só quando o centro da vila não é pisável (P)
- [ ] 🟡 Bateria de escassez: falta total de madeira, água, semente, animal, ferramenta e baú (M)

## Depois da 1.0 (dívida declarada)

- [ ] Contexto por servidor no lugar dos serviços estáticos de `VillageColonyMod` (G)
- [ ] NullAway em toda a camada `fabric` (G)
- [ ] Nenhum método acima de complexidade cognitiva 25; teto por complexidade no lugar do de 500 linhas (M)
- [ ] Mutação estendida a pacotes puros de `fabric/work`; propriedades jqwik nos sistemas com mais sobreviventes (M)
- [ ] Subir as regras cujo teste só usa a classe indicada para um teste que prova o comportamento
- [ ] `doMobGriefing` ou gamerule própria para o trabalho que altera terreno (M)
- [ ] Migração da fronteira da mina entre formas, em vez de descartá-la (G)
- [ ] Sistemas novos, sem decisão: transporte físico de itens, itens de outros mods, cavalos
- [ ] Cobertura de `fabric.command` e do cliente; camada visual de cliente no Sentinela

## Regra de teste

Todo teste novo ou alterado: **o commit diz a mutação feita e que o teste caiu com ela**. Teste que passa com a regra
desligada não entra como prova. Cenário fora da arena de 8x8 bate na barreira da borda.

## Decidido, não fazer

- Obra antiga fica como está: mudanças valem daqui para frente (casas antigas sem piso não são refeitas).
