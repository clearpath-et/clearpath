# Clearance path

This is the demo path from a new request to a certificate. Run it after the website, the API, and the seed data are ready. Passwords are in the project [README](../README.md).

Use a Computer Science student. `DEP/0001` is the CS department head, so that account can approve `UGR/1001/16`, `UGR/1002/16`, `UGR/1003/16`, and `UGR/1010/16`. A student can start another request for 2026 after the earlier one is completed.

The demo target is under 3 minutes for the happy path, counted after the data is ready.

## Accounts

| Step | University ID | Password |
| --- | --- | --- |
| Student | `UGR/1010/16` | `Student123!` |
| Library | `LIB/0001` | `Library123!` |
| Dormitory | `DRM/0001` | `Dorm123!` |
| Cafeteria | `CAF/0001` | `Cafe123!` |
| Department | `DEP/0001` | `Head123!` |
| Registrar | `REG/0001` | `Registrar123!` |

## Checklist

1. Sign in as the student. Open New request, choose a type and academic year `2026`, and submit. The tracker should show Library, Dormitory, Cafeteria, and Department as pending.
2. Sign in as Library. Reject the step and give a reason, for example `Unreturned item`.
3. Sign in as the student. The tracker should show the library reason and a Request re-check button. Send the re-check. Library should return to pending. The other offices should stay as they were.
4. Sign in as Library and approve. Then sign in as Dormitory, Cafeteria, and Department and approve each step.
5. Sign in as the registrar. The ready list should show the student. Finalize. The row should leave the list.
6. Sign in as the student. The tracker should show Completed, the verification code, and Download certificate. Download the PDF.
7. Open `http://localhost:3000/verify/{code}` while logged out. The page should say Valid, with the student name and the issue date.

## Run on 30 Dec 2026

The website was on `http://localhost:3000`. The API was on `http://localhost:8080`.

### Reject and re-check

Eyob Fikadu, `UGR/1010/16`, submitted graduation 2026. That became request 6.

Library rejected with `Unreturned item`. The student saw the reason and Request re-check. After the re-check, Library was pending again. Library then approved. Dormitory, Cafeteria, and Department approved. The registrar finalized. The code was `CP-2026-YUTLT3`. Download saved `CP-2026-YUTLT3.pdf`.

Opening `http://localhost:3000/verify/CP-2026-YUTLT3` showed 404.

### Happy path

Eyob then submitted semester-end 2026. That became request 8. Library, Dormitory, Cafeteria, and Department approved. The registrar finalized. The code was `CP-2026-QN6E9Q`. Download saved `CP-2026-QN6E9Q.pdf`.

The clock started at 21:01:12 and stopped at 21:03:40, local time. That is 2 minutes 28 seconds, under the 3 minute target. The last step still failed: `http://localhost:3000/verify/CP-2026-QN6E9Q` showed 404.

A second happy path through the API, with Abel Kebede and semester-end 2026, took 15 seconds from submit to PDF download. Request 7, code `CP-2026-M6BJKG`. Public verify failed there too.

## Bugs from this run

Each failure is its own issue:

- [#119](https://github.com/clearpath-et/clearpath/issues/119) Public certificate check returns 404
- [#120](https://github.com/clearpath-et/clearpath/issues/120) Office History menu opens a missing page
- [#121](https://github.com/clearpath-et/clearpath/issues/121) Admin Offices menu opens a missing page
- [#122](https://github.com/clearpath-et/clearpath/issues/122) Admin Users menu opens a missing page
- [#123](https://github.com/clearpath-et/clearpath/issues/123) Completed request 3 shows a code but the PDF download fails

Request 3 is leftover from before PDF files were written. New finalize runs on this path did download a PDF.
