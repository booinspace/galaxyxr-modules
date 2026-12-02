#!/system/bin/sh
set -eu
MODDIR=$(CDPATH= cd -P "$(dirname "$0")" && pwd)
umask 077
[ "$(id -u)" = 0 ] || { echo 'Root required.' >&2; exit 1; }
[ "$#" -gt 0 ] || set -- json
CURVATURE=1 BORDERLESS=1 ROTATION=1 GRAB=0 AMBIENT=0
STRENGTH=28 REACH=32 LIFT=56 CUTOFF=4 RESPONSE=63 MIXER=1
in_range() {
  case "$1" in ''|*[!0-9]*|0[0-9]*) return 1 ;; esac
  [ "${#1}" -le 3 ] && [ "$1" -ge "$2" ] && [ "$1" -le "$3" ]
}
load_features() {
  [ -f "$MODDIR/features.conf" ] || return 0
  seen=' '
  while IFS='=' read -r key value || [ -n "$key" ]; do
    case "$key" in
      CURVATURE|BORDERLESS|ROTATION|GRAB|AMBIENT|MIXER) in_range "$value" 0 1 || return 1 ;;
      STRENGTH|LIFT) in_range "$value" 0 100 || return 1 ;;
      REACH) in_range "$value" 10 80 || return 1 ;;
      CUTOFF) in_range "$value" 0 64 || return 1 ;;
      RESPONSE) in_range "$value" 10 100 || return 1 ;;
      *) return 1 ;;
    esac
    case "$seen" in *" $key "*) return 1 ;; esac
    seen="$seen$key "
    case "$key" in
      CURVATURE) CURVATURE=$value ;; BORDERLESS) BORDERLESS=$value ;;
      ROTATION) ROTATION=$value ;; GRAB) GRAB=$value ;; AMBIENT) AMBIENT=$value ;;
      STRENGTH) STRENGTH=$value ;; REACH) REACH=$value ;; LIFT) LIFT=$value ;;
      CUTOFF) CUTOFF=$value ;; RESPONSE) RESPONSE=$value ;;
      MIXER) MIXER=$value ;;
    esac
  done < "$MODDIR/features.conf"
  for key in CURVATURE BORDERLESS ROTATION GRAB; do
    case "$seen" in *" $key "*) ;; *) return 1 ;; esac
  done
}
case "$1" in
set)
  [ "$#" -eq 6 ] || [ "$#" -eq 12 ] || exit 2
  shift
  for value in "$1" "$2" "$3" "$4" "$5"; do
    in_range "$value" 0 1 || { echo 'Expected five boolean values.' >&2; exit 2; }
  done
  if [ "$#" -eq 5 ]; then
    load_features || { STRENGTH=28 REACH=32 LIFT=56 CUTOFF=4 RESPONSE=63 MIXER=1; }
    set -- "$@" "$STRENGTH" "$REACH" "$LIFT" "$CUTOFF" "$RESPONSE" "$MIXER"
  elif ! { in_range "$6" 0 100 && in_range "$7" 10 80 && in_range "$8" 0 100 &&
           in_range "$9" 0 64 && in_range "${10}" 10 100 && in_range "${11}" 0 1; }; then
    echo 'Ambient lighting or mixer settings are outside their allowed ranges.' >&2; exit 2
  fi
  temporary="$MODDIR/.features.$$.tmp"
  trap 'rm -f "$temporary"' EXIT
  (set -C; printf 'CURVATURE=%s\nBORDERLESS=%s\nROTATION=%s\nGRAB=%s\nAMBIENT=%s\nSTRENGTH=%s\nREACH=%s\nLIFT=%s\nCUTOFF=%s\nRESPONSE=%s\nMIXER=%s\n' "$@" > "$temporary")
  mv -f "$temporary" "$MODDIR/features.conf"
  exec sh "$MODDIR/features.sh" json
  ;;
wire|json)
  load_features || { echo 'Invalid saved feature settings; no change applied.' >&2; exit 1; }
  if [ "$1" = wire ]; then
    printf 'features %s %s %s %s %s %s %s %s %s %s %s\n' \
      "$CURVATURE" "$BORDERLESS" "$ROTATION" "$GRAB" "$AMBIENT" "$STRENGTH" "$REACH" "$LIFT" "$CUTOFF" "$RESPONSE" "$MIXER"
  else
    runtime=STOPPED
    grab_runtime=off
    if [ "$ROTATION" = 1 ] && [ "$GRAB" = 1 ]; then
      grab_runtime=unknown
      last_grab=$(grep '^GXR_GRAB_STATE ' "$MODDIR/runtime.log" 2>/dev/null | tail -1 || true)
      case "$last_grab" in
        'GXR_GRAB_STATE waiting') grab_runtime=waiting ;;
        'GXR_GRAB_STATE tracking') grab_runtime=tracking ;;
        'GXR_GRAB_STATE unavailable') grab_runtime=unavailable ;;
      esac
    fi
    [ ! -f "$MODDIR/disable" ] || runtime=DISABLED
    [ ! -f "$MODDIR/failure" ] || runtime=QUARANTINED
    if [ "$runtime" = STOPPED ] && [ -d /dev/gxr-window-curvature-launch ]; then
      runtime=STARTING
    fi
    if [ -f /dev/gxr-window-curvature/module-path ] &&
        [ "$(cat /dev/gxr-window-curvature/module-path)" = "$MODDIR" ]; then
      case "$(cat /dev/gxr-window-curvature/status 2>/dev/null || true)" in
        RUNNING*) runtime=RUNNING ;; STARTING*) runtime=STARTING ;;
      esac
    fi
    [ "$runtime" = RUNNING ] || grab_runtime=off
    caption_ready=0
    if [ "$runtime" = RUNNING ]; then
      last_caption=$(grep -E '^GXR_BORDERLESS_(READY|STOPPED)( |$)' "$MODDIR/runtime.log" 2>/dev/null | tail -1 || true)
      [ "$last_caption" != GXR_BORDERLESS_READY ] || caption_ready=1
    fi
    restart_required=0
    if [ "$runtime" = STOPPED ] && [ -f "$MODDIR/restart.sh" ] &&
        sh "$MODDIR/restart.sh" needs-restart; then restart_required=1; fi
    printf '{"curvature":%s,"borderless":%s,"rotation":%s,"grab":%s,"ambient":%s,"ambientTuning":[%s,%s,%s,%s,%s],"mixer":%s,"runtime":"%s","grabRuntime":"%s","captionReady":%s,"restartRequired":%s}\n' \
      "$CURVATURE" "$BORDERLESS" "$ROTATION" "$GRAB" "$AMBIENT" "$STRENGTH" "$REACH" "$LIFT" "$CUTOFF" "$RESPONSE" "$MIXER" \
      "$runtime" "$grab_runtime" "$caption_ready" "$restart_required"
  fi
  ;;
*) echo 'Usage: features.sh json|wire|set curvature borderless rotation grab ambient [strength reach lift cutoff response mixer]' >&2; exit 2 ;;
esac
