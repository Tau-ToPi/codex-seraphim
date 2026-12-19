/**
 * Codex Seraphim — Fælles Web-kerne (codex-core.js)
 * Shared runtime utilities, bridge wrappers, HTML escaping, and acoustic math
 * used across Orakel (index.html), Geometrimotor (katalysator.html), and
 * Seksstjerne-Instrumentet (seksstjerne.html).
 */
(function (global) {
  "use strict";

  function escapeHtml(str) {
    return String(str == null ? "" : str)
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;");
  }

  function getApi() {
    return global.notebookAppApi || null;
  }

  function getSharedPrefs() {
    var api = getApi();
    if (api && typeof api.getSharedPrefs === "function") {
      try {
        var prefs = api.getSharedPrefs();
        if (prefs && typeof prefs === "object") {
          return {
            themeMode: prefs.themeMode === "parchment" ? "parchment" : "nocturne",
            languageMode: typeof prefs.languageMode === "string" && prefs.languageMode ? prefs.languageMode : "auto"
          };
        }
      } catch (err) {}
    }
    return { themeMode: "nocturne", languageMode: "auto" };
  }

  async function loadState() {
    var api = getApi();
    if (api && typeof api.getAppState === "function") {
      try {
        return await api.getAppState();
      } catch (err) {
        return null;
      }
    }
    return null;
  }

  async function saveState(payload) {
    var api = getApi();
    if (api && typeof api.setAppState === "function") {
      try {
        await api.setAppState(payload);
      } catch (err) {}
    }
  }

  function applyTheme(mode, notifyHost) {
    var normalized = mode === "parchment" ? "parchment" : "nocturne";
    if (global.document && global.document.documentElement) {
      global.document.documentElement.dataset.theme = normalized;
    }
    if (notifyHost) {
      var api = getApi();
      if (api && typeof api.setThemeMode === "function") {
        api.setThemeMode(normalized);
      }
    }
    return normalized;
  }

  function setLanguageMode(mode) {
    var normalized = mode || "auto";
    if (global.CodexAutoTranslate && typeof global.CodexAutoTranslate.setLanguageMode === "function") {
      global.CodexAutoTranslate.setLanguageMode(normalized);
    }
    var api = getApi();
    if (api && typeof api.setLanguageMode === "function") {
      api.setLanguageMode(normalized);
    }
    return normalized;
  }

  function openTab(tabName, phaseHint) {
    var api = getApi();
    if (api && typeof api.openTab === "function") {
      api.openTab(String(tabName || "oracle"), String(phaseHint || ""));
    }
  }

  function requestAudioFocus() {
    var api = getApi();
    if (api && typeof api.requestAudioFocus === "function") {
      api.requestAudioFocus();
    }
  }

  function abandonAudioFocus() {
    var api = getApi();
    if (api && typeof api.abandonAudioFocus === "function") {
      api.abandonAudioFocus();
    }
  }

  function performHaptic(type) {
    var api = getApi();
    if (api && typeof api.performHaptic === "function") {
      api.performHaptic(String(type || "tick"));
    }
  }

  function exportBackupJson(filename, payloadObj) {
    var api = getApi();
    var jsonText = typeof payloadObj === "string" ? payloadObj : JSON.stringify(payloadObj, null, 2);
    if (api && typeof api.exportBackupJson === "function") {
      api.exportBackupJson(filename || "codex-seraphim-backup.json", jsonText);
      return true;
    }
    return false;
  }

  function importBackupJson() {
    var api = getApi();
    if (api && typeof api.importBackupJson === "function") {
      api.importBackupJson();
      return true;
    }
    return false;
  }

  /**
   * Parses compact cross-tab spread hints emitted by Orakel:
   * e.g. "spread:ild,luft,vand|phase:incarnated|angel:engle-01"
   */
  function parseSpreadPhaseHint(hint) {
    if (typeof hint !== "string" || hint.indexOf("spread:") !== 0) return null;
    var parts = hint.split("|");
    var validEls = { ild: true, jord: true, luft: true, vand: true, aeter: true, stemning: true };
    var elements = [];
    var phase = "standard";
    var angel = "";
    for (var i = 0; i < parts.length; i++) {
      var seg = parts[i];
      if (seg.indexOf("spread:") === 0) {
        var rawEls = seg.slice(7).split(",");
        for (var j = 0; j < rawEls.length; j++) {
          var id = rawEls[j].trim();
          if (validEls[id]) elements.push(id);
        }
      } else if (seg.indexOf("phase:") === 0) {
        var p = seg.slice(6).trim();
        if (p === "incarnated" || p === "standard") phase = p;
      } else if (seg.indexOf("angel:") === 0) {
        angel = seg.slice(6).trim();
      }
    }
    return { elements: elements, phase: phase, angel: angel };
  }

  function notifyReady() {
    var api = getApi();
    if (api && typeof api.notifyAppReady === "function") {
      api.notifyAppReady();
    }
  }

  function triggerTextDownload(filename, content) {
    var safeName = filename || "codex-seraphim-eksport.txt";
    var safeContent = typeof content === "string" ? content : "";
    var api = getApi();
    if (api && typeof api.triggerFileDownload === "function") {
      api.triggerFileDownload({
        filename: safeName,
        content: safeContent,
        mimeType: "text/plain;charset=utf-8"
      });
      return true;
    }
    return false;
  }

  function computeAcousticPair(hzA, hzB) {
    if (typeof hzA !== "number" || typeof hzB !== "number" || hzA <= 0 || hzB <= 0) {
      return null;
    }
    var hi = Math.max(hzA, hzB);
    var lo = Math.min(hzA, hzB);
    var ratio = hi / lo;
    var cents = Math.round(1200 * Math.log2(ratio));
    var diffHz = Math.abs(hzA - hzB);
    var geomHz = Math.sqrt(hzA * hzB);

    var label = ratio.toFixed(2) + ":1";
    if (Math.abs(ratio - 1.0) < 0.005) label = "1:1 Unison";
    else if (Math.abs(ratio - 2.0) < 0.015) label = "2:1 Oktav";
    else if (Math.abs(ratio - 3.0) < 0.015) label = "3:1 3. Harmoniske";
    else if (Math.abs(ratio - 4.0) < 0.015) label = "4:1 Dobbelt Oktav";
    else if (Math.abs(ratio - 5.0) < 0.015) label = "5:1 5. Harmoniske";
    else if (Math.abs(ratio - 6.0) < 0.02) label = "6:1 Serafisk Bro";
    else if (Math.abs(ratio - 1.5) < 0.015) label = "3:2 Ren Kvint";
    else if (Math.abs(ratio - 4 / 3) < 0.015) label = "4:3 Ren Kvart";
    else if (Math.abs(ratio - 1.25) < 0.015) label = "5:4 Ren Stor Terts";
    else if (Math.abs(ratio - 1.2) < 0.015) label = "6:5 Ren Lille Terts";
    else if (Math.abs(ratio - 5 / 3) < 0.015) label = "5:3 Ren Stor Sekst";
    else if (Math.abs(ratio - 2.5) < 0.015) label = "5:2 Oktav + Terts";

    return {
      ratio: ratio,
      cents: cents,
      diffHz: diffHz,
      geomHz: geomHz,
      label: label
    };
  }

  function parseHexRgb(hex) {
    var s = String(hex || "").replace("#", "").trim();
    if (s.length === 3) {
      s = s[0] + s[0] + s[1] + s[1] + s[2] + s[2];
    }
    if (!/^[0-9a-fA-F]{6}$/.test(s)) return null;
    return [
      parseInt(s.slice(0, 2), 16),
      parseInt(s.slice(2, 4), 16),
      parseInt(s.slice(4, 6), 16)
    ];
  }

  function formatRatioToBase(ratio) {
    var known = [
      [1, 1], [3, 2], [2, 1], [5, 2], [3, 1], [7, 2], [4, 1],
      [9, 2], [5, 1], [11, 2], [6, 1], [7, 1], [8, 1], [9, 1], [10, 1], [12, 1],
      [4, 3], [5, 3], [7, 3], [8, 3], [10, 3], [11, 3], [13, 3], [14, 3], [16, 3]
    ];
    for (var i = 0; i < known.length; i++) {
      var val = known[i][0] / known[i][1];
      if (Math.abs(ratio - val) < 0.012) {
        return known[i][0] + " : " + known[i][1];
      }
    }
    return ratio.toFixed(2) + " : 1";
  }

  /**
   * Computes the emergent 7th Eye Tangent dynamically driven by all currently
   * active star/geometry vertices.
   * Modes:
   *  - "center"    : Arithmetic frequency center (for A..F = 388.50 Hz = 7:2 over A)
   *  - "harmonic7" : 7th-harmonic octave lift (2 × mean, for A..F = 777.00 Hz = 7:1)
   *  - "geometric" : Logarithmic pitch center (geometric mean)
   */
  function computeEyeSynthesis(activeEntries, mode) {
    var normMode = (mode === "harmonic7" || mode === "geometric") ? mode : "center";
    var list = Array.isArray(activeEntries)
      ? activeEntries.filter(function (e) { return e && typeof e.hz === "number" && e.hz > 0; })
      : [];
    var n = list.length;

    if (n === 0) {
      return {
        activeCount: 0,
        hz: 111.00,
        meanHz: 111.00,
        geomHz: 111.00,
        overtoneHz: 222.00,
        minHz: 111.00,
        maxHz: 111.00,
        spreadHz: 0,
        ratioToA: 1.0,
        ratioLabel: "1 : 1",
        upCount: 0,
        downCount: 0,
        balance: 0,
        balanceLabel: "Hvile",
        blendColor: "#dfa858",
        pupilOffsetY: 0,
        irisRadius: 10.5,
        filterBoost: 1.0,
        shimmerRateHz: 1.5,
        mode: normMode,
        modeLabel: "Hvile (Grundrod)",
        summary: "Ingen aktive hjørner — 7. tangent i Øjet hviler på grundroden A (111,00 Hz)."
      };
    }

    var sumHz = 0;
    var sumLog = 0;
    var minHz = Infinity;
    var maxHz = -Infinity;
    var upSum = 0;
    var downSum = 0;
    var upCount = 0;
    var downCount = 0;
    var rSum = 0;
    var gSum = 0;
    var bSum = 0;
    var colorCount = 0;

    for (var i = 0; i < n; i++) {
      var item = list[i];
      sumHz += item.hz;
      sumLog += Math.log(item.hz);
      if (item.hz < minHz) minHz = item.hz;
      if (item.hz > maxHz) maxHz = item.hz;
      if (item.tri === "up") {
        upSum += item.hz;
        upCount++;
      } else if (item.tri === "down") {
        downSum += item.hz;
        downCount++;
      }
      var rgb = parseHexRgb(item.rim || item.color);
      if (rgb) {
        rSum += rgb[0];
        gSum += rgb[1];
        bSum += rgb[2];
        colorCount++;
      }
    }

    var meanHz = sumHz / n;
    var geomHz = Math.exp(sumLog / n);
    var spreadHz = maxHz - minHz;
    var triTotal = upSum + downSum;
    var balance = triTotal > 0 ? (upSum - downSum) / triTotal : 0;

    var hz = meanHz;
    var overtoneHz = Math.min(1332.0, meanHz * 2);
    var modeLabel = "Syntese-Centrum";

    if (normMode === "harmonic7") {
      hz = Math.min(1332.0, meanHz * 2);
      overtoneHz = meanHz;
      modeLabel = "Overtone-Løft (×2)";
    } else if (normMode === "geometric") {
      hz = geomHz;
      overtoneHz = Math.min(1332.0, geomHz * 2);
      modeLabel = "Geometrisk Centrum";
    }

    var ratioToA = hz / 111.0;
    var ratioLabel = formatRatioToBase(ratioToA);

    var blendColor = "#dfa858";
    if (colorCount > 0) {
      var r = Math.min(248, Math.max(72, Math.round(rSum / colorCount)));
      var g = Math.min(244, Math.max(72, Math.round(gSum / colorCount)));
      var b = Math.min(244, Math.max(72, Math.round(bSum / colorCount)));
      blendColor = "#" +
        r.toString(16).padStart(2, "0") +
        g.toString(16).padStart(2, "0") +
        b.toString(16).padStart(2, "0");
    }

    var balanceLabel = "Ligevægt (Δ ≈ ∇)";
    if (balance > 0.12) balanceLabel = "Opstigende drag (Δ)";
    else if (balance < -0.12) balanceLabel = "Forankrende drag (∇)";

    var pupilOffsetY = +(-2.6 * balance).toFixed(2);
    var irisRadius = +(10.5 + Math.min(6, n) * 0.72).toFixed(2);
    var filterBoost = +(1.0 + balance * 0.32 + (spreadHz / 555.0) * 0.48).toFixed(3);
    var shimmerRateHz = +(1.2 + (spreadHz / 111.0) * 1.1).toFixed(2);

    var summary = "7. tangent i Øjet samler " + n + " aktive spids" + (n === 1 ? "" : "er") +
      " i " + hz.toFixed(2) + " Hz (" + ratioLabel + " i forhold til A · spænd " +
      minHz.toFixed(0) + "–" + maxHz.toFixed(0) + " Hz · " + balanceLabel + ").";

    return {
      activeCount: n,
      hz: +hz.toFixed(2),
      meanHz: +meanHz.toFixed(2),
      geomHz: +geomHz.toFixed(2),
      overtoneHz: +overtoneHz.toFixed(2),
      minHz: +minHz.toFixed(2),
      maxHz: +maxHz.toFixed(2),
      spreadHz: +spreadHz.toFixed(2),
      ratioToA: +ratioToA.toFixed(3),
      ratioLabel: ratioLabel,
      upCount: upCount,
      downCount: downCount,
      balance: +balance.toFixed(3),
      balanceLabel: balanceLabel,
      blendColor: blendColor,
      pupilOffsetY: pupilOffsetY,
      irisRadius: irisRadius,
      filterBoost: filterBoost,
      shimmerRateHz: shimmerRateHz,
      mode: normMode,
      modeLabel: modeLabel,
      summary: summary
    };
  }

  var STAR_POLYGONS = Object.freeze({
    5: Object.freeze({
      points: 5,
      short: "5-Stjerne",
      name: "5-Stjerne · Pentagram {5/2}",
      overlapLabel: "Indre {5/2}-stjerneoverlap (indre femkant)",
      steps: [2],
      radius: 142,
      nodeRadius: 19
    }),
    6: Object.freeze({
      points: 6,
      short: "6-Stjerne (Δ+∇)",
      name: "6-Stjerne · To Overlappende Trekanter (Δ + ∇)",
      overlapLabel: "Opadvendt (Δ) + Nedadvendt (∇) trekant med indre heksagon-overlap",
      steps: [2],
      compoundTriangles: true,
      radius: 136,
      nodeRadius: 20
    }),
    7: Object.freeze({
      points: 7,
      short: "7-Stjerne",
      name: "7-Stjerne · Heptagram {7/2} + {7/3}",
      overlapLabel: "Dobbelt indre stjerneoverlap ({7/2} ydre + {7/3} dyb)",
      steps: [2, 3],
      radius: 144,
      nodeRadius: 17
    }),
    8: Object.freeze({
      points: 8,
      short: "8-Stjerne",
      name: "8-Stjerne · Oktagram 2×□ + {8/3}",
      overlapLabel: "To overlappende kvadrater (□₁ + □₂) + indre {8/3}-stjerne",
      steps: [2, 3],
      radius: 146,
      nodeRadius: 16
    })
  });

  function gcd(a, b) {
    var x = Math.abs(a);
    var y = Math.abs(b);
    while (y) {
      var t = y;
      y = x % y;
      x = t;
    }
    return x || 1;
  }

  /**
   * Builds exact coordinates and overlapping star-polygon SVG paths for 5, 6, 7, or 8 points.
   * For compound stars (like 6 = 2xΔ, 8 = 2x□) each disjoint cycle is returned separately
   * so overlapping polygons can be styled distinctly (e.g. Δ brass vs ∇ cyan).
   */
  function buildStarOverlapGeometry(pointsCount, radiusOverride, angleDeg) {
    var cfg = STAR_POLYGONS[pointsCount] || STAR_POLYGONS[6];
    var n = cfg.points;
    var r = typeof radiusOverride === "number" ? radiusOverride : cfg.radius;
    var rot = typeof angleDeg === "number" ? angleDeg : 0;

    var coords = [];
    for (var i = 0; i < n; i++) {
      var baseDeg = (360 / n) * i;
      var deg = baseDeg + rot;
      var rad = ((deg - 90) * Math.PI) / 180;
      coords.push({
        idx: i,
        angle: baseDeg,
        x: +(r * Math.cos(rad)).toFixed(1),
        y: +(r * Math.sin(rad)).toFixed(1)
      });
    }

    var layers = [];
    for (var sIdx = 0; sIdx < cfg.steps.length; sIdx++) {
      var step = cfg.steps[sIdx];
      var cycles = gcd(n, step);
      var cycleLen = n / cycles;
      for (var c = 0; c < cycles; c++) {
        var pts = [];
        for (var k = 0; k < cycleLen; k++) {
          var vIdx = (c + k * step) % n;
          pts.push(coords[vIdx].x + "," + coords[vIdx].y);
        }
        layers.push({
          step: step,
          layerIndex: sIdx,
          cycleIndex: c,
          pointsAttr: pts.join(" ")
        });
      }
    }

    return {
      config: cfg,
      coords: coords,
      layers: layers
    };
  }

  function getStarOverlapNeighbors(pointsCount, posId) {
    var cfg = STAR_POLYGONS[pointsCount] || STAR_POLYGONS[6];
    var n = cfg.points;
    var set = {};
    for (var i = 0; i < cfg.steps.length; i++) {
      var step = cfg.steps[i];
      var fwd = (posId + step) % n;
      var bwd = (posId - step + n) % n;
      if (fwd !== posId) set[fwd] = true;
      if (bwd !== posId) set[bwd] = true;
    }
    if (n % 2 === 0) {
      var opp = (posId + n / 2) % n;
      if (opp !== posId) set[opp] = true;
    }
    return Object.keys(set).map(function (k) { return parseInt(k, 10); });
  }

  /**
   * Computes how every other active element & tone contributes onto a chosen/placed element,
   * together with the evolving resonance & interference profile ("fælles virksomhed").
   */
  function computeElementContribution(targetEntry, activeEntries) {
    var list = Array.isArray(activeEntries)
      ? activeEntries.filter(function (e) { return e && typeof e.hz === "number" && e.hz > 0 && e.elementId; })
      : [];

    if (!targetEntry || !targetEntry.elementId || typeof targetEntry.hz !== "number") {
      return {
        target: null,
        activeCount: list.length,
        pairCount: 0,
        contributors: [],
        collectiveResonancePct: 0,
        avgDiffHz: 0,
        spreadHz: 0,
        fieldPhase: "Stilhed (Ingen aktiv spids)",
        eye: computeEyeSynthesis(list, "center"),
        collectiveSummary: "Placér et element eller vælg en spids for at se bidraget fra de øvrige aktive toner og hvordan resonans og interferens udvikler sig."
      };
    }

    var others = list.filter(function (e) {
      if (targetEntry.key != null && e.key != null) return e.key !== targetEntry.key;
      if (targetEntry.posId != null && e.posId != null) return e.posId !== targetEntry.posId;
      return e.elementId !== targetEntry.elementId || Math.abs(e.hz - targetEntry.hz) > 0.01;
    });

    var contributors = others.map(function (other) {
      var pair = computeAcousticPair(targetEntry.hz, other.hz);
      var ratio = pair ? pair.ratio : 1;
      var diffHz = pair ? pair.diffHz : 0;
      var ratioLabel = pair ? pair.label : "1:1 Unison";

      var interferenceType = "Dynamisk Interferens";
      var harmonyScore = 66;
      var acousticRole = "tilfører levende svævning og fremadrettet spænding (" + diffHz.toFixed(0) + " Hz differens)";

      if (Math.abs(ratio - 1.0) < 0.01 || Math.abs(ratio - 2.0) < 0.015 || Math.abs(ratio - 4.0) < 0.015) {
        interferenceType = "Konstruktiv Lås";
        harmonyScore = 100;
        acousticRole = ratio < 1.05
          ? "spejler i 1:1 unison uden svævning og fordobler bærekraften"
          : "låser i ren oktav-resonans og forstærker overtonestrukturen uden friktion";
      } else if (
        Math.abs(ratio - 1.5) < 0.015 ||
        Math.abs(ratio - 4 / 3) < 0.015 ||
        Math.abs(ratio - 3.0) < 0.015 ||
        Math.abs(ratio - 6.0) < 0.02
      ) {
        interferenceType = "Bærende Resonans";
        harmonyScore = 92;
        acousticRole = "danner en åben, bærende harmonisk søjle (" + ratioLabel + " · Δf " + diffHz.toFixed(0) + " Hz)";
      } else if (
        Math.abs(ratio - 1.25) < 0.015 ||
        Math.abs(ratio - 1.2) < 0.015 ||
        Math.abs(ratio - 5 / 3) < 0.015 ||
        Math.abs(ratio - 2.5) < 0.015 ||
        Math.abs(ratio - 5.0) < 0.015
      ) {
        interferenceType = "Farvet Harmoni";
        harmonyScore = 82;
        acousticRole = "farver klangen med varm naturterts/-sekst og kontrolleret puls (Δf " + diffHz.toFixed(0) + " Hz)";
      }

      var interactionText = (global.CodexData && typeof global.CodexData.getPairInteraction === "function")
        ? global.CodexData.getPairInteraction(targetEntry.elementId, other.elementId)
        : (other.short + " virker sammen med " + targetEntry.short + ".");

      return {
        other: other,
        ratioLabel: ratioLabel,
        diffHz: +diffHz.toFixed(1),
        interferenceType: interferenceType,
        harmonyScore: harmonyScore,
        acousticRole: acousticRole,
        interactionText: interactionText
      };
    });

    // Compute overall field resonance & interference across ALL active pairs
    var pairCount = 0;
    var harmonySum = 0;
    var diffSum = 0;
    for (var i = 0; i < list.length; i++) {
      for (var j = i + 1; j < list.length; j++) {
        var p = computeAcousticPair(list[i].hz, list[j].hz);
        if (!p) continue;
        pairCount++;
        diffSum += p.diffHz;
        var r = p.ratio;
        if (Math.abs(r - 1) < 0.01 || Math.abs(r - 2) < 0.015 || Math.abs(r - 4) < 0.015) harmonySum += 100;
        else if (Math.abs(r - 1.5) < 0.015 || Math.abs(r - 4 / 3) < 0.015 || Math.abs(r - 3) < 0.015 || Math.abs(r - 6) < 0.02) harmonySum += 92;
        else if (Math.abs(r - 1.25) < 0.015 || Math.abs(r - 1.2) < 0.015 || Math.abs(r - 5 / 3) < 0.015 || Math.abs(r - 2.5) < 0.015 || Math.abs(r - 5) < 0.015) harmonySum += 82;
        else harmonySum += 66;
      }
    }

    var collectiveResonancePct = pairCount > 0 ? Math.round(harmonySum / pairCount) : 100;
    var avgDiffHz = pairCount > 0 ? +(diffSum / pairCount).toFixed(1) : 0;
    var eye = computeEyeSynthesis(list, "center");

    var fieldPhase = "Enkeltstemme (Frø)";
    if (list.length === 2) {
      fieldPhase = collectiveResonancePct >= 90 ? "To-Stemmig Resonansakse" : "To-Stemmig Interferensakse";
    } else if (list.length >= 3 && list.length <= 5) {
      fieldPhase = collectiveResonancePct >= 86 ? "Konstruktiv Resonans-Konstellation" : "Levende Interferensfelt";
    } else if (list.length >= 6) {
      fieldPhase = collectiveResonancePct >= 84 ? "Fuld Serafisk Fælles Virksomhed" : "Komplekst Flerstjerne-Felt";
    }

    var lockCount = contributors.filter(function (c) { return c.harmonyScore >= 90; }).length;
    var tensionCount = contributors.length - lockCount;
    var collectiveSummary = contributors.length === 0
      ? (targetEntry.short + " (" + targetEntry.hz.toFixed(0) + " Hz) klinger alene som grundfrø. Tilføj flere elementer i stjernen for at mærke deres bidrag, resonans og interferens udvikle sig.")
      : (targetEntry.short + " (" + targetEntry.hz.toFixed(0) + " Hz) modtager direkte bidrag fra " + contributors.length +
        " aktive medspiller" + (contributors.length === 1 ? "" : "e") + " (" + lockCount + " bærende resonans" + (lockCount === 1 ? "" : "er") +
        ", " + tensionCount + " farvet/interfererende spænding" + (tensionCount === 1 ? "" : "er") +
        "). Sammen løfter de feltet til " + collectiveResonancePct + "% harmonisk koherens med Øjets samlingspunkt ved " +
        eye.hz.toFixed(1) + " Hz (" + eye.ratioLabel + " over A).");

    return {
      target: targetEntry,
      activeCount: list.length,
      pairCount: pairCount,
      contributors: contributors,
      collectiveResonancePct: collectiveResonancePct,
      avgDiffHz: avgDiffHz,
      spreadHz: eye.spreadHz,
      fieldPhase: fieldPhase,
      eye: eye,
      collectiveSummary: collectiveSummary
    };
  }

  global.CodexCore = Object.freeze({
    escapeHtml: escapeHtml,
    getSharedPrefs: getSharedPrefs,
    loadState: loadState,
    saveState: saveState,
    applyTheme: applyTheme,
    setLanguageMode: setLanguageMode,
    openTab: openTab,
    requestAudioFocus: requestAudioFocus,
    abandonAudioFocus: abandonAudioFocus,
    performHaptic: performHaptic,
    exportBackupJson: exportBackupJson,
    importBackupJson: importBackupJson,
    parseSpreadPhaseHint: parseSpreadPhaseHint,
    notifyReady: notifyReady,
    triggerTextDownload: triggerTextDownload,
    computeAcousticPair: computeAcousticPair,
    computeEyeSynthesis: computeEyeSynthesis,
    STAR_POLYGONS: STAR_POLYGONS,
    buildStarOverlapGeometry: buildStarOverlapGeometry,
    getStarOverlapNeighbors: getStarOverlapNeighbors,
    computeElementContribution: computeElementContribution
  });
})(window);
