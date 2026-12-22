# Peer Tutoring Exchange

Spring Boot Lab 02: a directory of tutors and their tutoring offers.

## Setup

Needs Java 17+ and Maven.

```bash
mvn spring-boot:run
```

The app runs on `http://localhost:8080`.

## Database

H2 in file mode (`jdbc:h2:file:./data/tutoring`), so no separate database install is needed. Data is saved in `./data/` and stays after a restart.
Tables are created by Hibernate (`ddl-auto=update`). Delete `./data/` to start fresh.

## DTO decisions

- Each resource has separate `CreateRequest`, `ReplaceRequest`, `PatchRequest`, and `Response` records in `edu.sst.peertutoringexchange.dto`. Entities stay in the persistence and service layers and are never returned from controllers.
- `POST` and `PUT` require every editable field.
- `PATCH` updates only supplied fields and preserves all other fields (and the generated `id`).
- An explicit `null` in a `PATCH` request is treated the same as a missing field and leaves the existing value unchanged.
- Blank strings, invalid emails, and empty tag sets are rejected with `400`.
- A listing refers to its owner as `tutorId` (`404` if the owner profile does not exist).
- Contact emails are unique ignoring case (`409` on conflict).

## Endpoint examples

Create a profile (`POST /api/profiles` -> `201`):

```json
// Request
{
  "name": "Asha Rao",
  "email": "asha@example.test",
  "bio": "Teaches Java to beginners",
  "tags": ["java"]
}

// Response
{
  "id": 1,
  "name": "Asha Rao",
  "email": "asha@example.test",
  "bio": "Teaches Java to beginners",
  "tags": ["java"]
}
```

Create a listing (`POST /api/listings` -> `201`):

```json
// Request
{
  "title": "Java collections practice",
  "description": "Beginner exercises on lists and maps",
  "tags": ["collections"],
  "tutorId": 1
}

// Response
{
  "id": 1,
  "title": "Java collections practice",
  "description": "Beginner exercises on lists and maps",
  "tags": ["collections"],
  "tutorId": 1
}
```

Patch one field (`PATCH /api/profiles/1` -> `200`, other fields preserved):

```json
// Request
{
  "bio": "Java mentor"
}

// Response
{
  "id": 1,
  "name": "Asha Rao",
  "email": "asha@example.test",
  "bio": "Java mentor",
  "tags": ["java"]
}
```

Search by tag and list by owner:
- `GET /api/profiles/search?tag=JAVA` -> `200`, returns Asha Rao's profile DTO
- `GET /api/listings/search?tag=Collections` -> `200`, returns the listing DTO
- `GET /api/listings/by-owner/1` -> `200`, returns all listings owned by profile `1`

## Requests and verification

Run these in order on an empty database (request checklist + verified results):

| # | Request | Body | Expected | Actual |
|---|---------|------|----------|--------|
| 1 | `POST /api/profiles` | Body A | `201` | `201`, returned profile DTO with `id: 1` |
| 2 | `POST /api/listings` | Body B | `201` | `201`, returned listing DTO with `id: 1, tutorId: 1` |
| 3 | `GET /api/profiles` | | `200`, DTO fields | `200`, array with 1 profile DTO (`id, name, email, bio, tags`) |
| 4 | `GET /api/profiles/1` | | `200` | `200`, Asha Rao profile DTO |
| 5 | `GET /api/profiles/search?tag=JAVA` | | `200`, Asha | `200`, array containing Asha Rao |
| 6 | `GET /api/listings` | | `200` | `200`, array with 1 listing DTO (`id, title, description, tags, tutorId`) |
| 7 | `GET /api/listings/1` | | `200` | `200`, Java collections practice listing DTO |
| 8 | `GET /api/listings/search?tag=Collections` | | `200`, one listing | `200`, array with 1 listing |
| 9 | `GET /api/listings/by-owner/1` | | `200`, one listing | `200`, array with 1 listing |
| 10 | `PUT /api/profiles/1` | Body A | `200` | `200`, profile replaced, `id: 1` preserved |
| 11 | `PATCH /api/profiles/1` | `{"bio":"Java mentor"}` | `200`, other fields unchanged | `200`, `bio` updated; `name`, `email`, `tags` unchanged |
| 12 | `PATCH /api/profiles/1` | `{"name":null,"bio":null}` | `200`, explicit `null` ignored | `200`, existing `name` and `bio` unchanged |
| 13 | `PUT /api/listings/1` | Body B | `200` | `200`, listing replaced, `id: 1` preserved |
| 14 | `PATCH /api/listings/1` | `{"title":"Java lists and maps"}` | `200`, other fields unchanged | `200`, `title` updated; `description`, `tags`, `tutorId` unchanged |
| 15 | `GET /api/listings/search?tag=python` | | `200`, `[]` | `200`, `[]` |
| 16 | `POST /api/profiles` | `{}` | `400` | `400 Bad Request` |
| 17 | `GET /api/profiles/99` | | `404` | `404 Not Found` |
| 18 | `POST /api/profiles` | Body A | `409` | `409 Conflict` (also `409` for `ASHA@EXAMPLE.TEST`) |
| 19 | `GET /api/listings/by-owner/99` | | `404` | `404 Not Found` |
| 20 | Restart app, then `GET /api/listings/1` and `GET /api/profiles/1` | | `200`, data still there | `200`, updated profile (`bio: "Java mentor"`) and listing (`title: "Java lists and maps"`) persisted |

Body A:

```json
{"name":"Asha Rao","email":"asha@example.test","bio":"Teaches Java to beginners","tags":["java"]}
```

Body B:

```json
{"title":"Java collections practice","description":"Beginner exercises on lists and maps","tags":["collections"],"tutorId":1}
```
