# Ficha — <Subsistema>

**Fase 3 da Operação Road to 1.0.** Commit `5c807933`. Autor da ficha: subagente de leitura; conferência por amostra
registrada em `../19-AUDIT-COVERAGE.md`. Caminhos relativos a `src/main/java/com/villagecolony/`.
Etiquetas: [FATO] (visto no código, com arquivo:linha), [INFERÊNCIA], [HIPÓTESE], [NÃO VERIFICADO].

## 1. Identificação
Nome, pacotes, classes principais (até 15), total de tipos do subsistema.

## 2. Objetivo e responsabilidade
O que ele resolve para a vila, em 2–4 frases. O que **não** é dele.

## 3. Arquitetura interna
Como as classes se dividem; diagrama Mermaid curto se ajudar.

## 4. Métodos relevantes
Tabela: método (arquivo:linha) | quem chama | o que faz | efeito colateral no mundo ou no estado.

## 5. Estados
Estados, transições, quem dispara (arquivo:linha). Estado em memória × persistido.

## 6. Entradas e saídas
O que lê (mundo, registros, save, eventos) e o que escreve.

## 7. Dependências
Subsistemas de que depende e que dependem dele.

## 8. Regras
Regras de `docs/RULES.md` que governam o subsistema: ID, título curto, onde o código a cita (arquivo:linha) ou
"não citada no código". Não declare uma regra implementada só porque é citada.

## 9. Testes
Unitários e GameTests que exercitam o subsistema (arquivo), e o que **não** está coberto.

## 10. Riscos, problemas e conflitos
Cada item com etiqueta e arquivo:linha. Marque os que já constam em `../08-FINDINGS.md` pelo ID.

## 11. Limitações desta ficha
O que não foi lido.

## 12. Critérios de aceitação para a 1.0 (proposta)
3–6 critérios verificáveis (comando, teste ou observação em jogo), sem inventar regra nova.
