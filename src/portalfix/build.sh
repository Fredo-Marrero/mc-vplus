#!/usr/bin/env bash
# Builds mcvplus-portalfix-<version>.jar with a plain JDK (25 or newer).
# No Gradle/Loom: Minecraft 26.x ships unobfuscated and the mixins only target
# Immersive Portals' own classes, so no remapping or refmap is needed.
#
# Compile-time references (not shipped), downloaded into ./libs if missing,
# each checked against a known hash:
#   client.jar  Minecraft 26.3 client (Mojang)
#   mixin.jar   net.fabricmc:sponge-mixin:0.17.4+mixin.0.8.7 (Fabric's Maven)
#   joml.jar    org.joml:joml:1.10.9 (the version Minecraft 26.3 uses)
#   ip.jar      Immersive Portals Reborn fork 7.0.18 (CurseForge file 9542296)
set -euo pipefail
cd "$(dirname "$0")"
VERSION=$(jq -r .version resources/fabric.mod.json)
mkdir -p libs
fetch() { # name sha1 url
  [ -f "libs/$1" ] || curl -sfL -o "libs/$1" "$3"
  echo "$2  libs/$1" | shasum -a 1 -c -
}
fetch client.jar e877b6a07acd633fb3bb475002175cec036e7b87 \
  "https://piston-data.mojang.com/v1/objects/e877b6a07acd633fb3bb475002175cec036e7b87/client.jar"
fetch mixin.jar "$(curl -sfL 'https://maven.fabricmc.net/net/fabricmc/sponge-mixin/0.17.4+mixin.0.8.7/sponge-mixin-0.17.4+mixin.0.8.7.jar.sha1')" \
  "https://maven.fabricmc.net/net/fabricmc/sponge-mixin/0.17.4+mixin.0.8.7/sponge-mixin-0.17.4+mixin.0.8.7.jar"
fetch joml.jar 438e036486bad66b189bff385dd07dea4f74a146 \
  "https://libraries.minecraft.net/org/joml/joml/1.10.9/joml-1.10.9.jar"
fetch ip.jar 475db92ce9ff337fab2e991f0f2be14cc2de1e2f \
  "https://edge.forgecdn.net/files/9542/296/immersive-portals-reborn-fabric-7.0.18.jar"
rm -rf out && mkdir out
javac --release 25 -nowarn -cp libs/client.jar:libs/mixin.jar:libs/joml.jar:libs/ip.jar \
  -d out $(find src -name '*.java')
cp resources/* out/
OUT="mcvplus-portalfix-$VERSION.jar"
rm -f "$OUT"
(cd out && jar --create --file "../$OUT" --date=2026-11-30T00:00:00Z .)
rm -rf out
shasum -a 256 "$OUT"
