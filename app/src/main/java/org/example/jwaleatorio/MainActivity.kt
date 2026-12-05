package org.example.jwaleatorio

import android.annotation.SuppressLint
import android.app.Activity
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout

class MainActivity : Activity() {

    private lateinit var root: FrameLayout
    private lateinit var web: WebView
    private var customView: View? = null
    private var customCallback: WebChromeClient.CustomViewCallback? = null

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        root = FrameLayout(this)
        web = WebView(this)
        root.addView(web, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        setContentView(root)

        WebView.setWebContentsDebuggingEnabled(true) // permite depurar via chrome://inspect

        web.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            mediaPlaybackRequiresUserGesture = false
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
        }

        web.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView, url: String) {
                view.evaluateJavascript(AUTO_SCRIPT, null)
            }
        }

        web.webChromeClient = object : WebChromeClient() {
            override fun onShowCustomView(view: View, callback: CustomViewCallback) {
                if (customView != null) { callback.onCustomViewHidden(); return }
                customView = view
                customCallback = callback
                web.visibility = View.GONE
                root.addView(view, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            }

            override fun onHideCustomView() {
                customView?.let { root.removeView(it) }
                customView = null
                customCallback?.onCustomViewHidden()
                customCallback = null
                web.visibility = View.VISIBLE
            }
        }

        web.loadUrl(START_URL)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_DPAD_RIGHT,
                KeyEvent.KEYCODE_MEDIA_NEXT,
                KeyEvent.KEYCODE_CHANNEL_UP -> {
                    web.evaluateJavascript("window.__jwNext && window.__jwNext()", null)
                    return true
                }
                KeyEvent.KEYCODE_DPAD_CENTER,
                KeyEvent.KEYCODE_ENTER,
                KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                    web.evaluateJavascript("window.__jwToggle && window.__jwToggle()", null)
                    return true
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (customView != null) {
            (web.webChromeClient as WebChromeClient).onHideCustomView()
        } else {
            super.onBackPressed()
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_FULLSCREEN or
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        }
    }

    override fun onPause() { super.onPause(); web.onPause() }
    override fun onResume() { super.onResume(); web.onResume() }
    override fun onDestroy() { web.destroy(); super.onDestroy() }

    companion object {
        private const val START_URL = "https://www.jw.org/pt/biblioteca/videos/"

        private val AUTO_SCRIPT = """
(function () {
  if (window.__jwAuto) return;
  window.__jwAuto = true;

  var DEBUG = true;
  var LIST = '$START_URL';
  var userPaused = false;
  var lastClick = 0;
  var endedTimer = null;
  var stuckSince = 0;

  function pick(arr) { return arr[Math.floor(Math.random() * arr.length)]; }
  function visible(el) { var r = el.getBoundingClientRect(); return r.width > 0 && r.height > 0; }

  var st = document.createElement('style');
  st.textContent =
    '.jw-fs-hide{display:none!important}' +
    '.jw-fs-anc{transform:none!important;filter:none!important;perspective:none!important;' +
      'contain:none!important;overflow:visible!important;}' +
    '.jw-fs-root{position:fixed!important;top:0!important;left:0!important;' +
      'width:100vw!important;height:100vh!important;max-width:none!important;max-height:none!important;' +
      'margin:0!important;padding:0!important;z-index:2147483646!important;' +
      'background:#000!important;transform:none!important;}' +
    '.jw-fs-root video{position:absolute!important;top:0!important;left:0!important;' +
      'width:100%!important;height:100%!important;object-fit:contain!important;background:#000!important;}' +
    'html,body{overflow:hidden!important;}';
  document.head.appendChild(st);

  var dbg = document.createElement('div');
  dbg.className = 'jw-dbg';
  dbg.style.cssText = 'position:fixed;top:0;left:0;z-index:2147483647;background:#c00;' +
    'color:#fff;font:14px monospace;padding:4px 8px;display:' + (DEBUG ? 'block' : 'none');
  document.body.appendChild(dbg);
  function log(t) { dbg.textContent = t; }

  function clearFs() {
    ['jw-fs-hide', 'jw-fs-anc', 'jw-fs-root'].forEach(function (c) {
      var list = document.getElementsByClassName(c);
      while (list.length) list[0].classList.remove(c);
    });
  }

  function applyFs(v) {
    var root = (v.closest && v.closest('.jwplayer')) || v.parentElement;
    if (!root) return;
    root.classList.add('jw-fs-root');
    var n = root;
    while (n && n !== document.body && n !== document.documentElement) {
      var p = n.parentElement;
      if (!p) break;
      p.classList.add('jw-fs-anc');
      for (var i = 0; i < p.children.length; i++) {
        var ch = p.children[i];
        if (ch !== n && !ch.classList.contains('jw-dbg')) ch.classList.add('jw-fs-hide');
      }
      n = p;
    }
  }

  function realVideo() {
    var vs = document.querySelectorAll('video');
    for (var i = 0; i < vs.length; i++) {
      var v = vs[i];
      if (visible(v) && (v.currentSrc || v.src)) return v;
    }
    return null;
  }

  window.__jwNext = function () {
    clearFs();
    var here = location.href.split('#')[0];
    if (here === LIST) { location.reload(); } else { location.href = LIST; }
  };

  window.__jwToggle = function () {
    var v = realVideo();
    if (!v) return;
    if (v.paused) { userPaused = false; v.play(); } else { userPaused = true; v.pause(); }
  };

  function findAssistirAgora() {
    var els = document.querySelectorAll('a,button,[role="button"]');
    for (var i = 0; i < els.length; i++) {
      var t = (els[i].textContent || '').replace(/\s+/g, ' ').trim();
      if (/^assistir agora${'$'}/i.test(t) && visible(els[i])) return els[i];
    }
    return null;
  }

  setInterval(function () {
    var v = realVideo();

    if (v) {
      if (!v.__jw) {
        v.__jw = true;
        v.addEventListener('ended', function () {
          clearTimeout(endedTimer);
          endedTimer = setTimeout(function () {
            var cur = realVideo();
            if (!cur || cur.ended || cur.paused) window.__jwNext();
          }, 5000);
        });
        v.addEventListener('error', function () { setTimeout(window.__jwNext, 3000); });
      }

      v.muted = false;
      if (v.paused && !v.ended && !userPaused) { v.play().catch(function () {}); }

      var playing = !v.paused && v.readyState >= 2;
      if (playing) { applyFs(v); } else { clearFs(); }

      if (playing || userPaused) {
        stuckSince = 0;
      } else if (!stuckSince) {
        stuckSince = Date.now();
      } else if (Date.now() - stuckSince > 60000) {
        stuckSince = 0;
        window.__jwNext();
        return;
      }

      var buf = 0;
      try { if (v.buffered.length) buf = Math.round(v.buffered.end(v.buffered.length - 1) - v.currentTime); } catch (e) {}
      log('video | paused=' + v.paused + ' rs=' + v.readyState + ' ' +
        v.videoWidth + 'x' + v.videoHeight + ' t=' + Math.round(v.currentTime) +
        ' buf=' + buf + 's err=' + (v.error ? v.error.code : '-'));
      return;
    }

    stuckSince = 0;
    if (document.getElementsByClassName('jw-fs-root').length) clearFs();

    var btn = findAssistirAgora();
    log('sem video | botao=' + (btn ? 'sim' : 'nao') + ' | videos no DOM=' +
      document.querySelectorAll('video').length);

    if (Date.now() - lastClick < 4000) return;

    if (btn) { lastClick = Date.now(); btn.click(); return; }

    var items = Array.prototype.filter.call(
      document.querySelectorAll('a[href*="mediaitems"]'), visible);
    if (items.length) { lastClick = Date.now(); pick(items).click(); return; }

    var cats = Array.prototype.filter.call(
      document.querySelectorAll('a[href*="/categories/"]'), visible);
    if (cats.length) { lastClick = Date.now(); pick(cats).click(); }
  }, 1500);
})();
""".trimIndent()
    }
}
