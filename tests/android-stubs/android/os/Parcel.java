package android.os;
/** Only the read side used by the manager callback is needed in JVM tests. */
public final class Parcel {
    public IBinder readStrongBinder() { return null; }
    public String readString() { return null; }
}
