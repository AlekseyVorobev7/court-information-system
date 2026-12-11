#!/bin/sh
set -eu
if command -v /usr/libexec/java_home >/dev/null 2>&1; then
  JAVA_HOME=$(/usr/libexec/java_home -v 21)
  export JAVA_HOME
  PATH="$JAVA_HOME/bin:$PATH"
  export PATH
fi
project_dir=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
cd "$project_dir"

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

docker compose up -d --wait postgres
nohup ./mvnw spring-boot:run > "$project_dir/app.log" 2>&1 < /dev/null &
launcher_pid=$!
printf '%s\n' "$launcher_pid" > "$project_dir/.app.pid"

attempt=0
while [ "$attempt" -lt 30 ]; do
  if lsof -nP -iTCP:8080 -sTCP:LISTEN >/dev/null 2>&1; then
    echo "Приложение запущено: http://localhost:8080"
    echo "Лог: $project_dir/app.log"
    exit 0
  fi
  if ! kill -0 "$launcher_pid" 2>/dev/null; then
    echo "Приложение завершилось при запуске. Последние строки лога:" >&2
    tail -30 "$project_dir/app.log" >&2
    exit 1
  fi
  attempt=$((attempt + 1))
  sleep 1
done

echo "Приложение не открыло порт 8080 за 30 секунд. Последние строки лога:" >&2
tail -30 "$project_dir/app.log" >&2
exit 1
