#!/bin/bash
# Shows how the bot training on the Raspberry Pi is doing, and draws its graph.
#
#   bot-training/check.sh            status, latest numbers, and the graph in the browser
#   bot-training/check.sh --no-open  the same, without opening the browser
#
# The files are copied to bot-training/runs/latest/ (not committed). When the run has finished,
# trained-weights.json there is the file to copy to
# backend/src/main/resources/bots/trained-weights.json.
set -euo pipefail
cd "$(dirname "$0")"

TARGET=my-pi
SSH="ssh -i $HOME/.ssh/pi_deploy_key -o ConnectTimeout=10 -o BatchMode=yes $TARGET"
SCP="scp -q -i $HOME/.ssh/pi_deploy_key"
DIR=/opt/keezen-trainer
LOCAL=runs/latest

$SSH true || { echo "❌ Cannot reach $TARGET over SSH."; exit 1; }

STATE=$($SSH "systemctl is-active keezen-trainer" || true)
case "$STATE" in
  active) echo "⏳ Training is running." ;;
  activating) echo "🔁 The trainer stopped unexpectedly and restarts within a minute (it carries on where it was)." ;;
  failed) echo "❌ The trainer failed. Its last log lines:"
          $SSH "journalctl -u keezen-trainer -n 30 --no-pager" ;;
  *) if $SSH "test -f $DIR/report.txt"; then echo "🏁 Training has finished."
     else echo "💤 No training is running."; fi ;;
esac

echo ""
$SSH "cat /sys/class/thermal/thermal_zone0/temp" | awk '{printf "🌡️  Pi temperature: %.0f °C\n", $1/1000}'
$SSH "uptime" | sed 's/.*load average:/📈 Load (1, 5, 15 min):/'

mkdir -p "$LOCAL"
rm -f "$LOCAL"/*
for f in state.json progress.csv yardstick.csv report.txt trained-weights.json; do
  $SCP "$TARGET:$DIR/$f" "$LOCAL/" 2>/dev/null || true
done
[ -f "$LOCAL/progress.csv" ] || { echo "No progress yet."; exit 0; }

echo ""
if [ -f "$LOCAL/report.txt" ]; then
  cat "$LOCAL/report.txt"
else
  echo "Latest generations (generation, time, challenger wins, best wins, kept):"
  tail -n 5 "$LOCAL/progress.csv"
fi

python3 -I graph.py "$LOCAL"
echo ""
echo "📊 Graph: $(pwd)/$LOCAL/training.html"
[ "${1:-}" = "--no-open" ] || open "$LOCAL/training.html"
