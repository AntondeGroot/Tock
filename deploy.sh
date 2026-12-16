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

# How the Pi runs its games, chosen with GWT_GameRoom/choose-runtime.sh: jvm puts the WAR in the
# shared Tomcat, native runs Tock as a native image of its own (ops/runtime/). Checked now, so a
# missing Docker for the native build stops the deploy before the long build and test run.
source ops/runtime/tomcat.sh
source ops/runtime/native.sh
RUNTIME=$($SSH "cat /opt/gameroom/runtime 2>/dev/null || echo jvm")
case "$RUNTIME" in
  jvm)
    echo "☕ The Pi runs its games on Java: Tock goes into Tomcat."
    UPSTREAM=$TOMCAT_URL UNIT=$TOMCAT_UNIT ;;
  native)
    echo "🪶 The Pi runs its games as native images: Tock is built as one."
    if ! docker info > /dev/null 2>&1; then
      echo "❌ The native image is built in Docker, which isn't running. Start Docker Desktop and deploy again."
      exit 1
    fi
    UPSTREAM=$NATIVE_URL UNIT=$NATIVE_UNIT ;;
  *)
    echo "❌ /opt/gameroom/runtime on $TARGET says '$RUNTIME', not jvm or native. Run GWT_GameRoom/choose-runtime.sh."
    exit 1 ;;
esac

echo "🔨 Building and running all backend tests..."
mvn clean verify

echo "🧬 Running mutation tests..."
mvn -pl backend pitest:mutationCoverage

# The Angular app is now what we deploy (see env-angular). ng build hashes asset
# filenames, so the old GWT ?v= cache-stamping is no longer needed. Served under /tock:
# base-href=/tock/ makes the browser request /tock/* (bundles + the API/SSE/asset URLs
# the app builds from <base href> via basePath()). On the Pi the app is tock.war in the
# shared Tomcat, whose context path /tock is that same prefix; nginx forwards it unchanged.
echo "🅰️  Testing + building the Angular app..."
# Angular unit/component tests (vitest) run headless; a failure aborts the deploy (set -e).
# Then build. (Java/GWT tests already ran above via `mvn clean verify`.)
( cd frontend && npm ci && CI=1 npx ng test --watch=false && npm run build -- --base-href=/tock/ )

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
java -jar "$E2E_WAR" --server.port=4200 --spring.profiles.active=test > /tmp/tock-e2e-backend.log 2>&1 &
E2E_BACKEND_PID=$!
trap '[ -n "${E2E_BACKEND_PID:-}" ] && kill "$E2E_BACKEND_PID" 2>/dev/null' EXIT
echo "   waiting for the E2E backend on :4200..."
for i in $(seq 1 60); do curl -sf http://localhost:4200/game-options >/dev/null 2>&1 && break; sleep 2; done
curl -sf http://localhost:4200/game-options >/dev/null 2>&1 || {
  echo "❌ E2E backend failed to start"; tail -n 80 /tmp/tock-e2e-backend.log; exit 1; }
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

if [ "$RUNTIME" = native ]; then
  # The same code the tests just passed with on Java, compiled for the Pi. A few minutes.
  echo "🧱 Building the native image (in Docker)..."
  ./ops/native-build/build.sh
fi

TRAINER_DIR=/opt/tock-trainer

if [ "$RUNTIME" = jvm ] && ! tomcat_is_running; then
  echo "❌ $TOMCAT is not running on $TARGET. Run ./setup-tomcat.sh in the GameRoom project first."
  exit 1
fi

echo "🚚 Moving the bot trainer from its Keezen names to its Tock ones..."
# One-time migration: the trainer's service and folder were named keezen-trainer. Its folder holds
# the weights the bots play with, so it moves along, and a run that was going carries on from its
# state.json under the new name. Does nothing once the move is done.
$SCP bot-training/tock-trainer.service "$TARGET:/home/ubuntu/"
$SSH "
set -e
OLD_UNIT=/etc/systemd/system/keezen-trainer.service
if [ -f \$OLD_UNIT ]; then
  WAS_ENABLED=false; systemctl is-enabled --quiet keezen-trainer && WAS_ENABLED=true
  WAS_RUNNING=false; systemctl is-active --quiet keezen-trainer && WAS_RUNNING=true
  sudo systemctl disable --now keezen-trainer
  sudo rm \$OLD_UNIT
  [ -d /opt/keezen-trainer ] && [ ! -e $TRAINER_DIR ] && sudo mv /opt/keezen-trainer $TRAINER_DIR
  sed \"s|@JAVA@|\$(command -v java)|\" /home/ubuntu/tock-trainer.service \
    | sudo tee /etc/systemd/system/tock-trainer.service > /dev/null
  sudo systemctl daemon-reload
  \$WAS_ENABLED && sudo systemctl enable tock-trainer
  \$WAS_RUNNING && sudo systemctl start tock-trainer
fi
[ -d /opt/keezen-trainer ] && [ ! -e $TRAINER_DIR ] && sudo mv /opt/keezen-trainer $TRAINER_DIR
rm -f /home/ubuntu/tock-trainer.service"

# Written every deploy. In Tomcat, Tock logs to a file of its own (see ops/runtime/tomcat.sh); as a
# native image it logs to its own journal, so no file.
echo "⚙️  Writing application override config..."
LOGGING=""
if [ "$RUNTIME" = jvm ]; then
  LOGGING="logging:
  file:
    name: $TOMCAT_LOG_FILE"
fi
$SSH "sudo mkdir -p /opt/tock && sudo tee /opt/tock/application-override.yaml > /dev/null << 'EOF'
$LOGGING
keezen:
  bots:
    # Published by the bot trainer (bot-training/) while it runs: the bots play with the best
    # weights measured so far, read again before every move. Without the file, the built-in ones.
    weights-file: $TRAINER_DIR/play-weights.json
    # Where the trainer writes how its run is going, shown at /tock/preview/training.
    training-dir: $TRAINER_DIR
EOF"

if [ "$RUNTIME" = native ]; then
  install_native
else
  install_in_tomcat
fi

echo "🔀 Installing nginx route..."
# The route is a file of its own in app-routes/, included from GameRoom's site, so GameRoom needs no
# change for a game and its setup-pi.sh can't wipe it. A config nginx rejects puts the previous routes
# back. nginx also rejects the route while GameRoom's site still has a /keezen/ or /tock/ block of its
# own: deploy GameRoom's nginx.conf (setup-pi.sh) first.
# The game's old route, keezen.conf, goes in the same step: the new one redirects /keezen to /tock,
# and nginx refuses two routes for the same path.
ROUTES_DIR=/etc/nginx/app-routes
ROUTE_CONF=$ROUTES_DIR/tock.conf
OLD_ROUTE_CONF=$ROUTES_DIR/keezen.conf
NGINX_SITE=/etc/nginx/sites-enabled/gameroom
sed "s|@UPSTREAM@|$UPSTREAM|" ops/nginx-route.conf | $SSH "cat > /home/ubuntu/tock-route.conf"
$SSH "
set -e
if ! grep -q 'include $ROUTES_DIR/\*.conf;' $NGINX_SITE; then
  echo '❌ $NGINX_SITE does not include $ROUTES_DIR/*.conf. Run GWT_GameRoom/setup-pi.sh first.'
  exit 1
fi
sudo mkdir -p $ROUTES_DIR
[ -f $ROUTE_CONF ] && sudo cp $ROUTE_CONF $ROUTE_CONF.prev
[ -f $OLD_ROUTE_CONF ] && sudo mv $OLD_ROUTE_CONF /home/ubuntu/keezen-route.prev
sudo mv /home/ubuntu/tock-route.conf $ROUTE_CONF
if ! sudo nginx -t; then
  echo '❌ nginx rejected the Tock route — restoring the previous one. If GameRoom'\''s site still has a block of its own for this game, run GWT_GameRoom/setup-pi.sh first.'
  if [ -f $ROUTE_CONF.prev ]; then sudo mv $ROUTE_CONF.prev $ROUTE_CONF; else sudo rm -f $ROUTE_CONF; fi
  [ -f /home/ubuntu/keezen-route.prev ] && sudo mv /home/ubuntu/keezen-route.prev $OLD_ROUTE_CONF
  exit 1
fi
sudo rm -f $ROUTE_CONF.prev /home/ubuntu/keezen-route.prev
sudo systemctl reload nginx"

echo "🎲 Listing the game in the game room..."
# The game room lists the games in /opt/gameroom/games.d, one file each, and reads the folder again
# on its next request: no deploy or restart of the game room. Only now that the game answers through
# its route, so the room never offers a game that isn't there. Written under a name the game room
# ignores and then renamed, so it never reads half a file.
GAMES_DIR=/opt/gameroom/games.d
sed -e "s|@UPSTREAM@|$UPSTREAM|" -e "s|@UNIT@|$UNIT|" ops/gameroom-entry.yaml | $SSH "sudo mkdir -p $GAMES_DIR \
  && sudo tee $GAMES_DIR/.tock.yaml.tmp > /dev/null && sudo mv $GAMES_DIR/.tock.yaml.tmp $GAMES_DIR/tock.yaml"

# Only now that the route and the game room point at the new one: switching never leaves the game
# unreachable. Does nothing when the game already ran this way.
if [ "$RUNTIME" = native ]; then
  echo "🧹 Undeploying Tock from Tomcat, if it is there..."
  remove_from_tomcat
else
  echo "🧹 Removing Tock's native image, if there is one..."
  remove_native
fi

echo "🧹 Removing what was left of the Keezen names..."
# One-time migration, now that /tock answers: the old override config. Tomcat removes the exploded
# keezen/ folder itself when it undeploys keezen.war; the old keezen.log is left for reading.
$SSH "sudo rm -f /opt/keezen/application-override.yaml && sudo rmdir /opt/keezen 2>/dev/null || true"

echo "✅ Done."
