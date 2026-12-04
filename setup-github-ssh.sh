#!/data/data/com.termux/files/usr/bin/bash
# Genera una identidad SSH local para GitHub. La clave privada nunca sale de Termux.
set -Eeuo pipefail
pkg install -y openssh
mkdir -p "$HOME/.ssh"
chmod 700 "$HOME/.ssh"
KEY="$HOME/.ssh/id_ed25519_infinity"
if [ ! -f "$KEY" ]; then
  ssh-keygen -t ed25519 -a 64 -C "infinity-termux" -f "$KEY" -N ""
else
  echo "Ya existe $KEY; no se sobrescribirá."
fi
chmod 600 "$KEY"
chmod 644 "$KEY.pub"
CONFIG="$HOME/.ssh/config"
touch "$CONFIG"
chmod 600 "$CONFIG"
if ! grep -q "IdentityFile $KEY" "$CONFIG"; then
  cat >>"$CONFIG" <<EOF

Host github.com
  HostName github.com
  User git
  IdentityFile $KEY
  IdentitiesOnly yes
EOF
fi
echo
echo "=== COPIA SOLO ESTA CLAVE PÚBLICA EN GitHub ==="
cat "$KEY.pub"
echo
echo "GitHub: Settings > SSH and GPG keys > New SSH key"
echo "Después prueba: ssh -i $KEY -T git@github.com"
echo "Clonar: git clone git@github.com:irwinkadafireynavillalon/infinity.git"
echo "La clave privada permanece en: $KEY"
