package com.app.tokiboom.util;

import android.app.Activity;
import android.content.Intent;
import android.widget.Toast;

import com.app.tokiboom.R;
import com.app.tokiboom.activities.WelcomeActivity;

/** Shared client-side handling for expired or revoked API sessions. */
public final class SessionManager {
    private SessionManager() { }

    public static void expire(Activity activity) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        SecureUserStore.clear(activity);
        Toast.makeText(activity, activity.getString(R.string.session_expired),
                Toast.LENGTH_LONG).show();
        Intent intent = new Intent(activity, WelcomeActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        activity.startActivity(intent);
        activity.finish();
    }

    public static boolean isUnauthorized(int statusCode) {
        return statusCode == 401;
    }
}
