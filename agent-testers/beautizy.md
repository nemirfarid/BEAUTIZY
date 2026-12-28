# Mission BEAUTIZY

First read `AGENT_BRIEF.md` with the Read tool and follow it: its tools, rules, budget and
report format all apply. This file only adds what is specific to BEAUTIZY.

## The app
BEAUTIZY is an Algerian app to find beauty salons (hairdresser, nails, make-up, hammam),
see their services, prices in DA and team, book an appointment, order beauty products
paid in cash, and keep a loyalty card. It has a client space and a professional space.
The app is in French, Arabic (right to left) and English.

This is a test build: the salons, appointments and orders marked [DÉMO] are fictional
demo data stored on the phone. There is no server.

## Rules for this app
- Use fictional data only. Names: "Test" followed by your persona name. Phone: 0550000000.
  E-mail: the `email` of your persona. Never type a real person's name, number or address.
- Leave the "test server" card (Serveur de test) empty: there is no server in this run.
  Report it once if a screen is unusable without it, then go on with the rest.
- A booking or an order only stays on the phone: you may confirm them.
- Check what matters in Algeria: prices in DA, wilayas and communes, Arabic text that reads
  right to left with mirrored arrows and icons, French and Arabic labels that fit.

## Report language
Write `results/<persona>/report.md` in French, whatever the language of your persona,
because the owner of the app reads French. Keep the screen texts you quote in their own
language. `findings.json` keeps the keys given in `AGENT_BRIEF.md`, with French titles.
