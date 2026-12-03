# Contribuir com o Village Colony

O projeto é conduzido pelo autor com agentes (Claude Code e Codex). As regras completas estão em
[`CLAUDE.md`](CLAUDE.md) e [`AGENTS.md`](AGENTS.md); este arquivo resume o caminho de uma mudança.

## Antes de mudar

- Leia `STATE.md` (o estado vivo) e a regra ou ADR do sistema que vai tocar (`docs/RULES.md`, `docs/adr/`).
- Comportamento novo ou decisão de arquitetura sem ADR: abra uma issue e espere a decisão do autor.
- Uma linha de trabalho por sistema (ADR-035 §2): branch nova a partir da `main` atualizada, de volta por PR.

## A mudança

- Defeito: primeiro um teste que falhe pela causa certa (Fabric GameTest em `src/gametest`), depois a correção.
- Regra nova: linha em `docs/RULES.md`, teste que cita o número dela e `python scripts/rules_to_readme.py`.
- Comentário diz a regra em vigor e cita a fonte (Regra N, ADR-NNN); a história fica no commit.
- Código e identificadores em inglês; documentação e Javadoc em português.

## Verificar

```powershell
./gradlew.bat build
python -m unittest discover -s tests
python scripts/test_lab.py full
```

O Sentinela (`scripts/test_lab.py`) roda unitários, propriedades, GameTests, auditorias e mutação, com o Minecraft
fechado. A CI do PR roda o mesmo, menos a mutação, que fica no workflow `Mutation` (main, diária e manual).

## Commit e PR

- Um commit por tarefa: `P0.x: descrição (teste que prova)`.
- O JAR fica fora do git; a versão publicada vai para a página de releases.
- Atualize `STATE.md`, `TODO.md` e `CHANGELOG.md` quando o estado, uma pendência ou o JAR mudarem.
- Merge só com a CI "Build and test" verde.

## Relatar um problema do jogo

Use o modelo **Nota de jogo**: versão carregada (`villagecolony 0.4.x` no `latest.log`), o que viu, onde (coordenadas)
e, se puder, a nota gravada com `/vc bioma nota`.
