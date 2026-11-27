(function () {
  "use strict";

  var sidebar = document.querySelector(".sidebar");
  var sidebarToggles = document.querySelectorAll("#sidebarToggle, #sidebarToggleTop");

  if (sidebar) {
    sidebarToggles.forEach(function (toggle) {
      toggle.addEventListener("click", function () {
        document.body.classList.toggle("sidebar-toggled");
        sidebar.classList.toggle("toggled");
      });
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
