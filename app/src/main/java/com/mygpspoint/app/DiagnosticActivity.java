package com.mygpspoint.app;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.text.format.DateFormat;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.List;
import java.util.Locale;

public class DiagnosticActivity extends Activity {
    private static final int REQ_LOCATION = 7301;
    private LocationManager manager;
    private TextView report;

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
        explain.setText("Skrin ini membaca lokasi terakhir yang Android sediakan kepada aplikasi ini. Ia tidak mengubah lokasi, tidak memaksa aplikasi lain menerima koordinat, dan tidak mengesahkan paparan Google Maps.");
        explain.setTextColor(0xffa9bad0);
        explain.setTextSize(13);
        explain.setPadding(0,dp(10),0,dp(12));
        root.addView(explain);

        Button refresh = new Button(this);
        refresh.setText("SEMAK SEMULA");
        refresh.setAllCaps(false);
        root.addView(refresh,new LinearLayout.LayoutParams(-1,dp(50)));

        report = new TextView(this);
        report.setTextColor(0xffe5edf8);
        report.setTextSize(14);
        report.setPadding(dp(14),dp(14),dp(14),dp(14));
        report.setBackgroundColor(0xff172943);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(report);
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1,0,1);
        rp.topMargin=dp(14);
        root.addView(scroll,rp);

        Button back = new Button(this);
        back.setText("KEMBALI");
        back.setAllCaps(false);
        root.addView(back,new LinearLayout.LayoutParams(-1,dp(48)));
        back.setOnClickListener(v -> finish());
        refresh.setOnClickListener(v -> inspect());
        setContentView(root);

        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},REQ_LOCATION);
        } else inspect();
    }

    private void inspect() {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
            checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            report.setText("Kebenaran lokasi belum diberikan. Benarkan akses lokasi kepada MY GPS POINT dan tekan SEMAK SEMULA.");
            return;
        }
        StringBuilder out = new StringBuilder();
        int mockFresh = 0, mockStale = 0, normalFresh = 0;
        out.append("MASA SEMAKAN\\n").append(DateFormat.format("dd MMM yyyy, HH:mm:ss",System.currentTimeMillis())).append("\\n\\n");
        out.append("PERANTI\\nAndroid ").append(Build.VERSION.RELEASE).append(" (API ").append(Build.VERSION.SDK_INT).append(")\\n\\n");
        List<String> providers = manager.getProviders(true);
        if (providers == null || providers.isEmpty()) {
            out.append("STATUS PROVIDER\\nTiada provider lokasi aktif dikesan. Semak tetapan Location telefon.\\n");
        } else {
            for (String provider : providers) {
                out.append("PROVIDER: ").append(provider).append("\\n");
                try {
                    Location loc = manager.getLastKnownLocation(provider);
                    if (loc == null) {
                        out.append("  Lokasi terakhir: belum tersedia\\n\\n");
                        continue;
                    }
                    out.append(String.format(Locale.US,"  Koordinat: %.6f, %.6f\\n",loc.getLatitude(),loc.getLongitude()));
                    out.append(String.format(Locale.US,"  Ketepatan: %.1f meter\\n",loc.hasAccuracy()?loc.getAccuracy():-1f));
                    long age = Math.max(0,System.currentTimeMillis()-loc.getTime());
                    long ageSeconds = age / 1000;
                    out.append("  Umur bacaan: ").append(ageSeconds).append(" saat\\n");
                    String freshness = ageSeconds <= 15 ? "TERKINI" : (ageSeconds <= 60 ? "AGAK LAMA" : "LAMA / LAPUK");
                    out.append("  Status bacaan: ").append(freshness).append("\\n");
                    out.append("  Masa lokasi: ").append(DateFormat.format("dd MMM yyyy, HH:mm:ss",loc.getTime())).append("\\n");
                    boolean mock = Build.VERSION.SDK_INT >= 31 ? loc.isMock() : loc.isFromMockProvider();
                    out.append("  Penanda mock: ").append(mock?"YA":"TIDAK / TIDAK DITANDAKAN").append("\\n");
                    if (mock && ageSeconds <= 60) mockFresh++;
                    else if (mock) mockStale++;
                    else if (ageSeconds <= 15) normalFresh++;
                    out.append("\\n");
                } catch (SecurityException e) {
                    out.append("  Tidak dibenarkan membaca provider ini.\\n\\n");
                } catch (Exception e) {
                    out.append("  Ralat bacaan: ").append(e.getClass().getSimpleName()).append("\\n\\n");
                }
            }
        }
        out.append("RUMUSAN\\n");
        out.append("Mock terkini (<=60 saat): ").append(mockFresh).append("\\n");
        out.append("Mock lama (>60 saat): ").append(mockStale).append("\\n");
        out.append("Bacaan biasa terkini (<=15 saat): ").append(normalFresh).append("\\n\\n");
        if (mockFresh > 0) out.append("KEPUTUSAN: Android menyediakan sekurang-kurangnya satu bacaan mock yang masih baru.\\n\\n");
        else if (mockStale > 0) out.append("KEPUTUSAN: Mock dikesan tetapi bacaannya sudah lama. Ia bukan bukti lokasi ujian semasa.\\n\\n");
        else out.append("KEPUTUSAN: Tiada bacaan mock terkini dikesan dalam lokasi terakhir provider.\\n\\n");
        out.append("PANDUAN\\n• Terkini: umur 15 saat atau kurang.\\n• Agak lama: 16 hingga 60 saat.\\n• Lama/lapuk: lebih 60 saat.\\n• Skrin ini membaca lokasi terakhir sahaja; ia tidak meminta kemas kini GPS secara langsung.\\n• Penanda mock bergantung pada versi Android dan provider.\\n• Keputusan ini untuk diagnostik MY GPS POINT, bukan pengesahan aplikasi lain atau Google Maps.");
        report.setText(out.toString());
    }

    @Override public void onRequestPermissionsResult(int requestCode,String[] permissions,int[] results) {
        super.onRequestPermissionsResult(requestCode,permissions,results);
        if(requestCode==REQ_LOCATION) inspect();
    }
}
