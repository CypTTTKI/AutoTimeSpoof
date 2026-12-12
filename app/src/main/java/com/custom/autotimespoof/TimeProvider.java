package com.custom.autotimespoof;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;

public class TimeProvider extends ContentProvider {

    public static final String AUTHORITY = "com.custom.autotimespoof.timeprovider";
    public static final Uri CONTENT_URI = Uri.parse("content://" + AUTHORITY + "/offset");
    public static final String PREFS_NAME = "autotimespoof_prefs";
    public static final String KEY_OFFSET_MS = "offset_ms";

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection,
                        String[] selectionArgs, String sortOrder) {
        Context ctx = getContext();
        long offset = 0L;
        if (ctx != null) {
            SharedPreferences prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            offset = prefs.getLong(KEY_OFFSET_MS, 0L);
        }
        MatrixCursor cursor = new MatrixCursor(new String[]{KEY_OFFSET_MS});
        cursor.addRow(new Object[]{offset});
        return cursor;
    }

    @Override public String getType(Uri uri) { return null; }
    @Override public Uri insert(Uri uri, ContentValues values) { return null; }
    @Override public int delete(Uri uri, String selection, String[] selectionArgs) { return 0; }
    @Override public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) { return 0; }
}
