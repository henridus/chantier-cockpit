# Chantier Cockpit

**An Android cockpit for a small building company. It opens on what is urgent, who to call, and what the AI agents propose. You decide with one tap.**

<p>
  <img src="docs/01-home.png" width="24%" alt="Home screen: urgent items, today's list and pending decisions">
  <img src="docs/03-prospection.png" width="24%" alt="Today's list of people to call and tenders to decide on">
  <img src="docs/05-decision-made.png" width="24%" alt="A subject prepared by the AI agents, with buttons to answer">
  <img src="docs/06-ads.png" width="24%" alt="What each ad channel costs and brings in">
</p>

I run a building company. The CRM, the ads and the AI agents each had their own screen, and none of them fitted in a pocket on a site. This app puts the few things that need me on one phone screen.

This is the public version of the app I use. The code comes from the real one; every company, person and amount you see here is invented. The interface is in French.

## What it does

- **Urgent first.** Red is only for what cannot wait. You get one notification for each new urgent item, and it goes away once the item is done.
- **Today's list.** Who to call, who to write to, which tender to decide on. Calling takes one tap.
- **Decisions.** The agents prepare a subject, say whether they agree, and give their reasons. You tap an answer or write your own. Nothing is sent without your tap.
- **Ads.** What Google, Facebook and ChatGPT ads cost, and which leads became real jobs.
- **Phone or foldable.** One column on a phone, two on an unfolded screen, light and dark.

<p>
  <img src="docs/13-unfolded.png" width="58%" alt="Home on an unfolded screen, in two columns">
  <img src="docs/12-decisions-dark.png" width="28%" alt="Decisions in dark mode">
</p>

## Try it

You need Python 3, JDK 17, the Android SDK and an Android emulator.

```bash
git clone https://github.com/henridus/chantier-cockpit
cd chantier-cockpit
python3 demo/serveur.py          # terminal 1: the demo server, no dependency
./gradlew installDebug           # terminal 2: builds the app and installs it in the running emulator
```

The app looks for the demo server at `http://10.0.2.2:8765`, which is your own computer as the emulator sees it.

## Connect it to your own server

The app has no database and no account. It reads a few JSON routes and posts your taps back. [`demo/serveur.py`](demo/serveur.py) is the whole contract, and [`demo/donnees.py`](demo/donnees.py) shows the shape of each answer.

| Route | What it holds |
|---|---|
| `GET /api/modules` | the tiles, with what is urgent in each |
| `GET /api/mobile/bon` | today's list and the week |
| `GET /api/ia` | the subjects prepared by the agents, and your answers |
| `GET /api/pub`, `/api/pub/suivi`, `/api/pub/qualifier` | ad figures, advice and leads |
| `POST /api/taches`, `/api/ia`, `/api/pub/qualifier` | your taps |

Set the address in the app's settings. Two things to know before using it for real:

- **Use HTTPS.** Plain HTTP is only allowed towards the demo server.
- **Add your own sign-in.** The `X-App-Action` header stops accidental writes. It is not a password.

## How it is tested

Every push builds the app, starts a virtual phone, taps through the screens and checks that each tap reached the server. The screenshots on this page come from that run: see [`demo/essai.sh`](demo/essai.sh).

## Built with

Kotlin, Jetpack Compose and WorkManager. The demo server uses only the Python standard library.

## Licence

Code: [MIT](LICENSE). Montserrat font: [SIL Open Font License 1.1](LICENSE-MONTSERRAT.txt).
