#!/usr/bin/env bash
# Builds mcvplus-portalfix-<version>.jar with a plain JDK (25 or newer).
# No Gradle/Loom: Minecraft 26.x ships unobfuscated and the mixin only targets
# Immersive Portals' own classes, so no remapping or refmap is needed.
#
# Compile-time references (not shipped), downloaded into ./libs if missing:
#   client.jar  Minecraft 26.3 client, from Mojang (SHA-1 checked)
#   mixin.jar   net.fabricmc:sponge-mixin:0.17.4+mixin.0.8.7 (Fabric's Maven)
set -euo pipefail
cd "$(dirname "$0")"
VERSION=$(jq -r .version resources/fabric.mod.json)
CLIENT_SHA1=e877b6a07acd633fb3bb475002175cec036e7b87
mkdir -p libs
if [ ! -f libs/client.jar ]; then
  curl -sfL -o libs/client.jar "https://piston-data.mojang.com/v1/objects/$CLIENT_SHA1/client.jar"
fi
echo "$CLIENT_SHA1  libs/client.jar" | shasum -c -
if [ ! -f libs/mixin.jar ]; then
  curl -sfL -o libs/mixin.jar "https://maven.fabricmc.net/net/fabricmc/sponge-mixin/0.17.4+mixin.0.8.7/sponge-mixin-0.17.4+mixin.0.8.7.jar"
fi
rm -rf out && mkdir out
javac --release 25 -nowarn -cp libs/client.jar:libs/mixin.jar -d out $(find src -name '*.java')
cp resources/* out/
OUT="mcvplus-portalfix-$VERSION.jar"
rm -f "$OUT"
(cd out && jar --create --file "../$OUT" --date=2026-11-30T00:00:00Z .)
rm -rf out
shasum -a 256 "$OUT"
