# Vehicle layer: ALPR and car tracking — research notes

*Researched 2026-12-12. Every claim has a URL. Where a claim comes from one secondary source, memory, or a vendor's own marketing, it is flagged. Items marked "unconfirmed" were not checked against a primary source. A fact-check pass on 2026-12-12 resolved the legal items it could reach, and a refresh on 2026-12-25 closed several open items; see the verification log in §7.*

---

## 0. Bottom line (for the guide's intro)

- If you drive a plated car on public roads in a US metro, assume an ALPR network logs it. Reads go to **Flock Safety** (the largest fixed network), **Motorola/Vigilant** (police LEARN plus the commercial **DRN** repo-truck data), **Axon** (in-car Fleet 3, and fixed cameras as cities leave Flock), **Genetec**, **Leonardo/ELSAG**, **Neology/PIPS** and **Rekor**.
- **None of the legal "plate-hiding" products work well, and the ones that might work are illegal in California.** Since 1 Jan 2026 (AB 1085, signed 1 Oct 2025), CA Vehicle Code 5201.1(b) bans *driving with* any product that obscures a plate from visual or electronic reading, not just selling one ($250 per violation) ([carscoops](https://www.carscoops.com/2026/01/california-license-plate-device-ban-ab-1085/), [5201.1 text](https://california.public.law/codes/vehicle_code_section_5201.1)). Flock also sells "Vehicle Fingerprint", which finds cars with no readable plate by make, color, decals and accessories ([Flock](https://flocksafety.com/book-a-demo-v5)).
- What actually helps is **not being in the car**: transit, bike or walking for sensitive trips, plus route choice informed by the crowdsourced maps. Then work the **legal and policy layer**: CA SB 34 limits on sharing, records requests, and city-council votes on contracts.
- **The car itself is a second tracker.** Telematics (OnStar, Toyota DCM and others) sold driving data to insurers via LexisNexis and Verisk ([FTC GM order](https://ftc.gov/news-events/news/press-releases/2026/01/ftc-finalizes-order-settling-allegations-gm-onstar-collected-sold-geolocation-data-without-consumers)). Tire-pressure sensors broadcast fixed unencrypted IDs that $100 receivers can log ([IMDEA](https://networks.imdea.org/your-cars-tire-sensors-could-be-used-to-track-you/)).

---

## 1. ALPR vendors deployed in the US

### 1.1 Flock Safety (largest US fixed ALPR network)

**Products**
- **Falcon** was the flagship fixed LPR camera. It is solar-capable, motion-activated, uploads over LTE and is marketed as "infrastructure free" ([Flock Falcon blog](https://www.flocksafety.com/blog/ow-your-agency-can-benefit-from-the-flock-safety-falcon-camera)).
- **Current names (December 2026):** Flock's LPR page no longer uses the Falcon names. It lists **Standard LPR**, **Wide-Range LPR**, **Long-Range LPR** (high-speed, multi-lane roads), **Flex LPR** ("portable unit for temporary, seasonal, or changing deployments"), **LPR Pro** and **LPR Trailers** ([Flock LPR products](https://www.flocksafety.com/products/license-plate-readers), [LPR cameras](https://www.flocksafety.com/products/lpr-cameras)). The old Falcon SR and Falcon Flex pages now 404. Older reports and DeFlock tags still say Falcon, Falcon SR and Falcon Flex; treat them as the same hardware family.
- **Condor** is a PTZ/video camera, including a **Solar Condor** ([TechCrunch](https://techcrunch.com/2024/05/16/oh-great-i-feel-safer-already/), [Flock Falcon/Condor bundles](https://flocksafety.com/devices/falcon-condor-video-bundles)).
- **"Sparrow":** I found no source for a Flock product with this name. Treat it as unconfirmed and do not publish it.
- **Raven**, renamed **"Audio Detection"** in 2026, is an acoustic sensor. It flags gunshots, fireworks, crashes and "sideshows" and processes audio on-device in about 5-second windows ([Flock: how audio detection works](https://www.flocksafety.com/blog/how-flocks-audio-detection-works)).
  - In October 2025 EFF reported that Raven would begin listening for human "distress" (screaming) ([EFF](https://www.eff.org/deeplinks/2025/10/flocks-gunshot-detection-microphones-will-start-listening-human-voices)).
  - Flock **ended the voice-distress rollout in July 2026** ([EFF](https://eff.org/deeplinks/2026/07/victory-flock-ends-rollout-audio-distress-detection-human-voices)).
- **Nova** is a "public safety data platform." 404 Media (May 2025) reported it would enrich LPR hits with breach data, public records and commercial data. After the reporting, Flock said it would stop using dark-web and leaked data ([Wikipedia summary of 404 Media](https://www.wikiwand.com/en/articles/Flock_Safety), [IPVM](https://ipvm.com/reports/404-media-talks-flock-impact)). Secondary sources only; the original 404 article was not fetched.
- **Drones:** Flock acquired **Aerodome**, a drone-as-first-responder company, in 2025. Its drones are dispatched off LPR and gunshot alerts ([Flock press release](https://www.flocksafety.com/articles/flock-safety-expands-into-drones-for-law-enforcement-with-acquisition-of-aerodome), [Police1](https://www.police1.com/police-products/police-drones/flock-expands-into-drones)).
- **Ring partnership:** announced October 2025 and **cancelled 12 Feb 2026** before launch. Ring says no customer video was ever sent to Flock, but Ring still runs police "Community Requests" through **Axon** ([Ring blog](https://ring.com/blog/about-ring/ring-and-flock-cancel-partnership), [TechCrunch](https://techcrunch.com/2026/02/13/amazons-ring-cancels-partnership-with-flock-a-network-of-ai-cameras-used-by-ice-feds-and-police/)).
- **Axon partnership:** Flock processes Axon Fleet 3 dash-cam ALPR, and Axon pushes Flock reads into Evidence.com ([Flock blog](https://www.flocksafety.com/blog/what-does-open-really-mean-public-safety-wins-when-the-industry-works-together)). Sacramento PD's bulletin says LPR scans are "stored in Evidence.com and accessible via Flock Safety" ([Sacramento PD RCTB 136](https://www.cityofsacramento.gov/content/dam/portal/police/Transparency/policy/rctbs/Roll%20Call%20Training%20Bulletin%20-%20136.pdf)).

**Physical identification cues**
- A black, rectangular, shoebox-sized camera on a dedicated pole, usually a thin black or gray pole. It is often paired with a **small solar panel** mounted above and a battery box.
- Mounted about 8–12 ft up and aimed down the lane at rear plates.
- Older teardowns show a **5 MP fixed 16 mm lens with IR-cut filter and IR LEDs**, a 205 Wh Li-ion pack, and a connector for an external solar panel ([CEHRP teardown](https://www.cehrp.org/dissection-of-flock-safety-camera/)).
- Unconfirmed: the pole and form-factor description comes from general observation and DeFlock photo galleries, not a spec sheet. Use DeFlock's photo IDs when writing the guide.

**Connectivity**
- **LTE.** An older unit had a NimbeLink Skywire Cat-1 modem (Sierra Wireless/AT&T-labeled module) ([CEHRP](https://www.cehrp.org/dissection-of-flock-safety-camera/)).
- In June 2026 Flock blamed an exposure of about 60–70 cameras on **Verizon** SIMs that had been issued with public IPs ([InvestigateTV via WBTV](https://www.wbtv.com/2026/06/15/flock-says-its-cameras-dont-track-people-its-own-training-videos-say-otherwise/)).
- So carriers are at least AT&T (older units) and Verizon. Multi-carrier claims beyond that are unverified.
- **Wi-Fi + BLE:** a LITE-ON WCBN3510A combo chip (802.11ac + BT 4.2 LE) ([CEHRP](https://www.cehrp.org/dissection-of-flock-safety-camera/)).
- Researchers report hard-coded fallback Wi-Fi SSIDs the cameras will join when LTE is unavailable ([IPVM](https://ipvm.com/reports/dissecting-flock)).
- External battery packs talk to the camera over BLE ([ESP32 Marauder wiki](https://github.com/justcallmekoko/ESP32Marauder/wiki/Flock-Sniff)).

**Data captured ("Vehicle Fingerprint")**
- Plate, plus make, color, type, and "unique characteristics like decals, bumper stickers, and accessories." Flock markets searches "even when a license plate isn't visible" ([Flock](https://flocksafety.com/book-a-demo-v5)).
- The stolen-camera analysis (Sept 2026) found the on-device software "explicitly detects people as well as vehicles, license plates, and bicycles." It sometimes crops bumper stickers and graphics, including a flag patch on a motorcyclist's bag ([Schneier summarizing 404 Media/WIRED](https://www.schneier.com/blog/archives/2026/09/reverse-engineering-flock-cameras.html), [404 Media](https://404media.co/hackers-stole-flocks-camera-software-revealing-how-the-company-tracks-cars-and-people-2)).
- That one camera held about 1.6 M images and 27,000 clips covering roughly 50,200 vehicles over 21 days. The decryption key sat in an unencrypted partition ([Tom's Hardware](https://www.tomshardware.com/tech-industry/cyber-security/hackers-find-encryption-key-stored-on-flock-camera-group-extracts-more-than-27-000-clips-1-6-million-images-captured-in-a-span-of-21-days-from-device), [TechRepublic](https://www.techrepublic.com/article/news-flock-camera-hack-1-6m-images/)).
- Flock's own training videos reportedly show person tracking, despite its public claims ([WBTV/InvestigateTV](https://www.wbtv.com/2026/06/15/flock-says-its-cameras-dont-track-people-its-own-training-videos-say-otherwise/)).

**Retention**
- The default was **30 days**. On 13 Aug 2026 Flock cut the default to **7 days for new customers**. Existing customers keep their current settings unless they opt in, and agencies can still choose their own period ([Flock guardrails blog](https://flocksafety.com/blog/flock-guardrails-address-lpr-privacy-concerns-and-police-transparency), [Police1](https://www.police1.com/technology/flock-safety-sets-7-day-default-for-alpr-data-adds-mandatory-misuse-safeguards), [TNW](https://thenextweb.com/news/flock-safety-privacy-changes-data-retention)).
- New "**Evidence Mode**" cold storage preserves data for investigations, so 7 days is not a hard ceiling ([Flock blog](https://flocksafety.com/blog/flock-guardrails-address-lpr-privacy-concerns-and-police-transparency)).
- EFF and the Independent Institute are skeptical ([Independent Institute](https://www.independent.org/article/2026/08/28/flock-safety-feeling-heat/)).

**Data sharing, scandals and audits (2025–2026)**
- **National Lookup** lets agencies search other states' cameras, typically without a warrant.
  - Danville, IL logs showed more than 4,000 lookups (June 2024–May 2025) with reasons like "immigration" or "ICE WARRANT" ([404 Media](https://www.404media.co/ice-taps-into-nationwide-ai-enabled-camera-network-data-shows)).
  - CBP had access to more than 80,000 Flock cameras ([404 Media](https://www.404media.co/cbp-had-access-to-more-than-80-000-flock-ai-cameras-nationwide/)).
  - Florida FWC ran lookups for ICE ([404 Media](https://www.404media.co/floridas-wildlife-cops-are-searching-thousands-of-flock-cameras-for-ice/)).
  - UW's Center for Human Rights found at least 8 WA agencies enabled sharing with Border Patrol in 2025 ([UW CHR](https://jsis.washington.edu/humanrights/2025/10/21/leaving-the-door-wide-open/)).
- **25 June 2025:** Flock removed **Illinois, California and Virginia** cameras from National Lookup ([404 Media](https://www.404media.co/flock-removes-states-from-national-lookup-tool-after-ice-and-abortion-searches-revealed/)). Flock also paused federal pilots ([ABC7](https://abc7.com/post/flock-safety-license-plate-camera-company-halts-cooperation-federal-agencies-among-investigation-concerns-including-il/17653876/)).
- **Illinois Secretary of State audit (June and Aug 2025):** a Texas officer searched Illinois data in an abortion-related case. 46 out-of-state agencies were cut off, 262 immigration-related searches were found via Mount Prospect, and CBP had accessed Illinois data. Flock disputes the legal conclusions ([NPR Illinois](https://www.nprillinois.org/illinois/2025-06-12/illinois-license-plate-cameras-used-illegally-by-out-of-state-police-giannoulias-says), [NPR Illinois Aug](https://www.nprillinois.org/illinois/2025-08-27/hundreds-of-police-departments-use-camera-company-accused-of-breaking-state-law), [CBS Chicago](https://www.cbsnews.com/chicago/news/texas-illegal-access-mount-prospect-license-plate-data-woman-abortion)).
- **Security:**
  - Jon "GainSec" Gaines published a white paper ("Examining the Security Posture of an Anti-Crime Ecosystem") in Nov 2025 with Benn Jordan's video. A physical button press opens a Wi-Fi hotspot, then ADB gives root ([Privacy Guides](https://www.privacyguides.org/news/2025/11/17/ben-jordan-exposes-severe-security-vulnerabilities-in-flock-surveillance-cameras/), [Jalopnik](https://jalopnik.com/2268092/how-easy-hack-flock-cameras)).
  - CVE-2025-59403 covers an unauthenticated admin API (/adb/enable) in Flock's "Collins" Android app ([NVD](https://nvd.nist.gov/vuln/detail/CVE-2025-59403), [PT Security dbugs](https://dbugs.ptsecurity.com/vulnerability/PT-2025-40410); the dbugs site did not respond on 2026-12-25).
  - About 60 Flock Condor cameras were found livestreaming to the open internet ([404 Media](https://www.404media.co/flock-exposed-its-ai-powered-cameras-to-the-internet-we-tracked-ourselves/)).
  - Gaines followed up at DEF CON 34 with "Bird Hunting Season: The Final Flight" ([DEF CON media](https://media.defcon.org/DEF%20CON%2034/DEF%20CON%2034%20presentations/DEF%20CON%2034%20-%20Jon%20Gaines%20-%20Bird%20Hunting%20Season%20The%20Final%20Flight%20-%20PDF%20v1.pdf)).
- **August 2026 "guardrails":**
  - Default retention cut to 7 days, plus Evidence Mode.
  - Offense-type filtering on what other agencies may search.
  - Mandatory Audit Assistance and search case codes by end of 2026, with auto-lockout on anomalous use.
  - Mandatory MFA.
  - A Coordinated Vulnerability Disclosure program.
  - Source: [Flock](https://flocksafety.com/blog/flock-guardrails-address-lpr-privacy-concerns-and-police-transparency).

### 1.2 Motorola Solutions — Vigilant (LEARN) and DRN Data
- **Vigilant LEARN** is a hosted ALPR database for law enforcement only. Motorola says LEARN data is "physically … and logically separated from our sister subsidiary commercial LPR data partner DRN," and that commercial customers cannot query LEARN ([Motorola LEARN security memo](https://www.motorolasolutions.com:443/content/dam/msi/docs/products/license-plate-recognition-systems/reaperhd-mobile-lpr-system/vigilant_learn_security_and_compliance_memorandum.pdf), [LPR data mgmt FAQ](https://www.motorolasolutions.com:443/content/dam/msi/docs/products/license-plate-recognition-systems/vigilant-vehiclemanager/lpr_data_management_faq_en_us.pdf)).
- **DRN (Digital Recognition Network)** collects plates from **repossession trucks**. These cameras scan every car the truck passes, not just repo targets.
  - DRN claimed more than 9 billion scans in 2019 ([Vice/Motherboard](https://www.vice.com/en/article/i-tracked-someone-with-license-plate-readers-drn/), [Engadget](https://www.engadget.com/2019-09-17-repo-drivers-scan-license-plates.html)).
  - Police can subscribe to DRN's commercial detections through Vigilant. The flow is one-way: commercial data goes to police, police data does not go back ([Vigilant/MVTRAC PR](https://prnewswire.com/news-releases/vigilant-solutions-bolsters-commercial-lpr-database-through-agreement-with-mvtrac-300086183.html), [Techdirt on CBP access](https://www.techdirt.com/articles/20200718/21155444924/cbp-has-access-to-billions-license-plate-images-collected-private-companies.shtml?cid=239)).
  - ICE has had access ([Gizmodo](https://gizmodo.com/thousands-of-ice-employees-have-access-to-massive-nati-1833279720)).
  - Scale figures are from 2015–2020. No current total was found.
- **Physical cues:** police cars carry trunk- or roof-mounted camera pods (Vigilant "Reaper HD" mobile systems). Repo trucks are often unmarked pickups or tow trucks with small roof or light-bar camera pods. Fixed units go on poles or traffic-signal arms ([Motorola LPR brochure](https://www.motorolasolutions.com:443/content/dam/msi/docs/products/license-plate-recognition-systems/lpr_brochure.pdf)). Unconfirmed: the repo-truck visual specifics.
- **Retention:** set by the agency for LEARN. The DRN commercial data has historically been kept indefinitely according to press reports ([Techdirt](https://www.techdirt.com/tag/license-plate-photos/)).
- **Takeaway:** a car parked on a street or in an apartment lot gets scanned by passing repo trucks. This private data is **not covered by SB 34's public-agency sharing limits** in the same way, and police can buy access to it.

### 1.3 Axon (Fleet 3 in-car ALPR; fixed ALPR)
- **Fleet 3** dash cams with built-in ALPR began shipping in 2021 and require the Axon Evidence cloud ([Officer.com](https://www.officer.com/vehicles-fleet/vehicles-equipment/in-car-video/press-release/21229498/axon-axon-fleet-3-has-arrived-next-generation-in-car-video-system-with-alpr-now-shipping-to-public-safety-agencies), [Fleet 3 user guide, archived](http://web.archive.org/web/20260617164402/https://cdn.mediavalet.com/usva/axon/DEnxK4UE1Ey26ilyGJfvhw/f4J6jBjgQU2ZzJMLU7dBCQ/Original/Axon%20Fleet%203%20User%20Guide%20EN_US.pdf)).
- Every patrol car with Fleet 3 is effectively a **mobile ALPR**. No published Axon default retention was found; it is agency policy.
- **Cities moving from Flock to Axon:**
  - Denver, Ferndale MI, Grand Chute WI, Knoxville, Longmont, Syracuse, Douglas County CO (per 404 Media).
  - Durango CO (Sept 2026).
  - Antioch CA approved 55 fixed Axon ALPR sites.
  - Source: [Newsweek](https://www.newsweek.com/map-shows-cities-deploying-axon-cameras-flock-backlash-grows-12415569).
  - ACLU warns that switching vendors does not fix the problem (same source).
- **Physical cues:** an in-car unit behind the windshield, not externally visible as distinct from a dash cam. Axon fixed-ALPR form factor: not found.

### 1.4 Genetec AutoVu
- **SharpZ3** is a mobile, vehicle-mounted unit with up to 4 HD ALPR cameras on one base. It does edge processing with vehicle **type, color and plate-origin** analytics ([Genetec](https://www.genetec.com/autoVu), [SharpZ3 OS release](https://www.genetec.com/product-releases/sharpz3-os-13-8-0)).
- **Cloudrunner** is a cloud "vehicle-centric investigation" system. Default retention is **90 days, extendable to 1 year** at extra cost ([Genetec privacy sheet](https://www.genetec.com/legal/pps-cloudrunner), [press release](https://www.genetec.com/press-center/press-releases/2022/03/genetec-introduces-autovu-cloudrunner-an-advanced-vehicle-centric-investigation-system)).
- Inter-agency sharing tools were launched in 2024 ([Genetec PR](https://www.genetec.com/press-center/press-releases/2024/10/genetec-announces-powerful-new-tools-to-help-law-enforcement-securely-share-vehicle-data-and-accelerate-investigations)).
- Common in parking enforcement: city parking-enforcement cars with roof cameras are often AutoVu.

### 1.5 Rekor (Scout, Edge)
- **Rekor Scout** is software that turns "nearly any IP, traffic, or security camera" into an ALPR with vehicle recognition. Retention tiers run 5 days up to a 60-day maximum ([Rekor Scout](https://rekor.ai/software/scout)).
- **Rekor Edge Pro and Edge Max** are roadside hardware ([Rekor Edge Max](https://rekor.ai/systems/edge-max-alpr)).
- **Implication:** any camera, including private HOA or business cameras, can be an ALPR. You cannot identify these visually.

### 1.6 Leonardo / ELSAG
- Leonardo still sells ELSAG ALPR in the US through **Leonardo US Cyber and Security Solutions, LLC**, formerly Selex ES. Products include the Mobile Plate Hunter (mobile, neural-net) and Street Sentry (fixed) ([Leonardo US ALPR](https://www.leonardocompany-us.com/lpr/about-us), [product catalog](https://www.leonardocompany-us.com/hubfs/LPR/LPR-Product-Sheets/US/ELSAG-LPR-Product-Catalog-us.pdf), [Street Sentry](https://www.leonardocompany-us.com/hubfs/LPR/LPR-Product-Sheets/US/Street-Sentry-us.pdf)).
- Unconfirmed: common on CHP and sheriff patrol cars as twin or triple cylindrical camera pods on the trunk or roof.

### 1.7 Neology / PIPS
- **PIPS Technology** is a Neology business. It makes the IRIS fixed ALPR camera (4–40 m capture range, fixed or motorized zoom) and PAGIS LE software ([Officer.com PIPS IRIS](https://www.officer.com/command-hq/technology/traffic/lpr-license-plate-recognition/product/21036490/pips-technology-automatic-number-plate-recognition-anpr-systems-a-neology-inc-business-pips-iris-automatic-numberlicense-plate-recognition-camera-solution)).
- Long used for tolling and fixed highway sites. No P372-specific documentation was found.

### 1.8 Others worth a line
- **SoundThinking (ShotSpotter) PlateRanger** is an ALPR competitor ([SoundThinking](https://www.soundthinking.com/plateranger-vs-flock-safety/)).
- **Toll ALPR:** CA toll agencies photograph plates for pay-by-plate. This is governed by Streets & Highways Code 31490, not SB 34 (see §5).

### 1.9 Vendor summary table

| Vendor | Typical form | Where | Connectivity | Captures beyond plate | Retention (default / typical) |
|---|---|---|---|---|---|
| Flock LPR (ex-Falcon) / Flex LPR | Black box on thin pole, often solar panel | Residential arterials, HOAs, retail lots, city entrances | LTE (AT&T/Verizon seen), Wi-Fi/BLE radio onboard | Make, color, type, stickers, racks; people and bikes detected on-device | 30 d → 7 d default for new customers (Aug 2026); agency-set |
| Flock Raven / Audio Detection | Small pole/streetlight-mounted sensor | High-crime blocks | LTE; BLE services reported | Audio events | Not found |
| Motorola Vigilant (police) | Trunk/roof pods; fixed pole units | Patrol cars, intersections | Cellular | Vehicle image | Agency policy |
| DRN (repo trucks) | Roof/light-bar pods on repo trucks | Apartment lots, streets, everywhere | Cellular | Vehicle image, GPS, time | Historically indefinite (press) |
| Axon Fleet 3 | In-car dash cam | Patrol cars | Cellular to Axon cloud | Video | Agency policy |
| Genetec AutoVu | Roof pods (parking enforcement), fixed | Parking, campuses, police | Cellular / cloud | Type, color, plate origin | Cloudrunner 90 d (to 1 yr) |
| Rekor Scout | Software on any camera | Anywhere | Any | Make/color/type | 5–60 d tiers |
| Leonardo ELSAG | Trunk/roof pods; fixed | CHP/sheriffs, fixed sites | Cellular | Vehicle image | Agency policy |
| Neology PIPS | Fixed IR camera | Tolling, highways | Wired/cellular | Vehicle image | Agency policy |

---

## 2. Detecting ALPRs legally

**Is passive detection legal?** Passive receive-only scanning of Wi-Fi and BLE advertisements is legal in the US. Do **not** transmit, deauth, jam, connect, or press a camera's buttons. Jamming violates 47 U.S.C. §333 ([statute](https://www.law.cornell.edu/uscode/text/47/333)) and FCC rules. Accessing the device without authorization risks the CFAA (18 U.S.C. §1030) and CA Penal Code §502. Removing or damaging a camera is theft or vandalism; the Sept 2026 teardown hackers stole one and Flock called it illegal ([cybernews](https://cybernews.com/privacy/hackers-flock-teardown-encryption-key-secrets/)).

**Methods, best first**
1. **Crowdsourced maps:** DeFlock (deflock.org) maps ALPRs, mostly Flock, on OpenStreetMap ([DeFlock](https://deflock.org/); OSM tagging methodology credited in [flock-you](https://github.com/colonelpanichacks/flock-you)). Camera counts and site details were not fetched (the site renders client-side).
2. **Public records:** SB 34 requires CA agencies to post an ALPR usage and privacy policy (Civ. Code 1798.90.51/.53). Agencies with Flock may have a **Transparency Portal** listing camera counts, retention and searches ([Flock](https://flocksafety.com/blog/flock-guardrails-address-lpr-privacy-concerns-and-police-transparency)). File a CPRA request for camera locations, audit logs and sharing lists; this is how the Danville and Illinois findings surfaced.
3. **Visual ID** (see §1).
4. **Passive RF scanning** (table below). This is useful for confirming a camera you can see, not for finding hidden ones.

### Detection signatures table (RF-detectable)

| Signature | Type | Value(s) | Device | Source | Confidence |
|---|---|---|---|---|---|
| Flock Safety IEEE OUI | Wi-Fi MAC prefix | `b4:1e:52` (Flock Safety MA-L) | Flock cameras | [flock-you README](https://github.com/colonelpanichacks/flock-you) (firmware-derived) | **High** that it is Flock's registered OUI; medium that cameras emit it in the field |
| Qualcomm Atheros QCA9377 OUI | Wi-Fi MAC prefix | `00:03:7f` | Flock Wi-Fi radio | [flock-you](https://github.com/colonelpanichacks/flock-you) | **Low** alone (generic chipset vendor) |
| Community OUI list | Wi-Fi MAC prefixes | 32 prefixes, e.g. `70:c9:4e`, `3c:91:80`, `d8:f3:bc`, `58:8e:81`, `ec:1b:bd`, `82:6b:f2`… | Observed near Flock units | [flock-you](https://github.com/colonelpanichacks/flock-you) (credits @NitekryDPaul, DeFlockJoplin) | **Low–Medium**: several are generic Espressif/LITE-ON OUIs shared by millions of devices; repo marks this list "reference, not active" |
| SoftAP SSID | Wi-Fi SSID | `Flock-XXXXXX`, bare `Flock` | Flock camera in service/hotspot mode (button-activated, per Gaines/Jordan) | [flock-you](https://github.com/colonelpanichacks/flock-you), [Jalopnik](https://jalopnik.com/2268092/how-easy-hack-flock-cameras) | **Medium–High** when seen; rarely seen in normal operation |
| Probe requests for hard-coded SSIDs | Wi-Fi probe | Wildcard probes (zero-length SSID) at about 125 ms intervals from known OUI + IE fingerprint | Flock camera seeking fallback Wi-Fi | [flock-you](https://github.com/colonelpanichacks/flock-you), [IPVM](https://ipvm.com/reports/dissecting-flock), [Marauder wiki](https://github.com/justcallmekoko/ESP32Marauder/wiki/Flock-Sniff) | **Medium** |
| Other SSID strings | Wi-Fi SSID | `FS Ext Battery`, `Penguin*`, `Pigvision*` | Flock accessories (per fork) | [VirtuallyScott flock-you docs](https://virtuallyscott.github.io/flock-you/detection-types) | **Low–Medium** (fork-specific, not independently confirmed) |
| External battery BLE name | BLE adv name | `FS Ext Battery` | Flock remote battery pack | [flock-you](https://github.com/colonelpanichacks/flock-you), [Marauder wiki](https://github.com/justcallmekoko/ESP32Marauder/wiki/Flock-Sniff) | **Medium–High** |
| Penguin BLE name | BLE adv name | `Penguin-NNNNNNNNNN` or bare 10-digit number | Flock battery/accessory | [flock-you](https://github.com/colonelpanichacks/flock-you) | **Medium** |
| DFU target | BLE adv name | `DfuTarg` | Nordic DFU bootloader (generic) | [flock-you](https://github.com/colonelpanichacks/flock-you) | **Low** alone |
| Manufacturer company ID | BLE mfr data | `0x09C8` (XUNTONG) | Flock accessory | [flock-you](https://github.com/colonelpanichacks/flock-you) | **Medium** |
| Flock accessory GATT service | BLE UUID | `e8ccbb38-9532-46a8-9fe5-1814df172e6f` | Flock accessory | [flock-you](https://github.com/colonelpanichacks/flock-you) | **Medium–High** (custom 128-bit UUID) |
| Raven service UUIDs | BLE 16-bit UUIDs | `0x3100` (GPS; `0x3101`/`0x3102` reportedly leak GPS), `0x3200` power, `0x3300` network, `0x3400` upload stats, `0x3500` errors | Flock Raven / Audio Detection | [flock-you](https://github.com/colonelpanichacks/flock-you), [VirtuallyScott docs](https://virtuallyscott.github.io/flock-you/detection-types) | **Medium** |
| Classic BT | BT name / SDP | `msm8953_32`, `Android`; SDP Device-ID Qualcomm `0x001D/0x1200` | Flock compute module | [flock-you](https://github.com/colonelpanichacks/flock-you) | **Low** (generic Android/Qualcomm) |
| LTE | Cellular | Cat-1/Cat-4 LTE (AT&T / Verizon SIMs seen) | All Flock, Vigilant and Axon units | [CEHRP](https://www.cehrp.org/dissection-of-flock-safety-camera/), [WBTV](https://www.wbtv.com/2026/06/15/flock-says-its-cameras-dont-track-people-its-own-training-videos-say-otherwise/) | Not useful for ID: indistinguishable from any IoT device without IMSI-catcher-style gear, which is illegal to operate |
| IR illuminator | Near-IR light (about 850 nm) | Faint red glow at night; visible on many phone front cameras | Most ALPRs | [CEHRP](https://www.cehrp.org/dissection-of-flock-safety-camera/) (IR LEDs) | **Medium** as a visual cue |

**Detection tools:**
- flock-you, on a Seeed XIAO ESP32-S3 / "OUI-Spy" board. It is passive and receive-only ([colonelpanichacks/flock-you](https://github.com/colonelpanichacks/flock-you), [Hackster](https://www.hackster.io/news/colonel-panic-repurposes-the-oui-spy-to-watch-the-watchers-track-flock-and-similar-surveillance-db1199f38a5f)).
- Benn Jordan's fork ([bennjordan/flock-you](https://github.com/bennjordan/flock-you)).
- ESP32 Marauder "Flock Sniff" ([wiki](https://github.com/justcallmekoko/ESP32Marauder/wiki/Flock-Sniff)).
- FlipDeFlock for Flipper plus ESP32 ([repo](https://github.com/ReconGrunt/FlipDeFlock)).
- FlockView ([repo](https://github.com/Arxhsz/FlockView)).

**Honest caveats:**
- These detect **Flock only**, and mostly the accessories. Vigilant, Axon, Genetec, ELSAG and Rekor have no published RF signatures.
- MAC randomization and shared Espressif/LITE-ON OUIs cause false positives, and a vendor match is not proof ([FlockView README](https://github.com/Arxhsz/FlockView)).
- The flock-you author reports no false positives in drive tests, but that is the author's claim and not independently verified.
- A detector tells you about a camera roughly when you are already in its field of view. **It is an awareness tool, not an evasion tool.**

---

## 3. "Defeating" ALPR legally — countermeasures and honest ratings

Rating scale: 5 = reliably prevents your vehicle being logged or linked; 1 = negligible.

### 3.1 Don't be in a car (transit / bike / walk)
- **Effectiveness: 4/5.** No plate means no ALPR record. Transit cards, station CCTV and the phone are separate layers.
- **Cost:** low (often saves money). **Legality:** US legal / CA legal.
- **Notes:** the only measure that removes you from the ALPR layer entirely. Flock's on-device software does detect bicycles and people ([Schneier/404](https://www.schneier.com/blog/archives/2026/09/reverse-engineering-flock-cameras.html)), but these are not linked to an identity the way a plate is.

### 3.2 Rideshare / taxi / someone else's car
- **Effectiveness: 2/5.** It breaks the plate-to-you link at the ALPR level, but Uber and Lyft keep full trip logs tied to your account and payment, which are subpoena-able.
- **Cost:** $$ per trip. **Legality:** legal.

### 3.3 Route choice using DeFlock or other maps
- **Effectiveness: 2/5.** Works for avoiding a known fixed camera on a specific trip. It fails against mobile ALPR (patrol cars, repo trucks, parking enforcement), unmapped cameras, and dense cities where every arterial is covered.
- **Cost:** free; extra time. **Legality:** legal.

### 3.4 Vehicle choice (common make, model and color; no stickers or racks)
- **Effectiveness: 2/5.** It does not stop plate reads. It only reduces "Vehicle Fingerprint" matching when the plate is unreadable or unknown, since a silver Camry with no decals is harder to single out than a stickered van ([Flock](https://flocksafety.com/book-a-demo-v5)).
- **Cost:** free to $$. **Legality:** legal.

### 3.5 Plate frames
- **Effectiveness: 0–1/5.** A legal frame must not cover any plate characters, tabs or state name. If it doesn't obscure the plate, it doesn't stop the read.
- **Cost:** $10. **Legality:**
  - **CA:** VC 5201(d) bans any "casing, shield, frame, tint, or similar device" that obstructs reading by law enforcement, toll, or remote emission sensing devices ([5201 summary](https://california.public.law/codes/ca_veh_code_section_5201)). Thin dealer-style frames that leave all characters visible are fine.

### 3.6 Clear, smoked, or "anti-camera" IR / reflective plate covers and sprays
- **Effectiveness: 1/5.** Modern ALPRs use their own near-IR illumination at multiple exposures and angles (Genetec's dual exposure and stereoscopy, Flock's IR LEDs). Plate-cover marketing generally targets old speed or red-light flash cameras. Even when the plate read fails, Vehicle Fingerprint, human review of the image, and the next camera down the road remain.
- No independent test was found showing consumer IR covers or sprays defeating current Flock, Vigilant or Genetec cameras **[evidence gap]**.
- **Cost:** $20–$100, plus fines. **Legality:**
  - **CA:** illegal.
    - VC 5201(c) bans covers.
    - VC 5201(d) bans tints or shields that obstruct electronic reading.
    - VC 5201.1, amended by **AB 1085, effective 1 Jan 2026**:
      - (a) bans selling or *manufacturing* devices that obscure a plate visually or electronically ($1,000 per item).
      - **(b) bans operating a vehicle with such a device ($250 per violation).**
      - (c) bans erasing or painting over the reflective coating or altering a plate "to avoid visual or electronic capture" ($250).
    - This covers products that interfere with ALPRs **even if the plate looks readable to a human** ([5201.1 text](https://california.public.law/codes/vehicle_code_section_5201.1), [Carscoops on AB 1085](https://www.carscoops.com/2026/01/california-license-plate-device-ban-ab-1085/)).
  - **Other states:**
    - Texas Transp. Code §504.945(a)(7) bans any "coating, covering, protective substance, or other material" that "distorts angular visibility or detectability" or obscures the characters; (a)(5) bans blurring or reflective matter that significantly impairs readability; (a)(6) bans an attached illuminated device that interferes with readability. Fines up to $200 generally; covering violations up to $300, then $600, then a Class B misdemeanor on repeat ([§504.945](https://texas.public.law/statutes/tex._transp._code_section_504.945)).
    - Most states have similar "clearly legible / unobstructed" rules.

### 3.7 Adversarial-pattern plate overlays or stickers (Benn Jordan), vehicle wraps (noRecognition)
- **Effectiveness: 1–2/5 (lab).** Jordan's adversarial noise can make YOLO/OpenALPR-class models misread or miss a plate while it stays human-readable ([the-decoder](https://the-decoder.com/youtuber-draws-attention-to-ai-powered-mass-vehicle-surveillance-in-the-u-s/), [Carscoops](https://www.carscoops.com/2026/08/surveillance-camera-defeating-pattern/)).
  - Wrap results are mixed: one DEF CON demo fooled Flock, while the Donut Media test reportedly did not ([Carscoops](https://www.carscoops.com/2026/09/donut-flock-camera-wrap), [Jalopnik](https://www.jalopnik.com/2239264/how-camouflage-confuses-flock-camera-detection-algorithm/)).
  - Vendors retrain models, so any one pattern is temporary.
- An April 2026 academic paper demonstrated a printable adversarial plate rim ([arXiv](https://arxiv.org/html/2604.02457v1)).
- **Legality:** any plate overlay or sticker intended to defeat electronic reading is **illegal in CA** under VC 5201.1(a)–(c) as amended, and likely elsewhere. **Do not recommend.** A full-body wrap that does not touch the plate is legal, but its effect on plate reads is nil. It only targets vehicle detection and fingerprinting, with mixed results.

### 3.8 Plate flippers, removing a plate, fake or "ghost" plates, illuminated or electronic jammers
- **Effectiveness: N/A — illegal.**
- **CA:** VC 5200(a) requires two-plate vehicles to display "one in the front and the other in the rear" ([VC 5200](https://california.public.law/codes/vehicle_code_section_5200)). VC 5201 requires them to be clearly visible. Flippers have been illegal since 2008 ([Carscoops](https://www.carscoops.com/2026/01/california-license-plate-device-ban-ab-1085/)). False plates are a separate offense (VC 4462/4463; unconfirmed: section text not fetched).
- **Federal:** radio jammers are illegal. 47 U.S.C. §333: "No person shall willfully or maliciously interfere with or cause interference to any radio communications" ([47 U.S.C. 333](https://www.law.cornell.edu/uscode/text/47/333)).
- Tell readers plainly: these get you stopped, cited, and possibly charged. A missing or obscured plate is itself probable cause for a stop.

### 3.9 Garage or off-street parking
- **Effectiveness: 2/5.** Keeps the car away from repo-truck DRN sweeps of street and lot parking ([Vice](https://www.vice.com/en/article/i-tracked-someone-with-license-plate-readers-drn/)). It does nothing while you're driving.
- **Cost:** varies. **Legality:** legal.

### 3.10 Policy and legal action (CA)
- **Effectiveness: 3/5 at community scale.**
  - CPRA requests for audit logs.
  - Complaints to the CA AG about out-of-state sharing.
  - City-council comment, which is required before ALPR programs under Civ. Code 1798.90.55(a).
  - Private suits for SB 34 violations: $2,500 minimum liquidated damages plus attorney's fees ([1798.90.54](https://california.public.law/codes/civil_code_section_1798.90.54)).
  - Cities have cancelled or switched contracts after public pressure ([Newsweek](https://www.newsweek.com/map-shows-cities-deploying-axon-cameras-flock-backlash-grows-12415569)).
- **Cost:** time. **Legality:** legal.

---

## 4. Connected-car telematics and other vehicle trackers

### 4.1 Automakers selling driving data
- **GM / OnStar Smart Driver:** GM sold precise geolocation and driving-behavior data to **LexisNexis and Verisk**, which fed insurance pricing. GM shut down Smart Driver in April 2024.
  - **FTC final order, 14 Jan 2026 (20-year term):**
    - A 5-year ban on disclosing geolocation and driver-behavior data to consumer reporting agencies.
    - Affirmative express consent required before collection.
    - Consumer access, deletion and opt-out rights.
    - An exception for emergency responders.
  - Sources: [FTC](https://ftc.gov/news-events/news/press-releases/2026/01/ftc-finalizes-order-settling-allegations-gm-onstar-collected-sold-geolocation-data-without-consumers), [TechCrunch](https://techcrunch.com/2026/01/14/the-ftcs-data-sharing-order-against-gm-is-finally-settled/).
  - Texas AG separately sued GM (Aug 2024) and **Allstate/Arity** (Jan 2025), the first suit under the Texas Data Privacy and Security Act. The Arity suit alleges Allstate paid app makers to embed SDKs that collected driving data on 45M+ Americans ([Texas AG](https://www.texasattorneygeneral.gov/news/releases/attorney-general-ken-paxton-sues-allstate-and-arity-unlawfully-collecting-using-and-selling-over-45)).
  - **Status (December 2026): unresolved, no settlement found.** In April 2025 a Montgomery County judge ruled Allstate Corp. could not be sued in Texas ([Bloomberg Law](https://news.bloomberglaw.com/ip-law/allstate-ends-texas-data-collection-claims-in-latest-paxton-blow)). In May 2026 a Texas appeals court heard argument on whether the case against Arity can proceed, with the panel appearing split ([Bloomberg Law](https://news.bloomberglaw.com/litigation/allstate-defense-to-paxton-app-tracking-suit-splits-texas-court)). In October 2026 Allstate and Arity sought sanctions against the state over its handling of expert witnesses ([MLex](https://www.mlex.com/mlex/data-privacy-security/articles/2539160/arity-allstate-seek-sanctions-against-texas-in-first-suit-over-state-privacy-law)). [Secondary, partly paywalled.] Texas v. GM status not checked.
- **Honda and Hyundai to Verisk** (Wyden/Markey letter, 26 July 2024):
  - Hyundai shared data from 1.7M cars for $1.04M (61¢ per car) and auto-enrolled owners who activated connectivity.
  - Honda shared data from 97,000 cars for $25,920 (26¢ per car), opt-in with buried disclosure.
  - Verisk told Privacy4Cars in 2024 that it no longer receives driving data from automakers and no longer sells driving-behavior reports to insurers. LexisNexis did not make the same commitment ([The Record](https://therecord.media/data-broker-shuts-product-driver-patterns)).
  - Sources: [Wyden press release](https://www.wyden.senate.gov/news/press-releases/wyden-investigation-reveals-new-details-about-automakers-sharing-of-driver-information-with-data-brokers-wyden-and-markey-urge-ftc-to-crack-down-on-disclosures-of-americans-data-without-drivers-consent), [letter PDF](https://www.wyden.senate.gov/imo/media/doc/wyden-markey_auto_privacy_letter_to_ftc.pdf).
- **Toyota:** connected-services opt-out is by phone at (800) 331-4331, through the app, or via the in-car SOS button. Toyota distinguishes "opt out of Connected Services" from "**deactivate data transmission**" (DCM). Ask for the latter explicitly ([Toyota privacy notice](https://www.toyota.com/privacyvts), [PDF](https://www.toyota.com/content/dam/toyota/privacyvts/pdf/toyota-connected-services-privacy-notice.pdf)). Opting out loses roadside and automatic crash notification.
- **Mozilla Privacy Not Included (Sept 2023):**
  - All 25 car brands failed. Mozilla called cars "the worst product category we have ever reviewed."
  - 84% share or sell data, and none met minimum security standards.
  - Nissan ranked worst per Mozilla; Tesla was also near the bottom.
  - Source: [Mozilla](https://www.mozillafoundation.org/fy-NL/privacynotincluded/articles/its-official-cars-are-the-worst-product-category-we-have-ever-reviewed-for-privacy/).
  - The report is now 3 years old, but no brand has fundamentally changed its model. Mozilla sunset the Privacy Not Included site in August 2026, so this report won't be updated ([Privacy Guides forum](https://discuss.privacyguides.net/t/mozillas-privacy-not-included-has-sunsetted/39887); single secondary source, Mozilla's notice not retrieved).
- **Security as a privacy issue:** in the Subaru STARLINK flaw (reported Nov 2024, published Jan 2025), an admin portal exposed about a year of precise location history for any US, Canadian or Japanese Subaru, searchable by name, email, phone or VIN. Subaru confirmed staff can access location data ([KBB](https://www.kbb.com/car-news/security-researchers-we-could-remotely-start-track-subarus), [SecurityWeek](https://www.securityweek.com/subaru-starlink-vulnerability-exposed-cars-to-remote-hacking/)). **Even if the automaker doesn't sell your data, it holds it.**

### 4.2 Countermeasures for telematics

**a) Formal opt-out / deactivation request (call the automaker, ask in writing for "deactivation of data transmission," and use CCPA deletion and opt-out-of-sale rights)**
- **Effectiveness: 3/5.** Stops sale and most collection by contract. You can't verify the modem is actually silent.
- **Cost:** free. **Legality:** legal; CCPA rights apply in CA.

**b) Dealer-performed deactivation of the telematics unit (TCU/DCM)**
- **Effectiveness: 4/5** if actually done.
- **Cost:** a dealer labor fee, if they'll do it. **Legality:** it's your property, and no US statute requires a working TCU.
- **Caveats:**
  - Loses automatic crash notification and SOS. Unconfirmed: the US has no EU-style eCall mandate.
  - May lose OTA safety-recall updates. Many recalls are now delivered over the air, so you must take the car to a dealer.
  - May lose remote unlock and app features.
  - Possible warranty disputes. Unconfirmed: Magnuson-Moss puts the burden on the manufacturer to show the modification caused the defect.
  - Some cars throw warnings, and the module may share a fuse with Bluetooth or audio ([PriusChat anecdote](https://priuschat.com/goto/post?id=3612434)).
  - This guide does not give DIY removal instructions.

**c) Buy an older, non-connected vehicle (roughly pre-2015, varies by brand) or a base trim without a modem**
- **Effectiveness: 4/5** against telematics, **0/5** against ALPR, since plates are still read.
- **Cost:** varies. Older cars lack newer crash-safety features. **Legality:** legal.

**d) Don't pair your phone or sync contacts with the infotainment system; use a rental-free / guest profile**
- **Effectiveness: 2/5.** Infotainment stores call logs, contacts and texts, which forensic tools extract. This does nothing about the TCU's location reporting.
- **Cost:** free. **Legality:** legal.
- Unconfirmed: forensic-extraction vendor claims (e.g., Berla iVe); no source fetched.

**e) Phone-as-key / app-based features (Tesla, BMW, Hyundai Digital Key, etc.)**
- **Effectiveness: 0/5** for privacy. They require the cloud account and constant location linkage, so avoid them if privacy is the goal (general reasoning; no source).

### 4.3 Insurance telematics (dongles and apps)
- Progressive Snapshot, State Farm Drive Safe & Save, Allstate Drivewise and similar programs log speed, braking, time of day, and often GPS.
- Allstate/Arity allegedly also collected driving data via third-party apps, *without* any insurance enrollment ([Texas AG](https://www.texasattorneygeneral.gov/news/releases/attorney-general-ken-paxton-sues-allstate-and-arity-unlawfully-collecting-using-and-selling-over-45), [The Register](https://www.theregister.com/2025/01/14/allstate_accused_of_paying_app/)).
- **Countermeasure: don't enroll; audit phone apps for driving-detection SDKs; deny "Motion & Fitness" and background location.** Effectiveness 3/5, cost free (you forgo discounts), legal.
- **Also:** request your free LexisNexis consumer disclosure report, which includes any telematics driving data insurers received ([LexisNexis consumer portal](https://consumer.risk.lexisnexis.com/request)). Verisk says it stopped selling driving-behavior reports in 2024 (§4.1), so LexisNexis is the one to check first.

### 4.4 Toll transponders (FasTrak / E-ZPass)
- Every toll gantry, and some non-toll readers, log the transponder ID and time. Pay-by-plate means ALPR is used anyway on toll roads.
- **CA protection:** Streets & Highways Code §31490 requires toll agencies to have privacy policies and retention limits. Disclosure to police requires a **search warrant**, with notice to the customer ([§31490](https://california.public.law/codes/streets_and_highways_code_section_31490), [SB 1268 analysis](https://www.leginfo.ca.gov/pub/09-10/bill/sen/sb_1251-1300/sb_1268_cfa_20100628_112751_asm_comm.html)).
- Toll agencies under §31490 are **excluded** from SB 34's ALPR definitions ([1798.90.5 via search summary](https://california.public.law/codes/civil_code_section_1798.90.5)).
- **Countermeasures:**
  - Keep the transponder in a Mylar bag when not on toll roads: effectiveness 2/5, about $5, legal. It doesn't help on the toll road itself.
  - Pay cash where possible (rare in CA now): effectiveness 1/5, since pay-by-plate still reads the plate.
  - Unconfirmed: an anonymous prepaid FasTrak account is sometimes possible.

### 4.5 TPMS (tire-pressure sensors)
- Each sensor broadcasts a **fixed, unencrypted ID** (315 MHz in the US). IMDEA researchers used about $100 receivers to capture more than 20,000 vehicles over 10 weeks, at ranges over 50 m. That is enough to re-identify cars without plates.
- TPMS is outside the UN cybersecurity certification scope ([IMDEA](https://networks.imdea.org/your-cars-tire-sensors-could-be-used-to-track-you/), [Help Net Security](https://www.helpnetsecurity.com/2026/03/03/tires-sensor-car-tracking-research/), paper: "Can't Hide Your Stride", IEEE WONS 2026).
- **Countermeasure:** none practical. TPMS is federally mandated on 2008+ cars (FMVSS 138; unconfirmed: standard text not fetched), so disabling it is not advised and may fail inspection or affect safety. Rating **0/5**; just note it as a threat-model item.
- No evidence was found of police or commercial TPMS tracking networks in the US as of Dec 2026. Today it's a research and stalker-grade risk.

### 4.6 Bluetooth and Wi-Fi from the car itself
- Infotainment units, dash cams, and phones-in-car beacon BT and Wi-Fi. Road-traffic sensors (e.g., BlueTOAD-type travel-time systems) log MAC addresses (unconfirmed).
- Modern phones randomize MACs; many head units don't.
- **Countermeasure:** turn off car Wi-Fi hotspot and discoverability. Effectiveness 1/5, free, legal.

### 4.7 Digital license plates (Reviver, CA)
- AB 984 (2022) legalized digital plates but restricted GPS to fleet vehicles.
- **AB 3138 (2024, Wilson)**, pushed by Reviver, removed that restriction ([EFF](https://www.eff.org/deeplinks/2024/08/digital-license-plates-and-deal-never-had-chance), [Senate Judiciary analysis](https://sjud.senate.ca.gov/media/1565)). Chapter number and signing date unconfirmed (leginfo and CalMatters returned 403).
- **Current law, VC 4854(a)(2)–(3)** ([VC 4854](https://california.public.law/codes/vehicle_code_section_4854)):
  - Location tech is still limited to fleet, commercial and occupational-license vehicles for now, but **"any vehicle may be offered an alternative device that includes vehicle location technology" starting 1 Jan 2027.**
  - The tracking must be capable of **permanent, nonreversible disabling**, and of manual on/off by the driver from inside the car, with no app, password or login needed.
  - Once disabled from inside the car, only someone inside the car can re-enable it. The owner, manufacturer, DMV or anyone else may not re-enable it remotely.
  - The plate must show a visual indicator when tracking is active.
- **Security history:** researchers were able to track GPS location of every Reviver plate and change displays, e.g. to mark cars as stolen ([KBB](https://www.kbb.com/car-news/hackers-track-cars-through-californias-digital-license-plates), [EFF](https://www.eff.org/deeplinks/2024/08/digital-license-plates-and-deal-never-had-chance)).
- **Advice:** don't buy a digital plate. If you have one, use the permanent location-disable option. Effectiveness of avoiding one: 5/5 for that specific vector; cost is free (saves about $20/month).

---

## 5. Legal notes — US and California

### 5.1 Fourth Amendment
- **US v. Jones (2012):** attaching a GPS tracker to a car and using it to monitor the car's movements is a search ([LII opinion](https://www.law.cornell.edu/supremecourt/text/10-1259)).
- **Carpenter v. United States (2018):** acquiring historical cell-site location data is a search and generally requires a warrant; footnote 3 holds that "accessing seven days of CSLI constitutes a Fourth Amendment search" and leaves shorter periods undecided ([LII opinion](https://www.law.cornell.edu/supremecourt/text/16-402)). The Fourth Circuit's *Leaders of a Beautiful Struggle v. Baltimore PD* (en banc, 2021) applied this reasoning to persistent aerial surveillance ([CA4 opinion](https://www.ca4.uscourts.gov/opinions/201495A.P.pdf); opinion not re-fetched in the fact-check pass).
- **Schmidt v. City of Norfolk** (E.D. Va., Institute for Justice, about 172–200 Flock cameras):
  - The motion to dismiss was denied in Feb 2025 ([IJ](https://ij.org/press-release/judge-rules-lawsuit-challenging-norfolks-use-of-flock-cameras-can-proceed/)).
  - **Summary judgment for the city on 27 Jan 2026.** The court held that Norfolk's Flock use was *not* a Fourth Amendment search and distinguished Carpenter and Beautiful Struggle ([Courthouse News](https://courthousenews.com/judge-holds-norfolks-license-plate-reader-use-constitutional/), [Munger Tolles](https://www.mto.com/achievement/mto-secures-favorable-ruling-for-city-of-norfolk-in-fourth-amendment-challenge/)).
  - **Appeal: 4th Cir. No. 26-1227 (*Lee Schmidt v. City of Norfolk*).** ACLU, ACLU of Virginia and EFF filed a joint amicus brief on 20 Apr 2026 asking for reversal ([ACLU](https://www.aclu.org/cases/schmidt-v-norfolk)). EPIC filed its own amicus brief ([EPIC](https://epic.org/epic-files-amicus-brief-arguing-citys-use-of-flock-alprs-violated-fourth-amendment/); page returned 403 in the fact-check pass). **Oral argument is calendared for Tuesday 26 Jan 2027, Richmond** (the court's calendar lists the issue as whether the district court erred in holding the Flock network "did not constitute a search") ([CA4 calendar](https://www.ca4.uscourts.gov/cal/internetcalJan262027.pdf)).
  - **Bottom line as of Dec 2026:** no federal appellate court has held ALPR networks to be a search.
- **Commonwealth v. McCarthy** (Mass. SJC 2020): a few ALPRs at bridges was not a search, but the court suggested a dense network could be ([Mass. SJC](https://law.justia.com/cases/massachusetts/supreme-court/2020/sjc-12746.html); unconfirmed in the fact-check pass: Justia returned 403, so this summary rests on the earlier note).

### 5.2 California
- **SB 34 (2015), Civ. Code 1798.90.5–.55:**
  - .51 / .53: ALPR operators and end-users must have security procedures and a published usage and privacy policy.
  - .52: access logs.
  - **.54: private right of action**, with actual damages but not less than **$2,500 liquidated**, punitive damages for willful violations, and attorney's fees ([1798.90.54](https://california.public.law/codes/civil_code_section_1798.90.54)).
  - **.55:** a public meeting for public comment is required before implementing an ALPR program. A public agency "shall not sell, share, or transfer ALPR information, except to another public agency" ([1798.90.55](https://california.public.law/codes/civil_code_section_1798.90.55)).
- **AG Bulletin 2023-DLE-06 (27 Oct 2023):** "public agency" means CA state and local agencies only. Sharing with **out-of-state or federal** agencies is prohibited, including via vendor databases ([bulletin PDF](https://oag.ca.gov/system/files/media/2023-dle-06.pdf), [EFF](https://www.eff.org/deeplinks/2023/10/victory-california-department-justice-declares-out-state-sharing-license-plate)). Police associations dispute this reading. ACLU NorCal found dozens of agencies still sharing in Jan 2024 ([ACLU NorCal letter](https://www.aclunc.org/sites/default/files/2024-01-31_letter_to_ag_bonta_re_sb_34_final.pdf)).
- **People v. City of El Cajon** (San Diego Superior Ct., filed 3 Oct 2025): a writ of mandate over El Cajon sharing Flock data with federal agencies and agencies in 26 other states. The AG filed a further motion on 21 Jan 2026 asking the court to halt the sharing immediately. **No ruling found as of 2026-12-25** ([AG press release](https://www.oag.ca.gov/news/press-releases/attorney-general-bonta-sues-el-cajon-illegally-sharing-license-plate-data-out), [AG Jan 2026](https://oag.ca.gov/node/617364), [CalMatters](https://calmatters.org/justice/2025/10/el-cajon-police-license-plate-data/)).
- **SB 274 (2025):**
  - Would have set a 60-day retention cap and DOJ audits.
  - **Vetoed by Newsom in Oct 2025** ([CalMatters](https://calmatters.org/economy/technology/2025/10/newsom-vetoes-license-plate-reader-regulations/)).
  - Every CA ALPR reform bill since 2022 has failed, including again in 2026 ([CalMatters Sept 2026](https://calmatters.org/economy/technology/2026/09/california-kills-flock-camera-regulation-again/)).
  - **CA has no statewide retention cap for local agencies.** CHP may keep LPR data "for no more than 60 days" except as evidence or for felony investigations, may not sell it, and may share it only with law enforcement (VC 2413(b)–(c)) ([VC 2413](https://california.public.law/codes/vehicle_code_section_2413)).
- **SB 34 does not restrict private ALPR operators from selling to private parties** in the same way. DRN-style data and HOA or retail Flock cameras are "ALPR operators" subject to the policy and security rules, but .55's sharing ban applies to *public agencies* only.
- **Plate-obscuring law:** VC 5201 and 5201.1 (see §3.6). As of 1 Jan 2026, using an ALPR-defeating device is a $250 per-violation offense for drivers.
- **DMV records:** CA DMV home addresses are confidential under VC 1808.21, and federal DPPA (18 U.S.C. §2721) limits DMV data disclosure. Both have broad exceptions for law enforcement, insurers, and towing or repossession ([DPPA](https://www.law.cornell.edu/uscode/text/18/2721); unconfirmed: DPPA exception list and VC 1808.21 not fetched in the fact-check pass). ALPR plus DMV lookup is how a plate becomes a name.
- **Digital plates:** AB 3138 (2024) allows location tracking in digital plates on any vehicle from 1 Jan 2027, with a mandatory in-car off switch (VC 4854; see §4.7).
- **FasTrak:** Sts. & Hy. Code §31490 imposes a warrant requirement and retention limits (see §4.4).

### 5.3 Other states (examples)
- **Virginia** HB 2724 (2025 Acts ch. 720), effective 1 July 2025 ([VSCC checklist](https://vscc.virginia.gov/ALPR%20Statutory%20Requirements%20Checklist%20April%202026%20FINAL.pdf), [Independent Institute](https://www.independent.org/article/2025/06/05/virginia-alpr-oversight-bill-privacy-license-plate-reader/)):
  - Permitted uses are limited.
  - **21-day purge** unless the data is tied to an investigation.
  - Led Flock to wall off VA from National Lookup.
- **Illinois** (2023 law): bars sharing ALPR data for immigration or abortion enforcement. The SoS audits found violations, which Flock disputes ([NPR Illinois](https://www.nprillinois.org/illinois/2025-08-27/hundreds-of-police-departments-use-camera-company-accused-of-breaking-state-law)).
- **New Hampshire** (RSA 261:75-b): plate records must be purged within **three minutes** unless the alarm leads to an arrest, citation, protective custody or a wanted vehicle. ALPRs may record plates only, not occupants ([NCSL ALPR statutes, updated 28 Sept 2026](https://www.ncsl.org/technology-and-communication/automated-license-plate-readers-state-statutes)).
- **Maine** (29-A MRSA §2117-A): ALPR use is banned except by DOT, State Police (truck screening) and law enforcement. Non-investigative data "may not be stored for more than 21 days." Violation is a Class E crime ([statute](https://legislature.maine.gov/statutes/29-A/title29-Asec2117-A.html)).
- **Minnesota** (§13.824): non-investigative data destroyed within **60 days**. No central state repository. Tracking a person under active investigation needs a warrant absent exigency. Public logs and biennial audits ([statute](https://www.revisor.mn.gov/statutes/cite/13.824)).
- **Vermont** (23 V.S.A. §§1607–1609): NCSL lists 18-month retention, with "active data" limited to the past 7 days and written requests required. NCSL's entry also shows conflicting effective dates and a ban clause, so check the statute itself before publishing ([NCSL](https://www.ncsl.org/technology-and-communication/automated-license-plate-readers-state-statutes)).

---

## 6. Ratings summary table

| # | Countermeasure | Effectiveness | Cost | Legality (US / CA) |
|---|---|---|---|---|
| 3.1 | Transit / bike / walk for sensitive trips | **4/5** | Low | Legal / Legal |
| 3.2 | Rideshare / taxi | 2/5 (shifts the data to Uber/Lyft) | $$ | Legal / Legal |
| 3.3 | Route around mapped cameras (DeFlock) | 2/5 | Free | Legal / Legal |
| 3.4 | Generic vehicle, no stickers or racks | 2/5 (only vs. fingerprinting) | Free–$$ | Legal / Legal |
| 3.5 | Legal plate frame | 0–1/5 | $10 | Legal if not covering characters / same (VC 5201(d)) |
| 3.6 | IR/reflective covers, sprays, tints | 1/5 | $20–100 + fines | Mostly illegal / **Illegal** (VC 5201(c),(d); 5201.1(b),(c)) |
| 3.7 | Adversarial plate stickers or overlays | 1–2/5 (lab, temporary) | $ | Likely illegal / **Illegal** (5201.1) |
| 3.7b | Adversarial body wrap (plate untouched) | 1/5 | $$$ | Legal / Legal |
| 3.8 | Flippers, no plate, fake plates, jammers | N/A | — | **Illegal** everywhere |
| 3.9 | Garage / off-street parking | 2/5 (vs. repo trucks) | Varies | Legal / Legal |
| 3.10 | CPRA, AG complaints, council action, SB 34 suits | 3/5 (community) | Time | Legal / Legal |
| 4.2a | Automaker opt-out / data-transmission deactivation request | 3/5 | Free | Legal / Legal (+CCPA) |
| 4.2b | Dealer deactivation of TCU/DCM | 4/5 | Labor fee; lose SOS/OTA | Legal (own property) |
| 4.2c | Older non-connected car | 4/5 vs. telematics; 0/5 vs. ALPR | Varies | Legal |
| 4.2d | Don't pair phone with infotainment | 2/5 | Free | Legal |
| 4.3 | Skip insurance telematics; audit apps | 3/5 | Lose discounts | Legal |
| 4.4 | Shield toll transponder when not tolling | 2/5 | $5 | Legal |
| 4.5 | TPMS | 0/5 (no practical fix; don't disable) | — | Disabling not advised (FMVSS 138) |
| 4.7 | Decline a digital plate / disable its GPS | 5/5 for that vector | Saves money | Legal |
| 2 | Passive RF detector (flock-you etc.) | 1/5 for evasion; useful for mapping and awareness | $15–40 | Legal if receive-only |

---

## 7. Verification log (2026-12-12)

Web search was unavailable in this pass (budget exhausted), so checks used direct fetches of primary sources only.

**Confirmed**
- VC 5201.1 text: (a) sell/manufacture ban, $1,000 per item; (b) operating with such a device; (c) altering reflective coating; $250 per violation for (b)/(c). AB 1085 effective 1 Jan 2026, signed 1 Oct 2025 (Carscoops).
- Schmidt v. Norfolk: 4th Cir. No. 26-1227 is on the 26 Jan 2027 Richmond calendar (CA4 PDF).
- AB 3138 mechanics, via current VC 4854: any vehicle from 1 Jan 2027; permanent disable; in-car on/off with no login; no remote re-enable; active-tracking indicator.
- VC 2413 (CHP 60-day cap; no sale; law-enforcement-only sharing). VC 5200 (front and rear plates). 47 U.S.C. §333. Jones. Carpenter (footnote 3, seven days).
- Other states: NH 3-minute purge; Maine 21 days and Class E crime; Minnesota 60 days (statute fetched).

**Corrected**
- Schmidt amici: the ACLU brief was joint with ACLU-VA and EFF (20 Apr 2026). "Cato" removed (no source).
- AB 3138: the "Ch. 756, signed 27 Sept 2024" detail was downgraded to unconfirmed. "Around 2027 per secondary reports" was replaced with the statutory 1 Jan 2027 date.
- Texas §504.945: now cited to the statute, with exact prohibited items and fines.

**Unconfirmed (hedged, not removed)**
- Visual descriptions of Flock, Vigilant/DRN, ELSAG and Axon units; Flex form factor.
- eCall, Magnuson-Moss, Berla, anonymous FasTrak, BlueTOAD.
- McCarthy (Justia 403). DPPA, VC 1808.21, VC 4462/4463, FMVSS 138.
- Vermont's current ALPR text (NCSL entry is internally inconsistent).

**Refresh 2026-12-25**
- Flock renamed its LPR line (Standard / Wide-Range / Long-Range / Flex LPR, LPR Pro); Falcon SR and Falcon Flex pages 404. Updated §1.1 and the §1 table.
- Texas v. Allstate/Arity: unresolved (Allstate Corp. dismissed for jurisdiction April 2025; Arity appeal argued May 2026; sanctions motion October 2026).
- Verisk exited automaker driving data in 2024; LexisNexis consumer portal URL added.
- Mozilla Privacy Not Included sunset August 2026 (single secondary source).
- Dead links: Axon Fleet 3 guide now points at an archive.org snapshot; CVE-2025-59403 now cites NVD.
- El Cajon: still no ruling found; the "100+ agencies" figure was replaced with the AG's "26 states plus federal" wording.

**Still open**
- El Cajon ruling.
- DeFlock camera counts.
- Flock National Lookup settings for CA.
- Axon fixed-ALPR product.
- Texas v. GM status; Arity appeal decision.
- AB 3138 chapter number.
