# ClearPath

Student clearance for the demo. The website, the API, and the database live in this repo.

## Database

The tables are created by [`db/schema.sql`](db/schema.sql). Run it once on a fresh MySQL 8 database:

```bash
mysql -u root -p < db/schema.sql
```

That creates the `clearpath` database, the eight tables, and the five starting offices: Library, Dormitory, Cafeteria, Department, and Registrar.

The diagram those tables follow is [`docs/er-diagram.md`](docs/er-diagram.md).

Load the demo logins after the schema:

```bash
mysql -u root -p clearpath < db/seed.sql
```

These passwords are for the local demo only.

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

## Website

Start the API, then the site. Open [http://localhost:3000/login](http://localhost:3000/login) to sign in with a university ID or email. Each role then lands on its own home page. A student can open [New request](http://localhost:3000/student/new), keep a draft if the page refreshes, submit `POST /api/requests`, and then open the new request. If that academic year already has an active request, the form shows the message and a link to it. [Tracker](http://localhost:3000/student/requests) loads `GET /api/requests/{id}` and shows each office as pending, approved, or rejected, with the comment and date. Dates appear in both calendars, for example `24 Tahsas 2019 E.C. (2 Jan 2027)`. The same pair is ready for a certificate issue date.

## Postman

Auth can be checked without the website. Import [`postman/ClearPath.postman_collection.json`](postman/ClearPath.postman_collection.json) and [`postman/ClearPath.local.postman_environment.json`](postman/ClearPath.local.postman_environment.json), then run the **Auth**, **Security**, **Roles**, **CORS**, and **Requests** folders. A student can read `GET /api/requests/mine` and `GET /api/requests/{id}`. Another student cannot open that request. The steps are in [`postman/README.md`](postman/README.md).
