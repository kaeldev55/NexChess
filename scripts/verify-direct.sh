#!/usr/bin/env bash
# Checks that a non-zipped artifact is byte-identical to the APK that was built.
# usage: verify-direct.sh <artifact-name> <expected-apk-sha256> <expected-apk-size>
set -uo pipefail
name="$1"; want_sha="$2"; want_size="$3"
meta=$(gh api "repos/$GITHUB_REPOSITORY/actions/runs/$GITHUB_RUN_ID/artifacts" \
  --jq ".artifacts[] | select(.name==\"$name\") | \"\(.id) \(.size_in_bytes) \(.digest)\"")
read -r id api_size api_digest <<< "$meta"
echo "id=${id:-none} size=${api_size:-} digest=${api_digest:-}"
[ -n "${id:-}" ] || { echo "::error::artifact $name not found"; exit 1; }
fail=0
[ "$api_size" = "$want_size" ] || { echo "::error::artifact size $api_size != APK size $want_size"; fail=1; }
[ "$api_digest" = "sha256:$want_sha" ] || { echo "::error::artifact digest $api_digest != APK sha256"; fail=1; }
gh api "repos/$GITHUB_REPOSITORY/actions/artifacts/$id/zip" > direct.bin || { echo "::error::download failed"; fail=1; }
echo "downloaded: $(stat -c %s direct.bin) bytes, $(sha256sum direct.bin | cut -d' ' -f1)"
echo "type: $(file -b direct.bin | cut -c1-80)"
[ "$(sha256sum direct.bin | cut -d' ' -f1)" = "$want_sha" ] || { echo "::error::downloaded bytes differ from the built APK"; fail=1; }
unzip -tq direct.bin || fail=1   # an APK is itself a zip
echo "### Direct APK artifact: $([ $fail = 0 ] && echo PASS || echo FAIL)" >> "${GITHUB_STEP_SUMMARY:-/dev/null}"
exit $fail
