-- MySQL 8 functional unique index: normalize case, whitespace, and hyphens.
-- The CAST bounds REGEXP_REPLACE's TEXT result for a functional index.
-- ISBN-10 and ISBN-13 remain distinct; this expression does not convert between them.
--
-- Before applying to an existing database, inspect normalized collisions with:
-- WITH normalized_books AS (
--     SELECT id,
--            CAST(
--                UPPER(REGEXP_REPLACE(
--                    CONVERT(isbn USING utf8mb4) COLLATE utf8mb4_0900_ai_ci,
--                    _utf8mb4'[\\s\\p{Z}-]+' COLLATE utf8mb4_0900_ai_ci,
--                    _utf8mb4'' COLLATE utf8mb4_0900_ai_ci
--                ))
--                AS CHAR(255) CHARACTER SET utf8mb4
--            ) COLLATE utf8mb4_0900_ai_ci AS normalized_isbn
--     FROM book
--     WHERE isbn IS NOT NULL
-- )
-- SELECT normalized_isbn,
--        COUNT(*) AS copies,
--        GROUP_CONCAT(id ORDER BY id) AS book_ids
-- FROM normalized_books
-- GROUP BY normalized_isbn
-- HAVING COUNT(*) > 1;
-- If collisions exist, index creation fails without deleting or rewriting rows.
CREATE UNIQUE INDEX uk_book_isbn
    ON book ((
        CAST(
            UPPER(REGEXP_REPLACE(
                CONVERT(isbn USING utf8mb4) COLLATE utf8mb4_0900_ai_ci,
                _utf8mb4'[\\s\\p{Z}-]+' COLLATE utf8mb4_0900_ai_ci,
                _utf8mb4'' COLLATE utf8mb4_0900_ai_ci
            ))
            AS CHAR(255) CHARACTER SET utf8mb4
        ) COLLATE utf8mb4_0900_ai_ci
    ));
