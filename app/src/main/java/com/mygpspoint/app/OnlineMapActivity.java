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
import android.os.Handler;
import android.os.SystemClock;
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
import org.osmdroid.events.MapEventsReceiver;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.MapEventsOverlay;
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
    private static final String MAP_STATE = "map_picker_state";
    private double savedZoom = 13.0;
    private GeoPoint savedMapCenter;
    private boolean selectedFromGps = false;
    private float selectedAccuracy = -1f;
    private Button usePointButton;
    private TextView gpsStatus;
    private int stableFixCount = 0;
    private Location previousGoodFix;
    private boolean gpsLocked = false;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable gpsTimeout = () -> {
        stopGpsUpdates();
        if (gpsStatus != null && !gpsLocked) gpsStatus.setText("GPS BELUM STABIL. Cuba kawasan terbuka dan tekan GPS semula.");
    };

    private int dp(int n) { return (int)(n * getResources().getDisplayMetrics().density + .5f); }
    private Button button(String label) {
        Button b = new Button(this); b.setText(label); b.setAllCaps(false); return b;
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        locationManager = (LocationManager)getSystemService(LOCATION_SERVICE);
        restoreMapSelection();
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
        gpsStatus = new TextView(this); gpsStatus.setTextColor(0xffffd080); gpsStatus.setTextSize(12);
        gpsStatus.setText("GPS belum dikunci. Point carian tidak dianggap sebagai lokasi semasa.");
        root.addView(gpsStatus);
        map = new MapView(this);
        map.setTileSource(TileSourceFactory.MAPNIK);
        map.setMultiTouchControls(true);
        map.setBuiltInZoomControls(true);
        root.addView(map,new LinearLayout.LayoutParams(-1,0,1));

        coordinates = new TextView(this);
        coordinates.setTextColor(Color.WHITE); coordinates.setTextSize(13);
        coordinates.setPadding(dp(6),dp(8),dp(6),dp(8));
        root.addView(coordinates);
        usePointButton = button("GUNA POINT INI");
        usePointButton.setEnabled(false); usePointButton.setAlpha(0.45f);
        root.addView(usePointButton,new LinearLayout.LayoutParams(-1,dp(48)));
        TextView note = new TextView(this);
        note.setText("Sentuh mana-mana titik pada peta untuk meletakkan pin, atau seret pin untuk pelarasan halus. GPS telefon memberi anggaran ketepatan, bukan jaminan 100%. © OpenStreetMap contributors.");
        note.setTextColor(Color.LTGRAY); note.setTextSize(10);
        root.addView(note);

        setContentView(root);
        map.getController().setZoom(savedZoom);
        map.getController().setCenter(savedMapCenter!=null?savedMapCenter:selected);
        map.getOverlays().add(new MapEventsOverlay(new MapEventsReceiver() {
            @Override public boolean singleTapConfirmedHelper(GeoPoint point) {
                selectMapPoint(point);
                return true;
            }
            @Override public boolean longPressHelper(GeoPoint point) { return false; }
        }));
        addOrMovePin(selected);
        updateCoordinates();
        find.setOnClickListener(v -> searchPlace());
        search.setOnEditorActionListener((v,action,event) -> { searchPlace(); return true; });
        gps.setOnClickListener(v -> requestGps());
        usePointButton.setOnClickListener(v -> {
            Intent result = new Intent();
            result.putExtra("point_lat",selected.getLatitude());
            result.putExtra("point_lon",selected.getLongitude());
            result.putExtra("point_name",selectedFromGps?"Lokasi GPS semasa":"Point Peta Online");
            result.putExtra("point_accuracy",selectedAccuracy);
            saveMapSelection();
            setResult(RESULT_OK,result);
            finish();
        });
    }

    private void requestGps() {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},REQ_LOCATION);
            return;
        }
        if (!locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            gpsStatus.setText("GPS telefon tidak aktif. Hidupkan Location dan GPS berketepatan tinggi.");
            Toast.makeText(this,"Aktifkan GPS telefon dahulu.",Toast.LENGTH_LONG).show();
            return;
        }
        stopGpsUpdates();
        stableFixCount=0; previousGoodFix=null; gpsLocked=false;
        selectedFromGps=false; selectedAccuracy=-1f; clearAccuracy();
        usePointButton.setEnabled(false); usePointButton.setAlpha(0.45f);
        gpsStatus.setText("Mencari satelit GPS sebenar… Tunggu sehingga bacaan stabil.");
        Toast.makeText(this,"Sedang mengunci GPS. Elakkan bergerak dan tunggu bacaan stabil.",Toast.LENGTH_LONG).show();
        try {
            locationListener=new LocationListener(){
                @Override public void onLocationChanged(Location loc){ processGpsFix(loc); }
                @Override public void onProviderEnabled(String provider){}
                @Override public void onProviderDisabled(String provider){
                    gpsStatus.setText("GPS dimatikan. Hidupkan semula Location.");
                }
            };
            locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER,1000L,0f,locationListener,Looper.getMainLooper());
            handler.postDelayed(gpsTimeout,60000L);
        } catch(SecurityException e) {
            gpsStatus.setText("Kebenaran lokasi tepat diperlukan.");
            Toast.makeText(this,"Benarkan akses lokasi tepat untuk MY GPS POINT.",Toast.LENGTH_LONG).show();
        } catch(Exception e) {
            gpsStatus.setText("Gagal memulakan GPS: "+e.getMessage());
        }
    }

    private void processGpsFix(Location loc) {
        if(loc==null || isFinishing() || gpsLocked) return;
        long age=System.currentTimeMillis()-loc.getTime();
        if(age<0 || age>10000L || !loc.hasAccuracy() || loc.getAccuracy()>30f) {
            gpsStatus.setText("Bacaan GPS belum cukup tepat. Ketepatan semasa: "+
                (loc.hasAccuracy()?String.format(Locale.US,"± %.1f m",loc.getAccuracy()):"belum diketahui")+
                ". Menunggu bacaan lebih baik…");
            return;
        }
        if(previousGoodFix!=null) {
            float distance=previousGoodFix.distanceTo(loc);
            if(distance<=20f) stableFixCount++;
            else stableFixCount=1;
        } else stableFixCount=1;
        previousGoodFix=new Location(loc);
        selected=new GeoPoint(loc.getLatitude(),loc.getLongitude());
        selectedAccuracy=loc.getAccuracy();
        saveMapSelection();
        selectedFromGps=false;
        map.getController().animateTo(selected);
        map.getController().setZoom(19.0);
        addOrMovePin(selected);
        drawAccuracy(selected,selectedAccuracy);
        updateCoordinates();
        gpsStatus.setText("Bacaan GPS baik ± "+String.format(Locale.US,"%.1f",selectedAccuracy)+
            " m • kestabilan "+stableFixCount+"/3");
        if(stableFixCount>=3) {
            gpsLocked=true; selectedFromGps=true;
            usePointButton.setEnabled(true); usePointButton.setAlpha(1f);
            gpsStatus.setText("GPS DIKUNCI ✓ • Ketepatan ± "+String.format(Locale.US,"%.1f",selectedAccuracy)+" meter");
            stopGpsUpdates();
        }
    }

    private void stopGpsUpdates() {
        handler.removeCallbacks(gpsTimeout);
        if(locationListener!=null) {
            try { locationManager.removeUpdates(locationListener); } catch(Exception ignored) {}
            locationListener=null;
        }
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
                    saveMapSelection();
                    selectedFromGps=false; selectedAccuracy=-1f; gpsLocked=false;
                    usePointButton.setEnabled(true); usePointButton.setAlpha(1f);
                    gpsStatus.setText("Point carian dipilih — bukan bacaan GPS semasa.");
                    clearAccuracy();
                    map.getController().animateTo(selected); map.getController().setZoom(17.0);
                    addOrMovePin(selected); updateCoordinates();
                });
            } catch(Exception e){runOnUiThread(()->Toast.makeText(this,"Carian gagal. Semak internet.",Toast.LENGTH_LONG).show());}
        });
    }

    private void selectMapPoint(GeoPoint point) {
        selected=point;
        saveMapSelection();
        selectedFromGps=false;
        selectedAccuracy=-1f;
        gpsLocked=false;
        clearAccuracy();
        addOrMovePin(selected);
        updateCoordinates();
        usePointButton.setEnabled(true);
        usePointButton.setAlpha(1f);
        gpsStatus.setText("Lokasi dipilih dengan sentuhan pada peta. Semak pin sebelum guna.");
    }

    private void addOrMovePin(GeoPoint point) {
        if(pin!=null)map.getOverlays().remove(pin);
        pin=new Marker(map); pin.setPosition(point); pin.setTitle("Point pilihan");
        pin.setDraggable(true); pin.setAnchor(Marker.ANCHOR_CENTER,Marker.ANCHOR_BOTTOM);
        pin.setOnMarkerDragListener(new Marker.OnMarkerDragListener(){
            @Override public void onMarkerDrag(Marker marker){}
            @Override public void onMarkerDragEnd(Marker marker){
                selected=marker.getPosition(); saveMapSelection(); selectedFromGps=false; selectedAccuracy=-1f; gpsLocked=false;
                usePointButton.setEnabled(true); usePointButton.setAlpha(1f);
                gpsStatus.setText("Pin dilaras secara manual — bukan bacaan GPS.");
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

    private void restoreMapSelection() {
        android.content.SharedPreferences state=getSharedPreferences(MAP_STATE,MODE_PRIVATE);
        android.content.SharedPreferences points=getSharedPreferences("gps_points",MODE_PRIVATE);
        try {
            String lat=state.getString("draft_lat",null), lon=state.getString("draft_lon",null);
            if(lat==null||lon==null){lat=points.getString("selected_lat",null);lon=points.getString("selected_lon",null);}
            if(lat!=null&&lon!=null){double la=Double.parseDouble(lat),lo=Double.parseDouble(lon);
                if(la>=-90&&la<=90&&lo>=-180&&lo<=180&&!(la==0&&lo==0)) selected=new GeoPoint(la,lo);
            }
            savedZoom=Math.max(3.0,Math.min(21.0,(double)state.getFloat("zoom",13.0f)));
            double centerLat=state.getFloat("center_lat",Float.NaN), centerLon=state.getFloat("center_lon",Float.NaN);
            if(!Double.isNaN(centerLat)&&!Double.isNaN(centerLon)&&centerLat>=-90&&centerLat<=90&&centerLon>=-180&&centerLon<=180) savedMapCenter=new GeoPoint(centerLat,centerLon);
        } catch(Exception ignored) { savedZoom=13.0; }
    }

    private void saveMapSelection() {
        if(selected==null)return;
        getSharedPreferences(MAP_STATE,MODE_PRIVATE).edit()
            .putString("draft_lat",Double.toString(selected.getLatitude()))
            .putString("draft_lon",Double.toString(selected.getLongitude())).apply();
    }

    private void saveMapViewport() {
        if(map==null)return;
        try {
            org.osmdroid.api.IGeoPoint center=map.getMapCenter();
            getSharedPreferences(MAP_STATE,MODE_PRIVATE).edit()
                .putFloat("center_lat",(float)center.getLatitude())
                .putFloat("center_lon",(float)center.getLongitude())
                .putFloat("zoom",(float)map.getZoomLevelDouble()).apply();
        } catch(Exception ignored) { }
    }

    private void updateCoordinates() {
        String accuracy=selectedAccuracy>=0?String.format(Locale.US,"\nKETEPATAN GPS ± %.1f meter",selectedAccuracy):"\nKetepatan GPS: tiada (point carian/manual)";
        coordinates.setText(String.format(Locale.US,"LATITUDE  %.6f     LONGITUDE  %.6f%s",selected.getLatitude(),selected.getLongitude(),accuracy));
    }
    @Override public void onRequestPermissionsResult(int requestCode,String[] permissions,int[] results){
        super.onRequestPermissionsResult(requestCode,permissions,results);
        if(requestCode==REQ_LOCATION && results.length>0 && checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED)requestGps();
        else if(requestCode==REQ_LOCATION)Toast.makeText(this,"Kebenaran lokasi tidak diberikan.",Toast.LENGTH_LONG).show();
    }
    @Override protected void onResume(){super.onResume();if(map!=null)map.onResume();}
    @Override protected void onPause(){saveMapSelection();saveMapViewport();stopGpsUpdates();if(map!=null)map.onPause();super.onPause();}
    @Override protected void onDestroy(){stopGpsUpdates();executor.shutdownNow();if(map!=null)map.onDetach();super.onDestroy();}
}
