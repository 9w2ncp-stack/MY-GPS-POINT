package com.mygpspoint.app;

import android.app.*;
import android.content.*;
import android.location.*;
import android.os.*;
import android.content.pm.ServiceInfo;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;

public class MockLocationService extends Service {
    public static final String ACTION_START="com.mygpspoint.app.MOCK_START";
    private static final String CHANNEL="mygps_mock_location";
    private static final int NOTIFICATION_ID=2101;
    private LocationManager manager;
    private FusedLocationProviderClient fusedClient;
    private Handler handler;
    private Runnable updater;
    private double latitude,longitude;
    private String label="Lokasi dipilih";
    private boolean altitudeEnabled,bearingEnabled;
    private boolean gpsProviderReady=false;
    private boolean fusedMockEnabled=false;
    private float accuracy=8f;
    private long interval=1000L;

    @Override public void onCreate(){
        super.onCreate();
        manager=(LocationManager)getSystemService(LOCATION_SERVICE);
        fusedClient=LocationServices.getFusedLocationProviderClient(this);
        handler=new Handler(Looper.getMainLooper());
        createChannel();
    }

    @Override public int onStartCommand(Intent intent,int flags,int startId){
        if(intent==null||!ACTION_START.equals(intent.getAction())){stopSelf();return START_NOT_STICKY;}
        latitude=intent.getDoubleExtra("latitude",Double.NaN);
        longitude=intent.getDoubleExtra("longitude",Double.NaN);
        label=intent.getStringExtra("label");
        if(label==null||label.trim().isEmpty())label="Lokasi dipilih";
        if(!valid(latitude,longitude)){stopSelf();return START_NOT_STICKY;}

        android.content.SharedPreferences prefs=getSharedPreferences("fakegps_settings",MODE_PRIVATE);
        accuracy=Math.max(1f,Math.min(1000f,prefs.getFloat("accuracy",8f)));
        interval=Math.max(500L,Math.min(60000L,prefs.getLong("interval",1000L)));
        altitudeEnabled=prefs.getBoolean("altitude",false);
        bearingEnabled=prefs.getBoolean("bearing",false);
        getSharedPreferences("mock_runtime",MODE_PRIVATE).edit()
            .putBoolean("active",true).putString("latitude",Double.toString(latitude))
            .putString("longitude",Double.toString(longitude)).putString("label",label)
            .putString("provider_status","Memulakan penyedia lokasi...").apply();

        startForegroundCompat();
        prepareGpsProvider();
        fusedClient.setMockMode(true)
            .addOnSuccessListener(unused -> {
                fusedMockEnabled=true;
                updateProviderStatus();
                startUpdates();
            })
            .addOnFailureListener(error -> {
                fusedMockEnabled=false;
                updateProviderStatus();
                if(gpsProviderReady)startUpdates();
                else failAndStop("Fused Location dan GPS provider gagal diaktifkan: "+error.getMessage());
            });
        return START_NOT_STICKY;
    }

    private boolean valid(double lat,double lon){
        return !Double.isNaN(lat)&&!Double.isInfinite(lat)&&!Double.isNaN(lon)&&!Double.isInfinite(lon)
            &&lat>=-90&&lat<=90&&lon>=-180&&lon<=180&&!(lat==0&&lon==0);
    }

    private void prepareGpsProvider(){
        try{
            try{manager.removeTestProvider(LocationManager.GPS_PROVIDER);}catch(Exception ignored){}
            manager.addTestProvider(LocationManager.GPS_PROVIDER,false,true,false,false,true,true,true,
                Criteria.POWER_MEDIUM,Criteria.ACCURACY_FINE);
            manager.setTestProviderEnabled(LocationManager.GPS_PROVIDER,true);
            gpsProviderReady=true;
        }catch(Exception error){
            gpsProviderReady=false;
            getSharedPreferences("mock_runtime",MODE_PRIVATE).edit()
                .putString("gps_provider_error",error.getMessage()==null?error.getClass().getSimpleName():error.getMessage()).apply();
        }
        updateProviderStatus();
    }

    private void updateProviderStatus(){
        String status=(fusedMockEnabled?"Fused aktif":"Fused tidak aktif")
            +" • "+(gpsProviderReady?"GPS aktif":"GPS tidak aktif");
        getSharedPreferences("mock_runtime",MODE_PRIVATE).edit().putString("provider_status",status).apply();
    }

    private void startForegroundCompat(){
        Intent open=new Intent(this,MainActivity.class);
        PendingIntent pi=PendingIntent.getActivity(this,0,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder builder=Build.VERSION.SDK_INT>=26
            ?new Notification.Builder(this,CHANNEL):new Notification.Builder(this);
        Notification n=builder.setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setContentTitle("MY GPS POINT • Mock GPS aktif")
            .setContentText(label+" — kemas kini setiap "+interval+" ms")
            .setContentIntent(pi).setOngoing(true).setOnlyAlertOnce(true).build();
        if(Build.VERSION.SDK_INT>=29)startForeground(NOTIFICATION_ID,n,ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION);
        else startForeground(NOTIFICATION_ID,n);
    }

    private void createChannel(){
        if(Build.VERSION.SDK_INT>=26){
            NotificationChannel c=new NotificationChannel(CHANNEL,"Mock GPS",NotificationManager.IMPORTANCE_LOW);
            c.setDescription("Status ujian lokasi simulasi MY GPS POINT");
            ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c);
        }
    }

    private Location buildMockLocation(){
        Location loc=new Location(LocationManager.GPS_PROVIDER);
        loc.setLatitude(latitude);loc.setLongitude(longitude);
        loc.setAccuracy(accuracy);loc.setTime(System.currentTimeMillis());
        loc.setElapsedRealtimeNanos(SystemClock.elapsedRealtimeNanos());
        if(altitudeEnabled)loc.setAltitude(0.0);
        if(bearingEnabled){loc.setBearing(0f);loc.setSpeed(0f);}
        return loc;
    }

    private void startUpdates(){
        if(updater!=null)handler.removeCallbacks(updater);
        updater=new Runnable(){
            @Override public void run(){
                final Location loc=buildMockLocation();
                boolean submitted=false;
                if(gpsProviderReady){
                    try{manager.setTestProviderLocation(LocationManager.GPS_PROVIDER,loc);submitted=true;}
                    catch(Exception error){gpsProviderReady=false;}
                }
                if(fusedMockEnabled){
                    fusedClient.setMockLocation(loc)
                        .addOnFailureListener(error -> {
                            getSharedPreferences("mock_runtime",MODE_PRIVATE).edit()
                                .putString("fused_provider_error",error.getMessage()==null?error.getClass().getSimpleName():error.getMessage()).apply();
                        });
                    submitted=true;
                }
                updateProviderStatus();
                if(submitted)handler.postDelayed(this,interval);
                else failAndStop("Tiada penyedia lokasi mock yang masih aktif.");
            }
        };
        handler.post(updater);
    }

    private void failAndStop(String message){
        getSharedPreferences("mock_runtime",MODE_PRIVATE).edit()
            .putBoolean("active",false).putString("provider_status",message).apply();
        stopSelf();
    }

    @Override public void onDestroy(){
        if(handler!=null&&updater!=null)handler.removeCallbacks(updater);
        try{if(gpsProviderReady)manager.setTestProviderEnabled(LocationManager.GPS_PROVIDER,false);}catch(Exception ignored){}
        try{manager.removeTestProvider(LocationManager.GPS_PROVIDER);}catch(Exception ignored){}
        if(fusedMockEnabled){
            try{fusedClient.setMockMode(false);}catch(Exception ignored){}
        }
        getSharedPreferences("mock_runtime",MODE_PRIVATE).edit().putBoolean("active",false).apply();
        stopForeground(true);
        super.onDestroy();
    }

    @Override public android.os.IBinder onBind(Intent intent){return null;}
}
