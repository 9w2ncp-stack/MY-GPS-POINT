package com.mygpspoint.app;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.graphics.Color;
import org.mapsforge.map.android.graphics.AndroidGraphicFactory;
import org.mapsforge.map.android.util.AndroidUtil;
import org.mapsforge.map.android.view.MapView;
import org.mapsforge.map.layer.cache.TileCache;
import org.mapsforge.map.layer.renderer.TileRendererLayer;
import org.mapsforge.map.datastore.MapDataStore;
import org.mapsforge.map.reader.MapFile;
import org.mapsforge.map.rendertheme.internal.MapsforgeThemes;
import org.mapsforge.core.model.LatLong;
import java.io.File;
import java.io.InputStream;
import java.io.FileOutputStream;
import java.io.FileInputStream;

public class OfflineMapActivity extends Activity {
    private static final int PICK_MAP = 4102;
    private MapView mapView;
    private TextView coordinateText;
    private Button useBtn;
    private LatLong selected = new LatLong(3.1390, 101.6869);
    private TileCache tileCache;
    private TileRendererLayer renderer;
    private boolean mapLoaded = false;
    private boolean userMovedMap = false;

    private int dp(int value) {
        return (int)(value * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        AndroidGraphicFactory.createInstance(getApplication());
        getWindow().setStatusBarColor(Color.rgb(11,20,37));
        getWindow().setNavigationBarColor(Color.rgb(11,20,37));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(14),dp(14),dp(14),dp(14));
        root.setBackgroundColor(Color.rgb(11,20,37));

        TextView title = new TextView(this);
        title.setText("PETA OFFLINE MALAYSIA");
        title.setTextColor(Color.WHITE);
        title.setTextSize(20);
        title.setTypeface(null,1);
        root.addView(title);

        TextView help = new TextView(this);
        help.setText("Import fail peta Mapsforge (.map). Gerakkan peta sehingga lokasi sasaran berada tepat di bawah crosshair di tengah skrin. Koordinat akan dikemas kini selepas peta digerakkan.");
        help.setTextColor(Color.LTGRAY);
        help.setPadding(0,dp(8),0,dp(12));
        root.addView(help);

        Button downloadBtn = new Button(this);
        downloadBtn.setText("DAPATKAN DATA PETA MALAYSIA");
        downloadBtn.setAllCaps(false);
        root.addView(downloadBtn);
        downloadBtn.setOnClickListener(v -> {
            Intent browser = new Intent(Intent.ACTION_VIEW, Uri.parse("https://download3.bbbike.org/osm/region/asia/malaysia-singapore-brunei/"));
            startActivity(browser);
        });

        Button importBtn = new Button(this);
        importBtn.setText("IMPORT FAIL PETA (.MAP)");
        importBtn.setAllCaps(false);
        root.addView(importBtn);
        importBtn.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("*/*");
            startActivityForResult(i, PICK_MAP);
        });

        FrameLayout mapFrame = new FrameLayout(this);
        mapView = new MapView(this);
        mapView.setBuiltInZoomControls(true);
        mapView.setZoomLevelMin((byte)4);
        mapView.setZoomLevelMax((byte)20);
        mapFrame.addView(mapView, new FrameLayout.LayoutParams(-1,-1));

        TextView crosshair = new TextView(this);
        crosshair.setText("＋");
        crosshair.setTextColor(0xffff4d4d);
        crosshair.setTextSize(34);
        crosshair.setTypeface(null,1);
        crosshair.setGravity(Gravity.CENTER);
        crosshair.setShadowLayer(dp(3),0,0,Color.WHITE);
        FrameLayout.LayoutParams crossParams = new FrameLayout.LayoutParams(dp(52),dp(52),Gravity.CENTER);
        mapFrame.addView(crosshair,crossParams);

        LinearLayout.LayoutParams mapParams = new LinearLayout.LayoutParams(-1,0,1);
        mapParams.topMargin=dp(10);
        root.addView(mapFrame,mapParams);

        coordinateText = new TextView(this);
        coordinateText.setTextColor(Color.WHITE);
        coordinateText.setTextSize(14);
        coordinateText.setPadding(dp(8),dp(12),dp(8),dp(12));
        coordinateText.setText("Peta belum dimuatkan. Import fail peta dahulu.");
        root.addView(coordinateText);

        TextView credit = new TextView(this);
        credit.setText("Data peta: © OpenStreetMap contributors • ODbL");
        credit.setTextColor(Color.LTGRAY);
        credit.setTextSize(10);
        root.addView(credit);

        useBtn = new Button(this);
        useBtn.setText("GUNA POINT DI TENGAH PETA");
        useBtn.setAllCaps(false);
        useBtn.setEnabled(false);
        useBtn.setAlpha(0.45f);
        root.addView(useBtn);
        useBtn.setOnClickListener(v -> {
            if (!mapLoaded) {
                Toast.makeText(this,"Import peta yang sah dahulu.",Toast.LENGTH_LONG).show();
                return;
            }
            updateCenterPoint();
            Intent result = new Intent();
            result.putExtra("point_lat",selected.latitude);
            result.putExtra("point_lon",selected.longitude);
            result.putExtra("point_name","Point Peta Offline");
            setResult(RESULT_OK,result);
            finish();
        });

        setContentView(root);
        mapView.setCenter(selected);
        mapView.setZoomLevel((byte)6);

        mapView.setOnTouchListener((v,event) -> {
            if (event.getAction()==MotionEvent.ACTION_UP && mapLoaded) {
                mapView.postDelayed(() -> {
                    if (!isFinishing()) {
                        userMovedMap=true;
                        updateCenterPoint();
                    }
                },120);
            }
            return false;
        });
        loadSavedMap();
    }

    private void updateCenterPoint() {
        if (mapView==null || mapView.getWidth()<=0 || mapView.getHeight()<=0) return;
        try {
            selected=mapView.getMapViewProjection().fromPixels(mapView.getWidth()/2,mapView.getHeight()/2);
            coordinateText.setText(String.format(java.util.Locale.US,
                "POINT DI BAWAH CROSSHAIR\nLatitude: %.7f\nLongitude: %.7f\n\nGerakkan peta untuk melaras lokasi.",selected.latitude,selected.longitude));
        } catch(Exception e) {
            coordinateText.setText("Tidak dapat membaca koordinat tengah peta. Cuba gerakkan peta sekali lagi.");
        }
    }

    private void loadSavedMap() {
        File f = new File(getFilesDir(),"malaysia-offline.map");
        if(f.exists()) openMapFile(f);
        else Toast.makeText(this,"Import fail peta Malaysia (.map) untuk mula memilih point.",Toast.LENGTH_LONG).show();
    }

    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data) {
        super.onActivityResult(requestCode,resultCode,data);
        if(requestCode==PICK_MAP && resultCode==RESULT_OK && data!=null && data.getData()!=null) {
            try {
                Uri uri=data.getData();
                File target=new File(getFilesDir(),"malaysia-offline.map");
                try (InputStream in=getContentResolver().openInputStream(uri);
                     FileOutputStream out=new FileOutputStream(target)) {
                    if(in==null) throw new java.io.IOException("Fail sumber tidak dapat dibuka.");
                    byte[] buffer=new byte[65536];
                    int n;
                    while((n=in.read(buffer))>0) out.write(buffer,0,n);
                    out.flush();
                }
                openMapFile(target);
            } catch(Exception e) {
                mapLoaded=false;
                useBtn.setEnabled(false);
                useBtn.setAlpha(0.45f);
                Toast.makeText(this,"Tidak dapat membaca fail peta: "+e.getMessage(),Toast.LENGTH_LONG).show();
            }
        }
    }

    private void openMapFile(File file) {
        try {
            if(renderer!=null) {
                mapView.getLayerManager().getLayers().remove(renderer);
                renderer=null;
            }
            if(tileCache!=null) tileCache.destroy();
            MapDataStore store=new MapFile(new FileInputStream(file));
            tileCache=AndroidUtil.createTileCache(this,"malaysia-map-cache",
                mapView.getModel().displayModel.getTileSize(),1f,
                mapView.getModel().frameBufferModel.getOverdrawFactor());
            renderer=new TileRendererLayer(tileCache,store,mapView.getModel().mapViewPosition,AndroidGraphicFactory.INSTANCE);
            renderer.setXmlRenderTheme(MapsforgeThemes.DEFAULT);
            mapView.getLayerManager().getLayers().add(renderer);
            mapView.setCenter(selected);
            mapView.setZoomLevel((byte)12);
            mapLoaded=true;
            useBtn.setEnabled(true);
            useBtn.setAlpha(1f);
            mapView.post(this::updateCenterPoint);
            Toast.makeText(this,"Peta offline berjaya dimuatkan. Crosshair tengah kini boleh digunakan.",Toast.LENGTH_LONG).show();
        } catch(Exception e) {
            mapLoaded=false;
            useBtn.setEnabled(false);
            useBtn.setAlpha(0.45f);
            Toast.makeText(this,"Fail peta tidak serasi: "+e.getMessage(),Toast.LENGTH_LONG).show();
        }
    }

    @Override protected void onDestroy() {
        if(mapView!=null) mapView.destroyAll();
        if(tileCache!=null) tileCache.destroy();
        super.onDestroy();
    }
}