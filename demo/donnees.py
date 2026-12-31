"""Fictional data for the demo server. Every company, person, amount and tender below is invented.
Dates are computed from today, so the demo never looks out of date."""
from datetime import date, datetime, timedelta

JOURS = ["lun.", "mar.", "mer.", "jeu.", "ven.", "sam.", "dim."]
JOURS_LONGS = ["Lundi", "Mardi", "Mercredi", "Jeudi", "Vendredi", "Samedi", "Dimanche"]
MOIS = ["janv.", "févr.", "mars", "avr.", "mai", "juin", "juil.", "août", "sept.", "oct.", "nov.", "déc."]
MOIS_LONGS = ["janvier", "février", "mars", "avril", "mai", "juin", "juillet", "août", "septembre", "octobre", "novembre", "décembre"]


def jour(n=0):
    return (date.today() + timedelta(days=n)).isoformat()


def moment(n=0, heure="07:30"):
    return datetime.fromisoformat(jour(n) + "T" + heure + ":00").astimezone().isoformat()


def lisible(n):
    d = date.today() + timedelta(days=n)
    return f"{d.day} {MOIS[d.month - 1]}"


def bon():
    def appel(num, cle, titre, pourquoi, meta, tel=None):
        return {"type": "appel", "cle": "ecrire:" + cle, "numero": num, "fait": None, "titre": titre, "titre_tache": titre,
                "pourquoi": pourquoi, "meta": meta, "ecrire": "/mail/" + cle,
                "telephone": {"affiche": tel, "lien": "+41" + tel.replace(" ", "")[1:]} if tel else None}

    def appel_offres(num, ref, titre, questions, remise):
        return {"type": "decider", "cle": "decider:" + ref, "numero": num, "fait": None,
                "titre": f"Appel d'offres {ref} : {titre}", "titre_tache": f"Appel d'offres {ref}",
                "pourquoi": "Décider si on répond : la visite est faite, le dossier est complet.",
                "questions": questions, "remise": remise}

    lignes = [
        appel(1, "exemple-1", "Atelier Exemple SA", "A cliqué sur le mail de la semaine passée : à relancer aujourd'hui.", "Architectes, moyenne entreprise", "022 000 00 01"),
        appel(2, "exemple-2", "Régie Modèle Sàrl", "Demande un prix pour un drainage de jardin.", "Régies, petite entreprise", "022 000 00 02"),
        appel_offres(3, "D-1001", "aménagement extérieur d'une école", jour(3), jour(12) + "T11:00"),
        appel(4, "exemple-3", "Sanitaire Fictif SA", "Nouveau contact, site web et téléphone vérifiés.", "Sanitaires, petite entreprise", "022 000 00 03"),
        appel_offres(5, "D-1002", "remplacement d'un collecteur", jour(9), jour(24) + "T16:00"),
    ]
    lundi = date.today().weekday()
    semaine = []
    for i in range(7):
        ecart = i - lundi
        d = date.today() + timedelta(days=ecart)
        items = []
        if ecart == 0:
            items = [{"cote": "nous", "titre": f"{len(lignes)} choses dans la liste ci-dessus"}]
        elif ecart == 1:
            items = [{"cote": "propose", "titre": "Relancer deux régies", "noms": ["Régie Modèle Sàrl", "Régie Témoin SA"]}]
        elif ecart == 3:
            items = [{"cote": "eux", "titre": "Dernier jour pour les questions · D-1001", "sous": "Aménagement extérieur d'une école"}]
        semaine.append({"iso": d.isoformat(), "jour": JOURS[i], "date": f"{d.day} {MOIS[d.month - 1]}", "aujourdhui": ecart == 0,
                        "passe": ecart < 0, "ouvrable": i < 5, "items": items})
    a = date.today()
    return {"jour": jour(), "titre": f"{JOURS_LONGS[a.weekday()]} {a.day} {MOIS_LONGS[a.month - 1]}", "bon": lignes, "reste": len(lignes),
            "semaine": semaine, "chiffres": {"prospects": 240, "cliques": 12, "nouveaux_7j": 9}, "donnees_le": moment(0, "06:00")}


def pub():
    def demande(canal, nom, campagne, rang, sur, detail, fenetre=None):
        return {"id": f"{canal}:{rang}", "canal": canal, "canal_nom": nom, "campagne": campagne, "rang": rang, "sur": sur,
                "detail": detail, "releve_le": moment(0, "06:10"), "qualification": None, "fenetre": fenetre}
    return {"demandes": [
        demande("google", "Google Ads", "Demo - Terrassement", 1, 1, "Un appel compté par Google sur les 30 derniers jours.", {"du": jour(-30), "au": jour(-1)}),
        demande("meta", "Facebook et Instagram", "Demo - Humidité", 1, 2, "Formulaire rempli depuis l'annonce « Cave »."),
        demande("meta", "Facebook et Instagram", "Demo - Humidité", 2, 2, "Formulaire rempli depuis l'annonce « Fuite »."),
    ], "a_qualifier": 3, "alertes": ["Facebook : une annonce de démonstration attend une vérification du compte."]}


def pub_releves():
    def camp(nom, statut, budget, depense, clics, demandes):
        return {"nom": nom, "statut": statut, "budget_jour_chf": budget, "depense_30j_chf": depense, "clics_30j": clics, "demandes_30j": demandes}
    return {"google": {"periodes": {"30_derniers_jours": {"depense_chf": 300.0, "clics": 120, "demandes": 6.0}},
                       "campagnes": [camp("Demo - Terrassement", "ENABLED", 8.0, 200.0, 80, 4.0), camp("Demo - Démolition", "ENABLED", 5.0, 100.0, 40, 2.0),
                                     camp("Demo - Piscines", "PAUSED", 4.0, 0.0, 0, 0.0)]},
            "meta": {"statut": "ACTIVE", "verdict": "POURSUITE", "plafond_chf": 400.0, "fenetre_jours": 21, "depense_chf": 150.0,
                     "periodes": {"30_derniers_jours": {"depense_chf": 150.0, "clics": 210, "demandes": 5.0}},
                     "annonces": [{"nom": "Cave", "statut": "ACTIVE", "30j": {"depense_chf": 90.0, "clics": 130, "demandes": 3.0}},
                                  {"nom": "Fuite", "statut": "ACTIVE", "30j": {"depense_chf": 60.0, "clics": 80, "demandes": 2.0}}]},
            "chatgpt": {"campagne": "Demo - Test", "verdict": "FIN_BUDGET", "budget_restant_chf": 0.0, "depense_chf": 50.0, "clics": 20, "demandes": 0.0,
                        "periodes": {"30_derniers_jours": {"depense_chf": 50.0, "clics": 20, "demandes": 0.0}}}}


def pub_suivi():
    return {"conseils": [
        {"id": "c1", "le": jour(), "canal": "google", "campagne": "Demo - Terrassement", "niveau": "decision", "par": "Agent pub", "etat": "ouvert",
         "action": "Passer de 8 à 10 CHF par jour ?", "raison": "4 demandes pour 200 CHF : 50 CHF par demande, sous l'objectif de 60 CHF.", "preuve": "Relevé Google de démonstration"},
        {"id": "c2", "le": jour(-1), "canal": "chatgpt", "campagne": "Demo - Test", "niveau": "info", "par": "Agent pub", "etat": "ouvert",
         "action": "Le test ChatGPT est fini, sans demande", "raison": "50 CHF dépensés, 20 clics, aucune demande.", "preuve": "Relevé de démonstration"},
    ], "arret": {"pose": False}}


def ia():
    def avis(qui, texte, verdict):
        return {"qui": qui, "texte": texte, "verdict": verdict}
    return {"brief": {"genere_le": moment(0, "00:05"), "par": "l'agent pilote",
        "resume": "Rien ne brûle. Une échéance approche et une campagne marche mieux que prévu.",
        "sujets": [
            {"id": "budget-terrassement", "titre": "Augmenter la campagne Terrassement ?", "urgence": "haute", "categorie": "Publicité", "responsable": "l'agent pub",
             "attend_reponse": True, "depuis": jour(-1), "resume": "Elle ramène 4 demandes pour 200 CHF. Le budget est atteint chaque jour vers midi.",
             "recommandation": "Passer à 10 CHF par jour pendant deux semaines, puis comparer.",
             "options": [{"id": "opt1", "texte": "Oui, 10 CHF par jour"}, {"id": "opt2", "texte": "Garder 8 CHF"}],
             "avis": [avis("Agent pub", "50 CHF par demande : sous l'objectif.", "pour"), avis("Agent finances", "D'accord si on s'arrête après deux semaines.", "mitige"),
                      avis("Agent planning", "L'équipe est déjà complète ce mois-ci.", "contre")],
             "detail": ["Budget actuel : 8 CHF par jour.", "Coût maximum du test : 140 CHF."], "preuve": "relevé de démonstration"},
            {"id": "relances", "titre": "Relancer les régies chaque mardi", "urgence": "normale", "categorie": "Prospection", "responsable": "l'agent prospection",
             "attend_reponse": True, "depuis": jour(-2), "resume": "Le mardi matin, elles répondent deux fois plus.",
             "recommandation": "Préparer les mails le lundi soir. Tu les relis et tu les envoies toi-même.",
             "options": [{"id": "opt1", "texte": "Oui, prépare-les"}],
             "avis": [avis("Agent prospection", "Prêt pour mardi.", "pour")], "detail": []},
            {"id": "sauvegarde", "titre": "La sauvegarde de nuit est passée", "urgence": "info", "categorie": "Machine", "responsable": "l'agent machine",
             "attend_reponse": False, "depuis": jour(), "resume": "Copie complète et relue.", "options": [], "avis": [], "detail": []},
        ]}, "decisions": {},
        "choix": {"ok": "D'accord, fais-le", "agent": "Confie-le à un agent", "moi": "Je m'en occupe", "plus_tard": "Plus tard", "abandon": "Laisse tomber"},
        "demandes_agents": {"lu": True, "le": moment(0, "06:00"), "total": 1, "liste": [
            {"id": "d1", "titre": "Renouveler l'accès au calendrier", "quoi": "L'agent planning ne lit plus le calendrier de démonstration.",
             "geste": "Ouvrir les réglages et le reconnecter.", "depuis": jour(-1), "urgence": "elevee"}]}}


def modules(etat_pub, etat_bon):
    """Badges follow what is really left to do."""
    reste = [x["id"] for x in etat_pub["demandes"] if not x["qualification"]]
    offres = [x for x in etat_bon["bon"] if x["type"] == "decider" and not x["fait"] and x["questions"] <= jour(7)]
    def m(id, nom, resume, url, urgent=None, attente=None):
        return {"id": id, "nom": nom, "resume": resume, "url": url, "urgent": urgent, "attente": attente}
    return {"modules": [
        m("prospection", "Prospection", "Trouver des chantiers et des clients", "/", {"n": len(offres), "texte": f"{len(offres)} appel d'offres à décider avant le {lisible(3)}",
          "ids": [x["cle"] for x in offres]} if offres else None),
        m("pub", "Publicité", "Google, Facebook, ChatGPT", "/", {"n": len(reste), "texte": f"{len(reste)} demande{'s' if len(reste) > 1 else ''} à qualifier", "ids": reste} if reste else None),
        m("ia", "Décisions", "Ce que les agents te proposent", "/", None, {"n": 2, "texte": "2 décisions à prendre"}),
        m("gestion", "Gestion", "Devis, factures et chantiers", "/page/gestion"),
        m("clients", "Clients", "Le carnet d'adresses", "/page/clients"),
        m("mails", "Mails", "Les brouillons préparés", "/page/mails"),
        m("machines", "Machines", "L'état des serveurs", "/page/machines"),
        m("notes", "Notes", "La mémoire de l'équipe", "/page/notes"),
    ]}
