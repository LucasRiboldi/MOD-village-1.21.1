# Auditoria do segundo jogo da 0.4.312 (25-12, 14:15 a 16:26, savana)

## Resumo para o jogador

- **Este jogo rodou com a 0.4.312.** O jogo foi aberto às 14:06, antes da instalação da 0.4.314, que só entrou às 16:26, quando ele fechou. Nada da 0.4.313 e da 0.4.314 foi testado.
- **A mina não desceu porque só desce depois de cavar o nível inteiro.** O nível em y -16 levou 25 dias de jogo. A ordem de descer saiu às 16:25:46, segundos antes de o jogo fechar.
- **A faixa de areia nasce com a vila.** Ela tem de 1 a 4 blocos, contorna quase toda a margem e faz ângulos retos.
- **A vila parou de crescer.** Em 27 dias ganhou 3 moradores, com camas livres e comida sobrando, e 9 dos 20 estavam sem ofício.

## Fontes e cobertura

- Versão 0.4.312 confirmada no log e nos diários. Mundo novo `Novo mundo`, savana junto da água, colônia `282a7e96`, centro em -262, 63, -314.
- 35 dias de jogo em 131 minutos, acelerado e com avanços de hora por comando. Fim: 20 aldeões, 26 camas, 38 construções da colônia.
- Lidos: log da sessão, diários de ações, blocos e lotes, fotos do terreno, retrato final e relatório único. Recortes em `reports/playtests/20261225-1415-04312` (só neste computador). Não há imagens.

## Notas do autor

### Nota 1: areia em volta da água

> "quando a vila encontra a água do rio ou do mar, hoje nasce camada de areia em volta, reduzir a camada de areia para parecer mais natural" (-263, 75, -298)

🔴 **Confirmado, com causa no código.** A primeira foto do terreno já tem 2.282 colunas de areia: 658 a 1 bloco da água, 654 a 2, 622 a 3 e 250 a 4. São 86% até 3 blocos. Depois do nascimento, o diário mostra só 32 blocos de areia postos.

`VillageSoil.fill` usa a areia de `beach()` em toda coluna de aterro que termina até 1 bloco acima da água. `VillageShore` faz esse aterro com raio de 3 a 5,5 blocos em volta de cada peça. O raio varia pouco, e por isso a faixa repete o contorno retangular das casas.

### Nota 2: a mina não desceu

> "a mina está no andar 88 e pode descer até p 130 mas não desceu, por que?" (-335, -16, -231)

🔴 **Confirmado, com causa no código.** `MineDigging.nextTarget` só chama `Mine.advanceIfEveryOpenArmIsDone` quando nenhum ramal aceita picareta, e cada ramal inclui a rede inteira do salão dele.

| Nível | Período | O que foi cavado |
|---|---|---|
| y 32 | dias 0 a 2 | escada e rede do salão principal |
| y 8 | dias 2 a 9 | rede do salão principal |
| y -16 | dias 9 a 35 | rede dos quatro salões, até 16 corredores com galerias |

Nos dois primeiros níveis a mina é uma descida só (Regra 348) e abre só o salão principal. Do terceiro em diante são quatro salões, e o trabalho fica quatro vezes maior.

- **Até onde ela iria:** os níveis descem de 24 em 24 blocos. O próximo é y -40, a 111 blocos da boca. O seguinte seria y -64, abaixo do limite de y -58. Sem mudar o desenho, a mina nunca chega aos 130.
- **O jogo anterior tem a mesma causa provável:** a mina parou em y 39 enquanto crescia para os lados.
- **O minério:** 10 diamantes entraram no baú. O ferro é mais comum perto de y 16 e o diamante perto do fundo; hoje o pedido de minério é cavado no nível de agora, seja qual for o minério.

## Achados sem nota

1. 🟠 **Construtor sem madeira.** 697 peças deixadas de lado por falta de material: 425 troncos de acácia, 173 tábuas, 56 madeiras de acácia. Há um lenhador só, que passou 57% do turno andando, enquanto 9 aldeões estavam sem ofício. A Regra 626 só abre a segunda vaga quando há fila de pedidos de madeira; que ela tenha barrado a contratação aqui é hipótese.
2. 🟠 **População parada.** De 17 para 20 moradores entre os dias 8 e 35, com 26 camas, 2.149 de colheita no baú e humor "feliz". O retrato final diz "22 camas sobrando", número que não combina com 20 moradores. Causa não encontrada.
3. 🟠 **Presos na água.** 328 resgates de aldeão parado na água, 111 do lenhador e 63 do fundidor.
4. 🟡 **Obras paradas no fim.** Desde perto do dia 29 a vila responde "tem o que precisa por enquanto", e quase todos os ofícios passam de 15% de tempo perdido.
5. 🟡 **Dois baús fora do alcance** em -389, 67, -310 e -393, 67, -308 (81 de 84 lugares alcançados).

## Terreno

- **Trabalho longe das casas.** 63% das escolhas dos Zeladores (4.754 de 7.522) foram a 17 blocos ou mais de uma construção. 4.879 de 9.868 colunas foram mexidas quatro vezes ou mais. É o defeito que a 0.4.313 corrige.
- **O plano novo aplicado a esta vila** (lados com passagem livre em toda a largura, de 192): chão de hoje 180; plano velho terminado 171; plano novo 187. Chão colado inteiro na altura da base: hoje 151, plano novo 183.
- **Correção de uma medida anterior.** A conta do jogo da manhã tratava os telhados como chão. Refeita sem eles, o plano novo dá 109 lados livres de 160, e não 114; os lados com paredão são 51, e não 46. O plano velho continua em 93 e 67. O mod já deixava os telhados de fora; o erro era só da conta.

## Aldeões e profissões

| Profissão | Trabalho | Andando | Perdido (Regra 51) | Sem pedido |
|---|---:|---:|---:|---:|
| Mineiro | 72,5% | 23% | 4% | 0% |
| Fazendeiro | 61,3% | 16% | 23% | 0% |
| Construtor | 30,1% | 21% | 49% | 0% |
| Pedreiro | 29,2% | 20% | 8% | 43% |
| Carpinteiro | 25,3% | 20% | 33% | 33% |
| Fundidor | 12,5% | 33% | 19% | 44% |
| Pastor | 12,4% | 48% | 23% | 21% |
| Zelador | 10,7% | 61% | 29% | 0% |
| Lenhador | 9,9% | 57% | 33% | 0% |

Motivos mais comuns: Construtor, 697 vezes sem material e 111 sem chegar à peça; Zelador, 140 vezes sem caminho; Pastor, 17 vezes sem ovelha com lã; Fazendeiro, 16 vezes sem bambu no raio; Lenhador, 10 vezes sem chegar perto da árvore.

**Para ficarem mais ativos:** segundo lenhador quando a obra espera madeira e há gente sem ofício; Zelador que termina um lado antes do próximo, já na 0.4.314; Fazendeiro que desiste do bambu num bioma sem ele.

## Blocos surgidos sem produção

Farinha de osso 15.344; terra arada 780; plantação 646; tronco de acácia 391; lã branca 220; bloco de grama 194; grama 143; tábua de acácia 88; escada de acácia 32; caminho 25; bambu 22; cerca de acácia 19; água 17; madeira de acácia 15; trigo 12; corante magenta 11.

## Placar

- **Candidatas sem prova em jogo:** tudo da 0.4.313 e da 0.4.314 (Regras 685 a 691).
- **Abertas com causa conhecida:** areia da margem; mina que não desce.
- **Abertas sem causa provada:** madeira da obra; população parada; aldeões presos na água; baús fora do alcance.

## Próxima decisão

Espera a escolha do autor.

- **A. Correção direta, uma versão, risco baixo.** 0.4.315: cada nível da mina abre só o salão principal antes de descer; a areia da margem fica com 1 bloco e falhas. A mina ainda para a 111 blocos da boca.
- **B. Corrigir a causa, duas versões, risco médio (recomendada).** Exige a ADR-096, porque muda a ordem da mina.
  - 0.4.315, mina e margem: a escada vai primeiro até o fundo, com um último nível mais curto até perto de y -58. Depois os salões abrem na altura do minério pedido: ferro nos de cima, ouro no meio, diamante no fundo. A margem fica com grama chegando à água e manchas pequenas de areia.
  - 0.4.316, madeira: o segundo lenhador é contratado quando a obra espera madeira e há adulto sem ofício.
- **C. Estrutural, quatro versões, risco alto.** A B, mais a 0.4.317, com a causa da população parada, os aldeões sem ofício e os presos na água; e a 0.4.318, com a casca em toda a escada da mina e o histórico de terreno com as edições do jogador.

## Próximo playtest

Mundo novo com a 0.4.314; o log precisa dizer `villagecolony 0.4.314`. Ligar `/vc grafos ligar`, acompanhar os quadrados por três dias e dar a volta nas casas.
