#!/bin/sh
set -eu

if [ -z "${CAR_DB_CIPHER_PASSWORD:-}" ] && [ -z "${CAR_DB_PASSWORD:-}" ]; then
    umask 077
    credentials=/app/keys/h2
    if [ ! -s "$credentials" ]; then
        cipher=$(od -An -N32 -tx1 /dev/urandom | tr -d ' \n')
        password=$(od -An -N32 -tx1 /dev/urandom | tr -d ' \n')
        printf '%s %s\n' "$cipher" "$password" > "$credentials.tmp"
        mv "$credentials.tmp" "$credentials"
    fi
    read -r CAR_DB_CIPHER_PASSWORD CAR_DB_PASSWORD < "$credentials"
elif [ -z "${CAR_DB_CIPHER_PASSWORD:-}" ] || [ -z "${CAR_DB_PASSWORD:-}" ]; then
    printf '%s\n' 'Configurer CAR_DB_CIPHER_PASSWORD et CAR_DB_PASSWORD ensemble.' >&2
    exit 1
fi

export CAR_DB_CIPHER_PASSWORD CAR_DB_PASSWORD
exec java -jar /app/car-hms.jar
