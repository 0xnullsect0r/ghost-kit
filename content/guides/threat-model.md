# Ghost Kit threat model

Ghost Kit is about **mass surveillance**: systems that record everyone by
default and let someone search the record later. It is not a plan for
escaping a targeted investigation. If a well-resourced agency has decided to
watch *you*, it will put people and warrants on the problem, and nothing in a
consumer kit holds up against that for long. Be honest with yourself about
which of the two you are facing.

## What we are protecting

| Asset | Example of what leaks |
|---|---|
| **Movement history** | Where you sleep, work, worship and protest, and who you meet. ALPR reads, phone location, transit cards, toll tags |
| **Identity linkage** | Joining "the person on camera 41" to your name, address and accounts |
| **Associations** | Who you're co-located with: phones seen together, cars that travel together |
| **Purchases and finances** | Card data, loyalty programs, bank reports |
| **Communications** | Content and metadata (who, when, where) |
| **Home life** | What's said and watched at home, who visits, when you're there |

## Adversaries

| # | Adversary | Capability | How they get data | Main limits |
|---|---|---|---|---|
| A1 | **Data brokers and ad-tech** | Huge passive collection. Sell to anyone, including government | Apps, SDKs, RTB bidstream, cards, loyalty, public records | Legal duties under CCPA/Delete Act; opt-outs |
| A2 | **Local police with ALPR/CCTV** (Flock, Vigilant, city CCTV, Ring/Axon requests) | Searchable record of vehicle movements across thousands of agencies. Some face recognition | Their own cameras, shared networks, HOA/business cameras | Retention limits and sharing bans in state law (CA SB 34; 2026 laws in WA, OR, CT), audits, budgets |
| A3 | **Federal agencies** (ICE, CBP, FBI, NSA) | Buy broker data. Query ALPR networks through partners. FISA 702 for communications touching foreigners. Subpoenas and warrants | Purchases (A1), sharing (A2), legal process | Law and courts (Carpenter, Chatrie), politics |
| A4 | **Private actors**: stalkers, abusive ex-partners, doxxers, repo companies | Cheap trackers (AirTags), people-search sites, face search (PimEyes), DRN repo-camera data | Public and broker data, physical access to your car or bag | Effort, money, unwanted-tracker alerts on iPhone and Android, stalking and tracking laws |
| A5 | **Platforms**: Google, Apple, Meta, Amazon, carriers | Everything you hand them. Answer legal process | Your accounts and devices | Their policies, E2EE, on-device storage |

**Default assumption:** A1 feeds A2 and A3. Anything a broker can buy, an
agency can buy without a warrant (ODNI 2023 report on commercially available
information). "I'm not interesting to the government" doesn't protect you,
because the data is collected first and searched later.

## Out of scope

* A targeted investigation with physical surveillance, warrants or
  compromised devices (see the targeted-threat notes in each layer for why
  the kit only partly helps)
* Nation-state endpoint exploitation. Use Lockdown Mode or GrapheneOS and keep
  devices updated, but don't expect a kit to stop it
* Anything illegal: jamming, plate obstruction, fake IDs, structuring,
  tampering with other people's equipment. These are both crimes and
  *detection magnets*

## Design principles

1. **Correlation is the enemy, not any one sensor.** One unmasked moment
   (paying with your card, carrying your phone, driving your car) links the
   rest. Measures only count if every layer of a trip is covered.
2. **Blending in beats hiding.** A balaclava, a covered plate or a Faraday-bagged
   phone at a protest stands out. The best measures look like normal behavior:
   transit, cash, a plain jacket, a phone left at home.
3. **Cut collection rather than encrypting what's collected.** An old car with no
   cellular modem beats an opt-out form, and a smart TV that's never online beats
   an ACR setting.
4. **Effort is part of the cost.** A measure you won't keep up is rated by
   what happens when you lapse.
5. **Separate profiles beat one perfect one.** Keep a "normal" life that looks
   ordinary, and a minimal-trace mode for the trips that matter.

## Threat to layer matrix

Each cell rates how much that layer's best legal measures cut exposure to
that adversary (0 = nothing, 5 = nearly eliminates it). The full per-measure
ratings are in [ratings.md](ratings.md).

| Layer ↓ / Adversary → | A1 brokers | A2 local police | A3 federal | A4 private | A5 platforms |
|---|---|---|---|---|---|
| Phone and radios | 4 | 3 | 2 | 4 | 3 |
| Vehicle and plates | 3 (telematics) | 2 (ALPR avoidance is partial) | 2 | 3 | 3 |
| Face and body | 2 | 2 | 1 | 3 (face search) | 2 |
| Money and identity | 3 | 1 | 1 | 4 | 2 |
| Home and online | 4 | 2 | 2 | 3 | 4 |

The lowest cells are where Ghost Kit can't fix things with kit. Those need
law and policy (FISA 702 reform, the Fourth Amendment Is Not For Sale Act,
state ALPR limits). See [legal.md](legal.md).

## Scenarios

**S1. Routine day, minimize broker profiling.** Settings plus opt-outs.
Most of the gain for the least effort: GrapheneOS or locked-down iOS,
DROP/opt-outs, GPC, aliases, freezes, offline TV. See [ratings.md](ratings.md).

**S2. Sensitive trip** (clinic, protest, meeting a source). Leave the phone
home or carry a tested Faraday bag. Go by transit, bike or someone else's
car, with a route planned against mapped ALPRs (Blindspot). Pay
cash and change outer layers. Have no account logins on the trip. A known
ALPR on the only road in is a hard limit, so pick a different way of
getting there.

**S3. Stalker or abuser (A4).** Check for trackers (AirGuard, built-in alerts,
Ghost Kit's tracker sweep) and stalkerware, but make a safety plan before
removing anything, because removal can alert them. Use Safe at Home or
confidential addresses, freezes, and people-search removals. Revoke shared
accounts, Find My and car apps, and split your line off a shared phone plan.
See [living.md](living.md) §4.

**S4. Your car is a sensor.** Opt out of telematics data sharing. Consider a
vehicle without an embedded modem. Check the insurance dongle and the toll
tag. Don't pair your phone to rental cars.
