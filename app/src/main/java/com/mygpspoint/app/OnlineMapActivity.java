package com.mygpspoint.app;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Looper;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polygon;

public class OnlineMapActivity extends Activity {
    private static final int REQ_LOCATION = 8101;
    private MapView map;
    private Marker pin;
    private Polygon accuracyCircle;
    private TextView coordinates;
    private EditText search;
    private LocationManager locationManager;
    private LocationListener locationListener;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private GeoPoint selected = new GeoPoint(2.9264,101.6964);
    private boolean selectedFromGps = false;
    private float selectedAccuracy = -1f;

    private int dp(int n) { return (int)(n * getResources().getDisplayMetrics().density + .5f); }
    private Button button(String label) {
        Button b = new Button(this); b.setText(label); b.setAllCaps(false); return b;
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        locationManager = (LocationManager)getSystemService(LOCATION_SERVICE);
        Configuration.getInstance().load(getApplicationContext(),getSharedPreferences("osmdroid",MODE_PRIVATE));
        Configuration.getInstance().setUserAgentValue(getPackageName());
        Configuration.getInstance().setTileFileSystemCacheMaxBytes(80L*1024L*1024L);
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
        searchRow.addView(search,new LinearLayout.LayoutParams(0,dp(50),1));
        Button find = button("CARI");
        searchRow.addView(find,new LinearLayout.LayoutParams(dp(82),dp(50)));
        root.addView(searchRow);

        Button gps = button("DAPATKAN LOKASI GPS SAYA");
        root.addView(gps,new LinearLayout.LayoutParams(-1,dp(48)));
        map = new MapView(this);
        map.setTileSource(TileSourceFactory.MAPNIK);
        map.setMultiTouchControls(true);
        map.setBuiltInZoomControls(true);
        root.addView(map,new LinearLayout.LayoutParams(-1,0,1));

        coordinates = new TextView(this);
        coordinates.setTextColor(Color.WHITE); coordinates.setTextSize(13);
        coordinates.setPadding(dp(6),dp(8),dp(6),dp(8));
        root.addView(coordinates);
        Button use = button("GUNA POINT INI");
        root.addView(use,new LinearLayout.LayoutParams(-1,dp(48)));
        TextView note = new TextView(this);
        note.setText("GPS telefon memberi anggaran ketepatan dalam meter, bukan jaminan 100%. Bulatan menunjukkan anggaran ralat. Pin boleh diseret. Peta © OpenStreetMap contributors.");
        note.setTextColor(Color.LTGRAY); note.setTextSize(10);
        root.addView(note);

        setContentView(root);
        map.getController().setZoom(13.0);
        map.getController().setCenter(selected);
        addOrMovePin(selected);
        updateCoordinates();
        find.setOnClickListener(v -> searchPlace());
        search.setOnEditorActionListener((v,action,event) -> { searchPlace(); return true; });
        gps.setOnClickListener(v -> requestGps());
        use.setOnClickListener(v -> {
            Intent result = new Intent();
            result.putExtra("point_lat",selected.getLatitude());
            result.putExtra("point_lon",selected.getLongitude());
            result.putExtra("point_name",selectedFromGps?"Lokasi GPS semasa":"Point Peta Online");
            result.putExtra("point_accuracy",selectedAccuracy);
            setResult(RESULT_OK,result);
            finish();
        });
    }

    private void requestGps() {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED &&
            checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)!=PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},REQ_LOCATION);
            return;
        }
        try {
            Location best=null;
            for(String provider:locationManager.getProviders(true)) {
                Location candidate=locationManager.getLastKnownLocation(provider);
                if(candidate!=null && (best==null || candidate.getTime()>best.getTime())) best=candidate;
            }
            if(best!=null) applyGps(best);
            Toast.makeText(this,"Sedang mendapatkan bacaan GPS yang lebih baharu…",Toast.LENGTH_LONG).show();
            if(locationListener!=null) locationManager.removeUpdates(locationListener);
            locationListener=new LocationListener(){
                @Override public void onLocationChanged(Location loc){applyGps(loc);}
                @Override public void onProviderEnabled(String provider){}
                @Override public void onProviderDisabled(String provider){}
            };
            if(locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER))
                locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER,1000L,0f,locationListener,Looper.getMainLooper());
            else if(locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER))
                locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER,2000L,0f,locationListener,Looper.getMainLooper());
            else Toast.makeText(this,"Aktifkan Location/GPS pada telefon.",Toast.LENGTH_LONG).show();
        } catch(SecurityException e) {
            Toast.makeText(this,"Kebenaran lokasi diperlukan untuk membaca GPS.",Toast.LENGTH_LONG).show();
        } catch(Exception e) {
            Toast.makeText(this,"Tidak dapat membaca GPS: "+e.getMessage(),Toast.LENGTH_LONG).show();
        }
    }

    private void applyGps(Location loc) {
        if(loc==null || isFinishing()) return;
        selected=new GeoPoint(loc.getLatitude(),loc.getLongitude());
        selectedFromGps=true;
        selectedAccuracy=loc.hasAccuracy()?loc.getAccuracy():-1f;
        map.getController().animateTo(selected);
        map.getController().setZoom(18.0);
        addOrMovePin(selected);
        drawAccuracy(selected,selectedAccuracy);
        updateCoordinates();
    }

    private void searchPlace() {
        String query=search.getText().toString().trim();
        if(query.isEmpty()){Toast.makeText(this,"Masukkan nama tempat untuk dicari.",Toast.LENGTH_SHORT).show();return;}
        if(!android.location.Geocoder.isPresent()){Toast.makeText(this,"Carian tempat tidak disokong pada telefon ini.",Toast.LENGTH_LONG).show();return;}
        Toast.makeText(this,"Sedang mencari lokasi…",Toast.LENGTH_SHORT).show();
        executor.execute(()->{
            try {
                android.location.Geocoder geocoder=new android.location.Geocoder(this,Locale.getDefault());
                List<android.location.Address> found=geocoder.getFromLocationName(query,1);
                runOnUiThread(()->{
                    if(isFinishing())return;
                    if(found==null||found.isEmpty()){Toast.makeText(this,"Lokasi tidak ditemui. Cuba alamat lebih tepat.",Toast.LENGTH_LONG).show();return;}
                    android.location.Address a=found.get(0);
                    selected=new GeoPoint(a.getLatitude(),a.getLongitude());
                    selectedFromGps=false; selectedAccuracy=-1f;
                    clearAccuracy();
                    map.getController().animateTo(selected); map.getController().setZoom(17.0);
                    addOrMovePin(selected); updateCoordinates();
                });
            } catch(Exception e){runOnUiThread(()->Toast.makeText(this,"Carian gagal. Semak internet.",Toast.LENGTH_LONG).show());}
        });
    }

    private void addOrMovePin(GeoPoint point) {
        if(pin!=null)map.getOverlays().remove(pin);
        pin=new Marker(map); pin.setPosition(point); pin.setTitle("Point pilihan");
        pin.setDraggable(true); pin.setAnchor(Marker.ANCHOR_CENTER,Marker.ANCHOR_BOTTOM);
        pin.setOnMarkerDragListener(new Marker.OnMarkerDragListener(){
            @Override public void onMarkerDrag(Marker marker){}
            @Override public void onMarkerDragEnd(Marker marker){
                selected=marker.getPosition(); selectedFromGps=false; selectedAccuracy=-1f;
                clearAccuracy(); updateCoordinates();
            }
            @Override public void onMarkerDragStart(Marker marker){}
        });
        map.getOverlays().add(pin); map.invalidate();
    }

    private void drawAccuracy(GeoPoint center,float radius) {
        clearAccuracy();
        if(radius<=0 || radius>10000)return;
        accuracyCircle=new Polygon();
        accuracyCircle.setPoints(Polygon.pointsAsCircle(center,radius));
        accuracyCircle.setFillColor(0x2233B5E5);
        accuracyCircle.setStrokeColor(0xff33b5e5);
        accuracyCircle.setStrokeWidth(dp(2));
        map.getOverlays().add(0,accuracyCircle);
        map.invalidate();
    }
    private void clearAccuracy(){if(accuracyCircle!=null){map.getOverlays().remove(accuracyCircle);accuracyCircle=null;map.invalidate();}}

    private void updateCoordinates() {
        String accuracy=selectedAccuracy>=0?String.format(Locale.US,"\nKETEPATAN GPS ± %.1f meter",selectedAccuracy):"\nKetepatan GPS: tiada (point carian/manual)";
        coordinates.setText(String.format(Locale.US,"LATITUDE  %.6f     LONGITUDE  %.6f%s",selected.getLatitude(),selected.getLongitude(),accuracy));
    }
    @Override public void onRequestPermissionsResult(int requestCode,String[] permissions,int[] results){
        super.onRequestPermissionsResult(requestCode,permissions,results);
        if(requestCode==REQ_LOCATION && results.length>0 && results[0]==PackageManager.PERMISSION_GRANTED)requestGps();
        else if(requestCode==REQ_LOCATION)Toast.makeText(this,"Kebenaran lokasi tidak diberikan.",Toast.LENGTH_LONG).show();
    }
    @Override protected void onResume(){super.onResume();if(map!=null)map.onResume();}
    @Override protected void onPause(){if(locationListener!=null){locationManager.removeUpdates(locationListener);locationListener=null;}if(map!=null)map.onPause();super.onPause();}
    @Override protected void onDestroy(){executor.shutdownNow();if(locationListener!=null)locationManager.removeUpdates(locationListener);if(map!=null)map.onDetach();super.onDestroy();}
}
