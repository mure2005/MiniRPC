package mine.rpc;
import android.content.Context;
/** Guarda el último cierre inesperado para verlo en pantalla. */
class Crash {
  static boolean installed;
  static synchronized void install(Context c) {
    if (installed) return; installed = true;
    final Context app = c.getApplicationContext();
    final Thread.UncaughtExceptionHandler old = Thread.getDefaultUncaughtExceptionHandler();
    Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
      public void uncaughtException(Thread t, Throwable e) {
        app.getSharedPreferences("c",0).edit().putString("crash", android.util.Log.getStackTraceString(e)).commit();
        old.uncaughtException(t, e);
      }
    });
  }
}
