package com.zekr.core;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileNotFoundException;

/**
 * بيدّي شاشة التثبيت صلاحية قراءة ملف التحديث بس (من cache/upd). بديل FileProvider من غير AndroidX.
 * الـ authority = اسم الحزمة + ".apk" (بيتحدد في manifest بـ ${applicationId}).
 */
public class ApkProvider extends ContentProvider {
    public static String authority(android.content.Context c) { return c.getPackageName() + ".apk"; }

    private File file(Uri u) throws FileNotFoundException {
        try {
            String n = u.getLastPathSegment();
            if (n == null || n.contains("/") || n.contains("\\") || n.contains("..") || !(n.endsWith(".apk") || n.endsWith(".png")))
                throw new FileNotFoundException();
            File dir = new File(getContext().getCacheDir(), "upd");
            File f = new File(dir, n);
            if (!f.getCanonicalPath().startsWith(dir.getCanonicalPath() + File.separator) || !f.isFile())
                throw new FileNotFoundException();
            return f;
        } catch (FileNotFoundException e) {
            throw e;
        } catch (Exception e) {
            throw new FileNotFoundException();
        }
    }

    @Override public boolean onCreate() { return true; }

    @Override public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        return ParcelFileDescriptor.open(file(uri), ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override public Cursor query(Uri uri, String[] p, String s, String[] a, String o) {
        try {
            File f = file(uri);
            MatrixCursor c = new MatrixCursor(new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE});
            c.addRow(new Object[]{f.getName(), f.length()});
            return c;
        } catch (Exception e) {
            return null;
        }
    }

    @Override public String getType(Uri uri) {
        String n = uri.getLastPathSegment();
        return n != null && n.endsWith(".png") ? "image/png" : "application/vnd.android.package-archive";
    }
    @Override public Uri insert(Uri uri, ContentValues v) { return null; }
    @Override public int delete(Uri uri, String s, String[] a) { return 0; }
    @Override public int update(Uri uri, ContentValues v, String s, String[] a) { return 0; }
}
