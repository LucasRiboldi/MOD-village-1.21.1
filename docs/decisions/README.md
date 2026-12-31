# Decisões de arquitetura (ADR)

Índice gerado em 2026-11-13 a partir dos arquivos desta pasta. **Estado** é o da decisão hoje; **Emendada por** lista as
ADRs que dizem emendá-la no próprio cabeçalho. O texto de cada ADR é a fonte: em divergência, vale o arquivo, e o índice
se corrige. ADR nova pega o próximo número livre (o maior hoje é 055) e entra aqui no mesmo commit.

| ADR | Título | Estado | Emendada por |
|---|---|---|---|
| [001](ADR-001-Core-Principles.md) | Core Principles | Aceita |  |
| [002](ADR-002-Chunk-Loading-Strategy.md) | Chunk Loading Strategy | Aceita |  |
| [003](ADR-003-Village-Detection.md) | Village Detection | Aceita, emendada | ADR-066 |
| [004](ADR-004-Mixin-Policy.md) | Mixin Policy | Aceita |  |
| [005](ADR-005-Core-Type-Isolation.md) | Core Type Isolation | Aceita |  |
| [006](ADR-006-Package-Layout.md) | Package Layout | Aceita |  |
| [007](ADR-007-Colony-Merge.md) | Colony Merge | Aceita |  |
| [008](ADR-008-Block-Orientation.md) | Block Orientation | Aceita |  |
| [009](ADR-009-Autonomous-Village-Evolution.md) | Autonomous Village Evolution | Aceita |  |
| [010](ADR-010-Lending-A-Hand-When-Work-Stalls.md) | A mão emprestada: o trabalhador troca de foco quando o dele não anda | Revertida em parte |  |
| [011](ADR-011-Producer-Profession-Growth.md) | Architecture Decision Record 011 | Substituída em parte |  |
| [012](ADR-012-Player-World-Changes.md) | Releitura do mundo após alterações do jogador | Aceita, emendada |  |
| [013](ADR-013-Mine-Route-Rerouting.md) | Ciclo finito da mina e troca da boca no limite | Aceita |  |
| [014](ADR-014-Smelter-Surface-Gathering.md) | Coleta de superfície do fundidor | Aceita |  |
| [015](ADR-015-Construction-First-Material-Distribution.md) | Prioridade híbrida de materiais e cobertura de blocos | Aceita |  |
| [016](ADR-016-construction-economy-and-site-discovery.md) | Economia de construção e descoberta de lotes | Aceita |  |
| [017](ADR-017-lot-ground-and-road-area.md) | Elegibilidade de lotes e area de estrada | Aceita |  |
| [018](ADR-018-village-foundation-contract.md) | Contrato de fundacao automatica da vila | Substituída em parte |  |
| [019](ADR-019-vanilla-structure-catalog-and-terrain-safe-gathering.md) | catálogo Vanilla explícito e coleta segura fora da vila | Aceita |  |
| [020](ADR-020-reparo-ciclico-e-viveiro-da-vila.md) | reparo cíclico de construções e viveiro da vila | Aceita |  |
| [021](ADR-021-pastor-canonico-e-migracao-do-criador.md) | Pastor canonico e migracao do Criador | Aceita |  |
| [022](ADR-022-construction-supply-when-biome-has-no-route.md) | Suprimento de construcao sem rota no bioma | Aceita |  |
| [023](ADR-023-deferred-unsupported-construction-pieces.md) | Pecas de construcao sem apoio permanecem pendentes | Aceita |  |
| [024](ADR-024-physical-warehouse-index.md) | Armazém físico por fotografia (WarehouseIndex) | Retirada (13-11) |  |
| [025](ADR-025-mineiro-autonomo.md) | Mineiro autônomo: mina andável, movimento com ações e registro de veios | Aceita |  |
| [026](ADR-026-bosque-fundacional-da-vila.md) | bosque fundacional da vila | Aceita |  |
| [027](ADR-027-water-mine-access.md) | Acesso selado de mina sob agua e eixos 3x3 | Aceita |  |
| [028](ADR-028-regra-nao-cria-recurso-retirada.md) | Retirada da regra "a colônia não cria recurso" | Aceita |  |
| [029](ADR-029-oficio-da-colonia-exclui-oficio-vanilla.md) | Ofício da colônia exclui ofício Vanilla | Aceita |  |
| [030](ADR-030-profession-policies.md) | Políticas de profissão por mundo | Aceita |  |
| [031](ADR-031-village-resource-sweep-and-fluid-index.md) | Varredura de recursos pela caixa da vila | Aceita |  |
| [032](ADR-032-profession-chest-reserved-slots.md) | Slots reservados nos baús profissionais | Substituída em parte |  |
| [033](ADR-033-emergency-mine-overflow-storage.md) | Armazenamento de emergência no salão da mina | Aceita |  |
| [034](ADR-034-emendas-constituicao-2026-10-06.md) | Emendas à Constituição e reconciliação da fundação | Aceita |  |
| [035](ADR-035-direcao-tecnica-pos-auditoria.md) | Direção técnica depois da auditoria | Aceita |  |
| [036](ADR-036-decisoes-do-autor-2026-10-06.md) | Decisões do autor de 2026-10-06 | Aceita |  |
| [037](ADR-037-decisoes-do-playtest-2026-10-07.md) | Decisões do autor depois do playtest de 2026-10-07 | Aceita |  |
| [038](ADR-038-rotinas-e-trajetos-2026-10-07.md) | Rotinas, trajetos e ócio das profissões | Aceita |  |
| [039](ADR-039-decisoes-pendentes-2026-10-07.md) | Respostas às pendências de 07-10 | Aceita |  |
| [040](ADR-040-despacho-fisico-de-material-da-obra.md) | Despacho fisico de material da obra | Aceita |  |
| [041](ADR-041-decisoes-da-auditoria-2026-10-10.md) | Decisões do autor sobre a auditoria de 10-10 | Aceita |  |
| [042](ADR-042-mina-em-rede.md) | Mina em rede: poço seguro, níveis em grafo e caminho só pelo que está pronto | Aceita |  |
| [043](ADR-043-hierarchical-road-graph.md) | Grafo hierárquico de ruas com migração compatível | Aceita, emendada | ADR-050 |
| [044](ADR-044-mae-region-safety.md) | Elegibilidade e escrita supervisionada do MAE | Aceita, emendada | ADR-047 |
| [045](ADR-045-mae-terrain-road-chain.md) | Terreno local e prova encadeada de ruas MAE | Aceita, emendada | ADR-047 |
| [046](ADR-046-mae-structure-access.md) | Acesso físico e construção supervisionada de estruturas MAE | Aceita, emendada | ADR-047 |
| [047](ADR-047-mae-fila-do-construtor.md) | A obra MAE entra na fila do construtor | Aceita, emendada | ADR-051 |
| [048](ADR-048-tudo-pelo-grafo.md) | Todo caminho e toda rede pelo grafo | Aceita, emendada | ADR-050 |
| [049](ADR-049-socorro-do-mae.md) | O socorro do MAE: a vila sem lote pede a própria obra | Aceita, emendada | ADR-051 |
| [050](ADR-050-grafo-estavel.md) | Grafo estável: todo caminho conta, toda parte liga em reta e o trecho que ficou trava | Aceita, emendada | ADR-065 |
| [051](ADR-051-mae-fechamento.md) | Fechamento do MAE: socorro da vila inteira, bairro, água interna e ruínas antigas | Aceita |  |
| [052](ADR-052-pontas-levam-a-vila.md) | As pontas azuis levam a vila para fora | Aceita, emendada | ADR-065 |
| [053](ADR-053-patamar-da-mina.md) | O patamar nas dobras da escada da mina | Aceita |  |
| [054](ADR-054-client-side-pixel-art-overlays.md) | Overlays pixel art no cliente | Aceita |  |
| [055](ADR-055-decisoes-do-autor-2026-11-13.md) | Decisões do autor de 13-11 (pendências da avaliação de qualidade) | Aceita |  |
| [056](ADR-056-decisoes-do-autor-2026-11-15.md) | Decisões do autor de 15-11 (notas dos jogos da 0.4.79 à 0.4.86) | Aceita |  |
| [063](ADR-063-plano-de-alturas.md) | O plano de alturas da vila: degrau de 1 em toda a vila, executado pelo Zelador | Aceita, em fases | |
| [064](ADR-064-medicao-do-terreno.md) | A medição do terreno da vila e o chão decidido pelo plano | Aceita, em etapas | |
| [065](ADR-065-grafo-planejado.md) | O grafo planejado: um modo só, árvore que cresce, aresta com estado (substitui a ADR-057) | Aceita, em etapas | |
| [066](ADR-066-centro-no-sino.md) | O centro da vila é o lugar do sino, e o telhado fica fora do alcance | Aceita, candidata | |
| [085](ADR-085-arvores-do-lote-e-ordem-de-limpeza.md) | O lenhador derruba o lote antes da obra e limpa a vila sem pedido | Aceita, candidata | |
| [086](ADR-086-roupa-das-profissoes.md) | A roupa de cada profissão é uma camada do cliente | Aceita, candidata | |
| [087](ADR-087-mina-absorve-estruturas.md) | A mina absorve a estrutura que ela toca | Aceita, candidata | |
| [088](ADR-088-guarda-unica-de-travamento.md) | Uma guarda única contra travamento, para todas as profissões | Aceita, não implementada | |
| [089](ADR-089-seguranca-na-troca-da-mina.md) | Interior seco e saída antiga na troca da entrada da mina | Aceita, candidata | |
| [090](ADR-090-historico-e-simulacao-da-superficie.md) | Histórico e simulação da superfície por save | Aceita, candidata | |
| [091](ADR-091-setores-de-trabalho-e-rede-de-estoque.md) | Um distribuidor de setores para o trabalho e uma rede para o estoque | Aceita, em etapas | |
| [092](ADR-092-arenito-que-segura-a-areia.md) | Três camadas de arenito seguram a areia da vila e o piso das casas do deserto | Aceita, candidata | |
| [093](ADR-093-chao-pronto-fica-e-porta-medida-no-mundo.md) | O chão pronto fica, e a porta é medida no mundo | Aceita, candidata | |
| [094](ADR-094-onde-o-frio-nao-entra.md) | Onde o frio não entra: curral, plantação, tocha da colônia e casas | Aceita, candidata | |
| [095](ADR-095-nivelar-por-lado-de-construcao.md) | Nivelar por lado de construção: base inteira, escada até a vizinha e nada além de 16 blocos | Aceita, candidata | |
| [096](ADR-096-mina-ao-fundo-primeiro-e-margem-natural.md) | A mina vai ao fundo primeiro, cada pedido sai da altura do minério dele, e a margem da vila é natural | Aceita, candidata | |
| [097](ADR-097-cama-do-filho-na-vila-inteira.md) | O filho pode ter a cama em qualquer lugar da vila a que se chegue a pé | Aceita, candidata | |
| [098](ADR-098-primeiro-nivel-da-mina-inteiro.md) | O primeiro nível com salões da mina abre inteiro, com o bunker, antes de a escada seguir | Aceita, candidata | |
| [099](ADR-099-a-vila-cria-so-o-que-usa.md) | A vila cria só os itens das vilas do jogo, das estruturas do mod e das receitas deles, e as variações de madeira, pedra e cor, por uma lista única com os nomes da 26.3 | Aceita, candidata | |
| [100](ADR-100-folha-longe-das-construcoes.md) | Folha natural não encosta em construção da vila: sai no tique em que nasce, e a antiga sai por varredura | Aceita, candidata | |
| [101](ADR-101-dono-da-mina-e-niveis-de-cima.md) | A mina nova tem dono contratado quando a obra começa, e os ajudantes abrem os níveis de cima para baixo | Aceita, candidata | |
| [102](ADR-102-agua-com-parede-e-dia-da-colonia.md) | A água da vila tem parede, o dia da colônia vira com a hora posta por comando e o Zelador não tem cota | Aceita, candidata | |
| [103](ADR-103-altura-da-rua-e-trabalho-perto.md) | A casa nasce e é nivelada na altura da rua da planta; roça dividida e trabalho perto | Aceita, candidata | |
| [104](ADR-104-vila-em-patamares.md) | No morro, menos chão plano à força, e a vila nasce em patamares | Aceita | |
| [105](ADR-105-guarda-da-mina-e-segunda-fonte.md) | Uma guarda só para a casca da mina, e a segunda mina quando a primeira para | Aceita, candidata até o próximo jogo (0.4.337, Regras 751 e 752) | |
| [106](ADR-106-vila-plana-entre-construcoes.md) | O chão é plano de uma construção até a próxima, com escadaria no meio do vão | Aceita, candidata até o próximo jogo (0.4.340, Regras 765 e 766) | |
| [107](ADR-107-rua-por-arrumar-abre-vaga-de-zelador.md) | A rua por arrumar abre vaga de Zelador, até três por vila | Aceita, candidata até o próximo jogo (0.4.341, Regra 768) | |
| [108](ADR-108-limite-de-tempo-dos-oficios.md) | Os ofícios dividem um limite de 15 ms por tique | Aceita, candidata até o próximo jogo (0.4.344, Regra 777) | |
| [109](ADR-109-salas-de-arenito.md) | As salas de arenito saem da descida reta da mina do deserto | Aceita, candidata até o próximo jogo (0.4.345, Regra 782) | |
| [110](ADR-110-cozinha-do-fazendeiro.md) | A cozinha do Fazendeiro, a procura do ingrediente e o registro de comida | Aceita, candidata até o próximo jogo (0.4.346, Regras 784 a 787) | |
| [111](ADR-111-moradores-e-coluna-pronta.md) | O adulto sem ofício é morador, e a coluna pronta descansa | Aceita, candidata até o próximo jogo (0.4.347, Regras 788 a 790) | |
| [112](ADR-112-altura-da-casa-pelo-molde.md) | A altura da casa da vila gerada vem do molde, em uma conta só | Aceita, candidata até o próximo jogo (0.4.351, Regra 797) | |
| [113](ADR-113-pergunta-de-caminho-e-lote-guardado.md) | Pergunta de caminho em navegação própria, e o lote limpo guardado para a obra seguinte | Aceita, candidata até o próximo jogo (0.4.352, Regras 804, 807 e 808) | |
| [114](ADR-114-reler-so-o-que-mudou.md) | A vila relê só o que mudou, quem não achou nada espera, e a mesma pergunta é feita uma vez | Aceita, candidata até o próximo jogo (0.4.357, Regras 828 a 830) | |
| [115](ADR-115-vila-que-cresce-com-o-povo.md) | A vila cresce no ritmo das camas e do povo: nascimentos, currais, armazém por tipo, andar da mina e golem | Aceita, candidata até o próximo jogo (0.4.358, Regras 831 a 838) | |
