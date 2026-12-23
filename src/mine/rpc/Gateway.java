package mine.rpc;
import java.io.*; import java.security.SecureRandom; import javax.net.ssl.*; import org.json.*;

/** WebSocket mínimo para el gateway de Discord, sin librerías. */
class Gateway extends Thread {
  final String token; volatile boolean ready, dead; boolean xbox;
  SSLSocket s; DataInputStream in; OutputStream out; Integer seq;
  final SecureRandom rnd = new SecureRandom();
  Gateway(String t) { token = t; }

  public void run() {
    try {
      String host = "gateway.discord.gg";
      s = (SSLSocket) SSLSocketFactory.getDefault().createSocket(host, 443);
      s.setSoTimeout(90000);
      s.startHandshake();
      if (!HttpsURLConnection.getDefaultHostnameVerifier().verify(host, s.getSession())) throw new IOException("certificado no válido");
      in = new DataInputStream(new BufferedInputStream(s.getInputStream())); out = s.getOutputStream();
      byte[] k = new byte[16]; rnd.nextBytes(k);
      out.write(("GET /?v=10&encoding=json HTTP/1.1\r\nHost: " + host + "\r\nUpgrade: websocket\r\nConnection: Upgrade\r\nSec-WebSocket-Version: 13\r\nSec-WebSocket-Key: "
        + android.util.Base64.encodeToString(k, 2) + "\r\n\r\n").getBytes("UTF-8"));
      String first = in.readLine(); if (first == null || !first.contains("101")) throw new IOException("" + first);
      String line; while ((line = in.readLine()) != null && line.length() > 0) {}
      ByteArrayOutputStream msg = new ByteArrayOutputStream();
      byte[] chunk = new byte[8192]; boolean big = false;
      while (!dead) {
        int b0 = in.readUnsignedByte(); long len = in.readUnsignedByte() & 127;
        if (len == 126) len = in.readUnsignedShort(); else if (len == 127) len = in.readLong();
        int op = b0 & 15;
        ByteArrayOutputStream part = op >= 8 ? new ByteArrayOutputStream() : msg;
        while (len > 0) {
          int n = in.read(chunk, 0, (int) Math.min(len, chunk.length));
          if (n < 0) throw new EOFException("conexión cortada");
          len -= n;
          int keep = Math.min(n, MAX - part.size());
          if (keep > 0) part.write(chunk, 0, keep);
          if (keep < n) big = true;
        }
        if (op == 8) { byte[] d = part.toByteArray(); int code = d.length > 1 ? ((d[0] & 255) << 8 | (d[1] & 255)) : 0;
          throw new IOException(code == 4004 ? "token incorrecto" : "Discord cerró (" + code + ")"); }
        if (op == 9) { frame(10, part.toByteArray()); continue; }
        if (op == 10 || (b0 & 128) == 0) continue;
        if (big) skim(msg.toString("UTF-8")); else handle(new JSONObject(msg.toString("UTF-8")));
        msg.reset(); big = false;
      }
    } catch (Exception e) { if (!dead) Rpc.status = "conexión: " + e.getMessage(); }
    close();
  }

  static final int MAX = 65536;

  /** Mensaje gigante: solo se miran el tipo y el número de secuencia del principio. */
  void skim(String start) {
    String head = start.substring(0, Math.min(200, start.length()));
    java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"s\":(\\d+)").matcher(head);
    if (m.find()) seq = Integer.valueOf(m.group(1));
    if (head.contains("\"t\":\"READY\"")) { ready = true; Rpc.status = "conectado"; }
  }

  void handle(JSONObject j) throws Exception {
    if (!j.isNull("s")) seq = j.getInt("s");
    int op = j.getInt("op");
    if (op == 10) {
      final long every = j.getJSONObject("d").getLong("heartbeat_interval");
      new Thread() { public void run() { try { while (!dead) { Thread.sleep(every); beat(); } } catch (Exception e) { Gateway.this.close(); } } }.start();
      send(2, new JSONObject().put("token", token).put("properties",
        new JSONObject().put("os", xbox ? "Xbox" : "Android").put("browser", xbox ? "Discord Embedded" : "Discord Android").put("device", "MiniRPC")));
    } else if (op == 1) beat();
    else if (op == 7 || op == 9) close();
    else if (op == 0 && "READY".equals(j.optString("t"))) { ready = true; Rpc.status = "conectado"; }
  }
  void beat() throws Exception { send(1, seq == null ? JSONObject.NULL : seq); }
  void presence(JSONArray a) throws Exception {
    send(3, new JSONObject().put("since", JSONObject.NULL).put("activities", a).put("status", "online").put("afk", false));
  }
  void send(int op, Object d) throws Exception { frame(1, new JSONObject().put("op", op).put("d", d).toString().getBytes("UTF-8")); }
  synchronized void frame(int op, byte[] d) throws IOException {
    ByteArrayOutputStream b = new ByteArrayOutputStream();
    b.write(128 | op);
    if (d.length < 126) b.write(128 | d.length); else { b.write(254); b.write(d.length >> 8); b.write(d.length); }
    byte[] m = new byte[4]; rnd.nextBytes(m); b.write(m);
    for (int i = 0; i < d.length; i++) b.write(d[i] ^ m[i % 4]);
    out.write(b.toByteArray()); out.flush();
  }
  void close() { dead = true; ready = false;
    new Thread() { public void run() { try { if (s != null) s.close(); } catch (Exception e) {} } }.start(); }
}
