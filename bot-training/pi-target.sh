# Sourced by start.sh and check.sh: picks how to reach the Pi, as deploy.sh does. At home that is
# my-pi; elsewhere my-pi-ext, through the Cloudflare Tunnel. PI_TARGET=... chooses one yourself.
# Sets TARGET, SSH and SCP, and stops the script when the Pi cannot be reached at all.
KEY="$HOME/.ssh/pi_deploy_key"
if [ -n "${PI_TARGET:-}" ]; then
  TARGET="$PI_TARGET"
elif ssh -i "$KEY" -o ConnectTimeout=3 -o BatchMode=yes -o ConnectionAttempts=1 my-pi true 2>/dev/null; then
  TARGET=my-pi
else
  echo "⚠️  my-pi unreachable, falling back to my-pi-ext (Cloudflare Tunnel)..."
  TARGET=my-pi-ext
fi
SSH="ssh -i $KEY -o ConnectTimeout=10 -o BatchMode=yes $TARGET"
SCP="scp -i $KEY"
$SSH true || { echo "❌ Cannot reach $TARGET over SSH. Is the Pi on, is cloudflared running for my-pi-ext?"; exit 1; }
