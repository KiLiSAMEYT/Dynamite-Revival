package tech.dynami.offlinerating;

import android.app.Application;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;

/**
 * Ensures older Unity runtime calls to Context.registerReceiver(receiver, filter) without flags
 * work seamlessly on Android 14 / 15 / 16+ when targeting SDK 34/35.
 */
public final class OfflineRatingApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        NativeBridge.setAppContext(getApplicationContext());
    }

    @Override
    public Intent registerReceiver(BroadcastReceiver receiver, IntentFilter filter) {
        if (Build.VERSION.SDK_INT >= 34 && receiver != null) {
            return super.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED);
        }
        return super.registerReceiver(receiver, filter);
    }
}
