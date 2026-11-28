(function () {
  "use strict";

  var sidebar = document.querySelector(".sidebar");
  var sidebarToggles = document.querySelectorAll("#sidebarToggle, #sidebarToggleTop");
  var sidebarOverlay = document.getElementById("sidebarOverlay");
  var isOpen = function () { return document.body.classList.contains("sidebar-toggled"); };

  function setSidebarOpen(open, focusToggle) {
    if (!sidebar) return;
    if (sidebarOverlay) sidebarOverlay.hidden = !open;
    document.body.classList.toggle("sidebar-toggled", open);
    sidebar.classList.toggle("toggled", open);
    sidebarToggles.forEach(function (toggle) {
      toggle.setAttribute("aria-expanded", open ? "true" : "false");
    });
    if (!open && focusToggle) {
      var visibleToggle = Array.prototype.find.call(sidebarToggles, function (toggle) {
        return toggle.getClientRects().length > 0;
      });
      if (visibleToggle) visibleToggle.focus();
    }
  }

  if (sidebar) {
    sidebarToggles.forEach(function (toggle) {
      toggle.setAttribute("aria-controls", "adminSidebar");
      toggle.setAttribute("aria-expanded", "false");
      toggle.addEventListener("click", function () { setSidebarOpen(!isOpen(), false); });
    });

    if (sidebarOverlay) sidebarOverlay.addEventListener("click", function () { setSidebarOpen(false, true); });

    document.addEventListener("keydown", function (event) {
      if (event.key === "Escape" && isOpen()) setSidebarOpen(false, true);
    });

    window.addEventListener("resize", function () {
      if (window.innerWidth >= 768 && isOpen()) setSidebarOpen(false, false);
    });
  }

  var scrollToTop = document.querySelector(".scroll-to-top");
  if (scrollToTop) {
    function updateScrollToTop() {
      scrollToTop.style.display = window.pageYOffset > 100 ? "block" : "none";
    }
    window.addEventListener("scroll", updateScrollToTop, { passive: true });
    updateScrollToTop();
  }
})();
