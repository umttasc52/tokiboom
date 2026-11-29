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

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Stores the app's existing password-based session credentials encrypted with an
 * AES-GCM key kept in Android Keystore. Legacy plaintext SharedPreferences are
 * migrated on first read and cleared after a successful migration.
 */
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
        public final String password;

        private Credentials(String email, String password) {
            this.email = email;
            this.password = password;
        }

        public boolean isValid() {
            return email != null && !email.isEmpty()
                    && password != null && !password.isEmpty();
        }

        private static Credentials empty() {
            return new Credentials("", "");
        }
    }

    public static boolean save(Context context, String email, String password) {
        if (email == null || email.isEmpty() || password == null || password.isEmpty()) {
            return false;
        }

        try {
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey());
            byte[] plaintext = (email + "\n" + password).getBytes(StandardCharsets.UTF_8);
            byte[] encrypted = cipher.doFinal(plaintext);

            SharedPreferences secure = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE);
            boolean saved = secure.edit()
                    .putString(CIPHERTEXT_KEY, Base64.encodeToString(encrypted, Base64.NO_WRAP))
                    .putString(IV_KEY, Base64.encodeToString(cipher.getIV(), Base64.NO_WRAP))
                    .commit();

            if (saved) clearLegacyCredentials(context);
            return saved;
        } catch (Exception exception) {
            Log.e(TAG, "Could not encrypt account credentials", exception);
            return false;
        }
    }

    public static Credentials read(Context context) {
        SharedPreferences secure = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE);
        String ciphertext = secure.getString(CIPHERTEXT_KEY, null);
        String encodedIv = secure.getString(IV_KEY, null);

        if (ciphertext == null || encodedIv == null) {
            return migrateLegacyCredentials(context);
        }

        try {
            byte[] encrypted = Base64.decode(ciphertext, Base64.NO_WRAP);
            byte[] iv = Base64.decode(encodedIv, Base64.NO_WRAP);
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), new GCMParameterSpec(128, iv));
            String plaintext = new String(cipher.doFinal(encrypted), StandardCharsets.UTF_8);
            int separator = plaintext.indexOf('\n');
            if (separator <= 0 || separator == plaintext.length() - 1) {
                throw new GeneralSecurityException("Invalid credential payload");
            }
            return new Credentials(plaintext.substring(0, separator), plaintext.substring(separator + 1));
        } catch (Exception exception) {
            Log.e(TAG, "Stored credentials could not be decrypted; login is required", exception);
            clear(context);
            return Credentials.empty();
        }
    }

    private static Credentials migrateLegacyCredentials(Context context) {
        SharedPreferences legacy = context.getSharedPreferences(LEGACY_PREFERENCES, Context.MODE_PRIVATE);
        String email = legacy.getString(LEGACY_EMAIL_KEY, "");
        String password = legacy.getString(LEGACY_PASSWORD_KEY, "");

        if (email == null || email.isEmpty() || password == null || password.isEmpty()) {
            clearLegacyCredentials(context);
            return Credentials.empty();
        }

        if (save(context, email, password)) {
            return readEncrypted(context);
        }

        // Do not leave a plaintext password behind if encryption is unavailable.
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
            String plaintext = new String(
                    cipher.doFinal(Base64.decode(ciphertext, Base64.NO_WRAP)),
                    StandardCharsets.UTF_8);
            int separator = plaintext.indexOf('\n');
            if (separator <= 0 || separator == plaintext.length() - 1) return Credentials.empty();
            return new Credentials(plaintext.substring(0, separator), plaintext.substring(separator + 1));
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
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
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
                .edit()
                .remove(LEGACY_EMAIL_KEY)
                .remove(LEGACY_PASSWORD_KEY)
                .commit();
    }

    public static void clear(Context context) {
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).edit().clear().commit();
        clearLegacyCredentials(context);

        try {
            KeyStore keyStore = KeyStore.getInstance("AndroidKeyStore");
            keyStore.load(null);
            if (keyStore.containsAlias(KEY_ALIAS)) keyStore.deleteEntry(KEY_ALIAS);
        } catch (Exception exception) {
            Log.w(TAG, "Could not remove credential encryption key", exception);
        }
    }
}