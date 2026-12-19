# ADR-087 — A mina absorve a estrutura que ela toca

**Estado:** decisão do autor em 2026-12-19, opção B ("Bunker + recolher tudo") da auditoria do jogo da 0.4.274
(`docs/testing/relatorios/jogo-20261219-0101-bunker-e-estruturas.md`). Regra 558. Emenda as ADR-076 e ADR-079.

## Evidência

No jogo da 0.4.274 a mina passou por uma mina abandonada, uma câmara de provação e quatro masmorras. O mineiro só
cavava pedra e minério: madeira, trilho, carrinho e baú ficavam, e a casca da Regra 427 tapava a entrada. O autor pediu
que essas estruturas entrem no grafo da mina e que o mineiro recolha todo tipo de bloco.

## Decisão

1. **O trecho.** Cada peça de estrutura que a mina encosta vira um `MineAnnex` (uma caixa) em `MineGraph.annexes()` e é
   salva com a mina. O vão do trecho conta como passagem para andar, para a casca e para a luz.
2. **Como se acha.** As peças saem do registro de estruturas do próprio jogo (`StructureAccessor`), então vale qualquer
   estrutura, inclusive de outro mod; a vila fica de fora. A masmorra não é registrada pelo jogo: ela se acha pelo
   gerador de monstros, e o tamanho da sala pela parede de pedregulho.
3. **O limite.** O trecho é cortado na caixa do plano da mina e 5 blocos abaixo da boca. As peças entram uma a uma, à
   medida que o mineiro chega nelas.
4. **O fechamento.** O vão que dá para caverna, líquido ou peça fora da área fecha com a pedra da casca. O vão para outra
   peça dentro da área fica aberto.
5. **O que se recolhe.** Todo bloco que o subsolo natural não gera e a mina não usa na parede. Pedregulho comum fica: é a
   pedra da casca. O que o jogador, a colônia ou a vila puseram fica (Regra 3).
6. **A ordem.** O gerador de monstros, depois o que guarda itens, depois o mais perto. O bloco que serve de chão vira
   pedra da casca no mesmo tique. Até 32 blocos por tarefa, para a pedra pedida não parar.
7. **O destino.** Baús da vila, depois o baú do mineiro, depois o chão. O item encantado, gasto ou com poção entra como é.
   O carrinho sai com o conteúdo.

## O que não foi escolhido

- **Só o bunker (opção A):** deixava as notas 2 a 4 do autor sem resposta.
- **Cavar a estrutura como rocha comum:** perderia o chão de tábua, o conteúdo dos baús e os carrinhos.
- **Absorver a estrutura inteira de uma vez:** uma câmara de provação tem 237 peças; a mina sairia da própria área.

## Consequências

- O bloco alto demais para o braço do mineiro fica.
- O jogo não anota quem pôs um bloco. A proteção do que é do jogador usa o diário de blocos, que vale desde que o mundo
  foi aberto: um baú que o jogador pôs numa dessas estruturas numa sessão anterior pode ser recolhido.
- Monstro que já nasceu na masmorra continua lá até morrer. O gerador sai primeiro e o trecho ganha tochas.
- O save ganha a lista `annexes`. Mundo antigo abre sem ela.
