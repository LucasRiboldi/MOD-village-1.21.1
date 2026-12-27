# ADR-080 — Turno, abrigo e entrega na mina

**2026-12-12 · Opção C aprovada pelo autor · Candidata 0.4.233**

Emenda à [ADR-077](ADR-077-bunker-da-mina.md). Mantém o traçado da [ADR-079](ADR-079-mina-planejada-e-preenchida.md) e a exclusividade da descida.

## Evidência

Na 0.4.231, a sala abriu às 16h29min39s sem registro de vínculo de cama. O relógio subtraía `Long.MIN_VALUE` na primeira chamada e voltava antes de se atualizar. Houve 35 devoluções em 36 atribuições e nenhuma conclusão. Em 21 devoluções o diário não mostrou corte. A espera pelo único ramal apareceu em 309 amostras de expediente. Esses números não identificam sozinhos a causa de cada encalhe.

## Decisão

- O bunker ativo oferece quatro camas desde a abertura. Em sala antiga carregada, completa apenas posições vazias com apoio. Reserva os pontos de interesse inclusive nas vagas. A revisão começa na primeira passagem e reinicia se o relógio voltar. Mantêm-se folga e transferência de nível.
- `MineArea` compartilha a geometria entre cérebro e navegação. A revisão do grafo invalida o índice. O mixin existente delega antes do cérebro. Bloqueia-se a entrada infantil pela navegação e o cortejo dentro da mina. A criança encontrada dentro recebe destino de saída.
- O perigo interrompe a extração e libera a frente. O mineiro procura um bunker acessível. Sem caminho, continua a fuga do jogo. A passagem precisa estar livre para fechar a porta.
- `MineWalk` confere piso, passagem e trechos carregados antes de indicar o próximo segmento. A busca visita até 768 posições e indica até seis passos por vez. Uma rota menor comprova avanço. O desenho da mina por si só não autoriza caminhar nem quebrar blocos.
- Com outro titular presente na mina, a busca lateral examina até 96 posições alcançáveis e reserva minério exposto e apoio distintos. Ferro ou carvão pedidos precedem diamante e esmeralda. O explorador não abre atalhos. Sem alvo seguro, permanecem as regras de corte lateral e espera.
- `MinerHaul` conserva os depósitos durante reatribuições da mesma tarefa em memória. O total armazenado e a quantidade do item pedido são separados. O diário `MINED` informa `task`, `wanted`, `deposited` e `progress`.

## Limites e verificação

Sem nova gravação no mundo. O saldo parcial não sobrevive à reinicialização. Nenhuma outra profissão assume a descida. Este trabalho não implementa o preenchimento da ADR-079.

`MineShiftGameTest` cobre a primeira passagem, reserva, criança, cortejo, pânico, porta, três mineiros, caminho interrompido e entrega no baú. `SecondMineCampGameTest` cobre a permanência do titular. No jogo real, medir conclusão por pedido, espera em expediente, devoluções sem corte, encalhes e uso das camas.

## Emenda de 2026-12-19 — quem saiu debaixo da terra volta à mina (Regra 565, opção B do autor)

No jogo da 0.4.276, mineiros que caíram numa fenda ficaram até 3.100 tiques num beco: `MineWalk` só sabia voltar para
a boca. Abaixo da boca e fora das células da mina, o mineiro agora anda pela caverna até a célula aberta da mina mais
perto, com queda de no máximo 3 blocos, e o atalho da boca não vale para ele.

## Emenda de 2026-12-24 — um mapa só para escolher e andar (Regras 631 a 633, opção B do autor)

No jogo da 0.4.302 o nível de y 5 tinha 41 regiões separadas a pé. A escolha da pedra só conferia o caminho de perto, a
rota parava em 768 posições num salão de 1.794, e a galeria lateral era cavada de longe antes do corredor chegar nela.

- `MineReach` guarda por 100 tiques as posições a pé do nível, até 8.192, com a regra de passo do `MineWalk`. Só responde
  "sem caminho" quando o mapa está completo, feito no mesmo tique, e quando o mineiro está na parte que liga a um salão.
- `MineWalk.toward` também visita até 8.192 posições. As 96 da frente lateral (Regra 476) ficam como estão.
- `MineRounds` só entra na galeria lateral quando o corredor é passagem até ela.
- `MineCasing` (ADR-105) fecha piso, teto e paredes da fileira que uma caverna já abriu.
