CREATE TABLE IF NOT EXISTS campus_user (
  id BIGINT PRIMARY KEY,
  nickname VARCHAR(24) NOT NULL UNIQUE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS book (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  seller_id BIGINT NOT NULL,
  title VARCHAR(80) NOT NULL,
  author VARCHAR(50) NOT NULL,
  course VARCHAR(50) NOT NULL DEFAULT '',
  category VARCHAR(16) NOT NULL,
  quality VARCHAR(12) NOT NULL,
  price DECIMAL(6,2) NOT NULL,
  note VARCHAR(500) NOT NULL DEFAULT '',
  artwork VARCHAR(32),
  cover MEDIUMBLOB,
  published_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  CHECK (price BETWEEN 0.01 AND 9999.99),
  CHECK (CHAR_LENGTH(TRIM(title)) > 0 AND CHAR_LENGTH(TRIM(author)) > 0),
  FOREIGN KEY (seller_id) REFERENCES campus_user(id),
  INDEX by_seller (seller_id, published_at),
  INDEX by_publication (published_at, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS reservation (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  book_id BIGINT NOT NULL,
  buyer_id BIGINT NOT NULL,
  placed_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  cancelled_at DATETIME(3) NULL,
  active_book_id BIGINT GENERATED ALWAYS AS (IF(cancelled_at IS NULL, book_id, NULL)) STORED,
  UNIQUE KEY one_active_per_book (active_book_id),
  FOREIGN KEY (book_id) REFERENCES book(id),
  FOREIGN KEY (buyer_id) REFERENCES campus_user(id),
  INDEX by_buyer (buyer_id, placed_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
