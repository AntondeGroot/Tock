# shellcheck shell=bash disable=SC2034 # its settings are read by deploy.sh, which sources it
# Tock as a native image: a program of its own on the Pi, run by systemd as tock.service, without
# Java or Tomcat. How the Pi runs it when /opt/gameroom/runtime says native, which fits the games on
# a Pi with 1 GB of RAM. The image is built on this computer (ops/native-build/build.sh).
# Sourced by deploy.sh, which sets SSH, SCP and TARGET.

# 4200 is free on the Pi: the standalone Keezen used it before the shared Tomcat.
NATIVE_PORT=4200
NATIVE_URL=http://127.0.0.1:$NATIVE_PORT
NATIVE_UNIT=tock.service
NATIVE_UNIT_FILE=/etc/systemd/system/$NATIVE_UNIT
NATIVE_PROGRAM=/opt/tock/tock-native
# Measured: about 100 MB of the program's own memory after 500 games with this cap; at rest the
# heap barely matters.
NATIVE_HEAP=128m

install_native() {
  echo "📦 Uploading the native image..."
  $SCP backend/target/tock-native "$TARGET:/home/ubuntu/tock-native"

  echo "🚀 Starting Tock as $NATIVE_UNIT..."
  sed -e "s|@HEAP@|$NATIVE_HEAP|" -e "s|@PORT@|$NATIVE_PORT|" ops/runtime/tock.service \
    | $SSH "sudo tee $NATIVE_UNIT_FILE > /dev/null"
  # Installed under another name and then renamed: the running program keeps its old file until it
  # stops, so the restart swaps one for the other.
  $SSH "
set -e
sudo install -m 755 /home/ubuntu/tock-native $NATIVE_PROGRAM.new
sudo mv $NATIVE_PROGRAM.new $NATIVE_PROGRAM
rm /home/ubuntu/tock-native
sudo systemctl daemon-reload
sudo systemctl enable --quiet $NATIVE_UNIT
sudo systemctl restart $NATIVE_UNIT"

  # Waits for the game options to come back with their fields: a native image that misses
  # reflection hints for a type still answers, but with empty objects ({}).
  $SSH "for i in \$(seq 1 30); do
    curl -sf $NATIVE_URL/tock/game-options | grep -q '\"key\"' && exit 0
    sleep 1
  done
  echo '❌ Tock did not come up as $NATIVE_UNIT, or its game options came back empty. See journalctl -u $NATIVE_UNIT.'
  exit 1"
}

# Stops and removes the native image, when the game now runs in Tomcat again.
remove_native() {
  $SSH "
set -e
if [ -f $NATIVE_UNIT_FILE ]; then
  sudo systemctl disable --now --quiet $NATIVE_UNIT
  sudo rm $NATIVE_UNIT_FILE
  sudo systemctl daemon-reload
fi
sudo rm -f $NATIVE_PROGRAM"
}
