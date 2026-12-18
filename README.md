# Muqqo Client 0.13.1 (Minecraft 26.4, Fabric)

Tek mod içinde: bilgi HUD'ı, PvP araçları, sayaçlar, önizlemeler, performans ayarları ve tamamen özelleştirilebilir neon menü.

Durum: henüz oyunda tam olarak denenmedi.

## Özellikler

**Menü ve görünüm**
- Neon tarzı ayar menüsü (Sağ Shift), sekmeli, her şeyin rengi değiştirilebilir
- Renk seçici: RGB çarkı, parlaklık, saydamlık çubuğu, hex kutusu, hazır renkler
- Menü renkleri HUD renklerinden ayrı ayarlanır
- Tema kütüphanesi: 100 hazır tema, arama, kendi renk ayarını isimle kaydetme/silme
- Tüm tuşlar oyunun Tuş Atamaları ekranında (komut yazmak gerekmez)

**Tuşlar ve tarif menüsü**
- Menüdeki "Tuşlar" sekmesinden her eylem için en fazla 3 tuşluk kısayol atanır (örn. Ctrl + Shift + 0); atanmazsa oyunun Tuş Atamaları'ndaki tuş geçerlidir
- Tarif menüsü: envanterde bir eşyanın üstündeyken tuşa basınca envanterin yanında panel açılır; eşya arama (yakın isimler dahil), tarifleri gezme, malzemeye tıklayınca onun tarifine geçme, sağ üstteki × ile kapatma
- Tek oyunculuda tüm tarifler, çok oyunculuda tarif kitabında açık olanlar görünür

**HUD düzenleme**
- Menü tam ekran; "HUD düzenle" sekmesi (veya Genel'deki düğme) HUD'u oyunun üstünde açar, her öğeyi sürükleyerek taşırsın
- Sağ tık menüsü: Seç, Kilitle / Kilidi aç, Birleştir (2+ öğe seçiliyse), Ayır
- Kilitli öğe sürüklenemez ve menüdeki konum kaydırıcılarıyla da değişmez
- Bilgi satırlarının (FPS, koordinat, saat, oyun saati, yön, açı, CPS) her birinde "Ayrı dursun" ayarı vardır (varsayılan kapalı); açınca satır sol üstteki toplu kutudan çıkar ve ayrı taşınır

**Bilgi HUD'ı**
- FPS, koordinat, bakılan yön ve açı (yaw/pitch), gerçek saat, oyun saati, CPS (sol/sağ/toplam)
- Pusula çubuğu
- Her öğenin yeri ve rengi ayarlanır

**PvP**
- PvP HUD: zırh ve dayanıklılıkları, ikincil el eşyası, iksir etkileri (isim / simge / ikisi)
- PvP modu: tek tuşla FPS odaklı ayarlar (sallanma, ekran efektleri kapanır)

**Diller**
- 10 dil: Türkçe, English, Deutsch, Français, Español, Português, Русский, Italiano, 日本語, 中文
- Genel sekmesindeki "Dil" ayarından seçilir; "Otomatik" oyunun diline uyar (desteklenmiyorsa İngilizce)
- 100 hazır temanın adları çevrilmez

**Sayaçlar**
- Eşya sayacı: seçtiğin eşyaların envanterdeki sayısı (toplam / stack + artan / ikisi)
- Yaratıcı mod envanteri gibi eşya seçici, yakın isimlerle arama
- Pot sayacı (fırlatılabilir veya tüm iksirler); "Her iksiri ayrı say" ile her iksir türü ayrı sayılır, "Süre/seviye farklıysa ayrı say" ile seviye ve süre farkı da ayrılır; sayılacak iksirler seçilebilir (boşsa hepsi)
- Totem sayacı: XP barının üstünde, kalp ve açlık barının arasında; totem görseli açılıp kapanabilir
- Her sayaç için "shulker kutularındakiler dahil mi" ayarı

**Önizlemeler (Shulker Box Tooltip, Map Tooltip, AppleSkin benzeri)**
- Shulker içeriği ızgara olarak, sayı biçimi seçilebilir
- Harita önizlemesi
- Doygunluk çubuğu ve eldeki yemeğin vereceği açlık/doygunluk/can önizlemesi
- Gerçek AppleSkin, Shulker Box Tooltip veya Map Tooltip yüklüyse mod kendi karşılığını devre dışı bırakır

**Performans**
- Kalite / Dengeli / Performans ön ayarları (görüş mesafesi vb.)
- Oyun arkadayken FPS sınırı

**Kaynak paketleri**
- Modrinth'ten paket arama ve indirme

Henüz yok: 3D Skin Layers.

## Jar nasıl alınır (GitHub, bilgisayara kurulum gerekmez)
1. github.com'da depo aç ve bu klasörün içindekileri yükle (.github klasörü dahil).
2. Actions sekmesi > build > bitince "muqqo-client" dosyasını indir.
   Hata verirse kırmızı adımın çıktısını geliştiriciye gönder.
3. Zip içindeki jar'ı Fabric API ile birlikte mods klasörüne koy.

"Derleme" = kaynak kodun (yazılı Java dosyaları) oyunun çalıştırabileceği jar dosyasına çevrilmesi. GitHub Actions bunu senin yerine yapar.

Kendi bilgisayarında: JDK 25 ve Gradle ile `gradle build` (çıktı: build/libs).
