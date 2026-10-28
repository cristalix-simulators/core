#!/bin/bash

# Compose mounts the secrets file; a one-shot `docker run --env-file` has none.
if [ -f /run/secrets/app_secrets ]; then
    set -a
    . /run/secrets/app_secrets
    set +a
fi

echo "Realm type: ${REALM_TYPE}, id: ${REALM_ID}"
: "${JVM_OPTS:=-Xms64M -Xmx256M}"
echo "JVM opts: ${JVM_OPTS}"

set -f
# shellcheck disable=SC2206
jvm_opts=(${JVM_OPTS})
set +f

# Container arguments are the URLs to purge.
exec java \
    @jvm.options \
    "${jvm_opts[@]}" \
    -jar app.jar \
    "$@"
