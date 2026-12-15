package android.content;
import android.os.Bundle;
import java.util.*;
public final class Intent {
    private final String action;
    private String pkg;
    private ComponentName component;
    private final Map<String,Object> extras = new HashMap<>();
    public Intent(String action) { this.action = action; }
    public Intent setPackage(String name) { pkg = name; return this; }
    public Intent setComponent(ComponentName name) { component = name; return this; }
    public Intent putExtra(String key, Bundle value) { extras.put(key, value); return this; }
    public String getAction() { return action; }
    public String getPackage() { return pkg; }
    public ComponentName getComponent() { return component; }
    public Bundle getBundleExtra(String key) { return (Bundle) extras.get(key); }
}
