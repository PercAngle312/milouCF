#!/usr/bin/env bash
set -euo pipefail
log=$(mktemp)
trap 'rm -f "$log"' EXIT
for attempt in 1 2 3; do
  if ./gradlew "$@" --stacktrace 2>&1 | tee "$log"; then
    exit 0
  fi
  # A runner may briefly lose access to the plugin portal or Maven repositories.
  # Always surface test and compiler failures immediately.
  if ! grep -Eq 'Plugin .* was not found|Could not (GET|HEAD|resolve|download)|Connection timed out' "$log"; then
    exit 1
  fi
  if [[ "$attempt" == 3 ]]; then exit 1; fi
  sleep $((attempt * 10))
done
