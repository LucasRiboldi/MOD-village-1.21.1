# Disciplina de ferramentas (search-first)

- **Busque antes de ler**: se `graphify-out/graph.json` existir, `graphify query "<pergunta>"` primeiro (o hook do graphify exige); depois `Grep`/`Glob` para localizar; depois `Read` só na faixa exata (`offset`/`limit`). Arquivo >100 linhas nunca é lido inteiro por padrão.
- **Não releia** arquivo já no contexto, salvo se foi modificado desde a última leitura.
- Para **acrescentar** ao fim de um arquivo, use `Edit` com âncora perto do fim, sem ler o arquivo todo.
- Antes de busca ampla, veja a estrutura de diretórios (`find . -type d -maxdepth 3 | head`); evite `grep -r` cego.
