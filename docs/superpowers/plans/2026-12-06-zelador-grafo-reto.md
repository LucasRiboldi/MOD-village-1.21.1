# Plano C — Zelador: nivelamento estrutural do grafo

## Objetivo

Corrigir a aparência e a passagem do grafo da mina e das ruas. O Zelador deve
remover blocos naturais isolados e pequenas oscilações de altura que fazem uma
linha longa subir e voltar logo depois. A solução deve medir o resultado por
área, sem apagar rampas legítimas, escadas da mina, água, obras ou proteção.

Este documento registra o plano de implementação. Nenhum código desta correção
foi alterado nesta etapa.

## Comportamento esperado

1. Detectar blocos naturais isolados no caminho, como nos playtests. Remover
   somente bloco natural fora de estrutura, plantação, curral, obra, água,
   entrada da mina ou terreno protegido.
2. Detectar oscilações curtas no caminho do grafo: `h, h+1, h` e `h, h-1, h`,
   com até três colunas intermediárias.
3. Nivelar a oscilação para a altura estável vizinha, nos dois sentidos.
4. Preservar rampas monotônicas, curvas reais, escadas, descidas da mina e
   diferenças exigidas por estruturas ou água.
5. Executar pelo `GradeWork` e `GroundSmoothing`, com caminhada e custo do
   Zelador. O renderizador não altera blocos.
6. Recalcular plano e representação visual após alteração, no máximo uma vez
   por dia, sem recalcular a mesma área em loop.
7. Registrar por área: detectado, corrigido, protegido, pendente e motivo.

## Proteções obrigatórias

- Não remover blocos de estruturas, obras abertas, portas, plantações, currais,
  entrada ou escada da mina.
- Não alterar água, lava, blocos do jogador ou blocos protegidos.
- Não transformar descida funcional do grafo em piso plano.
- Usar altura planejada para decidir. O mundo é a fonte da verdade do bloco.
- Manter Regra 330, Regra 364, Regra 391 e ADR-063.

## Desenho técnico

### Núcleo puro

Adicionar ao levantamento uma detecção de `PathOscillation`:

- recebe colunas conectadas, altura planejada, vizinhos e proteção;
- identifica linha de base estável e excursão de amplitude máxima 1;
- aceita somente excursão curta, limitada a três colunas;
- gera alvo de nivelamento e motivo explícito;
- não importa Minecraft, Fabric ou classes de mundo.

Reutilizar `GradePlan`, `TerrainDefects` e tipos de alvo existentes quando isso
evitar duplicação. Não criar estado persistente se o plano puder vir do mundo.

### Execução Fabric

- `GroundKeeper` mantém prioridade de portas, caminhos, solo e plano de alturas.
- `GradeWork` executa alvos de oscilação como qualquer alvo do plano.
- `GroundSmoothing` remove ou preenche coluna, respeitando altura, material e
  proteção.
- Comando/renderizador lê plano atualizado; não cria segunda verdade de altura.

### Métricas

Ampliar `VC_GRADE` ou relatório existente:

| Métrica | Significado |
|---|---|
| `isolated_detected` | blocos isolados encontrados |
| `isolated_fixed` | blocos isolados removidos |
| `path_oscillation_detected` | oscilações curtas encontradas |
| `path_oscillation_fixed` | oscilações niveladas |
| `path_oscillation_protected` | oscilações rejeitadas por proteção |
| `path_oscillation_pending` | alvos não executados |
| `path_oscillation_reason` | proteção, acesso ou orçamento |
| `area_id` | área da vila/mina auditada |

Separar contagens por vila e área. O relatório deve comparar antes/depois e
mostrar redução de pendências sem regressão de acesso.

## Ordem de implementação

1. Criar testes unitários falhos para subida/descida de uma, duas e três colunas.
2. Cobrir dois sentidos, linha reta válida, rampa legítima e proteção.
3. Implementar detecção pura e rodar testes do núcleo.
4. Integrar alvos ao `GradeWork`; adicionar GameTests com caminho, bloco isolado,
   estrutura protegida e escada da mina.
5. Adicionar métricas e validar parser/relatório `VC_*`.
6. Rodar build, testes, GameTests e Sentinela.
7. Gerar JAR candidato e roteiro de playtest. Confirmar só após evidência no jogo.

## Critérios de aceite

- Oscilação natural de até três colunas volta à altura da linha.
- Rampa, escada da mina ou curva protegida permanece intacta.
- Bloco isolado elegível é removido pelo Zelador, não por outra profissão.
- Caminho segue transitável após várias expansões.
- Não há loop de recálculo ou repetição infinita do alvo.
- Logs mostram contagens por área e motivo de cada pendência.
- Testes passam e playtest confirma o resultado visual.

## Verificação prevista

```powershell
./gradlew.bat test
./gradlew.bat runGametest
python -m pytest tests/test_game_report.py tests/test_sim_gate.py tests/test_time_ledger.py
./gradlew.bat build
```

Após implementação: revisar diff, rodar Sentinela, executar `remapJar`, copiar
JAR para `downloads/` e TLauncher, comparar SHA-256 e atualizar `STATE.md`,
`TODO.md` e `docs/archive/technical/Development-Log.md` com resultados reais.

## Próximo agente

Ler este plano e `HANDOFF.md`. Começar pela linha de base e pelos testes falhos
do núcleo. Não incluir mudanças antigas do worktree neste commit. Implementar
em branch própria, conforme ADR-035, e marcar candidata só após build e playtest.
