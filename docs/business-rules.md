# Business Rules

## Reservation lifecycle

Reservation status values:

- `PENDING`
- `CONFIRMED`
- `CANCELLED`
- `EXPIRED`

Typical lifecycle:

1. User creates reservation -> `PENDING`.
2. User confirms in time -> `CONFIRMED`.
3. User cancels confirmed/pending reservation -> `CANCELLED`.
4. If pending expires before confirmation -> `EXPIRED`.

## State transitions

Allowed high-level transitions:

- `PENDING` -> `CONFIRMED`
- `PENDING` -> `EXPIRED`
- `PENDING` -> `CANCELLED`
- `CONFIRMED` -> `CANCELLED`

Invalid transitions return business errors.

## Expiration behavior

- Expiration window is controlled by `RESERVATION_EXPIRATION_MINUTES`.
- Confirmation checks reservation freshness at operation time.
- When an expired pending reservation is detected, API persists `EXPIRED` and releases seats.

## Seat availability

- Seat availability is computed per showtime.
- Only seats not tied to active reservations can be selected.
- API returns explicit conflicts when seats are no longer available.

## Conflict handling

Concurrency safeguards:

- Database uniqueness constraints prevent duplicate seat reservations for the same showtime.
- Application maps these conflicts to `409 Conflict` for client-side handling.
- Confirmation of expired pending reservations is rejected with a conflict-style response.

## Time handling note

Showtime values are currently represented without timezone in payloads; UI renders in browser local time.

