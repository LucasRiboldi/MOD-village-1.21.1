# ADR-088 — Uma guarda única contra travamento, para todas as profissões

**Estado:** aceita. Decisão do autor em 2026-12-19, opção C da auditoria dos dois jogos da 0.4.279
([causas](../testing/relatorios/jogo-20261219-1320-causas.md)). A 0.4.285 observa todos os aldeões da colônia e aplica os dois
primeiros degraus só ao mineiro (opção B do item 6, Regra 577). O plano por versão está em
[`Plano-0.4.280-opcao-C.md`](../technical/Plano-0.4.280-opcao-C.md). As emendas às Regras 128, 142, 309 e 403 dependem dos degraus seguintes.

## Evidência

No deserto da 0.4.279, sete aldeões ficaram parados no mesmo lugar de 2,6 a 11,7 dias, e o mineiro passou 14 dos 17 dias
quase sem cavar. Já existem cinco guardas, e cada caso passou por um buraco entre elas:

| Guarda de hoje | O que mede | O buraco |
|---|---|---|
| `WorkStall` (300 tiques) | parado no mesmo bloco, andando para um alvo | só roda dentro do ofício; quem oscila entre dois blocos escapa |
| `MineLease` e o prazo da descida | chegou mais perto da pedra | cada lado do degrau zera o prazo do outro (`MinerSteps.step`) |
| `IdleWatch` (Regra 128, 300 s) | esperando com tarefa | quem não tem tarefa sai da conta; larga a tarefa, mas não tira o aldeão do lugar |
| `TaskProgressWatch` (Regra 128, 300 s) | tarefa sem progresso útil | o mesmo: sem tarefa não conta, e a tarefa volta para o mesmo aldeão preso |
| `NightHome` (Regra 142) | sem caminho até a cama, à noite | sem cama desiste; com animal na corda desiste (Regra 403) |

## Decisão

1. **Uma guarda por aldeão, não por ofício.** Ela vale para todo aldeão da colônia, com ou sem profissão, com ou sem tarefa,
   com ou sem cama, de dia e de noite.
2. **Uma pergunta só:** ele mudou o mundo, ou saiu de uma área pequena, desde a última marca? Oscilar entre dois pontos próximos
   conta como parado. Trocar de alvo, de tarefa ou de prazo não zera a conta; só trabalho feito ou deslocamento real zera.
3. **Quem está parado de propósito não conta:** dormindo, trabalhando na bancada, fora da área que o jogo move
   (`ActiveArea`, Regra 567), na reunião do fim do dia ou à espera de um ramal da mina cujo dono avança.
4. **Uma escada de respostas, sempre na mesma ordem:** refazer o caminho; largar o alvo, que descansa; largar a tarefa, que vai
   para outro aldeão; e, por último, levar o aldeão a um lugar seguro (a cama e, sem cama, o centro a pé da vila).
5. **O lugar também é lembrado.** Onde alguém precisou do último degrau, a colônia evita mandar outro por um tempo.
6. **As guardas antigas não somem de uma vez.** Elas viram fontes da guarda única, uma profissão por versão. Uma guarda antiga só sai
   quando o teste dela passa pela nova.
7. **Tudo no registro.** Cada degrau sai em `VC_STUCK`, com o aldeão, o ofício, o lugar, há quanto tempo e o degrau.

### Limites iniciais da 0.4.285

- Uma amostra a cada 20 tiques e área de 2 blocos de raio. Aos 200 tiques sem progresso (10 segundos), registra `observed`.
- Só no mineiro com alvo de trabalho, a partir de 240 tiques (12 segundos), descarta o caminho antigo e registra `reroute`.
- Se o mesmo alvo continuar travado por mais 120 tiques (6 segundos), registra `target_wait`, usa a pausa já prevista em
  `MineMarks` e solta a pedra. O pedido fica reservado ao mineiro.
- Os prazos são iniciais. O playtest no deserto deve conferir a frequência e a utilidade dos registros antes de ampliar as ações.

## O que não foi escolhido

- **A, só destravar:** fecha três buracos e deixa a próxima combinação passar.
- **B, corrigir as causas sem a guarda:** cada causa nova volta a travar um aldeão por dias até alguém ver no registro.

## Consequências

- O último degrau é um teleporte. Ele já existe (`BedTeleport.toSafety`, Regra 114) e continua sendo a exceção. Se ele subir no
  jogo, a causa é outra e precisa de correção própria.
- Um erro na guarda afeta todas as profissões. Por isso ela entra depois das correções de causa, e começa só medindo.
- O pastor deixa de ter entrega sem prazo. O animal largado fica amarrado na cerca mais perto, como na Regra 269.
- Nenhuma profissão assume o serviço de outra (regra temporária de 02-11). O serviço alternativo é sempre do próprio ofício.
