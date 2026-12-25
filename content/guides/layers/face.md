# Ghost Kit research notes: FACE / BODY layer

Compiled 2026-12-12; fact-check refresh 2026-12-25. Every claim has a URL. Anything marked "unconfirmed" or **[GAP]** needs a second pass before it goes into the guide. See the verification log at the end.

**The short version:** Covering your face reduces your exposure to *face recognition*. It does not make you anonymous. Modern systems re-identify people by clothing, body and gait, tie them to phones, plates and payment, and can wait until you take the mask off. Most "anti-surveillance fashion" is either aimed at detectors from about 2012 (Viola-Jones) or is a lab attack on one specific model. The countermeasures that work best are boring: don't feed the databases, opt out where the law lets you, and limit how many cameras see you without cover.

---

## 1. The threat

### 1.1 Face recognition accuracy (NIST)

- **Unconstrained video is much harder than mugshots, but it is not safe.** NIST's Face in Video Evaluation says recognition "is much more difficult in non-cooperative video" than with portrait photos. Subjects can still be identified "with error rates approaching those measured in cooperative face recognition" when image quality matches engineered systems such as e-Passport gates. Missed captures happen when subjects never look toward the camera. https://nvlpubs.nist.gov/nistpubs/ir/2017/NIST.IR.8173.pdf
- **Overhead and off-angle cameras are a known weak spot.** NIST's FIVE 2024 presentation lists "elevated cameras resulting in high look-down angle" and "passively observed subjects who at no point face the camera directly" as open challenges. https://pages.nist.gov/ifpc/2025/presentations/03.pdf
- **Mugshot-scale 1:N search.** The 2020 FRVT 1:N report used a 12-million-subject mugshot gallery. False negative rates ranged from "a few tenths of one percent to beyond fifty percent" depending on algorithm and scenario, and grew "slowly with population size." NIST adds that real-world miss rates should include the share of un-matchable images in an operational database. https://pages.nist.gov/frvt/reports/1N/frvt_1N_report_2020_02_26.pdf . The current leaderboard (report dated 2026-03-30) is at https://pages.nist.gov/frvt/html/frvt1N.html **[GAP: current best FNIR numbers not extracted; the page would not render.]**
- **Masks: the pre-2020 drop has mostly been closed.**
  - In July 2020 (NISTIR 8311), the 89 pre-pandemic algorithms had **5% to 50%** false non-match rates with digitally applied masks. Masks also made algorithms fail to process the face more often. False positives fell modestly, so masks "do not undermine" that side of security. https://www.nist.gov/news-events/news/2020/07/nist-launches-investigation-face-masks-effect-face-recognition-software
  - In December 2020 (NISTIR 8331), post-COVID algorithms cut errors by up to 10x. The best algorithms had **2.4% to 5%** error with masks. Red and black masks gave higher error rates than other colors. All masks were digital, not physical. https://www.nist.gov/news-events/news/2020/12/face-recognition-software-shows-improvement-recognizing-masked-faces ; https://nvlpubs.nist.gov/nistpubs/ir/2020/NIST.IR.8331.pdf
  - NIST stopped running the 1:1 mask benchmark in 2024. https://pages.nist.gov/frvt/html/frvt_facemask.html
  - **What this means:** a surgical mask alone is a speed bump, not a wall, against a 2020s algorithm with a good probe image. Mask plus hat plus sunglasses removes much more of the face. No NIST benchmark covers that combination **[reasoning, not measured]**.

### 1.2 Who runs face recognition on you (US)

- **Clearview AI.** It scrapes images from the web for law-enforcement search. In 2025 a court approved a nationwide BIPA class settlement that gives the class a 23% equity stake, valued at about $51.75M. Attorneys general from 22 states and DC objected. https://news.bloomberglaw.com/class-action/clearview-ai-gets-settlement-approved-in-face-scan-privacy-case ; https://natlawreview.com/article/first-bipa-litigation-class-members-receive-equity-clearview-ai . An earlier ACLU settlement in Illinois bars sales to most private entities and to Illinois agencies for 5 years, and requires an Illinois opt-out form. https://aclu.org/press-releases/big-win-settlement-ensures-clearview-ai-complies-with-groundbreaking-illinois **[GAP: current database size.]**
- **NYPD Facial Identification Section (FIS).** In 2019 FIS received 9,850 comparison requests and reported 2,510 possible matches. https://www.nyc.gov/site/nypd/about/about-nypd/equipment-tech/facial-recognition.page . The current Impact and Use Policy is dated 2026-02-04. https://www.nyc.gov/assets/nypd/downloads/pdf/public_information/post-final/Facial-Recognition-NYPD-Impact-and-Use-Policy-2.4.26-FINAL.pdf
  - In 2025 the Legal Aid Society alleged that the Special Activities Unit runs FR (including Clearview-type tools) after FIS fails to find a match. https://legalaidnyc.org/wp-content/uploads/2025/08/2025-08-25-NYPD-POST-Act-Violations.pdf
  - A November 2026 report from the DOI Inspector General made 17 recommendations on NYPD's FR policy under the POST Act. https://www.nyc.gov/assets/doi/reports/pdf/2026/35PostActFRRelease.Rpt.11.17.2026.pdf
  - History: S.T.O.P. reported in 2020 that NYPD was Clearview's largest user. http://web.archive.org/web/20230314064237/https://www.stopspying.org/latest-news/2020/2/27/stop-condemns-nypd-coverup-of-clearview-ai-facial-recognition-program-new-documents-show-extensive-partnership (archived; the original URL is gone)
- **Retail and venues.**
  - **Rite Aid.** In December 2023 the FTC proposed a 5-year ban on facial recognition for security or surveillance. The FTC said Rite Aid's system falsely flagged customers, more often in plurality-Black and Asian communities. The order also requires deleting images and models. https://www.ftc.gov/node/82185 ; https://epic.org/ftc-targets-rite-aids-discriminatory-use-of-facial-recognition-imposes-5-year-moratorium/ ; https://www.ftc.gov/system/files/ftc_gov/pdf/2023190_riteaid_stipulated_order_filed.pdf
    - The FTC case page (E.D. Pa. No. 2:23-cv-5023) lists a "Stipulated Order for Permanent Injunction and Other Relief" dated **8 March 2024** (DE019); the December 2023 version is labeled "Proposed." The page still says "Pending" and was last updated 8 March 2024. https://www.ftc.gov/legal-library/browse/cases-proceedings/2023190-rite-aid-corporation-ftc-v (archived copy: http://web.archive.org/web/20261126024146/https://www.ftc.gov/legal-library/browse/cases-proceedings/2023190-rite-aid-corporation-ftc-v)
    - Rite Aid filed for bankruptcy a second time in May 2025, sold its pharmacy business, and closed its last stores in early October 2025. The ban is now mostly a precedent: it shows the FTC treats careless retail FR as an unfair practice. https://www.nbcnews.com/news/us-news/rite-aid-closes-stores-nationwide-rcna235596 Unconfirmed: whether the order binds any buyer of Rite Aid assets.
  - **Wegmans.** Wegmans uses FR in "a small fraction" of stores to identify previously flagged people. https://www.wegmans.com/news-media/press-releases/wegmans-statement-on-facial-recognition-technology . NYC store signs list face, eye and voice data. A 2024 pilot promised deletion; the newer notice does not. https://abc7ny.com/amp/post/signs-brooklyn-manhattan-wegmans-stores-say-biometric-data-kept-increase-security/18353322/ ; https://www.cbsnews.com/newyork/news/wegmans-facial-recognition-software-new-york-city
  - **Madison Square Garden.** MSG used FR to enforce an "attorney exclusion list" against lawyers at firms suing it. https://fortune.com/2023/01/26/msg-facial-recognition-software-lawyer-ban-james-dolan-new-york-ag-letitia-james . A federal judge dismissed the class action under the NYC biometric law (2024). https://law360.com/amp/articles/1834922 . A NY appeals court let MSG keep banning those lawyers. https://www.fox5ny.com/news/madison-square-garden-lawyer-ban-james-dolan-larry-hutcher-msg
- **Airports.**
  - **TSA CAT-2.** CAT-2 units are deployed at about 350 airports. The photo is optional: TSA says declining "will not take longer, and travelers will not lose their place in line." Travelers under 18 are not photographed. TSA says photos are not stored after a match, except in testing. https://tsa.gov/news/press/factsheets/facial-recognition-technology
  - **TSA in practice.** An Algorithmic Justice League study (March 2024 to June 2025) found travelers often weren't told about the opt-out, and some faced hostility when they tried. https://afp.oxford-aiethics.ox.ac.uk/sitefiles/complytoflyreport-ajl.pdf ; https://www.theregister.com/2025/07/31/tsa_facial_recognition/
  - **CBP.** A final rule (90 FR 48604, published 2025-10-27, effective 2025-12-26) lets DHS photograph **all non-citizens** on entry and exit. It removes the earlier age exemptions (under 14, over 79) for facial comparison. https://www.federalregister.gov/documents/2025/10/27/2025-19655/collection-of-biometric-data-from-aliens-upon-entry-to-and-departure-from-the-united-states . US citizens can still opt out (see §4).
- **Gait recognition.**
  - **Watrix (China)** claims identification at up to 50 m, back turned or face covered, with ">96%" accuracy at "laboratory level." Those are company claims only. Police trials were reported in Beijing, Shanghai and Chongqing. https://amp.scmp.com/tech/start-ups/article/2187600/chinese-police-surveillance-gets-boost-ai-start-watrix-technology-can ; https://www.voanews.com/a/chinese-gait-recognition-tech-ids-people-by-how-they-walk/4646912.html
  - **Academic benchmark.** Clothing does hurt gait recognition. On CASIA-B, GaitSet scores 95.0% rank-1 for normal walking vs 70.4% when wearing a coat. Newer models close the gap: GaitGL scores 97.4 vs 83.6. https://arxiv.org/abs/1811.06186v4 ; https://arxiv.org/pdf/2011.01461 ; https://arxiv.org/pdf/2307.15981
  - **No US deployment found [GAP].** Treat gait as a future or secondary risk in the US, not a primary one.
- **Person re-identification (re-ID) across cameras.** Re-ID matches the same person across cameras by clothing and body.
  - Same-clothes accuracy is near saturated: about 99% rank-1 on PRCC. It drops to about 61–65% when clothes change. On LTCC, cloth-change mode is 45–64%. https://arxiv.org/pdf/2501.05851 ; https://arxiv.org/pdf/2005.12633
  - **Implication:** your outfit is a tracking identifier, and changing outer layers is one of the few things that measurably helps.
  - **Commercial example: Flock "FreeForm."** It offers natural-language people search on video cameras ("man wearing a cowboy hat"). Its LPR cameras do not allow people search. https://www.flocksafety.com/products/freeform-search . Reported police queries included tattoos, sports shirts and race. https://www.404media.co/how-cops-use-flock-to-track-people-not-cars/ ; one outlet reports 6,736 people-description searches in 2025: https://www.gadgetreview.com/type-a-description-scan-an-entire-city-inside-flocks-freeform-search-tool **[single source]**
- **Body-worn cameras.** In December 2025 the Edmonton Police Service (Canada) ran a pilot of Axon FR-enabled body cams. Up to 50 officers took part, during daylight, against a watch list of about 6,341 people. Faces within about 4 m are sent to the cloud for matching. In 2019 Axon's own ethics board said FR wasn't reliable enough for body cams. http://web.archive.org/web/20260819050624/https://www.edmontonpolice.ca/News/MediaReleases/BWVFRDec2 (archived; the release was taken down) ; https://www.adn.com/nation-world/2025/12/07/ai-powered-police-body-cameras-once-taboo-get-tested-on-canadian-citys-watch-list-of-faces/ EPS said the police commission would review the proof of concept before deciding on more testing in 2026. **[GAP: as of 2026-12-25 no published outcome or US rollout found.]**
- **Ring, Axon and Flock.**
  - **Community Requests.** Ring launched police "Community Requests" through Axon Evidence in September 2025. Sharing is voluntary for owners, and footage goes into Axon Evidence. https://ring.com/blog/about-ring/ring-launches-community-requests-a-new-way-to-help-your-community ; https://www.consumerreports.org/electronics/privacy/ring-community-requests-lets-police-ask-for-user-videos-a2437818485/
  - **Flock partnership cancelled.** Ring cancelled a planned Flock partnership in February 2026 after backlash to its Super Bowl ad for Search Party. https://techcrunch.com/2026/02/13/amazons-ring-cancels-partnership-with-flock-a-network-of-ai-cameras-used-by-ice-feds-and-police/
  - **Familiar Faces.** This is Ring's face recognition feature, rolling out from December 2025. Owners can catalog up to 50 faces. It is not offered in IL, TX or Portland, OR because of biometric laws. https://techcrunch.com/2025/12/09/amazons-ring-rolls-out-controversial-ai-powered-facial-recognition-feature-to-video-doorbells . EFF says it is enabled by default; Amazon says it is opt-in for the owner, and TechCrunch reports it as opt-in. The catch is that passers-by never get a choice. https://www.eff.org/deeplinks/2026/02/no-one-including-our-furry-friends-will-be-safer-rings-surveillance-nightmare-0 . A proposed class action (W.D. Wash., filed about June 2, 2026) says Ring takes "faceprints" of non-users without notice or consent and seeks at least $5M. No ruling on dismissal or class certification found as of 2026-12-25. https://www.theregister.com/personal-tech/2026/06/03/ring-faces-class-action-over-facial-recognition-feature/5250661 ; https://techcrunch.com/2026/06/02/amazon-faces-class-action-lawsuit-over-ring-facial-recognition-feature/
  - **Search Party.** It scans neighbors' cameras for lost dogs. Ring says it "does not process human biometrics," but the CEO's internal email floated going beyond dogs. https://www.engadget.com/big-tech/ring-could-be-planning-to-expand-search-party-feature-beyond-dogs-175805706.html
  - **Practical point:** *the people being scanned never consent.* Your neighbor's doorbell is a face-capture device.
- **Smart glasses and public face search.**
  - **I-XRAY (Harvard students, 2024).** Meta Ray-Bans stream video, faces are run through PimEyes, and the results are combined with people-search sites to return name, address and phone in real time. It was unreliable at times (it misidentified a twin). The code was not released. https://www.pcgamer.com/hardware/insta-dox-meta-smart-glasses/
  - **PimEyes.** It has been used to dox; it reported blocking 6,998 accounts for ToS violations in January–October 2025. https://www.biometricupdate.com/202511/us-senator-escalates-fight-with-pimeyes-over-ice-doxing . A 2023 BIPA suit stalled because PimEyes couldn't be served. https://www.biometricupdate.com/202305/amazon-immune-to-bipa-this-time-biometric-privacy-suit-filed-against-pimeyes

---

## 2. Countermeasures

Ratings are against **modern deployed systems in 2026**, not lab conditions. 5/5 means it reliably defeats the threat. 1/5 means it is mostly theater.

| Countermeasure | Effectiveness | Cost | Legality (NY / CA) | Main evidence | Notes |
|---|---|---|---|---|---|
| **Not uploading face photos; purging tagged photos** | **4/5** vs face search engines (PimEyes, Clearview); 0/5 vs live CCTV | Free | Legal | I-XRAY and Clearview depend on scraped web images (pcgamer, ACLU) | The highest-leverage move. Without a reference photo online, a captured face has nothing to match to. Gov-ID photo databases still exist. |
| **Face-search opt-outs (PimEyes, FaceCheck.ID, Clearview)** | **2–3/5** | Free (PimEyes wants an ID scan) | Legal | See §4 | Per engine, and possibly not permanent (re-scraping). Clearview opt-out is limited by state. |
| **Airport opt-outs (TSA photo, CBP for US citizens)** | **4/5** for that encounter | Free; may add a little time | Legal; TSA says no penalty | TSA factsheet; CBP | Agents sometimes push back (AJL report). Not available to non-citizens under the 2025 CBP rule. |
| **Avoidance (routes, venues known to use FR, e.g. MSG, Wegmans NYC)** | **3/5** | Time | Legal | NYC signage law (§3.5) tells you where FR is used | Signage only exists where law forces it (NYC, Monroe County). |
| **Surgical / N95 mask alone** | **2/5** | ~$1 | NY: legal; a crime only if worn while committing/fleeing a Class A misdemeanor or higher. Nassau County: banned except health/religious. CA: legal; PC 185 only bites if worn to evade ID during a crime. VA (outside NY/CA): Class 6 felony if worn *with intent to conceal identity*; the medical exception requires physician advice plus an affidavit | NIST 8311 → 8331: best algorithms 2.4–5% error masked | Algorithms adapted after 2020. Masks still reduce detection and quality, but don't rely on them. |
| **Mask + brimmed hat + sunglasses (combined occlusion)** | **3/5** vs FR; **1/5** vs re-ID | ~$30 | Same as masks; NC, GA and VA laws are stricter (§3). In VA, a hat-mask-glasses combination worn to avoid ID is squarely the Class 6 felony | No benchmark for combined occlusion **[reasoning]**; FIVE: look-down angle and non-frontal faces are hard | Strongest *practical* face defense. Makes you conspicuous and does nothing about clothing or gait re-ID. |
| **Balaclava / full face covering** | **3–4/5** vs FR | ~$15 | Riskiest legally: Nassau ban; VA felony; GA/NC intent rules; police may approach you | Removes most face pixels **[reasoning]** | Highly conspicuous. Re-ID then just follows your outfit back to where you unmasked. |
| **Brimmed hat / hood vs overhead cameras** | **2/5** | ~$20 | Legal | NIST FIVE 2024: high look-down angle is a challenge | Useful against ceiling and pole cameras; useless against eye-level doorbells, body cams and kiosks. |
| **Ordinary sunglasses** | **1/5** | ~$20 | Legal | Periocular region matters more once masks are worn; no strong evidence sunglasses alone defeat modern FR **[GAP]** | Adds to other measures; weak alone. |
| **IR-reflective glasses (Reflectacles Ghost/Phantom)** | **2/5** overall: high vs IR-illuminated night cameras and IR face unlock, near zero vs visible-light daytime CCTV | ~$208 (Ghost frame, vendor site 2026-12-12: https://www.reflectacles.com/order/ghost) | Legal | Vendor claims only: works in low light against IR cameras and blocks Face ID. No visible-light claim. https://www.reflectacles.com/frame-info . IPVM tested a different IR-blocking brand against 5 video FR systems: "don't work"; most CCTV uses visible light by day and IR only at night. https://ipvm.com/reports/face-recognition-blocking-glasses-tested ; summary https://www.biometricupdate.com/201909/reflectacles-develops-eyewear-to-bypass-facial-recognition-systems | No independent test of Reflectacles found. Ghost also reflects visible light (camera flash), so it's conspicuous. |
| **IR LED hat / "Privacy Visor"** | **1–2/5** | DIY ~$20 | Legal; may draw attention | NII Privacy Visor (2012–13) defeated **Viola-Jones** detection at 1–22 m. https://www.nii.ac.jp/userimg/press_20121212e.pdf . Never commercialized; never tested vs DNNs | Daytime cameras with IR-cut filters likely ignore near-IR **[reasoning, unverified]**. Possible effect at night on IR cameras only. |
| **CV Dazzle makeup / hairstyles** | **1/5** | ~$20 | Legal | Designed against Viola-Jones. The artist himself says the patterns "are not designed to work, nor have they been tested against" other algorithms. https://adam.harvey.studio/cvdazzle/ ; https://harvey.studio/hyperface . Deep detectors find faces despite occlusion: https://ar5iv.labs.arxiv.org/html/1608.02128 | Art project. Extremely conspicuous to humans. |
| **Adversarial clothing / patches (Adversarial T-shirt, UMD "Invisibility Cloak," Cap_able)** | **1/5** | $50–$300 (Cap_able ~$246 reported) | Legal | Adversarial T-shirt: 57% physical success vs **YOLOv2 only**. https://arxiv.org/abs/1910.11099 . UMD: patterns trained per detector, physical clothing weaker than digital. https://arxiv.org/abs/1910.14667 . Cap_able: about 60% (or "60–90%") vs YOLO, self-reported. https://therecord.media/facial-recognitions-latest-foe-italian-knitwear/ | Model-specific, sensitive to angle and lighting, and targets *person detection*, not face ID. Patterned clothing is also a great re-ID feature. |
| **Umbrella** | **2/5** situational | ~$15 | Legal | Hong Kong 2019: used to block CCTV and shield faces. https://reason.com/2019/08/09/hong-kong-protesters-use-umbrellas-lasers-and-respirators-to-evade-surveillance-and-teargas | Works against overhead cameras in a moment, socially normal in rain. **Do not use lasers on cameras**: risk of eye injury and criminal charges (Hong Kong reporting). |
| **Changing outer layers / silhouette (re-ID and gait)** | **3/5** vs re-ID; **2/5** vs gait | Cost of a spare jacket | Legal | Cloth-change re-ID falls from ~99% to ~61–65% rank-1 on PRCC. https://arxiv.org/pdf/2501.05851 . Gait accuracy drops when a coat is worn (95.0% → 70.4% GaitSet). https://arxiv.org/abs/1811.06186v4 | Change *out of view* of cameras. Shoes, bag and gait remain links. |

**Honest caveats for the guide:**
1. **A masked person is more conspicuous.** You draw human attention, and in Nassau County or Virginia, legal attention. Re-ID can then follow your outfit until you unmask (car, transit, home doorbell). Masking only buys anonymity if the whole chain is broken.
2. **Face is only one identifier.** Phones, license plates (Flock), transit cards and payment usually identify you more cheaply. Masking without fixing those is theater. Cross-reference the phone and vehicle layers.
3. **Adversarial attacks are tuned to one model.** You cannot know what model is behind a given camera, and vendors retrain.

---

## 3. Legal notes (not legal advice)

### 3.1 New York
- **The old anti-mask law (Penal Law 240.35(4)) was repealed** effective 2020-06-13 (L 2020 ch 98). https://askalawlibrarian.nycourts.gov/legalresearch/faq/410210
- **FY2026 budget (signed 2025-05-09):**
  - A new **Class B misdemeanor** for wearing a mask to conceal identity while committing, or fleeing from, a **Class A misdemeanor or higher**. It can only be charged together with that underlying crime. https://www.governor.ny.gov/news/governor-hochul-signs-legislation-fight-crime-and-keep-new-yorkers-safe-part-fy-2026-budget ; https://www.amny.com/news/hochul-lawmakers-public-mask-restrictions-budget-2025/
  - The proposed standalone **"masked harassment" crime was DROPPED** from the final deal. https://prismreports.org/2025/05/05/new-york-mask-ban-crime/ . Standalone bills (S3070/A3133 masked harassment, S723 deceptive mask, S6746 protest concealment) were introduced; no enactment found. https://www.nysenate.gov/legislation/bills/2025/A3133
  - It is **Penal Law §205.35, "evading arrest by concealment of identity"**: wearing a mask or face covering, or otherwise obscuring your face, "for no legitimate purpose with the intent to prevent their identification, apprehension, or arrest," while committing or immediately fleeing a felony or Class A misdemeanor. Class B misdemeanor. amNY calls it "not an outright ban on masks." https://www.nysenate.gov/legislation/laws/PEN/205.35 ; https://newyork.public.law/laws/n.y._penal_law_section_205.35 [V, 2026-12-25]
- **2026:** NY banned masks for **law enforcement** (state, local, federal) when interacting with the public, signed in late May 2026. DHS says it won't comply, and litigation is expected. https://news.bloomberglaw.com/new-york-brief/ny-bans-masked-ice-agents-limits-local-immigration-cooperation ; https://governor.ny.gov/news/icymi-governor-hochul-and-attorney-general-james-sue-defend-new-community-safety-laws
- **Nassau County "Mask Transparency Act" (2024):** a misdemeanor to wear a face covering in public to conceal identity, with health and religious exceptions. A federal ADA/constitutional challenge was **dismissed** in September 2024 for lack of standing, because of the exemptions. https://clearinghouse.net/case/45726/ (the earlier AP/ABC News link is dead with no archive) . NYCLU know-your-rights: https://www.nyclu.org/resources/know-your-rights/your-rights-to-wear-a-mask-in-public-in-nassau-county . **No later ruling found; treat the ban as in force.**
- **NYC biometric law (Admin Code §22-1201 et seq., 2021):**
  - Retailers, food and drink businesses, and venues that collect biometrics must post signage at entrances. Selling biometric data is banned.
  - There is a private right of action: $500 per signage violation (after a 30-day cure notice), and $500 or $5,000 for sale violations.
  - Government agencies are exempt.
  - http://web.archive.org/web/20251016152128/https://www.troutman.com/insights/new-york-city-enacts-biometrics-law-for-food-and-drink-establishments-entertainment-venues-and-retail-stores/ (archived) ; https://ktslaw.com/en/blog/globalprivacy-and-cybersecuritylaw/2023/4/new-york-city-biometrics-law-has-teeth
  - The enforcing agency reportedly lacks enforcement power. https://www.cbsnews.com/newyork/news/wegmans-facial-recognition-software-new-york-city

### 3.2 California
- **Penal Code §185:** a misdemeanor to wear a mask or disguise to evade "discovery, recognition, or identification in the commission of any public offense," or to escape after a charge, arrest or conviction. Simply wearing a mask is **legal**. The broader old PC 650a was struck down in *Ghafari v. Municipal Court* (1978). https://california.public.law/codes/penal_code_section_185 ; https://www.shouselaw.com/ca/defense/penal-code/185/
- **SB 627 "No Secret Police Act" (2025, PC 185.5):** applies to **officers**, not the public. A federal judge (C.D. Cal., Snyder) **preliminarily enjoined the mask ban as applied to federal agents**, because it exempted state officers and so discriminated against federal ones. The companion SB 805 ID law survived. https://www.cbsnews.com/news/judge-blocks-californias-ban-on-federal-agents-wearing-masks ; https://laist.com/news/judge-temporarily-blocks-california-ban-on-masked-federal-immigration-agents . Unconfirmed: a 9th Circuit administrative injunction against SB 805 reported in February 2026, and the current appeal status. None of this changes the public's position under PC 185.
- **CCPA/CPRA:** biometric data processed to identify you is "sensitive personal information." You have the right to know, delete (§1798.105) and limit use (§1798.121). https://oag.ca.gov/privacy/ccpa ; statute: https://cppa.ca.gov/regulations/pdf/20260101_ccpa_statute.pdf
- **San Francisco (2019):** bans city agencies, including police, from using FR. It does not cover private or federal use. Amended in December 2019 to allow Face ID devices. https://techcrunch.com/2019/05/14/san-francisco-facial-recognition-ban/amp/ ; https://www.engadget.com/2019-12-22-san-francisco-amends-facial-recognition-ban-to-allow-iphones.html

### 3.3 Other states
- **North Carolina (S.L. 2024-16, HB 237):**
  - Narrowed the health exception to "medical or surgical grade" masks.
  - Added a sentencing enhancement for masking to conceal identity during a crime.
  - Requires removal on officer request in some circumstances.
  - https://canons.sog.unc.edu/blog/2024/05/16/wearing-medical-masks-in-public/ ; https://lrs.sog.unc.edu/billsum/h-237-2023-2024-2
- **Georgia (O.C.G.A. §16-11-38):** a misdemeanor to wear a mask concealing identity in public. Narrowed in *State v. Miller* (1990) to masking where the wearer knows or should know it causes reasonable fear of intimidation or violence. Has holiday, theatrical and safety exceptions. https://law.justia.com/codes/georgia/2022/title-16/chapter-11/article-2/section-16-11-38 ; https://law.justia.com/cases/georgia/supreme-court/1990/s90a1172-1.html
- **Virginia (§18.2-422):** for anyone over 16, wearing a mask in public (or on private property without written consent) **with intent to conceal identity** is a **Class 6 felony**. https://law.lis.virginia.gov/vacode/title18.2/chapter9/section18.2-422/
  - The exceptions are narrow: traditional holiday costumes, protective masks for safety at work or in other activities, theater and masquerade balls, and medical masks **only "upon the advice of a licensed physician or osteopath" with an affidavit**, or under a Governor's emergency declaration that expressly waives the section. There is no general "I'm wearing it for my health" exception.
  - **2026 changes (HB 1482 / SB 352, 2026 cc. 1131–1132):** these added new §19.2-83.6:2, which bars **law-enforcement officers (including federal)** from wearing face coverings on duty. It has exceptions (N95 or surgical masks, hazards, SWAT, undercover units), requires a visible name or ID number, and makes violation a Class 1 misdemeanor unless the agency has a model-based policy. §18.2-422 now opens "Except as otherwise provided in § 19.2-83.6:2." Nothing in the fetched text changes the rule for the public. https://law.lis.virginia.gov/vacode/title19.2/chapter7/section19.2-83.6:2/
- **Alabama (§13A-11-9(a)(4)):** unconfirmed. Secondary sources describe it as banning masks in public (as a form of loitering), with exceptions such as holiday costumes and occupational gear, and they conflict. The official code site renders client-side and Justia returned 403, so the current text and penalty could not be checked. Do not publish specifics. https://manhattan.institute/article/model-legislation-to-modernize-anti-kkk-masking-laws-for-intimidating-protesters
- **State-by-state tracker** (advocacy source): https://thesicktimes.org/mask-bans-and-proposed-bans-by-state/

### 3.4 Biometric privacy laws that give you leverage
- **Illinois BIPA.** Requires written consent before collecting biometrics, and has a private right of action ($1,000 negligent / $5,000 reckless). A 2024 amendment (SB 2979) made damages per person, not per scan. https://shrm.org/topics-tools/employment-law-compliance/illinois-governor-signs-bipa-amendment-into-law
- **Texas CUBI.** Enforced only by the Attorney General. Meta paid $1.4B in 2024 over Tag Suggestions. https://www.texasattorneygeneral.gov/news/releases/attorney-general-ken-paxton-secures-14-billion-settlement-meta-over-its-unauthorized-capture . Google paid $1.375B in 2025, a settlement that included facial data claims. https://news.bloomberglaw.com/business-and-practice/google-7
- **Portland, OR.** Bans *private entities* from using FR in places of public accommodation (effective 2021-01-01). There is a private right of action: damages or $1,000/day. https://www.portland.gov/code/34/10 ; https://www.hunton.com/privacy-and-cybersecurity-law-blog/2020/09/10/portland-oregon-becomes-first-jurisdiction-in-u-s-to-ban-the-commercial-use-of-facial-recognition-technology/
- **These laws visibly change products.** Ring's Familiar Faces is not offered in IL, TX or Portland. https://techcrunch.com/2025/12/09/amazons-ring-rolls-out-controversial-ai-powered-facial-recognition-feature-to-video-doorbells

---

## 4. Opt-outs (how-to)

- **Clearview AI**
  - Requests go through https://www.clearview.ai/privacy-and-requests (OneTrust webforms; the old /privacy/requests URL no longer works). The live page (checked 2026-12-12 and 2026-12-25) lists **CA, CO, CT, DE, IA, KY, MN, MT, NE, NH, UT and VA**, plus an **Illinois opt-out from search results**. https://www.clearview.ai/privacy-and-requests
    - CA gets access, delete, do-not-sell/share, correct and limit sensitive PI.
    - VA and the other listed states get access, delete, do-not-sell, correct and opt-out of profiling, plus appeal (UT has no profiling opt-out or appeal).
    - Illinois privacy contact: privacy-requests@clearview.ai.
  - California route via the data broker registry: https://oag.ca.gov/data-broker/registration/185841
  - Illinois: required by the ACLU settlement. https://aclu.org/press-releases/big-win-settlement-ensures-clearview-ai-complies-with-groundbreaking-illinois
  - Residents of other states: email privacy@clearview.ai (some guides list privacy-requests@). Clearview has no legal duty to comply. https://joindeleteme.com/opt-out-guides/clearview-ai-opt-out-guide/
  - You must submit a headshot. Opting out may not be permanent, because Clearview re-scrapes.
- **PimEyes**
  - Free opt-out form: https://pimeyes.com/en/opt-out-request-form . It needs a face photo plus an ID, with everything blurred except the face.
  - Submit one request per photo, and use several angles.
  - Removal from PimEyes results does not remove the source image or affect other engines.
  - Cook County State's Attorney guidance: https://www.cookcountystatesattorney.org/sites/g/files/ywwepo351/files/document/file/2024-09/pimeyesconsumeralertv4onepager.pdf
- **FaceCheck.ID.** Search your own face, then use "Remove My Photos" and verify with a selfie or ID. It is said to be free. https://www.stork.ai/blog/remove-your-face-from-face-search-engines-2026.md **[secondary source]**
- **TSA.** Tell the officer at the podium that you decline the photo. They should do a manual ID check with no penalty and no loss of place in line. https://tsa.gov/news/press/factsheets/facial-recognition-technology
- **CBP (US citizens only).**
  - At entry or exit gates, tell the CBP officer or airline agent that you opt out and request a manual document check. You must still show your passport.
  - Signage is often missing, and agents sometimes wrongly say the photo is mandatory.
  - Non-citizens: mandatory photos under the 2025 final rule.
  - https://www.cbp.gov/about/congressional-resources/testimony/statement-record-assessing-cbps-use-facial-recognition-technology ; https://mwg.aaa.com/via/travel-tips/airport-biometric-screening ; https://www.federalregister.gov/documents/2025/10/27/2025-19655/collection-of-biometric-data-from-aliens-upon-entry-to-and-departure-from-the-united-states
- **Ring (as a camera owner).** Turn off Familiar Faces and decline Community Requests. Neither protects you from *other people's* cameras.
- **CA residents.** Send CCPA "limit use of sensitive PI" and deletion requests to retailers that run FR.

---

## 5. Verification log (2026-12-12)

Web search was unavailable in this pass, so checks used direct fetches of primary sources only.

**Confirmed**
- Clearview opt-out states (live page).
- Virginia §18.2-422 text and penalty.
- Virginia SB 352 / HB 1482 (2026): an officer mask ban in §19.2-83.6:2, not a change for the public.
- FTC Rite Aid stipulated order dated 8 Mar 2024 on the FTC case page (E.D. Pa. 2:23-cv-5023).
- Reflectacles vendor claims; Ghost price $208.

**Corrected**
- Clearview state list now includes **VA**.
- The Virginia medical exception is narrow (physician advice plus affidavit), not a general health exception. The mask rows in the §2 table were updated to flag this. **Ratings are unchanged; the legality text changed.**
- Reflectacles price changed from "~$150+" to $208.

**Hedged as unconfirmed**
- Alabama §13A-11-9 text.
- 9th Cir. SB 805 status.
- Whether the Rite Aid order binds asset buyers.

**Refresh 2026-12-25**
- Rite Aid closed all stores in October 2025 (second bankruptcy); §1 updated.
- Ring Familiar Faces class action (June 2026): no ruling found; opt-in framing clarified.
- Edmonton pilot: still no published outcome.
- Dead links replaced with archive.org snapshots (S.T.O.P., Troutman, Edmonton release, FTC Rite Aid case page); dead ABC News link dropped; Clearview request URL corrected.
- NY 2025 mask offense: resolved as Penal Law §205.35 (evading arrest by concealment of identity, Class B misdemeanor); text quoted in §3.

**Still open**
- NIST FRTE current best FNIR, and any physical-mask or combined-occlusion data.
- Independent Reflectacles test.
- Clearview database size.
- Georgia penalty.
- Edmonton pilot outcome and US body-cam FR.
- Physical adversarial attacks on face recognition (Sharif 2016, AdvHat).
