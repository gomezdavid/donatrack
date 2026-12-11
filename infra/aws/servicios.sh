#!/usr/bin/env bash
# Bajar, subir o reiniciar servicios para probar los flujos donde se cae uno, y ver como estan.
# Lo llama infra/aws/servicios-web.py, que caddy publica en https://<PUBLIC_HOST>/servicios:
#   curl https://<PUBLIC_HOST>/servicios                                  estado
#   curl -X POST https://<PUBLIC_HOST>/servicios/bajar/notificaciones
#   curl -X POST https://<PUBLIC_HOST>/servicios/subir/todos
#   curl -X POST https://<PUBLIC_HOST>/servicios/ranking                  ranking de n8n a demanda
# En el server tambien se puede correr directo: infra/aws/servicios.sh bajar notificaciones
set -uo pipefail

cd "${DEPLOY_DIR:-$HOME/donatrack}" || exit 1
dc=(docker compose -f docker-compose.yml -f infra/aws/docker-compose.aws.yml)
host=$(grep -s '^PUBLIC_HOST=' .env | cut -d= -f2- | tr -d "\"'")
host=${host:-<PUBLIC_HOST>}
nombres="auth donaciones incentivos logistica notificaciones media gateway discovery webclient rabbitmq mongodb n8n rustfs"

ayuda() {
  cat <<EOF
uso:
  curl https://$host/servicios                                    como esta cada servicio
  curl -X POST https://$host/servicios/bajar/<servicio|todos>     lo apaga: queda apagado hasta que lo suban (o alguien pushee a deploy-aws)
  curl -X POST https://$host/servicios/subir/<servicio|todos>     lo prende: tarda ~1 minuto en estar listo
  curl -X POST https://$host/servicios/reiniciar/<servicio>       lo apaga y lo prende
  curl -X POST https://$host/servicios/ranking[/<yyyy-MM>]        corre el workflow de n8n del ranking (sin mes: el mes en curso)
servicios: $nombres
EOF
}

# dispara el webhook del workflow de n8n (el mismo flujo que corre el cron del dia 1) y muestra el top
ranking() {
  local periodo=$1 cuerpo codigo
  if [ -n "$periodo" ] && ! [[ $periodo =~ ^[0-9]{4}-(0[1-9]|1[0-2])$ ]]; then
    echo "el mes va como yyyy-MM, por ejemplo 2026-11"
    return 1
  fi
  echo "$(date '+%d/%m %H:%M:%S') ranking $periodo" >>"$HOME/deploy-estado/servicios.log"
  cuerpo=$(mktemp)
  codigo=$(curl -sS -m 120 -o "$cuerpo" -w '%{http_code}' -X POST \
    "http://127.0.0.1:5678/webhook/ranking${periodo:+?periodo=$periodo}")
  if [ "$codigo" != 200 ]; then
    echo "el workflow fallo (http $codigo): fijate que esten arriba n8n, auth e incentivos"
    cat "$cuerpo"
    rm -f "$cuerpo"
    return 1
  fi
  python3 - "$cuerpo" "${periodo:-$(date +%Y-%m)}" <<'EOF'
import json, sys
top = json.load(open(sys.argv[1]))
print(f"ranking {sys.argv[2]} guardado en incentivos (se ve en el panel de admin, pestaña Metricas)")
if not top:
    print("nadie completo misiones ese mes: el ranking quedo vacio")
for d in top:
    print(f"  {d['posicion']}. {d['nombreCompleto']} - {d['misionesCompletadas']} misiones")
EOF
  rm -f "$cuerpo"
}

# nombre corto (o el del compose) -> servicio del compose; falla si no es uno de los permitidos
contenedor() {
  local n=${1%-service}
  case " $nombres " in *" $n "*) ;; *) return 1 ;; esac
  case $n in
    rabbitmq | mongodb | n8n | rustfs) echo "$n" ;;
    *) echo "$n-service" ;;
  esac
}

todos=()
for n in $nombres; do todos+=("$(contenedor "$n")"); done

estado() {
  "${dc[@]}" ps -a --format 'table {{.Service}}\t{{.Status}}' "$@"
}

accion=${1:-}
servicio=${2:-}

if [ $# -gt 2 ]; then
  ayuda
  exit 1
fi

case $accion in
  estado)
    estado "${todos[@]}"
    exit 0
    ;;
  ranking)
    mkdir -p "$HOME/deploy-estado"
    ranking "$servicio"
    exit $?
    ;;
  bajar | subir | reiniciar) ;;
  "" | ayuda)
    ayuda
    exit 0
    ;;
  *)
    ayuda
    exit 1
    ;;
esac

if [ "$servicio" = todos ] && [ "$accion" != reiniciar ]; then
  objetivo=("${todos[@]}")
elif c=$(contenedor "$servicio"); then
  objetivo=("$c")
else
  echo "no conozco el servicio '$servicio'"
  ayuda
  exit 1
fi

mkdir -p "$HOME/deploy-estado"
echo "$(date '+%d/%m %H:%M:%S') $accion $servicio" >>"$HOME/deploy-estado/servicios.log"

case $accion in
  bajar)
    "${dc[@]}" stop "${objetivo[@]}"
    rc=$?
    ;;
  subir)
    # uno solo sin --no-deps esperaria a que sus dependencias esten sanas: si rabbitmq esta abajo a
    # proposito, subir donaciones se quedaria esperando (o lo volveria a prender)
    if [ "$servicio" = todos ]; then
      "${dc[@]}" up -d --no-build "${objetivo[@]}"
    else
      "${dc[@]}" up -d --no-build --no-deps "${objetivo[@]}"
    fi
    rc=$?
    echo "tarda ~1 minuto en estar listo: cuando diga (healthy) ya anda"
    ;;
  reiniciar)
    "${dc[@]}" restart "${objetivo[@]}"
    rc=$?
    echo "tarda ~1 minuto en estar listo: cuando diga (healthy) ya anda"
    ;;
esac

echo
estado "${objetivo[@]}"
exit $rc
