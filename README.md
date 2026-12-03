# Village Colony

Para alternar entre Claude Code e Codex, consulte [HANDOFF.md](HANDOFF.md) e
[AGENT-SWITCH-SETUP.md](AGENT-SWITCH-SETUP.md). O hook local de pré-commit
sincroniza as referências `@AGENTS.md`; cada worktree precisa instalá-lo.

Mod Fabric para Minecraft 1.21.1 que transforma vilas Vanilla em colônias
autônomas. Os aldeões recebem profissões, usam baús reais, produzem recursos,
plantam, mineram e constroem estruturas do próprio jogo sem exigir menu ou
mod no cliente.

![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1-brightgreen)
![Fabric](https://img.shields.io/badge/Loader-Fabric-blue)
![Versão](https://img.shields.io/badge/Vers%C3%A3o-0.4.155%20candidate-orange)
![Licença](https://img.shields.io/badge/Licen%C3%A7a-MIT-informational)
[![CI](https://github.com/LucasRiboldi/MOD-village-1.21.1/actions/workflows/ci.yml/badge.svg)](https://github.com/LucasRiboldi/MOD-village-1.21.1/actions/workflows/ci.yml)

Download: na [página de versões](https://github.com/LucasRiboldi/MOD-village-1.21.1/releases)
do GitHub — o JAR saiu do repositório (ADR-036, item 26). Cada versão traz o
SHA-256 do JAR na descrição.

**Versão 0.4.155 candidata.** O grafo de ruas ganhou um modo planejado (`/vc grafo modo vizinhanca`, ADR-065): ruas retas nos eixos como numa cidade, ramais retos até cada porta, nunca duas linhas lado a lado, e cada ligação com estado (planejada, travada, calçada ou falhou) guardado no save. O Zelador só calça o que está travado, anda até cada bloco e troca um por vez, e a limpeza só tira o caminho que a colônia pôs, depois de 2 dias, nunca o do jogador. O plano de alturas é a única régua do chão. Cada bloco que o jogador e o mod mudam fica no diário dos blocos (`scripts/block_report.py`). O ofício não troca mais, as mudas nascem espaçadas e longe das casas, a mina tem caminho até a casa do mineiro, e lenhador, pedreiro, fundidor, carpinteiro, fazendeiro, pastor e Zelador têm casa de ofício com o quadro do ofício acima da porta (Regras 381 a 392).

O pastor contorna casas com o animal na guia. Trabalhadores ficam fora de conversas durante o expediente. O grafo lê as ruas Vanilla de arenito do deserto desde a primeira varredura. A fundação da BigHouseMOD e da casa do mineiro solicita uma releitura do grafo.
O pastor dá prioridade ao curral grande misto, sem limite imposto pelo mod. As vilas com pastor podem erguer seis currais médios temáticos e ligar suas porteiras ao grafo. Casas novas priorizam a porta voltada ao centro quando o mesmo lote tem acesso direto pela rua.
Tentativas sem baú criado deixam a vaga de criação disponível para moradores elegíveis na mesma varredura.
O aldeão tenta o pulo padrão antes de usar pulo maior; colisão horizontal confirmada,
encalhe e saída de curral liberam o pulo maior. O grafo usa o piso válido da entrada quando há uma rua acima na mesma coluna.
Em acessos laterais, o pastor se reposiciona diante da porteira para manter o animal andando. O pastor pula a cerca nos dois sentidos. O animal entra pela porteira
e fica na guia até ela fechar. Os demais aldeões contornam o curral. Para abater, o pastor precisa de
três adultos da mesma espécie no curral da vítima. A sessão mais recente está no [relatório de jogo da candidata 0.4.122](docs/technical/Playtest-0.4.122-2026-11-23.md).
Consulte o [registro da candidata 0.4.131-alpha](docs/releases/v0.4.131.md), as [notas históricas da 0.4.122-alpha](docs/releases/v0.4.122.md) e os [JARs no GitHub](https://github.com/LucasRiboldi/MOD-village-1.21.1/releases).
Para continuar o trabalho, comece por [`HANDOFF.md`](HANDOFF.md). O estado vivo, a contagem de testes e o que espera
playtest ficam só no [STATE.md](STATE.md); o que está aberto, no [TODO.md](TODO.md); as regras, em
[docs/RULES.md](docs/RULES.md). As 28 notas e seis imagens do jogo da 0.4.115 estão no
[plano de correção](docs/technical/Plano-Playtest-0.4.115-2026-11-21.md).
A cada versão gerada, atualizar `downloads/` e o JAR do TLauncher, comparar SHA-256 e manter apenas um JAR ativo.
Relato de que o autor entrou no jogo ou testou sempre aciona a skill `vc-log-driven-fix`.

Da 0.4.75 à 0.4.99 (pedidos do autor de 13-11 a 20-11, jogos da 0.4.79, 0.4.84, 0.4.85, 0.4.86, 0.4.88, 0.4.89, 0.4.90, 0.4.91 e 0.4.93, simulações da 0.4.92):

- **0.4.94 a 0.4.99 (jogo da 0.4.93 em planície):** a árvore tirada do caminho sai inteira, com galho e tronco
  (Regra 326); o pastor trata o curral como lugar, desiste do animal que não alcança e faz uma ronda por dia (Regras 327
  a 329, ADR-058); o **Zelador**, profissão nova sem bancada, é o único dono do chão: calça a linha do grafo, devolve ao
  solo o caminho fora dela, nivela entre as construções e tira a neve, com a linha `VC_KEEPER` (Regras 330 e 331,
  ADR-059); o fazendeiro faz a ronda da roça sem pedido na fila e não mira o trigo do curral (Regras 332 e 333,
  ADR-060); o chão que o jogador mexeu fica como ele deixou (Regra 334); o grafo nunca busca porta do andar de cima
  (Regra 335); o mineiro cava a descida que não alcança andando, em degraus de 3 por 3 (Regra 336, 0.4.100); na geração, nada do morro fica
  solto em cima da casa que desce ao solo suavizado (Regra 337, 0.4.101); a BigHouseMOD nasce na altura das casas, não no platô do
  morro (Regra 338, 0.4.102); o fundidor e o carpinteiro não seguram pedido
  impossível, e a espera sai por motivo (Regra 339, 0.4.103); o estoque dos baús segue a classe do bloco (cru até 256,
  fabricado 4, peça das vilas 12, especial 1), sem a tora guardada (Regra 340, ADR-062, 0.4.104); o contratado perde a roupa de ofício Vanilla na hora
  (Regra 341, 0.4.105); o registro de blocos sai por dia no `VC_BLOCKS` e no `/vc blocos`
  (Regra 342, 0.4.106); as travas de cru são medidas no `VC_KEEP`, e o
  `stock_report.py` sugere o ajuste (Regra 343, 0.4.107); a telemetria segue cada tarefa, cada aldeão e cada item, e o
  `game_report.py` junta tudo num relatório por jogo (Regra 344, 0.4.108); o conflito com o jogador e a
  reafirmação dele viram itens a corrigir (Regra 345, 0.4.109); `/vc salvar` grava todas as análises num arquivo (Regra 346, 0.4.110).

- **Aldeão preso:** soleira de casa não é curral, e "saiu" é pisar fora do que ele alcançava (Regra 275); alçapão em pé
  se pula e o caminho o evita (Regra 276); solto da fuga de encalhe só quem saiu do lugar (Regra 279); quem fica preso na água a céu aberto vai à margem e, se não sair, pisa no gelo posto sob o pulo (Regra 285).
- **Caminho:** água só sem caminho seco, custo 256 (Regra 278); a árvore em cima da coluna do caminho sai de onde o
  calçador estiver (Regra 280); só a rede de ruas reserva chão contra lote, trilha fora dela não (Regra 282); a tora
  deitada (borda da plantação grande, viga, piso) é chão andável, e só o tronco em pé fica fora (Regra 287).
- **Ofícios:** o lenhador só derruba encostado no tronco (Regra 277); a vila contrata um construtor por vez (Regra 273),
  e a obra conta como trabalho dele na troca de cama (Regra 274); a muda do bosque surge, também no deserto (Regra 271);
  o pastor faz corante de flor no ócio (Regra 272) e só recolhe animal dentro da caixa da vila (Regra 283); o animal atravessa o portão do curral amarrado a 2 blocos do destino (Regra 284); o mineiro novo dorme na casa junto da mina assim que ela sobe (Regra 286); quem não tem ofício do mod fica fora das análises (Regra 270).
- **Terreno:** nenhuma estrutura da vila nasce sobre água; na geração, a água dentro da vila vira chão com o solo seco
  do chunk, e a casa ou o lampião sobre água ganha base até o piso; só em mundo novo (Regra 288).
- **0.4.93 (simulações de 3 dias da 0.4.92):** três modos do grafo, um ligado por vez, trocados com `/vc grafo modo`
  (ADR-057, Regras 318 a 320); a porta do jogador é entrada e só a aresta estável é calçada (Regras 321 e 322); o
  terreno da vila inteira é arrumado por fila, com a linha `VC_TERRAIN` (Regra 323); o fazendeiro semeia a terra comum
  (Regra 315) e a plantação grande sai inteira pelo molde (Regra 325); o lenhador tira a folha do carvalho baixo
  (Regra 324).
- **0.4.92 (jogo da 0.4.91):** depois do degrau da porta, a entrada e o patamar ficam no chão, com o solo no topo
  (Regra 313); a casa do mod nasce com caminho rente ao chão na porta (Regra 314).
- **0.4.91 (jogo da 0.4.90):** a entrada da casa e um patamar em volta nascem no piso (Regra 305); só a aresta inteira
  de rosa a rosa fica fixa (Regra 306); telhado não é chão do grafo (Regra 307); a fundição para na quantidade pedida e
  a argila só surge para a obra (Regra 308); o pastor leva o animal ao curral sem prazo (Regra 309); o fazendeiro põe pó
  de osso em volta na plantação (Regra 310); o pedreiro mói a areia antes de a obra pedir (Regra 311); o mineiro preso
  sobe rumo à borda da vila (Regra 312).
- **0.4.90 (jogo da 0.4.89):** o pastor leva o animal até dentro do curral, sem o abate levar o da corda (Regra 299);
  a porta sozinha e as partes soltas entram no grafo (Regra 300); a argila aparece na hora pedida (Regra 301); o nó da
  mina fica sob o arco (Regra 302); a frente da porta nasce no piso dela, com caminho (Regra 303); casa da vila não fica
  sem solo (Regra 304).
- **0.4.89 (jogo da 0.4.88 em montanha):** a ligação do grafo não some quando o calçador recusa a coluna (Regra 295);
  as peças da vila nascem no solo suavizado, sem pilar (Regra 296); o chão em volta da obra nova é suavizado numa janela
  de 12 blocos, sem parede (Regra 297); a vila nova nasce com um adulto por ofício e a sobra fica sem ofício (Regra 298).
- **0.4.88 (ADR-056, escolhas do autor de 15-11):** a plantação grande sai semeada e tem 2 fazendeiros, e a
  semente surge quando falta (Regra 289); quem tira árvore tira o tronco inteiro e todo aldeão quebra a folha natural
  do caminho (Regra 290); o grafo pisa na tábua de rua e na frente de toda porta (Regra 291); sem torre de minério e
  sem ar protegido no alisamento (Regra 292); pátio de pedra de raio 6 na boca da mina (Regra 293); os ociosos tiram
  bloco solto e toco da vila (Regra 294).
- **Diagnóstico:** todo tronco posto pelo mod sai na linha `VC_LOG_PLACED` (Regra 281); a fase `planner` sai repartida
  por colônia em `VC_COST_PHASES` (varredura VF-001).

Da 0.4.69 à 0.4.74 (jogo da 0.4.68, planície, análise em `docs/audit/2026-11-13-jogo-0468.md`):

- **Grafo de ruas:** nenhuma linha sobre a água, nem ponte (Regra 264, revoga a 174); o trecho planejado que uma construção
  cobriu sai da linha (Regra 265).
- **Ofícios:** o fundidor funde onde está (Regra 263); uma casa do mineiro basta (Regra 266); a plantação grande sai em todo
  bioma (Regra 267); o bosque do lenhador acha o chão em qualquer altura (Regra 268); o prazo do pastor cresce com a
  distância, e o animal largado fica amarrado (Regra 269).

Da 0.4.54 à 0.4.68, em resumo:

- **Terreno da vila:** a rua do jogo nasce no chão novo do solo suave (Regra 250); flor e muda não seguram coluna de pé (Regra 251).
- **Mina:** patamar de 3 x 3 com tocha de parede nas dobras da escada dos níveis novos (Regra 254, ADR-053); arco de pinheiro
  descascado na boca, reconhecido pelas peças (Regra 256); casa do mineiro, mina e arco prontos na fundação (Regra 260).
- **Fundação:** a vila nova nasce com um aldeão de cada um dos oito ofícios (Regra 259); o nono adulto vira o **Zelador**, o dono do chão da vila: calça a linha do grafo, devolve ao solo o caminho fora dela e nivela o terreno (Regra 330).
- **Luz:** poste de pedra, cerca e tocha da colônia ao longo das ruas fixas, obra do construtor na vaga ociosa (Regra 261).
- **Biomas:** as estruturas do mod saem na madeira e na pedra do bioma da vila (Regra 262).
- **Ofícios:** baú de qualquer lugar (Regra 243); construtor e pedreiro nivelam o chão (Regras 246 e 247); fundição sem cru
  chama o pedreiro (Regra 249); areia e argila sem reserva de cru (Regra 257); o adiantamento lê todas as estruturas da vila
  (Regra 258); o pastor não amarra com curral na vila (Regra 255); o lenhador só corta árvore com folha (Regra 256);
  o curral leva terra no solo (Regra 253).
- **Verificação:** `python scripts/test_lab.py <perfil>` alimenta o Sentinela; `scripts/rule_coverage.py` lista as regras sem
  teste. Teste verde não substitui jogo: toda correção é candidata até o playtest seguinte.

Da 0.4.29 à 0.4.53, em resumo:

- **Grafo de ruas:** no máximo 4 pontas azuis, uma por quadrante (Regra 206); toda porta térrea é entrada, com o marcador colado nela
  (Regra 207); a plantação não tem anel e fica com uma entrada (Regra 208); porta de quintal fechado só conta se for a única
  da casa (Regra 209). O chafariz mantém o anel de caminho (Regra 183). Toda estrutura onde se entra, e o portão da mina,
  têm entrada de porta no grafo, sem porta no mundo (Regra 210); poste, poço e chafariz não têm, e o ramal deles sai do chão (Regra 223).
- **Mineiro e velas:** a casa do mineiro acompanha a boca em uso (Regra 211); nenhum aldeão põe tocha sozinho, e vela ou tocha
  soltas não recusam lote (Regra 212).
- **Obra MAE:** a obra pedida é a próxima do construtor e sempre termina (Regra 213).
- **Caminho:** todo caminho e toda rede pelo grafo, em toda vila; toda entrada aparece na hora (Regras 214 e 216); o pedreiro ocioso calça e nivela (Regra 215).
- **Pastor e lenhador:** o pastor leva os animais amarrados aos pastos e só prende em poste sem curral livre (Regra 196);
  todo aldeão corta folha que trava o caminho (Regra 197); o lenhador prefere o interior da vila e não replanta a menos de
  3 blocos de estrutura (Regras 198 e 199).
- **MAE:** a obra pedida limpa o lote (Regra 200) e entra na fila do construtor (Regra 213). A expansão automática continua desligada.
- **Verificação:** `python scripts/test_lab.py <perfil>` alimenta o Sentinela; `scripts/rule_coverage.py` lista as regras sem
  teste (hoje só a 33 e a 47). Teste verde não substitui jogo: toda correção é candidata até o playtest seguinte.

Planejamento do ciclo de correção por playtest: [terreno, mina e profissões](docs/technical/Plano-Playtest-2026-11-02.md).
Histórico das versões anteriores (0.4.8 a 0.4.16, Fases 1 a 3 do MAE): [CHANGELOG.md](CHANGELOG.md),
[MAE-Fase-1](docs/technical/MAE-Fase-1.md), [MAE-Fase-2](docs/technical/MAE-Fase-2.md),
[MAE-Fase-3](docs/technical/MAE-Fase-3.md).

Rede hierárquica e currais têm [desenho aprovado](docs/superpowers/specs/2026-11-01-hierarchical-roads-and-pens-design.md).
O grafo é ativado somente em vilas novas depois de validar o índice legado; vilas
existentes preservam o índice anterior. O curral grande único segue a mesma regra de
geração nova. Evidências e limites ficam no [STATE](STATE.md) e na
[ADR-043](docs/decisions/ADR-043-hierarchical-road-graph.md).

## O que o mod faz

- Adota vilas Vanilla e mantém o estado no mundo, nos aldeões, baús e blocos.
- Atribui profissões e garante camas e baús distintos para a fundação.
- Usa receitas e blocos Vanilla em vez de inventário ou economia virtual.
- Busca madeira, pedra, lã, comida, areia, terra, relva e minérios quando há
  demanda real.
- Planta e mantém até dez árvores da madeira do bioma, fora do centro da vila,
  usando muda e terra enraizada.
- Cria uma `BigHouseMOD` automaticamente para a fundação de cada vila.
- Escolhe estruturas Vanilla permitidas pelo bioma e constrói uma por vez.
- Revarre construções incompletas ciclicamente antes de abrir uma obra nova.
- Cancela uma obra profissional quando o jogador coloca uma Tocha das Almas
  dentro dela, liberando a fila; a `BigHouseMOD` é protegida dessa regra.
- Evita sobreposição com estruturas existentes, projetos pendentes e blocos
  físicos dentro da área vertical protegida.
- Trabalhadores recolhem itens soltos a até 5 blocos; a tarefa auxiliar do aldeão
  ocioso também busca o item que falta à obra aberta (Regra 48).
  Mostra no `/vc log` quem espera o quê há mais de dois minutos e,
  por ofício, a última janela de cinco minutos do expediente (trabalho,
  caminhada, espera, bloqueio, ócio e encalhe), marcando quem passa de 15% na
  regra do ócio. O comando é aberto a todo jogador.
- Regras de profissão por mundo, editáveis pelo [Mod Menu](https://modrinth.com/mod/modmenu)
  (opcional): ativar ou desativar a profissão, limite de trabalhadores, raio de
  busca do lenhador, fazendeiro e pastor, e ordem de contratação (ADR-030).
- Com o mod no cliente, mostra a profissão sobre o aldeão, na cor do que ele
  faz agora — laranja no ofício, azul ajudando, vermelho travado há 30 s,
  branco à toa, cinza fora do expediente (Regra 129) — e o progresso da obra,
  com o primeiro material que falta. Sem o mod no cliente, a profissão
  não aparece: desde 2026-10-10 (P0.8) o servidor não escreve mais o nome da
  profissão no aldeão.
- Liga a porta de cada construção pronta à rede de caminhos da vila: caminho
  de até 3 blocos de largura, **rente ao chão** — troca só o bloco de cima,
  cobre só o buraco de 1 bloco, corta no máximo 1 e nunca põe bloco acima do
  terreno; sobe no máximo 1 bloco por passo, estreita onde o lado não cabe,
  contorna o desnível maior, nunca passa por construção nem pela boca da mina e
  se junta aos caminhos que já existem; vai ao chafariz por atalho quando a
  rede dá mais de 2 vezes a volta (Regras 123 a 125). Quem assenta é somente o
  construtor sem obra, um por vez, conforme a regra temporária de ofícios.
- No deserto usa o bloco próprio "caminho de areia" (Regra 73).
- A mina desce em caracol de 4 lances curtos, abre um salão de 17×17 e desce de
  novo pelos 4 cantos; a escada de descida é o caminho de volta, com no máximo
  1 bloco por degrau, e nunca é fechada; a luz é de tocha no chão dos salões
  (Regra 119). Sobre a boca fica o portão de entrada desenhado pelo autor —
  pilares de pedra e tijolo, telhado de carvalho escuro e lanternas —, com as
  três pistas da escada no centro do vão (Regra 155).
- O pastor precisa estar a até 5 blocos para alimentar, cruzar e abater;
  preserva 6 adultos por espécie conforme a Regra 167. O curral grande aceita
  todas as espécies sem limite. Os médios são temáticos, e os Vanilla conservam
  o manejo padrão (Regras 72, 130 e 168).
  Falta confirmar o conjunto em jogo.
- Antes de cada obra nova, nivela o chão em volta na altura da rua: um anel de
  2 blocos com no máximo 1 de diferença e uma rampa de 3 até o terreno natural
  (Regra 131).
- O solo da vila nasce suave na geração do mundo: na vila, buraco tampado,
  calombo pequeno cortado e degrau de no máximo 1, com casas e água no lugar;
  em volta, o chão mistura o nível da vila com o terreno natural numa faixa de
  4 vezes o desnível, de 16 a 64 blocos, sem escada nem paredão, e a árvore
  sobre chão cortado sai inteira (Regra 152; só em mundo novo).
- O mineiro não quebra o bloco que segura, acima e pelo vão, cascalho, areia,
  água ou lava (Regra 157); ninguém dorme no andar de baixo da casa de escada
  de mão (Regra 158).
- O construtor sem tarefa alisa o chão da vila aos poucos, uma janela de 24×24
  por vez: tapa buraco, tira calombo de qualquer tamanho e deixa degrau de 1,
  pondo e tirando solo, sem tocar em construção, bloco do jogador, roça, água
  nem na boca e na escada da mina (Regra 156, restrita pela regra temporária
  de ofícios de 02-11). O construtor com a obra parada
  limpa e nivela o lote dela e 6 blocos em volta.
- Nenhuma profissão espera mais de 5 minutos: quem fica parado com tarefa a
  larga e vai ajudar a vila; se a mesma tarefa trava de novo em 10 minutos, o
  produto surge no baú (Regra 128).
- Quem está sem tarefa ajuda: o pastor colhe a roça, o lenhador cuida do
  bosque (1 em cada 10 mudas é de outra espécie), o carpinteiro põe a tocha da
  colônia nos caminhos escuros, o pedreiro recolhe neve com a pá (Regra 127).
- Cada aldeão dorme na cama mais perto de onde trabalha: uma vez por dia, só
  com ganho de 16 blocos de caminhada, levando o baú junto, como uma transação
  (Regra 74).
- Cama, porta e baú são peças obrigatórias da obra; sem apoio, ganham o chão
  embaixo (Regra 21).
- Diagnóstico: tudo o que surge sem uma profissão obter está numa lista
  declarada e deixa a linha `VC_SUPPLY` no log (Regra 111); toda desistência
  no diário de ações leva um código único de bloqueio (Regra 112).

O mod é alpha. A candidata 0.4.9 prepara a segurança MAE conforme a
[ADR-044](docs/decisions/ADR-044-mae-region-safety.md). A Fase 2 está em validação
local na branch de desenvolvimento, conforme a [ADR-045](docs/decisions/ADR-045-mae-terrain-road-chain.md), sem ativação automática.
A 0.4.8 (2026-11-02) suspende ajudas cruzadas em `VillageHelpers`
e aguarda playtest. A 0.4.7 (2026-11-02) adiciona análise manual e métricas locais do
Sentinela. A 0.4.6 (2026-11-02) adiciona o Observatório local do Sentinela.
A 0.4.5 (2026-11-02) adiciona a janela local do Sentinela.
A 0.4.4 (2026-11-02) adiciona o fechamento rastreável de
entregas. A 0.4.3 consolida trabalho, curral e ruas sob as
regras de geração somente para vilas novas. A versão ainda não foi jogada; use
**mundo novo**. O estado vivo está no
[`STATE.md`](STATE.md). O que mudou em cada
publicação está no [`CHANGELOG.md`](CHANGELOG.md); a avaliação técnica mais
recente, em
[`docs/technical/avaliacao/`](docs/technical/avaliacao/).

## Profissões e funções

Estas são as oito funções operacionais atuais (revistas em 2026-09-30). `BREEDER` foi encerrado;
saves antigos com esse código são carregados como `SHEPHERD`.
`MANUFACTURER` não existe no código atual; documentos que usam esse nome estão
desatualizados.

| Código | Nome | Ferramenta inicial | Responsabilidade | Executor |
|---|---|---|---|---|
| `MINER` | Mineiro | Picareta de ferro | Abre e amplia a mina; sem demanda, extrai na frente planejada até 64 pedras por dia, sem tocar a escadaria | `MinerWork` |
| `LUMBERJACK` | Lenhador | Machado de ferro | Derruba árvores, replanta e mantém o viveiro da borda | `LumberjackWork` |
| `MASON` | Pedreiro, equivalente ao ferreiro do catálogo | Nenhuma | Produz alvenaria e peças de pedra exigidas pelas obras | `CraftingWork` |
| `SMELTER` | Fundidor | Pá de ferro com Silk Touch | Funde materiais e coleta areia, relva, cacto e argila sob demanda; ocioso mantém somente lingotes físicos até 64 por tipo | `SmelterWork` |
| `CARPENTER` | Carpinteiro | Nenhuma | Artesão geral: madeira e toda peça que não é alvenaria (vidraça, tear, cama, lampião, tocha) | `CraftingWork` |
| `FARMER` | Agricultor/Fazendeiro | Enxada de ferro | Mantém lavouras, cava terra para obra e faz pão do trigo acima da reserva | `FarmerWork` |
| `SHEPHERD` | Pastor | Tesoura | Tosquia, mantém reprodução e abate com três adultos da espécie no curral e mais de seis na área da vila; prioriza o curral grande misto e usa currais médios por grupo | `ShepherdWork` |
| `BUILDER` | Construtor | Nenhuma | Reserva lotes, repara e assenta estruturas | `BuilderWork` |

Cada ofício tem a sua bancada do mod (estação de trabalho, produção em dobro e
passivas na vila); ver [Blocos do mod](#blocos-do-mod).

Compatibilidade: `BREEDER` é convertido para `SHEPHERD` ao ler saves antigos.
O agricultor continua profissão completa, sem cama ou baú fundacional dentro
da `BigHouseMOD`. O carpinteiro é titular da fundação desde 2026-09-30.

Regras transversais de 2026-09-30:

- Cada bloco é quebrado com a ferramenta de ferro certa para ele
  (`ActionTool`); a da mão fica quando é tão boa ou melhor.
- A contratação atende primeiro a profissão de que a obra depende agora
  (`ProfessionDemand`), depois a ordem fixa.
- Aldeão com profissão do mod não recebe profissão Vanilla (ADR-029).
- A regra "a colônia não cria recurso" foi retirada (ADR-028): corante,
  linha, pó de osso e drops de inimigo e animal aparecem no baú quando a
  receita do artesão pede; bloco sem item é montado no local; a **lava nunca**
  é assentada.

## Regras do mod

Todas as regras do autor, numeradas, com a data da decisão, o estado e as classes que as aplicam. A fonte é
o [`docs/RULES.md`](docs/RULES.md): esta seção é gerada por `python scripts/rules_to_readme.py` e não se
edita à mão (`--check` acusa quando ela ficou para trás).

<!-- REGRAS:INICIO (gerado por scripts/rules_to_readme.py a partir de docs/RULES.md; não editar à mão) -->

### Regras ativas

> **Emenda temporária — 02-11, candidata 0.4.8:** somente construtores
> executam obra, pavimentação e terraplanagem. Ficam suspensas as ajudas
> cruzadas descritas nas Regras 59, 149 e 156. `VillageHelpers` não despacha
> pedreiro nem fundidor para essas ajudas. Falta confirmar o efeito em jogo.

| # | Enunciado | Data | Estado | Implementação |
|---|---|---|---|---|
| 1 | Colher até os baús encherem | 08-08 | ✅ feita | `ColonyGoals` (meta = guardado + espaço) |
| 2 | Colher no tempo de um jogador com ferro | 08-08 | ✅ feita | `BlockBreakTime`, `LumberjackWork.tick` |
| 2-e1 | **Emenda 1:** o aldeão trabalha na velocidade da ferramenta que tem — começa com ferro; havendo no baú dele uma melhor (mais rápida ou encantada), troca a de ferro por ela | 10-02 | ✅ feita | `ToolUpgrade` (desde 09-04) + `ActionTool.speedOf` com Eficiência e desempate por encantamento; troca pela pilha exata (`ChestWithdrawer.takeExact`, `ChestDepositor.depositExact`) — `BetterToolGameTest` |
| 3 | Nunca destruir construções da vila original, da colônia ou do jogador | 08-13 | ✅ feita, com limite de autoria manual | `BlockProtection`, `TreeHarvester` |
| 3-e1 | **Emenda 1:** lenhador respeita estruturas protegidas ao cortar árvores | 09-14 | ✅ feita | `TreeHarvester.plan`, `breakOne` |
| 4 | Dois trabalhadores por profissão | 08-13 | ⚠️ substituída na prática | a constante `MAX_PER_PROFESSION` não existe mais; a cota cresce com a população (`ProfessionAssigner.targetCount`, lotes de 15 adultos) e a demanda passa uma cabeça acima dela (`ProfessionDemand`, 09-30) |
| 5 | Fabricar até metade do armazém | 08-13 | substituída pela Regra 340 (ADR-062) | `ColonyGoals` (tábua) |
| 5-e1 | **Emenda 1:** a obra usa todos os recursos de todos os baús — a tora vira a tábua que a obra pede, além da reserva; a reserva de um terço em tora (Regra 248) vale só para os outros ofícios. A meta e o fabricante fazem a mesma conta | 10-02 | ✅ feita | `StockRules.logsThatMayBeConverted`, `WorkDemand.rawLogs` |
| 6 | Estrada primeiro, casa ligada a ela | 08-14 | ✅ feita | `RoadExtension`, `BuildSiteScanner` |
| 7 | O lenhador planta onde cortou | 08-15 | ✅ feita | `LumberjackWork.closePlan` |
| 8 | Um baú ao lado de cada cama — **em toda casa** (da vila e construída), encostado na parede, nunca diante de porta ou escada (ADR-036 item 4). A placa externa lista os moradores com cama atribuída. Em casa pequena, o quadro do baú prefere uma face livre voltada ao centro. Só migra baú com origem comprovada e destino seguro | 08-15, 10-06, 11-24 | Candidata 0.4.130 | `ChestPlacer`, `VanillaBedChests.ensure`, `HomeDisplays`, `HomeChestMoves`, `ChestMarker` |
| 9 | Subir e descer para alcançar, e poder voltar | 08-15 | ✅ feita | `BuilderApproach`, `TreeMarks` |
| 10 | O construtor fabrica o que a expansão pede | 08-15 | ✅ feita | `CraftingLookup.billFor`, `ColonyChests` |
| 11 | Uma de cada profissão em cada vila | 08-15 | ✅ feita | `ProfessionAssigner`, `ProfessionFloorTest` |
| 12 | O centro fica em bloco que existe | 08-15 | ✅ feita | `VillageDetector.evaluate` |
| 13 | A obra é uma que a colônia consiga fazer | 08-15 | ✅ feita | `ColonyHut` (aposentada pela 27) |
| 14 | O construtor alcança o alto da obra — desde a ADR-037 B1, de qualquer lugar da zona da obra (pegada + 4) | 08-18 | ✅ feita | `BuilderApproach.isWithinReach`, `BuilderApproach.isInsideZone` |
| 15 | A estrada cresce com a vila: a ponta pede as colunas ao grafo, e o aldeão calça (Regra 214) | 08-18 | ✅ feita | `RoadExtension` |
| 16 | Cada casa com espaço em volta | 08-18 | ⚠️ parcial | volume no `BuildSiteScanner` |
| 17 | A casa com uma lateral na estrada. Em moradias novas, priorizar a porta voltada ao centro se o mesmo lote oferecer rua transitável diante da porta. Sem esse acesso, manter a orientação original. | 08-19, 11-23 (N10) | Candidata | `Blueprint.doorSide`, `SiteOpening`, `PlanPlacement` |
| 18 | O dia inteiro é expediente. Durante o expediente, adultos com ofício na colônia não iniciam nem participam de conversas entre aldeões. | 08-19, emenda 11-24 | ✅ feita. Emenda candidata 0.4.129 | `WorkClock`, `WorkHours` |
| 18-e1 | **Emenda 1:** ninguém para de trabalhar por chuva, e não há pausa ao meio-dia (R-6 e R-7 do estudo de 10-02 recusadas) | 10-02 | ✅ é o que já acontece | `WorkHours` não olha o tempo |
| 19 | O lote fica no nível da estrada | 08-19 | ✅ feita | `LotLevel.flatGroundAt` |
| 20 | Cada vila constrói no estilo do bioma | 08-19 | ✅ feita | `VillagePalette`, `VillageBiomesGameTest` |
| 21 | Toda casa nasce com cama, baú e lampião — **resolvida em 10-22 (C-02, autor):** cama, porta e baú vêm da planta e são **obrigatórios**; sem apoio, ganham o chão do bioma embaixo e são postos; só quando o apoio é impossível (algo protegido embaixo) caem nas saídas de sempre, com `VC_FUNCTIONAL_MISSING`. As demais peças (lampião inclusive) mantêm as saídas atuais, sem obra eterna | 08-19 | ✅ feita (0.3.93) | `FunctionalPieces`, `BuilderPlacement`, `UnsupportedClosing` |
| 22 | O lote é livre no volume | 08-19 | ✅ feita | `BuildSiteScanner.isNothing` |
| 23 | O que já foi analisado se analisa de novo | 08-19 | ✅ feita | `TreeMarks` (prazos), `RingSweep` |
| 24 | A vila de planície levanta a casa do jogo | 08-19 | ✅ feita | `VillageStructures` |
| 25 | ~~A maior planta que couber no lote~~ | 08-20 | ❌ **desfeita** em 10-06 (ADR-036 item 5) | a ordem das plantas não favorece tamanho (`PlanOrdering.mixed`); a primeira casa continua a menor |
| 26 | Cadeia de produção, e paleta por bioma | 08-20 | ✅ feita | `ResourceType.production`, `VillagePalette` |
| 27 | Só o catálogo do jogo, e o construtor aguarda | 08-20 | 🔒 imutável | `VillageStructures`, `MaterialChoice` |
| 27-e1 | **Emenda 1:** abre para pedra só | 08-26 | ✅ feita | `Substitution.ALTERNATIVE` |
| 27-e2 | **Emenda 2:** e para a madeira junto | 08-26 | ✅ feita | `MaterialChoice.INTERCHANGEABLE_IN_THE_WALL` |
| 27-e3 | **Emenda 3:** os modelos próprios da colônia (`data/villagecolony/structure/colony/`, `.nbt`) têm prioridade sobre a estrutura do jogo quando existem — casa de cada ofício e troca de estrutura; sem modelo, vale o catálogo do jogo | 10-02 | ✅ feita | `ColonyModels`, `CATALOGO.md` (`scripts/structure_catalog.py`) |
| 28 | ~~Barreira de teste: casa pequena, mobília dispensada~~ | 08-20 | ❌ **retirada** em 10-06 (ADR-036 item 6) | peça que falta não é mais riscada: aparece na 4ª tentativa (Regra 51; na obra, 1 minuto (2 ciclos) sem avanço desde 11-10); só a 5ª falha ao pôr pula a peça |
| 29 | A mina em escada, duas salas, galeria sem fim | 08-20 | ✅ feita | `MineShaft` |
| 30 | O mineiro recolhe tudo, e a boca tem endereço | 08-22 | ✅ feita | `MineMouth`, `MinerHaul` |
| 30-e1 | **Emenda 1:** manter piso de carvão e ferro bruto mesmo sem obra ativa | 09-14 | ✅ feita | `ColonyGoals.MINERAL_FLOOR` |
| 31 | O fazendeiro planta o que tem e colhe o que está pronto | 08-26 | ✅ feita | `FarmerWork`, `CropPatch` |
| 32 | ~~Móveis e cama entram depois da casa pronta~~ — **substituída em 10-22 pela 21 (C-02, autor):** não há segunda passada de mobília; cama, porta e baú vêm da planta, como peças obrigatórias | 08-29 | ❌ substituída | — |
| 33 | Pedido de commit+push também atualiza o JAR local | 09-14 | ✅ registrada | `build/libs/` → `downloads/` → `%APPDATA%/.minecraft/mods/`; conferir SHA-256 |
| 34 | A lava nunca surge automática | 09-30 | ✅ feita | `BlockShaping.isNeverPlaced`, `BuilderPlacement.placeOne` |
| 35 | Carpinteiro titular na BigHouseMOD, cama e baú à direita da porta, corredor livre até a escada | 09-30 | ✅ feita | `FOUNDATION_ORDER`, `big_house_mod.nbt` |
| 36 | O viveiro (terra enraizada + rebento) é do lenhador | 09-30 | ✅ feita | `LumberjackNursery` |
| 37 | Cada aldeão usa a ferramenta de ferro apropriada para a ação | 09-30 | ✅ feita | `ActionTool`, `BlockBreakTime` |
| 37-e1 | **Emenda 1:** a de ferro é a primeira, não a única — ver 2-e1 | 10-02 | ✅ feita | `ActionTool`, `ToolUpgrade` |
| 38 | Contratar primeiro a profissão de que a demanda depende, depois a lista | 09-30 | ✅ feita | `ProfessionDemand`, `ProfessionAssigner.demandedVacancy` |
| 39 | Comida é feita pelo fazendeiro (pão do trigo acima de 32) | 09-30 | ✅ feita | `FarmerBakery` |
| 40 | Piso de fundido só com cadeia do cru | 09-30 | ✅ feita | `StockRules.rawOf`, `ColonyGoals` |
| 41 | Corante, linha, pó de osso e drops de inimigo e animal aparecem automáticos | 09-30 | ✅ feita | `DropIngredients`, `ColonySupply` (ADR-028) |
| 42 | Mineiro para de guardar um tipo aos 256 no baú (fora o pedido) | 09-30 | ✅ feita | `MinerHaul.TYPE_CAP` |
| 43 | O pastor faz o rebanho procriar | 09-30 | ✅ feita | `ShepherdFlock` |
| 44 | Ofício do mod exclui ofício Vanilla | 09-30 | ✅ feita | `VanillaProfessionGuard`, `VillagerDataMixin` (ADR-029) |
| 46 | A fome não influencia o trabalho: a comida decide só a procriação (Vanilla) | 10-02 | ✅ é o que já acontece | `VillageMeals` |
| 47 | O aldeão não envelhece nem morre de velhice | 10-02 | ✅ é o que já acontece | — |
| 48 | Todo aldeão da colônia recolhe qualquer item caído a até 5 blocos ao passar e o guarda em baú compartilhado, com a exceção de terra da Regra 350. Quem está sem tarefa também pode buscar ativamente peça que falta à obra; baús nomeados pelo jogador ficam reservados | 10-02; emenda 10-31 | ✅ feita | `GroundPickup` |
| 49 | **A ordem das obras (consolida 55 e 60, 1A de 13-10):** faltando cama, casa; senão a oficina de cada ofício que ainda não tem (uma de cada tipo); senão o rodízio casa ↔ outro tipo, que levanta casa enquanto as camas forem menos que adultos + 4 (`HOUSE_SURPLUS`). O tipo sem lote numa volta inteira da varredura sai da vez por 30 min, e com todos recusados a casa entra no lugar | 10-02 (1A 10-13) | ✅ feita | `ConstructionPriority.buildsHouse/roomForAHouse`, `ConstructionTurn`, `ConstructionOrder`, `LotTypeRefusals`, `HousePlans.plansForNext` |
| 50 | Toda verificação mede o tempo dos aldeões — trabalhando, andando, bloqueado, ocioso, encalhado — por profissão, e usa a proporção como critério de melhoria e de correção | 10-02 | ✅ feita | `WorkTime` (linha `VC_TIME`), `scripts/time_ledger.py`, `CLAUDE.md` §0.4 |
| 45 | Os baús da colônia são todos os da vila, e só eles: com a vila medida, todo baú livre dentro da caixa (na janela de altura das camas) conta, de dentro ou de fora de casa; baú livre fora da caixa não é da vila; o baú de trabalhador e o da boca da mina valem de qualquer lugar (Regra 243); baú de trabalhador de qualquer colônia nunca é livre | 10-01 | ✅ feita | `ColonyChests.nearestFirst`, `VillageChests` (`VillageChestReachGameTest`) |
| 51 | Peça que falta aparece na **4ª** tentativa sem sucesso, no baú da profissão que tentou (coletor; artesão recebe o ingrediente sem rota; construtor se nenhuma profissão faz), com `VC_SUPPLY_ERROR` no log. A peça só é pulada se o construtor falhar **5 vezes ao pô-la** | 10-06 | ✅ feita (ADR-036 item 6) | `LocateFallback`, `BiomeConstructionSupply.ATTEMPTS_BEFORE_STOCKING`, `ConstructionProject.failsForTheLastTime` |
| 54 | **Mina em rede** (ADR-042): passada a escadaria e o salão, cada nível é uma grade de nós a cada 4 blocos (corredor 1 × 2, raio 6), um mineiro por nó; o alvo é sempre a frente do próprio túnel, alcançável andando pelo que já está aberto, e a célula que ele não alcança é pulada (o nó só falha com toda a pedra que falta recusada — mina M, 0.3.48); o minério ao alcance do braço a partir de um túnel aberto vem antes do túnel; piso, fluido encostado e beirada de queda garantidos com enchimento que **surge** (a mina não gasta recurso da vila — 0.3.51, como o `MineFlooding` já fazia para o fluido; antes vinha dos baús e travava quando faltava, playtest 0.3.50); caminho só pelo que está pronto; nível esgotado desce; no fundo, caminhos laterais e volta pela rampa. O retorno subindo nunca quebra as 5 camadas sob a vila | 10-12 | ✅ feita (0.3.40) | `MineNetwork`, `NetworkDigging`, `NetworkSafety`, `NetworkVeins`, `MineReturn` |
| 54 | Emenda (10-12, 0.3.36) | Túnel de ramal 1 × 2 a cada 4 blocos (raio 6); minério ao alcance do braço vem antes do túnel; segurança só de piso, fluido e beirada; retorno nunca quebra as 5 camadas sob a vila (`MineReturn.SHELL_DEPTH`) |
| 55 | Roça grande primeiro; fundidor ocioso adianta o cru; lenhador ocioso planta mudas até 10 fora da caixa; pastor alimenta com qualquer comida; grama e flores surgem sozinhas (a ordem das obras saiu para a Regra 49, consolidada em 13-10) | 10-12 | ✅ feita (0.3.36) | `FarmPlans`, `SmelterAdvance`, `OutskirtsPlanting`, `ShepherdFlock`, `BlockShaping.growsByItself` |
| 56 | **Expansão do terreno:** a caixa cresce **só com rua e obra**, nunca com faixa vazia anexada (0.3.44). A vila cheia (uma volta da varredura sem lote) escolhe o melhor lado alcançável por rua — mais chão plano e seco, outra colônia veta — e puxa a rua para fora por ele, no máximo uma vez a cada 30 min; as construções da borda crescem a caixa. Casa reivindica 16 em volta, oficina e roça 24. Sem teto de tamanho (Emenda 7). **Emenda A5 (autor, 2026-10-22):** se a rua não entra na faixa (duna na entrada), o lote nasce **dentro da faixa, o mais fundo que couber**, ligado à rua por um caminho a pé que segue o terreno (degrau ≤1, sem cortar nem aterrar, até 32 blocos), calçado na abertura da obra | 10-12 (10-13, 10-22) | ✅ feita (0.3.44; A5 0.3.87) | `VillageExpansion`, `VillageExpansionSurvey`, `StripRoad`, `StripLot`, `VillageGrowth.byPiece/byRoad` |
| 57 | O pastor põe no máximo um poste por casa e um por cercado (nenhum poste novo a até 6 blocos de um poste solto) | 10-12 | ✅ feita (0.3.38) | `ShepherdPens.postBesideHome`, `hasLonePostNear` |
| 58 | Madeira e pedra cruas podem passar dos limites do baú do ofício e do teto por tipo: o excedente vai para os baús públicos da vila (sem ofício, fora a boca da mina) em vez de cair no chão ou se perder. Árvore nunca fica pela metade | 10-12 | ✅ feita (0.3.38) | `PublicChests`, `TreeFelling.finishTheTrunk`, `MinerHaul.deposit` |
| 55 | Emenda (10-12, 0.3.38) | Grama, relva alta e flores da planta surgem sozinhas na obra, sem o construtor ir até elas (`GrowingPieces`) |
| 56 | Emenda (10-12, 0.3.39) | Uma em cada 5 obras novas procura lote só na faixa de 16 blocos da borda da caixa (dentro ou fora); sem lote, a vez cai e não conta para anexar (`VillageExpansion.buildOpened/allowsLotAt`) |
| 58 | Emenda (10-12, 0.3.39) | Sem baú público, a vila põe um numa casa da colônia, encostado na parede e a mais de 2 blocos de porta (`PublicChestPlacement`); baú público é só o de dentro da caixa |
| 59 | Ajudam a obra só carpinteiro e pedreiro (fazendeiro e pastor não); o carpinteiro guarda um pouco de toda peça de madeira e, sem tarefa, calça a rua como o construtor | 10-12 | ✅ feita (0.3.39) | `BuildHelper.HELPS`, `ItemStock.isWoodPiece`, `BuilderPaving.PAVERS` |
| 55 | Emenda (10-12, 0.3.42) | O lenhador ocioso planta uma muda fora da vila por vila a cada 5 minutos (`OutskirtsPlanting.EVERY`) |
| 60 | O tipo de obra que passa uma volta inteira da varredura sem lote fica 30 min fora da vez; com todas as oficinas que faltam recusadas, a vila constrói casa no lugar | 10-12 | ✅ feita (0.3.42) | `LotTypeRefusals`, `HousePlans.plansForNext`, `RoadGrowthPlanning.extendTheRoad` |
| 56 | Emenda (10-13) | Consolidada no texto principal da Regra 56 (caixa do modelo 2 é medida de novo, `VillageBoundsSave.CURRENT_MODEL` = 3; anexo no máximo a cada 30 min, `VillageExpansionSurvey.ANNEX_EVERY`) |
| 56 | Emenda (10-14, 0.3.58) | A vila com uma faixa anexada que não rendeu lote anexa de novo já na volta seguinte sem lote (`FULL_AGAIN_AFTER = FULL_AFTER`, era 3×): crescia devagar demais e ficava ociosa entre anexos (playtest `iALIIoOwEK`: produtores 70–98% ociosos com estoque cheio). O teto de 1 anexo a cada 30 min (`ANNEX_EVERY`) continua — é a proteção contra a deriva do centro que soltou 27 aldeões na 0.3.42 |
| 62 | A vila trabalha com o jogador dentro da caixa ou a até 48 blocos dela (`VillageFocus.PERIMETER`, emenda a ADR-003 Emenda 6, que valia só dentro da caixa); lote pode ficar encostado na rua ou 3 blocos atrás, com caminho calçado até ela (`RoadsideSites.SETBACKS`) | 10-13 | ✅ feita (0.3.45) | `VillageFocus`, `RoadsideSites.siteAt`, `SiteOpening.pavePathTo` |
| 61 | A colônia só é dada como abandonada sem vila à vista do centro **nem** dentro da caixa, e com menos de 3 trabalhadores vivos dentro da caixa | 10-12 | ✅ feita (0.3.43) | `ColonyAbandonment.sees`, `VillageAdoption.peopleStillHome` |
| 63 | **Socorro contra parada com prazo único:** o ofício que anda sem chegar ao alvo há 1 minuto de expediente é socorrido — a ação é a de cada ofício, o prazo é um só (era seis cópias de 2 min) | 10-13 | ✅ feita (0.3.47) | `WorkRescue.LIMIT` |
| 64 | As ruas da vila são medidas como **rede de caminhos conectados** a partir do centro (de bloco em bloco, degrau de 1, até 32 além da caixa); a busca de lote anda por ela em vez de varrer o raio em anéis | 10-13 | ✅ feita (0.3.46) | `RoadNetwork` |
| 65 | **Bancadas exclusivas do mod**: três blocos próprios (`carpenter_bench`, `mason_cutter`, `blacksmith_forge`), réplicas das estações do carpinteiro/pedreiro/ferreiro com luz 10. Só o **player** as fabrica (receita = estação Vanilla + 4× ouro, sempre disponível); a colônia nunca as faz nem coloca. Vínculo por POI próprio do mod (sem profissão Vanilla); o titular que trabalha com a bancada da sua profissão perto **dobra a produção por ciclo**. Aparecem na aba do criativo "Village Colony — Bancadas" (0.3.53) | 10-13 | ✅ feita (0.3.52) | `ModContent`, `ModBenchBonus`, `CraftStation.modBench`, `CraftingSteps`, `SmelterWork` |
| 66 | **Cercado no nível da rua**: estrutura cuja camada y=0 é só solo natural (grama, terra, areia) tem essa camada tratada como a camada da rua — o chão de pisar fica no nível da rua e o que sobe dela (a cerca do `animal_pen`) acima, em vez de o recinto afundar um bloco (bug 0.3.52) | 10-13 | ✅ feita (0.3.53) | `StreetLayer.soilBase` |
| 67 | **Plantação por população**: uma roça a cada 15 adultos, no mínimo uma desde a fundação; ao passar de 15 adultos (o 16º), a obra de fazenda vira prioridade e fura a fila antes de oficinas e do rodízio (só a falta de cama vem antes). Substitui a Regra 52 (uma por fazendeiro) | 10-13 | ✅ feita (0.3.54) | `ConstructionPriority.FARM_DEFICIT`, `ColonyFarms.owed` |
| 68 | **O pastor aproveita o rebanho** (manutenção do ofício, não toca a obra): somente um pastor vivo a até 5 blocos abate o excedente, se os adultos da espécie somados nos currais passam da meta de criação (Regra 238) e há pelo menos três no curral da vítima, onde ficam pelo menos dois (Regra 167), e deposita o drop Vanilla no baú (couro/carne); a carne crua acima de 16 é cozida sem combustível; o ovo que a galinha larga no chão é recolhido. Reserva viva e reserva de item (16) são limites distintos | 10-14; emenda 10-31 e 11-23 | ✅ código; falta jogo | `FlockHarvest`, `ShepherdFlock.tend`, `CraftingLookup.smelted` |
| 69 | **A horta da casa surge sem gastar recurso**: os blocos de chão da planta que não têm item nem receita (farmland, água, caminho, cultivo) são moldados no local, com o terreno garantido embaixo, em vez de passar pela cadeia de material (que falhava, "could not make farmland", travando a obra nos últimos blocos — playtest 0.3.56). Só sobre lugar livre; bloco posto não é sobrescrito (Regra 3) | 10-14 | ✅ feita (0.3.57) | `BuilderPlacement.placeOne`, `BlockShaping.isShapedFromTheGround`/`groundFor` |
| 70 | **Forma do caminho:** um bloco de largura, reto a partir da porta, virando só em ângulo reto. Quem pede o caminho é o lote recuado; quem decide e calça é o grafo (Regra 214) | 10-22 | ↪️ substituída pela 123 (10-27) nos caminhos da rede; o corredor do lote segue, com serpentina e talude (0.3.101) | `Corridor`, `WorkPath`, `StripLot`, `BuilderPaving.isGap`, `LotTerraform.cutAbove`, `CorridorCut` |
| 71 | **O mineiro não constrói para fora da montanha:** o desvio dele não põe bloco ao céu aberto (só dentro da montanha) e, se precisar construir para andar, desce antes de ir de lado (cavar descendo custa o de sempre, de lado o dobro, subindo o triplo; pôr bloco o dobro); com a entrada da mina inalcançável a pé, ele cava um acesso só cavando, descendo da vila até o nível; debaixo da terra não entra na água (ADR-025), ao ar livre nada pelo custo do Vanilla — a margem de lago cercada por paredão só se deixa nadando (autor, 10-22) | 10-22 | ✅ feita (0.3.88; água 0.3.89) | `MinerTerrain`, `DetourMoves.Costs.MINER`, `MineAccess`, `MinerCaution` |
| 72 | **Destino e contagem do rebanho:** o curral grande misto tem prioridade e aceita todas as espécies sem limite de animais. Se nenhuma entrada dele estiver disponível, o pastor pode usar o curral médio do grupo correspondente ou os cercados comuns conforme a regra de área. Conta os animais em todos os currais da vila. Os currais Vanilla conservam o manejo padrão e não recebem classificação temática. A separação disciplinada dos currais segue a Regra 329 | 10-22, emenda 11-24 | Candidata 0.4.127 | `ShepherdPens`, `PenRegroup`, `MediumPenType` |
| 73 | **Caminho de areia:** a vila do deserto tem caminho próprio — cópia do caminho de terra do Vanilla (mesma altura, mesmo comportamento: coberto por bloco sólido volta a ser o chão, aqui areia; quebrado dá areia) com a cor do arenito. No bioma de deserto todo caminho que a colônia assenta (rua, corredor, caminho de obra, buraco fechado pelo construtor) é ele; fora do deserto ele não é usado, e o caminho segue o do chão (Regra 70 e pedido de 10-20). Conta como rua em qualquer lugar | 10-22 | ✅ feita (0.3.89) | `SandPathBlock`, `ModContent.SAND_PATH`, `VillageRoad.pavingOn(world, at, …)`, `VillageRoad.isPathBlock` |
| 74 | **A cama mais perto do trabalho:** cada aldeão dorme na cama da vila mais perto de onde trabalha de fato (a mediana das últimas 32 ações com lugar do diário; com menos de 8, fica onde está). A vila reavalia uma vez por dia, ao amanhecer, e só muda quem fica ao menos 16 blocos mais perto; quem anda mais escolhe primeiro. Cama livre só vale se se alcança a pé da vila **e tem baú livre ao lado**; cama ocupada troca de dono quando a soma das duas caminhadas cai ao menos 16 blocos, mesmo que o dono passe a andar um pouco mais (o sem ofício sempre cede; autor 10-27, 0.3.97); e a tarefa é oferecida primeiro a quem do ofício mora mais perto do lugar dele — boca da mina, obra aberta, bosque, ou o próprio baú (0.3.97); quem está dormindo não muda nem cede. **A distância é a caminhada pelo mapa a pé** (linha reta só onde o mapa não alcança o trabalho, como a mina). **A mudança é uma transação** (emenda de 10-22, R-043 do estudo v2): antes de mexer, cada mudança tem a cama e o baú que vai com ela — numa troca, cada um fica com o baú do outro, remarcado com o próprio ofício; se falta algo, a mudança cai com a outra metade da troca e ninguém fica sem baú. O `HomeMove` (desistiu 2× abaixo do trabalho) continua como reação imediata | 10-22 | ✅ feita (0.3.92; transação 0.3.93) | `BedPlan`, `BedChoice`, `Walks`, `ChestScanner.freeChestBeside`, `ActionJournal` |
| 52 | ~~Uma roça por fazendeiro~~ | 10-08 | ↪ substituída pela Regra 67 | — |
| 53 | A boca da mina só nasce na faixa da borda da caixa da vila (até 8 blocos da linha, dentro ou fora); com a mina aberta, o mineiro sem ramal livre não cava pedra exposta na superfície | 10-11 | ✅ feita (0.3.32) | `MineEdge.nearTheEdge`, `MineDigging.mineOf`, `MineTrouble`, `MineDigging.exposedStoneFallback` |
| 75 | **Movimentação natural:** só o mineiro remodela o terreno para subir (degrau, túnel); ninguém põe bloco debaixo dos pés, e não há escada fixa | 10-15, 10-21 | ✅ no código (registrada 10-22) | `ClimbPolicy` |
| 76 | **O encalhado nunca desiste:** larga o ofício e sobe até a superfície; a escada da fuga é tampada depois que ele sai | 10-01 (E47), 09-24 (N10) | ✅ no código (registrada 10-22) | `ClimbOut`, `StrandedEscape`, `EscapeBackfill` |
| 77 | **Cama como último recurso:** preso 5 vezes no mesmo lugar, ou sem caminho para casa à noite, ele vai para a cama | ADR-036 item 15 | ✅ no código (registrada 10-22) | `BedTeleport`, `NightHome` |
| 78 | **Caminhada longa por etapas:** um trajeto de 50 a 130 blocos vira etapas na superfície | 10-08 (A7) | ✅ no código (registrada 10-22) | `WalkLegs` |
| 79 | **A pedra é emprestada:** o alvo do mineiro vale por um prazo curto, e só o progresso renova | 09-10 (E44) | ✅ no código (registrada 10-22) | `MineLease` |
| 80 | **Só vira alvo o bloco com posição de trabalho válida e alcançável** | 10-08 (E1) | ✅ no código (registrada 10-22) | `MiningTarget` |
| 81 | **Ramal com dono:** cada ramal da mina é reservado a um mineiro, com o estado dito pelo nome | 09-04, 10-08 (E2) | ✅ no código (registrada 10-22) | `MineArm`, `MineBranch` |
| 82 | **O mineiro memoriza a entrada da mina** e chega por ela, por etapas, até o nível de agora | 10-08, 10-14 | ✅ no código (registrada 10-22) | `MineEntrance`, `MineApproachPath` |
| 83 | **Espera a areia assentar** antes de voltar a cavar | 09-19 | ✅ no código (registrada 10-22) | `MineSettling` |
| 84 | **Tapa e escora com o bloco do bioma** (arenito no deserto) | 10-20 | ✅ no código (registrada 10-22) | `MineFill` |
| 85 | **O ferro descansa onde a mina não o tem:** o piso de ferro cru não força busca sem veio | 10-21 | ✅ no código (registrada 10-22) | `IronRest` |
| 86 | **A peça que o construtor não alcança surge no lugar** | 10-20 | ✅ no código (registrada 10-22) | `UnreachablePieces` |
| 87 | **Peça equivalente:** sem a exata e sem tag do jogo, vale a equivalente da tabela | 09-24 (N3) | ✅ no código (registrada 10-22) | `EquivalentPieces` |
| 88 | **Terracota, feno, argila, gelo e neve aparecem quando a obra pede** (a Regra 352 retira a terracota da planta quando falta argila; gelo, gelo compactado e gelo azul desde 10-28: o jogo só os dá com toque suave; bloco e camada de neve desde 10-29, T1; a argila crua do forno aparece no baú do fundidor sem ele sair a buscá-la, T5) | 10-21 | ✅ no código (registrada 10-22) | `AppearingPieces` |
| 89 | **Degrau na frente da porta** do lote que fica um bloco acima da rua | 09-30 | ✅ no código (registrada 10-22) | `DoorStep` |
| 90 | **Terraplanagem do lote:** no legado, corta até 5 e aterra até 2 blocos do chão do bioma, com um corredor de 2 em volta da casa. No MAE (ADR-045), somente células aprovadas: corte/aterro até 2, duas camadas de apoio e transição até 6; `FOUNDATION_GROUND` inclui superfície, aterro e apoio do corredor/transição; calçamento usa `SHAPED_GROUND` | 10-20, 10-21, 11-02 | ✅ contratos locais; MAE sem ativação automática | `LotTerraform`, `TerrainPlanner`, `MaeWorldWriter` |
| 91 | **Casa fundadora:** primeiro o lote plano exato, depois o aplainável; a vegetação do lote sai | 10-20 (G1) | ✅ no código (registrada 10-22) | `FoundationLotSearch`, `LotGrowth` |
| 92 | **Deserto:** a areia da planta vira arenito (emenda à Regra 27), e o chão da vila de areia não desaba | 09-19, 10-21 | ✅ no código (registrada 10-22) | `DesertSand`, `DesertGround` |
| 93 | **Obra abandonada tem retomada limitada** antes de a vila aceitar obra nova | — | ✅ no código (registrada 10-22) | `BuildingRepairPlanner` |
| 94 | **Faixa de construção:** o lote novo nasce ao lado da rua; muda, flor alta ou arbusto crescendo ali tiram o lote da faixa | 10-11 | ✅ no código (registrada 10-22) | `ConstructionZone` |
| 95 | **Todo ofício trabalha independente do pedido** (produção contínua até os tetos) | 09-26 | ✅ no código (registrada 10-22) | `StandingWork` |
| 96 | **Todo trabalhador de ofício tem um baú nascido para ele** (emenda à Regra 8) | 09-26 | ✅ no código (registrada 10-22) | `ChestSpawner` |
| 97 | **Baú cheio chama os outros ofícios**, e os 10 últimos espaços dos baús da colônia ficam sempre livres | 09-19, ADR-036 item 9 | ✅ no código (registrada 10-22) | `ChestRelief`, `ProfessionChestOverflow` |
| 98 | **O que a vila provou não ter no alcance não é mais buscado**, e o raio varrido vazio espera | 10-20, 10-02 (F-1) | ✅ no código (registrada 10-22) | `KnownAbsent`, `EmptySweeps` |
| 99 | **O alcance da coleta cresce com a vila** | 09-24 (N11) | ✅ no código (registrada 10-22) | `GatheringReach` |
| 100 | **Autossuficiência:** britador do pedreiro (pedra → areia), janela sem vidro, compostor do fazendeiro, pedreiro faz o insumo da fornalha, fundidor sem cru solta a fornalha, areia de beira d'água, argila | 09-19 a 10-21 | ✅ no código (registrada 10-22) | `Crusher`, `WindowEquivalent`, `FarmerCompost`, `FurnaceFeed`, `SmelterGathers`, `SandNearWater`, `ClayPatch` |
| 101 | **Receita de tingir peça pronta é ignorada** | 09-26 | ✅ no código (registrada 10-22) | `RecolorRecipes` |
| 102 | **Toda vila nasce com 2 ovelhas, 2 galinhas, 2 vacas e 2 porcos** | 10-20 | ✅ no código (registrada 10-22) | `VillageFarmAnimals` |
| 103 | **Grama ao pé do poste da ovelha** amarrada, e **o golem sai do curral** pela porteira | 10-20, 10-02 | ✅ no código (registrada 10-22) | `PostGrass`, `PenGolems` |
| 104 | **O que o jogador tirou não volta:** árvore, muda ou flor quebrada pelo jogador não é replantada naquela coluna | 10-11 | ✅ no código (registrada 10-22) | `PlayerClearedPlants` |
| 105 | **Duas colônias da mesma vila viram uma**, e a identidade é a vila gerada, não o centro | ADR-007, 09-30 (E51) | ✅ no código (registrada 10-22) | `ColonyMergeTrigger`, `ColonyIdentity` |
| 106 | **A vila é uma caixa** medida pela vila gerada, e não um raio | 09-30 (ADR-003 Emenda 6) | ✅ no código (registrada 10-22) | `VillageBounds`, `VillageMeasure` |
| 107 | **Marcas no mundo:** contorno de chamas no lote, área da vila, dono de cada baú, nome do aldeão no painel do ofício | 08-12 a 10-08 | ✅ no código (registrada 10-22) | `SiteMarker`, `VillageMarker`, `ChestMarker`, `WorkerNameplateMixin` |
| 108 | **A Tocha das Almas cancela a obra:** uma tocha das almas (também a de parede) posta pelo jogador dentro do volume de uma obra aberta cancela o canteiro e as tarefas de construção; o que já foi posto fica no mundo, e a tocha também; a fundação `BigHouseMOD` não é afetada | — | ✅ no código (registrada 10-22) | `ConstructionCancellation` |
| 109 | **A casa fundadora `BigHouseMOD`:** toda vila adotada a recebe uma única vez — cópia editada da casa grande Vanilla, com sete camas e sete baús para os titulares (mineiro, lenhador, carpinteiro, pedreiro, fundidor, pastor, construtor); o fazendeiro trabalha sem cama reservada nela; ela nunca entra no catálogo de obras | — | ✅ no código (registrada 10-22) | `BigHouseFoundation`, `VillageFoundation` |
| 110 | **Nada que a colônia corta some** (R-059 do estudo v2, autor 10-22): o que a terraplanagem do lote e o corte do corredor tiram do terreno vai para os baús públicos da vila; o que não couber cai no chão ao lado da obra, inteiro | 10-22 | ✅ feita (0.3.93) | `Cuttings`, `LotTerraform.level(…, taken)`, `CorridorCut` |
| 111 | **Suprimento excepcional só pela lista declarada** (R-080 do estudo v2, autor 10-22): o que surge sem uma profissão obter está numa lista única — peça que falta (51), drops automáticos (41), chão moldado (69), peça inalcançável (86), terracota/feno/argila (88), chão do aterro e do apoio (90, 21), baú do trabalhador (96), animais da fundação (102), grama da ovelha (103), peça de lado da obra parada (113), ração do rebanho (117); cada vez que algo surge fica uma linha `VC_SUPPLY` (exceção, regra, colônia, item, quantidade), uma por evento — o aterro de um lote é uma linha só —, e `scripts/supply_report.py` soma por exceção e item | 10-22 | ✅ feita (0.3.93) | `SupplyException`, `Supplies`, `supply_report.py` |
| 112 | **Vocabulário único de bloqueio** (R-052 do estudo v2, autor 10-22): toda soltura, desistência, adiamento, recusa ou encalhe no diário leva também um código — `NO_RESOURCE`, `RESOURCE_INACCESSIBLE`, `NO_PATH`, `SITE_BLOCKED`, `NO_VALID_SITE`, `NO_RECIPE`, `TOOL_MISSING`, `CHEST_FULL`, `TARGET_RESERVED`, `PROTECTED_BLOCK`, `NO_PROGRESS`, `UNSUPPORTED_PIECE`, `WORLD_UNAVAILABLE`, `NO_STORAGE` —, traduzido da frase pelo trecho mais específico; a frase que não casa fica `UNCLASSIFIED` (sinal para acrescentar o trecho); o `action_report.py` agrupa por código | 10-22 | ✅ feita (0.3.93) | `BlockCode`, `ActionJournal`, `action_report.py` |
| 113 | **A obra parada só em peças de lado não prende a vila** (autor 10-22, playtest do deserto: o armazém ficou duas horas em "5 blocks left — no build task" e nenhuma obra nova abriu): a cada ciclo, se a obra em construção não tem mais nada a pôr e não terminou, toda peça de lado volta à fila — seja por material, apoio ou alcance — e a tarefa de obra reabre; depois de 4 voltas a peça surge no lugar (`VC_SUPPLY` `STUCK_PIECE`, Regra 111), sem sobrescrever bloco que já esteja ali (Regra 3), e a obra fecha | 10-22 | ✅ feita (0.3.94) | `PieceRescue`, `StuckPieces`, `UnreachablePieces.surge` |
| 114 | **Ninguém é posto onde o corpo não cabe, e ninguém fica preso para sempre** (autor 10-27, jogo da 0.3.93: 12 aldeões da vila da neve e 2 do deserto morreram sufocados segundos depois de levados para a cama; o mineiro da taiga ficou 3,5 h cercado e o construtor da savana 4 h preso sem cama): todo teleporte de aldeão pousa onde o corpo inteiro cabe — chão firme, nada sólido até a cabeça e sem líquido —, em cima do colchão só com espaço até a cabeça, senão no chão livre mais perto da cama; sem lugar, ele não é levado; o preso sem cama vai ao chão do centro da vila; quem passa 3 rodadas seguidas com todas as saídas do cercado falhando é posto no chão logo atrás da cerca | 10-27 | ✅ feita (0.3.95) | `SafeLanding`, `BedTeleport.toSafety`, `PenLift` |
| 115 | **O armazém do mod sobe do chão e é feito do material do bioma** (autor 10-27: o armazém nascia dentro do solo; e no jogo da 0.3.93 a ardósia funda, a calcita e as folhas de acácia dele surgiam no lugar em todo bioma): o modelo do mod sem porta pisa na camada 0, que vai no nível do chão, e o lote é nivelado como o de uma casa; cada estilo (planície, deserto, savana, taiga, neve) tem o seu armazém, com a madeira e a pedra do bioma — no deserto, arenito no lugar da madeira —, sem folhas, alçapões nem teias, e com baú comum no lugar do baú do fim; o de todos os estilos só vale para o estilo sem o seu | 10-27 | ✅ feita (0.3.95) | `StructureBlueprintReader`, `ColonyModels.tradeHousesFor`, `scripts/storage_variants.py` |
| 116 | **A argila aparece na terceira busca vazia, em todo bioma** (autor 10-27, jogo da 0.3.93: na planície sem argila o fundidor passou a sessão parado na fornalha, milhares de linhas "no clay in reach"): argila e bola de argila surgem no baú de quem busca depois de 3 varreduras vazias seguidas do alcance da vila, e não 4 como os outros materiais (Regra 40); depois, a ausência fica registrada e o próximo lote vai direto ao baú | 10-27 | ✅ feita (0.3.95) | `LocateFallback.attemptsFor` |
| 117 | **O pastor recebe ração quando o fazendeiro não produziu** (autor 10-27, jogo da 0.3.93: "the shepherd has no food" milhares de vezes em todo bioma, rebanho parado abaixo da meta): quando o par está pronto para procriar e nenhum baú tem nenhuma comida que a espécie aceite (com um pouco do fazendeiro guardado, o par espera a colheita), a ração vem sozinha — trigo para ovelha e vaca, cenoura para porco, semente de trigo para galinha — e o par é alimentado, com uma linha `VC_SUPPLY` `ANIMAL_FEED` (Regra 111); o ritmo continua o do pastor (um par por espécie por rodada, até 8 adultos) | 10-27 | ✅ feita (0.3.95) | `ShepherdFlock.ANIMAL_FEED` |
| 118 | **No deserto o bosque do lenhador é o dobro e se espalha pelas bordas** (autor 10-27, jogo da 0.3.93: três lenhadores do deserto 61% ociosos, 39 desistências "made no progress" esperando as mudas, todas juntas perto do baú, crescerem): na vila de estilo deserto o bosque tem o dobro de mudas por lenhador e cada muda nova vai a um ponto sorteado do anel em volta da caixa da vila, com as mesmas folgas de casa, obra e rua | 10-27 | ✅ feita (0.3.95) | `VillageGrove.DESERT_FACTOR`, `VillageGrove.isDesert` |
| 119 | **A mina desce em caracol, abre salão e desce de novo pelos quatro cantos, e o caminho que desce é o de volta** (autor 10-27): cada nível é um caracol de uma volta — 4 lances de 3 degraus, um bloco abaixo por degrau, três pistas de largura e três de altura —, um salão de 9 x 9 x 3 ao pé dele (autor 10-28: era 17 x 17, ~4.875 blocos por nível; 9 x 9 dá ~1.755 e mantém o traçado — 7 cavaria o chão dos degraus), e quatro ramais, um em cada canto do salão: outro caracol, virado para fora, que termina num salão do mesmo tamanho no quadrante diagonal daquele canto; o nível seguinte desce do meio do salão do ramal zero, e o ciclo se repete; nenhuma célula planejada é o chão de um degrau ou de um salão (o caracol fica fora das colunas do salão, e cada ramal fora das do salão e dos outros), e o passo entre caracol, salão e ramal é de no máximo um bloco; a rota do mineiro passa pelo fim de cada lance, pela borda do salão e pelo canto, em trechos curtos; o ramal novo segue indo primeiro para o minério que a vila pede (ADR-039 D3), e o veio que ele segue nunca sobe acima da altura em que começou — de lado e para baixo segue, com o degrau de volta (item 7, 0.3.97); a rede de corredores (ADR-042) foi removida do código (0.3.97; o save antigo ignora as chaves dela). Emenda de 10-29 (autor): ao recomeçar, a mina volta à mesma boca e vira para o rumo seguinte; boca nova nunca (`MineRestart`) Emendada pela Regra 254: patamar de 3 x 3 com tocha nas dobras dos níveis novos. Emendada pela Regra 348: nos dois primeiros níveis, só o caracol, o salão e o ramal zero. | 10-27 | ✅ feita (0.3.96) | `MineShaft`, `MineShaft.waypoints`, `MineEntrance.route`, `MineShaftLayoutTest` |
| 120 | **A tarefa do lenhador fecha concluída quando o alcance esvazia** (autor 10-27, jogo da 0.3.93: nenhuma tarefa de 256 toras chegava ao fim; todas saíam como "made no progress" e o relatório dava 0% de conclusão): sem árvore madura no alcance depois de ter cortado alguma, a tarefa termina CONCLUÍDA com o que rendeu, e o ciclo seguinte abre outra se a vila ainda pedir madeira; sem ter cortado nada, ele segue esperando o bosque | 10-27 | ✅ feita (0.3.96) | `TreeChoice.closeEmptied` |
| 121 | **A roça conhecida responde primeiro, sempre** (autor 10-27, jogo da 0.3.93: 622 "still sweeping" com roça madura conhecida esperando, e a planície parou em 16 aldeões com 41 camas): o registro de canteiros da colônia é olhado inteiro a cada passagem — o custo é o número de canteiros, não o tamanho da vila —, e o canteiro arado pelo fazendeiro entra nele na hora; lavoura madura do registro vira trabalho mesmo com a varredura do raio no meio da volta; com só canteiro vazio no registro, a varredura anda mais um trecho atrás de lavoura madura e o canteiro fica de reserva; a varredura do raio serve para achar roça nova | 10-27 | ✅ feita (0.3.96) | `CropPatch.survey`, `KnownFarmland.register`, `FarmerTill` |
| 122 | **O curral é do pastor** (autor 10-27, jogo da 0.3.93: 217 entradas em curral na planície e o mineiro da taiga 3,5 h cercado com a cama dentro): o chão de dentro dos currais que o pastor mede fica fora do caminho de todo aldeão que não é pastor, inclusive sem cadastro, quando está fora do curral (nó bloqueado; autor 11-04, 0.4.18) — quem já está dentro anda nele com custo de perigo leve para sair; quem entra por portão aberto sai por ele e mantém a tarefa; o aldeão achado cercado sem portão junto da própria cama larga essa cama, e o jogo escolhe outra; o portão que um aldeão abre fecha sozinho quando ninguém está nele (como já era) | 10-27 | ✅ feita (0.3.96) | `PenFloors`, `LandPathNodeMakerMixin`, `PenLift.leaveBedInPen`, `PenEscape` |
| 123 | **A rede de caminhos da vila:** toda porta se liga à rede pelo grafo, com o trajeto mais curto de chão andável, nunca sobre a água (Regra 264). Regras 214 e 216 | 10-27 | ✅ feita (0.3.96; atalho ao chafariz quando a rede passa de 2× o direto, D5, 0.3.97; rente ao chão, 0.3.99) | `VillagePathPlanner`, `WorldPathTerrain`, `PathLinks`, `PathPaving`, `NetworkDetour`, `GeneratedVillages.housesAt` |
| 124 | **Construção nova nasce a no mínimo 3 blocos de qualquer construção** (autor 10-27, D1): o lote cuja pegada fica a menos de 3 blocos da caixa de outra construção, ou da obra aberta, é recusado (`TOO_CLOSE`); o caminho pode encostar no lote | 10-27 | ✅ feita (0.3.96) | `LotSpacing`, `LotLevel.flatGroundAt` |
| 125 | **Quem assenta o caminho** (autor 10-27, D6): o pedreiro, o carpinteiro e o fundidor sem tarefa do ofício, no expediente e soltos, um por vez por colônia, revezando nessa ordem a cada 8 passos; cada passo é a seção de 3 colunas — aterro, corte do que está em cima do piso, caminho de terra e 2 livres —, e se o mundo mudou e a seção não serve mais, o traçado sai e é refeito | 10-27 | ✅ feita (0.3.96) | `PathPaving` |
| 126 | **Peça colorida sai branca** (autor 10-27, item 5; jogo da 0.3.93: 64 "cama sem lã" e lã preta parada por corante): cama, lã, tapete e estandarte de qualquer cor entram na planta brancos, onde ela é montada — a lã que o rebanho dá é branca e nenhum corante é pedido; as outras peças não mudam | 10-27 | ✅ feita (0.3.96) | `WhitePieces`, `StructureBlueprintReader` |
| 127 | **Ajudas de quem está sem tarefa do ofício, cada uma com um ofício fixo** (autor 10-27, item 8; 11-06): o lenhador vai ao bosque, repõe muda e põe farinha de osso, no máximo a cada meio minuto; o pastor alimenta o rebanho; o pedreiro calça (Regra 215), nivela e recolhe com a pá a neve natural da vila quando a obra abre; o adulto sem ofício carrega. A **tocha da colônia** pode ser posta pelo jogador e, dentro da mina, pelo mineiro (Regras 212 e 353). Tem luz 15, um anel de 8 luzes invisíveis a 10 blocos, e monstro não nasce sozinho a 30 blocos dela; quebrada, o anel sai junto | 10-27 | ✅ feita (0.3.97) | `IdleHelps`, `KnownFarmland`, `ColonyTorchBlock`, `ColonyTorches`, `HostileSpawnMixin`, `SnowShovel` |
| 128 | **Nenhuma profissão espera mais de 5 minutos por nada** (autor 10-27, emenda 11-02): 300 s sem progresso útil na tarefa — caminhar não conta — libera a reserva e registra a tentativa diária. Na segunda falha da mesma demanda no dia, o item físico não construtivo pode ser reposto no baú do ofício com `WAITED_TOO_LONG`; obra nunca surge por essa via. Progresso útil reinicia apenas a tarefa que alterou o mundo | 10-27; emenda 11-02 | ✅ código; falta jogo | `TaskProgressWatch`, `DemandRetries` |
| 129 | **O nome sobre a cabeça tem a cor do estado** (autor 10-27): laranja no ofício, azul em ajuda, vermelho bloqueado ou encalhado há 30 s, branco à toa no expediente, cinza fora dele | 10-27 | ✅ feita | `WorkTime.Badge`, `ProfessionOverlayRenderer` |
| 130 | **Cinco animais no mesmo poste pedem curral, com prioridade** (autor 10-27): o curral do estilo entra pela fila urgente; pronto, o pastor leva os do poste um a um | 10-27 | ✅ feita | `PenPlans.crowdedPost`, `UrgentPlans` |
| 131 | **O chão em volta da obra nova fica na altura da rua** (autor 10-27; o anel e a rampa viraram a suavização da Regra 297): na abertura, um anel de 2 blocos na altura da rua ±1 e uma rampa de 3 que abre a faixa em 1 por passo; só chão natural é cortado e só o vazio é aterrado; nunca construção, peça da vila, bloco do jogador, caminho, água, árvore ou a caixa de outra construção | 10-27 | ✅ feita | `SiteSurroundings` |
| 132 | **As bancadas do mod têm painel e passivas** (autor 10-27): shift+clique mostra titulares, estado, tarefa e espera; só com a bancada do ofício na vila valem as passivas — carpinteiro (ferramenta fabricada sai encantada, conserta ferramenta a 8), fundidor (armadura encantada, restaura armadura a 8, fornalhas 2× a 32), lenhador (mudas crescem a 32), fazendeiro (roça a 24, compostagem), pastor (lã rápida e recolha dos drops; alimentação, cruzamento e abate exigem pastor próximo, Regra 167), pedreiro (tapa buraco de rua, +1 pedregulho a cada 4), construtor (1 bloco a mais por minuto, material vem ao baú), mineiro (mina sem monstro a 64, minério em dobro, gema +1, 1% de ferramenta) | 10-27; emenda 10-31 | ✅ código; falta jogo | `BenchPanel`, `BenchPassives`, `BenchUpkeep`, `BenchYield`, `CraftedEnchant` |
| 133 | **Estoque cheio vira obra e produto** (autor 10-28, jogo da 0.3.99: lenhador 74%, pedreiro 48% e fundidor 44% parados com 413 toras, 1.202 pedregulhos e 695 pedras guardados): com 80% dos espaços dos baús da vila ocupados (até cair abaixo de 70%), a próxima obra é o armazém e o adulto que sobra vira mais um construtor; sem tarefa, os ofícios repõem produtos de valor até 16 por tipo conforme o consumo, preservando cru para a obra | 10-28; emenda 10-31 | ✅ código; falta jogo | `ProfessionChestOverflow.measureFullness`, `ProfessionDemand.setSpare`, `ValueGoods` |
| 134 | **O adulto que sobra vai ao ofício que a vila espera** (autor 10-28, jogo da 0.3.99: 6 de 18 aldeões sem profissão; **retirada pela Regra 298** em 15-11): com todas as profissões na meta do crescimento, a vaga a mais vai à profissão que a obra espera agora, na ordem da falta, e ao construtor quando os baús estão cheios; sem espera, vale a meta do crescimento; o máximo de cada profissão continua | 10-28 | ❌ retirada (Regra 298) | `ProfessionAssigner.spareHand`, `ProfessionDemand` |
| 135 | **Tarefa só abre quando pode render** (autor 10-28, jogo da 0.3.99): a ordem de estoque de peça de tábua não abre sem tábua no baú quando a reserva em tora (Regra 248) não deixa converter (69 tarefas fechadas com 0 peça); a tarefa de lã só é reservada com ovelha lanuda na área do pastor e com menos de 64 da lã pedida nos baús (28 tarefas sem ovelha com lã) | 10-28 | ✅ feita (0.3.100) | `ItemStock.woodHeldInLogs`, `ReservationGate.WOOL_ON_A_SHEEP`, `WoolGate` |
| 136 | **O fazendeiro alcança como o jogador** (autor 10-28, jogo da 0.3.99: roça 2 blocos acima, a 3 de distância, e 9 desistências): colhe e planta a até 4,5 blocos do olho até o meio da planta, com a linha livre, além do alcance de 3 do braço | 10-28 | ✅ feita (0.3.100) | `FarmerWork.seesWithinEyeReach` |
| 137 | **A escada da mina recomeça do topo** (autor 10-28, jogo da 0.3.99: o mineiro passou 30 min na boca, 30 blocos acima do nível, sem descer — a escada entre a superfície e o nível era de antes do caracol): com 2 desistências seguidas em 10 min de um mineiro a 8 blocos ou mais acima da entrada do nível, a mina recomeça na boca de superfície (a lembrada, se está no chão da superfície; senão o chão em cima da entrada, se se alcança a pé) com o cursor no primeiro degrau | 10-28 | ✅ feita (0.3.100) | `MineRestart` |
| 138 | **A rua da colônia é só caminho e é da vila** (autor 10-28; depois do jogo da 0.3.104: "voltar para utilizar apenas blocos de caminho"): meio e borda são o caminho do chão (`dirt_path` na terra, arenito liso na areia, caminho de areia no deserto, cascalho na pedra); o cascalho, a terra grossa e o arenito que a mistura gasta antiga assentou voltam a ser caminho na passada do pedreiro; o chão de rua numa coluna que a colônia assentou nenhuma profissão minera nem recolhe | 10-28 | ✅ feita | `StreetSurface`, `StreetGaps.mend`, `BlockProtection.mayBreak` |
| 139 | **O lote sai do mapa de interesse** (autor 10-28, jogo da 0.3.102: casa a 140 blocos, 24 acima do centro): a busca percorre a rua do centro para fora e, achado o primeiro lote, olha mais 64 colunas e fica com a menor nota — distância ao centro + 3 × a diferença de altura + o caminho até a rua; a nota e a distância média das construções saem no `VC_STATE` | 10-28 | ✅ feita | `LotScore`, `RoadIndex.findAmongRoads`, `ColonyState` |
| 140 | **A rua estica pela ponta mais perto do centro**, com um bloco de largura (Regra 186), pedindo as colunas ao grafo (Regra 214) | 10-28 | ✅ feita | `RoadPaving.layEdges`, `RoadPaving.isMiddleOf`, `RoadExtension` |
| 141 | **O centro da vila não muda** (autor 10-28, taiga simulada: o curral sem lote foi a 98 blocos, a caixa cresceu, o centro andou 40 blocos e 4 obras foram atrás): a primeira medida põe o centro no meio da caixa; depois a caixa só cresce e o centro fica; a busca de lote vai do centro ao canto mais longe da caixa + 15; o lote da faixa anexada fica a até 48 blocos do centro, e cada volta inteira pela faixa sem lote estica o alcance em 10 | 10-28 | ✅ feita | `Colony.measure`, `ConstructionPlanner.reachOf`, `StripLot.REACH` |
| 142 | **À noite só o preso vai à cama** (autor 10-28, taiga simulada: 114 teleportes, um por aldeão por noite, 66 de mais de 48 blocos): o caminho de casa é buscado a até 128 blocos com 4× os nós do jogo; sem caminho, o aldeão só vai à cama se ficou a menos de 3 blocos do lugar em 2 conferências seguidas (2 × 600 tiques) | 10-28 | ✅ feita | `NightHome` |
| 143 | **O baú público enche inteiro** (autor 10-28, taiga simulada: 27 vezes o lenhador largou toras no chão com a vila a 38%): o que não cabe no baú do ofício vai aos baús públicos sem o teto de 3 compartimentos por item, do mais perto ao mais longe, um enchendo antes do seguinte | 10-28 | ✅ feita | `PublicChests.store`, `ChestDepositor.deposit` |
| 144 | **Alvo de coleta inalcançável sai da memória** (autor 10-28, taiga simulada: 3 fazendeiros voltaram 79 vezes à mesma terra fora de alcance): o alvo que o coletor não alcança é esquecido pela memória de manchas e a coluna, com 2 em volta, fica fora das buscas por 1 dia de jogo | 10-28 | ✅ feita | `SurfaceHits.unreachable` |
| 145 | **As camas da vila são as da caixa** (autor 10-28, taiga simulada: a sonda de 64 blocos via parte da vila e o número oscilava 15→7→18→10): medida a vila, a cada 30 s contam-se as camas que o jogo registrou dentro da caixa, na faixa de altura da vila, só com todos os chunks dela carregados; a sonda não muda mais esse número | 10-28 | ✅ feita | `BoxBeds`, `Colony.countBeds` |
| 146 | **Fundidor e pedreiro produzem mais** (autor 10-28, taiga simulada: fundidor 80% e pedreiro 64% parados com 1.209 pedras): o fundidor funde minério cru (ferro, ouro, cobre), assa carne e faz pedra, pedra lisa, vidro, tijolo, terracota e arenito liso; o pedreiro faz tijolo de pedra, degrau, laje e muro de pedregulho, tijolo entalhado, arenito cortado e pedras polidas — cada receita na proporção dela, com teto auxiliar de 16 por tipo (emenda da Regra 133) | 10-28; emenda 10-31 | ✅ código; falta jogo | `ValueGoods` |
| 147 | **O diário da vila bate com o jogo** (autor 10-28): cada fato vira `VC_EVENT` (obra aberta e fechada com as peças contadas no mundo, caixa que cresce, camas, teleporte, nível da mina, morte); ao virar o dia de jogo, `VC_DAY` com o tempo das profissões no dia inteiro e `VC_AUDIT` conferindo camas, trabalhadores vivos e peças da obra aberta que já estão no lugar; tudo no arquivo do mundo, lido pelo `state_report.py` | 10-28 | ✅ feita | `VillageDiary` |
| 148 | **A obra nunca fica largada meio pronta** (autor 10-28, taiga simulada: casa em "0 blocks left" 28 min sem tarefa e largada): sem peça a pôr, a obra fecha pelo ciclo da colônia; parada no fim (só peças adiadas por material ou apoio, ou nenhuma peça na janela de paciência numa obra começada), tudo o que falta surge no lugar e cada peça vai ao registro de faltas com o motivo END_OF_BUILD; só a obra sem nenhuma peça posta é largada | 10-28 | ✅ feita | `BuildClosing`, `WaitingWork` |
| 149 | **Rua sem falha:** falha de até 2 blocos de chão natural numa linha reta entre duas colunas de rua é pedida ao grafo (Regra 214). As demais ajudas cruzadas seguem suspensas pela regra temporária de 11-02; a exceção é a Regra 215 | 10-28 | ✅ feita | `StreetGaps`, `VillageHelpers`, `SiteSurroundings.level` |
| 150 | **O pastor só tosquia junto da ovelha** (autor 21-11, N05 do jogo da 0.4.115; substitui o alcance de 4,5 blocos): a caminhada mira a ovelha sem folga de chegada; a tosquia exige interseção das caixas de colisão com tolerância de 0,25 bloco. Ovelha distante ou separada por parede não perde lã. Candidata, aguarda playtest | 21-11 | 🧪 candidata | `ShepherdWork` |
| 151 | **O aldeão da colônia prefere a rua e evita a água** (autor 10-28, jogo da 0.3.104: 4 de 7 teleportes noturnos saíram do meio do lago): só o custo dos nós da navegação do jogo muda — o nó de água custa 48 (o Vanilla cobra 8; a busca do jogo aceita caminho até 1,5× mais caro, então o custo é alto de propósito), e ele nada só quando a volta a pé não existe ou é muito longa; dentro da caixa da vila, o nó andável sem chão de rua embaixo custa 1, e a rua ganha quando o desvio por ela não passa de ~2× a linha reta; **o trajeto de 24 blocos ou mais vai pela rede de ruas**: ele vai à coluna de rua mais perto (até 8), anda pela rede em trechos de até 32 passos até a coluna mais perto do destino e sai dali — não quando a rua não liga os dois pontos ou a volta passa de 2× o direto; o trecho só para sobre chão de rua, caminho ou chão natural, e a coluna coberta por construção (chaminé, muro, telhado) não dá trecho (11-24) | 10-28 | ✅ feita | `ColonyPathing`, `StreetRoute`, `LandPathNodeMakerMixin`, `MoveToTargetTaskMixin` |
| 152 | **O solo da vila nasce suave na geração** (autor 10-29: crateras e montanhas no meio das vilas; refeita no mesmo dia depois do jogo da 0.3.108: "quebrou uma montanha no meio e deixou partes voando"): ao gerar cada chunk da vila, antes de as peças serem postas, **na vila** (cada peça + 4, Regra 347) a depressão que não escoa é tampada, o calombo de até 4 colunas é cortado e nenhuma coluna fica mais de 1 acima ou abaixo da vizinha, com o piso das casas (assentado no solo suavizado: Regra 296) e a água fora da vila no lugar (a de dentro vira chão: Regra 288); **em volta**, o chão é a mistura do nível da vila com o terreno natural, numa faixa de 4 vezes o desnível, de 16 a 64 blocos, em curva suave — o relevo natural fica (minério conta como chão: Regra 292), achatado na proporção, sem escada nem paredão; a vila referencia os chunks até 64 além das peças (o jogo, 12), e o que o jogo não alcança (8 chunks do início da vila) fica natural; a árvore em pé sobre chão cortado sai inteira; os vãos de caverna até 8 abaixo do chão novo são tampados; as ruas do Minecraft nascem sobre o chão novo. Só em chunks gerados depois (mundo novo) | 10-29 | ✅ feita | `VillageBlend`, `VillageSurface`, `VillageGround`, `ChunkGeneratorMixin` |
| 153 | **Mais ajudas de quem está sem tarefa** (autor 10-28, O1/O3/O4/O8; pedido de novo em 10-29), uma vez por minuto, no expediente: o adulto **sem profissão é o carregador** — leva o baú da boca da mina aos baús públicos e alivia os baús de profissão quase cheios; o **pastor** com o rebanho abaixo da meta (8) dá 2 trigos dos baús públicos a duas ovelhas adultas, e elas cruzam; o **carpinteiro** adianta a madeira — tábua da tora que a vila tem mais, e dela escada e laje da mesma espécie; no **pedreiro e no carpinteiro**, a peça que a obra aberta pede (pela planta) é feita primeiro; cada receita guarda a reserva das obras (Regra 146) | 10-29 | ✅ feita | `VillageHelpers.helps`, `FlockCare`, `ValueGoods` |
| 154 | **Lenhador, fundidor e fazendeiro: os ajustes do O5–O7** (autor 10-28; pedido de novo em 10-29): a árvore que o lenhador não alcança fica de fora **um dia** na primeira recusa (era 5 min; a recusa de parede segue em 10 ciclos) e o bosque nasce de 4 a 6 blocos da vila (era até 10); o fundidor busca areia e argila até **40** além da borda (a busca comum, 10); o fazendeiro faz **composto** — 24 sementes acima da reserva viram uma farinha de osso | 10-29 | ✅ feita | `TreeMarks.outOfReachFor`, `VillageGrove`, `SurfaceReach`, `ValueGoods` |
| 155 | **A boca da mina ganha o portão do autor** (10-29, estrutura `mine_entrance.nbt`, 9×7×5): no lugar do arco de pedregulho, dois pilares de pedra e tijolo, telhado de carvalho escuro e três lanternas penduradas; a entrada da mina — as três pistas da escada — fica no centro do vão de 3 por 4, e o vão corre no rumo da descida; baú e barril são só enfeite; cada bloco entra só sobre ar, planta ou chão natural, nunca sobre casa ou obra (Regra 3); sobe uma vez só, e o que o jogador derrubar não volta; a mina nunca escava um bloco do portão | 10-29 | ✅ feita | `MineGate`, `MineMouth` |
| 156 | **O pedreiro alisa o chão da vila** (autor 10-29, 11-06): sem tarefa, uma vez por minuto ele pega a próxima janela de 24×24 que varre a caixa da vila e deixa o chão com degrau de no máximo 1, pondo e tirando solo com o bloco de cima e o de baixo da própria coluna | 10-31 | 🟡 em validação | `GroundSmoothing`, `VillageSurface`, `VillageHelpers.masonHelps`, `GroundSmoothing.aroundTheOpenBuild` |
| 157 | **O mineiro não quebra o que segura algo solto** (autor 10-29, jogo da 0.3.108: o cascalho pendurado sobre um vão caiu no mineiro e o matou): ele não quebra o bloco que tem, acima e pelo ar, até 8 blocos, um bloco que cai, água ou lava; a pedra fica marcada e a galeria contorna; o bloco que cai logo acima segue escorado antes de o alvo sair (pedido de 10-20) | 10-29 | ✅ feita | `MineSettling.looseAbove`, `MinerHands` |
| 158 | **Sem cama no andar de baixo da casa de escada de mão** (autor 10-29, jogo da 0.3.108: 9 de 21 encalhes e teleportes junto da escada da `plains_small_house_5`): uma vez por dia, quem dorme ali muda para a cama livre mais perto do trabalho (ou da cama de hoje, sem ofício), e a cama de lá não entra na troca do dia; sem cama livre, fica | 10-29 | ✅ feita | `BedPlan.leave`, `BedChoice`, `GeneratedVillages.ladderLowerFloorsAt` |
| 159 | **O aldeão da colônia pula 2 blocos e por cima da cerca** (autor 10-29, depois do jogo da 0.3.109: pastor preso 4 vezes num curral sem portão): o caminho dele aceita subir 2 blocos de um passo e passar a cerca, e o pulo dele vai a uns 2,2 blocos (força de pulo 0,42 → 0,62); o corpo continua com o passo do jogo, então ele pula de verdade em vez de deslizar; vale só para os aldeões da colônia | 10-29 | ✅ feita | `ColonyPathing.stepFor`, `ColonyPathing.prepare`, `LandPathNodeMakerMixin` |
| 160 | **O construtor trabalha do chão, e quem fica num telhado desce.** Da zona da obra (pegada + 4), o construtor põe qualquer bloco sem subir. O lugar de pé da obra fica no máximo 1 bloco acima do chão. O resgate identifica o telhado do encalhado quando ele está sobre uma construção e o chão em 5 das 8 colunas a 4 blocos fica pelo menos 2 blocos abaixo. Procura piso natural ou rua com espaço livre em até 8 blocos. O aldeão pula se o desnível até esse piso, mais a margem do salto, couber na distância segura de queda. Se o desnível for maior ou os 3 pulos se esgotarem, o resgate o coloca diretamente no piso. O trecho da rede de ruas não o devolve ao telhado: só para sobre chão de rua ou natural (Regra 151). | 11-24 | ✅ feita | `BuilderApproach`, `RoofDescent`, `StrandedEscape`, `ColonyPathing` |
| 161 | **Comer enche a vida** (autor 10-29): todo aldeão que come (a comida do inventário, ou para cruzar) ou recebe comida (pega do chão pão, batata, cenoura ou beterraba, o que o colega joga) fica com a vida no máximo | 10-29 | ✅ feita | `VillagerMeals`, `VillagerEntityMixin` |
| 162 | **O miolo do cercado fica livre** (autor 10-29, jogo da 0.3.110: o cercado nasceu com blocos de grama dentro, à altura da cerca): o alisamento do pedreiro e do construtor não mexe dentro da caixa de construção ou obra da colônia (com 1 de folga) — o vão entre as cercas parecia buraco e era tampado; e o pedreiro tira o chão natural e a planta até 3 acima do piso, dentro dos cercados da colônia que já nasceram assim | 10-29 | 🟡 feita, sem teste próprio | `GroundSmoothing.footprintsOf`, `GroundSmoothing.clearPens` |
| 163 | **Roça por fazendeiro e pela maior das contas** (autor 10-30): a vila abre uma roça para cada 15 adultos ou para cada fazendeiro, valendo a maior conta; fazendeiro sem roça põe a roça na frente da fila | 10-30 | ✅ feita | `ColonyFarms`, `ConstructionPriority` |
| 164 | **Casa de reserva respeita teto de camas** (autor 10-30): sem outro tipo com lote, a casa de reserva só abre quando obrigatória ou quando as camas ficam abaixo de adultos + 4 | 10-30 | ✅ feita | `ConstructionPriority.fallsBackToAHouse` |
| 165 | **Armazém pequeno antes do grande** (autor 10-30): quando a vila precisa de armazenamento, abre primeiro o `storage_small` de 7×7; o `storage_majest` só abre após o galpão pequeno terminar | 10-30 | ✅ feita | `StoragePlans`, `ConstructionPriority` |
| 166 | **Transição em volta do lote:** após cortar o terreno para a obra, o corredor de seis colunas sobe em degraus de um bloco até a encosta; a superfície cortada volta ao topo, com apoio sólido. Não corta caminho, fluido ou peça protegida | 10-31 | ✅ código; falta jogo | `LotTerraform`, `LotTerraformGameTest` |
| 167 | **Cuidado físico do rebanho:** só pastor vivo a até 5 blocos alimenta ou abate; a passiva da bancada não cruza animais sozinha. Com curral na vila, o pastor só alimenta pares de corte no mesmo recinto. O abate exige excedente à meta de adultos da espécie somados em todos os currais da vila, com pelo menos três adultos da espécie no curral da vítima e dois depois do abate. Filhotes e animais soltos não entram na reserva de abate | 10-31; emenda 11-22 e 11-23 | ✅ código; falta jogo | `ShepherdFlock`, `FlockCare`, `FlockHarvest`, `BenchPassives` |
| 168 | **Currais da colônia:** um grande misto prioritário por vila e seis modelos médios no rodízio de obras, um por grupo. Os médios têm 10×10 de grama plana, cercas Vanilla, porteira única livre, trecho externo de caminho ligado ao grafo, faixa interna livre, vegetação moderada, alimentação decorativa e iluminação. Grupos: vaca e coguvaca, ovelha, porco, galinha e coelho, cavalo, lhama e cabra | 10-31, emenda 11-24 | Candidata 0.4.127 | `PenPlans`, `MediumPenType`, `StructureFronts`, `colony/medium_animal_pen_*.nbt` |
| 169 | **Passagem livre:** aldeão da colônia quebra aos poucos as folhas naturais que bloqueiam seu trajeto; folhas persistentes e estruturas protegidas permanecem | 10-31 | ✅ código; falta jogo | `LeafPaths` |
| 170 | **Lote sem árvores:** ao escolher terreno para qualquer estrutura, remove a árvore natural inteira, copa conectada inclusive, antes da construção; madeira vai aos baús e excesso cai no mundo | 10-31 | ✅ código; falta jogo | `LotGrowth`, `SitePreparation` |
| 171 | **Pulo do aldeão** (autor 11-04; pulo padrão primeiro desde a 0.4.125): a altura padrão do jogo; o maior só depois de bater no obstáculo (colisão conferida a todo tique, com ou sem caminho), encalhe ou saída de curral | 11-04 | ✅ feita (0.4.19) | `VillagerMoves` |
| 172 | **Água aberta** (autor 11-04): com mais de 5 blocos de água à frente, todo aldeão anda cerca de 5× mais rápido que no Vanilla | 11-04 | ✅ feita (0.4.19) | `VillagerMoves` |
| 173 | **Zona da obra limpa** (autor 11-04): árvore, tronco, folha e flor saem em todas as alturas, com o que encosta, até 16 blocos além da zona e 2.000 blocos; emenda a Regra 22 | 11-04 | ✅ feita (0.4.19) | `TreeClearing` |
| 174 | **Ponte** (autor 11-04): sem caminho a seco na zona da vila, o construtor atravessa a água, até 64 colunas, com tábua e cerca dos baús; a casa principal prefere lote ligado a seco | 11-04 | ❌ revogada pela Regra 264 (0.4.70) | `BridgeDeck`, `DryLand`, `WorldPathTerrain` |
| 175 | **Casa do mineiro:** ver Regra 211. A casa e a boca da mina entram na rede pelo grafo (Regra 214) | 11-04 | ✅ feita (0.4.20) | `MineHomePlans`, `MineHomeSiteSearch`, `PathLinks` |
| 176 | **Sinalizador dos caminhos** (autor 11-04): `/vc mae mostrar ligar\|desligar` desenha o que a vila guarda como caminho; só desenvolvimento, operador, não persiste | 11-04 | ✅ feita (0.4.20) | `RoadMapSync`, `RoadMapRenderer` |
| 177 | **Grafo como mapa de trilhos** (autor 11-05): uma linha contínua por corredor, no bloco central da faixa; nó só onde linhas se encontram, nunca nó ao lado de nó; vão de até 2 blocos ainda liga; degrau de no máximo 1 bloco; toda a rede conectada, sem grafo isolado; entrada de estrutura com ramal até um nó; relida de tempos em tempos, porque o jogador pode mudar o caminho. Na união (ADR-007), o índice e as rotas já conhecidos dos dois lados ficam disponíveis à colônia que permanece, que pede nova leitura. Emenda a ADR-043 | 11-05 | ✅ feita (0.4.22) | `RoadLines`, `RoadMask`, `RoadThinning`, `RoadChains`, `RoadRouting`, `RoadGraphRefresh` |
| 178 | **Acesso livre** (autor 11-05): o primeiro bloco fora de toda porta e portão é caminho; portão é entrada do grafo; a correção do caminho tira árvore e chão natural acima do piso no trajeto; o pedreiro limpa o anel de 2 blocos em volta das construções e nivela o vão de até 5 blocos entre construções do mesmo nível, em calombo de até 3; níveis diferentes ficam com o alisamento de degrau 1 | 11-05 | ✅ feita (0.4.23) | `RoadLines`, `RoadGraphRefresh`, `TreeClearing`, `WorldPathTerrain.canCut`, `BuildingGaps` |
| 179 | **Zona da obra limpa até o céu** (autor 11-05): tudo que é natural e desprotegido na pegada, do piso para cima, é colhido antes da obra; a obra não fica sobre árvore nem mantém bloco de antes; bloco protegido não é tirado e obra sem peça; emenda a Regra 22 | 11-05 | ✅ feita (0.4.23) | `TreeClearing.clearZone`, `SitePreparation` |
| 180 | **Caminho coberto não é caminho** (autor 11-05; emendada pela Regra 231): bloco de caminho sem 2 blocos livres em cima vira terra, ou areia no deserto, para o grafo ler só o que se anda | 11-05 | ✅ feita (0.4.24) | `RoadGraphRefresh` |
| 181 | **Pulo confere o teto** (jogo 11-05): o caminho do aldeão da colônia só sobe onde o corpo cabe, também no nó fora da rua | 11-05 | ✅ feita (0.4.25) | `LandPathNodeMakerMixin` |
| 182 | **A mina cresce por dentro** (autor 11-05): fim de escada abre ramal a partir dos salões que existem, sem cortar degrau; boca nova só com 50 falhas de ramal ou com tudo o que resta na água, e nunca perto de outra boca; emenda a Regra 53 | 11-05 | ✅ feita (0.4.25) | `MineBranches`, `MineEdge` |
| 183 | **Anel de caminho** (autor 11-05): o chão em volta do chafariz é caminho, sem quina fixa no grafo. Plantação: Regra 208 | 11-05 | ✅ feita (0.4.25) | `RoadShape` |
| 184 | **Quina é entrada** (autor 11-05): da terceira releitura em diante, a quina da plantação mais perto do centro é entrada do grafo, se nenhuma linha passa a até 2 blocos dela (Regra 223) | 11-05 | ✅ feita (0.4.25) **Emendada pela Regra 360:** a entrada da plantação é o meio do lado, e não a quina. | `RoadShape` |
| 185 | **A ponta cresce** (autor 11-05, emendada 11-10): por dia, as 4 pontas, uma por lado, avançam um bloco para fora (Regra 229); o construtor calça | 11-05 | ✅ feita (0.4.25) | `RoadShape` |
| 186 | **Rua de um bloco** (autor 11-05; a rua da vila gerada fica, Regra 316): o caminho a até 3 blocos da linha que não é linha nem frente de porta volta ao solo do bioma, pelo pedreiro | 11-05 | ✅ feita (0.4.25) | `RoadLines`, `PathTrim` |
| 187 | **Revogada** (autor 11-06, ADR-047). A obra pedida não reserva região | 11-05 | ✅ feita (0.4.26) | `MaeHandover`, `MaeSiteRecord`, `MaeSites`, `MaeStructureSite` |
| 188 | **Pedido só do que falta** (jogo 11-05): o pedido de peça de obra não abre quando os baús cobrem o que a obra ainda vai pôr | 11-05 | ✅ feita (0.4.27) | `CraftsmanRequest` |
| 189 | **Madeira** (autor 11-05): dentro da zona de prioridade, o lenhador pega a árvore conhecida mais perto dele; quem está sem ofício vira lenhador quando a obra espera madeira, mesmo sem vaga aberta | 11-05 | ✅ feita (0.4.27) | `TreeChoice`, `HiringQuota` |
| 190 | **Cru na reserva** (jogo 11-05): com o cru nos baús e a reserva impedindo assar, o fundidor larga o pedido em vez de esperar na fornalha | 11-05 | ✅ feita (0.4.27) | `SmelterGathers` |
| 191 | **Pedido sem resultado espera** (autor 11-05): 3 fechamentos seguidos sem peça seguram o pedido de oficina ou fornalha por 1 min, dobrando a cada nova falta até 30 min; peça feita zera; o cru aumentar ou obra nova solta a espera | 11-05 | ✅ feita (0.4.28) | `TaskLoopGuard`, `TaskOutcome` |
| 192 | **Tora é do carpinteiro** (autor 11-05): sem peça a fazer, os outros ofícios fecham a tarefa em vez de converter tora em tábua | 11-05 | ✅ feita (0.4.28) | `CraftingWork` |
| 193 | **Mineiro alarga o nível** (autor 11-05): quem espera ramal cava em volta do salão, até 6 anéis e 2 alturas, sem cortar degrau nem o chão dele e sem encostar em fluido | 11-05 | ✅ feita (0.4.28) | `MineSideWork` |
| 194 | **Coleta no expediente** (autor 11-05): abate do pastor e item do chão só no expediente; emenda a Regra 48 | 11-05 | ✅ feita (0.4.28) | `ShepherdFlock`, `GroundPickup` |
| 195 | **Reunião do fim do dia** (autor 11-05): o expediente acaba em 10000 tiques; até 11000 os aldeões vão ao sino da vila ou ao centro, menos quem está encalhado, longe ou fundo na mina | 11-05 | ✅ feita (0.4.28) | `WorkClock`, `EveningGathering` |
| 196 | **Curral antes do poste** (autor 11-05): o pastor leva o animal solto ou amarrado ao curral com lugar; poste só em vila sem curral ou com todos lotados. Curral longe vai por pernas. Portão com rua na saída conta como acesso. Emendada pela Regra 255: com curral na vila, nunca amarra, e o amarrado vai primeiro. Durante a condução na guia, o pastor não usa portas como atalho até o curral. | 11-05, emenda 11-24 |
| 197 | **Folha no caminho se corta** (autor 11-05): todo aldeão da vila com destino, parado ao lado de folha natural, corta uma por passada. Folha posta à mão e de obra da colônia ficam. A folha do caminho em curso, em qualquer lugar: Regra 290. | 11-05 |
| 198 | **Lenhador no interior da vila** (autor 11-05): a árvore é escolhida por faixas de 32 blocos a partir do centro; dentro da faixa, a mais perto dele. | 11-05 |
| 199 | **Sem muda perto de estrutura** (autor 11-05): árvore a até 3 blocos de casa, obra ou peça da vila gerada não é replantada; rua da vila não conta como estrutura. | 11-05 |
| 200 | **A obra pedida limpa o próprio lote** (autor 11-05): árvore natural, folha e mato alto não recusam o lote. Lote sem árvore tem preferência, e nunca sai obra da colônia, peça da vila gerada nem o que foi posto à mão | 11-05 |
| 201 | **Revogada** (autor 11-06, ADR-047). A régua do lote é a do construtor (Regra 213) | 11-05 | ❌ revogada (ADR-047) | — |
| 202 | **Revogada** (autor 11-06, ADR-047). A obra pedida não usa a prova por seção | 11-05 | ❌ revogada (ADR-047) | — |
| 203 | **Revogada** (autor 11-06, ADR-047). A água entra pelo construtor | 11-05 | ❌ revogada (ADR-047) | — |
| 204 | **Revogada** (autor 11-06, ADR-047). A peça da obra é posta pelo construtor | 11-05 | ❌ revogada (ADR-047) | — |
| 205 | **Revogada** (autor 11-06, ADR-047). A obra pedida não reserva região e não falha | 11-05 | ❌ revogada (ADR-047) | — |
| 206 | **As pontas do grafo são os lados da vila** (autor 11-05, emendada 11-10): fica a ponta mais distante do centro em cada lado, norte, sul, leste e oeste (Regra 229), no máximo 4, e só ela é azul e cresce. As outras perdem o trecho morto até o encontro ou a entrada; o caminho a até 3 blocos da linha volta ao solo (Regra 186). Emenda a Regra 177. | 11-05 |
| 207 | **Toda porta térrea é entrada** (autor 11-05): o marcador branco fica no primeiro bloco em frente à porta, mesmo dentro da caixa ou sobre degrau (Regra 223); porta de dentro não conta e porta dupla conta uma vez. O ramal da Regra 177 cobre o que houver entre ele e a rua. Emenda a Regra 178. | 11-05 |
| 208 | **Plantação sem anel** (autor 11-06): o chão em volta da plantação não é pedido como caminho, e ela tem uma entrada só, a quina da Regra 184, com ramal até a rua. O caminho já colado nela sai do grafo quando a rede continua inteira sem ele e volta ao solo pelo pedreiro, a qualquer distância da linha; encontro, entrada, centro e o trecho que é a única ligação ficam. Emenda a Regra 183. | 11-06 |
| 209 | **Porta de quintal fechado** (autor 11-06): a caixa da peça pode incluir o quintal. Porta cuja saída para em barreira dentro da caixa, como cerca, portão ou rebolo, só é entrada se nenhuma outra porta da casa sair, e então onde o quintal abre para fora, ou no primeiro chão depois dela se ele for fechado (Regra 223); assoalho de tábua não é quintal. Emenda a Regra 207. | 11-06 |
| 210 | **Toda estrutura onde se entra tem entrada** (autor 11-06, 11-07): toda estrutura da vila gerada e do mod entra no grafo com o marcador branco de porta, sem porta nova no mundo, menos os enfeites da Regra 223. Porta, portão; sem eles, o lado com a maior parte da borda aberta na altura de quem anda, ou o lado do centro da vila se todos estão fechados. O portão da mina é lido do mundo e tem a entrada do lado de onde se chega, fora da folga da escada. Rua, ponta de rua, árvore, enfeite e peça que só põe bicho não são estrutura; plantação segue a Regra 184. Emenda a Regra 207. Emendada pela Regra 256: arco de pinheiro, lido pela boca da mina. | 11-06 |
| 211 | **Casa do mineiro na boca em uso** (autor 11-06): a casa do mineiro fica ao lado da boca da superfície da mina de hoje, e uma casa pronta basta (Regra 266). A cama vai para o mineiro pela Regra 74. Emenda a Regra 175. | 11-06 |
| 212 | **Sem tocha sozinha, vela não trava obra** (autor 11-06): nenhum aldeão põe tocha da colônia pelo chão da vila; a que já está lá fica. Vela e tocha soltas não recusam o lote e saem quando a obra abre, menos a tocha das almas (Regra 108) e a de dentro da caixa de uma estrutura. Emenda a Regra 127. O poste de luz da Regra 261 é obra, e não tocha solta. A Regra 353 permite ao mineiro pôr tochas soltas apenas dentro da mina. | 11-06 |
| 213 | **A obra MAE é a próxima do construtor** (autor 11-06, ADR-047): a obra pedida entra na fila do construtor, antes do reparo e da busca de lote, e é levantada por ele, bloco a bloco, com material dos baús. O lote passa pela régua do construtor: caixa da busca, trava da base e volume livre. O mundo vivo não a para. Ela não deixa blocos soltos: não é largada por distância nem por espera, volta para a fila se sumir sem terminar e procura outro lote perto se o dela não abrir. Só o jogador a encerra, com `/vc mae parar` ou a tocha das almas (Regra 108) | 11-06 |
| 214 | **Todo caminho é do grafo, em toda vila** (autor 11-06, ADR-048): quem quer caminho só pede a coluna, e quem calça é o aldeão. Toda entrada aparece no grafo na hora, branca, mesmo antes de ter caminho; o nó central é sempre da rede. O caminho traçado não é esquecido porque uma releitura deixou de pedi-lo: sai calçado, recusado ou depois de 60 releituras sem ser pedido. Sem saída a seco, a ligação cruza até o limite da ponte. Mina sem portão entra pela borda da folga da escada, do lado do centro | 11-06 |
| 215 | **O pedreiro ocioso ajuda no caminho e no chão** (autor 11-06): sem tarefa do ofício, ele calça a rede no rodízio com o construtor e nivela o chão da vila (Regras 156, 178 e 186). É a função secundária dele e exceção à regra temporária de uma profissão não fazer atividade de outra. Revogada na parte do chão pela Regra 330: só o Zelador calça e nivela. | 11-06 |
| 216 | **A rede é o grafo** (autor 11-06, ADR-048): quem pergunta por onde se anda, o que está perto da rua ou onde procurar lote ouve as linhas do grafo. O índice físico continua como memória de cada coluna de caminho: é o que a releitura lê, o que o chão não nivela e o que o pedreiro sustenta. Antes da primeira releitura, ele responde. | 11-06 |
| 217 | **A ceia alimenta com o trigo de qualquer baú** (autor 11-06): com fazendeiro na vila, a ceia assa o trigo guardado em qualquer baú da vila, até o que os adultos sem comida precisam, e deixa a reserva crua do rebanho. Sem isso a colheita ficava em baús alheios, a vila parecia feliz e só 3 a 5 adultos por dia ficavam dispostos a procriar. Candidata | 11-06 |
| 218 | **A vila continua construindo** (autor 11-06, muda a decisão de 10-12 de não repetir): com um de cada tipo de pé, cada 5 adultos dão direito a mais uma obra repetida, sempre o tipo que a vila tem menos. Roça e casa de ofício têm conta própria. O rodízio aceita até 6 camas além dos adultos (eram 4). Sem nada a levantar, o motivo é "a vila tem o que precisa por enquanto". Candidata | 11-06 |
| 219 | **Rotina à vista de quem está sem tarefa** (autor 11-06): no expediente, depois de um minuto sem tarefa, o aldeão vai à bancada, confere o baú, procura um vizinho e anda pela rua, uma coisa de cada vez, a até 32 blocos e dentro da caixa da vila. É aparência: esse tempo continua contando como ócio. Candidata | 11-06 |
| 220 | **Quem não tem ofício trabalha na vila** (autor 11-06, exceção à regra temporária de 11-02): além de carregar (O8) e recolher o material solto da obra (Regra 48), o adulto sem ofício calça a rede no rodízio com construtor e pedreiro, e tira a neve. Ele não vira profissão nenhuma. Revogada na parte do chão pela Regra 330: quem não tem ofício só carrega. Candidata | 11-06 |
| 221 | **A vila gasta o que produz** (autor 11-06): depois da ceia, cada adulto come 1 ponto de comida do que sobrou. A ferramenta que a colônia entrega dura 3 dias, e a renovada custa 2 tábuas e 3 pedras; sem material ela fica no último ponto e o trabalho segue. Sem tarefa, carpinteiro e pedreiro visitam cada construção uma vez por dia e gastam 4 tábuas ou pedras; com obra aberta ou menos de 36 no estoque, não gastam. Candidata | 11-06 |
| 222 | **O socorro do MAE** (autor 11-06, ADR-049): depois de 2 voltas inteiras sem lote para a próxima obra, e sem a rua abrir um, a vila procura sozinha um lote a até 24 blocos da borda da caixa, um lado por vez, e pede a obra na fila do construtor (Regra 213), com a porta virada para a vila. Só avisa no chat, sem esperar aprovação; cancela-se com `/vc mae parar` ou a tocha das almas. Lote que toca água é recusado, e roça fica de fora. Candidata | 11-06 |
| 223 | **Branco só onde se entra** (o nó passou para o primeiro chão fora da estrutura pela Regra 305; autor 11-07, desenho sobre o jogo da 0.4.42): o marcador fica colado na porta, e a saída da caixa é só o caminho até ele. Poste, poço e chafariz não têm entrada, e nada dentro de curral fechado tem. Se um caminho já leva da porta para fora da caixa, a linha segue por ele. O ramal que perdeu a entrada sai do grafo e do chão, a qualquer distância, até 32 colunas; trecho maior é rua e fica. Degrau e assoalho em frente à porta levam o branco, mas não viram caminho. A rua não forma quadrado de nós; encontros de ruas diferentes podem ficar lado a lado. Candidata **Emendada pela Regra 360:** a porta cujo quintal tem vão fica com a entrada na frente dela, e não no vão. | 11-07 |
| 224 | **Todo caminho conta e liga em reta** (autor 11-10, ADR-050): o grafo lê o caminho da caixa e o de até 32 blocos fora dela que encosta no de dentro. Acima de 6.000 colunas ficam as mais perto do centro, e o corte vai para o log. Toda parte solta liga antes em reta, com uma dobra só, ao ponto mais perto da linha, até 64 blocos; todas na mesma releitura. Candidata | 11-10 |
| 225 | **O trecho que ficou trava** (a trava passou a ser por aresta de rosa a rosa pela Regra 306; autor 11-10, ADR-050): coluna que passa 10 dias de jogo na linha sem sair fica fixa; a releitura não a move, e o resto do traçado se ajeita em volta. Some o caminho dela no mundo, ou ela sai da linha, e a conta recomeça. Candidata | 11-10 |
| 226 | **Socorro da vila inteira, em bairro** (autor 11-10, ADR-051): só a volta sem lote da casa conta para o socorro da Regra 222; a oficina sem lote passa a vez. A obra seguinte do socorro fica do mesmo lado da anterior e o mais perto dela, formando um bairro. `/vc mae obra` sem lote diz cada motivo e quantos lotes recusou. Emenda a Regra 222. Candidata | 11-10 |
| 227 | **Água interna sob a obra pedida** (autor 11-10, ADR-051): a obra do jogador aterra a água da zona interna da vila, ligada a no máximo 512 colunas e toda dentro da caixa; mar e rio aberto recusam o lote (`open_water`). A obra automática não aterra água. Candidata | 11-10 |
| 228 | **Ruína de save antigo sai** (autor 11-10, ADR-051): a obra MAE que uma versão anterior deixou e que não volta para a fila tem a pegada limpa; sai só o bloco igual ao da planta. Com chunk descarregado, espera. Candidata | 11-10 |
| 229 | **As pontas levam a vila para fora** (autor 11-10, ADR-052): uma ponta azul por lado da caixa, norte, sul, leste e oeste, a mais distante do centro naquele lado. Por dia de jogo, cada uma avança 1 bloco para fora pelo seu lado, e o construtor calça; até 128 blocos além da vila gerada. Ramal que termina numa entrada retirada não é ponta. Emenda as Regras 185 e 206. Candidata | 11-10 |
| 230 | **A zona alcança a ponta** (autor 11-10, ADR-052): a ponta calçada que sai 7 blocos ou mais da caixa da vila leva a caixa até ela. Candidata | 11-10 |
| 231 | **Caminho sob laje e ponta na extremidade** (autor 11-10, sobre o jogo da 0.4.47): o grafo lê o caminho coberto por laje, telhado ou degrau, a até 8 blocos abaixo do topo da coluna, quando restam 2 blocos livres em cima; com menos, ele vira solo (emenda a Regra 180). A ponta azul fica só na extremidade do grafo inteiro no lado dela, a até 8 blocos da coluna mais externa, e a que aponta para fora vem antes; ponta entre linhas, no meio da vila, sai com o trecho morto. Emenda a Regra 229. Candidata | 11-10 |
| 232 | **A obra manda no artesão** (autor 11-10, sobre a análise `docs/audit/2026-11-10-qualidade-das-profissoes.md`): com a obra aberta parada esperando material, nenhuma ordem de estoque de enfeite abre, e a que está em curso cede a bancada. O item de estoque que não se consegue fazer sai do rodízio por uma hora de jogo. O lenhador que anda até a árvore longe, chegando mais perto, não larga a tarefa por travamento. O diário grava o produto feito. Candidata | 11-10 |
| 233 | **A vaga segue a falta** (autor 11-10): com comida em falta, o fazendeiro vem primeiro na lista de contratação; com 1.024 pedregulhos ou mais guardados, o mineiro sobra e não ganha vaga nova. Candidata | 11-10 |
| 234 | **O trecho travado sai verde** (só aresta travada pela Regra 306 sai verde; autor 11-11): no sinalizador dos caminhos (`/vc mae mostrar ligar`), o passo da linha entre duas colunas já travadas pela Regra 225 é verde, coluna a coluna; o resto segue amarelo. Só desenho: o trecho travado continua na releitura. Candidata | 11-11 |
| 235 | **Pastor pelo rebanho** (autor 11-11, opção P1 de `docs/audit/2026-11-11-atividade-das-profissoes.md`): o pastor só ganha vaga nova com 16 animais da vila (ovelha, vaca, porco e galinha dentro da caixa) por pastor; sempre há vaga para 1. Quem já é pastor fica. Candidata | 11-11 |
| 236 | **Pedreira de superfície no deserto** (autor 11-11, opção M1): na vila de deserto, o mineiro sem ramal livre e sem nível a alargar tira areia e arenito da superfície, fora da caixa e a até 32 blocos dela. Só raspa a coluna que não fica abaixo das vizinhas, uma camada por vez, até 4 blocos abaixo do centro, longe da água, de caminho, da vila gerada e do que a colônia construiu. Exceção à Regra 53, só no deserto. Candidata | 11-11 |
| 237 | **Composteira pela roça** (autor 11-11, opção F2): o fazendeiro sem colheita, canteiro nem lavoura verde composta a semente acima de uma por canteiro conhecido da roça, e nunca menos de 8; o pó de osso na lavoura verde segue a Regra 310. Antes a reserva fixa de 32 não sobrava na roça pequena. Candidata | 11-11 |
| 238 | **Rebanho cresce com comida sobrando** (autor 11-11, opção P2): com 32 ou mais da comida da espécie nos baús, o pastor procria até 16 adultos de cada espécie, e não só até 8. Acima de 8 só serve a comida do fazendeiro; a ração que surge sozinha (Regra 117) não passa de 8. A meta vigente também é a reserva de abate nos currais (Regras 68 e 167). Sem curral, o pastor ainda pode alimentar o par de corte solto. Candidata | 11-11; emenda 11-23 |
| 239 | **Todo animal que procria com comida** (autor 11-11, opção P4): o pastor cria ovelha, vaca, porco, galinha, coelho, vaca-cogumelo, cabra, camelo, raposa, panda, tartaruga, abelha, sapo, farejador e tatu, com a comida que cada um aceita no jogo. Cavalo, burro, lhama, lobo e gato pedem doma, e os do Nether não vivem na vila. Só a criação de corte (as quatro de antes, coelho, vaca-cogumelo e cabra) vai ao curral; a reserva de abate das espécies com produtos cadastrados segue as Regras 68 e 167. No deserto, a fundação solta também 6 coelhos. Candidata | 11-11 |
| 240 | **Lã guardada vira peça de lã** (autor 11-11, opção P5): o pastor sem tarefa, com mais de 16 lãs nos baús, faz tapete (2 lãs dão 3) e tinge lã branca com o corante que a vila tiver; a cor de cada lote é sorteada entre as que dá para fazer, cada peça para em 16 e a lã nunca desce de 16. Sem corante, só a cor que o rebanho deu. Candidata | 11-11 |
| 241 | **Plantação grande do deserto** (autor 11-11): a plantação do mod tem 16x16, borda de tora como a roça da planície e 192 terras aradas com 4 buracos de água, todas a até 4 blocos da água e molhadas (`scripts/gen_large_farm.py`). No deserto, quando o fazendeiro não acha colheita, canteiro nem semente para compostar e passa mais de 70% do expediente sem trabalhar, ela entra como obra urgente, uma por vila. Ele semeia a lavoura que a vila tem menos, então planta um pouco de cada semente de lavoura que houver (trigo, beterraba, cenoura, batata, flor-tocha); melancia, abóbora e jarro ficam de fora até o fazendeiro saber colher fruto de caule. A borda e o miolo tomam o lugar da areia e da terra, como a base da roça da vila (0.4.54). Candidata | 11-11 |
| 242 | **Quem arruma o chão** (autor 11-11; a sobra da vila gerada fica, Regra 316): nenhum bloco de caminho muda sozinho. Pedreiro, carpinteiro e fundidor sem tarefa do ofício calçam a linha do grafo com o construtor, devolvem ao solo do bioma o caminho de dentro da caixa sem nenhuma marca do grafo e o caminho coberto (Regra 180), tapam buraco e nivelam o vão de até 8 blocos entre duas construções em rampa de uma base à outra, cortando ou aterrando até 4 por coluna; a rampa fica fora do anel de 2 blocos de cada construção, que segue a base dela (0.4.53). Emenda as Regras 178, 186 e 215. Revogada na parte de quem faz pela Regra 330: só o Zelador. Candidata | 11-11 |
| 243 | **Baú de qualquer lugar** (autor 11-11, opção T4 de `docs/audit/2026-11-11-jogo-0453.md`): todo aldeão guarda e tira de qualquer baú da colônia de onde estiver, sem andar até ele. O baú do trabalhador e o da boca da mina contam mesmo fora da caixa da vila; o baú livre segue sendo o de dentro da caixa (Regra 45). Baú em chunk descarregado fica de fora até o chunk carregar. Emenda a Regra 45. Candidata | 11-11 |
| 244 | **Fora da simulação não congela** (autor 11-11, opção T1c de `docs/audit/2026-11-11-jogo-0453.md`): o aldeão em chunk carregado que não simula entidades não pode andar, então o guarda de imobilidade não o conta e ele não vira encalhado; a fuga de quem já está preso tenta os outros jeitos quando ele volta à simulação. Candidata | 11-11 |
| 245 | **Cama longe vem para perto** (autor 11-11, opção T3b): na troca de camas do amanhecer (Regra 74), o aldeão de ofício sem trabalho medido cuja cama está a mais de 128 blocos do centro, na horizontal, conta o centro como trabalho e muda para a cama livre mais perto dele. Vale para quem estiver carregado no amanhecer. Emenda a Regra 74. Candidata | 11-11 |
| 246 | **Arrumar o chão é trabalho** (autor 11-11, opção O2a): quem nivela, tapa buraco ou devolve ao solo o caminho da vila (Regras 215 e 242) conta como trabalhando no `WorkTime` até a passada seguinte, um minuto depois; o `time_ledger` passa a ver esse trabalho. Candidata | 11-11 |
| 247 | **Construtor sem obra arruma o chão** (autor 11-11, opção O1b): o construtor sem obra aberta, uma vez por minuto no expediente, nivela e tapa o chão da vila como o pedreiro (Regras 215 e 242), começando pelo lote da obra aberta. Exceção do autor à regra temporária de uma profissão não fazer atividade de outra. Revogada pela Regra 330: o construtor sem obra não nivela. Candidata | 11-11 |
| 248 | **Um terço da madeira fica em tora** (autor 11-11, opção O2c): o carpinteiro converte em tábua até a madeira da vila, tora e tábua contadas na mesma moeda, ficar com um terço em tora, e não mais metade. A obra continua convertendo além da reserva o que pede (Emenda 1 da Regra 5). Emenda a Regra 5. Substituída pela Regra 340 (ADR-062) | 11-11 |
| 249 | **Fundição sem cru chama o pedreiro** (autor 11-11, opção O2b-1): a cada ciclo, a tarefa de fundir aberta sem o cru dela em nenhum baú pede o cru ao pedreiro, que o faz pela receita com o que há nos baús (arenito de quatro areias); antes o pedido só saía da mão do fundidor, que a trava do cru não deixava pegar a tarefa. Mantém a reserva de peças da vila do deserto (arenito liso) andando. Candidata | 11-11 |
| 250 | **A rua nasce no chão novo** (autor 11-11, opção A): na geração, a coluna que o solo da vila corta ou aterra leva junto a altura de geração (`WORLD_SURFACE_WG`, `OCEAN_FLOOR_WG`), que o chunk em geração não acompanha sozinho; a rua do Vanilla segue essa altura e antes nascia na altura de antes do corte, no ar ou enterrada (21% das colunas de caminho no jogo da 0.4.56). Vale para chunks gerados daqui em diante. Candidata | 11-11 |
| 251 | **Flor e muda não seguram a coluna** (autor 12-11, opção A): na geração, a varredura do topo do solo da vila passa por flor e muda, como já passava por folha e tronco; antes a flor virava o "topo", o corte recusava a coluna e ela ficava de pé, e a rua do Vanilla nascia sobre ela. Candidata | 12-11 |
| 252 | **Acessório é enfeite** (autor 12-11, opção A): peça `accessory` da vila gerada (`plains_accessory_1`) não recebe entrada nem nó no grafo, como poste, poço e chafariz (Regra 223). Candidata | 12-11 |
| 253 | **O curral leva terra no solo** (autor 12-11): o piso de grama da planta de curral sobre pedra do terreno não conta como chão já pronto (Regra 5-d, 10-03): o construtor troca a pedra natural por grama nas posições da planta, sem gastar recurso. No jogo da 0.4.57, o curral grande tinha 15 de pedra e 3 de terra comum de 169 células de piso. Em obras novas ou retomadas do curral grande, a moldagem se aplica ao terreno natural de qualquer bioma, inclusive quando a peça está adiada por alcance ou no fechamento da obra. Canteiros e água seguem a planta. Casa e outras plantas seguem a regra do chão já pronto. Candidata | 12-11 |
| 254 | **Patamar nas dobras da escada da mina** (autor 12-11, ADR-053): cada dobra do caracol ganha um patamar plano de 3 x 3 na altura do último degrau, com uma tocha da colônia (Regra 353) na parede de fora, presa em rocha que nenhum nível cava. Só nos níveis novos: o que já está sendo cavado termina sem patamar. O patamar é cavado no fim do ramal; o nível passa de 1.755 para 2.025 blocos. Emenda a Regra 119. Candidata | 12-11 |
| 255 | **Animal na corda vai para o curral** (autor 12-11, opções A e B): com curral na vila, o pastor nunca amarra animal em cerca ou poste; o animal espera a próxima tentativa, e o log diz por que o curral não serviu (cheio, portão sem chão livre dos dois lados, ou sem caminho). O animal já amarrado é recolhido antes do solto. No jogo da 0.4.57 o pastor amarrou 17 animais com o curral grande na vila, e 8 ficaram presos. Emenda a Regra 196. Candidata | 12-11 |
| 256 | **O arco da mina e a árvore com folha** (autor 12-11, opções 1 e 2): a boca da mina ganha um arco de tora descascada (pinheiro no arquivo; a madeira da vila pela Regra 262) — dois pilares e uma viga sobre o vão de 3 x 4, um degrau em cada ponta da viga com um lampião pendurado, e um baú no chão do lado de fora, à direita de quem entra (`mine_arch.nbt`). O arco surge sozinho, sem profissão nem material. O portão de pedra de 10-29 (`mine_entrance.nbt`) não é mais erguido, mas segue reconhecido e protegido onde está de pé. O grafo reconhece o arco pelas peças na boca da mina da colônia, e não só pelo topo. O lenhador só corta tronco com folha natural perto do alto: no jogo da 0.4.57 ele levou o topo do portão ("1 logs and 0 leaves") e o grafo perdeu a entrada. Emenda a Regra 210. Candidata | 12-11 |
| 257 | **Areia e argila sem reserva de cru** (autor 12-11, solução 3 da reanálise dos logs): areia, argila e bola de argila vão à fornalha inteiras, sem a metade guardada que segue valendo para os outros crus, menos o que a obra aberta ainda vai pôr. Nos jogos de 11-07 e 11-08 o fundidor largou 58 pedidos "held by the reserve". Substituída pela Regra 340 (ADR-062) | 12-11 |
| 258 | **O adiantamento lê todas as estruturas da vila** (autor 12-11, solução 2 da reanálise dos logs): as filas do carpinteiro, do pedreiro e do fundidor tiram peças das casas do jogo e também das estruturas da colônia — casas de ofício, armazém, casa do mineiro, curral grande e plantação grande. Cada peça segue no teto de 64. Nas vilas maduras cada peça das casas batia 64 e o artesão ficava 54–93% ocioso. Candidata | 12-11 |
| 259 | **Um aldeão de cada profissão na vila nova** (autor 12-11; as camas da casa também contam os adultos da vila desde a Regra 298): a fundação conta os adultos da vila e faz nascer, ao lado da BigHouseMOD, os que faltam para os oito ofícios (construtor, carpinteiro, fazendeiro, lenhador, pedreiro, mineiro, pastor, fundidor). Os sete moradores seguem com cama na casa; quem nasce a mais fica sem cama, que vem da obra. Só vila nova. Candidata | 12-11 |
| 260 | **Casa do mineiro na fundação** (autor 12-11): quando a BigHouseMOD acaba de ser posta, a fundação escolhe a boca da mina pela mesma regra do mineiro (na borda da caixa, Regra 53; longe da água), abre a mina, ergue o arco e põe a casa do mineiro (Regra 175) pronta no lote ao lado da boca, sem obra e sem material, registrada como construção terminada. Sem boca ou sem lote, nada é posto e a casa segue como obra. Só vila nova. Candidata | 12-11 |
| 261 | **Poste de luz nas ruas fixas** (autor 12-11, opção B): base de 1 bloco de pedra do bioma (arenito no deserto), duas cercas da madeira do bioma e a tocha da colônia no topo. É obra do construtor, com material dos baús, e só abre quando a busca de lote termina sem obra (nada a construir ou nenhum lote): a casa nunca atrasa pelo poste. Só depois de existir linha fixa do grafo (Regra 225), no bloco ao lado dela, na linha do solo, da coluna fixa mais perto do centro até a ponta; nenhuma estrutura a 2 blocos em volta (construção, obra, peça da vila gerada), céu aberto acima da base (folha bloqueia) e 30 blocos ou mais de outro poste: tocha da colônia de pé, poste do mod e poste da vila gerada. O poste é enfeite, sem entrada no grafo (Regras 223 e 252); quebrado, o reparo refaz. Emenda a Regra 212: o poste é obra, não tocha solta. Candidata | 12-11 |
| 262 | **Cada estrutura do mod na versão do bioma** (autor 12-11, troca automática): ao erguer uma estrutura do mod (arco da mina, curral pequeno e grande, plantação grande, celeiro, armazém e casa do mineiro sem arquivo do estilo, casas do mod), toda madeira do arquivo vira a madeira da vila na mesma forma (tora, tábua, laje, cerca, porteira, porta, alçapão) e o pedregulho ou o arenito vira a pedra da paleta das casas (arenito no deserto), também na mesma forma (bloco, laje, degrau, muro). O resto do arquivo fica igual. O bioma é o da vila, o mesmo que escolhe as casas; o arco usa o da vila em volta da boca. Um arquivo serve todos os biomas; onde há arquivo do estilo (`colony/<estilo>/`), ele vale como está. Estrutura já de pé não muda: a peça de outra madeira ou pedra faz o mesmo papel na conferência (arco reconhecido, peça de pé no reparo e na retomada, peça da colônia), e só a peça que falta sai na madeira da vila. Emenda a Regra 256. Candidata | 12-11 |
| 263 | **O fundidor funde onde está** (autor 13-11, jogo da 0.4.68): a fundição não exige que o fundidor esteja dentro de construção registrada da colônia; baú numa casa da vila Vanilla original funde como qualquer outro. Candidata | 13-11 |
| 264 | **O grafo nunca passa sobre a água** (autor 13-11, jogo da 0.4.68): nenhuma linha do grafo de ruas é traçada sobre a água, nem como ponte; sem volta a seco, a parte fica sem ligação. O trecho planejado que ficou sobre a água sai na releitura, e o calçador recusa coluna sobre a água. Revoga a Regra 174 e emenda a Regra 123. Candidata | 13-11 |
| 265 | **O grafo não atravessa estrutura** (autor 13-11, jogo da 0.4.68, opção "parede e casas Vanilla"): a linha não passa por coluna de construção da colônia, obra aberta ou casa da vila Vanilla (parede, piso, móvel e cerca até 2 blocos acima do chão). O trecho planejado que uma construção cobriu depois sai na releitura (feito na 0.4.70, junto da Regra 264). Sob laje e telhado continua valendo a Regra 231. Candidata | 13-11 |
| 266 | **Uma casa do mineiro basta** (autor 13-11, jogo da 0.4.68): com uma casa do mineiro pronta na vila, nenhuma outra é procurada, mesmo que a boca da mina mude ou haja mais mineiros. Emenda a Regra 211. Candidata | 13-11 |
| 267 | **Plantação grande em todo bioma** (autor 13-11, jogo da 0.4.68: fazendeiro da planície com 0% de trabalho): a plantação grande da Regra 241 entra como obra urgente em qualquer bioma, nas mesmas condições (fazendeiro sem colheita, canteiro nem semente para compostar, e mais de 70% do expediente sem trabalhar), uma por vila. Emenda a Regra 241. Candidata | 13-11 |
| 268 | **O bosque acha o chão em qualquer altura** (autor 13-11, jogo da 0.4.68: 0 mudas plantadas, lenhador 67% andando): a borda do bosque do lenhador (4 a 6 blocos fora da caixa) lê o chão pelo topo do terreno, qualquer que seja a altura, e não só de 4 acima a 8 abaixo do centro da vila. Água continua recusada. Candidata | 13-11 |
| 269 | **O prazo do pastor pela distância** (rumo a curral, sem prazo pela Regra 309; autor 13-11, jogo da 0.4.68: o curral teve no máximo 4 animais e o pastor largou o animal 5 vezes no caminho): a coleta dura 2.400 tiques mais 20 por bloco de caminho (do pastor ao animal e do animal ao curral ou ao poste), medido quando ela começa; se ainda assim acabar sem chegar, o animal que estava na corda fica amarrado na cerca mais perto, e só sem cerca ao alcance fica solto. Candidata | 13-11 |
| 270 | **Sem ofício fora das análises** (autor 13-11, ADR-055 item 7): o aldeão sem ofício do mod não entra em nenhuma análise de profissão — conta do expediente (`VC_TIME`), ócio, bloqueio, encalhe, Regra 51, selos e encalhados do `VC_STATE`, `time_ledger.py` e `action_report.py`. Continua calçando o caminho e tirando neve (Regras 219 e 220). Candidata | 13-11 |
| 271 | **A muda do bosque surge se faltar no estoque, também no deserto** (autor 13-11, ADR-055 item 10, emenda pela Regra 354): o bosque do lenhador (`VillageGrove`) planta em terra enraizada. Sem a muda da espécie escolhida nos baús, ela surge e entra no `VC_SUPPLY` como `GROVE_SAPLING`; a espécie de reserva no deserto é o carvalho. Candidata | 13-11 |
| 272 | **Corante das flores** (autor 13-11, ADR-055 item 11): no ócio do ofício, o pastor colhe uma flor pequena a até 24 blocos do centro da vila, de uma cor que falta nos baús, e a transforma em corante pela receita do jogo. A cor sem flor ao alcance surge; a que ele não colhe em 2 minutos, ou cuja flor some, também surge. O que surge entra no `VC_SUPPLY` como `FLOWER_DYE`. Candidata | 13-11 |
| 273 | **Um construtor por vila** (autor 13-11, ADR-055): a vila tem uma obra aberta por vez, então contrata no máximo um construtor; a vaga vai ao próximo ofício da fila. Vale também em mundo salvo com a política antiga, sem teto. Obras em paralelo ficam para depois da 1.0. Candidata | 13-11 |
| 274 | **A obra conta como trabalho do construtor** (autor 13-11, ADR-055 item 14): sem trabalho medido, o construtor conta a obra aberta da vila como o trabalho dele na escolha de cama (Regra 74). Assim quem mora embaixo e nunca alcançou a obra de cima também troca de cama com quem mora em cima e trabalha embaixo. Candidata | 13-11 |
| 275 | **Soleira de casa não é curral** (autor 13-11, jogo da 0.4.75): o que se alcança passando por uma porta de madeira é casa, não cercado, e não dispara a fuga de curral. Na fuga, "saiu" é pisar fora das colunas que ele alcançava de dentro; um bloco acima do mesmo chão (o pulo no lugar, o degrau) continua dentro. O pastor ficou 1 hora pulando o murete da soleira de uma casa de taiga, com a copa de um pinheiro à frente. Candidata | 13-11 |
| 276 | **Alçapão em pé se pula e se evita** (autor 13-11, jogo da 0.4.79): o alçapão aberto prende como cerca baixa; quem está cercado por eles sai por cima, e o caminho da colônia não entra no nó com alçapão em pé (o jogo dá custo 0 e nunca pula alçapão). Vale para todo aldeão da colônia, com ou sem ofício do mod. O alçapão fechado, deitado, continua andável. Candidata | 13-11 |
| 277 | **O lenhador encosta na árvore** (autor 13-11, jogo da 0.4.79; revoga o corte de longe de 2026-09-12): ele só derruba a árvore encostado no tronco, com um tronco dela numa das oito colunas em volta dos pés. Encostado, derruba o tronco inteiro de uma vez, como antes; a copa continua sem colher. Candidata | 13-11 |
| 278 | **Água só sem caminho seco** (autor 13-11, jogo da 0.4.75; muda a decisão de 2026-11-01): fora da mina, o nó de água custa 256 para o aldeão da colônia, e não mais 8. A busca do jogo esgota o chão seco antes de entrar na água, e só atravessa quando não acha rota seca ao alcance dela. Um pedreiro morreu afogado atravessando um lago. O mineiro debaixo da terra segue sem água nenhuma (`MinerCaution`). Candidata | 13-11 |
| 279 | **Solto é quem saiu do lugar** (autor 14-11, jogo da 0.4.75): o encalhado por congelar duas vezes no mesmo ponto só é solto depois de sair dali; parado no mesmo bloco, a fuga segue para a escada e o teleporte. O construtor foi dado como "solto depois de 0 passos" em chão aberto e ficou mais 18 minutos parado. Candidata | 14-11 |
| 280 | **Árvore no caminho não trava o calçamento** (autor 14-11, jogo da 0.4.75): a árvore (tronco ou folha natural) acima da coluna do caminho sai inteira, de onde o calçador estiver, e a coluna não sai do traçado por isso. O ramal até a mina da vila de taiga parou na mata. Candidata | 14-11 |
| 281 | **Tronco posto sai no log** (autor 13-11, jogo da 0.4.79): todo tronco que o mod põe no mundo sai na linha `VC_LOG_PLACED`, com a posição, o bloco e quem pôs (obra, fechamento de obra, arco da mina, árvore da vila, casa do mineiro, casa grande da fundação). É instrumentação, para achar a origem dos troncos que o autor viu surgir. Candidata | 14-11 |
| 282 | **Só a rede reserva chão contra lote** (autor 14-11, jogo da 0.4.79): com a rede publicada pelo grafo, só a coluna dela impede lote; trilha e caminho fora da rede não seguram chão, e a casa pode nascer em cima deles. Na vila de taiga eram 710 colunas de calçamento fora da rede contra 267 da rede, e nenhum lote cabia (`lots_ok=0`). Sem rede publicada, vale o índice de calçamento, como antes. Candidata | 14-11 |
| 283 | **O pastor recolhe só dentro da caixa da vila** (autor 14-11, opção B da varredura dos GameTests instáveis): o animal solto ou amarrado só é recolhido se estiver na caixa da vila (com 8 blocos de folga na altura); a folga de 10 blocos em volta da caixa deixou de valer para o pastor. A vila sem caixa medida usa 48 blocos em volta do centro, como antes. No CI, o pastor de um teste levava o porco da arena vizinha. Candidata | 14-11 |
| 284 | **O animal atravessa o portão amarrado** (autor 14-11, VF-010, opção "prender ao portão"): enquanto o pastor leva o animal pelo portão do curral, para dentro ou para fora, o animal fica preso a 2 blocos do lugar de destino, com o mesmo laço que a corda do jogo usa (`setPositionTarget`); o passeio e o pânico dele só escolhem destino ali. A amarra solta quando ele entra, sai ou o pastor desiste. Sem ela, a vaca seguia o próprio passeio para longe do portão. Candidata | 14-11 |
| 285 | **Aldeão preso na água sai** (autor 14-11, jogo da 0.4.84: vários ofícios presos na água): o aldeão da colônia que passa 10 s na água a céu aberto vai para a margem seca mais perto (até 8 blocos); se em mais 10 s continua na água, cada pulo que deixa os pés fora dela põe um bloco de gelo embaixo (até 6 por resgate), para ele pousar e subir. O gelo fica, e sai na linha `VC_WATER_ICE`. A água da mina continua com o mineiro (Regra 278). Candidata | 14-11 |
| 286 | **O mineiro novo dorme junto da mina** (autor 14-11, jogo da 0.4.84: a cama ao lado da mina não ficou com o mineiro, que morava a 99 blocos e encalhou no caminho): sem trabalho medido, a boca da mina vale como o trabalho do mineiro na troca de cama (como a obra para o construtor, Regra 274), e as camas são reavaliadas assim que a casa do mineiro fica de pé, sem esperar o amanhecer da Regra 74. Candidata | 14-11 |
| 287 | **O fazendeiro entra na plantação de borda de tora** (autor 15-11, jogo da 0.4.85: o fazendeiro com 1% de trabalho e a plantação grande sem cuidar): como chão do caminho do aldeão, só a tora em pé (tronco de árvore) fica fora; a tora deitada da borda, de vigas e de pisos é andável. No canteiro vazio, a visão até 4,5 blocos (escolha de 10-28) mira o lugar da planta, um bloco acima da terra, e não o meio da terra. Candidata | 15-11 |
| 288 | **Nenhuma estrutura da vila nasce sobre água** (autor 15-11, jogo da 0.4.86: casas e lampião voando sobre o lago; escolhas B e C; muda a Regra 152 só na água): na geração, toda coluna com água dentro da vila (cada peça + 4, Regra 347) vira chão até a superfície da água, com o topo e o subsolo secos mais comuns do próprio chunk (grama e terra se o chunk não tiver chão seco); a peça fixa (casa, lampião, enfeite) sobre água ganha base até o piso dela. A água fora da vila fica, como antes. Só em chunks gerados depois (mundo novo). Candidata | 15-11 |
| 289 | **A plantação grande trabalha** (autor 15-11, jogo da 0.4.86: 167 canteiros arados e 5 plantados, fazendeiro em 0% sem semente em baú nenhum; G2 da ADR-056): a obra da plantação grande fecha com todo canteiro semeado, cada um com a lavoura que a vila tem menos (Regra 325); sem semente em baú nenhum e com canteiro vazio na roça, 16 sementes da lavoura que a vila tem menos surgem no baú do fazendeiro dono (`SEED_FOR_THE_FARM`, no máximo uma vez por minuto); o fazendeiro ara a terra comum entre os canteiros da roça antes de semear; a plantação grande tem 2 donos, que a varrem de cantos opostos, e o terceiro fazendeiro não trabalha nela. Sem semente, o log diz `no seed in any chest`. Candidata | 15-11 |
| 290 | **Tronco inteiro e folha no caminho** (autor 15-11, G7 da ADR-056; jogo da 0.4.85: "sobrou um bloco de tora, a mais baixa"): quem tira árvore por qualquer motivo do mod (caminho, lote, obra) tira o tronco inteiro, também abaixo do piso, até o chão; e o caminho do aldeão da colônia passa por folha natural (custo 8 por nó), que ele quebra nos três próximos nós do caminho, a até 3 blocos, em qualquer lugar. Folha posta à mão ou de obra continua parede. O tronco sem copa que já existe fica (escolha A). Candidata | 15-11 |
| 291 | **O grafo pisa na tábua de rua e na frente de toda porta** (autor 15-11, G1 e G5 da ADR-056; jogo da 0.4.86: nós na estrada de tábua e casa com saída nela fora do grafo): a tábua que é rua (a da peça de rua da vila gerada ou a que uma colônia assentou) é chão e célula de rua do grafo, e não é recalçada; o piso de tábua de casa não é rua. A frente de cada porta e portão tem chão para o grafo na altura do piso, em qualquer material sólido. A quina de entrada da plantação é lida na altura do canteiro, e não no topo da coluna. Em mundo novo, a rua sobre a água já nasce de terra (Regra 288). Candidata | 15-11 |
| 292 | **Sem torre de minério e sem ar protegido no alisamento** (autor 15-11, G3 da ADR-056, escolhas A e T-B; jogos da 0.4.84 a 0.4.86: muros, degrau de 2 e torres de terra e pedra): o minério dentro do chão é chão para o solo da vila — a coluna com minério é cortada como as vizinhas na geração (Regra 152) e pelo pedreiro, e não fica de torre (a torre de -337,-176 tinha `copper_ore`). No alisamento, o ar e a planta substituível sobre chão natural não são protegidos, nem dentro da caixa de peça da vila; o bloco que existe continua protegido, e a casa da vila segue fora pela coluna. Candidata | 15-11 |
| 293 | **O pátio da boca da mina** (autor 15-11, G4 da ADR-056; o nó de entrada passou para sob o arco pela Regra 302; jogos da 0.4.85 e 0.4.86): com o arco de pé, a boca ganha uma vez um disco de pedra de raio 6 na base do arco, com centro no meio do vão — o chão e as árvores acima do disco saem, o vão raso abaixo é aterrado e nada fica acima do arco além das peças dele; o buraco da escada fica aberto, e o que a Regra 3 protege fica. O baú que nasce com o arco fica na base dele, sobre o disco. O pátio é chão e célula do grafo, a folga da boca não vale sobre ele, e o nó de entrada da mina é a coluna logo à frente do arco. Candidata | 15-11 |
| 294 | **Os ociosos tiram a sobra da vila** (autor 15-11, G6 da ADR-056; jogo da 0.4.85: bloco solto e tora sem origem): uma janela da caixa da vila é varrida por passada da rotina dos ociosos; o bloco solto (terra, grama, pedra, areia ou cascalho sem vizinho nos lados nem em cima) e o toco (1 a 3 toras naturais em pé sobre chão natural, sem folha a até 3 blocos e sem construção encostada) entram na fila, e o ocioso de qualquer ofício vai, quebra e guarda o que cair no baú mais perto (o que não couber fica no chão). Peça da vila, obra da colônia, bloco do jogador e tora descascada ficam. Linha `VC_STRAY`. Candidata | 15-11 |
| 295 | **A ligação do grafo não some na montanha** (autor 15-11, jogo da 0.4.88, opção 3). O grafo oscilava entre 20 e 35 nós, com a rua do centro ligada só na sua vez do rodízio (corrigido pela Regra 300). A coluna que o Zelador recusou fica bloqueada para a busca até mudar o piso, o apoio ou a passagem próxima. A releitura volta a verificar o terreno, respeitando água e obstáculos (Regras 177 e 264). Dentro da caixa da colônia, a ligação que corta o morro pode calçar a pedra com cascalho. A maior parte solta tenta a busca cara primeiro, fora do rodízio. O `VC_ROAD_GRAPH` mostra quantas colunas foram recusadas (`refused=`). Candidata | 15-11 |
| 296 | **As estruturas da vila nascem no solo suavizado** (autor 15-11, jogo da 0.4.88 em montanha, opção A: casas no alto de pilares de terra; muda a Regra 152 só no piso das peças): na geração, o terreno da vila é calculado primeiro como se as peças não existissem; cada peça rígida (casa, lampião, enfeite) ganha como piso a mediana desse terreno sob ela, dentro da faixa que as peças maiores já assentadas deixam (o piso delas mais a distância entre as duas), e desce ou sobe até ele antes de ser posta; a peça dentro de outra anda junto com ela. O terreno é recalculado com as peças nas alturas novas. O `VC_GROUND` mostra quantas peças andaram (`moved`) e o maior deslocamento (`most`). Só em chunks gerados depois (mundo novo). Candidata | 15-11 |
| 297 | **O chão em volta da obra nova é suavizado como o da vila** (autor 15-11, jogo da 0.4.88 em montanha, opção C: parede de 4 colada no curral e de até 5 na plantação; muda o anel e a rampa da Regra 131): ao abrir a obra, e quando o pedreiro ocioso alisa em volta de uma casa (Regra 149), o chão numa janela de 12 blocos em volta da pegada entra na mesma conta da geração (Regra 152) — a pegada na altura da rua, o caminho calçado e a borda da janela no chão natural ficam; água fica; outra construção, árvore, peça da vila, bloco do jogador e morro acima do alcance ficam fora — e o resto vira encosta de degraus de no máximo 1. A obra manda: a borda fica a no máximo 1 bloco por passo do piso, e o caminho e a água que não cabem nesse degrau saem da conta. Só se corta chão natural e só se aterra o vazio (Regra 111); a grama volta ao topo. O `VC_SITE_EDGE` mostra o maior degrau que ficou na janela. Candidata. **Em volta da casa pronta, substituída pela Regra 357 (ADR-063);** vale na abertura da obra. | 15-11 |
| 298 | **A vila nova nasce enxuta** (autor 15-11, jogo da 0.4.88, opção C corrigida: 9 aldeões da vila e mais 7 da fundação deram 16 adultos e 3 carpinteiros, pedreiros, mineiros e fazendeiros): na fundação, os adultos da vila contam primeiro, e só nasce o que falta para um adulto por ofício (8), nas camas da BigHouseMOD primeiro — com 9 na vila, não nasce ninguém, e a cama que sobra vai a um titular da vila. Depois, o adulto que sobra com todas as profissões na cota fica sem ofício: a Regra 134 sai; a cota por população segue, e a demanda da obra (Regra 38) ainda abre uma vaga acima da cota. Sem ofício, ele calça e tira neve (Regra 220) e pega o machado quando a obra espera madeira (Regra 189). Candidata | 15-11 |
| 299 | **Entrega do rebanho**. O abate preserva animais na guia ou em coleta. Na entrega, abre a porteira, pula a cerca, alinha-se em frente à abertura pelo lado de dentro e anda em direção ao centro. O animal atravessa a porteira na guia. No curral grande ou médio, os braços da cerca se retraem para a passagem de animais largos. Quando o animal está dentro e a passagem está livre, a porteira fecha e a cerca volta a conectar. Só então o pastor solta a guia e sai pulando a cerca. | 22-11, emenda 11-24 | 🧪 candidata | `ShepherdDelivery`, `PenGateClearance`, `PenTetherGameTest` |
| 300 | **A porta e as partes soltas entram no grafo** (autor 16-11, jogo da 0.4.89, opção C com o rodízio: `door@87,73,89` solta em 21 leituras e 11 partes soltas; corrige a Regra 295): a porta sozinha se junta antes, em reta, ao caminho mais perto, mesmo que ele seja outra parte solta, e liga com ele; e a busca cara da maior parte solta não conta no limite de cada releitura, então as outras seguem no rodízio — antes, a maior parte que não ligava ficava com a única busca e nenhuma outra ligava. Candidata | 16-11 |
| 301 | **A argila aparece na hora pedida** (só para obra e com teto de 64 guardadas pela Regra 308; autor 16-11, jogo da 0.4.89: o fundidor parou 30 vezes sem argila, e ela só surgia depois de duas faltas e quatro buscas vazias): quando o fundidor pede argila ou bola de argila e nenhum baú da vila tem, 16 aparecem no baú dele na hora, antes da busca, e a fundição segue. Cada vez fica uma linha `VC_SUPPLY` (`CLAY_ON_REQUEST`). Candidata | 16-11 |
| 302 | **O nó da mina fica sob o arco** (autor 16-11, jogo da 0.4.89, opção A; muda o nó de entrada da Regra 293): o chão sob o arco, no meio do vão, é um bloco de caminho na altura do pátio, e ali fica o nó de entrada da mina no grafo — antes ficava a até 4 blocos à frente do arco. A mina já aberta ganha o bloco de caminho na passagem seguinte. Candidata | 16-11 |
| 303 | **A frente da porta nasce no piso dela** (a entrada passou para a primeira coluna livre e ganhou o patamar pela Regra 305; autor 16-11, jogo da 0.4.89, opção A: "não pode existir 2 blocos à frente de nenhuma porta"): na geração da vila, as portas de cada peça são lidas do molde dela, na posição e no giro; a coluna logo à frente de cada porta, fora das peças, fica no piso da porta (o chão acima é cortado e o vão abaixo, aterrado) e ganha um bloco de caminho no topo, e o terreno em volta se ajeita a ela em degraus de 1. O `VC_GROUND` mostra quantas frentes foram fixadas (`doors`). Só em chunks gerados depois (mundo novo). Candidata | 16-11 |
| 304 | **Casa da vila não fica sem solo** (autor 16-11, jogo da 0.4.89, opção A+B: casa suspensa sobre degraus de terra): na geração, a coluna sob cada peça fixa (casa, lampião, enfeite) é aterrada até o piso também em chão seco, e não só sobre água (Regra 288); no mundo já gerado, o pedreiro ocioso pega uma peça da vila por vez e preenche com o chão do bioma o vão logo abaixo da camada mais baixa dela, até o chão firme (no máximo 8 blocos; mais fundo é buraco e fica), 64 blocos por passada. O aterro é `FOUNDATION_GROUND` no `VC_SUPPLY`. Candidata | 16-11 |
| 305 | **A entrada da casa e o patamar em volta ficam no piso** (autor 17-11, jogo da 0.4.90, opção A1 e pedido do autor: degraus de terra colados na porta e `doors:0` no `VC_GROUND`; muda as Regras 223 e 303): na geração, a primeira coluna à frente de cada porta sem nenhum bloco da estrutura do piso para cima — mesmo dentro da caixa do molde — fica no piso da porta (um abaixo depois do degrau do molde e só com o solo no topo, pela Regra 313), com nada acima; a casa ganha um patamar de 2 colunas em volta da caixa, cortado ou aterrado até o piso (na disputa entre duas casas, o piso mais alto). No grafo, o nó de entrada é o primeiro chão à frente da porta fora dos blocos da estrutura (degrau, laje e assoalho não contam), com passagem livre acima. Patamar e entrada só em vila gerada depois; o nó vale também no mundo atual. Candidata | 17-11 |
| 306 | **Só a aresta inteira de rosa a rosa fica fixa** (autor 17-11, jogo da 0.4.90, opção B: `fixed=156` colunas, com pedaços de linha e linhas até nó azul travados; muda a Regra 225): a trava de 10 dias vale para a aresta inteira entre dois nós rosa (junção, nó de anel ou centro), só quando toda coluna dela está na linha há 10 dias; a aresta que chega a nó azul (ponta) ou branco (entrada) nunca trava, para o grafo sempre poder crescer a vila, e nenhum pedaço de aresta — nem um lado de curva em L, que não tem nó — trava sozinho. As pontas de cada lado (Regra 229) seguem livres rumo à borda. Caminho que some do mundo recomeça a conta, travado ou não. Candidata | 17-11 |
| 307 | **Telhado não é chão do grafo** (autor 17-11, jogo da 0.4.90, opção A: cinco das seis portas soltas tinham o nó lido no beiral do telhado ou na casa, 4 a 6 blocos acima do caminho): ao ler o chão de uma coluna para o grafo, o bloco que é teto de uma passagem — 2 blocos de ar logo abaixo e um chão sólido mais abaixo — não conta, e a leitura segue descendo até o chão apoiado; o degrau e o assoalho apoiados continuam valendo. Candidata | 17-11 |
| 308 | **A fundição para na quantidade pedida, e a argila só surge para a obra** (autor 17-11, jogo da 0.4.90, opções A, B e C: uma tarefa fez 1.000 terracotas com argila surgida, e os baús ficaram com 3.364 terracotas e 1.944 tijolos; muda a Regra 301): a tarefa do fundidor se conclui quando sai a quantidade pedida do item dela (o que sai para outras obras no meio não conta) — antes ela só parava quando o cru acabava; a argila que aparece na hora (Regra 301) só aparece para pedido de obra, e só enquanto a argila guardada nos baús (bloco e bola) está abaixo de 64. Candidata | 17-11 |
| 309 | **O pastor leva o animal até o curral, seja qual for a distância** (autor 17-11, jogo da 0.4.90, opção C do autor: o curral grande ficou vazio, com coletas largadas depois de até 6.024 tiques; muda as Regras 269 e 299): rumo a um curral, a coleta não tem prazo e segue fora do expediente; a corda que se solta faz o pastor voltar para buscar o animal, e o animal que não entrou andando volta para a corda e tenta de novo — ele só é solto dentro do curral. A coleta para poste e a separação de currais mistos seguem com o prazo da Regra 269. Emendada pela Regra 328: na ida até o animal, o pastor desiste depois de 30 segundos sem chegar mais perto, e rumo ao curral depois de 3 entradas que falharam. Candidata | 17-11 |
| 310 | **O fazendeiro põe pó de osso em cada pé, uma volta por vez** (autor 17-11, jogo da 0.4.90, opção C do autor: fazendeiro parado com nada maduro e nenhum canteiro vazio): sem colheita nem canteiro, ele põe uma aplicação em cada pé verde da roça dele e da roça conhecida da vila, o mais perto primeiro, e nenhum pé recebe a segunda antes de todos receberem a primeira; fechada a volta, colhe e replanta o que cresceu e começa outra; a cada dia a volta recomeça. Uma aplicação por segundo. O pó sai da composteira dele cheia, depois dos baús da vila, que guardam 4 (acima disso ele pega, Regra 349), e só sem nenhum dos dois ele surge, de 16 em 16, com uma linha `VC_SUPPLY` (`BONE_MEAL_FOR_THE_FARM`). Candidata | 17-11 |
| 311 | **O pedreiro mói a areia antes de a obra pedir** (autor 17-11, jogo da 0.4.90, opção B: 525 peças deixadas de lado, e a areia surgiu 127 vezes como peça que faltava enquanto o britador só moía 8 depois da falta): a cada ciclo, a areia que a obra aberta ainda vai gastar (a peça de areia, mais uma por vidro ou vidro tingido e 6 por 16 vidraças, menos o vidro guardado) é comparada com a areia nos baús; faltando, o pedreiro recebe o pedido de moer a diferença, entre 8 e 64, sem esperar a falta. Muda a Regra 100 (o britador só vinha depois da falta). Candidata | 17-11 |
| 312 | **O mineiro preso sobe rumo à borda da vila** (autor 17-11, jogo da 0.4.90: o mineiro ficou preso no mesmo ponto, 4 blocos abaixo do caminho, e foi levado para a cama 14 vezes em 1 h 30, voltando a encalhar; muda a ida para a cama do ADR-036 item 15 e o "sem pilar" de 10-21, só para o mineiro): depois de 5 tentativas de se soltar no mesmo lugar, o mineiro não vai para a cama; cava uma escada que se afasta do centro, mirando a borda mais perto da caixa da vila, para estragar o menos possível do terreno. Nessa subida ele cava também a casca da vila (só terreno natural, e o que a proteção deixa) e põe bloco onde falta piso: no degrau à frente, ou debaixo dos pés quando só dá para subir na vertical; sem subida possível, anda para o lado rumo à borda. O bloco sai do que ele cavou, e sem isso do baú dele. Preso por bloco protegido e sem bloco para pôr, vale o lugar seguro de sempre. Candidata | 17-11 |
| 313 | **Depois do degrau da porta, a entrada fica no chão** (autor 17-11, jogo da 0.4.91, opção 1A: um bloco de caminho sozinho, um acima do chão, na frente da porta de todas as casas; muda a Regra 305): na geração, quando a porta da casa tem degrau no piso dela (escada ou laje, inclusive a que nasce de um encaixe do molde), a entrada fica um abaixo do piso, no nível do chão, e o patamar de 2 em volta acompanha; sem degrau, os dois ficam no piso. O topo da entrada é o solo do bioma, e o caminho é o que o grafo calça. Só em vila gerada depois. Candidata | 17-11 |
| 314 | **A casa do mod nasce com caminho na porta** (autor 17-11, jogo da 0.4.91, opção 2A: a porta da BigHouseMOD tinha grama dos dois lados): depois de a BigHouseMOD ou a casa do mineiro serem postas inteiras, a coluna de cada lado da porta cujo topo, no piso dela, é terra ou grama com espaço livre acima vira bloco de caminho, rente ao chão; piso de tábua da casa e chão mais baixo que o piso ficam como estão. Candidata | 17-11 |
| 315 | **O fazendeiro semeia a terra comum até o fim, e o alvo recusado fica de lado** (autor 18-11, opções A e C, simulação de 3 dias da 0.4.92: o fazendeiro 55% travado na planície e 70% na taiga): a conferência do alvo de semear aceita o canteiro vazio e também a terra comum da roça que a Regra 289 manda arar antes; antes, a roça oferecia a terra comum e a conferência a recusava no mesmo tique, e o fazendeiro pegava e largava o mesmo bloco sem fim. O alvo que a conferência recusa fica de lado por 30 segundos para aquele fazendeiro, e a terceira recusa seguida do mesmo bloco sai no log. Candidata | 18-11 |
| 316 | **A rua da vila gerada não é sobra** (autor 18-11, estudo do grafo §3.4, corte do laço: a passada do pedreiro devolvia ao solo todo caminho sem marca do grafo, e a rua de 3 da vila gerada virava rua de 1, contra a ADR-043 item 6 e a Regra 3; muda as Regras 186 e 242): a sobra que é bloco de peça da vila gerada, rua ou casa, fica; só volta ao solo a sobra que a vila não gerou. O caminho posto à mão pelo jogador não tem marca no mundo e ainda pode sair. Candidata | 18-11 |
| 317 | **O log conta as mudanças do grafo no dia** (autor 18-11, estudo do grafo §8 e §9 passo 2): a linha `VC_ROAD_GRAPH` sai só quando o grafo muda e traz `changes=`, quantas vezes ele mudou naquele dia de jogo, por colônia. É a medida do laço: numa vila parada, o grafo estável quase não muda. Candidata | 18-11 |
| 318 | **Três modos do grafo, um ligado por vez** (autor 18-11, ADR-057): o grafo de ruas é montado pelo modo ligado no mundo: `atual` (o de sempre, padrão), `regioes` (Regra 319) ou `vizinhanca`. `/vc grafo modo` mostra o modo e `/vc grafo modo <modo>` liga outro (operador); só um fica ligado, e trocar refaz o grafo das colônias na releitura seguinte. A aresta sai no overlay com a cor do modo: amarelo, laranja ou roxo; o trecho travado segue verde. A trava de dias (Regras 225 e 306) vale só no modo `atual`. `VC_ROAD_GRAPH` traz `mode=` e `dirty=`. Candidata | 18-11 |
| 319 | **Modo `regioes`: o grafo refeito só onde mudou** (autor 18-11, ADR-057, modo 2; emendada no mesmo dia, opções A, B e D, depois da simulação de 3 dias com 32 a 37 mudanças por dia): a caixa da vila é dividida em quadrados de 16 × 16 com impressão digital do que vem de fora do grafo (caminho, planejado, entradas e altura do chão nessas colunas; o grafo não entra, para não se sujar sozinho). O quadrado só é refeito quando a impressão fica diferente da última aceita em duas releituras seguidas, ou na releitura depois de um bloco que importa ao grafo mudar nele (caminho, porta, ou bloco que passou de sólido a vazio ou o contrário; planta que cresce não conta). O quadrado limpo sai exatamente igual ao grafo anterior. Sem trava de dias. Nos modos 2 e 3. Candidata | 18-11 |
| 320 | **Modo `vizinhanca`: o grafo nasce das entradas, liga todas e cresce** (autor 18-11, ADR-057, modo 3; emendada no mesmo dia: "fazer o básico de todos os grafos"): os nós são o centro, cada entrada lida e, em cada lado (leste, oeste, sul, norte), o caminho mais distante do centro. Dois nós ligam se nenhum terceiro está mais perto dos dois do que eles estão um do outro (vizinhança relativa, até 96 blocos). Cada ligação é traçada por A* sobre o chão: plano 1, degrau de 1 bloco +2, caminho que já existe ×0,3, curva +0,5; água, construção e degrau maior que 1 não passam. Toda parte que não chega ao centro liga pelo par mais próximo, tentando até 3, sem o limite de 96. A ligação fica guardada e só é refeita quando um quadrado sujo da Regra 319 a cruza, até 16 novas por releitura (as que ligam parte solta não entram nessa conta). Um bloco além do caminho mais distante de cada lado vira a ponta azul: anda no máximo 1 bloco por dia e não passa de 128 blocos além da caixa da colônia; a caixa a alcança pela Regra 230. A entrada sem ligação sai em `loose=` com `no-route`. O anel da plantação não entra. Candidata | 18-11 |
| 321 | **A porta do jogador é entrada do grafo** (autor 18-11, para todos os modos do grafo; cumpre a Regra 207 para o jogador): dentro da caixa da vila, toda porta térrea que não é de construção registrada nem de peça da vila gerada ganha a entrada no primeiro chão em frente a ela, primeiro do lado de fora, com 2 blocos livres em cima, a até 3 blocos e a no máximo 1 bloco do piso da porta. Só as seções de chunk com porta são lidas. Candidata | 18-11 |
| 322 | **Só se calça a aresta estável** (autor 18-11, para todos os modos do grafo, junto da ideia de uma estrada e o resto terreno natural): os aldeões só põem caminho nas colunas de uma aresta que ficou igual em 3 releituras seguidas (com os nós das pontas); a aresta que muda recomeça a conta. Até lá o grafo só desenha. Vale igual nos três modos: no modo `atual`, a trava de 10 dias (Regras 225 e 306) segue só como desenho verde, porque a aresta até a porta nunca trava por ela. A sobra sem grafo nem estrutura segue voltando ao solo (Regras 242 e 316). Candidata | 18-11 |
| 323 | **O terreno da vila inteira arrumado pelos aldeões** (autor 18-11, escolha "a vila inteira": "todo terreno sendo arrumado pelos aldeões para não ter buracos isolados, ou blocos únicos isolados ... diferença máxima de um bloco se possível"): a caixa da colônia vira uma fila de quadrados de 16×16. Cada passada lê 8 quadrados e trabalha no de maior prioridade: primeiro o buraco e o bloco isolados (a coluna mais baixa ou mais alta que os quatro vizinhos de chão, que o alisamento de degrau 1 deixava), que sobem ao vizinho mais baixo ou descem ao mais alto; depois o degrau maior que 1 que toca caminho (aresta calçada e frente de entrada); depois o degrau maior que 1 no resto, pelo alisamento da janela de 24 (Regra 215). Tira ou põe solo, até 256 colunas por dia por colônia. Fazem o pedreiro, o carpinteiro, o fundidor e o construtor ociosos (Regras 215, 242 e 247) e quem não tem ofício quando não há o que carregar. Emendada pela Regra 330: só o Zelador faz. Construção, peça da vila, obra, água, roça e a boca da mina ficam. Candidata. **Substituída pela Regra 357 (ADR-063) no que arruma:** a fila de quadrados só mede (`VC_TERRAIN`). | 18-11 |
| 324 | **O lenhador encosta no carvalho de copa baixa** (autor 18-11, escolha "tirar a folha"): quando nenhuma das oito colunas em volta do tronco tem lugar de ficar, porque a folha natural desce até a altura dos pés ou da cabeça, o lugar escolhido é a coluna encostada que só tem folha no caminho, e o lenhador tira essa folha ao chegar perto. Antes o lugar caía a dois blocos do tronco, onde a Regra 277 não deixa cortar, e o guarda de 300 tiques soltava a tarefa. Folha posta pelo jogador, pela colônia ou da vila original fica. Candidata | 18-11 |
| 325 | **A plantação grande arada e semeada inteira** (autor 18-11, escolha "ler o molde e semear escasso"): os canteiros da plantação grande são as colunas de terra arada do molde `colony/large_farm`, e não só a terra arada que está no mundo. Ao fechar a obra, todo canteiro do molde sai arado e semeado, e cada um recebe a lavoura que a vila tem menos, contando os baús e o que a plantação já recebeu; no empate, trigo, cenoura, batata e beterraba, nesta ordem. Depois, o fazendeiro ara o canteiro do molde que voltou a ser terra ou grama, mesmo longe de terra arada e com mato em cima, que ele tira. Emenda a Regra 289, que alternava as quatro lavouras em faixas. Candidata | 18-11 |
| 326 | **A árvore sai inteira, com galho e tronco ligados** (autor 19-11, jogo da 0.4.93, escolha "tronco por ligação"): quando a limpeza do caminho ou da zona da obra tira uma árvore, o tronco que encosta num tronco ou numa folha já aceitos dela sai junto, mesmo sem folha no topo, como os galhos e o tronco do carvalho grande. Antes, a copa saía e o tronco ficava. Não sai o tronco descascado, o do viveiro, o da obra da colônia, o da vila gerada nem o que a proteção guarda. Emenda as Regras 173 e 280. Candidata | 19-11 |
| 327 | **O curral é um lugar** (autor 19-11, jogo da 0.4.93 em planície, ADR-058, pacote B): na leitura do curral, todo portão conta como parede, aberto ou fechado, e o curral não some quando a porteira fica aberta. Todo animal no chão de dentro de um curral conhecido da vila está guardado e nunca é escolhido para a coleta do pastor, a qualquer distância da cerca. Na 0.4.119, um recinto coberto delimitado por porta também protege animais da coleta, da separação e do abate. No jogo, o pastor levou o mesmo porco de novo enquanto a porteira estava aberta: 16 entregas de porco, e o curral grande parado em 2 ou 3 animais. Candidata | 19-11 |
| 328 | **O pastor desiste do desgarrado que não alcança** (autor 19-11, ADR-058; emenda a Regra 309): na ida até o animal, ele desiste se ficar 30 segundos sem chegar um bloco mais perto; rumo ao curral, desiste também se o animal não entrar pela porteira 3 vezes. O animal largado fica 5 minutos fora da coleta, e ele passa ao próximo. Com o animal na corda, a condução segue sem prazo. No jogo, ele ficou bloqueado de 62% a 96% do tempo em 13 de 21 janelas e nunca desistiu. Candidata | 19-11 |
| 329 | **A ronda do pastor** (autor 19-11, ADR-058; emenda a Regra 72): uma vez por dia, no expediente e antes de buscar desgarrados, o pastor passa pela frente de cada curral da vila, conta o rebanho de dentro e fecha a porteira que ficou aberta, se ninguém estiver passando e nenhuma passagem do mod a segurar aberta. O curral que ele não alcança em 30 segundos fica de fora da ronda. A linha `VC_ROUND` registra a conta: currais, visitados, pulados, animais de dentro, desgarrados, porteiras fechadas e espécies. A tosquia espera a ronda acabar. A separação acontece no máximo uma vez por dia. O grande permanece misto, e um médio só libera animais fora do seu grupo. Candidata | 19-11 |
| 330 | **O Zelador, dono do chão da vila** (autor 19-11, ADR-059, pacote B; nome "Zelador", sem bancada): profissão própria, sem bancada nem tarefa da fila, com uma vaga por vila para o adulto que passa das oito funções da primeira leva (o nono adulto, depois da falta de comida e antes da segunda leva). Só ele calça e cuida do chão, nesta ordem: a linha do grafo a calçar; o caminho fora da linha volta ao solo do bioma, para ficar uma linha só; o chão entre as construções na altura da rua de cada uma, com o excesso limpo; a fila do terreno com desnível de até 1 (Regra 323); a neve que a obra pede. A linha diária `VC_KEEPER` conta Zeladores, trechos a calçar, caminho fora da linha, degraus maiores que 1 e o que ele calçou, devolveu ao solo e nivelou. Pedreiro, carpinteiro, fundidor, construtor e o adulto sem ofício deixam de calçar e nivelar (revoga a parte do chão das Regras 215, 220, 242 e 247). No jogo da 0.4.93, quem não tinha ofício fazia 86% do nivelamento e 96% da calçada só quando estava à toa, e 211 blocos de caminho ficaram fora da linha. Candidata. **Emendada pela Regra 357:** a segunda vaga de Zelador abre com o atraso do chão parado 3 dias. | 19-11 |
| 331 | **O caminho atravessa o feno** (autor 19-11, ADR-059): no cálculo do grafo, o fardo de feno solto no chão conta como ar, e a linha passa por ele; o Zelador, ao calçar a coluna, leva o fardo para os baús da vila. O fardo posto pela colônia numa obra fica. Candidata | 19-11 |
| 332 | **O pasto do curral não é roça** (autor 19-11, jogo da 0.4.93 em planície, ADR-060; emenda a Regra 168): a lavoura no chão de um curral fica fora da busca do fazendeiro e sai da memória de terra arada conhecida; ela é pasto do rebanho. No jogo, o fazendeiro mirou o trigo do curral grande 29 vezes, não chegou (até 5.000 tiques cada) e ficou cercado 17 vezes. Candidata | 19-11 |
| 333 | **A ronda da roça** (autor 19-11, ADR-060, pacote B; emenda a Regra 267): sem tarefa de comida na fila, o fazendeiro livre faz a ronda da roça dele no expediente, com o mesmo trabalho de sempre: colhe o maduro e guarda, ara e semeia o canteiro, composta e põe pó de osso. A ronda é uma tarefa só dele, fora da fila, de 64 colheitas. Acaba quando chega a tarefa da fila, no fim do expediente, ou quando não há nada a fazer; aí a vila pode pedir a plantação grande, e ele descansa 1 minuto antes da próxima. A desistência na ronda não pune o fazendeiro, e o tempo da ronda conta como trabalho. No jogo, ele ficou entre 0% e 2% de trabalho em 19 de 20 janelas, e a plantação grande nunca foi pedida. Candidata | 19-11 |
| 334 | **O chão que o jogador mexeu fica como ele deixou** (autor 20-11, jogo da 0.4.93 em planície, escolhas A e C: 4 notas de terra tirada pelo jogador que voltou): a coluna onde o jogador quebrou chão natural (terra, grama, pedra, areia e afins) ou pôs chão natural fica marcada para sempre, guardada no save como a planta da Regra 104. O Zelador e todo nivelamento da vila (fila do terreno, vão entre construções, solo sob a peça da vila, volta das casas, apoio da calçada) não cortam nem aterram essa coluna, e a calçada passa por ela no nível em que está, sem corte nem aterro. A obra de construção segue como antes. Candidata | 20-11 |
| 335 | **O grafo nunca busca porta do andar de cima** (autor 20-11, jogo da 0.4.93 em planície: a entrada da BigHouseMOD ficou solta nas 212 leituras do grafo): só a porta do térreo vira entrada. É do térreo a porta em que, a até 3 blocos à frente, descendo por assoalho, degrau e sacada, o primeiro chão de fora (chão natural, caminho ou tábua de rua) fica no máximo 2 abaixo do piso dela; na geração, a porta das 3 primeiras alturas da peça. Porta de sacada, de mezanino e de andar de cima nunca vira entrada, em construção da colônia, em peça da vila gerada e em porta do jogador (Regra 321). A porta solta passa a sair no `VC_ROAD_GRAPH` com o chão lido nela e nas 4 vizinhas (`door@x,y,z:gY[wY eY nY sY]`, B bloqueada, - sem chão), para achar a causa da entrada que não liga. Candidata | 20-11 |
| 336 | **A descida cavada** (autor 20-11, jogo da 0.4.93 em planície, escolha A3 da pesquisa `docs/research/2026-11-20-descida-cavada-do-mineiro.md`: o mineiro ficou 27% ocioso por 13 desistências, 11 delas com o alvo da descida no próprio pé ou na rocha embaixo dele; ADR-061, emenda as Regras 82 e 119): o mineiro só pisa no degrau já aberto. Quando o alvo da descida é o pé dele, fica embaixo dele ou dentro da rocha, ele cava o próximo degrau de pé no último, no formato da escada da mina: 3 pistas de largura, à esquerda de quem desce, por 3 de altura, um bloco à frente e um abaixo, cortado de cima para baixo. Vai rumo à pedra pelo eixo mais longo; em cima dela, desce em caracol, virando à direita a cada 3 degraus. Com degrau cavado, nunca vira à esquerda nem volta. O degrau sem chão embaixo (vão de caverna) ganha piso de pedra, só dentro da montanha (Regra 71); lado com bloco protegido, líquido ou bloco que segura líquido não se cava. Enquanto cava, os guardas de travamento não correm. Emendada pela Regra 348: nos dois primeiros níveis, só células do desenho da mina. Candidata | 20-11 |
| 337 | **Nada solto em cima da peça da vila** (autor 20-11, jogo da 0.4.93 em montanha: pedra, terra e caminho voando acima das casas; emenda as Regras 296 e 304): na geração do chunk, antes de a peça fixa da vila (casa, poste, enfeite) ser posta, a coluna dela fica livre acima do piso: todo bloco sai, natural ou não (pedra, terra, caminho, líquido, árvore com o tronco ali, que sai inteira), do alto do mapa de altura da geração até o bloco de cima do piso. Vale só na geração; o mundo já gerado não muda. Candidata | 20-11 |
| 338 | **A BigHouseMOD nasce na altura das casas** (autor 20-11, jogo da 0.4.93 em montanha, escolha B-1: a casa e a mina ficaram uns 60 blocos acima das casas, num platô plano; emenda a busca da casa fundadora de 2026-10-20): a busca do lote parte do meio das casas da vila gerada (mediana dos meios delas) e lê até a borda da vila mais 32, com teto de 128. Lote com piso a mais de 8 blocos da mediana do piso das casas só vence quando não há lote nenhum nessa faixa; dentro dela, a ordem continua: menor desnível, sem mato, mais perto. Sem vila gerada, a busca parte do centro da colônia, com a altura dele. A linha `VC_BIGHOUSE_SEARCH` diz quantas casas leu, a altura, o centro e o alcance. Candidata | 20-11 |
| 339 | **O ofício não segura pedido impossível** (autor 20-11, jogo da 0.4.93 em planície, opções O1 e O4 da pesquisa `docs/research/2026-11-20-oficios-sempre-ativos.md`: fundidor 34% e carpinteiro 31% esperando com tarefa na mão): o fundidor que não acha o cru do pedido (nem o cru do cru) em nenhum baú e não tem nada a fundir para as obras solta o pedido, que conta como pedido sem resultado para o guarda de laço (Regra 191) e volta quando o cru aparecer; livre, ele faz o que o ofício faz sem tarefa. A oficina parada por barreira (a tora guardada, a tora que acabou) não reabre o mesmo pedido na hora e conta como pedido sem resultado, mesmo com uma peça feita. A espera sai dividida por motivo na linha `VC_TIME_WAIT` (o pedido que o aldeão segurava parado, ou `HELP`), somada pelo `time_ledger.py`. Candidata | 20-11 |
| 340 | **A reserva por classe de bloco** (autor 20-11, fase 2 do plano de ofícios e reservas, ADR-062; substitui as Regras 5, 248 e a reserva de cru da 257): o estoque guardado nos baús segue a classe do bloco. CRU (o que o aldeão recolhe do mundo, e os naturais que também têm receita, como pedra, argila, neve e trigo) vai até 256. FABRICADO guarda 4; VILA (fabricado com 10 ou mais blocos nas estruturas das vilas geradas, sem as zumbi) guarda 12; ESPECIAL (fabricado com menos de 10 nelas) guarda 1. Abaixo da reserva sai ao menos uma receita, mesmo que ela renda mais (4 tijolos de pedra para a reserva de 1, 16 vidraças para a de 12). As bancadas do mod nunca entram na fabricação das profissões nem em reserva. Sai a tora guardada: a tora vira tábua até a reserva da tábua, e o cru vai inteiro à fornalha. Os pedidos das profissões e da obra passam sempre da reserva; o pedido de fornalha da obra vence o adiantamento. A contagem das vilas e os naturais ficam em `data/villagecolony/stock/` (`scripts/village_block_counts.py`). Candidata | 20-11 |
| 341 | **O contratado perde o ofício Vanilla na hora** (autor 20-11: viu um trabalhador do mod ganhar roupa de ofício Vanilla; emenda a Regra 44): o aldeão que pegou ofício Vanilla antes de ser do mod perde o ofício, a roupa e o posto de trabalho logo depois de contratado, e todo trabalhador do mod da colônia, em qualquer lugar do mundo, é conferido a cada ciclo. A varredura limpava antes de contratar e só via quem estava a até 64 blocos do centro. A linha `VC_VANILLA_JOB` diz cada vez que a trava barra (`blocked`) ou limpa (`stripped`) um ofício Vanilla. Candidata | 20-11 |
| 342 | **O registro de blocos** (autor 20-11, fase 3 do plano de ofícios e reservas, ADR-062): por colônia e por dia, cada bloco conta o que a obra pôs, quantas vezes ela o deixou de lado por falta e quanto dele surgiu (`VC_SUPPLY`). No fim do expediente sai a linha `VC_BLOCKS` com a classe, a reserva e o estoque nos baús de todo bloco guardado ou movimentado (`id=classe,reserva,estoque,posto,esperou,surgiu`); o `/vc blocos` mostra a mesma tabela na hora, os mais movimentados primeiro e em vermelho o que está abaixo da reserva. É a base para subir ou descer a reserva de cada tipo. Candidata | 20-11 |
| 343 | **A medida das travas de cru** (autor 20-11, fase 4 do plano de ofícios e reservas, ADR-062): cada trava pequena de cru (lã 16, pó de osso 4, trigo 8, semente 8 ou um por canteiro, cru da fornalha 4, pedregulho da mina 16, cru geral dos produtos de valor 16, manutenção 32 + 4) conta no dia quantas vezes foi consultada, quantas vezes barrou o ofício e o menor estoque visto. No fim do expediente sai a linha `VC_KEEP`; o `scripts/stock_report.py` lê ela e a `VC_BLOCKS` e sugere, por trava, NÃO AGE (pode sair), SEGURA DEMAIS (descer) ou ok, e por bloco SUBIR, DESCER, FALTA CRU ou ok. Os limites mudam por decisão do autor após o jogo. A Regra 349 atualiza quatro limites e retira `ingot` da medição. A areia 16 e as peças de bioma 32 são piso de meta e folga de teto, não barram ofício, e ficam de fora. Candidata | 20-11 |
| 344 | **A telemetria dos aldeões e dos itens** (autor 20-11, plano `docs/research/2026-11-20-telemetria-dos-aldeoes.md`, peças T1 a T6): só registra, nenhum comportamento muda. T1: cada passo de tarefa e cada ação feita com ela levam o número curto da tarefa no diário (`task_report.py`). T2: o diário ganha a linha `STATE` quando o estado do aldeão muda e se firma por 5 amostras, com o anterior, a duração, o lugar e o motivo (`villager_timeline.py`). T3: as portas dos baús contam o que entrou, saiu e não coube, e a linha diária `VC_FLOW` fecha a conta de cada item com o estoque (`flow_report.py`). T4: o `action_report.py` soma por item o que foi feito e cada desfecho. T5: a linha diária `VC_VILLAGER_DAY` dá, por aldeão de profissão, expediente, sono, acordado fora do expediente, sem cama e menor vida, e `VC_VILLAGER_DEATH` a morte com a causa. T6: o `game_report.py` junta tudo num relatório por jogo, com os achados mais graves primeiro. Candidata | 20-11 |
| 345 | **O conflito com o jogador e a reafirmação** (autor 20-11, telemetria F1 a F3b do plano `docs/research/2026-11-20-telemetria-dos-aldeoes.md` §4): só registra. Cada edição do jogador na vila sai em `VC_PLAYER_EDIT`, com o alvo (construção, rua, plantação, baú, bancada, peça Vanilla, terreno natural). O jogador mexer num bloco que um sistema do mod mudou há menos de um dia sai em `VC_PLAYER_UNDO`; o mod mudar um bloco que o jogador deixou sai em `VC_MOD_OVERRIDE`. O jogador refazer o que tinha feito depois de o mod desfazer é a **reafirmação** (`VC_PLAYER_INSIST`): o ponto de atenção que vira item a corrigir, no topo do `game_report.py` ("Para corrigir — o jogador insistiu"); duas no mesmo lugar, ou três do mesmo sistema, é achado grave. Os sistemas instrumentados dizem o próprio nome. O vigia acha alterações sem autor declarado e usa `mundo` ou `mod?<alvo>`, com as exceções da Regra 351. `player_report.py` reúne os eventos. Candidata | 20-11; emenda 21-11 |
| 346 | **Salvar todas as análises de uma vez** (autor 20-11): `/vc salvar`, comando de jogador, reúne `/vc log`, `/vc bioma`, a tabela completa de `/vc blocos`, `/vc dados`, `/vc grafo modo` e `/vc mae estado` em modo de leitura. Mostra a mina, o pedregulho dos baús, as obras e as peças postas de lado. Traz até oito mudanças por aldeão, com motivo do estado encerrado, destino quando conhecido e sono separado do tempo fora do expediente. Desde que o mundo foi aberto, inclui para a colônia o último `VC_ROAD_GRAPH`, todas as janelas `VC_TIME` (inclusive a parcial quando houver), mortes, `VC_LOOP`, `VC_SUPPLY_ERROR`, `VC_PLAYER_*`, `VC_MINE_STAIR_BLOCKED` e `VC_ROAD_MERGE`. Junta `VC_BLOCKS`, `VC_KEEP`, `VC_FLOW` e `VC_VILLAGER_DAY` sem zerar as contas diárias e descarrega o diário de ações no fim do tique. Salva em `<mundo>/villagecolony/analytics/snapshot-AAAAMMDD-HHMMSS.txt` (`VC_SNAPSHOT` no log). Candidata | 20-11 |
| 347 | **O miolo da vila segue a forma das peças** (autor 20-11, jogo da 0.4.110: "terreno quadrado que não incorpora no cenário"; escolha A; muda as Regras 152 e 288 só na extensão do miolo): na geração, o miolo — onde o chão vira degrau de 1 e a água vira chão — é a soma das caixas de cada peça da vila, cada uma com 4 blocos de folga, e não mais o retângulo que cerca todas as peças. O espaço entre peças afastadas fica fora do miolo e recebe a mistura suave com o terreno natural, que parte da beira do miolo mais perto e toma o nível dele; o lago, o mar e o morro que não encostam numa peça ficam no cenário. Só em chunks gerados depois (mundo novo). Candidata | 20-11 |
| 348 | **Uma descida por arco** (autor 20-11, jogo da 0.4.111: muitas aberturas de mina em volta do arco; escolha C; emenda as Regras 119, 137 e 336): cada arco de mina tem uma descida só, a escada que começa nos três blocos sob o arco. Nos dois primeiros níveis a mina é essa descida — o caracol, o salão e o ramal que leva ao nível seguinte —, sem os outros três ramais: os braços abrem do terceiro nível para baixo. Nesses dois níveis a escada fechada antes do salão não gira nem muda de ponto: a mesma escada recomeça a cada 30 s; quando o corte da escada segura água ou lava, o cursor fica no corte até o mundo voltar a permitir cavá-lo; a descida cavada e o desvio do mineiro só cavam células do desenho da mina (a descida acha a pista da escada planejada, que começa na altura da boca). Abaixo deles, a rocha volta a ser livre. A pedra com solto pendurado em cima (areia, cascalho, líquido) fica fora da escolha do mineiro até o solto sair — antes, cavar a pedra vizinha apagava a marca de recusa e o mineiro voltava a ela (no jogo, 12 posições recusadas ~180 vezes cada em 1 h). Candidata | 20-11 |
| 349 | **Menos matéria-prima retida nos baús** (autor 21-11, análise A8, ADR-062): a reserva de pó de osso e a de cru da fornalha caem de 16 para 4. A reserva de pedregulho para a mina e a reserva geral de cru dos produtos de valor caem de 64 para 16. O teto de 64 para cada lingote mineral continua em vigor e `ingot` sai do `VC_KEEP`. A trava de 16 de lã branca protege o estoque usado pela vila e continua sendo medida como `wool`. Candidata | 21-11 |
| 350 | **A terra excedente fica no chão** (autor 21-11, análise A7, exceção à Regra 48): ao passar por terra solta, o aldeão deixa a pilha no chão se os baús acessíveis da colônia já somam 256 unidades ou mais daquele tipo. A checagem acontece antes da coleta e vale para terra, bloco de grama, terra infértil, podzol, terra enraizada, lama e caminho de terra. A coleta volta quando o estoque fica abaixo de 256. A busca ativa de material para a obra segue a Regra 48. Candidata | 21-11 |
| 351 | **Grama e caminho na telemetria** (autor 21-11, análise A9, emenda à Regra 345): sem autor declarado, o vigia encerra a comparação ao observar terra virar bloco de grama, grama virar terra ou caminho de terra virar terra ou grama. O relatório histórico exclui essas transições quando atribuídas a `mod?natural` e os desfazeres e reafirmações ligados a elas. Escritas do mod com autor declarado seguem na contagem. O preparo do entorno da obra e o reparo do piso da mina registram `entorno_obra` e `piso_mina` ao escrever. Candidata | 21-11 |
| 352 | **Tijolos de pedra quando falta argila** (autor 21-11, análise A6, emenda à Regra 88): sem argila nos baús acessíveis ou exposta na área de coleta carregada, a obra pede tijolos de pedra onde a planta previa terracota, inclusive a vitrificada. Os catálogos de adiantamento e de estoque das oficinas deixam de pedir terracota nessas condições. A leitura da obra reconhece a terracota e os tijolos de pedra já assentados nas posições previstas para terracota. Candidata | 21-11 |
| 353 | **Tochas da colônia na mina** (autor 21-11, análise A2, exceção à Regra 212): o mineiro instala sem custo a tocha da colônia na parede da escada a cada seis degraus, na parede externa de cada patamar da Regra 254 e no chão dos salões em uma grade de seis blocos. A tocha fica em célula livre prevista no traçado, com apoio firme. Valem o anel de luz e a proteção contra o nascimento natural de monstros da Regra 127. Candidata | 21-11 |
| 354 | **Cinco mudas por lenhador no bosque perto da vila** (autor 21-11, análise A3a): o lenhador usa as mudas da espécie escolhida que estiverem nos baús, com a exceção da Regra 271 quando faltarem. O bosque é cuidado também com pedido de madeira em andamento, fica de 4 a 6 blocos da vila e conserva o dobro no deserto (Regras 118 e 154). A escolha da árvore mais próxima usa a posição do lenhador e mantém a prioridade do interior da vila (Regra 198). O pó de osso usa o excedente acima da reserva de 4 da Regra 349. Quando falta excedente, ele surge em lotes de 16 para uso no bosque, declarados como `BONE_MEAL_FOR_THE_GROVE` no `VC_SUPPLY`. Candidata | 21-11 |
| 355 | **O pastor que tosquia dentro do cercado está trabalhando** (autor 25-11, escolha C do N05): com a tosquia reservada, o pastor cercado não é tirado pelo socorro do curral (Regras 159 e 122) por até 30 segundos desde que o socorro o vê cercado; passado o prazo, ou sem a tosquia, o socorro age como antes. Início e fim do prazo saem em `VC_PEN_WORKING` | 25-11 |
| 356 | **O chão que o Zelador mexe não estraga a vila** (autor 25-11, jogo da 0.4.136 no deserto, escolha G2 🅲: fazenda voando, porta do mineiro tapada por areia, boca da mina fechada): o nivelamento não corta nem aterra coluna com construção da colônia até 16 blocos acima (`under_building`) nem a folga da boca da mina (`mine_mouth`), que vale em volta da entrada do nível atual e de cada boca da superfície vista pelo arco ou pela escada, enquanto a colônia tem mina — depois que a mina desce, a entrada do nível atual não marca mais a boca. O pátio refeito nunca põe pedra no caracol do primeiro nível. Antes de tudo no dia, o Zelador tira o chão natural que tapa a porta térrea (altura da porta e da cabeça, 2 colunas de fora, com a areia de cima) e, com a mina abaixo do primeiro nível, o chão natural e a pedra que entraram no caracol da boca (`VC_DOOR_CLEAR`, `VC_MINE_STAIR_CLEAR`). O vão sob a construção pronta da colônia é aterrado como o da peça da vila (Regra 304), de baixo para cima. Candidata | 25-11 |
| 357 | **O plano de alturas da vila** (autor 25-11, ADR-063, G5 do jogo da 0.4.136, decisões 🅲: "a vila inteira deve ser nivelada de modo que todos aldeões possam caminhar por toda ela e ter acesso a todas estruturas"): a colônia calcula a altura-alvo de cada coluna da caixa da vila (`GradePlan`): âncora na frente de cada porta e na faixa de 1 bloco em volta de cada estrutura, 2 no curral grande, na altura da entrada dela; fora a pegada das estruturas, a obra aberta, a boca da mina, o chão do jogador e a água; calombo e buraco de até 4 colunas no nível em volta; o resto em degraus de no máximo 1, mexendo o mínimo; caminho plano onde cabe. O Zelador executa nesta ordem: frente de porta, caminho, faixa, calombo e buraco, resto, pela coluna segura (Regras 156 e 356), com `256 + pendentes/4` colunas por dia, até 1.024. Com o atraso parado 3 dias, a vila abre a segunda vaga de Zelador (emenda a Regra 330). Substitui a fila de quadrados da Regra 323 e o alisamento da Regra 297 em volta da casa pronta. Fora da caixa nada muda. `VC_GRADE` no fim do expediente, com `keepers=`. Candidata **Emendada pela Regra 364:** o caminho e a rua ficam na altura em que estão; a faixa e a frente de porta não os mexem. | 25-11 |
| 358 | **Calçar não tira a vez do resto do chão** (autor 25-11, jogo da 0.4.139, escolha E1 🅰️: o Zelador calçou o jogo inteiro e o plano de alturas rodou 3 vezes, com o atraso subindo de 1.972 para 2.137 colunas): o Zelador que está com a vez de calçar (Regra 330) também faz, a cada passada, o resto do dia dele — a porta tapada e a escada da mina (Regra 356), o caminho fora da linha, o chão entre as construções e o plano de alturas (Regra 357), no mesmo orçamento do dia. Antes, enquanto calçava, ele contava como ocupado e o resto esperava a calçada acabar. Candidata | 25-11 |
| 359 | **A boca da mina nasce no chão aberto e alcançado a pé** (autor 25-11, jogo da 0.4.139 no deserto da montanha, escolha E2 🅲: "não achei o arco da mina" — o arco nasceu 22 blocos abaixo do topo, no oco de uma caverna, e o mineiro não chegou nele): na faixa da borda (Regra 53), a busca testa a 1, 3 e 5 blocos para dentro, a cada 3 blocos, e olha até 32 acima do centro. Só vale chão com o céu aberto por cima — até 4 blocos naturais logo acima (até 6 de altura), que pesam contra e o Zelador tira; morro por cima não vale. Vence a boca que a vila alcança a pé, com degrau de no máximo 1, a partir do centro; sem nenhuma assim, a escolha de antes, perto do nível do centro. O Zelador tira o chão natural por cima da boca e do caracol, até 6 acima, sem tocar no arco (`VC_MINE_STAIR_CLEAR`). `VC_MINE_MOUTH` diz a altura sobre o centro, os blocos por cima e se foi alcançada a pé. Candidata | 25-11 |
| 360 | **O nó de entrada fica na frente da porta, e o da plantação no meio do lado** (autor 25-11, notas do jogo da 0.4.139, escolha E4 🅱️: "nós de entrada de estrutura tem que estar na frente da porta se a estrutura tem uma porta" e "nós de entrada das fazendas deve alinhada no centro do comprimento, na aresta da fazenda, e não na quina"): a porta sem saída reta — o quintal murado, com vão ou sem, e a frente tapada pelo chão natural, como a areia — fica com a entrada no chão logo na frente dela, na altura de baixo da porta; o Zelador limpa a porta (Regra 356) e acerta o chão (Regra 357), em vez de o nó ir para o lado. A porta de dentro, sobre assoalho, continua sem entrada (Regra 209), e a porta com saída reta ainda vence a sem saída. A plantação tem a entrada no meio do lado mais perto da rua calçada, um bloco para fora (o anel colado nela não conta como rua); sem rua, no meio do lado mais perto do centro. Emenda as Regras 184 e 223. Candidata | 25-11 |
| 361 | **A foto do terreno da vila** (autor 25-11, ADR-064, programa 🅲: medições profundas do estado e do desenho da vila no começo e análise do que o jogador alterou): a colônia grava em `logs/villagecolony-terrain-<colônia>-<rótulo>.json.gz` a altura do topo, o bloco, o tipo, quem mexeu desde que o servidor abriu (jogador, mod, mundo) e a altura-alvo do plano (Regra 357) de cada coluna da caixa da vila mais 16, com as caixas das estruturas, a frente das portas e as bocas da mina: `start` uma vez, ao medir a vila; `day<N>` no fim do expediente; `last` em `/vc salvar` e ao fechar o servidor. `VC_TERRAIN_SNAPSHOT` diz as colunas e o tempo. O jogo nunca lê a foto. `scripts/terrain_report.py` compara a primeira e a última: acesso a pé do centro com degrau de até 1, degraus maiores que 1, lados alcançados de cada estrutura, terra mexida por quem, o que o jogador quis e o mapa em PNG; o `game_report.py` mostra o resumo. Candidata | 25-11 |
| 362 | **Bloco de trabalho não é telhado, e a descida não vira laço** (autor 25-11, nota do jogo da 0.4.141, escolha N4 🅲: "fazendeiro travado pulando em cima do cesto sem motivo" — o composter da roça contou como telhado e o fazendeiro pulou 32 vezes do mesmo lugar): o bloco de trabalho (composter, barril, bancada, todo ponto de interesse do Vanilla) não conta como telhado na descida da Regra 160, e o fazendeiro não escolhe lugar de pé em cima dele. Se o aldeão desce do mesmo lugar 3 vezes seguidas, a terceira o põe no chão sem pulo e solta a tarefa dele (`VC_ROOF_LOOP`). Candidata | 25-11 |
| 363 | **O aterro usa o chão do bioma** (autor 25-11, G1 🅲 do jogo da 0.4.136 e notas do jogo da 0.4.141: "terra sendo colocada, errado colocar aqui" e "tem terra embaixo dos blocos de areia no deserto, e deveria ser arenito"): todo aterro sob a superfície — nivelamento, vão raso, pátio da mina, apoio do caminho e a geração da vila — usa terra debaixo de grama e terra, arenito debaixo de areia (arenito vermelho debaixo de areia vermelha), senão o bloco de baixo quando é chão natural que não cai, e sem pista o do bioma; na geração, o chunk todo de água aterra com o chão do bioma, e não mais com grama. O Zelador devolve ao chão de areia a terra que ficou: a terra no topo, com 5 das 8 vizinhas de areia, vira areia, e a terra e a grama até 3 blocos debaixo da areia viram arenito; fica a coluna do jogador (Regra 334), a obra da colônia, a peça da vila que não é chão do bioma e a terra a até 2 blocos da roça (`VC_SOIL_RESTORE`). Candidata | 25-11 |
| 364 | **Só o Zelador muda o terreno, e só o chão natural** (autor 25-11, nota do jogo da 0.4.141, escolha N2 🅲 com a calçada e o lote: "blocos surgindo do nada ... o grafo não deve alterar nenhum bloco, e o sistema de nivelar só roda antes de gerar a vila ... as alterações de terrenos só pelo Zelador" — o Zelador subia a coluna da rua copiando o arenito liso, e o jogador quebrou 296 deles): depois da geração da vila, o terreno muda só pelo Zelador (plano de alturas, calçada, solo do bioma, porta e escada da mina) e pela obra nova, que cuida do terreno dela como sempre: o lote, a retirada de blocos, o corredor na encosta e o alisamento em volta na abertura (Regra 297; autor 25-11: "a obra nova deve continuar como antes sobre a lida com o terreno"). O Zelador só sobe ou desce coluna cujo topo é chão natural; a rua e o caminho ficam no bloco e na altura em que estão, e o plano de alturas os trata como âncora na altura de hoje (a faixa em volta das estruturas e a frente de porta não os mexem). A obra aberta entra no plano de alturas na hora em que abre. Candidata | 25-11 |
| 365 | **O viveiro só nasce a céu aberto** (autor 25-11, nota do jogo da 0.4.143, escolha H3 🅰️: "não pode nascer bloco com rebento do mod dentro da mina" — o lenhador plantou carvalho em terra enraizada no túnel da mina): o viveiro do lenhador e o bosque da vila só assentam terra enraizada e muda onde nada que barre o movimento, folha à parte, fica acima da muda; túnel, caverna e chão debaixo de laje ficam de fora (`TreeNursery.seesTheSky`). Candidata | 25-11 |
| 366 | **A porta que olha para fora não leva o nó para trás da casa** (autor 25-11, notas do jogo da 0.4.143, escolha H2 🅱️: "nó de entrada no lugar errado da casa" e "nó de entrada anterior devia estar aqui" — a casa do deserto tem a porta virada para fora e a parede do fundo com laje dupla em cima, e o nó saiu atravessando a casa): a busca da entrada (Regras 207 e 305) anda pelos dois lados da porta e fica com o que sai da caixa; saindo os dois, o de menos passos e, empatado, o que tem mais caminho a até 3 blocos da saída. Na caminhada, a laje dupla é parede e não degrau, e não se sobe mais de 1 bloco de uma coluna para a próxima (`DoorFronts.better`). Candidata | 25-11 |
| 367 | **Toda entrada de construção se liga ao grafo sem esperar a vez** (autor 25-11, notas do jogo da 0.4.143, escolha H1 🅲: "nó de entrada não ligado ao grafo", seis vezes, e a fazenda e o curral sem entrada — com uma busca cara por releitura, as entradas se revezavam e o grafo trocava de forma a cada leitura): a parte solta que tem entrada (porta, plantação, curral, mina) faz a busca de ligação em toda releitura, fora do limite da Regra 300; o rodízio fica só para o caminho solto sem entrada. A entrada que continua solta diz no `VC_ROAD_GRAPH` o motivo de cada coluna bloqueada em volta: Br recusada pelo calçador, Bu fora da memória, Bb construção, Bm folga da boca da mina, Bo obra aberta. Candidata | 25-11 |
| 368 | **Sem vala em volta da obra, e a cova funda perto das construções é enchida** (autor 25-11, notas do jogo da 0.4.143, escolha H4 🅱️: "buraco de dois andares errado, não pode ter" — o plano de alturas punha a faixa em volta da obra aberta na base da planta, dois abaixo do chão com a fundação, e o Zelador cavou uma vala; e duas covas naturais de 2 ficaram como estavam): sem porta, a faixa em volta da obra aberta fica na mediana do chão em volta, e não na base da planta; a construção pronta sem porta segue na base dela. A coluna de chão natural com três ou quatro vizinhas pelo menos 2 acima, a até 12 blocos de uma estrutura, entra no plano como âncora um abaixo da mais baixa dessas vizinhas, e o Zelador a enche (`GradeHoles`). Candidata | 25-11 |
| 369 | **A casa grande é andável por dentro** (autor 26-11, H5 do jogo da 0.4.143, o pastor preso no térreo entre baús e camas: "o modelo da casa do mod precisa ser 2 blocos maior de profundidade, reorganizar as camas e baús, para todos baú estarem encostados em uma parede e ter acesso de trânsito dentro da casa, adicionar tochas dentro da casa, chão de pedra no primeiro andar, tapar os buracos do segundo andar"; "não colocar corrimão"): a `big_house_mod.nbt` tem 9 × 12 × 11, piso de tijolo de pedra no lugar do chão, porta logo acima dele, escada de degraus sem corrimão e o piso de cima inteiro fora o vão da escada, 4 tochas por dentro e 7 camas e 7 baús, cada baú encostado em parede e tudo alcançável a pé da porta. A cama e o baú do carpinteiro ficam à direita da porta (Regra 35). A planta sai de `scripts/houses/gen_big_house.py`, que só grava se `scripts/houses/house_rules.py` não achar problema. A casa grande já de pé no mundo não muda. Candidata | 26-11 |
| 370 | **Baú novo não tira o acesso a uma cama** (autor 26-11, H5 do jogo da 0.4.143: "todos baú estarem encostados em uma parede e ter acesso de trânsito dentro da casa"): o baú que o mod põe ao lado de uma cama, na vila gerada e nas casas da colônia, nunca fica onde deixaria, para quem entra pela porta, uma cama sem lado alcançável ou outro baú sem a frente alcançável; o canto vazio que fique atrás dele não conta. O baú que já existe fica onde está (`ChestPassage`). Candidata | 26-11 |
| 371 | **A entrada da mina e as portas perto dela entram no grafo** (autor 26-11, notas do jogo da 0.4.145, escolha J3 🅲: "nó não se juntou ao grafo" na entrada da mina e na casa do mineiro, com o motivo `Bm` da Regra 367): o pátio da boca da superfície continua pátio depois que a mina desce um nível (a entrada guardada da mina fica no fundo, e o pátio de cima era procurado na altura dela); e a frente de cada porta e as quatro colunas em volta não são folga da boca para o grafo, a não ser as do caracol da escada, que fica fechado para o caminho. Emenda a Regra 335: numa construção de meio-andar, só as portas da altura mais baixa viram entrada (a casa do cartógrafo do deserto tinha um nó da porta de cima). Candidata | 26-11 |
| 372 | **A coleira da cama** (autor 26-11, notas do jogo da 0.4.145, escolha J1 🅱️ com o raio contado da cama: "fundidor completamente perdido, muito longe do centro da vila, inaceitável" e "excluindo o mineiro e lenhador, nenhuma outra profissão pode se afastar mais de XX blocos ... para voltar para sua cama a noite e não ficar travado em terrenos desconhecidos" — o fundidor foi buscar areia a mais de 150 blocos e ficou preso lá o jogo todo): fora o mineiro, o lenhador, o Zelador, o pastor e o construtor (emenda de 26-11, K1 🅰️ do jogo da 0.4.148: a coleira chamava de volta 805 vezes quem trabalha pela vila toda, e o pastor largava o animal na corda), nenhum aldeão da colônia busca areia, cacto, argila ou outro recurso de superfície a mais de 48 blocos da própria cama; quem fica a mais de 48 blocos dela larga a tarefa e anda de volta; ninguém é teletransportado (`HomeLeash`, `VC_LEASH`). Sem cama, a coleira não vale. Candidata | 26-11 |
| 373 | **A plantação sem lote perto espera a busca da casa terminar** (autor 26-11, notas do jogo da 0.4.145, escolha J2 🅲: "por que este espaço todo livre da vila não teve construção?", nove vezes — a plantação voltava a cada minuto, achava o mesmo lote fora do alcance do fazendeiro e apagava o cursor da busca da casa, que recomeçava do centro e nunca acabava; 15 dias sem obra): a plantação que cedeu a vez por não ter lote ao alcance do fazendeiro só volta depois de uma rodada e com a busca de lote da casa terminada (`FarmPlans.postponed`). Candidata | 26-11 |
| 374 | **Curral grande e plantação grande primeiro, e uma plantação a cada 10 obras** (autor 26-11, notas do jogo da 0.4.145, escolha J2 🅲: "as duas primeiras construções de qualquer vila é um curral grande e uma fazenda grande do mod" e "acrescentar a regra de construir fazenda a cada 10 construções"): o curral grande do mod é a primeira obra da vila e a plantação grande do mod a segunda, antes do rodízio; depois, a cada 10 construções prontas a vila deve mais uma plantação grande, que entra na frente das outras obras (`UrgentPlans.firstBuild`). O armazém sem baú livre continua antes de tudo. Emenda de 26-11 (K2 🅱️ do jogo da 0.4.148, as obras pararam de novo porque a plantação devida passava pela frente do adiamento): a plantação devida espera o adiamento da Regra 373, e a plantação grande nasce em qualquer lote, sem o alcance do fazendeiro, porque tem dono (Regra 52). Candidata | 26-11 |
| 375 | **O log diz por que os lotes foram recusados** (autor 26-11, notas do jogo da 0.4.145, escolha J2 🅲: "por que este espaço todo livre da vila não teve construção?"): no fim do expediente, a linha `VC_LOT_REFUSALS` dá, por motivo de recusa de lote (perto demais de outra obra, sem chão, fora do nível da rua, cama, ocupado e os outros), a conta do dia e até 5 lugares de exemplo, do motivo mais contado para o menos (`LotRefusals.dayLine`). Candidata | 26-11 |
| 376 | **O construtor mora perto da obra** (autor 26-11, notas do jogo da 0.4.145, J7: "o construtor precisa se mudar para a casa livre mais perto da construção se ele estiver ter que caminhar mais de 30 blocos para chegar na construção atual"; sem casa de ofício para ele): a cada 30 segundos, com obra aberta a mais de 30 blocos da cama do construtor, ele passa para a cama livre mais perto da obra, a até 30 dela; sem cama livre, troca de cama com o adulto sem profissão da colônia que dorme mais perto da obra (`BuilderHome`, `VC_BUILDER_HOME`). A parte de pôr cama e baú numa casa sem cama ainda não foi feita. Candidata | 26-11 |
| 377 | **O degrau de fuga some em um dia** (autor 26-11, notas do jogo da 0.4.145, escolha J4 🅱️: "identificar por que esta escadaria foi construída aqui, e colocar uma regra que depois de um dia os blocos postos com o objetivo desta escadaria devem sumir, eles são usados como utilitário, mas não pode estragar o cenário" — lenhadores presos num telhado desceram empilhando pedregulho): o pedregulho que o aldeão põe no desvio para sair de onde ficou preso sai depois de um dia de jogo, se ainda for pedregulho e ninguém estiver em cima; o bloco que o jogador trocou fica. A lista vive na memória do servidor (`TemporarySteps`, `VC_ESCAPE_STEPS`). Candidata | 26-11 |
| 378 | **O lenhador leva o galho solto e a copa** (autor 26-11, notas do jogo da 0.4.145, escolha J5 🅱️: "descobrir por que esse tronco de árvore gigante está aqui" e "o lenhador deve quebrar todas folhas da árvore que ele cortou"; emenda a decisão de 2026-09-15 de só derrubar o tronco): depois do último tronco, sai também o tronco da mesma espécie a até 3 blocos da árvore que ficou no ar, sem apoio no chão, e a copa natural ligada à árvore que ficou a mais de 6 de qualquer tronco de pé; o que cai vai para o baú do lenhador. A colheita continua contando só o tronco (`TreeLeftovers`). Candidata | 26-11 |
| 379 | **A água do curral grande fora da reta dos portões** (autor 26-11, nota do jogo da 0.4.145, J6 🅲: "deslocar o bloco de água do curral grande 2 blocos em alguma direção, para o pastor não entrar nela quando entrar reto do portão"): no `large_animal_pen.nbt` a água fica em (9, 0, 9), dois blocos fora da reta de cada um dos quatro portões, e ainda molha toda a terra arada (a até 4 blocos). O curral já de pé no mundo não muda. Candidata | 26-11 |
| 380 | **A vila nasce com animais e não abate antes de 6** (autor 26-11, notas do jogo da 0.4.145, escolha J6 🅲: "por que não há outros animais no curral? cadê as vacas, porco, ovelha?" e "a vila nasce com uma quantidade mínima de animais, o pastor traz eles para o curral, reproduz eles até ter 6 de cada, só depois ... que qualquer abate daquela raça pode acontecer"; o pastor traz sempre os animais em volta, não só a espécie que falta): ao assentar a casa grande, nasce a oeste dela um casal adulto de vaca, porco, ovelha e galinha, contando os que já estão a até 8 blocos (`FoundationAnimals`, `VC_FOUNDATION_ANIMALS`); e nenhuma espécie é abatida com menos de 6 adultos, seja qual for a meta de criação (`FlockHarvest.MIN_BEFORE_HARVEST`). O pastor já leva para o curral todo animal de criação solto em volta da vila (ADR-038 P2b). Candidata | 26-11 |
| 381 | **Areia e cacto aparecem sob pedido** (autor 26-11, K1 do jogo da 0.4.148: "areia e cacto devem entrar na lista de aparecer automático quando a profissão precisa"): como a argila (Regra 301), a areia e o cacto que o ofício pede para a obra aparecem no baú dele na hora do pedido, 16 de cada vez, quando nenhum baú da vila tem, e cada vez fica uma linha `VC_SUPPLY` (`SURFACE_ON_REQUEST`, `ClayOnRequest`). Candidata | 26-11 |
| 382 | **A casa do fazendeiro perto da plantação grande** (autor 26-11, K2 do jogo da 0.4.148: "adiciona a necessidade de construir a casa do fazendeiro perto da fazenda grande"): com a plantação grande pronta e nenhuma casa de morar a até 20 blocos dela, a casa da vila é procurada em anéis a partir do meio da plantação, como a casa do mineiro em volta da boca da mina; o fazendeiro passa a dormir nela pela troca de cama da Regra 74 (`FarmerHomePlans`). Candidata | 26-11 |
| 383 | **O ofício não troca, e a troca é dita** (autor 26-11, K3 🅲 do jogo da 0.4.148: "nenhum aldeão de profissão pode deixar de ser ela ou trocar" e "eu vi o personagem zelador deixar de ser o zelador e sumir a placa de identificação"): quem tem ofício não recebe outro (`Worker.assign`); e, a cada 30 segundos, quem tinha ofício e agora tem outro, nenhum ou sumiu do registro estando vivo sai numa linha `VC_PROFESSION_CHANGE` (`ProfessionWatch`). Candidata | 26-11 |
| 384 | **O diário dos blocos** (autor 26-11, K3 do jogo da 0.4.148: "uma função para registrar cada bloco que o zelador muda, cada bloco que o player muda para poder comparar depois"): cada bloco que o jogador muda e cada bloco que um sistema do mod muda (o Zelador entre eles: nivelamento, calçada, solo do bioma, porta, mina) vira uma linha em `logs/villagecolony-blocks-<sessão>.jsonl` com o tique, quem, a posição, o bloco de antes quando se sabe e o de depois (`BlockJournal`); `scripts/block_report.py` conta por quem e lista os blocos que o jogador e o mod mudaram os dois. Candidata | 26-11 |
| 385 | **Muda com espaço** (autor 26-11, K4 🅱️ do jogo da 0.4.148: "rebentos não devem ser plantados pelo mod um do lado do outro, deve ter uma área de segurança para a árvore poder nascer ... e não pode ser plantada perto das estruturas"): o viveiro e o bosque só plantam onde não há outra muda nem tronco a até 5 blocos na horizontal e nenhuma construção da colônia a até 8. (`TreeNursery.hasRoom`, também no bosque do `LumberjackNursery`); e, como a nota pede "espalhar bem mais, podendo sair da zona da vila", o anel da borda começa no alcance do lenhador, 64 blocos do centro, e não mais em 56. Candidata | 26-11 |
| 386 | **O caminho da mina à casa do mineiro** (nota do jogo da 0.4.148, K5 🅱️: "o caminho do arco da mina até a casa do mineiro tem que ter um caminho que una os dois e esse caminho deve ser unido até o grafo mais perto existente"): com a casa do mineiro pronta, o caminho em L entre a porta dela e a entrada da mina mais perto entra no grafo como caminho planejado, com degrau de no máximo um bloco, e a parte que tem uma dessas entradas se liga à linha mais perto a até 128 blocos, e não 64 como as outras (`MineHomeWay`, `StructureFronts.mineHome`, `RoadLines.MAX_FAR_LINK`). Candidata | 26-11 |
| 388 | **A ligação planejada tem estado e fica no save** (ADR-065 §6 e §8, etapa 1, no modo `vizinhanca`; jogo da 0.4.150, L4): cada ligação entre dois nós guarda o traçado, o estado (planejada; travada depois de 3 montagens iguais; calçada quando toda coluna é caminho no mundo; falhou) e as montagens iguais. A que falha fica guardada com o motivo (`closed`: sem passagem; `exhausted`: a busca passou do teto) e só é traçada de novo quando um bloco muda dentro da caixa da busca. A que não teve vez na montagem entra na fila e sai no log como `queued=`, não como porta solta. As ligações vão para o save ao lado do grafo, e reabrir o mundo não as refaz (`NeighborhoodRoutes`, `RoadLink`, `RoadRoutesSave`). Candidata | 26-11 |
| 389 | **A malha de cidade** (ADR-065, emenda de 27-11, M1 🅲 do jogo da 0.4.151: "deixar todos em linhas retas, a menor quantidade de linhas, nunca uma linha próxima da outra ... como as ruas de uma cidade"; no modo `vizinhanca`, emenda a Regra 320): quatro braços retos saem do centro nos eixos leste, oeste, sul e norte, num corredor de 2 blocos de cada lado, até a entrada mais distante daquele lado; o braço que não passa encurta de 8 em 8. Quando a volta da busca de lote fecha sem lote, o braço do lado com mais recusas cresce 16 blocos, uma vez por dia, até o limite da vila. Cada entrada, da mais perto do centro para a mais longe, liga em reta à linha mais perto na mesma coluna ou linha dela (corredor de 2, e se não passa, desvio largo até o mesmo ponto); sem reta, ao ponto mais perto da rede. No traçado, a coluna da rede custa ×0,1, a encostada de lado numa linha +4 e a curva +2: nunca duas linhas lado a lado (`CityStreets`, `StreetRouter`, `StreetGrowth`). Candidata | 27-11 |
| 390 | **Só se calça o travado, e só sai o que a colônia pôs** (ADR-065 etapa 2; jogo da 0.4.150: de 509 colunas calçadas pelo mod, 266 viraram grama, e de 174 do jogador, 86, sem nenhuma troca no diário; L1 🅲 e L2 do autor: "só calça caminhos que já estão travados definitivamente"): no modo `vizinhanca`, quem calça só recebe as colunas de ligação travada ou calçada. Em todo modo, a limpeza só devolve ao solo o caminho que a colônia calçou (as colunas vão para o save, `roadLaid`), que ficou 2 dias de jogo fora de toda linha; o do jogador e o da vila gerada ficam. Quem troca é o Zelador: ele anda até a coluna e troca um bloco por passada de 10 segundos, só quando não está calçando, e cada troca vai para o diário dos blocos como `limpeza` (`PathTrim.work`, `RoadGraphBuilds.lockedSteps`, `RoadGraphStore.markLaid`). Candidata | 27-11 |
| 391 | **O plano de alturas é a única régua, e o Zelador nivela ao lado da coluna** (L3 🅱️ do jogo da 0.4.150: o bloco em 29,-44 foi da altura 79 para a 78 e voltou 158 vezes em 2 horas, e o `VC_GRADE` contou 157 a 215 conflitos por dia; com o pedido do K3: "o Zelador fica ao lado do bloco e põe ou tira um por um"): o vão entre as casas não mexe na coluna que o plano de alturas cobre. O Zelador escolhe, entre as próximas 32 colunas da fila com a mesma prioridade da primeira, a mais perto dele; anda até ela e a leva ao alvo, uma por passada de 10 segundos, só quando não está calçando, e desiste dela depois de 1 minuto sem chegar. No diário dos blocos, cada nivelador tem seu nome: `plano_alturas`, `vao_casas`, `nivelamento` (`GradeWork.walk`, `GradeWork.covers`, `BuildingGaps.planned`). Candidata | 27-11 |
| 392 | **A casa de ofício, por enquanto igual à do mineiro** (H5, item 6, autor 27-11: "faça todas as casas idênticas à do mineiro, só coloque um quadro na frente em cima da porta indicando a profissão como os baús já fazem ... futuramente cada um terá seu modelo próprio"): lenhador, pedreiro, fundidor, carpinteiro, fazendeiro, pastor e Zelador têm a casa `majest_<ofício>`, cópia da casa do mineiro em todo estilo, que entra na vaga da casa de ofício (Regra 49, que passa a aceitar o nome `majest_` ao lado de `trade_`). Quando a casa fica pronta, o quadro com o ícone do ofício, o mesmo do baú, vai na parede de fora, logo acima da porta do térreo (`TradeHouseSign`, `VC_TRADE_HOUSE_SIGN`). O titular dorme nela pela troca de cama da Regra 74. Candidata | 27-11 |
| 393 | **O centro da vila é o lugar do sino, e não muda mais** (G1 🅳 do jogo de 12-02 na 0.4.155, ADR-066; o centro foi para dentro de um morro debaixo de uma construção da vila e o mineiro subiu no telhado: "o centro da vila fica marcado como o local onde está o sino ... sempre fixo no grafo ... e nunca mais muda"): na adoção, antes da primeira medida, o centro vai para o sino mais perto do meio das camas (a até 32 blocos) e fica fixo; a medida e a sonda não o movem. Vila sem sino ganha um no chão natural ou na rua livre a céu aberto mais perto do meio das camas, a até 12 blocos — exceção à Regra 364. A colônia gravada antes é ancorada uma vez. Se o jogador quebrar o sino, o centro fica (`BellCenter.ensure`, `Colony.anchorAtBell`, `VC_BELL_CENTER`, `VC_BELL_PLACED`). Candidata | 02-12 |
| 394 | **O telhado não é ponto de interesse** (autor 02-12: "por que os aldeões tentam subir nos telhados, isso não pode acontecer, o telhado não é ponto de interesse"; ADR-066): o lugar a céu aberto sobre bloco artificial com queda em volta (`RoofDescent.onARoof`) nunca é origem do mapa de alcance nem célula alcançável, e por isso nunca vira acesso da mina nem destino de trabalho (`ReachMap.isRoof`). Candidata | 02-12 |

Das 75 às 109 são decisões do autor que já estavam no código sem número; foram registradas em 2026-10-22
(levantamento em `docs/research/2026-10-22-logicas-candidatas-a-regra.md`; a 108 e a 109 vieram do README).

---

### Regras provisórias

Regras que o autor declarou **temporárias** e vão sair.

| # | Enunciado | Por que existe | O que destrava a saída |
|---|---|---|---|
| 28 | ~~Barreira de teste~~ (**retirada em 10-06**, ADR-036 item 6): ~~só `plains_small_house_1`~~ (caiu em 09-09) e peça dispensada | Tornar as sessões comparáveis entre si | O planejador saber desistir de um objetivo (P1.1) |

**Enquanto a metade que resta valer:**
- A casa sobe com peças da barreira (playtest de 02-10: 16 de 69).
- `TEST BARRIER covered for N of M pieces` é a linha que mede.

---

### Regras emendadas

| # | Emenda | O que mudou |
|---|---|---|
| 27 | Emenda 1 (08-26) | Abriu substituição **só para pedra** na parede |
| 27 | Emenda 2 (08-26) | Estendeu para **madeira, tábua e pedra** |
| 3 | Emenda 1 (09-14) | A árvore não é exceção: o lenhador não corta bloco que pertença a estrutura protegida; consulta no plano e em cada quebra |
| 30 | Emenda 1 (09-14) | A colônia mantém 64 carvão e 64 minério de ferro bruto; demanda de obra soma ao piso |
| 1, 5 | Emenda (10-11) | **Teto geral do estoque:** nenhuma meta passa de 64 para bloco fabricado (bancada ou fornalha) nem de 256 para bloco cru, a não ser o que a obra aberta ainda pede (`StockCeiling`). Artesão sem tarefa ajuda a obra (`BuildHelper`) |
| 7 | Emenda (10-11) | A árvore cortada longe do bosque não é replantada lá: a muda vai para o bosque perto do baú do lenhador, que cresce até o dobro (`VillageGrove.takesTheSapling`) |
| 31 | Emenda (10-11) | Com nada maduro e nenhum canteiro vazio, o fazendeiro ara a terra **ao lado da roça existente**, com água a até 4 blocos, longe da rua e de obra, com semente nos baús (`FarmerTill`). Arar em qualquer lugar continua proibido |
| 31 | Emenda (10-28) | O canteiro novo é um **retângulo 9×9** em chão plano, ao lado da fazenda com 1 bloco de folga e alinhado a ela, com a **água na linha do meio** (posta quando ele abre); nunca por cima de fazenda que existe, de rua ou de obra; um canteiro aberto por colônia, até 2 por fazendeiro (`FarmPlots`, autor 10-28, jogo da 0.3.104: a roça crescia em manchas). As manchas aradas antes ficam |
| 26 | Emenda (10-11) | **Divisão por material:** madeira → carpinteiro; pedra, barro, terracota, fornalha → pedreiro; metal, vidro, gelo, neve → fundidor; tecido e corante → pastor; papel, livro, farinha de osso, feno → fazendeiro (`CraftFamily`). Carpinteiro e fundidor guardam 8 de cada item das plantas (`ItemStock`); flores, grama, bambu, cana (fazendeiro) e gelo, neve (fundidor) têm coleta (`PlantPatch`) |
| 51 | Emenda (10-11) | A peça que surge no baú surge **na quantidade toda** que a obra ainda pede (`BiomeConstructionSupply.askedByTheBuild`) |
| — | Decisão (10-11) | **Troca de ofícios desligada:** ninguém troca de ofício por ócio nem por desistência; a Regra 51 (15%) fica só como medida |
| 43 | Emenda (10-11; lotação trocada em 10-22 pela Regra 72) | **Pastor:** cercado com lugar primeiro (~~≤ 5 animais~~ um a cada 4 blocos de chão, Regra 72; cheio, outro cercado), pelo portão; sem cercado, a cerca mais perto; sem cerca, um poste novo ao lado da casa, com cerca do baú (`ShepherdPens`) |
| 14 | Emenda (10-11, 0.3.32) | A vaga do ajudante não é a tarefa da obra: com o construtor fora, o planejador abre outra para ele (`ConstructionPlanner.ensureTask`) |
| 51 | Emenda (10-11, 0.3.32) | ~~O fazendeiro com a roça descansando ajuda a obra~~ — **revogada em 13-10 pela Regra 59**: fazendeiro e pastor não ajudam a obra |
| 1, 5 | Emenda (10-11, 0.3.32) | Sem obra pedindo, a tora só vira tábua até o teto de 64 tábuas (`StockRules.logsToConvert`) |
| 51 | Emenda (10-11, 0.3.32) | Antes de surgir, o que a vila já tem em outro baú é **levado** ao baú da profissão (`ChestTransfer`); só surge o que não há em baú nenhum |
| 14 | Emenda (10-11, 0.3.32) | Obra que só tem até 4 peças sem apoio, depois de duas janelas de paciência, larga essas peças e fecha (`UnsupportedRelease`, linha `VC_UNSUPPORTED`) |
| 14 | Emenda (10-11, 0.3.32) | A obra que volta do save volta no giro em que foi levantada: das quatro orientações, a que mais casa com o que está de pé (`BlueprintPlacement.resumedBlueprintOf`) |
| 26 | Emenda (10-12, 0.3.33) | A cadeia da obra desce a receita também da peça sem recurso declarado (tijolos → tijolo assado → argila), até 3 degraus (`WorkMaterialRecipeNeeds`) |
| 7 | Emenda 2 (10-11) | O lenhador corta a árvore **mais perto dele** dentro do alcance da vila (a ordem centro → borda de 10-08 saiu) |
| 14 | Emenda (10-11) | **O construtor sempre começa a obra**, podendo receber ajuda ou não: a tarefa que o planejador abre é só dele; ajudante entra pela vaga do `BuildHelper`, a até 32 blocos (`HelperReach.mayStart`) |
| 29 | Emenda (10-11) | Aberta a escada, os ramais 1 a 3 abrem já e pulam a sala comum, que fica com o ramal zero (`Mine.skipTheSharedHall`) |
| 320 | Emenda de 27-11 (Regra 389, ADR-065) | No modo `vizinhanca`, a vizinhança relativa e a ponta que anda 1 bloco por dia saem: a malha de cidade liga as entradas por braços nos eixos e ramais retos, e o braço cresce pela volta sem lote |
| 186 | Emenda de 27-11 (Regra 390) | A sobra ao lado da linha só volta ao solo se a colônia a calçou e depois de 2 dias fora de toda linha, pelas mãos do Zelador ao lado da coluna |
| 242 | Emenda de 27-11 (Regra 390) | O caminho sem marca do grafo que o jogador pôs fica; a limpeza é do Zelador, um bloco por vez, com diário |
| 357 | Emenda de 27-11 (Regra 391) | O Zelador leva ao alvo uma coluna por passada, ao lado dela, e não mais 16 de longe; o vão entre as casas obedece ao plano |
| 141 | Emenda de 02-12 (Regra 393) | A primeira medida não move mais o centro quando ele está no sino; só a colônia sem sino ancorado ainda centra na caixa |
| 364 | Emenda de 02-12 (Regra 393) | O mod põe o sino que falta na vila, como a casa fundadora |

**As emendas nasceram do mesmo defeito:** a conta e o construtor
discordavam. A conta aceitava o substituto, a parede exigia o exato.
Duas correções foram feitas em 08-22 (a conta deixou de aceitar) e em
08-26 (a parede passou a aceitar). **A lição:** a conta e o consumidor
precisam **concordar**.

---

### Regras revogadas

A regra de arquitetura "a colônia não cria recurso" (`Construction-System.md`,
sem número nesta tabela) foi **retirada em 2026-09-30** — ADR-028. A 25 foi
**desfeita em 2026-10-06** — ADR-036 item 5. A 52 (uma roça por fazendeiro, 10-08) foi **substituída pela 67**
em 2026-10-13. Continua dela a posse: cada fazendeiro sem roça recebe a roça
sem dono mais perto do baú dele (`FarmOwners`, `VillageFarms`).

---

### Decididas em 2026-10-02 (estudo de profissões)

Do `docs/research/2026-10-02-melhorias-profissoes-vida-natural.md`, o autor:
recusou a pausa e a chuva (18-e1); trocou a ferramenta fixa pela melhor do baú
(2-e1, 37-e1); fixou que a fome não pesa no trabalho (46) e que ninguém envelhece
(47); limitou o recolher do chão ao que a obra espera (48); deu a ordem das obras
(49); e fez do tempo dos aldeões o critério de toda verificação (50).

---

### Regras que faltam decidir

Nenhuma. A última, P0.7 (pedra como solo de lote), foi aceita pelo autor em 07-10 (ADR-039 F1):
o código já tratava todo bloco sólido como solo desde 15-09 (`LotGround.isLotGround`).

<!-- REGRAS:FIM -->

## Blocos do mod

Todos os blocos aparecem no criativo (bancadas em "Blocos funcionais", ao lado
das estações Vanilla) e têm receita para o jogador fabricar. Quebrados, devolvem
o próprio bloco.

### Bancadas de ofício

Cada bancada é a estação de trabalho de uma profissão: atrai o aldeão para o
ofício, funciona para o jogador como a estação Vanilla equivalente, ilumina
como uma tocha (luz 14) e **dobra a produção** do titular que trabalha perto
dela. Receita de todas: ouro, diamante e ouro em cima; a estação Vanilla do
ofício no meio; ouro nos dois cantos de baixo (4 lingotes de ouro e 1 diamante).

Só por estar na vila, cada bancada liga **passivas** (Regra 132). Shift+clique
em qualquer uma abre no chat o **painel** do ofício: os titulares, o estado de
cada um na cor do nome, a tarefa, há quanto tempo esperam, a obra aberta (no
construtor) e as passivas ligadas.

| Bloco | Estação na receita | Para o jogador funciona como | Passivas na vila (Regra 132) |
|---|---|---|---|
| Bancada do Carpinteiro | mesa de trabalho | mesa de trabalho | ferramenta e arma que o jogador fabrica na vila saem com 1 encantamento sorteado; repara aos poucos a ferramenta de quem está a até 8 blocos |
| Cortador do Pedreiro | cortador de pedra | cortador de pedra | tapa um buraco de rua por minuto a até 32 blocos; a cada 4 pedregulhos minerados, 1 a mais |
| Forja do Ferreiro (fundidor) | alto-forno | fornalha de verdade | fornalhas, alto-fornos e defumadores a até 32 (também os do jogador) com o dobro da velocidade; restaura armadura a até 8; armadura fabricada na vila sai encantada |
| Bancada do Lenhador | mesa de trabalho | mesa de trabalho | mudas a até 32 blocos crescem mais rápido |
| Bancada do Fazendeiro | composteira | composteira | a roça a até 24 blocos ganha um passo de crescimento; a sobra dos baús (sementes acima da reserva, folhas) vira farinha de osso |
| Bancada do Pastor | tear | tear | abaixo da meta, um par cruza sozinho a cada 10 min (a até 36); lã volta mais rápido; o que os animais derrubam vai para os baús; o abate rende o dobro de carne e couro |
| Bancada do Construtor | andaime | mesa de trabalho | a obra a até 48 blocos assenta 1 bloco a mais por minuto; o material da obra guardado em outros baús vem para o baú do construtor |
| Bancada do Mineiro | cortador de pedra | mesa de trabalho | nenhum monstro nasce na mina (até 64 blocos da entrada, abaixo dela); ferro, cobre, carvão, ouro, lápis e redstone rendem o dobro; diamante, esmeralda, ametista e quartzo rendem +1; 1% de chance de soltar uma ferramenta de ferro, ouro ou diamante |

### Outros blocos

| Bloco | Como se obtém | O que faz |
|---|---|---|
| Tocha da Colônia | 4 tochas em volta de 1 lingote de ouro → 4 tochas | Mesmo formato da tocha do jogo, com cabeça de chama laranja de 3 pixels e o centro claro, sobre o cabo marrom; vai no chão ou na parede, como a tocha comum, com luz 15; acende um anel de luz invisível em volta (área clara cerca de 3 vezes maior) e impede que monstro nasça sozinho a até 30 blocos. O carpinteiro sem tarefa a põe sozinho, sem custo, ao lado dos caminhos escuros da vila (Regra 127) |
| Caminho de Areia | pá na areia, como o caminho de terra | Igual ao caminho de terra do jogo, na cor do arenito; é o caminho das vilas do deserto (Regra 73) e volta a ser areia quando algo sólido o cobre |

## Construções e biomas

O catálogo profissional está em
`src/main/java/com/villagecolony/fabric/work/HousePlans.java` e é validado
contra os nomes reais do Minecraft 1.21.1. As famílias permitidas são:

- Planície: casas, oficinas, fazendas, currais, estábulos e lampião.
- Deserto: casas, oficinas, fazendas, currais e lampião.
- Savana: casas, oficinas, fazendas, currais e lampião.
- Taiga: casas, oficinas, fazendas, curral e lampião.
- Tundra nevada: casas, oficinas, fazendas, currais e lampião.

O armazém do mod tem uma versão por estilo de bioma, nasce sempre do solo
para cima e não leva folhas nem alçapões (Regra 115). Toda obra nova é
afastada no mínimo 3 blocos de outra construção (Regra 124) e ganha o chão
nivelado em volta (Regra 131).

O detalhe dos IDs e a regra da estrutura própria estão em
[`src/main/resources/data/villagecolony/structure/houses/README.md`](src/main/resources/data/villagecolony/structure/houses/README.md).

## Instalação

Requisitos: Minecraft Java 1.21.1, Fabric Loader compatível, Fabric API e
Java 21. Coloque o JAR e a Fabric API na pasta `mods`, no servidor e em cada
cliente: o mod registra blocos e itens próprios (as bancadas), que um cliente sem
ele não conhece. Um cliente sem o mod entrando num servidor com ele ainda não foi
testado. No cliente, o mod liga as sobreposições de profissão e de obra, e o Mod Menu
(opcional) abre a tela de regras de profissão — mudar regras exige operador
nível 2.
Use um mundo de teste: o mod corta árvores, minera e coloca blocos no mundo.
O que o mod grava no computador, como conferir o SHA-256 do JAR e como reportar
uma falha estão em [`SECURITY.md`](SECURITY.md).

## Comandos e dados de análise

### Todos os comandos do mod

Todo comando começa por `/vc` e responde sobre a vila em que você está (a busca ignora a altura). Os de **jogador**
funcionam para qualquer um; os de **operador** pedem permissão de operador (nível 2, `/op <nome>` ou um mundo com
comandos ativados).

**Comandos de jogador**

| Comando | O que faz |
|---|---|
| `/vc log` | Mostra a situação da vila: prioridade das obras, felicidade, **estado agora** (quem está no ofício, ajudando ou travado, com os travados nomeados; estoque e baús cheios; obra aberta; tarefas; mina; ruas; bancadas e animais), atividades recentes, o que a obra espera e a cadeia que a traz, alcance a pé, tempo dos ofícios na última janela de 5 min (Regra 51) e esperas longas |
| `/vc bioma` | Mostra o boletim do bioma (estilo, camas, aldeões, lotes e recusas, peças que surgiram, ofícios acima da Regra 51) e o mesmo retrato completo do `/vc log` |
| `/vc bioma nota <texto>` | Anota uma observação sua, com posição e bioma, no log (`VC_BIOME_NOTE`) e no arquivo de análise do mundo. É a melhor forma de contar o que você viu: cada nota vira um achado na próxima análise |
| `/vc dados` | Grava agora o retrato completo da vila no arquivo de análise e diz onde ficou |
| `/vc blocos` | Mostra a tabela de blocos da vila (Regra 342): classe (cru, fabricado, vila, especial), reserva, estoque nos baús e quanto a obra pôs, esperou e viu surgir hoje. Os mais movimentados vêm primeiro, e em vermelho o que está abaixo da reserva |
| `/vc salvar` | **Salva todas as análises de uma vez** (Regra 346): inclui a lista completa de blocos, mina, obras, último grafo, tempo de trabalho e eventos registrados desde que o mundo abriu. O arquivo fica em `<mundo>/villagecolony/analytics/snapshot-AAAAMMDD-HHMMSS.txt`. Use no fim de cada jogo, antes de sair |

**Comandos de operador**

| Comando | O que faz |
|---|---|
| `/vc grafo modo` | Mostra qual modo do grafo de ruas está ligado neste mundo (Regra 318) |
| `/vc grafo modo <atual\|regioes\|vizinhanca>` | Liga outro modo do grafo de ruas: `atual` (o de sempre, padrão), `regioes` (refaz só os quadrados de 16 × 16 que mudaram) ou `vizinhanca` (liga as entradas vizinhas por A* com custo de terreno). Trocar refaz o grafo na releitura seguinte |
| `/vc mae obra <modelo>` | Pede uma construção do catálogo (modelo do mod ou estrutura Vanilla) na fila do construtor, com a pegada centrada em você e a frente para onde você olha (ADR-046, Regra 213). O nome do modelo tem sugestão com Tab |
| `/vc mae obra <modelo> <0-3>` | O mesmo, com a rotação escolhida (0 a 3, de 90 em 90 graus) |
| `/vc mae obra <modelo> busca` | O mesmo, num lote livre e nivelado perto de você |
| `/vc mae obra <modelo> fora` | O mesmo, num lote fora da vila original, perto de você |
| `/vc mae estado` | Lista as obras pedidas que estão em andamento |
| `/vc mae parar` | Encerra a obra pedida em andamento (a tocha das almas, Regra 108, faz o mesmo) |
| `/vc mae mostrar ligar\|desligar` | Liga ou desliga o desenho dos caminhos que a vila guarda (Regras 176 e 234): amarelo, laranja ou roxo conforme o modo do grafo, e verde o trecho travado. Só para desenvolvimento |
| `/vc mae reler` | Relê agora o caminho da vila (o grafo de ruas), sem esperar a releitura do ciclo |

**O retrato da vila (`VC_STATE`).** A cada 5 minutos, por vila com jogador perto, o mod registra num
JSON só:

- dia e hora do jogo, MSPT do servidor, bioma, estilo e tamanho da vila;
- aldeões, ofícios, camas, encalhados, e quantos estão no ofício, ajudando, travados, à toa ou fora do
  expediente (Regra 129), com os travados nomeados;
- tempo de cada ofício na última janela e a parte da Regra 51;
- estoque por grupo, número de baús, quanto estão cheios e se pedem armazém;
- obras prontas, obra aberta (estado, peças que faltam e de lado), lotes aceitos e recusas;
- tarefas abertas por tipo e quantas têm dono;
- mina (altura do nível, níveis abaixo da boca, posições cavadas);
- colunas de rua, bancadas presentes e animais por espécie.

O registro sai no log como `VC_STATE` e fica, junto das notas, em
`<mundo>/villagecolony/analytics/AAAA-MM-DD.jsonl` — uma linha por registro, com o instante real
(`at`) para cruzar com o Spark. O arquivo fica com o mundo entre sessões e versões, e cada registro
traz `schema` e `mod`, para comparar versões.

Relatórios (rodar depois de jogar):

```bash
python scripts/state_report.py
```

```bash
python scripts/time_ledger.py
```

```bash
python scripts/action_report.py
```

O `state_report.py` lê os arquivos de análise de todos os mundos da instalação de teste (ou os arquivos e
logs passados) e mostra, por colônia:

- o período e a versão do mod;
- a evolução de aldeões, ofícios e obras por hora;
- o enchimento dos baús e os travados;
- a média da Regra 51 por ofício;
- o MSPT;
- as notas do jogador.

Os outros relatórios:

| Script | O que mostra |
|---|---|
| `time_ledger.py` | O tempo por ofício (`VC_TIME`) |
| `spark_decode.py` | Resumo de um perfil do Spark baixado |
| `save_read.py` | Grafo e mapa do save, sem abrir o jogo |
| `gametest_focus.py` | Roda só algumas classes de GameTest |
| `action_report.py` | O diário de ações por aldeão, com os motivos de recusa |
| `cost_ledger.py` | O custo por fase do ciclo (`VC_COST`) |
| `supply_report.py` | O que surgiu sem um ofício obter (`VC_SUPPLY`) |
| `biome_report.py` | O boletim por bioma (`VC_BIOME`) |
| `stock_report.py` | Reservas de bloco e travas de cru (`VC_BLOCKS`, `VC_KEEP`): o que subir, descer ou tirar |
| `game_report.py` | **O relatório único do jogo:** roda todos os outros e põe no topo os achados mais graves, a começar pelo que o jogador insistiu (Regras 344 e 345) |
| `task_report.py` | Cada tarefa pelo número: tempo até começar, até a 1ª peça e até o fim; por que foi solta |
| `villager_timeline.py` | O dia de cada aldeão: parte de cada estado e os trechos parados mais longos, com lugar e motivo |
| `flow_report.py` | O balanço dos itens nos baús (`VC_FLOW`): entrou, saiu, recusado e o que mudou por fora |
| `player_report.py` | A interferência do jogador: o que ele mexeu, quem desfez quem e as reafirmações a corrigir |

## Desenvolvimento e verificação

### Skills do projeto

Os perfis de trabalho e as skills utilizadas neste repositório estão em
`AGENTS.md`. A matriz operacional é:

- `fabric-development` para código Fabric e integração com Minecraft 1.21.1.
- `minecraft-villager-systems` e `minecraft-code-research` para profissão,
  rotina, caminho, estoque e diagnóstico de aldeões.
- `minecraft-testing` para testes unitários e GameTests.
- [`vc-log-driven-fix`](.agents/skills/vc-log-driven-fix/SKILL.md) para diagnosticar falhas com recortes de log, apresentar opções ao autor e verificar a correção escolhida.
- `minecraft-resource-pack` e `minecraft-world-generation` só quando a tarefa for
  textura ou geração de mundo.
- Skills fora do escopo de um mod Fabric (Paper, servidor, datapack, multiloader…)
  saíram em 2026-10-31 e estão guardadas em `docs/archive/skills/`.
- Auditoria (2026-10-10): `java-architecture-review`, `java-static-analysis`,
  `minecraft-performance-profiling`, `fabric-persistence-migration` e
  `git-workflow-audit`. Origem e uso em
  [`docs/technical/avaliacao/agent-setup.md`](docs/technical/avaliacao/agent-setup.md).

Os perfis Codex são `village-quick` (consulta), `village-audit` (diagnóstico),
`village-dev` (implementação comum) e `village-max` (mudança entre subsistemas).

### Fechamento de entrega

Use as palavras-chave **FECHAR-RAPIDO** e **REGISTRO-RELEASE** ao pedir este
fluxo ao agente. Os comandos locais equivalentes são:

```powershell
python scripts/release_workflow.py fechar-rapido
python scripts/release_workflow.py registro-release --jar build/libs/village-colony-X.Y.Z.jar --output release-evidence.md
```

`FECHAR-RAPIDO` só confere e relata: não altera documentos. `REGISTRO-RELEASE`
exige [`docs/releases/vX.Y.Z.md`](docs/releases/README.md), recusa evidência
pendente e gera a seção que o workflow do GitHub inclui na descrição da release.
O PR continua responsável pela revisão humana de README, STATE e CHANGELOG.

```powershell
./gradlew.bat test
./gradlew.bat build
./gradlew.bat runGametest
./gradlew.bat pitest
./gradlew.bat javadoc
python -m unittest discover -s tests
```

### Sentinela Local

**Sentinela Local** é nome oficial da varredura manual. Para pedir a execução
completa ao Codex, use `rodar Sentinela Local`; ela usa o perfil `full`. O
Sentinela não roda no login, não agenda tarefas e não altera o CI. Cada chamada
preserva logs, XMLs e um resumo em
`reports/test-runs/<UTC-id>/`.

```powershell
python scripts/test_lab.py quick --dry-run
python scripts/test_lab.py fast --only unit,property --repeat 100
python scripts/test_lab.py full --budget-minutes 120
python scripts/test_lab.py longo
python scripts/test_lab.py --list
python scripts/test_lab.py quick
python scripts/test_lab.ps1 fast --repeat 3
python scripts/test_lab.py full
python scripts/test_lab.py --resume 20261101T120000Z
python scripts/sentinel_analysis.py
```

### Aplicativo Windows

Abra [`Sentinela/Abrir-Sentinela.cmd`](Sentinela/Abrir-Sentinela.cmd) por duplo
clique. A janela configura perfil, suites, repetições, limite seguro, simulação
e retomada; mostra a saída ao vivo e abre `reports/test-runs/`. Ela chama o mesmo
`scripts/test_lab.py`, não usa IA, não agenda nada e não altera CI. Requer
Python 3.9+ com Tkinter.

Tutorial completo: [`Sentinela/TUTORIAL.md`](Sentinela/TUTORIAL.md). Alterações
no Sentinela atualizam esse tutorial no mesmo commit.

- `quick`: JUnit e propriedades jqwik.
- `fast`: `quick` mais GameTests em servidor.
- `full`: `fast` mais auditoria GameTest e PIT.
- `longo`: simulação sem jogador de 3 dias de jogo em planície, deserto e taiga (`scripts/biome_sim.py`, semente
  fixa) e comparação com a linha de base `docs/testing/sim-baseline.json` (`scripts/sim_gate.py`): trabalho,
  travado, obras, mudanças do grafo, partes soltas, blocos surgidos e encalhes por dia. Indicativo: marca o que piorou e
  o que melhorou, e só reprova com `--strict` (a mesma semente varia muito entre rodadas).

Os casos MAE de elegibilidade, proteção, interrupção e persistência entram nas
suites `unit` e `gametest` existentes. Comandos focados e limites constam no
[tutorial](Sentinela/TUTORIAL.md#segurança-mae--fases-1-e-2).

Se uma suite falhar em uma repetição e passar em outra, o resumo é
`UNSTABLE` e o comando sai não zero. GPU não acelera estas suites de servidor;
uma futura camada visual de cliente precisa de validação Fabric separada.

O resumo e `dashboard.html` mostram duração, casos XML, falhas agrupadas,
testes lentos e até 50 execuções locais. `--only unit,property` escolhe suites
do perfil. `--budget-minutes 120` termina a suite corrente e registra
`INTERRUPTED` antes de iniciar outra. `--resume <UTC-id>` executa somente as
suites ainda não registradas. A cópia de
artefatos compara todos os arquivos internos, impedindo que um XML atualizado
seja omitido porque o diretório pai conservou o mesmo horário. O script exige
Python 3.9+; o wrapper `test_lab.sh` requer Git Bash, WSL ou outro shell POSIX
e escolhe `python3` ou, na ausência dele, `python`.

`analisar Sentinela Local` executa somente `scripts/sentinel_analysis.py`.
Ele lê execuções já preservadas e cria `reports/sentinel-analysis/<UTC-id>/`
com JSON, Markdown e painel HTML. Não chama Gradle. Durante uma nova execução,
o Sentinela registra CPU, RAM e memória dos processos Java; GPU NVIDIA é
opcional e aparece como indisponível quando `nvidia-smi` não existe.

O build exige Java 21 (`JAVA_HOME` apontando para um JDK 21).

Cobertura: `test` gera `build/reports/jacoco/test/html` (unitários) e
`runGametest` gera `build/reports/jacoco/gametest/html` (bateria de jogo, que
é quem exercita a camada `fabric`).

Verificação de 2026-11-13 (0.4.74, avaliação de qualidade), pelo Sentinela
(`python scripts/test_lab.py fast`) na `main` em `ac2f1977`:

- 1782 testes unitários: aprovados (22 saíram com as classes sem uso retiradas em 13-11) (`test`, com ArchUnit, Error Prone e o teto
  de 500 linhas por arquivo).
- 155 testes Python: aprovados (o CI instala o `nbtlib` e o `pillow` para os
  testes das versões do armazém e dos mapas).
- 1112 GameTests: todos aprovados numa bateria; em outras duas no mesmo commit
  caiu um instável diferente em cada. Os instáveis declarados estão no
  `STATE.md` e em `docs/behavioral-tests/known-failures.md`. O `runGametest`
  começa cada bateria com o mundo de teste apagado, como o CI.
- Regras 33 e 47: sem teste próprio (`scripts/rule_coverage.py`).
- Mutação (PIT, pacote `core`): 85,2% no CI do mesmo commit (limiar 85%).
- CI do GitHub ("Build and test"): a `main` exige esse check para mesclar.

Para refazer: `scripts/audit/check-tests-green.sh --runs 3` e
`scripts/audit/check-mutation-threshold.sh --run` (ver
[`scripts/audit/README.md`](scripts/audit/README.md)).

## Estado e nota da auditoria

Auditoria técnica de 2026-10-10: nota global **6,9/10** (12 dimensões); pela
régua reprodutível da [`METODOLOGIA`](docs/technical/avaliacao/METODOLOGIA.md),
conceito **B**. Resumo, riscos e ganhos rápidos em
[`EXECUTIVE-SUMMARY.md`](docs/technical/avaliacao/EXECUTIVE-SUMMARY.md); fila
priorizada em [`ACTION-QUEUE.md`](docs/technical/avaliacao/ACTION-QUEUE.md) e no
[`TODO.md`](TODO.md).

Os maiores riscos medidos: a Regra 51 reprovada em jogo (P0), um save com uma
entrada malformada que faz o mundo abrir sem colônias (P1) e o ciclo da colônia
sem versão gravada (P1). A regressão de alternância de obras citada pela
auditoria de 2026-09-21 não se reproduz mais na bateria: o teste dela passa,
mas falta a prova em jogo. O retrato de 09-21 está em
[`docs/archive/technical/Project-Audit-2026-09-21.md`](docs/archive/technical/Project-Audit-2026-09-21.md),
e o de 10-10 em
[`docs/archive/technical/Project-Audit-2026-10-10.md`](docs/archive/technical/Project-Audit-2026-10-10.md).

## Produção futura

O que já está decidido ou estudado e ainda não foi feito — o detalhe e a ordem
ficam no [`TODO.md`](TODO.md), seção "Produção futura":

- **Configuração por mundo e por colônia** (R-153/154 do estudo v2): desenho
  pronto em
  [`docs/research/2026-10-22-desenho-configuracao.md`](docs/research/2026-10-22-desenho-configuracao.md)
  — arquivo JSON na pasta do mundo, comando `/vc config`, 14 ajustes com faixa
  segura. Decisões do autor tomadas; falta implementar.
- **O resto do estudo "Regras v2"**, avaliado ponto a ponto em
  [`docs/research/2026-10-22-avaliacao-regras-v2.md`](docs/research/2026-10-22-avaliacao-regras-v2.md):
  contrato explícito de tarefa (R-047), estados de disponibilidade de recurso
  (R-019) com invalidação por evento (R-021/R-027), bateria de escassez (R-158),
  e os sistemas grandes ainda sem decisão — área protegida pelo jogador (R-035),
  transporte físico de itens (R-140 a R-142) e itens de outros mods (R-026).
- **Pendências de jogo**: o percurso dos mineiros até a mina do lago no deserto
  e as peças de ardósia que o armazém pede no deserto.

## Documentos de entrada

- [`CLAUDE.md`](CLAUDE.md): regras para trabalhar no repositório.
- [`STATE.md`](STATE.md): estado vivo e pendências de playtest.
- [`TODO.md`](TODO.md): backlog canônico, com a produção futura.
- [Falhas e prioridades de 01-11-2026](docs/audit/2026-11-01-falhas-priorizadas.md):
  problemas conhecidos, urgência e evidência; [plano aprovado](docs/technical/Plano-playtest-2026-11-01.md).
- [`docs/RULES.md`](docs/RULES.md): todas as regras do autor (fonte da tabela
  acima).
- [`CHANGELOG.md`](CHANGELOG.md): o que mudou em cada publicação.
- [`SECURITY.md`](SECURITY.md): o que o mod faz no computador, build verificado e
  como reportar falha.
- [`docs/decisions/`](docs/decisions/): decisões arquiteturais.
- [`docs/behavioral-tests/`](docs/behavioral-tests/): estratégia e falhas de
  GameTest.
- [`docs/technical/avaliacao/`](docs/technical/avaliacao/): auditoria técnica
  atual e avaliações pela régua.

Licença MIT. Feito para Minecraft 1.21.1 com Fabric.
