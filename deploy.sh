#!/bin/bash
set -e

if [ -n "$1" ]; then
  TARGET="$1"
elif ssh -o ConnectTimeout=3 -o BatchMode=yes -o StrictHostKeyChecking=accept-new -o ConnectionAttempts=1 my-pi true 2>/dev/null; then
  TARGET=my-pi
else
  echo "⚠️  my-pi unreachable, falling back to my-pi-ext (Cloudflare Tunnel)..."
  TARGET=my-pi-ext
fi
SSH="ssh -i ~/.ssh/pi_deploy_key $TARGET"
SCP="scp -i ~/.ssh/pi_deploy_key"

# Fail now rather than after the full build and test run: once the Pi is unreachable, every later
# remote check fails too, and the Tomcat check would wrongly report Tomcat as missing.
echo "🔌 Checking SSH to $TARGET..."
if ! ssh -i ~/.ssh/pi_deploy_key -o ConnectTimeout=10 -o BatchMode=yes "$TARGET" true; then
  echo "❌ Cannot reach $TARGET over SSH. Is the Pi on, is cloudflared running for my-pi-ext? Or is your internet off?"
  exit 1
fi

echo "🔨 Building and running all backend tests..."
mvn clean verify

echo "🧬 Running mutation tests..."
mvn -pl backend pitest:mutationCoverage

# The Angular app is now what we deploy (see env-angular). ng build hashes asset
# filenames, so the old GWT ?v= cache-stamping is no longer needed. Served under /keezen:
# base-href=/keezen/ makes the browser request /keezen/* (bundles + the API/SSE/asset URLs
# the app builds from <base href> via basePath()). On the Pi the app is keezen.war in the
# shared Tomcat, whose context path /keezen is that same prefix; nginx forwards it unchanged.
echo "🅰️  Testing + building the Angular app..."
# Angular unit/component tests (vitest) run headless; a failure aborts the deploy (set -e).
# Then build. (Java/GWT tests already ran above via `mvn clean verify`.)
( cd frontend && npm ci && CI=1 npx ng test --watch=false && npm run build -- --base-href=/keezen/ )

echo "📦 Packaging the server to serve the Angular app (env-angular; no GWT unpack)..."
mvn -pl backend -am -Penv-angular -DskipTests clean package

# Angular E2E (Playwright) gate. Playwright serves the UI itself (ng serve on :4300) but
# needs a backend with the API + /test seeding hooks on :4200 — so run the WAR we just
# built there, run the suite against it, then shut it down. A failure aborts the deploy
# (set -e) before anything is uploaded.
# Something else on :4200 would answer instead of this backend, so stop if the port is taken.
if lsof -nP -iTCP:4200 -sTCP:LISTEN > /dev/null; then
  echo "❌ Port 4200 is in use; stop what runs there and deploy again."
  exit 1
fi
echo "🎭 Starting the E2E backend for the README images and Angular E2E (Playwright)..."
E2E_WAR=backend/target/tock-exec.war
java -jar "$E2E_WAR" --server.port=4200 --spring.profiles.active=test > /tmp/keezen-e2e-backend.log 2>&1 &
E2E_BACKEND_PID=$!
trap '[ -n "${E2E_BACKEND_PID:-}" ] && kill "$E2E_BACKEND_PID" 2>/dev/null' EXIT
echo "   waiting for the E2E backend on :4200..."
for i in $(seq 1 60); do curl -sf http://localhost:4200/game-options >/dev/null 2>&1 && break; sleep 2; done
curl -sf http://localhost:4200/game-options >/dev/null 2>&1 || {
  echo "❌ E2E backend failed to start"; tail -n 80 /tmp/keezen-e2e-backend.log; exit 1; }
( cd frontend && npx playwright install chromium >/dev/null 2>&1 )

# README images gate, against the same backend. The generator retakes the README screenshots, the
# README's generated block and the social preview. A rerun is not byte-for-byte identical (the
# turn streak's blurred glow varies by a few pixels, and the trade dialog's card edges by one), so
# a changed image is first compared with the committed one (check-readme-images.mjs): within that
# noise it is restored, beyond it it counts as out of date — or
# regenerated but not committed. README.md and new or deleted images still have to match exactly.
# It runs before the full E2E suite, which is much longer and rarely fails once the screenshots
# pass, so a stale image stops the deploy early instead of after every E2E test.
echo "🖼  Checking the README images are up to date..."
( cd frontend && npm run generate:readme-images )
CHANGED_IMAGES=$(git diff --name-only -- 'readme-images/*.png')
if [ -n "$CHANGED_IMAGES" ]; then
  # shellcheck disable=SC2086 # deliberate word splitting: one path per line, none with spaces
  node frontend/e2e/support/check-readme-images.mjs "$PWD" $CHANGED_IMAGES || true
fi
if [ -n "$(git status --porcelain -- readme-images README.md)" ]; then
  echo "❌ The README images or README.md differ from what is committed:"
  git status --short -- readme-images README.md
  echo "   They have just been regenerated: review them, commit them, and deploy again."
  exit 1
fi

echo "🎭 Running the full Angular E2E suite..."
( cd frontend && npm run e2e )
kill "$E2E_BACKEND_PID" 2>/dev/null; E2E_BACKEND_PID=""; trap - EXIT

# Tomcat itself is provisioned by the GameRoom project (setup-tomcat.sh); this script only drops
# the WAR in. keezen.war is served at /keezen, the prefix the Angular app is built for.
# The Tomcat that setup-tomcat.sh installs: its unit name is also the name of its folders. Keep it
# in step with GameRoom: an old version's folders stay behind after an upgrade, so dropping the WAR
# there succeeds, but nothing serves it.
TOMCAT=tomcat11
WEBAPPS=/var/lib/$TOMCAT/webapps
TOMCAT_URL=http://127.0.0.1:8090
LOG_FILE=/var/log/$TOMCAT/keezen.log

if ! $SSH "systemctl is-active --quiet $TOMCAT && test -d $WEBAPPS"; then
  echo "❌ $TOMCAT is not running on $TARGET. Run ./setup-tomcat.sh in the GameRoom project first."
  exit 1
fi

# Written every deploy. Tomcat's unit only lets the JVM write under /var/log/$TOMCAT, and a file
# of its own keeps Keezen's log apart from the other apps sharing Tomcat's console.
echo "⚙️  Writing application override config..."
$SSH "sudo mkdir -p /opt/keezen && sudo tee /opt/keezen/application-override.yaml > /dev/null << 'EOF'
logging:
  file:
    name: $LOG_FILE
keezen:
  bots:
    # Published by the bot trainer (bot-training/) while it runs: the bots play with the best
    # weights measured so far, read again before every move. Without the file, the built-in ones.
    weights-file: /opt/keezen-trainer/play-weights.json
    # Where the trainer writes how its run is going, shown at /keezen/preview/training.
    training-dir: /opt/keezen-trainer
EOF"

echo "📦 Uploading..."
$SCP backend/target/tock-exec.war $TARGET:/home/ubuntu/keezen.war

echo "🚀 Deploying to Tomcat..."
# Copy under a name Tomcat ignores, then rename: a same-filesystem mv is atomic, so Tomcat never
# picks up a half-written WAR. Its autodeployer notices the new file and redeploys the app.
$SSH "sudo install -o tomcat -g tomcat -m 644 /home/ubuntu/keezen.war $WEBAPPS/.keezen.war.tmp \
  && sudo mv $WEBAPPS/.keezen.war.tmp $WEBAPPS/keezen.war && rm /home/ubuntu/keezen.war"

# The exploded dir is recreated on redeploy, so 'newer than the WAR' rules out the old version
# still answering; then wait until Spring has started and serves the API.
$SSH "for i in \$(seq 1 90); do
  if [ $WEBAPPS/keezen -nt $WEBAPPS/keezen.war ] && curl -sf -o /dev/null $TOMCAT_URL/keezen/game-options; then exit 0; fi
  sleep 2
done
echo '❌ Keezen did not come up in Tomcat. See $LOG_FILE and journalctl -u $TOMCAT.'
exit 1"

echo "🔀 Installing nginx route..."
# The route is a file of its own in app-routes/, included from GameRoom's site, so GameRoom needs no
# change for a game and its setup-pi.sh can't wipe it. A config nginx rejects puts the previous route
# back. nginx also rejects the route while GameRoom's site still has a /keezen/ block of its own: deploy
# GameRoom's nginx.conf (setup-pi.sh) first.
ROUTES_DIR=/etc/nginx/app-routes
ROUTE_CONF=$ROUTES_DIR/keezen.conf
NGINX_SITE=/etc/nginx/sites-enabled/gameroom
$SCP ops/nginx-route.conf "$TARGET:/home/ubuntu/keezen-route.conf"
$SSH "
set -e
if ! grep -q 'include $ROUTES_DIR/\*.conf;' $NGINX_SITE; then
  echo '❌ $NGINX_SITE does not include $ROUTES_DIR/*.conf. Run GWT_GameRoom/setup-pi.sh first.'
  exit 1
fi
sudo mkdir -p $ROUTES_DIR
[ -f $ROUTE_CONF ] && sudo cp $ROUTE_CONF $ROUTE_CONF.prev
sudo mv /home/ubuntu/keezen-route.conf $ROUTE_CONF
if ! sudo nginx -t; then
  echo '❌ nginx rejected the Keezen route — restoring the previous one. If GameRoom'\''s site still has a block of its own for this game, run GWT_GameRoom/setup-pi.sh first.'
  if [ -f $ROUTE_CONF.prev ]; then sudo mv $ROUTE_CONF.prev $ROUTE_CONF; else sudo rm -f $ROUTE_CONF; fi
  exit 1
fi
sudo rm -f $ROUTE_CONF.prev
sudo systemctl reload nginx"

echo "🧹 Retiring the standalone service..."
# One-time migration. Only once nginx forwards /keezen/ to Tomcat (the route above); stopping
# it earlier would take the game offline.
$SSH "
if [ -f /etc/systemd/system/keezen.service ]; then
  if grep -rqs '127.0.0.1:8090/keezen/' /etc/nginx/sites-enabled/gameroom /etc/nginx/app-routes/; then
    sudo systemctl disable --now keezen
    sudo rm /etc/systemd/system/keezen.service /opt/keezen/keezen.jar
    sudo systemctl daemon-reload
  else
    echo '⚠️  nginx still forwards /keezen/ to the standalone service; leaving it running.'
    echo '   Run this script again once the route above is installed to retire it.'
  fi
fi"

echo "✅ Done."
