# shellcheck shell=bash disable=SC2034 # its settings are read by deploy.sh, which sources it
# Tock as tock.war in the shared Tomcat: how the Pi runs it when /opt/gameroom/runtime says jvm.
# Tomcat itself is provisioned by the GameRoom project (setup-tomcat.sh); this only drops the WAR in.
# Sourced by deploy.sh, which sets SSH, SCP and TARGET.

# The Tomcat that setup-tomcat.sh installs: its unit name is also the name of its folders. Keep it
# in step with GameRoom: an old version's folders stay behind after an upgrade, so dropping the WAR
# there succeeds, but nothing serves it.
TOMCAT=tomcat11
TOMCAT_UNIT=$TOMCAT.service
WEBAPPS=/var/lib/$TOMCAT/webapps
# tock.war is served at /tock, the prefix the Angular app is built for.
TOMCAT_URL=http://127.0.0.1:8090
# Tomcat's unit only lets the JVM write under /var/log/$TOMCAT, and a file of its own keeps Tock's
# log apart from the other apps sharing Tomcat's console.
TOMCAT_LOG_FILE=/var/log/$TOMCAT/tock.log

tomcat_is_running() {
  $SSH "systemctl is-active --quiet $TOMCAT && test -d $WEBAPPS"
}

install_in_tomcat() {
  echo "📦 Uploading the WAR..."
  $SCP backend/target/tock-exec.war "$TARGET:/home/ubuntu/tock.war"

  echo "🚀 Deploying to Tomcat..."
  # One-time migration: the game used to be keezen.war, at /keezen. Undeploy it first: two copies of
  # the game don't fit in Tomcat's heap next to the other games. Its route is replaced by deploy.sh.
  $SSH "sudo rm -f $WEBAPPS/keezen.war"
  # Copy under a name Tomcat ignores, then rename: a same-filesystem mv is atomic, so Tomcat never
  # picks up a half-written WAR. Its autodeployer notices the new file and redeploys the app.
  $SSH "sudo install -o tomcat -g tomcat -m 644 /home/ubuntu/tock.war $WEBAPPS/.tock.war.tmp \
    && sudo mv $WEBAPPS/.tock.war.tmp $WEBAPPS/tock.war && rm /home/ubuntu/tock.war"

  # The exploded dir is recreated on redeploy, so 'newer than the WAR' rules out the old version
  # still answering; then wait until Spring has started and serves the API.
  $SSH "for i in \$(seq 1 90); do
    if [ $WEBAPPS/tock -nt $WEBAPPS/tock.war ] && curl -sf -o /dev/null $TOMCAT_URL/tock/game-options; then exit 0; fi
    sleep 2
  done
  echo '❌ Tock did not come up in Tomcat. See $TOMCAT_LOG_FILE and journalctl -u $TOMCAT.'
  exit 1"
}

# Undeploys the game from Tomcat, when it now runs as a native image. Tomcat removes the exploded
# folder itself once the WAR is gone; with no Tomcat on the Pi there is nothing to remove.
remove_from_tomcat() {
  $SSH "sudo rm -f $WEBAPPS/tock.war $WEBAPPS/keezen.war"
}
