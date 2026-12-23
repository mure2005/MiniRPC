package mine.rpc;
import android.content.*; import android.graphics.*; import android.graphics.drawable.Drawable;
import java.io.*; import java.net.*; import javax.net.ssl.HttpsURLConnection; import org.json.*;

/** Sube una imagen al webhook y la convierte en un asset que el RPC puede mostrar. */
class Images {
  static String get(Context c, String key, Bitmap art, String pkg) throws Exception {
    SharedPreferences p = c.getSharedPreferences("c",0), cache = c.getSharedPreferences("img",0);
    String hook = p.getString("hook",""), id = p.getString("appid","");
    String k = "v2|" + id + "|" + key; long now = System.currentTimeMillis();
    if (now - cache.getLong("t" + k, 0) < 12 * 3600000L) return cache.getString(k, null);
    if (now - cache.getLong("f" + k, 0) < 300000L) return null;
    cache.edit().putLong("f" + k, now).apply();

    Bitmap b = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888);
    Canvas canvas = new Canvas(b);
    if (art != null) canvas.drawBitmap(art, null, new Rect(0,0,256,256), new Paint(Paint.FILTER_BITMAP_FLAG));
    else { Drawable d = c.getPackageManager().getApplicationIcon(pkg); d.setBounds(0,0,256,256); d.draw(canvas); }
    ByteArrayOutputStream png = new ByteArrayOutputStream(); b.compress(Bitmap.CompressFormat.PNG, 100, png);

    ByteArrayOutputStream body = new ByteArrayOutputStream();
    body.write("--mrpc\r\nContent-Disposition: form-data; name=\"files[0]\"; filename=\"i.png\"\r\nContent-Type: image/png\r\n\r\n".getBytes("UTF-8"));
    body.write(png.toByteArray()); body.write("\r\n--mrpc--\r\n".getBytes("UTF-8"));
    String url = new JSONObject(post(hook + (hook.contains("?") ? "&" : "?") + "wait=true", "multipart/form-data; boundary=mrpc", null, body.toByteArray()))
      .getJSONArray("attachments").getJSONObject(0).getString("url");
    // La imagen ya está en Discord: se referencia directamente, conservando la firma del enlace.
    int at = url.indexOf("/attachments/");
    if (at < 0) throw new IOException("enlace raro del webhook");
    String asset = "mp:" + url.substring(at + 1);
    cache.edit().putString(k, asset).putLong("t" + k, now).apply();
    return asset;
  }
  static String post(String url, String type, String auth, byte[] body) throws Exception {
    HttpsURLConnection h = (HttpsURLConnection) new URL(url).openConnection();
    h.setConnectTimeout(15000); h.setReadTimeout(15000); h.setDoOutput(true);
    h.setRequestProperty("Content-Type", type); h.setRequestProperty("User-Agent", "MiniRPC/0.7");
    if (auth != null) h.setRequestProperty("Authorization", auth);
    OutputStream o = h.getOutputStream(); o.write(body); o.close();
    if (h.getResponseCode() >= 300) throw new IOException((auth == null ? "webhook " : "assets ") + h.getResponseCode());
    BufferedReader r = new BufferedReader(new InputStreamReader(h.getInputStream(), "UTF-8"));
    StringBuilder s = new StringBuilder(); String line; while ((line = r.readLine()) != null) s.append(line);
    r.close(); return s.toString();
  }
}
