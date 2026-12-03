package com.app.tokiboom.util;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import android.util.Log;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.Key;
import java.security.KeyStore;
import java.util.Map;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/** Stores an API bearer token encrypted with a key held by Android Keystore. */
public final class SecureUserStore {
    private static final String TAG = "SecureUserStore";
    private static final String PREFERENCES = "secure_user_credentials";
    private static final String LEGACY_PREFERENCES = "User";
    private static final String CIPHERTEXT_KEY = "credentials_ciphertext";
    private static final String IV_KEY = "credentials_iv";
    private static final String LEGACY_EMAIL_KEY = "userEmail";
    private static final String LEGACY_PASSWORD_KEY = "userPassword";
    private static final String KEY_ALIAS = "tokiboom.credentials.aes.v1";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";

    private SecureUserStore() { }

    public static final class Credentials {
        public final String email;
        /** Present only for migrated pre-token installations. */
        public final String password;
        public final String accessToken;

        private Credentials(String email, String password, String accessToken) {
            this.email = email;
            this.password = password;
            this.accessToken = accessToken;
        }

        /** Rebuilds credentials passed from the splash Activity within the app process. */
        public static Credentials fromValues(String email, String password, String accessToken) {
            String safeEmail = email == null ? "" : email;
            String safePassword = password == null ? "" : password;
            String safeToken = accessToken == null ? "" : accessToken;
            if (!safeToken.isEmpty() && !safeToken.matches("[a-fA-F0-9]{64}")) safeToken = "";
            return new Credentials(safeEmail, safePassword, safeToken);
        }

        public boolean isValid() {
            return email != null && !email.isEmpty()
                    && ((accessToken != null && !accessToken.isEmpty())
                    || (password != null && !password.isEmpty()));
        }

        private static Credentials empty() {
            return new Credentials("", "", "");
        }

        /** Adds only the bearer token for current sessions, with password fallback for older installs. */
        public void addAuthParams(Map<String, String> params) {
            params.put("email", email);
            if (accessToken != null && !accessToken.isEmpty()) {
                params.put("access_token", accessToken);
            } else if (password != null && !password.isEmpty()) {
                params.put("password", password);
            }
        }
    }

    /** Compatibility method for legacy password sessions; new app flows should use saveToken. */
    public static boolean save(Context context, String email, String password) {
        if (email == null || email.isEmpty() || password == null || password.isEmpty()) return false;
        return savePayload(context, email + "\n" + password);
    }

    public static boolean saveToken(Context context, String email, String accessToken) {
        if (email == null || email.isEmpty() || accessToken == null
                || !accessToken.matches("[a-fA-F0-9]{64}")) return false;
        return savePayload(context, "v2\n" + email + "\n" + accessToken.toLowerCase(java.util.Locale.ROOT));
    }

    private static boolean savePayload(Context context, String payload) {
        try {
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey());
            byte[] encrypted = cipher.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            SharedPreferences secure = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE);
            boolean saved = secure.edit()
                    .putString(CIPHERTEXT_KEY, Base64.encodeToString(encrypted, Base64.NO_WRAP))
                    .putString(IV_KEY, Base64.encodeToString(cipher.getIV(), Base64.NO_WRAP))
                    .commit();
            if (saved) clearLegacyCredentials(context);
            return saved;
        } catch (Exception exception) {
            Log.e(TAG, "Could not encrypt session credentials", exception);
            return false;
        }
    }

    public static Credentials read(Context context) {
        SharedPreferences secure = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE);
        String ciphertext = secure.getString(CIPHERTEXT_KEY, null);
        String encodedIv = secure.getString(IV_KEY, null);
        if (ciphertext == null || encodedIv == null) return migrateLegacyCredentials(context);

        try {
            byte[] encrypted = Base64.decode(ciphertext, Base64.NO_WRAP);
            byte[] iv = Base64.decode(encodedIv, Base64.NO_WRAP);
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), new GCMParameterSpec(128, iv));
            return parsePayload(new String(cipher.doFinal(encrypted), StandardCharsets.UTF_8));
        } catch (Exception exception) {
            Log.e(TAG, "Stored session could not be decrypted; login is required", exception);
            clear(context);
            return Credentials.empty();
        }
    }

    private static Credentials parsePayload(String payload) throws GeneralSecurityException {
        if (payload.startsWith("v2\n")) {
            int separator = payload.indexOf('\n', 3);
            if (separator <= 3 || separator == payload.length() - 1) {
                throw new GeneralSecurityException("Invalid token payload");
            }
            String email = payload.substring(3, separator);
            String token = payload.substring(separator + 1);
            if (!token.matches("[a-fA-F0-9]{64}")) throw new GeneralSecurityException("Invalid token");
            return new Credentials(email, "", token);
        }
        int separator = payload.indexOf('\n');
        if (separator <= 0 || separator == payload.length() - 1) {
            throw new GeneralSecurityException("Invalid legacy credential payload");
        }
        return new Credentials(payload.substring(0, separator), payload.substring(separator + 1), "");
    }

    private static Credentials migrateLegacyCredentials(Context context) {
        SharedPreferences legacy = context.getSharedPreferences(LEGACY_PREFERENCES, Context.MODE_PRIVATE);
        String email = legacy.getString(LEGACY_EMAIL_KEY, "");
        String password = legacy.getString(LEGACY_PASSWORD_KEY, "");
        if (email == null || email.isEmpty() || password == null || password.isEmpty()) {
            clearLegacyCredentials(context);
            return Credentials.empty();
        }
        // Keep legacy credentials encrypted during migration. The next successful login replaces them with a token.
        if (save(context, email, password)) return readEncrypted(context);
        clearLegacyCredentials(context);
        return Credentials.empty();
    }

    private static Credentials readEncrypted(Context context) {
        SharedPreferences secure = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE);
        try {
            String ciphertext = secure.getString(CIPHERTEXT_KEY, null);
            String encodedIv = secure.getString(IV_KEY, null);
            if (ciphertext == null || encodedIv == null) return Credentials.empty();
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(),
                    new GCMParameterSpec(128, Base64.decode(encodedIv, Base64.NO_WRAP)));
            return parsePayload(new String(
                    cipher.doFinal(Base64.decode(ciphertext, Base64.NO_WRAP)),
                    StandardCharsets.UTF_8));
        } catch (Exception exception) {
            Log.e(TAG, "Credential migration verification failed", exception);
            clear(context);
            return Credentials.empty();
        }
    }

    private static SecretKey getOrCreateKey() throws Exception {
        KeyStore keyStore = KeyStore.getInstance("AndroidKeyStore");
        keyStore.load(null);
        if (keyStore.containsAlias(KEY_ALIAS)) {
            Key key = keyStore.getKey(KEY_ALIAS, null);
            if (key instanceof SecretKey) return (SecretKey) key;
        }
        KeyGenerator generator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        KeyGenParameterSpec specification = new KeyGenParameterSpec.Builder(
                KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .setKeySize(256)
                .build();
        generator.init(specification);
        return generator.generateKey();
    }

    private static void clearLegacyCredentials(Context context) {
        context.getSharedPreferences(LEGACY_PREFERENCES, Context.MODE_PRIVATE)
                .edit().remove(LEGACY_EMAIL_KEY).remove(LEGACY_PASSWORD_KEY).commit();
    }

    public static void clear(Context context) {
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).edit().clear().commit();
        clearLegacyCredentials(context);
        try {
            KeyStore keyStore = KeyStore.getInstance("AndroidKeyStore");
            keyStore.load(null);
            if (keyStore.containsAlias(KEY_ALIAS)) keyStore.deleteEntry(KEY_ALIAS);
        } catch (Exception exception) {
            Log.w(TAG, "Could not remove session encryption key", exception);
        }
    }
}
