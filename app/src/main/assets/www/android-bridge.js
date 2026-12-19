(function () {
  "use strict";

  var bridge = window.CodexAndroidBridge;
  var nextRequestId = 1;
  var pendingTranslations = Object.create(null);

  window.__onCodexTranslationBatch = function (requestId, payloadJson) {
    var resolver = pendingTranslations[requestId];
    if (!resolver) return;
    delete pendingTranslations[requestId];
    try {
      resolver(JSON.parse(payloadJson));
    } catch (err) {
      resolver({ translations: {}, offline: false });
    }
  };

  window.notebookAppApi = {
    getAppState: function () {
      try {
        if (bridge && typeof bridge.getAppState === "function") {
          var raw = bridge.getAppState();
          if (raw && raw.length > 0) {
            return Promise.resolve(JSON.parse(raw));
          }
        }
      } catch (err) {
        // Fall through to null state on malformed data
      }
      return Promise.resolve(null);
    },

    setAppState: function (state) {
      try {
        if (bridge && typeof bridge.setAppState === "function") {
          bridge.setAppState(JSON.stringify(state));
        }
      } catch (err) {
        // Non-fatal persistence error
      }
      return Promise.resolve();
    },

    getSharedPrefs: function () {
      try {
        if (bridge && typeof bridge.getSharedPrefs === "function") {
          var raw = bridge.getSharedPrefs();
          if (raw && raw.length > 0) {
            return JSON.parse(raw);
          }
        }
      } catch (err) {
        // Fallback defaults
      }
      return { themeMode: "nocturne", languageMode: "auto" };
    },

    triggerFileDownload: function (opts) {
      if (!opts || !bridge) return;
      var filename = opts.filename || "codex-seraphim-logbog.txt";
      var content = typeof opts.content === "string" ? opts.content : "";
      if (opts.contentType === "application/json" && typeof bridge.exportBackupJson === "function") {
        bridge.exportBackupJson(filename, content);
        return;
      }
      if (typeof bridge.exportLogbook === "function") {
        bridge.exportLogbook(filename, content);
      }
    },

    exportBackupJson: function (filename, content) {
      if (bridge && typeof bridge.exportBackupJson === "function") {
        bridge.exportBackupJson(String(filename || "codex-seraphim-backup.json"), String(content || ""));
      }
    },

    importBackupJson: function () {
      if (bridge && typeof bridge.importBackupJson === "function") {
        bridge.importBackupJson();
      }
    },

    setThemeMode: function (mode) {
      if (bridge && typeof bridge.setThemeMode === "function") {
        bridge.setThemeMode(String(mode || "nocturne"));
      }
    },

    setLanguageMode: function (mode) {
      if (bridge && typeof bridge.setLanguageMode === "function") {
        bridge.setLanguageMode(String(mode || "auto"));
      }
    },

    openTab: function (tabName, phaseHint) {
      if (bridge && typeof bridge.openTab === "function") {
        bridge.openTab(String(tabName || "oracle"), String(phaseHint || ""));
      }
    },

    getDeviceLanguage: function () {
      try {
        if (bridge && typeof bridge.getDeviceLanguage === "function") {
          var lang = bridge.getDeviceLanguage();
          if (lang) return String(lang);
        }
      } catch (err) {
        // Fall through to navigator.language
      }
      var navLang = (navigator.language || "da").toLowerCase();
      return navLang.split("-")[0] || "da";
    },

    translateBatch: function (targetLang, texts) {
      if (!bridge || typeof bridge.translateBatch !== "function" || !texts || texts.length === 0) {
        return Promise.resolve({ translations: {}, offline: false });
      }
      return new Promise(function (resolve) {
        var reqId = nextRequestId++;
        var settled = false;
        var timer = setTimeout(function () {
          if (settled) return;
          settled = true;
          delete pendingTranslations[reqId];
          resolve({ translations: {}, offline: true });
        }, 18000);
        pendingTranslations[reqId] = function (payload) {
          if (settled) return;
          settled = true;
          clearTimeout(timer);
          resolve(payload);
        };
        try {
          bridge.translateBatch(reqId, String(targetLang), JSON.stringify(texts));
        } catch (err) {
          if (!settled) {
            settled = true;
            clearTimeout(timer);
            delete pendingTranslations[reqId];
            resolve({ translations: {}, offline: true });
          }
        }
      });
    },

    requestAudioFocus: function () {
      if (bridge && typeof bridge.requestAudioFocus === "function") {
        bridge.requestAudioFocus();
      }
    },

    abandonAudioFocus: function () {
      if (bridge && typeof bridge.abandonAudioFocus === "function") {
        bridge.abandonAudioFocus();
      }
    },

    performHaptic: function (type) {
      if (bridge && typeof bridge.performHaptic === "function") {
        bridge.performHaptic(String(type || "tick"));
      }
    },

    notifyAppReady: function () {
      if (bridge && typeof bridge.notifyAppReady === "function") {
        bridge.notifyAppReady();
      }
    }
  };
})();
