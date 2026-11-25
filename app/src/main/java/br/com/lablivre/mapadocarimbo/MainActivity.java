package br.com.lablivre.mapadocarimbo;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.webkit.GeolocationPermissions;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.Toast;

import java.net.URI;

public class MainActivity extends android.app.Activity {
    private static final String MAP_URL =
            "https://mestredamasceno.com.br/mapa/";
    private static final String SITE_ROOT =
            "https://mestredamasceno.com.br/";

    private static final int REQUEST_FOREGROUND = 101;
    private static final int REQUEST_NOTIFICATIONS = 102;

    private WebView webView;
    private boolean pendingActivation = false;

    @SuppressLint({"SetJavaScriptEnabled", "AddJavascriptInterface"})
    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        FrameLayout root = new FrameLayout(this);
        webView = new WebView(this);

        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.getSettings().setGeolocationEnabled(true);
        webView.getSettings().setAllowFileAccess(false);
        webView.getSettings().setAllowContentAccess(false);
        webView.addJavascriptInterface(new MapBridge(), "MapaCarimboAndroid");

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onGeolocationPermissionsShowPrompt(
                    String origin,
                    GeolocationPermissions.Callback callback
            ) {
                callback.invoke(
                        origin,
                        origin.startsWith("https://mestredamasceno.com.br"),
                        false
                );
            }
        });

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(
                    WebView view,
                    WebResourceRequest request
            ) {
                Uri url = request.getUrl();

                if ("mestredamasceno.com.br".equals(url.getHost())) {
                    return false;
                }

                startActivity(new Intent(Intent.ACTION_VIEW, url));
                return true;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                if (!url.startsWith(MAP_URL)) {
                    return;
                }

                String bridge =
                        "(function enviarPontos(){" +
                        "var e=document.querySelector('#mapa-carimbo');" +
                        "if(!e||!e.dataset.pontos){" +
                        "setTimeout(enviarPontos,1200);return;" +
                        "}" +
                        "if(window.MapaCarimboAndroid){" +
                        "window.MapaCarimboAndroid.receberPontos(e.dataset.pontos);" +
                        "}" +
                        "})();";

                view.evaluateJavascript(bridge, null);
            }
        });

        root.addView(
                webView,
                new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT
                )
        );

        Button alertButton = new Button(this);
        alertButton.setText("Ativar alertas de proximidade (1 km)");
        alertButton.setContentDescription(
                "Ativar alertas de proximidade para lugares e celebrações"
        );
        alertButton.setOnClickListener(v -> activateProximity());

        FrameLayout.LayoutParams buttonLayout =
                new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.WRAP_CONTENT,
                        FrameLayout.LayoutParams.WRAP_CONTENT,
                        Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL
                );
        buttonLayout.setMargins(16, 16, 16, 22);
        root.addView(alertButton, buttonLayout);

        setContentView(root);

        String target = getIntent().getStringExtra("url");
        webView.loadUrl(resolveTargetUrl(target));
    }

    private String resolveTargetUrl(String target) {
        if (target == null || target.trim().isEmpty()) {
            return MAP_URL;
        }

        Uri parsed = Uri.parse(target);

        if (parsed.getScheme() != null) {
            return target;
        }

        try {
            return URI.create(SITE_ROOT).resolve(target).toString();
        } catch (IllegalArgumentException ignored) {
            return MAP_URL;
        }
    }

    private boolean hasForegroundLocation() {
        return checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private boolean hasBackgroundLocation() {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.Q
                || checkSelfPermission(
                        Manifest.permission.ACCESS_BACKGROUND_LOCATION
                ) == PackageManager.PERMISSION_GRANTED;
    }

    private void activateProximity() {
        pendingActivation = true;

        if (!hasForegroundLocation()) {
            requestPermissions(
                    new String[]{
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                    },
                    REQUEST_FOREGROUND
            );
            return;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(
                    new String[]{Manifest.permission.POST_NOTIFICATIONS},
                    REQUEST_NOTIFICATIONS
            );
            return;
        }

        if (!hasBackgroundLocation()) {
            new AlertDialog.Builder(this)
                    .setTitle("Localização em segundo plano")
                    .setMessage(
                            "Para avisar mesmo com o app minimizado, permita " +
                            "Localização: Sempre nas configurações do Android."
                    )
                    .setNegativeButton("Agora não", null)
                    .setPositiveButton(
                            "Abrir configurações",
                            (dialog, which) -> startActivity(
                                    new Intent(
                                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                            Uri.parse("package:" + getPackageName())
                                    )
                            )
                    )
                    .show();
            return;
        }

        getSharedPreferences("mcar", MODE_PRIVATE)
                .edit()
                .putBoolean("alerts_enabled", true)
                .apply();

        GeofenceManager.registerSaved(this);

        Toast.makeText(
                this,
                "Alertas de 1 km ativados.",
                Toast.LENGTH_LONG
        ).show();
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (pendingActivation
                && hasForegroundLocation()
                && hasBackgroundLocation()) {
            activateProximity();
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

    public class MapBridge {
        @JavascriptInterface
        public void receberPontos(String json) {
            runOnUiThread(() -> {
                GeofenceManager.savePlaces(MainActivity.this, json);

                if (getSharedPreferences("mcar", MODE_PRIVATE)
                        .getBoolean("alerts_enabled", false)
                        && hasForegroundLocation()
                        && hasBackgroundLocation()) {
                    GeofenceManager.registerSaved(MainActivity.this);
                }
            });
        }
    }
}
