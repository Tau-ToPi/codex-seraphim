(function () {
  "use strict";

  var SOURCE_LANG = "da";
  var RTL_LANGS = { ar: true, he: true, fa: true, ur: true };
  var SKIP_TEXT_TAGS = { SCRIPT: true, STYLE: true, NOSCRIPT: true, TEXTAREA: true, INPUT: true, CODE: true };
  var SKIP_ATTR_TAGS = { SCRIPT: true, STYLE: true, NOSCRIPT: true, CODE: true };

  var originalNodeText = new WeakMap();
  var lastAppliedNodeText = new WeakMap();
  var originalPlaceholder = new WeakMap();
  var lastAppliedPlaceholder = new WeakMap();
  var originalDocTitle = null;

  var langCaches = Object.create(null);
  var currentMode = "auto";
  var effectiveLang = SOURCE_LANG;
  var isApplying = false;
  var debounceTimer = null;
  var generation = 0;
  var observer = null;
  var offlineCooldownUntil = 0;
  var OFFLINE_COOLDOWN_MS = 20000;

  function getDeviceLang() {
    if (window.notebookAppApi && typeof window.notebookAppApi.getDeviceLanguage === "function") {
      return window.notebookAppApi.getDeviceLanguage() || SOURCE_LANG;
    }
    return ((navigator.language || SOURCE_LANG).toLowerCase().split("-")[0]) || SOURCE_LANG;
  }

  function resolveEffectiveLang(mode) {
    if (!mode || mode === "auto") {
      return getDeviceLang() || SOURCE_LANG;
    }
    return mode;
  }

  function getLangCache(lang) {
    if (!langCaches[lang]) {
      langCaches[lang] = Object.create(null);
    }
    return langCaches[lang];
  }

  function isTranslatableString(trimmed) {
    if (!trimmed || trimmed.length < 2) return false;
    // Skip pure numbers, ratios, coordinates, or punctuation
    if (/^[0-9\s.,:/\-+·•#()×↑↓%]+$/.test(trimmed)) return false;
    // Require at least one letter (Latin or Unicode letter)
    if (!/[A-Za-zÆØÅæøå]/.test(trimmed)) return false;
    return true;
  }

  function isExcludedElement(el) {
    var cur = el;
    while (cur && cur.nodeType === 1) {
      if (SKIP_TEXT_TAGS[cur.tagName]) return true;
      if (cur.isContentEditable) return true;
      if (cur.getAttribute && cur.getAttribute("data-no-translate") === "true") return true;
      cur = cur.parentElement;
    }
    return false;
  }

  function isExcludedForPlaceholder(el) {
    var cur = el;
    while (cur && cur.nodeType === 1) {
      if (SKIP_ATTR_TAGS[cur.tagName]) return true;
      if (cur.getAttribute && cur.getAttribute("data-no-translate") === "true") return true;
      cur = cur.parentElement;
    }
    return false;
  }

  function setStatus(text, isOffline) {
    var pill = document.getElementById("translate-status-pill");
    if (!pill) return;
    if (!text) {
      pill.textContent = "";
      pill.hidden = true;
      pill.classList.remove("translate-pill--offline");
      return;
    }
    pill.textContent = text;
    pill.hidden = false;
    if (isOffline) {
      pill.classList.add("translate-pill--offline");
    } else {
      pill.classList.remove("translate-pill--offline");
    }
  }

  function updateAutoOptionLabel() {
    var opt = document.getElementById("opt-lang-auto");
    if (!opt) return;
    var dev = getDeviceLang();
    opt.textContent = "Auto (" + dev.toUpperCase() + ")";
  }

  function collectTargets() {
    var textEntries = [];
    var attrEntries = [];
    var root = document.body;
    if (!root) return { textEntries: textEntries, attrEntries: attrEntries };

    var walker = document.createTreeWalker(root, NodeFilter.SHOW_TEXT, null);
    var node;
    while ((node = walker.nextNode())) {
      var parent = node.parentElement;
      if (!parent || isExcludedElement(parent)) continue;

      var currentVal = node.nodeValue || "";
      if (!originalNodeText.has(node)) {
        originalNodeText.set(node, currentVal);
      } else if (lastAppliedNodeText.has(node) && currentVal !== lastAppliedNodeText.get(node)) {
        // App JS updated this text node with a fresh Danish string
        originalNodeText.set(node, currentVal);
        lastAppliedNodeText.delete(node);
      }

      var orig = originalNodeText.get(node);
      var match = orig.match(/^(\s*)([\s\S]*?)(\s*)$/);
      if (!match) continue;
      var trimmed = match[2];
      if (!isTranslatableString(trimmed)) continue;

      textEntries.push({
        node: node,
        lead: match[1],
        core: trimmed,
        trail: match[3],
        orig: orig
      });
    }

    var inputs = root.querySelectorAll("input[placeholder], textarea[placeholder]");
    for (var i = 0; i < inputs.length; i++) {
      var el = inputs[i];
      // Static placeholder hints are safe to translate; user-typed values are never read or sent
      if (isExcludedForPlaceholder(el)) continue;
      var curPh = el.getAttribute("placeholder") || "";
      if (!originalPlaceholder.has(el)) {
        originalPlaceholder.set(el, curPh);
      } else if (lastAppliedPlaceholder.has(el) && curPh !== lastAppliedPlaceholder.get(el)) {
        originalPlaceholder.set(el, curPh);
        lastAppliedPlaceholder.delete(el);
      }
      var origPh = originalPlaceholder.get(el);
      if (isTranslatableString(origPh.trim())) {
        attrEntries.push({ el: el, core: origPh.trim(), orig: origPh });
      }
    }

    if (originalDocTitle === null && document.title) {
      originalDocTitle = document.title;
    }

    return { textEntries: textEntries, attrEntries: attrEntries };
  }

  function restoreOriginalDanish() {
    var targets = collectTargets();
    isApplying = true;
    try {
      for (var i = 0; i < targets.textEntries.length; i++) {
        var t = targets.textEntries[i];
        if (t.node.nodeValue !== t.orig) {
          t.node.nodeValue = t.orig;
        }
        lastAppliedNodeText.set(t.node, t.orig);
      }
      for (var j = 0; j < targets.attrEntries.length; j++) {
        var a = targets.attrEntries[j];
        if (a.el.getAttribute("placeholder") !== a.orig) {
          a.el.setAttribute("placeholder", a.orig);
        }
        lastAppliedPlaceholder.set(a.el, a.orig);
      }
      if (originalDocTitle) {
        document.title = originalDocTitle;
      }
      document.documentElement.lang = SOURCE_LANG;
      document.documentElement.dir = "ltr";
    } finally {
      isApplying = false;
    }
    setStatus("", false);
  }

  function applyCachedTranslations(targets, lang) {
    var cache = getLangCache(lang);
    var missingSet = Object.create(null);
    var missingList = [];

    isApplying = true;
    try {
      for (var i = 0; i < targets.textEntries.length; i++) {
        var t = targets.textEntries[i];
        var translated = cache[t.core];
        if (translated) {
          var nextVal = t.lead + translated + t.trail;
          if (t.node.nodeValue !== nextVal) {
            t.node.nodeValue = nextVal;
          }
          lastAppliedNodeText.set(t.node, nextVal);
        } else if (!missingSet[t.core]) {
          missingSet[t.core] = true;
          missingList.push(t.core);
        }
      }

      for (var j = 0; j < targets.attrEntries.length; j++) {
        var a = targets.attrEntries[j];
        var trPh = cache[a.core];
        if (trPh) {
          if (a.el.getAttribute("placeholder") !== trPh) {
            a.el.setAttribute("placeholder", trPh);
          }
          lastAppliedPlaceholder.set(a.el, trPh);
        } else if (!missingSet[a.core]) {
          missingSet[a.core] = true;
          missingList.push(a.core);
        }
      }

      if (originalDocTitle && isTranslatableString(originalDocTitle.trim())) {
        var titleCore = originalDocTitle.trim();
        var trTitle = cache[titleCore];
        if (trTitle) {
          document.title = trTitle;
        } else if (!missingSet[titleCore]) {
          missingSet[titleCore] = true;
          missingList.push(titleCore);
        }
      }

      document.documentElement.lang = lang;
      document.documentElement.dir = RTL_LANGS[lang] ? "rtl" : "ltr";
    } finally {
      isApplying = false;
    }

    return missingList;
  }

  async function runTranslationPass() {
    var myGen = ++generation;
    var lang = effectiveLang;

    if (lang === SOURCE_LANG) {
      restoreOriginalDanish();
      return;
    }

    var targets = collectTargets();
    var missing = applyCachedTranslations(targets, lang);
    if (missing.length === 0) {
      setStatus("", false);
      return;
    }

    if (!window.notebookAppApi || typeof window.notebookAppApi.translateBatch !== "function") {
      return;
    }

    if (Date.now() < offlineCooldownUntil) {
      setStatus("Offline — " + lang.toUpperCase() + "/DA", true);
      return;
    }

    setStatus("Translating (" + lang.toUpperCase() + ")…", false);

    // Send in manageable batches so top visible UI translates almost immediately
    var BATCH_SIZE = 48;
    var anyOffline = false;
    var cache = getLangCache(lang);

    for (var start = 0; start < missing.length; start += BATCH_SIZE) {
      if (myGen !== generation) return;
      var slice = missing.slice(start, start + BATCH_SIZE);
      var res = await window.notebookAppApi.translateBatch(lang, slice);
      if (myGen !== generation) return;

      if (res && res.translations) {
        var keys = Object.keys(res.translations);
        for (var k = 0; k < keys.length; k++) {
          var key = keys[k];
          if (res.translations[key]) {
            cache[key] = res.translations[key];
          }
        }
        // Apply progressively so the user sees results immediately
        applyCachedTranslations(collectTargets(), lang);
      }
      if (res && res.offline) {
        anyOffline = true;
        offlineCooldownUntil = Date.now() + OFFLINE_COOLDOWN_MS;
        break;
      }
    }

    if (myGen !== generation) return;
    if (anyOffline) {
      setStatus("Offline — " + lang.toUpperCase() + "/DA", true);
    } else {
      offlineCooldownUntil = 0;
      setStatus("", false);
    }
  }

  function scheduleTranslate(delayMs) {
    if (debounceTimer) clearTimeout(debounceTimer);
    debounceTimer = setTimeout(function () {
      debounceTimer = null;
      runTranslationPass();
    }, typeof delayMs === "number" ? delayMs : 45);
  }

  function startObserver() {
    if (observer || !document.body) return;
    observer = new MutationObserver(function () {
      if (isApplying) return;
      if (effectiveLang === SOURCE_LANG) return;
      scheduleTranslate(50);
    });
    observer.observe(document.body, {
      childList: true,
      subtree: true,
      characterData: true
    });
  }

  function applyLanguageMode(mode) {
    currentMode = mode || "auto";
    effectiveLang = resolveEffectiveLang(currentMode);
    // Reset offline cooldown whenever user explicitly changes/re-syncs language
    offlineCooldownUntil = 0;
    updateAutoOptionLabel();

    var sel = document.getElementById("select-app-lang");
    if (sel) {
      // If mode is a custom device language not in the preset list, keep "auto" selected
      var hasOption = Array.prototype.some.call(sel.options, function (o) {
        return o.value === currentMode;
      });
      sel.value = hasOption ? currentMode : "auto";
    }

    if (effectiveLang === SOURCE_LANG) {
      generation++;
      restoreOriginalDanish();
    } else {
      scheduleTranslate(0);
    }
  }

  window.CodexAutoTranslate = {
    init: function (savedMode) {
      updateAutoOptionLabel();
      startObserver();
      applyLanguageMode(savedMode || "auto");
    },
    setLanguageMode: function (mode) {
      applyLanguageMode(mode);
    },
    getLanguageMode: function () {
      return currentMode;
    },
    getEffectiveLanguage: function () {
      return effectiveLang;
    },
    scheduleTranslate: scheduleTranslate
  };
})();
