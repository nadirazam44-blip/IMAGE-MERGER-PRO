package com.imagemerger.pro;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.WebView;
import android.webkit.WebSettings;
import android.webkit.WebChromeClient;
import android.webkit.ValueCallback;
import android.webkit.JavascriptInterface;
import android.content.Intent;
import android.net.Uri;
import android.content.ClipData;
import android.widget.Toast;
import android.content.ContentValues;
import android.provider.MediaStore;
import android.os.Build;
import android.util.Base64;

import java.util.ArrayList;
import java.io.OutputStream;

public class MainActivity extends Activity {

    private WebView webView;
    private ValueCallback<Uri[]> fileCallback;
    private static final int FILE_REQUEST = 100;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        webView = new WebView(this);
        setContentView(webView);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(true);

        webView.addJavascriptInterface(new Object() {
            @JavascriptInterface
            public void saveImage(String imageData) {
                runOnUiThread(() -> {
                    try {
                        if (Build.VERSION.SDK_INT < 29) {
                            Toast.makeText(MainActivity.this,
                                "يلزم تحديث طريقة الحفظ لهذا الإصدار",
                                Toast.LENGTH_LONG).show();
                            return;
                        }

                        byte[] bytes = Base64.decode(
                            imageData, Base64.DEFAULT);

                        ContentValues values = new ContentValues();
                        values.put(MediaStore.Images.Media.DISPLAY_NAME,
                            "IMAGE-MERGER-" + System.currentTimeMillis() + ".jpg");
                        values.put(MediaStore.Images.Media.MIME_TYPE,
                            "image/jpeg");
                        values.put(MediaStore.Images.Media.RELATIVE_PATH,
                            "Pictures/IMAGE MERGER PRO");

                        Uri uri = getContentResolver().insert(
                            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                            values);

                        if (uri == null) throw new Exception();

                        OutputStream output =
                            getContentResolver().openOutputStream(uri);

                        if (output == null) throw new Exception();

                        output.write(bytes);
                        output.close();

                        Toast.makeText(MainActivity.this,
                            "تم حفظ الصورة في المعرض بنجاح",
                            Toast.LENGTH_LONG).show();

                    } catch (Exception e) {
                        Toast.makeText(MainActivity.this,
                            "فشل حفظ الصورة، حاول مرة أخرى",
                            Toast.LENGTH_LONG).show();
                    }
                });
            }
        }, "AndroidSaver");

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(
                WebView view,
                ValueCallback<Uri[]> callback,
                FileChooserParams params) {

                fileCallback = callback;
                Intent intent = params.createIntent();
                intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);

                try {
                    startActivityForResult(intent, FILE_REQUEST);
                } catch (Exception e) {
                    fileCallback.onReceiveValue(null);
                    fileCallback = null;
                    return false;
                }
                return true;
            }
        });

        webView.loadUrl("file:///android_asset/index.html");
    }

    @Override
    protected void onActivityResult(
        int requestCode, int resultCode, Intent data) {

        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == FILE_REQUEST && fileCallback != null) {
            ArrayList<Uri> selected = new ArrayList<>();

            if (resultCode == RESULT_OK && data != null) {
                ClipData clipData = data.getClipData();

                if (clipData != null) {
                    for (int i = 0; i < clipData.getItemCount(); i++) {
                        selected.add(clipData.getItemAt(i).getUri());
                    }
                } else if (data.getData() != null) {
                    selected.add(data.getData());
                }
            }

            Uri[] results = selected.isEmpty()
                ? null : selected.toArray(new Uri[0]);

            fileCallback.onReceiveValue(results);
            fileCallback = null;
        }
    }

    @Override
    public void onBackPressed() {
        if (webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }
}
