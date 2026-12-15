package android.os;
/** Minimal Binder base for the callback binder posted to Shizuku's manager. */
public class Binder implements IBinder {
    private final boolean alive = true;
    public boolean isBinderAlive() { return alive; }
    protected boolean onTransact(int code, Parcel data, Parcel reply, int flags) { return false; }
}
