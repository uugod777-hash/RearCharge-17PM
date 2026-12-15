package com.tgwgroup.MiRearScreenSwitcher;

import android.annotation.SuppressLint;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.os.Binder;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Parcel;
import android.os.SystemClock;
import android.util.Log;
import java.util.IdentityHashMap;
import java.util.ArrayList;
import java.util.Map;
import rikka.shizuku.Shizuku;

/** One UserService per app, with main-thread serialized ownership and capped-backoff reconnects. */
final class TaskServiceClient {
    private static final String TAG = "TaskServiceClient";
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final ComponentName NAME = new ComponentName(
            BuildConfig.APPLICATION_ID, TaskService.class.getName());
    private static final Shizuku.UserServiceArgs ARGS = new Shizuku.UserServiceArgs(NAME)
            .tag("mrss-task-service").daemon(false).processNameSuffix("task_service").debuggable(false).version(11);
    private static final String SHIZUKU_PACKAGE = "moe.shizuku.privileged.api";
    private static final String ACTION_REQUEST_BINDER = "rikka.shizuku.intent.action.REQUEST_BINDER";
    private static final String SHIZUKU_RECEIVER = "moe.shizuku.manager.receiver.ShizukuReceiver";
    private static final String EXTRA_DATA = "data";
    private static final String EXTRA_BINDER = "binder";
    private static final long BINDER_REQUEST_INTERVAL_MS = 5000L;
    private static final Map<ServiceConnection, IBinder> CLIENTS = new IdentityHashMap<>();
    private static IBinder binder;
    private static Context appContext;
    private static ServiceConnection connection;
    private static int failures;
    private static boolean listening;
    private static long lastBinderRequestAt = -BINDER_REQUEST_INTERVAL_MS;
    private static final Shizuku.OnBinderReceivedListener RECEIVED = () -> MAIN.post(() -> {
        failures = 0;
        connect();
    });
    private static final Shizuku.OnBinderDeadListener DEAD = () -> MAIN.post(TaskServiceClient::disconnected);
    private static final Shizuku.OnRequestPermissionResultListener PERMISSION = (code, result) -> MAIN.post(() -> {
        if (result == PackageManager.PERMISSION_GRANTED) { failures = 0; connect(); }
    });
    private static final Runnable RETRY = TaskServiceClient::connect;
    private static final Runnable TIMEOUT = () -> {
        if (binder == null) {
            detach(false);
            retry();
        }
    };
    /**
     * Shizuku manager's exported ShellBinderRequestHandler replies to this callback with
     * the live Shizuku service binder. This is how a process that was already running
     * before Shizuku started recovers when the normal provider callback never arrives.
     */
    private static final Binder BINDER_CALLBACK = new Binder() {
        @Override protected boolean onTransact(int code, Parcel data, Parcel reply, int flags) {
            if (code != 1) return false;
            try {
                final IBinder fresh = data.readStrongBinder();
                data.readString(); // Shizuku manager's sourceDir, unused here.
                if (fresh != null) MAIN.post(() -> acceptBinder(fresh));
                return true;
            } catch (Throwable error) {
                Log.w(TAG, "Refreshed Shizuku binder could not be read", error);
                return false;
            }
        }
    };

    /** A long-lived service supplies a context so reconnect attempts can reach the manager. */
    static void setContext(Context context) {
        if (context != null) appContext = context.getApplicationContext();
    }

    static void bind(Shizuku.UserServiceArgs ignored, ServiceConnection client) {
        MAIN.post(() -> {
            // An explicit caller request may retry after the previous binder went away.
            if (connection == null) failures = 0;
            if (!CLIENTS.containsKey(client)) CLIENTS.put(client, null);
            if (binder != null && !binder.isBinderAlive()) disconnected();
            if (!listening) {
                listening = true;
                Shizuku.addBinderReceivedListenerSticky(RECEIVED);
                Shizuku.addBinderDeadListener(DEAD);
                Shizuku.addRequestPermissionResultListener(PERMISSION);
            }
            if (binder != null && binder.isBinderAlive()) deliver(client);
            else connect();
        });
    }

    static void unbind(Shizuku.UserServiceArgs ignored, ServiceConnection client, boolean ignoredRemove) {
        MAIN.post(() -> {
            CLIENTS.remove(client);
            if (!CLIENTS.isEmpty()) return;
            MAIN.removeCallbacks(RETRY);
            MAIN.removeCallbacks(TIMEOUT);
            detach(true);
            binder = null;
            failures = 0;
            lastBinderRequestAt = -BINDER_REQUEST_INTERVAL_MS;
            if (listening) {
                listening = false;
                Shizuku.removeBinderReceivedListener(RECEIVED);
                Shizuku.removeBinderDeadListener(DEAD);
                Shizuku.removeRequestPermissionResultListener(PERMISSION);
            }
        });
    }

    private static void deliver(ServiceConnection client) {
        if (CLIENTS.containsKey(client) && CLIENTS.get(client) != binder) {
            CLIENTS.put(client, binder);
            client.onServiceConnected(NAME, binder);
        }
    }

    private static void connect() {
        if (CLIENTS.isEmpty() || connection != null) return;
        try {
            if (!Shizuku.pingBinder()) {
                requestBinderRefresh();
                retry();
                return;
            }
            if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                retry();
                return;
            }
            MAIN.removeCallbacks(RETRY);
            ServiceConnection attempt = new ServiceConnection() {
                @Override public void onServiceConnected(ComponentName name, IBinder service) {
                    MAIN.post(() -> {
                        if (connection != this || CLIENTS.isEmpty()) return;
                        MAIN.removeCallbacks(TIMEOUT);
                        if (service == null || !service.isBinderAlive()) { detach(false); retry(); return; }
                        binder = service;
                        failures = 0;
                        for (ServiceConnection client : new ArrayList<>(CLIENTS.keySet())) deliver(client);
                    });
                }
                @Override public void onServiceDisconnected(ComponentName name) {
                    MAIN.post(() -> { if (connection == this) disconnected(); });
                }
            };
            connection = attempt;
            Shizuku.bindUserService(ARGS, attempt);
            MAIN.postDelayed(TIMEOUT, 5000);
        } catch (Exception e) {
            Log.w(TAG, "Bind failed", e);
            detach(false);
            retry();
        }
    }

    /** Ask the running Shizuku manager for its binder; the manager's receiver has no sender restriction. */
    private static void requestBinderRefresh() {
        if (appContext == null) return;
        long now = SystemClock.elapsedRealtime();
        if (now - lastBinderRequestAt < BINDER_REQUEST_INTERVAL_MS) return;
        lastBinderRequestAt = now;
        try {
            Intent intent = new Intent(ACTION_REQUEST_BINDER);
            intent.setPackage(SHIZUKU_PACKAGE);
            intent.setComponent(new ComponentName(SHIZUKU_PACKAGE, SHIZUKU_RECEIVER));
            Bundle data = new Bundle();
            data.putBinder(EXTRA_BINDER, BINDER_CALLBACK);
            intent.putExtra(EXTRA_DATA, data);
            appContext.sendBroadcast(intent);
            Log.i(TAG, "Asked Shizuku manager for a fresh binder");
        } catch (Throwable error) {
            Log.w(TAG, "Could not request a fresh Shizuku binder", error);
        }
    }

    /**
     * Installs a binder obtained via the manager's request-binder receiver. The public
     * ShizukuProvider uses the same static onBinderReceived entry point; the API marks
     * it library-group only, so the call is kept direct for R8 and Lint is suppressed.
     */
    @SuppressLint("RestrictedApi")
    static void acceptBinder(IBinder fresh) {
        if (CLIENTS.isEmpty() || fresh == null || !fresh.isBinderAlive() || appContext == null) return;
        if (Shizuku.pingBinder()) {
            failures = 0;
            connect();
            return;
        }
        try {
            Shizuku.onBinderReceived(fresh, appContext.getPackageName());
            Log.i(TAG, "Installed a refreshed Shizuku binder");
            failures = 0;
            lastBinderRequestAt = -BINDER_REQUEST_INTERVAL_MS;
            MAIN.removeCallbacks(RETRY);
            MAIN.postDelayed(TaskServiceClient::connect, 300L);
        } catch (Throwable error) {
            Log.w(TAG, "Refreshed Shizuku binder could not be installed", error);
            retry();
        }
    }

    private static void disconnected() {
        binder = null;
        MAIN.removeCallbacks(TIMEOUT);
        detach(false);
        for (ServiceConnection client : new ArrayList<>(CLIENTS.keySet())) {
            CLIENTS.put(client, null);
            client.onServiceDisconnected(NAME);
        }
        retry();
    }

    /** Never gives up while clients remain: 1s, 2s, 4s, 8s, 16s, then 32s forever. */
    private static void retry() {
        MAIN.removeCallbacks(RETRY);
        if (CLIENTS.isEmpty()) return;
        int exponent = Math.min(failures, 5);
        failures = Math.min(failures + 1, 5);
        MAIN.postDelayed(RETRY, 1000L << exponent);
    }

    private static void detach(boolean remove) {
        ServiceConnection old = connection;
        connection = null;
        if (old != null) try { Shizuku.unbindUserService(ARGS, old, remove); }
        catch (Exception e) { Log.w(TAG, "Unbind failed", e); }
    }
}
