#!/usr/bin/env bash
set -euo pipefail

port="${1:?Usage: healthcheck <port>}"
exec 3<>"/dev/tcp/127.0.0.1/${port}"
printf 'GET /actuator/health HTTP/1.1\r\nHost: localhost\r\nConnection: close\r\n\r\n' >&3
response="$(cat <&3)"
exec 3>&-

echo "$response" | head -n 1 | grep -q ' 200 '
echo "$response" | grep -q '"UP"'
