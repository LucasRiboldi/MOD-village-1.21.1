# Design: README vitrine do Village Colony

## Intenção

Transformar o `README.md` em uma porta de entrada visual, colorida e didática para jogadores, contribuidores e agentes de IA.

## Abordagens consideradas

- **A — Visual leve:** emojis, badges e Mermaid. Menor risco, menor impacto visual.
- **B — Visual didático:** A + diagramas, comandos destacados e seção de continuidade. Melhor equilíbrio técnico.
- **C — README vitrine:** B + screenshots reais, galeria, fluxo visual da vila, changelog resumido e orientação de instalação. Escolhida pelo autor.

## Escopo escolhido

- Criar cabeçalho visual com identidade do mod, estado atual e links úteis.
- Adicionar badges somente quando representarem dados verificáveis.
- Usar imagens existentes do projeto quando adequadas; gerar imagens novas apenas se faltarem recursos coerentes.
- Adicionar diagramas Mermaid para ciclo da vila, profissões, mina e fluxo de diagnóstico.
- Organizar instalação, comandos, testes, métricas, pendências e continuidade em blocos claros.
- Preservar conteúdo técnico importante e links existentes.
- Usar emojis como sinalização, sem substituir texto.

## Não escopo

- Não alterar código Java.
- Não inventar status, comandos, versões ou métricas.
- Não adicionar dependências ao projeto.
- Não publicar imagens externas sem fonte ou licença clara.

## Critério de aceitação

- README renderiza corretamente em GitHub.
- Links locais e URLs principais permanecem válidos.
- Comandos continuam copiáveis.
- Seções para usuário leigo e agente técnico ficam separadas.
- Testes de documentação passam.
