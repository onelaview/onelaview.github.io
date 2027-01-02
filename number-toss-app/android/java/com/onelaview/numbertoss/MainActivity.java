package com.onelaview.numbertoss;

import android.app.Activity;
import android.media.AudioManager;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebSettings;
import android.webkit.WebView;
import java.util.Locale;

/** Shows the game page from the app's own assets and lends it the phone's Thai voice. */
public class MainActivity extends Activity {
  private WebView web;
  private TextToSpeech tts;
  private volatile boolean voiceReady;

  @Override protected void onCreate(Bundle state) {
    super.onCreate(state);
    setVolumeControlStream(AudioManager.STREAM_MUSIC);
    tts = new TextToSpeech(getApplicationContext(), new TextToSpeech.OnInitListener() {
      @Override public void onInit(int status) {
        // a phone without a Thai voice stays quiet rather than reading Thai with the wrong one
        if (status == TextToSpeech.SUCCESS && tts != null)
          voiceReady = tts.setLanguage(new Locale("th", "TH")) >= TextToSpeech.LANG_AVAILABLE;
      }
    });
    web = new WebView(this);
    web.setBackgroundColor(0xff5b48e8);
    WebSettings s = web.getSettings();
    s.setJavaScriptEnabled(true);
    s.setDomStorageEnabled(true);                  // best scores live in localStorage
    s.setMediaPlaybackRequiresUserGesture(false);
    s.setTextZoom(100);                            // a large system font would break the fitted layout
    web.addJavascriptInterface(new Bridge(), "AndroidApp");
    setContentView(web);
    web.loadUrl("file:///android_asset/index.html");
    web.requestFocus();                            // so a real keyboard types straight away
  }

  private class Bridge {
    @JavascriptInterface public void speak(String text) {
      if (voiceReady) tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "say");
    }
    @JavascriptInterface public void hush() {
      if (voiceReady) tts.stop();
    }
  }

  @Override public void onBackPressed() {
    web.evaluateJavascript("window.appBack?appBack():false", new ValueCallback<String>() {
      @Override public void onReceiveValue(String handled) {
        if (!"true".equals(handled)) finish();
      }
    });
  }
  @Override protected void onPause() { super.onPause(); web.onPause(); }
  @Override protected void onResume() { super.onResume(); web.onResume(); }
  @Override protected void onDestroy() {
    voiceReady = false;
    tts.shutdown();
    web.destroy();
    super.onDestroy();
  }
}
