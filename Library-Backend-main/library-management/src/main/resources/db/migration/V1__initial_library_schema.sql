CREATE TABLE users (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(255),
    email VARCHAR(255) NOT NULL,
    username VARCHAR(255) NOT NULL,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(255),
    phone VARCHAR(255),
    joined_date DATE,
    active TINYINT(1),
    PRIMARY KEY (id),
    CONSTRAINT uk_users_email UNIQUE (email),
    CONSTRAINT uk_users_username UNIQUE (username)
) ENGINE=InnoDB;

CREATE TABLE genre (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(255),
    parent_id BIGINT,
    PRIMARY KEY (id),
    INDEX idx_genre_parent_id (parent_id),
    CONSTRAINT fk_genre_parent FOREIGN KEY (parent_id) REFERENCES genre (id)
) ENGINE=InnoDB;

CREATE TABLE book (
    id BIGINT NOT NULL AUTO_INCREMENT,
    title VARCHAR(255),
    author VARCHAR(255),
    isbn VARCHAR(255),
    total_copies INT NOT NULL,
    available_copies INT NOT NULL,
    active BIT(1) NOT NULL,
    genre_id BIGINT,
    PRIMARY KEY (id),
    INDEX idx_book_genre_id (genre_id),
    CONSTRAINT ck_book_copy_counts CHECK (
        total_copies >= 0 AND available_copies >= 0 AND available_copies <= total_copies
    ),
    CONSTRAINT fk_book_genre FOREIGN KEY (genre_id) REFERENCES genre (id)
) ENGINE=InnoDB;

CREATE TABLE borrow (
    id BIGINT NOT NULL AUTO_INCREMENT,
    book_id BIGINT,
    username VARCHAR(255) NOT NULL,
    borrow_date DATE NOT NULL,
    return_date DATE,
    returned BIT(1) NOT NULL,
    due_date DATE NOT NULL,
    fine_amount DOUBLE NOT NULL,
    fine_paid TINYINT(1),
    PRIMARY KEY (id),
    INDEX idx_borrow_book_id (book_id),
    INDEX idx_borrow_username (username),
    CONSTRAINT ck_borrow_fine_amount CHECK (fine_amount >= 0),
    CONSTRAINT fk_borrow_book FOREIGN KEY (book_id) REFERENCES book (id)
) ENGINE=InnoDB;

CREATE TABLE reservation (
    id BIGINT NOT NULL AUTO_INCREMENT,
    username VARCHAR(255),
    book_id BIGINT,
    queue_position INT NOT NULL,
    status VARCHAR(255),
    reserved_date DATE,
    fulfilled_date DATE,
    PRIMARY KEY (id),
    INDEX idx_reservation_book_id (book_id),
    INDEX idx_reservation_username (username),
    CONSTRAINT fk_reservation_book FOREIGN KEY (book_id) REFERENCES book (id)
) ENGINE=InnoDB;

CREATE TABLE payment (
    id BIGINT NOT NULL AUTO_INCREMENT,
    borrow_id BIGINT,
    username VARCHAR(255),
    amount DOUBLE,
    payment_method VARCHAR(255),
    payment_status VARCHAR(255),
    payment_date DATE,
    PRIMARY KEY (id),
    CONSTRAINT uk_payment_borrow_id UNIQUE (borrow_id),
    CONSTRAINT ck_payment_amount CHECK (amount >= 0),
    CONSTRAINT fk_payment_borrow FOREIGN KEY (borrow_id) REFERENCES borrow (id)
) ENGINE=InnoDB;

CREATE TABLE review (
    id BIGINT NOT NULL AUTO_INCREMENT,
    username VARCHAR(255),
    book_id BIGINT,
    rating INT NOT NULL,
    comment VARCHAR(255),
    review_date DATE,
    PRIMARY KEY (id),
    INDEX idx_review_book_id (book_id),
    CONSTRAINT fk_review_book FOREIGN KEY (book_id) REFERENCES book (id)
) ENGINE=InnoDB;
