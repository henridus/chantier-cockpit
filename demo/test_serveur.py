"""`python3 demo/test_serveur.py`: the demo server's rules, without a phone."""
import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import serveur


class Regles(unittest.TestCase):
    def test_every_source_answers(self):
        for c in ["/api/modules", "/api/ia", "/api/pub/qualifier", "/api/mobile/bon", "/api/pub", "/api/pub/suivi", "/android/version.json"]:
            self.assertIsInstance(serveur.lire(c)(), dict, c)

    def test_qualifying_a_lead_lowers_the_badge(self):
        avant = serveur.ETAT["pub"]["a_qualifier"]
        serveur.ecrire("/api/pub/qualifier", {"id": "google:1", "choix": "chantier"})
        self.assertEqual(serveur.ETAT["pub"]["a_qualifier"], avant - 1)
        pub = next(m for m in serveur.lire("/api/modules")()["modules"] if m["id"] == "pub")
        self.assertEqual(pub["urgent"]["n"], avant - 1)

    def test_a_task_can_be_done_then_undone(self):
        for fait in (True, False):
            serveur.ecrire("/api/taches", {"cle": "ecrire:exemple-1", "fait": fait})
            x = next(x for x in serveur.ETAT["bon"]["bon"] if x["cle"] == "ecrire:exemple-1")
            self.assertEqual(x["fait"] is not None, fait)

    def test_an_empty_free_text_is_refused(self):
        self.assertEqual(serveur.ecrire("/api/ia", {"sujet": "relances", "choix": "autre", "note": " "})[0], 400)

    def test_a_decision_is_kept(self):
        serveur.ecrire("/api/ia", {"sujet": "relances", "choix": "opt1"})
        self.assertEqual(serveur.ETAT["ia"]["decisions"]["relances"]["texte"], "Oui, prépare-les")


if __name__ == "__main__":
    unittest.main()
