package com.moaz.appforge;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Stores the Gemini API key encrypted with an AES-256-GCM key that lives in the
 * Android keystore and never leaves the device.
 */
public final class SecureKey {

    private static final String KS = "AndroidKeyStore";
    private static final String ALIAS = "appforge_api_key";
    private static final String PREF = "secret";
    private static final String CT = "ct";
    private static final String IV = "iv";

    private SecureKey() {
    }

    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    private static SecretKey key() throws Exception {
        KeyStore ks = KeyStore.getInstance(KS);
        ks.load(null);
        if (ks.containsAlias(ALIAS)) {
            java.security.Key k = ks.getKey(ALIAS, null);
            if (k instanceof SecretKey) return (SecretKey) k;
        }
        KeyGenerator kg = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KS);
        kg.init(new KeyGenParameterSpec.Builder(ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build());
        return kg.generateKey();
    }

    public static void put(Context c, String value) {
        try {
            Cipher ci = Cipher.getInstance("AES/GCM/NoPadding");
            ci.init(Cipher.ENCRYPT_MODE, key());
            byte[] ct = ci.doFinal(value.getBytes("UTF-8"));
            sp(c).edit()
                    .putString(CT, Base64.encodeToString(ct, Base64.NO_WRAP))
                    .putString(IV, Base64.encodeToString(ci.getIV(), Base64.NO_WRAP))
                    .apply();
        } catch (Exception e) {
            // Nothing to do: the key stays in memory for this session only.
        }
    }

    public static String get(Context c) {
        try {
            String ct = sp(c).getString(CT, null);
            String iv = sp(c).getString(IV, null);
            if (ct == null || iv == null) return null;
            Cipher ci = Cipher.getInstance("AES/GCM/NoPadding");
            ci.init(Cipher.DECRYPT_MODE, key(), new GCMParameterSpec(128, Base64.decode(iv, Base64.NO_WRAP)));
            byte[] plain = ci.doFinal(Base64.decode(ct, Base64.NO_WRAP));
            return new String(plain, "UTF-8");
        } catch (Exception e) {
            return null;
        }
    }

    public static void erase(Context c) {
        sp(c).edit().remove(CT).remove(IV).apply();
    }
}
