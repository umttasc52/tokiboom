package com.app.tokiboom.util;

import android.content.Context;

import com.android.volley.RequestQueue;
import com.android.volley.toolbox.Volley;

/**
 * One process-wide Volley queue shared by Activities.
 * Activity-specific requests remain cancellable through their unique request tags.
 */
public final class AppRequestQueue {
    private static volatile RequestQueue instance;

    private AppRequestQueue() { }

    public static RequestQueue getInstance(Context context) {
        RequestQueue queue = instance;
        if (queue == null) {
            synchronized (AppRequestQueue.class) {
                queue = instance;
                if (queue == null) {
                    Context appContext = context.getApplicationContext();
                    queue = Volley.newRequestQueue(appContext);
                    instance = queue;
                }
            }
        }
        return queue;
    }
}
