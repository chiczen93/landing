package ma.zena.crm;

import android.Manifest;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.PermissionRequest;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.ProgressBar;
import android.widget.Toast;

public class MainActivity extends Activity {

    // Adresse de l'application (nouvelle interface du CRM)
    private static final String URL_APP = "https://chiczen93.github.io/landing/crm-v2/";
    private static final String HOTE_APP = "chiczen93.github.io";

    private static final int REQ_FICHIER = 11;
    private static final int REQ_PERMS = 12;

    private WebView web;
    private ProgressBar barre;
    private ValueCallback<Uri[]> rappelFichier;
    private PermissionRequest demandeEnAttente;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        FrameLayout racine = new FrameLayout(this);
        web = new WebView(this);
        racine.addView(web, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        barre = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        barre.setIndeterminate(true);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 8);
        racine.addView(barre, lp);
        setContentView(racine);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccess(false);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        s.setUserAgentString(s.getUserAgentString() + " ZenaCRMApp/1.0");
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true);

        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest req) {
                Uri u = req.getUrl();
                String sch = u.getScheme() == null ? "" : u.getScheme();
                if ((sch.equals("https") || sch.equals("http")) && HOTE_APP.equals(u.getHost())) return false;
                ouvrirDehors(u);
                return true;
            }

            @Override
            public void onPageStarted(WebView v, String url, Bitmap f) { barre.setVisibility(View.VISIBLE); }

            @Override
            public void onPageFinished(WebView v, String url) { barre.setVisibility(View.GONE); }

            @Override
            public void onReceivedError(WebView v, WebResourceRequest req, WebResourceError err) {
                if (req.isForMainFrame()) {
                    v.loadData("<html><body style='font-family:sans-serif;background:#F5F4F1;color:#17161C;display:flex;align-items:center;justify-content:center;height:90vh;text-align:center'>"
                            + "<div><h2 style='font-weight:600'>Pas de connexion</h2><p style='color:#6B6975'>Vérifiez internet puis touchez le bouton.</p>"
                            + "<a href='" + URL_APP + "' style='display:inline-block;margin-top:12px;padding:14px 22px;border-radius:12px;background:#5B4BDB;color:#fff;text-decoration:none;font-weight:600'>Réessayer</a></div></body></html>",
                            "text/html; charset=utf-8", "UTF-8");
                }
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (rappelFichier != null) rappelFichier.onReceiveValue(null);
                rappelFichier = cb;
                try {
                    startActivityForResult(p.createIntent(), REQ_FICHIER);
                } catch (ActivityNotFoundException e) {
                    rappelFichier = null;
                    return false;
                }
                return true;
            }

            @Override
            public void onPermissionRequest(final PermissionRequest r) {
                runOnUiThread(() -> {
                    boolean micro = false;
                    for (String res : r.getResources()) if (PermissionRequest.RESOURCE_AUDIO_CAPTURE.equals(res)) micro = true;
                    if (micro && checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                        demandeEnAttente = r;
                        requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_PERMS);
                    } else {
                        r.grant(r.getResources());
                    }
                });
            }
        });

        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 13);
        }

        if (savedInstanceState != null) web.restoreState(savedInstanceState);
        else web.loadUrl(URL_APP);
    }

    private void ouvrirDehors(Uri u) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, u);
            if ("tel".equals(u.getScheme())) i = new Intent(Intent.ACTION_DIAL, u);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "Aucune application pour ouvrir ce lien", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int code, int res, Intent data) {
        if (code == REQ_FICHIER && rappelFichier != null) {
            rappelFichier.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(res, data));
            rappelFichier = null;
            return;
        }
        super.onActivityResult(code, res, data);
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] res) {
        if (code == REQ_PERMS && demandeEnAttente != null) {
            if (res.length > 0 && res[0] == PackageManager.PERMISSION_GRANTED) demandeEnAttente.grant(demandeEnAttente.getResources());
            else demandeEnAttente.deny();
            demandeEnAttente = null;
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        web.saveState(out);
    }

    @Override
    public void onBackPressed() {
        if (web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }

    @Override
    protected void onPause() {
        super.onPause();
        CookieManager.getInstance().flush();
    }
}
