#!/usr/bin/env bash
# PostToolUse: depois de editar código Java, compila e roda as regras de arquitetura (ArchUnit).
# Exit 2 = devolve a falha ao agente para que ele corrija antes de seguir.
set -uo pipefail
input="$(cat)"
path="$(jq -r '.tool_input.file_path // ""' <<<"$input")"
root="${CLAUDE_PROJECT_DIR:-$(pwd)}"

[[ "$path" == *.java ]] || exit 0
[[ -f "$root/pom.xml" ]] || exit 0   # projeto ainda sem código (Fase 0/1)

cd "$root"
mvn_cmd="mvn"; [[ -x ./mvnw ]] && mvn_cmd="./mvnw"

if ! out="$($mvn_cmd -q -o test -Dtest='*ArchitectureTest' -Dsurefire.failIfNoSpecifiedTests=false 2>&1)"; then
  echo "Hook post-edit-check: compilação ou regras de arquitetura falharam após editar $path" >&2
  echo "$out" | tail -40 >&2
  exit 2
fi
exit 0
