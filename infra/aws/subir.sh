#!/usr/bin/env bash
# Sube una rama (o un commit) a la EC2 y la vuelve a levantar. Se corre desde un clon del repo,
# en una compu que tenga la key SSH del servidor:
#   infra/aws/subir.sh origin/entrega-6                       recompila los 9 servicios (~20 min)
#   infra/aws/subir.sh origin/entrega-6 webclient-service     recompila y reinicia solo esos
# Sube lo que esta commiteado en esa rama (git archive), no lo que haya sin commitear en la compu.
# El .env del servidor (secretos y urls) no se toca.
set -euo pipefail

ref=${1:?uso: infra/aws/subir.sh <rama o commit> [servicios...]}
shift
host=${DONATRACK_HOST:-ubuntu@<EC2_PUBLIC_IP>}
key=${DONATRACK_KEY:-$HOME/.ssh/donatrack-key.pem}
ssh_cmd=(ssh -i "$key" -o ConnectTimeout=15 "$host")

cd "$(git rev-parse --show-toplevel)"
git fetch --quiet origin || echo "no pude hacer fetch: subo lo que hay en el clon local"

if ! git rev-parse --verify --quiet "$ref^{commit}" >/dev/null; then
  echo "no existe $ref" >&2
  exit 1
fi
if ! git cat-file -e "$ref:infra/aws/deploy.sh" 2>/dev/null; then
  echo "$ref no tiene infra/aws/: hay que mergearle la rama del deploy primero" >&2
  exit 1
fi

echo "== subo $(git log -1 --format='%h %s' "$ref" | cut -c1-90)"
# se borra lo que habia (menos el .env) para que no queden archivos que la rama ya no tiene
git archive --format=tar.gz "$ref" | "${ssh_cmd[@]}" '
  set -e
  cd ~/donatrack
  find . -mindepth 1 -maxdepth 1 ! -name .env -exec rm -rf {} +
  tar -xzf -
'
"${ssh_cmd[@]}" "echo '$(git rev-parse --short "$ref") $ref' > ~/donatrack/VERSION && ~/donatrack/infra/aws/deploy.sh $*"
