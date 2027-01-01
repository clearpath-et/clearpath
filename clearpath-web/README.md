# ClearPath Web

Next.js App Router site (TypeScript and Tailwind). It runs on port **3000** and calls the API through `/api` on that same origin, so the login cookie stays simple.

## Prerequisites

- Node.js **20+**
- The API on port **8080**

```bash
cd clearpath-api
./mvnw package cargo:run
```

## Start the site

```bash
cd clearpath-web
npm install
npm run dev
```

Open [http://localhost:3000](http://localhost:3000).

The landing page explains ClearPath in one screen, with **Log in** and a small certificate check. **How it works** is submit, offices decide, then the registrar issues a certificate.

[http://localhost:3000/health](http://localhost:3000/health) calls `GET /api/health` and shows **ok** or **not ok**. That request stays on port 3000. Page code does not call port 8080.

The top bar has an English / Amharic switch. It translates navigation labels, Pending / Approved / Rejected, and the office names. English is the default. The choice is stored on the device.

The same bar has a light / dark switch. Dark mode keeps the same status colors. The choice is stored on the device as `clearpath.theme`.

Student home, the office queue, the registrar ready list, and admin users each show a skeleton while loading, a short empty message that says what to do next, and a friendly error with Try again if the API does not answer. Those errors never print a stack trace.

Open [http://localhost:3000/ui](http://localhost:3000/ui) to see the shared buttons, cards, badges, modal, toast, skeleton, and empty state.

Open [http://localhost:3000/admin/reports](http://localhost:3000/admin/reports) for the report cards and the pending-per-office chart. The page reads `GET /api/admin/reports/summary` on this same origin.

Open [http://localhost:3000/login](http://localhost:3000/login) to sign in with a university ID or email. The form posts to `POST /api/auth/login` on this same origin, so the HttpOnly cookie stays on port 3000.

After login, each role opens its own home: `/student`, `/office`, `/department`, `/registrar`, or `/admin`. A signed-out visitor who opens one of those URLs goes to login. A student who opens `/admin` goes back to `/student`. Refresh keeps a valid session. Log out returns to the login page.

A student can open [http://localhost:3000/student/new](http://localhost:3000/student/new) and submit a clearance request. The form posts `type` and `academicYear` to `POST /api/requests` on this same origin. One submit creates the request and one pending step for every office except Registrar.

A student opens [http://localhost:3000/student/requests](http://localhost:3000/student/requests) to see every request from `GET /api/requests/mine`, with type, year, status, and date. The current request is marked. Opening a row goes to the progress tracker. Another student cannot open that history.

Any signed-in user opens [http://localhost:3000/account](http://localhost:3000/account) to change a password. The form needs the current password, a new password, and a matching confirm field. Submit stays off until the two new values match. The page posts `POST /api/auth/change-password` and keeps the session.

The registrar opens [http://localhost:3000/registrar](http://localhost:3000/registrar) to see only requests that are ready for final approval. Each row shows the student, the type, the year, and Finalize. Finalize posts `POST /api/requests/{id}/finalize`. After success the row leaves the list.

When a request is `COMPLETED`, the student sees the verification code and **Download certificate**. The button calls `GET /api/certificates/{id}/pdf` as the owner. A request that is still open does not show that button. The registrar can download the same PDF from completed clearances.

The top bar has a notification bell. It reads `GET /api/notifications` on a slow timer and shows the unread count. Opening a message posts `POST /api/notifications/{id}/read`.

Anyone can open [http://localhost:3000/verify](http://localhost:3000/verify) or a QR link such as `/verify/{code}` while logged out. The page calls `GET /api/verify/{code}` and shows Valid with the student name and issue date, or Invalid.

An admin opens [http://localhost:3000/admin/users](http://localhost:3000/admin/users) to list accounts, create a staff user, and disable or enable an account. Office names come from `GET /api/admin/offices`. Create posts `POST /api/admin/users`. Disable posts `POST /api/admin/users/{id}/disable`. Enable posts `POST /api/admin/users/{id}/enable`.

An admin opens [http://localhost:3000/admin/offices](http://localhost:3000/admin/offices) to see the office list from `GET /api/admin/offices` and to add an office with `POST /api/admin/offices`. A new office appears on the next student request.

Office staff and the department head open [http://localhost:3000/office](http://localhost:3000/office) for the queue. The page reads one page from `GET /api/office/queue?page=&pageSize=` and keeps the search and status filter when moving to the next or previous page. History still reads decided rows from `GET /api/office/queue` with `status=ALL` and `pageSize=100`, then opens `GET /api/office/history?requestId=`.

A student opens a request tracker and sees **Cancel** only while every office step is still pending. Confirming in the shared modal posts `POST /api/requests/{id}/cancel`. After cancel the tracker shows Cancelled and hides re-check.

On a phone, a student uses a bottom bar for Home, Request, and Alerts. The bar is hidden from the `sm` breakpoint up, where the top navigation is enough. The new-request form keeps extra space so the submit button stays above the bar on a 360px screen.

## Proxy

`app/api/[...path]/route.ts` forwards `/api/*` to Tomcat and copies cookies both ways:

- the browser `Cookie` header is sent upstream
- each upstream `Set-Cookie` is returned to the browser

The upstream origin is `CLEARPATH_API_ORIGIN` (default `http://127.0.0.1:8080`). Copy `.env.example` to `.env.local` to change it.

## Quick check

With both servers running:

```bash
curl -s -D - -H "Cookie: clearpath=1" http://localhost:3000/api/health
```

Expected body:

```json
{"success":true,"data":{"status":"ok"}}
```
