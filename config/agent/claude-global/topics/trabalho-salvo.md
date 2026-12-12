# Trabalho salvo tem prioridade sobre economia

**Esta regra vence a orquestração econômica abaixo sempre que as duas colidirem.**
Contexto gasto é recuperável; trabalho verificado e não commitado, não.

## Reserve orçamento para fechar o ciclo

Nunca chegue ao fim do contexto com trabalho pronto e não salvo. Antes de
entrar numa fase cara (varredura ampla, refatoração grande, série de
subagentes, build/teste longo), garanta que o que já está pronto e verificado
está commitado. Trate `commit` — e `push`/`deploy` quando o usuário já os
autorizou — como parte de "terminado", não como um passo opcional no fim.

## Commit por marco, não por sessão

Não acumule uma sessão inteira num único commit final. A cada marco
**concluído e verificado** (build/teste/lint passando), commite. Um marco é
uma unidade que faz sentido sozinha no histórico — não um checkpoint
arbitrário, e nunca código quebrado só para "salvar".

Se o usuário pediu commit/push uma vez naquele fluxo de trabalho, siga
commitando os marcos seguintes do mesmo fluxo sem perguntar de novo. Ações
novas e irreversíveis (deploy de produção, force push, release) continuam
pedindo confirmação.

## Quando o contexto estiver ficando longo

Pare de produzir e salve. Nessa ordem:
1. Commite o que está pronto e verificado.
2. Faça push, se já autorizado.
3. Registre em memória o estado real: o que ficou faltando, o que não foi
   verificado, qual o próximo passo concreto.
4. Só então continue, ou entregue o resumo.

## Honestidade sobre o que ficou fora

Ao commitar, o que não foi verificado não entra na mensagem como se tivesse
sido. Se algo ficou pela metade, diga na resposta e registre em memória —
histórico que mente é pior que histórico curto.
