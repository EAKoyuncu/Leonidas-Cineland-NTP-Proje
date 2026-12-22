package com.leonidascineland.i18n;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.*;

/**
 * Singleton LocalizationManager providing complete live Turkish (TR) & English (EN) translations.
 */
public final class LocalizationManager {
    private static final String PREFS_FILE = "data/app_prefs.properties";
    private static LocalizationManager instance;
    private Language currentLanguage = Language.TR;
    private final List<LanguageListener> listeners = new ArrayList<>();
    private final Map<String, String> tr = new HashMap<>();
    private final Map<String, String> en = new HashMap<>();

    private LocalizationManager() {
        initStrings();
        loadSavedLanguage();
    }

    public static synchronized LocalizationManager getInstance() {
        if (instance == null) {
            instance = new LocalizationManager();
        }
        return instance;
    }

    public Language getLanguage() {
        return currentLanguage;
    }

    public void setLanguage(Language lang) {
        if (lang == null || lang == this.currentLanguage) return;
        this.currentLanguage = lang;
        saveLanguage();
        for (LanguageListener l : new ArrayList<>(listeners)) {
            l.onLanguageChanged(lang);
        }
    }

    public String get(String key) {
        Map<String, String> map = (currentLanguage == Language.TR) ? tr : en;
        return map.getOrDefault(key, key);
    }

    public void addListener(LanguageListener listener) {
        if (!listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    public void removeListener(LanguageListener listener) {
        listeners.remove(listener);
    }

    private void put(String key, String trVal, String enVal) {
        tr.put(key, trVal);
        en.put(key, enVal);
    }

    private void initStrings() {
        // Brand & Splash
        put("app.title", "Leonidas Cineland", "Leonidas Cineland");
        put("splash.subtitle", "SİNEMANIN DESTANSI ADRESİ", "THE EPIC HOME OF CINEMA");
        put("splash.click", "Perdeyi Açmak İçin Tıklayın", "Click the Curtain to Enter");

        // Navigation
        put("nav.home", "Ana Sayfa", "Home");
        put("nav.movies", "Filmler", "Movies");
        put("nav.halls", "Salonlar", "Halls");
        put("nav.account", "Hesabım", "Account");
        put("nav.settings", "Ayarlar", "Settings");
        put("nav.admin", "Admin Paneli", "Admin Panel");
        put("nav.backToUser", "Kullanıcı Arayüzü", "User Interface");

        // Roles
        put("role.user", "Sinema Üyesi", "Cinema Member");
        put("role.student", "Öğrenci Üye (%30 İndirim)", "Student Member (30% Off)");
        put("role.admin", "Sistem Yöneticisi", "System Administrator");

        // Home Screen
        put("home.heroBadge", "HAFTANIN VİRAL FİLMİ", "VIRAL SPOTLIGHT");
        put("home.viralTitle", "Viral & En Çok Etkileşim Alan Filmler", "Viral & Most Interacted Movies");
        put("home.viralSubtitle", "Bilet satışları, izleyici yorumları ve kaydetmelere göre en popüler filmler", "Top trending movies ranked by ticket bookings, reviews, and watchlist saves");
        put("home.buyTicket", "Bilet Al", "Buy Ticket");
        put("home.details", "İncele & Yorumlar", "Details & Reviews");
        put("home.save", "Kaydet", "Save");
        put("home.saved", "Kaydedildi", "Saved");
        put("home.tickets", "Bilet", "Tickets");
        put("home.reviews", "Yorum", "Reviews");
        put("home.saves", "Kayıt", "Saves");
        put("home.minutes", "dk", "min");
        put("home.searchTooltip", "Film, tür veya konu ara", "Search movies, genres, or topics");
        put("home.searchPlaceholder", "Film adı, tür veya konu ara...", "Search movie title, genre, or keyword...");
        put("home.searchResultsTitle", "Arama Sonuçları", "Search Results");
        put("home.searchNoResults", "Aramanızla eşleşen film bulunamadı.", "No movies matched your search.");
        put("home.searchCloseTooltip", "Aramayı kapat (ESC)", "Close search (ESC)");

        // Movies Screen
        put("movies.title", "Vizyondaki ve Yakında Gelecek Filmler", "Now Showing & Coming Soon");
        put("movies.all", "Tümü", "All");
        put("movies.nowShowing", "Vizyonda", "Now Showing");
        put("movies.comingSoon", "Yakında", "Coming Soon");
        put("movies.searchPlaceholder", "Film adı veya tür ara...", "Search movie title or genre...");
        put("movies.allCities", "Tüm Şehirler", "All Cities");
        put("movies.cityFilter", "Şehir:", "City:");
        put("movies.noMovies", "Kriterlere uygun film bulunamadı.", "No movies match your criteria.");
        put("movies.showtimes", "Uygun Seanslar", "Available Showtimes");
        put("movies.noShowtimes", "Seçilen filtre için henüz planlanmış seans yok.", "No showtimes scheduled for this filter yet.");
        put("movies.seatsLeft", "Boş Koltuk", "Seats Left");
        put("movies.soldOut", "DOLU", "SOLD OUT");
        put("movies.selectSeats", "Koltuk Seç", "Select Seats");
        put("movies.releaseDate", "Vizyon Tarihi", "Release Date");
        put("movies.comingSoonNotice", "Bu film yakında vizyona girecek! Kaydederek takip edebilirsiniz.", "This movie is coming soon! Save it to your watchlist.");

        // Seat Selection Dialog
        put("seat.title", "Koltuk Seçimi & Bilet Satın Alma", "Seat Selection & Ticket Purchase");
        put("seat.screen", "PERDE / EKRAN", "CINEMA SCREEN");
        put("seat.available", "Boş", "Available");
        put("seat.selected", "Seçili", "Selected");
        put("seat.occupied", "Dolu", "Occupied");
        put("seat.selectedList", "Seçilen Koltuklar:", "Selected Seats:");
        put("seat.none", "Henüz seçilmedi", "None selected");
        put("seat.total", "Toplam Tutar:", "Total Price:");
        put("seat.studentDiscountApplied", "🎓 %30 Öğrenci İndirimi Uygulandı", "🎓 30% Student Discount Applied");
        put("seat.regularPrice", "Normal:", "Regular:");
        put("seat.studentBadgeShort", "🎓 %30 Öğrenci", "🎓 30% Student");
        put("seat.confirm", "Satın Alımı Onayla", "Confirm Purchase");
        put("seat.cancel", "İptal", "Cancel");
        put("seat.loginRequired", "Bilet satın almak için lütfen önce Hesabım sekmesinden giriş yapın.", "Please sign in from the Account tab to purchase tickets.");
        put("seat.selectAtLeastOne", "Lütfen en az bir boş koltuk seçin.", "Please select at least one available seat.");
        put("seat.successTitle", "Bilet Satın Alındı!", "Tickets Purchased!");
        put("seat.successMsg", "Biletleriniz başarıyla oluşturuldu ve Hesabım > Biletlerim bölümüne eklendi.", "Your tickets were confirmed and saved under Account > My Tickets.");

        // Movie Detail & Reviews
        put("detail.title", "Film Detayları", "Movie Details");
        put("detail.synopsis", "Film Özeti", "Synopsis");
        put("detail.showtimesTab", "Seanslar & Bilet Al", "Showtimes & Tickets");
        put("detail.stillsTab", "Filmden Kareler", "Scene Stills");
        put("detail.reviewsTab", "İzleyici Yorumları", "Audience Reviews");
        put("detail.noStills", "Bu film için henüz sahne karesi eklenmemiş.", "No scene stills have been uploaded for this movie yet.");
        put("detail.clickToEnlarge", "Büyütmek için fotoğrafa tıklayın", "Click any photo to view full size");

        // Halls & Cinemas Screen
        put("halls.title", "Sinemalar & Salonlar", "Cinemas & Halls");
        put("halls.subtitle", "Tüm şehirlerdeki sabit sinema lokasyonlarımızı keşfedin — salonlarını görmek için bir sinemaya tıklayın.", "Explore our fixed cinema complexes across cities — click any cinema to expand its halls.");
        put("halls.showHalls", "Salonları Gör ▾", "Show Halls ▾");
        put("halls.hideHalls", "Gizle ▴", "Hide ▴");
        put("halls.hallCount", "Salon", "Halls");
        put("halls.seats", "Koltuk", "Seats");
        put("halls.photos", "Fotoğraf", "Photos");
        put("halls.reviews", "Yorum", "Reviews");
        put("halls.visitedBadge", "Gittiğim Salon", "Visited Hall");
        put("halls.playingNow", "Gösterimdeki Filmler:", "Now Playing:");
        put("halls.noMoviesInHall", "Bu salonda henüz planlanmış seans yok.", "No showtimes scheduled in this hall yet.");
        put("halls.inspectBtn", "Salon Detayı →", "Hall Details →");
        put("halls.noCinemas", "Seçilen şehirde sinema bulunamadı.", "No cinemas found in this city.");
        put("halls.detailTitle", "Salon Detayı", "Hall Details");
        put("halls.photosTab", "Salon İçi Fotoğraflar", "Interior Photos");
        put("halls.moviesTab", "Salondaki Filmler & Seanslar", "Movies & Showtimes");
        put("halls.reviewsTab", "Salon Yorumları", "Hall Reviews");
        put("halls.noPhotos", "Bu salon için henüz iç mekan fotoğrafı eklenmemiş.", "No interior photos have been added for this hall yet.");
        put("halls.writeReview", "Salon Hakkında Yorum Yaz", "Write a Hall Review");
        put("halls.reviewVisitRequired", "Bu salon hakkında yorum yapabilmek için daha önce bu salonda bilet almış olmanız gerekmektedir.", "You must have previously purchased a ticket in this hall to post a hall review.");
        put("halls.reviewLoginRequired", "Salon yorumu yapabilmek için lütfen önce giriş yapın.", "Please sign in to write a review for halls you have visited.");
        put("halls.reviewVerified", "Bu salonda biletiniz doğrulandı — deneyiminizi paylaşabilirsiniz!", "Your visit to this hall is verified — share your experience!");
        put("halls.reviewAdded", "Salon yorumunuz başarıyla eklendi!", "Your hall review has been posted!");
        put("halls.noReviews", "Bu salon için henüz yorum yapılmamış.", "No reviews for this hall yet.");
        put("halls.noRatingYet", "Puan yok", "No rating");

        // Admin Fixed Cinemas & Galleries
        put("admin.fixedCinemasTitle", "Sabit Sinema Lokasyonları", "Fixed Cinema Locations");
        put("admin.fixedCinemasNotice", "5 şehirdeki 9 sinema lokasyonu sabittir; sinema ekleme veya silme işlemi kilitlidir.", "All 9 cinema complexes across 5 cities are fixed; adding or deleting cinemas is locked.");
        put("admin.hallPhotosSection", "Salon İçi Fotoğraflar", "Hall Interior Photos");
        put("admin.addHallPhotoBtn", "Salondan Fotoğraf Ekle...", "Add Hall Photo...");
        put("admin.deletePhotoBtn", "Fotoğrafı Sil", "Delete Photo");
        put("admin.photoCaptionPrompt", "Fotoğraf açıklaması (isteğe bağlı, örn. IMAX Perde / VIP Koltuklar):", "Photo caption (optional, e.g. IMAX Screen / VIP Seats):");
        put("admin.hallPhotoAdded", "Salon fotoğrafı başarıyla eklendi!", "Hall photo added successfully!");
        put("admin.movieStillsSection", "Filmden Kareler (Sahne Fotoğrafları)", "Movie Scene Stills");
        put("admin.addMovieStillBtn", "Filmden Kare Ekle...", "Add Scene Still...");
        put("admin.movieStillAdded", "Film karesi başarıyla eklendi!", "Movie scene still added successfully!");
        put("admin.selectMovieFirst", "Lütfen önce tablodan bir film seçin.", "Please select a movie from the table first.");
        put("admin.selectHallFirst", "Lütfen önce bir salon seçin.", "Please select a hall first.");
        put("col.hallsCount", "Salonlar", "Halls");
        put("col.totalSeats", "Toplam Koltuk", "Total Seats");
        put("col.photos", "Fotoğraf", "Photos");
        put("detail.writeReview", "Yorum Yaz", "Write a Review");
        put("detail.rating", "Puanınız:", "Your Rating:");
        put("detail.commentPlaceholder", "Film hakkındaki düşüncelerinizi paylaşın...", "Share your thoughts about this movie...");
        put("detail.submitReview", "Yorumu Gönder", "Post Review");
        put("detail.loginToReview", "Yorum yapmak için oturum açmanız gerekmektedir.", "Please sign in to post a review.");
        put("detail.loginToSave", "Filmi kaydetmek için oturum açmanız gerekmektedir.", "Please sign in to save movies.");
        put("detail.emptyComment", "Lütfen bir yorum metni yazın.", "Please enter a review comment.");
        put("detail.reviewAdded", "Yorumunuz başarıyla eklendi!", "Your review has been posted!");
        put("detail.noReviews", "Henüz yorum yapılmamış. İlk yorumu siz yazın!", "No reviews yet. Be the first to review!");

        // Account Screen
        put("account.loginTitle", "Leonidas Cineland'a Giriş Yap", "Sign In to Leonidas Cineland");
        put("account.registerTitle", "Yeni Hesap Oluştur", "Create New Account");
        put("account.username", "Kullanıcı Adı", "Username");
        put("account.usernameOrEmail", "Kullanıcı Adı veya E-posta", "Username or Email");
        put("account.fullName", "Ad Soyad", "Full Name");
        put("account.email", "E-posta", "Email");
        put("account.password", "Şifre", "Password");
        put("account.loginBtn", "Giriş Yap", "Sign In");
        put("account.registerBtn", "Kayıt Ol", "Register");
        put("account.logoutBtn", "Çıkış Yap", "Sign Out");
        put("account.demoHint", "Demo Üye: ali / 123456   |   Öğrenci: elif / 123456   |   Admin: admin / admin123", "Demo User: ali / 123456   |   Student: elif / 123456   |   Admin: admin / admin123");
        put("account.studentCheckbox", "🎓 Öğrenciyim (%30 İndirim — Öğrenci Belgesi Zorunlu)", "🎓 I am a Student (30% Off — Student Certificate Required)");
        put("account.uploadStudentDoc", "📄 Öğrenci Belgesi Yükle...", "📄 Upload Student Certificate...");
        put("account.studentDocNone", "Öğrenci belgesi seçilmedi (PDF, PNG, JPG)", "No student certificate selected (PDF, PNG, JPG)");
        put("account.studentDocSelected", "Seçilen Belge:", "Selected Document:");
        put("account.studentDocRequired", "Öğrenci indirimi (%30) alabilmek için kayıt olurken öğrenci belgenizi yüklemeniz gerekmektedir!", "You must upload a student certificate during registration to receive the 30% student discount!");
        put("account.studentDocLabel", "Öğrenci Belgesi:", "Student Certificate:");
        put("account.viewStudentDoc", "Belgeyi Görüntüle", "View Document");
        put("account.studentStatusActive", "🎓 Öğrenci İndirimi Aktif (%30)", "🎓 Student Discount Active (30% Off)");
        put("account.registerStudentSuccess", "Öğrenci hesabınız doğrulandı! Tüm biletlerde %30 öğrenci indiriminiz aktif.", "Your student account is verified! Your 30% student discount is now active on all tickets.");
        put("account.loginError", "Kullanıcı adı veya şifre hatalı!", "Invalid username or password!");
        put("account.fillFields", "Lütfen tüm alanları doldurun.", "Please fill in all fields.");
        put("account.userExists", "Bu kullanıcı adı veya e-posta zaten kayıtlı.", "Username or email already exists.");
        put("account.registerSuccess", "Kayıt başarılı! Hoş geldiniz.", "Registration successful! Welcome.");
        put("account.profileTab", "Profili Düzenle", "Edit Profile");
        put("account.ticketsTab", "Aldığım Biletler", "My Tickets");
        put("account.reviewsTab", "Yorumlarım", "My Reviews");
        put("account.savedTab", "Kaydettiğim Filmler", "Saved Movies");
        put("account.saveProfile", "Profili Güncelle", "Update Profile");
        put("account.choosePhoto", "Bilgisayardan Fotoğraf Seç", "Upload Photo from PC");
        put("account.presetAvatars", "Hazır Avatarlar:", "Preset Avatars:");
        put("account.profileUpdated", "Profil bilgileriniz güncellendi!", "Your profile has been updated!");
        put("account.noTickets", "Henüz satın alınmış biletiniz bulunmuyor.", "You haven't purchased any tickets yet.");
        put("account.noUserReviews", "Henüz hiçbir filme yorum yapmadınız.", "You haven't reviewed any movies yet.");
        put("account.noSaved", "Kaydettiğiniz film bulunmuyor.", "You haven't saved any movies yet.");
        put("account.removeSaved", "Kaldır", "Remove");

        // Settings Screen
        put("settings.title", "Uygulama Ayarları", "Application Settings");
        put("settings.languageSection", "Dil Seçimi / Language", "Language Selection");
        put("settings.languageDesc", "Uygulama arayüzünü anında Türkçe veya İngilizce olarak değiştirin.", "Switch the application interface instantly between Turkish and English.");
        put("settings.themeSection", "Tema Seçimi", "Theme Selection");
        put("settings.themeDesc", "Leonidas Cineland sahnesini Laci veya Efla temasıyla kişiselleştirin.", "Personalize the Leonidas Cineland stage with Laci or Efla themes.");
        put("settings.laciDesc", "Gece Laciverti & Koyu Kadife Sahne Teması", "Midnight Navy & Dark Velvet Stage Theme");
        put("settings.eflaDesc", "Koyu Mürdüm & Gece Eflatunu Sahne Teması", "Deep Aubergine & Midnight Plum Stage Theme");
        put("settings.active", "AKTİF", "ACTIVE");
        put("settings.apply", "Temayı Seç", "Select Theme");

        // Admin Login & Dashboard
        put("admin.loginTitle", "Admin Portalı Girişi", "Admin Portal Sign In");
        put("admin.loginDesc", "Yönetim paneline erişmek için yönetici hesabınızla giriş yapın.", "Sign in with an administrator account to access the management panel.");
        put("admin.holdToReveal", "Şifreyi görmek için basılı tutun", "Hold to reveal password");
        put("admin.notAdmin", "Bu hesabın yönetici yetkisi bulunmuyor.", "This account does not have administrator privileges.");
        put("admin.title", "Leonidas Cineland — Yönetim Paneli", "Leonidas Cineland — Admin Dashboard");
        put("admin.tabMovies", "Filmler & Seanslar", "Movies & Showtimes");
        put("admin.tabCinemas", "Sinemalar & Salonlar", "Cinemas & Halls");
        put("admin.tabOccupancy", "Biletler & Dolu Koltuklar", "Bookings & Seat Occupancy");

        // Admin Movies & Showtimes
        put("admin.addMovie", "Yeni Film Ekle", "Add New Movie");
        put("admin.movieTitle", "Film Adı:", "Movie Title:");
        put("admin.movieGenre", "Tür:", "Genre:");
        put("admin.movieDuration", "Süre (dk):", "Duration (min):");
        put("admin.movieRelease", "Vizyon Tarihi (YYYY-AA-GG):", "Release Date (YYYY-MM-DD):");
        put("admin.movieStatus", "Durum:", "Status:");
        put("admin.movieRating", "Başlangıç Puanı (1-10):", "Base Rating (1-10):");
        put("admin.movieViral", "Viral / Ana Sayfada Öne Çıkar", "Viral / Highlight on Home");
        put("admin.movieDesc", "Açıklama:", "Synopsis:");
        put("admin.moviePoster", "Film Afişi / Fotoğrafı:", "Movie Poster Photo:");
        put("admin.browsePoster", "Fotoğraf Seç...", "Browse Photo...");
        put("admin.saveMovieBtn", "Filmi Veritabanına Kaydet", "Save Movie to Database");
        put("admin.deleteMovieBtn", "Seçili Filmi Sil", "Delete Selected Movie");
        put("admin.addShowtime", "Seans Planla (Şehir / Salon / Saat)", "Schedule Showtime (City / Hall / Time)");
        put("admin.selectMovie", "Film:", "Movie:");
        put("admin.selectCity", "Şehir:", "City:");
        put("admin.selectHall", "Sinema & Salon:", "Cinema & Hall:");
        put("admin.showDate", "Tarih (YYYY-AA-GG):", "Date (YYYY-MM-DD):");
        put("admin.showTime", "Saat (SS:DD):", "Time (HH:MM):");
        put("admin.ticketPrice", "Bilet Fiyatı (₺):", "Ticket Price (₺):");
        put("admin.saveShowtimeBtn", "Seans Ekle", "Add Showtime");
        put("admin.deleteShowtimeBtn", "Seçili Seansı Sil", "Delete Showtime");
        put("admin.movieSaved", "Film başarıyla eklendi!", "Movie added successfully!");
        put("admin.showtimeSaved", "Seans başarıyla eklendi!", "Showtime added successfully!");

        // Admin Cinemas & Halls
        put("admin.addCinema", "Yeni Sinema Lokasyonu Ekle", "Add New Cinema Complex");
        put("admin.cinemaName", "Sinema Adı:", "Cinema Name:");
        put("admin.cinemaCity", "Şehir:", "City:");
        put("admin.cinemaAddress", "Adres:", "Address:");
        put("admin.saveCinemaBtn", "Sinema Ekle", "Add Cinema");
        put("admin.deleteCinemaBtn", "Seçili Sinemayı Sil", "Delete Cinema");
        put("admin.addHall", "Sinemaya Yeni Salon Ekle", "Add Hall to Cinema");
        put("admin.selectCinema", "Sinema:", "Cinema:");
        put("admin.hallName", "Salon Adı:", "Hall Name:");
        put("admin.hallType", "Salon Tipi:", "Hall Type:");
        put("admin.hallRows", "Sıra Sayısı:", "Rows:");
        put("admin.hallCols", "Sütun Sayısı:", "Columns:");
        put("admin.saveHallBtn", "Salon Ekle", "Add Hall");
        put("admin.deleteHallBtn", "Seçili Salonu Sil", "Delete Hall");
        put("admin.cinemaSaved", "Sinema başarıyla eklendi!", "Cinema added successfully!");
        put("admin.hallSaved", "Salon başarıyla eklendi!", "Hall added successfully!");

        // Admin Occupancy & Bookings
        put("admin.kpiTickets", "Satılan Bilet", "Tickets Sold");
        put("admin.kpiRevenue", "Toplam Gelir", "Total Revenue");
        put("admin.kpiShowtimes", "Aktif Seans", "Active Showtimes");
        put("admin.kpiMovies", "Kayıtlı Film", "Total Movies");
        put("admin.inspectShowtime", "Seans Doluluk Haritası Seçin:", "Inspect Showtime Seat Map:");
        put("admin.seatOwnerHint", "Dolu koltuklara tıklayarak bileti kimin aldığını görün.", "Click any occupied seat to view who purchased it.");
        put("admin.allBookings", "Tüm Bilet Satışları (SQL Veritabanı)", "All Ticket Bookings (SQL Database)");
        put("admin.refresh", "Yenile", "Refresh");

        // Table Columns
        put("col.id", "ID", "ID");
        put("col.title", "Film", "Movie");
        put("col.genre", "Tür", "Genre");
        put("col.status", "Durum", "Status");
        put("col.duration", "Süre", "Duration");
        put("col.city", "Şehir", "City");
        put("col.cinema", "Sinema", "Cinema");
        put("col.address", "Adres", "Address");
        put("col.hall", "Salon", "Hall");
        put("col.type", "Tip", "Type");
        put("col.capacity", "Kapasite", "Capacity");
        put("col.date", "Tarih", "Date");
        put("col.time", "Saat", "Time");
        put("col.price", "Fiyat", "Price");
        put("col.occupancy", "Doluluk", "Occupancy");
        put("col.customer", "Müşteri", "Customer");
        put("col.seat", "Koltuk", "Seat");
        put("col.purchasedAt", "Satın Alma Tarihi", "Purchased At");
    }

    private void loadSavedLanguage() {
        File f = new File(PREFS_FILE);
        if (!f.exists()) return;
        Properties props = new Properties();
        try (FileInputStream fis = new FileInputStream(f)) {
            props.load(fis);
            String l = props.getProperty("language", "TR");
            currentLanguage = Language.valueOf(l);
        } catch (Exception ignored) {
            currentLanguage = Language.TR;
        }
    }

    private void saveLanguage() {
        File f = new File(PREFS_FILE);
        if (f.getParentFile() != null) f.getParentFile().mkdirs();
        Properties props = new Properties();
        if (f.exists()) {
            try (FileInputStream fis = new FileInputStream(f)) {
                props.load(fis);
            } catch (Exception ignored) {}
        }
        props.setProperty("language", currentLanguage.name());
        try (FileOutputStream fos = new FileOutputStream(f)) {
            props.store(fos, "Leonidas Cineland Preferences");
        } catch (Exception ignored) {}
    }
}