#!/bin/sh
set -eu

base_url=http://127.0.0.1:8082/tpFoyer17

health=$(curl --fail --silent --show-error --max-time 10 "$base_url/actuator/health")
if ! printf '%s\n' "$health" | grep -Eq '"status"[[:space:]]*:[[:space:]]*"UP"'; then
    echo 'Application health check did not return UP.' >&2
    exit 1
fi
echo 'PASS Application health'

records=$(curl --fail --silent --show-error --max-time 10 "$base_url/api/foyers/getAll")
case "$records" in
    \[*\]) echo 'PASS Database-backed API read' ;;
    *)
        echo 'The API did not return a JSON array.' >&2
        exit 1
        ;;
esac

metrics=$(curl --fail --silent --show-error --max-time 10 "$base_url/actuator/prometheus")
if ! printf '%s\n' "$metrics" | grep -q '^jvm_'; then
    echo 'The metrics endpoint did not return JVM metrics.' >&2
    exit 1
fi
echo 'PASS Prometheus metrics'
