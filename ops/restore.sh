#!/bin/sh
set -eu
umask 077

if [ "$#" -ne 2 ]; then
  printf '%s\n' "Usage: restore.sh <snapshot-id|latest> <new-empty-target-directory>" >&2
  exit 2
fi

: "${GIGGED_BACKUP_RCLONE_CONFIG:?Set GIGGED_BACKUP_RCLONE_CONFIG to the private rclone configuration}"
: "${RESTIC_REPOSITORY:?Set RESTIC_REPOSITORY to the encrypted backup repository}"
: "${RESTIC_PASSWORD:?Set RESTIC_PASSWORD to the repository encryption password}"

snapshot_id=$1
target_directory=$2
if [ -e "$target_directory" ]; then
  printf '%s\n' "Restore target already exists; choose a new empty directory." >&2
  exit 1
fi

config_directory=$(mktemp -d)
trap 'rm -rf "$config_directory"' EXIT HUP INT TERM
rclone_config="$config_directory/rclone.conf"
printf '%s\n' "$GIGGED_BACKUP_RCLONE_CONFIG" > "$rclone_config"
export RCLONE_CONFIG="$rclone_config"

mkdir -p "$(dirname "$target_directory")"
restic restore "$snapshot_id" --target "$target_directory"
