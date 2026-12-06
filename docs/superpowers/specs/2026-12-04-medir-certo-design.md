# Design — F1a: Medir certo

## Intenção

Fechar a issue #121 e a base de VC-FEATURE-0007. A telemetria deve distinguir
produção, deslocamentos, bloqueios, ócio, falhas e ausência de demanda.

## Escopo

- Ampliar a classificação de `WorkTime` sem duplicar o sistema de amostragem.
- Emitir uma versão nova de `VC_TIME`, mantendo o domínio da janela atual.
- Atualizar `scripts/time_ledger.py` e `scripts/game_report.py` para a régua de
  DEC-103/103a.
- Cobrir classificação, percentuais, vereditos e compatibilidade de linha.
- Preservar badges, timeline e regras de especialização existentes.

Fora do escopo: corrigir o comportamento dos ofícios, resgates, geração
assistida, persistência nova ou playtest do autor.

## Estados

O ledger usará oito estados canônicos:

- `WORK`: atividade do próprio ofício, transporte do ofício ou busca de recurso.
- `PROFESSIONAL_TRAVEL`: caminho até local profissional.
- `LOGISTICS_TRAVEL`: retorno ou deslocamento para abastecimento.
- `PRODUCTIVE_BLOCKED`: tarefa profissional bloqueada ou aguardando matéria-prima.
- `IDLE`: caminhada sem objetivo ou parado sem atividade.
- `NAVIGATION_FAILURE`: encalhe diagnosticado por navegação.
- `BEHAVIOR_FAILURE`: falha de comportamento diagnosticada.
- `NO_DEMAND`: ofício sem demanda; aparece separado e não entra na Regra 51.

## Abordagem escolhida

Estender `WorkTime` e versionar o formato da linha. Um ledger paralelo manteria
duas fontes de verdade e permitiria números divergentes. A classificação nova
será adaptada aos sinais existentes; sinais ausentes permanecerão explícitos
como hipótese não diagnosticada, sem inventar falha.

`time_ledger.py` calculará os indicadores da DEC-103: trabalho efetivo,
deslocamento profissional, deslocamento logístico, bloqueio, ócio, falhas e
sem demanda. `game_report.py` reutilizará esses mesmos cálculos.

## Testes e verificação

1. Testes unitários falhando para estados e percentuais novos.
2. Implementação mínima.
3. `./gradlew.bat test` e `./gradlew.bat build`.
4. GameTests existentes relacionados à telemetria.
5. `python scripts/time_ledger.py` com fixture de linha nova e antiga.

O resultado será candidato até playtest do autor com a régua nova.
