#!/usr/bin/env bash
# Prepara a máquina de um agente novo (Claude Code) para trabalhar no Village Colony do mesmo modo que o anterior.
#
# Uso:
#   bash scripts/agent_setup.sh            # só mostra o que faria (nada muda)
#   bash scripts/agent_setup.sh --apply    # instala o que falta; arquivo diferente já existente fica como está
#   bash scripts/agent_setup.sh --apply --force   # substitui o diferente, guardando o antigo em <arquivo>.bak-AAAAMMDD
#
# O que instala, a partir do repositório (guia: docs/agentes/Como-trabalhar-com-o-autor.md):
#   config/agent/claude-global/CLAUDE.md   -> ~/.claude/CLAUDE.md   (regras de formato e de trabalho do autor)
#   config/agent/claude-global/topics/*.md -> ~/.claude/topics/     (detalhe de cada regra global)
#   .claude/skills/model-effort-router/    -> ~/.claude/skills/model-effort-router/ (roteador de modelo e esforço)
# As skills do projeto (.claude/skills/) não são copiadas: o Claude Code as lê do próprio repositório.
# Mexe só em ~/.claude (a pasta HOME pode ser trocada para testar). Nunca apaga nada.
set -euo pipefail

APPLY=0
FORCE=0
for arg in "$@"; do
  case "$arg" in
    --apply) APPLY=1 ;;
    --force) FORCE=1 ;;
    -h|--help) sed -n '2,15p' "$0"; exit 0 ;;
    *) echo "argumento desconhecido: $arg" >&2; exit 2 ;;
  esac
done

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
TARGET="${HOME}/.claude"
STAMP="$(date +%Y%m%d)"
installed=0; same=0; kept=0; replaced=0

install_file() {
  local src="$1" dest="$2"
  if [ ! -f "$src" ]; then
    echo "ERRO: falta no repositório: $src" >&2
    exit 1
  fi
  if [ -f "$dest" ] && cmp -s "$src" "$dest"; then
    same=$((same + 1))
    return
  fi
  if [ -f "$dest" ] && [ "$FORCE" -eq 0 ]; then
    echo "mantido (diferente, use --force para trocar): $dest"
    kept=$((kept + 1))
    return
  fi
  if [ "$APPLY" -eq 0 ]; then
    echo "instalaria: $dest"
    installed=$((installed + 1))
    return
  fi
  mkdir -p "$(dirname "$dest")"
  if [ -f "$dest" ]; then
    cp "$dest" "$dest.bak-$STAMP"
    echo "trocado (antigo em $dest.bak-$STAMP): $dest"
    replaced=$((replaced + 1))
  else
    echo "instalado: $dest"
    installed=$((installed + 1))
  fi
  cp "$src" "$dest"
}

install_file "$ROOT/config/agent/claude-global/CLAUDE.md" "$TARGET/CLAUDE.md"
for topic in "$ROOT"/config/agent/claude-global/topics/*.md; do
  install_file "$topic" "$TARGET/topics/$(basename "$topic")"
done
for file in "$ROOT"/.claude/skills/model-effort-router/*; do
  install_file "$file" "$TARGET/skills/model-effort-router/$(basename "$file")"
done

echo
if [ "$APPLY" -eq 0 ]; then
  echo "Simulação: $installed a instalar, $same iguais, $kept diferentes mantidos. Rode com --apply para instalar."
else
  echo "Feito: $installed instalados, $replaced trocados, $same iguais, $kept diferentes mantidos."
fi

echo
echo "Ferramentas que o projeto usa (instale à mão o que faltar):"
check() {
  if command -v "$1" > /dev/null 2>&1; then echo "  ok     $1 — $2"; else echo "  FALTA  $1 — $2"; fi
}
check java "JDK 21 (Gradle, GameTests)"
check python "Python 3 (scripts/, testes de documentação; pip install nbtlib)"
check git "Git"
check gh "GitHub CLI (PR, CI, release)"
check graphify "grafo do código (opcional; graphify update .)"
echo "  plugin superpowers do Claude Code: skills superpowers:* citadas em config/agent/external-skills.txt"
