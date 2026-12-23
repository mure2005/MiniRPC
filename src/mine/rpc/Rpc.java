package mine.rpc;
import android.app.usage.*; import android.content.*; import android.media.MediaMetadata; import android.media.session.*;
import android.service.notification.NotificationListenerService; import android.service.notification.StatusBarNotification;
import org.json.*;

public class Rpc extends NotificationListenerService {
  static volatile String status = "activa el acceso a notificaciones";
  volatile boolean on; volatile Gateway g; Thread loop; String app;
  public void onCreate() { super.onCreate(); Crash.install(this); start(); }
  public void onListenerConnected() { start(); }
  static volatile boolean running;
  android.os.PowerManager.WakeLock cpu; android.net.wifi.WifiManager.WifiLock wifi;
  synchronized void start() {
    if (on) return; on = true; running = true; status = "arrancando...";
    cpu = ((android.os.PowerManager) getSystemService(Context.POWER_SERVICE)).newWakeLock(android.os.PowerManager.PARTIAL_WAKE_LOCK, "minirpc"); cpu.acquire();
    wifi = ((android.net.wifi.WifiManager) getSystemService(Context.WIFI_SERVICE)).createWifiLock("minirpc"); wifi.acquire();
    loop = new Thread() { public void run() { String last = null; long retry = 0;
      while (on && loop == this) {
        try {
          String token = getSharedPreferences("c",0).getString("token","");
          if (token.length() == 0) status = "falta el token";
          else {
            boolean xbox = getSharedPreferences("c",0).getBoolean("xbox", false);
            if ((g == null || g.dead || !g.token.equals(token) || g.xbox != xbox) && (System.currentTimeMillis() > retry || (g != null && g.xbox != xbox))) {
              if (g != null) g.close();
              g = new Gateway(token); g.xbox = xbox; g.start(); last = null; retry = System.currentTimeMillis() + 30000;
            }
            if (g != null && g.ready) {
              JSONArray a = activity(); addImage(a);
              if (g.xbox && a.length() > 0 && a.getJSONObject(0).getInt("type") == 0) a.getJSONObject(0).put("platform", "xbox"); String now = a.toString();
              if (!now.equals(last)) { g.presence(a); last = now; status = "enviado: " + now; }
              if (imgError != null) status = "enviado, pero sin imagen: " + imgError;
            }
          }
          if (on) notice();
          Thread.sleep(5000);
        } catch (Exception e) { status = "error: " + e; try { Thread.sleep(5000); } catch (InterruptedException x) { return; } }
      } }};
    loop.start();
  }
  public void onDestroy() { on = false; running = false; status = "servicio detenido";
    if (cpu != null && cpu.isHeld()) cpu.release(); if (wifi != null && wifi.isHeld()) wifi.release(); stopForeground(true); if (g != null) g.close(); super.onDestroy(); }
  String shown;
  void notice() throws Exception {
    if (!getSharedPreferences("c",0).getBoolean("notif", true)) { if (shown != null) { stopForeground(true); shown = null; } return; }
    String title = "MiniRPC", text = "Sin conexión: " + status;
    if (g != null && g.ready) {
      JSONArray a = activity();
      if (a.length() == 0) text = "Esperando...";
      else {
        JSONObject o = a.getJSONObject(0);
        int kind = o.getInt("type");
        title = (kind == 2 ? "Escuchando " : kind == 3 ? "Viendo " : kind == 5 ? "Compitiendo en " : "Jugando a ") + o.getString("name");
        text = o.optString("details", "Visible en Discord");
        if (o.has("state")) text += " · " + o.getString("state");
      }
    }
    String key = title + "\n" + text;
    if (key.equals(shown)) return;
    shown = key;
    android.app.PendingIntent open = android.app.PendingIntent.getActivity(this, 0, new Intent(this, Main.class), 0);
    startForeground(1, new android.app.Notification.Builder(this).setSmallIcon(android.R.drawable.ic_media_play)
      .setContentTitle(title).setContentText(text).setContentIntent(open).setOngoing(true).setShowWhen(false)
      .setPriority(android.app.Notification.PRIORITY_LOW).build());
  }
  public void onNotificationPosted(StatusBarNotification n) { start(); }
  public void onNotificationRemoved(StatusBarNotification n) {}

  android.graphics.Bitmap art; String imgPkg, imgKey, imgError;
  void addImage(JSONArray a) throws Exception {
    SharedPreferences p = getSharedPreferences("c",0);
    String id = p.getString("appid",""), hook = p.getString("hook","");
    if (imgKey == null || a.length() == 0 || id.length() == 0 || !hook.startsWith("https://")) return;
    try {
      String asset = Images.get(this, imgKey, art, imgPkg);
      if (asset != null) { a.getJSONObject(0).put("application_id", id).put("assets", new JSONObject().put("large_image", asset)); imgError = null; }
    } catch (Exception e) { imgError = e.getMessage(); }
  }

  long barStart; String barKey;
  void addBar(JSONObject o, PlaybackState s, MediaMetadata d, String song) throws Exception {
    long total = d.getLong(MediaMetadata.METADATA_KEY_DURATION), pos = s.getPosition();
    if (total <= 0 || pos < 0) return;
    if (s.getLastPositionUpdateTime() > 0)
      pos += (long) ((android.os.SystemClock.elapsedRealtime() - s.getLastPositionUpdateTime()) * s.getPlaybackSpeed());
    long start = System.currentTimeMillis() - Math.max(0, Math.min(pos, total));
    // Solo se reenvía si cambia la canción o si se adelanta/atrasa de verdad.
    if (!song.equals(barKey) || Math.abs(start - barStart) > 3000) { barKey = song; barStart = start; }
    o.put("timestamps", new JSONObject().put("start", barStart).put("end", barStart + total));
  }

  android.graphics.Bitmap customArt; String customKey; long customFail;
  /** Carga la imagen del Custom RPC (archivo o enlace), la reduce y la recorta en cuadrado. */
  void customImage(SharedPreferences p) {
    imgKey = null; art = null;
    String src = p.getString("csrc", null); if (src == null) return;
    String key = "custom:" + p.getLong("cstamp", 0);
    if (!key.equals(customKey)) {
      if (System.currentTimeMillis() - customFail < 60000) return;
      try {
        java.io.InputStream in = src.equals("file") ? openFileInput("custom.img") : new java.net.URL(src).openStream();
        java.io.ByteArrayOutputStream all = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[8192]; int n;
        while ((n = in.read(buf)) > 0) { all.write(buf, 0, n); if (all.size() > 8000000) throw new java.io.IOException("pesa más de 8 MB"); }
        in.close();
        byte[] d = all.toByteArray();
        android.graphics.BitmapFactory.Options o = new android.graphics.BitmapFactory.Options(); o.inJustDecodeBounds = true;
        android.graphics.BitmapFactory.decodeByteArray(d, 0, d.length, o);
        o.inSampleSize = 1; while (Math.min(o.outWidth, o.outHeight) / o.inSampleSize > 512) o.inSampleSize *= 2;
        o.inJustDecodeBounds = false;
        android.graphics.Bitmap b = android.graphics.BitmapFactory.decodeByteArray(d, 0, d.length, o);
        if (b == null) throw new java.io.IOException("no es una imagen");
        int side = Math.min(b.getWidth(), b.getHeight());
        customArt = android.graphics.Bitmap.createBitmap(b, (b.getWidth() - side) / 2, (b.getHeight() - side) / 2, side, side);
        customKey = key;
      } catch (Exception e) { customFail = System.currentTimeMillis(); imgError = e.getMessage(); return; }
    }
    art = customArt; imgKey = key;
  }

  JSONArray activity() throws Exception {
    SharedPreferences p = getSharedPreferences("c",0);
    if (p.getBoolean("custom", false)) {
      customImage(p);
      String name = p.getString("cname", ""), l1 = p.getString("cdetails", ""), l2 = p.getString("cstate", "");
      JSONObject o = new JSONObject().put("name", name.length() == 0 ? "MiniRPC" : name).put("type", new int[]{0, 2, 3, 5}[p.getInt("cpos", 0)]);
      if (l1.length() > 0) o.put("details", l1);
      if (l2.length() > 0) o.put("state", l2);
      return new JSONArray().put(o);
    }
    if (p.getBoolean("media", true)) {
      MediaSessionManager m = (MediaSessionManager) getSystemService(Context.MEDIA_SESSION_SERVICE);
      for (MediaController c : m.getActiveSessions(new ComponentName(this, Rpc.class))) {
        PlaybackState s = c.getPlaybackState(); MediaMetadata d = c.getMetadata();
        if (!allowed("selMedia", c.getPackageName())) continue;
        if (s == null || d == null || s.getState() != PlaybackState.STATE_PLAYING) continue;
        CharSequence title = d.getText(MediaMetadata.METADATA_KEY_TITLE), artist = d.getText(MediaMetadata.METADATA_KEY_ARTIST);
        if (title == null) continue;
        JSONObject o = new JSONObject().put("name", label(c.getPackageName())).put("type", 2).put("details", title.toString());
        if (artist != null) o.put("state", artist.toString());
        imgPkg = c.getPackageName(); art = d.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
        if (art == null) art = d.getBitmap(MediaMetadata.METADATA_KEY_ART);
        imgKey = art == null ? imgPkg : "art:" + title + "|" + artist;
        addBar(o, s, d, title + "|" + artist);
        return new JSONArray().put(o);
      }
    }
    if (p.getBoolean("apps", true)) {
      UsageStatsManager u = (UsageStatsManager) getSystemService("usagestats");
      long t = System.currentTimeMillis();
      UsageEvents ev = u.queryEvents(t - 3600000, t); UsageEvents.Event e = new UsageEvents.Event();
      while (ev.getNextEvent(e)) if (e.getEventType() == UsageEvents.Event.MOVE_TO_FOREGROUND) app = e.getPackageName();
      if (app != null && !app.equals(getPackageName()) && (p.getBoolean("home", true) || !isHome(app)) && !app.equals("com.android.systemui") && allowed("selApps", app))
        { imgPkg = imgKey = app; art = null; }
      if (app != null && !app.equals(getPackageName()) && (p.getBoolean("home", true) || !isHome(app)) && !app.equals("com.android.systemui") && allowed("selApps", app))
        return new JSONArray().put(new JSONObject().put("name", label(app)).put("type", 0));
    }
    return new JSONArray();
  }
  boolean isHome(String pkg) {
    Intent home = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
    for (android.content.pm.ResolveInfo r : getPackageManager().queryIntentActivities(home, 0))
      if (r.activityInfo.packageName.equals(pkg)) return true;
    return false;
  }
  boolean allowed(String key, String pkg) {
    java.util.Set<String> s = getSharedPreferences("c",0).getStringSet(key, null);
    return s == null || s.isEmpty() || s.contains(pkg);
  }
  String label(String pkg) {
    try { return getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(pkg,0)).toString(); }
    catch (Exception e) { return pkg; }
  }
}
