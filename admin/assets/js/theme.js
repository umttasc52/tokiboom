(function () {
  "use strict";

  var sidebar = document.querySelector(".sidebar");
  var sidebarToggles = document.querySelectorAll("#sidebarToggle, #sidebarToggleTop");
  var desktopToggle = document.getElementById("sidebarToggle");
  var sidebarOverlay = document.getElementById("sidebarOverlay");
  var mobileQuery = window.matchMedia("(max-width: 767.98px)");
  var isOpen = function () { return document.body.classList.contains("sidebar-toggled"); };

  function setSidebarOpen(open, focusToggle) {
    if (!sidebar) return;
    var mobile = mobileQuery.matches;
    document.body.classList.toggle("sidebar-toggled", open);
    sidebar.classList.toggle("toggled", open);
    if (sidebarOverlay) sidebarOverlay.hidden = !(mobile && open);
    document.body.style.overflow = mobile && open ? "hidden" : "";

    sidebarToggles.forEach(function (toggle) {
      var expanded = mobile ? open : !open;
      toggle.setAttribute("aria-expanded", expanded ? "true" : "false");
    });

    if (desktopToggle) {
      var collapsed = !mobile && open;
      desktopToggle.setAttribute("aria-label", collapsed ? "Expand sidebar" : "Collapse sidebar");
      var icon = desktopToggle.querySelector("i");
      if (icon) icon.className = collapsed ? "fas fa-angle-right" : "fas fa-angle-left";
    }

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
      toggle.addEventListener("click", function () {
        setSidebarOpen(!isOpen(), false);
      });
    });

    if (sidebarOverlay) {
      sidebarOverlay.addEventListener("click", function () {
        setSidebarOpen(false, true);
      });
    }

    document.addEventListener("keydown", function (event) {
      if (event.key === "Escape" && isOpen()) setSidebarOpen(false, true);
    });

    function handleBreakpointChange() {
      setSidebarOpen(false, false);
    }
    if (typeof mobileQuery.addEventListener === "function") {
      mobileQuery.addEventListener("change", handleBreakpointChange);
    } else if (typeof mobileQuery.addListener === "function") {
      mobileQuery.addListener(handleBreakpointChange);
    }

    window.addEventListener("resize", function () {
      if (window.innerWidth >= 768 && isOpen()) setSidebarOpen(false, false);
    });

    setSidebarOpen(false, false);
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