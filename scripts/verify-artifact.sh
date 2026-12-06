#!/usr/bin/env bash
# Downloads the artifact ZIP exactly as a user would and validates the archive and the APK in it.
# usage: verify-artifact.sh <artifact-name> <expected-apk-sha256> <expected-apk-size>
set -uo pipefail
name="$1"; want_sha="$2"; want_size="$3"
fail=0
bad() { echo "::error::$*"; fail=1; }
work="$(mktemp -d)"; cd "$work"

echo "== artifact metadata"
meta=$(gh api "repos/$GITHUB_REPOSITORY/actions/runs/$GITHUB_RUN_ID/artifacts" \
  --jq ".artifacts[] | select(.name==\"$name\") | \"\(.id) \(.size_in_bytes) \(.digest)\"")
read -r id api_size api_digest <<< "$meta"
echo "id=$id size=$api_size digest=$api_digest"
[ -n "${id:-}" ] || { bad "artifact $name not found"; exit 1; }

echo "== download the real zip"
gh api "repos/$GITHUB_REPOSITORY/actions/artifacts/$id/zip" > artifact.zip || bad "download failed"
got_size=$(stat -c %s artifact.zip); got_sha=$(sha256sum artifact.zip | cut -d' ' -f1)
echo "downloaded size=$got_size sha256=$got_sha"
[ "$got_size" = "$api_size" ] || bad "downloaded size $got_size != API size $api_size"
[ "sha256:$got_sha" = "$api_digest" ] || bad "downloaded sha256 differs from the digest GitHub recorded"

echo "== zip structure"
head -c 4 artifact.zip | xxd | head -1
tail -c 22 artifact.zip | xxd | head -2
unzip -t artifact.zip || bad "unzip -t failed"
zipinfo -v artifact.zip | grep -E "^Central directory|file system or operating|version of encoding|compression method|compressed size|uncompressed size|extended local header|Zip64|general purpose bit flag|Archive:" | head -30
python3 -I - <<'PY' || bad "python zipfile check failed"
import zipfile
z = zipfile.ZipFile("artifact.zip")
assert z.testzip() is None, "CRC error"
for i in z.infolist():
    print(i.filename, "size", i.file_size, "compressed", i.compress_size, "method", i.compress_type, "zip64?", i.file_size > 0xFFFFFFFF)
PY
sudo apt-get install -y -qq p7zip-full >/dev/null 2>&1 && { 7z t artifact.zip | tail -5 || bad "7z test failed"; }

echo "== extract and compare with the APK that was built"
mkdir out && unzip -q artifact.zip -d out || bad "extract failed"
apk=$(ls out/*.apk 2>/dev/null | head -1)
[ -n "$apk" ] || { bad "no APK in the artifact"; exit 1; }
ext_size=$(stat -c %s "$apk"); ext_sha=$(sha256sum "$apk" | cut -d' ' -f1)
echo "extracted $apk size=$ext_size sha256=$ext_sha"
[ "$ext_size" = "$want_size" ] || bad "APK size $ext_size != built size $want_size"
[ "$ext_sha" = "$want_sha" ] || bad "APK sha256 differs from the built APK"

echo "== APK validation"
bt=$(ls -d "$ANDROID_HOME"/build-tools/* | sort -V | tail -1)
unzip -t "$apk" | tail -1 || bad "APK is not a valid zip"
"$bt/apksigner" verify --verbose --print-certs "$apk" | head -12 || bad "apksigner verify failed"
"$bt/aapt2" dump badging "$apk" | grep -E "^package:|sdkVersion|targetSdkVersion|uses-permission|native-code" || bad "aapt2 failed"
"$bt/zipalign" -c 4 "$apk" && echo "zipalign ok" || bad "zipalign check failed"

{
  echo "### Artifact verification: $name"
  echo "- zip: $got_size bytes, sha256 \`$got_sha\` (GitHub digest matches: $([ "sha256:$got_sha" = "$api_digest" ] && echo yes || echo NO))"
  echo "- apk: $ext_size bytes, sha256 \`$ext_sha\`"
  echo "- result: $([ $fail = 0 ] && echo PASS || echo FAIL)"
} >> "${GITHUB_STEP_SUMMARY:-/dev/null}"
exit $fail
