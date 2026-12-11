#!/usr/bin/env bash
# Preparação ÚNICA da VPS Oracle (Ubuntu 24.04 Minimal aarch64).
# Correr como utilizador "ubuntu":
#   sudo bash bootstrap-vps.sh "ssh-ed25519 AAAA... github-actions-deploy"
set -euo pipefail

DEPLOY_PUBKEY="${1:?Passa a chave PÚBLICA do deploy como argumento}"
DEPLOY_USER=deploy
APP_DIR=/opt/cinema

echo "==> Pacotes base"
apt-get update
apt-get install -y --no-install-recommends ca-certificates curl gnupg cron iptables-persistent

echo "==> Docker Engine + Compose plugin (repositório oficial)"
if ! command -v docker >/dev/null; then
  install -m 0755 -d /etc/apt/keyrings
  curl -fsSL https://download.docker.com/linux/ubuntu/gpg -o /etc/apt/keyrings/docker.asc
  chmod a+r /etc/apt/keyrings/docker.asc
  . /etc/os-release
  echo "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.asc] https://download.docker.com/linux/ubuntu ${VERSION_CODENAME} stable" \
    > /etc/apt/sources.list.d/docker.list
  apt-get update
  apt-get install -y docker-ce docker-ce-cli containerd.io docker-buildx-plugin docker-compose-plugin
fi
systemctl enable --now docker

cat > /etc/docker/daemon.json <<'JSON'
{ "log-driver": "json-file", "log-opts": { "max-size": "10m", "max-file": "3" } }
JSON
systemctl restart docker

echo "==> Utilizador de deploy"
id "$DEPLOY_USER" >/dev/null 2>&1 || useradd --create-home --shell /bin/bash "$DEPLOY_USER"
usermod -aG docker "$DEPLOY_USER"
install -d -m 700 -o "$DEPLOY_USER" -g "$DEPLOY_USER" "/home/$DEPLOY_USER/.ssh"
echo "$DEPLOY_PUBKEY" > "/home/$DEPLOY_USER/.ssh/authorized_keys"
chown "$DEPLOY_USER:$DEPLOY_USER" "/home/$DEPLOY_USER/.ssh/authorized_keys"
chmod 600 "/home/$DEPLOY_USER/.ssh/authorized_keys"

echo "==> Diretórios da aplicação"
install -d -m 750 -o "$DEPLOY_USER" -g "$DEPLOY_USER" "$APP_DIR" "$APP_DIR/api" "$APP_DIR/ui" "$APP_DIR/backups"
sudo -u "$DEPLOY_USER" docker network inspect cinema-net >/dev/null 2>&1 || docker network create cinema-net

echo "==> Firewall do SO (as imagens Oracle bloqueiam tudo exceto 22)"
for rule in "-p tcp --dport 80" "-p tcp --dport 443" "-p udp --dport 443"; do
  # shellcheck disable=SC2086
  if ! iptables -C INPUT $rule -m conntrack --ctstate NEW -j ACCEPT 2>/dev/null; then
    # Inserir antes da regra REJECT final da Oracle (se existir)
    pos=$(iptables -L INPUT --line-numbers | awk '/REJECT/ {print $1; exit}')
    if [ -n "$pos" ]; then
      iptables -I INPUT "$pos" $rule -m conntrack --ctstate NEW -j ACCEPT
    else
      iptables -A INPUT $rule -m conntrack --ctstate NEW -j ACCEPT
    fi
  fi
done
netfilter-persistent save

echo "==> Backup diário do Postgres (mantém 7 dias)"
cat > /etc/cron.daily/cinema-pg-backup <<CRON
#!/bin/sh
set -e
C=\$(docker ps -qf label=com.docker.compose.project=cinema-api -f label=com.docker.compose.service=postgres)
[ -z "\$C" ] && exit 0
docker exec "\$C" sh -c 'pg_dump -U "\$POSTGRES_USER" "\$POSTGRES_DB"' | gzip > $APP_DIR/backups/cinema-\$(date +%F).sql.gz
find $APP_DIR/backups -name 'cinema-*.sql.gz' -mtime +7 -delete
CRON
chmod 755 /etc/cron.daily/cinema-pg-backup

echo
echo "Concluído. Falta abrir as portas 80/443 (TCP) e 443 (UDP) na Security List/NSG da VCN na consola da Oracle."
