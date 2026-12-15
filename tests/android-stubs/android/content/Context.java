package android.content;
public class Context {
    public static Intent lastBroadcast;
    public String getPackageName() { return "com.tgwgroup.MiRearScreenSwitcher"; }
    public Context getApplicationContext() { return this; }
    public void sendBroadcast(Intent intent) { lastBroadcast = intent; }
}
