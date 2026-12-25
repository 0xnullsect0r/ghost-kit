# Effectiveness ratings

**Scale:** 5 = nearly removes that exposure · 4 = large, reliable reduction ·
3 = meaningful but partial · 2 = small or situational · 1 = negligible or
mostly theater · 0 = no effect · ✗ = illegal (US federal and/or CA), not rated.

A rating applies against **mass** collection (see
[threat-model.md](threat-model.md)) unless a row says otherwise. The
evidence and caveats behind each number are in the linked notes. Where two
notes disagreed, this table is the reconciled value, with the reason given.

Legality: **L** = legal in the US and CA · **L\*** = legal with conditions (see notes) · **✗** = illegal.

## Phone and radios ([notes](layers/phone.md))

| Measure | Rating | Cost | Legal |
|---|---|---|---|
| Leave the phone home | 5 | $0 | L |
| Faraday bag, tested (call it, scan it) | 5 | $30–80 | L |
| Faraday bag, untested / cheap | 1 | $5–15 | L |
| GrapheneOS on Pixel | 4 | $300–550 | L |
| Few apps, no location permissions, no ad-supported apps | 4 | $0 | L |
| Ad ID off / tracking off | 3 | $0 | L |
| Wi-Fi/BT scanning off, DNS blocking | 3 | $0–20/yr | L |
| Airplane mode | 3 | $0 | L |
| BLE hygiene (watch, earbuds, car pairing) | 3 | $0 | L |
| Wi-Fi hygiene (forget networks) | 3 | $0 | L |
| Cape (rotating SIM identity) | 3 | $99/mo | L |
| JMP.chat / second number | 3 (number), 0 (location) | ~$5/mo | L |
| Signal | 4 (content), 0 (location) | $0 | L |
| iOS Lockdown Mode | 2 (dragnet), 4 (spyware) | $0 | L |
| LTE-only / 2G off (incl. Android 16 Advanced Protection) | 2 | $0 | L |
| Carrier data-program opt-outs (CPNI, marketing insights) | 2 | $0 | L |
| Silent.link eSIM | 2 (location), 4 (identity) | ~$10–30/GB | L |
| Burner phone, typical use | 2 | $30–100 | L (cash prepaid) |
| Burner phone, strict discipline (never co-located with your phone) | 4 | $30–100 | L |
| Rayhunter (IMSI-catcher detection) | 1 (protection), 3 (awareness) | $20–40 | L |
| Tracker scanning (AirGuard, OS alerts, Ghost Kit's tracker sweep) | 3 vs tags, 0 vs government | $0 | L |
| Jammers | ✗ | — | ✗ 47 USC 302a, 333 |
| Changing your IMEI | ✗ | — | ✗ 18 USC 1029(a)(9) |

## Vehicle and plates ([notes](layers/vehicle.md))

| Measure | Rating | Cost | Legal |
|---|---|---|---|
| Transit / bike / walk for the trip | 4 | low | L |
| Dealer disables the cellular module (DCM/TCU) | 4 (telematics) | $0–200 | L (lose SOS/OTA) |
| Older car with no modem | 4 (telematics), 0 (ALPR) | varies | L |
| Opt out of automaker data sharing | 3 | $0 | L |
| No insurance telematics dongle or app | 3 | possibly higher premium | L |
| Records requests and city-council action against ALPR contracts | 3 | time | L |
| Rideshare / taxi | 2 | $$ | L |
| Route around mapped cameras (Ghost Kit's map, Blindspot) | 2 | $0 | L |
| Plain car, no stickers or racks | 2 | $0 | L |
| Garage parking (vs repo-truck scanning) | 2 | varies | L |
| Toll-transponder shield bag | 2 | $0–10 | L |
| Check your LexisNexis consumer report for driving data | 1 | $0 | L |
| RF detector (Ghost Kit, flock-you) | 1 (avoidance), 3 (mapping) | $10–60 | L (receive-only) |
| Legal plate frame | 0–1 | $10 | L if it covers nothing |
| Plate covers, sprays, tints, IR films | ✗ (1 if they were legal) | — | ✗ CA Veh. Code 5201, 5201.1 |
| Adversarial plate stickers | ✗ | — | ✗ CA 5201.1 (AB 1085, from 2026-01-01) |
| Plate flippers / no plate | ✗ | — | ✗ |
| Disabling TPMS | ✗ / unsafe | — | Don't. 0/5 anyway |

## Face and body ([notes](layers/face.md))

| Measure | Rating | Cost | Legal |
|---|---|---|---|
| Don't post or tag face photos | 4 (face search), 0 (live CCTV) | $0 | L |
| CBP / TSA face-capture opt-out (US citizens) | 4 for that encounter | $0 | L |
| Change outer layers out of camera view | 3 (re-ID), 2 (gait) | $40–100 | L |
| Avoid venues known to use face recognition | 3 | time | L |
| Mask + brim + sunglasses | 3 (face ID), 1 (re-ID) | ~$30 | L\* (mask laws: CA PC 185, NY, Nassau, VA 18.2-422) |
| Balaclava | 3–4 (face ID) | ~$15 | L\* riskiest legally, most conspicuous |
| Face-search opt-outs (Clearview, PimEyes, FaceCheck) | 2–3 | $0 | L |
| Surgical/N95 mask alone | 2 | ~$1 | L\* |
| Brim/hood vs overhead cameras | 2 | ~$20 | L |
| Umbrella | 2 | ~$15 | L |
| IR-reflective glasses (Reflectacles) | 2 (night/IR only) | ~$208 | L |
| IR LED hat / visor | 1–2 | DIY | L |
| Sunglasses alone | 1 | ~$20 | L |
| CV Dazzle makeup | 1 | ~$20 | L |
| Adversarial clothing / patches | 1 | $50–300 | L |

## Money and identity ([notes](layers/money.md))

| Measure | Rating | Cost | Legal |
|---|---|---|---|
| California Safe at Home (if eligible) | 5 | $0 | L |
| CA Delete Act DROP request | 4 (broker dossiers); 2 for ad-tech location data, which often comes from unregistered or exempt sources | $0 | L (CA residents) |
| Freeze all seven files | 4 (fraud), 1 (brokers) | $0 | L |
| Email alias per merchant | 4 | $0–36/yr | L |
| Cash for sensitive purchases | 3 | $0 | L (never structure: 31 USC 5324) |
| Manual people-search opt-outs | 3 | time | L |
| GPC / CCPA opt-out & delete requests | 3 | $0 | L (binding in CA) |
| Venmo / Cash App private | 3 | $0 | L |
| Skip loyalty programs | 3 | lost discounts | L |
| Private mailbox / CMRA | 3 | $10–30/mo | L (Form 1583, real ID) |
| Secondary phone number | 3 | $0–15/mo | L (true subscriber info) |
| Monero | 3 (on-chain), 1 (practical) | fees | L (taxable) |
| Paid removal services (Optery, EasyOptOuts, DeleteMe) | 2–3 | $20–250/yr | L |
| Virtual cards (Privacy.com) | 2 vs merchants, 0 vs government | $0–25/mo | L |
| Store gift card bought with cash | 2 | face value | L |
| LLC / trust ownership of home or car | 2 (CA), 3 (with an anonymous-LLC state) | $70–800+/yr | L (not to evade creditors or tax) |
| Separate accounts | 2 | $0 | L |
| Prescreen opt-out | 2 | $0 | L |
| Pseudonymous loyalty sign-up | 2 | $0 | L\* (no fraud, ToS risk) |
| Bank GLBA sharing opt-out | 1 | $0 | L |
| Reloadable prepaid card | 1 | fees | L |
| Utilities in another person's name | 1 | — | L only if it's true |
| Structuring, fake ID, false statements on KYC/government forms | ✗ | — | ✗ |

## Home and online ([notes](layers/home.md))

| Measure | Rating | Cost | Legal |
|---|---|---|---|
| Smart TV never online | 5 | $0 | L |
| Remove smart speakers | 5 | $0 | L |
| Local-only cameras (Frigate, UniFi local) | 5 | $150–1k | L\* (CA PC 632: audio) |
| Local LLM instead of a cloud chatbot for sensitive topics | 5 | $0+ | L |
| IoT VLAN with no internet | 4 | $0–150 | L |
| Tor Browser / Tails | 4 | $0 | L |
| Mullvad Browser / Brave / Firefox + uBlock Origin | 4 | $0 | L |
| Apple Advanced Data Protection | 4 (not mail/contacts/calendar) | $0 | L |
| Safe at Home / confidential voter status | 4 | $0 | L (eligibility) |
| Paid no-account VPN (Mullvad, cash/Monero) | 3 | €5/mo | L |
| Pi-hole / NextDNS | 3 | $0–40/yr | L |
| Proton / Tuta email | 3 | $0–10/mo | L |
| Ring with E2EE and AI features off | 3 | subscription | L |
| `_nomap` SSID | 2 | $0 | L |
| Smart-meter opt-out | 2 | fee | L |
| Free VPN | 1 (theater) | $0 | L |
| Anti-fingerprint extensions on Chrome | 1 (theater) | $0 | L |
| Hidden SSID | 1 (theater; makes devices probe) | $0 | L |
| Declining Informed Delivery | 1 (USPS images mail anyway) | $0 | L |

## Reconciled conflicts

| Measure | Notes said | Used here | Why |
|---|---|---|---|
| Signal | 4 (phone), 5 (home) | 4 for content, 0 for location | Content is excellent, but an account still ties to a number unless you use usernames *and* a separate number |
| DROP | 2 (phone), 4 (money, home) | split by what it protects | Strong against registered brokers; weak for ad-tech location data |
| GPC | 2 (home), 3 (money) | 3 in CA, 2 elsewhere | Legally binding and enforced in CA only |
