#!/usr/bin/env bash
# Downloads the native sub-projects pinned in submodules.txt (same commits as upstream MojoLauncher).
set -euo pipefail
cd "$(dirname "$0")"
while read -r dir url sha; do
  [ -z "${dir:-}" ] && continue
  rm -rf "$dir"
  git init -q "$dir"
  git -C "$dir" remote add origin "$url"
  git -C "$dir" fetch -q --depth 1 origin "$sha"
  git -C "$dir" checkout -q FETCH_HEAD
  rm -rf "$dir/.git"
done < submodules.txt
# native code expects these inside app_mojo/src/main/jni
for d in mojoexec sdl glfw; do
  ln -sfn "../../../../$d" "app_mojo/src/main/jni/$d"
done
