# Leonidas Cineland — Sinema Bileti & Yönetim Masaüstü Uygulaması

Nesne Tabanlı Programlama (OOP) dersi için **Java (Swing GUI)** + **SQLite (JDBC SQL Veritabanı)** ile geliştirilmiş tam kapsamlı masaüstü sinema uygulaması.

## Özellikler

### Açılış Perdesi (`Giriş.png`)
- Uygulama açıldığında kullanıcıyı kapalı kırmızı kadife sahne perdesi ve **Leonidas Cineland** logosu karşılar.
- Perdeye tıklandığında perde akıcı bir animasyonla iki yana açılarak **Home** ekranına geçer.

### Kullanıcı Arayüzü (4 Ana Bölüm)
1. **Home (Ana Sayfa)**: SQL veritabanındaki bilet satışları, izleyici yorumları ve kaydetme sayılarına göre hesaplanan en viral / en çok etkileşim alan filmleri büyük vitrin kartlarıyla öne çıkarır.
2. **Movies (Filmler)**:
   - *Vizyonda* ve *Yakında* filtreleri, şehir filtresi ve anlık arama.
   - Hangi şehirde, hangi sinemada, hangi salonda ve saatte boş koltuk olduğunu canlı gösterir.
   - Klasik sinema koltuk haritası (`A1–G10`) ile çoklu koltuk seçimi ve atomik SQL bilet satın alma.
   - Filmler hakkında yıldızlı yorum yazma ve *Kaydet* (izleme listesi) özelliği.
3. **Account (Hesabım)**:
   - Oturum açma & yeni hesap oluşturma (SHA-256 şifreleme).
   - İsim düzenleme ve profil fotoğrafı değiştirme (hazır avatarlar veya bilgisayardan fotoğraf yükleme).
   - Aldığım biletler geçmişi, yazdığım yorumlar ve kaydettiğim filmler.
4. **Settings (Ayarlar)**:
   - Anlık **Türkçe / English** dil geçişi.
   - **Laci** (`Laci.png`) ve **Efla** (`Efla.png`) sahne temaları arasında canlı geçiş.

### Admin Portalı (Ayrı Yönetim Arayüzü)
- **Filmler & Seanslar**: Yeni film ekleme (poster fotoğrafı yükleme, tür, süre, vizyon durumu, viral öne çıkarma) ve filmler için şehir / sinema / salon / tarih / saat / fiyat planlama.
- **Sinemalar & Salonlar**: Şehir bazlı yeni sinema lokasyonları ve bu sinemalara bağlı salonlar (`IMAX`, `VIP`, `3D`, `2D`, sıra × sütun kapasitesi) tanımlama.
- **Biletler & Dolu Koltuklar**: Canlı gelir/bilet istatistikleri, interaktif salon doluluk haritası (dolu koltuğa tıklayarak bileti kimin aldığını görme) ve tüm SQL bilet satışları tablosu.

## Demo Hesapları
- **Admin**: `admin` / `admin123`
- **Kullanıcı**: `ali` / `123456` (veya `zeynep` / `123456`, `mert` / `123456`)

## Kurulum ve Çalıştırma
Gereksinimler: **Java 17+** ve **Maven** (veya IntelliJ IDEA / NetBeans / Eclipse ile doğrudan `pom.xml` dosyasını açabilirsiniz).

```bash
mvn compile exec:java
```
veya:
- **Linux / macOS**: `./run.sh`
- **Windows**: `run.bat`

## OOP & Veritabanı Mimarisi
- **Kalıtım & Çok Biçimlilik**: `AbstractUser` → `CustomerUser`, `AdminUser`; `ThemedPanel` → tüm ekranlar.
- **Soyutlama & Generic DAO**: `Repository<T, ID>` arayüzü ve `UserDAO`, `MovieDAO`, `CinemaDAO`, `HallDAO`, `ShowtimeDAO`, `TicketDAO`, `ReviewDAO`, `SavedMovieDAO`.
- **Tasarım Desenleri**: Singleton (`DatabaseManager`, `ThemeManager`, `LocalizationManager`, `SessionManager`) & Observer (`ThemeListener`, `LanguageListener`, `SessionListener`).
- **SQL Şeması**: `sql/schema.sql` (Foreign Key kısıtlamaları, `UNIQUE(showtime_id, seat_row, seat_col)` çifte rezervasyon koruması, indexler).
