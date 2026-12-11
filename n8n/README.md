# Workflow de n8n

`donatrack-insignias-y-ranking.json` tiene los dos flujos de incentivos:

- **Publicación de insignias**: incentivos llama al webhook `POST /webhook/insignia` cuando un donante gana una insignia; se genera una imagen y se publica en Mastodon.
- **Ranking mensual**: el día 1 pide a incentivos las misiones completadas del mes, arma el top 10 y lo guarda en incentivos (es el ranking del panel de admin).
  También se puede correr a demanda con `POST /webhook/ranking` (nodo **Ranking a demanda**): sin parámetros arma el ranking del mes en curso, y con `?periodo=yyyy-MM` el de ese mes.

## Probarlo en local

1. Levantar n8n: `npx n8n` (o `n8n` si está instalado). Queda en http://localhost:5678.
2. Crear un workflow nuevo → menú `...` → **Import from file** → elegir el JSON.
3. En los nodos **Subir imagen a Mastodon1** y **Subir posteo completo1**, reemplazar `TOKEN_MASTODON_XXXX` por el token real (pedirlo por el grupo, no va en el repo).
4. **Publicar** el workflow. Recién importado queda inactivo y el webhook no responde.

Con eso, incentivos ya lo encuentra: por defecto apunta a `http://localhost:5678/webhook/insignia`.

## Con Docker Compose (y en el despliegue)

n8n es un servicio más del `docker-compose.yml`. Los pasos 2 a 4 son los mismos, una sola vez: el workflow queda guardado en el volumen `n8n-data`.

- El editor está en http://localhost:5678 de la máquina donde corre el compose. En la VM se entra con un túnel: `ssh -L 5678:localhost:5678 usuario@vm`.
- Las URLs de auth e incentivos que usa el ranking llegan por variables de entorno del contenedor; no hay que editar el workflow.

## A tener en cuenta

- n8n tiene que estar corriendo para que se publiquen las insignias; no hace falta tener el editor abierto.
- El ranking necesita auth (8085) e incentivos (8082) levantados. Para ejecutarlo sin esperar al día 1: `curl -X POST http://localhost:5678/webhook/ranking`.
  En el despliegue: `curl -X POST https://<PUBLIC_HOST>/servicios/ranking` (lo pasa `infra/aws/servicios.sh` al webhook). Volver a correrlo para el mismo mes reemplaza el ranking, no lo duplica.
- El último nodo, **Copia en Google Sheets**, usa una credencial de Google que no viaja en el JSON. Va a fallar en otra máquina; el ranking ya quedó guardado en incentivos antes de ese paso. Se puede desactivar el nodo.
