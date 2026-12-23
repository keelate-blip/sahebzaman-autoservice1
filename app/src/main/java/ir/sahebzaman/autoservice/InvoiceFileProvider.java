package ir.sahebzaman.autoservice;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.File;
import java.io.FileNotFoundException;

public class InvoiceFileProvider extends ContentProvider {
  private File invoiceFile() { return new File(new File(getContext().getCacheDir(), "invoices"), "invoice.pdf"); }
  @Override public boolean onCreate() { return true; }
  @Override public String getType(Uri uri) { return "application/pdf"; }
  @Override public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
    if (!"invoice.pdf".equals(uri.getLastPathSegment())) throw new FileNotFoundException("File not found");
    return ParcelFileDescriptor.open(invoiceFile(), ParcelFileDescriptor.MODE_READ_ONLY);
  }
  @Override public Cursor query(Uri uri, String[] projection, String selection, String[] args, String sortOrder) {
    File f = invoiceFile();
    MatrixCursor c = new MatrixCursor(new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE});
    c.addRow(new Object[]{"فاکتور-اتوسرویس.pdf", f.exists() ? f.length() : 0});
    return c;
  }
  @Override public Uri insert(Uri uri, ContentValues values) { throw new UnsupportedOperationException(); }
  @Override public int delete(Uri uri, String selection, String[] args) { throw new UnsupportedOperationException(); }
  @Override public int update(Uri uri, ContentValues values, String selection, String[] args) { throw new UnsupportedOperationException(); }
}
