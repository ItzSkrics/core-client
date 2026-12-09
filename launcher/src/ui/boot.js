// Runs before the page paints: applies the saved theme so the logo intro starts in the right color.
(function () {
  var t = window.coreApi && window.coreApi.theme;
  if (!t) return;
  var r = document.documentElement.style;
  r.setProperty('--accent', t.accent);
  r.setProperty('--accent-rgb', t.rgb);
  r.setProperty('--ink', t.ink);
  r.setProperty('--bg', t.bg);
  r.setProperty('--bg-2', t.bg2);
  document.documentElement.dataset.theme = t.id;
})();
