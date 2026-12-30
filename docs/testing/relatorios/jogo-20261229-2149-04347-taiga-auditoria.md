# Auditoria do jogo da 0.4.347 (29-12, 21:49 a 22:16, taiga)

## Nota: 66 (régua 3)

| Parte | Deserto 0.4.343 | Taiga 0.4.347 | Vale |
|---|---:|---:|---:|
| Terreno | 18,5 | 18,9 | 23 |
| Aldeões | 8,6 | 13,4 | 27 |
| Vila | 10,0 | 13,6 | 14 |
| Peso no jogo | 3,5 | 5,5 | 10 |
| Blocos com origem | 2,2 | 2,6 | 4 |
| Mina | 3,6 | 8,0 | 8 |
| Notas do autor | 12,7 | 4,0 | 14 |
| **Nota** | **59** | **66** | 100 |

A nota sobe 7 contra o jogo imediatamente anterior, o deserto da 0.4.343. Contra a taiga da mesma 0.4.343 (61) sobe 5.

**Leia a comparação com cuidado.** O jogo anterior teve 846 minutos e 49 aldeões em média; este teve 99 minutos e 22 aldeões. A vila
nova pesa menos e perde menos tempo. Só um jogo longo mostra se as Regras 776 a 778 resolveram a lentidão da vila velha.

### O que piorou

| Medida | Antes | Agora | Causa |
|---|---:|---:|---|
| Tempo andando | 30,6% | 40,8% | Fazendeiro que atravessa a vila para cozinhar (achado 6) e Pastor com 76% do tempo andando |
| Paradas por aldeão e hora | 7,58 | 9,47 | moradores no telhado (achado 2): 129 dos 339 avisos |
| Defeitos confirmados nas notas | 1 | 3 | achados 2, 3 e 4 |
| Defeitos criados por versão nossa | 0 | 2 | achados 3 e 4, os dois do nivelamento |

O chão a que se chega a pé foi de 98,7% para 96,5%. A régua trata como igual, porque os mundos são diferentes, e nesta vila ele já
nasceu em 96,8%.

### O que melhorou

Tempo perdido (42,5% para 24,6%), obras por dia (1,47 para 2,83), ciclo da vila (124 para 102 ms), escada da mina parada (13,9% para 0%),
camas (93,6 para 107,7 a cada 100 aldeões) e degraus perto das casas (maior que 2: 1,3% para 0,9%).

## Resumo para o jogador

- **Sete filhotes morreram** no mesmo canto, em arbustos de fruta doce colados na parede de uma casa.
- Os aldeões sem profissão sobem no telhado por causa dos altos-fornos de dentro da casa do ferreiro.
- O nivelamento deixou a plantação da vila num paredão de cinco blocos. O defeito é nosso.
- O corredor entre as duas casas e a terra alta em volta da outra são o mesmo defeito: a vila mediu a altura da porta em cima de uma
  abóbora de enfeite.
- O Fazendeiro largava a roça para cozinhar. A correção já está no código e ainda não foi jogada.

## Fontes e cobertura

- `latest.log` (22.052 linhas), ações, blocos, lotes e 10 fotos do terreno; perfil do Spark `bhOwKI55f9`; cópia das regiões do mundo.
- Versão carregada: 0.4.347. Mundo "Novo mundo", colônia `d79a3859`, centro 1252, 67, −1004. Sete dias de jogo.
- Sem crash. As exceções do log são de pacotes de recursos do cliente.
- As sete notas foram lidas. Não houve imagem anexa.
- O perfil mostra 10,3 ms por tique em média, pico de 785 ms, e o mod com cerca de 11,8% da linha do servidor.

## Notas do autor

| Lugar | Nota | Classe | Achado |
|---|---|---|---|
| 1244, 68, −980 e 1233, 81, −1032 (três notas) | "aldeoes sem profissao travados no telhado" | defeito confirmado | 2 |
| 1244, 68, −950 | "o nivelamento criou uma altura inescalavel nesta plantação e fez a entrada sumir" | defeito confirmado, criado por nós | 3 |
| 1252, 68, −952 | "no bioma taiga, a decoração da vila feita de alçapao, pode ser destruida para aplicar o nivelamento do mod" | pedido novo | 5 |
| 1222, 65, −1034 | "nivelamento deve baixar esse corredor na frente das casa" | defeito confirmado, criado por nós | 4 |
| 1222, 65, −1029 | "esta casa tem um andar alto de terra em volta dela" | o mesmo defeito | 4 |

No ponto 1233, 81, −1032 não há telhado nessa altura nem aldeão registrado. Pode ser a posição do jogador voando.

## Tempo por ofício (% do expediente)

| Ofício | Trabalho | Andando | Ocioso | Observação |
|---|---:|---:|---:|---|
| Construtor | 50,8 | 15,7 | 33,5 | 14 de 15 obras fechadas |
| Carpinteiro | 48,5 | 12,1 | 7,8 | 15,1 bloqueado: tocha 275 s, mesa de ferraria 249 s |
| Fazendeiro | 21,0 | 68,3 | 10,2 | achado 6; 0 de 17 tarefas fechadas |
| Zelador | 21,7 | 52,6 | 25,7 | cerca de 1.000 s parado com rua por calçar |
| Lenhador | 22,8 | 35,9 | 41,3 | 1.725 s sem pedido de madeira |
| Pedreiro | 48,0 | 15,0 | 4,1 | 31,4 sem demanda |
| Mineiro | 60,3 | 29,6 | 9,5 | 4.232 blocos minerados |
| Pastor | 12,6 | 75,9 | 10,2 | uma tarefa de lã aberta por 1.034 s |
| Fundidor | 36,1 | 14,0 | 5,6 | 31,6 bloqueado: alto-forno 565 s, fornalha 392 s |

Recusas mais frequentes (`action_report.py`): Zelador, caminho inalcançável, 36; Fazendeiro, não alcançou a lavoura, 9; Lenhador, não
chegou mais perto da árvore, 3; Pastor, prazo de aproximação, 3.

## Achados

### 1. 🔴 Sete filhotes mortos em arbustos de fruta doce

Entre 22:12:03 e 22:15:43, três em 1243, 63, −1018 e quatro em 1246, 63, −1018, todos com `cause=sweetBerryBush`. Os dois arbustos estão
colados na parede norte da casa 1243..1249, −1017..−1011. O beiral de toras em y 64 deixa um vão de um bloco, onde só filhote cabe. Há
47 arbustos na área lida do mundo.

O arbusto fere quem se mexe dentro dele. Nenhum código do mod o tira de perto das casas nem o trata como passagem proibida. O Fazendeiro
colhe a fruta e deixa o arbusto (Regra 662). Provável: os filhotes vão atrás das camas do outro lado da parede.

### 2. 🔴 Moradores presos no telhado da casa do armeiro

Doze moradores, 129 avisos `VC_STUCK`, em 1245, 69, −980 e 1246, 67, −980. Os dois pontos ficam em cima dos altos-fornos de 1245 e 1246,
63, −980. O jogo reserva o alto-forno como vaga de emprego. O destino é um bloco cheio. Nesse caso
`MobNavigation.findPathTo(BlockPos, int)` do Minecraft sobe o destino, bloco a bloco, até o primeiro que não é sólido, e ali isso é o
telhado e a chaminé. Lido no código do jogo (1.21.1) e coerente com a posição dos doze.

A Regra 550 já tira essa vaga, só de quem tem ofício. Desde a Regra 788 os adultos sem ofício apenas passeiam, e ficaram de fora. O
desembarque do telhado (`RoofDescent`) também não os atende. O sino tem o mesmo efeito: está coberto por uma tora, e o destino vai para
cima dela.

### 3. 🔴 A plantação da vila virou um paredão

A plantação ocupa 1242..1248, −957..−950, com a terra arada em y 67. No nascimento o chão subia em rampa até ela (62, 65, 67). O plano de
alturas tirou 405 blocos e levou tudo em volta para y 62.

`GeneratedVillages.isStructure` exclui toda peça com `farm` no nome. Para o plano, a plantação não tem altura nem entrada: ela fica fora, e
cada coluna em volta vai à altura da casa mais perto (Regra 765). A Regra 729 trata só as peças pequenas.

### 4. 🔴 A altura da porta foi medida em cima de uma abóbora

Vale para as casas 1219..1225, −1042..−1036 e 1219..1225, −1032..−1025.

- No nascimento, o caminho entre elas estava em y 64, com uma abóbora na frente de cada porta, em 1222, 65, −1035 e 1222, 65, −1033.
- `DoorFronts.floorAt` aceita qualquer bloco com corpo como chão. A entrada das duas casas saiu em 65, um bloco acima.
- O plano subiu o corredor e a volta das casas para 65: 31 colunas numa casa e 33 na outra.
- Às 21:56:54 o Fazendeiro colheu as abóboras. A altura já estava decidida e não muda mais (Regra 650), então a terra ficou.
- A limpeza da porta baixou só as colunas dela para 64. Por isso o corredor tem degraus no meio.

### 5. 🔵 O enfeite de alçapão da taiga segura o nivelamento (pedido novo)

A peça `taiga_decoration` em volta de 1251..1254, −956..−951 fica no plano como coluna que não se mexe, com montinhos em y 63 e 64 num
terreno em 62. O autor autoriza destruí-la.

### 6. 🔴 O Fazendeiro larga a roça para cozinhar (já corrigido, sem jogo)

Trabalho em 21% e 68% andando. A Regra 785 mandava cozinhar antes da colheita, mesmo com o baú longe. Uma simulação feita antes deste jogo
mostrou o mesmo. A correção está no código da 0.4.348 e espera a simulação e a bateria.

### 7. 🟡 Outros

- O Construtor `f0e7f73f` perdeu a cama sete vezes, por uma cama sem saída em 1212, 64, −1025.
- Um Fazendeiro ficou preso na água em 1168, 62, −1024.
- `VC_KEEPER_PICK` (3.609 linhas) e `VC_LEFT_TRUNK_KEPT` (1.253) são 22% do log.
- Picos de `ColonyCycle` (843 ms), `TerrainSnapshot` (552 ms) e `GroundKeeper` (487 ms).

## Blocos que surgiram sozinhos

Chão moldado 828, farinha de osso 880, chão de fundação 79, corantes 77, animais iniciais 24, ingredientes de cozinha 12 e baús 3.

## Comida

49 pães, 16 biscoitos, 8 batatas assadas, 7 ensopados, 2 bolos e 2 cenouras douradas, em 560 s de cozinha. Nenhuma maçã dourada.

## Opções

- 🅰️ **Só as mortes e o telhado (0.4.349).** O arbusto encostado em casa ou rua sai, e o aldeão não passa por dentro de arbusto nenhum. A
  Regra 550 passa a valer para os moradores, e quem está no telhado desce. Achados 1 e 2. Risco baixo. Opus, esforço alto.
- 🅱️ ⭐ **A causa de todas as notas (0.4.349 e 0.4.350).** A opção A, mais:
  - a plantação da vila com altura própria: o chão em volta sobe até a terra arada em degraus de 1, com a entrada livre;
  - abóbora, melão, feno e enfeite deixam de contar como chão da porta, e a altura gravada é refeita quando o que a enganou sai;
  - o enfeite de alçapão da taiga é desmontado, e o chão dele é nivelado.

  Achados 1 a 5. Risco médio: mexe na altura das casas. Opus, esforço alto.
- 🅲 **Estrutural (0.4.349 a 0.4.351, com ADR-112).** A opção B, mais uma leitura única do que é chão e do que é peça da vila, usada no
  nascimento do mundo e no nivelamento, e os aldeões mais ativos: Pastor que anda menos, Lenhador sem pedido, Fundidor sem insumo e Zelador
  parado com rua por calçar. Risco maior. Opus, esforço alto a extra.

## Próximo jogo

Mundo novo, de preferência taiga, por mais de 20 dias. Olhar: filhotes mortos, moradores no telhado, a entrada da plantação da vila, a frente
das portas com abóbora no nascimento e o tempo do Fazendeiro.
