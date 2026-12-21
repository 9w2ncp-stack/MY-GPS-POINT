# MY GPS POINT

Aplikasi Android untuk memilih koordinat lokasi dan menguji Android Mock Location.

## Pilihan lokasi
- Senarai 10 lokasi Tabika Perpaduan di Putrajaya (koordinat anggaran, belum disahkan).
- Manual Point: masukkan nama lokasi, latitude dan longitude. Latitude mesti antara -90 hingga 90; longitude antara -180 hingga 180.
- Peta Offline Malaysia: import fail Mapsforge `.map`, zum dan gerakkan peta, sentuh lokasi untuk memilih koordinat, kemudian tekan GUNA POINT INI.

## Persediaan peta offline Malaysia
1. Sambung internet dan tekan DAPATKAN DATA PETA MALAYSIA dalam skrin peta.
2. Pilih data Malaysia-Singapore-Brunei dalam format Mapsforge `.map` daripada sumber yang dipaparkan. Fail yang disenaraikan BBBike adalah sekitar 129 MB; saiz dan tarikh boleh berubah.
3. Selepas muat turun selesai, kembali ke MY GPS POINT.
4. Tekan IMPORT FAIL PETA (.MAP), pilih fail Mapsforge yang dimuat turun dan tunggu sehingga mesej peta berjaya dimuatkan.
5. Peta disimpan dalam storan aplikasi. Selepas import berjaya, paparan peta dan pemilihan koordinat berfungsi tanpa internet.
6. Tekan pada lokasi di peta untuk memilih point. Semak koordinat dan tekan GUNA POINT INI untuk menghantarnya ke skrin utama.

Peta offline menggunakan Mapsforge. Data peta bersumberkan OpenStreetMap; paparkan atribusi © OpenStreetMap contributors dan patuhi ODbL. Ketersediaan dan ketepatan butiran jalan/tempat bergantung pada data OpenStreetMap.

## Arahan mengaktifkan Mock Location
1. Buka Android Settings > About phone dan aktifkan Developer Options mengikut arahan pengeluar telefon.
2. Buka Developer Options > Select mock location app.
3. Pilih MY GPS POINT.
4. Kembali ke aplikasi, pilih lokasi Tabika, Manual Point atau point daripada peta.
5. Semak koordinat dan tekan AKTIFKAN MOCK LOCATION.
6. Selepas ujian, tekan HENTIKAN MOCK LOCATION.

**Notis:** Apabila aktif, aplikasi lain yang meminta lokasi Android mungkin menerima koordinat simulasi. Gunakan hanya untuk ujian aplikasi yang dibenarkan. Hentikan selepas selesai.

## Ketepatan koordinat
Koordinat 10 lokasi Tabika dalam versi awal ialah anggaran kawasan dan belum disahkan sebagai pintu masuk atau titik bangunan sebenar. Sahkan dengan sumber rasmi sebelum digunakan sebagai titik rujukan.


## Online map (app v1.2)
- Online OpenStreetMap view with automatic tile loading and local tile caching when internet is available.
- Search a place or address, then drag the map pin to refine the exact point.
- The existing Mapsforge offline map remains available separately; offline map data must be imported by the user.
