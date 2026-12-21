package com.mygpspoint.app;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.location.Address;
import android.location.Geocoder;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

public class OnlineMapActivity extends Activity {
    private MapView map;
    private Marker pin;
    private TextView coordinates;
    private EditText search;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private GeoPoint selected = new GeoPoint(2.9264,101.6964);

    private int dp(int n) { return (int)(n * getResources().getDisplayMetrics().density + .5f); }
    private Button button(String label) {
        Button b = new Button(this); b.setText(label); b.setAllCaps(false); return b;
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        Configuration.getInstance().load(getApplicationContext(),
            getSharedPreferences("osmdroid", MODE_PRIVATE));
        Configuration.getInstance().setUserAgentValue(getPackageName());
        Configuration.getInstance().setTileFileSystemCacheMaxBytes(80L * 1024L * 1024L);
        getWindow().setStatusBarColor(Color.rgb(11,20,37));
        getWindow().setNavigationBarColor(Color.rgb(11,20,37));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(10),dp(10),dp(10),dp(10));
        root.setBackgroundColor(Color.rgb(11,20,37));

        TextView title = new TextView(this);
        title.setText("PETA ONLINE • OPENSTREETMAP");
        title.setTextColor(Color.WHITE); title.setTextSize(18); title.setTypeface(null,1);
        root.addView(title);

        LinearLayout searchRow = new LinearLayout(this);
        searchRow.setOrientation(LinearLayout.HORIZONTAL);
        search = new EditText(this);
        search.setSingleLine(true); search.setTextColor(Color.WHITE);
        search.setHintTextColor(Color.LTGRAY); search.setHint("Cari nama tempat / alamat");
        search.setTextSize(14);
        searchRow.addView(search,new LinearLayout.LayoutParams(0,dp(52),1));
        Button find = button("CARI");
        searchRow.addView(find,new LinearLayout.LayoutParams(dp(90),dp(52)));
        root.addView(searchRow);

        map = new MapView(this);
        map.setTileSource(TileSourceFactory.MAPNIK);
        map.setMultiTouchControls(true);
        map.setBuiltInZoomControls(true);
        root.addView(map,new LinearLayout.LayoutParams(-1,0,1));

        coordinates = new TextView(this);
        coordinates.setTextColor(Color.WHITE); coordinates.setTextSize(14);
        coordinates.setPadding(dp(6),dp(8),dp(6),dp(8));
        root.addView(coordinates);

        Button use = button("GUNA POINT INI");
        root.addView(use,new LinearLayout.LayoutParams(-1,dp(50)));
        TextView note = new TextView(this);
        note.setText("Peta memerlukan internet. Pin boleh diseret untuk ubah lokasi. Data peta © OpenStreetMap contributors.");
        note.setTextColor(Color.LTGRAY); note.setTextSize(11);
        root.addView(note);

        setContentView(root);
        map.getController().setZoom(13.0);
        map.getController().setCenter(selected);
        addOrMovePin(selected);
        updateCoordinates();

        find.setOnClickListener(v -> searchPlace());
        search.setOnEditorActionListener((v,action,event) -> { searchPlace(); return true; });
        use.setOnClickListener(v -> {
            Intent result = new Intent();
            result.putExtra("point_lat",selected.getLatitude());
            result.putExtra("point_lon",selected.getLongitude());
            result.putExtra("point_name","Point Peta Online");
            setResult(RESULT_OK,result);
            finish();
        });
    }

    private void searchPlace() {
        String query = search.getText().toString().trim();
        if (query.isEmpty()) { Toast.makeText(this,"Masukkan nama tempat untuk dicari.",Toast.LENGTH_SHORT).show(); return; }
        if (!Geocoder.isPresent()) { Toast.makeText(this,"Carian tempat tidak disokong pada telefon ini.",Toast.LENGTH_LONG).show(); return; }
        Toast.makeText(this,"Sedang mencari lokasi…",Toast.LENGTH_SHORT).show();
        executor.execute(() -> {
            try {
                Geocoder geocoder = new Geocoder(this, Locale.getDefault());
                List<Address> found = geocoder.getFromLocationName(query,1);
                runOnUiThread(() -> {
                    if (isFinishing()) return;
                    if (found == null || found.isEmpty()) {
                        Toast.makeText(this,"Lokasi tidak ditemui. Cuba nama atau alamat lebih tepat.",Toast.LENGTH_LONG).show();
                        return;
                    }
                    Address a = found.get(0);
                    selected = new GeoPoint(a.getLatitude(),a.getLongitude());
                    map.getController().animateTo(selected);
                    map.getController().setZoom(17.0);
                    addOrMovePin(selected); updateCoordinates();
                });
            } catch (IOException e) {
                runOnUiThread(() -> Toast.makeText(this,"Carian gagal. Semak sambungan internet.",Toast.LENGTH_LONG).show());
            }
        });
    }

    private void addOrMovePin(GeoPoint point) {
        if (pin != null) map.getOverlays().remove(pin);
        pin = new Marker(map);
        pin.setPosition(point);
        pin.setTitle("Point pilihan");
        pin.setDraggable(true);
        pin.setAnchor(Marker.ANCHOR_CENTER,Marker.ANCHOR_BOTTOM);
        pin.setOnMarkerDragListener(new Marker.OnMarkerDragListener() {
            @Override public void onMarkerDrag(Marker marker) {}
            @Override public void onMarkerDragEnd(Marker marker) {
                selected = marker.getPosition(); updateCoordinates();
            }
            @Override public void onMarkerDragStart(Marker marker) {}
        });
        map.getOverlays().add(pin);
        map.invalidate();
    }

    private void updateCoordinates() {
        coordinates.setText(String.format(Locale.US,"LATITUDE  %.6f     LONGITUDE  %.6f",
            selected.getLatitude(),selected.getLongitude()));
    }

    @Override protected void onResume() { super.onResume(); if(map!=null) map.onResume(); }
    @Override protected void onPause() { if(map!=null) map.onPause(); super.onPause(); }
    @Override protected void onDestroy() {
        executor.shutdownNow();
        if(map!=null) map.onDetach();
        super.onDestroy();
    }
}