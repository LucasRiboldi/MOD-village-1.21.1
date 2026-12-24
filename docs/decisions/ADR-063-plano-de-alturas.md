# ADR-063 — O plano de alturas da vila

**Estado:** aceita pelo autor em 2026-11-25 (G5 do jogo da 0.4.136, as quatro decisões 🅲), sobre a pesquisa
`docs/research/2026-11-25-plano-de-alturas.md`. Implementação em fases (abaixo); as fases 1 e 2 só leem (0.4.138, linha `VC_GRADE`), e a fase 3 (0.4.139) é a
Regra 357, que mexe no chão. Substitui a fila de quadrados da Regra 323 e o alisamento em volta da casa pronta da Regra 297. Emenda a ADR-059
(item 2: uma vaga de Zelador por vila).

## Contexto

Três sistemas nivelam o chão, e cada um olha uma janela e decide sozinho a altura de cada coluna: a geração (Regra 152),
a volta da obra (Regra 297) e a fila de quadrados do Zelador (Regra 323). Nenhum sabe a altura que a vila inteira
deveria ter, e um desfaz o outro: em volta da casa do mineiro, a Regra 297 cortou 573 blocos para a altura da rua e a
fila tapou depois a coluna "isolada". No jogo da 0.4.136, os degraus maiores que 1 subiram de 518 no dia 1 para 1.909
no dia 29, com o Zelador nivelando de 1 a 620 colunas por dia. O curral grande ficou sobre um paredão, sem acesso.

O autor pediu (25-11): a vila inteira nivelada para todo aldeão andar por toda ela e chegar a toda estrutura, os
caminhos o mais planos possível, um degrau onde não der e mais de um só se precisar, e uma faixa de solo do bioma em
volta de cada estrutura, a começar pelo curral grande.

## Decisão

### 1. Uma altura-alvo para cada coluna, calculada de uma vez

A colônia calcula um **plano de alturas** para a caixa da vila, e o Zelador só executa o plano. Fora da caixa nada muda
nem puxa o plano: a ribanceira ao lado da vila não a arrasta para baixo.

- **Altura de uma coluna:** o `y` do bloco de chão de cima, onde se pisa.
- **Âncora:** coluna cuja altura não se discute:
  - a frente de cada porta e portão, na altura do piso da entrada;
  - a faixa em volta de cada estrutura, de 1 bloco (2 no curral grande), na altura do chão de entrada dela. Vale para a
    construção da colônia e para a peça da vila gerada (decisão 3);
  - a margem da água, na altura da água (decisão 4).
- **Fora do plano:** a pegada das estruturas, a obra aberta e o lote dela, a folga da boca da mina (Regra 356), o chão
  do jogador (Regra 334) e a água.
- **Envelope de degrau 1:** em cada coluna livre, `L = max(âncora − passos)` e `U = min(âncora + passos)`. Os passos
  contam 4 vizinhos e contornam o que está fora do plano. Toda superfície entre `L` e `U` tem degrau de no máximo 1 e toca
  cada âncora na altura dela.
- **Partida:** `limitar(natural, L, U)`. A coluna fica onde está, se cabe; senão sobe até `L` ou desce até `U`.
- **Calombo e buraco pequenos:** antes da conta, o grupo de até 4 colunas que se destaca do terreno em volta vai ao
  nível em volta (o que a Regra 323 pedia), menos o que encosta no que fica fora do plano.
- **Alvo:** parte da média entre o maior relevo de degrau 1 abaixo da partida (o corte) e o menor acima dela (o aterro),
  e cada coluna anda até o chão sem abrir degrau maior que 1 nem sair do envelope (corte mínimo). O paredão vira encosta
  e o chão que já anda de 1 em 1 fica onde está (`GradePlan`).
- **Caminho plano:** a coluna do grafo toma a altura da vizinha de caminho já decidida, quando cabe no envelope. Assim o
  caminho só sobe 1 onde precisa.
- **Paredão** (decisão 3): o paredão de geração dentro da faixa de uma estrutura vira degraus pelo próprio envelope. Os
  blocos da peça nunca entram no plano.

### 2. Âncoras que não cabem em degrau 1 (decisão 2)

Quando `L > U` numa coluna, duas âncoras estão mais longe em altura do que em passos.

Emendado em 22-12-2026 (ver o fim deste documento): vale a rampa com a faixa que cede, sem escada.

1. Primeiro, **rampa mais longa**: o caminho entre elas desvia em zigue-zague dentro da faixa livre até a distância
   caber na diferença de altura.
2. Sem rampa possível, **escada de blocos de escada do bioma** no caminho, só na coluna do grafo.
3. Cada caso sai em `VC_GRADE_CONFLICT` (âncoras, diferença, passos, solução).

### 3. Execução pelo Zelador (decisão 1)

- A fila é a diferença entre o alvo e o chão, nesta ordem: frente de porta, caminho, faixa das estruturas, resto.
- Corte e aterro usam a coluna segura de hoje (`GroundSmoothing.column`, com as recusas das Regras 156 e 356) e o solo
  do bioma, com areia sobre arenito no deserto (G1).
- **Orçamento pelo atraso:** `256 + pendentes / 4` colunas por dia, até 1.024.
- **Segundo Zelador:** se as colunas pendentes não caem em 3 dias seguidos, a vila abre uma segunda vaga de Zelador, até
  duas. Isto emenda o item 2 da ADR-059.
- O plano é recalculado quando o grafo, as construções ou a água mudam, no máximo uma vez por dia de jogo, e nunca a cada
  passada.

Emenda de 13-12-2026 (opção C do item 6). O Zelador revalida o alvo e as proteções quando anda. Um alvo que perdeu a validade é liberado imediatamente. Depois de um minuto sem acesso, a coluna espera até o dia seguinte. Fim de fila conserva o orçamento. O Zelador pode recolher o bloco solto compatível com o plano quando estiver livre da calçada e do nivelamento (Regra 294).

### 4. Água (decisão 4)

A opção 2 aprovada pelo autor usa a união das caixas de casas e ruas para traçar uma margem contínua nas áreas
em que o terreno encontra a água. A distância de cada coluna até a peça mais próxima arredonda os cantos e
uma variação suave nas coordenadas do mundo alterna a largura. A margem usa areia, areia vermelha ou cascalho
conforme o terreno local, com degraus submersos até o leito original. As peças, entradas e patamares têm base
sólida. Vale para terreno gerado depois da atualização.

## Fases

| Fase | O que entra | Prova |
|---|---|---|
| 1 ✅ 0.4.138 | cálculo do plano no `core/` (sem Minecraft): âncoras, envelope, alvo, caminho plano, conflitos | teste de unidade e de propriedade (jqwik): nenhum vizinho com diferença > 1 fora dos conflitos, toda âncora na altura dela, coluna que cabe não se mexe |
| 2 ✅ 0.4.138 | leitura do mundo para o plano (`fabric/`): alturas, âncoras, o que fica fora; `VC_GRADE` diário | GameTest: plano lido de uma arena com casa, curral, caminho e mina |
| 3 ✅ 0.4.139 | o Zelador executa o plano, com o orçamento pelo atraso e o segundo Zelador; sai a fila de quadrados (Regra 323) e a Regra 297 na casa pronta (Regra 357) | GameTest de acesso: depois do plano, uma busca a pé (degrau ≤ 1) do centro alcança todas as portas |
| 4 ✅ 0.4.295 | rampa nos conflitos (Regra 587); a escada saiu, ver a emenda de 22-12 | GameTest: duas casas a 1 passo e 5 de altura ficam sem degrau maior que 1, com as portas na altura delas |
| 5 (candidata) | praia na margem da vila na geração, opção 2 | GameTests da casa e da rua Vanilla e dos degraus submersos; falta confirmação visual em jogo |

Cada fase é um ciclo próprio: teste que falha antes, Sentinela, JAR, e confirmação em jogo. Nas fases do Zelador, a linha `VC_GRADE` acompanha degraus e portas. Para a fase 5,
compare vista aérea e ao nível da água de uma vila recém-gerada.

## Consequências

- Um só dono da altura do chão. A geração (Regra 152) continua igual; os vãos sob peça e construção (Regras 304 e 356)
  também.
- Vila antiga recebe muita terra mexida no começo. O orçamento por dia limita isso, e `VC_GRADE` mostra a curva.
- O cálculo fica no `core/`, testável sem servidor. A leitura de alturas de uma caixa de 250×250 (cerca de 62.500
  colunas) é feita uma vez por recálculo; o `VC_COST` mede antes de qualquer otimização.
- Risco: a faixa em volta das peças da vila gerada muda o chão em volta de casas que o jogo pôs. Os blocos das casas
  ficam; o chão em volta é o pedido do autor.

## Emenda de 2026-12-18: patamar local e corredor reto (Regras 526 e 527)

Pedido do autor, opção B do nivelamento: "o terreno fique o mais plano possível com desníveis mínimos" e "espaços de
blocos entre estruturas de mesmo nível são retirados para que o acesso seja reto entre as estruturas".

- **O corte deixa de mirar o chão natural.** A coluna livre persegue o patamar do chão em volta: a média do chão num
  quadrado simétrico de até 4 colunas para cada lado, que não passa da borda da caixa nem do que fica fora do plano,
  aplicada quando fica a até 2 blocos do chão, três vezes (`GradeLevels`). A rampa reta fica, porque a média simétrica
  dela é a própria altura; o calombo e a cova largos, maiores que o calombo pequeno, somem; o paredão vira rampa larga.
- **Corredor reto.** Duas estruturas com a entrada na mesma altura, frente a frente a até 16 colunas, viram âncora nessa
  altura nas colunas livres entre as pegadas, na faixa em que se encaram, enquanto o plano é feito (`GradeCorridors`).
  A altura fica no envelope das outras âncoras; se os corredores abrem conflito novo, nenhum vale.
- **O que fica:** âncoras, envelope, degrau de no máximo 1, a ordem da fila e o caminho da Regra 364.
- **Custo:** mais colunas mexidas por vila (no teste do planalto de 3, 157 em vez de cerca de 72). O orçamento do dia e
  o Zelador que trabalha o que está ao alcance (Regra 525) seguram o atraso; `VC_GRADE pending=` mostra a curva.
- **Porta tapada no relatório (Regra 528).** A linha `VC_GRADE` ganha `blocked=` no fim: as portas térreas com bloco
  de corpo nos pés ou na cabeça de quem sai. O campo novo vai no fim, e o leitor antigo continua lendo a linha.

## Emenda de 2026-12-18 (Regras 543 a 546): a rua inteira entra no plano

Decisão do autor: opção B do jogo da 0.4.268 na taiga ("causa de todas as notas").

- O caminho e a rua fora da linha do grafo deixam de ser âncora na altura de hoje (Regra 364) e são moldados como o chão livre, com o caminho em cima. A frente de porta é âncora também sobre caminho. Continua preso o caminho que o nivelamento não pode mexer.
- A cova fechada de até 64 colunas perto de uma estrutura é âncora na altura da saída mais baixa dela.
- Na folga da boca da mina, a faixa de 1 bloco em volta da estrutura entra no plano só para o corte, até a base dela.
- A ordem do plano vale dentro de 12 blocos do Zelador antes de valer para a vila inteira; a porta tapada e a linha que espera a calçada continuam na frente.

## Emenda de 2026-12-22 (Regras 586 a 591): o alvo fecha em rampa

Escolha C do autor no jogo da 0.4.294: "que todo terreno da vila seja acessível ao máximo por blocos de 1 de altura".

- **O que falhava.** O limite de corte (Regra 556) roda depois do plano e segura colunas altas ao lado de colunas já
  baixadas. O alvo gravado tinha de 36 a 1.256 degraus maiores que 1 por vila. O conflito entre âncoras só era contado.
- **Fecho em rampa (`GradeRamps`).** Depois do limite, cada coluna sobe até ficar a no máximo 1 da vizinha mais alta. O
  aterro resolve; nenhum corte fica mais fundo.
- **A faixa cede (item 2 do §2).** Nos conflitos, a faixa em volta de cada estrutura vai ao meio entre o que as duas
  pedem. A frente de porta e a faixa do curral não cedem.
- **A escada de blocos de escada saiu.** Ela sobe 1 por bloco andado, o mesmo que o degrau de 1 do chão. Onde a rampa não
  cabe, a escada também não cabe. O que sobra aparece em `VC_GRADE walls=`, no lugar da linha `VC_GRADE_CONFLICT`.
- **Medida.** Com o código real sobre as fotos de seis vilas, os degraus do alvo caem para 0 em cinco e para 4 em uma, com
  o mesmo volume de corte.
- **O alvo fica (Regra 588, `KeptGrade`).** O patamar da Regra 526 sai da média do chão de hoje, então cada pedaço nivelado
  mudava o alvo do resto. A coluna guarda o alvo entre leituras, e só o entorno de 12 blocos do que mudou de papel é
  planejado de novo. O alvo não vai para o save: ele se recalcula do mundo.
- **A árvore entra no fecho (Regra 589).** O tronco segue fora do plano, e o chão ao lado dele sobe até um bloco abaixo da
  base. Na taiga do jogo, isso troca cerca de 1.900 blocos de corte por 3.800 de aterro.
- **Lote e geração (Regras 590 e 591).** O lote que terminaria com mais de um quarto da volta em degrau é recusado, e a
  altura das casas da vila gerada desconta os patamares em volta delas. As duas evitam o conflito que a faixa teria de
  absorver depois.

## Emenda de 2026-12-23 (Regras 592 e 593): patamares entre as estruturas

Escolha B do autor no jogo da 0.4.295, com três notas sobre ruas e espaços entre casas: "retirar alturas" e "nivelar o
espaço entre uma estrutura e outra". O plano só garantia degrau de 1, e uma encosta inteira em escadinha já contava como pronta.

- **O patamar (Regra 592).** A coluna do vão de até 12 blocos entre duas estruturas vai à altura da entrada da mais
  próxima. No encontro de dois patamares, a diferença vira uma escada curta no meio. É a conta do conflito da Regra 587,
  com as colunas do vão no lugar da faixa.
- **Contra cratera.** O patamar tira ou põe no máximo 3 blocos do chão de cada coluna. Ele entra só no alvo novo, antes
  da Regra 588 conservar o já planejado: o limite conta do chão do dia do plano e não desce aos poucos.
- **A rua.** O perfil liso (Regra 443) é refeito sobre os patamares. Sem isso, a simulação deu mais degraus na rua, de 49
  para 58, porque ela passava de um patamar a outro.
- **Simulação.** Em oito vilas gravadas, os degraus nos vãos caíram de 13% a 53% em relação ao mesmo plano sem patamar. A
  menor queda foi na vila de encosta mais forte. O corte e o aterro crescem: na vila do jogo, de 533 e 2.004 blocos para
  1.278 e 2.934.
- **Alternativas descartadas.** A mediana do chão em volta quase não reduziu degraus. O patamar sem o limite de 3 reduziu um
  pouco mais e cavou mais fundo na encosta.
- **A ordem (Regra 593).** O vão entre estruturas entra depois da faixa delas, e a margem distante, a mais de 12 blocos de
  estrutura e de 4 da rua, só quando não resta mais nada.

## Emenda de 2026-12-24 (Regras 597 a 603): do centro para fora e em camadas

Escolhas do autor sobre o jogo da 0.4.297. O plano era bom no papel, mas o trabalho espalhado, o vale distante e a
ordem das colunas deixavam a vila com chão torto e paredes novas.

- **A forma.** Depois do fecho em rampa entram três passos, nesta ordem: o vale longe das casas volta ao chão dele
  (Regra 598, `GradeValleys`), as bordas vão para a grade de 4×4 (Regra 599, `GradeSquares`) e o chão do jogador muda só até
  dar passagem (Regra 603, `GradePlayerColumns`). O resultado é o que a Regra 588 conserva: ler de novo dá o mesmo plano.
- **A execução em camadas (Regra 600, `GradeSteps`).** Com um plano de degraus de 1, a coluna mais alta das que faltam
  cortar nunca tem vizinha mais alta ainda por cortar, e o aterro é o espelho disso. Por isso sempre há uma coluna livre, e
  esperar a vizinha não trava a fila. `GradeStepsTest` confere em 40 terrenos ao acaso.
- **A fila (`GradeQueue`).** A coluna que espera continua na fila. Quando nenhuma anda e nenhum Zelador tem coluna, a fila
  fecha até a leitura seguinte.
- **Simulação na vila do jogo da 0.4.297.** O aterro cai de 23.615 para 1.491 blocos, com o corte igual, 4.324. O preço são
  2.599 degraus de 2 ou mais no plano, em vez de 1.430: a beira dos vales distantes.
- **Alternativa descartada.** Cortar a beira do vale em encosta, sem aterrar, deixaria 914 degraus, mas pediria 60.625
  blocos de corte, até 36 de fundo.
