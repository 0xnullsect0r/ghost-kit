# Ghost Kit research notes: Home & Online layer

Researched 2026-12-12, refreshed 2026-12-25. These are US notes with California legal detail. This is not legal advice.

**Method and confidence.** Claims tagged **[V]** were checked this session against the cited URL, using a search-result summary or a page fetch. A fact-check pass on 2026-12-12 replaced the old **[U]** (unverified) tags. Each claim is now either [V] with a fetched URL, corrected, labeled "unconfirmed:" (do not publish as fact), or labeled "(editorial)" (our judgment, not a factual claim). See the Verification log in §6.

---

## 0. Bottom line (read this first)

- **The home is leaky in ways you don't control.** That includes the neighbors' cameras, the HOA's license-plate readers (LPRs), the ISP, the utility, the USPS and the county recorder. You can harden what you own. For the rest, mostly the law and polite requests are your only tools.
- **The biggest wins are cheap:**
  1. Keep the TV and speakers off the internet, or don't own "smart" ones.
  2. Use a content blocker and a privacy browser.
  3. Turn on E2EE everywhere: Signal, and Apple ADP for backups.
  4. Stop handing out your real phone number and email.
  5. Use local-only cameras.
  6. In California, use DROP and GPC.
- **A VPN is not anonymity.** It moves trust from your ISP to the VPN company. Tor is the only consumer tool here that targets network-level anonymity. It still loses to a global or guard-level adversary and to user error.
- **The legal system is your main shield against police getting your data.** That means warrants under CalECPA and *Chatrie* (2026). Technology mostly protects you against companies.

---

## 1. Home threats

### 1.1 Neighbors' Ring/Nest cameras and police access
- **Jan 2024:** Ring sunset the Neighbors app "Request for Assistance" (RFA) tool, which let police ask users for video without a warrant. [V] https://techcrunch.com/2024/01/24/amazon-reverses-course-revokes-police-access-to-ring-footage-via-neighbors-app , https://www.npr.org/2024/01/25/1226942087/ring-will-no-longer-allow-police-to-request-doorbell-camera-footage
  - Ring kept its "emergency" disclosure path, which needs no warrant and no consent. EFF flagged this. [V] same sources plus EFF commentary.
- **2025: police requests came back as "Community Requests".**
  - Ring announced an Axon partnership (April 2025) and launched Community Requests on 2025-09-04.
  - Footage users submit goes to **Axon Evidence**. [V] https://ring.com/blog/about-ring/ring-launches-community-requests-a-new-way-to-help-your-community , https://ring.com/blog/about-ring/ring-announces-plans-to-work-with-axon-to-bring-community-request-service-to-the-neighbors-app
  - Consumer Reports and Tom's Guide describe it as RFA under a new name. [V] https://www.tomsguide.com/home/home-security/ring-backtracks-lets-cops-once-again-request-video-from-your-doorbell-and-security-cameras
  - Ring's own example: Providence PD got **168 videos from 7 neighbors within hours** (Dec 2025). [V, Ring claim]
- **Ring–Flock:**
  - Announced Oct 2025. **Cancelled 2026-02-12** before launch. Ring says no customer video ever went to Flock. [V] https://ring.com/blog/about-ring/ring-and-flock-cancel-partnership
  - The cancellation followed the Super Bowl ad backlash. [V] https://qz.com/ring-super-bowl-ad-backlash-flock-amazon
  - **Community Requests via Axon continue.** [V]
- **Search Party (AI lost-dog scanning across neighbors' cameras):**
  - Launched Nov 2025.
  - **On by default** for outdoor cameras on a subscription; users must opt out. [V] https://geekwire.com/2026/what-rings-search-party-actually-does-and-why-its-super-bowl-ad-gave-people-the-creeps/ , https://techcrunch.com/2025/09/30/ring-cameras-can-now-recognize-faces-and-help-to-find-lost-pets/
- **Familiar Faces (face recognition):**
  - Rolled out Dec 2025. It is opt-in and holds a catalog of up to 50 faces. Amazon says unnamed faces are deleted after 30 days.
  - It is not offered in Illinois, Texas or Portland, OR, because of biometric laws. **It is available in California.** [V] https://www.techrepublic.com/article/news-ring-familiar-faces-ai-privacy/
  - Passers-by and visitors are scanned without consent.
- **Ring E2EE exists but is opt-in.**
  - Turning it on disables cloud AI features, shared users and web viewing. Many battery models aren't supported. [V] https://support.ring.com/hc/en-us/articles/360054941511 , https://www.mozillafoundation.org/en/nothing-personal/ring-doorbell-pro-privacy-review/
  - With E2EE on, Ring cannot hand video to police. Encourage neighbors who keep Ring to enable it.
- **Honest take:** you cannot stop a neighbor's camera from seeing the street or your door. Your options are:
  - Politely ask them to angle it away, disable audio, enable E2EE and opt out of Search Party and Community Requests.
  - Pursue legal remedies in egregious cases (§4 below).

### 1.2 Flock and other HOA/residential LPRs
- HOAs buy Flock readers for neighborhood entrances. Per Flock, **the HOA owns the data and can share it with police.**
- A "safe list" removes residents' plates from the community camera only. Once you leave, you are still logged on every other Flock camera in the network. [V] https://clickorlando.com/news/local/2026/09/08/some-central-florida-hoas-using-flock-license-plate-cameras-raising-privacy-concerns , https://theintercept.com/2023/03/22/hoa-surveillance-license-plate-police-flock/ , https://www.flocksafety.com/articles/neighborhood-security-solution-flock-safety
- **California:**
  - Civil Code §1798.90.51 requires every ALPR operator to implement a usage and privacy policy, make it available to the public in writing, and post it on its website if it has one. "ALPR operator" means "a person that operates an ALPR system," and "person" includes natural persons, corporations and associations, so private operators such as HOAs are covered. [V] https://codes.findlaw.com/ca/civil-code/civ-sect-1798-90-51/ , https://codes.findlaw.com/ca/civil-code/civ-sect-1798-90-5/
  - Unconfirmed: *Bartholomew v. Parking Concepts* (Cal. Ct. App., Feb 2026) reportedly held that failing to post that policy is actionable without proof of misuse. This is reported only in https://www.inman.com/2026/09/18/flock-cameras-real-estate-disclosure/ ; the primary opinion was not found. Do not cite the holding until it is.
- **Lever:** HOA board meetings and votes under Davis-Stirling. Adams Stirling has an LPR page: https://www.davis-stirling.com/HOME/L/License-Plate-Readers [V, page exists]

### 1.3 Smart TV ACR (automatic content recognition)
- **IMC 2024 study** (UC Davis, UCL, UC3M):
  - Samsung and LG TVs capture screen or audio snapshots as often as every **10 ms**.
  - **ACR runs even when the TV is used as a "dumb" HDMI display.** In the US that covers HDMI input and linear TV.
  - **Opting out did stop ACR traffic.** [V] https://arxiv.org/abs/2409.06203 , https://www.ucdavis.edu/news/your-smart-tv-watching-what-you-watch
- **Texas AG lawsuits (Dec 2025)** against Sony, Samsung, LG, Hisense and TCL. Vizio was *not* a defendant. Vizio had already paid the FTC and New Jersey **$2.2M in 2017**.
  - The Hisense complaint says opt-outs span 4+ menus and "over 200 clicks."
  - Texas obtained TROs against Hisense and Samsung. [V] https://therecord.media/texas-sues-5-smart-tv-makers-over-acr-tech , https://www.privacyguides.org/news/2025/12/24/texas-sues-smart-tv-makers-for-spying-on-peoples-watch-habits.md
  - **2026 settlements:** Samsung agreed in February 2026 to stop collecting ACR data from Texans without informed consent, and LG settled in May 2026. The Sony, Hisense and TCL cases were still pending as of May 2026. [V-secondary, news and law-firm reports via search] Settlements cover consent screens, not the technology, so offline is still the fix.
- **Countermeasure ranking:**
  1. **Never connect the TV to the network** (forget the Wi-Fi, no Ethernet). Use an external streamer instead.
  2. Opt out of ACR in every menu.
  3. Use DNS blocking. This is the weakest option because TVs use hard-coded DNS and DoH (§3.1).

### 1.4 Smart speakers
- On **2025-03-28** Amazon removed "Do Not Send Voice Recordings." All Echo voice requests now go to the cloud for Alexa+.
  - The best remaining option is "Don't save recordings," which breaks Voice ID. [V] https://techcrunch.com/2025/03/15/amazons-echo-will-send-all-voice-recordings-to-the-cloud-starting-march-28
- **Honest take:** there is no privacy-preserving way to use a cloud voice assistant. The physical mic-mute button is the only control you can rely on. A local alternative is Home Assistant Assist, which "can run fully on your own hardware," with speech-to-text and text-to-speech both local. [V] https://www.home-assistant.io/voice_control/ (The page names Piper but not Whisper.)

### 1.5 ISP data (DNS, netflow, CPNI)
- **FTC 6(b) report (Oct 2021):** major ISPs collect browsing data, app usage and real-time location. Some combine it for ad targeting, and opt-outs are confusing. [V] https://web.archive.org/web/20261223202348/https://www.ftc.gov/system/files/documents/reports/look-what-isps-know-about-you-examining-privacy-practices-six-major-internet-service-providers/p195402_isp_6b_staff_report.pdf (archived)
- **FCC, April 2024:** **$196M** in fines for selling real-time location through aggregators, under §222 (CPNI). The carriers appealed. [V] https://therecord.media/fcc-fines-carriers-selling-customer-data
  - **Update:** The carriers' Seventh Amendment (jury-trial) challenge reached the Supreme Court as *Verizon Communications v. FCC*, consolidated with *FCC v. AT&T* (No. 25-406). Cert was granted January 9, 2026, the case was argued April 21, 2026, and it was **decided June 4, 2026, 8-1 (Roberts, C.J.; Thomas dissenting)**. The Court held that FCC forfeiture orders under 47 U.S.C. §503(b)(4) do not violate the Seventh Amendment, because they do not definitively resolve liability. Verizon's loss was affirmed, and AT&T's win below was reversed and remanded. [V] https://www.scotusblog.com/cases/case-files/verizon-communications-inc-v-federal-communications-commission/ The forfeitures at issue are the 2024 location-data fines (about $57M AT&T, $47M Verizon). [V-secondary, case summaries via search]
- **Federal broadband privacy rules:** Congress repealed the FCC's 2016 rules in 2017 via the CRA. (Unconfirmed this pass: no source was fetched. Cite S.J.Res. 34 / Pub. L. 115-22 from congress.gov before publishing.)
  - ISPs remain the cleanest single viewpoint on your household: every DNS query, plus SNI and IP flows even under HTTPS.
- **Comcast "WiFi Motion" (Xfinity, 2026):**
  - It is opt-in. Comcast's terms say motion data may be disclosed to law enforcement "without further notice." [V] https://www.xfinity.com/support/articles/wifi-motion , https://www.tomshardware.com/networking/routers/new-xfinity-router-motion-detecting-feature-stokes-privacy-fears-feature-powered-by-wi-fi-signals
  - **Use your own router behind the ISP modem, in bridge mode.**

### 1.6 Smart meters and utility data
- ***Naperville Smart Meter Awareness v. City of Naperville***, 900 F.3d 521 (7th Cir. 2018):
  - 15-minute interval data **is a Fourth Amendment search.** The third-party doctrine doesn't apply because residents have no real choice.
  - But the city's collection was held **reasonable**, because it was for non-prosecutorial purposes. [V] https://law.justia.com/cases/federal/appellate-courts/ca7/16-3766/16-3766-2018-08-16.html , https://www.eff.org/deeplinks/2018/08/win-landmark-seventh-circuit-decision-says-fourth-amendment-applies-smart-meter
- **California:**
  - Pub. Util. Code §8380 bars a utility from sharing a customer's consumption data with third parties without consent (subject to exceptions), and from selling it. [V] https://codes.findlaw.com/ca/public-utilities-code/puc-sect-8380/
  - **Correction:** §8380 requires a "court-ordered subpoena or judicial warrant" **only for immigration authorities** (subd. (e)). Otherwise it permits disclosure "as required or permitted under state or federal law or by an order of the commission" (subd. (f)(3)). The earlier draft said the CPUC rules require a warrant or subpoena for all law-enforcement access. Unconfirmed: what CPUC D.11-07-056 itself requires, because the decision was not fetched.
  - Unconfirmed: that the big IOUs (PG&E, SCE, SDG&E) offer smart-meter opt-outs for a fee, and the fee amounts.
- **Effectiveness:** low. You need power, and analog opt-out meters are still read monthly.

### 1.7 Package delivery and USPS
- **Informed Delivery** images the **front of letter-sized mail** processed on automated equipment. That means every eligible letter, whether or not you enroll. Enrolling only gets the images emailed to you. [V] https://faq.usps.com/articles/FAQ/Informed-Delivery-The-Basics
  - Informed Delivery has its own Privacy Act system of records (USPS 820.300). [V] https://www.govinfo.gov/bulkdata/PAI/2019/PAI-2019-USPS.xml
- **Mail covers:**
  - Law enforcement can get outside-of-envelope data with no court approval.
  - About 60,000 requests were made over a decade, with ~97% granted. Inspectors recorded 312,000+ items in 2015–2023. [V] https://www.adn.com/nation-world/2024/06/24/law-enforcement-is-spying-on-thousands-of-americans-mail-records-show/ , https://www.eff.org/deeplinks/2025/05/no-postal-service-data-sharing-deport-immigrants
- **Separately, MICT (Mail Isolation Control and Tracking)** photographs mail too. [V-secondary] https://wsws.org/en/articles/2021/04/26/surv-a26.pdf
- **Honest take:** you can't opt out of imaging. Countermeasures:
  - A PO box or CMRA. This exposes a different address, not less.
  - Minimal return addresses.
  - Moving sensitive correspondence to E2EE channels.
- **Signing up** for Informed Delivery mainly adds an account with your email and identity verification. It also creates an alert if someone else signs up as you. That is mildly protective against fraud.

### 1.8 Property records (CA)
- Assessor and recorder records are public.
- **Gov. Code §7928.205** (AB 1785, effective 2025-01-01):
  - Bars *agencies* from publicly posting an **elected or appointed official's** home address or phone, or their name combined with the APN, online without consent.
  - §7928.215 lets officials demand that private sites remove the address.
  - AB 343 widens the "official" definition from 2026-01-01. [V] https://law.justia.com/codes/california/code-gov/title-1/division-10/part-5/chapter-14/article-3/section-7928-205 , https://www.bwslaw.com/insights/public-law-update-ab-1785-revises-the-california-public-records-act-to-further-protect-officials-personal-information/?pdf=11831
  - **Ordinary residents get no redaction right.**
- **Safe at Home** (Secretary of State; for DV, stalking, reproductive-health and other qualifying participants):
  - Lets you substitute the program address on deeds and change-of-ownership forms (Gov. Code §6209.5).
  - **The property's legal description is still public at the assessor**, and the program **cannot delete existing records**. [V] https://www.sos.ca.gov/registries/safe-home/frequently-asked-questions
- **Legal workaround:** hold title in a trust or LLC whose name doesn't reveal you.
  - Effectiveness is moderate. Trust names often contain your name, and LLC filings may list you.
  - Unconfirmed: CA LLCs owning residential property may face disclosure rules, and the federal CTA/BOI rules changed in 2025. Nothing was fetched on either point. Consult an attorney.

### 1.9 Voter registration (CA)
- California voter files are available to campaigns, researchers, journalists and political committees, with use restrictions.
  - Commercial use or harassment is prohibited.
  - DL/ID/SSN are confidential. [V] https://law.justia.com/codes/california/code-elec/division-2/chapter-2/article-5/section-2194 , https://www.sos.ca.gov/administration/regulations/current-regulations/elections/access-voter-registration-information
- **Confidential voter status:**
  - Elections Code §2166.5 covers Safe at Home participants.
  - §2166 covers people facing life-threatening circumstances, via court or protective order. [V] https://www.sos.ca.gov/registries/safe-home/laws/confidential-voter-registration-law
  - Some counties warn that re-registering online can lose confidential status. [V] https://vote.santaclaracounty.gov/register-vote/i-have-special-circumstance/i-need-my-voter-registration-made-confidential
- **Honest take:** voter data is widely reported to leak into commercial data-broker files anyway (unconfirmed: no source fetched). Not registering is a civic cost, and we do not recommend it.

### 1.10 Home Wi-Fi geolocation (BSSID databases)
- Apple's Wi-Fi Positioning System (WPS) let an unprivileged attacker geolocate **>2 billion BSSIDs** worldwide and track moving APs. Examples include travel routers and Starlink, plus troop movements in Ukraine/Gaza (Rye & Levin, UMD, IEEE S&P 2024). [V] https://www.arxiv.org/pdf/2405.14975 , https://krebsonsecurity.com/2024/05/why-your-wi-fi-router-doubles-as-an-apple-airtag/
- **Opt-out:** append `_nomap` to the SSID.
  - Google has honored it since 2011, and Apple since March 2024.
  - It **does not work for hidden SSIDs.** [V] https://support.apple.com/en-us/102515 , https://support.google.com/maps/answer/1725632
- **Caveats:**
  - Unconfirmed: it doesn't remove an AP that is already indexed until the database refreshes.
  - Unconfirmed: other WPS operators may ignore it, e.g. Wigle.net and Skyhook.
  - The suffix itself advertises privacy-conscious behavior. [V]
- **Better:**
  - Use routers with **BSSID randomization**, which the UMD authors recommend. [V]
  - Use travel routers (GL.iNet) with randomized MACs. (Unconfirmed: the GL.iNet MAC-clone/random option; product docs not fetched.)

### 1.11 Visitors' phones and other devices
- **Guests' phones:**
  - Every guest's phone reports location to Google/Apple and to ad-SDK data brokers.
  - Brokers like Fog Reveal let police browse location data **without a warrant** and infer "bed-down" (home) locations. [V] https://www.eff.org/deeplinks/2022/08/fog-revealed-guided-tour-how-cops-can-browse-your-location-data
- **Why your home address leaks without your own phone:** your home address is inferable from guests' devices and your household's devices.
- **Mitigations:**
  - A guest Wi-Fi network isolated from your LAN.
  - Phone-free rooms or Faraday pouches for sensitive meetings. These are social, not technical, controls.
- **Wi-Fi motion sensing:**
  - **IEEE 802.11bf-2025** (WLAN sensing) was published 2025-09-26. It standardizes CSI-based sensing of presence, motion and gestures by ordinary Wi-Fi. [V] https://standards.ieee.org/ieee/12207/10365/ (record) ; overview https://arxiv.org/pdf/2207.04859
  - Comcast already ships a version. Privacy is listed as an open research problem. [V] https://arxiv.org/pdf/2511.11381
  - **Countermeasure:** own your AP and firmware, and disable sensing features. You cannot stop a neighbor's AP from sensing through walls. Effectiveness against that is low. (editorial)

---

## 2. Online threats

### 2.1 Browser fingerprinting and adtech
- **Google ads fingerprinting policy:** Google's ad policy allowed device fingerprinting from **2025-02-16**. The UK ICO called this "irresponsible." [V] https://ico.org.uk/about-the-ico/media-centre/news-and-blogs/2024/12/our-response-to-google-s-policy-change-on-fingerprinting
  - Fingerprinting survives cookie clearing and incognito mode.
- **Defenses, strongest first:**
  1. **Tor Browser.**
  2. **Mullvad Browser** (the Tor Browser anti-fingerprinting set without Tor; it makes users look alike).
  3. **Brave** (randomizes fingerprints).
  4. **Hardened Firefox** with `privacy.resistFingerprinting`.
  - The ranking is editorial and was not tested. Test at EFF Cover Your Tracks: https://coveryourtracks.eff.org (not fetched).
- **Honest take:** most "anti-fingerprint" extensions make you *more* unique. (Unconfirmed: widely stated by Tor Project and EFF, but no source was fetched. Cite before publishing.)

### 2.2 IP address logging
- Every site, email image and app logs your IP. It resolves to your ISP subscriber record via subpoena.
- A VPN or Tor breaks that link, but only toward the destination (§3.5–3.6).

### 2.3 Account correlation via phone numbers
- Phone numbers are the universal join key across apps, brokers and carriers.
- Carriers sold real-time location tied to them (FCC fines above). [V]
- **Countermeasure:** a separate number for sign-ups, or no number. See §3.15.

### 2.4 Email tracking pixels
- Pixels leak open time and IP.
- **Apple Mail Privacy Protection** proxies remote content through two relays and preloads it, which defeats open tracking and hides your IP. [V] https://www.apple.com/legal/privacy/data/en/mail-privacy-protection/
- Elsewhere, disable remote images. (Unconfirmed: Proton and Tuta remote-content defaults.)

### 2.5 Google/Meta data and law-enforcement requests
- **Volume:** Google received **>82,000 US requests in H1 2024** alone. [V-secondary, Statista via search] https://transparencyreport.google.com/user-data
- **Geofence warrants:**
  - Google moved Timeline / Location History on-device (announced Dec 2023, completed 2024). Google now states it **can no longer answer geofence warrants based on Location History.** [V] https://www.supremecourt.gov/DocketPDF/25/25-112/399674/20260302134430681_25-112%20Google%20Chatrie%20Amicus.final.pdf
  - ***Chatrie v. United States*** (U.S. 2026-06-29, 6–3, Kagan J.): obtaining location history via a geofence is a **Fourth Amendment search**. Remanded on reasonableness. [V] https://www.supremecourt.gov/opinions/25pdf/25-112_0am4.pdf , https://www.scotusblog.com/2026/06/court-rules-that-law-enforcements-use-of-geofence-warrant-was-a-search/
  - The 5th Circuit (*Smith*, 2024) called geofence warrants categorically unconstitutional general warrants. [V via search summary]
- **Keyword ("reverse search") warrants:**
  - ***People v. Seymour*** (Colo. 2023): there is a reasonable expectation of privacy in search history. The warrant was upheld on good faith without deciding whether it was constitutional. [V] https://law.justia.com/cases/colorado/supreme-court/2023/23sa12.html , https://www.eff.org/deeplinks/2023/10/colorado-supreme-court-upholds-keyword-search-warrant
  - **Search engines can still be asked "who searched X."** Use a search engine that doesn't tie queries to an account, such as DuckDuckGo, Startpage, Brave Search or Kagi, ideally over Tor or VPN. (editorial; engines' retention policies not verified)

### 2.6 Cloud backups
- **Apple ADP** end-to-end encrypts iCloud Backup, Photos, Notes and more.
- **iCloud Mail, Contacts and Calendars are NOT E2EE**, because of interoperability. iWork collaboration, Shared Albums and "anyone with link" shares are excluded too. [V] https://support.apple.com/en-us/102651 , https://support.apple.com/en-us/108756
- **UK:** Apple pulled ADP for UK users in Feb 2025 after a secret IPA Technical Capability Notice. The UK reportedly dropped the US-user demand in Aug 2025. [V] https://www.macrumors.com/2025/02/21/apple-pulls-encrypted-icloud-security-feature-uk/ , https://9to5mac.com/2025/08/18/apple-wont-have-to-build-a-backdoor-for-uk-access-to-american-data/
  - **Still not restored.** Apple's support page (published September 22, 2025) says ADP can no longer be offered to new UK users, that existing UK users must turn it off themselves, and that Apple is "hopeful" it can return. [V] https://support.apple.com/en-us/122234
  - As of December 2026 it is still unavailable to new UK users. The UK reportedly renewed its access demand in 2026, and the Investigatory Powers Tribunal case is expected to be heard in the first half of 2027. [V-secondary, news reports via search]
  - **Lesson:** E2EE availability is a policy decision that governments can pressure.
- **Without ADP**, iCloud Backup includes "a copy of the Messages in iCloud encryption key," so police with a warrant to Apple can read messages. [V] https://support.apple.com/en-us/102651
- **Google Android backups (corrected):** Google says only that "**some** of your data is end to end encrypted" with the screen-lock PIN, pattern or password, without listing which data. Google Photos content and carrier MMS media are explicitly *not* screen-lock encrypted. The page does not say whether Drive is. [V] https://support.google.com/android/answer/2819582

### 2.7 AI chatbot logs
- **First publicly known federal search warrant for ChatGPT user data:** DHS/HSI in Maine, Oct 2025. [V] https://cyberlaw.stanford.edu/blog/2025/10/eight-or-so-questions-to-ask-about-the-chatgpt-warrant
- **OpenAI policy:** OpenAI publishes a law-enforcement policy and transparency report, and discloses content only with a warrant or equivalent. [V] https://cdn.openai.com/pdf/openai-law-enforcement-policy-v.2025-12.pdf , https://cdn.openai.com/trust-and-transparency/report-2025h2-government-requests-for-user-data.pdf
- **NYT v. OpenAI preservation order:**
  - Issued 2025-05-13, it forced retention of logs, including chats users had "deleted."
  - It was lifted going forward on 2025-10-09, but already-preserved logs remain. [V] https://www.malwarebytes.com/blog/news/2025/06/openai-forced-to-preserve-chatgpt-chats , https://www.yahoo.com/news/articles/judge-lifts-order-requiring-openai-151518813.html
- **Honest take:** treat every cloud chatbot conversation as a stored document that can be subpoenaed. Use local models (Ollama, llama.cpp) for sensitive queries. (editorial)

---

## 3. Countermeasures (detail)

### 3.1 Pi-hole / NextDNS / AdGuard Home
- These block tracker domains network-wide.
- **Big limitation:** smart TVs, cameras and consoles often hard-code Google DNS. 68% of smart TVs in one study did. They also use DoH on 443, so they **bypass** the blocker silently. [V] https://arxiv.org/pdf/2001.08288 , https://discourse.pi-hole.net/t/doh-dot-bypass-pi-hole/80956
- **Fixes:**
  - A firewall rule to redirect or block outbound port 53 and 853.
  - Block lists for known DoH endpoints.
- **NextDNS** is a cloud resolver, so it moves DNS trust to NextDNS instead of the ISP. (editorial; follows from how a cloud resolver works)
- **Effectiveness:**
  - Good against adtech on browsers and phones.
  - **Not** a privacy tool against your ISP. The ISP still sees IPs, and SNI unless the site and browser use ECH. (Unconfirmed: no ECH source fetched.)

### 3.2 Router hardening (OpenWrt / pfSense / OPNsense)
- Gets ISP firmware off your LAN, which avoids WiFi Motion and (unconfirmed) ISP remote management via TR-069.
- Enables:
  - DNS redirection.
  - VLANs.
  - Per-device firewalling.
  - WireGuard VPN on the router.
  - Disabled UPnP. (Project sites not fetched; standard features.) https://openwrt.org , https://www.pfsense.org , https://opnsense.org

### 3.3 VLANs / IoT isolation
- Put IoT gear on its own SSID or VLAN with no LAN access.
- Where possible, give it **no WAN access** either. Cameras going to Frigate, for example, don't need the internet.
- This is the single most effective control against chatty devices. (editorial)

### 3.4 Disconnect the smart TV
- See §1.3. Never giving it network credentials kills ACR uploads.
- Some TVs nag or limit features without a connection. Unconfirmed and speculative: some may join open Wi-Fi or ship with cellular.

### 3.5 VPN
- **What a VPN does:**
  - Hides your IP from sites.
  - Hides destinations from your ISP and the local network. [V] https://ssd.eff.org/module/choosing-vpn-thats-right-you
- **What it doesn't do:**
  - It gives no anonymity.
  - It doesn't stop cookies, pixels, fingerprinting or logged-in accounts.
  - The VPN provider sees everything the ISP used to.
  - Many providers log. [V same]
- **Mullvad:**
  - Sign-up is a random account number with no email.
  - It costs €5/month flat.
  - It accepts **cash by post**, Monero, Bitcoin and BCH (10% crypto discount). [V] https://mullvad.net/en/pricing
  - On April 18, 2023, Swedish police (NOA) came with a search warrant and left "without taking anything and without any customer information." [V] https://mullvad.net/en/blog/2023/4/20/mullvad-vpn-was-subject-to-a-search-warrant-customer-data-not-compromised

### 3.6 Tor Browser and Tails
- Tor gives the strongest consumer network anonymity and fingerprint uniformity. Tails is an amnesic OS that routes everything through Tor and leaves no trace on disk. (Project sites not fetched this pass.) https://tails.net , https://www.torproject.org
- **Known failure modes:**
  - **Timing or guard attacks** by well-resourced police: Germany 2019–2021 deanonymized a user of the long-retired Ricochet app. Tor says the current software includes defenses (vanguards). [V] https://www.theregister.com/2024/09/19/tor_police_germany/ , https://www.securityweek.com/tor-responds-to-reports-of-german-police-deanonymizing-users/
  - User error: logging in to real accounts, or opening downloaded documents.
  - Exit-node traffic is visible if it is unencrypted.
  - Many sites block Tor.
- **Rating:** 4/5 against companies and passive surveillance; 3/5 against a targeted state adversary.

### 3.7 Mullvad Browser / Brave / Firefox hardening / uBlock Origin
- **Mullvad Browser** is Tor Browser without the Tor network. Use it with a VPN. (Unconfirmed this pass: page not fetched.) https://mullvad.net/en/browser
- **uBlock Origin:**
  - It is the core content blocker.
  - **Full uBO no longer runs on Chrome** after Manifest V2 removal (2024–2025). Only uBO Lite remains there. **Use Firefox or Brave.** [V] uBO's wiki: "There is no Manifest v3 version of uBO." uBO Lite is a pared-down MV3 version with many features dropped, and development continues for MV2 browsers such as Firefox. https://github.com/gorhill/uBlock/wiki/About-Google-Chrome's-%22This-extension-may-soon-no-longer-be-supported%22 (Brave's MV2 support was not verified.)
- **Firefox:**
  - Enable strict Enhanced Tracking Protection.
  - Consider arkenfox user.js. (editorial)

### 3.8 Global Privacy Control (GPC)
- **Legal status in CA:** GPC is a **legally binding** CCPA opt-out of sale/sharing in California.
- **Enforcement:**
  - Honda: $632,500 (CPPA, Mar 2025).
  - Todd Snyder: $345,178 (CPPA, May 2025).
  - Healthline: $1.55M (AG, 2025). [V] https://www.coblentzlaw.com/news/cppa-enforcement-actions-key-lessons-from-honda-todd-snyder-and-healthline/
  - Earlier, Sephora paid $1.2M to the AG (August 24, 2022), partly for failing to honor GPC. [V] https://oag.ca.gov/news/press-releases/attorney-general-bonta-announces-settlement-sephora-part-ongoing-enforcement
- **AB 566 "Opt Me Out Act"** (signed 2025-10-08) **requires all browsers, including Chrome, Safari and Edge, to offer an opt-out signal from 2027-01-01.** [V] https://cppa.ca.gov/announcements/2025/20251008_2.html
- **Built in today:** Brave and DuckDuckGo (on by default) and Firefox (in settings). The extensions Privacy Badger, OptMeowt and Disconnect also send it. [V] https://globalprivacycontrol.org/ Unconfirmed: Tor Browser and Mullvad Browser, which the GPC site does not list.
- **Honest take:**
  - GPC limits *sale and sharing* by compliant businesses. It doesn't stop collection.
  - It doesn't bind non-CA-covered entities or the government.
  - It's still free, legal and enforced. Turn it on.

### 3.9 Email: Proton, Tuta, aliasing
- Proton and Tuta offer E2EE between their own users and zero-access storage. (Unconfirmed this pass: vendor pages not fetched.)
- **Metadata** (sender, recipient, subject in Proton's case, IP if logged) **is available to courts.**
- **Corrected and partly unconfirmed:**
  - Proton confirmed that in the 2021 French climate-activist case it complied with "a legally binding order from Swiss authorities" it could not appeal. [V] https://proton.me/blog/climate-activist-arrest (Sept 6, 2021). That post does **not** itself say what data was handed over. The widely reported IP-address disclosure is unconfirmed here.
  - Proton's current policy says "By default, we do not keep permanent IP logs." [V] https://proton.me/legal/privacy
  - The transparency page mentions neither case. [V] https://proton.me/legal/transparency
  - Unconfirmed: the 2024 Spanish recovery-email case. Do not publish without a source.
- **Aliasing** (SimpleLogin, addy.io, Apple Hide My Email, Firefox Relay):
  - Breaks cross-site correlation by email. That correlation is also the basis of most data-broker matching.
  - High value, low cost. (editorial)

### 3.10 End-to-end encryption: Signal and ADP
- **Signal's documented subpoena responses** were limited to **account creation date and last connection time.** [V] https://signal.org/bigbrother/
- **Signal limits:**
  - It requires a phone number. Usernames (Feb 2024) let you hide the number from contacts. [V] https://signal.org/blog/phone-number-privacy-usernames/
  - Device seizure defeats it; use disappearing messages.
- **ADP:** see §2.6.

### 3.11 Local-only cameras instead of Ring
- **Frigate NVR:**
  - Open-source (MIT) with local AI object detection. Recommended hardware includes a Coral or other accelerator. Docker install.
  - It needs no cloud, and cameras can be firewalled from the WAN. [V] https://github.com/blakeblackshear/frigate , https://docs.frigate.video/guides/getting_started
- **UniFi Protect:**
  - Stores footage locally on a UniFi console.
  - Unconfirmed: remote access goes through Ubiquiti's cloud unless you disable it. (The UniFi help page returned 403.) https://ui.com
- **Why local helps:**
  - **Footage that never leaves your house cannot be pulled by Community Requests, emergency requests or a subpoena to the vendor.**
  - Police need a warrant to *you*, or your consent.
- **Pick cameras with RTSP/ONVIF, e.g. Reolink or Amcrest, and block their WAN.** (editorial; model support not verified)

### 3.12 `_nomap` SSID
- See §1.10. Rating 2/5: it is free and real for Apple and Google, but limited in scope.

### 3.13 GL.iNet travel routers
- They put a VPN (WireGuard/OpenVPN) in front of all your devices in hotels and other places.
- They can use MAC randomization for the WAN side.
- Unconfirmed: they run OpenWrt-based firmware (vendor page not fetched). https://www.gl-inet.com
- Moving BSSIDs are exactly what UMD showed Apple WPS could track. **Name it `_nomap` and randomize the BSSID.** [V for risk]

### 3.14 Mail
- Use a PO box, private mailbox or CMRA for sign-ups and deliveries. Note that CMRAs require USPS Form 1583 with ID. (Unconfirmed this pass: cite USPS before publishing.)
- Keep Informed Delivery enrolled to detect fraud, or skip it to avoid account data. Either way, the images exist (§1.7).

### 3.15 Avoid giving out phone numbers
- Use a separate VoIP or second-line number for sign-ups: MySudo, a prepaid secondary SIM or eSIM, or Google Voice (not private from Google).
- Many services reject VoIP numbers. (editorial; common experience, no source)
- Never give your real number to retail loyalty programs. Phone-number lookup is how brokers join records. (editorial)

---

## 4. Legal notes (US / California)

| Law | What it does for you | Source |
|---|---|---|
| **CCPA/CPRA + GPC** | Know, delete, correct and opt-out rights. GPC is a binding opt-out. CPPA plus AG enforcement. | [V] https://www.coblentzlaw.com/news/cppa-enforcement-actions-key-lessons-from-honda-todd-snyder-and-healthline/ |
| **Delete Act / DROP** | One request deletes you from every registered data broker (~500–600). Live for consumers since **2026-01-01**. Brokers must process every 45 days from **2026-08-01** (every 30 days from **2027-01-01**, AB 883), with a $200/day/request penalty. First enforcement action: LocateSmarter (Aug 2026). | [V] https://privacy.ca.gov/drop/ , https://cppa.ca.gov/data_brokers , https://www.gov.ca.gov/2026/08/13/icymi-california-takes-historic-action-against-data-brokers/ |
| **SB 923 (2026)** | From 2027-01-01, CCPA deletion covers data a business holds "from or about" you, including bought data. | [V-secondary] https://natlawreview.com/article/california-closes-third-party-data-gap-ccpa-right-delete-what-sb-923-requires-whom |
| **AB 2561 (2026)** | An operating system or app may not change a privacy setting you chose without consent (with exceptions). Useful against updates that quietly re-enable ACR, ad IDs or sharing. | [V-secondary] https://www.insideprivacy.com/state-privacy/california-enacts-new-privacy-legislation-affecting-consumer-rights-data-brokers-and-website-tracking-litigation/ |
| **AB 566 Opt Me Out Act** | Browsers must ship an opt-out signal from 2027-01-01. | [V] https://cppa.ca.gov/announcements/2025/20251008_2.html |
| **CalECPA (Penal Code §1546 et seq.)** | CA government entities generally need a **warrant** for electronic communication information, *including metadata*, from providers and devices, with exceptions for consent, wiretap or pen orders and emergencies. Notice to the target is required, with possible delay. Binds CA agencies only; federal agents use federal law. | [V] https://law.justia.com/codes/california/code-pen/part-2/title-12/chapter-3-6/section-1546-1 |
| **Penal Code §632** | All-party consent for recording **confidential** communications. **Audio on your doorbell or outdoor cams can be illegal.** Video is generally fine. Fine up to $2,500 and/or jail; civil damages under §637.2. *Mezger v. Bick* (2021) found no violation where the speech was loud and the neighbor had safety reasons, but the result was fact-specific. **Disable audio or post signage.** | [V] https://law.justia.com/codes/california/code-pen/part-1/title-15/chapter-1-5/section-632 , https://law.justia.com/cases/california/court-of-appeal/2021/b305745.html |
| **Civil Code §1708.8** | Physical invasion of privacy covers trespass, including into airspace (drones, 2015 amendment), to capture personal or familial activity. Constructive invasion covers capture "offensive to a reasonable person" by means such as enhancing devices without trespass. Applies to neighbors' cameras aimed into your windows or yard. | [V] https://codes.findlaw.com/ca/civil-code/civ-sect-1708-8/ , https://legiscan.com/CA/text/AB856/2015 |
| **HOA camera rules (Davis-Stirling)** | No specific statute. Boards may adopt reasonable camera rules (placement, audio, retention). Exterior cameras may need architectural approval (Civ. Code §4765). Owners can generally install doorbell cams unless rules prohibit them. | [V-secondary] https://www.davis-stirling.com/tabid/1643/Default.aspx |
| **ALPR statute (Civ. Code §1798.90.5+)** | Private ALPR operators, including HOAs, need a published usage and privacy policy (§1798.90.51). | [V] https://codes.findlaw.com/ca/civil-code/civ-sect-1798-90-51/ ; *Bartholomew* is unconfirmed (secondary only: inman.com) |
| **Gov. Code §7928.205** | Address-posting protection for elected or appointed officials only. | [V] above |
| **Safe at Home / Elec. Code §2166, §2166.5** | Confidential address and voter status for qualifying victims and specified workers. | [V] above |
| **4th Amendment: *Carpenter* (2018), *Chatrie* (2026)** | Historical cell-site location and geofence location history are "searches" needing a warrant. *Naperville*: smart-meter data is a search but the city's collection was reasonable. Note *People v. Meza* (Cal. Ct. App. 2023): a geofence warrant satisfied CalECPA yet violated the Fourth Amendment, and the evidence still came in on good faith. | [V] above; Meza: https://www4.courts.ca.gov/opinions/archive/B318310.PDF |
| **VPN legality** | Legal in the US. We know of no federal or CA law that bars VPN use. Illegal acts over a VPN remain illegal, and ToS violations (e.g. streaming geo-blocks) are generally contract issues. | Unconfirmed (no source fetched; legal-absence claim needs a lawyer or citation) |
| **Tor legality** | Legal in the US. The Tor Project is a US 501(c)(3) originally funded by the US government. Running a *relay* is legal. Running an *exit* relay can draw abuse complaints and police contact; EFF has a legal FAQ. | Unconfirmed this pass (FAQ not fetched): https://community.torproject.org/relay/community-resources/eff-tor-legal-faq/ |

---

## 5. Ratings table

Effectiveness means how much the countermeasure reduces *mass* (not targeted) surveillance exposure for the threat it addresses. 5 means it largely eliminates the exposure; 1 means token or security theater.

| # | Countermeasure | Threat addressed | Effectiveness | Cost | Legality (US/CA) | Notes |
|---|---|---|---|---|---|---|
| 1 | Never connect smart TV to network (use external streamer) | ACR viewing surveillance | **5/5** | $0 | Legal | ACR even captures HDMI input. Offline is the only real fix. |
| 2 | Opt out of ACR in TV menus | ACR | 3/5 | $0 | Legal | Study shows opt-out stops ACR traffic, but menus are buried. (Unconfirmed: that settings reset after updates.) |
| 3 | Pi-hole / NextDNS / AdGuard Home | Adtech, telemetry | 3/5 | $0–$40/yr + Pi | Legal | Bypassed by hard-coded DNS/DoH unless the firewall forces DNS. Not ISP protection. |
| 4 | OpenWrt/pfSense/OPNsense router (replace ISP gateway) | ISP gateway features, LAN control | 3/5 | $60–$400 | Legal | Enabler for 3, 5, 6. Removes ISP-controlled Wi-Fi Motion and remote management. |
| 5 | IoT VLAN / no-WAN for devices | Device phone-home, lateral attacks | **4/5** | $0–$150 | Legal | Most effective home-network control. |
| 6 | VPN (Mullvad, cash/Monero, no email) | ISP logging, IP logging by sites | 3/5 | €5/mo | Legal | Shifts trust, not anonymity. Does nothing against cookies, accounts or fingerprinting. |
| 7 | "Free" or ad-supported VPN | n/a | **1/5 (theater or worse)** | $0 | Legal | Often logs or sells data (unconfirmed: no source fetched). Avoid. |
| 8 | Tor Browser | IP and fingerprint tracking, ISP | **4/5** | $0 | Legal | Weak against targeted state or timing attacks and user error. Slow, and many sites block it. |
| 9 | Tails | Forensic traces + network | **4/5** | $0 + USB | Legal | For high-risk sessions only. Impractical daily. |
| 10 | Mullvad Browser (+VPN) | Fingerprinting, tracking | 4/5 | $0 | Legal | Tor Browser protections without Tor. |
| 11 | Brave / hardened Firefox + uBlock Origin | Adtech, trackers, pixels | 4/5 | $0 | Legal | Full uBO is dead on Chrome. Switch browsers. |
| 12 | Anti-fingerprint *extensions* on Chrome | Fingerprinting | **1/5 (theater)** | $0 | Legal | Usually increase uniqueness (unconfirmed; cite before publishing). |
| 13 | Global Privacy Control | Sale/sharing by CA-covered businesses | 2/5 | $0 | Legal; legally binding in CA | Enforced with fines. Doesn't stop collection or government access. |
| 14 | CA Delete Act / DROP request | Data brokers | **4/5** for registered brokers | $0 | Legal (CA residents) | Covers only registered brokers, and data re-accumulates. Re-file if the system requires. |
| 15 | Proton / Tuta email | Provider reading mail, ad profiling | 3/5 | $0–$10/mo | Legal | Metadata is obtainable by Swiss/German court order, and Proton complied with a binding Swiss order in 2021. No permanent IP logs by default. E2EE only between their users or with PGP. |
| 16 | Email aliasing (SimpleLogin, Hide My Email, addy.io) | Cross-site correlation, broker matching | **4/5** | $0–$4/mo | Legal | High value per dollar. |
| 17 | Remote-image blocking / Apple MPP | Email tracking pixels | **4/5** | $0 | Legal | MPP proxies and preloads, which defeats open and IP tracking. |
| 18 | Signal for messaging/calls | Content and metadata from provider | **5/5** (provider-side) | $0 | Legal | Subpoenas yield only registration and last-connection times. A seized unlocked phone defeats it. |
| 19 | Apple ADP on | Cloud backup access by Apple and warrants to Apple | **4/5** | $0 | Legal (pulled in UK) | Mail, Contacts and Calendars are not covered. Keep recovery keys safe. |
| 20 | iCloud/Google backup **without** E2EE | n/a | **1/5** | n/a | n/a | Warrant to the provider yields everything, including messages via backups. |
| 21 | Local-only cameras (Frigate, UniFi Protect local, RTSP cams with no WAN) | Cloud/police access to *your* footage | **5/5** | $150–$1,000+ | Legal (disable audio in CA) | No vendor to subpoena and no Community Requests. |
| 22 | Ring with E2EE + Search Party/Community Requests opt-out | Same | 3/5 | Ring subscription | Legal | E2EE blocks Ring-side access but kills AI features. Emergency-request path remains for non-E2EE footage. |
| 23 | Asking neighbors to re-aim cameras, disable audio, enable E2EE | Neighbors' cameras | 2/5 | $0 | Legal | Social, not technical. Civ. Code §1708.8 and PC §632 are backstops. |
| 24 | `_nomap` SSID suffix | Apple/Google WPS mapping of your AP | 2/5 | $0 | Legal | Doesn't work for hidden SSIDs. Others may ignore it. BSSID randomization is better. |
| 25 | Hidden SSID | WPS / tracking | **1/5 (theater)** | $0 | Legal | Clients probe for it, and it *prevents* `_nomap` from working. |
| 26 | GL.iNet travel router (VPN + `_nomap` + random MAC) | Hotel/public Wi-Fi, device fingerprinting | 3/5 | $30–$150 | Legal | Moving BSSIDs are trackable without randomization. |
| 27 | Mic mute on smart speakers / remove them | Voice cloud capture | **5/5 if removed**, 3/5 mute | $0 | Legal | No local-only mode on Echo since 2025-03-28. |
| 28 | Opt out of ISP "WiFi Motion" + own router | In-home motion data to ISP/police | 4/5 | $0–$200 | Legal | 802.11bf will make sensing ubiquitous. Neighbor APs remain. |
| 29 | Smart-meter opt-out (CA IOUs) | Granular power-use data | 2/5 | Opt-out fee + monthly (unconfirmed amounts) | Legal | Monthly reads still happen. *Naperville*: collection is a search but reasonable. PUC §8380 needs a warrant/subpoena only for immigration requests. |
| 30 | PO box / CMRA for mail and packages | Home address exposure in commerce | 3/5 | $100–$300/yr | Legal (CMRA requires Form 1583 ID) | Mail covers and imaging still apply at the box. |
| 31 | Declining Informed Delivery | USPS mail imaging | **1/5 (theater)** | $0 | Legal | Imaging happens regardless. Enrolling at least detects fraud. |
| 32 | Trust/LLC titling of home | Assessor/recorder name lookup | 3/5 | $500–$3,000 legal | Legal | Trust names often include yours. CA LLC disclosure rules may apply (unconfirmed; ask an attorney). |
| 33 | Safe at Home enrollment | Property, voter, DMV address exposure | **4/5** (eligible only) | $0 | Legal; eligibility required | Can't erase existing records. Assessor legal description stays public. |
| 34 | Confidential voter registration (Elec. Code §2166/2166.5) | Voter-file address exposure | 4/5 (eligible only) | $0 | Legal | Re-registering online can drop the status. |
| 35 | Separate phone number for sign-ups | Account correlation | 3/5 | $0–$10/mo | Legal | VoIP numbers often rejected. Never give your real number to loyalty programs. |
| 36 | Local LLM instead of cloud chatbots | Chatbot log retention, warrants, preservation orders | **5/5** | $0 + hardware | Legal | Cloud chats are discoverable documents. |
| 37 | Non-account search engine (+VPN/Tor) | Keyword warrants, profiling | 3/5 | $0–$10/mo | Legal | Engines still see the query. Tor adds unlinkability. |
| 38 | Guest Wi-Fi for visitors | Visitors' devices on your LAN | 2/5 | $0 | Legal | Does nothing about visitors' phones reporting location to brokers and Google. |

---

## 6. Verification log

**Refresh, 2026-12-25 (web search available):**
- *Verizon v. FCC* / *FCC v. AT&T*: confirmed as the location-data fine litigation; fines upheld 8-1.
- Texas ACR suits: Samsung (Feb 2026) and LG (May 2026) settled; Sony, Hisense, TCL pending as of May 2026.
- Apple ADP still unavailable to new UK users; tribunal hearing expected 2027.
- DROP moves to a 30-day cycle on 2027-01-01 (AB 883); SB 923 and AB 2561 added to §4.
- Ring: Community Requests continue through Axon; the Oct 2025 Flock expansion ended with the Feb 2026 cancellation.
- Dead link replaced with an archive.org snapshot: FTC ISP 6(b) staff report.

**2026-12-12 pass:**

This pass had **no web-search budget left**. Verification used direct fetches of primary or known URLs only.

**Confirmed (tag replaced with a fetched URL):**
- ALPR statute: §1798.90.51 duties, and the §1798.90.5 definitions that cover private operators.
- Home Assistant local voice.
- Apple ADP still unavailable to new UK users (Apple page, Sept 22, 2025).
- iCloud Backup without ADP holds the Messages key.
- uBO has no MV3 version; uBO Lite is the Chrome fallback.
- Mullvad raid (April 18, 2023, nothing taken).
- Sephora $1.2M (Aug 24, 2022, GPC).
- GPC support in Brave, DuckDuckGo and Firefox.
- Signal usernames.
- `_nomap` and hidden SSIDs (Apple page re-checked).

**Corrected:**
- **FCC location fines.** The Supreme Court (*Verizon v. FCC* / *FCC v. AT&T*, June 4, 2026, 8-1) upheld the FCC forfeiture process against the Seventh Amendment challenge. Confirm against the opinion that this is the location-fine litigation.
- **PUC §8380.** The warrant/subpoena requirement applies only to immigration authorities, not to all law enforcement. Ratings row 29 note updated; rating unchanged.
- **Google Android backups.** Google says only that "some" data is E2EE, and Photos and MMS media are excluded. The draft said Photos and Drive were excluded.
- **Proton.** The 2021 compliance with a Swiss order is confirmed, but Proton's own post does not confirm what data was given. The 2024 Spanish case is unconfirmed. Ratings row 15 note updated; rating unchanged.
- **GPC in Tor and Mullvad browsers** is not listed by the GPC site, so it is now marked unconfirmed.
- **Cross-reference added:** *People v. Meza* (geofence warrant satisfied CalECPA but violated the Fourth Amendment; good faith applied).

**Still open (marked "unconfirmed:"):**
- *Bartholomew v. Parking Concepts* primary opinion.
- Texas ACR cases' current posture. The Texas AG site returned 402, and The Record (Dec 15, 2025) confirms the filing but not the TROs.
- CPUC D.11-07-056 text, and IOU opt-out fees.
- 2017 CRA repeal citation.
- UniFi remote-access architecture (403).
- Proton 2024 Spanish case.
- CMRA Form 1583.
- CTA/BOI and CA LLC rules.
- `_nomap` refresh behavior and third-party WPS operators.
- GL.iNet firmware details.
- Mullvad Browser page.
- VPN and Tor legality citations.
- Anti-fingerprint-extension claim.

**Relabeled "(editorial)":** opinion and ranking statements that are judgments, not facts (browser ranking, IoT VLAN "most effective," local LLMs, aliasing value, and similar).

**Rating consistency:**
- Within this file, ratings match their section text.
- Cross-file mismatches with phone-radios.md, to reconcile before final copy:
  - DROP is 4/5 here vs 2/5 there.
  - Signal is 5/5 here vs 4/5 there.
  - The scales differ (per-threat here vs dragnet there), so these were flagged, not changed.

**Possible addition:** a hands-on Cover Your Tracks fingerprint test of the recommended browsers.
