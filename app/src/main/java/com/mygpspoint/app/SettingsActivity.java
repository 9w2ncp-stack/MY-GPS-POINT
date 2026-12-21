package com.mygpspoint.app;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.*;
import android.content.SharedPreferences;

public class SettingsActivity extends Activity {
    private SharedPreferences prefs;
    private TextView accuracyValue;
    private SeekBar accuracyBar;
    private Spinner intervalSpinner;
    private CheckBox altitude,bearing;
    private final long[] intervals={500L,1000L,2000L,5000L,10000L,30000L};
    private final String[] intervalLabels={"0.5 saat","1 saat","2 saat","5 saat","10 saat","30 saat"};

    private int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
    private TextView text(String s,int size,boolean bold){
        TextView t=new TextView(this);t.setText(s);t.setTextColor(Color.WHITE);t.setTextSize(size);
        if(bold)t.setTypeface(null,1);return t;
    }
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        prefs=getSharedPreferences("fakegps_settings",MODE_PRIVATE);
        getWindow().setStatusBarColor(Color.rgb(11,20,37));
        getWindow().setNavigationBarColor(Color.rgb(11,20,37));
        LinearLayout root=new LinearLayout(this);root.setOrientation(1);
        root.setPadding(dp(18),dp(18),dp(18),dp(24));root.setBackgroundColor(Color.rgb(11,20,37));
        root.addView(text("TETAPAN MOCK GPS",22,true));
        TextView note=text("Tetapan ini digunakan oleh penghantaran lokasi berterusan MY GPS POINT. Perubahan berkuat kuasa apabila Mock GPS dimulakan semula.",13,false);
        note.setPadding(0,dp(10),0,dp(18));root.addView(note);

        root.addView(text("ACCURACY • KETEPATAN",15,true));
        accuracyValue=text("",13,true);root.addView(accuracyValue);
        accuracyBar=new SeekBar(this);accuracyBar.setMax(99);
        accuracyBar.setProgress(Math.max(0,Math.min(99,(int)prefs.getFloat("accuracy",8f)-1)));
        root.addView(accuracyBar,new LinearLayout.LayoutParams(-1,dp(48)));
        accuracyBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar b,int p,boolean user){accuracyValue.setText("± "+(p+1)+" meter");}
            public void onStartTrackingTouch(SeekBar b){}
            public void onStopTrackingTouch(SeekBar b){}
        });
        accuracyValue.setText("± "+(accuracyBar.getProgress()+1)+" meter");

        TextView intervalTitle=text("UPDATE INTERVAL • SELA KEMAS KINI",15,true);
        LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(-1,-2);tp.topMargin=dp(20);root.addView(intervalTitle,tp);
        intervalSpinner=new Spinner(this);
        intervalSpinner.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,intervalLabels));
        long saved=prefs.getLong("interval",1000L);int selected=1;
        for(int i=0;i<intervals.length;i++)if(intervals[i]==saved)selected=i;
        intervalSpinner.setSelection(selected);root.addView(intervalSpinner,new LinearLayout.LayoutParams(-1,dp(52)));

        altitude=new CheckBox(this);altitude.setText("ALTITUDE • Sertakan nilai altitud");altitude.setTextColor(Color.WHITE);
        altitude.setChecked(prefs.getBoolean("altitude",false));root.addView(altitude);
        bearing=new CheckBox(this);bearing.setText("BEARING • Sertakan arah kompas");bearing.setTextColor(Color.WHITE);
        bearing.setChecked(prefs.getBoolean("bearing",false));root.addView(bearing);

        TextView hint=text("Nota: Accuracy ialah nilai ketepatan yang dilaporkan, bukan jaminan ketepatan sebenar. Altitude dan Bearing ialah metadata ujian. Aplikasi lain mungkin memproses lokasi simulasi dengan cara berbeza.",12,false);
        hint.setPadding(0,dp(14),0,dp(18));root.addView(hint);
        Button save=new Button(this);save.setText("SIMPAN TETAPAN");save.setAllCaps(false);root.addView(save,new LinearLayout.LayoutParams(-1,dp(50)));
        Button back=new Button(this);back.setText("KEMBALI");back.setAllCaps(false);
        LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,dp(46));bp.topMargin=dp(8);root.addView(back,bp);
        save.setOnClickListener(v->{
            prefs.edit().putFloat("accuracy",accuracyBar.getProgress()+1f)
                .putLong("interval",intervals[intervalSpinner.getSelectedItemPosition()])
                .putBoolean("altitude",altitude.isChecked()).putBoolean("bearing",bearing.isChecked()).apply();
            Toast.makeText(this,"Tetapan berjaya disimpan.",Toast.LENGTH_LONG).show();
        });
        back.setOnClickListener(v->finish());
        setContentView(root);
    }
}
