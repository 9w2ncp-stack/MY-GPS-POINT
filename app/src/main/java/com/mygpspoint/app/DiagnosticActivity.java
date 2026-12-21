package com.mygpspoint.app;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.content.Intent;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.format.DateFormat;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class DiagnosticActivity extends Activity {
    private static final int REQ_LOCATION = 7301;
    private static final long WATCH_DURATION_MS = 30000L;
    private LocationManager manager;
    private TextView report, watchStatus;
    private Button watchButton, stopButton;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Map<String, Location> latest = new LinkedHashMap<>();
    private final Map<String, Integer> counts = new LinkedHashMap<>();
    private final Map<String, LocationListener> listeners = new LinkedHashMap<>();
    private boolean watching = false;

    private int dp(int n) { return (int)(n * getResources().getDisplayMetrics().density + .5f); }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        manager = (LocationManager)getSystemService(LOCATION_SERVICE);
        getWindow().setStatusBarColor(0xff0b1425);
        getWindow().setNavigationBarColor(0xff0b1425);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18),dp(18),dp(18),dp(18));
        root.setBackgroundColor(0xff0b1425);

        TextView title = new TextView(this);
        title.setText("DIAGNOSTIK LOKASI ANDROID");
        title.setTextColor(0xfff4f8ff);
        title.setTextSize(20);
        title.setTypeface(null,1);
        root.addView(title);

        TextView explain = new TextView(this);
        explain.setText("Diagnostik baca-sahaja untuk menguji aplikasi sendiri. Semakan ringkas membaca lokasi terakhir; UJIAN LANGSUNG memerhati kemas kini provider selama 30 saat. Ia tidak menghantar atau memaksa lokasi kepada aplikasi lain.");
        explain.setTextColor(0xffa9bad0);
        explain.setTextSize(13);
        explain.setPadding(0,dp(10),0,dp(12));
        root.addView(explain);

        Button refresh = new Button(this);
        refresh.setText("SEMAK LOKASI TERAKHIR");
        refresh.setAllCaps(false);
        root.addView(refresh,new LinearLayout.LayoutParams(-1,dp(48)));

        watchButton = new Button(this);
        watchButton.setText("MULA UJIAN LANGSUNG 30 SAAT");
        watchButton.setAllCaps(false);
        LinearLayout.LayoutParams wp = new LinearLayout.LayoutParams(-1,dp(48));
        wp.topMargin=dp(8);
        root.addView(watchButton,wp);

        stopButton = new Button(this);
        stopButton.setText("HENTIKAN UJIAN");
        stopButton.setAllCaps(false);
        stopButton.setEnabled(false);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1,dp(44));
        sp.topMargin=dp(6);
        root.addView(stopButton,sp);

        Button shareButton = new Button(this);
        shareButton.setText("KONGSI LAPORAN DIAGNOSTIK");
        shareButton.setAllCaps(false);
        LinearLayout.LayoutParams sh = new LinearLayout.LayoutParams(-1,dp(44));
        sh.topMargin=dp(6);
        root.addView(shareButton,sh);
        shareButton.setOnClickListener(v -> {
            String text = report == null ? "" : report.getText().toString();
            if (text.trim().isEmpty()) {
                watchStatus.setText("Tiada laporan untuk dikongsi. Jalankan semakan dahulu.");
                return;
            }
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("text/plain");
            send.putExtra(Intent.EXTRA_SUBJECT,"Laporan Diagnostik MY GPS POINT");
            send.putExtra(Intent.EXTRA_TEXT,text);
            startActivity(Intent.createChooser(send,"Kongsi laporan diagnostik"));
        });

        watchStatus = new TextView(this);
        watchStatus.setText("Ujian langsung belum dimulakan.");
        watchStatus.setTextColor(0xffa9bad0);
        watchStatus.setTextSize(12);
        watchStatus.setPadding(0,dp(8),0,dp(8));
        root.addView(watchStatus);

        report = new TextView(this);
        report.setTextColor(0xffe5edf8);
        report.setTextSize(13);
        report.setPadding(dp(14),dp(14),dp(14),dp(14));
        report.setBackgroundColor(0xff172943);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(report);
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1,0,1);
        rp.topMargin=dp(8);
        root.addView(scroll,rp);

        Button back = new Button(this);
        back.setText("KEMBALI");
        back.setAllCaps(false);
        root.addView(back,new LinearLayout.LayoutParams(-1,dp(46)));
        back.setOnClickListener(v -> finish());
        refresh.setOnClickListener(v -> inspectLastKnown());
        watchButton.setOnClickListener(v -> startLiveWatch());
        stopButton.setOnClickListener(v -> stopLiveWatch("Ujian dihentikan oleh pengguna."));
        setContentView(root);

        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
            checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},REQ_LOCATION);
        } else inspectLastKnown();
    }

    private boolean hasLocationPermission() {
        return checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
               checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    private boolean isMock(Location loc) {
        return Build.VERSION.SDK_INT >= 31 ? loc.isMock() : loc.isFromMockProvider();
    }

    private String locationText(String provider, Location loc, int count) {
        long ageSeconds = Math.max(0,System.currentTimeMillis()-loc.getTime())/1000;
        String freshness = ageSeconds <= 15 ? "TERKINI" : (ageSeconds <= 60 ? "AGAK LAMA" : "LAMA / LAPUK");
        return "PROVIDER: " + provider + "\n" +
            String.format(Locale.US,"Koordinat: %.6f, %.6f\n",loc.getLatitude(),loc.getLongitude()) +
            String.format(Locale.US,"Ketepatan: %.1f meter\n",loc.hasAccuracy()?loc.getAccuracy():-1f) +
            "Umur bacaan: " + ageSeconds + " saat (" + freshness + ")\n" +
            "Penanda mock: " + (isMock(loc)?"YA":"TIDAK / TIDAK DITANDAKAN") + "\n" +
            "Masa bacaan: " + DateFormat.format("dd MMM yyyy, HH:mm:ss",loc.getTime()) + "\n" +
            (count >= 0 ? "Kemas kini diterima semasa ujian: " + count + "\n" : "");
    }

    private void inspectLastKnown() {
        if (!hasLocationPermission()) {
            report.setText("Kebenaran lokasi belum diberikan. Benarkan akses lokasi dan cuba semula.");
            return;
        }
        StringBuilder out = new StringBuilder();
        out.append("SEMAKAN LOKASI TERAKHIR\n")
           .append(DateFormat.format("dd MMM yyyy, HH:mm:ss",System.currentTimeMillis()))
           .append("\nAndroid ").append(Build.VERSION.RELEASE).append(" (API ").append(Build.VERSION.SDK_INT).append(")\n\n");
        List<String> providers = manager.getProviders(true);
        if (providers == null || providers.isEmpty()) out.append("Tiada provider lokasi aktif. Semak tetapan Location telefon.\n");
        else for (String provider : providers) {
            out.append("────────────────────\n");
            try {
                Location loc = manager.getLastKnownLocation(provider);
                if (loc == null) out.append("PROVIDER: ").append(provider).append("\nLokasi terakhir: belum tersedia\n");
                else out.append(locationText(provider,loc,-1));
            } catch (SecurityException e) {
                out.append("PROVIDER: ").append(provider).append("\nAkses tidak dibenarkan.\n");
            } catch (Exception e) {
                out.append("PROVIDER: ").append(provider).append("\nRalat: ").append(e.getClass().getSimpleName()).append("\n");
            }
        }
        out.append("\nNOTA: Lokasi terakhir bukan semestinya lokasi semasa. Provider yang tiada kemas kini tidak boleh dianggap gagal atau berjaya berdasarkan skrin ini sahaja.");
        report.setText(out.toString());
    }

    private void startLiveWatch() {
        if (watching) return;
        if (!hasLocationPermission()) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},REQ_LOCATION);
            return;
        }
        latest.clear();
        counts.clear();
        listeners.clear();
        List<String> providers = manager.getProviders(true);
        if (providers == null || providers.isEmpty()) {
            watchStatus.setText("Tiada provider lokasi aktif untuk diperhatikan.");
            return;
        }
        watching = true;
        watchButton.setEnabled(false);
        stopButton.setEnabled(true);
        watchStatus.setText("Memerhati kemas kini provider selama maksimum 30 saat...");
        for (String provider : providers) {
            LocationListener listener = new LocationListener() {
                @Override public void onLocationChanged(Location location) {
                    latest.put(provider,new Location(location));
                    Integer n = counts.get(provider);
                    counts.put(provider,n == null ? 1 : n+1);
                    renderLiveReport();
                }
                @Override public void onProviderEnabled(String p) { renderLiveReport(); }
                @Override public void onProviderDisabled(String p) { renderLiveReport(); }
            };
            try {
                manager.requestLocationUpdates(provider,1000L,0f,listener,Looper.getMainLooper());
                listeners.put(provider,listener);
            } catch (SecurityException e) {
                counts.put(provider,0);
            } catch (IllegalArgumentException e) {
                counts.put(provider,0);
            }
        }
        renderLiveReport();
        handler.postDelayed(() -> stopLiveWatch("Tempoh ujian 30 saat selesai."),WATCH_DURATION_MS);
    }

    private void renderLiveReport() {
        StringBuilder out = new StringBuilder();
        out.append("UJIAN LANGSUNG — PEMERHATIAN SAHAJA\n")
           .append(DateFormat.format("dd MMM yyyy, HH:mm:ss",System.currentTimeMillis()))
           .append("\n\n");
        if (latest.isEmpty()) out.append("Belum menerima kemas kini lokasi semasa ujian. Tunggu sehingga ujian tamat.\n\n");
        for (String provider : counts.keySet()) {
            out.append("────────────────────\n");
            Location loc = latest.get(provider);
            if (loc == null) out.append("PROVIDER: ").append(provider).append("\nBelum menerima kemas kini.\n");
            else out.append(locationText(provider,loc,counts.get(provider)));
        }
        out.append("\nPENTING\n• Ini hanya memerhati kemas kini yang Android berikan kepada MY GPS POINT.\n")
           .append("• Provider GPS, Network dan Fused mungkin memberi hasil berbeza atau tidak tersedia.\n")
           .append("• Tiada kemas kini bukan bukti bahawa mock telah ditolak.\n")
           .append("• Penanda mock YA menunjukkan bacaan ditandakan sebagai simulasi oleh Android.\n")
           .append("• Ujian ini tidak mengubah lokasi atau memintas semakan aplikasi lain.");
        report.setText(out.toString());
    }

    private void stopLiveWatch(String reason) {
        if (!watching) return;
        watching = false;
        handler.removeCallbacksAndMessages(null);
        for (Map.Entry<String,LocationListener> entry : listeners.entrySet()) {
            try { manager.removeUpdates(entry.getValue()); } catch (Exception ignored) {}
        }
        listeners.clear();
        watchButton.setEnabled(true);
        stopButton.setEnabled(false);
        watchStatus.setText(reason);
        renderLiveReport();
    }

    @Override public void onRequestPermissionsResult(int requestCode,String[] permissions,int[] results) {
        super.onRequestPermissionsResult(requestCode,permissions,results);
        if(requestCode==REQ_LOCATION) {
            if(hasLocationPermission()) inspectLastKnown();
            else report.setText("Kebenaran lokasi tidak diberikan. Diagnostik tidak dapat membaca provider lokasi.");
        }
    }

    @Override protected void onPause() {
        if (watching) stopLiveWatch("Ujian dihentikan apabila skrin ditinggalkan.");
        super.onPause();
    }

    @Override protected void onDestroy() {
        if (watching) stopLiveWatch("Ujian ditutup.");
        super.onDestroy();
    }
}
