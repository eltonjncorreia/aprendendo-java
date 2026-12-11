#!/usr/bin/env bash
# Bateria de testes de aceite da API com curl (critérios do docs/prd.md §6).
# Uso: make api-test  |  BASE_URL=http://host:8080 scripts/api-test.sh
# Requer: curl, jq. Para checar eventos em employee_events: docker compose rodando (opcional).
set -uo pipefail

BASE_URL="${BASE_URL:-http://localhost:8080}"
API="$BASE_URL/api/v1"
RUN="$(date +%s)"                      # sufixo único: a bateria pode rodar várias vezes no mesmo banco
PASS=0 FAIL=0
STATUS="" BODY="" HEADERS=""

green() { printf '\033[32m%s\033[0m' "$1"; }
red()   { printf '\033[31m%s\033[0m' "$1"; }

# req MÉTODO URL [JSON] -> preenche STATUS, BODY e HEADERS
req() {
  local tmp_headers; tmp_headers="$(mktemp)"
  BODY="$(curl -s -X "$1" "$2" -D "$tmp_headers" -H 'Content-Type: application/json' ${3:+-d "$3"} -w '\n%{http_code}')"
  STATUS="${BODY##*$'\n'}"; BODY="${BODY%$'\n'*}"
  HEADERS="$(cat "$tmp_headers")"; rm -f "$tmp_headers"
}

# check "descrição" STATUS_ESPERADO [FILTRO_JQ VALOR_ESPERADO]
check() {
  local ok=true detail="status $STATUS"
  [[ "$STATUS" == "$2" ]] || ok=false
  if [[ $# -ge 4 ]]; then
    local got; got="$(jq -r "$3" <<<"$BODY" 2>/dev/null)"
    [[ "$got" == "$4" ]] || { ok=false; detail+=", $3 = '$got' (esperado '$4')"; }
  fi
  if $ok; then PASS=$((PASS + 1)); printf '  %s %s\n' "$(green PASS)" "$1"
  else FAIL=$((FAIL + 1)); printf '  %s %s — esperado %s, %s\n' "$(red FAIL)" "$1" "$2" "$detail"; fi
}

check_header() {
  if grep -qi "^$2:" <<<"$HEADERS"; then PASS=$((PASS + 1)); printf '  %s %s\n' "$(green PASS)" "$1"
  else FAIL=$((FAIL + 1)); printf '  %s %s — header %s ausente\n' "$(red FAIL)" "$1" "$2"; fi
}

section() { printf '\n\033[1m%s\033[0m\n' "$1"; }

# ---------------------------------------------------------------- operação
section "Operação"
req GET "$BASE_URL/health";            check "GET /health responde UP" 200 .status UP
req GET "$BASE_URL/actuator/health";   check "health não existe em /actuator/health" 404
req GET "$BASE_URL/health/liveness";   check "health não tem subrotas" 404
req GET "$BASE_URL/v3/api-docs";       check "OpenAPI publicado" 200 .info.title "Gente & Gestão API"
req GET "$BASE_URL/swagger-ui/index.html"; check "Swagger UI disponível" 200

# ---------------------------------------------------------------- F1 departamentos
section "F1 · POST /departments"
DEPT_NAME="RH $RUN"
req POST "$API/departments" "{\"name\":\"$DEPT_NAME\",\"costCenterCode\":\"CC-1001\"}"
check "cria departamento" 201 .name "$DEPT_NAME"
check_header "devolve Location" Location
DEPT_ID="$(jq -r '.id // empty' <<<"$BODY")"
req POST "$API/departments" "{\"name\":\"  rh $RUN  \",\"costCenterCode\":\"CC-1002\"}"
check "nome duplicado (maiúsc./minúsc. e espaços) → 409" 409
req POST "$API/departments" '{"name":"","costCenterCode":"CC-1003"}'
check "nome vazio → 400" 400
req POST "$API/departments" "{\"name\":\"Financeiro $RUN\",\"costCenterCode\":\"1234\"}"
check "centro de custo fora do formato → 400" 400
req POST "$API/departments" '{"name":'
check "JSON malformado → 400" 400

# ---------------------------------------------------------------- F2 cargos
section "F2 · POST /positions"
POS_TITLE="Analista de Dados $RUN"
req POST "$API/positions" "{\"title\":\"$POS_TITLE\",\"level\":\"PLENO\"}"
check "cria cargo" 201 .level PLENO
check_header "devolve Location" Location
POS_ID="$(jq -r '.id // empty' <<<"$BODY")"
req POST "$API/positions" "{\"title\":\"$POS_TITLE\",\"level\":\"SENIOR\"}"
check "mesmo título com outro nível é permitido" 201
req POST "$API/positions" "{\"title\":\"analista de dados $RUN\",\"level\":\"PLENO\"}"
check "título + nível duplicados → 409" 409
req POST "$API/positions" "{\"title\":\"Dev $RUN\",\"level\":\"ESTAGIARIO\"}"
check "nível fora da lista → 400" 400

# ---------------------------------------------------------------- F3 colaboradores
section "F3 · POST /employees"
EMAIL="pessoa.$RUN@example.com"
req POST "$API/employees" "{\"name\":\"Pessoa Exemplo\",\"email\":\"$EMAIL\",\"departmentId\":\"$DEPT_ID\",\"positionId\":\"$POS_ID\"}"
check "cadastra colaborador ativo" 201 .status ACTIVE
check_header "devolve Location" Location
check "createdAt preenchido pelo servidor" 201 '.createdAt != null' true
EMP_ID="$(jq -r '.id // empty' <<<"$BODY")"
req POST "$API/employees" "{\"name\":\"Outra Pessoa\",\"email\":\"PESSOA.$RUN@EXAMPLE.COM\",\"departmentId\":\"$DEPT_ID\",\"positionId\":\"$POS_ID\"}"
check "email duplicado (maiúsc./minúsc.) → 409" 409
req POST "$API/employees" "{\"name\":\"Pessoa\",\"email\":\"x.$RUN@example.com\",\"departmentId\":\"00000000-0000-0000-0000-000000000000\",\"positionId\":\"$POS_ID\"}"
check "departamento inexistente → 422" 422
req POST "$API/employees" "{\"name\":\"Pessoa\",\"email\":\"y.$RUN@example.com\",\"departmentId\":\"$DEPT_ID\",\"positionId\":\"00000000-0000-0000-0000-000000000000\"}"
check "cargo inexistente → 422" 422
req POST "$API/employees" "{\"name\":\"Pessoa\",\"email\":\"sem-arroba\",\"departmentId\":\"$DEPT_ID\",\"positionId\":\"$POS_ID\"}"
check "email mal formado → 400" 400
req POST "$API/employees" "{\"name\":\"\",\"email\":\"z.$RUN@example.com\",\"departmentId\":\"$DEPT_ID\",\"positionId\":\"$POS_ID\"}"
check "nome vazio → 400" 400
req POST "$API/employees" "{\"name\":\"Pessoa\",\"email\":\"w.$RUN@example.com\"}"
check "sem departamento e cargo → 400" 400
[[ "$STATUS" == 400 && "$BODY" != *"$EMAIL"* ]] && { PASS=$((PASS + 1)); printf '  %s %s\n' "$(green PASS)" "erro não ecoa o email (LGPD)"; } \
  || { FAIL=$((FAIL + 1)); printf '  %s %s\n' "$(red FAIL)" "erro não ecoa o email (LGPD)"; }

# ---------------------------------------------------------------- F4 listagem
section "F4 · GET /employees"
req GET "$API/employees";                       check "lista paginada (padrão size=20)" 200 .size 20
req GET "$API/employees?page=0&size=100";       check "size=100 é aceito" 200
req GET "$API/employees?size=101";              check "size acima de 100 → 400" 400
req GET "$API/employees?status=ACTIVE&size=100"; check "filtro por status" 200 '[.content[] | select(.status != "ACTIVE")] | length' 0

# ---------------------------------------------------------------- F5 busca
section "F5 · GET /employees/search"
req GET "$API/employees/search?department=$(jq -rn --arg v "rh $RUN" '$v|@uri')"
check "busca por departamento ignorando maiúsc./minúsc." 200 "[.content[] | select(.id == \"$EMP_ID\")] | length" 1
req GET "$API/employees/search?department=Inexistente-$RUN"
check "departamento inexistente → 200 com lista vazia" 200 '.content | length' 0
req GET "$API/employees/search"
check "sem o parâmetro department → 400" 400

# ---------------------------------------------------------------- F6 desativação
section "F6 · DELETE /employees/{id}"
req DELETE "$API/employees/$EMP_ID";            check "desativa colaborador ativo" 204
req DELETE "$API/employees/$EMP_ID";            check "desativar de novo é idempotente" 204
req GET "$API/employees?status=INACTIVE&size=100"
check "colaborador aparece como INACTIVE" 200 "[.content[] | select(.id == \"$EMP_ID\")] | length" 1
req DELETE "$API/employees/00000000-0000-0000-0000-000000000000"; check "id inexistente → 404 (Problem Details do domínio)" 404 .title "Recurso não encontrado"
req DELETE "$API/employees/nao-e-uuid";         check "id inválido → 400" 400

# ---------------------------------------------------------------- F7–F9 eventos
section "F7–F9 · eventos em employee_events"
if [[ -n "$EMP_ID" ]] && docker compose ps postgres >/dev/null 2>&1; then
  count=0
  for _ in $(seq 1 20); do
    count="$(docker compose exec -T postgres psql -U "${DB_USER:-gentegestao}" -d gentegestao -tAc \
      "SELECT COUNT(*) FROM employee_events WHERE employee_id = '$EMP_ID'" 2>/dev/null || echo 0)"
    [[ "$count" == 2 ]] && break; sleep 0.5
  done
  STATUS="$count"; BODY="{}"
  check "cadastro + desativação geram 2 eventos (desativação repetida não gera)" 2
else
  printf '  %s eventos não verificados (sem colaborador criado ou sem docker compose)\n' "$(red SKIP)"
fi

# ---------------------------------------------------------------- resumo
printf '\n%s passaram, %s falharam\n' "$(green "$PASS")" "$( ((FAIL)) && red "$FAIL" || echo 0)"
((FAIL == 0))
