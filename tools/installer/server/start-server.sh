#!/usr/bin/env bash
# Starts the Vailor server on Linux. Gets Fabric's server file the first time, from Fabric's own site.
cd "$(dirname "$0")" || exit 1
url="${VAILOR_URL:-https://meta.fabricmc.net/v2/versions/loader/{minecraft}/{loader}/{fabric_installer}/server/jar}"
jar="fabric-server-{minecraft}-{loader}.jar"
echo "Vailor Server, {version}"
ls mods/vailor-core-*.jar >/dev/null 2>&1 || { echo "The mods are not here. Unpack the whole zip file first."; exit 1; }
have=$(java -version 2>&1 | sed -n 's/.*version "\([0-9]*\).*/\1/p' | head -1)
if [ "${have:-0}" -lt 25 ]; then
  echo "This computer needs Java 25 first: https://adoptium.net/temurin/releases/?version=25"; exit 1
fi
if [ ! -f "$jar" ]; then
  echo "Getting the server file from Fabric (fabricmc.net)..."
  if ! curl -fsSL -o "$jar.part" "$url" || [ "$(head -c 2 "$jar.part")" != "PK" ]; then
    rm -f "$jar.part"; echo "That did not work. Check the internet connection and start this again."; exit 1
  fi
  mv "$jar.part" "$jar"
fi
if ! grep -qiE '^[[:space:]]*eula[[:space:]]*=[[:space:]]*true' eula.txt 2>/dev/null; then
  echo "Minecraft's rules (the EULA) are at https://aka.ms/MinecraftEULA"
  read -r -p "Read them. Do you accept them? Type yes to accept: " answer
  [ "$answer" = "yes" ] || { echo "Not accepted, so the server does not start."; exit 1; }
  echo "eula=true" > eula.txt
fi
total=$(awk '/MemTotal/ {print int($2/1048576+0.5)}' /proc/meminfo)
memory=3; [ "$total" -ge 8 ] && memory=4; [ "$total" -ge 15 ] && memory=6
echo "Starting with $memory GB of memory. It is ready when a line says Done. Type stop and press Enter to stop it."
exec java -Xms2G "-Xmx${memory}G" -jar "$jar" nogui
