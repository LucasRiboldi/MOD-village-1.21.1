#!/usr/bin/env bash
# check-save-integrity.sh — sondas de persistência (auditoria road-to-1.0:
# VC-SAVE-0001, VC-SAVE-0004, VC-CONFLICT-0012, VC-BUG-0012).
#
# Copia scripts/audit/probes/save/*.java para src/test/java/com/villagecolony/audit/save,
# roda só essas sondas (fora da bateria) e remove a pasta na saída (trap),
# mesmo em falha. Imprime, por sonda, PASSOU/FALHOU e se o resultado era
# ESPERADO ou INESPERADO conforme o javadoc de cada uma:
#   SaveVersionProbe, MergeTwoOpenProbe, ResetAllProbe  -> espera FALHAR
#   RoundTripProbe, UnversionedStatesProbe, MineShapeProbe -> espera PASSAR
# Sai 0 mesmo quando uma sonda "espera FALHAR" falha: o relatório informa,
# não reprova. Sai 1 só se o Gradle não produziu resultado, e 2 em erro de uso.
#
# Uso: scripts/audit/check-save-integrity.sh [--help]
# Relatório: build/audit/save-integrity.txt e build/audit/save-probes-results/
# (apagados a cada execução, para nunca relatar resultado velho).
source "$(dirname "$0")/_common.sh"
case "${1:-}" in -h|--help) usage_from_header "$0"; exit 0 ;; esac

RESULTS="$OUT/save-probes-results"
DEST=src/test/java/com/villagecolony/audit/save
REPORT="$OUT/save-integrity.txt"
rm -rf "$RESULTS" "$REPORT"; mkdir -p "$RESULTS"
rm -f build/test-results/test/TEST-com.villagecolony.audit.save.*.xml

cleanup() { rm -rf "$DEST"; rmdir src/test/java/com/villagecolony/audit 2>/dev/null; }
trap cleanup EXIT
[ -e "$DEST" ] && { echo "ERRO: $DEST já existe; não sobrescrevo" >&2; exit 2; }
mkdir -p "$DEST" && cp scripts/audit/probes/save/*.java "$DEST/"

gradle test --tests 'com.villagecolony.audit.save.*' > "$OUT/save-integrity-gradle.log" 2>&1
cp build/test-results/test/TEST-com.villagecolony.audit.save.*.xml "$RESULTS/" 2>/dev/null

py - "$RESULTS" > "$REPORT" <<'EOF'
import glob, sys, xml.etree.ElementTree as ET

# Expectativa de cada sonda, conforme o javadoc.
EXPECT = {
    "SaveVersionProbe": "FALHAR",
    "MergeTwoOpenProbe": "FALHAR",
    "ResetAllProbe": "FALHAR",
    "RoundTripProbe": "PASSAR",
    "UnversionedStatesProbe": "PASSAR",
    "MineShapeProbe": "PASSAR",
}
files = sorted(glob.glob(sys.argv[1] + '/*.xml'))
if not files:
    print("NENHUM RESULTADO: veja build/audit/save-integrity-gradle.log (compilação falhou?)")
    sys.exit(0)
for f in files:
    s = ET.parse(f).getroot()
    probe = s.get('name').rsplit('.', 1)[-1]
    expect = EXPECT.get(probe, "?")
    cases = s.findall('testcase')
    bad = [c for c in cases if c.find('failure') is not None or c.find('error') is not None]
    failed = bool(bad)
    got = "FALHOU" if failed else "PASSOU"
    ok = (expect == "FALHAR") == failed if expect != "?" else None
    verdict = "ESPERADO" if ok else ("INESPERADO" if ok is False else "SEM EXPECTATIVA")
    print(f"{probe}: espera {expect}, {got} ({len(bad)}/{len(cases)} casos falharam) -> {verdict}")
    for c in cases:
        b = c.find('failure') if c.find('failure') is not None else c.find('error')
        msg = ((b.get('message') or '').splitlines() or [''])[0][:160] if b is not None else ''
        print(f"  [{'FALHA' if b is not None else 'ok   '}] {c.get('name')}" + (f" — {msg}" if msg else ''))
EOF
cat "$REPORT"
echo "relatório em $REPORT"
[ -n "$(ls "$RESULTS" 2>/dev/null)" ] || exit 1
exit 0
