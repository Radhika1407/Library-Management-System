# Library Management System: schema and manual test data

Prepared from the checked-in backend entities, repositories, service implementations, controllers, DTOs, `V1__initial_library_schema.sql`, and integration tests. No database was contacted and no SQL was executed.

## Database schema

Flyway V1 creates seven InnoDB tables. The migration, rather than Java annotations alone, defines the deployed MySQL nullability and constraints.

| Table | Columns and nullability from V1 | Relationships and constraints |
|---|---|---|
| `users` | `id` BIGINT PK AI; nullable `name`, `role`, `phone`, `joined_date`, `active`; required `email`, `username`, `password` | Unique `email`; unique `username`. No foreign keys from username-based transaction tables. |
| `genre` | `id` BIGINT PK AI; nullable `name`, `parent_id` | Self-reference `parent_id → genre.id`; index `idx_genre_parent_id`. No unique name constraint. |
| `book` | `id` BIGINT PK AI; nullable `title`, `author`, `isbn`, `genre_id`; required `total_copies`, `available_copies`, `active` | `genre_id → genre.id`; index `idx_book_genre_id`; check `total_copies >= 0`, `available_copies >= 0`, and `available_copies <= total_copies`. No ISBN uniqueness constraint. |
| `borrow` | `id` BIGINT PK AI; nullable `book_id`, `return_date`; required `username`, `borrow_date`, `returned`, `due_date`, `fine_amount`; nullable `fine_paid` | `book_id → book.id`; indexes on `book_id` and `username`; check `fine_amount >= 0`. `username` is not an FK. |
| `reservation` | `id` BIGINT PK AI; nullable `username`, `book_id`, `status`, `reserved_date`, `fulfilled_date`; required `queue_position` | `book_id → book.id`; indexes on `book_id` and `username`. No unique active-reservation constraint. |
| `payment` | `id` BIGINT PK AI; nullable `borrow_id`, `username`, `amount`, `payment_method`, `payment_status`, `payment_date` | `borrow_id → borrow.id`; unique `borrow_id` (one payment row per borrow); check `amount >= 0`. |
| `review` | `id` BIGINT PK AI; nullable `username`, `book_id`, `comment`, `review_date`; required `rating` | `book_id → book.id`; index `idx_review_book_id`. No DB rating range or one-review-per-user/book constraint. |

The database has **no CHECK constraint on rating**, no unique ISBN, no unique genre name, and no user foreign keys. Those semantics are currently enforced in service code where noted below, so manually inserted rows could bypass them.

## Application rules and values

- **Roles:** `ADMIN`, `USER`. Public registration always assigns `USER`, regardless of the requested DTO role. Passwords are encoded with BCrypt in `UserServiceImpl`; login checks using BCrypt matching.
- **Book:** creating through `BookServiceImpl` sets available copies equal to total copies. Updating requires nonnegative counts, available not greater than total, and `totalCopies = availableCopies + active borrow count`. Deletion is a soft delete (`active=false`). No ISBN format or uniqueness validation exists in the service.
- **Borrow:** due date is 14 days after `LocalDate.now()`. Borrowing requires an active book, a copy available, no active duplicate borrow of the same book, no unpaid fine, and an active-loan count below 3 (or below 6 for one of the previous calendar year’s top 10 readers). Borrow/return operations lock rows transactionally. Returning restores one copy once; if a queue exists, the next reservation is fulfilled immediately and the copy is assigned to that borrower.
- **Fine:** rate is ₹5 per overdue day, based on calendar days after due date. Return attempts assess/update a fine and block return until payment. Payment recalculates current overdue amount. The same borrow cannot be paid twice.
- **Payment:** only `CASH` is accepted; saved status is `RECORDED`. This records a locally recorded cash payment; no payment gateway is implemented. The DB unique borrow ID makes payment one-per-borrow.
- **Reservation:** a reservation is accepted only when the book is active, has zero available copies, the user does not currently borrow it, and they do not already have a `PENDING` reservation. Status strings are `PENDING`, `FULFILLED`, `CANCELLED`; positions are normalized after cancellation/fulfilment.
- **Review:** a user must have borrowed and returned the book; the service permits one review per username/book and requires rating 1–5. These rules have no matching DB constraints.
- **Authorization:** genre GET is available to authenticated USER/ADMIN; genre mutation requires ADMIN. Admin-only routes include `/admin/**`, `/users/admin/**`, `/payments/admin/**`, and the specified admin-only borrow/queue endpoints. Borrow, reservations, payment and review ownership is derived from the JWT principal in controllers.

## Test accounts (create through the UI)

Use these unique, clearly test-only usernames. Register all four through the normal registration page; do not seed users with SQL. Use email addresses under `example.com` with matching `qa-lms-2026` identifiers, for example `qa-lms-2026-admin@example.com` and similarly for each user. Check the database first for collisions. Set private test passwords in your password manager; no password is included here.

| Username | Initial role | Purpose |
|---|---|---|
| `qa_lms_2026_admin` | USER after registration, then promote | Admin dashboard, catalog administration, sensitive collections, admin authorization checks |
| `qa_lms_2026_alice` | USER | Ordinary borrowing, return, reservation, review and fine scenarios |
| `qa_lms_2026_ben` | USER | Borrow ownership checks, another reservation queue position, payment ownership checks |
| `qa_lms_2026_chloe` | USER | Queue cancellation/reordering, duplicate reservation and user-isolation checks |

Registration cannot create an ADMIN. To promote only the test admin without changing its BCrypt password, first confirm the unique username and email in the test database, then run this exact-user update there:

```sql
UPDATE users
SET role = 'ADMIN'
WHERE username = 'qa_lms_2026_admin'
  AND email = 'qa-lms-2026-admin@example.com'
  AND role = 'USER';
SELECT ROW_COUNT() AS promoted_rows;
```

Proceed only when the selected user was the account you just registered and `promoted_rows` is exactly `1`. The update does not touch the password. Do not run it on production.

## Catalog seed file

`seed-catalog.sql` inserts six QA-prefixed root genres and 15 books. The 13-digit ISBNs have valid ISBN-13 check digits and are synthetic test identifiers; they are not asserted to be publisher-assigned ISBNs. The script explicitly sets the migrated `active` field and starts every book with all copies available. It does not create any transaction records or change existing rows. Re-running skips matching QA genre names and ISBNs.

Before use, select the intended disposable/manual-test database in your SQL client, inspect the script, and preview matching rows/counts. Back up any database that contains data you need. Run the script only against the test database, then check that it contains the six QA genre names and 15 synthetic ISBNs. Do not point it at your live production database.

## Manual business scenarios

Create the following records in the application UI/API so services update all related rows and counts:

1. **Borrow and return:** Alice borrows a multi-copy title, then returns it before due date. Confirm the active borrow closes and availability returns to its starting value.
2. **No-copy / duplicate limits:** Borrow every copy of a one-copy title. Try to borrow it again as Alice and as Ben; both should be rejected while unavailable. Also check Alice cannot duplicate her active borrow.
3. **Reservation queue:** After exhausting a book, Alice and Ben reserve it; Chloe reserves then cancels. Confirm the active queue positions are consecutive. When a copy is returned, confirm the first pending reservation is fulfilled and a borrow is created with a 14-day due date while availability is decremented again.
4. **Fine and payment:** Complete an overdue scenario below, try return before payment (blocked), record a `CASH` fine payment, then return. Confirm one `RECORDED` payment and one availability increment. Do not describe this as online/gateway payment.
5. **Review:** After Alice returns a book, submit one review with a 1–5 rating. Confirm rating bounds and duplicate review behavior; Ben should be unable to review a title he has not returned.
6. **Security:** As a normal user, try to access another user’s borrow, reservation, payment and profile records; try admin collections and genre mutation. Confirm ownership and role checks deny access. As the promoted test admin, verify intended admin operations work.

### Overdue data without changing the server date

There is no application clock override or “set due date” endpoint. The faithful end-to-end option is to borrow through the application and let the 14-day borrowing period expire. For immediate manual testing, use a **disposable isolated test database only**: create the borrow through the application, inspect its ID, username, book and payment state. Confirm no payment exists, then replace `<borrow_id>` and `<qa_username>` below with the exact inspected values:

```sql
START TRANSACTION;

SELECT id, username, returned, fine_paid, fine_amount, due_date
FROM borrow
WHERE id = <borrow_id> AND username = '<qa_username>'
FOR UPDATE;

-- Run only after confirming the selected row is the intended test borrow,
-- returned=0, fine_paid=0, and no payment row exists for this borrow_id.
UPDATE borrow
SET due_date = CURRENT_DATE - INTERVAL 3 DAY,
    fine_amount = 0,
    fine_paid = 0
WHERE id = <borrow_id>
  AND username = '<qa_username>'
  AND returned = 0
  AND fine_paid = 0;

SELECT ROW_COUNT() AS fixture_rows_changed;
-- COMMIT only when exactly one row changed; otherwise ROLLBACK.
```

This does not change the server date or inventory, but it does edit a transactional fixture directly; it is deliberately not part of `seed-catalog.sql` and must never be done against live/production data. Then perform return/payment through the application so the business logic calculates the fine and records payment.

## Assumptions and limitations

- The seed targets the V1 MySQL schema and assumes all six QA genre names and synthetic ISBNs are new. It avoids primary-key assumptions by looking up genre IDs by their QA names.
- Genre and book schema fields such as names, title, author, ISBN, genre and user role are nullable in V1 except where the table summary says required; the seed supplies all catalog values anyway.
- The database does not encode all service invariants, especially username FKs, rating bounds, ISBN uniqueness, queue uniqueness, and borrow/reservation state consistency. Use application workflows for transactions.
- The test data does not fabricate a hash or embed passwords. Register accounts through BCrypt-enabled application code.
- Admin fine endpoint `/admin/pay-fine/{borrowId}` calls the service method without an authenticated username argument; prefer the user payment flow for ownership-aware manual payment scenarios.
- This is static preparation only. It has not been executed against MySQL, and no live or test database was contacted.
