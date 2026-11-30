package com.careerpilot.app;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.security.crypto.EncryptedFile;
import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.GeneralSecurityException;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Shared encrypted storage for the activity and the optional Gmail notification listener. */
final class CareerPilotStorage {
    private static final String SECURE_PREFS = "careerpilot_secure";
    private static final String LEGACY_PREFS = "careerpilot";
    private static final String MIGRATION_FLAG = "__careerpilot_legacy_migrated_v1";

    private CareerPilotStorage() { }

    static SharedPreferences openPreferences(Context context) throws GeneralSecurityException, IOException {
        Context app = context.getApplicationContext();
        MasterKey key = masterKey(app);
        SharedPreferences encrypted = EncryptedSharedPreferences.create(
            app, SECURE_PREFS, key,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        );

        SharedPreferences legacy = app.getSharedPreferences(LEGACY_PREFS, Context.MODE_PRIVATE);
        if (!encrypted.getBoolean(MIGRATION_FLAG, false)) {
            SharedPreferences.Editor editor = encrypted.edit();
            for (Map.Entry<String, ?> entry : legacy.getAll().entrySet()) {
                String name = entry.getKey();
                if (encrypted.contains(name)) continue;
                Object value = entry.getValue();
                if (value instanceof String) editor.putString(name, (String) value);
                else if (value instanceof Boolean) editor.putBoolean(name, (Boolean) value);
                else if (value instanceof Integer) editor.putInt(name, (Integer) value);
                else if (value instanceof Long) editor.putLong(name, (Long) value);
                else if (value instanceof Float) editor.putFloat(name, (Float) value);
                else if (value instanceof Set<?>) {
                    Set<String> strings = new HashSet<>();
                    for (Object item : (Set<?>) value) if (item instanceof String) strings.add((String) item);
                    editor.putStringSet(name, strings);
                }
            }
            editor.putBoolean(MIGRATION_FLAG, true);
            if (!editor.commit()) throw new IOException("Could not migrate local data into encrypted storage");
        }

        // Clear the legacy plaintext preferences only after the encrypted copy is committed.
        if (!legacy.getAll().isEmpty() && !legacy.edit().clear().commit()) {
            throw new IOException("Encrypted data was saved, but the old plaintext copy could not be cleared");
        }
        return encrypted;
    }

    static EncryptedFile encryptedFile(Context context, File file) throws GeneralSecurityException, IOException {
        return new EncryptedFile.Builder(
            context.getApplicationContext(),
            file,
            masterKey(context),
            EncryptedFile.FileEncryptionScheme.AES256_GCM_HKDF_4KB
        ).build();
    }

    private static MasterKey masterKey(Context context) throws GeneralSecurityException, IOException {
        return new MasterKey.Builder(context.getApplicationContext())
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build();
    }

    static void copy(InputStream input, OutputStream output) throws IOException {
        byte[] buffer = new byte[8192];
        int count;
        while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
        output.flush();
    }
}
