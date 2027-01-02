#!/usr/bin/env bash
# Menyalakan server asli (bukan dari Gradle) dengan jar gabungan.
# server.sh loader versi-minecraft versi-loader-atau-fabric-api jar
set -euo pipefail
loader=$1 mc=$2 version=$3 jar=$(realpath "$4")
mkdir -p server/mods && cd server
echo eula=true > eula.txt
printf 'level-type=minecraft\\:flat\nonline-mode=false\n' > server.properties
cp "$jar" mods/
get() { curl -fsSL --retry 3 -o "$1" "$2"; }
case $loader in
  fabric)
    installer=$(curl -fsSL --retry 3 https://meta.fabricmc.net/v2/versions/installer | jq -r '[.[] | select(.stable)][0].version')
    get server.jar "https://meta.fabricmc.net/v2/versions/loader/$mc/0.20.1/$installer/server/jar"
    get mods/fabric-api.jar "https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/$version/fabric-api-$version.jar"
    start=(java -jar server.jar nogui) ;;
  neoforge)
    get installer.jar "https://maven.neoforged.net/releases/net/neoforged/neoforge/$version/neoforge-$version-installer.jar"
    java -jar installer.jar --installServer > install.log
    start=(bash run.sh nogui) ;;
  forge)
    get installer.jar "https://maven.minecraftforge.net/net/minecraftforge/forge/$mc-$version/forge-$mc-$version-installer.jar"
    java -jar installer.jar --installServer > install.log
    start=(bash run.sh nogui) ;;
esac
"${start[@]}" > ../server.log 2>&1 &
pid=$!
for _ in $(seq 150); do
  grep -q 'Done (' ../server.log && break
  kill -0 $pid 2>/dev/null || break
  sleep 2
done
pkill -P $pid || true
kill $pid 2>/dev/null || true
cd ..
grep -E -i 'vocalmouth|exception|error|Done \(' server.log | head -40 || true
tail -15 server.log
grep -q 'Done (' server.log
grep -q 'VocalMouth aktif' server.log
! grep -E 'NoClassDefFoundError|NoSuchMethodError|NoSuchFieldError|invalid dist|Mod loading has failed|Failed to create mod instance|Could not execute entrypoint' server.log
