#!/bin/sh
set -eu
if command -v /usr/libexec/java_home >/dev/null 2>&1; then
  JAVA_HOME=$(/usr/libexec/java_home -v 21)
  export JAVA_HOME
  PATH="$JAVA_HOME/bin:$PATH"
  export PATH
fi
cd "$(dirname "$0")"
mkdir -p demo-data
export SPRING_PROFILES_ACTIVE=demo
exec ./mvnw spring-boot:run
