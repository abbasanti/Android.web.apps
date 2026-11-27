package com.webapp.launcher;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.pm.ShortcutInfoCompat;
import androidx.core.content.pm.ShortcutManagerCompat;
import androidx.core.graphics.drawable.IconCompat;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "webapp_launcher_prefs";
    private static final String KEY_APPS = "saved_apps_json";

    private static class WebAppItem {
        String name;
        String url;

        WebAppItem(String name, String url) {
            this.name = name;
            this.url = url;
        }
    }

    private final List<WebAppItem> savedApps = new ArrayList<>();
    private final List<String> displayList = new ArrayList<>();
    private ArrayAdapter<String> listAdapter;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        EditText etName = findViewById(R.id.etAppName);
        EditText etUrl = findViewById(R.id.etAppUrl);
        Button btnCreate = findViewById(R.id.btnCreateApp);
        ListView lvSaved = findViewById(R.id.lvSavedApps);

        listAdapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, displayList);
        lvSaved.setAdapter(listAdapter);
        loadSavedApps();

        btnCreate.setOnClickListener(v -> {
            String appName = etName.getText().toString().trim();
            String appUrl = etUrl.getText().toString().trim();

            if (appName.isEmpty() || appUrl.isEmpty()) {
                Toast.makeText(this, "Completa el nombre y el enlace", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!appUrl.startsWith("http://") && !appUrl.startsWith("https://")) {
                appUrl = "https://" + appUrl;
            }

            saveAppItem(appName, appUrl);
            createPinnedShortcutWithFavicon(appName, appUrl);
            etName.setText("");
            etUrl.setText("");
        });

        lvSaved.setOnItemClickListener((parent, view, position, id) -> {
            WebAppItem item = savedApps.get(position);
            openWebApp(item.name, item.url);
        });

        lvSaved.setOnItemLongClickListener((parent, view, position, id) -> {
            WebAppItem item = savedApps.get(position);
            new AlertDialog.Builder(this)
                    .setTitle(item.name)
                    .setItems(new CharSequence[]{
                            "Abrir Web App",
                            "Volver a fijar acceso directo en inicio",
                            "Eliminar de la lista"
                    }, (dialog, which) -> {
                        if (which == 0) {
                            openWebApp(item.name, item.url);
                        } else if (which == 1) {
                            createPinnedShortcutWithFavicon(item.name, item.url);
                        } else if (which == 2) {
                            savedApps.remove(position);
                            persistSavedApps();
                            refreshListView();
                        }
                    })
                    .show();
            return true;
        });
    }

    private void openWebApp(String name, String url) {
        Intent intent = new Intent(this, WebAppActivity.class);
        intent.setAction(Intent.ACTION_VIEW);
        intent.setData(Uri.parse(url));
        intent.putExtra("EXTRA_URL", url);
        intent.putExtra("EXTRA_TITLE", name);
        startActivity(intent);
    }

    private void createPinnedShortcutWithFavicon(String name, String targetUrl) {
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(this)) {
            Toast.makeText(this, "Tu launcher no soporta accesos directos fijados", Toast.LENGTH_LONG).show();
            return;
        }

        Toast.makeText(this, "Preparando ícono y acceso directo...", Toast.LENGTH_SHORT).show();

        executor.execute(() -> {
            Bitmap favicon = downloadFavicon(targetUrl);
            runOnUiThread(() -> {
                Intent launchIntent = new Intent(this, WebAppActivity.class);
                launchIntent.setAction(Intent.ACTION_VIEW);
                launchIntent.setData(Uri.parse(targetUrl));
                launchIntent.putExtra("EXTRA_URL", targetUrl);
                launchIntent.putExtra("EXTRA_TITLE", name);

                IconCompat icon = (favicon != null)
                        ? IconCompat.createWithBitmap(favicon)
                        : IconCompat.createWithResource(this, R.mipmap.ic_launcher);

                String shortcutId = "webapp_" + targetUrl.hashCode();
                ShortcutInfoCompat shortcutInfo = new ShortcutInfoCompat.Builder(this, shortcutId)
                        .setShortLabel(name)
                        .setLongLabel(name)
                        .setIcon(icon)
                        .setIntent(launchIntent)
                        .build();

                ShortcutManagerCompat.requestPinShortcut(this, shortcutInfo, null);
            });
        });
    }

    private Bitmap downloadFavicon(String siteUrl) {
        try {
            Uri uri = Uri.parse(siteUrl);
            String host = uri.getHost();
            if (host == null || host.isEmpty()) return null;

            String faviconApi = "https://www.google.com/s2/favicons?domain=" + Uri.encode(host) + "&sz=128";
            HttpURLConnection conn = (HttpURLConnection) new URL(faviconApi).openConnection();
            conn.setConnectTimeout(4000);
            conn.setReadTimeout(4000);
            conn.connect();

            if (conn.getResponseCode() == 200) {
                try (InputStream is = conn.getInputStream()) {
                    return BitmapFactory.decodeStream(is);
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private void saveAppItem(String name, String url) {
        for (int i = 0; i < savedApps.size(); i++) {
            if (savedApps.get(i).url.equalsIgnoreCase(url)) {
                savedApps.set(i, new WebAppItem(name, url));
                persistSavedApps();
                refreshListView();
                return;
            }
        }
        savedApps.add(0, new WebAppItem(name, url));
        persistSavedApps();
        refreshListView();
    }

    private void persistSavedApps() {
        try {
            JSONArray array = new JSONArray();
            for (WebAppItem item : savedApps) {
                JSONObject obj = new JSONObject();
                obj.put("name", item.name);
                obj.put("url", item.url);
                array.put(obj);
            }
            SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            prefs.edit().putString(KEY_APPS, array.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    private void loadSavedApps() {
        savedApps.clear();
        try {
            SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            String raw = prefs.getString(KEY_APPS, "[]");
            JSONArray array = new JSONArray(raw);
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.getJSONObject(i);
                savedApps.add(new WebAppItem(obj.getString("name"), obj.getString("url")));
            }
        } catch (Exception ignored) {
        }
        refreshListView();
    }

    private void refreshListView() {
        displayList.clear();
        for (WebAppItem item : savedApps) {
            displayList.add(item.name + "\n" + item.url);
        }
        listAdapter.notifyDataSetChanged();
    }
}
