#!/bin/sh
set -eu
project_dir=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
app_pid=$(lsof -tiTCP:8080 -sTCP:LISTEN 2>/dev/null || true)
if [ -n "$app_pid" ]; then
  for pid in $app_pid; do
    process_dir=$(lsof -a -p "$pid" -d cwd -Fn 2>/dev/null | sed -n 's/^n//p' | head -1)
    if [ "$process_dir" != "$project_dir" ]; then
      echo "Порт 8080 занят другим приложением: $process_dir" >&2
      exit 1
    fi
    kill "$pid"
  done
  sleep 2
fi
exec "$project_dir/start-postgres.sh"
