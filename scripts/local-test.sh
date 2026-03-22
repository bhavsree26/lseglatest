#!/usr/bin/env bash
# Start local Docker deps and print run commands.
# Usage: ./scripts/local-test.sh [minimal|solace|full] [--run-api]
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

MODE="${1:-minimal}"
RUN_API=false
if [[ "${2:-}" == "--run-api" ]]; then RUN_API=true; fi

wait_port() {
  local host="$1" port="$2" timeout="${3:-60}"
  local i=0
  while ! (echo >/dev/tcp/"$host"/"$port") 2>/dev/null; do
    sleep 1
    i=$((i+1))
    if [[ "$i" -ge "$timeout" ]]; then echo "timeout $host:$port"; exit 1; fi
  done
}

SERVICES=(postgres ema-proxy)
if [[ "$MODE" == "solace" || "$MODE" == "full" ]]; then SERVICES+=(solace); fi
if [[ "$MODE" == "full" ]]; then SERVICES+=(prometheus grafana); fi

echo "Starting: ${SERVICES[*]}"
docker compose up -d "${SERVICES[@]}"
wait_port 127.0.0.1 5432 90
wait_port 127.0.0.1 18089 60
if [[ "$MODE" == "solace" || "$MODE" == "full" ]]; then
  wait_port 127.0.0.1 55555 120
fi

cat <<'EOF'

=== Local test (pick one) ===
1) API + Postgres + WireMock (no Solace):
   cd lseg-publisher-service && ./mvnw spring-boot:run "-Dspring-boot.run.profiles=local-docker-nosolace"

2) API + Postgres + WireMock + Solace (password):
   export SOLACE_JMS_CLIENT_USERNAME=default SOLACE_JMS_CLIENT_PASSWORD=default
   cd lseg-publisher-service && ./mvnw spring-boot:run "-Dspring-boot.run.profiles=local-docker,solace-basic"

3) Kerberos:
   export JAVA_TOOL_OPTIONS="-Djava.security.krb5.conf=/path/krb5.conf -Djava.security.auth.login.config=/path/jaas.conf"
   export SOLACE_JMS_CLIENT_USERNAME=<solace-client-username>
   cd lseg-publisher-service && ./mvnw spring-boot:run -Dspring-boot.run.profiles=local-docker,solace-kerberos

4) UI: cd lseg-publisher-ui && npm start

EOF

if [[ "$RUN_API" == true ]]; then
  cd lseg-publisher-service
  if [[ "$MODE" == "minimal" ]]; then
    ./mvnw spring-boot:run "-Dspring-boot.run.profiles=local-docker-nosolace"
  else
    export SOLACE_JMS_CLIENT_USERNAME="${SOLACE_JMS_CLIENT_USERNAME:-default}"
    export SOLACE_JMS_CLIENT_PASSWORD="${SOLACE_JMS_CLIENT_PASSWORD:-default}"
    ./mvnw spring-boot:run "-Dspring-boot.run.profiles=local-docker,solace-basic"
  fi
fi
