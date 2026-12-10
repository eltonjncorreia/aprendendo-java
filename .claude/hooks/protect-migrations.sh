#!/usr/bin/env bash
# PreToolUse: migration Flyway já commitada é imutável (ADR 0003). Criar uma nova é permitido.
set -uo pipefail
input="$(cat)"
path="$(jq -r '.tool_input.file_path // ""' <<<"$input")"
[[ "$path" == */db/migration/V*.sql ]] || exit 0
root="${CLAUDE_PROJECT_DIR:-$(pwd)}"
if git -C "$root" ls-files --error-unmatch "$path" >/dev/null 2>&1; then
  echo "Bloqueado pelo hook protect-migrations: '$path' já está versionada. Crie uma nova migration V<N+1>__... em vez de editar." >&2
  exit 2
fi
exit 0
