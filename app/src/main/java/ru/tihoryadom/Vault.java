package ru.tihoryadom;

import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteDatabaseCorruptException;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import org.json.JSONArray;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/** Journal data only reaches SQLite after encryption. Other private settings stay in preferences. */
final class Vault {
    private static final String ALIAS = "tiho.journal.1";
    private static final String ENTRIES = "entries";
    private static final String DATABASE = "journal.db";
    private static final String IN_DATABASE = "entries.in.sqlite";
    private static final Object LOCK = new Object();
    private final Context app;
    private final SharedPreferences data;
    private SecretKey key;

    Vault(Context context) {
        app = context.getApplicationContext();
        data = app.getSharedPreferences("private-1", Context.MODE_PRIVATE);
    }

    private SecretKey key() throws Exception {
        if (key != null) return key;
        KeyStore store = KeyStore.getInstance("AndroidKeyStore");
        store.load(null);
        if (store.containsAlias(ALIAS)) {
            key = (SecretKey) store.getKey(ALIAS, null);
        } else {
            if (!data.getAll().isEmpty() || app.getDatabasePath(DATABASE).exists()) {
                throw new IllegalStateException("Missing key");
            }
            KeyGenerator gen = KeyGenerator.getInstance("AES", "AndroidKeyStore");
            gen.init(new KeyGenParameterSpec.Builder(ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256).build());
            key = gen.generateKey();
        }
        return key;
    }

    private String decrypt(String name, String item) throws Exception {
        String[] parts = item.split(":", 2);
        if (parts.length != 2) throw new IllegalStateException("Invalid encrypted value");
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, key(), new GCMParameterSpec(128,
            Base64.decode(parts[0], Base64.NO_WRAP)));
        cipher.updateAAD(name.getBytes(StandardCharsets.UTF_8));
        return new String(cipher.doFinal(Base64.decode(parts[1], Base64.NO_WRAP)), StandardCharsets.UTF_8);
    }

    private String encrypt(String name, String value) throws Exception {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, key());
        cipher.updateAAD(name.getBytes(StandardCharsets.UTF_8));
        byte[] bytes = cipher.doFinal(value.getBytes(StandardCharsets.UTF_8));
        return Base64.encodeToString(cipher.getIV(), Base64.NO_WRAP)
                + ":" + Base64.encodeToString(bytes, Base64.NO_WRAP);
    }

    private SQLiteDatabase open() {
        // Android's default corruption handler may delete the database. Leave it intact.
        return app.openOrCreateDatabase(DATABASE, Context.MODE_PRIVATE, null, db -> {
            throw new SQLiteDatabaseCorruptException("Journal unavailable");
        });
    }

    private static String load(SQLiteDatabase db) {
        StringBuilder encrypted = new StringBuilder();
        try (Cursor rows = db.rawQuery("SELECT part, payload FROM journal ORDER BY part", null)) {
            int expected = 0;
            while (rows.moveToNext()) {
                if (rows.getInt(0) != expected++) throw new IllegalStateException("Missing journal block");
                encrypted.append(new String(rows.getBlob(1), StandardCharsets.US_ASCII));
            }
        }
        if (encrypted.length() == 0) throw new IllegalStateException("Empty journal storage");
        return encrypted.toString();
    }

    private static void store(SQLiteDatabase db, String encrypted) {
        // Keep each BLOB below the Android cursor window limit. One GCM tag covers the whole journal.
        db.beginTransaction();
        try {
            db.execSQL("CREATE TABLE IF NOT EXISTS journal (part INTEGER PRIMARY KEY, payload BLOB NOT NULL)");
            db.execSQL("DELETE FROM journal");
            int block = 64 * 1024;
            for (int i = 0; i < encrypted.length(); i += block) {
                byte[] payload = encrypted.substring(i, Math.min(i + block, encrypted.length()))
                        .getBytes(StandardCharsets.US_ASCII);
                db.execSQL("INSERT INTO journal(part, payload) VALUES(?, ?)", new Object[]{i / block, payload});
            }
            if (!encrypted.equals(load(db))) throw new IllegalStateException("Journal write incomplete");
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    private void markStored() {
        if (!data.getBoolean(IN_DATABASE, false) || data.contains(ENTRIES)) {
            if (!data.edit().putBoolean(IN_DATABASE, true).remove(ENTRIES).commit()) {
                throw new IllegalStateException("Journal migration incomplete");
            }
        }
    }

    private String readJournal() throws Exception {
        boolean exists = app.getDatabasePath(DATABASE).exists();
        boolean expected = data.getBoolean(IN_DATABASE, false);
        if (!exists && expected) throw new IllegalStateException("Journal database missing");
        String legacy = data.getString(ENTRIES, null);
        if (!exists && legacy == null) return "";

        try (SQLiteDatabase db = open()) {
            boolean hasTable;
            try (Cursor tables = db.rawQuery(
                    "SELECT 1 FROM sqlite_master WHERE type='table' AND name='journal'", null)) {
                hasTable = tables.moveToFirst();
            }
            if (!hasTable && expected) throw new IllegalStateException("Journal table missing");
            if (!hasTable && legacy == null) return "";
            String encrypted = hasTable ? load(db) : legacy;
            String value = decrypt(ENTRIES, encrypted);
            if (!hasTable) {
                // Validate before moving the old ciphertext. Never remove the original before commit.
                new JSONArray(value);
                store(db, encrypted);
            }
            markStored();
            return value;
        }
    }

    String read(String name) throws Exception {
        synchronized (LOCK) {
            if (ENTRIES.equals(name)) return readJournal();
            String item = data.getString(name, null);
            return item == null ? "" : decrypt(name, item);
        }
    }

    void save(String name, String value) throws Exception {
        synchronized (LOCK) {
            if (ENTRIES.equals(name)) {
                new JSONArray(value);
                // A failed read must never become an empty overwrite, including on the first write.
                readJournal();
                String encrypted = encrypt(name, value);
                try (SQLiteDatabase db = open()) {
                    store(db, encrypted);
                }
                markStored();
            } else {
                data.edit().putString(name, encrypt(name, value)).apply();
            }
        }
    }
}
