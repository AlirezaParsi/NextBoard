package dev.nextboard.test;
import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.webkit.MimeTypeMap;
import java.io.File;
/** What Gboard has in its manifest: content://(package).fileprovider/content/ is the folder share_content. */
public class Files extends ContentProvider {
    @Override public boolean onCreate() { return true; }
    @Override public String getType(Uri u) { String s = u.getLastPathSegment(); return MimeTypeMap.getSingleton().getMimeTypeFromExtension(s.substring(s.lastIndexOf('.') + 1)); }
    @Override public ParcelFileDescriptor openFile(Uri u, String mode) throws java.io.FileNotFoundException { return ParcelFileDescriptor.open(new File(getContext().getFilesDir(), "share_content/" + u.getLastPathSegment()), ParcelFileDescriptor.MODE_READ_ONLY); }
    @Override public Cursor query(Uri u, String[] a, String b, String[] c, String d) { return null; }
    @Override public Uri insert(Uri u, ContentValues v) { return null; }
    @Override public int delete(Uri u, String a, String[] b) { return 0; }
    @Override public int update(Uri u, ContentValues v, String a, String[] b) { return 0; }
}
