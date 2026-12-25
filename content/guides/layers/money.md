# Ghost Kit research notes: Money & Identity layer

Researched 2026-12-12, refreshed 2026-12-25. US focus, with California legal notes. Every claim has a source. Where a source is secondary, advocacy-driven, or a vendor, the note says so. Items marked "unconfirmed" still need a primary-source check before publication (see the verification log in §5).

> **Ground rule for the guide:** every technique below is legal. The guide does not cover, and must not cover, structuring, false identities, fake documents, or lying on government, bank, KYC, or credit forms. Section 3 explains where the legal lines are so readers stay on the right side of them.

---

## 0. The honest bottom line

- **Your financial identity is the hardest layer to hide, by design.** Banks, card networks, and money transmitters are legally required to know who you are (KYC/CIP) and to report on you (BSA: CTRs and SARs). No legal consumer tool switches that off. Everything here reduces *commercial* exposure: data brokers, marketers, people-search sites, and the data that government agencies *buy* from them. None of it protects you from a subpoena or a 314(a) request served on your bank.
- **The highest-value, lowest-cost moves are boring:** freeze credit at every bureau (including the obscure ones), use California DROP if you live there, turn on Global Privacy Control, make your P2P apps private, and stop handing your real email and phone number to every merchant.
- **Paid removal services work partially at best.** Manual opt-outs beat most of them in the only independent test (Consumer Reports, 2024).

---

## 1. Threat model: who has your money and identity data

### 1.1 Card transaction data (networks and banks)
- **Mastercard** sells "aggregated and anonymized" transaction insights. According to US PIRG, Mastercard advertises access to more than 125 billion purchase transactions across its data products, sold through its Data & Services division and third-party data marketplaces. Mastercard says it does not sell personal cardholder data for marketing, location tracking, or targeted ads. The FTC sent Mastercard and seven other firms 6(b) orders about "surveillance pricing." Sources: https://pirg.org/updates/ftc-orders-mastercard-to-answer-questions-about-its-data-collection-monetization-practices/ ; https://www.cbsnews.com/news/mastercard-credit-card-customer-data-sold
- **Visa**, per Marketing Brew as cited by CBS, sold cardholder data for a time and shut down that private data-selling operation in 2021. https://www.cbsnews.com/news/mastercard-credit-card-customer-data-sold
- **Your own bank monetizes your spending.** Chase Media Solutions launched in April 2024. It lets brands target Chase customers based on their transaction history, through cash-back offers inside Chase's own app and site. Chase says it does not share PII with advertisers. Critics point out that no opt-out was announced. https://www.bloomberg.com/news/articles/2024-04-03/jpmorgan-is-creating-an-advertising-agency-based-on-credit-card-data ; https://www.chase.com/mediasolutions/home.html
- **Gramm-Leach-Bliley (GLBA) gives only a narrow opt-out.** You can opt out of your bank sharing nonpublic personal information with *nonaffiliated* third parties. The opt-out does not cover affiliates, service providers, joint-marketing partners (16 CFR 313.13), or transaction processing (313.14–15). https://web.archive.org/web/20261207140415/https://www.ftc.gov/business-guidance/resources/how-comply-privacy-consumer-financial-information-rule-gramm-leach-bliley-act (archived) ; https://www.govinfo.gov/content/pkg/CFR-2023-title16-vol1/pdf/CFR-2023-title16-vol1-part313.pdf

### 1.2 Government financial surveillance (Bank Secrecy Act)
- **CTRs (Currency Transaction Reports):** banks file one automatically for cash transactions over $10,000 in a business day. Multiple cash transactions are aggregated (31 CFR 1010.311, 1010.313). FinCEN logged about **20.5 million CTRs in FY2024**. https://www.law.cornell.edu/cfr/text/31/1010.311 ; https://web.archive.org/web/20250804184245/https://www.fincen.gov/sites/default/files/shared/FinCEN-Infographic-Public-2025-508.pdf (archived)
- **SARs (Suspicious Activity Reports):** banks file these for suspicious transactions, generally at $5,000 and up for banks (31 CFR 1020.320). Filing is confidential and the customer is never told. There were about **4.7 million SARs in FY2024**, roughly 12,870 a day. https://www.law.cornell.edu/cfr/text/31/1020.320 ; https://www.cato.org/blog/reporting-fincens-suspicious-activity-again
- **314(a):** law enforcement agencies (federal, state, local, and some foreign) send names through FinCEN. Every two weeks, FinCEN pushes the lists to thousands of financial institutions, which must search their records for matching accounts and transactions and may not tell the customer. 31 CFR 1010.520. https://www.fincen.gov/system/files/shared/314afactsheet.pdf
- **Implication:** cash deposits over $10k are reported whatever you do. Trying to avoid the report is itself the crime (see 3.5).

### 1.3 Data brokers and "investigative" databases (the ICE pipeline)
- **LexisNexis Accurint:** ICE signed a roughly $16.8M contract in 2021 after moving off Thomson Reuters CLEAR. Records later showed ICE ran millions of searches. https://theintercept.com/2021/04/02/ice-database-surveillance-lexisnexis/ ; https://techcrunch.com/2022/06/09/records-show-ice-uses-lexisnexis-to-check-millions-far-more-than-previously-thought/
- **Thomson Reuters CLEAR:** ICE paid about $20.6M for CLEAR from 2017 to 2021 (House Oversight). A 2026 LawNext investigation found that DHS still appears to reach CLEAR through a separate contract. 404 Media reported a planned DHS/ICE payment to Thomson Reuters of about $125M for database access tied to "fraud" investigations. https://oversightdemocrats.house.gov/news/press-releases/oversight-subcommittee-launches-investigation-into-sale-of-utility-customer-info ; https://www.lawnext.com/2026/04/the-legal-tech-giants-powering-ice-part-1-how-thomson-reuters-and-lexisnexis-helped-support-americas-immigration-surveillance-machine.html ; https://www.404media.co/ice-to-pay-thomson-reuters-125-million-to-find-voter-fraud/
- **TransUnion TLOxp:** marketed to law enforcement as covering more than 95% of the US population, with vehicle-location features. An ICE "support services" contract with TransUnion (about $1.1M potential, 2023–2028) was flagged by AFSC. Unconfirmed: the link to TLOxp is an inference from the contract's size (not checked on USAspending). https://investigate.afsc.org/node/2296
- **Purchased records go beyond finance.** The Airlines Reporting Corporation (owned by the major airlines) sold domestic flight records, including names, itineraries, and *payment/financial details*, to CBP and ICE through its Travel Intelligence Program. It reportedly told CBP not to reveal the source. https://www.404media.co/airlines-dont-want-you-to-know-they-sold-your-flight-data-to-dhs/?pubDate=20250612 ; https://www.eff.org/deeplinks/2025/07/data-brokers-are-selling-your-flight-information-cbp-and-ice
- **ITINs:** Sen. Wyden alleged that ICE was buying immigrants' tax identifiers from a broker. https://www.404media.co/ice-appears-to-be-buying-immigrants-tax-identifiers-from-a-data-broker/

### 1.4 Credit headers
- A "credit header" is the identifying block at the top of a credit file: name, address history, SSN, DOB, and phone. Bureaus sell it *outside* FCRA protections, and it feeds people-search sites and investigative databases. In December 2024 the CFPB proposed treating headers as consumer reports under FCRA. **The CFPB withdrew that proposal on May 15, 2025.** No federal fix is pending. https://www.govinfo.gov/content/pkg/FR-2025-05-15/html/2025-08644.htm ; https://epic.org/epic-condemns-cfpbs-withdrawal-of-proposed-rules-to-rein-in-data-brokers/
- Wyden has said bureaus keep selling header-like data obtained from banks. https://www.wyden.senate.gov/news/press-releases/wyden-urges-cfpb-to-protect-americans-privacy-and-stop-the-sale-of-personal-data-by-credit-agencies

### 1.5 Utility and telecom data (NCTUE)
- The National Consumer Telecom & Utilities Exchange is operated by Equifax and holds phone, utility, and pay-TV account histories. In 2021 the Washington Post reported that ICE accessed NCTUE header data through Thomson Reuters CLEAR. After pressure from Wyden, NCTUE said in December 2021 that it had ended licensing members' header data to third parties. Wyden noted that data received before that cutoff could still be in circulation. https://www.techdirt.com/2021/12/13/ice-loses-access-to-sensitive-utility-customer-records-following-pressure-senator-ron-wyden ; https://digital-release.thehill.com/policy/technology/584944-major-utilities-agree-to-stop-sharing-data-with-ice
- NCTUE is a separate file. **An Equifax freeze does not freeze NCTUE.** https://krebsonsecurity.com/2018/05/another-credit-freeze-target-nctue-com/ ; https://consumerfinance.gov/consumer-tools/credit-reports-and-scores/consumer-reporting-companies/companies-list/national-consumer-telecom-utilities-exchange

### 1.6 Retail loyalty programs and receipts
- **Kroger/84.51°:** American Economic Liberties Project says Kroger's data business brings in hundreds of millions of dollars a year (advocacy figure). In May 2025 Consumer Reports found that Kroger profiles include an "income predictor" and that data is shared with more than 50 companies. Kroger disputes the pricing claims. https://therecord.media/kroger-using-loyalty-program-to-sell-customer-data ; https://www.consumerreports.org/media-room/press-releases/2025/05/consumer-reports-investigation-uncovers-krogers-widespread-data-collection-of-loyalty-program-members-to-create-secret-shopper-profiles
- **Email receipts:** Google's account "Purchases" page has compiled purchase history parsed from Gmail receipts. Items could historically only be removed by deleting the email. Reports date from 2019. Unconfirmed: current (2026) behavior. https://www.digitaltrends.com/web/gmail-purchases-delete-data/ ; https://web.archive.org/web/20240422033006/https://www.buzzfeednews.com/article/katienotopoulos/gmail-google-tracks-online-shopping (archived)
- Many point-of-sale systems link a card number to your email for e-receipts, so a cash or card purchase can become an identified one.

### 1.7 P2P payment feeds
- **Venmo:** the FTC's 2018 settlement found that transactions were public by default and that the privacy settings misled users. Changing the default audience did not protect past transactions. The global public feed is gone, but friends lists and social feeds still leak a social graph unless you lock them down. https://web.archive.org/web/20260912180422/https://www.ftc.gov/system/files/documents/cases/1623102_c-4651_paypal_venmo_complaint_final.pdf (archived) ; https://cdt.org/insights/the-ftc-venmo-privacy-settlement-is-all-about-design/
- **Cash App:** $Cashtags are searchable, and sources disagree on feed defaults. Check Privacy & Security settings yourself. https://proton.me/blog/venmo-vs-cash-app-privacy

### 1.8 Crypto
- US exchanges and money transmitters are BSA-regulated MSBs, so KYC is mandatory. Blockchain analytics firms such as Chainalysis trace transparent chains like Bitcoin, and Bitcoin is pseudonymous, not anonymous. In 2020 the IRS paid Chainalysis and Integra FEC $625k each for Monero and Layer-2 tracing work. A leaked 2024 Chainalysis training video claimed limited Monero tracing, attributed to node metadata and user mistakes, not a break in the cryptography. The Monero community disputes it. https://decrypt.co/43451/irs-1-million-contracts-data-firms-crack-monero ; https://decrypt.co/248728/monero-expert-fact-checks-chainalysis-video-claiming-xmr-transactions-can-be-traced

### 1.9 Government buying data (the "purchase history" problem)
- **ODNI's 2022 report, declassified June 2023:** it says commercially available information on millions of Americans is openly for sale and that intelligence agencies buy it. It warns the data can be easily deanonymized, and it admits ODNI did not know which agencies were buying what. https://www.dni.gov/index.php/newsroom/press-releases/press-releases-2023/3701-dni-haines-statement-on-declassified-report-on-commercially-available-information ; https://techcrunch.com/2023/06/13/us-intelligence-report-purchase-americans-personal-data/ ; https://epic.org/odni-report-on-intelligence-agencies-data-purchases-underscores-urgency-of-reform/
- **Why this matters for the guide:** buying data generally sidesteps the warrant process. Cutting off the *commercial* supply chain (brokers, loyalty programs, header data) is the only lever an ordinary person has.

---

## 2. Countermeasures, with honest ratings

Effectiveness scale: 1 = token, 3 = meaningful partial, 5 = closes the gap for that threat. Ratings are against *commercial* collection unless noted.

### 2.1 Cash for everyday purchases — **3/5**, free, legal
- **What it stops:** no card-network record, no bank record of what you bought, and no purchase-history sale.
- **Limits:**
  - ATM withdrawals are logged and usually photographed.
  - Stores have cameras, and some use face recognition.
  - Loyalty cards and e-receipts re-identify you if you use them.
  - Cash deposits over $10k trigger a CTR.
  - Many merchants (airlines, hotels, rental cars, online shops) won't take cash.
- **Legal note:** withdrawing large amounts in irregular chunks to stay under $10k is **structuring**. Withdraw what you need and let the reports happen; they are routine (about 20.5M a year).

### 2.2 Prepaid and gift cards — **2/5** (store gift card bought with cash) / **1/5** (reloadable network card), low cost plus fees, legal
- **FinCEN prepaid access rule:** closed-loop cards (one retailer) holding $2,000 or less a day, and open-loop cards holding $1,000 or less a day with no reloads above that, fall outside "prepaid program" coverage. Sellers must verify ID for prepaid access over $10,000 a day. Reloadable GPR cards require registration/KYC. https://www.fincen.gov/resources/statutes-regulations/guidance/frequently-asked-questions-regarding-prepaid-access ; https://www.federalregister.gov/documents/2011/07/29/2011-19116/bank-secrecy-act-regulations-definitions-and-other-regulations-relating-to-prepaid-access
- **Honest take:**
  - A cash-bought store gift card is a reasonable way to buy online from that one store without a card trail. The merchant still gets your shipping address.
  - "Anonymous" Visa gift cards often fail online because of address checks, and many require registration.
  - Never give false registration information.
  - Gift cards are also a top scam vector.

### 2.3 Virtual cards (Privacy.com and bank-issued virtual numbers) — **2/5** against brokers and merchants, **0/5** against the government, $0–$25/mo, legal
- **Privacy.com:** requires identity verification (KYC) and a linked US bank checking account. You must be a US citizen or legal resident and 18 or older. https://privacy.com/
- **What it does well:**
  - Merchant-locked, single-use, or capped cards stop card-on-file breaches and unwanted renewals.
  - The merchant never sees your real card number.
- **What it doesn't do:**
  - Your bank and Privacy (and its issuing bank) see every transaction and merchant.
  - The merchant still gets your name, email, and shipping address unless you change them yourself.
- **Plans (pricing page, 2026-12-12):** Personal $0, Plus $5/mo, Pro $10/mo, Premium $25/mo. No plan lists custom cardholder names or merchant descriptors, so the guide should not claim those. https://privacy.com/pricing
- Never misstate identity during KYC.

### 2.4 Separate accounts and compartmentalization — **2/5**, free–low, legal
- **Pattern:**
  - A bills account (utilities, rent).
  - A "public" P2P account with a small balance.
  - A spending card for online merchants.
  - A main savings account that never touches merchants.
- This limits the blast radius of a breach, shrinks the data any one fintech sees, and keeps P2P exposure contained.
- It does nothing against a bank-wide 314(a) search, since every account sits under your SSN.

### 2.5 Privacy coins (Monero) — **3/5** on-chain privacy, **1/5** practical, legal to own in the US
- Monero hides sender, receiver, and amount on-chain.
- **Practical reality:**
  - Binance delisted Monero in February 2024 and OKX in January 2024. Kraken pulled it in the EEA in 2024. https://decrypt.co/218194/binance-finalizes-monero-delisting ; https://www.theblock.co/post/287801/kraken-delist-monero-ireland-belgium-convert-remaining-balances-bitcoin ; https://cryptoslate.com/privacy-tokens-reach-highest-delisting-rate-in-2024-kaiko/
  - Off-ramps to dollars almost always pass through a KYC'd exchange, which links the money to you.
  - Very few US merchants accept it.
  - Gains are taxable, so report them.
- **Legal note:** running an unregistered exchange business for others can make you an unlicensed money transmitter (18 USC 1960). Keep it to personal use only.
- **Honest take:** a niche tool for people with a specific need. It is not a practical everyday money layer.

### 2.6 Credit and specialty-report freezes — **4/5** against new-account fraud and pull-based lookups, **free**, legal
- Freezes are free by federal law at the three big bureaus (FCRA 605A(i), 15 USC 1681c-1).
- **Also freeze these** (each one is separate and free):
  - **Equifax, Experian, TransUnion** — https://consumer.ftc.gov/articles/what-know-about-credit-freezes-and-fraud-alerts
  - **Innovis** — https://www.innovis.com/personal/securityFreeze
  - **ChexSystems** (bank accounts) — https://www.experian.com/blogs/ask-experian/how-to-freeze-chexsystems-report
  - **NCTUE** (utility and telecom), 1-866-349-5355 — https://experian.com/blogs/ask-experian/how-to-freeze-and-unfreeze-nctue-report
  - **LexisNexis Risk Solutions** — https://consumerdisclosure.lexisnexis.com/freeze
- **Honest take:**
  - A freeze blocks access to *consumer reports* for new credit.
  - It does **not** stop header data, people-search sites, or law-enforcement products from using your identity data.
  - Thaw temporarily before applying for credit, a bank account, or utilities.

### 2.7 Prescreen opt-out — **2/5**, free, legal
- Use optoutprescreen.com or 1-888-5-OPT-OUT. You can opt out for five years online, or permanently by mailing a signed form. It stops bureau-sourced prescreened credit and insurance offers, which reduces mail and identity-theft risk. It does not stop other marketing. https://web.archive.org/web/20250823063255/https://consumer.ftc.gov/articles/prescreened-credit-insurance-offers (archived)

### 2.8 California DROP (Delete Act, SB 362) — **4/5 for California residents**, free, legal
- **Status as of December 2026:**
  - The consumer platform has been live since January 1, 2026.
  - **Since August 1, 2026, registered brokers must access DROP at least once every 45 days and process requests within 45 days of receipt, then re-delete matching data at least every 45 days** (Civ. Code 1798.99.86(c)–(d)). Deletion is ongoing, not a one-time event.
  - Brokers have up to 90 days to report status. https://privacy.ca.gov/drop/how-drop-works ; https://privacy.ca.gov/drop-for-data-brokers/
  - **From January 1, 2027, the cycle is 30 days, not 45.** AB 883 (signed September 27, 2026, ch. 507) makes brokers check DROP and process requests every 30 days. From July 1, 2027, election and court officials must also tell elected officials and judges they can use DROP. https://www.hunton.com/privacy-and-cybersecurity-law-blog/california-amends-data-broker-law
- **How to submit:**
  - Verify California residency through the CA Identity Gateway.
  - Provide name, DOB, and ZIP. Emails, phones, mobile ad IDs, connected-TV IDs, and VINs are optional and can be added.
  - You get an 8-digit DROP ID.
- **Possible outcomes:** Deleted / Exempted / Opted-out / Record not found / Pending.
- **What it doesn't cover:**
  - First-party data (businesses you deal with directly).
  - Publicly available data.
  - Data and entities outside the Act. The "data broker" definition excludes entities "to the extent" covered by **FCRA, GLBA, or the Insurance Information and Privacy Protection Act**, and HIPAA/CMIA-type processing exempt under §1798.146 ([1798.99.80](https://california.public.law/codes/civil_code_section_1798.99.80)). Brokers may also keep data needed for CCPA §1798.105(d) purposes or exempt under §§1798.145–.146, but only for those purposes ([1798.99.86(c)](https://california.public.law/codes/civil_code_section_1798.99.86)).
  - **Practical upshot:** DROP will not touch the credit bureaus' FCRA files or bank data. Use freezes (2.6) and GLBA opt-outs for those.
- **Uptake:** about 300,000 Californians signed up by June 2026. Unconfirmed (no source URL): EPIC's report of more than 500,000 by late August 2026. https://privacy.ca.gov/2026/06/privacy-momentum-builds-300000-californians-sign-up-for-drop-as-registered-data-brokers-hit-a-record-high/
- **Enforcement is real:**
  - **LocateSmarter**, August 11, 2026: the first joint CCPA and Delete Act action, with about $110k in fines plus the registration fee. The company had required partial SSNs to process opt-outs.
  - **Cybba**: $52,400 for failing to register. https://privacy.ca.gov/2026/08/calprivacy-brings-first-action-against-a-data-broker-under-both-the-ccpa-and-delete-act/ ; https://www.hunton.com/privacy-and-cybersecurity-law-blog/calprivacy-settles-with-two-data-brokers-over-registration-failures-and-privacy-violations
- **Honest take:** this is the single best data-broker tool in the US, but only for Californians and only for *registered* brokers. Unregistered and offshore people-search sites ignore it, so keep monitoring.
- **Data broker registry:** the public list of registered brokers is a useful target list for manual requests. https://privacy.ca.gov/data-brokers

### 2.9 Paid removal services (DeleteMe, Optery, EasyOptOuts, etc.) — **2/5 to 3/5**, $20–$250/yr, legal
- **The only independent test:** Consumer Reports and Tall Poppy, "Data Defense" (August 2024). They tested seven services against 13 people-search sites over four months.
  - Best results: Optery about 68% removal and EasyOptOuts about 65%. EasyOptOuts was also the cheapest, at $19.99/yr.
  - Most other services did much worse.
  - Manual opt-outs got about 70% of listings removed within a week.
  - CR called the services "largely ineffective." The sample was small and not statistically significant.
  - https://innovation.consumerreports.org/Data-Defense_-Evaluating-People-Search-Site-Removal-Services-.pdf ; https://advocacy.consumerreports.org/press_release/consumer-reports-evaluation-of-people-search-site-removal-services-finds-that-they-are-largely-ineffective/
- Optery disputes the methodology. That is a vendor rebuttal. https://www.optery.com/optery-statement-on-consumer-reports-people-search-removal-study/
- **Honest take:**
  - Do manual opt-outs for the big sites first.
  - Use DROP if you're in California.
  - Treat a cheap service such as EasyOptOuts or an Optery tier as maintenance against re-listing, not as a one-time fix.
  - None of these touch LexisNexis Accurint, CLEAR, or TLOxp law-enforcement products in any meaningful way.

### 2.10 Global Privacy Control (GPC) — **3/5** against web tracking and sale, free, legal
- **It is legally binding in California.** Under the CCPA regulations (11 CCR 7025), businesses that sell or share data must treat an opt-out preference signal as a valid opt-out of sale and sharing, including for a known logged-in consumer. https://law.cornell.edu/regulations/california/11-CCR-7025 The regulation text as fetched (operative 29 Mar 2023) says "opt-out preference signal" and does not name GPC. GPC is the main signal that meets it.
- **Enforcement:**
  - Honda: $632,500, CPPA, March 2025.
  - Todd Snyder: $345,178, CPPA, May 2025.
  - Healthline: $1.55M, AG, July 2025.
  - Tractor Supply: $1.35M.
  - A GPC sweep by CA, CO, and CT in September 2025. https://www.coblentzlaw.com/news/cppa-enforcement-actions-key-lessons-from-honda-todd-snyder-and-healthline/ ; https://www.goodwinlaw.com/en/insights/publications/2025/09/alerts-technology-dpc-multistate-privacy-enforcement-sweep
- **How to enable:** GPC is built into Brave, Firefox (setting), and DuckDuckGo, and is available as an extension.
- **Limits:** it covers sale and sharing only, not first-party collection. It does nothing in the physical world.

### 2.11 CCPA "delete" and "do not sell/share" requests (direct to businesses) — **3/5**, free, legal
- Californians have the rights to know, delete, correct, opt out of sale and sharing, and limit use of sensitive personal information. Businesses can't require excessive verification just to process an opt-out (see the Todd Snyder and LocateSmarter actions). https://cppa.ca.gov/regulations/pdf/ccpa_statute_eff_20260101.pdf
- **Priority targets:**
  - Your loyalty programs.
  - Your bank's marketing affiliates.
  - Your card issuer's "offers" program.
  - Retail media networks.
- **From January 1, 2027 (SB 923, ch. 482):** the deletion right covers data a business holds "from or about" you, including data it bought from third parties, not only what you gave it. Online-only businesses must offer a web form or portal for requests. https://natlawreview.com/article/california-closes-third-party-data-gap-ccpa-right-delete-what-sb-923-requires-whom
- Note that GLBA-covered data at banks is largely exempt from CCPA. Use the bank's GLBA opt-out form *and* any CCPA form for non-GLBA data.

### 2.12 Mail and receiving address — **3/5**, $10–$30/mo, legal
- **CMRA (private mailbox, e.g., a UPS Store or virtual mailbox):**
  - USPS Form 1583 requires two IDs, a photo ID plus an address ID. Utility bills and corporate IDs no longer count.
  - The form is filed with the CMRA and USPS, so the *government* knows. Your *public* address footprint shrinks. https://about.usps.com/forms/ps1583.pdf ; https://www.federalregister.gov/documents/2023/05/19/2023-10536/commercial-mail-receiving-agencies
  - Sophisticated people-search and investigative databases often flag CMRA addresses.
  - It is still worth using for shipping, subscriptions, and voter-adjacent paperwork where allowed.
- **Honest take:** a good way to keep your *home* address off new records. It doesn't remove addresses already sold.

### 2.13 California Safe at Home — **5/5 for eligible people**, free, legal
- **Eligible:**
  - Victims of domestic violence, sexual assault, stalking, human trafficking, child abduction, and elder or dependent-adult abuse.
  - Reproductive *and* gender-affirming health care providers, employees, volunteers, and patients. AB 82 (2025) added gender-affirming care and family members.
  - Public-entity employees and contractors who fear for their safety.
- **What it provides:** a substitute address that state and local agencies must accept, with confidential handling of certain records. Applicants must enroll through an enrolling agency, and the program is meant as part of a safety plan. https://www.sos.ca.gov/registries/safe-home ; https://www.sos.ca.gov/registries/safe-home/applicants-and-participants/reproductive-healthcare-applicants-and-participants
- **Honest take:** if you qualify, this is the strongest legal address tool available. Private companies aren't required to honor it.

### 2.14 LLC or trust ownership of property and vehicles — **2/5** (California) / **3/5** (paired with an anonymous-LLC state), $70–$800+/yr in California, legal
- **Corporate Transparency Act status:** a FinCEN interim final rule (March 26, 2025) exempted all *domestic* companies and US persons from BOI reporting. **FinCEN's final rule, issued 11 Aug 2026 and effective 14 Aug 2026, adopted that exemption.** Domestic companies need not file, US persons need not provide BOI, and US FinCEN ID holders need not update their information (https://www.fincen.gov/boi). Only foreign companies registered to do business in the US still report, and they don't report US-person company applicants. https://www.federalregister.gov/documents/2025/03/26/2025-05199/beneficial-ownership-information-reporting-requirement-revision-and-deadline-extension ; https://www.fincen.gov/news/news-releases/fincen-removes-beneficial-ownership-reporting-requirements-us-companies-and-us ; https://tax.thomsonreuters.com/news/domestic-entities-off-the-hook-for-beneficial-ownership-reporting-under-final-rule/
- **Limits on anonymity:**
  - California LLCs must file a Statement of Information that lists managers or members and an agent for service of process. California also charges the $800 minimum franchise tax. https://www.ftb.ca.gov/file/business/types/limited-liability-company/index.html ; https://www.sos.ca.gov/business-programs/business-entities/statements
  - Banks still KYC the beneficial owners. The FinCEN CDD rule (31 CFR 1010.230) still requires covered institutions to "identify the beneficial owner(s) of each legal entity customer at the time a new account is opened," and this is separate from CTA reporting. https://www.law.cornell.edu/cfr/text/31/1010.230 . Unconfirmed: any 2025–26 FinCEN exemptive relief on re-collection for each new account. The rule text as fetched still applies per new account.
  - Title insurance, lenders, and DMV records may still tie you to the asset.
  - A revocable living trust named something neutral, such as "the 123 Main Street Trust," keeps your name off the deed index in some counties. The trustee name may still appear.
- **Legal line:** an entity used for privacy is legal. An entity used to hide assets from creditors or courts, or to evade tax, is not. Consult a California attorney or CPA.

### 2.15 Name on utilities and accounts — **1/5**, legal only if truthful
- Utilities pull credit and report to NCTUE. You can't legally open a utility account under a false name or someone else's SSN. Legal options:
  - Put the account in the name of a household member who agrees to it.
  - Put it in a landlord-included arrangement.
  - Put it in the name of a *real* entity you own, if the utility allows.
  - Freeze NCTUE.

### 2.16 Loyalty cards — **3/5** (skip them) / **2/5** (opt out and delete), free, legal
- The best option is not to enroll, or to delete accounts with CCPA requests.
- Phone-number lookup at the register links your card to your phone. Decline it, or use a separate number (see 2.18).
- **Fake names on loyalty programs:** a loyalty sign-up is not a government or financial form. Using a nickname or pseudonym is generally not illegal absent fraud. That means no gaming referral bonuses, no multiple-account abuse, no age-restricted purchases, no pharmacy records, and nothing tied to payment cards in your real name. It may break the program's terms of service, so the risk is losing points. Because the card is usually linked to your payment card anyway, the privacy gain is small unless you pay cash. (Unconfirmed: this is a general-principle statement; no CA statute or case on point was found.)

### 2.17 Email aliases — **4/5** against cross-merchant linking, $0–$36/yr, legal
- **Options:**
  - Apple Hide My Email (iCloud+). https://support.apple.com/en-us/105078
  - SimpleLogin (Proton). https://simplelogin.io/
  - addy.io. https://addy.io/
- A unique alias per merchant breaks email-based identity matching, one of the main join keys brokers use. It also shows you who leaked your address, and you can kill an alias.
- Pair aliases with a non-Gmail inbox for receipts, or delete receipts, to avoid inbox-side purchase profiling (1.6).
- **Limit:** the alias provider knows the mapping, and a payment card or shipping address can re-link your identity.

### 2.18 Phone number privacy — **3/5**, $0–$15/mo, legal
- Your phone number is a universal identity key for brokers, loyalty programs, and two-factor codes.
- **Practices:**
  - Use a secondary number for merchants and loyalty programs, such as Google Voice. Google Voice is tied to a Google account, so weigh that.
  - Use a prepaid line as a second number. Many carriers now collect ID at activation.
  - Add a carrier port-out PIN or number lock.
- **Legal line:** don't give false subscriber information where the law requires accurate information, and don't use a secondary number to evade a court order or commit fraud.

---

## 3. Legal notes (US and California)

### 3.1 CCPA/CPRA (Cal. Civ. Code 1798.100 et seq.)
- Gives Californians the rights to know, delete, correct, opt out of sale and sharing, and limit sensitive personal information.
- Enforced by the CPPA (now branded "CalPrivacy") and the Attorney General.
- Opt-out preference signals such as GPC are mandatory to honor (11 CCR 7025).
- https://cppa.ca.gov/regulations/pdf/ccpa_statute_eff_20260101.pdf

### 3.2 Delete Act (SB 362, Civ. Code 1798.99.80 et seq.)
- Data brokers must register annually; the 2026 registration fee was $6,000.
- DROP processing began August 1, 2026, and brokers must check for new requests every 45 days, or every 30 days from January 1, 2027 (AB 883).
- Beginning January 1, 2028, and every three years after, brokers must undergo an independent third-party audit, provide it to CalPrivacy within five business days on request, and keep it for six years (Civ. Code 1798.99.86(e)). https://california.public.law/codes/civil_code_section_1798.99.86
- https://privacy.ca.gov/drop-for-data-brokers/ ; https://www.gov.ca.gov/2026/08/13/icymi-california-takes-historic-action-against-data-brokers/

### 3.3 California Constitution, Art. I, §1
- Lists "privacy" as an inalienable right. It is enforceable against private parties as well as government (*Hill v. NCAA*, 7 Cal.4th 1 (1994)). In practice it's hard to win on this alone; it is mostly a backstop.
- https://leginfo.legislature.ca.gov/faces/codes_displaySection.xhtml?lawCode=CONS&sectionNum=SEC.%201.&article=I

### 3.4 GLBA and FCRA
- **GLBA:** the bank-sharing opt-out covers only nonaffiliated third parties and has broad exceptions (see 1.1).
- **FCRA:** gives you free freezes, a free annual report from each bureau (annualcreditreport.com), dispute rights, and the prescreen opt-out. Credit headers are *not* treated as consumer reports, and the CFPB withdrew its fix in 2025.

### 3.5 Structuring (31 U.S.C. 5324) — what is illegal
- It is a federal crime to break up cash transactions, or to cause a bank to fail to file a CTR, **for the purpose of evading** the $10k reporting requirement. **It is a crime even if the money is completely legal.**
- **Penalties:** up to 5 years in prison, or up to 10 years if aggravated. Forfeiture is possible under 31 USC 5317.
- https://www.law.cornell.edu/uscode/text/31/5324
- After the IRS's 2012–2014 abuses, the Taxpayer First Act of 2019 (Pub. L. 116-25 §1201) limited IRS seizures in structuring cases to property from illegal sources, or cases with probable cause of other crimes. That limits forfeiture; the crime itself still exists. https://www.govinfo.gov/content/pkg/PLAW-116publ25/html/PLAW-116publ25.htm ; https://www.irs.gov/node/14204
- **Guidance for readers:**
  - Never ask a teller how to avoid a report.
  - Never split deposits or withdrawals to stay under $10k.
  - Just transact normally. A CTR is not an accusation.

### 3.6 False statements and identity
- **18 U.S.C. 1001:** false statements to any federal agency. https://www.law.cornell.edu/uscode/text/18/1001
- **18 U.S.C. 1014:** false statements on loan or credit applications to federally insured institutions. https://www.law.cornell.edu/uscode/text/18/1014
- **18 U.S.C. 1344:** bank fraud.
- **18 U.S.C. 1028:** identity-document fraud.
- **California Penal Code 529 / 530.5:** false personation and identity theft.
- **Bottom line:** use your true legal name and SSN on bank, KYC, credit, tax, DMV, USPS 1583, and any other government or financial form.

### 3.7 Alternate names: common-law name changes
- California preserves the common-law right to change your name by consistent use without a court order (Code Civ. Proc. 1279.5(a)). Exceptions apply, such as for registered sex offenders and people in custody.
- Others don't have to recognize the change. Practically, you need a court order to update the DMV, SSA, and passport records. https://law.justia.com/codes/california/code-ccp/part-3/title-8/section-1279-5/ ; https://www.oag.ca.gov/system/files/opinions/pdfs/00-205.pdf
- **Nicknames and pseudonyms in casual commerce** (a coffee-shop name, a newsletter sign-up) are generally lawful absent intent to defraud. (Unconfirmed: a general common-law principle; no CA case cite found yet.)
- Inconsistent names on financial forms are not allowed.
- Safe at Home participants can also use a confidential court name-change process (CCP 1277.5). https://www.sos.ca.gov/registries/safe-home/laws/confidential-name-change-law

### 3.8 Corporate Transparency Act
- Domestic companies and US persons are exempt from BOI reporting under the interim final rule (March 2025), made final on 11 Aug 2026 (effective 14 Aug 2026). https://www.fincen.gov/boi
- This can change with Congress or new rulemaking. Recheck before publishing.

---

## 4. Ratings table

| # | Countermeasure | Effectiveness (/5) | Cost | Legality |
|---|---|---|---|---|
| 1 | Cash for everyday purchases | 3 | Free | Legal (never structure) |
| 2 | Store gift card bought with cash | 2 | Face value | Legal |
| 3 | Reloadable/open-loop prepaid card | 1 | $3–$6 fees | Legal; KYC on reloadables |
| 4 | Virtual cards (Privacy.com etc.) | 2 (commercial) / 0 (gov) | $0–$25/mo | Legal; KYC'd, bank-linked |
| 5 | Separate accounts / compartmentalization | 2 | Free–low | Legal |
| 6 | Monero | 3 on-chain / 1 practical | Exchange fees | Legal to hold; tax owed; delisted widely |
| 7 | Credit freezes (3 bureaus + Innovis, ChexSystems, NCTUE, LexisNexis) | 4 (fraud) / 1 (brokers) | Free | Legal (FCRA) |
| 8 | Prescreen opt-out (optoutprescreen.com) | 2 | Free | Legal (FCRA) |
| 9 | California DROP (Delete Act) | 4 (CA residents) | Free | Legal; CA only |
| 10 | Manual people-search opt-outs | 3 | Free (time) | Legal |
| 11 | Paid removal services | 2–3 | $20–$250/yr | Legal |
| 12 | Global Privacy Control | 3 | Free | Legal; binding in CA |
| 13 | Direct CCPA delete/opt-out requests | 3 | Free | Legal |
| 14 | GLBA bank opt-out | 1 | Free | Legal |
| 15 | P2P apps set to private (Venmo/Cash App) | 3 (for that leak) | Free | Legal |
| 16 | CMRA private mailbox | 3 | $10–$30/mo | Legal (Form 1583, true ID) |
| 17 | California Safe at Home | 5 (if eligible) | Free | Legal; eligibility required |
| 18 | LLC/trust for property or vehicles | 2 (CA) / 3 (with anonymous-LLC state) | $70–$800+/yr | Legal; no creditor or tax evasion |
| 19 | Utilities in another truthful name | 1 | Free | Legal only if truthful |
| 20 | Skip or delete loyalty programs | 3 | Lost discounts | Legal |
| 21 | Pseudonymous loyalty sign-up | 2 | Free | Generally legal absent fraud; ToS risk |
| 22 | Email aliases per merchant | 4 | $0–$36/yr | Legal |
| 23 | Secondary phone number for merchants | 3 | $0–$15/mo | Legal (true subscriber info) |
| 24 | Avoid email receipts / Gmail purchase parsing | 2 | Free | Legal |
| — | Structuring, fake IDs, false KYC | N/A | Prison | **ILLEGAL. Do not do it.** |

---

## 5. Verification log

**Refresh, 2026-12-25**
- AB 883 (ch. 507, 2026): the DROP cycle drops from 45 to 30 days on 2027-01-01 (Hunton; insideprivacy.com). The privacy.ca.gov how-it-works page still says 45 days, which is correct until then.
- SB 923 (ch. 482, signed 2026-09-27): CCPA deletion covers data "from or about" the consumer from 2027-01-01 (NatLawReview; insideprivacy.com).
- CTA final rule (domestic companies exempt) re-checked on fincen.gov/boi. Privacy.com plans ($0/$5/$10/$25) and Mullvad (€5, cash and Monero, 10% crypto discount) re-checked.
- Dead links replaced with archive.org snapshots: FinCEN FY2024 infographic, FTC GLBA guide, FTC Venmo complaint, FTC prescreen article. The FTC freeze article moved to consumer.ftc.gov.

**2026-12-12 pass**

Web search was unavailable in this pass, so checks used direct fetches of primary sources only.

**Confirmed**
- CTA: the final rule was issued 11 Aug 2026 and took effect 14 Aug 2026; domestic companies and US persons are exempt (fincen.gov/boi; Thomson Reuters).
- DROP: broker processing began 1 Aug 2026; brokers access DROP and process requests every 45 days; status reporting can take up to 90 days; required inputs are name, DOB and ZIP; the DROP ID is 8 digits; the five outcomes (privacy.ca.gov; Civ. Code 1798.99.86).
- Delete Act audits: every three years from 1 Jan 2028.
- Exclusions: FCRA, GLBA, IIPPA and §1798.146 (Civ. Code 1798.99.80).
- CDD rule: beneficial-owner identification at each new account is still in 31 CFR 1010.230.

**Corrected**
- Privacy.com cost runs $0–$25/mo, not $0–$10 (row 4 and §2.3). **The rating is unchanged.** The "custom name/descriptor" claim was removed because no plan lists it.
- GPC: 11 CCR 7025 does not name GPC (no 2026 amendment was found in the fetched text).
- "EPIC >500k DROP sign-ups" is now marked unconfirmed (no URL).

**Still open**
- TransUnion–ICE contract on USAspending.
- Google "Purchases" behavior in 2026.
- Kraken global Monero status; KuCoin.
- CA case cite on pseudonyms absent fraud.
- Any FinCEN 2025–26 CDD exemptive relief.
- DROP "live since 1 Jan 2026" launch date (not stated on the how-it-works page).
