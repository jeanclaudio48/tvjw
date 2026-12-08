package org.example.jwaleatorio

import android.annotation.SuppressLint
import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private lateinit var root: FrameLayout
    private lateinit var web: WebView
    private lateinit var loading: FrameLayout
    private var customView: View? = null
    private var customCallback: WebChromeClient.CustomViewCallback? = null
    private var injected = false

    /** Ponte chamada pelo JavaScript da página para mostrar/esconder a tela "Carregando". */
    inner class Bridge {
        @JavascriptInterface
        fun state(playing: Boolean) {
            runOnUiThread { setLoading(!playing) }
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()

    private fun setLoading(show: Boolean) {
        val target = if (show) View.VISIBLE else View.GONE
        if (loading.visibility != target) loading.visibility = target
        if (show && root.indexOfChild(loading) != root.childCount - 1) loading.bringToFront()
    }

    private fun buildLoading(): FrameLayout {
        return FrameLayout(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(22, 37, 55), Color.rgb(12, 21, 33), Color.rgb(6, 12, 21))
            )
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
            val content = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(32), dp(16), dp(32), dp(16))
            }
            fun label(value: String, size: Float, color: Int, family: String): TextView =
                TextView(this@MainActivity).apply {
                    text = value
                    textSize = size
                    setTextColor(color)
                    gravity = Gravity.CENTER
                    typeface = Typeface.create(family, Typeface.NORMAL)
                    includeFontPadding = false
                }
            fun addLabel(view: TextView, top: Int) {
                content.addView(view, LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(top) })
            }
            content.addView(LoadingIndicator(this@MainActivity), LinearLayout.LayoutParams(dp(84), dp(84)))
            addLabel(label("JW On Demand", 12f, Color.rgb(145, 190, 218), "sans-serif-medium").apply {
                letterSpacing = 0.22f
            }, 24)
            addLabel(label("Preparando o vídeo", 30f, Color.rgb(243, 247, 252), "sans-serif-medium"), 10)
            addLabel(label("A reprodução começará automaticamente.", 15f, Color.rgb(172, 188, 205), "sans-serif"), 12)
            addView(content, FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER
            ))
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        root = FrameLayout(this)
        web = WebView(this)
        root.addView(web, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        loading = buildLoading()
        root.addView(loading, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        setContentView(root)

        WebView.setWebContentsDebuggingEnabled(false)

        web.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            mediaPlaybackRequiresUserGesture = false
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            blockNetworkImage = true // não baixa imagens: a página carrega bem mais rápido
            cacheMode = WebSettings.LOAD_DEFAULT
            databaseEnabled = true
            // Faz o WebView se identificar como um Chrome comum, igual ao navegador
            userAgentString = userAgentString.replace("; wv", "").replace("Version/4.0 ", "")
        }
        web.addJavascriptInterface(Bridge(), "JWBridge")

        web.webViewClient = object : WebViewClient() {
            override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                injected = false
                setLoading(true)
            }

            override fun onPageCommitVisible(view: WebView, url: String) {
                // Garante a injeção no documento novo, mesmo se o progresso chegou cedo.
                view.evaluateJavascript(AUTO_SCRIPT, null)
            }

            override fun onPageFinished(view: WebView, url: String) {
                view.evaluateJavascript(AUTO_SCRIPT, null)
            }
        }

        web.webChromeClient = object : WebChromeClient() {
            // Injeta o script antes da página terminar de carregar tudo
            override fun onProgressChanged(view: WebView, newProgress: Int) {
                if (newProgress >= 25 && !injected) {
                    injected = true
                    view.evaluateJavascript(AUTO_SCRIPT, null)
                }
            }

            override fun onShowCustomView(view: View, callback: CustomViewCallback) {
                if (customView != null) { callback.onCustomViewHidden(); return }
                customView = view
                customCallback = callback
                web.visibility = View.GONE
                root.addView(view, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                if (loading.visibility == View.VISIBLE) loading.bringToFront()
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
                    Toast.makeText(this, "Próximo vídeo", Toast.LENGTH_SHORT).show()
                    web.evaluateJavascript("window.__jwSkip && window.__jwSkip()", null)
                    return true
                }
                KeyEvent.KEYCODE_DPAD_LEFT,
                KeyEvent.KEYCODE_MEDIA_PREVIOUS,
                KeyEvent.KEYCODE_CHANNEL_DOWN -> {
                    Toast.makeText(this, "Recomeçando...", Toast.LENGTH_SHORT).show()
                    setLoading(true)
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

  function start() {
    var DEBUG = false;
    var QUALITY = ''; // vazio = mantém a qualidade padrão do site. Para reduzir, use '480' ou '360'.
    var LIST = '$START_URL';
    var userPaused = false;
    var lastClick = 0;
    var lastClickStage = 0;
    var lastClickRoute = '';
    var lastClickSignature = '';
    var endedTimer = null;
    var stuckSince = 0;
    var lastReport = null;

    function pick(arr) { return arr[Math.floor(Math.random() * arr.length)]; }
    function visible(el) { var r = el.getBoundingClientRect(); return r.width > 0 && r.height > 0; }

    function report(playing) {
      if (lastReport === playing) return;
      lastReport = playing;
      try { if (window.JWBridge) window.JWBridge.state(playing); } catch (e) {}
    }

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
    function log(t) { if (DEBUG) dbg.textContent = t; }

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

    // Tenta escolher uma resolução menor no menu de engrenagem do player, para o vídeo
    // começar mais rápido. Se não achar a engrenagem ou a opção, não faz nada.
    function lowerQuality(v) {
      if (v.__q) return;
      v.__q = true;
      if (!QUALITY) return;
      var reGear = /config|setting|ajust|qualid|resolu|gear|cog/i;
      function attr(e) {
        return (e.getAttribute('aria-label') || '') + ' ' + (e.getAttribute('title') || '') + ' ' +
          (typeof e.className === 'string' ? e.className : '') + ' ' + (e.id || '');
      }
      setTimeout(function () {
        try {
          var sc = v;
          for (var i = 0; i < 8 && sc.parentElement; i++) sc = sc.parentElement;
          var els = sc.querySelectorAll('button,[role="button"],a,[aria-label],[title]');
          var gear = null;
          for (var j = 0; j < els.length; j++) {
            if (reGear.test(attr(els[j]))) { gear = els[j]; break; }
          }
          if (!gear) return;
          gear.click();
          setTimeout(function () {
            try {
              var want = QUALITY + 'p';
              var all = sc.querySelectorAll('li,button,a,span,div,[role]');
              var target = null;
              for (var k = 0; k < all.length; k++) {
                var t = (all[k].textContent || '').replace(/\s+/g, '').toLowerCase();
                if (t.indexOf(want) === 0 && t.length <= want.length + 6 && visible(all[k])) {
                  target = all[k]; break;
                }
              }
              if (target) {
                target.click();
                // se o menu continuar aberto, fecha clicando de novo na engrenagem
                setTimeout(function () { if (visible(target)) gear.click(); }, 600);
              } else {
                gear.click(); // não achou a opção: fecha o menu
              }
            } catch (e) {}
          }, 500);
        } catch (e) {}
      }, 1500);
    }

    window.__jwNext = function () {
      clearFs();
      report(false);
      var here = location.href.split('#')[0];
      if (here === LIST) { location.reload(); } else { location.href = LIST; }
    };

    // Procura o botão "próximo" do player (ícone |>) perto do <video>.
    // 1) por nome (aria-label, title, id ou classe); 2) pelo botão que vem logo depois do "anterior".
    function findNextBtn(v) {
      var reNext = /next|pr[oó]xim|seguinte/i;
      var rePrev = /prev|anterior/i;
      var reSkip = /segundo|second|[^a-z]5[^0-9]|15/i;
      function txt(e) {
        return (e.getAttribute('aria-label') || '') + ' ' + (e.getAttribute('title') || '') + ' ' +
          (e.id || '') + ' ' + (typeof e.className === 'string' ? e.className : '');
      }
      var n = v;
      for (var lvl = 0; lvl < 8; lvl++) {
        n = n.parentElement;
        if (!n) break;
        var els = n.querySelectorAll('button,[role="button"],a,[aria-label],[title]');
        var prev = null;
        for (var i = 0; i < els.length; i++) {
          var t = txt(els[i]);
          if (reNext.test(t) && !rePrev.test(t) && !reSkip.test(t)) return els[i];
          if (!prev && rePrev.test(t) && !reSkip.test(t)) prev = els[i];
        }
        if (prev && prev.nextElementSibling) {
          var sib = prev.nextElementSibling;
          return sib.querySelector('button,[role="button"],a') || sib;
        }
      }
      return null;
    }

    // Pula para o próximo vídeo da sequência do próprio site.
    // Tenta clicar no botão "próximo" do player; se não achar, leva o vídeo ao fim
    // (o site avança sozinho) e, por último, recomeça pela lista.
    window.__jwSkip = function () {
      var v = realVideo();
      report(false);
      if (!v) { window.__jwNext(); return; }
      try {
        var nb = findNextBtn(v);
        if (nb) { nb.click(); return; }
      } catch (e) {}
      if (isFinite(v.duration) && v.duration > 0) {
        try { v.currentTime = v.duration; return; } catch (e) {}
      }
      window.__jwNext();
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

    // Eventos do DOM e do vídeo disparam verificações rápidas; o intervalo original
    // continua como proteção para mudanças que não geram eventos observáveis.
    var tickTimer = null;
    var tickDue = 0;
    function scheduleTick(delay) {
      var due = Date.now() + delay;
      if (tickTimer !== null && tickDue <= due) return;
      if (tickTimer !== null) clearTimeout(tickTimer);
      tickDue = due;
      tickTimer = setTimeout(function () {
        tickTimer = null;
        tickDue = 0;
        tick();
      }, delay);
    }

    function clickStage(stage, elements) {
      if (!elements.length) return;
      var route = location.href;
      var signature = stage + ':' + elements.map(function (el) {
        return el.getAttribute('href') || (el.textContent || '').trim();
      }).join('|');
      // Só acelera quando a navegação realmente avançou para outra etapa ou
      // mudou de rota E de candidatos. Na mesma tela, mantém a trava de 4 s.
      var advanced = stage > lastClickStage ||
        (route !== lastClickRoute && signature !== lastClickSignature);
      var minGap = advanced ? 300 : 4000;
      var remaining = minGap - (Date.now() - lastClick);
      if (lastClick && remaining > 0) {
        if (advanced) scheduleTick(remaining);
        return;
      }
      lastClick = Date.now();
      lastClickStage = stage;
      lastClickRoute = route;
      lastClickSignature = signature;
      (stage === 3 ? elements[0] : pick(elements)).click();
      scheduleTick(300);
    }

    function tick() {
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

        lowerQuality(v);
        v.muted = false;
        if (v.paused && !v.ended && !userPaused &&
            (!v.__jwPlayAttempt || Date.now() - v.__jwPlayAttempt >= 1000)) {
          v.__jwPlayAttempt = Date.now();
          v.play().catch(function () {});
        }

        var playing = !v.paused && v.readyState >= 2;
        var active = playing || userPaused;
        if (active) { applyFs(v); } else { clearFs(); }
        report(active);

        if (active) {
          stuckSince = 0;
        } else if (!stuckSince) {
          stuckSince = Date.now();
        } else if (Date.now() - stuckSince > 180000) {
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
      report(false);
      if (document.getElementsByClassName('jw-fs-root').length) clearFs();

      var btn = findAssistirAgora();
      log('sem video | botao=' + (btn ? 'sim' : 'nao') + ' | videos no DOM=' +
        document.querySelectorAll('video').length);

      if (btn) { clickStage(3, [btn]); return; }

      var items = Array.prototype.filter.call(
        document.querySelectorAll('a[href*="mediaitems"]'), visible);
      if (items.length) { clickStage(2, items); return; }

      var cats = Array.prototype.filter.call(
        document.querySelectorAll('a[href*="/categories/"]'), visible);
      if (cats.length) clickStage(1, cats);
    }

    if (window.MutationObserver) {
      new MutationObserver(function () {
        // Durante a reprodução, evita examinar a página a cada mudança do player.
        if (lastReport !== true) scheduleTick(100);
      }).observe(document.body, {
        childList: true, subtree: true, attributes: true,
        attributeFilter: ['src', 'href', 'hidden', 'aria-hidden']
      });
    }
    ['loadstart', 'loadedmetadata', 'loadeddata', 'canplay', 'playing', 'pause', 'emptied'].forEach(function (name) {
      document.addEventListener(name, function (event) {
        if (event.target && event.target.tagName === 'VIDEO') scheduleTick(0);
      }, true);
    });
    window.addEventListener('popstate', function () { scheduleTick(100); });
    window.addEventListener('hashchange', function () { scheduleTick(100); });
    setInterval(function () { scheduleTick(0); }, 1000);
    tick();
  }

  if (document.body && document.head) { start(); }
  else { document.addEventListener('DOMContentLoaded', start, { once: true }); }
})();
""".trimIndent()
    }
}
