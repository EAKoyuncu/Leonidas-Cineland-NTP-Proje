-- Leonidas Cineland - Relational SQL Database Schema (SQLite 3)
PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS users (
    id               INTEGER PRIMARY KEY AUTOINCREMENT,
    username         TEXT    NOT NULL UNIQUE,
    full_name        TEXT    NOT NULL,
    email            TEXT    NOT NULL UNIQUE,
    password_hash    TEXT    NOT NULL,
    role             TEXT    NOT NULL DEFAULT 'USER' CHECK (role IN ('USER', 'ADMIN')),
    avatar_path      TEXT    DEFAULT 'resource:/assets/avatars/avatar_spartan.png',
    is_student       INTEGER NOT NULL DEFAULT 0,
    student_doc_path TEXT    DEFAULT NULL,
    created_at       TEXT    NOT NULL DEFAULT (datetime('now'))
);

CREATE TABLE IF NOT EXISTS movies (
    id               INTEGER PRIMARY KEY AUTOINCREMENT,
    title            TEXT    NOT NULL,
    description      TEXT    NOT NULL,
    genre            TEXT    NOT NULL,
    duration_minutes INTEGER NOT NULL CHECK (duration_minutes > 0),
    release_date     TEXT    NOT NULL,
    status           TEXT    NOT NULL DEFAULT 'NOW_SHOWING' CHECK (status IN ('NOW_SHOWING', 'COMING_SOON')),
    poster_path      TEXT    NOT NULL,
    is_viral         INTEGER NOT NULL DEFAULT 0,
    base_rating      REAL    NOT NULL DEFAULT 8.0,
    created_at       TEXT    NOT NULL DEFAULT (datetime('now'))
);

CREATE TABLE IF NOT EXISTS cinemas (
    id      INTEGER PRIMARY KEY AUTOINCREMENT,
    name    TEXT    NOT NULL,
    city    TEXT    NOT NULL,
    address TEXT    NOT NULL
);

CREATE TABLE IF NOT EXISTS halls (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    cinema_id  INTEGER NOT NULL,
    name       TEXT    NOT NULL,
    rows_count INTEGER NOT NULL CHECK (rows_count BETWEEN 3 AND 15),
    cols_count INTEGER NOT NULL CHECK (cols_count BETWEEN 4 AND 18),
    hall_type  TEXT    NOT NULL DEFAULT '2D',
    FOREIGN KEY (cinema_id) REFERENCES cinemas(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS showtimes (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    movie_id     INTEGER NOT NULL,
    hall_id      INTEGER NOT NULL,
    show_date    TEXT    NOT NULL,
    show_time    TEXT    NOT NULL,
    ticket_price REAL    NOT NULL CHECK (ticket_price >= 0),
    FOREIGN KEY (movie_id) REFERENCES movies(id) ON DELETE CASCADE,
    FOREIGN KEY (hall_id)  REFERENCES halls(id)  ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS tickets (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id      INTEGER NOT NULL,
    showtime_id  INTEGER NOT NULL,
    seat_row     INTEGER NOT NULL,
    seat_col     INTEGER NOT NULL,
    seat_label   TEXT    NOT NULL,
    price_paid   REAL    NOT NULL,
    purchased_at TEXT    NOT NULL DEFAULT (datetime('now')),
    UNIQUE (showtime_id, seat_row, seat_col),
    FOREIGN KEY (user_id)     REFERENCES users(id)     ON DELETE CASCADE,
    FOREIGN KEY (showtime_id) REFERENCES showtimes(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS reviews (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id    INTEGER NOT NULL,
    movie_id   INTEGER NOT NULL,
    rating     INTEGER NOT NULL CHECK (rating BETWEEN 1 AND 5),
    comment    TEXT    NOT NULL,
    created_at TEXT    NOT NULL DEFAULT (datetime('now')),
    FOREIGN KEY (user_id)  REFERENCES users(id)  ON DELETE CASCADE,
    FOREIGN KEY (movie_id) REFERENCES movies(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS saved_movies (
    id       INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id  INTEGER NOT NULL,
    movie_id INTEGER NOT NULL,
    saved_at TEXT    NOT NULL DEFAULT (datetime('now')),
    UNIQUE (user_id, movie_id),
    FOREIGN KEY (user_id)  REFERENCES users(id)  ON DELETE CASCADE,
    FOREIGN KEY (movie_id) REFERENCES movies(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS hall_photos (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    hall_id    INTEGER NOT NULL,
    photo_path TEXT    NOT NULL,
    caption    TEXT    NOT NULL DEFAULT '',
    created_at TEXT    NOT NULL DEFAULT (datetime('now')),
    FOREIGN KEY (hall_id) REFERENCES halls(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS movie_photos (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    movie_id   INTEGER NOT NULL,
    photo_path TEXT    NOT NULL,
    caption    TEXT    NOT NULL DEFAULT '',
    created_at TEXT    NOT NULL DEFAULT (datetime('now')),
    FOREIGN KEY (movie_id) REFERENCES movies(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS hall_reviews (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id    INTEGER NOT NULL,
    hall_id    INTEGER NOT NULL,
    rating     INTEGER NOT NULL CHECK (rating BETWEEN 1 AND 5),
    comment    TEXT    NOT NULL,
    created_at TEXT    NOT NULL DEFAULT (datetime('now')),
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (hall_id) REFERENCES halls(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_halls_cinema       ON halls(cinema_id);
CREATE INDEX IF NOT EXISTS idx_showtimes_movie    ON showtimes(movie_id);
CREATE INDEX IF NOT EXISTS idx_showtimes_hall     ON showtimes(hall_id);
CREATE INDEX IF NOT EXISTS idx_tickets_showtime   ON tickets(showtime_id);
CREATE INDEX IF NOT EXISTS idx_tickets_user       ON tickets(user_id);
CREATE INDEX IF NOT EXISTS idx_reviews_movie      ON reviews(movie_id);
CREATE INDEX IF NOT EXISTS idx_saved_user         ON saved_movies(user_id);
CREATE INDEX IF NOT EXISTS idx_hall_photos_hall   ON hall_photos(hall_id);
CREATE INDEX IF NOT EXISTS idx_movie_photos_movie ON movie_photos(movie_id);
CREATE INDEX IF NOT EXISTS idx_hall_reviews_hall  ON hall_reviews(hall_id);
CREATE INDEX IF NOT EXISTS idx_hall_reviews_user  ON hall_reviews(user_id);