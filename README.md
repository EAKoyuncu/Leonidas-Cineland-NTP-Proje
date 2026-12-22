<div align="center">
  <img src="src/main/resources/assets/logo_transparent.png" alt="Leonidas Cineland Logo" width="160" />
  <h1>🎬 Leonidas Cineland</h1>
  <p><strong>Nesne Tabanlı Programlama (OOP) — Sinema Bileti Rezervasyon & Yönetim Masaüstü Uygulaması</strong></p>

  <p>
    <img src="https://img.shields.io/badge/Java-17%2B-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white" alt="Java 17+" />
    <img src="https://img.shields.io/badge/GUI-Java%20Swing-2B579A?style=for-the-badge" alt="Java Swing" />
    <img src="https://img.shields.io/badge/Database-SQLite%20JDBC-003B57?style=for-the-badge&logo=sqlite&logoColor=white" alt="SQLite JDBC" />
    <img src="https://img.shields.io/badge/Build-Maven-C71A36?style=for-the-badge&logo=apachemaven&logoColor=white" alt="Maven" />
    <img src="https://img.shields.io/badge/i18n-TR%20%7C%20EN-1E88E5?style=for-the-badge" alt="TR / EN" />
  </p>
</div>

---

## 📖 Proje Hakkında

**Leonidas Cineland**, Java Swing ve SQLite JDBC kullanılarak Nesne Tabanlı Programlama (OOP) ilkeleri doğrultusunda geliştirilmiş modern bir sinema bileti rezervasyon ve yönetim masaüstü uygulamasıdır. Uygulama; kalıtım, polimorfizm, soyutlama, DAO/Repository mimarisi, Singleton ve Observer tasarım desenleri üzerine kuruludur.

Kullanıcı arayüzü; açılışta yer alan kırmızı kadife sinema perdesi animasyonu, sekmeler arası perde geçişleri, **Laci** ve **Efla** sahne temaları ile anlık **Türkçe / İngilizce** dil değiştirme desteği sunar.

---

## ✨ Öne Çıkan Özellikler

### 🎭 Sinema Atmosferi & Arayüz
- **Açılış Perdesi & Sekme Geçişleri:** Tıklamayla iki yana açılan kadife sahne perdesi ve sekmeler arası akıcı perde geçiş animasyonu.
- **Çift Tema Desteği:** Gece Laciverti (**Laci**) ve Koyu Mürdüm/Eflatun (**Efla**) temaları arasında tek tıkla canlı geçiş.
- **Canlı Çoklu Dil (TR / EN):** Tüm arayüz, başlıklar, butonlar ve uyarılar anlık olarak Türkçe ve İngilizce arasında değişir.

### 🍿 Müşteri Deneyimi
- **Ana Sayfa (Home):** Bilet satışları, izleyici yorumları ve kaydetmelere göre öne çıkan viral filmler vitrini; alt bölümde spot ışıklarını yakarak açılan dinamik canlı arama çubuğu.
- **Filmler (Movies):** *Vizyonda* / *Yakında* ve şehir bazlı filtreleme, anlık arama, sahne kareleri galerisi, izleyici yorumları, izleme listesine kaydetme (*Kaydet*) ve hızlı seans seçimi.
- **Salonlar (Halls):** 5 şehirdeki **9 sabit AVM lokasyonu** ve **38 salon** (`IMAX`, `VIP`, `3D`, `2D`). Açılır/kapanır sinema kartları, salon içi fotoğraf galerileri (büyütmeli lightbox), salondaki güncel seanslar ve **yalnızca o salondan bilet almış kullanıcılara açık** doğrulanmış salon değerlendirmeleri.
- **Etkileşimli Koltuk Seçimi & Atomik Satın Alma:** Kavisli perde grafiği, boş/seçili/dolu koltuk durumları, çoklu koltuk seçimi ve çifte rezervasyonu önleyen atomik SQLite transaction ile bilet oluşturma.
- **🎓 Öğrenci Belgesiyle Kayıt & %30 Öğrenci İndirimi:** Kayıt olurken öğrenci seçeneğini işaretleyen kullanıcıların öğrenci belgesi (`PDF`, `PNG`, `JPG`, `JPEG`) yüklemesi zorunludur. Doğrulanan öğrenci hesapları (`StudentUser`) tüm bilet alımlarında otomatik **%30 indirim** alır ve profil ekranından belgelerini görüntüleyebilir.
- **Hesabım (Account):** SHA-256 şifreli giriş/kayıt, hazır avatar veya bilgisayardan profil fotoğrafı yükleme, alınan biletler, yazılan film/salon yorumları ve kaydedilen filmler geçmişi.

### 🛠️ Admin Portalı (Ayrı Yönetim Arayüzü)
- **Güvenli Yönetici Girişi:** Şifre gizleme ve basılı tutarak gösterme destekli yönetici oturumu.
- **Filmler & Seanslar:** Poster yükleyerek yeni film ekleme, film sahne kareleri galerisi yönetimi, şehir/sinema/salon/tarih/saat/fiyat bazlı seans planlama.
- **Sinemalar & Salonlar:** 5 şehirdeki 9 sabit sinema lokasyonunu görüntüleme, yeni salon ekleme/silme ve salon içi fotoğraf galerisi yönetimi.
- **Biletler & Dolu Koltuklar:** Canlı KPI kartları (satılan bilet, toplam gelir, aktif seans, kayıtlı film), seans bazlı interaktif koltuk doluluk haritası (dolu koltuğa tıklayarak bileti kimin, hangi fiyatla ve öğrenci indirimiyle aldığını görme) ve tüm SQL satış tablosu.

---

## 🎨 Tasarım & Temalar

| Açılış Perdesi | Laci Teması | Efla Teması |
| :---: | :---: | :---: |
| <img src="Graphics/Giri%C5%9F.png" alt="Açılış Perdesi" width="260" /> | <img src="Graphics/Laci.png" alt="Laci Teması" width="260" /> | <img src="Graphics/Efla.png" alt="Efla Teması" width="260" /> |

---

## 🏛️ Sinema Lokasyonları (5 Şehir • 9 AVM)

| Şehir | Sinema Lokasyonları |
| :--- | :--- |
| **İstanbul** | Leonidas Cineland İstanbul Akasya AVM • Leonidas Cineland İstanbul Pelican Mall AVM |
| **Ankara** | Leonidas Cineland Ankara ANKAmall AVM • Leonidas Cineland Ankara Armada AVM |
| **Kocaeli** | Leonidas Cineland Kocaeli Arastapark AVM • Leonidas Cineland Kocaeli Derince Kipa AVM |
| **Bolu** | Leonidas Cineland Bolu Cadde AVM • Leonidas Cineland Bolu 14 Burda AVM |
| **Ardahan** | Leonidas Cineland Ardahan Suskap AVM *(Özel VIP Salon — yalnızca `2033` gösterimi)* |

---

## 🔑 Hazır Test Hesapları

Veritabanı (`data/leonidas_cineland.db`) örnek filmler, seanslar, öğrenci belgeleri ve biletlerle hazır olarak gelir:

| Rol / Tip | Kullanıcı Adı | Şifre | Açıklama |
| :--- | :--- | :--- | :--- |
| **Admin** | `admin` | `admin123` | Sistem Yöneticisi (Admin Portalı erişimi) |
| **🎓 Öğrenci (%30 İndirim)** | `elif` | `123456` | Öğrenci belgesi onaylı — `can` ile yan yana %30 indirimli biletler |
| **🎓 Öğrenci (%30 İndirim)** | `can` | `123456` | Öğrenci belgesi onaylı — `elif` ile yan yana %30 indirimli biletler |
| **Standart Üye** | `selin` / `burak` / `deniz` | `123456` | Ardahan hariç 8 AVM'den rastgele biletli üyeler |
| **Demo Üye** | `ali` / `zeynep` / `mert` | `123456` | Standart demo kullanıcı hesapları |

---

## 🚀 Kurulum ve Çalıştırma

### Gereksinimler
- **Java 17** veya üzeri (JDK)
- **Apache Maven 3.8+** *(veya IntelliJ IDEA / Eclipse / VS Code ile `pom.xml` üzerinden doğrudan açılabilir)*

### 1. Projeyi Klonla
```bash
git clone https://github.com/<KULLANICI_ADIN>/<REPO_ADIN>.git
cd <REPO_ADIN>
```

### 2. Uygulamayı Başlat
- **Windows:** `run.bat` dosyasına çift tıkla veya terminalden:
  ```powershell
  mvn compile exec:java
  ```
- **Linux / macOS:**
  ```bash
  chmod +x run.sh
  ./run.sh
  ```

---

## 🏗️ OOP & Veritabanı Mimarisi

- **Kalıtım & Polimorfizm:**
  - `AbstractUser` → `AdminUser`, `CustomerUser` → `StudentUser` (`getTicketDiscountRate()`, `calculateTicketPrice()`, `getRoleBadgeKey()`, `canAccessAdminPanel()`).
  - `ThemedPanel` → Tüm kullanıcı ve yönetici ekranları.
- **Soyutlama & Generic DAO / Repository:**
  - `Repository<T, ID>` arayüzü ve 11 SQL DAO sınıfı (`UserDAO`, `MovieDAO`, `MoviePhotoDAO`, `CinemaDAO`, `HallDAO`, `HallPhotoDAO`, `HallReviewDAO`, `ShowtimeDAO`, `TicketDAO`, `ReviewDAO`, `SavedMovieDAO`).
- **Tasarım Desenleri:**
  - **Singleton:** `DatabaseManager`, `SessionManager`, `ThemeManager`, `LocalizationManager`.
  - **Observer:** `SessionListener`, `ThemeListener`, `LanguageListener` ile anlık oturum, tema ve dil güncellemeleri.
- **İlişkisel SQL Şeması (`sql/schema.sql`):**
  - 11 tablo (`users`, `movies`, `cinemas`, `halls`, `showtimes`, `tickets`, `reviews`, `saved_movies`, `hall_photos`, `movie_photos`, `hall_reviews`), `FOREIGN KEY ... ON DELETE CASCADE`, `UNIQUE(showtime_id, seat_row, seat_col)` çifte rezervasyon koruması ve sorgu indeksleri.

---

## 📁 Proje Yapısı

```text
Leonidas Cineland/
├── data/                        # SQLite veritabanı, film afişleri, öğrenci belgeleri, tercihler
├── Graphics/                    # Logo, açılış perdesi ve tema referans görselleri
├── sql/schema.sql               # İlişkisel SQLite veritabanı şeması
├── src/main/
│   ├── java/com/leonidascineland/
│   │   ├── db/                  # DatabaseManager, Repository & DAO sınıfları
│   │   ├── i18n/                # Türkçe / İngilizce yerelleştirme (LocalizationManager)
│   │   ├── model/               # OOP varlık sınıfları (AbstractUser, StudentUser, Movie, Ticket...)
│   │   ├── service/             # SessionManager & SHA-256 PasswordUtil
│   │   ├── theme/               # Laci & Efla tema yönetimi
│   │   ├── ui/                  # MainFrame, perde animasyonları, kullanıcı & admin ekranları
│   │   └── util/                # ImageUtil (görsel önbellekleme & dosya yükleme)
│   └── resources/               # Uygulama içi görseller, salon fotoğrafları ve SQL şeması
├── pom.xml                      # Maven yapılandırması (Java 17 + sqlite-jdbc)
├── run.bat / run.sh             # Hızlı başlatma betikleri
└── README.md
```
