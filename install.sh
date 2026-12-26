#!/bin/bash
# Installs AutoSkip on the TV and turns its accessibility service on, keeping any others enabled.
# Usage: ./install.sh ip:port   (or put the address in a file called .tv)
set -euo pipefail
cd "$(dirname "$0")"
TV="${1:-$(cat .tv 2>/dev/null || true)}"
[ -n "$TV" ] || { echo "usage: ./install.sh ip:port" >&2; exit 1; }
SVC=dev.autoskip/dev.autoskip.SkipService
t() { perl -e 'alarm 40; exec @ARGV' adb "$@" </dev/null; }
t connect "$TV"
t -s "$TV" install -r build/autoskip.apk
cur=$(t -s "$TV" shell settings get secure enabled_accessibility_services | tr -d '\r')
[ "$cur" = null ] && cur=
case ":$cur:" in
  *":$SVC:"*|*":dev.autoskip/.SkipService:"*) ;;
  *) t -s "$TV" shell settings put secure enabled_accessibility_services "'${cur:+$cur:}$SVC'" ;;
esac
t -s "$TV" shell settings put secure accessibility_enabled 1
