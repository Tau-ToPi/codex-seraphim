/**
 * Codex Seraphim — Fælles Domænedata (codex-data.js)
 * Single Source of Truth for De 6 Alkymistiske Elementer, Hexic Harmony-skalaen
 * (666 Hz ↔ 111 Hz), De 13 Ærkeengle, 15-par vekselvirkningsmatricen og
 * Opus Magnum-faserne på tværs af alle faner.
 */
(function (global) {
  "use strict";

  var SCALE_NOTES = [
    { id: "A", symbol: "A", label: "A (111,00 Hz)", short: "A", hz: 111.00, ratioToA: "1 : 1 i forhold til A", role: "Grundrod (1 × 111 Hz · Sort / Jord)" },
    { id: "B", symbol: "B", label: "B (222,00 Hz)", short: "B", hz: 222.00, ratioToA: "2 : 1 i forhold til A", role: "Første Oktav (2 × 111 Hz · Orange / Ild)" },
    { id: "C", symbol: "C", label: "C (333,00 Hz)", short: "C", hz: 333.00, ratioToA: "3 : 1 i forhold til A", role: "Tredje Harmoniske / Ren Kvint over B (3 × 111 Hz · Hvid / Luft)" },
    { id: "D", symbol: "D", label: "D (444,00 Hz)", short: "D", hz: 444.00, ratioToA: "4 : 1 i forhold til A", role: "Anden Oktav (4 × 111 Hz · Blå / Vand)" },
    { id: "E", symbol: "E", label: "E (555,00 Hz)", short: "E", hz: 555.00, ratioToA: "5 : 1 i forhold til A", role: "Femte Harmoniske / Ren Stor Terts over D (5 × 111 Hz · Grøn / Æterisk)" },
    { id: "F", symbol: "F", label: "F (666,00 Hz)", short: "F", hz: 666.00, ratioToA: "6 : 1 i forhold til A", role: "Sjette Harmoniske / Serafisk Bro (6 × 111 Hz · Gul / Stemningen)" }
  ];

  var ELEMENT_IDS = ["ild", "jord", "luft", "vand", "stemning", "aeter"];

  var ELEMENTS = {
    ild: {
      id: "ild",
      name: "Orange (Ild)",
      shortName: "Ild",
      short: "Ild",
      note: "B",
      defaultNote: "B",
      hz: 222.00,
      swatchClass: "swatch-ild",
      colorToken: "--elem-ild",
      softToken: "--elem-ild-soft",
      color: "#e87736",
      rim: "#e87736",
      textCol: "#f3ece0",
      triaPrima: "Svovl — Sjælen, den brændende og aktive kraft",
      essence: "Drivkraft, passion, viljestyrke og den rensende intensitet fra alterets ild.",
      grounding: "Uden Sort (Jord) og Blå (Vand) brænder Ilden ukontrolleret ud i ren abstraktion. Ilden renser egoet, men har brug for jorden at virke på.",
      basePrinciple: "Drivkraft, vilje og rensende friktion",
      elevationEffect: "Når Ild ophøjes fra sin basisfrekvens, forvandles rå, brændende uro til ren skaberkraft og lysende vilje uden at fortære strukturen."
    },
    jord: {
      id: "jord",
      name: "Sort (Jord)",
      shortName: "Jord",
      short: "Jord",
      note: "A",
      defaultNote: "A",
      hz: 111.00,
      swatchClass: "swatch-jord",
      colorToken: "--elem-jord",
      edgeToken: "--elem-jord-edge",
      softToken: "--elem-jord-soft",
      color: "#141923",
      rim: "#7788a8",
      textCol: "#f3ece0",
      triaPrima: "Salt — Kroppen, den faste og materielle forankring",
      essence: "Det faste fundament, rå materie, stabilitet, fysisk forankring og modstand mod egoets oppustede alvor.",
      grounding: "Alt skaberværk og alle visioner hviler på Sort (Jord). Det er punktet hvor det højhellige møder det kropslige og rå uden falsk fromhed.",
      basePrinciple: "Fundament, rå materie og kropslig tyngde",
      elevationEffect: "Når Jord ophøjes fra sin basisfrekvens (f.eks. fra A 111 Hz mod F 666 Hz), bliver tung materie til et bærende tempelgulv, der kan rumme høj spænding."
    },
    luft: {
      id: "luft",
      name: "Hvid (Luft)",
      shortName: "Luft",
      short: "Luft",
      note: "C",
      defaultNote: "C",
      hz: 333.00,
      swatchClass: "swatch-luft",
      colorToken: "--elem-luft",
      softToken: "--elem-luft-soft",
      color: "#efeae0",
      rim: "#efeae0",
      textCol: "#090d16",
      triaPrima: "Kviksølv — Ånden, det flydende og forbindende tankeprincip",
      essence: "Intellektuel klarhed, tankestruktur, kosmiske vibrationer og profetisk skarphed.",
      grounding: "Luft uden Jord fordamper i ren teori. Når Luften forankres i Sort (Jord), bliver tankestruktur til skarp, handlekraftig indsigt.",
      basePrinciple: "Intellektuel klarhed, struktur og retning",
      elevationEffect: "Når Luft ophøjes fra sin basisfrekvens, samles spredte tanker til skarp geometrisk orden og klar resonans."
    },
    vand: {
      id: "vand",
      name: "Blå (Vand)",
      shortName: "Vand",
      short: "Vand",
      note: "D",
      defaultNote: "D",
      hz: 444.00,
      swatchClass: "swatch-vand",
      colorToken: "--elem-vand",
      softToken: "--elem-vand-soft",
      color: "#58a6eb",
      rim: "#58a6eb",
      textCol: "#f3ece0",
      triaPrima: "Kviksølv — Følelsesstrømmen, det ubevidste og opløsende medium",
      essence: "Følelsesmæssig dybde, intuition, det ubevidste minde og receptiv modtagelighed.",
      grounding: "Vandet vasker det urene væk i Albedo-fasen, men uden Jordens kar flyder intuitionen ud uden grænser.",
      basePrinciple: "Følelsesmæssig dybde, intuition og strømning",
      elevationEffect: "Når Vand ophøjes fra sin basisfrekvens, løftes bundne følelser og ubevidste mønstre til flydende intuition og rensende ro."
    },
    aeter: {
      id: "aeter",
      name: "Grøn (Æterisk)",
      shortName: "Æterisk",
      short: "Æterisk",
      note: "E",
      defaultNote: "E",
      hz: 555.00,
      swatchClass: "swatch-aeter",
      colorToken: "--elem-aeter",
      softToken: "--elem-aeter-soft",
      color: "#3ec488",
      rim: "#3ec488",
      textCol: "#090d16",
      triaPrima: "Quintessens — Den femte kraft, forbindelsen til det usagte",
      essence: "Ånden, højere bevidsthed, forbindelsen til det usagte og den hellige taushed.",
      grounding: "I Standard-opstillingen løfter Grøn (Æterisk) Ild og Luft op mod himlen; i den Inkarnerede rotation trækkes Grøn ned i Jord og Vand for at give ånden krop.",
      basePrinciple: "Ånden, det usagte og kosmisk helhed",
      elevationEffect: "Når Æterisk ophøjes fra sin basisfrekvens, bindes alle fem øvrige elementer sammen i en overordnet, helhedsskabende klangbro."
    },
    stemning: {
      id: "stemning",
      name: "Gul (Stemningen)",
      shortName: "Stemningen",
      short: "Stemning",
      note: "F",
      defaultNote: "F",
      hz: 666.00,
      swatchClass: "swatch-stemning",
      colorToken: "--elem-stemning",
      softToken: "--elem-stemning-soft",
      color: "#e5b84b",
      rim: "#e5b84b",
      textCol: "#090d16",
      triaPrima: "Athanor-atmosfæren — Rummet hvor forædlingen mærkes menneskeligt",
      essence: "Rummets atmosfære, livsnerven og den menneskelige oplevelse, der giver form.",
      grounding: "Stemningen er broen mellem det abstrakte og det levede. Uden nærvær bliver både mekanisk orden og åndelig opstigning kolde diagrammer.",
      basePrinciple: "Rummets atmosfære, nærvær og menneskelig form",
      elevationEffect: "Når Stemningen ophøjes fra sin basisfrekvens, forvandles flygtige indtryk til et varmt, samlende nærværsfelt mellem krop og ånd."
    }
  };

  var ANGELS = {
    "engle-01": { id: "engle-01", num: "I.01", short: "Mikael",     name: "Ærkeenglen Mikael (Michael)", element: "ild",      pillar: "Kosmisk Orden",      preferredGroup: "up",   preferredIdx: 2, img: "img/angels/engle-01.svg", essence: "Beskyttelse, styrke, mod, retfærdighed og kampen mod mørke og falskhed." },
    "engle-02": { id: "engle-02", num: "I.02", short: "Gabriel",    name: "Ærkeenglen Gabriel",          element: "luft",     pillar: "Åndelig Opstigning", preferredGroup: "up",   preferredIdx: 1, img: "img/angels/engle-02.svg", essence: "Guds budbringer, åbenbaring, klarhed i kommunikation og kreativ inspiration." },
    "engle-03": { id: "engle-03", num: "I.03", short: "Rafael",     name: "Ærkeenglen Rafael (Raphael)", element: "vand",     pillar: "Åndelig Opstigning", preferredGroup: "down", preferredIdx: 2, img: "img/angels/engle-03.svg", essence: "Helbreder og læge, fysisk og følelsesmæssig heling samt beskyttelse af rejsende." },
    "engle-04": { id: "engle-04", num: "I.04", short: "Uriel",      name: "Ærkeenglen Uriel",            element: "luft",     pillar: "Centrum · Hexagram", preferredGroup: "up",   preferredIdx: 1, img: "img/angels/engle-04.svg", essence: "Visdommens engel (\"Guds ild / Guds lys\"), intellektuel klarhed og indsigt i komplekse problemer." },
    "engle-05": { id: "engle-05", num: "I.05", short: "Jophiel",    name: "Ærkeenglen Jophiel",          element: "stemning", pillar: "Åndelig Opstigning", preferredGroup: "down", preferredIdx: 0, img: "img/angels/engle-05.svg", essence: "Skønhed, kunstnerisk inspiration, renselse af negative tanker og orden i kaos." },
    "engle-06": { id: "engle-06", num: "I.06", short: "Chamuel",    name: "Ærkeenglen Chamuel",          element: "stemning", pillar: "Centrum · Hexagram", preferredGroup: "down", preferredIdx: 0, img: "img/angels/engle-06.svg", essence: "Kærlighed, indre fred, hjerteåbning og afklaring af livsformål." },
    "engle-07": { id: "engle-07", num: "I.07", short: "Zadkiel",    name: "Ærkeenglen Zadkiel",          element: "vand",     pillar: "Centrum · Hexagram", preferredGroup: "down", preferredIdx: 2, img: "img/angels/engle-07.svg", essence: "Barmhjertighed, tilgivelse, følelsesmæssig forløsning og hukommelse." },
    "engle-08": { id: "engle-08", num: "I.08", short: "Metatron",   name: "Ærkeenglen Metatron",         element: "aeter",    pillar: "Åndelig Opstigning", preferredGroup: "up",   preferredIdx: 0, img: "img/angels/engle-08.svg", essence: "Vogter af Livets Træ, leder af serafkorpset, hellig geometri og åndelig opstigning." },
    "engle-09": { id: "engle-09", num: "I.09", short: "Sandalphon", name: "Ærkeenglen Sandalphon",       element: "jord",     pillar: "Åndelig Opstigning", preferredGroup: "down", preferredIdx: 1, img: "img/angels/engle-09.svg", essence: "Musikkens og bønnernes engel, bindeleddet mellem Sort (Jord) og himmel." },
    "engle-10": { id: "engle-10", num: "I.10", short: "Azrael",     name: "Ærkeenglen Azrael",           element: "jord",     pillar: "Centrum · Hexagram", preferredGroup: "down", preferredIdx: 1, img: "img/angels/engle-10.svg", essence: "Overgangens engel, sjælenes trøster og rolig ledsager gennem store livsskift." },
    "engle-11": { id: "engle-11", num: "I.11", short: "Raguel",     name: "Ærkeenglen Raguel",           element: "luft",     pillar: "Kosmisk Orden",      preferredGroup: "up",   preferredIdx: 1, img: "img/angels/engle-11.svg", essence: "Retfærdighed, konfliktløsning, kosmisk ligevægt og harmoni i relationer." },
    "engle-12": { id: "engle-12", num: "I.12", short: "Haniel",     name: "Ærkeenglen Haniel",           element: "vand",     pillar: "Åndelig Opstigning", preferredGroup: "down", preferredIdx: 2, img: "img/angels/engle-12.svg", essence: "Måne, intuition, ynde og forfinelse af den feminine følsomhed." },
    "engle-13": { id: "engle-13", num: "I.13", short: "Jeremiel",   name: "Ærkeenglen Jeremiel",         element: "aeter",    pillar: "Åndelig Opstigning", preferredGroup: "up",   preferredIdx: 0, img: "img/angels/engle-13.svg", essence: "Visioner, drømme, profetiske syner og barmhjertigt livs-eftersyn." }
  };

  var ANGEL_IDS = Object.keys(ANGELS);

  // Komplet 15-pars vekselvirkningsmatrice (C(6,2) = 15) + 1:1 selvforstærkning
  var PAIR_INTERACTIONS = {
    "ild|jord": "Ildens smedje møder Jordens materie: rå drivkraft hærdes til fysisk form, vilje og bæredygtig handling uden at brænde ud.",
    "ild|luft": "Ilden, der brænder af guddommelig intensitet, forenes med luftens intellektuelle klarhed til oplysning, intellektuel frihed og profetisk skarphed.",
    "ild|vand": "Vand (Blå) tempererer Ilden (Orange) uden at slukke den — dampende friktion forædles til dynamisk balance mellem passion og dyb intuition.",
    "aeter|ild": "Alterets rensende ild smelter sammen med det æteriske plan, så sindet bryder materielle lænker og nærmer sig den Transcendente Singularitet.",
    "ild|stemning": "Ildens intensitet farver rummets atmosfære og forvandler passiv stemning til ren, dynamisk handling og inspireret skaberevne.",
    "jord|luft": "Sort (Jord) forankrer Hvid (Luft), så skarp tankestruktur og kosmiske vibrationer forbliver rodfæstet i den konkrete virkelighed.",
    "jord|vand": "Jordens faste fundament møder vandets dybe intuition og forbinder rå materie med det ubevidste minde og følelsesmæssig transformation.",
    "aeter|jord": "Det æteriske plan trækkes direkte ned i materien og giver ånden en fysisk krop, ro og konkret manifestation (Inkarnation).",
    "jord|stemning": "Fysisk forankring møder øjeblikkets oplevelse, så flygtige indtryk bliver til stabil, jordnær tilstedeværelse i hverdagen.",
    "luft|vand": "Tanke og følelse mødes i Albedo-klarhed: luftens overblik skaber struktur i vandets dybe strømninger, så intuition kan artikuleres præcist.",
    "aeter|luft": "Luftens evne til at transmittere kosmiske vibrationer forenes med æterens helhedsforståelse til holistisk kosmologi og Gnosis.",
    "luft|stemning": "Luftens tankemæssige strukturer giver form, retning og sproglig præcision til rummets øjeblikkelige stemning.",
    "aeter|vand": "Følelseslivet smelter sammen med det æteriske plan og forædler emotionel dybde til ordløs, åndelig intuition.",
    "stemning|vand": "Vandets dybde smelter sammen med rummets atmosfære, skaber følelsesmæssig balance og fremkalder receptiv, nærværende visdom.",
    "aeter|stemning": "Stemningen (Gul) giver det Æteriske (Grøn) en følbar, menneskelig form — højere ånd bliver nærværende oplevelse."
  };

  var OPUS_PHASES = {
    nigredo: {
      id: "nigredo",
      numeral: "I",
      name: "Nigredo",
      danish: "Sortfarvning",
      law: "SOLVE · OPLØSNING & SKYGGEARBEJDE",
      subtitle: "Opløsning, skyggearbejde og egoets død i mørket",
      desc: "Den rå Prima Materia nedbrydes i Sort (Jord) og Blå (Vand). Egoets oppustede alvor og falske fromhed krakelerer i mødet med kødets og virkelighedens ufiltrerede friktion. Intet kan forædles, før den stivnede form er opløst."
    },
    albedo: {
      id: "albedo",
      numeral: "II",
      name: "Albedo",
      danish: "Hvidfarvning",
      law: "SEPARATIO · RENSELSE & KLARHED",
      subtitle: "Renselse, klarhed og vaskning af det urene",
      desc: "Hvid (Luft) og Blå (Vand) skyller støj og uklarhed bort. Tankestrukturen skærpes til profetisk klarhed, mens følelseslivet renses i kymatisk stilhed, så væsentligt skelnes fra uvæsentligt."
    },
    citrinitas: {
      id: "citrinitas",
      numeral: "III",
      name: "Citrinitas",
      danish: "Gulfarvning",
      law: "ILLUMINATIO · SOLENS GRY",
      subtitle: "Solens gry, bevidsthedens opvågning og visdommens lys",
      desc: "Gul (Stemningen) og Orange (Ild) antænder den indre sol. Rummets atmosfære vågner med livsnerve og skaberevne; bevidstheden ser sammenhængen mellem det indre syn og den ydre virkelighed."
    },
    rubedo: {
      id: "rubedo",
      numeral: "IV",
      name: "Rubedo",
      danish: "Rødfarvning",
      law: "COAGULA · CROCUS SOLIS & DET FORENEDE SEGL",
      subtitle: "Fuldendelsen, hvor ånd og materie forenes i en uforgængelig helhed",
      desc: "Det Store Værks højdepunkt under serafens øje: Alle seks elementer låses i dynamisk ligevægt uden at udslette hinanden. Det ophøjede slår rod forneden, og det forankrede forneden bærer lyset foroven."
    }
  };

  function getPairInteraction(aId, bId, emptyPrompt) {
    if (!aId || !bId || !ELEMENTS[aId] || !ELEMENTS[bId]) {
      return emptyPrompt || "Vælg to elementer for at fremskrive deres vekselvirkning og frekvenssamspil.";
    }
    if (aId === bId) {
      var el = ELEMENTS[aId];
      return "1:1 Unison Selvforstærkning (" + el.shortName + " + " + el.shortName + "): Elementet spejles i sig selv med 0 Hz svævning og fordobler sin resonansamplitude uden faseforskydning.";
    }
    var key = [aId, bId].sort().join("|");
    return PAIR_INTERACTIONS[key] || (ELEMENTS[aId].name + " og " + ELEMENTS[bId].name + " indgår i dynamisk vekselvirkning.");
  }

  global.CodexData = Object.freeze({
    SCALE_NOTES: SCALE_NOTES,
    ELEMENT_IDS: ELEMENT_IDS,
    ELEMENTS: ELEMENTS,
    ANGELS: ANGELS,
    ANGEL_IDS: ANGEL_IDS,
    PAIR_INTERACTIONS: PAIR_INTERACTIONS,
    OPUS_PHASES: OPUS_PHASES,
    getPairInteraction: getPairInteraction
  });
})(window);
