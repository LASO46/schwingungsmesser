package de.laso46.schwingungsmesser;

import android.app.Activity;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Intent;
import android.net.Uri;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Base64;
import android.webkit.JavascriptInterface;

import java.io.OutputStream;

/** Speichert Exporte der Web-App in Downloads/Schwingungsmesser und öffnet auf Wunsch das Teilen-Menü. */
public class FileBridge {

    private final Activity activity;

    FileBridge(Activity activity) {
        this.activity = activity;
    }

    @JavascriptInterface
    public String save(String name, String mime, String base64, boolean share) {
        try {
            byte[] data = Base64.decode(base64, Base64.DEFAULT);
            ContentValues cv = new ContentValues();
            cv.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
            cv.put(MediaStore.MediaColumns.MIME_TYPE, mime);
            cv.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/Schwingungsmesser");
            ContentResolver cr = activity.getContentResolver();
            Uri uri = cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
            if (uri == null) return "Speichern fehlgeschlagen: kein Zugriff auf Downloads";
            try (OutputStream os = cr.openOutputStream(uri)) {
                if (os == null) return "Speichern fehlgeschlagen: Datei nicht beschreibbar";
                os.write(data);
            }
            if (share) {
                final Intent send = new Intent(Intent.ACTION_SEND);
                send.setType(mime);
                send.putExtra(Intent.EXTRA_STREAM, uri);
                send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                final String title = name;
                activity.runOnUiThread(() -> {
                    try {
                        activity.startActivity(Intent.createChooser(send, title));
                    } catch (Exception ignored) {
                    }
                });
            }
            return "Gespeichert in Downloads/Schwingungsmesser: " + name;
        } catch (Exception e) {
            return "Speichern fehlgeschlagen: " + e.getMessage();
        }
    }
}
