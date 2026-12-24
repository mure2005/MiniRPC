package mine.rpc;
import android.app.Activity; import android.net.Uri; import android.os.*; import android.webkit.*; import android.widget.Toast;

/** Inicio de sesión en la web oficial de Discord; el token se queda solo en este móvil. */
public class Login extends Activity {
  final Handler h = new Handler(); WebView w; boolean done;
  static boolean official(String url) {
    Uri u = Uri.parse(url == null ? "" : url);
    return "https".equals(u.getScheme()) && "discord.com".equals(u.getHost());
  }
  public void onCreate(Bundle b) {
    super.onCreate(b); setTitle("Entrar en discord.com");
    w = new WebView(this);
    w.getSettings().setJavaScriptEnabled(true); w.getSettings().setDomStorageEnabled(true);
    w.setWebViewClient(new WebViewClient()); setContentView(w);
    w.loadUrl("https://discord.com/login");
    h.postDelayed(new Runnable(){ public void run(){
      if (done) return;
      String url = w.getUrl();
      if (official(url) && !url.contains("/login"))
        w.evaluateJavascript("(function(){var f=document.createElement('iframe');document.body.appendChild(f);var t=f.contentWindow.localStorage.getItem('token');f.remove();return t})()",
          new ValueCallback<String>(){ public void onReceiveValue(String v){ save(v); }});
      h.postDelayed(this, 2000);
    }}, 2000);
  }
  void save(String v) {
    if (done || v == null || v.equals("null") || v.length() < 20) return;
    done = true;
    getSharedPreferences("c",0).edit().putString("token", v.replace("\\", "").replace("\"", "")).apply();
    Toast.makeText(this, "Sesión guardada", 1).show();
    setResult(RESULT_OK); finish();
  }
  protected void onDestroy() {
    done = true; h.removeCallbacksAndMessages(null);
    CookieManager.getInstance().removeAllCookies(null); WebStorage.getInstance().deleteAllData(); w.destroy();
    super.onDestroy();
  }
}
