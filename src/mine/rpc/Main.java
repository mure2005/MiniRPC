package mine.rpc;
import android.app.Activity; import android.content.*; import android.os.*; import android.widget.*; import android.view.View;

public class Main extends Activity {
  final Handler h = new Handler();
  public void onCreate(Bundle b) {
    super.onCreate(b);
    final SharedPreferences p = getSharedPreferences("c", 0);
    Crash.install(this);
    String err = p.getString("crash", null);
    if (err != null) {
      TextView v = new TextView(this); v.setText("Haz captura de esto. Para seguir, cierra y vuelve a abrir.\n\n" + err); v.setTextIsSelectable(true);
      ScrollView x = new ScrollView(this); x.addView(v); setContentView(x); p.edit().remove("crash").apply(); return;
    }
    LinearLayout l = new LinearLayout(this); l.setOrientation(1); l.setPadding(40,40,40,40);
    final EditText t = new EditText(this); t.setHint("Token de Discord"); t.setSingleLine(); t.setInputType(129); t.setText(p.getString("token",""));
    l.addView(t);
    final EditText hook = new EditText(this); hook.setHint("URL del webhook (imágenes)"); hook.setSingleLine(); hook.setInputType(129); hook.setText(p.getString("hook","")); l.addView(hook);
    final EditText appid = new EditText(this); appid.setHint("Application ID (imágenes)"); appid.setSingleLine(); appid.setInputType(2); appid.setText(p.getString("appid","")); l.addView(appid);
    button(l, "1. Guardar datos", new View.OnClickListener(){ public void onClick(View v){
      p.edit().putString("token", t.getText().toString().trim().replace("\"","")).putString("hook", hook.getText().toString().trim()).putString("appid", appid.getText().toString().trim()).apply(); }});
    button(l, "2. Acceso a notificaciones", open("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"));
    button(l, "3. Acceso a datos de uso", open("android.settings.USAGE_ACCESS_SETTINGS"));
    toggle(l, p, "media", "Media RPC"); toggle(l, p, "apps", "App RPC"); toggle(l, p, "notif", "Notificación fija");
    button(l, "Elegir apps para Media RPC", choose(p, "selMedia"));
    button(l, "Elegir apps para App RPC", choose(p, "selApps"));
    toggle(l, p, "home", "Mostrar pantalla de inicio");
    Switch cu = new Switch(this); cu.setText("Custom RPC (manda sobre lo demás)"); cu.setChecked(p.getBoolean("custom", false));
    cu.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener(){ public void onCheckedChanged(CompoundButton c, boolean on){ p.edit().putBoolean("custom", on).apply(); }});
    l.addView(cu);
    final Spinner type = new Spinner(this);
    type.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, new String[]{"Jugando", "Escuchando", "Viendo", "Compitiendo"}));
    type.setSelection(p.getInt("cpos", 0)); l.addView(type);
    final String[] keys = {"cname", "cdetails", "cstate"}, hints = {"Nombre (ej. a ser máquinas)", "Línea 1 (opcional)", "Línea 2 (opcional)"};
    final EditText[] f = new EditText[3];
    for (int i = 0; i < 3; i++) { f[i] = new EditText(this); f[i].setHint(hints[i]); f[i].setSingleLine(); f[i].setText(p.getString(keys[i], "")); l.addView(f[i]); }
    button(l, "Guardar Custom RPC", new View.OnClickListener(){ public void onClick(View v){
      SharedPreferences.Editor ed = p.edit().putInt("cpos", type.getSelectedItemPosition());
      for (int i = 0; i < 3; i++) ed.putString(keys[i], f[i].getText().toString().trim());
      ed.apply(); Toast.makeText(Main.this, "Guardado", 0).show(); }});
    final TextView s = new TextView(this); l.addView(s);
    h.post(new Runnable(){ public void run(){ s.setText("Estado: " + Rpc.status); h.postDelayed(this, 1000); }});
    ScrollView sc = new ScrollView(this); sc.addView(l); setContentView(sc);
  }
  protected void onResume() {
    super.onResume();
    String enabled = android.provider.Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
    if (Rpc.running || enabled == null || !enabled.contains(getPackageName() + "/")) return;
    ComponentName c = new ComponentName(this, Rpc.class);
    getPackageManager().setComponentEnabledSetting(c, 2, 1);
    getPackageManager().setComponentEnabledSetting(c, 1, 1);
  }
  void button(LinearLayout l, String text, View.OnClickListener c) { Button b = new Button(this); b.setText(text); b.setOnClickListener(c); l.addView(b); }
  View.OnClickListener choose(final SharedPreferences p, final String key) { return new View.OnClickListener(){ public void onClick(View v){
    final android.content.pm.PackageManager pm = getPackageManager();
    final java.util.TreeMap<String,String> apps = new java.util.TreeMap<String,String>();
    for (android.content.pm.ResolveInfo r : pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)) {
      String pkg = r.activityInfo.packageName;
      if (!pkg.equals(getPackageName())) apps.put(r.loadLabel(pm).toString().toLowerCase() + "\n" + pkg, r.loadLabel(pm) + "\n" + pkg);
    }
    final String[] names = apps.values().toArray(new String[0]);
    final java.util.HashSet<String> sel = new java.util.HashSet<String>(p.getStringSet(key, new java.util.HashSet<String>()));
    boolean[] checked = new boolean[names.length];
    for (int i = 0; i < names.length; i++) checked[i] = sel.contains(names[i].substring(names[i].indexOf('\n') + 1));
    new android.app.AlertDialog.Builder(Main.this).setTitle("Marca apps (ninguna = todas)")
      .setMultiChoiceItems(names, checked, new DialogInterface.OnMultiChoiceClickListener(){ public void onClick(DialogInterface d, int i, boolean on){
        String pkg = names[i].substring(names[i].indexOf('\n') + 1); if (on) sel.add(pkg); else sel.remove(pkg); }})
      .setPositiveButton("Guardar", new DialogInterface.OnClickListener(){ public void onClick(DialogInterface d, int w){ p.edit().putStringSet(key, sel).apply(); }})
      .setNegativeButton("Cancelar", null).show();
  }}; }
  View.OnClickListener open(final String action) { return new View.OnClickListener(){ public void onClick(View v){
    try { startActivity(new Intent(action)); } catch (Exception e) { Toast.makeText(Main.this, "Tu ROM no tiene esa pantalla", 1).show(); } }}; }
  void toggle(LinearLayout l, final SharedPreferences p, final String key, String text) {
    Switch s = new Switch(this); s.setText(text); s.setChecked(p.getBoolean(key, true));
    s.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener(){ public void onCheckedChanged(CompoundButton c, boolean on){ p.edit().putBoolean(key, on).apply(); }});
    l.addView(s);
  }
}
