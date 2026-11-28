package com.example.offgrid;

import android.content.ContentValues;
import android.database.Cursor;

import androidx.sqlite.db.SupportSQLiteDatabase;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.concurrent.Callable;

/** Local history snapshot. Plaintext is held only in memory and rewrapped on restore. */
final class ChatBackup {
    static final int MAX_BYTES = 24 * 1024 * 1024;
    private static final int MAX_ROWS = 10_000;

    private enum Table {
        MESSAGES(
                "messages",
                "id,conversationId,content,outgoing,read,displayTimeMs,status,kind,progress",
                "sstlllssl",
                ""),
        MEDIA(
                "media",
                "id,senderId,targetId,mime,state,metadata,file,received,outgoing,byteCount,chunkCount,createdAt,lastQuery,paused",
                "sssssttbllllll",
                " WHERE length(file) > 0"),
        WITHDRAWALS(
                "withdrawals",
                "id,senderId,targetId,senderKey,requestId,request,response,outgoing,confirmed,timestamp,createdAt",
                "sssssttllll",
                "");
        final String name, columns, types, filter;
        final String[] fields;

        Table(String name, String columns, String types, String filter) {
            this.name = name;
            this.columns = columns;
            this.types = types;
            this.filter = filter;
            fields = columns.split(",");
        }

        String scope(String field, String id) {
            switch (field) {
                case "content":
                    return "history:" + id;
                case "metadata":
                    return "media-meta:" + id;
                case "file":
                    return "media-file:" + id;
                case "request":
                    return "withdraw:" + id;
                case "response":
                    return "withdraw-reply:" + id;
                default:
                    throw new IllegalArgumentException("Unknown protected field");
            }
        }
    }

    static byte[] exportArchive(MessageStore store, String identity, char[] password)
            throws Exception {
        byte[] plain =
                store.database.runInTransaction(
                        (Callable<byte[]>)
                                () -> {
                                    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                                    DataOutputStream out = new DataOutputStream(bytes);
                                    out.writeUTF(identity);
                                    SupportSQLiteDatabase db =
                                            store.database.getOpenHelper().getWritableDatabase();
                                    for (Table table : Table.values()) {
                                        try (Cursor rows =
                                                db.query(
                                                        "SELECT "
                                                                + table.columns
                                                                + " FROM "
                                                                + table.name
                                                                + table.filter
                                                                + " ORDER BY id")) {
                                            if (rows.getCount() > MAX_ROWS)
                                                throw new IOException("Too many rows to back up");
                                            out.writeInt(rows.getCount());
                                            while (rows.moveToNext()) {
                                                String id = rows.getString(0);
                                                for (int i = 0; i < table.fields.length; i++) {
                                                    char type = table.types.charAt(i);
                                                    if (type == 's')
                                                        out.writeUTF(rows.getString(i));
                                                    else if (type == 'l')
                                                        out.writeLong(rows.getLong(i));
                                                    else {
                                                        byte[] data = rows.getBlob(i);
                                                        if (type == 't' && data.length > 0)
                                                            data =
                                                                    store.cipher.decrypt(
                                                                            table.scope(
                                                                                    table.fields[i],
                                                                                    id),
                                                                            data);
                                                        try {
                                                            out.writeInt(data.length);
                                                            out.write(data);
                                                        } finally {
                                                            Arrays.fill(data, (byte) 0);
                                                        }
                                                    }
                                                }
                                                if (bytes.size() > MAX_BYTES - 56)
                                                    throw new IOException(
                                                            "Chat backup exceeds 24 MiB");
                                            }
                                        }
                                    }
                                    return bytes.toByteArray();
                                });
        try {
            return IdentityBackup.encryptEnvelope(
                    plain,
                    password,
                    IdentityBackup.DEFAULT_LOG_N,
                    IdentityBackup.CHAT_MAGIC,
                    MAX_BYTES);
        } finally {
            Arrays.fill(plain, (byte) 0);
        }
    }

    static void restoreArchive(MessageStore store, String identity, byte[] archive, char[] password)
            throws Exception {
        byte[] plain =
                IdentityBackup.decryptEnvelope(
                        archive, password, IdentityBackup.CHAT_MAGIC, MAX_BYTES);
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(plain))) {
            if (!identity.equals(in.readUTF()))
                throw new IOException("Restore the matching identity backup first");
            store.database.runInTransaction(
                    (Callable<Void>)
                            () -> {
                                SupportSQLiteDatabase db =
                                        store.database.getOpenHelper().getWritableDatabase();
                                for (String table :
                                        new String[] {
                                            "messages", "media", "pending_messages", "withdrawals"
                                        }) {
                                    try (Cursor rows =
                                            db.query("SELECT 1 FROM " + table + " LIMIT 1")) {
                                        if (rows.moveToFirst())
                                            throw new IOException(
                                                    "Chat restore requires empty history and"
                                                        + " queues");
                                    }
                                }
                                for (Table table : Table.values()) {
                                    int count = in.readInt();
                                    if (count < 0 || count > MAX_ROWS)
                                        throw new IOException("Invalid row count");
                                    for (int row = 0; row < count; row++) {
                                        ContentValues values = new ContentValues();
                                        String id = in.readUTF();
                                        if (!id.matches("[0-9a-fA-F-]{1,128}"))
                                            throw new IOException("Invalid archived message ID");
                                        values.put("id", id);
                                        for (int i = 1; i < table.fields.length; i++) {
                                            String field = table.fields[i];
                                            char type = table.types.charAt(i);
                                            if (type == 's') values.put(field, in.readUTF());
                                            else if (type == 'l') values.put(field, in.readLong());
                                            else {
                                                int size = in.readInt();
                                                if (size < 0
                                                        || size > 300_000
                                                        || size > in.available())
                                                    throw new IOException(
                                                            "Invalid archived field size");
                                                byte[] data = new byte[size];
                                                in.readFully(data);
                                                try {
                                                    values.put(
                                                            field,
                                                            type == 't' && size > 0
                                                                    ? store.cipher.encrypt(
                                                                            table.scope(field, id),
                                                                            data)
                                                                    : data.clone());
                                                } finally {
                                                    Arrays.fill(data, (byte) 0);
                                                }
                                            }
                                        }
                                        normalize(table, values);
                                        db.insert(
                                                table.name,
                                                android.database.sqlite.SQLiteDatabase
                                                        .CONFLICT_ABORT,
                                                values);
                                    }
                                }
                                if (in.read() != -1)
                                    throw new IOException("Unexpected archive data");
                                return null;
                            });
        } finally {
            Arrays.fill(plain, (byte) 0);
        }
    }

    private static void normalize(Table table, ContentValues values) {
        if (table == Table.MEDIA) {
            values.put("paused", 0);
            String state = values.getAsString("state");
            if (!state.equals("COMPLETE") && !state.equals("CANCELLED"))
                values.put("state", "FAILED");
        }
        if (table != Table.MESSAGES) return;
        switch (values.getAsString("status")) {
            case "UNSEND_PENDING":
                values.put("status", "UNSEND_EXPIRED");
                break;
            case "QUEUED":
            case "PAUSED":
            case "TRANSFERRING":
            case "RECEIVING":
                values.put("status", "FAILED");
                break;
            case "FORWARDED":
                if (!"public".equals(values.getAsString("conversationId")))
                    values.put("status", "EXPIRED");
                break;
            default:
                break;
        }
    }
}
