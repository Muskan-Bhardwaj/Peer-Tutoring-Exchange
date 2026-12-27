# Peer Tutoring Exchange

Spring Boot Lab 03: a directory of tutors and their tutoring offers with validation, database pagination, and centralized error handling.

## Setup

Needs Java 17+ and Maven.

```bash
mvn spring-boot:run
```

The app runs on `http://localhost:8080`.

Run the automated test suite with:

```bash
mvn test
```

## Database

H2 in file mode (`jdbc:h2:file:./data/tutoring`), so no separate database install is needed. Data is saved in `./data/` and stays after a restart.
Tables are created by Hibernate (`ddl-auto=update`). Delete `./data/` to start fresh.

## Validation rules

All string values and tag entries are trimmed before validation.

- `name` (profile) / `title` (listing): required, nonblank, 2 to 100 characters.
- `email` (profile): required, valid email format, at most 254 characters, unique ignoring case (`409` on conflict).
- `bio` (profile) / `description` (listing): required, nonblank, 5 to 1000 characters.
- `tags`: required array, 0 to 10 items, each nonblank and 1 to 40 characters.
- `tutorId` (listing): required for create/replace, positive integer (`404` if profile does not exist).
- Path IDs (`id`, `ownerId`): positive integer.
- Search `tag` query parameter: required, nonblank, 1 to 40 characters after trimming.
- In `PATCH` requests, explicit `null` values are rejected with `400`, `[]` clears `tags`, omitted fields remain unchanged, and `{}` is a valid no-op.

## Pagination

Collection routes return `TutorProfilePageResponse` or `TutoringOfferPageResponse` sorted by `id` ascending:

- `GET /api/profiles?page=0&size=10`
- `GET /api/profiles/search?tag=java&page=0&size=10`
- `GET /api/listings?page=0&size=10`
- `GET /api/listings/search?tag=java&page=0&size=10`
- `GET /api/listings/by-owner/{ownerId}?page=0&size=10`

Query parameters: `page` (default `0`, min `0`) and `size` (default `10`, range `1` to `100`).

Page response shape:

```json
{
  "content": [],
  "page": 0,
  "size": 10,
  "totalElements": 0,
  "totalPages": 0,
  "first": true,
  "last": true
}
```

Out-of-range pages return `200` with empty `content` and accurate totals. When there are no matches, `totalPages` is `0` and both `first` and `last` are `true`.

## Error format

Errors are handled centrally in `GlobalExceptionHandler` and returned as:

```json
{
  "status": 400,
  "message": "Validation failed",
  "path": "/api/profiles",
  "errors": {
    "name": "size must be between 2 and 100"
  }
}
```

- `400`: validation errors, explicit `null` in `PATCH`, malformed JSON, wrong parameter types, missing required parameters.
- `404`: missing profile/owner ID or listing ID.
- `409`: duplicate profile email (case-insensitive).
- `405` / `415`: framework HTTP errors preserved with their original status codes.
- `500`: unexpected server errors return `"Internal server error"` with `{}` for `errors` (details logged server-side).
