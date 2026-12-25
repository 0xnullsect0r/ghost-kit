# The Ghost Kit system of living

[ratings.md](ratings.md) scores measures one at a time. This file turns them
into **routines**: what to set up once, what to do every day, what to do for
the trips that matter, and how to keep it up. The ratings in brackets are
from ratings.md. Everything here is legal in the US and California. See
[legal.md](legal.md) for exceptions, such as masks in Virginia.

The core idea: **you run two profiles.** The *ordinary* profile is your
legal-name life: bank, car, phone, address. It is kept lean, so it leaks
as little as a normal life can. The *quiet* profile is how you move when it
matters: phone left home, no car, cash, a plain layer. The second only works
if it never touches the first, and that discipline is the whole system.

---

## 1. One-time setup (a weekend, then about an hour a quarter)

### Phone and radios
- [ ] If you're buying a phone, get a Pixel with **GrapheneOS** [4]. Otherwise lock down what you have.
- [ ] Delete every app you don't need. Remove ad-supported free apps first; they're the location-broker supply chain [4].
- [ ] Location: "while using" only, precise off where possible. Ad ID deleted or reset-and-off [3].
- [ ] Turn off "Wi-Fi scanning" and "Bluetooth scanning" in location settings [3].
- [ ] Forget saved Wi-Fi networks you no longer use [3]. Phones probe for their names.
- [ ] Signal with a **username**, phone number hidden, disappearing messages on by default [4 content].
- [ ] A second number (JMP.chat or prepaid) for merchants, 2FA and anyone you don't know well [3].
- [ ] **Test your Faraday bag**: phone inside, call it, then scan for its Wi-Fi/BLE from another device. Silence on all three means it passes [5 tested / 1 untested].
- [ ] Turn on unknown-tracker alerts. Install **AirGuard** on Android [3 vs tags].

### Vehicle and plates
- [ ] Opt out of data sharing in the automaker's app or privacy portal [3]. Ask the dealer whether they can disable the cellular module and what you'd lose (SOS, OTA) [4].
- [ ] Remove any insurance telematics dongle or app [3].
- [ ] Keep the toll transponder in its shield bag except on toll roads [2].
- [ ] Take off stickers, decals and racks you don't need [2 vs vehicle fingerprint].
- [ ] Do **not** buy plate covers, sprays or "anti-ALPR" films. They're illegal in CA (Veh. Code 5201.1) and don't work [✗].
- [ ] Get your state's camera map: the Map tab in Ghost Kit (or Blindspot) downloads it once and works offline.

### Face and body
- [ ] Audit your face online: delete or untag photos, lock old profiles [4 vs face search].
- [ ] File face-search opt-outs where you're eligible (Clearview, PimEyes, FaceCheck) [2–3].
- [ ] Stock a **swap layer**: two plain, common-colored outer layers and a plain cap. That's the most evidence-backed physical countermeasure [3 vs re-ID].
- [ ] Know your airport rights: US citizens can decline the CBP and TSA face photo [4].

### Money and identity
- [ ] **Freeze seven files**: Equifax, Experian, TransUnion, Innovis, ChexSystems, NCTUE, LexisNexis [4 fraud].
- [ ] **California DROP** request at privacy.ca.gov/drop [4]. Elsewhere, manual opt-outs from the big people-search sites [3].
- [ ] Prescreen opt-out (optoutprescreen.com) [2].
- [ ] Email aliases: a new alias for every merchant and account [4].
- [ ] Venmo / Cash App: set everything private, including past transactions [3].
- [ ] Quit or delete loyalty programs [3].
- [ ] If you qualify: **Safe at Home** [5]. Otherwise consider a private mailbox for accounts that don't need your home address [3].

### Home and online
- [ ] TV **offline**. Stream through a box you control [5].
- [ ] Smart speakers out [5].
- [ ] Router you control. IoT devices on a VLAN with **no internet** [4]. DNS blocking [3].
- [ ] Cameras: local-only (Frigate or another local NVR) [5], **audio off** (CA Penal Code 632).
- [ ] Add `_nomap` to the end of your Wi-Fi name [2].
- [ ] Browser: Firefox or Mullvad Browser + uBlock Origin + GPC [4/3]. Tor Browser for anything sensitive [4].
- [ ] Apple ADP or Android equivalents for backups [4], knowing what they leave out.
- [ ] Sensitive questions go to a **local LLM**, not a cloud chatbot [5].

---

## 2. Daily (the ordinary profile)

| Habit | Why |
|---|---|
| Pay cash for anything that reveals more than you'd like (pharmacy, bookstore, bar) [3] | Card data is sold and subpoenaed. Never split amounts to dodge $10k reporting; that's structuring, a crime |
| Give the second number and an alias, never your real number or main email | Phone numbers and emails are the keys brokers join records on |
| Bluetooth off when you're not using it; leave the smartwatch home on quiet days [3] | Your own devices broadcast stable identifiers that can follow you |
| Don't post photos with location, and don't tag people who didn't ask | It feeds face search and geolocation |
| Decline e-receipts and phone-number lookups at checkout | Both tie purchases to identity |
| Don't connect to unknown Wi-Fi; turn Wi-Fi off when you're away from home | Saved networks and probe requests are trackable |

None of this makes you invisible. It keeps the *ordinary* profile ordinary
and thin, so there's less to join the quiet profile against.

---

## 3. Sensitive-trip protocol (the quiet profile)

For a clinic, a protest, a meeting with a source, a shelter or anything else
you don't want in a database.

**Before**
1. Plan the route at home on a computer, not the phone. Use Blindspot (or Ghost Kit's map) to see the cameras and pick the lowest-exposure option. Write it down or memorize it.
2. Prefer **no car** [4]: transit (paid with cash where possible), bike or walking. If you must drive, accept that the plate will probably be read somewhere. Unmapped and mobile ALPRs exist.
3. Bring cash. Leave the cards home, or keep them in the bag and don't use them.

**Phone**
4. Leave it home [5]. Second best: switch it off and put it in a *tested* Faraday bag **before you leave home** [5]. Bagging it at the destination creates a suspicious gap exactly where you are.
5. If you need a phone there, use a separate device that has *never* been on with your main phone or at your home, paid for in cash. A burner used carelessly is 2/5 and a disciplined one is 4/5. See the phone notes for why co-location undoes it.

**Body**
6. Leave in your ordinary outer layer and change into the plain swap layer out of camera view, such as a restroom stall or a car [3]. Change back before you go home.
7. A mask, brim and sunglasses help against face ID [3] *where masks are legal*. They don't help against re-ID by clothing and gait. In Virginia, masking to conceal identity is a felony.

**During and after**
8. No logins, no check-ins, no photos, no card payments.
9. Don't talk about it on cloud platforms. Use Signal with disappearing messages, or nothing.
10. Don't post about it later. Later posts get time-matched to the day's footage.

**Know the limits.** This is about the mass dragnet: ALPR networks, broker
location data, retail and city cameras. If you're individually targeted
with physical surveillance or warrants, this protocol slows things down but
won't stop them.

---

## 4. If someone is tracking *you* (stalker, abuser, doxxer)

1. **Sweep**: your phone's own alerts first. iPhones (iOS 17.5 and later) and Android phones ("Unknown tracker alerts" in Settings, usually under Safety & emergency, which also has a manual scan) both warn about AirTags, Find Hub tags and other trackers that follow the shared Apple-Google standard. Add AirGuard on Android and Ghost Kit's tracker sweep for AirTags, Tile, SmartTag and Find Hub tags. Physically check the car (wheel wells, bumpers, OBD port) and your bags.
2. **Before you remove anything**, think about safety. Disabling a tracker or stalkerware can tip off the person watching you. If they could get violent, make a plan with an advocate first. Photograph what you find and keep it as evidence.
3. **Phone and accounts**: change passwords from a clean device. Review Google and Apple "Find My", family sharing, location sharing, and any linked car or smart-home apps. Remove devices you don't recognize. Check for stalkerware (stopstalkerware.org has guides). If you share a phone plan with the person, federal law (the Safe Connections Act) lets you split your line off within two business days, without their consent.
4. **Car**: remove the person from the car's app and connected services. In California, a driver with a restraining order or other proof of possession can make the automaker cut another person's remote access (SB 1394).
5. **Address**: apply for **Safe at Home** (CA) [5]. File people-search removals and the DROP request [4]. Freeze your credit [4].
6. **Get help**: a local DV advocate, or the National DV Hotline: call 1-800-799-7233, text START to 88788, or chat at thehotline.org. They do safety planning, including tech safety. Placing a tracker on someone without consent is a crime in California and many other states ([legal.md](legal.md)), so report it to the police too.

---

## 5. Maintenance

| How often | Task |
|---|---|
| Monthly | Let Ghost Kit refresh the camera map (it does by itself when online); check that the Faraday bag still passes |
| Quarterly | Re-check app permissions; search your own name on the big people-search sites; prune email aliases |
| Every 45 days, 30 from 2027 (automatic) | CA DROP reprocesses for you. Check its status page |
| Yearly | Re-file opt-outs that expire, confirm the credit freezes are still on, re-read legal.md for law changes |
| On any new device | Before first use: bring it up to the baseline and keep it off your home Wi-Fi until it's configured |

---

## 6. What the system can't fix

The carrier knows where your phone is when it's on. Banks report large cash
transactions. A car you must drive will be read by plate readers. Agencies
can buy what brokers sell. These are fixed by **policy**: warrant
requirements for FISA 702 queries, the Fourth Amendment Is Not For Sale Act,
ALPR retention limits and local contracts. Public-records requests and city
council testimony have ended Flock contracts in several cities. They rate
higher than most gadgets [3].
