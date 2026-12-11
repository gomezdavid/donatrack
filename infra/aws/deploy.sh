#!/usr/bin/env bash
# Compila y levanta DonaTrack en la EC2. Se corre desde cualquier lado, con el .env ya completo
# en la raiz del repo (ver infra/aws/env.example):
#   infra/aws/deploy.sh                 compila los 9 servicios y levanta todo
#   infra/aws/deploy.sh auth-service    recompila y reinicia solo los que se pasen
#   infra/aws/deploy.sh --sin-build     no compila: aplica cambios del compose o del .env
set -euo pipefail
cd "$(dirname "$0")/../.."

if [ ! -f .env ]; then
  echo "falta el .env en $(pwd): copiar infra/aws/env.example y completarlo" >&2
  exit 1
fi

compose=(docker compose -f docker-compose.yml -f infra/aws/docker-compose.aws.yml)

# corta aca si falta alguna variable obligatoria (las ${X:?} del compose de aws)
"${compose[@]}" config -q

if [ "${1:-}" = "--sin-build" ]; then
  "${compose[@]}" up -d --remove-orphans
  "${compose[@]}" ps
  exit 0
fi

servicios=("$@")
if [ ${#servicios[@]} -eq 0 ]; then
  servicios=(discovery-service gateway-service auth-service notificaciones-service incentivos-service
             media-service donaciones-service logistica-service webclient-service)
fi

# de a uno: cada build corre maven entero y los 9 juntos no entran en la memoria de la EC2
for s in "${servicios[@]}"; do
  echo "== build $s"
  "${compose[@]}" build "$s"
done

# up de todo: recrea los que se recompilaron y los que cambiaron en el compose o el .env; el resto queda igual
"${compose[@]}" up -d --remove-orphans

# las imagenes viejas que quedan sin tag despues de recompilar
docker image prune -f >/dev/null
"${compose[@]}" ps
