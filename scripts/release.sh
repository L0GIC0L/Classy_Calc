#!/usr/bin/env bash
# Signs the release APK, checks it, and writes the text of the release. For .github/workflows/release.yml.
#   release.sh version                          the version in the build file
#   release.sh sign <unsigned apk> <out> <key>  leaves the signed APK and notes.md in <out>
set -euo pipefail
cd "$(dirname "$0")/.."
# SHA-256 fingerprint of the release key's certificate. Android only installs an update whose certificate is the same,
# so this never changes after the first release. It is no secret.
CERT=
die() { echo "::error::$*" >&2; exit 1; }
field() { sed -nE "s/^ *$1 = \"?([^\"]+)\"?$/\1/p" app/build.gradle.kts; }

VERSION=$(field versionName)
CODE=$(field versionCode)
[[ $VERSION =~ ^[0-9]+(\.[0-9]+)+$ && $CODE =~ ^[0-9]+$ ]] || die "no version can be read from app/build.gradle.kts"
NEWS=fastlane/metadata/android/en-US/changelogs/$CODE.txt
[ -s "$NEWS" ] || die "$NEWS is missing: it says what is new"

case ${1:-} in
  version) echo "$VERSION" ;;
  sign)
    IN=$2 OUT=$3 KEY=$4
    [ -n "$CERT" ] || die "CERT in scripts/release.sh is empty: it takes the fingerprint of the release key"
    TOOLS=$(find "$ANDROID_HOME/build-tools" -mindepth 1 -maxdepth 1 | sort -V | tail -n 1)
    APK=$OUT/classy-calc-$VERSION.apk
    mkdir -p "$OUT"
    # The password is the one of every debug key. What must stay secret is the file.
    "$TOOLS/apksigner" sign --ks "$KEY" --ks-pass pass:android --out "$APK" "$IN" ||
      die "signing failed: is the secret RELEASE_KEY the whole text of the key, and its password android?"
    rm -f "$APK.idsig"
    found=$("$TOOLS/apksigner" verify --print-certs "$APK" | sed -nE 's/.*certificate SHA-256 digest: ([0-9a-f]{64})$/\1/p' | sort -u)
    # keytool prints fingerprints in capitals with colons, apksigner without.
    [ "$found" = "$(tr -d : <<<"$CERT" | tr A-F a-f)" ] || die "the APK is signed with another key than CERT names, so it could not be installed over older versions"
    badge=$("$TOOLS/aapt2" dump badging "$APK" | sed -n 1p)
    [[ $badge == *"versionCode='$CODE' versionName='$VERSION'"* ]] || die "the APK is not version $VERSION: $badge"
    cat "$NEWS" - >"$OUT/notes.md" <<END

**To install** (Android 8.0 or later): download \`classy-calc-$VERSION.apk\` below, open it, and allow the browser to install apps if Android asks. It installs over older versions and keeps history and settings.

The 1.0.0 download and the test builds are the exception. 1.0.0 was a separate app and stays next to this one until you uninstall it. A test build has another signature and must be uninstalled first.
END
    echo "the APK of $VERSION ($CODE) is signed"
    ;;
  *) die "release.sh version | sign <unsigned apk> <out> <key>" ;;
esac
