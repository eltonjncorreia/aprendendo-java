#!/usr/bin/env bash
# PreToolUse: bloqueia acesso do agente a segredos e dados sensíveis.
# Exit 2 = bloqueia a ferramenta e devolve a mensagem (stderr) ao agente.
set -euo pipefail
input="$(cat)"
tool="$(jq -r '.tool_name // ""' <<<"$input")"
path="$(jq -r '.tool_input.file_path // .tool_input.path // ""' <<<"$input")"
cmd="$(jq -r '.tool_input.command // ""' <<<"$input")"

sensitive='(^|/)(\.env(\..*)?|.*\.pem|.*\.key|.*\.p12|.*\.jks|id_rsa.*|credentials.*|secrets?/.*)$'

if [[ -n "$path" ]] && [[ "$path" =~ $sensitive ]] && [[ ! "$path" =~ \.env\.example$ ]]; then
  echo "Bloqueado pelo hook block-secrets: '$path' pode conter segredos. Use .env.example ou peça ao humano." >&2
  exit 2
fi

if [[ "$tool" == "Bash" ]]; then
  if grep -Eq '(cat|less|more|head|tail|grep|sed|awk|cp|scp|base64)[^|;&]*(\.env([^.a-z]|$)|\.pem|\.key|id_rsa|credentials)' <<<"$cmd"; then
    echo "Bloqueado pelo hook block-secrets: o comando lê arquivo sensível." >&2
    exit 2
  fi
  if grep -Eq '(^|[;&|[:space:]])(printenv|env)([[:space:]]|$)' <<<"$cmd"; then
    echo "Bloqueado pelo hook block-secrets: não despejar variáveis de ambiente (podem conter credenciais)." >&2
    exit 2
  fi
fi
exit 0
