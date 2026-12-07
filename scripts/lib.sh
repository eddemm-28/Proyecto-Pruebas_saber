#!/usr/bin/env bash
# Funciones comunes para los scripts de semilla y E2E. Requiere: curl y jq.
set -euo pipefail

API="${API:-http://localhost:8080}"
ADMIN_LOGIN="${ADMIN_LOGIN:-admin}"
ADMIN_PASSWORD="${ADMIN_PASSWORD:-Admin123*}"
DEFAULT_PASSWORD="${DEFAULT_PASSWORD:-Clave123*}"

command -v jq >/dev/null || { echo "Se requiere jq (https://jqlang.github.io/jq/)"; exit 1; }

request_dir=$(mktemp -d)
trap 'rm -rf -- "$request_dir"' EXIT
body_file="$request_dir/body"
status_file="$request_dir/status"

log()  { printf '\033[1;34m▶ %s\033[0m\n' "$*"; }
ok()   { printf '\033[1;32m✔ %s\033[0m\n' "$*"; }
fail() { printf '\033[1;31m✘ %s\033[0m\n' "$*" >&2; exit 1; }

# api METHOD PATH [TOKEN] [JSON] → imprime el cuerpo; deja el código HTTP en $HTTP_STATUS
api() {
  local method=$1 path=$2 token=${3:-} body=${4:-}
  local args=(-sS --max-time 20 -o "$body_file" -w '%{http_code}' -X "$method" "$API$path" -H 'Accept: application/json')
  [[ -n "$token" ]] && args+=(-H "Authorization: Bearer $token")
  [[ -n "$body" ]] && args+=(-H 'Content-Type: application/json' --data "$body")
  : > "$body_file"
  HTTP_STATUS=$(curl "${args[@]}") || return
  # Se guarda también en archivo: api suele llamarse dentro de $(...) (subshell) y la variable se perdería
  echo "$HTTP_STATUS" > "$status_file"
  cat "$body_file"
}

expect() {
  local expected=$1 what=$2
  HTTP_STATUS=$(cat "$status_file" 2>/dev/null || echo 0)
  [[ "$HTTP_STATUS" == "$expected" ]] || { cat "$body_file" >&2; fail "$what: se esperaba HTTP $expected y llegó $HTTP_STATUS"; }
}

login() { # login password → token
  api POST /api/auth/login "" "{\"login\":\"$1\",\"password\":\"$2\"}" | jq -r .accessToken
}

# ensure_user login rol adminToken → crea (si no existe) y asigna rol
ensure_user() {
  local login=$1 role=$2 admin=$3
  api POST /api/auth/register "" "{\"login\":\"$login\",\"fullName\":\"Usuario $login\",\"email\":\"$login@saberpro.test\",\"password\":\"$DEFAULT_PASSWORD\"}" >/dev/null
  HTTP_STATUS=$(cat "$status_file")
  [[ "$HTTP_STATUS" == 201 || "$HTTP_STATUS" == 409 ]] || fail "registro de $login (HTTP $HTTP_STATUS)"
  if [[ "$role" != ESTUDIANTE ]]; then
    local id
    id=$(api GET "/api/users?q=$login&size=50" "$admin" | jq -r --arg l "$login" '.content[] | select(.login==$l) | .id')
    api PATCH "/api/users/$id/role" "$admin" "{\"role\":\"$role\"}" >/dev/null
    expect 200 "cambio de rol de $login"
  fi
}

# question_json título competencia tema dificultad respuesta
question_json() {
  jq -n --arg t "$1" --arg c "$2" --arg tema "$3" --arg d "$4" --arg r "$5" '{
    title: $t, type: "MULTIPLE_CHOICE",
    context: "Un equipo de desarrollo de la Universidad del Cauca analiza un caso práctico relacionado con \($tema).",
    statement: "¿Cuál de las siguientes afirmaciones es correcta sobre \($tema)?",
    options: ["Primera afirmación sobre \($tema)", "Segunda afirmación sobre \($tema)",
              "Tercera afirmación sobre \($tema)", "Cuarta afirmación sobre \($tema)"],
    correctOption: $r,
    justification: "La opción \($r) es la única consistente con el contexto planteado.",
    bibliography: "ICFES (2024). Guía de orientación Saber Pro.",
    competence: $c, topic: $tema, subtopic: "General", difficulty: $d }'
}

find_pending_round() {
  local question=$1 admin=$2
  api GET /api/reviews "$admin" | jq -er --arg id "$question" \
    '.[] | select(.questionId == $id) | .id'
}

question_approved() {
  api GET "/api/questions/$1" "$2" | jq -e '.state == "APROBADA"' >/dev/null
}

# publish_question autorToken revisor1Token revisor2Token adminToken json
publish_question() {
  local autor=$1 revisor1=$2 revisor2=$3 admin=$4 json=$5
  local id round reviewer1 reviewer2 assignments form evaluation
  id=$(api POST /api/questions "$autor" "$json" | jq -r .id); expect 201 "crear pregunta"
  api POST "/api/questions/$id/submit" "$autor" >/dev/null; expect 200 "enviar a revisión"
  wait_until "ronda de $id" 30 find_pending_round "$id" "$admin" >/dev/null
  round=$(find_pending_round "$id" "$admin")
  reviewer1=$(api GET /api/users/me "$revisor1" | jq -ec '{id, login}')
  reviewer2=$(api GET /api/users/me "$revisor2" | jq -ec '{id, login}')
  assignments=$(jq -n --argjson first "$reviewer1" --argjson second "$reviewer2" \
    '{reviewers: [$first, $second]}')
  api POST "/api/reviews/$round/assignments" "$admin" "$assignments" >/dev/null
  expect 200 "asignar revisores"
  form=$(api GET "/api/reviews/$round/form" "$revisor1"); expect 200 "obtener formulario"
  evaluation=$(jq -c '{scores: ((.maxScore as $max | reduce .criteria[].code as $code ({}; .[$code] = $max))),
    verdict: "APRUEBA", observations: []}' <<<"$form")
  api POST "/api/reviews/$round/evaluations" "$revisor1" "$evaluation" >/dev/null
  expect 200 "registrar primera evaluación"
  api POST "/api/reviews/$round/evaluations" "$revisor2" "$evaluation" >/dev/null
  expect 200 "registrar segunda evaluación"
  wait_until "decisión aplicada en Preguntas" 30 question_approved "$id" "$admin"
  api POST "/api/questions/$id/publish" "$admin" >/dev/null; expect 200 "publicar en el banco local"
  echo "$id"
}

# wait_until "descripción" segundos comando...
wait_until() {
  local what=$1 timeout=$2; shift 2
  for ((i = 0; i < timeout; i++)); do
    if "$@"; then return 0; fi
    sleep 1
  done
  fail "Tiempo agotado esperando: $what"
}

