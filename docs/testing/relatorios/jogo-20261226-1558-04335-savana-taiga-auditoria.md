# Auditoria do jogo da 0.4.335 (26-12, 15:58 a 17:06, savana e taiga no morro)

## Nota: 76 na savana e 68 na taiga

| Parte | 0.4.332 taiga | 0.4.332 neve | 0.4.335 taiga | 0.4.335 savana | Vale |
|---|---:|---:|---:|---:|---:|
| Terreno | 11,6 | 9,4 | 20,7 | 21,2 | 25 |
| Aldeões | 16,1 | 17,2 | 13,8 | 18,0 | 30 |
| Vila | 11,4 | 12,1 | 11,0 | 12,9 | 15 |
| Peso no jogo | 6,6 | 8,5 | 8,8 | 8,3 | 10 |
| Blocos com origem | 2,8 | 3,0 | 0,0 | 2,7 | 5 |
| Notas do autor | sem notas | sem notas | 13,5 | 13,5 | 15 |
| **Nota** | **57** | **59** | **68** | **76** | 100 |

Na 0.4.332 não houve notas do autor. Sem essa parte, para comparar igual com igual: **taiga 57 → 64; savana 70 (0.4.329) → 74.**

**A nota da taiga é generosa.** A régua não mede a mina. Ela só vê o efeito dela no tempo perdido. Uma vila sem pedra por 9 dias não está em 68 para quem joga.

### O que piorou

| Medida | Antes | Agora | Causa |
|---|---:|---:|---|
| Tempo perdido, taiga | 26,1% | 40,8% | a mina parou no primeiro minuto e a falta de pedra parou quatro ofícios |
| Mineiro perdido, taiga | 8% | 96% | a mesma |
| Obras prontas por dia, taiga | 1,66 | 1,30 | construtor sem pedregulho 506 vezes |
| Blocos surgidos por aldeão e hora, taiga | 66 (estimativa) | 153,9 | farinha de osso: 4.576 |
| Pedra reposta sem produção, taiga | sem caso | 251 | a vila repõe o que a mina não traz |
| Paradas por aldeão e hora | 4,1 taiga | 4,2 taiga; 5,6 savana | na savana, construtor e moradores sem ofício |
| Chão da savana a que se chega a pé | 92,2% (0.4.329) | 91,5% | nasceu com 91,1%: é do lugar |

### O que melhorou

| Medida | Taiga, começo | Taiga, fim | Savana, começo | Savana, fim |
|---|---:|---:|---:|---:|
| Degrau de 2 perto das casas | 3,3% | 1,6% | 3,2% | 0,4% |
| Degrau maior que 2 perto das casas | 1,6% | 0,8% | 1,6% | 0,3% |
| Construções ligadas a pé | | 13 de 13 | | 25 de 25 |

- Na 0.4.332 o degrau maior que 2 **subiu** nos dois mundos. Agora caiu à metade na taiga e a um quinto na savana.
- Busca de árvore: de até 138 s de servidor numa janela para no máximo 0,7 s.
- Tempo perdido na savana: 18%.

## Resumo para o jogador

- **A mina da taiga morreu no primeiro minuto.** A escada encontrou uma caverna. A casca só é posta em volta do bloco que o mineiro quebra, e numa caverna não há bloco para quebrar. A escada ficou sem chão e sem parede, e o mineiro não conseguiu passar.
- **A vila tentou de novo 152 vezes, do mesmo jeito, e nunca consertou.** O conserto automático existe, mas a cada nova tentativa ele esquece até onde a escada já foi cavada e confere zero degraus.
- **Na savana a mina funcionou.** Desceu quatro níveis, até y=-28, com a casca inteira. A escada de lá não cruzou caverna.
- **Sem pedra, a vila da taiga parou em cascata:** fundidor, carpinteiro, pedreiro e construtor.
- **A grama da nota é da plantação grande, não do curral.** 74 canteiros da savana ainda estão tapados por mato, e por isso sem planta.
- **O terreno foi o que mais melhorou**, nos dois mundos.

## Fontes e cobertura

- Versão 0.4.335 confirmada nos dois mundos, jogados um depois do outro. Logs inteiros, sem erro nem queda do mod.
- Tempo acelerado com `/tick`. Minutos abaixo são de jogo, não de relógio.
- Conferência da mina e das plantações feita bloco a bloco no mundo salvo, com a planta calculada pelo próprio código (`MineShaft.positionAt`).

| | Savana | Taiga |
|---|---|---|
| Mundo e vila | `Novo mundo`, `f364761d` | `Novo mundo (1)`, `8a24fb39` |
| Tempo de jogo | 194 min, dia 12 | 154 min, dia 9 |
| Aldeões no fim (com ofício) | 42 (18) | 21 (12) |
| Construções prontas | 25 | 13 |
| Mortes | nenhuma | 1 pastor, em arbusto de bagas doces |

## Notas do autor

| Lugar | Nota | Veredito |
|---|---|---|
| Taiga, 711, 84, -238 | "a casca da mina não funcionou, ela deve existir em volta de todo grafo da mina, permitindo sempre o mineiro percorrer ela" | **Confirmada.** É o ponto exato em que a escada entrou na caverna. Achado 1 |
| Savana, 78, 72, 149 | "a criação do curral grande deve limpar a grama existente no terreno" | **Confirmada, noutra construção.** O lugar é a plantação grande (73 a 88, 144 a 159). O curral grande fica em 110, 70, 111. Achado 2 |

## Achados

1. 🔴 **P0. A escada da mina não ganha casca na caverna, e a retomada não conserta.**
   - 16:42:34, a mina começa. 16:42:55, `hit stone with nowhere to stand - the branch ends here` e `closed its stair before the hall`. A segunda frase aparece 152 vezes até o fim.
   - **No mundo salvo:** do corte 207 ao 332 a escada está aberta para a caverna. Do 225 ao 278, em altura 80, os três blocos de piso de cada fileira são vazio, e quase todas as paredes também. A caverna volta a cruzar o salão do nível, em altura 68, do corte 486 ao 620.
   - **Causa 1:** `MinerHands` põe a casca (`MineShell.wrap`) só em volta da pedra quebrada. A célula que já é ar é pulada por `MineCuts.nextCut`, sem casca. A travessia de caverna (`MineCaveCrossing`, Regra 633) só vale para galeria.
   - **Causa 2:** `Mine.retryTheStair` volta o cursor a 0. `MineStairKeeper.check` confere só o que está antes do cursor, e roda logo no início da tentativa: confere zero degraus. A próxima conferência só pode vir 200 tiques depois, e a tentativa acaba antes. `MineCeilings` usa o mesmo cursor. O log concorda: a última `VC_MINE_STAIR_CHECK` é de 16:42:50, antes da primeira retomada.
   - **Savana, para comparar:** nos cinco lances, 3.178 células, todo o piso está firme. Os vãos que sobram na parede são a boca, a céu aberto, as ligações entre os lances e a ponta do fundo.
2. 🟠 **P1. Mato sobre canteiro já arado não é de ninguém.**
   - Canteiros tapados no fim: 3, 48 e 23 na savana (mais 1 dente-de-leão), de 576. O autor tirou cerca de 39 à mão na primeira plantação, e o trigo nasceu ali logo depois. Taiga: 0 de 384.
   - **Causa:** `CropPatch.isEmptyPlot` exige ar em cima da terra arada. `LargeFarmBeds.isFallowBed`, que tira o mato, só olha terra e grama. Terra arada com mato em cima escapa das duas.
   - `SitePreparation.clear` limpou 99 plantas ao abrir a obra. Quem traz o mato de volta entre a limpeza e a terra arada não ficou provado. Numa das três, o plano de alturas repôs 62 tufos no terreno antes da obra.
3. 🟠 **P1. Uma mina parada para a vila inteira.** Fundidor bloqueado 59% do expediente, carpinteiro 33%, pedreiro 26%, construtor 506 vezes `no material`, sempre pedregulho. Não há segunda fonte de pedra: `MineWaiting` só oferece níveis prontos, e não havia nenhum.
4. 🟡 **P2. Adultos sem ofício.** Na savana, 32 adultos e 18 com ofício no fim. São 14 adultos parados.
5. 🟡 **P2. O plano de alturas desfaz o que o jogador preenche.** O autor fez 2.088 mudanças na savana. O plano tirou 236 blocos de grama e 41 de caminho que ele tinha posto. A linha é `VC_PLAYER_UNDO`, que só registra.
   **Correção de 26-12:** a leitura acima está invertida. `VC_PLAYER_UNDO` diz que o jogador mexeu no que o mod tinha feito; quem marca o mod desfazendo o jogador é `VC_MOD_OVERRIDE`. O caso real, visto no diário de blocos do jogo da 0.4.335, é o preparo do lote: ele cortou cinco blocos de grama do jogador e depois recusou a obra (Regra 771).
6. 🟡 **P2. Areia do fundidor da taiga.** 23 buscas sem achar areia, 697 s bloqueado.
7. 🟡 **P3. Pastor da savana `08512586`** soltou 14 de 22 tarefas de lã. Pastores andam 66% do expediente nos dois mundos.
8. 🟡 **P3. Resgates.** 16 na savana e 2 na taiga. Na savana, 7 foram de noite sem caminho para casa; 6 desses 7 são dos dois mineiros, que têm cama no bunker da mina. Dois moradores foram levados à cama do mesmo ponto, 57, 77, 178 e 179, a dois blocos dela, com caminho que não seguiram: é o que falta olhar da Regra 743.
9. ⚪ **Morte por arbusto de bagas doces**, 641, 81, -122, taiga. Não provei se foi o caminho do mod que o levou até lá.
10. ⚪ **Golens e aldeões na água:** 34 resgates na savana, nenhum na taiga.

## Trabalho das profissões

Parte do expediente: trabalho / andando / perdido. Perdido é ócio, bloqueio e falha. O resto é "sem pedido".

| Profissão | Taiga 0.4.332 | Taiga 0.4.335 | Savana 0.4.335 | Perdido na savana da 0.4.329 |
|---|---:|---:|---:|---:|
| Construtor | 45 / 22 / 33% | 28 / 28 / **44%** | 47 / 17 / 37% | 36% |
| Carpinteiro | 19 / 16 / 20% | 41 / 14 / **39%** | 26 / 6 / 16% | 13% |
| Fazendeiro | 32 / 40 / 28% | 85 / 14 / 1% | 42 / 54 / 4% | 1% |
| Zelador | 20 / 59 / 21% | 8 / **85** / 7% | 21 / 57 / 22% | 21% |
| Lenhador | 9 / 40 / 52% | 17 / 52 / 32% | 16 / 64 / 20% | 21% |
| Pedreiro | 19 / 14 / 23% | 27 / 12 / 30% | 33 / 9 / 12% | 4% |
| Mineiro | 63 / 29 / 8% | **3 / 1 / 96%** | 68 / 26 / 7% | 9% |
| Pastor | 22 / 63 / 15% | 15 / 67 / 17% | 12 / 66 / 11% | 39% |
| Fundidor | 11 / 11 / 42% | 21 / 17 / **62%** | 11 / 12 / 14% | 12% |

### O que cada ofício produziu

| Profissão | Savana (194 min) | Taiga (154 min) |
|---|---|---|
| Construtor | 2.693 blocos postos, 32 de 35 obras fechadas | 1.226 blocos, 19 de 23 |
| Carpinteiro | 744 de 747 pedidos (3 pessoas) | 207 de 208 |
| Fazendeiro | 2.678 colheitas, 3.848 farinhas de osso (3 pessoas) | 2.377 colheitas, 4.756 farinhas (2 pessoas) |
| Zelador | 975 nivelamentos, 858 caminhos (2 pessoas) | 81 nivelamentos, 473 caminhos |
| Lenhador | 324 toras derrubadas, 11 de 20 pedidos (2 pessoas) | 38 derrubadas, 11 de 15 |
| Pedreiro | 225 de 225 | 152 de 153 |
| Mineiro | **9.855 pedras** | **185 pedras, 0 de 29 pedidos** |
| Pastor | 218 tosquias, 10 de 29 | 55 tosquias, 4 de 21 |
| Fundidor | 91 de 97 | 67 de 94 |

- **Os 85% de trabalho do fazendeiro da taiga enganam.** São duas farinhas de osso para cada colheita, e a farinha surge sem produção.
- O terceiro mineiro da savana foi contratado 15 s antes do fim. O `[TRAVADO]` do retrato é dele, e não da mina.
- Obras: 2,26 por dia na savana e 1,30 na taiga.

### Onde o tempo da taiga se perdeu

| Quem | Esperando | Segundos |
|---|---|---:|
| Mineiros | pedregulho, carvão e ferro que a mina não dava | 3.032 |
| Fundidor | pedra | 1.705 |
| Pedreiro | tijolo de pedra | 1.100 |
| Carpinteiro | mesa de ferraria (ferro) | 983 |
| Fundidor | areia | 697 |
| Carpinteiro | tocha (carvão) | 435 |

### Para ficarem mais ativos

1. **Mineiro:** com a escada fechada, tirar pedra exposta fora da vila até a mina voltar.
2. **Zelador, pastor e lenhador:** andam de 51% a 85% do expediente. Juntar tarefas vizinhas numa saída só.
3. **Sem ofício:** abrir vaga de lenhador e Zelador para os 14 adultos parados da savana.
4. **Pedreiro e carpinteiro da savana:** 46% e 52% sem pedido. Adiantar peças da próxima obra.

## Terreno

Medido por `scripts/terrain_evolution.py`, até 16 blocos das construções, nas quatro direções em que se anda.

- **Savana: melhorou.** 1.121 colunas resolvidas e 339 novas. Pior lugar novo: 100, 62, 82, com 42 colunas e 7 de altura, perto de `savanna_small_house_3`.
- **Taiga: misto.** Perto das casas o degrau caiu à metade. Na área toda foram 1.571 colunas resolvidas e 2.407 novas, quase todas ladeiras em diagonal longe das casas. Pior lugar novo: 645, 73, -180, com 208 colunas e 4 de altura.
- Patamares (`VC_GROUND`): 4 na savana, 37 peças movidas; 7 na taiga, 52 peças movidas, até 14 blocos.

## Veredito das Regras 742 a 747

| Regra | Assunto | Veredito |
|---|---|---|
| 742 | Descanso da busca de árvore | confirmada: máximo de 0,7 s por janela, contra 138 s |
| 743 | Porta rente ao chão | aberta: dois resgates a dois blocos da cama no mesmo ponto da savana (achado 8) e 1 porta sem caminho |
| 744 | Planta fora de alcance | confirmada: três desistências em cada mundo, cada uma num lugar diferente; na neve da 0.4.332 o mesmo alvo voltou 21 vezes |
| 745 | Sem degrau novo | confirmada perto das casas; longe delas ainda nascem ladeiras |
| 746 | Lote que pediria muro | sem prova separada no `VC_LOT_REFUSALS`; houve lote nos dois mundos |
| 747 | Vila em patamares | confirmada: agiu nos dois mundos e todas as construções estão ligadas a pé |

## Blocos surgidos sem produção

- **Savana:** farinha de osso 4.320; terra arada 588; lavoura 377; lã 267; grama 45; tora 12.
- **Taiga:** farinha de osso 4.576; terra arada 396; lavoura 384; **pedregulho 251**; lã 234; grama 109; **carvão 64**; areia 55.

A farinha de osso é 75% de tudo o que surgiu na taiga. A composteira da própria vila é a fonte natural dela.

## Placar

- **Resolvidas, confirmadas em jogo:** Regras 742, 744, 745 (perto das casas) e 747.
- **Candidata:** Regra 746.
- **Abertas com causa conhecida:** achados 1, 2 e 3.
- **Abertas sem causa fechada:** achados 4 a 10 e a Regra 743.

## Próxima decisão

A casca da mina hoje é feita por seis classes, cada uma cuidando de um pedaço: `MineShell`, `MineStairKeeper`, `MineCeilings`, `MineCaveCrossing`, `MineNetworkKeeper` e `MineHallWalls`, das Regras 423, 427, 566, 633, 659 e 700. Este defeito passou pela fresta entre elas.

- **A. Direta, uma versão (0.4.336), risco baixo.** A conferência lembra o corte mais fundo da escada e conserta piso, teto e parede também na retomada. O mato sobre canteiro arado sai na limpeza e na semeadura. A escada ainda entra na caverna sem casca e só é fechada depois.
- **B. Causa e verificação, uma versão (0.4.336), risco médio.** A opção A, mais a casca antes do passo: ao chegar a uma célula que já é ar, a escada fecha piso, teto e paredes antes de o mineiro seguir. Testes com escada cruzando caverna no lance e no salão, e a mesma taiga refeita na bancada.
- **C. Estrutural, duas versões, risco médio (recomendada).** 0.4.336: a opção B. 0.4.337: uma guarda única percorre o mapa inteiro da mina (escada, patamar, salão, corredor, galeria e bunker) com a mesma regra de casca, no lugar das seis partes; e uma segunda fonte de pedra quando a mina parar, para não parar a vila. A nota passa a medir a mina. Pede ADR-105.

Modelo para as três: Opus, esforço alto.

## O que ver no próximo jogo

- Vila em morro com caverna embaixo: `VC_MINE_CAVE` na escada e a mina abaixo do primeiro nível no primeiro dia.
- `closed its stair before the hall` no máximo uma ou duas vezes seguidas.
- Plantação grande sem mato sobre a terra arada.
- Mineiro da taiga acima de 60% de trabalho.
