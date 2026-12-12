# Regra: filtragem de saída de ferramentas

- Antes de um comando com saída volumosa (testes, build, logs), use flags silenciosas (`-q`, `--quiet`, `--no-progress`) ou redirecione para arquivo e traga só o resumo.
- Testes: traga **apenas as falhas** e a contagem final, nunca a suíte inteira.
- Logs: filtre por nível (`ERROR`, `WARN`) ou padrão relevante antes de trazer o resultado.
- Se precisar da saída completa, delegue a um subagente e peça só o resumo de volta.
