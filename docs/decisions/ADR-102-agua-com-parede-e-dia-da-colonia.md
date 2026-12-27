# ADR-102 — Água com parede, dia da colônia e chão nivelado em volta de tudo

**Estado.** Opção C escolhida pelo autor em 2026-12-26, sobre a auditoria do jogo da 0.4.326
(`docs/testing/relatorios/jogo-20261226-0345-04326-savana-auditoria.md`). São três versões. A 0.4.327 entrega as Regras 722 a 726 e a
0.4.328, as Regras 727 a 729. A 0.4.329 entrega a Regra 730. Emenda a ADR-063 (cota do dia).

## Problema

1. **Os canteiros de rua da savana nascem com a água solta.** O jogo monta a peça sobre a encosta sem olhar o chão ao lado. Sete fontes
   soltaram 170 blocos de água, e o nivelamento pulava as colunas molhadas.
2. **A poça pequena não era de ninguém.** As Regras 368 e 545 enchem covas secas, e a água dava recusa.
3. **O dia não virava.** O mod dividia a hora do mundo por 24.000. Com a hora posta de volta à manhã por comando, o número do dia não
   mudava, e a cota, as rondas e as revisões diárias rodaram uma vez no jogo inteiro.
4. **A cota do dia parava o Zelador com serviço à vista.**

## Decisão

- **A água da vila é contida, e não apagada.** O lado aberto ganha chão. A fonte só vira terra quando a parede cairia na rua, em frente de
  uma porta ou sobre um piso. A primeira conferência é na criação do pedaço de mundo, e a segunda, uma vez por dia da colônia.
- **O dia da colônia é uma conta própria.** Ele soma um dia sempre que a hora anda para trás e fica salvo com o mundo. Quem sabe a hora do
  dia continua lendo o jogo.
- **A poça pequena é chão a nivelar.** O limite de 40 colunas e 4 de fundura separa a poça do lago.
- **O corte respeita a água vizinha.** Quem abre a margem cria o defeito do item 1.
- **A cota sai.** O Zelador já trabalha uma coluna por vez, andando até ela. O expediente é o limite.

- **A faixa reta vale também na encosta** (0.4.328, Regra 727). O limite deixa de ser o desnível e passa a ser a escada: a faixa fica com
  8 blocos enquanto os degraus de 1 couberem até os 16.
- **As peças pequenas ganham um anel, e não um lado** (0.4.328, Regra 729). Tratá-las como construção levaria o nivelamento a 16 blocos de
  cada poste, contra a ADR-095. O anel tem um bloco e volta ao terreno em até 6.
- **O piso de tora em pé é chão quando está na planta** (0.4.328, Regra 728). A planta da peça diz qual tora é da casa e qual é de árvore.

- **O chão em volta da casa nasce na altura dela** (0.4.329, Regra 730). O patamar da criação do mundo passa de 2 para até 8 blocos, a mesma
  medida do nivelamento. O Zelador fica com o que muda depois. Medido em três vilas recém-criadas, com a mesma semente, a parte do chão
  entre 3 e 8 blocos que está na altura da casa foi de 40% para 89% na savana, de 70% para 87% na planície e de 64% para 94% na taiga.

## Limites

- O lago e o rio ficam como estão. A regra só trata a água das peças da vila e a poça pequena.
- O comando que põe a hora para a frente, dentro do mesmo dia, não vira o dia.
- O chão que nasce nivelado só vale em mundos novos. Morro a mais de 6 blocos da casa e lago ficam como estão.
- Mundos antigos ganham a contagem nova a partir do dia em que forem abertos.

## Alternativas recusadas

- **Apagar toda a água dos canteiros:** a peça perderia o enfeite e a roça perderia a irrigação.
- **Aumentar a cota:** qualquer número fixo volta a parar o serviço numa vila maior.
- **Contar o dia pelo tempo total do mundo:** com o tempo acelerado ou pulado, o dia do mod e a manhã do jogo se desencontram.
