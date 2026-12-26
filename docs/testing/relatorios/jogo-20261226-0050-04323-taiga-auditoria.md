# Auditoria do jogo da 0.4.323 (26-12, 01:08 a 02:11, taiga)

## Resumo para o jogador

- **As folhas encostam nas casas** porque a árvore cresce como no jogo normal, sem olhar a casa ao lado. O autor tirou à mão 83 folhas a no máximo 1 bloco das casas, e ainda há 25 nas casas originais.
- **O segundo mineiro em diante não segue a ordem dos níveis.** Cada pedido vai ao nível do minério dele, e os níveis de cima ficam para depois.
- **A segunda mina já ganha um mineiro morador, mas tarde.** Ele é escolhido só quando a obra acaba, entre os mineiros da mina velha. Neste jogo ele estava no fundo dela, a 169 blocos.
- **A vila travava o jogo por mais de 2 segundos** ao procurar lugar para árvores novas. Foram 18 vezes acima de 1 segundo.
- **Um morador ficou em cima do telhado do poço** do minuto 105 quase até o fim: a própria vila o levou para lá 70 vezes.
- **Uma tábua de carvalho solta no baú parou as camas**, com tábuas de pinheiro de sobra. Seis obras esperaram por isso.
- **Deu certo:** a vila foi de 12 para 63 moradores e terminou 27 construções, a mina abriu o primeiro nível com bunker e chegou ao fundo, e nada fora da lista de itens foi fabricado.

## Fontes e cobertura

- Versão 0.4.323 confirmada no log. Mundo novo `Novo mundo`, taiga, colônia `34952814`, centro em 932, 68, 44.
- Cerca de 250 minutos de jogo em 63 minutos reais, com o jogo acelerado e a hora posta em 1000 várias vezes. O contador de dias volta a cada comando, por isso as contas usam tiques.
- Lidos: log da sessão, diário de ações, registros do dia, retrato final, 224 quadros do histórico do terreno, relatório único, tempo, estoque, custo e os blocos do save. Não há imagens.
- Sem erro nem queda do mod no log.

## Notas do autor

### Notas 1 e 2: folhas longe das construções

> "folhas de arvores que nascem, nao encostam em estruturas da vila, regra importante" (930, 68, 33)

> "a arvore pode crescer mas as folhas nao nascem encosttando na estrutura" (874, 69, 37)

🔴 **Confirmado, com causa no código.**

- A árvore que o mod planta já nasce madura só com 5 blocos livres de construção em volta (`VillageForest.hasClearableNaturalCanopy`).
- A **muda** não tem essa conta. O replantio olha 3 blocos a partir do tronco (`TreeReplanting.STRUCTURE_CLEARANCE`), e a copa do pinheiro chega a 3 ou mais. Quem gera a copa é o jogo, que não conhece as construções. Das 73 mudas plantadas, 13 ficaram a 3 blocos ou menos da área de uma construção de hoje; parte delas é anterior à construção.
- A árvore que já existia no mundo ao lado de uma casa original da vila também fica como está: a limpeza da obra (Regra 173) só vale para as construções do mod.

No save, as construções do mod não têm nenhuma folha encostada, e cinco casas originais têm 25, sendo 15 na casa do pescador (885, 64, 30). O autor quebrou 206 folhas à mão, 83 delas a no máximo 1 bloco das casas.

### Nota 3: do segundo mineiro em diante, níveis de cima primeiro

> "a partir do segundo mineiro e revisa e expande as minas pelos primeiros niveis e vai descendo os proximos niveismineirando mais" (1006, -58, -2)

🔵 **Pedido novo, que muda uma regra em vigor.** A Regra 693 manda cada pedido ao nível do minério dele: ferro perto de y 16, carvão no mais alto, ouro e diamante embaixo. Quem fica sem escada para cavar segue o mesmo caminho.

| Nível | Blocos cavados | Quem mais cavou |
|---|---:|---|
| y 37 | 3.622 | primeiro mineiro, 2.861 |
| y 13 | 4.412 | `3b0a6963`, 2.555 |
| y -11 | 2.812 | três mineiros, de 860 a 990 cada |
| y -35 | 610 | só o primeiro |
| y -58 | 1.768 | quatro mineiros |

A conta vai de um bloco abaixo do piso a cinco acima. O mineiro `1e272027` cavou 503 blocos em y -58, 38 em y -11 e nenhum nos dois níveis de cima. O nível de y -35 tem só os salões, sem nenhum corredor.

### Nota 4: a mina nova tem dono

> "novas minas criadas devem recebem um mineiro como seu dono morando na casa do arco da mina e ele é responsavel por abrir a MINA" (835, 71, -54)

🟠 **Existe em parte.** `MineWorkSites` dá a casa do segundo arco a um mineiro, e só ele cava ali. Faltam três coisas:

1. **O dono chega tarde.** Ele é escolhido depois da obra pronta (02:08:37), entre os mineiros que já trabalham na mina velha. O escolhido estava em 991, 13, -51 e deu o primeiro golpe na mina nova cerca de 4.000 tiques depois.
2. **Não é um mineiro novo.** A mina velha perde um, mesmo com 37 moradores sem ofício.
3. **A obra esperou a cama branca.** Ver o achado 3. Faltava só ela das 118 peças às 02:04:46, e a obra terminou às 02:08:28.

## Achados sem nota

1. 🔴 **Travada de mais de 2 segundos.** O ciclo da vila passou de 1 segundo 18 vezes, sempre na fase `population`, com máximo de 2.420 ms. Nos jogos anteriores o máximo foi de 121 a 472 ms. A causa é `VillageForest.plantForPopulation`: a cada dez moradores ele procura lugar para cinco árvores, uma busca por árvore em toda a borda da vila. Sem lugar, repete a mesma busca inteira cinco vezes e tenta tudo de novo a cada 6.000 tiques. A Regra 712 deixou mais lugares passarem da primeira conferência, e cada um deles custa cerca de 2.000 blocos lidos.
2. 🔴 **Morador no telhado do poço.** Quem está sem cama à noite é levado ao centro da vila (`BedTeleport.toVillage`). O centro é o sino, que na taiga fica pendurado sob o telhado do poço, em y 68. O lugar livre mais perto dele é o telhado, em y 69. Dali não há como descer: `2693c39c` foi levado 70 vezes, do tique 126.780 ao 292.460, e outros dois foram parar lá. Um dos pontos de onde eles saem também prende: 918, 64, 46, atrás da cerca da casa do pedreiro original.
3. 🔴 **A receita escolhe a madeira que quase não existe.** `CraftingLookup.firstAvailable` usa o primeiro ingrediente que tenha ao menos uma unidade. Com 1 tábua de carvalho e 184 de pinheiro no baú, a cama "precisa de 3 tábuas de carvalho e tem 1". O mesmo aconteceu uma vez com o defumador, às 01:12:13, por ter 1 tora de bétula das 4 pedidas.
   - 6 construções esperaram a cama branca, que no fim surgiu sozinha (7 camas).
   - O carpinteiro ficou 3.081 s bloqueado por falta de ingrediente, 1.640 s deles no defumador. A maior parte veio depois das 02:00, com 44 toras de bétula no baú, então a madeira não explica essa espera. A causa segue aberta. O baú das 01:12:05 esperou tábua de pinheiro, que faltava mesmo.
   - **Atinge a 0.4.324:** as camas, os barcos e as outras variações usam a mesma escolha.
4. 🟠 **Contratação onde não há trabalho.** A vila terminou com 4 lenhadores, 4 pedreiros e 3 carpinteiros quase sempre sem pedido, 2 construtores e 37 moradores sem ofício. Há uma obra por vez, e na última janela os dois construtores trabalharam 3 de 600 segundos.
5. 🟡 **Chão refeito à mão.** Das colunas que mudaram de altura, 1.063 têm marca do autor, metade delas junto com a vila. Os maiores trechos: em volta da casa do armeiro (853, 72, 37), que ficou a 11 blocos de um degrau de 19; duas casas pequenas em 956, 66, 55; e o acampamento da segunda mina.
6. 🟡 **Casa do armeiro com 77 de 86 peças** no fim da obra. Falta olhar quais peças.
7. 🟡 **Uma morte** por sufocamento na casa do cartógrafo original, 901, 65, 49. Causa não encontrada.

## Terreno

Medido por `scripts/terrain_evolution.py`, do minuto 4 ao 249.

| Medida | Começo | Fim |
|---|---:|---:|
| Desnível maior que 2, vila inteira | 2.348 | 2.236 |
| Desnível maior que 2, perto das construções | 603 | 450 |
| Desnível de 2, vila inteira | 3.499 | 3.768 |
| Desnível de 2, perto das construções | 1.016 | 1.241 |
| Chão a que se chega a pé do centro | 98,8% | 98,9% |

- Perto das casas o degrau alto caiu 25%, e o de 2 blocos subiu 22%. É o mesmo desenho do jogo anterior.
- 576 colunas resolvidas, 752 novas. 14 blocos mexidos por coluna resolvida.
- Todas as portas e as 27 construções têm caminho a pé.

## Aldeões e profissões

Perdido é ocioso, bloqueado e encalhado; o limite da Regra 51 é 15%. O jogo anterior foi no deserto, então a comparação é só uma pista.

| Profissão | Trabalho | Andando | Perdido | Sem pedido | Perdido na 0.4.318 |
|---|---:|---:|---:|---:|---:|
| Fazendeiro | 69,9% | 17% | 14% | 0% | 21% |
| Mineiro | 56,5% | 31% | 12% | 0% | 20% |
| Construtor | 41,3% | 15% | 44% | 0% | 42% |
| Pastor | 17,8% | 53% | 15% | 13% | 17% |
| Zelador | 15,9% | 52% | 32% | 0% | 36% |
| Carpinteiro | 13,3% | 12% | 27% | 48% | 18% |
| Fundidor | 9,9% | 9% | 9% | 72% | 43% |
| Pedreiro | 5,7% | 10% | 10% | 75% | 64% |
| Lenhador | 4,0% | 24% | 72% | 0% | 62% |

**Para ficarem mais ativos:** corrigir a escolha da madeira (construtor) e achar a causa da espera pelo defumador (carpinteiro); contratar o próximo morador para o ofício que tem fila, e não para o que está parado; uma segunda obra quando há construtor livre.

## Veredito das versões 0.4.319 a 0.4.323

| Regra | Assunto | Veredito |
|---|---|---|
| 702 | Primeiro nível com salões e bunker, depois o fundo | confirmado: bunkers em y 37 e y -35, fundo em y -58 |
| 703 | Areia solta sobre a escada | não apareceu na taiga |
| 704 | Casa nova longe das originais | sem porta tapada; todas as construções com caminho |
| 708, 709 | Chão reto junto das casas | parcial: degrau alto menor, degrau de 2 maior |
| 711 | Resgate de quem está sem cama | funciona, mas o põe no telhado do poço |
| 712 | Lugar para o bosque | mais árvores, e a busca passou a travar o jogo |
| 714 | Só itens da lista | confirmado: nenhum item de mar, Nether ou End fabricado; surgiram só corantes, linha e 2 varas de blaze |

## Blocos surgidos sem produção

Farinha de osso 12.256; terra arada 588; plantação 561; lã branca 151; corantes 127; bloco de grama 34; caminho de terra 33; água 13; trigo 12; samambaia e flores 20; cama branca 7; linha 4; baú 3; bambu 2; vara de blaze 2; mudas 2.

## Placar

- **Confirmadas em jogo:** Regras 702 e 714.
- **Abertas com causa conhecida:** folhas nas casas (notas 1 e 2); ordem dos níveis (nota 3); dono da mina nova (nota 4); travada da busca de árvores; telhado do poço; madeira errada na receita.
- **Abertas sem causa provada:** armeiro com peças faltando; espera do carpinteiro pelo defumador; morte por sufocamento; degraus de 2 blocos perto das construções.

## Próxima decisão

- **A. Correção direta, uma versão, risco baixo.** 0.4.325: folhas nunca encostadas em construção, nem ao crescer nem nas que já existem; receita com a madeira que há em quantidade; busca de árvores sem travada; morador sem cama posto no chão ao lado do poço. As notas 3 e 4 ficam abertas.
- **B. Corrigir a causa, duas versões, risco médio (recomendada).** A mais a 0.4.326, mina: o dono da mina nova é um morador sem ofício, contratado quando a obra começa, que mora na casa do arco e abre a mina; do segundo mineiro em diante, os níveis são revistos e abertos por inteiro de cima para baixo. O primeiro mineiro segue com a escada e com o ouro e o diamante. Emenda a Regra 693 e pede ADR.
- **C. Estrutural, três versões, risco alto.** B mais a 0.4.327, trabalho: a contratação olha a fila de cada ofício, e a vila abre uma segunda obra quando há construtor livre. Pede ADR.
