package com.app.tokiboom.util;

import android.app.Activity;
import android.util.Base64;
import android.os.Handler;
import android.os.Looper;
import androidx.credentials.Credential;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.CustomCredential;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.GetCredentialException;
import com.app.tokiboom.Config;
import com.google.android.libraries.identity.googleid.GetGoogleIdOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;
import java.security.SecureRandom;

/** Credential Manager bridge that returns a nonce-bound Google ID token. */
public final class GoogleSignInHelper {
    private GoogleSignInHelper() { }
    public interface Callback {
        void onToken(String idToken, String nonce);
        void onError(String message);
    }
    public static void start(Activity activity, Callback callback) {
        if (activity == null || callback == null || !Config.GOOGLE_SIGN_IN_ENABLED
                || Config.GOOGLE_SERVER_CLIENT_ID.isEmpty()) {
            if (callback != null) callback.onError("Google sign-in is not configured.");
            return;
        }
        try {
            byte[] random = new byte[32];
            new SecureRandom().nextBytes(random);
            String nonce = Base64.encodeToString(random, Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING);
            GetGoogleIdOption option = new GetGoogleIdOption.Builder()
                    .setServerClientId(Config.GOOGLE_SERVER_CLIENT_ID)
                    .setFilterByAuthorizedAccounts(false)
                    .setNonce(nonce)
                    .build();
            GetCredentialRequest request = new GetCredentialRequest.Builder()
                    .addCredentialOption(option).build();
            CredentialManager manager = CredentialManager.create(activity);
            manager.getCredentialAsync(activity, request, null, command -> new Handler(Looper.getMainLooper()).post(command),
                    new CredentialManagerCallback<GetCredentialResponse, GetCredentialException>() {
                        @Override public void onResult(GetCredentialResponse result) {
                            if (activity.isFinishing() || activity.isDestroyed()) return;
                            Credential credential = result.getCredential();
                            if (!(credential instanceof CustomCredential)
                                    || !GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL.equals(credential.getType())) {
                                callback.onError("Google returned an unsupported credential.");
                                return;
                            }
                            try {
                                GoogleIdTokenCredential google = GoogleIdTokenCredential.createFrom(
                                        ((CustomCredential) credential).getData());
                                callback.onToken(google.getIdToken(), nonce);
                            } catch (Exception exception) {
                                callback.onError("Google returned an invalid sign-in response.");
                            }
                        }
                        @Override public void onError(GetCredentialException exception) {
                            if (!activity.isFinishing() && !activity.isDestroyed())
                                callback.onError("Google sign-in was cancelled or could not be completed.");
                        }
                    });
        } catch (Exception exception) {
            callback.onError("Google sign-in could not be started.");
        }
    }
}
