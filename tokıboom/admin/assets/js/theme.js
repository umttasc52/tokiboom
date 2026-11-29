(function(){
"use strict";
var sidebar=document.getElementById("adminSidebar"),mobileToggle=document.getElementById("sidebarToggleTop"),desktopToggle=document.getElementById("sidebarToggle"),overlay=document.getElementById("sidebarOverlay"),mobileQuery=window.matchMedia("(max-width:767.98px)");
function setOpen(open,restoreFocus){
 var mobile=mobileQuery.matches;
 document.body.classList.toggle("sidebar-expanded",mobile&&open);
 document.body.classList.toggle("sidebar-collapsed",!mobile&&!open);
 if(overlay)overlay.hidden=!(mobile&&open);
 document.body.style.overflow=mobile&&open?"hidden":"";
 if(mobileToggle){mobileToggle.setAttribute("aria-expanded",mobile&&open?"true":"false");mobileToggle.setAttribute("aria-label",mobile&&open?"Menüyü kapat":"Menüyü aç");var i=mobileToggle.querySelector(".admin-icon");if(i)i.textContent=mobile&&open?"×":"☰";}
 if(desktopToggle){desktopToggle.setAttribute("aria-expanded",!mobile&&open?"true":"false");desktopToggle.setAttribute("aria-label",open?"Menüyü daralt":"Menüyü genişlet");var d=desktopToggle.querySelector(".admin-icon");if(d)d.textContent=open?"‹":"›";}
 if(!open&&restoreFocus){var target=mobile?mobileToggle:desktopToggle;if(target)target.focus();}
}
if(!sidebar)return;
if(mobileToggle)mobileToggle.addEventListener("click",function(){setOpen(!document.body.classList.contains("sidebar-expanded"),false);});
if(desktopToggle)desktopToggle.addEventListener("click",function(){setOpen(document.body.classList.contains("sidebar-collapsed"),false);});
if(overlay)overlay.addEventListener("click",function(){setOpen(false,true);});

document.addEventListener("submit", function (event) {
  var form = event.target;
  if (form && form.dataset && form.dataset.confirm && !window.confirm(form.dataset.confirm)) {
    event.preventDefault();
  }
});

document.addEventListener("keydown",function(e){if(e.key==="Escape"&&document.body.classList.contains("sidebar-expanded"))setOpen(false,true);});
function changed(){setOpen(false,false);}
if(typeof mobileQuery.addEventListener==="function")mobileQuery.addEventListener("change",changed);else if(typeof mobileQuery.addListener==="function")mobileQuery.addListener(changed);
setOpen(false,false);
})();