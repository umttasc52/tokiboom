document.addEventListener("DOMContentLoaded", function () {
  var canvases = document.querySelectorAll("[data-chart-config]");
  canvases.forEach(function (canvas) {
    if (typeof window.Chart !== "function" || !canvas || !canvas.dataset) return;
    var raw = canvas.dataset.chartConfig;
    if (!raw) return;

    try {
      var config = JSON.parse(raw);
      if (!config || typeof config !== "object") return;
      canvas.chart = new window.Chart(canvas, config);
    } catch (error) {
      if (window.console && typeof window.console.warn === "function") {
        window.console.warn("Admin chart could not be initialized.", error);
      }
    }
  });
}, false);
