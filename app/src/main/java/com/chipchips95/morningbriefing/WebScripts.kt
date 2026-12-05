package com.chipchips95.morningbriefing

/** 웹 페이지에 넣는 스크립트. 사이트 코드는 건드리지 않고 앱 쪽에서만 덧붙입니다. */
object WebScripts {

    /** 문서 시작 시점에 테마를 먼저 걸어 깜빡임을 줄입니다. 사이트는 :root[data-theme] 를 지원합니다. */
    fun themeBoot(theme: String) =
        "document.documentElement.setAttribute('data-theme','${if (theme == "dark") "dark" else "light"}');"

    /** 상세 패널이 열려 있으면 닫고 true, 아니면 false. */
    const val CLOSE_PANEL = """
(function(){
  var p = document.getElementById('peek');
  if (p && p.classList.contains('on')) {
    var c = document.getElementById('pclose');
    if (c) { c.click(); return true; }
  }
  return false;
})();
"""

    /** 상단 라이트/다크 토글 버튼 + 패널 열림 상태를 앱에 알려 주는 감시자. 여러 번 넣어도 한 번만 동작합니다. */
    const val UI = """
(function(){
  if (window.__mbInstalled) return; window.__mbInstalled = true;
  var root = document.documentElement;
  var SUN = '<svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><circle cx="12" cy="12" r="4.2"/><path d="M12 2v2.2M12 19.8V22M2 12h2.2M19.8 12H22M4.9 4.9l1.6 1.6M17.5 17.5l1.6 1.6M4.9 19.1l1.6-1.6M17.5 6.5l1.6-1.6"/></svg>';
  var MOON = '<svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="2" stroke-linejoin="round"><path d="M20.5 14.2A8.5 8.5 0 1 1 9.8 3.5a6.8 6.8 0 0 0 10.7 10.7z"/></svg>';
  var css = document.createElement('style');
  css.textContent =
    'header.top{position:relative}' +
    'header.top h1{padding-right:56px}' +
    '.mb-theme{position:absolute;top:clamp(22px,3.4vw,42px);right:max(4vw,16px);width:44px;height:44px;' +
    'display:flex;align-items:center;justify-content:center;padding:0;border:1px solid var(--line);' +
    'border-radius:50%;background:var(--card);color:var(--ink);cursor:pointer;-webkit-tap-highlight-color:transparent}' +
    '.mb-theme:active{background:var(--soft)}';
  document.head.appendChild(css);

  var b = document.createElement('button');
  b.type = 'button'; b.className = 'mb-theme';
  function cur(){ return root.getAttribute('data-theme') === 'dark' ? 'dark' : 'light'; }
  function paint(t){
    b.innerHTML = t === 'dark' ? SUN : MOON;
    b.setAttribute('aria-label', t === 'dark' ? '라이트 모드로 바꾸기' : '다크 모드로 바꾸기');
  }
  b.addEventListener('click', function(){
    var t = cur() === 'dark' ? 'light' : 'dark';
    root.setAttribute('data-theme', t); paint(t);
    if (window.MB) MB.setTheme(t);
  });
  (document.querySelector('header.top') || document.body).appendChild(b);
  paint(cur());

  var peek = document.getElementById('peek');
  function report(){ if (window.MB) MB.setPanelOpen(!!(peek && peek.classList.contains('on'))); }
  if (peek) new MutationObserver(report).observe(peek, {attributes:true, attributeFilter:['class']});
  report();
})();
"""
}
