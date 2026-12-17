# Auditoria do jogo da 0.4.248 na taiga — 17 de dezembro de 2026, 00:47

Mundo novo `taiga`, colônia `6cd10dfe`, centro em `-135, 71, 787`, 22 aldeões. Comparação com o jogo da 0.4.244
([relatório](jogo-20261216-0848.md)). Nenhum código foi mudado nesta auditoria.

## 1. Resumo

1. 🔴 **Uma casa virou armadilha.** O chão na frente da porta de `majest_carpenter` ficou um bloco acima da soleira, e o
   calçamento fixou assim. O fazendeiro que dorme lá ficou preso na porta do tique 98.738 até o fim: 58 tarefas de colheita perdidas.
2. 🔴 **Os troncos que sobraram têm duas causas.** Provada: 10 ficaram cortados pela metade pela proteção das
   peças da vila. Provável: 13 perderam a copa quando a árvore vizinha saiu. O lenhador não procura nenhum deles.
3. 🔴 **O arco da mina nasceu com folhas no lugar de peças**, porque a montagem não troca folha, e depois se declara
   pronto para sempre.
4. 🟠 **O mineiro é teletransportado toda noite**, do mesmo ponto do salão para a cama. O bunker que evitaria isso só
   existe no terceiro nível, e a mina parou no primeiro.
5. 🟠 **O lenhador fica parado por regra**: a vila tinha de 264 a 638 toras e o teto é 256.
6. 🟢 Em relação à 0.4.244, o tempo trabalhado subiu em oito dos nove ofícios. O mineiro foi de 0,7% para 66,9%.

## 2. Fontes e cobertura

- `latest.log` de 17-12 (00:47:31 a 01:16:05), com `villagecolony 0.4.248` confirmado na carga; diários de ações,
  blocos e lotes; retratos do terreno do começo, dos dias 0 a 2 e do fim; `/vc salvar` das 01:16:03.
- Cópia de leitura do mundo salvo. Dela saíram os troncos, as 24 portas, o arco e a escada. O mundo não foi alterado.
- Duração: cerca de 29 minutos de relógio e 142,5 minutos de jogo, com avanço de noite. O jogo da 0.4.244 teve 315
  janelas de medida; este teve 20. A comparação mostra direção, não ganho exato.
- As linhas `ERROR` lidas na abertura são de pacotes de recursos do cliente, não do mod.
- Não houve segundo bioma, segunda mina nem terceiro nível da mina: bunker e troca de cama na mina ficaram sem prova.

## 3. Aldeões e profissões

Parte do expediente, em %. "Parado" soma ócio, bloqueio e falha (Regra 51, teto de 15%).

| Ofício | Trabalho 0.4.244 | Trabalho 0.4.248 | Andando | Parado | Motivo principal agora |
|---|---:|---:|---:|---:|---|
| Construtor | 30,5 | 53,0 | 14,4 | 33 | 51 peças postas de lado: andou e não alcançou |
| Carpinteiro | 3,8 | 36,7 | 10,9 | 33 | sem pedido em 29% do tempo |
| Fazendeiro | 58,1 | 47,0 | 9,5 | 44 | preso na porta de casa (achado 1) |
| Zelador | 4,7 | 12,0 | 58,0 | 30 | anda muito para cada bloco |
| Lenhador | 1,9 | 9,0 | 49,8 | 41 | estoque acima do teto |
| Pedreiro | 4,0 | 19,1 | 7,7 | 73 | 64% com pedido e sem produzir |
| Mineiro | 0,7 | 66,9 | 15,7 | 17 | — |
| Pastor | 7,1 | 22,3 | 48,6 | 29 | 36 encalhes "cercado" |
| Fundidor | 3,9 | 8,1 | 20,5 | 71 | 55% com pedido e sem produzir |

- **Tarefas:** madeira 317 de 328; pedra 202 de 209; metal 73 de 84; forno 27 de 33; obras 16 de 17. Fechadas zero:
  comida (46 pedidos), tora (3), lã (2) e recurso de superfície (9).
- **Por que o lenhador soltou as 4 tarefas:** "got no closer to the tree" em todas. A primeira árvore ficava a 112 blocos.
- **Custo do ciclo:** média de 38,1 ms, p95 de 85,6 e máximo de 125,7. Os trabalhadores são 27,8 da média.
- **Uma morte:** o pastor `24d2fce1`, por arbusto de frutas doces em `-128, 68, 767`, às 00:52:47.
- **Obras:** 18 construções prontas.

## 4. Achados por prioridade

### 1. 🔴 A rua fechou a porta da casa — PROVADO

A casa fica em `-136, 68, 779`, com a porta em `-134, 69, 783`. A coluna da frente, `-134, 69, 784`, é bloco de caminho na
altura dos pés. Para sair seria preciso subir um bloco, e a verga da porta não deixa espaço. O chão já estava um bloco alto
quando a casa ficou pronta, com alvo 68 no plano de alturas. O nivelamento não desceu a coluna. Às 146.700, `mod:calcada`
calçou no 69, e o alvo passou a 69. Das 24 portas do mundo, só esta está assim. O fazendeiro se mudou para essa casa no
tique 81.860.

### 2. 🔴 Troncos que sobraram — PROVADO no primeiro grupo, PROVÁVEL no segundo (notas 3 a 17 e 20 a 23)

| Grupo | Onde | Causa |
|---|---|---|
| Cortado pela metade (10) | `-137,795` `-136,792` `-132,796` `-130,792` `-128,789` `-126,797` `-142,796` `-127,801` `-159,780` `-131,736` | A limpeza tira a árvore, mas todo tronco dentro da caixa de uma peça da vila (praça, y 69 a 71; rua, y 67 a 70) conta como original e fica |
| Inteiro e sem folha (13) | `-152,755` `-150,757` `-86,765` `-83,769` `-78,779` `-77,703` `-74,697` `-73,753` `-58,818` `-55,813` `-54,819` `-111,839` `-130,799` | Provável: a copa saiu com a árvore vizinha ou secou depois |

- `-131, 64, 736` ficou com um bloco só, num cruzamento de rua. `-130, 70, 799` está inteiro, mas com o pé na caixa da
  praça, então o lenhador também o recusa.
- O lenhador recusa a árvore inteira se um só tronco for protegido (`TreeHarvester.plan`). A busca de sobras da Regra 498
  só procura tronco pendurado no ar, e estes tocam o chão.
- Os quatro troncos das notas 20 a 23 já não existem no mundo salvo, menos o de `-111, 839`: a abertura de lotes levou.
- `-183, 67, 799` fica ao lado de uma casa da vila. Outros seis troncos soltos são postes de enfeite das casas do jogo e
  devem ficar.

### 3. 🔴 Arco da mina com folhas — PROVADO (nota 2)

Das oito peças de tronco do arco, o log registra sete (`VC_LOG_PLACED`). Falta `-102, 66, 721`, que no mundo salvo é folha.
A linha de cima (`y 68`) também tem folhas de `-105` a `-100`. `MineGate.raise` só troca o que o jogo chama de substituível
ou chão natural, e folha não é nenhum dos dois. Logo depois o arco é marcado como definitivo.

### 4. 🟠 Mineiro teletransportado — fato PROVADO, causa PROVÁVEL (nota 24)

Quatro vezes, às 00:55:19, 00:57:31, 01:00:10 e 01:03:53, sempre de `-107, 32, 718` para a cama em `-111, 64, 718`: "stuck
with no path home at night". No mundo salvo a escada está aberta do salão até a porta. Refiz a busca de caminho fora do
jogo: ela precisa visitar cerca de 1.060 pontos. O aldeão comum do jogo só visita 768, então ele não acha o caminho e fica
parado. A conferência da noite tem limite de 3.072 e também falhou; o motivo dessa segunda falha está em aberto e pede um
teste com a mina real.

**Depois, na 0.4.249:** a conferência da noite recebia de volta o meio caminho que o aldeão já seguia, em vez de procurar o
inteiro, e mesmo com o inteiro na mão não o punha para andar. Os dois defeitos foram reproduzidos em teste de terreno plano e
corrigidos (Regra 513). Falta ver na escada da mina.

### 5. 🟠 Primeiro bunker no primeiro salão — PEDIDO (nota 27)

Hoje há bunker a cada três níveis (`MineBunker.EVERY_LEVELS`). Com 24 blocos entre salões, o primeiro ficaria perto de
y −17. O pedido é y 25 a 30, e o primeiro salão deste mundo fica em y 31. Com um bunker nele, o mineiro dorme embaixo e os
teletransportes do achado 4 deixam de ter motivo.

### 6. 🟠 Lenhador parado com milhares de árvores — PROVADO (nota 26)

O teto de bloco cru é 256 (Regra 340). A vila tinha de 264 a 638 toras, e mais 510 foram recusadas pelos baús. Sem pedido
aberto, ele ficou 1.444 s parado. É a regra funcionando como foi escrita, e o autor quer outra coisa.

### 7. 🟠 Casa do lenhador vazia — PROVADO (nota 18)

O lenhador `d2c3ca28` começou nela às 00:49:06 e dormiu lá a primeira noite, em `-204, 64, 752`. Na segunda já dormia em
`-201, 64, 788`, sem registro da troca. Às 01:08:13 mudou para `-138, 73, 827`, "the bed nearest to its work". Nada reserva
a casa do ofício para quem a ocupa. É o mesmo defeito já aberto no `TODO.md` para o mineiro.

### 8. 🟡 Árvores sumindo de uma vez — PROVADO (nota 19)

A abertura de cada lote tira as árvores inteiras na hora (Regra 22): 13 vezes, com até 798 blocos, e mais 897 no preparo da
plantação. Funciona como foi decidido. É também o que cria parte dos troncos sem copa.

### 9. 🟡 Grafo sobe e desce em um bloco — PROVADO (nota 25)

Em `-171, 66, 786` há um bloco de caminho no 66 entre dois no 65. O plano de alturas aceita degrau de 1 e não procura lomba
de um bloco só.

### 10. 🟡 Nó de entrada isolado — PROVÁVEL (nota 1)

Em `x -103` o caminho sai da rua em `z 732` e acaba em `z 730`; o pátio da mina começa em `z 727`. O ramal parou antes de
chegar. O grafo marcou `door@-110,63,722:closed`, a porta da casa do mineiro, como solta do começo ao fim.

### 11. 🟡 Pedreiro e fundidor com pedido e sem produzir — HIPÓTESE

Eles passam 64% e 55% do expediente em bloqueio produtivo, quase sem motivo registrado. Os pedidos fecham em 2 s. O que
falta é saber o que acontece entre um pedido e outro. Na taiga, a vila ainda pediu muro de arenito, que não tem como fazer
(`VC_LOOP … SANDSTONE_WALL`, 3 vezes).

**Depois, na 0.4.249:** parte do bloqueio do fundidor era conta errada: a areia que o pedreiro mói contava como serviço
parado dele. O log não dizia qual pedido esperava; agora diz, em `VC_TIME_BLOCKED` (Regra 512). A causa do pedreiro fica para o
próximo jogo.

### Sem defeito

Os 370 arenitos de `solo_do_bioma` na taiga ficam entre y 59 e 61, debaixo da areia do fundo dos rios. É a Regra 363.

### Blocos que surgiram sem fabricação

Farinha de osso 2.192 (plantação 1.840, bosque 352); chão moldado 860; ferramentas e soltos de animais 571, entre eles
251 fragmentos de prismarinho e 102 favos; aterro de fundação 222; corantes 22; argila 4; e 1 de cada: alto-forno, mesa de
cartografia, baú e muda de cerejeira. A lista está no `TODO.md`.

## 5. Efeito das correções anteriores

| Correção | O que o jogo mostrou |
|---|---|
| 0.4.248, ninguém interage no expediente (501) | Sem medida direta: nenhuma nota reclama, e o log não registra olhares |
| 0.4.247, golem (500) e 0.4.246, clérigo (499) | Sem ocorrência neste jogo |
| 0.4.245, mineiro e arco (488 a 498) | Mina ativa, escada aberta. Nenhuma morte por sufocamento |
| 0.4.245, tronco pendurado (498) | Nenhum tronco no ar, mas a regra não cobre os 23 que tocam o chão |
| 0.4.244, oficinas sem espera (P4) | Carpinteiro melhorou muito; pedreiro e fundidor seguem acima da Regra 51 |

O jogador desfez 38 colunas do plano de alturas e 18 de calçamento, e refez uma em `-103, 62, 720`, dentro da mina.

## 6. Próxima decisão

**O autor escolheu a opção C em 17-12.** Feita na candidata 0.4.249 (Regras 502 a 513, ADR-085).

- 🅰️ **Só o que trava ou salta aos olhos.** Achados 1, 2 e 3. Porta livre, troncos e arco. Opus 5.5, esforço médio.
- 🅱️ ⭐ **As causas de todas as notas.** O da opção A, mais: bunker no primeiro salão (5), casa do ofício reservada (7),
  lenhador ocioso que limpa as árvores de dentro da vila mesmo acima do teto (6), lomba de um bloco (9) e ramal da mina
  (10). Um teste por correção. Opus 5.5, esforço alto.
- 🅲 **Mudança de fundo.** O da opção B, mais: o lenhador derruba as árvores do lote antes da obra, no lugar do sumiço
  instantâneo (8, muda a Regra 22); investigação da volta para casa do mineiro (4) e do tempo do pedreiro e do fundidor
  (11). As obras começam mais tarde. Opus 5.5, esforço alto, em mais de uma versão.

**Para manter os aldeões mais ativos:** lenhador ocioso limpando troncos e árvores da vila (na B); Zelador escolhendo
trechos próximos em sequência, já que 58% do tempo dele é andando; motivo de espera registrado para pedreiro e fundidor.

## 7. Próximo playtest

Em mundo novo de taiga, conferir: toda porta com saída a pé; nenhum tronco sem copa dentro da vila depois de dois dias; arco
inteiro sem folha; mineiro dormindo no primeiro salão, sem `VC_EVENT teleport`; lenhador dormindo na casa dele por três
noites; e `time_ledger.py` com o fazendeiro de novo acima de 55%.
