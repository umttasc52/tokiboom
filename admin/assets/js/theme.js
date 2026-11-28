(function () {
  "use strict";

  var sidebar = document.querySelector(".sidebar");
  var sidebarToggles = document.querySelectorAll("#sidebarToggle, #sidebarToggleTop");
  var isOpen = function () { return document.body.classList.contains("sidebar-toggled"); };

  function setSidebarOpen(open, focusToggle) {
    if (!sidebar) return;
    document.body.classList.toggle("sidebar-toggled", open);
    sidebar.classList.toggle("toggled", open);
    sidebarToggles.forEach(function (toggle) {
      toggle.setAttribute("aria-expanded", open ? "true" : "false");
    });
    if (!open && focusToggle && sidebarToggles[0]) sidebarToggles[0].focus();
  }

  if (sidebar) {
    sidebarToggles.forEach(function (toggle) {
      toggle.setAttribute("aria-controls", "accordionSidebar");
      toggle.setAttribute("aria-expanded", "false");
      toggle.addEventListener("click", function () { setSidebarOpen(!isOpen(), false); });
    });

    document.addEventListener("click", function (event) {
      if (window.innerWidth >= 768 || !isOpen()) return;
      var target = event.target;
      if (target === document.body || (target && target.matches && target.matches("body:before"))) {
        setSidebarOpen(false, false);
      }
    });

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
