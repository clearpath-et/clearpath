# ClearPath

Student clearance for the demo. The website, the API, and Neon Postgres live together. Docker runs the two apps. Neon holds the data.

## Database

ClearPath uses Neon Postgres. Put the Neon pooled connection string in `clearpath-api/.env`. Copy the names from [`clearpath-api/.env.example`](clearpath-api/.env.example). Do not commit that file.

Apply the tables once on Neon:

```bash
psql "$CLEARPATH_DB_URL" -f db/schema.sql
psql "$CLEARPATH_DB_URL" -f db/seed.sql
```

[`db/schema.sql`](db/schema.sql) creates the eight tables and the five starting offices: Library, Dormitory, Cafeteria, Department, and Registrar. The diagram those tables follow is [`docs/er-diagram.md`](docs/er-diagram.md).

To keep a copy of the demo data, run the backup script and follow the restore steps in [`db/README.md`](db/README.md).

These passwords are for the demo only.

| Role | University ID | Password |
| --- | --- | --- |
| Admin | `ADM/0001` | `Admin123!` |
| Library staff | `LIB/0001` | `Library123!` |
| Dormitory staff | `DRM/0001` | `Dorm123!` |
| Cafeteria staff | `CAF/0001` | `Cafe123!` |
| Department head | `DEP/0001` | `Head123!` |
| Registrar | `REG/0001` | `Registrar123!` |
| Student, Selam | `UGR/1001/16` | `Selam123!` |
| Other students | `UGR/1002/16` to `UGR/1010/16` | `Student123!` |

## Run with Docker

Start Docker, keep the Neon values in `clearpath-api/.env`, then:

```bash
docker compose up --build
```

The website is [http://localhost:3000/login](http://localhost:3000/login). The API is [http://localhost:8080/api/health](http://localhost:8080/api/health). The website still calls `/api` on its own origin. Inside Compose, that proxy talks to the API container. Page code never calls the API host directly. If port 3000 is already taken, start with `WEB_HOST_PORT=3002 docker compose up --build` and open port 3002.

## Website

A student can open [New request](http://localhost:3000/student/new), keep a draft if the page refreshes, submit `POST /api/requests`, and then open the new request. If that academic year already has an active request, the form shows the message and a link to it. [History](http://localhost:3000/student/requests) lists `GET /api/requests/mine`. Opening a request loads `GET /api/requests/{id}` and shows each office as pending, approved, or rejected, with the comment and date. Dates appear in both calendars, for example `24 Tahsas 2019 E.C. (2 Jan 2027)`. The same pair is ready for a certificate issue date.

## CI and CD

Pull requests run [`.github/workflows/ci.yml`](.github/workflows/ci.yml). That checks the API tests, the website lint, typecheck, tests, and production build, then builds both Docker images. A push to `main` runs [`.github/workflows/cd.yml`](.github/workflows/cd.yml) and publishes:

- `ghcr.io/clearpath-et/clearpath-api`
- `ghcr.io/clearpath-et/clearpath-web`

A host that runs those images needs the same Neon and JWT environment variables. `CLEARPATH_API_ORIGIN` on the website must be the API URL the website container can reach. `CLEARPATH_WEB_ORIGIN` on the API is the public website origin.

## Postman

Auth can be checked without the website. Import [`postman/ClearPath.postman_collection.json`](postman/ClearPath.postman_collection.json) and [`postman/ClearPath.local.postman_environment.json`](postman/ClearPath.local.postman_environment.json), then run the **Auth**, **Security**, **Roles**, **CORS**, and **Requests** folders. A student can read `GET /api/requests/mine` and `GET /api/requests/{id}`. Another student cannot open that request. The steps are in [`postman/README.md`](postman/README.md).
