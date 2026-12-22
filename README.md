# Peer Tutoring Exchange

Spring Boot Lab 02: a directory of tutors and their tutoring offers.

## Setup

Needs Java 17+ and Maven.

    mvn spring-boot:run

The app runs on http://localhost:8080.

## Database

H2 in file mode, so no install is needed. Data is saved in `./data/` and stays after a restart.
Tables are created by Hibernate (`ddl-auto=update`). Delete `./data/` to start fresh.

## DTO decisions

- Each resource has separate Create, Replace, Patch and Response records. Entities are never returned.
- Create and PUT need every field.
- PATCH changes only the fields sent. An explicit `null` is treated the same as a missing field.
- Blank strings and empty tag lists are rejected with 400.
- A listing refers to its owner as `tutorId`.
- Emails are unique ignoring case (409 on conflict).

## Requests and verification

Run these in order on an empty database.

| # | Request | Body | Expected | Actual |
|---|---------|------|----------|--------|
| 1 | POST /api/profiles | A | 201 | |
| 2 | POST /api/listings | B | 201 | |
| 3 | GET /api/profiles | | 200, DTO fields | |
| 4 | GET /api/profiles/1 | | 200 | |
| 5 | GET /api/profiles/search?tag=JAVA | | 200, Asha | |
| 6 | GET /api/listings | | 200 | |
| 7 | GET /api/listings/1 | | 200 | |
| 8 | GET /api/listings/search?tag=Collections | | 200, one listing | |
| 9 | GET /api/listings/by-owner/1 | | 200, one listing | |
| 10 | PUT /api/profiles/1 | A | 200 | |
| 11 | PATCH /api/profiles/1 | {"bio":"Java mentor"} | 200, other fields unchanged | |
| 12 | PUT /api/listings/1 | B | 200 | |
| 13 | PATCH /api/listings/1 | {"title":"Java lists and maps"} | 200, other fields unchanged | |
| 14 | GET /api/listings/search?tag=python | | 200, [] | |
| 15 | POST /api/profiles | {} | 400 | |
| 16 | GET /api/profiles/99 | | 404 | |
| 17 | POST /api/profiles | A | 409 | |
| 18 | GET /api/listings/by-owner/99 | | 404 | |
| 19 | Restart, then GET /api/listings/1 | | 200, data still there | |

Body A:

    {"name":"Asha Rao","email":"asha@example.test","bio":"Teaches Java to beginners","tags":["java"]}

Body B:

    {"title":"Java collections practice","description":"Beginner exercises on lists and maps","tags":["collections"],"tutorId":1}
