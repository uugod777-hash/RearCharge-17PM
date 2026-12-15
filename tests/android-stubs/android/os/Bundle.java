package android.os;
import java.util.*;
public final class Bundle {
    private final Map<String,Object> values = new HashMap<>();
    public void putBinder(String key, IBinder value) { values.put(key, value); }
    public IBinder getBinder(String key) { return (IBinder) values.get(key); }
}
