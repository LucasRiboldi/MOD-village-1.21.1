# ADR-103 — Altura da rua, roça dividida e trabalho perto

**Estado.** Opção C escolhida pelo autor em 2026-12-26, sobre a auditoria do jogo da 0.4.329
(`docs/testing/relatorios/jogo-20261226-0855-04329-savana-auditoria.md`). São três versões. A 0.4.330 entrega as Regras 731 a 733, e a
0.4.331, as Regras 734 a 738. A última parte está em "Próxima parte".

## Problema

1. **A casa com escada própria nascia cercada.** O mod media a altura da casa pela porta. Sete plantas do jogo têm a porta 2 ou mais blocos
   acima da rua, com a escada dentro da planta, ou um porão abaixo dela. O patamar de 8 blocos da Regra 730 virou um muro de 3 blocos.
2. **O beiral também enganava a medida.** Quatro casas nasciam um bloco alto, porque a primeira coluna livre à frente da porta ficava depois
   da beira do telhado. O teste que percorre todas as plantas achou isso.
3. **A placa subia ao telhado** nas casas com tocha acima da porta.
4. **Dois donos da mesma plantação faziam o mesmo serviço.** Ficavam a até 6 blocos um do outro em 85% a 87% das ações. Os quatro
   fazendeiros também corriam juntos às mesmas roças soltas.
5. **A caverna dentro da vila prendia os pastores.** Eles desciam atrás da ovelha e não subiam mais: 44 das 51 paradas foram ali.
6. **Dois dos quatro níveis da mina não tinham bunker,** porque só um em cada três ganhava o dele.

## Decisão

- **A altura da casa é a do encaixe da rua na planta.** Todas as casas do jogo têm o bloco de encaixe `building_entrance` um acima do chão da
  rua. É o dado que o próprio jogo usa para ligar a casa à rua. A criação do mundo, a obra, o nivelamento e o grafo leem a mesma medida
  (`OwnStairs`).
- **A casa com escada própria tem uma entrada só, o pé da escada.** O chão em volta fica nessa altura, e a escada da planta faz o resto.
- **Um teste percorre todas as plantas de casa do jogo.** Ele confere a altura de nascença e que se chega a pé à porta.
- **O canteiro com água leva o chão reto até 3 blocos da fonte** (Regra 733).
- **O chão é repartido entre os fazendeiros** (Regras 734 e 735). A plantação se divide em faixas, uma por dono. A roça solta é de quem está
  nela. O terceiro fazendeiro sem roça livre fica sem serviço de lavoura, e a vila sente a falta de roça, e não de braço.
- **A volta é conferida antes da ida** (Regra 736). A busca parte do animal para o centro da vila com as pernas de quem volta: o aldeão da
  colônia sobe 2 blocos, e o animal na corda sobe 1.
- **A boca de caverna perto das casas se fecha sozinha** (Regra 737), com ninguém dentro.
- **Todo nível da mina com salões tem bunker** (Regra 738). Emenda a ADR-077, a ADR-096 e a ADR-098. A descida abre um salão a mais por
  nível, e em troca o mineiro tem cama perto em qualquer altura.

## Limites

- A altura de nascença só vale em mundos novos.
- A `taiga_medium_house_1` erguida pela colônia continua assentada pela porta do porão. A gerada com a vila usa a rua.
- O lado para onde a obra vira ainda é o da porta. Na `savanna_fisher_cottage_1` e na `desert_cartographer_house_1` erguidas pela colônia, a
  escada pode sair de lado para a rua. O grafo chega ao pé dela.
- A caverna fechada continua lá embaixo. Uma segunda boca longe das casas fica aberta.
- Quem conferiu a volta foi o animal parado. Se ele andar para dentro da caverna depois da escolha, o pastor ainda pode descer atrás dele.

## Próxima parte

- **0.4.332:** escolha da obra em pedaços, medida que separa o custo do trabalho dos aldeões e próximo alvo perto do atual.

## Alternativas recusadas

- **Uma lista de casas com a altura escrita à mão:** cobre só as plantas conhecidas e não pega o beiral.
- **Dar uma plantação grande a cada fazendeiro:** a vila perderia lotes, e o serviço de uma plantação dá para dois.
- **Só fechar a caverna, sem conferir a volta:** o buraco aberto pelo jogador e a ravina continuariam a prender o pastor.
- **Contar os degraus da porta para baixo:** a escada pode virar, e o porão não tem degrau por fora.
