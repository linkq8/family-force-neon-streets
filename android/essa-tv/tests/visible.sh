# Sourced by the two shell probes. Collect only the temporary test window.
check_window(){
    local title="$1" record="$2"
    for attempt in {1..12}; do
        sleep 0.4
        tv shell dumpsys window windows | awk -v title="$title" '
            /Window #[0-9]+ Window[{]/{capture=index($0," " title "}")>0}
            capture && /Window #|mOwnerUid=|mViewVisibility=|mHasSurface=|isOnScreen=|isVisible=/ {print}
        ' > "$record"
        if grep -q 'package=com.android.shell' "$record" &&
           grep -q 'mObscured=false' "$record" &&
           grep -q 'isReadyForDisplay()=true' "$record" &&
           grep -q 'isOnScreen=true' "$record" &&
           grep -q 'isVisible=true' "$record";then
            echo "CONFIRMED $title" >> "$record"
            return 0
        fi
    done
    echo "Window visibility was not confirmed: $title" >&2
    return 1
}
