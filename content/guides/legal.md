# Legal notes (US federal and California)

**Not legal advice.** This is a map of the lines current as of
2026-12-25, with sources in the per-layer notes. Laws change, and local
ordinances vary. If you're in doubt, ask a lawyer, or the ACLU or EFF in
your state.

## 1. Don't do these (crimes, and they get you noticed)

| Action | Law | Notes |
|---|---|---|
| Jamming cell, GPS, Wi-Fi or Bluetooth | 47 U.S.C. 302a(b), 333, 501 | No consumer exception. It also blocks 911 for the people around you |
| Covering, coating, tinting or flipping a license plate, or using any product that stops ALPRs reading it | CA Veh. Code 5201, **5201.1** (amended by **AB 1085**, from 2026-01-01: $250 per violation for drivers, $1,000 per item to sell or make) | This applies even if a person can still read the plate. Most states have similar laws |
| Driving without plates / with a fake or swapped plate | CA Veh. Code 5200 ff., 4462 ff. | |
| Changing a phone's IMEI | 18 U.S.C. 1029(a)(9) | Up to 15 years |
| Splitting cash deposits or withdrawals to stay under $10k | 31 U.S.C. 5324 (structuring) | **A crime even with clean money.** Transact normally; a CTR is not an accusation |
| False name, SSN or address on bank, KYC, credit, tax, DMV, USPS 1583 or government forms | 18 U.S.C. 1001, 1014, 1028, 1344; CA Penal Code 529, 530.5 | Use your true legal name on every official or financial form |
| Intercepting cellular or encrypted traffic, or running a fake base station | 18 U.S.C. 2511; 47 U.S.C. 301, 333 | Receive-only scanning of open beacons and advertisements is different (§3) |
| Tampering with, blinding (lasers, IR floodlights) or damaging cameras | State vandalism and interference laws; 18 U.S.C. 1361 for federal property | |
| Masking **during a crime** | CA Penal Code 185; NY FY2026 budget offense (Class B misdemeanor) | See §2 for states where masking itself is restricted |

## 2. Masks and face coverings

| Jurisdiction | Rule |
|---|---|
| **California** | PC 185 applies only to wearing a mask *in the commission of a public offense* or to escape after one. An ordinary mask in public is legal. SB 627 (officer mask ban) applies to officers, and its application to federal agents is enjoined |
| **New York State** | The old anti-mask law (PL 240.35(4)) was repealed in 2020. The 2025 budget added a Class B misdemeanor for masking while committing or fleeing a Class A misdemeanor or higher; it can't be charged on its own. (The statute section number is unconfirmed.) |
| **Nassau County, NY** | Mask Transparency Act (2024): a misdemeanor to conceal identity in public, with health and religious exceptions. A challenge was dismissed for lack of standing |
| **Virginia** | Va. Code 18.2-422: masking in public **with intent to conceal identity** is a **Class 6 felony** for anyone over 16. The medical exception requires a physician's advice. **Don't rely on a mask in Virginia** |
| **North Carolina** | 2024 law: the health exception covers only medical or surgical-grade masks, there is a sentencing enhancement for masking during a crime, and you may have to remove it on an officer's request |
| **Georgia** | O.C.G.A. 16-11-38, narrowed by *State v. Miller* to masking that causes reasonable fear of intimidation |
| **Alabama** | §13A-11-9(a)(4); current text unconfirmed, so treat masking as risky |

## 3. Detection, scanning and mapping (what Ghost Kit does)

* **Passive reception** of Wi-Fi beacons and probe requests and BLE
  advertisements is legal. They are broadcast, unencrypted and "readily
  accessible" (18 U.S.C. 2511(2)(g)). Ghost Kit never transmits, connects,
  decrypts or deauthenticates.
* **Mapping cameras** visible from public places and publishing their
  locations is legal and is protected expression. OSM data is ODbL.
* **Photographing cameras** from public places is legal. Don't trespass to
  reach a pole, and don't touch the equipment.
* Some ALPRs and Raven units reportedly expose unauthenticated BLE services.
  **Connecting to or reading them** may violate the CFAA (18 U.S.C. 1030)
  or CA Penal Code 502. Ghost Kit only reads advertisements.
* **Drone Remote ID** is meant to be received by the public. The FAA rule
  (14 CFR Part 89, fully enforced since 2024-03-16) has drones broadcast
  their serial number, position and the control-station or take-off location
  over Bluetooth and Wi-Fi so ordinary phones can pick it up. Only the FAA
  (and police who ask it) can match a serial number to the owner. Receiving
  is fine; jamming, spoofing or "taking down" a drone is a federal crime
  (18 U.S.C. 32; 47 U.S.C. 333).
* **Tracking a person** is the line on the other side. Putting a tracker on
  someone's car or bag without consent is a crime in California (PC 637.7)
  and can be stalking under PC 646.9 and federal law (18 U.S.C. 2261A). Many
  other states have similar laws, so treat it as a crime everywhere. Finding a
  tracker on your own car or bag and keeping it as evidence is fine; give it
  to the police rather than destroying it.

## 4. Your rights and leverage (California)

| Law | What it gives you |
|---|---|
| **CCPA/CPRA** (Civ. Code 1798.100 ff.) | Rights to know, delete, correct, opt out of sale and sharing, and limit sensitive data (including biometrics and precise geolocation). **GPC is binding** (11 CCR 7025), with fines against Honda, Todd Snyder, Healthline and Sephora |
| **Delete Act** (SB 362, Civ. Code 1798.99.80 ff.) | **DROP**: one deletion request to every registered broker. Processing has been required since 2026-08-01 and must be repeated every 45 days; **AB 883 (2026) shortens that to 30 days from 2027-01-01**. Audits from 2028 |
| **SB 923** (2026, ch. 482) | Extends CCPA deletion to data collected "from or about" you, including from third parties, effective 2027-01-01. Online-only businesses must offer a web form, not just an email address |
| **AB 2561** (2026) | An operating system or app may not change a privacy setting you chose without your consent (with exceptions) |
| **AB 566** (2025) | Every browser must offer an opt-out signal from 2027-01-01 |
| **ALPR law, SB 34** (Civ. Code 1798.90.5–.55) | Every operator, private ones included, must publish a usage and privacy policy. **Private right of action, $2,500 minimum** (.54). Public agencies may share only with other public agencies (.55); the AG reads that as **no out-of-state or federal sharing** (Bulletin 2023-DLE-06; *People v. City of El Cajon* is pending) |
| **CalECPA** (PC 1546 ff., SB 178) | California government needs a warrant for electronic information, including location. It doesn't bind federal agents or stop data *purchases*; *People v. Meza* (2023) shows its limits |
| **CHP plate data** (Veh. Code 2413) | 60-day retention, no sale, sharing with law enforcement only |
| **FasTrak** (Sts. & Hy. Code 31490) | Warrant requirement and retention limits on toll data |
| **Digital plates** (Veh. Code 4854, AB 3138) | Location tracking allowed on any vehicle from 2027-01-01, but there must be an in-car off switch that needs no login |
| **DMV** (Veh. Code 1808.21; federal DPPA 18 U.S.C. 2721) | Home addresses are confidential, with broad exceptions (police, insurers, towing/repo) |
| **Safe at Home** (Gov. Code 6205 ff.) | A substitute address for survivors of DV, stalking or sexual assault, reproductive health workers and others; also gives confidential voter status |
| **Penal Code 632** | All-party consent to record confidential conversations. **Turn off audio on doorbell and outdoor cameras** |
| **Civil Code 1708.8** | Invasion of privacy by intrusion or "enhancing devices". Covers neighbors' cameras aimed into your home |
| **Pub. Util. Code 8380** | Limits on utilities sharing smart-meter data; a warrant or subpoena is required only for immigration authorities |
| **CA Constitution Art. I §1** | Privacy is an inalienable right, enforceable against private parties (*Hill v. NCAA*) |

Bills that **failed**: AB 1355 (location data sale ban; failed February
2026), AB 1542 (sensitive data sale ban, vetoed September 2026), SB 274 (ALPR
60-day retention cap, vetoed October 2025), SB 1013 (ALPR warrant and
sharing limits; passed the Senate, never got an Assembly vote at the end of the 2026 session).
No statewide retention cap applies to local ALPR data.

## 5. Federal picture (as of 2026-12-25)

* **Fourth Amendment:** *Jones* (2012; GPS tracker = search) and *Carpenter*
  (2018; 7+ days of historical cell location = search). *Chatrie v. United
  States* (2026): a geofence-warrant demand for Google Location History is a
  search (remanded for the 4th Circuit to decide whether the warrant was
  reasonable). **No federal appellate court has held
  an ALPR network to be a search.** *Schmidt v. Norfolk* lost at summary
  judgment (2026-01-27); the 4th Circuit hears argument 2027-01-26.
* **FISA 702:** the statute **lapsed on 2026-06-12**, and collection carried
  on under FISC certifications good until about March 2027. In December 2026
  Congress passed a short extension to **2027-06-17** (House 333-88, Senate
  73-25 on 2026-12-20) with **no warrant requirement** for US-person queries;
  check that it was signed. The fight resumes before June. The political
  lever: support reauthorization only with a warrant requirement.
* **Fourth Amendment Is Not For Sale Act:** passed the House in 2024; not enacted.
* **FTC:** orders against X-Mode, InMarket, Kochava (settled May 2026),
  Gravy/Venntel and Mobilewalla limit some sales of sensitive location data,
  **but carve out law enforcement and national security**. The GM/OnStar
  order (final January 2026) bans selling driving data to consumer reporting
  agencies for 5 years. The Rite Aid order (2024) bans its face recognition use.
* **FCC:** the Supreme Court upheld the 2024 fines on carriers that sold
  customers' real-time location (*FCC v. AT&T* / *Verizon v. FCC*, 2026-06-04,
  8-1).
* **Corporate Transparency Act:** domestic companies are exempt from BOI
  reporting under FinCEN's final rule (August 2026).
* **Airports:** US citizens can decline the CBP biometric photo and TSA
  facial comparison and ask for a manual document check. Since 2025-12-26,
  CBP photographs all non-citizens.

## 6. Other useful state laws

| State | Law |
|---|---|
| Illinois | BIPA (consent for biometrics, private right of action). 2023 ALPR law bars sharing for immigration or abortion enforcement |
| Washington | ESSB 6002 (2026, RCW 10.130): agency ALPR data purged after **21 days**, no immigration use, no sharing outside Washington agencies without legal process, private right of action |
| Oregon | SB 1516 (2026): **30-day** retention, every search logged, limits on out-of-state searches, suits against vendors who sell the data |
| Connecticut | SB 397 (2026, reportedly from 2026-10-01): 21-day retention unless needed for an investigation |
| New Mexico | SB 40 (2026): no ALPR sharing for immigration or reproductive-care investigations |
| Texas | CUBI (AG-enforced biometrics law). Transp. Code 504.945 bans plate obscuring |
| New Hampshire | RSA 261:75-b: plate reads purged within **3 minutes** unless there's a hit |
| Maine | 29-A §2117-A: ALPR limited to a few agencies, 21-day storage |
| Minnesota | §13.824: 60-day destruction, audits |
| Virginia | 2025 ALPR law: limited uses, 21-day purge |
| New York City | Biometric signage law (Admin. Code 22-1201) |
| Portland, OR | Private-sector face recognition ban in public accommodations |
