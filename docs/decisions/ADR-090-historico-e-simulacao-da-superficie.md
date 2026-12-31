# ADR-090 — Histórico e simulação da superfície da vila

**Estado.** Opção C aprovada pelo autor como recurso complementar. Desenvolvida na branch `codex/terreno-historico` e integrada à candidata 0.4.290.

## Decisão

O mundo fornece as medições. O histórico fica por save e por colônia, separado dos dados que alimentam a IA. A ativação é
optativa e persiste no save. A integração com o mod registra o comando e um leitor no fim do tique. O leitor usa a caixa
da colônia, as estruturas conhecidas e o grafo público de ruas já publicado. A foto anterior (ADR-064), o nivelamento
do Zelador, as profissões e os grafos continuam com suas próprias regras. O leitor fica na superfície.

## Medição e histórico

A grade horizontal usa uma célula por coluna de bloco dentro da caixa. Cada coluna guarda a altura do chão natural,
o topo, os estados exatos de blocos por faixas verticais, fluidos por nível, superfícies com altura em dezesseis avos de
bloco, portas e portões observados, e opções geométricas de corte ou aterro. A faixa vertical começa 12 blocos abaixo do
topo sem folhas e chega a três acima do topo medido. Se houver cobertura alta, procura o chão até 48 blocos abaixo
desse topo. Dentro da pegada conhecida de uma estrutura inclui a faixa da construção com folga. O quadro guarda a caixa, o centro, as construções com suas pegadas e o grafo de ruas.

A primeira rodada lê a vila inteira, depois das ações do tique, com até 64 colunas por tique e orçamento de leitura de 2 ms
conferido entre colunas. As seguintes releem só as colunas que mudaram (Regra 828, ADR-114), e a coluna que muda no meio da
leitura é lida de novo na mesma rodada. Ela compara limites, estruturas e ruas. Coluna em chunk descarregado fica pendente.
Quadro divergente fica sinalizado. Uma mudança nas caixas das estruturas também: o quadro sai com as estruturas do começo da leitura (Regra 618). O limite é 262.144
colunas por vila. A próxima rodada automática começa depois de 200 tiques e aguarda outras vilas ativadas se houver fila.
A data e os tiques delimitam a janela. Mudanças desfeitas entre leituras podem passar despercebidas.

A primeira gravação da sessão, ou após mudança de limites, é completa. As demais trazem as colunas alteradas em relação
ao quadro anterior. Sem alteração, sai um quadro a cada 6.000 tiques (Regra 618). O jogador pode pedir até 60 quadros seguidos, com o resultado no chat.
Cada quadro traz o resumo de degraus maiores que 1, portas sem caminho, colunas com água, colunas sem leitura e colunas
em que o jogador e a vila mexeram. Cada coluna guarda quem mexeu nela (Regra 701). Os quadros comprimidos são publicados por
arquivo temporário e renomeação, no diretório `villagecolony/terrain-chronicle/<id-da-colônia>/` do save. A sequência
sobrevive ao reinício. O histórico cresce enquanto a vila estiver sendo monitorada.

## Verificação e previsão

O relatório destaca diferenças de dois blocos ou mais nos oito vizinhos, água, lava, entradas e área de cada estrutura.
A checagem de acesso parte de um piso perto do centro e segue os quatro lados. Cada passagem precisa funcionar nos dois
sentidos, com degrau de até um bloco e altura livre. A checagem inclui os pisos reconhecidos, o solo seco externo, as
entradas observadas, as construções concluídas e as ruas publicadas dentro da área. A evidência fica pendente se faltar
leitura de coluna ou publicação das ruas. Pontes podem passar por cima de água em outro nível. O modelo considera portas
de madeira e portões operáveis no eixo da passagem.

A previsão de rota busca o menor volume dentro das alturas candidatas que encontra para o destino. A previsão da área
seca propaga limites de altura pela grade de oito vizinhos, respeita alturas fixas e aponta o primeiro conflito quando
os limites impedem uma solução completa. Ambas conferem novamente o alcance com as alturas previstas. Cada coluna
candidata admite até dois blocos de alteração. Estruturas, ruas e a vizinhança imediata de líquidos ou de colunas
descarregadas ficam protegidas. A previsão geométrica não escreve no save nem simula o fluxo de líquidos.

`scripts/terrain_evolution.py` resume o histórico em texto para o agente. A área comparada é a mesma em todos os momentos:
as colunas fora das construções de hoje, cada uma com a primeira leitura dela como começo, porque a vila cresce durante o
jogo. O desnível conta em relação aos oito vizinhos. O veredito compara proporções sobre o chão seco e trata mudança
abaixo de 2% como igual.

O veredito vale para o modelo e para a janela lida. A navegação real trata saltos, escadas e outras geometrias de mais
formas. Um jogo do autor com o histórico ligado continua necessário para medir cobertura e custo nos saves de biomas.
