-- LMS manual test catalog seed (MySQL 8)
-- Review before use. Select the intended disposable/test database explicitly.
-- This file inserts only genre and book catalog rows. It never deletes, updates,
-- truncates, or creates users, borrows, reservations, payments, or reviews.
-- Re-running is safe for these rows: genres use their QA names and books use
-- their synthetic ISBN identifiers as NOT EXISTS guards.

START TRANSACTION;

INSERT INTO genre (name, parent_id)
SELECT 'QA-LMS-2026-Fiction', NULL
WHERE NOT EXISTS (SELECT 1 FROM genre WHERE name = 'QA-LMS-2026-Fiction');

INSERT INTO genre (name, parent_id)
SELECT 'QA-LMS-2026-Fantasy', NULL
WHERE NOT EXISTS (SELECT 1 FROM genre WHERE name = 'QA-LMS-2026-Fantasy');

INSERT INTO genre (name, parent_id)
SELECT 'QA-LMS-2026-Mystery', NULL
WHERE NOT EXISTS (SELECT 1 FROM genre WHERE name = 'QA-LMS-2026-Mystery');

INSERT INTO genre (name, parent_id)
SELECT 'QA-LMS-2026-Science-Fiction', NULL
WHERE NOT EXISTS (SELECT 1 FROM genre WHERE name = 'QA-LMS-2026-Science-Fiction');

INSERT INTO genre (name, parent_id)
SELECT 'QA-LMS-2026-Nonfiction', NULL
WHERE NOT EXISTS (SELECT 1 FROM genre WHERE name = 'QA-LMS-2026-Nonfiction');

INSERT INTO genre (name, parent_id)
SELECT 'QA-LMS-2026-History', NULL
WHERE NOT EXISTS (SELECT 1 FROM genre WHERE name = 'QA-LMS-2026-History');

INSERT INTO book (title, author, isbn, total_copies, available_copies, active, genre_id)
SELECT 'Pride and Prejudice', 'Jane Austen', '9781999900007', 3, 3, b'1', g.id
FROM genre g
WHERE g.name = 'QA-LMS-2026-Fiction'
  AND NOT EXISTS (SELECT 1 FROM book WHERE isbn = '9781999900007');

INSERT INTO book (title, author, isbn, total_copies, available_copies, active, genre_id)
SELECT 'The Kite Runner', 'Khaled Hosseini', '9781999900014', 2, 2, b'1', g.id
FROM genre g
WHERE g.name = 'QA-LMS-2026-Fiction'
  AND NOT EXISTS (SELECT 1 FROM book WHERE isbn = '9781999900014');

INSERT INTO book (title, author, isbn, total_copies, available_copies, active, genre_id)
SELECT 'The Book Thief', 'Markus Zusak', '9781999900021', 2, 2, b'1', g.id
FROM genre g
WHERE g.name = 'QA-LMS-2026-Fiction'
  AND NOT EXISTS (SELECT 1 FROM book WHERE isbn = '9781999900021');

INSERT INTO book (title, author, isbn, total_copies, available_copies, active, genre_id)
SELECT 'The Hobbit', 'J. R. R. Tolkien', '9781999900038', 4, 4, b'1', g.id
FROM genre g
WHERE g.name = 'QA-LMS-2026-Fantasy'
  AND NOT EXISTS (SELECT 1 FROM book WHERE isbn = '9781999900038');

INSERT INTO book (title, author, isbn, total_copies, available_copies, active, genre_id)
SELECT 'A Wizard of Earthsea', 'Ursula K. Le Guin', '9781999900045', 2, 2, b'1', g.id
FROM genre g
WHERE g.name = 'QA-LMS-2026-Fantasy'
  AND NOT EXISTS (SELECT 1 FROM book WHERE isbn = '9781999900045');

INSERT INTO book (title, author, isbn, total_copies, available_copies, active, genre_id)
SELECT 'The Name of the Wind', 'Patrick Rothfuss', '9781999900052', 1, 1, b'1', g.id
FROM genre g
WHERE g.name = 'QA-LMS-2026-Fantasy'
  AND NOT EXISTS (SELECT 1 FROM book WHERE isbn = '9781999900052');

INSERT INTO book (title, author, isbn, total_copies, available_copies, active, genre_id)
SELECT 'The Murder of Roger Ackroyd', 'Agatha Christie', '9781999900069', 2, 2, b'1', g.id
FROM genre g
WHERE g.name = 'QA-LMS-2026-Mystery'
  AND NOT EXISTS (SELECT 1 FROM book WHERE isbn = '9781999900069');

INSERT INTO book (title, author, isbn, total_copies, available_copies, active, genre_id)
SELECT 'The Girl with the Dragon Tattoo', 'Stieg Larsson', '9781999900076', 3, 3, b'1', g.id
FROM genre g
WHERE g.name = 'QA-LMS-2026-Mystery'
  AND NOT EXISTS (SELECT 1 FROM book WHERE isbn = '9781999900076');

INSERT INTO book (title, author, isbn, total_copies, available_copies, active, genre_id)
SELECT 'And Then There Were None', 'Agatha Christie', '9781999900083', 1, 1, b'1', g.id
FROM genre g
WHERE g.name = 'QA-LMS-2026-Mystery'
  AND NOT EXISTS (SELECT 1 FROM book WHERE isbn = '9781999900083');

INSERT INTO book (title, author, isbn, total_copies, available_copies, active, genre_id)
SELECT 'Dune', 'Frank Herbert', '9781999900090', 4, 4, b'1', g.id
FROM genre g
WHERE g.name = 'QA-LMS-2026-Science-Fiction'
  AND NOT EXISTS (SELECT 1 FROM book WHERE isbn = '9781999900090');

INSERT INTO book (title, author, isbn, total_copies, available_copies, active, genre_id)
SELECT 'Project Hail Mary', 'Andy Weir', '9781999900106', 2, 2, b'1', g.id
FROM genre g
WHERE g.name = 'QA-LMS-2026-Science-Fiction'
  AND NOT EXISTS (SELECT 1 FROM book WHERE isbn = '9781999900106');

INSERT INTO book (title, author, isbn, total_copies, available_copies, active, genre_id)
SELECT 'The Left Hand of Darkness', 'Ursula K. Le Guin', '9781999900113', 2, 2, b'1', g.id
FROM genre g
WHERE g.name = 'QA-LMS-2026-Science-Fiction'
  AND NOT EXISTS (SELECT 1 FROM book WHERE isbn = '9781999900113');

INSERT INTO book (title, author, isbn, total_copies, available_copies, active, genre_id)
SELECT 'Sapiens', 'Yuval Noah Harari', '9781999900120', 3, 3, b'1', g.id
FROM genre g
WHERE g.name = 'QA-LMS-2026-Nonfiction'
  AND NOT EXISTS (SELECT 1 FROM book WHERE isbn = '9781999900120');

INSERT INTO book (title, author, isbn, total_copies, available_copies, active, genre_id)
SELECT 'Educated', 'Tara Westover', '9781999900137', 2, 2, b'1', g.id
FROM genre g
WHERE g.name = 'QA-LMS-2026-Nonfiction'
  AND NOT EXISTS (SELECT 1 FROM book WHERE isbn = '9781999900137');

INSERT INTO book (title, author, isbn, total_copies, available_copies, active, genre_id)
SELECT 'The Silk Roads', 'Peter Frankopan', '9781999900144', 1, 1, b'1', g.id
FROM genre g
WHERE g.name = 'QA-LMS-2026-History'
  AND NOT EXISTS (SELECT 1 FROM book WHERE isbn = '9781999900144');

COMMIT;
