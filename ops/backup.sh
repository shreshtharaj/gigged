#!/bin/sh
set -eu
umask 077

fail() {
  printf '%s\n' "$1" >&2
  exit 1
}

: "${GIGGED_BACKUP_RCLONE_CONFIG:?Set GIGGED_BACKUP_RCLONE_CONFIG to the private rclone configuration}"
: "${RESTIC_REPOSITORY:?Set RESTIC_REPOSITORY to the encrypted backup repository}"
: "${RESTIC_PASSWORD:?Set RESTIC_PASSWORD to the repository encryption password}"

if [ "${#RESTIC_PASSWORD}" -lt 32 ]; then
  fail "RESTIC_PASSWORD must contain at least 32 characters."
fi

work_dir=$(mktemp -d)
trap 'rm -rf "$work_dir"' EXIT HUP INT TERM
rclone_config="$work_dir/rclone.conf"
printf '%s\n' "$GIGGED_BACKUP_RCLONE_CONFIG" > "$rclone_config"
export RCLONE_CONFIG="$rclone_config"

mode=${1:-backup}
if [ "$mode" = "init" ]; then
  restic init
  exit 0
fi
if [ "$mode" != "backup" ]; then
  fail "Usage: backup.sh [init|backup]"
fi

: "${GIGGED_DATABASE_URL:?Set GIGGED_DATABASE_URL before running backups}"
: "${GIGGED_DATABASE_USERNAME:?Set GIGGED_DATABASE_USERNAME before running backups}"
: "${GIGGED_DATABASE_PASSWORD:?Set GIGGED_DATABASE_PASSWORD before running backups}"
: "${GIGGED_MEDIA_DIRECTORY:?Set GIGGED_MEDIA_DIRECTORY before running backups}"

case "$GIGGED_DATABASE_URL" in
  jdbc:postgresql://*) database_url="postgresql://${GIGGED_DATABASE_URL#jdbc:postgresql://}" ;;
  *) fail "GIGGED_DATABASE_URL must be a PostgreSQL JDBC URL." ;;
esac

if [ ! -d "$GIGGED_MEDIA_DIRECTORY" ]; then
  fail "The configured profile media directory does not exist; refusing to create an incomplete backup."
fi

database_dump="$work_dir/gigged.dump"
export PGPASSWORD="$GIGGED_DATABASE_PASSWORD"

pg_dump \
  --dbname="$database_url" \
  --username="$GIGGED_DATABASE_USERNAME" \
  --no-password \
  --no-owner \
  --no-acl \
  --format=custom \
  --file="$database_dump"

restic forget \
  --host=gigged-production \
  --keep-last=1 \
  --keep-daily=7 \
  --keep-weekly=4 \
  --keep-monthly=3 \
  --prune

restic backup \
  --host=gigged-production \
  --tag=gigged \
  "$database_dump" \
  "$GIGGED_MEDIA_DIRECTORY"
