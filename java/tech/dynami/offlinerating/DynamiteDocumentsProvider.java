package tech.dynami.offlinerating;

import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.os.CancellationSignal;
import android.os.ParcelFileDescriptor;
import android.provider.DocumentsContract.Document;
import android.provider.DocumentsContract.Root;
import android.provider.DocumentsProvider;
import android.webkit.MimeTypeMap;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;

/**
 * Exposes Dynamite's external files directory (charts, __rena_index_2, and OfflineRating/) directly inside
 * the Android system Files app (DocumentsUI) and third-party SAF managers on Android 11 - 16+, bypassing
 * Scoped Storage restrictions on /Android/data/.
 */
public final class DynamiteDocumentsProvider extends DocumentsProvider {
    private static final String ROOT_ID = "dynamite_files_root";

    private static final String[] DEFAULT_ROOT_PROJECTION = new String[]{
        Root.COLUMN_ROOT_ID,
        Root.COLUMN_FLAGS,
        Root.COLUMN_ICON,
        Root.COLUMN_TITLE,
        Root.COLUMN_SUMMARY,
        Root.COLUMN_DOCUMENT_ID,
        Root.COLUMN_AVAILABLE_BYTES
    };

    private static final String[] DEFAULT_DOCUMENT_PROJECTION = new String[]{
        Document.COLUMN_DOCUMENT_ID,
        Document.COLUMN_MIME_TYPE,
        Document.COLUMN_DISPLAY_NAME,
        Document.COLUMN_LAST_MODIFIED,
        Document.COLUMN_FLAGS,
        Document.COLUMN_SIZE
    };

    private File getBaseDir() {
        Context ctx = getContext();
        if (ctx == null) return null;
        File ext = ctx.getExternalFilesDir(null);
        if (ext == null) ext = ctx.getFilesDir();
        if (ext != null && !ext.exists()) ext.mkdirs();
        return ext;
    }

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public Cursor queryRoots(String[] projection) throws FileNotFoundException {
        MatrixCursor result = new MatrixCursor(projection != null ? projection : DEFAULT_ROOT_PROJECTION);
        File base = getBaseDir();
        if (base == null) return result;
        Context ctx = getContext();
        int iconRes = ctx != null ? ctx.getApplicationInfo().icon : android.R.drawable.sym_def_app_icon;

        MatrixCursor.RowBuilder row = result.newRow();
        row.add(Root.COLUMN_ROOT_ID, ROOT_ID);
        row.add(Root.COLUMN_FLAGS, Root.FLAG_SUPPORTS_CREATE | Root.FLAG_SUPPORTS_IS_CHILD | Root.FLAG_LOCAL_ONLY);
        row.add(Root.COLUMN_ICON, iconRes);
        row.add(Root.COLUMN_TITLE, "Dynamite R");
        row.add(Root.COLUMN_SUMMARY, "Charts & OfflineRating");
        row.add(Root.COLUMN_DOCUMENT_ID, getDocIdForFile(base));
        row.add(Root.COLUMN_AVAILABLE_BYTES, base.getFreeSpace());
        return result;
    }

    @Override
    public Cursor queryDocument(String documentId, String[] projection) throws FileNotFoundException {
        MatrixCursor result = new MatrixCursor(projection != null ? projection : DEFAULT_DOCUMENT_PROJECTION);
        includeFile(result, documentId, null);
        return result;
    }

    @Override
    public Cursor queryChildDocuments(String parentDocumentId, String[] projection, String sortOrder) throws FileNotFoundException {
        MatrixCursor result = new MatrixCursor(projection != null ? projection : DEFAULT_DOCUMENT_PROJECTION);
        File parent = getFileForDocId(parentDocumentId);
        File[] children = parent.listFiles();
        if (children != null) {
            for (File child : children) {
                includeFile(result, null, child);
            }
        }
        return result;
    }

    @Override
    public ParcelFileDescriptor openDocument(String documentId, String mode, CancellationSignal signal) throws FileNotFoundException {
        File file = getFileForDocId(documentId);
        int accessMode = ParcelFileDescriptor.parseMode(mode);
        return ParcelFileDescriptor.open(file, accessMode);
    }

    @Override
    public String createDocument(String parentDocumentId, String mimeType, String displayName) throws FileNotFoundException {
        File parent = getFileForDocId(parentDocumentId);
        File file = new File(parent, displayName);
        int n = 1;
        while (file.exists()) {
            file = new File(parent, displayName + " (" + (n++) + ")");
        }
        try {
            if (Document.MIME_TYPE_DIR.equals(mimeType)) {
                if (!file.mkdirs()) throw new FileNotFoundException("Failed to create directory");
            } else {
                if (!file.createNewFile()) throw new FileNotFoundException("Failed to create file");
            }
        } catch (IOException e) {
            throw new FileNotFoundException(e.getMessage());
        }
        return getDocIdForFile(file);
    }

    @Override
    public void deleteDocument(String documentId) throws FileNotFoundException {
        File file = getFileForDocId(documentId);
        if (!deleteRecursive(file)) {
            throw new FileNotFoundException("Failed to delete " + file);
        }
    }

    @Override
    public String renameDocument(String documentId, String displayName) throws FileNotFoundException {
        File src = getFileForDocId(documentId);
        File dst = new File(src.getParentFile(), displayName);
        if (!src.renameTo(dst)) {
            throw new FileNotFoundException("Failed to rename");
        }
        return getDocIdForFile(dst);
    }

    @Override
    public boolean isChildDocument(String parentDocumentId, String documentId) {
        if (parentDocumentId == null || documentId == null) return false;
        if (parentDocumentId.equals(documentId)) return true;
        String prefix = parentDocumentId.endsWith("/") ? parentDocumentId : (parentDocumentId + "/");
        return documentId.startsWith(prefix);
    }

    private boolean deleteRecursive(File f) {
        if (f.isDirectory()) {
            File[] children = f.listFiles();
            if (children != null) {
                for (File c : children) deleteRecursive(c);
            }
        }
        return f.delete();
    }

    private String getDocIdForFile(File file) {
        File base = getBaseDir();
        if (base == null) return ROOT_ID;
        String rootPath = base.getAbsolutePath();
        String fullPath = file.getAbsolutePath();
        if (rootPath.equals(fullPath)) return ROOT_ID;
        if (fullPath.startsWith(rootPath + File.separator)) {
            return ROOT_ID + "/" + fullPath.substring(rootPath.length() + 1).replace('\\', '/');
        }
        return ROOT_ID;
    }

    private File getFileForDocId(String docId) throws FileNotFoundException {
        File base = getBaseDir();
        if (base == null) throw new FileNotFoundException("Base directory unavailable");
        if (ROOT_ID.equals(docId) || (ROOT_ID + "/").equals(docId)) return base;
        if (!docId.startsWith(ROOT_ID + "/")) throw new FileNotFoundException("Invalid docId: " + docId);
        String rel = docId.substring(ROOT_ID.length() + 1);
        if (rel.contains("..")) throw new FileNotFoundException("Invalid path");
        File target = new File(base, rel);
        if (!target.exists()) throw new FileNotFoundException("Not found: " + target);
        return target;
    }

    private void includeFile(MatrixCursor result, String docId, File file) throws FileNotFoundException {
        if (docId == null) docId = getDocIdForFile(file);
        else file = getFileForDocId(docId);

        int flags = 0;
        if (file.isDirectory()) {
            if (file.canWrite()) flags |= Document.FLAG_DIR_SUPPORTS_CREATE;
        } else if (file.canWrite()) {
            flags |= Document.FLAG_SUPPORTS_WRITE;
        }
        if (file.getParentFile() != null && file.getParentFile().canWrite() && !ROOT_ID.equals(docId)) {
            flags |= Document.FLAG_SUPPORTS_DELETE | Document.FLAG_SUPPORTS_RENAME;
        }

        String displayName = ROOT_ID.equals(docId) ? "Dynamite Files" : file.getName();
        String mimeType = getMimeType(file);

        MatrixCursor.RowBuilder row = result.newRow();
        row.add(Document.COLUMN_DOCUMENT_ID, docId);
        row.add(Document.COLUMN_DISPLAY_NAME, displayName);
        row.add(Document.COLUMN_SIZE, file.length());
        row.add(Document.COLUMN_MIME_TYPE, mimeType);
        row.add(Document.COLUMN_LAST_MODIFIED, file.lastModified());
        row.add(Document.COLUMN_FLAGS, flags);
    }

    private static String getMimeType(File file) {
        if (file.isDirectory()) return Document.MIME_TYPE_DIR;
        String name = file.getName();
        int dot = name.lastIndexOf('.');
        if (dot >= 0) {
            String ext = name.substring(dot + 1).toLowerCase();
            if ("csv".equals(ext) || "txt".equals(ext)) return "text/plain";
            String mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext);
            if (mime != null) return mime;
        }
        if (name.startsWith("__rena_index")) return "text/plain";
        return "application/octet-stream";
    }
}
