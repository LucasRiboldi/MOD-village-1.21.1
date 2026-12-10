# 17 — Avaliação de qualidade (ISO/IEC 25010)

**Fase 14 da Operação Road to 1.0.** Data: 2026-12-02. Código igual ao de `5c807933` (0.4.155).

## Método

Usa **a mesma régua** de `docs/audit/2026-11-13-avaliacao-qualidade.md`, para que a nota seja comparável: as 12
dimensões, os mesmos pesos (que somam 100 e favorecem o que o jogador sente) e a mesma escala de 0 a 10. A diferença
está nas evidências. Em 13-11 elas vinham de leitura e de logs. Agora a maior parte foi **medida ou conferida** nas
fases 0 a 13, e cada nota cita a descoberta do [08](08-FINDINGS.md) que a sustenta.

Nota é julgamento, não medida. A tabela mostra o que pesou para cada uma. Outro avaliador com as mesmas evidências pode
dar meio ponto de diferença.

## Notas

| # | Dimensão (ISO 25010) | Peso | 13-11 | **12-01** | O que mudou, com evidência |
|---|---|---:|---:|---:|---|
| D1 | Arquitetura e modularidade (manutenibilidade) | 6% | 6 | **6** | `core` sem Minecraft confirmado no bytecode; ciclo de 10 pacotes em `fabric` (VC-ARCH-0001); 386 estáticos mutáveis (VC-DEBT-0001); a produção dobrou para 784 arquivos sem mudar a forma |
| D2 | Lógica e regras de negócio (adequação funcional) | 15% | 4 | **4** | 391 regras rastreadas, 302 com teste da cláusula principal e nenhuma sem código (05). Mas **8 de 9 ofícios violam a Regra 51** (VC-FEATURE-0007), há 8 regras contraditórias e texto atrasado (VC-DOC-0005), e há máquinas de estado sem prazo (grupo G3) |
| D3 | Confiabilidade e save (confiabilidade) | 10% | 6 | **5** | Ida e volta do save íntegra e nenhuma duplicação de item. Mas as sondas **confirmaram** quatro defeitos: versão futura rebaixada, fusão que perde obra pendente, `resetAll` interrompido e estados sem versão que apagam em silêncio (12) |
| D4 | Desempenho (eficiência) | 10% | 5 | **4** | O ciclo longo, com 1 colônia, tem p95 de 150 ms e máximo de 207 ms (era máximo de 93 ms), e cresce durante o jogo (VC-PERF-0004); o mod ocupa de 12% a 16% da thread numa vila pequena (era 2,4%); 219 avisos de atraso sem causa achada (11) |
| D5 | Testes (testabilidade) | 10% | 6 | **6** | Sentinela `full` toda verde; 77% das baterias inteiras limpas (eram cerca de 51%). Mas o PIT está **no limite exato** (84,68%), o save tem 59% de cobertura de jogo, há 5 testes que passam sem executar o cenário e 38 testes faltando para as descobertas (10) |
| D6 | Qualidade do código (manutenibilidade) | 5% | 6 | **5** | 0 aviso do Error Prone e duplicação baixa (0,35%). Mas são 194 métodos acima de 15 de complexidade cognitiva (eram 148), 870 imports sem uso e NullAway só no `core` (09) |
| D7 | Compatibilidade | 10% | 5 | **5** | Os 17 alvos de mixin conferidos no 1.21.1 e o servidor dedicado roda (13). Continuam sem teste: outros mods, multijogador e cliente Vanilla. O jogador roda Loader 0.17.2 e o teste usa 0.19.3; o mod aceita qualquer 1.21.x com um lambda sintético como alvo |
| D8 | Experiência do jogador (usabilidade) | 10% | 3 | **3** | Mensagens com `Text.literal` subiram de 49 para 63, contra 25 traduzíveis; continua sem `/vc config`, sem pausa e sem guia; o construtor teleporta o jogador; baú nomeado é adotado (VC-CONFLICT-0018) |
| D9 | Segurança | 5% | 6 | **6** | Nenhum segredo no git, o pacote C2S confere a permissão, ações fixadas por SHA. Continuam 5 subcomandos sem permissão e diários sem teto de disco (16) |
| D10 | Ferramentas, build e CI (manutenibilidade) | 5% | 7 | **6** | A **`v0.4.155-alpha` foi publicada fora do `release.yml`** com o CI vermelho (VC-REL-0001); a release recompila o JAR; 23 das 40 últimas rodadas do CI falharam; a Sentinela não repete o CI |
| D11 | Documentação e organização (manutenibilidade) | 6% | 4 | **5** | `STATE.md` caiu de 1.095 para 165 linhas (teto 150) e `TODO.md` de 671 para 466. Mas o texto das regras ficou para trás do código (VC-DOC-0005) e o `SYSTEM-MAP` está desatualizado |
| D12 | Processo e prontidão para publicar | 8% | 4 | **4** | Ainda sem declaração de uso de IA no README, sem procedência das texturas, do ícone e das estruturas `majest_` (VC-LIC-0001), e sem páginas nas plataformas |

| | 13-11 | **12-01** |
|---|---:|---:|
| Média simples | 5,2 | **4,9** |
| **Média ponderada** (meta 1.0) | 5,0 | **4,7** |

[INFERÊNCIA] A queda de 0,3 ponto **não quer dizer que o projeto piorou em tudo**. Documentação e testes melhoraram.
Duas coisas pesaram mais:

1. **Medir em vez de ler.** Desempenho e save foram medidos e mostraram problemas que a leitura de 13-11 dava como
   "provável" ou não via.
2. **O produto cresceu** (de 375 para 784 arquivos) **sem que o centro da 1.0 andasse.** A vila ainda não trabalha sozinha
   (Regra 51), o jogador ainda não tem guia nem controle, e a publicação continua bloqueada pelos assets.

## Dimensões que bloqueiam a 1.0

As mesmas de 13-11: **D2, D3, D4, D7, D8 e D12**. Em todas, a nota está em 5 ou menos.

## Painel de métricas

| Indicador | Valor |
|---|---|
| Arquivos versionados / de produção / linhas de produção | 2.711 / 784 / 127.155 |
| Subsistemas mapeados | 12, mais 7 profissões (20 fichas) |
| Regras | 391: 302 validadas (34 com ressalva), 26 substituídas, 20 sem teste, 17 parciais, 9 obsoletas, 8 contraditórias |
| Descobertas abertas | 108; S0/S1: 0; S2: 7; S3: 69; S4: 32 |
| Falsos positivos eliminados | 5 no 08, mais 19 da fase 6 |
| Decisões pendentes do autor | 15 descobertas marcadas **D**, mais DEC-004 e DEC-006 |
| Testes | 1.927 `@Test`, 1.309 `@GameTest`, 4 propriedades jqwik, 219 testes Python |
| Cobertura (bateria de jogo) | 81,3% das linhas, 68,7% dos ramos |
| Mutação (PIT, `core`) | 84,68% (limiar 85) |
| Baterias inteiras limpas (histórico local) | 116 de 151 (77%) |
| Ciclo longo (jogo da 0.4.155) | média 55 ms, p95 151 ms, máximo 207 ms |
| Regra 51 (ócio ≤ 15%) | 1 de 9 ofícios cumpre |
| Construções que saem só de rota física | 23 de 34 |
