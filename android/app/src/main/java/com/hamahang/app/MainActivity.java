
package com.hamahang.app;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.webkit.PermissionRequest;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;

import androidx.webkit.WebViewAssetLoader;
import androidx.webkit.WebViewClientCompat;

public class MainActivity extends Activity {

    private static final int CAMERA_PERMISSION_REQUEST = 1001;

    private WebView webView;
    private PermissionRequest pendingCameraRequest;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        webView = new WebView(this);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);

        WebViewAssetLoader assetLoader =
                new WebViewAssetLoader.Builder()
                        .addPathHandler(
                                "/",
                                new WebViewAssetLoader.AssetsPathHandler(this)
                        )
                        .build();

        webView.setWebViewClient(new WebViewClientCompat() {

            @Override
            public WebResourceResponse shouldInterceptRequest(
                    WebView view,
                    WebResourceRequest request
            ) {
                return assetLoader.shouldInterceptRequest(request.getUrl());
            }

            @Override
            @SuppressWarnings("deprecation")
            public WebResourceResponse shouldInterceptRequest(
                    WebView view,
                    String url
            ) {
                return assetLoader.shouldInterceptRequest(Uri.parse(url));
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {

            @Override
            public void onPermissionRequest(PermissionRequest request) {
                runOnUiThread(() -> {

                    boolean cameraRequested = false;

                    for (String resource : request.getResources()) {
                        if (PermissionRequest.RESOURCE_VIDEO_CAPTURE.equals(resource)) {
                            cameraRequested = true;
                            break;
                        }
                    }

                    if (!cameraRequested) {
                        request.deny();
                        return;
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
                            && checkSelfPermission(Manifest.permission.CAMERA)
                            != PackageManager.PERMISSION_GRANTED) {

                        pendingCameraRequest = request;

                        requestPermissions(
                                new String[]{Manifest.permission.CAMERA},
                                CAMERA_PERMISSION_REQUEST
                        );

                    } else {
                        request.grant(new String[]{
                                PermissionRequest.RESOURCE_VIDEO_CAPTURE
                        });
                    }
                });
            }

            @Override
            public void onPermissionRequestCanceled(PermissionRequest request) {
                if (pendingCameraRequest == request) {
                    pendingCameraRequest = null;
                }
            }
        });

        setContentView(webView);

        webView.loadUrl(
                "https://appassets.androidplatform.net/index.html"
        );
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            String[] permissions,
            int[] grantResults
    ) {
        super.onRequestPermissionsResult(
                requestCode,
                permissions,
                grantResults
        );

        if (requestCode == CAMERA_PERMISSION_REQUEST) {

            PermissionRequest request = pendingCameraRequest;
            pendingCameraRequest = null;

            if (request != null) {

                if (grantResults.length > 0
                        && grantResults[0] == PackageManager.PERMISSION_GRANTED) {

                    request.grant(new String[]{
                            PermissionRequest.RESOURCE_VIDEO_CAPTURE
                    });

                } else {
                    request.deny();
                }
            }
        }
    }

    @Override
    public void onBackPressed() {

        if (webView == null) {
            super.onBackPressed();
            return;
        }

        String backScript =
                "(function(){"
                + "var panel=document.getElementById('featurePanel');"
                + "if(panel && !panel.hidden && typeof closePanel==='function'){"
                + "closePanel();return 'handled';}"
                + "var detail=document.getElementById('categoryScreen');"
                + "var home=document.getElementById('homeScreen');"
                + "var artwork=document.getElementById('homeArtworkScreen');"
                + "var intro=document.getElementById('introScreen');"
                + "function shown(el){return el && getComputedStyle(el).display!=='none';}"
                + "if(shown(detail)){showScreen(home);return 'handled';}"
                + "if(shown(home)){showScreen(artwork);return 'handled';}"
                + "if(shown(artwork)){showScreen(intro);slideIndex=3;"
                + "renderSlide();return 'handled';}"
                + "if(shown(intro) && slideIndex>0){previousSlide();return 'handled';}"
                + "return 'exit';"
                + "})()";

        webView.evaluateJavascript(backScript, value -> {
            if (value == null || "\"exit\"".equals(value)) {
                finish();
            }
        });
    }
}
