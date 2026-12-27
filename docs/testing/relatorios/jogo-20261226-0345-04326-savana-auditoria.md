# Auditoria do jogo da 0.4.326 (26-12, 03:28 a 03:45, savana)

## Resumo para o jogador

- **A água escorre porque já nasce sem parede.** Os canteiros de trigo das ruas da savana trazem uma fonte de água. Na encosta, a rua desce degrau por degrau, e a fonte fica um bloco acima do canteiro ao lado. Sete fontes assim soltaram 170 blocos de água na vila.
- **O nivelamento passou a maior parte do jogo parado.** Ele tem uma cota de blocos por dia, gasta em cerca de dois minutos reais. O comando de hora faz o dia do mod recomeçar sem virar, e a cota não volta. O primeiro "dia" durou 82 minutos de jogo.
- **Mesmo com o trabalho pronto, a faixa das casas na encosta ficaria torta:** ali a regra só pede 3 blocos planos em volta, e não 8.
- **O buraco da nota 3 é um laguinho natural de 7 por 2.** A vila subiu o chão em volta dele, e a regra das covas pula tudo que tem água.
- **O construtor perdeu cerca de 15 minutos de jogo preso na própria casa.** As duas cópias da mesma casinha original prenderam moradores.
- **Deu certo:** nenhuma folha encostada nas casas; a busca de árvores levou 21 ms; a mina chegou ao fundo; o segundo mineiro ficou só no nível de cima, como pedido.

## Fontes e cobertura

- Versão 0.4.326 confirmada no log. Mundo novo `Novo mundo`, savana, colônia `ea383dd2`, centro em 68, 65, 244.
- Cerca de 105 minutos de jogo em 17 minutos reais, com o jogo acelerado e a hora posta em 1000 cinco vezes. As contas usam tiques.
- Lidos: log da sessão, diário de ações, diário de blocos, retratos do terreno, 111 quadros do histórico, relatório único, tempo, estoque, custo e os blocos do save. Não há imagens.
- Sem erro nem queda do mod no log. Ciclo da vila com média de 35 ms e máximo de 655 ms, na criação.

## Notas do autor

### Notas 1 e 5: água correndo pela vila

> "aguas correntes que nascem na vila devem ter todos seus lados fechados para nao vazar agua pelo terrenop" (48, 67, 258)

> "muitos blocos de agua escorrendo pela vila, deve ser corrigido" (5, 74, 244)

🔴 **Confirmado, com causa.**

| Lugar | Fontes sem parede | Água escorrendo |
|---|---|---:|
| Encosta oeste e curral original | 4, 74, 249 e 12, 72, 248 | 76 blocos |
| Encosta da casa em 50, 253 | 46, 66, 257 | 73 blocos |
| Canteiro ao lado da casa em 17, 253 | 27, 69, 254; 27, 69, 257; 29, 69, 258; 30, 73, 263 | 21 blocos |

- As fontes vêm das peças de rua da vila original (`crossroad_07`, `straight_11`). Essas peças seguem o relevo coluna por coluna, e a parede da fonte some quando o vizinho está mais baixo. Uma oitava fonte, em 13, 73, 251, está aberta e ainda não correu.
- A água da encosta de 46, 257 já corria no primeiro quadro do histórico. A do curral cresceu de 5 para 73 colunas nos primeiros 12 minutos de jogo.
- O mod só fecha a fonte da **plantação que ele constrói ou que tem fazendeiro** (`FarmIrrigation`). Os canteiros das ruas não têm dono, e ninguém olha para eles.
- Efeito em cascata: coluna com água fica fora do nivelamento (`GradeGround.kindOf`). O chão em volta sobe, e a água fica dentro de uma cova que não se fecha mais.
- O nivelamento também não confere se a coluna que vai cortar segura uma água ao lado. Neste jogo não foi a causa, mas pode abrir uma fonte nova.

### Nota 3: buracos dentro da vila

> "buracos dentro da vila devem ser tapados" (52, 64, 245)

🔴 **Confirmado, com causa.** O lugar é uma poça natural de 7 por 2 blocos e 2 de fundo (49 a 55, 245 e 246). O chão em volta estava na altura da água e foi para um bloco acima. A Regra 545 enche a cova perto das casas, menos a que tem água dentro, e a Regra 368 só olha chão seco.

No fim do jogo havia ainda, a até 16 blocos das construções, covas secas de 3 blocos em -11, 73, 227 (perto da boca da mina) e em 73, 62, 201, e uma de 5 em 161, 64, 273.

### Notas 2 e 4: nivelamento em volta de todas as estruturas

> "sistema de nivelamento deve ser melhorados, pesquisar e oferecer melhorias possiveis de deixar todas estruturas o mais limpas e livres ate as estruturas em volta" (23, 73, 245)

> "todas estruturas devem ter o sistema de nivelamento e leitura de terrenos em volta de todas estruturas ate as criadas pelo mos" (57, 65, 242)

🔴 **Confirmado. São três causas, e a primeira é a que mais pesa.**

1. **A cota do dia acaba e não volta.** `GradeCrew.perDay` libera até 1.024 colunas por dia para a vila inteira, e `GradeWork` só zera a conta quando o número do dia muda. Esse número sai da hora do jogo, e o comando de hora a leva de volta ao mesmo dia. A cota acabou às 03:31:08 e só voltou às 03:40. No segundo dia, sem comando de hora, ela acabou de novo perto da metade do dia. O Zelador e os ajudantes ficam parados com 1.500 a 3.800 colunas na fila. Dormir faz o dia virar normalmente.
2. **Na encosta a faixa plana encolhe de 8 para 3 blocos** (Regra 708). De 4 a 8 blocos das casas, 1.123 de 4.999 colunas estavam fora da altura da casa por mais de 1. Com o plano todo pronto ainda seriam 766.
3. **As peças pequenas não entram.** O plano cobre 25 construções, inclusive todas as que o mod constrói, mais a obra aberta. Ficam de fora o chafariz da praça, os postes, os montes de feno e melão, os canteiros das ruas e a boca da mina. A casa do pedreiro (nota 4) já estava no plano, mas o lado norte dela só ficou pronto às 03:44:18, por causa do item 1.

O mesmo contador de dia, `getTimeOfDay / 24000`, é usado em cerca de quinze rotinas diárias: ronda do pastor, irrigação, reparo das casas, revisão das ruas e descanso dos lados prontos. Todas perdem o dia junto.

**O que a pesquisa mostrou**

- O jogo original molda o chão da vila só na criação do mundo, com a opção `beard_thin`: põe terra embaixo e tira um pouco logo acima. As ruas usam `terrain_matching`, que segue o relevo; as casas usam `rigid`, que mantém a forma. É a origem das fontes sem parede. Há um pedido aberto à Mojang porque esse ajuste não acompanha desníveis grandes.
- No concurso de vilas geradas GDMC, um gerador de 2023 limpa a vegetação e molda o terreno **antes** de escolher onde ficam casas e ruas. Aqui o chão é acertado depois, à mão, e disputa tempo com o resto. Não encontrei na pesquisa um método pronto para patamares entre casas.

**Melhorias possíveis, da menor para a maior**

1. Contar o dia pelas auroras, e dar a cota por tempo de trabalho, sem teto que pare a equipe com fila aberta.
2. Faixa plana de 8 blocos também na encosta, com o degrau no meio do vão entre as casas.
3. Entre duas casas vizinhas, um patamar só, sem sobra de relevo no meio.
4. Postes, montes, canteiros e boca da mina com um anel plano de 1 bloco.
5. Moldar o chão em volta das casas na criação do mundo, antes de a vila acordar.

Fontes: [ajuste de terreno, Mojang Feedback](https://feedback.minecraft.net/hc/en-us/community/posts/39203733004685-Terrain-Adaptation-Template-Pool-Element-for-Jigsaw-structures), [estruturas por peças, Lithostitched](https://www.mintlify.com/Apollounknowndev/lithostitched/guides/custom-structures), [gerador do GDMC de 2023](https://arxiv.org/pdf/2307.09777).

## Achados sem nota

1. 🔴 **Construtor preso em casa.** Do tique 53.740 ao 82.920, sem contar a noite, ele tentou pôr a última peça da casa do carpinteiro (74, 64, 211) e depois a obra em 98, 231, sem sair de 64, 63, 208. Esse é o lugar do baú da casinha original `savanna_small_house_7`. Um lenhador parou no mesmo ponto. Na outra cópia da casa, em 82, 233, houve 12 paradas na cama e no baú. As duas somam 23 das 147 paradas do jogo. O mod põe um segundo baú nessa casa e deixa só três blocos livres. **A causa exata ainda não está provada**; falta reproduzir em teste.
2. 🟠 **Fornalha industrial e bancada de ferraria esperando material.** O fundidor ficou 616 s bloqueado na primeira, e o carpinteiro 292 s na segunda, 358 s nas tochas e 318 s nos baús. É o começo da vila, sem ferro nem carvão. Fica em observação.
3. 🟠 **Lenhador atrás de árvore a 124 blocos.** Metade do tempo dele é caminhada. As cinco árvores plantadas não bastam para as obras do começo.
4. 🟡 **Pastor soltou a lã sete vezes** por falta de progresso; 73% do tempo útil dele é caminhada.

## Terreno

Medido por `scripts/terrain_evolution.py`, do minuto 1 ao 105.

| Medida | Começo | Fim |
|---|---:|---:|
| Desnível maior que 2, vila inteira | 954 | 677 |
| Desnível maior que 2, perto das construções | 315 | 85 |
| Desnível de 2, vila inteira | 1.900 | 1.969 |
| Desnível de 2, perto das construções | 951 | 976 |
| Chão a que se chega a pé do centro | 98,8% | 99,0% |

- Perto das casas o degrau alto caiu 73%, o melhor resultado até aqui. O de 2 blocos ficou igual.
- 846 colunas resolvidas, 659 novas. 10 blocos mexidos por coluna resolvida, contra 14 no jogo anterior.
- Todas as portas e as 13 construções têm caminho a pé.

## Aldeões e profissões

Perdido é ocioso, bloqueado e encalhado; o limite da Regra 51 é 15%. O jogo é curto e de outro bioma, então a comparação é só uma pista.

| Profissão | Trabalho | Andando | Perdido | Sem pedido | Perdido na 0.4.323 |
|---|---:|---:|---:|---:|---:|
| Mineiro | 64,5% | 26% | 9% | 0% | 12% |
| Fazendeiro | 40,8% | 58% | 2% | 0% | 14% |
| Carpinteiro | 38,8% | 3% | 38% | 20% | 27% |
| Pedreiro | 35,8% | 4% | 21% | 39% | 10% |
| Construtor | 31,7% | 10% | 58% | 0% | 44% |
| Zelador | 21,9% | 47% | 30% | 1% | 32% |
| Lenhador | 18,1% | 52% | 30% | 0% | 72% |
| Pastor | 13,9% | 62% | 9% | 15% | 15% |
| Fundidor | 13,3% | 7% | 20% | 60% | 9% |

**Recusas e desistências mais comuns:** construtor sem material, 51 vezes; construtor sem alcançar o bloco, 14; pastor sem progresso, 7; lenhador sem chegar à árvore, 5; Zelador com caminho protegido ou sem acesso, 8.

**Para ficarem mais ativos:** a cota do nivelamento por tempo de trabalho dá serviço ao Zelador e a quem está livre; soltar o construtor de casa devolve a maior espera dele; mais árvores perto no começo encurtam a caminhada do lenhador.

## Veredito das versões 0.4.319 a 0.4.326

| Regra | Assunto | Veredito |
|---|---|---|
| 692, 702 | Mina com bunker e escada até o fundo | confirmado: 490 blocos cavados de y -60 a -49 |
| 708 | Chão reto junto das casas | parcial: degrau alto caiu 73%; a cota diária e a encosta seguram o resto |
| 716 | Receita com a madeira que há | sem caso neste jogo |
| 717 | Pouso no chão, e não no telhado do poço | ninguém foi levado ao centro |
| 718 | Folha longe das construções | confirmado: nenhuma folha a até 1 bloco no fim |
| 719 | Busca de árvores numa passada | confirmado: 5 de 5 árvores em 21 ms |
| 720 | Mina nova com dono | sem segunda mina neste jogo |
| 721 | Ajudante abre os níveis de cima para baixo | confirmado: 1.314 de 1.314 blocos no nível de cima |

## Blocos surgidos sem produção

Farinha de osso 1.536; terra arada 227; lã branca 213; bloco de grama 196; plantação 134; tora de acácia 17; trigo 12; corantes 6; água 5; mudas 3; tocha 1; caminho de terra 1.

## Placar

- **Resolvidas, confirmadas em jogo:** Regras 702, 718, 719 e 721.
- **Abertas com causa conhecida:** água sem parede (notas 1 e 5); laguinho que vira buraco (nota 3); cota diária do nivelamento, faixa curta na encosta e peças pequenas fora do plano (notas 2 e 4).
- **Abertas sem causa provada:** casinha original que prende moradores; carpinteiro à espera do defumador; casa do armeiro com peças faltando; morte por sufocamento na casa do cartógrafo.

## Próxima decisão

- **A. Correção direta, uma versão, risco baixo.** 0.4.327: toda fonte de água da vila ganha parede, a água solta seca, e o dia do mod passa a virar mesmo com o comando de hora. Os buracos com água, a encosta e as peças pequenas ficam abertos.
- **B. Corrigir a causa, duas versões, risco médio (recomendada).** 0.4.327: o que está na A, mais as poças pequenas cercadas de terra tapadas, o nivelamento que não abre água ao lado e a cota por tempo de trabalho. 0.4.328: faixa plana de 8 blocos também na encosta, patamar único entre casas vizinhas, anel plano nas peças pequenas e a casinha que prende moradores, com teste que prove a causa. Mexe mais terra na encosta. Pede ADR.
- **C. Estrutural, três versões, risco alto.** B mais a 0.4.329: o chão em volta das casas já nasce nivelado na criação do mundo, e o Zelador só cuida do que muda depois. Só vale para mundos novos e deixa a criação da vila mais demorada. Pede ADR.
