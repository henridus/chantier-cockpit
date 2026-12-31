"""Demo server: `python3 demo/serveur.py [port]`. Standard library only, everything stays in memory.

It serves the fictional data of donnees.py and refuses any write that does not carry the expected X-App-Action header.
Every write is also appended to clics.jsonl, which the emulator test reads."""
import html
import json
import sys
import time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

import donnees

ACTIONS = {"/api/ia": "ia", "/api/pub/qualifier": "pub-qualif", "/api/taches": "tache"}
JOURNAL = Path("clics.jsonl")
ETAT = {"bon": donnees.bon(), "pub": donnees.pub(), "ia": donnees.ia()}


def maintenant():
    return time.strftime("%Y-%m-%dT%H:%M:%S") + time.strftime("%z")[:3] + ":" + time.strftime("%z")[3:]


def lire(chemin):
    return {
        "/api/modules": lambda: donnees.modules(ETAT["pub"], ETAT["bon"]),
        "/api/ia": lambda: ETAT["ia"],
        "/api/pub/qualifier": lambda: ETAT["pub"],
        "/api/mobile/bon": lambda: ETAT["bon"],
        "/api/pub": donnees.pub_releves,
        "/api/pub/suivi": donnees.pub_suivi,
        "/api/campagnes": lambda: {},
        "/android/version.json": lambda: {"versionCode": 0},
    }.get(chemin)


def ecrire(chemin, corps):
    """Returns (status, answer)."""
    if chemin == "/api/pub/qualifier":
        for x in ETAT["pub"]["demandes"]:
            if x["id"] == corps.get("id"):
                x["qualification"] = {"choix": corps.get("choix"), "le": maintenant()}
        ETAT["pub"]["a_qualifier"] = sum(1 for x in ETAT["pub"]["demandes"] if not x["qualification"])
    elif chemin == "/api/taches":
        b = ETAT["bon"]
        for x in b["bon"]:
            if x["cle"] == corps.get("cle"):
                x["fait"] = {"le": maintenant(), "auto": False, "decision": corps.get("decision") or ""} if corps.get("fait") else None
        b["bon"].sort(key=lambda x: (x["fait"] is not None, x["numero"]))
        b["reste"] = sum(1 for x in b["bon"] if not x["fait"])
    else:
        choix, note = corps.get("choix"), str(corps.get("note") or "").strip()
        if choix == "autre" and not note:
            return 400, {"erreur": "écris ton mot avant de l'envoyer"}
        sujet = next((s for s in ETAT["ia"]["brief"]["sujets"] if s["id"] == corps.get("sujet")), None)
        if not sujet:
            return 404, {"erreur": "sujet inconnu"}
        textes = {**ETAT["ia"]["choix"], "autre": "Autre chose", **{o["id"]: o["texte"] for o in sujet["options"]}}
        ETAT["ia"]["decisions"][sujet["id"]] = {"le": maintenant(), "choix": choix, "texte": textes.get(choix, choix), "note": note, "valide": True}
    return 200, {"ok": True}


class Demo(BaseHTTPRequestHandler):
    def repondre(self, code, corps, genre):
        self.send_response(code)
        self.send_header("Content-Type", genre + "; charset=utf-8")
        self.send_header("Content-Length", str(len(corps)))
        self.end_headers()
        self.wfile.write(corps)

    def json(self, code, objet):
        self.repondre(code, json.dumps(objet, ensure_ascii=False).encode(), "application/json")

    def do_GET(self):
        chemin = self.path.split("?")[0]
        source = lire(chemin)
        if source:
            return self.json(200, source())
        if chemin.startswith("/api/"):
            return self.json(404, {"erreur": "inconnu"})
        nom = html.escape(chemin.strip("/").split("/")[-1] or "accueil")
        page = ("<!doctype html><meta name=viewport content='width=device-width'><style>body{font:18px sans-serif;margin:32px;color:#18232d}</style>"
                f"<h1>Page {nom}</h1><p>Page de démonstration servie par le serveur.</p>")
        self.repondre(200, page.encode(), "text/html")

    def do_POST(self):
        chemin = self.path.split("?")[0]
        n = int(self.headers.get("Content-Length") or 0)
        try:
            corps = json.loads(self.rfile.read(n) or b"{}")
        except ValueError:
            corps = {}
        ok = n > 0 and chemin in ACTIONS and self.headers.get("X-App-Action") == ACTIONS[chemin]
        code, reponse = ecrire(chemin, corps) if ok else (403, {"erreur": "demande non reconnue"})
        with JOURNAL.open("a", encoding="utf-8") as f:
            f.write(json.dumps({"chemin": chemin, "corps": corps, "code": code}, ensure_ascii=False) + "\n")
        self.json(code, reponse)


if __name__ == "__main__":
    port = int(sys.argv[1]) if len(sys.argv) > 1 else 8765
    print(f"Demo server on http://localhost:{port} (the emulator sees it as http://10.0.2.2:{port})")
    # localhost only: the emulator reaches it through 10.0.2.2, nobody else on the network can
    ThreadingHTTPServer(("127.0.0.1", port), Demo).serve_forever()
