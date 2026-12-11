#!/usr/bin/env bash
# Deploy automatico: lo corre un timer de systemd en la EC2 cada 2 minutos (infra/aws/autodeploy.timer).
# Si la rama del deploy (deploy-aws) tiene commits nuevos en GitHub, baja el codigo y recompila
# solo los servicios que cambiaron. Como va el ultimo deploy: https://<PUBLIC_HOST>/deploy
set -uo pipefail

rama=${DEPLOY_RAMA:-deploy-aws}
repo=${DEPLOY_DIR:-$HOME/donatrack}
estado_dir=$HOME/deploy-estado
mkdir -p "$estado_dir"
cd "$repo"

# un deploy a la vez: si el anterior sigue compilando, este turno no hace nada
exec 9>/tmp/donatrack-autodeploy.lock
flock -n 9 || exit 0

git fetch --quiet origin "$rama" || exit 0
antes=$(git rev-parse HEAD)
despues=$(git rev-parse "origin/$rama")
[ "$antes" = "$despues" ] && exit 0

log=$estado_dir/ultimo.log
commit="$(git log -1 --format='%h %an: %s' "$despues" | cut -c1-120)"
estado() {
  {
    echo "$1"
    echo "rama: $rama"
    echo "commit: $commit"
    echo "hora: $(date '+%d/%m %H:%M:%S')"
  } > "$estado_dir/estado.txt"
}

cambios=$(git diff --name-only "$antes" "$despues")
git reset --hard --quiet "$despues"

# que servicios hay que recompilar segun lo que cambio
todos="discovery-service gateway-service auth-service notificaciones-service incentivos-service media-service donaciones-service logistica-service webclient-service"
servicios=""
if echo "$cambios" | grep -qE '^(pom\.xml|backend/common-lib/)'; then
  servicios=$todos
else
  for dir in $(echo "$cambios" | grep -oE '^backend/[^/]+/' | sort -u); do
    s=$(basename "$dir")
    [ "$s" = webClient-service ] && s=webclient-service
    case " $todos " in *" $s "*) servicios="$servicios $s" ;; esac
  done
fi

estado "COMPILANDO:${servicios:- (sin cambios de codigo)}"
(
  set -e
  echo "== $(date '+%d/%m %H:%M:%S') $commit"
  echo "archivos que cambiaron:"; echo "$cambios" | sed 's/^/  /'
  if [ -n "$servicios" ]; then
    # shellcheck disable=SC2086
    infra/aws/deploy.sh $servicios
  else
    infra/aws/deploy.sh --sin-build
  fi
  # las configuraciones montadas como archivo no se recargan solas
  if echo "$cambios" | grep -q '^observability/'; then
    docker compose -f docker-compose.yml -f infra/aws/docker-compose.aws.yml restart prometheus loki tempo alloy grafana
  fi
  if echo "$cambios" | grep -q '^infra/aws/servicios-web.py'; then
    sudo systemctl restart servicios-web || echo "servicios-web no esta instalado (ver infra/aws/servicios-web.service)"
  fi
  if echo "$cambios" | grep -q '^infra/aws/Caddyfile'; then
    docker compose -f docker-compose.yml -f infra/aws/docker-compose.aws.yml restart caddy
  fi
) > "$log" 2>&1
rc=$?

if [ $rc -eq 0 ]; then
  estado "OK: deploy terminado"
else
  estado "FALLO el deploy (el sitio sigue con la version anterior de esos servicios). Ultimas lineas:"
  tail -40 "$log" >> "$estado_dir/estado.txt"
fi
