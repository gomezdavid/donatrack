#!/usr/bin/env python3
# Publica infra/aws/servicios.sh por http para que el grupo pueda bajar y subir servicios con un
# curl (probar los flujos donde se cae uno). Corre en la ec2 como servicio de systemd
# (infra/aws/servicios-web.service) y caddy le pasa https://<PUBLIC_HOST>/servicios...
#   GET  /servicios                         estado de cada servicio
#   POST /servicios/<accion>/<servicio>     bajar, subir o reiniciar (servicios.sh valida todo)
# Las acciones van solo por POST: whatsapp abre los links que se mandan para armar la vista previa,
# y un GET que bajara algo se ejecutaria con solo pegar el mensaje.
import os
import subprocess
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

SCRIPT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "servicios.sh")
# la ip de docker0: caddy llega por host.docker.internal y desde internet no se ve (no es 80/443)
HOST = os.environ.get("SERVICIOS_WEB_HOST", "172.17.0.1")
PUERTO = int(os.environ.get("SERVICIOS_WEB_PUERTO", "9300"))


def correr(*args):
    try:
        r = subprocess.run([SCRIPT, *args], stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
                           text=True, timeout=600)
        return r.returncode, r.stdout
    except subprocess.TimeoutExpired:
        return 1, "tardo mas de 10 minutos, fijate el estado\n"


class Handler(BaseHTTPRequestHandler):
    def partes(self):
        p = self.path.split("?", 1)[0].strip("/").split("/")
        return p[1:] if p and p[0] == "servicios" else None

    def responder(self, rc, texto):
        cuerpo = texto.encode()
        self.send_response(200 if rc == 0 else 400)
        self.send_header("Content-Type", "text/plain; charset=utf-8")
        self.send_header("Content-Length", str(len(cuerpo)))
        self.end_headers()
        self.wfile.write(cuerpo)

    def do_GET(self):
        partes = self.partes()
        if partes is None:
            return self.responder(1, "no existe\n")
        if partes in ([], [""], ["estado"]):
            return self.responder(*correr("estado"))
        rc, ayuda = correr("ayuda")
        self.responder(1, "para bajar o subir hay que usar POST (curl -X POST ...)\n\n" + ayuda)

    def do_POST(self):
        partes = self.partes()
        if not partes or len(partes) > 2:
            return self.responder(*correr("ayuda"))
        self.responder(*correr(*partes))

    def log_message(self, formato, *args):
        print("%s %s" % (self.headers.get("X-Forwarded-For", "-"), formato % args), flush=True)


if __name__ == "__main__":
    ThreadingHTTPServer((HOST, PUERTO), Handler).serve_forever()
