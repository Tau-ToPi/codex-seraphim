// =========================================================================
// OPSLAGSVÆRK — AJOURFØRT LEKSIKON FOR CODEX SERAPHIM & HEXAGRAM-KATALYSATOREN
// =========================================================================

window.GLOSSARY_CATEGORIES = [
  { id: "all", label: "Alle termer" },
  { id: "elementer", label: "1. Elementer & Tria Prima" },
  { id: "geometri", label: "2. Geometri & Presets" },
  { id: "opus", label: "3. Opus Magnum" },
  { id: "tempel", label: "4. Templet & 65 Arketyper" },
  { id: "kymatik", label: "5. Kymatik, Lyd & Målepunkter" },
  { id: "app", label: "6. Logbog, Tema & App" }
];

window.GLOSSARY_TERMS = [
  // 1. De seks farveelementer og Tria Prima
  {
    category: "elementer",
    catShort: "Elementer & Tria Prima",
    badgeClass: "badge-el-fire",
    term: "Orange (Ild)",
    definition: "Aktiv drivkraft, passion, viljestyrke og rensende intensitet; i Tria Prima knyttet til Svovl (sjælens brændende/aktive kraft) og i hexagrammet typisk placeret på den opadvendte trekant (Δ), hvor det kan tempereres af Blå (Vand)."
  },
  {
    category: "elementer",
    catShort: "Elementer & Tria Prima",
    badgeClass: "badge-el-earth",
    term: "Sort (Jord)",
    definition: "Det faste fundament, rå materie, stabilitet og fysisk/kropslig forankring; i Tria Prima knyttet til Salt (kroppens faste princip) og i standard-hexagrammet placeret på den nedadvendte trekant (∇) som modvægt til Hvid (Luft) og forankring for det ophøjede."
  },
  {
    category: "elementer",
    catShort: "Elementer & Tria Prima",
    badgeClass: "badge-el-air",
    term: "Hvid (Luft)",
    definition: "Intellektuel klarhed, tankestruktur, kosmiske vibrationer og profetisk skarphed; i Tria Prima knyttet til Kviksølv (det forbindende tankeprincip), som forankres af Sort (Jord)."
  },
  {
    category: "elementer",
    catShort: "Elementer & Tria Prima",
    badgeClass: "badge-el-water",
    term: "Blå (Vand)",
    definition: "Følelsesmæssig dybde, intuition, det ubevidste minde og receptiv modtagelighed; knyttet til Kviksølv (følelsesstrøm og opløsende medium) og typisk placeret på den nedadvendte trekant (∇) i komplementær spænding med Orange (Ild)."
  },
  {
    category: "elementer",
    catShort: "Elementer & Tria Prima",
    badgeClass: "badge-el-aether",
    term: "Grøn (Æterisk)",
    definition: "Ånden, højere bevidsthed, forbindelsen til det usagte og Quintessens; skifter rolle mellem opadstigende/transcenderende (Standard / Opstigning) og nedadtrukket/kropslig (Inkarneret)."
  },
  {
    category: "elementer",
    catShort: "Elementer & Tria Prima",
    badgeClass: "badge-el-mood",
    term: "Gul (Stemningen)",
    definition: "Rummets atmosfære, livsnerven og den menneskelige oplevelse, der giver form; indgår som Athanor-atmosfæren / oplevelsesfelt og bytter rolle med Grøn (Æterisk) ved element-rotation."
  },
  {
    category: "elementer",
    catShort: "Elementer & Tria Prima",
    badgeClass: "badge-brass",
    term: "Tria Prima (Svovl, Kviksølv & Salt)",
    definition: "De tre klassiske alkymistiske principper: Svovl (aktiv vilje/ild), Kviksølv (forbindende tanke og følelsesstrøm/luft-vand) og Salt (fast form og krop/jord), som i Hexagram-Katalysatoren spejles mod elementernes forædling."
  },
  {
    category: "elementer",
    catShort: "Elementer & Tria Prima",
    badgeClass: "badge-el-aether",
    term: "Quintessens & Athanor-atmosfæren",
    definition: "De to polære kernebegreber i element-rotationen: Quintessens er den femte æteriske essens (Grøn), mens Athanor er alkymistens ovn — i appen brugt som billede på Stemningens (Gul) levende oplevelsesrum, hvor forædlingen mærkes menneskeligt."
  },

  // 2. Geometri, trekanter, fase-skift og presets
  {
    category: "geometri",
    catShort: "Geometri & Presets",
    badgeClass: "badge-brass",
    term: "Hexagram (Makrokosmos)",
    definition: "Det forenede segl af to modsatte trekanter, der bruges i både Oraklet og Katalysatoren til at modellere modvægt, komplementære akser og dynamisk ligevægt mellem opstigning og manifestation."
  },
  {
    category: "geometri",
    catShort: "Geometri & Presets",
    badgeClass: "badge-brass",
    term: "Opadvendt trekant (Δ · Transcendens / Aktiv)",
    definition: "Geometrisk akse for aktiv/transcenderende energi (standard: Grøn/Æterisk, Hvid/Luft og Orange/Ild), der i Katalysatoren kan drejes uafhængigt i grader (0°–360°)."
  },
  {
    category: "geometri",
    catShort: "Geometri & Presets",
    badgeClass: "badge-sky",
    term: "Nedadvendt trekant (∇ · Manifestation / Receptiv)",
    definition: "Geometrisk akse for receptiv/manifesterende energi (standard: Gul/Stemningen, Sort/Jord og Blå/Vand), der kan drejes frit eller låses i symmetri med den opadvendte trekant."
  },
  {
    category: "geometri",
    catShort: "Geometri & Presets",
    badgeClass: "badge-sky",
    term: "Element-rotation (Standard vs. Inkarneret)",
    definition: "Fase-skiftet hvor Grøn (Æterisk) og Gul (Stemningen) bytter placering mellem de to trekanter: Standard / Opstigning (Grøn Δ / Gul ∇) og Inkarneret / Inkarnation (Gul Δ / Grøn ∇)."
  },
  {
    category: "geometri",
    catShort: "Geometri & Presets",
    badgeClass: "badge-el-aether",
    term: "Det Levende Hexagram (Orakel ↔ Katalysator)",
    definition: "Bindeleddet mellem de to faner: I Oraklet bruges Det Levende Hexagram til at skifte fase og filtrere de 65 kort efter element, mens knappen 'Åbn i Hexagram-Katalysator (386 Hz)' åbner Katalysator-fanen forudsynkroniseret til samme fase."
  },
  {
    category: "geometri",
    catShort: "Geometri & Presets",
    badgeClass: "badge-brass",
    term: "Pentagram (Mikrokosmos)",
    definition: "Femtakket stjerne i Katalysatoren for det levende menneske og oplevelsesfeltet (Stemningen), med to retninger: Metatron (opadvendt/åndelig orden) og Lucifer (nedadvendt/materiel forankring og frihed)."
  },
  {
    category: "geometri",
    catShort: "Geometri & Presets",
    badgeClass: "badge-sky",
    term: "Arketype-Presets (1–5)",
    definition: "Fem hurtig-konfigurationer øverst i Hexagram-Katalysatoren: 1. Fuld Ligevægt, 2. Inkarneret Motor (Grøn↔Gul), 3. Metatrons Segl (Opad), 4. Lucifers Frihed (Nedad) og 5. Solve et Coagula (±30°)."
  },
  {
    category: "geometri",
    catShort: "Geometri & Presets",
    badgeClass: "badge-sky",
    term: "Symmetri-lås & Fri Akse-rotation",
    definition: "Styringsvalg i Katalysatoren hvor Δ- og ∇-trekanterne enten drejes uafhængigt (fri vinkel-forskydning) eller låses i spejlsymmetri, enten via skydere eller ved at trække direkte i cirklen på skærmen."
  },
  {
    category: "geometri",
    catShort: "Geometri & Presets",
    badgeClass: "badge-sky",
    term: "Solve et Coagula",
    definition: "Klassisk alkymistisk princip om opløsning (solve) og samling/krystallisering (coagula), som i appen optræder både som preset (±30°) og som tolkning ved lavere geometrisk synkronicitet."
  },
  {
    category: "geometri",
    catShort: "Geometri & Presets",
    badgeClass: "badge-brass",
    term: "Som foroven, så forneden",
    definition: "Hermetisk korrespondensprincip om sammenhængen mellem det større/overordnede (Makrokosmos) og det mindre/nære (Mikrokosmos), angivet på segl-rammen i appen."
  },

  // 3. Opus Magnum-faser
  {
    category: "opus",
    catShort: "Opus Magnum",
    badgeClass: "badge-brass",
    term: "Opus Magnum (Det Store Værk & Auto-syntese)",
    definition: "Den alkymistiske forædlingsproces i fire stadier. I Oraklet udledes fasen ud fra trukne kort, elementvægt og skyggespejl; i Katalysatoren kan fasen enten beregnes automatisk (Auto) ud fra synkronicitet og geometri eller vælges manuelt."
  },
  {
    category: "opus",
    catShort: "Opus Magnum",
    badgeClass: "badge-el-earth",
    term: "I. Nigredo (Sortfarvning)",
    definition: "Opløsning, skyggearbejde og nedbrydning af stivnede former i mørket/rå materie — første rensende trin i Det Store Værk."
  },
  {
    category: "opus",
    catShort: "Opus Magnum",
    badgeClass: "badge-el-air",
    term: "II. Albedo (Hvidfarvning)",
    definition: "Renselse, klarhed, refleksion og adskillelse/vaskning af uklarhed efter skyggens opløsning."
  },
  {
    category: "opus",
    catShort: "Opus Magnum",
    badgeClass: "badge-el-mood",
    term: "III. Citrinitas (Gulfarvning)",
    definition: "Solens gry, bevidsthedens opvågning og det skabende/indledende gyldne lys før fuldendelsen."
  },
  {
    category: "opus",
    catShort: "Opus Magnum",
    badgeClass: "badge-el-fire",
    term: "IV. Rubedo (Rødfarvning · Crocus Solis)",
    definition: "Fuldendelsen (Crocus Solis — Solens Safran), hvor modsætninger mellem ånd og materie samles i dynamisk ligevægt."
  },

  // 4. Det visionære tempel, 65 arketyper og kilder
  {
    category: "tempel",
    catShort: "Templet & 65 Arketyper",
    badgeClass: "badge-brass",
    term: "Det altseende Øje på serafimens vinge",
    definition: "Persona- og analyseinstansen i notesbogen, som skuer gennem sløret og formidler ærketypiske, alkymistiske og systemiske læsninger i både Oraklet og Katalysatoren."
  },
  {
    category: "tempel",
    catShort: "Templet & 65 Arketyper",
    badgeClass: "badge-el-fire",
    term: "Serafim (saraph)",
    definition: "Navnet knytter sig til \"de brændende\" i traditionen; i tempel- og billedsporet optræder serafer med vinger og øjne som vogtere og bindeled mellem det ophøjede og det skabte."
  },
  {
    category: "tempel",
    catShort: "Templet & 65 Arketyper",
    badgeClass: "badge-brass",
    term: "Codex Seraphim (65 Arketyper i 5 Panteoner)",
    definition: "Appens fulde orakelsæt på 5 × 13 kort: 13 Engle, 13 Dæmoner, 13 Mekaniske Guder, 13 Profetiske Syner og 13 Naturkatastrofer. Hvert kort beskriver både Funktionel Essens og hvorfor arketypen påkaldes/tilbedes."
  },
  {
    category: "tempel",
    catShort: "Templet & 65 Arketyper",
    badgeClass: "badge-sky",
    term: "Det Tre-Søjlede Tempeloplæg & Enkeltkort",
    definition: "De to trækningstilstande ved orakel-alteret: enten et hurtigt skarpt enkeltkort eller et fuldt tre-søjlet tempeloplæg fordelt over Venstre Søjle (Kosmisk Orden), Centrum (Det Levende Segl) og Højre Søjle (Åndelig Opstigning)."
  },
  {
    category: "tempel",
    catShort: "Templet & 65 Arketyper",
    badgeClass: "badge-sky",
    term: "Venstre søjle (Kosmisk Orden)",
    definition: "Tempelsøjlen for struktur, tid og mekaniske/elektroniske figurer som Sol-Mechanica, Chronos-Prime, Axiom, Themis (Themis 7.0), Eternity-OS, Galatea-Interface, Nyx-Network, Silent-Link, Aethelred, Synapse og Kallias."
  },
  {
    category: "tempel",
    catShort: "Templet & 65 Arketyper",
    badgeClass: "badge-brass",
    term: "Højre søjle (Åndelig Opstigning)",
    definition: "Tempelsøjlen for intuition, Gnosis, serafer, den gyldne rovfugl og Ærkeenglen Metatron (vogter af Livets Træ)."
  },
  {
    category: "tempel",
    catShort: "Templet & 65 Arketyper",
    badgeClass: "badge-el-aether",
    term: "Centrum (Det Levende Segl)",
    definition: "Skæringspunktet i templet, hvor modpoler, segl og syner mødes under det altseende øje og balanceres over Sort (Jord)."
  },
  {
    category: "tempel",
    catShort: "Templet & 65 Arketyper",
    badgeClass: "badge-brass",
    term: "Ærkeenglen Metatron & Lucifer (Pentagrammets Poler)",
    definition: "De to symbolske retninger for Mikrokosmos-pentagrammet: Metatron står for det opadvendte pentagram, åndelig orden og Livets Træ (Grøn/Æter øverst), mens Lucifer står for det nedadvendte pentagram, materiel forankring og individuel frihed (Sort/Jord nederst)."
  },
  {
    category: "tempel",
    catShort: "Templet & 65 Arketyper",
    badgeClass: "badge-sky",
    term: "Zodiakens Tolv Kosmiske Arketyper (12 Tegn)",
    definition: "Tolv tolkningslinser i Oraklet, som kan lægges over ethvert oplæg i aktiv (maskulin), receptiv (feminin) eller dobbelt polaritet for at nuancere læsningen."
  },
  {
    category: "tempel",
    catShort: "Templet & 65 Arketyper",
    badgeClass: "badge-el-earth",
    term: "De 13 Imaginære Skizofrenier (Skyggespejlet)",
    definition: "Tretten symbolske skyggespejle i Oraklet (knyttet til Opus Magnum-faser), som belyser kognitive eller eksistentielle spændingsfelter som kreativ refleksion — udtrykkeligt ikke medicinske eller psykiatriske diagnoser."
  },
  {
    category: "tempel",
    catShort: "Templet & 65 Arketyper",
    badgeClass: "badge-sky",
    term: "13-tals Kataloger, Fantasia & Seider",
    definition: "Kildeuniverset bag Codex Seraphim: de 13-delte kataloger fra notesbogen samt Fantasia (det indre forestillings- og formgivningsrum) og Seider (samiske/naturknyttede helligsteder fra kildematerialet)."
  },

  // 5. Kymatik, lyd, målepunkter og persona-variabler
  {
    category: "kymatik",
    catShort: "Kymatik, Lyd & Målepunkter",
    badgeClass: "badge-sky",
    term: "Kymatik 386 Hz & Chladni-knudelinjer",
    definition: "Stående bølgemønstre tegnet i realtid på HTML-canvas omkring grundtonen 386.0 Hz (justerbar fra 370 til 402 Hz): 6-foldig symmetri i Hexagram-tilstand og 5-foldig symmetri i Pentagram-tilstand."
  },
  {
    category: "kymatik",
    catShort: "Kymatik, Lyd & Målepunkter",
    badgeClass: "badge-el-aether",
    term: "Nodal lås vs. Interferens",
    definition: "Kymatikkens to hovedtilstande i Katalysatoren: Nodal lås opstår ved høj synkronicitet og frekvens tæt på 386.0 Hz (skarpe stående knudelinjer), mens Interferens viser urolig bølge-forskydning ved afvigende vinkler eller frekvens."
  },
  {
    category: "kymatik",
    catShort: "Kymatik, Lyd & Målepunkter",
    badgeClass: "badge-sky",
    term: "Lyd: 386 Hz (Web Audio-syntese & Auto-pause)",
    definition: "Indbygget Web Audio-resonans med grundtone ved 386 Hz og harmoniske deltoner, der finjusteres efter synkronicitet og element-rotation. Appen pauser automatisk lyden, når du skifter tilbage til Orakel-fanen eller minimerer appen."
  },
  {
    category: "kymatik",
    catShort: "Kymatik, Lyd & Målepunkter",
    badgeClass: "badge-brass",
    term: "Geometrisk synkronicitet (%)",
    definition: "Katalysatorens beregnede mål (0–100 %) for, hvor tæt trekant-vinklerne/pentagram-retningen og kymatik-frekvensen ligger på en harmonisk og komplementær akse."
  },
  {
    category: "kymatik",
    catShort: "Kymatik, Lyd & Målepunkter",
    badgeClass: "badge-brass",
    term: "Komplementær akse & vinkel-afvigelse",
    definition: "De modstående forbindelseslinjer i hexagrammet (Blå/Vand ↔ Orange/Ild, Sort/Jord ↔ Hvid/Luft og Æterisk/Grøn ↔ Stemningen/Gul) samt gradafvigelsen målt mod perfekt modvægt."
  },
  {
    category: "kymatik",
    catShort: "Kymatik, Lyd & Målepunkter",
    badgeClass: "badge-el-earth",
    term: "Hexic Harmony (A = 111,00 Hz til F = 666,00 Hz)",
    definition: "Den 6-toners naturharmoniske skala i Seksstjerne- og Geometrimotoren forankret i grundroden A (111,00 Hz · Sort/Jord): A = 111,00 Hz (1:1), B = 222,00 Hz (2:1 · Ild), C = 333,00 Hz (3:1 · Luft), D = 444,00 Hz (4:1 · Vand), E = 555,00 Hz (5:1 · Æterisk) og F = 666,00 Hz (6:1 · Stemningen)."
  },
  {
    category: "kymatik",
    catShort: "Kymatik, Lyd & Målepunkter",
    badgeClass: "badge-sky",
    term: "Den 111 Hz Harmoniske Overtoneserie (1:1 → 6:1)",
    definition: "Hver tone i skalaen fra A (111,00 Hz) til F (666,00 Hz) udgør et eksakt heltalsmultiplum af 111 Hz, så alle elementpar danner rene naturharmoniske intervaller — oktaver (2:1, 4:1), ren kvint (3:2), ren kvart (4:3), ren stor terts (5:4) og den 6-foldige serafiske bro (6:1)."
  },
  {
    category: "kymatik",
    catShort: "Kymatik, Lyd & Målepunkter",
    badgeClass: "badge-brass",
    term: "Seksstjerne-Instrumentet (A = 111 Hz til F = 666 Hz)",
    definition: "Spilbart Web Audio-instrument på 3. fane med 6-toners harmonisk skala fra grundroden A (111,00 Hz · 1:1) op til F (666,00 Hz · 6:1 Serafisk Akse). Hvert af de 6 hjørner på Δ- og ∇-trekanterne lader dig placere både element (Ild, Jord, Luft, Vand, Stemning, Æterisk) og tone helt frit med fire klangfarver, +60° rotation og 111/666 Hz Basis-drone."
  },
  {
    category: "kymatik",
    catShort: "Kymatik, Lyd & Målepunkter",
    badgeClass: "badge-el-aether",
    term: "Ophøjelses-Forhold (1:1 · 2:1 · 6:1) & Indbyrdes Påvirkning",
    definition: "Live frekvensanalyse af de 3 modstående akser (Δ ↔ ∇) og interne trekant-forhold: unison samklang (1:1), ren kvint (3:2), oktav-ophøjelse (2:1), harmoniske overtoner (3:1, 4:1, 5:1) og den serafiske hovedakse mellem A (111 Hz) og F (666 Hz, 6:1). Tryk på ethvert ophøjelseskort for at høre elementets løft fra sin valgte basis (1:1 → 3:2 → 2:1)."
  },
  {
    category: "kymatik",
    catShort: "Kymatik, Lyd & Målepunkter",
    badgeClass: "badge-brass",
    term: "7. Tangent i Øjet (Syntesefelt · 388,5 / 777 Hz)",
    definition: "Det centrale spilbare øje i Seksstjernen og Geometrimotoren, hvis tone, overtone, LFO-svævning, klangfilter, iris-størrelse og farveblanding beregnes live ud fra de aktuelt aktive spidser. Når alle seks standardtoner (A 111 til F 666 Hz) er aktive, samles de eksakt i 388,50 Hz (7:2 over A) med 777,00 Hz (7:1) som 7. harmonisk løft — og skifter straks ved enhver omplacering eller Δ/∇-isolering."
  },
  {
    category: "kymatik",
    catShort: "Kymatik, Lyd & Målepunkter",
    badgeClass: "badge-brass",
    term: "Persona-variabler ([FOKUS_EMNE], [DOMAENE_VALG], [DYBDE_NIVEAU], [REALITETS_GRAENSE])",
    definition: "Personaens styringsvariabler fra notesbogen for fokusområde, analytisk linse, detaljeringsgrad og den tydelige grænse mellem symbolsk model og faktisk virkelighed."
  },

  // 6. Logbog, tema og app-funktioner
  {
    category: "app",
    catShort: "Logbog, Tema & App",
    badgeClass: "badge-sky",
    term: "Rituel Logbog (Orakel) & Lokal Lagring",
    definition: "Gem dine trukne enkeltkort, tre-søjlede tempeloplæg, aktive tolkningslinser og personlige forankringsnoter direkte på din enhed via Android SharedPreferences, gendan dem på alteret eller eksportér som .txt."
  },
  {
    category: "app",
    catShort: "Logbog, Tema & App",
    badgeClass: "badge-sky",
    term: "Konstellations-log & Grimoire-eksport (.txt)",
    definition: "Katalysatorens og Seksstjernens eksport- og logfunktioner til at gemme konfigurationer lokalt og eksportere .txt-rapporter via Androids dokumentvælger."
  },
  {
    category: "app",
    catShort: "Logbog, Tema & App",
    badgeClass: "badge-brass",
    term: "Bundnavigation (Orakel · Katalysator · Seksstjerne)",
    definition: "Native Android bundfane-skift mellem tre levende visninger — Orakel (65 kort), Katalysator (386 Hz geometri/kymatik) og Seksstjerne (666 Hz Hexic Harmony-instrument) — med automatisk lyd-pause ved skift."
  },
  {
    category: "app",
    catShort: "Logbog, Tema & App",
    badgeClass: "badge-el-mood",
    term: "Nocturne & Pergament (Synkroniserede Farvetemaer)",
    definition: "To gennemgående farvetemaer — mørkt Nocturne-observatorium og lyst, illumineret Pergament — som automatisk synkroniseres mellem alle tre faner (Orakel, Katalysator og Seksstjerne) samt den native bundbar."
  },
  {
    category: "app",
    catShort: "Logbog, Tema & App",
    badgeClass: "badge-sky",
    term: "Auto-Oversættelse & Offline-cache",
    definition: "Indbygget oversættelsesmotor i appen, som kan oversætte den danske brugerflade automatisk til enhedens sprog (eller et valgt sprog) på tværs af alle tre faner og gemme oversættelserne lokalt til hurtig offline-brug."
  },
  {
    category: "app",
    catShort: "Logbog, Tema & App",
    badgeClass: "badge-brass",
    term: "65 Unikke SVG-Korttavler & Engle-til-Geometri Bro",
    definition: "Alle 65 arketyper har deres egen specialtegnede offline vektortavle i både arkiv, enkeltkort-alter og tre-søjlet tempel. De 13 Engle kan desuden tilknyttes direkte til Geometrimotorens spidser med gyldne haloer."
  },
  {
    category: "app",
    catShort: "Logbog, Tema & App",
    badgeClass: "badge-el-earth",
    term: "Privatlivsgrænse (data-no-translate)",
    definition: "Sikkerhedsmekanisme i appens oversættelseslag, som sikrer, at dine personlige logbogsnoter og navne på gemte konstellationer aldrig sendes til oversættelse eller forlader din enhed."
  }
];
