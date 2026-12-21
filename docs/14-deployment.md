# Deployment

| Environment | Where | Profile | Database | Deployed by |
| --- | --- | --- | --- | --- |
| Local | your machine | `dev` (default) | Docker PostgreSQL 16 | you |
| Test | Render (`render.yaml`) | `prod` | Render PostgreSQL 16 | admins, manual deploy of `main` |
| Production | Hostinger VPS (Docker Compose + Caddy) | `prod` | PostgreSQL 16 container | admins |

The frontend stays on Vercel. Its API URL points at the test or production API.

## Environment variables

| Variable | Meaning |
| --- | --- |
| `DB_URL` | `jdbc:postgresql://host:5432/timbertrack` |
| `DB_APP_USER` / `DB_APP_PASSWORD` | the API's database user (no DDL, no DELETE) |
| `DB_MIGRATOR_USER` / `DB_MIGRATOR_PASSWORD` | Flyway's user (owns the tables) |
| `TT_CORS_ALLOWED_ORIGINS` | the frontend URL(s), comma separated, for example `https://timbertrack.vercel.app` |
| `TT_COOKIE_SAME_SITE` | `lax` when the frontend and API share a parent domain; `none` when they are on different sites (Render test) |
| `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD` | SMTP for notifications and password reset |
| `TT_MFA_ENCRYPTION_KEY` | encrypts authenticator (MFA) secrets: `openssl rand -base64 32`. Set it once and never change it; without it MFA set-up is switched off |
| `TT_FRONTEND_URL`, `TT_MAIL_FROM` | where password reset and invite e-mails link to, and their sender |
| `TT_API_DOCS_ENABLED` | `true` to show Swagger UI (test server only) |
| `TT_FILES_ROOT` | folder for uploads (a persistent volume) |

## Render (test server)

1. Render → New → **Blueprint** → pick `timber-backend`. It reads `render.yaml` (a Docker web service and a PostgreSQL 16 database).
2. In the database's page, open a shell (`psql`) as the admin user and create the two users:

   ```sql
   CREATE ROLE timber_migrator LOGIN PASSWORD '<long random>';
   CREATE ROLE timber_app LOGIN PASSWORD '<long random>';
   GRANT ALL ON DATABASE timbertrack TO timber_migrator;
   GRANT CONNECT ON DATABASE timbertrack TO timber_app;
   GRANT CREATE ON SCHEMA public TO timber_migrator;
   CREATE EXTENSION IF NOT EXISTS citext;
   ```

3. In the web service → Environment, fill the variables marked `sync: false` (`DB_URL` uses the **internal** database host).
4. Deploy: Manual Deploy → Deploy latest commit. Flyway runs the migrations on start-up.
   The prod profile makes no dev accounts. For the first admin, set `TT_BOOTSTRAP_ADMIN_EMAIL` and a strong
   `TT_BOOTSTRAP_ADMIN_PASSWORD` before this deploy: the admin is created once and must change the password at first
   sign-in. Then delete both variables. That admin creates everyone else on Users (FR-02).
5. Check `https://<service>.onrender.com/actuator/health`, then set the frontend's API URL on Vercel (preview) to it.

The frontend (vercel.app) and the API (onrender.com) are different sites, so the test server uses `TT_COOKIE_SAME_SITE=none`
(the cookie is still `Secure` and `HttpOnly`, and CSRF still applies).

## Hostinger VPS (production)

One-time server setup (Ubuntu 24.04):

```bash
# as root
adduser deploy && usermod -aG sudo deploy
apt update && apt upgrade -y
apt install -y ca-certificates curl ufw fail2ban
install -m 0755 -d /etc/apt/keyrings
curl -fsSL https://download.docker.com/linux/ubuntu/gpg -o /etc/apt/keyrings/docker.asc
echo "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.asc] https://download.docker.com/linux/ubuntu $(. /etc/os-release && echo $VERSION_CODENAME) stable" > /etc/apt/sources.list.d/docker.list
apt update && apt install -y docker-ce docker-ce-cli containerd.io docker-compose-plugin
usermod -aG docker deploy
ufw allow OpenSSH && ufw allow 80 && ufw allow 443 && ufw enable
# SSH: key login only (PasswordAuthentication no, PermitRootLogin no in /etc/ssh/sshd_config), then: systemctl restart ssh
```

DNS: an `A` record for the API domain (for example `api.timbertrack.lk`) pointing at the VPS IP.

Deploy:

```bash
# as deploy
git clone https://github.com/Timber-Management-System/timber-backend.git && cd timber-backend
cp deploy/.env.example deploy/.env && chmod 600 deploy/.env && nano deploy/.env     # long random passwords
docker compose -f deploy/compose.prod.yml --env-file deploy/.env up -d postgres
# create the database users once (passwords from deploy/.env):
docker compose -f deploy/compose.prod.yml --env-file deploy/.env exec postgres psql -U postgres
```

```sql
CREATE ROLE timber_migrator LOGIN PASSWORD '<DB_MIGRATOR_PASSWORD>';
CREATE ROLE timber_app LOGIN PASSWORD '<DB_APP_PASSWORD>';
CREATE DATABASE timbertrack OWNER timber_migrator;
\connect timbertrack
CREATE EXTENSION IF NOT EXISTS citext;
GRANT CONNECT ON DATABASE timbertrack TO timber_app;
```

```bash
docker compose -f deploy/compose.prod.yml --env-file deploy/.env up -d --build
curl https://api.timbertrack.lk/actuator/health
```

Caddy gets the TLS certificate automatically. Only `/api/**` and `/actuator/health` are public.

Update to a new version of `main`:

```bash
cd ~/timber-backend && git pull origin main
docker compose -f deploy/compose.prod.yml --env-file deploy/.env up -d --build api
```

## Backups

Until FR-58 backups are finished, run a nightly dump with cron on the VPS:

```bash
0 2 * * * docker compose -f /home/deploy/timber-backend/deploy/compose.prod.yml exec -T postgres pg_dump -U postgres -Fc timbertrack > /home/deploy/backups/timbertrack-$(date +\%F).dump
```

Copy the dumps off the server (another provider or region) and test a restore every week.

## Rollback

`git checkout <previous tag or commit>` and `up -d --build api`. Flyway migrations are not rolled back automatically:
write a new forward migration that fixes the schema instead.
