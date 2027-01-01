#!/usr/bin/env bash
# Builds the Minecraft 1.21.8 variant of DarkCare: takes the 1.21.11 sources and lays mc1218/overrides/ on top.
set -euo pipefail
cd "$(dirname "$0")"
rm -rf work
mkdir -p work
cp -r ../src work/src
cp ../LICENSE work/
cp -r ../gradle work/gradle
cp ../gradlew ../gradlew.bat work/
cp ../settings.gradle work/
cp gradle.properties build.gradle work/
python3 transform.py work
# overrides: replace files
if [ -d overrides ]; then cp -r overrides/. work/src/main/; fi
# removals: one path per line relative to src/main
if [ -f removed.txt ]; then
  while read -r f; do [ -z "$f" ] && continue; rm -f "work/src/main/$f"; done < removed.txt
fi
VER=$(grep '^mod_version=' ../gradle.properties | cut -d= -f2)
sed -i "s/^mod_version=.*/mod_version=$VER/" work/gradle.properties
