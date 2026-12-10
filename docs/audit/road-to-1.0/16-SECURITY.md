# 16 — Segurança, supply chain e publicação

Commit `5c807933` (main no remoto; a branch de trabalho local é `docs/road-to-1.0`, HEAD `8f1fe610`, só docs). Auditoria só de leitura. Nenhum segredo encontrado; nada foi impresso.

Legenda: [FATO] visto em arquivo ou comando · [INFERÊNCIA] deduzido de fatos · [HIPÓTESE] plausível, sem prova · [NÃO VERIFICADO] não confirmado. Severidade: S0 crash ou perda, S1 alto, S2 médio, S3 baixo, S4 informativo. Falso positivo vai sem severidade.

---

## 1. GitHub Actions

### 1.1 Gatilhos e permissões

- [FATO] `ci.yml:3-11`: gatilhos `push` (só `main`), `pull_request` e `workflow_dispatch`. Não há `pull_request_target`. PR de fork roda com token só de leitura e sem segredos.
- [FATO] `ci.yml:13-14`: `permissions: contents: read` no workflow inteiro.
- [FATO] `release.yml:8-13`: só `workflow_dispatch`; `permissions: contents: write` e `actions: read`.
- [FATO] `gh api repos/:owner/:repo/actions/permissions/workflow`: `default_workflow_permissions: read`, `can_approve_pull_request_reviews: false`. O padrão do repositório é restritivo; a lista de permissões nos dois arquivos é explícita.
- [FATO] `gh api .../actions/permissions`: `allowed_actions: all`, `sha_pinning_required: false`. O repositório não obriga fixar por SHA, nem limita as ações permitidas.
- [FATO] Nenhum segredo próprio é usado. Só `github.token`, em `release.yml:41` e `release.yml:58`, passado por `env:` e não por interpolação.

### 1.2 Ações de terceiros

- [FATO] Todas fixadas por SHA de 40 caracteres, com a tag em comentário: `actions/checkout@3d3c42e5…` (v7.0.1), `actions/setup-java@de7274f0…` (v6.0.1), `actions/setup-python@5fda3b95…` (v7.0.0), `gradle/actions/setup-gradle@9c971963…` (v6.3.0), `actions/upload-artifact@043fb46d…` (v7.0.1). Em `ci.yml:30-110` e `release.yml:27-36`. Nenhuma tag móvel.
- [FATO] `ls .github` mostra só `workflows/`. Não há `dependabot.yml`, nem `CODEOWNERS`, nem Renovate. [INFERÊNCIA] Os SHAs não se atualizam sozinhos; ficam velhos sem aviso.
- [FATO] `pip install nbtlib==2.0.4 pillow==12.2.0` (`ci.yml:57`): versões fixas, sem hash (`--require-hashes` ausente). S4.

### 1.3 Injeção de script

- [FATO] Nenhum `run:` interpola `${{ github.event.* }}`, título de PR ou nome de branch. `${{ github.sha }}` e `${{ github.run_id }}` só aparecem em `name:` de artefato (`ci.yml:100,111`). O `run:` de `release.yml:42-91` lê `$GITHUB_SHA` e `$GITHUB_REPOSITORY` como variáveis de ambiente. **Sem injeção.**
- [FATO] `concurrency` do CI usa `github.ref` (`ci.yml:17-18`), sem risco.

### 1.4 Cache

- [FATO] `gradle/actions/setup-gradle` com os padrões. Na `main` e no `workflow_dispatch` ele grava cache. [HIPÓTESE] Um disparo de release em branch arbitrária poderia gravar cache que a `main` leria depois. O cache do Gradle é indexado por chave e o verificador de hashes cobre os JARs baixados, então o risco é baixo. [NÃO VERIFICADO] como o `setup-gradle` 6.3.0 isola o escopo de cache por branch. S4.

### 1.5 Release exige CI verde? O JAR publicado é o testado?

- [FATO] `release.yml:39-48`: o portão consulta `gh run list --workflow ci.yml --commit "$GITHUB_SHA" --status success`. Ele aceita **qualquer** execução bem-sucedida do `ci.yml` naquele commit, de qualquer evento: `push` na `main`, `pull_request` da branch ou `workflow_dispatch`. Não confere o job "Build and test", nem a branch.
- [FATO] `release.yml:53-54`: o JAR é **recompilado** com `./gradlew remapJar` na hora da release. Não baixa o artefato `village-colony-<sha>` que o CI subiu (`ci.yml:107-113`). O SHA-256 publicado é o do JAR da release, não o do JAR testado.
- [INFERÊNCIA] Mesmo commit, mesmo Gradle e mesma toolchain tendem a dar o mesmo JAR, mas isso não é provado. Não há teste de build reproduzível, nem comparação com o artefato do CI. S3.
- [FATO] A release publica o SHA-256 no corpo (`release.yml:68,79`) e no `STATE.md`. O GitHub também guarda o `digest sha256:` do asset (`gh release view v0.4.155-alpha --json assets`). Não há arquivo `.sha256` anexado nem assinatura (cosign, gpg, attestation de proveniência). S3.

### 1.6 VC-SEC-0003 — release em qualquer ref

- [FATO] `release.yml:8-9` aceita `workflow_dispatch` sem restrição de ref. Nenhum `if: github.ref == 'refs/heads/main'` e nenhuma checagem de que `$GITHUB_SHA` está na `main`.
- [FATO] `gh api repos/:owner/:repo/rulesets` devolve `[]`. Não há ruleset de tag que impeça criar tags `v*-alpha` a partir de qualquer commit. A proteção de `main` existe (`required_status_checks: Build and test`, sem force-push, sem delete), mas `enforce_admins: false`.
- [FATO] `gh release create --target "$GITHUB_SHA"` (`release.yml:91`) cria a tag no commit da branch disparada.
- [INFERÊNCIA] Um commit de branch com CI de PR verde passa no portão e vira release. Além disso, o disparo roda o `release.yml` **da própria ref**, então uma branch com o arquivo editado pode remover o portão. Isso exige permissão de escrita no repositório, hoje só o autor. Em repositório de uma pessoa o risco real é baixo.
- **Veredito: CONFIRMADO, S4.** Corrigir é barato: `if: github.ref == 'refs/heads/main'` e tag protegida por ruleset. Ver VC-REL-0001 para um problema pior que já aconteceu.

---

## 2. Gradle e dependências

- [FATO] `gradle/wrapper/gradle-wrapper.properties`: `distributionSha256Sum=9c0f7fae…9e14` presente, `distributionUrl` em `https://services.gradle.org/…gradle-9.6.1-bin.zip`, `validateDistributionUrl=true`. Ótimo.
- [NÃO VERIFICADO] `gradle/wrapper/gradle-wrapper.jar` está versionado (`git ls-files`). Não há `gradle/actions/wrapper-validation` no CI nem checagem do hash do JAR. Um JAR de wrapper adulterado rodaria antes de qualquer verificação. S3.
- [FATO] `gradle/verification-metadata.xml` existe: `<verify-metadata>true`, 392 `<component>`. `<verify-signatures>false` (`:5`), então só hash, sem assinatura PGP.
- [FATO] `verification-metadata.xml:6-10` confia sem hash em: `^remapped[.].*`, `net.minecraft:minecraft-*` (gerados no computador) e **todos os `.jar` de `net.fabricmc.fabric-api`**. A exceção da Fabric API está justificada em `SECURITY.md` (CDN servia zips diferentes). [INFERÊNCIA] Um JAR adulterado da Fabric API entra no build e no ambiente de teste sem aviso, mas ela não vai embutida no JAR do mod (`modImplementation`, não `include`). Risco restrito ao ambiente de build. S3.
- [FATO] Repositórios: `settings.gradle:1-10` `pluginManagement` com `maven.fabricmc.net` (https), `mavenCentral()`, `gradlePluginPortal()`. `build.gradle:17-22` adiciona `https://maven.terraformersmc.com/`. Nenhum `http://`, nenhum `mavenLocal()`, nenhum `flatDir`. O Loom adiciona Mojang e Fabric (comentário em `build.gradle:18`).
- [FATO] `settings.gradle:15-17`: plugin `org.gradle.toolchains.foojay-resolver-convention` 1.0.0. Ele baixa um JDK 21 de uma API externa quando a máquina não tem. [FATO] O JDK baixado não está coberto pelo `verification-metadata.xml`. No CI isso não ocorre (`setup-java` fornece o Temurin). S3 para quem compila localmente.
- [FATO] Nenhuma versão com `+`, `latest` ou SNAPSHOT em `build.gradle` e `gradle.properties` (`grep` vazio para `SNAPSHOT|latest|+'`). O único `+` são nos nomes de versão da Fabric (`fabric_version=0.116.15+1.21.1`, `yarn_mappings=1.21.1+build.3`), que são versões exatas.

Versões declaradas:

| Item | Versão | Origem |
|---|---|---|
| Gradle | 9.6.1 | wrapper |
| fabric-loom | 1.17.18 | `build.gradle:2` |
| pitest plugin | 1.19.0 | `build.gradle:5` |
| errorprone plugin | 5.1.1 | `build.gradle:6` |
| foojay-resolver | 1.0.0 | `settings.gradle:15` |
| Minecraft | 1.21.1 | `gradle.properties` |
| Yarn | 1.21.1+build.3 | idem |
| fabric-loader | 0.19.3 | idem |
| fabric-api | 0.116.15+1.21.1 | idem |
| modmenu | 11.0.5 (compileOnly/localRuntime) | idem |
| JUnit | 5.12.2 | idem |
| ArchUnit | 1.5.1 | idem |
| jqwik | 1.9.3 | idem |
| NullAway | 0.14.2 | idem |
| JSpecify | 1.0.0 | idem |
| PMD | 7.28.0 | idem |
| error_prone_core | 2.50.0 | `build.gradle:59` |

- [NÃO VERIFICADO] CVE: não consultei nenhuma base. Não afirmo nenhum CVE. O JAR publicado não embute bibliotecas de terceiros: só `compileOnly`/`modImplementation`/teste. O risco de CVE em runtime vem de Minecraft, Loader e Fabric API, não do mod.
- [FATO] `fabric.mod.json:depends`: `fabricloader >=0.16.0`, `fabric-api >=${fabric_api_version}`, `minecraft ~1.21.1`. O build compila contra loader 0.19.3, mas declara `>=0.16.0`. [INFERÊNCIA] Faixa maior que a testada. Ver VC-REL-0004.

---

## 3. Comandos e rede do mod

### 3.1 Permissão de cada `/vc`

| Comando | Arquivo:linha | Permissão |
|---|---|---|
| `/vc salvar` | `SnapshotCommand.java:88-89` | nenhuma (qualquer jogador) |
| `/vc blocos` | `BlockCommand.java:37-38` | nenhuma |
| `/vc log` | `VillageLogCommand.java:37-38` | nenhuma |
| `/vc bioma`, `/vc bioma nota <texto>`, `/vc dados` | `BiomeCheck.java:63-69` | nenhuma |
| `/vc grafo modo …` | `GraphModeCommand.java:37` | `hasPermissionLevel(2)` |
| `/vc mae …` (obra, parar, reler, mostrar, estado) | `MaeCommand.java:56` | `hasPermissionLevel(2)` |

- [FATO] `grep` em `fabric/command` mostra `.requires(…)` só em `GraphModeCommand` e `MaeCommand`. Os comandos de escrita em disco são os sem `requires`.
- [FATO] Todos os comandos sem `requires` rejeitam não-jogador (`source.getEntity() instanceof ServerPlayerEntity`), por exemplo `SnapshotCommand.java:98` e `BlockCommand.java:42-44`.

### 3.2 Escrita em disco disparada por jogador

- [FATO] `/vc salvar` (`SnapshotCommand.java:94-107`): `PENDING.add(source)` sem teto e sem limite de frequência por jogador. O `drain` (`:109-113`) roda tudo no fim do tique. Cada item faz `save()` completo: monta o texto de todos os relatórios, chama `ActionJournal.flush()`, regrava `TerrainSnapshot.save(…, "last", …)` e escreve `snapshot-<yyyyMMdd-HHmmss>.txt` (`:147-148`).
- [INFERÊNCIA] O nome do arquivo tem resolução de 1 segundo. Vários `salvar` no mesmo segundo **sobrescrevem** o mesmo arquivo (`Files.writeString` sem `APPEND`), então o disco cresce no máximo 1 arquivo por segundo. O custo real é CPU e I/O no thread do servidor: N comandos enfileirados viram N relatórios completos no mesmo tique. Um jogador pode enfileirar centenas por tique, porque o limite de pacotes de comando do Minecraft é de taxa, não de custo. [HIPÓTESE] Trava de tique em servidor com vila grande. S3.
- [FATO] Sem teto de total: `analytics/snapshot-*.txt` não é apagado nem rotacionado. 86.400 arquivos por dia no pior caso. [INFERÊNCIA] Esgotar disco exige abuso sustentado.
- [FATO] `/vc dados` e `/vc bioma nota` chamam `AnalyticsLog.record/note`. `AnalyticsLog.java:32,84-86` limita cada arquivo a 32 MB e abre outro `<data>-<tempo>.jsonl` ao passar. [INFERÊNCIA] O limite é por arquivo; o número de arquivos não tem teto. Como cada excesso cria arquivo novo, o teto total é ilimitado. S3.
- [FATO] `/vc bioma nota <texto>` (`BiomeCheck.java:166-179`): `greedyString`, só troca `"` por `'`, grava no `latest.log` (`LOGGER.info` com `text="{}"`) e no JSONL. [INFERÊNCIA] O texto passa pelo limite de 256 caracteres do pacote de comando do Minecraft. Quebra de linha não entra por chat. Log injection de linha nova não é possível; injeção de pares `chave=valor` dentro do campo `text=` é possível, e atrapalha `scripts/biome_report.py`. S4.
- [FATO] `ActionJournal.java:53,220-222` e `BlockJournal.java:35,77-79`: `MAX_PENDING = 2_000` linhas na memória, depois `flush()`. Isso limita memória, não disco. O arquivo é um por sessão (`villagecolony-actions-<data>.jsonl`, `ActionJournal.java:93-95`), sem rotação nem teto de tamanho. [INFERÊNCIA] O volume vem da simulação (aldeões), não do jogador, mas cresce com o tamanho da vila e o tempo de sessão. Em servidor 24/7 é crescimento ilimitado em `logs/`. S3.
- [FATO] `TerrainSnapshot.java:51,106-107`: lado limitado a `MAX_SIDE = 512`; arquivo `villagecolony-terrain-<8 chars do id>-<label>.json.gz` sobrescrito, e `start` só uma vez (`:83`). Limitado.

### 3.3 Path traversal

- [FATO] Nenhum caminho de arquivo contém texto digitado pelo jogador. Nomes vêm de data/hora (`SnapshotCommand.java:147`, `AnalyticsLog.java:79`), de `colony.id()` truncado (`TerrainSnapshot.java:132`) e de rótulos constantes (`"last"`, `"start"`). O argumento de `/vc mae obra` é `IdentifierArgumentType` (`MaeCommand.java:58`), e o comando é nível 2. **Sem path traversal.**
- [FATO] `grep` em `src/main/java` por `ProcessBuilder|Runtime.getRuntime|HttpClient|URL(|Socket` não achou nada. Confirma o `SECURITY.md`: sem execução de processo nem rede própria.

### 3.4 Pacotes C2S

- [FATO] `ProfessionPolicyNetworking.java:26-29`: dois receptores C2S, `Request` (pede snapshot) e `Update` (altera política).
- [FATO] `applyUpdate` (`:33-47`) confere `player.hasPermissionLevel(POLICY_PERMISSION_LEVEL)` (nível 2, `:13`) **antes** de gravar, registra aviso e reenvia o snapshot ao jogador sem permissão. Há GameTest (comentário `:32`, AUD-11).
- [FATO] `ProfessionPolicyPayloadCodec.read` (`:33-58`): exige contagem exata de profissões, rejeita profissão repetida, usa `readString(32)` (teto de 32 caracteres) e rejeita nome de enum desconhecido; a prioridade tem de ser completa, sem repetição. Contagens são comparadas com o `expectedTypes` fixo antes de laços, então não há alocação controlada pelo cliente.
- [NÃO VERIFICADO] Os limites de `maximumWorkers` e `searchRadius` (`readVarInt` sem faixa no codec, `:41-42`) são validados no construtor de `ProfessionPolicy` e em `savedData.replace`? Não li esses dois arquivos. Só um operador nível 2 chega lá, então o impacto é baixo. S4.
- [FATO] `ProfessionPolicyRequestPayload`: qualquer jogador pode pedir snapshot a qualquer momento e o servidor responde (`:26-27`) sem limite de frequência. Resposta pequena e constante. S4.
- [FATO] `OverlaySnapshotPayload` e `RoadMapPayload` são S2C (`fabric/overlay`), sem receptor no servidor. [INFERÊNCIA] Cliente não pode injetar nelas.

### 3.5 Vereditos

- **VC-SEC-0001 — CONFIRMADO, S3.** Cinco comandos que gravam em disco ou consomem CPU sem permissão e sem limite de frequência, com fila sem teto no `/vc salvar`. A faixa "não exige permissão" é decisão documentada (Regra 346), mas sem teto é abusável em servidor público. O dano é CPU/disco, não vazamento.
- **VC-SEC-0002 — CONFIRMADO em parte, S4.** `SnapshotCommand.java:64-65` define `OPERATOR_READS = ["vc grafo modo", "vc mae estado"]`, e `:147-148` roda cada um com `source.withLevel(2)`. [FATO] Os dois comandos são leituras (o literal `modo` sem argumento e `estado` só mostram estado). Hoje não escala privilégio. [INFERÊNCIA] Se alguém adicionar à lista um comando que escreve, qualquer jogador o dispara com nível 2. A lista é `static final List.of`, fechada em tempo de compilação, e há comentário que restringe a leituras. [NÃO VERIFICADO] se existe teste que impede escrita nessa lista.

---

## 4. Licenças e créditos

- [FATO] `LICENSE`: MIT, "Copyright (c) 2026 Lucas Riboldi". `fabric.mod.json`: `license: MIT`, `authors: [Lucas Riboldi]`, `contact` com homepage, sources e issues, `icon: assets/villagecolony/icon.png`. `gh repo view` confirma MIT e repositório **público**.
- [FATO] `NOTICE` declara só um arquivo de terceiros: `houses/small_house.nbt`, cópia byte a byte de `plains_small_house_1.nbt` da Mojang, "fora da licença MIT", sujeito ao EULA. Confirmei por hash: dos 55 `.nbt` versionados em `data/villagecolony/structure`, **só `small_house.nbt` coincide byte a byte com um dos 1.180 `.nbt` Vanilla locais** (pasta ignorada pelo git `minecraft-assets_structure/`).
- [FATO] O arquivo está no JAR distribuído (`src/main/resources`), então o JAR redistribui uma estrutura da Mojang. A decisão do autor (21-08) e o aviso estão em `NOTICE`. [INFERÊNCIA] Risco de licença baixo mas real: o EULA da Mojang trata assets de forma restrita. A saída é trivial: o texto diz que só dois testes dependem dele. S3.
- [NÃO VERIFICADO] `colony/animal_pen.nbt`, `large_animal_pen.nbt`, `large_farm.nbt`, `medium_animal_pen_*.nbt` e `miner_house.nbt` não são cópia byte a byte do Vanilla, mas podem ser **derivados** de estruturas Vanilla editadas. `colony/LEIAME.md:3` diz "modelos próprios do mod". Nenhum arquivo registra a origem por estrutura. O `CATALOGO.md` e o `LEIAME.md` não citam autor.
- [FATO] "majest_": `grep -ril majest` acha só CHANGELOG, documentos de arquivo e `docs/archive/structures/README.md`. O único rastro de origem é `docs/archive/structures/README.md:5`: `barn_majest-codex-2026-10-06.nbt`, "branch `codex/bighousemod`, commit `f9d9fe56`, lá como `Barn_Majest.nbt`", e a nota de que `Storage_Majest.nbt` daquela branch é idêntico ao em uso. [INFERÊNCIA] "Majest" é nome de uma linha de modelos (`barn_majest`, `storage_majest`, `majest_<ofício>`) que veio de uma branch do Codex do próprio autor, e a CHANGELOG (`0.4.155`) diz que `majest_<ofício>` é "cópia da casa do mineiro". Nada sugere autor externo, mas **nenhum documento afirma de quem é**. [NÃO VERIFICADO] autoria de "Majest" (pode ser nome de pessoa, de servidor ou de pacote de construção de terceiros). Pergunta ao autor. S3 (se for de terceiro, é violação de licença em repositório público).
- [FATO] Texturas: 67 PNG versionados (`git ls-files '*.png'`), `assets/villagecolony/textures/block/*.png` mais `icon.png`. Nenhum arquivo `LICENSE`/`CREDITS` para assets. `README.md` e `NOTICE` não mencionam textura. [NÃO VERIFICADO] origem e licença das texturas e do ícone (desenho próprio, derivado de textura Vanilla, ou gerado por IA). Se derivam de texturas Vanilla, entram na restrição da Mojang. S3.
- [FATO] `docs/research/workers-analysis/11-license-analysis.md` transcreve a licença "All Rights Reserved" do mod Workers (Talha Kantar) e o `.gitignore` exclui `workers-maingit/` por isso. [INFERÊNCIA] Boa prática: o código de terceiro não está no repositório. [NÃO VERIFICADO] se o texto da análise cita trechos longos do código do Workers (`docs/research/workers-analysis/`); a pasta é "análise arquitetural própria" segundo o `.gitignore`. S4.
- [FATO] Créditos de IA: o `README.md` cita Claude Code e Codex só como ferramentas de trabalho (`:3`, `:979`, `:1009`). [FATO] Os commits levam trailer `Co-Authored-By` em parte dos casos. [FATO] Não há seção de créditos ou de "uso de IA" voltada ao jogador. [INFERÊNCIA] Modrinth e CurseForge pedem declaração de conteúdo gerado por IA em algumas categorias (ver 6). S4.
- [FATO] Dependências: o JAR não embute bibliotecas. Fabric API (Apache-2.0), Fabric Loader (Apache-2.0), Mod Menu (MIT) são `compileOnly`/`modImplementation`/dev. [NÃO VERIFICADO] as licenças exatas; não consultei os `.pom`. Compatível com MIT, por não embutir. A licença do JAR é MIT, os `.nbt` Vanilla ficam como exceção em `NOTICE`.

---

## 5. Segredos e arquivos que não deviam estar no git

- [FATO] `git grep -n -I -E` com padrões de token (`ghp_`, `github_pat_`, `AKIA…`, `BEGIN … PRIVATE`, `xox[bp]-`, `sk-…`, `api_key=…`) fora de `docs/archive` e `graphify-out`: **zero resultados**.
- [FATO] `git ls-files` com `\.env|\.key$|\.pem$|token|secret|credential|settings\.local|\.jar$|hs_err|replay_pid|\.p12|\.jks|id_rsa`: só `gradle/wrapper/gradle-wrapper.jar`, que é esperado. Nenhum `settings.local.json`, `.env` ou chave versionados.
- [FATO] `.gitignore` cobre `build/`, `out/`, `.gradle/`, `run/`, `logs/`, `*.jar` (com exceção do wrapper), `hs_err_pid*`, `replay_pid*`, `.idea/` e `workers-maingit/`, mais `minecraft-assets_structure/`. `downloads/` e `mods/`: `git ls-files downloads mods run logs reports .serena` devolveu vazio, ou seja, nada versionado nelas. [NÃO VERIFICADO] se há regra explícita para `downloads/` no `.gitignore` (li só as 60 primeiras linhas); o efeito é que nada foi versionado.
- [FATO] `git status` inicial mostra `?? .serena/` e `?? reports/` **não ignorados**. Não estão versionados, mas um `git add .` os levaria. [HIPÓTESE] `.serena/` pode ter memória de projeto com caminhos locais. S4.
- [FATO] Na raiz do diretório de trabalho existem `hs_err_pid12248.log`, `hs_err_pid18716.log`, `replay_pid12248.log`, `replay_pid18716.log`: ignorados pelo `.gitignore`, não versionados. Têm caminhos locais e nome de usuário, e não devem ser anexados a issue ou release. S4.
- [FATO] `.claude/` tem agentes, comandos e skills versionados (`git ls-files .claude`), mas nenhum `settings.local.json`. [NÃO VERIFICADO] o conteúdo de `.claude/skills/*` quanto a segredos: o `git grep` acima os cobriu e não achou padrão.

---

## 6. Processo de release

- [FATO] `gh release list -L 10`: 10 pré-lançamentos, `v0.4.68-alpha` a `v0.4.155-alpha`. Todas `--prerelease`, nenhuma release estável.
- [FATO] Cada release traz **um** asset (`village-colony-0.4.155.jar`, 5.356.094 bytes) e o `digest sha256:` calculado pelo GitHub. O SHA-256 também aparece no corpo. Sem `.sha256` separado e sem assinatura.
- [FATO] `docs/releases/` tem `README.md` com modelo e arquivos `v0.4.xx.md` (por exemplo `v0.4.155.md`). `scripts/release_workflow.py registro-release` gera `release-evidence.md` (`release.yml:69`). `scripts/release_manifest.py` compara o SHA-256 de `build/libs`, `downloads` e `mods` (cabeçalho do arquivo).
- [FATO] Versionamento: `gradle.properties:mod_version=0.4.155`, tag `v0.4.155-alpha`, sufixo `-alpha` posto pelo `release.yml:61`. [INFERÊNCIA] O SemVer permite `0.4.155-alpha`, mas o jar usa `0.4.155` (sem sufixo) no `fabric.mod.json`, então o carregador vê uma versão estável. O tag e o JAR divergem de nome. `${fabric_api_version}` em `fabric.mod.json` é variável do Gradle. O PATCH 155 em `0.4.x` indica que o projeto usa o último número como contador de build, não como correção. S4.
- [FATO] `CHANGELOG.md` segue Keep a Changelog e tem seção `[0.4.155] — candidata`.
- [FATO] Modrinth e CurseForge: `grep -rli "modrinth\|curseforge"` achou menção só em documentos de pesquisa e avaliação; **nenhum** arquivo de publicação (`modrinth.json`, plugin `modrinth-minotaur`, `cursegradle`, ou passo de upload no workflow). `fabric.mod.json` já tem `icon`, `license`, `contact`, o que Modrinth lê. Falta: descrição longa e capturas de tela, declaração de IA, categoria e `LICENSE` de assets (ver seção 4).

### 6.1 Achado grave: a release mais recente não passou pelo portão

- [FATO] `gh release view v0.4.155-alpha`: `createdAt 2026-11-27T04:35:25Z`, `targetCommitish 582baa454ff86cbaf5e522dec2b507bb315bef37`, autor `LucasRiboldi`, corpo em formato diferente do que o `release.yml` gera ("`# v0.4.155-alpha — candidata`", sem a frase "JAR compilado por este workflow").
- [FATO] `gh run list --workflow ci.yml --commit 582baa45…`: **uma** execução, `push` na `main`, criada em `04:35:30Z` (5 s **depois** da release), com `conclusion: failure`. O passo que falhou foi `Run mutation tests (PIT, core)`.
- [FATO] `gh run list --workflow release.yml -L 100`: nenhuma execução tem `headSha` 582baa45. A última execução do `release.yml` é de 2026-11-23 (`b23f4d41`, que gerou `v0.4.122-alpha`).
- [INFERÊNCIA FORTE] `v0.4.155-alpha` foi criada à mão (`gh release create` local ou pela interface), **sem** o `release.yml`, no commit cujo CI falhou. O JAR anexado não foi compilado pelo workflow, e o SHA-256 `9D468C96…173BB` não tem prova de proveniência. O mesmo vale para `v0.4.90-alpha` (2026-11-16T10:39Z): nenhuma execução do `release.yml` nesse dia (`gh run list` mostra execuções em 11-13 e 11-19, não em 11-16).
- [FATO] O comentário de `release.yml:38` diz "Sem CI verde no mesmo commit, nada é publicado (avaliação de 13-11)", mas o portão só vale para o caminho pelo workflow; nada impede criar a release por fora. Não há ruleset de tag (`rulesets: []`).

---

## Tabela de achados novos

| ID sugerido | Sev | Achado | Evidência |
|---|---|---|---|
| VC-REL-0001 | S2 | `v0.4.155-alpha` (e `v0.4.90-alpha`) foi publicada sem passar pelo `release.yml`; o CI do commit da 0.4.155 falhou (PIT) 5 s depois da release | `gh release view v0.4.155-alpha`; `gh run list --workflow ci.yml --commit 582baa45` (failure, passo PIT); `gh run list --workflow release.yml` sem `headSha` 582baa45 |
| VC-REL-0002 | S3 | A release recompila o JAR em vez de publicar o artefato testado pelo CI; sem build reproduzível, sem `.sha256` anexo, sem assinatura ou attestation | `release.yml:53-54,68-79`; `ci.yml:107-113` |
| VC-REL-0003 | S3 | O portão de CI aceita qualquer execução verde do commit (PR, `workflow_dispatch`), não confere o job nem se o commit está na `main`; sem ruleset de tag. Agrava VC-SEC-0003 | `release.yml:43`; `gh api .../rulesets` = `[]` |
| VC-REL-0004 | S4 | `fabric.mod.json` declara `fabricloader >=0.16.0`, mas só se compila e testa com 0.19.3; tag `-alpha` não aparece na versão do JAR | `fabric.mod.json` (`depends`); `gradle.properties` `loader_version`; `release.yml:61` |
| VC-REL-0005 | S4 | Nada preparado para Modrinth/CurseForge: sem descrição longa, capturas, declaração de IA e licença de assets | `grep` sem arquivo de publicação |
| VC-SEC-0004 | S3 | `/vc salvar` enfileira sem teto e sem limite por jogador; cada item regrava relatório completo e terreno. Sem rotação de `analytics/snapshot-*.txt` | `SnapshotCommand.java:94-113,147-148` |
| VC-SEC-0005 | S3 | `ActionJournal` (um arquivo por sessão) e `AnalyticsLog` (um arquivo novo a cada 32 MB) sem teto total de disco em servidor 24/7 | `ActionJournal.java:93-95,254`; `AnalyticsLog.java:32,84-86` |
| VC-SEC-0006 | S3 | `gradle-wrapper.jar` versionado sem `wrapper-validation`; JDK baixado pelo foojay sem verificação de hash | `git ls-files gradle/wrapper/gradle-wrapper.jar`; `settings.gradle:15-17` |
| VC-SEC-0007 | S3 | Jars de `net.fabricmc.fabric-api` confiados sem hash (exceção documentada); `verify-signatures=false` | `gradle/verification-metadata.xml:5-8`; `SECURITY.md` |
| VC-SEC-0008 | S4 | Ações fixadas por SHA, mas sem Dependabot/Renovate, sem `CODEOWNERS`, `sha_pinning_required=false`, `enforce_admins=false`; `pip` sem hash | `ls .github`; `gh api .../actions/permissions`; `ci.yml:57` |
| VC-SEC-0009 | S4 | `/vc bioma nota` aceita texto livre que vai para `latest.log` e JSONL (pares `chave=valor` injetáveis; sem quebra de linha) | `BiomeCheck.java:166-179` |
| VC-SEC-0010 | S4 | `.serena/` e `reports/` não versionados mas também não ignorados; `hs_err_pid*`/`replay_pid*` na raiz têm caminhos locais | `git status`; `.gitignore` |
| VC-LIC-0001 | S3 | Origem e licença das 67 texturas PNG e do ícone não documentadas | `git ls-files '*.png'`; `NOTICE`, `README.md` sem menção |
| VC-LIC-0002 | S3 | Autoria de "majest_" não registrada; só `docs/archive/structures/README.md:5` liga ao branch `codex/bighousemod`. Origem dos demais `.nbt` de `colony/` não registrada | `grep -ril majest`; `colony/LEIAME.md:3` |
| VC-LIC-0003 | S3 | `small_house.nbt` (Mojang, byte a byte) vai dentro do JAR distribuído; declarado no `NOTICE`, mas usado só por dois testes | `NOTICE`; `sha256sum` contra 1.180 estruturas Vanilla |

## Vereditos

- **VC-SEC-0001: CONFIRMADO, S3.** Cinco subcomandos de `/vc` gravam em disco sem permissão e sem limite de frequência; `/vc salvar` tem fila sem teto (`SnapshotCommand.java:94-113`).
- **VC-SEC-0002: CONFIRMADO em parte, S4.** O `/vc salvar` roda `vc grafo modo` e `vc mae estado` com nível 2 em nome de qualquer jogador (`SnapshotCommand.java:64-65,147-148`). Hoje são só leituras, sem escalada. O risco é futuro, se a lista ganhar um comando que escreve.
- **VC-SEC-0003: CONFIRMADO, S4.** `release.yml` aceita `workflow_dispatch` em qualquer ref (`release.yml:8-9`) e não restringe a `main`. O disparo exige permissão de escrita. O problema mais concreto é VC-REL-0001: a release saiu por fora do workflow.

## Não verificado

- CVE de qualquer dependência (não consultei base).
- Origem das texturas, do ícone e dos `.nbt` `colony/*`; autoria de "Majest".
- Se `ProfessionPolicy`/`savedData.replace` validam faixa de `maximumWorkers` e `searchRadius`.
- Se há teste que impede comando de escrita em `OPERATOR_READS`.
- Isolamento do cache do `setup-gradle` 6.3.0 por branch.
- Regra de `.gitignore` para `downloads/` (nada versionado nela).
- Integridade do `gradle-wrapper.jar` versionado.
- Se `release_workflow.py registro-release` verifica CI ou só formata evidência (li o cabeçalho, não o corpo).
