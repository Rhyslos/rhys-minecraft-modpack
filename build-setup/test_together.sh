#!/bin/bash
# Two players on a real server, with the finished .jar files. Run after the mods are built, from build-setup.
# Everything happens on this one computer, and nothing is open to the outside.
set -e
here=$(pwd)
neo=$(grep '^neo_version=' gradle.properties | cut -d= -f2)
server=/tmp/server
rm -rf $server && mkdir -p $server/mods && cd $server
curl -sSfL -o installer.jar "https://maven.neoforged.net/releases/net/neoforged/neoforge/$neo/neoforge-$neo-installer.jar"
java -jar installer.jar --installServer > installer.log 2>&1
cp "$here"/../*/build/libs/*.jar mods/
ls mods
echo eula=true > eula.txt
printf 'online-mode=false\nserver-ip=127.0.0.1\nlevel-type=minecraft\\:flat\ngenerate-structures=false\nspawn-protection=0\nspawn-monsters=false\ndifficulty=normal\nview-distance=6\nenforce-secure-profile=false\n' > server.properties
echo -Xmx2G > user_jvm_args.txt

# The scene has time for half as many hits.
mkdir -p config && echo 'hitsMultiplier = 0.5' > config/rhys_blacksmithing-server.toml

# A song for everyone to download. It's a beep.
python3 "$here/test_music.py" make $server
song=$(sha1sum "config/rhys_music/songs/Beep Plains.ogg" | cut -d' ' -f1)
echo "[{\"name\":\"Beep Plains\",\"id\":\"$song\",\"places\":[\"plains\"]}]" > config/rhys_music/places.json

mkfifo in
(sleep 100000 > in) &
holder=$!
start() { [ -f server.log ] && cat server.log >> before.log; bash run.sh nogui < in > server.log 2>&1 & }
start
wait_for() { for i in $(seq 1 $2); do grep -qE "$1" server.log && return 0; sleep 1; done; echo "Waited too long for: $1"; tail -n 60 server.log; return 1; }
tell() { echo "$1" > in; }
wait_for 'Done \(' 240
tell 'gamerule doDaylightCycle false'; tell 'time set 12000'; tell 'gamerule doWeatherCycle false'

cd "$here"
./gradlew :rhys-villagers-mod:createLaunchScripts --console=plain -q
display=90
for name in Ola Kari; do
  # Two screens made at the same moment can end up with the same number.
  display=$((display + 1))
  run=../rhys-villagers-mod/run/player$name
  mkdir -p $run
  printf 'onboardAccessibility:false\npauseOnLostFocus:false\nguiScale:2\ntutorialStep:none\nrenderDistance:4\nmaxFps:20\nsoundCategory_master:0.0\nskipMultiplayerWarning:true\njoinedFirstServer:true\n' > $run/options.txt
  script=$(ls ../rhys-villagers-mod/build/moddev/*layer$name*.sh)
  # Each unpacks the game's libraries in its own folder. In the same one, a game can start while the other is halfway done.
  mkdir -p /tmp/files$name
  (cd $run && JAVA_TOOL_OPTIONS=-Djava.io.tmpdir=/tmp/files$name timeout 900 xvfb-run -n $display -s "-screen 0 1280x720x24" bash "$here/$script" > "/tmp/player$name.log" 2>&1) &
done
cd $server
wait_for 'Ola joined the game' 300 || { tail -n 60 /tmp/playerOla.log; exit 1; }
wait_for 'Kari joined the game' 300 || { tail -n 60 /tmp/playerKari.log; exit 1; }
sleep 15
tell 'gamerule sendCommandFeedback false'; tell 'gamerule announceAdvancements false'
tell 'setblock 0 -60 2 anvil[facing=east]'
tell 'tp Ola 0.5 -60 1.5 0 32'
tell 'tp Kari 3.2 -60 0.2 62 14'
tell 'item replace entity Ola hotbar.0 with rhys_blacksmithing:smithing_hammer'
tell 'item replace entity Ola weapon.offhand with rhys_blacksmithing:tongs'
tell 'item replace entity Ola hotbar.4 with rhys_blacksmithing:steel_ingot[rhys_blacksmithing:hot=100000L] 8'
tell 'item replace entity Ola hotbar.5 with stick 8'
tell 'item replace entity Ola hotbar.1 with rhys_atlas:atlas'
tell 'item replace entity Kari hotbar.1 with rhys_atlas:atlas'
tell 'item replace entity Kari hotbar.2 with rhys_survival:backpack'
tell 'summon rhys_villagers:villager 6 -60 6'
# On a real server you have to learn to make things first. The rest of this test isn't about that.
tell 'execute as @a run skills all'
sleep 2
tell 'gamerule doDaylightCycle true'; tell 'time set 1000'

# The clocks of the players run by the server's, so this only has to wait.
wait_for 'Kari left the game' 400
tell 'execute if items entity Ola container.* rhys_blacksmithing:steel_sword run say FOUND a sword'
wait_for 'Ola left the game' 200
sleep 2
stop() { tell 'stop'; for i in $(seq 1 90); do grep -q 'All dimensions are saved' server.log && break; sleep 1; done; sleep 5; }
tell 'setblock 8 -60 8 rhys_survival:food_drying_rack'
tell 'setblock 9 -60 8 rhys_farming:brewing_barrel'
stop

# Everything should still be there after a restart.
start
sleep 5
wait_for 'Done \(' 240
tell 'forceload add 0 0 30 30'
sleep 10
tell 'execute if entity @e[type=rhys_villagers:villager] run say KEPT the villager'
tell 'execute if block 9 -60 8 rhys_farming:brewing_barrel run say KEPT the barrel'
sleep 2
kept=$(grep -c 'KEPT' server.log || true)
stop

# A normal world with a village in it, to see how heavy the mods are.
sed -i 's/^level-type.*/level-type=minecraft\\:normal/; s/^generate-structures.*/generate-structures=true/; s/^level-name.*//; s/^level-seed.*//' server.properties
printf 'level-name=natural\nlevel-seed=12345\n' >> server.properties
start
sleep 5
wait_for 'Done \(' 300
tell 'locate structure #minecraft:village'
wait_for 'nearest .*village.* is at|Could not find' 60 || true
spot=$(grep -oE 'is at \[-?[0-9]+, [^]]+\]' server.log | grep -oE -- '-?[0-9]+' | tr '\n' ' ')
set -- $spot
x=$1; z=$2
began=$(date +%s)
[ -n "$z" ] && tell "forceload add $((x - 100)) $((z - 100)) $((x + 100)) $((z + 100))"
wait_for 'Marked|marked' 180 || true
took=$(($(date +%s) - began))
sleep 60
tell 'tick query'
tell "execute positioned $x 70 $z if entity @e[type=rhys_villagers:villager,distance=..150] run say LIVES in the village"
sleep 3
echo "=== A normal world, with a village at $x, $z"
echo "Making the land around it took $took seconds"
grep -E 'Average time per tick|Percentiles|LIVES' server.log | sed -E 's/^\[[^]]*\] \[[^]]*\] \[[^]]*\]: //' || true
stop
kill $holder 2>/dev/null || true

echo "=== What the players did"
grep -h 'TOGETHER' /tmp/player*.log | sed 's/.*TOGETHER/TOGETHER/' || true
failed=0
[ "$kept" -ge 2 ] || { echo "FAILED: something was gone after the restart ($kept)"; failed=1; }
grep -q 'LIVES' server.log || { echo 'FAILED: nobody lives in the village'; failed=1; }
cat before.log >> server.log
grep -q 'FOUND a sword' server.log || { echo "FAILED: Ola never got a sword"; failed=1; }
grep -h 'FAILED' /tmp/player*.log && failed=1
for name in Ola Kari; do
  if ls "$here"/../rhys-villagers-mod/run/player$name/rhys_music_downloads/$song.ogg > /dev/null 2>&1; then echo "$name got the song"; else echo "FAILED: $name didn't get the song"; failed=1; fi
done
echo "=== Errors on the server and in the games"
grep -hE '/(ERROR|FATAL)\]|Exception|^\s+at com\.rhyslos' server.log /tmp/playerOla.log /tmp/playerKari.log | grep -vE 'OpenAL|flite|Narrator|server\.properties|LinkageError|Realms|yggdrasil|SignatureValidator|profile|authlib|Failed to retrieve|Speakers' | sort | uniq -c | sort -rn | head -n 40
grep -hE '^\s+at com\.rhyslos|Crash report' server.log /tmp/player*.log && failed=1
exit $failed
