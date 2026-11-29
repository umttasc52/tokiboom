(function(){
"use strict";
var sidebar=document.getElementById("adminSidebar");
var desktopToggle=document.getElementById("sidebarToggle");
var mobileToggle=document.getElementById("sidebarToggleTop");
var overlay=document.getElementById("sidebarOverlay");
var mobileQuery=window.matchMedia("(max-width:767.98px)");
function setState(expanded,focusToggle){
 var mobile=mobileQuery.matches;
 document.body.classList.toggle("sidebar-expanded",mobile&&expanded);
 document.body.classList.toggle("sidebar-collapsed",!mobile&&!expanded);
 if(overlay)overlay.hidden=!(mobile&&expanded);
 document.body.style.overflow=mobile&&expanded?"hidden":"";
 if(desktopToggle){
  desktopToggle.setAttribute("aria-expanded",expanded&&!mobile?"true":"false");
  desktopToggle.setAttribute("aria-label",expanded?"Collapse sidebar":"Expand sidebar");
  var icon=desktopToggle.querySelector(".admin-icon");if(icon)icon.textContent=expanded?"‹":"›";
 }
 if(mobileToggle){
  mobileToggle.setAttribute("aria-expanded",mobile&&expanded?"true":"false");
  mobileToggle.setAttribute("aria-label",mobile&&expanded?"Close navigation menu":"Open navigation menu");
  var mobileIcon=mobileToggle.querySelector(".admin-icon");if(mobileIcon)mobileIcon.textContent=mobile&&expanded?"×":"☰";
 }
 if(!expanded&&focusToggle){var target=mobile?mobileToggle:desktopToggle;if(target)target.focus();}
}
if(!sidebar)return;
if(desktopToggle)desktopToggle.addEventListener("click",function(){setState(document.body.classList.contains("sidebar-collapsed"),false);});
if(mobileToggle)mobileToggle.addEventListener("click",function(){setState(!document.body.classList.contains("sidebar-expanded"),false);});
if(overlay)overlay.addEventListener("click",function(){setState(false,true);});
document.addEventListener("keydown",function(e){if(e.key==="Escape"&&document.body.classList.contains("sidebar-expanded"))setState(false,true);});
function breakpointChanged(){setState(false,false);}
if(typeof mobileQuery.addEventListener==="function")mobileQuery.addEventListener("change",breakpointChanged);else if(typeof mobileQuery.addListener==="function")mobileQuery.addListener(breakpointChanged);
setState(false,false);
})();