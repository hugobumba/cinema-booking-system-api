# Deploy (ambiente `test` na VPS Oracle)

## Arquitetura

```
Internet ──443──> Caddy (HTTPS automático)
                   ├── /api/*, /actuator/health, /swagger-ui*  -> api:8090   (projeto compose cinema-api)
                   └── /*                                      -> ui:8080    (projeto compose cinema-ui)
                  api ──> postgres (rede privada "backend", sem portas expostas)
```

UI e API ficam no mesmo domínio, por isso o browser não faz pedidos cross-origin.
Imagens: `ghcr.io/hugobumba/cinema-booking-system-{api,ui}` com as tags `sha-<commit>` e `test`.

## Pipeline

| Evento | Workflow | Jobs |
|---|---|---|
| push numa feature branch | `feature.yml` | Spotless, build, testes, JaCoCo |
| PR para `main` | `pr.yml`, `pr-title.yml`, `codeql.yml`, `gitguardian.yml` | CI + dependency review + build da imagem, scan (Grype) e smoke test com Postgres real |
| merge na `main` | `main.yml` | CI -> imagem arm64 no GHCR -> deploy por SSH -> smoke test HTTPS -> rollback se falhar |

## Preparação única da VPS

1. **Consola Oracle** → VCN → Security List (ou NSG) da subnet: adicionar Ingress `0.0.0.0/0` TCP 80, TCP 443 e UDP 443.
2. **No teu computador** – gerar a chave de deploy (sem passphrase):
   ```bash
   ssh-keygen -t ed25519 -C github-actions-deploy -f ~/.ssh/cinema_deploy -N ""
   ```
3. **Na VPS** (como `ubuntu`):
   ```bash
   curl -fsSLO https://raw.githubusercontent.com/hugobumba/cinema-booking-system-api/main/deploy/bootstrap-vps.sh
   sudo bash bootstrap-vps.sh "ssh-ed25519 AAAA...(conteúdo de ~/.ssh/cinema_deploy.pub)"
   ```
   (ou copia o script com `scp`, se o repo for privado)
4. **No teu computador** – obter a impressão digital do servidor para o secret `VPS_SSH_KNOWN_HOSTS`:
   ```bash
   ssh-keyscan -t ed25519 141.253.199.76
   ```
5. Testar: `ssh -i ~/.ssh/cinema_deploy deploy@141.253.199.76 docker ps`

## GitHub: Environment `test`

Settings → Environments → **New environment** `test` (opcional: *Deployment branches* = só `main`).

| Tipo | Nome | Valor |
|---|---|---|
| Variable | `APP_DOMAIN` | `projects.<o-teu-domínio>` |
| Secret | `VPS_HOST` | `141.253.199.76` |
| Secret | `VPS_USER` | `deploy` |
| Secret | `VPS_SSH_KEY` | conteúdo de `~/.ssh/cinema_deploy` (privada) |
| Secret | `VPS_SSH_KNOWN_HOSTS` | saída do `ssh-keyscan` |
| Secret | `POSTGRES_PASSWORD` | `openssl rand -hex 24` |
| Secret | `JWT_SECRET` | `openssl rand -hex 48` |

> `POSTGRES_PASSWORD` só é aplicado quando o volume é criado. Para o mudar depois, altera-o também dentro do Postgres (`ALTER USER cinema PASSWORD '...'`).

## Operações na VPS

```bash
cd /opt/cinema/api
./deploy.sh rollback                                   # volta à versão anterior
docker compose --profile edge -f compose.test.yaml ps  # estado
docker compose --profile edge -f compose.test.yaml logs -f api
ls /opt/cinema/backups                                  # pg_dump diário (7 dias)
```
