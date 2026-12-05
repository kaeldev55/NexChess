#!/usr/bin/env bash
# Builds the pinned Stockfish for Android with the official Makefile.
#
#   build-stockfish.sh <ndk-dir> <jniLibs-out> <assets-out>
#
# The engine is a normal executable, named lib*.so so Android installs it into
# the app's native library directory, the one place it may be executed from.
# The neural network is not embedded; one copy goes into the assets for all ABIs.
set -euo pipefail

ndk=$1
jni_out=$2
assets_out=$3

root=$(cd "$(dirname "$0")/.." && pwd)
source_dir="$root/third_party/Stockfish"
if [[ ! -f "$source_dir/src/Makefile" ]]; then
  echo "Stockfish sources are missing. Run: git submodule update --init" >&2
  exit 1
fi

case "$(uname -s)" in
  Linux) host=linux-x86_64 ;;
  Darwin) host=darwin-x86_64 ;;
  *) echo "Build on Linux, macOS or WSL" >&2; exit 1 ;;
esac
export PATH="$ndk/toolchains/llvm/prebuilt/$host/bin:$PATH"

work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
jobs=$(getconf _NPROCESSORS_ONLN)

# <Android ABI> <Stockfish ARCH> <output file>
build() {
  local abi=$1 arch=$2 output=$3
  rm -rf "$work/sf"
  cp -R "$source_dir" "$work/sf"
  # Reuse a network fetched by an earlier ABI; the Makefile verifies it.
  cp "$work"/*.nnue "$work/sf/src/" 2>/dev/null || true
  make -C "$work/sf/src" -j"$jobs" build ARCH="$arch" COMP=ndk \
    EXTRACXXFLAGS=-DNNUE_EMBEDDING_OFF \
    EXTRALDFLAGS=-Wl,-z,max-page-size=16384
  cp "$work"/sf/src/nn-*.nnue "$work/"
  mkdir -p "$jni_out/$abi"
  cp "$work/sf/src/stockfish" "$jni_out/$abi/$output"
}

build arm64-v8a armv8 libstockfish.so
build arm64-v8a armv8-dotprod libstockfish-dotprod.so
build armeabi-v7a armv7-neon libstockfish.so
build x86_64 x86-64-sse41-popcnt libstockfish.so

mkdir -p "$assets_out/stockfish" "$assets_out/licenses"
rm -f "$assets_out"/stockfish/*.nnue
cp "$work"/nn-*.nnue "$assets_out/stockfish/"
cp "$source_dir/AUTHORS" "$assets_out/licenses/Stockfish-AUTHORS.txt"
