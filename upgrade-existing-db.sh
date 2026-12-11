#!/bin/sh
# One-time adoption of an existing Hibernate-managed database, with a backup.
set -eu
cd "$(dirname "$0")"
if [ -x /usr/libexec/java_home ]; then
 JAVA_HOME=$(/usr/libexec/java_home -v 21)
 export JAVA_HOME
 PATH="$JAVA_HOME/bin:$PATH"
 export PATH
fi
docker compose up -d --wait postgres
mkdir -p backups
chmod 700 backups
backup_file="backups/court-before-flyway-$(date +%Y%m%d-%H%M%S).dump"
umask 077
docker compose exec -T postgres pg_dump -U postgres -Fc court_db > "$backup_file"
test -s "$backup_file"
echo "Резервная копия: $backup_file"
./mvnw -q -DskipTests package
FLYWAY_BASELINE_ON_MIGRATE=true java -jar target/court-information-system-0.0.1-SNAPSHOT.jar --spring.main.web-application-type=none
