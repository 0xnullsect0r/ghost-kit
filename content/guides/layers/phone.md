# Ghost Kit research notes: Phone and radios layer

Research date: 2026-12-12; fact-check refresh 2026-12-25 (see §6). Scope: US, with California notes. Status: research notes, not final copy.

**Verification legend.** Claims cite URLs. **[V]** means the source was fetched or search-confirmed this session. **[NR]** meant "not re-verified." A fact-check pass on 2026-12-12 (see the Verification log at the end) resolved every [NR] tag: each one is now confirmed with a URL, corrected, or rewritten as "unconfirmed:". **"unconfirmed:"** means we could not verify it, so do not publish it as fact. Where sources disagree, the note says so.

---

## 0. The core truth (put this at the top of the chapter)

A phone that is switched on and connected to a carrier is a location beacon, and that is how the cellular network works by design. The tower has to know roughly where you are to deliver calls. Everything in this chapter either (a) cuts the extra leakage on top of that unavoidable beacon (ad-tech, Wi-Fi, Bluetooth, Google/Apple accounts), or (b) separates you from the beacon (leaving the phone home, or a Faraday bag). Software settings cannot stop the carrier from knowing which towers your SIM is using. Only physical separation does.

---

## 1. Threats

### 1.1 Carrier location data (CSLI, tower dumps)
- **Carpenter v. United States (2018):** Getting 7 or more days of historical cell-site location information (CSLI) from a carrier is a Fourth Amendment search, so police generally need a warrant. https://www.supremecourt.gov/opinions/17pdf/16-402_h315.pdf [V]
  - Honest limit: Carpenter is narrow. The opinion calls itself "a narrow one" and expressly declines to address real-time CSLI, tower dumps, and "collection techniques involving foreign affairs or national security" (slip op. at 17–18) [V]. Carriers still hold the data. A warrant is a speed bump, not a wall.
- **Tower dumps:** A tower dump pulls every phone that touched a tower during a time window. On **August 5, 2026**, US District Judge Carlton Reeves (S.D. Miss.) held in *In re Four Applications for Search Warrants Seeking Information Associated With Particular Cellular Towers*, No. 3:25-CR-38, that tower dumps are Fourth Amendment searches and impermissible general warrants, and that **no** tower-dump warrant can satisfy the Fourth Amendment. A magistrate judge had denied the FBI's applications in February 2025 and a narrower set in June 2025; Reeves affirmed. DOJ appealed to the 5th Circuit, then moved to dismiss its own appeal ("has determined not to proceed"), so the ruling stands, but it binds no other court. The 8th Circuit went the other way in *United States v. James*, 3 F.4th 1102 (2021). https://www.arnoldporter.com/en/perspectives/blogs/enforcement-edge/2026/08/signal-lost-mississippi-federal-court-declares-tower-dump-warrants-unconstitutional ; https://storage.courtlistener.com/recap/gov.uscourts.mssd.127963/gov.uscourts.mssd.127963.6.0.pdf ; https://www.rawstory.com/trump-doj-2678583812/ [V. Correction: the earlier draft dated the ruling to February 2025, which was the magistrate's first denial. The appeal dismissal rests on one secondary source.] A Nevada federal judge also called a tower dump unconstitutional in April 2025 but admitted the evidence under good faith. https://404media.co/judge-rules-blanket-search-of-cell-tower-data-unconstitutional [V, paywalled after the intro]
- **Carrier records are the backstop.** Even a perfectly hardened handset leaks to the carrier: IMSI (SIM identity), IMEI (hardware identity), the towers used, and timing.
- **Carriers have sold location before.** In April 2024 the FCC fined AT&T (about $57M), Verizon (about $47M) and T-Mobile/Sprint ($92M) for selling customer location through aggregators without consent. On June 4, 2026 the Supreme Court upheld the AT&T and Verizon fines 8-1 (*FCC v. AT&T*, Roberts, C.J.; Thomas dissenting). The D.C. Circuit had already upheld T-Mobile's in August 2025. https://therecord.media/supreme-court-rules-fcc-fines-telecom-location-data-legal [V] Carriers also run opt-out marketing and analytics programs on your usage data; see §2.15.

### 1.2 Geofence warrants: SCOTUS decided this in 2026
- **Google moved Timeline (Location History) on-device.** Announced December 2023 and rolled out through 2024–25. Per Google's own SCOTUS amicus brief, Location History that was stored on its servers had been deleted or migrated by July 2025, and Google "can no longer respond" to Location History geofence warrants. https://9to5google.com/2023/12/12/google-location-history-timeline-device/ ; https://9to5google.com/2024/12/11/google-maps-on-device-timeline/ ; https://www.supremecourt.gov/DocketPDF/25/25-112/399674/20260302134430681_25-112%20Google%20Chatrie%20Amicus.final.pdf [V]
  - Caveat: this covers only Location History. Other Google data (Web & App Activity, IP logs, account data) and data held by other companies are unaffected. The on-device Timeline also ends up in your encrypted cloud backup if you enable that.
- **5th Cir., United States v. Smith (Aug. 9, 2024):** Geofence warrants are "general warrants" and categorically unconstitutional. In that case evidence still came in under good faith. https://www.ca5.uscourts.gov/Opinions/pub/23/23-60321-CR0.pdf ; https://www.eff.org/deeplinks/2024/08/federal-appeals-court-finds-geofence-warrants-are-categorically-unconstitutional [V]
- **4th Cir., Chatrie:** The panel held there was no search (107 F.4th 319, 2024), and the en banc court affirmed in a fractured decision (2025). Then:
- **SCOTUS, Chatrie v. United States, No. 25-112 (decided June 29, 2026, 6-3, Kagan, J.):** Getting Google Location History through a geofence warrant **is a Fourth Amendment search.** The Court relied on Carpenter and rejected the third-party-doctrine argument, holding that consenting to Google's collection did not waive privacy. The fact that police looked at only a short window did not matter. The Court **did not** hold geofence warrants categorically unconstitutional. It remanded to decide probable cause, particularity and reasonableness, and left good faith unaddressed. Alito dissented, joined in part by Thomas and Barrett. Gorsuch concurred on property grounds. https://www.scotusblog.com/2026/06/court-rules-that-law-enforcements-use-of-geofence-warrant-was-a-search/ ; https://www.congress.gov/crs-product/LSB11274 ; https://www.law.cornell.edu/supct/cert/25-112 [V]
  - Remand: briefing is under way in the 4th Circuit (CDT filed an amicus brief "on remand" in September 2026). As of 2026-12-25 we found no remand decision. https://cdt.org/wp-content/uploads/2026/09/Dkt-128-Corrected-Center-for-Democracy-and-Technology-Amicus-Curiae-Brief.pdf [V] Unconfirmed: a single secondary source says argument was set for December 9, 2026. https://legaldesire.com/geofence-warrants/
  - **Honest takeaway:** You now need a warrant. The open question is what a valid geofence warrant looks like, not whether one can exist. Also, the government's workaround for geofence warrants is to **buy** the same kind of data from brokers (next section), which Chatrie does not touch.

### 1.3 Ad-tech location brokers sold to government
This is the biggest leak most people can actually reduce. Apps with an SDK or ad library leak GPS plus the advertising ID. Brokers aggregate that data, and agencies buy it, often without a warrant, on the theory that buying data is not "compelling" it.
- **Fog Reveal (Fog Data Science):** A point-and-click tool sold to local police. It follows devices by ad ID, and police typically used it without a warrant. EFF documented about 18 agencies, and AP found about 40 contracts. https://www.eff.org/deeplinks/2022/08/inside-fog-data-science-secretive-company-selling-mass-surveillance-local-police ; https://www.eff.org/deeplinks/2022/08/fog-revealed-guided-tour-how-cops-can-browse-your-location-data [V]
- **Babel Street Locate X:** 404 Media and Atlas Privacy followed one phone from an Alabama home to a Florida abortion clinic. Access was obtained just by claiming future law-enforcement work. Demos also showed identifying jurors and tracking kids at school. https://www.404media.co/inside-the-u-s-government-bought-tool-that-can-track-phones-at-abortion-clinics/ ; https://www.eff.org/deeplinks/2024/12/location-tracking-tools-endanger-abortion-access-lawmakers-must-act-now [V]
- **Venntel / Gravy Analytics:**
  - FTC final order, January 14, 2025. It bans selling or using *sensitive* location data, **but carves out national security and law enforcement uses.** Vote 5-0. https://www.ftc.gov/news-events/news/press-releases/2025/01/ftc-finalizes-order-prohibiting-gravy-analytics-venntel-selling-sensitive-location-data [V]
  - January 2025 breach: a hacker took files through a misappropriated AWS key (Unacast notice to the Norwegian DPA). The samples showed location data from dating, health, transit and game apps, which proved that data from ordinary apps ends up in broker data sets. 404 Media first reported it on January 7, 2025. https://404media.co/hackers-claim-massive-breach-of-location-data-giant-threaten-to-leak-data ; https://techcrunch.com/2025/01/13/gravy-analytics-data-broker-breach-trove-of-location-data-threatens-privacy-millions/ ; https://www.malwarebytes.com/blog/news/2025/01/massive-breach-at-location-data-seller-millions-of-users-affected [V]
- **Mobilewalla:** FTC final order January 14, 2025, banning sales of sensitive location data. Vote 4-1 (Holyoak dissenting). https://www.ftc.gov/node/87190 ; https://www.hunton.com/privacy-and-cybersecurity-law-blog/ftc-finalizes-orders-against-data-brokers-over-sensitive-location-data [V]
- **X-Mode / Outlogic:** FTC order announced January 9, 2024, prohibiting sales of sensitive location data, and finalized April 12, 2024 (vote 3-0-2). https://www.ftc.gov/news-events/news/press-releases/2024/01/ftc-order-prohibits-data-broker-x-mode-social-outlogic-selling-sensitive-location-data ; https://www.ftc.gov/news-events/news/press-releases/2024/04/ftc-finalizes-order-x-mode-successor-outlogic-prohibiting-it-sharing-or-selling-sensitive-location [V]
- **Kochava:** FTC v. Kochava (D. Idaho, filed August 29, 2022). After a February 5, 2024 ruling on the motion to dismiss and a second amended complaint (July 15, 2024), the case **settled**. A proposed stipulated order was filed May 4, 2026, and the stipulated order was filed June 26, 2026 (the FTC case page still lists the matter as "Pending" in December 2026). It bars Kochava and its subsidiary from selling, sharing or disclosing sensitive location data without consumer consent. https://www.ftc.gov/legal-library/browse/cases-proceedings/ftc-v-kochava-inc [V]
- **ICE + Penlink "Webloc"/"Tangles" (2025–26):** ICE bought licenses worth up to about $2.3M for September 2025 to September 2026. Webloc is ad-based geolocation covering up to about 500M devices, and ICE's internal legal view reportedly treats it as warrantless. This reverses DHS's January 2024 statement that it had stopped buying commercial telemetry data. https://www.404media.co/inside-ices-tool-to-monitor-phones-in-entire-neighborhoods/ ; https://citizenlab.ca/research/analysis-of-penlinks-ad-based-geolocation-surveillance-tech/ [V]
- **Honest takeaway:** The FTC orders ban **sensitive-location** sales by **named companies**, with law-enforcement carve-outs. They do not stop the market. The only reliable defense is to **not generate the data**: few apps, no location permission, no ad ID.

### 1.4 RTB bidstream
- Every ad auction broadcasts device info, IP, coarse or precise location and an ad ID to many bidders. A bidder does not need to win the auction to keep the data. That makes it possible to get location without any SDK in the app, so "I only granted location to one trustworthy app" is not enough if ad-supported apps can see your IP or location. ICCL estimated in May 2022 that the RTB industry exposes the average US person's online activity and location **747 times a day** (376 in Europe). https://www.iccl.ie/digital-data/iccl-report-on-the-scale-of-real-time-bidding-data-broadcasts-in-the-u-s-and-europe/ [V] 404 Media reported on January 24, 2024 that Patternz, a tool marketed to national-security agencies, builds profiles from ads in ordinary apps through the RTB supply chain, and that Google and PubMatic cut off a linked firm. https://www.404media.co/inside-global-phone-spy-tool-patternz-nuviad-real-time-bidding/ [V] (The earlier draft also said Locate X draws on bidstream data. That was not verified, so it has been removed.)
- **Defense:** Avoid ad-supported apps. Use a system-wide ad/tracker blocker (DNS-level: NextDNS, AdGuard DNS, or GrapheneOS + Private DNS). Deny location permission.

### 1.5 IMSI catchers / cell-site simulators (CSS)
- **What they do:** They impersonate a tower to force phones to reveal their IMSI, to locate phones, and sometimes to downgrade them to 2G.
- **EFF Rayhunter (launched March 2025):** Open-source software for a cheap mobile hotspot. The first supported device was the Orbic RC400L (about $20–30); more devices have been added since. It analyzes control-plane traffic and flags 2G downgrades and "IMSI sent without authentication." It caught every attack run by a commercial CSS in EFF's tests. Field hits included a Turks and Caicos cruise port and repeated hits in Chicago and New York, none near protests. https://www.eff.org/deeplinks/2025/03/meet-rayhunter-new-open-source-tool-eff-detect-cellular-spying ; https://www.eff.org/deeplinks/2025/09/rayhunter-what-we-have-found-so-far ; https://github.com/EFForg/rayhunter (EFF repo, GPL-3.0) [V]
- **Honest limits (EFF's own):** EFF cannot prove a negative, its signatures may miss US law-enforcement techniques, and the 2G signature false-positives in countries that still run 2G. EFF advises consulting a lawyer before running it abroad. **It detects; it does not protect.**

### 1.6 SS7 / Diameter (carrier signaling)
- Attackers with access to the interconnect between carriers can query a phone's location without touching the phone. A former CISA official told the FCC of "numerous" unauthorized location-tracking incidents against US subscribers. CTIA says carriers have detected none since 2018. https://404media.co/cyber-official-speaks-out-reveals-mobile-network-attacks-in-u-s [V]
- **Citizen Lab "Bad Connection" (April 23, 2026):** Commercial surveillance vendors were exploiting telecom interconnects for covert, long-running location tracking, including SIM-level commands sent by SMS (STA2). https://citizenlab.ca/research/uncovering-global-telecom-exploitation-by-covert-surveillance-actors/ ; https://techcrunch.com/2026/04/23/surveillance-vendors-caught-abusing-access-to-telcos-to-track-peoples-phone-locations-researchers-say/ [V]
- **Enea (July 2025):** A surveillance vendor was using a new SS7 filter-bypass technique. https://techcrunch.com/2025/07/18/a-surveillance-vendor-was-caught-exploiting-a-new-ss7-attack-to-track-peoples-phone-locations [V]
- **Honest takeaway:** Nothing on the handset fixes SS7 or Diameter. The only mitigations are no SIM (Wi-Fi only), or a carrier that hardens signaling. Cape claims "enhanced signaling protection" but publishes no technical detail.

### 1.7 Wi-Fi MAC / probe tracking
- Retail and municipal analytics sensors log Wi-Fi probe requests. Randomized MACs help, but research shows re-identification through probe-request contents (information elements, sequence numbers, timing) and through implementation flaws. https://arxiv.org/pdf/1703.02874 ; https://arxiv.org/pdf/2412.10548 ; https://arxiv.org/pdf/2206.10927 [V]
- **"Hidden" SSIDs make it worse.** To find a hidden network, your phone has to call out its name everywhere it goes. Apple recommends against hidden networks, saying that hiding the name "doesn't conceal the network from detection" and that "using a hidden network might expose information that can be used to identify you." https://support.apple.com/en-us/102766 [V]

### 1.8 Bluetooth LE tracking: theirs and yours
- **Unknown-tracker alerts:** Android alerts on Find Hub tags and AirTags and offers a manual scan. https://support.google.com/android/answer/13658562 [V] Apple and Google are standardizing cross-platform alerts in the IETF DULT working group. https://datatracker.ietf.org/wg/dult/about/ [V]
- **AirGuard** (TU Darmstadt SEEMOO, open source) adds proactive background scanning on Android. Its current store description names AirTags and other Find My devices, Samsung SmartTags and Google Find My Device (Find Hub) trackers. https://github.com/seemoo-lab/AirGuard ; https://github.com/seemoo-lab/AirGuard/blob/main/fastlane/metadata/android/en-US/full_description.txt [V] Tile is not named, so don't claim Tile coverage. Also mentioned in IETF 117 slides https://datatracker.ietf.org/meeting/117/materials/slides-117-dult-detecting-unwanted-location-trackers-rev-e-00 [V]
- **Your own BLE devices** (earbuds, watches, fitness bands, car head units, TPMS sensors) often broadcast stable or linkable identifiers.
  - NDSS 2025: earbud-class BLE packets can carry identifiers that let cheap sniffers track the owner. https://ndss-symposium.org/wp-content/uploads/2025-703-paper.pdf [V]
  - UCSD (IEEE S&P 2022): physical-layer BLE fingerprinting works for many devices with equipment under $200, though only reliably under limited conditions. https://wcsng.ucsd.edu/files/sp22_paper.pdf [V]
  - EFF: Texas border "TraffiCatch" collects Bluetooth and Wi-Fi identifiers from passing cars alongside license-plate reads. https://www.eff.org/deeplinks/2024/05/add-bluetooth-long-list-border-surveillance-technologies [V]
- **Find My / Find Hub:** Your phone is both a node in a crowdsourced tracking network and a findable item. Google says that on supported devices, "like the Pixel 8 series," the Find Hub network "can still locate the phone for several hours after it's turned off." This requires the "With network" offline-finding option, with Bluetooth and Location on at shutdown. https://support.google.com/android/answer/3265955 [V] iPhones do the same: with "Find My network" on, an iPhone can be located for about 24 hours after a manual power-off, and in Power Reserve after the battery dies (iOS 15.2+). The power-off screen shows "iPhone Findable After Power Off." https://www.engadget.com/2247577/how-to-find-iphone-when-off/ [V, secondary; Apple's settings text quoted on Apple Community says the network "lets you locate this iPhone even when it's offline, in power reserve mode, and after power off"]. To stop it, turn off Settings > [your name] > Find My > Find My iPhone > Find My network (iPhone) or Find Hub's offline finding (Android).

### 1.9 Identifiers: IMEI, SIM, phone number
- **IMEI:** This is burned-in hardware identity, logged by the carrier on every attach. Swapping the SIM does not change it. A "new SIM in the old phone" is linked instantly.
- **SIM registration:** The US has **no** SIM-registration law. Postpaid service requires identity because of the credit check. Prepaid can be bought with cash at retail, though store cameras, payment records and activation IP are the weak points. (Unconfirmed: we found no federal SIM-registration statute, but we have no citation for the absence. Get one before publishing.)
- **Phone number** is the universal cross-database join key (KYC, 2FA, data brokers, messaging apps). Treat it like a Social Security number.
- **AT&T "Hemisphere" / "Data Analytical Services" (DAS).** A White House drug-policy (ONDCP) funded program that lets law enforcement ask AT&T analysts to search and "chain" call records going back decades, adding billions of records a day, without a warrant. Wyden's November 20, 2023 letter to the Attorney General laid it out; ONDCP gave it $6.19M between 2009 and 2022. 404 Media later reported ICE paying for DAS access. https://www.wyden.senate.gov/imo/media/doc/wyden_hemisphere_surveillance_letter_112023.pdf ; https://404media.co/ice-is-paying-at-t-to-dig-through-a-mountain-of-call-records-hemisphere-data-analytical-services [V] Nothing on the handset touches it; it's one more reason the phone number is the join key.

### 1.10 Push notifications
- In December 2023, Wyden disclosed that governments were requesting push-notification records from Apple and Google. Those records reveal which app got a notification and when, linked to an account. Apple now requires a 2703(d) order or a warrant, and Google says it already required judicial process. https://www.wyden.senate.gov/news/press-releases/wyden-seeks-answers-from-justice-department-on-alleged-surveillance-of-apple-and-google-mobile-push-notifications ; https://techcrunch.com/2023/12/13/apple-push-notifications-government-warrant/ [V]
- **Mitigation:** Fewer apps with push. Signal and some others send content-free pushes, but metadata (which app, when) still exists. On GrapheneOS without Play, apps can use UnifiedPush or polling.

### 1.11 Keyboards and apps
- Third-party and cloud keyboards can transmit keystrokes. Stock Gboard and SwiftKey have cloud and "improve" features. Use the default keyboard with cloud features off, or an offline keyboard (FUTO Keyboard, HeliBoard). (Unconfirmed: no sources were fetched for this section. It is general advice, not a verified product claim.)

---

## 2. Countermeasures, with honest ratings

Effectiveness is rated against **mass/dragnet surveillance** (brokers, dumps, geofences, passive sensors), not a targeted adversary with a warrant on you. 5/5 means "defeats this vector." 1/5 means "cosmetic."

### 2.1 GrapheneOS on a Pixel
Features confirmed from https://grapheneos.org/features [V]:
- Per-connection Wi-Fi MAC randomization by default, with the DHCP client state flushed before reconnecting.
- LTE-only mode, which removes the 2G, 3G and 5G attack surface. It is an option, and the features page does not say it is on by default. 2G can be disabled even where carrier config forbids it.
- Sensors permission toggle (apps get zeroed data) and a Network permission toggle (an app can be blocked from all network access).
- Google Play optional and sandboxed as a regular app with "absolutely no special access." Location requests are rerouted to GrapheneOS's own service.
- Opt-in network location. Users choose between GrapheneOS's proxy to Apple's service and Apple's service directly. GrapheneOS is building its own database.
- Auto-reboot after 18 h by default (configurable from 10 min to 72 h; returns the phone to its encrypted before-first-unlock state). USB-C defaults to "charging-only when locked," which blocks new USB data connections while locked. A duress PIN/password wipes the phone and its eSIMs. Entering the duress PIN at the SIM-PIN prompt does not currently trigger the wipe.
- Optional Bluetooth and Wi-Fi auto-off timers.

Hardware: Pixel only today. As of December 2026 GrapheneOS supports the Pixel 6a through the Pixel 10 series and 10a, with experimental Pixel 11 support (release 2026121000). It recommends the Pixel 8 or newer; the Pixel 6 and 6 Pro reached end of life in October 2026 and get only stopgap extended releases. https://grapheneos.org/faq [V] A Motorola partnership was announced at MWC 2026. GrapheneOS says compatible Motorola devices are coming in 2027, starting with flagships priced above Pixels. https://9to5google.com/2026/03/01/motorola-confirms-grapheneos-partnership-for-a-future-smartphone-porting-features/ ; https://www.techrepublic.com/article/news-motorola-grapheneos-partnership-2027/ [V]

Honest limits: It does nothing about carrier CSLI, SS7 or tower dumps. Installing ad-SDK-laden apps through sandboxed Play still leaks ad-tech data, although the ad ID is absent unless Play services is installed.

### 2.2 iOS Lockdown Mode
It disables 2G and 3G, so it is the only documented iPhone 2G-off switch. (Turn it on at Settings > Privacy & Security > Lockdown Mode.) It also stops auto-joining nonsecure Wi-Fi, disables JIT JavaScript, blocks FaceTime calls from unknown callers, and more. It is built against targeted spyware, not dragnet location. https://support.apple.com/en-us/105120 [V]

### 2.3 Ad ID, location permission and scanning settings
- **iOS (18 and 26):** Settings > Privacy & Security > Tracking, turn off "Allow Apps to Request to Track." Under Settings > Privacy & Security > Location Services, give each app "While Using" or "Never" and turn Precise Location off per app. Then Location Services > System Services > turn off **Significant Locations & Routes** (renamed from "Significant Locations"; Clear History is on the same screen). https://support.apple.com/guide/personal-safety/ips9bf20ad2f/web ; https://www.apple.com/legal/privacy/data/en/location-services/ [V]
- **Android:** **Delete** (not reset) the advertising ID. On a Pixel: Settings > Security & privacy > Privacy controls > Ads > Delete advertising ID; on other phones search Settings for "Ads," or use Settings > Google > All services > Privacy & security > Ads. https://support.google.com/android/answer/13720755 ; https://thenai.org/opt-out/mobile-opt-out/ [V] Google confirms that ad-ID deletion started with Android 12 in late 2021 and reached all Google Play devices on April 1, 2022. After deletion, apps get "a string of zeros instead of the identifier." https://support.google.com/googleplay/android-developer/answer/6048248 [V] Then Settings > Location > Location services: turn off Wi-Fi scanning and Bluetooth scanning (Android 12 and later). If those stay on, the radios scan even when "off." https://support.google.com/android/answer/3467281 [V] Samsung and other vendors move these menus; search Settings for "scanning."
- **Account location history:** Google Timeline now lives on the device (§1.2), but Web & App Activity can still store location with your account; pause it at myactivity.google.com. https://support.google.com/android/answer/3467281 (location settings overview) [V]
- **Honest limit:** These cut SDK and RTB leakage a lot, but apps can still fingerprint you and still see your IP. Rated 3/5.

### 2.4 Airplane mode
On modern phones, airplane mode stops cellular transmission. But Wi-Fi and Bluetooth can be re-enabled while it is on, and iOS and Android remember that choice. You also have to trust the baseband firmware and OS. Some phones still beacon over BLE while powered off. This is confirmed for Pixel 8-series Find Hub ("several hours after it's turned off," https://support.google.com/android/answer/3265955 [V]). iPhones with the Find My network on behave the same way (§1.8). It is fine against casual collection. It is not proof against a capable adversary. Rated 3/5.

### 2.5 Faraday bags
- **Evidence:** NIJ/NLECTC tested a forensic pouch (Select Fabricators SFP1215W, 2012), which blocked all cellular connections in testing. https://www.ojp.gov/pdffiles1/nij/nlectc/239597.pdf [V]
- **Brand tests:** An independent New Zealand distributor test (methodology unpublished) found Mission Darkness's non-window phone bag passed both its cellular test (31 dB) and Wi-Fi test (53 dB). An approximately NZ$30 Amazon bag failed both. https://custodi.co.nz/behind-the-shield-not-all-faraday-bags-are-created-equal/ [V, but this is a retailer test with a conflict of interest]
- **Common materials:** Mylar emergency blankets and ESD bags measured around 7 dB, which is useless. Unconfirmed: this is attributed to Matt Blaze's testing but was reported secondhand only, and the primary source was not found. Treat the 7 dB figure as unconfirmed.
- **Practical rules:**
  - Buy a bag that publishes third-party attenuation data across 700 MHz to 6 GHz (cellular, Wi-Fi, BLE, GPS). Mission Darkness, the OffGrid/SLNT class and forensic brands are examples.
  - Close the roll-top or double fold every time.
  - **Test it yourself:** put the phone inside, call it and send a text. Then do the same with a Bluetooth speaker paired and see whether the audio drops. Repeat every few months, because seams and fabric wear out.
  - The phone keeps transmitting at maximum power while searching for a signal, so its battery drains. Its last tower before you sealed the bag is still logged.
- Legal everywhere in the US. Passive shielding is not jamming.
- Rated 5/5 when the bag is tested and properly closed, and 1/5 for an untested cheap bag.

### 2.6 Leaving the phone home
This is the only measure that fully separates *you* from the beacon. But a phone that is *always* with you and suddenly stays home is an anomaly, and "phone went dark" is itself a signal in pattern-of-life analysis. Wearables, cars and other people's phones (contact discovery, photos) can still place you. Rated 5/5 for the phone vector. It cannot help with ALPR or face recognition, which are covered in other chapters.

### 2.7 "Burner" phones
Why they usually fail:
- **Co-location.** The burner and your main phone travel together, ping the same towers and go home to the same address. Correlating them is trivial for anyone with carrier records or broker data.
- **IMEI reuse.** Putting a new SIM in an old phone, or the burner SIM in your main phone, links them.
- **Contact graph.** Calling the same people as your main phone links the two numbers.
- **Purchase trail.** Store cameras, card payment, loyalty accounts, the activation IP and the license plate of the car you arrived in.
- **Activation location.** Activating at home links the burner to home.

When they can work: bought with cash, by someone careful, activated away from home over public Wi-Fi without your other devices present, **never** turned on near your main phone or home, a single purpose, and short-lived. That is a very demanding discipline. Rated 2/5 in practice, 4/5 with near-perfect operational security.

Legal: Prepaid bought with cash is legal. There is no federal SIM registration. Lying on a carrier form may violate its terms or other laws. **Do not change an IMEI. In the US it is a federal crime.** 18 U.S.C. §1029(a)(9) makes it a crime to knowingly use or possess "hardware or software, knowing it has been configured to insert or modify telecommunication identifying information." That term covers any "number or signal that identifies a specific telecommunications instrument" (§1029(e)(11)). On its face, (a)(9) has **no intent-to-defraud element**, though there are narrow carrier, research and law-enforcement exceptions. The penalty is up to 15 years for a first offense, plus forfeiture. https://www.law.cornell.edu/uscode/text/18/1029 [V] (Correction: the earlier draft said only that it was "illegal in some jurisdictions.")

### 2.8 Data-only and privacy SIMs
- **Silent.link:** A no-KYC, data-only eSIM paid in crypto. It works as a roaming SIM, so the local carrier sees a foreign IMSI rather than a US identity. It is expensive per GB, and anonymity depends entirely on how you pay. https://discuss.privacyguides.net/t/experience-with-silent-link/19242 ; https://mybestsim.com/en/provider/review-silent-esim/ [V, secondary only. The provider's own claims are not independently audited.]
  - Honest limit: The tower still sees the IMEI and locates the device. You get **identity separation, not location privacy.**
- **Cape (cape.co):** Exited beta and launched to consumers on January 27, 2026. Price is $99/mo including taxes, or $70/mo for life if you join before December 31, 2026. It runs its own mobile core on AT&T (and per third parties, T-Mobile) towers. It does not ask for name or address at payment, rotates your IMSI daily, includes "enhanced signaling protection" and encrypted voicemail, and complies with CALEA. It says it challenges overbroad requests and notifies users when allowed. https://www.cape.co/faqs ; https://www.fastcompany.com/91549081/cape-world-changing-ideas-2026 ; https://underratedprivacy.com/blog/cape-privacy-first-mobile-carrier/ [V]
  - Honest limit: Daily IMSI rotation defeats some passive IMSI correlation, but the IMEI is still constant and towers still see the device. Cape *minimizes what exists to be subpoenaed*, which is valuable against dragnet requests and data sales. It does not make you anonymous. Rated 3/5.

### 2.9 VoIP numbers (JMP.chat)
A US or Canadian number delivered over XMPP (Cheogram app), with an open-source, AGPL stack. It lets you give out a number that is not tied to your SIM or carrier account. https://jmp.chat/faq ; https://blog.jmp.chat/tag/cheogram [V]
- Honest limit: SMS and calls are not end-to-end encrypted on the phone-network side. Many banks and services reject VoIP numbers for 2FA or KYC. Payment links the number to you unless you pay privately.
- Rated 3/5 as a **number-compartmentalization** tool, 0/5 for location.

### 2.10 Signal
- Content is end-to-end encrypted, and sealed sender hides the sender from Signal's servers.
- Subpoena returns have been limited to account creation time and last connection time. The latest published are two DC federal grand jury subpoenas, March 6, 2026 (37 numbers) and November 3, 2026. https://signal.org/bigbrother/ ; https://signal.org/bigbrother/district-of-columbia/ [V]
- **Usernames (2024):** Hide your number from contacts. Set "Who can find me by number: Nobody." But a phone number is still required to register, and Signal can be compelled to link an *active* username to the phone number. Rotate or delete usernames after use. Signal's February 20, 2024 post confirms usernames, the "Who can find me by my number: Nobody" setting, and that "you will still need a phone number to sign up." https://signal.org/blog/phone-number-privacy-usernames/ [V] ; compelled-linking point: https://theintercept.com/2024/03/04/signal-app-username-phone-number-privacy/ (unconfirmed: this article was not re-fetched on 2026-12-12)
- Rated 4/5 for content and metadata, 0/5 for location.

### 2.11 Tracker scanning
- Android built-in alerts for Find Hub tags and AirTags, with a manual scan at Settings > Safety & emergency > Unknown tracker alerts > Scan now (https://support.google.com/android/answer/13658562 [V]), AirGuard on Android (§1.8), and iOS built-in alerts. Apple's Tracker Detect app for Android is still on Google Play (last updated December 2025) but only scans when you open it. (Unconfirmed: any measured comparison with AirGuard.)
- Rated 3/5 against stalker tags. It does nothing about government surveillance.

### 2.12 BLE hygiene
- Turn Bluetooth fully off, and on Android also turn Bluetooth *scanning* off.
- Do not wear a smartwatch or fitness band when it matters. Put earbuds in their case, or better, leave them home.
- Do not pair your phone with rental or borrowed cars (see 2.14).
- Rated 3/5.

### 2.13 Wi-Fi hygiene
- Turn Wi-Fi off when you leave home.
- Forget saved networks, especially hidden SSIDs and generic names like "attwifi," and turn off auto-join.
- Use per-network or per-connection randomized MAC (GrapheneOS defaults to per-connection), and turn off Wi-Fi scanning.
- Rated 3/5.

### 2.14 Car Bluetooth and infotainment
- Pairing can copy your contacts, call logs and texts into the head unit. Forensic vendor Berla (iVe) sells tools to law enforcement and others that pull "critical information stored within vehicle systems" from vehicle networks, circuit boards and memory chips, and through USB and SD ports. https://berla.co/ [V] Unconfirmed: that Berla specifically extracts paired-phone contacts, call logs and SMS. Berla's homepage does not list data types, so get a Berla data sheet or press report before publishing that detail.
- The car itself is a connected tracker (telematics). See the separate vehicles chapter.
- Don't pair with cars you don't own. Wipe your phone's data from a car before selling or returning it.

### 2.15 Carrier opt-outs and 2G protection
- **Carrier data programs.** AT&T, Verizon and T-Mobile each run marketing and analytics programs on subscriber data that are on by default and opt-out: AT&T's privacy-choices dashboard per line, Verizon's privacy preferences (CPNI and "Business & Marketing Insights," automatic with Custom Experience Plus), and T-Mobile's app under More > Advertising & Analytics. This does not stop lawful-process disclosure, only commercial use. https://www.androidauthority.com/carrier-privacy-data-settings-3603815/ ; https://www.t-mobile.com/privacy-center/education-and-resources/do-not-sell-dns [V, menus move often] Rated 2/5.
- **2G off on Android.** Android 12+ has a per-SIM "Allow 2G" toggle (Settings > Network & internet > SIMs) where the carrier allows it. https://source.android.com/docs/security/features/cellular-security/toggle-2g [V] Android 16 adds **Advanced Protection** (Settings > Security & privacy > Advanced Protection), one switch that among other things rejects 2G on supported devices, and a **Mobile network security** page that can warn when the network asks for your IMSI/IMEI or drops encryption. The warnings need modem support and are off by default; the Pixel 10 series is the first Pixel reported to support them. https://source.android.com/docs/security/features/cellular-security/mobile-network-security ; https://9to5google.com/2025/06/04/android-16-advanced-protection/ ; https://www.gigazine.net/gsc_news/en/20260121-android-16-network-notifications [V; Pixel 10 support rests on secondary reports] Like Rayhunter, the warnings detect; they don't protect.

---

## 3. Legal notes

- **Jamming is illegal. Do not do it.** Operating, selling or marketing a jammer violates 47 U.S.C. §302a(b), and willful interference violates §333. Penalties include large forfeitures, criminal penalties under §501, and seizure. There is no consumer exception. The FCC runs a tip line at 1-855-55-NOJAM. https://www.fcc.gov/general/jammer-enforcement (returned 403 on 2026-12-12, not re-fetched) ; https://www.law.cornell.edu/uscode/text/47/333 [V: "No person shall willfully or maliciously interfere with or cause interference to any radio communications" of licensed or authorized stations] Jamming also blocks 911 for everyone nearby. **A Faraday bag around your own phone is not jamming and is legal.**
- **Passive receiving/scanning:** ECPA allows intercepting radio communications that are "readily accessible to the general public" (18 U.S.C. §2511(2)(g)). Encrypted, scrambled or cellular traffic is *not* readily accessible. Intercepting cell calls or content is a crime. 47 U.S.C. §605 bars divulging or using intercepted communications. Running Rayhunter, which reads only your own device's signaling, or scanning BLE advertisements is low-risk. Decrypting other people's traffic is not. Under 18 U.S.C. §2510(16), a radio communication is *not* "readily accessible to the general public" if it is scrambled or encrypted, or if it is carried over a common carrier's system (other than tone-only paging). That second category is why cellular traffic is excluded. https://www.law.cornell.edu/uscode/text/18/2511 ; https://www.law.cornell.edu/uscode/text/18/2510 [V] ; §605: https://www.law.cornell.edu/uscode/text/47/605 (not re-fetched). Still get a lawyer review of the exact framing.
- **CalECPA (Cal. Penal Code §1546 et seq., SB 178 of 2015):** California government entities generally need a warrant (or a wiretap order, or consent from the device's possessor, or an emergency) to compel electronic communication information, *including location*, from providers, or to access device information. It has a suppression remedy and notice requirements, and it is stricter than the Fourth Amendment. It does **not** bind federal agents, and it does not stop agencies from buying data on the open market. Whether purchases are covered is contested, and I found no ruling on it. https://law.justia.com/codes/california/code-pen/part-2/title-12/chapter-3-6/section-1546-1 (returned 403 on 2026-12-12)
  - **Correction on *People v. Meza*** (Cal. Ct. App., 2d Dist., Div. 7, B318310, filed April 13, 2023, certified for publication): The court held that the Google geofence warrant **satisfied CalECPA**, but that it **violated the Fourth Amendment** because it lacked particularity and was overbroad. The convictions were still **affirmed under the good-faith exception**. So CalECPA did not by itself stop a geofence warrant. The earlier draft said only that Meza "went to the Cal. Supreme Court." https://www4.courts.ca.gov/opinions/archive/B318310.PDF [V] Unconfirmed: any California Supreme Court action (petition for review granted or denied).
  - Bill number: CalECPA is **SB 178 (Stats. 2015, ch. 651)**, per the Meza opinion, which cites "Senate Bill No. 178 (Stats. 2015, ch. 651)." https://www4.courts.ca.gov/opinions/archive/B318310.PDF [V] Unconfirmed: the authors (Leno/Anderson), because leginfo returned 403.
- **California location-data sale bans: they FAILED.**
  - **AB 1355** (Ward, 2025, the "California Location Privacy Act") would have banned selling location data and limited collection to what is necessary. It was held in committee and is listed as Failed as of February 2, 2026. https://calmatters.digitaldemocracy.org/bills/ca_202520260ab1355 ; https://www.govbuddy.com/california/bills/ab-1355/ [V]
  - **AB 1542** (Ward, 2026) would have banned selling or sharing sensitive data, including precise geolocation, health data and immigration status. It passed the Senate 31-4 and the Assembly 44-19, and was **vetoed by Newsom around September 27–28, 2026** ("a categorical ban ... is a step too far"). Location data remains legal to sell in California with CCPA opt-outs. https://www.techtimes.com/articles/328204/20260929/location-health-immigration-data-still-sale-california-after-newsom-veto.htm ; https://www.mediapost.com/publications/article/418344/newsom-vetoes-ban-on-sharing-sensitive-data.html ; https://advocacy.consumerreports.org/press_release/california-governor-vetoes-bill-banning-the-sale-of-sensitive-consumer-data/ [V]
  - SB 923 was signed in 2026. It extends CCPA deletion rights to data acquired from third parties, effective January 1, 2027. https://www.techtimes.com/articles/328204/20260929/location-health-immigration-data-still-sale-california-after-newsom-veto.htm [V, single source]
  - **What does work in California: DROP (Delete Act).** It has been live for consumers since January 1, 2026. Brokers must process requests every 45 days starting August 1, 2026, with fines of $200 per request per day. Use it. https://privacy.ca.gov/drop/ ; https://cppa.ca.gov/data_brokers [V]
  - Under CCPA/CPRA you can opt out of sale or sharing with Global Privacy Control. The AG's August 24, 2022 Sephora settlement ($1.2M) was based partly on Sephora's failure to honor GPC opt-outs. https://oag.ca.gov/news/press-releases/attorney-general-bonta-announces-settlement-sephora-part-ongoing-enforcement [V] Unconfirmed: the right to limit use of "sensitive personal information," including precise geolocation (the statute was not re-fetched on 2026-12-12).
  - Other states with stronger sensitive-data sale limits: Maryland (MODPA), plus others reported to include New Jersey, Virginia, Oregon and Connecticut. [V, secondhand via techtimes]
- **Fourth Amendment Is Not For Sale Act:** Passed the House 219-199 on April 17, 2024 (H.R. 4639) and was never passed by the Senate. In the 119th Congress it was reintroduced as Title II of H.R. 7901, the Government Surveillance Reform Act of 2026 (March 12, 2026), and folded into H.R. 7816; neither has passed, and the December 2026 702 extension did not include it. https://techpolicy.press/tracker/fourth-amendment-is-not-for-sale-act-hr4639 ; https://www.govinfo.gov/content/pkg/BILLS-119hr7901ih/xhtml/BILLS-119hr7901ih.html [V] So **federal agencies may still buy location data without a warrant.**
- **FISA §702 (updated December 25, 2026): short-term renewal passed Congress.** The House passed a short-term extension 333-88 the week of December 14, and the Senate cleared it 73-25 on December 20, 2026. It runs §702 to **June 17, 2027**, ends the loophole that let FISC certifications run a year past a lapse, and has **no warrant requirement** for US-person queries; it takes effect only after the DNI certifies certain declassification steps within 45 days. As of the reports it was headed to the President for signature. https://rollcall.com/2026/12/20/short-term-renewal-of-foreign-data-collection-powers-cleared ; https://pbs.org/newshour/politics/u-s-spy-powers-set-for-temporary-extension-as-congress-gives-final-approval [V] Unconfirmed: signature date. History below.
  - RISAA (April 2024) ran to April 2026. On April 29, 2026 the House passed a 3-year renewal 235-191 with no warrant requirement. A short extension to June 12 became P.L. 119-87.
  - On June 5 the Senate failed 47-52 to take up the House bill. **§702's statutory authority lapsed June 12, 2026**, for the first time.
  - Collection continues under FISC certifications approved in March 2026. On November 13, 2026, the Attorney General, the DNI and the CIA Director told congressional leaders that collection can continue without renewal only until **March 16, 2027**. https://reclaimthenet.org/bill/fisa-section-702-reauthorization [V]
  - December 2026 (re-confirmed 2026-12-12 against the reclaimthenet tracker, current through December 10) [V]:
    - December 3: Sen. Budd objected to unanimous consent on S. 5822 (Wyden/Lummis, introduced November 30), which would extend 702 to May 31, 2027.
    - December 8: H.R. 11245 (Foreign Intelligence Accountability Act) was released. It would renew 702 through December 31, 2029, backdated to June 11, 2026. It adds attorney approval and penalties for improper FBI searches, but no warrant requirement.
    - December 9: The Rules Committee voted 7-5 for a closed rule (H. Res. 1691) attaching it to the NDAA (H.R. 11244).
    - December 10: The House rejected the rule 197-224. All Democrats and 14 Republicans voted no, over the bill's Iran war language.
    - Status as of 2026-12-12 was lapsed and stalled; superseded by the December 20 renewal above.
  - https://reclaimthenet.org/bill/fisa-section-702-reauthorization ; https://himes.house.gov/2026/04/29/himes-statement-on-house-passage-of-fisa-702-reauthorization/ ; https://thehill.com/homenews/house/5856102-warrantless-spy-powers-fisa-702/ ; https://www.cato.org/blog/fisa-section-702-lapse-assured-thankfully ; https://crossgov.com/fisa-section-702-lapsed-in-june-but-collection-runs-to-march-2027-under-court-approved-certifications/ [V, but the post-June detail rests mostly on trackers and secondary outlets. Re-check before publishing, because this changes weekly.]
  - Relevance: 702 targets non-US persons abroad, but Americans' communications with them are collected and can be queried. Phone-layer countermeasures barely affect it. End-to-end encryption (Signal) protects content held by providers.

---

## 4. Ratings table

| # | Countermeasure | Effectiveness vs mass surveillance | Cost | Legal (US/CA) | One-line honest note |
|---|---|---|---|---|---|
| 1 | Leave phone at home | **5/5** (phone vector) | $0 | Legal | Only true separation. Wearables, car and others' phones still leak, and a sudden "dark" phone is itself a signal. |
| 2 | Tested Faraday bag (e.g. Mission Darkness), closed properly | **5/5** if tested / **1/5** if cheap and untested | $25–80 | Legal (not jamming) | Test by calling the phone. Mylar and cheap Amazon bags have failed tests. The last tower before sealing is still logged. |
| 3 | GrapheneOS on Pixel | **4/5** (device and app leakage) | $300–550 (Pixel 8a or newer; flagships cost more) | Legal | Best phone OS for privacy. Zero effect on carrier CSLI or SS7. LTE-only is opt-in, so turn it on. |
| 4 | Few apps, location "never or while using," no ad-supported apps | **4/5** vs brokers | $0 | Legal | The real defense against Fog, Locate X and Webloc. Not generating the data beats every law. |
| 5 | Delete or disable ad ID; turn off tracking requests | **3/5** | $0 | Legal | Removes the join key brokers use, but IP and fingerprinting still leak. |
| 6 | Turn off Wi-Fi/BT "scanning" and use DNS ad/tracker blocking | **3/5** | $0–20/yr | Legal | Cuts RTB and SDK exposure and background radio beacons. |
| 7 | iOS Lockdown Mode | **2/5** dragnet / **4/5** spyware | $0 | Legal | The only iPhone 2G-off switch. Aimed at exploits, not location. |
| 8 | LTE-only / 2G off (GrapheneOS, Android 12+ toggle, Android 16 Advanced Protection, Lockdown) | **2/5** | $0 | Legal | Blunts 2G-downgrade IMSI catchers. Does nothing vs the carrier or modern CSS on LTE. |
| 9 | Airplane mode | **3/5** | $0 | Legal | Stops cellular, but Wi-Fi and BT can stay on, Find My/Find Hub may still beacon, and you must trust the firmware. |
| 10 | Wi-Fi hygiene (off when away, forget networks, no hidden SSIDs, randomized MAC) | **3/5** | $0 | Legal | Probe fingerprinting survives MAC randomization in research. |
| 11 | BLE hygiene (BT off, no watch or earbuds, no car pairing) | **3/5** | $0 | Legal | Your own gadgets are trackable beacons. |
| 12 | Cape (privacy MVNO) | **3/5** | $99/mo ($70 locked in for 2026 sign-ups) | Legal | Minimizes subpoenable data and rotates IMSI. Towers still locate the IMEI. It is not anonymity. |
| 13 | Silent.link data-only eSIM | **2/5** location / **4/5** identity separation | ~$10–30+/GB | Legal | No KYC, roams on US towers. Still located by the network. Pay privately or it's pointless. |
| 14 | JMP.chat VoIP number | **3/5** (compartmentalizing your number) / **0/5** location | ~$5/mo | Legal | Stops handing out your real number. Not E2E. Many services reject VoIP. |
| 15 | Signal (usernames, "find me by number: nobody") | **4/5** content and metadata / **0/5** location | $0 | Legal | Proven minimal subpoena returns. A number is still needed to register. Rotate usernames. |
| 16 | "Burner" phone | **2/5** typical / **4/5** with strict discipline | $30–100 + prepaid | Legal (prepaid, cash). **Changing an IMEI is a federal crime** (18 USC 1029(a)(9)). | Usually linked by co-location, IMEI, contacts and purchase cameras. |
| 17 | Rayhunter (IMSI-catcher detection) | **1/5** protection / **3/5** awareness | ~$20–40 hotspot | Legal in the US (reads own signaling). EFF says get legal advice abroad. | Detects, doesn't protect. Can't prove absence. |
| 18 | Tracker scanning (Android alerts, AirGuard, iOS) | **3/5** vs stalker tags / **0/5** vs government | $0 | Legal | Cross-platform DULT standard is still in progress. |
| 19 | California DROP deletion request | **2/5** (cuts broker stock, not fresh collection) | $0 | Legal (CA residents) | Do it once and re-check. Brokers must honor it every 45 days. Federal and LE buyers persist. |
| 20 | Carrier data-program opt-outs (CPNI, marketing insights) | **2/5** | $0 | Legal | Stops commercial use of usage data. Lawful-process disclosure is unaffected. |
| 21 | Jammer | **N/A** | n/a | **ILLEGAL** (47 USC 302a, 333, 501) | Don't. It is a federal crime, blocks 911, and the FCC hunts them. |

---

## 5. Verification log (2026-12-12)

This pass had **no web-search budget left**. Verification used direct fetches of primary or known URLs only, so items that needed discovery searches stay open.

**Confirmed (tag replaced with a fetched URL):**
- Carpenter's holding and its narrowness carve-outs (opinion PDF).
- Rayhunter repo (EFF, GPL-3.0).
- Hidden-SSID privacy risk (Apple support 102766).
- AirGuard repo (AirTags and Find My only).
- Pixel 8-series Find Hub powered-off finding.
- Android ad-ID deletion.
- GrapheneOS features, with the nuances added above.
- Lockdown Mode turns off 2G/3G.
- Signal usernames post (Feb 20, 2024).
- 47 USC 333 text and 18 USC 2510(16)/2511.
- CalECPA = SB 178, Stats. 2015 ch. 651.
- GPC enforcement (Sephora, 2022).
- RTB scale (ICCL 2022) and Patternz (404 Media, Jan 24, 2024).
- FISA 702 status through December 10, 2026, and the March 16, 2027 certification horizon.

**Corrected:**
- **Kochava** settled. The stipulated order was filed June 26, 2026; the draft said "status unknown."
- **People v. Meza.** The geofence warrant *satisfied CalECPA* but violated the Fourth Amendment, and the convictions were affirmed on good faith. This weakens any implication that CalECPA blocks geofence warrants.
- **IMEI changing** is a federal crime under 18 USC 1029(a)(9), with no fraud intent needed on its face. The draft said "some jurisdictions." Rating-table row 16 legal cell updated; the rating itself is unchanged.
- **GrapheneOS.** LTE-only is not default, and USB is "charging-only when locked," not fully off.

**Removed:** the claim that Locate X uses bidstream data (unsourced).

**Still open (marked "unconfirmed:"):**
- The Reeves tower-dump opinion itself.
- Chatrie remand outcome after December 9.
- FISA events after December 10.
- Any Cal. Supreme Court action in Meza.
- X-Mode final-order date.
- AT&T Hemisphere/DAS (Wyden URLs returned 404).
- Whether AirGuard detects Tile and Samsung tags.
- iPhone powered-off Find My.
- US SIM-registration absence (no citation).
- Berla paired-phone data specifics.
- iOS menu paths.
- Matt Blaze Faraday figure.
- Tracker Detect comparison.
- CCPA sensitive-PI limit right.
- §605 and the FCC jammer page (403).

**Rating consistency:**
- Within this file, ratings match their section text.
- Cross-file mismatches with home-online.md, to reconcile in final copy:
  - DROP is 2/5 here vs 4/5 there.
  - Signal is 4/5 here vs 5/5 (provider-side) there.
  - The scales differ (dragnet vs per-threat), so these were flagged, not changed.

**Still worth doing:** an independent, methodology-published Faraday bag test (SDR plus a call/SMS/BT/Wi-Fi/GPS checklist).
