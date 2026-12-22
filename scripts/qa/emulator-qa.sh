#!/usr/bin/env bash
# Drives Classy Calc on a running emulator with adb: finds sub-apps with the menu's search, solves
# integrals and derivatives, works out a Distribution form, changes the look, motion and keypad
# settings, fills in some of the tools, and records screenshots, UI dumps and logs.
# Usage: emulator-qa.sh <apk> <output dir>. Exits 1 if any step failed, or the app crashed or hung.
set -u
APK=$1
OUT=$2
PKG=io.github.l0gic0l.classycalc
HERE=$(cd "$(dirname "$0")" && pwd)
mkdir -p "$OUT"
FAILS=0

log() { echo "[qa] $*" | tee -a "$OUT/steps.txt"; }
fail() { log "FAIL: $*"; FAILS=$((FAILS + 1)); }
# A failed dump (common mid-animation) still exits 0 and leaves the last file behind, so both
# copies are removed first and success is read from what uiautomator prints.
dump() {
  rm -f "$OUT/ui.xml"
  adb shell rm -f /sdcard/ui.xml >/dev/null 2>&1
  adb shell uiautomator dump /sdcard/ui.xml 2>&1 | grep -q "dumped to" && adb pull /sdcard/ui.xml "$OUT/ui.xml" >/dev/null 2>&1
}
find_node() { python3 "$HERE/ui.py" find "$OUT/ui.xml" "$@"; }

shot() {
  sleep 1
  adb exec-out screencap -p >"$OUT/$1.png"
  for _ in 1 2 3; do dump && break; sleep 1; done
  if [ -f "$OUT/ui.xml" ]; then
    cp "$OUT/ui.xml" "$OUT/$1.xml"
    python3 "$HERE/ui.py" summary "$OUT/$1.xml" >"$OUT/$1.txt"
  else
    fail "no UI dump for $1"
  fi
  log "screenshot $1.png"
}

# Taps the node whose text or description is $1 (pass --contains to match part of it).
tap() {
  for _ in $(seq 1 20); do
    dump
    if xy=$(find_node "$@"); then
      adb shell input tap $xy
      log "tap '$1' at $xy"
      sleep 1
      return 0
    fi
    sleep 0.5
  done
  fail "'$1' not found to tap"
  return 1
}

# Waits up to 30 s for $1 to be on screen.
expect() {
  for _ in $(seq 1 30); do
    dump
    if find_node "$@" >/dev/null; then
      log "ok: '$1' is shown"
      return 0
    fi
    sleep 1
  done
  fail "'$1' never appeared"
  return 1
}

SIZE=$(adb shell wm size | tail -n 1 | sed 's/.*: //' | tr -d '\r')
W=${SIZE%x*}
H=${SIZE#*x}
log "screen ${W}x${H}"
# Both swipes stay in the upper part of the screen, off Android's own keyboard.
scroll_down() { adb shell input swipe $((W / 2)) $((H * 11 / 20)) $((W / 2)) $((H / 5)) 300; sleep 1; }
scroll_up() { adb shell input swipe $((W / 2)) $((H / 4)) $((W / 2)) $((H * 11 / 20)) 300; sleep 1; }
back() { adb shell input keyevent 4; sleep 1.5; }

# Scrolls until $1 is on screen: down first, then up again.
scroll_to() {
  for way in down down down down down down down down up up up up up up up up up up; do
    dump
    find_node "$@" >/dev/null && return 0
    scroll_$way
  done
}

# Opens a sub-app from the menu's search: types $1 and picks the result called $2.
open_app() {
  tap "calculators" --contains
  adb shell input text "$1"
  tap "$2"
}

# Back to the main menu, past an open keyboard, the sub-app and the search. The home screen shows the app's
# name under its icon too, so one step too many starts the app again.
to_menu() {
  for _ in $(seq 1 10); do
    dump || continue
    if ! grep -q "package=\"$PKG\"" "$OUT/ui.xml"; then
      adb shell am start -W -n "$ACTIVITY" >/dev/null
    elif find_node "Classy Calc" >/dev/null; then
      return 0
    else
      back
    fi
  done
  fail "the main menu did not come back"
}

# Adds the log of the app's process, whose number is left in PID. Fails when the app is not running.
app_log() {
  PID=$(adb shell pidof -s "$PKG" | tr -d '\r')
  [ -n "$PID" ] && adb logcat -d --pid "$PID" >>"$OUT/logcat-app.txt"
}

adb logcat -c
# Written as it comes, so that a run which is cut off leaves its log too.
adb logcat >"$OUT/logcat.txt" 2>&1 &
trap "kill $!" EXIT
# An app that hangs puts a question over this one, which takes its taps. Pixel Launcher does so now and then
# while an emulator starts. Have Android close such an app without asking, and the one it may be asking about
# already. Whether this app hung is read from the log at the end.
adb shell settings put global hide_error_dialogs 1
adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS
adb install -r "$APK" >"$OUT/install.txt" 2>&1
cat "$OUT/install.txt" >>"$OUT/steps.txt"
if ! grep -q Success "$OUT/install.txt"; then fail "install failed"; exit 1; fi
# Fresh settings and inputs, so every toggle starts from its default on a reused emulator too.
adb shell pm clear "$PKG" >/dev/null
ACTIVITY=$(adb shell cmd package resolve-activity --brief "$PKG" | tail -n 1 | tr -d '\r')
log "launch $ACTIVITY"
adb shell am start -W -n "$ACTIVITY" >/dev/null
expect "Classy Calc" && shot 01-menu

# Integral: a worked example, then the steps below it.
open_app "integral" "Integral"
expect "Integrate" --contains && shot 02-integral-empty
tap "Examples" && shot 03-integral-examples
tap "Xe^X"
expect "Result" && shot 04-integral-result
scroll_down && shot 05-integral-steps
scroll_down && shot 06-integral-steps-more

# Type sin(X)² on the keypad and solve it with EXE.
scroll_to "Integrate:" --contains
tap "Integrate:" --contains
expect "Execute" && shot 07-integral-editor
tap "AC"; tap "sin"; tap "X,θ,T"; tap ")"; tap "x²"
shot 08-integral-typed
tap "Execute"
expect "sin(2X)" --contains && shot 09-integral-typed-result

# Definite: the example fills in 0 and 1 as limits.
scroll_to "Definite"
tap "Definite"
tap "Examples"; tap "Xe^X"
expect "numerical integration agrees" --contains && shot 10-integral-definite

# A pole at the lower limit: ∫ from 0 to 1 of 1/X² has no value, and the card must say so.
scroll_to "Integrate:" --contains
tap "Integrate:" --contains
tap "AC"; tap "1"; tap "÷"; tap "X,θ,T"; tap "x²"
tap "Execute"
expect "does not converge" --contains && shot 10b-integral-diverges
to_menu

# Derivative: an example with a value at a point, then the second derivative.
open_app "derivative" "Derivative"
expect "Differentiate" --contains
tap "Value at a point"
tap "Examples"; tap "X^2sin(X)"
# f′(1) = cos(1) + 2sin(1); f″(1) = sin(1) + 4cos(1).
expect "2sin(1)" --contains && shot 11-derivative
scroll_to "d²/dx²"
tap "d²/dx²"
expect "4cos(1)" --contains && shot 12-second-derivative
to_menu

# A form mode: the standard normal density at 0 is 1/√(2π) = 0.3989422804.
open_app "bell" "Distribution"
scroll_to "Calculate"
tap "Calculate"
expect "p = 0.3989422804" --contains && shot 12b-distribution
to_menu

# Settings: a ready-made look, answers without sparkles, pill-shaped keys.
tap "Settings"
tap "Look"
scroll_to "Candy"
tap "Candy" && shot 13a-settings-look
back
tap "Motion"
scroll_to "Answer sparkles" --contains
tap "Answer sparkles" --contains && shot 13b-settings-motion
back
tap "Keypad"
scroll_to "Pill"
tap "Pill" && shot 13c-settings-keypad
to_menu
shot 13d-menu-new-look

# Run-Matrix: the live preview shows the answer before EXE, and the history holds it after.
tap "Run-Matrix"
tap "1"; tap "+"; tap "2"
expect "Preview =3" --contains && shot 14-run-preview
tap "Execute"
expect "1+2 = 3" && shot 15-run-pill-keys
to_menu

# Toolbox: resistor bands, Ohm's law filling in, IEEE 754 bits of 0.1.
open_app "resistor" "Resistor codes"
expect "4.7 kΩ" --contains && shot 16-resistor
to_menu
open_app "ohm" "Ohm's law"
scroll_to "Voltage"
tap "Voltage" && adb shell input text 12
scroll_to "Resistance"
tap "Resistance" && adb shell input text 470
scroll_to "25.5319 mA" --contains
expect "25.5319 mA" --contains && shot 17-ohm
to_menu
open_app "ieee" "IEEE 754"
scroll_to "3DCCCCCD" --contains
expect "3DCCCCCD" --contains && shot 18-ieee754
to_menu

# Screens that draw and move: a loop's response, the planets, the periodic table and dice.
open_app "pid" "PID tuning"
scroll_to "Overshoot" --contains
expect "Overshoot" --contains && shot 19-pid
to_menu
open_app "planets" "Planets"
sleep 2; shot 20-planets
to_menu
open_app "periodic" "Periodic table"
sleep 2; shot 21-periodic-table
to_menu
open_app "dice" "Dice & random"
scroll_to "Roll" --contains
tap "Roll" --contains
sleep 2; shot 22-dice
to_menu

# Closed and opened again, the app still has its look and its history.
app_log
adb shell am force-stop "$PKG"
adb shell am start -W -n "$ACTIVITY" >/dev/null
expect "Classy Calc" && shot 23-menu-after-restart
tap "Run-Matrix"
expect "1+2 = 3" && shot 24-run-after-restart

# Evidence: crashes, hangs and whether the app is still running.
adb logcat -b crash -d >"$OUT/crash.txt"
if app_log; then log "app still running (pid $PID)"; else fail "app is not running at the end"; fi
if grep -q "$PKG" "$OUT/crash.txt"; then fail "crash in the crash buffer"; fi
if grep -q "ANR in $PKG" "$OUT/logcat.txt"; then fail "the app stopped responding"; fi
log "$FAILS failure(s)"
[ "$FAILS" -eq 0 ]
