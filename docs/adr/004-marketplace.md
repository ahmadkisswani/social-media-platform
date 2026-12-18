# ADR 004: Marketplace for cars and parts

## Status
Accepted

## Context
People want to sell or rent their cars, and buy and sell parts (wheels, body panels, gearboxes...).
The app only needs to connect buyers and sellers. Payments and bookings are out of scope.

## Decision
- **Its own service and database** (`marketplace-service`, `marketdb`). Listings, photos and chat change
  together and have their own load; keeping them apart from posts keeps both services small.
- **One `listings` table** for cars and parts, with a `category` column. Database `CHECK`s hold the rules:
  cars need make, model and year; parts need a type and condition; only cars can be rented, and a rental
  always has a period; WhatsApp needs a phone number.
- **Keyset paging** on `(created_at, id)` with partial indexes on active listings, so deep pages cost the
  same as the first and new listings do not shift the next page.
- **Galleries** of up to 8 photos in a private MinIO bucket, served through the service to signed-in users.
  The file type is read from the first bytes, not the name. The upload happens before the database
  transaction; the count is checked again under a row lock, so parallel uploads cannot pass the limit.
- **Chat** is one conversation per buyer per listing (unique key, `INSERT ... ON CONFLICT`). To anyone who is
  not the buyer or the seller, a conversation does not exist (404). Unread is computed from the last
  message time and each side's last-read time. Clients poll with `?after=<last message id>`.
- **Contact details** (optional phone, WhatsApp yes/no) are only returned through the authenticated API and
  are never put in events.
- `listing.created` is published through the transactional outbox, like other events (ADR 003).

## Consequences
- Search is a simple title match for now. If it gets slow, add `pg_trgm` or a search engine.
- Polling is fine for chat at this size; WebSockets can replace it later without changing the API.
