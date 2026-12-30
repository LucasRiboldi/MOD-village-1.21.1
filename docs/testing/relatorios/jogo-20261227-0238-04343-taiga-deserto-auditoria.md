# Auditoria dos dois jogos da 0.4.343 (27-12, 02:38 a 08:54, taiga e deserto)

## Notas: taiga 61, deserto 59 (régua 3)

| Parte | Taiga 0.4.336 | Taiga 0.4.343 | Deserto 0.4.343 | Vale |
|---|---:|---:|---:|---:|
| Terreno | 19,2 | 9,7 | 18,1 | 23 |
| Aldeões | 17,6 | 13,3 | 8,6 | 27 |
| Vila | 11,0 | 10,4 | 10,0 | 14 |
| Peso no jogo | 9,1 | 5,0 | 3,5 | 10 |
| Blocos com origem | 0,5 | 2,4 | 2,2 | 4 |
| Mina | 8,0 | 8,0 | 3,6 | 8 |
| Notas do autor | 1,3 | 12,7 | 12,7 | 14 |
| **Nota** | **67** | **61** | **59** | 100 |

A taiga caiu 6 contra a da 0.4.336. O deserto não tem jogo anterior nesta régua, então a coluna da taiga serve só de referência.

**Leia a comparação com cuidado.** O jogo da 0.4.336 foi até o dia 10. Estes dois foram até os dias 41 e 42, com 77 e 78 aldeões, e
são os mais longos já medidos. Boa parte da queda aparece depois do dia 20.

A lentidão conta como um defeito do autor nos dois mundos. A nota foi escrita no deserto, e a causa é a mesma na taiga. Ela não conta
como defeito criado por versão nova: o código existe desde novembro e dezembro, e pesa quando a mina envelhece.

### O que piorou contra a taiga da 0.4.336

| Medida | Antes | Taiga | Deserto | Causa |
|---|---:|---:|---:|---|
| Ciclo da vila, média | 38 ms | 106 ms | 124 ms | vila grande e velha (achados 1 e 2) |
| Ciclo da vila, 95% abaixo de | 81 ms | 211 ms | 277 ms | a mesma |
| Tempo perdido | 20,5% | 37,1% | 42,5% | achados 4, 5, 6, 7 e 8 |
| Paradas por aldeão e hora | 3,7 | 4,1 | 7,6 | Mineiros presos no deserto (achado 4) |
| Obras prontas por dia | 1,93 | 1,45 | 1,47 | dias finais lentos e falta de arenito (achado 5) |
| Degrau maior que 2 perto das casas | 1,3% | 3,3% | 1,3% | relevo da taiga (achado 9) |
| Degrau de 2 perto das casas | 0,6% | 3,8% | 0,9% | a mesma |
| Tempo com a escada da mina parada | 0% | 0% | 13,9% | achado 4 |

### O que melhorou

| Medida | Taiga 0.4.336 | Taiga | Deserto |
|---|---:|---:|---:|
| Camas para cada 100 aldeões | 90,9 | 105,2 | 93,6 |
| Blocos surgidos por aldeão e hora | 132,7 | 58,3 | 67,3 |
| Defeitos nas notas do autor | 5 | 1 | 1 |

## Resumo para o jogador

- **A lentidão é do mod, e a causa está achada.** Quase dois terços do trabalho do jogo no fim era o Mineiro procurando a próxima
  pedra numa mina velha. O segundo peso é o cálculo do nivelamento, que travava o jogo por até 13 segundos.
- **Na taiga, 16 aldeões morreram sufocados no mesmo lugar**, uma cama enterrada debaixo da relva. O mod os levava para lá à noite.
- **A taiga parou de colher no dia 31 porque os baús chegaram ao limite** das quatro lavouras. Não é defeito de busca, mas deixa os
  Fazendeiros parados.
- **No deserto, os Mineiros ficam presos na própria mina**, e falta arenito para as obras.
- **As duas vilas cresceram bem:** de 15 para 77 e de 10 para 78 aldeões, com 58 e 62 obras prontas.
- **Mais da metade dos aldeões não tem ofício:** 48 de 77 e 43 de 78.

## Fontes e cobertura

- **Versão carregada nos dois: 0.4.343.** Taiga em `Novo mundo`, colônia `82c4c0b3`. Deserto em `Novo mundo (1)`, colônia `549cb84c`.
- Os dois jogos rodaram ao mesmo tempo e escreveram no mesmo `latest.log`. As linhas foram separadas pela colônia.
- O log do deserto cobre 02:40 a 02:45 e 06:23 a 08:54, cerca de 30% do jogo. Tempo por ofício, terreno, obras e ações vêm dos arquivos
  do próprio mundo, que estão completos. Paradas, blocos surgidos e mina parada do deserto foram corrigidos por essa cobertura.
- O autor acelerou o jogo com `/tick sprint`. O TPS mostra a folga da máquina, e não a velocidade normal de 20.
- Perfis do Spark enviados pelo autor, um de cada mundo, os dois do fim do jogo.
- Diários de ações e de blocos, fotos do terreno e os mundos salvos, lidos sem alterar nada.

## Nota do autor

| Hora | Mundo | Nota | Classe | Achado |
|---|---|---|---|---|
| 08:50:07 | deserto, 161 78 527 | "tudo esta se movendo absurdamente lento no jogo, analisar , spark tamb" | defeito confirmado | 1 e 2 |

## Os dois mundos lado a lado

| Medida | Taiga | Deserto |
|---|---:|---:|
| Dias de jogo | 41 | 42 |
| Aldeões, do começo ao fim | 15 a 77 | 10 a 78 |
| Com ofício / sem ofício | 29 / 48 | 35 / 43 |
| Obras prontas | 58 | 62 |
| Blocos tirados pelos Mineiros | 52.594 | 43.918 |
| Mortes | 17 (16 na mesma cama) | 1 |
| Tique por segundo no último dia | 10,9 | 5,0 |
| Tique mais longo no Spark | 5,1 s | 4,8 s |
| Mineiro no Spark | 63,1% | 59,7% |

**Iguais nos dois:** a lentidão, o Mineiro como maior peso, o ferro que consome a mina, a lã branca que falta, a farinha de osso que
surge e os aldeões sem ofício. **Só na taiga:** a cama enterrada, a colheita parada no limite e os degraus. **Só no deserto:** os
Mineiros presos e a falta de arenito.

### Tempo por ofício (% do expediente)

Perdido soma parado e bloqueado. O tempo sem pedido aparece à parte.

| Ofício | Taiga: trabalha / anda / perdido / sem pedido | Deserto: trabalha / anda / perdido / sem pedido |
|---|---|---|
| Construtor | 34 / 23 / 43 / 0 | 23 / 18 / 59 / 0 |
| Carpinteiro | 16 / 28 / 6 / 51 | 15 / 15 / 5 / 65 |
| Fazendeiro | 43 / 13 / 44 / 0 | 41 / 25 / 34 / 0 |
| Zelador | 9 / 49 / 42 / 0 | 7 / 46 / 47 / 0 |
| Lenhador | 10 / 31 / 59 / 0 | 15 / 44 / 42 / 0 |
| Pedreiro | 14 / 29 / 3 / 54 | 26 / 11 / 30 / 33 |
| Mineiro | 65 / 22 / 13 / 0 | 32 / 35 / 33 / 0 |
| Pastor | 9 / 51 / 40 / 0 | 7 / 23 / 24 / 47 |
| Fundidor | 15 / 26 / 11 / 47 | 19 / 13 / 45 / 24 |

### Recusas e desistências mais frequentes

| Ofício | Taiga | Deserto |
|---|---|---|
| Construtor | 125 andou sem chegar | 1.889 sem material |
| Fundidor | 1 | 812 sem cru, 382 sem arenito, 356 sem argila |
| Mineiro | 35 desvio falhou | 41 não saiu do lugar, 39 abaixo do caminho sem subir |
| Zelador | 377 sem caminho | 387 sem caminho |
| Pastor | 120 sem ovelha com lã | 117 sem ovelha com lã |
| Fazendeiro | 105 nada no raio (bambu e cana) | 122 nada no raio |
| Lenhador | 21 não se aproximou da árvore | 25 não se aproximou da árvore |

## Achados

1. 🔴 **P0. O Mineiro procurando pedra trava o jogo.**
   - Somando os dois mundos, 8.903 s de processamento, com pico de 4,4 s num tique. Cerca de 0 a 10 s por dia de jogo até o dia 18, e
     300 a 1.150 s por dia a partir do dia 32. Os valores por dia são aproximados.
   - **Causa:** com o minério perto esgotado, `MineOreLevels.next` e `MineStoneLevels.rooms` conferem salão por salão, bloco por bloco.
     Cada bloco pergunta duas vezes se é parte protegida da mina (`MineRock`), e a pergunta percorre todos os trechos já cavados
     (`MineRoute.protects`, `MineRound.supports`). Quanto mais velha a mina, mais trechos e mais salões.
   - Quando nada é achado, nada é guardado: a busca inteira se repete.
2. 🔴 **P0. O nivelamento trava o jogo por até 13 segundos.**
   - 4.428 s somando os dois mundos, com pico de 12,9 s num tique. Pesa a partir do dia 9 a 11.
   - **Causa:** `GradeWork.nearest` percorre a fila de 1.200 a 5.200 colunas até sete vezes por escolha e lê o mundo em cada uma. Todo
     aldeão sem pedido faz essa busca (Regra 481), e eram mais de 40 no fim. A resposta "nenhuma" também não é guardada.
   - Rende pouco no fim: cerca de 60 a 280 colunas a cada cinco dias, contra mais de 1.000 no começo.
   - O registro `mspt` do mod é uma média de 100 tiques e esconde essas travadas.
3. 🔴 **P0. 16 mortes na mesma cama enterrada (taiga).**
   - Todas por sufocamento, uma por dia entre os dias 15 e 39, com aldeões sem ofício, em -423 95 255.
   - Há uma casa inteira debaixo da terra em -424..-422, 94..96, 255..259: camas, baú, degraus e porta. Só a chaminé e a cerca aparecem.
   - O diário de blocos não tem nenhuma mudança do mod nesse ponto. **Quem enterrou não foi provado:** pode ter nascido assim ou sido
     coberto no nascimento da vila, antes de o diário começar.
   - **Causa das mortes (corrigida em 29-12):** `BedTeleport` mede o corpo de agora. A criança cabe no vão de um bloco, não sai, cresce e
     sufoca; a cama vaga e outra criança a recebe. O adulto não cabe e vai parar na superfície.
4. 🔴 **P1. Mineiros presos na mina do deserto.**
   - A produção caiu de cerca de 2.000 blocos por dia (dias 9 a 20) para cerca de 130 (dia 39 em diante).
   - Os pontos se repetem: 153 14 499, 153 38 499, 153 -10 499 e 150 66 484, este na boca da mina. Nos três pontos do poço, a maior
     parte das paradas é sem alvo escolhido.
   - O alvo costuma ficar 60 a 90 blocos abaixo ou do outro lado da rede. **Causa muito provável (29-12):** a mina
     está inteira a pé no mundo salvo, mas a busca do próximo lance na descida para em 256 posições, e com os salões abertos ela precisa de
     525 a 2.392 (`MineCircleLegs.SEARCH_LIMIT`). Falta o teste que reproduza a parada.
   - Outras 234 travas são pedidos de arenito na superfície, a 100 a 170 blocos.
5. 🟠 **P1. Falta arenito liso no deserto.** 1.889 peças postas de lado, 1.743 delas de arenito liso. O Fundidor largou 1.569 tarefas.
   Os Mineiros tinham 22 pedidos de ferro concluídos contra 16 de arenito, e a mina quase parada agravou.
6. 🟠 **P1. O pedido de ferro consome a mina.** Cerca de 48 mil blocos na taiga e 38 mil no deserto foram tirados atrás de ferro. O estoque
   terminou em 4 e 18. Um pedido de 64 ferros levou 9.153 blocos e 22 dias.
7. 🟠 **P1. A colheita da taiga parou no dia 31.** Batata, cenoura, beterraba e trigo chegaram a 640 e só voltam a ser colhidos abaixo de
   64 (Regra 432). As seis fazendas ficaram maduras, e os Fazendeiros, parados. **É a regra funcionando**, e a mudança é decisão do autor.
8. 🟠 **P1. Mais da metade dos aldeões sem ofício.** 48 de 77 e 43 de 78. As vagas não acompanham a população.
9. 🟠 **P1. Degraus na taiga.** Perto das casas, os maiores que 2 caíram de 4,5% para 3,3%, e os de 2, de 7,3% para 3,8%. Contando a
   diagonal, os de 2 subiram de 17,4% para 26,4%. 4.514 colunas subiram e desceram. O registro dá sete portas sem caminho, mas quatro das
   cinco que ele mostra têm caminho a pé no mundo salvo, e a quinta é a da casa enterrada (corrigido em 29-12). No deserto o terreno
   ficou bom: 99,5% a pé perto das casas e uma porta sem caminho.
10. 🟠 **P1. Lã branca.** Na taiga acabou no dia 36, com 549 lãs cinza guardadas. Vem da regra que tirou a lã surgida (Regra 769).
    O jogo sem mods tinge lã de outra cor com corante branco.
11. 🟡 **P2. O Mineiro da taiga repete o mesmo desvio.** 35 falhas de um só Mineiro perto de -462 8 107.
12. 🟡 **P2. Zelador parado com rua por calçar.** Cerca de 7.500 s na taiga e 9.200 s no deserto em `PAVING_PENDING`, para dois dos três.
13. 🟡 **P2. O log cresce demais.** `VC_KEEPER_PICK` tem 61 mil linhas e `VC_ACTIVITY`, 38 mil.

## Blocos que surgiram sozinhos

| Bloco | Taiga | Deserto (cobertura parcial) |
|---|---:|---:|
| Farinha de osso | 30.656 | 11.152 |
| Terra arada | 983 | 385 |
| Lavoura | 768 | 384 |
| Relva | 206 | 80 |
| Trigo | 206 | |
| Arenito liso | | 215 |
| Tora de carvalho | 60 | |
| Caminho de terra | 49 | |
| Bambu | 26 | |
| Ferro cru | | 21 |
| Cacto em vaso | | 7 |

Corantes também surgiram nos dois mundos.

## O que os jogos confirmaram

- **Regra 769:** nenhuma lã branca surgiu no baú, nos dois mundos.
- **Regra 775:** o resgate do Construtor atuou 3 vezes na taiga. Ainda houve 14 a 15 obras largadas sem progresso.
- **Regras 751 e 752:** a escada da mina da taiga não parou nenhuma vez. No deserto parou 13,9% do tempo.
- As outras regras da 0.4.337 à 0.4.343 não têm prova isolada nestes jogos.

## Placar

| Situação | Quantos | Achados |
|---|---:|---|
| Resolvidos | 0 | nenhum código foi alterado |
| Causa provada, abertos | 5 | 1, 2, 3 (as mortes), 7 e 10 |
| Causa por provar, abertos | 8 | 4, 5, 6, 8, 9, 11, 12 e 13 |

## Opções

As três alternativas de cada ponto, com as contas: [Alternativas para os dez pontos](../../technical/Alternativas-0.4.343-dez-pontos.md).

- 🅰️ **Só a lentidão (0.4.344).** Achados 1 e 2. Risco baixo. Opus, esforço alto.
- 🅱️ ⭐ **A causa do que é grave (0.4.344 e 0.4.345).** A opção A, mais a cama enterrada, os Mineiros presos, o ferro que segura o arenito e
  uma medida que mostre as travadas. Risco médio, por mexer no caminho do Mineiro. Opus, esforço alto.
- 🅲 **Estrutural (0.4.344 a 0.4.347, com ADR-108).** A opção B, mais um limite único de tempo por tique para todos os ofícios, vagas que
  acompanham a população, colheita que volta na metade do limite, lã tingida e os degraus da taiga. Risco maior. Opus, esforço alto a extra.

Para deixar os aldeões mais ativos, os achados 7, 8, 10 e 12 estão na opção C. A opção B ataca o tempo perdido do Mineiro, do Fundidor e do
Construtor no deserto.
