package com.mygpspoint.app;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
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
import java.io.FileOutputStream;\nimport java.io.FileInputStream;

public class OfflineMapActivity extends Activity {
    private static final int PICK_MAP = 4102;
    private MapView mapView;
    private TextView coordinateText;
    private LatLong selected = new LatLong(3.1390, 101.6869);
    private TileCache tileCache;
    private TileRendererLayer renderer;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        AndroidGraphicFactory.createInstance(getApplication());
        getWindow().setStatusBarColor(Color.rgb(11,20,37));
        getWindow().setNavigationBarColor(Color.rgb(11,20,37));
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(18,18,18,18);
        root.setBackgroundColor(Color.rgb(11,20,37));

        TextView title = new TextView(this);
        title.setText("PETA OFFLINE MALAYSIA");
        title.setTextColor(Color.WHITE);
        title.setTextSize(20);
        title.setTypeface(null,1);
        root.addView(title);

        TextView help = new TextView(this);
        help.setText("1. Muat turun format Mapsforge .map untuk Malaysia, Singapura dan Brunei. 2. Import fail di sini. 3. Selepas berjaya dimuatkan, pilih point terus pada peta tanpa internet. Data peta boleh bersaiz besar.");
        help.setTextColor(Color.LTGRAY);
        help.setPadding(0,8,0,12);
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

        mapView = new MapView(this);
        mapView.setBuiltInZoomControls(true);
        mapView.setZoomLevelMin((byte) 4);
        mapView.setZoomLevelMax((byte) 20);
        LinearLayout.LayoutParams mapParams = new LinearLayout.LayoutParams(-1,0,1);
        mapParams.topMargin=10;
        root.addView(mapView,mapParams);

        coordinateText = new TextView(this);
        coordinateText.setTextColor(Color.WHITE);
        coordinateText.setTextSize(14);
        coordinateText.setPadding(8,12,8,12);
        coordinateText.setText("Point pilihan: 3.139000, 101.686900\nSentuh peta untuk memilih point.");
        root.addView(coordinateText);\n        TextView credit = new TextView(this);\n        credit.setText("Data peta: © OpenStreetMap contributors • ODbL");\n        credit.setTextColor(Color.LTGRAY);\n        credit.setTextSize(10);\n        root.addView(credit);

        Button useBtn = new Button(this);
        useBtn.setText("GUNA POINT INI");
        useBtn.setAllCaps(false);
        root.addView(useBtn);
        useBtn.setOnClickListener(v -> {
            Intent result = new Intent();
            result.putExtra("point_lat", selected.latitude);
            result.putExtra("point_lon", selected.longitude);
            result.putExtra("point_name", "Point Peta Offline");
            setResult(RESULT_OK,result);
            finish();
        });
        setContentView(root);
        mapView.getModel().mapViewPosition.setCenter(selected);
        mapView.getModel().mapViewPosition.setZoomLevel((byte) 6);
        mapView.setOnTouchListener((v,event) -> {
            if(event.getAction()==MotionEvent.ACTION_UP && mapView.getWidth()>0) {
                try {
                    selected = mapView.getMapViewProjection().fromPixels((int)event.getX(),(int)event.getY());
                    coordinateText.setText(String.format(java.util.Locale.US,
                        "Point pilihan: %.6f, %.6f\nSentuh lokasi lain atau tekan GUNA POINT INI.",selected.latitude,selected.longitude));
                } catch(Exception ignored) {}
            }
            return false;
        });
        loadSavedMap();
    }

    private void loadSavedMap() {
        File f = new File(getFilesDir(),"malaysia-offline.map");
        if(f.exists()) openMapFile(f);
        else Toast.makeText(this,"Import fail peta Malaysia (.map) untuk mula.",Toast.LENGTH_LONG).show();
    }

    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data) {
        super.onActivityResult(requestCode,resultCode,data);
        if(requestCode==PICK_MAP && resultCode==RESULT_OK && data!=null && data.getData()!=null) {
            try {
                Uri uri=data.getData();
                File target=new File(getFilesDir(),"malaysia-offline.map");
                InputStream in=getContentResolver().openInputStream(uri);
                FileOutputStream out=new FileOutputStream(target);
                byte[] buffer=new byte[65536]; int n;
                while((n=in.read(buffer))>0) out.write(buffer,0,n);
                in.close(); out.close();
                openMapFile(target);
            } catch(Exception e) {
                Toast.makeText(this,"Tidak dapat membaca fail peta: "+e.getMessage(),Toast.LENGTH_LONG).show();
            }
        }
    }

    private void openMapFile(File file) {
        try {
            if(renderer!=null) { mapView.getLayerManager().getLayers().remove(renderer); renderer.onDestroy(); }
            if(tileCache!=null) tileCache.destroy();
            MapDataStore store=new MapFile(file);
            tileCache=AndroidUtil.createTileCache(this,"malaysia-map-cache",
                mapView.getModel().displayModel.getTileSize(),1f,
                mapView.getModel().frameBufferModel.getOverdrawFactor());
            renderer=new TileRendererLayer(tileCache,store,mapView.getModel().mapViewPosition,AndroidGraphicFactory.INSTANCE);
            renderer.setXmlRenderTheme(MapsforgeThemes.DEFAULT);
            mapView.getLayerManager().getLayers().add(renderer);
            mapView.getModel().mapViewPosition.setCenter(selected);
            mapView.getModel().mapViewPosition.setZoomLevel((byte) 6);
            Toast.makeText(this,"Peta offline berjaya dimuatkan.",Toast.LENGTH_LONG).show();
        } catch(Exception e) {
            Toast.makeText(this,"Fail peta tidak serasi: "+e.getMessage(),Toast.LENGTH_LONG).show();
        }
    }

    @Override protected void onResume(){super.onResume();if(mapView!=null)mapView.onResume();}
    @Override protected void onPause(){if(mapView!=null)mapView.onPause();super.onPause();}
    @Override protected void onDestroy(){
        if(renderer!=null)renderer.onDestroy();
        if(tileCache!=null)tileCache.destroy();
        if(mapView!=null)mapView.destroyAll();
        super.onDestroy();
    }
}