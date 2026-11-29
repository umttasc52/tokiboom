(function () {
  "use strict";

  var sidebar = document.getElementById("adminSidebar");
  var mobileToggle = document.getElementById("sidebarToggleTop");
  var desktopToggle = document.getElementById("sidebarToggle");
  var overlay = document.getElementById("sidebarOverlay");
  var mobileQuery = window.matchMedia("(max-width: 767px)");

  function isMobile() {
    return mobileQuery.matches;
  }

  function setOpen(open, restoreFocus) {
    var mobile = isMobile();

    document.body.classList.toggle("sidebar-expanded", mobile && open);
    document.body.classList.toggle("sidebar-collapsed", !mobile && !open);

    if (overlay) {
      overlay.hidden = !(mobile && open);
    }

    document.body.style.overflow = mobile && open ? "hidden" : "";

    if (mobileToggle) {
      mobileToggle.setAttribute("aria-expanded", mobile && open ? "true" : "false");
      mobileToggle.setAttribute("aria-label", mobile && open ? "Close navigation" : "Open navigation");
      var icon = mobileToggle.querySelector(".admin-icon");
      if (icon) icon.textContent = mobile && open ? "×" : "☰";
    }

    if (desktopToggle) {
      desktopToggle.setAttribute("aria-expanded", !mobile && open ? "true" : "false");
      desktopToggle.setAttribute("aria-label", open ? "Collapse sidebar" : "Expand sidebar");
      var desktopIcon = desktopToggle.querySelector(".admin-icon");
      if (desktopIcon) desktopIcon.textContent = open ? "‹" : "›";
    }

    if (!open && restoreFocus) {
      var target = mobile ? mobileToggle : desktopToggle;
      if (target) target.focus();
    }
  }

  if (sidebar) {
    if (mobileToggle) {
      mobileToggle.addEventListener("click", function () {
        var nextOpen = isMobile()
          ? !document.body.classList.contains("sidebar-expanded")
          : document.body.classList.contains("sidebar-collapsed");
        setOpen(nextOpen, false);
      });
    }

    if (desktopToggle) {
      desktopToggle.addEventListener("click", function () {
        setOpen(document.body.classList.contains("sidebar-collapsed"), false);
      });
    }

    if (overlay) {
      overlay.addEventListener("click", function () {
        setOpen(false, true);
      });
    }

    sidebar.addEventListener("click", function (event) {
      var link = event.target.closest("a");
      if (link && isMobile()) setOpen(false, false);
    });

    document.addEventListener("keydown", function (event) {
      if (event.key === "Escape") {
        if (document.body.classList.contains("sidebar-expanded")) {
          setOpen(false, true);
        }

        var openMenu = document.querySelector(".admin-menu[open]");
        if (openMenu) {
          openMenu.removeAttribute("open");
          var summary = openMenu.querySelector("summary");
          if (summary) summary.focus();
        }
      }
    });

    var handleViewportChange = function () {
      setOpen(!isMobile(), false);
    };

    if (typeof mobileQuery.addEventListener === "function") {
      mobileQuery.addEventListener("change", handleViewportChange);
    } else if (typeof mobileQuery.addListener === "function") {
      mobileQuery.addListener(handleViewportChange);
    }

    setOpen(!isMobile(), false);
  }

  document.addEventListener("click", function (event) {
    var openMenu = document.querySelector(".admin-menu[open]");
    if (openMenu && !openMenu.contains(event.target)) {
      openMenu.removeAttribute("open");
    }
  });

  document.addEventListener("submit", function (event) {
    var form = event.target;
    if (form && form.dataset && form.dataset.confirm &&
        !window.confirm(form.dataset.confirm)) {
      event.preventDefault();
    }
  });

  document.querySelectorAll(".scroll-to-top").forEach(function (link) {
    link.addEventListener("click", function (event) {
      var target = document.querySelector(link.getAttribute("href"));
      if (target) {
        event.preventDefault();
        target.scrollIntoView({ behavior: "smooth", block: "start" });
      }
    });
  });
})();
