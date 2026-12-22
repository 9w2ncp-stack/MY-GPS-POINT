package com.mygpspoint.app;
import android.app.*;import android.os.*;import android.content.*;import android.location.*;import android.provider.Settings;import android.graphics.*;import android.graphics.drawable.GradientDrawable;import android.view.*;import android.widget.*;import java.util.*;import java.io.*;import org.json.*;
public class MainActivity extends Activity{
 static class Site{String n,a;double lat,lon;Site(String n,String a,double x,double y){this.n=n;this.a=a;lat=x;lon=y;}public String toString(){return n+" • "+a;}}
 Site[] sites={new Site("Tabika Perpaduan Kompleks F","Blok F1, No. 2, Lebuh Perdana Timur A, Presint 1, 62000 Putrajaya",2.944837,101.709868),new Site("Tabika Perpaduan Apartment 5R1","KA-06, Blok A, Tingkat Bawah Nursery, Jalan P6, Parcel 5R1, Presint 5, 62200 Putrajaya",2.898755,101.665606),new Site("Tabika Perpaduan Presint 8 Sentral","Fasa 4A, Presint 8, 62250 Putrajaya",2.940533,101.683196),new Site("Tabika Perpaduan Apartment Fasa 8 Presint 9","Blok 8B2-T00-U00, Apartment Fasa 8, Presint 9, 62250 Putrajaya",2.937423,101.679026),new Site("Tabika Perpaduan Jalan K Presint 11","No. 56, Jalan P11 K/2, Presint 11, 62300 Putrajaya",2.940425688750665,101.68317009968791),new Site("Tabika Perpaduan Apartment 15-12B","C2-T00-U02, Blok C2, Parcel 15-12B, Jalan P15, Presint 15, 62050 Putrajaya",2.941542,101.721030),new Site("Tabika Perpaduan Apartment Presint 16","T01-U03, Blok A2, Fasa 1C, Jalan Kandis, Presint 16, 62150 Putrajaya",2.935235,101.710481),new Site("Tabika Perpaduan Apartment 18R12","Blok C, Fasa 18R12, Jalan P18B, Presint 18, 62100 Putrajaya",2.919901,101.693181),new Site("Tabika Perpaduan Apartment 18R13","Blok D-T01-U02, Jalan P18B, Presint 18, 62150 Putrajaya",2.918778,101.693908),new Site("Tabika Perpaduan Apartment 14-7","No. 2, Tingkat Bawah, Blok E, Apartment Presint 14-7, Presint 14, 62050 Putrajaya",2.953578,101.726017),new Site("HQ Jabatan Perpaduan Negara dan Integrasi Nasional Putrajaya","Kompleks E, Pusat Pentadbiran Kerajaan Persekutuan, 62502 Putrajaya",2.943079,101.707289),new Site("HQ Kementerian Perpaduan Negara","Aras 5-10, Blok F9, Kompleks F, Lebuh Perdana Timur A, Presint 1, 62000 Putrajaya",2.946232,101.709519)};
 int bg=0xff0b1425,panel=0xff172943,muted=0xffa9bad0;LocationManager lm;Site chosen;ArrayList<Site> savedPoints=new ArrayList<>();TextView info,status;Button on,off;boolean active;int skippedSavedPoints;boolean pendingMockStart;static final int REQ_MOCK_PERMISSION=9101;
 boolean validCoordinates(double lat,double lon){return !Double.isNaN(lat)&&!Double.isInfinite(lat)&&!Double.isNaN(lon)&&!Double.isInfinite(lon)&&lat>=-90&&lat<=90&&lon>=-180&&lon<=180&&!(lat==0.0&&lon==0.0);}
 int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
 GradientDrawable shape(int c,int r){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(dp(r));return d;}
 TextView t(String s,int z,int c,boolean bold){TextView v=new TextView(this);v.setText(s);v.setTextSize(z);v.setTextColor(c);if(bold)v.setTypeface(null,1);return v;}
 LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
 void gap(LinearLayout l,View v,int h){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,h<0?h:dp(h));p.bottomMargin=dp(12);l.addView(v,p);}
 Button btn(String s,int c){Button b=new Button(this);b.setText(s);b.setTextColor(-1);b.setAllCaps(false);b.setTextSize(14);b.setTypeface(null,1);b.setBackground(shape(c,15));return b;}
 public void onCreate(Bundle b){super.onCreate(b);lm=(LocationManager)getSystemService(LOCATION_SERVICE);loadSavedPoints();getWindow().setStatusBarColor(bg);getWindow().setNavigationBarColor(bg);
 LinearLayout root=col();root.setBackgroundColor(bg);ScrollView sc=new ScrollView(this);LinearLayout body=col();body.setPadding(dp(18),dp(20),dp(18),dp(48));sc.setClipToPadding(false);sc.setFillViewport(true);
 LinearLayout brand=new LinearLayout(this);brand.setOrientation(0);brand.setGravity(Gravity.CENTER_VERTICAL);ImageView brandIcon=new ImageView(this);brandIcon.setImageResource(com.mygpspoint.app.R.drawable.ic_launcher);LinearLayout.LayoutParams iconParams=new LinearLayout.LayoutParams(dp(58),dp(58));iconParams.rightMargin=dp(12);brand.addView(brandIcon,iconParams);LinearLayout brandText=col();brandText.addView(t("MY GPS POINT",25,0xfff4f8ff,true));brandText.addView(t("ANDROID MOCK LOCATION  •  PUTRAJAYA",10,0xff58cbe2,true));brand.addView(brandText,new LinearLayout.LayoutParams(0,-2,1));gap(body,brand,-2);TextView intro=t("Pilih lokasi Tabika untuk ujian lokasi pada telefon Android.",14,muted,false);intro.setPadding(0,dp(12),0,dp(16));body.addView(intro);
 LinearLayout selectSection=col();
 selectSection.addView(t("1  PILIH LOKASI TABIKA",12,0xffa9bad0,true));AutoCompleteTextView search=new AutoCompleteTextView(this);search.setSingleLine(true);search.setHorizontallyScrolling(false);search.setEllipsize(android.text.TextUtils.TruncateAt.END);search.setHint("Cari nama Tabika / Presint");search.setTextColor(-1);search.setHintTextColor(muted);search.setPadding(dp(14),0,dp(14),0);search.setBackground(shape(panel,14));String[] names=new String[sites.length];for(int i=0;i<sites.length;i++)names[i]=sites[i].toString();search.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_dropdown_item_1line,names));search.setThreshold(0);gap(selectSection,search,52);search.setOnClickListener(v->search.showDropDown());search.setOnItemClickListener((p,v,pos,id)->{setChosen(sites[pos]);info.setText(chosen.n+"\n"+chosen.a+"\n\nLATITUDE  "+chosen.lat+"\nLONGITUDE  "+chosen.lon+"\n\nKOORDINAT ANGGARAN — BELUM DISAHKAN");});
 selectSection.addView(t("2  PILIH POINT MANUAL",12,0xffa9bad0,true));
 TextView manualHint=t("Untuk lokasi yang tiada dalam senarai, masukkan nama tempat serta koordinat GPS.",12,muted,false);gap(selectSection,manualHint,-2);
 EditText pointName=new EditText(this);pointName.setSingleLine(true);pointName.setHint("Nama lokasi (contoh: Lokasi Ujian)");pointName.setTextColor(-1);pointName.setHintTextColor(muted);pointName.setPadding(dp(14),0,dp(14),0);pointName.setBackground(shape(panel,14));gap(selectSection,pointName,50);
 LinearLayout coords=new LinearLayout(this);coords.setOrientation(0);
 EditText latInput=new EditText(this);latInput.setSingleLine(true);latInput.setInputType( android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL|android.text.InputType.TYPE_NUMBER_FLAG_SIGNED);latInput.setHint("Latitude");latInput.setTextColor(-1);latInput.setHintTextColor(muted);latInput.setPadding(dp(12),0,dp(8),0);latInput.setBackground(shape(panel,14));
 EditText lonInput=new EditText(this);lonInput.setSingleLine(true);lonInput.setInputType(android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL|android.text.InputType.TYPE_NUMBER_FLAG_SIGNED);lonInput.setHint("Longitude");lonInput.setTextColor(-1);lonInput.setHintTextColor(muted);lonInput.setPadding(dp(12),0,dp(8),0);lonInput.setBackground(shape(panel,14));
 LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(0,dp(50),1);cp.rightMargin=dp(6);coords.addView(latInput,cp);LinearLayout.LayoutParams cp2=new LinearLayout.LayoutParams(0,dp(50),1);cp2.leftMargin=dp(6);coords.addView(lonInput,cp2);gap(selectSection,coords,-2);
 Button useManual=btn("GUNA POINT MANUAL",0xff087f8c);gap(selectSection,useManual,52);useManual.setOnClickListener(v->{try{double la=Double.parseDouble(latInput.getText().toString().trim());double lo=Double.parseDouble(lonInput.getText().toString().trim());if(la < -90 || la > 90 || lo < -180 || lo > 180)throw new IllegalArgumentException();String nm=pointName.getText().toString().trim();if(nm.isEmpty())nm="Manual Point";setChosen(new Site(nm,"Koordinat manual",la,lo));info.setText(chosen.n+"\n"+chosen.a+"\n\nLATITUDE  "+la+"\nLONGITUDE  "+lo+"\n\nPOINT MANUAL — DIISI PENGGUNA");toast("Point manual telah dipilih.");}catch(Exception e){toast("Sila masukkan koordinat yang sah. Latitude -90 hingga 90, Longitude -180 hingga 180.");}});
 selectSection.addView(t("3  KOORDINAT DIPILIH",12,0xffa9bad0,true));info=t("Belum pilih lokasi. Pilih Tabika atau masukkan point manual.",14,muted,false);info.setPadding(dp(15),dp(15),dp(15),dp(15));info.setBackground(shape(panel,18));gap(selectSection,info,-2);
 addCategory(body,"01  PILIH LOKASI & KOORDINAT",selectSection,true);
 LinearLayout manageSection=col();
 Button savePoint=btn("SIMPAN POINT DIPILIH",0xff087f8c);gap(manageSection,savePoint,50);savePoint.setOnClickListener(v->saveChosenPoint());
 Button savedList=btn("SENARAI POINT TERSIMPAN",0xff354b69);gap(manageSection,savedList,50);savedList.setOnClickListener(v->showSavedPoints());
 Button exportPoints=btn("EKSPORT BACKUP POINT (JSON)",0xff354b69);gap(manageSection,exportPoints,50);exportPoints.setOnClickListener(v->exportPoints());
 Button importPoints=btn("IMPORT / RESTORE BACKUP POINT",0xff087f8c);gap(manageSection,importPoints,50);importPoints.setOnClickListener(v->importPoints());
 addCategory(body,"02  POINT TERSIMPAN & BACKUP",manageSection,false);
 LinearLayout toolsSection=col();
 Button onlineBtn=btn("BUKA PETA • CARI / TEKAN PIN / PILIH LOKASI",0xff087f8c);gap(toolsSection,onlineBtn,52);onlineBtn.setOnClickListener(v->{Intent i=new Intent(this,OnlineMapActivity.class);startActivityForResult(i,4103);});
 Button diag=btn("DIAGNOSTIK LOKASI ANDROID",0xff354b69);gap(toolsSection,diag,50);diag.setOnClickListener(v->startActivity(new Intent(this,DiagnosticActivity.class)));
 Button settings=btn("TETAPAN MOCK GPS • ACCURACY / ALTITUDE / BEARING",0xff354b69);gap(toolsSection,settings,50);settings.setOnClickListener(v->startActivity(new Intent(this,SettingsActivity.class)));
 Button about=btn("TENTANG APLIKASI • ABOUT",0xff354b69);gap(toolsSection,about,50);about.setOnClickListener(v->showAbout());
 addCategory(body,"03  PETA & ALAT",toolsSection,false);
 LinearLayout mockSection=col();
 mockSection.addView(t("4  STATUS MOCK LOCATION",12,0xffa9bad0,true));status=t("●  UJIAN MOCK TIDAK AKTIF",13,muted,true);gap(mockSection,status,-2);
 TextView note=t("Mod ujian ini menghantar kemas kini lokasi simulasi secara berterusan melalui Fused Location Provider dan GPS provider apabila tersedia. Sokongan aplikasi lain bergantung pada cara aplikasi tersebut membaca lokasi. Gunakan untuk menguji aplikasi sendiri sahaja.",12,muted,false);gap(mockSection,note,-2);
 on=btn("AKTIFKAN MOCK LOCATION",0xff087f8c);gap(mockSection,on,54);off=btn("HENTIKAN MOCK LOCATION",0xff8b3544);off.setEnabled(false);off.setAlpha(.4f);gap(mockSection,off,54);on.setOnClickListener(v->startMock());off.setOnClickListener(v->stopMock());
 Button dev=btn("BUKA DEVELOPER OPTIONS",0xff354b69);gap(mockSection,dev,50);dev.setOnClickListener(v->{try{startActivity(new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS));}catch(Exception e){toast("Tetapan tidak dapat dibuka.");}});
 LinearLayout warn=col();warn.setPadding(dp(14),dp(14),dp(14),dp(14));warn.setBackground(shape(0xff3c3022,16));warn.addView(t("⚠  NOTIS PENTING",12,0xffffc477,true));warn.addView(t("1. Pilih MY GPS POINT dalam Developer Options > Select mock location app.\n2. Aktifkan untuk ujian sahaja.\n3. Tekan HENTIKAN selepas selesai.\n4. Koordinat Tabika ialah anggaran dan perlu disahkan.",11,0xffffdfb5,false));gap(mockSection,warn,-2);
 addCategory(body,"04  KAWALAN MOCK GPS",mockSection,false);
 TextView footer=t("MY GPS POINT  •  LOCATION TESTING TOOL",10,muted,true);footer.setGravity(Gravity.CENTER);body.addView(footer);sc.addView(body);root.addView(sc);setContentView(root);restoreSelectedPoint();syncMockUi();if(skippedSavedPoints>0)toast(skippedSavedPoints+" rekod point rosak atau koordinat tidak sah telah diketepikan.");
 }
 @Override protected void onActivityResult(int requestCode,int resultCode,Intent data){super.onActivityResult(requestCode,resultCode,data);
 if(resultCode==RESULT_OK&&data!=null&&data.getData()!=null&&requestCode==4201){writePointsBackup(data.getData());return;}
 if(resultCode==RESULT_OK&&data!=null&&data.getData()!=null&&requestCode==4202){readPointsBackup(data.getData());return;}
 if(requestCode==4103&&resultCode==RESULT_OK&&data!=null){double la=data.getDoubleExtra("point_lat",Double.NaN);double lo=data.getDoubleExtra("point_lon",Double.NaN);if(!validCoordinates(la,lo)){toast("Point peta tidak sah atau tiada koordinat. Sila pilih semula lokasi pada peta.");return;}String nm=data.getStringExtra("point_name");float acc=data.getFloatExtra("point_accuracy",-1f);String source="OpenStreetMap";setChosen(new Site(nm==null?"Point Peta":nm,"Dipilih daripada "+source,la,lo));if(info!=null){String extra=acc>=0?"\nKETEPATAN GPS ± "+String.format(java.util.Locale.US,"%.1f",acc)+" meter":"";info.setText(chosen.n+"\n"+chosen.a+"\n\nLATITUDE  "+la+"\nLONGITUDE  "+lo+extra+"\n\nPOINT PETA");}toast("Point peta telah dipilih.");}}
 void exportPoints(){Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("application/json");i.putExtra(Intent.EXTRA_TITLE,"MY-GPS-POINT-backup.json");startActivityForResult(i,4201);}
 void importPoints(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("application/json");startActivityForResult(i,4202);}
 void writePointsBackup(android.net.Uri uri){try{JSONArray a=new JSONArray();boolean selectedIncluded=false;for(Site s:savedPoints){JSONObject o=new JSONObject();o.put("name",s.n);o.put("address",s.a);o.put("lat",s.lat);o.put("lon",s.lon);boolean isSelected=chosen!=null&&Math.abs(s.lat-chosen.lat)<0.0000001&&Math.abs(s.lon-chosen.lon)<0.0000001;o.put("selected",isSelected);if(isSelected)selectedIncluded=true;a.put(o);}if(chosen!=null&&!selectedIncluded){JSONObject o=new JSONObject();o.put("name",chosen.n);o.put("address",chosen.a);o.put("lat",chosen.lat);o.put("lon",chosen.lon);o.put("selected",true);a.put(o);}try(OutputStream out=getContentResolver().openOutputStream(uri)){if(out==null)throw new IOException("Fail destinasi tidak boleh dibuka.");out.write(a.toString(2).getBytes(java.nio.charset.StandardCharsets.UTF_8));out.flush();}toast("Backup berjaya dieksport: "+a.length()+" point termasuk lokasi pilihan.");}catch(Exception e){toast("Eksport backup gagal: "+e.getMessage());}}
 void readPointsBackup(android.net.Uri uri){try{StringBuilder raw=new StringBuilder();try(InputStream in=getContentResolver().openInputStream(uri)){if(in==null)throw new IOException("Fail backup tidak boleh dibuka.");byte[] b=new byte[8192];int n;while((n=in.read(b))>0)raw.append(new String(b,0,n,java.nio.charset.StandardCharsets.UTF_8));}JSONArray a=new JSONArray(raw.toString());int added=0,skipped=0;Site restoredSelection=null;for(int i=0;i<a.length();i++){try{JSONObject o=a.getJSONObject(i);double la=o.getDouble("lat"),lo=o.getDouble("lon");if(!validCoordinates(la,lo)){skipped++;continue;}String nm=o.optString("name","Point").trim();if(nm.isEmpty())nm="Point";Site incoming=new Site(nm,o.optString("address","Dipulihkan daripada backup"),la,lo);if(o.optBoolean("selected",false))restoredSelection=incoming;boolean duplicate=false;for(Site existing:savedPoints){if(Math.abs(existing.lat-la)<0.0000001&&Math.abs(existing.lon-lo)<0.0000001){duplicate=true;break;}}if(duplicate){skipped++;}else{savedPoints.add(incoming);added++;}}catch(Exception bad){skipped++;}}persistSavedPoints();if(restoredSelection!=null){setChosen(restoredSelection);if(info!=null)info.setText(chosen.n+"\\n"+chosen.a+"\\n\\nLATITUDE  "+chosen.lat+"\\nLONGITUDE  "+chosen.lon+"\\n\\nLOKASI PILIHAN DIPULIHKAN DARIPADA BACKUP");}toast("Restore selesai. Ditambah: "+added+" point; diketepikan: "+skipped+(restoredSelection!=null?"; lokasi pilihan dipulihkan.":"."));}catch(Exception e){toast("Restore gagal. Pastikan fail JSON backup MY GPS POINT sah. "+e.getMessage());}}
 void setChosen(Site s){if(s==null||!validCoordinates(s.lat,s.lon))return;chosen=s;getSharedPreferences("gps_points",MODE_PRIVATE).edit().putString("selected_name",s.n).putString("selected_address",s.a).putString("selected_lat",Double.toString(s.lat)).putString("selected_lon",Double.toString(s.lon)).apply();}
 void restoreSelectedPoint(){android.content.SharedPreferences p=getSharedPreferences("gps_points",MODE_PRIVATE);try{String lat=p.getString("selected_lat",null),lon=p.getString("selected_lon",null);if(lat==null||lon==null)return;double la=Double.parseDouble(lat),lo=Double.parseDouble(lon);if(!validCoordinates(la,lo))return;chosen=new Site(p.getString("selected_name","Lokasi dipilih"),p.getString("selected_address","Lokasi terakhir dipilih"),la,lo);if(info!=null)info.setText(chosen.n+"\n"+chosen.a+"\n\nLATITUDE  "+chosen.lat+"\nLONGITUDE  "+chosen.lon+"\n\nLOKASI TERAKHIR DIPILIH — DISIMPAN AUTOMATIK");}catch(Exception ignored){}}
 void loadSavedPoints(){savedPoints.clear();skippedSavedPoints=0;String raw=getSharedPreferences("gps_points",MODE_PRIVATE).getString("saved","[]");try{JSONArray a=new JSONArray(raw);for(int i=0;i<a.length();i++){try{JSONObject o=a.getJSONObject(i);double la=o.getDouble("lat"),lo=o.getDouble("lon");if(!validCoordinates(la,lo)){skippedSavedPoints++;continue;}savedPoints.add(new Site(o.optString("name","Point"),o.optString("address","Tersimpan"),la,lo));}catch(Exception badRecord){skippedSavedPoints++;}}}catch(Exception badData){skippedSavedPoints++;}}
 void persistSavedPoints(){JSONArray a=new JSONArray();try{for(Site s:savedPoints){JSONObject o=new JSONObject();o.put("name",s.n);o.put("address",s.a);o.put("lat",s.lat);o.put("lon",s.lon);a.put(o);}}catch(Exception e){}getSharedPreferences("gps_points",MODE_PRIVATE).edit().putString("saved",a.toString()).apply();}
 void saveChosenPoint(){if(chosen==null){toast("Pilih lokasi dahulu sebelum simpan.");return;}if(!validCoordinates(chosen.lat,chosen.lon)){toast("Koordinat point tidak sah. Sila pilih lokasi semula.");return;}for(Site s:savedPoints){if(Math.abs(s.lat-chosen.lat)<0.0000001&&Math.abs(s.lon-chosen.lon)<0.0000001){toast("Koordinat ini sudah ada dalam senarai.");return;}}savedPoints.add(new Site(chosen.n,chosen.a,chosen.lat,chosen.lon));persistSavedPoints();toast("Point berjaya disimpan dalam telefon.");}
 void showSavedPoints(){if(savedPoints.isEmpty()){new AlertDialog.Builder(this).setTitle("Point Tersimpan").setMessage("Belum ada point disimpan. Pilih lokasi atau tambah point manual, kemudian tekan SIMPAN POINT DIPILIH.").setPositiveButton("TUTUP",null).show();return;}LinearLayout list=col();list.setPadding(dp(12),dp(8),dp(12),dp(8));ScrollView scroll=new ScrollView(this);scroll.addView(list);AlertDialog dialog=new AlertDialog.Builder(this).setTitle("POINT TERSIMPAN ("+savedPoints.size()+")").setView(scroll).setNegativeButton("TUTUP",null).create();for(int i=0;i<savedPoints.size();i++){final int index=i;Site s=savedPoints.get(i);LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.VERTICAL);row.setPadding(dp(8),dp(8),dp(8),dp(8));row.setBackground(shape(panel,12));TextView label=t(s.n+"\n"+s.a+"\n"+String.format(java.util.Locale.US,"%.6f, %.6f",s.lat,s.lon),13,-1,true);row.addView(label);LinearLayout actions=new LinearLayout(this);Button choose=btn("PILIH",0xff087f8c);Button delete=btn("PADAM",0xff8b3544);LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(0,dp(44),1);ap.rightMargin=dp(5);actions.addView(choose,ap);LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(0,dp(44),1);bp.leftMargin=dp(5);actions.addView(delete,bp);row.addView(actions);choose.setOnClickListener(v->{setChosen(s);info.setText(chosen.n+"\n"+chosen.a+"\n\nLATITUDE  "+chosen.lat+"\nLONGITUDE  "+chosen.lon+"\n\nPOINT TERSIMPAN");dialog.dismiss();toast("Point tersimpan dipilih.");});delete.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("Padam point?").setMessage("Padam "+s.n+" daripada senarai tersimpan?").setNegativeButton("BATAL",null).setPositiveButton("PADAM",(d,w)->{savedPoints.remove(index);persistSavedPoints();dialog.dismiss();showSavedPoints();}).show());LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,-2);rp.bottomMargin=dp(8);list.addView(row,rp);}dialog.show();}
 void openMap(){if(chosen==null){toast("Pilih lokasi Tabika dahulu.");return;}String label=android.net.Uri.encode(chosen.n+" "+chosen.a);android.net.Uri uri=android.net.Uri.parse("geo:"+chosen.lat+","+chosen.lon+"?q="+chosen.lat+","+chosen.lon+"("+label+")");Intent intent=new Intent(Intent.ACTION_VIEW,uri);try{startActivity(intent);}catch(Exception e){toast("Tiada aplikasi peta tersedia pada telefon.");}}
 void startMock(){
 if(android.os.Build.VERSION.SDK_INT>=23 && checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)!=android.content.pm.PackageManager.PERMISSION_GRANTED){
 pendingMockStart=true;
 requestPermissions(new String[]{android.Manifest.permission.ACCESS_FINE_LOCATION,android.Manifest.permission.ACCESS_COARSE_LOCATION},REQ_MOCK_PERMISSION);
 return;
 }
 if(chosen==null){toast("Pilih lokasi dahulu.");return;}
 if(!validCoordinates(chosen.lat,chosen.lon)){toast("Koordinat tidak sah.");return;}
 try{
 Intent i=new Intent(this,MockLocationService.class);
 i.setAction(MockLocationService.ACTION_START);
 i.putExtra("latitude",chosen.lat);i.putExtra("longitude",chosen.lon);
 i.putExtra("label",chosen.n);
 if(Build.VERSION.SDK_INT>=26)startForegroundService(i);else startService(i);
 active=true;syncMockUi();
 toast("Mock GPS berterusan dimulakan. Notifikasi akan kekal sehingga dihentikan.");
 }catch(Exception e){active=false;syncMockUi();toast("Gagal memulakan Mock GPS: "+e.getMessage());}
 }
 @Override public void onRequestPermissionsResult(int requestCode,String[] permissions,int[] results){
 super.onRequestPermissionsResult(requestCode,permissions,results);
 if(requestCode==REQ_MOCK_PERMISSION){
 boolean granted=checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)==android.content.pm.PackageManager.PERMISSION_GRANTED;
 if(pendingMockStart&&granted){pendingMockStart=false;startMock();}
 else{pendingMockStart=false;toast("Kebenaran lokasi diperlukan untuk menjalankan servis Mock GPS.");}
 }
 }
 void stopMock(){
 stopService(new Intent(this,MockLocationService.class));
 active=false;
 getSharedPreferences("mock_runtime",MODE_PRIVATE).edit().putBoolean("active",false).apply();
 syncMockUi();
 toast("Mock Location dihentikan.");
 }
 void syncMockUi(){
 active=getSharedPreferences("mock_runtime",MODE_PRIVATE).getBoolean("active",false);
 if(status!=null){status.setText(active?"●  MOCK GPS BERTERUSAN AKTIF":"●  UJIAN MOCK TIDAK AKTIF");status.setTextColor(active?0xff71e2b0:muted);}
 if(on!=null){on.setEnabled(!active);on.setAlpha(active?.4f:1f);}
 if(off!=null){off.setEnabled(active);off.setAlpha(active?1f:.4f);}
 }


 void addCategory(LinearLayout parent,String title,LinearLayout content,boolean expanded){
  LinearLayout card=col();card.setPadding(dp(12),dp(10),dp(12),dp(10));card.setBackground(shape(panel,18));
  Button header=btn((expanded?"▾  ":"▸  ")+title,0xff243b59);header.setGravity(Gravity.CENTER_VERTICAL|Gravity.LEFT);
  card.addView(header,new LinearLayout.LayoutParams(-1,dp(50)));
  content.setVisibility(expanded?View.VISIBLE:View.GONE);
  LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.topMargin=dp(10);card.addView(content,cp);
  header.setOnClickListener(v->{boolean show=content.getVisibility()!=View.VISIBLE;content.setVisibility(show?View.VISIBLE:View.GONE);header.setText((show?"▾  ":"▸  ")+title);});
  LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(12);parent.addView(card,p);
 }
 void showAbout(){
  LinearLayout content=col();content.setPadding(dp(18),dp(12),dp(18),dp(12));
  ScrollView scroll=new ScrollView(this);scroll.setFillViewport(false);scroll.addView(content);
  content.addView(t("MY GPS POINT",24,0xfff4f8ff,true));
  gap(content,t("PUTRAJAYA  •  ANDROID LOCATION TOOL",11,0xff58cbe2,true),-2);
  gap(content,t("Versi aplikasi: 2.5  |  Build: 17",13,muted,true),-2);
  gap(content,t("MENGENAI APLIKASI",13,0xff58cbe2,true),-2);
  gap(content,t("MY GPS POINT ialah aplikasi Android untuk memilih, menyimpan dan mengurus titik koordinat lokasi di Putrajaya. Aplikasi ini menyediakan rujukan lokasi Tabika Perpaduan serta pejabat berkaitan, di samping alat ujian Mock Location untuk pembangunan dan pengujian aplikasi Android.",13,0xffe4edf8,false),-2);
  gap(content,t("FUNGSI UTAMA",13,0xff58cbe2,true),-2);
  gap(content,t("• Senarai 10 lokasi Tabika Perpaduan dan 2 lokasi ibu pejabat.\n• Peta OpenStreetMap untuk mencari tempat, menekan peta dan melaras pin.\n• Pilihan koordinat GPS semasa dan input koordinat manual.\n• Simpan, pilih dan padam point tersimpan.\n• Eksport dan import sandaran point dalam format JSON.\n• Diagnostik lokasi Android dan tetapan Mock GPS.\n• Kemas kini lokasi simulasi secara berterusan semasa ujian.",13,0xffe4edf8,false),-2);
  gap(content,t("LOKASI RUJUKAN",13,0xff58cbe2,true),-2);
  gap(content,t("10 Tabika Perpaduan: Kompleks F (Presint 1), Apartment 5R1 (Presint 5), Presint 8 Sentral, Apartment Fasa 8 (Presint 9), Jalan K (Presint 11), Apartment 14-7 (Presint 14), Apartment 15-12B (Presint 15), Apartment Presint 16, Apartment 18R12 dan Apartment 18R13.\n\nPejabat: HQ Jabatan Perpaduan Negara dan Integrasi Nasional (JPNIN) serta HQ Kementerian Perpaduan Negara (KPN), Putrajaya.",13,0xffe4edf8,false),-2);
  gap(content,t("NOTIS KETEPATAN & PENGGUNAAN",13,0xffffc477,true),-2);
  gap(content,t("Koordinat lokasi rujukan dimasukkan berdasarkan pilihan pin pada peta oleh pengguna. Ia ialah titik rujukan dan perlu disahkan di lapangan sebelum digunakan untuk navigasi atau urusan rasmi. Ketepatan GPS bergantung pada peranti dan keadaan persekitaran.",12,0xffffdfb5,false),-2);
  gap(content,t("Fungsi Mock Location disediakan untuk ujian aplikasi sendiri atau pengujian yang dibenarkan. Aplikasi lain mungkin membaca lokasi dengan cara berbeza dan tidak semestinya menggunakan koordinat simulasi.",12,0xffffdfb5,false),-2);
  gap(content,t("PRIVASI & DATA",13,0xff58cbe2,true),-2);
  gap(content,t("Point tersimpan dan pilihan lokasi disimpan secara setempat pada telefon. Eksport JSON boleh digunakan untuk membuat sandaran atau memindahkan senarai point. Semak kandungan fail sebelum berkongsi.",12,0xffe4edf8,false),-2);
  gap(content,t("MY GPS POINT  •  PUTRAJAYA\nAlat rujukan lokasi dan pengujian Android.\nBukan aplikasi rasmi kerajaan dan tidak mewakili JPNIN atau Kementerian Perpaduan Negara.",11,muted,true),-2);
  AlertDialog dialog=new AlertDialog.Builder(this).setTitle("TENTANG APLIKASI").setView(scroll).setPositiveButton("TUTUP",null).create();
  dialog.show();
 }
 protected void onDestroy(){super.onDestroy();}void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
}