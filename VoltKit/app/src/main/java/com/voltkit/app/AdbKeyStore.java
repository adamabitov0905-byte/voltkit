package com.voltkit.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;

import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;

public final class AdbKeyStore {

    private static final String PREFS = "adb_key";
    private static final String KEY_PRIVATE = "private";
    private static final String KEY_PUBLIC = "public";

    private static KeyPair cached;

    private AdbKeyStore() {
    }

    public static synchronized KeyPair getKeyPair(Context context) throws Exception {
        if (cached != null) {
            return cached;
        }
        SharedPreferences prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String storedPrivate = prefs.getString(KEY_PRIVATE, null);
        String storedPublic = prefs.getString(KEY_PUBLIC, null);
        if (storedPrivate != null && storedPublic != null) {
            KeyFactory factory = KeyFactory.getInstance("RSA");
            PrivateKey privateKey = factory.generatePrivate(
                    new PKCS8EncodedKeySpec(Base64.decode(storedPrivate, Base64.NO_WRAP)));
            PublicKey publicKey = factory.generatePublic(
                    new X509EncodedKeySpec(Base64.decode(storedPublic, Base64.NO_WRAP)));
            cached = new KeyPair(publicKey, privateKey);
        } else {
            KeyPair generated = AdbLocalClient.generateKeyPair();
            prefs.edit()
                    .putString(KEY_PRIVATE, Base64.encodeToString(
                            generated.getPrivate().getEncoded(), Base64.NO_WRAP))
                    .putString(KEY_PUBLIC, Base64.encodeToString(
                            generated.getPublic().getEncoded(), Base64.NO_WRAP))
                    .apply();
            cached = generated;
        }
        return cached;
    }
}
