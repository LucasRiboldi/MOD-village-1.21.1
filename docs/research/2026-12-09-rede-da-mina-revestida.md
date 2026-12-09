# Rede da mina revestida — pesquisa da ideia do autor (2026-12-09)

Pedido do autor (M2, opção C, 09-12): "todo caminho fica salvo de conhecimento dos mineiros e protegido contra aparição
de blocos, buracos são tapados, e são adicionados/substituídos automaticamente ao redor da chapa de perfuração 3x3
blocos de pedras de tipos mesclados (criando o ambiente da mina fechado sempre parecendo uma mina, mesmo que o caminho
siga por uma direção que tem água ela não entra no espaço da mina e cria-se a estrutura externa de proteção mesmo que o
interno esteja oco)". Estado: entendimento devolvido ao autor para confirmação; nada implementado.

## O que já existe

| Peça | Onde | Cobre |
|---|---|---|
| Mapa da mina gravado no mundo | `MineGraph` + `MineGraphSave` (rondas com direção, tamanho e forma; estágios da escada) | escada, salões, rondas |
| Passagem planejada protegida das mãos do mineiro | `MineRoute.protects` (Regra 119, ADR-025) | escada e ramais |
| Conserto da escada a cada 200 tiques | `MineStairKeeper.check` (Regra 423) | só a escada |
| Bloco de enchimento | `MineFill.fillAt` (pedregulho; arenito no deserto) e `MineFill.compacted` (areia e cascalho firmes) | piso, selo, tapa-buraco |
| Selo de líquido | `MineStairSeal` (Regra 421) | só a escada |
| Galeria para diante de líquido | `MineRounds.safeRow` | galerias |
| Material sem origem física | permitido (ADR-028), exceto lava (ADR-034) | — |

## O que falta para a ideia

1. **Rede planejada por nível (opção C):** corredor principal e galerias laterais planejados de uma vez e gravados no
   `MineGraph`, para todo mineiro da colônia conhecer o mesmo mapa.
2. **Guarda da rede inteira:** a conferência da Regra 423 passa da escada para todo caminho gravado: bloco que surge
   dentro vira o próximo corte; buraco no chão é tapado.
3. **Casca:** anel de 1 bloco (chão, paredes e teto) em volta do miolo 3×3, de pedras mescladas, posto na hora em que a
   fileira é aberta.

## Fatos do Minecraft que mandam na ordem

- [INFERÊNCIA] Fluido só avança para vizinho que aceita fluido, no tique agendado depois da mudança do bloco
  (`FlowableFluid`). Se a casca da fileira é posta antes do miolo abrir, a água e a lava de fora não têm por onde entrar.
- [INFERÊNCIA] Areia e cascalho caem quando perdem o apoio (`FallingBlock`). O teto da casca troca o bloco que cai antes
  de o miolo abaixo abrir; `MineFill.compacted` já faz essa troca.
- [FATO] `MineReturn.isVillageShell`: a 5 blocos abaixo do chão da vila nada é cavado nem posto; a rede fica fora dessa
  faixa.

## Acréscimos do autor (09-12, segunda mensagem)

- "precisa ser adicionado sistema de proteção contra blocos que caem, fazendo a substituição deles [por] blocos
  semelhantes firmes, para não entravar a mina" — areia vira arenito, areia vermelha vira arenito vermelho, cascalho vira
  pedregulho (`MineFill.compacted` já tem a troca).
- "os minérios que são retirados por essa funcionalidade são recolhidos, carvão, ferro, diamante, entre outros preciosos".
- "a primeira descida da mina deve ter uma escadaria reta de 10 blocos de descida".
- "toda geração do desenho da mina deve ir descendo até o fundo máximo do mapa". [FATO] Hoje o desenho já se aprofunda
  até `MineShaft.MINEABLE_BOTTOM` (-63) por `MineShaft.deepened()`; o leito de rocha (y −64 a −60) é o limite real.

## Pontos que dependem do autor

Tamanhos da rede, mistura de pedras, o que fazer com minério na casca, e se a casca vale também para a escada, os
patamares e os salões. Ver a pergunta de confirmação enviada em 09-12.
