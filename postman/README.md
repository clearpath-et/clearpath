# ClearPath Postman collection

Use this when you want to check auth without clicking through the website.

## Import

1. Apply `db/schema.sql` and `db/seed.sql` on Neon, then start the API.
2. Start the API on port **8080**.
3. Open Postman and import:
   - [`ClearPath.postman_collection.json`](ClearPath.postman_collection.json)
   - [`ClearPath.local.postman_environment.json`](ClearPath.local.postman_environment.json)
4. Select the **ClearPath local** environment. `baseUrl` is `http://localhost:8080`.
5. Leave the cookie jar on. Login stores the HttpOnly cookie there.

## Run the Auth folder

Open the **ClearPath** collection, open **Auth**, and choose **Run folder**. Keep the request order.

The folder covers:

- register success
- duplicate university ID
- login success
- current user (`GET /api/auth/me`)
- wrong password
- logout
- `/auth/me` after logout
- `/auth/me` with no cookie, which must return **401**

Register builds a unique university ID and email on each run, so you can run the folder more than once.

## Run the Security folder

Open **Security** and choose **Run folder**. It checks that `GET /api/offices` returns **401** with no cookie. After the seeded student logs in, `/api/auth/me` still returns **200**, and the office API returns **403**.

## Run the Roles folder

Open **Roles** and choose **Run folder**. Keep the request order. It logs in as library staff, the department head, the registrar, and the admin. Staff and the department head still reach `GET /api/offices`. The admin still reaches `GET /api/admin/offices`. A wrong role gets **403**.

## Run the CORS folder

Open **CORS** and choose **Run folder**. It checks that `http://localhost:3000` can call the API with credentials, that a login preflight returns **200**, and that a different origin is rejected.

## Run the Requests folder

Open **Requests** and choose **Run folder**. Keep the request order. It registers a unique student, logs in, and posts `POST /api/requests`. One call must create a request in `IN_PROGRESS` with a `PENDING` step for every office except Registrar. The default offices are Library, Dormitory, Cafeteria, and Department. A second submit for the same academic year must return **409** and add no extra request. The owner can then read `GET /api/requests/mine` and `GET /api/requests/{id}` with those steps. A different student gets **404**. Library staff can open the same request by id. Staff still get **403** on `POST /api/requests` and on `GET /api/requests/mine`. A missing cookie gets **401**.

## Run the Office Steps folder

Open **Office Steps** and choose **Run folder**. Keep the request order. It verifies that a student gets **403** on `GET /api/office/steps?status=PENDING`, logs in as library staff, loads the first pending step, checks that rejecting with a blank reason returns **400**, approves with a comment, checks that a duplicate decision returns **409**, verifies dormitory staff get **403** on a library step, and verifies a missing cookie returns **401**.

## Run the Step Recheck folder

Open **Step Recheck** and choose **Run folder**. Keep the request order. It checks that a missing cookie returns **401**, rejects a pending Library step for `UGR/1001/16`, verifies office staff and another student get **403**, verifies the owning student resets only that step back to `PENDING` with `comment`, `reviewer`, and `decidedAt` cleared, and verifies calling re-check again returns **409**.

## Run the Step Ownership folder

Open **Step Ownership** and choose **Run folder**. Keep the request order. It verifies that library staff get **403** when trying to approve or reject a pending dormitory step, confirms the same library staff can approve their own pending library step, confirms the dormitory step stays `PENDING` with `reviewer`, `comment`, and `decidedAt` still `null`, and verifies a department head gets **403** approving or rejecting a dormitory step.

## Run the Registrar Final Approval folder

Open **Issue 37 - Registrar Final Approval** and choose **Run folder**. Keep the request order. The registrar lists only `READY_FOR_REGISTRAR` requests. Finalize returns `COMPLETED` and a unique code such as `CP-2026-AB12CD`. That call also writes one certificate row and one PDF. A student gets **403** on finalize.

## Run the Password Reset folder

Open **Issue 56 - Password Reset** and choose **Run folder**. Keep the request order. Forgot-password with a missing login returns **400**. An unknown account and a real account both return the same message. A bad reset token returns **400** with a clear message.

## Run the Cancel Request folder

Open **Issue 59 - Cancel Request** and choose **Run folder**. Keep the request order. A student cancels while every step is still `PENDING`, and the request stays in the table as `CANCELLED`. After library approves a later request, cancel returns **409**.

## Run the Office History folder

Open **Issue 61 - Office History** and choose **Run folder**. Keep the request order. Library staff see that student's past library decisions and comments. Dormitory staff opening the same request do not see the library comment.

## Run the Verify Certificate folder

Open **Issue 44 - Verify Certificate** and choose **Run folder**. Keep the request order. A completed request's real code returns `valid: true`, the student name, and the issue date, with no login cookie. A fake code returns `valid: false` and no name.

## Run the Admin Users folder

Open **Issue 46 - Admin Users** and choose **Run folder**. Keep the request order. A student gets **403**. The admin creates library staff tied to the Library office. That staff member can log in, then the admin disables the account and login fails. The admin can enable the account again. The last active admin cannot be disabled.

## Run the Report CSV folder

Open **Issue 51 - Report CSV** and choose **Run folder**. Keep the request order. A student gets **403**. The admin and the registrar can download the CSV. The counts match `GET /api/admin/reports/summary`.

## Run the Change Password folder

Open **Issue 54 - Change Password** and choose **Run folder**. Keep the request order. A missing cookie gets **401**. A wrong current password returns **400** and the old password still works. A short new password returns **400**. After a successful change, the old password fails and the new one works. The folder then sets the demo password back to `Selam123!`.

## Run the Add Office folder

Open **Issue 64 - Add Office** and choose **Run folder**. Keep the request order. A student gets **403**. The admin adds Finance. The seeded request for `UGR/1001/16` keeps the steps it already had. A new student request includes a Finance step. Registrar is still not a parallel step.

## Run the Decision Email folder

Open **Issue 52 - Decision Email** and choose **Run folder**. Keep the request order. Library rejects a pending step with a reason. The step stays `REJECTED` even when SMTP is unset, which is the local default.

## Run the Notifications folder

Open **Issue 42 - Notifications** and choose **Run folder**. Keep the request order. A missing cookie gets **401**. A new student submits a request, library rejects it with a reason, and `GET /api/notifications` returns one unread message that includes that reason. Another student gets **404** when marking that notification as read. The owner can mark it read, and the unread count drops.

## Run the Certificate Download folder

Open **Issue 40 - Certificate Download** and choose **Run folder**. Keep the request order. A missing cookie gets **401**. The registrar can download a completed request PDF. The owning student can download the same file and sees the verification code on `GET /api/requests/{id}`. Another student gets **404**. Library staff get **403**. A request that is not complete has no PDF.

## Run the Reports folder

Open **Reports** and choose **Run folder**. Keep the request order. It checks that a missing cookie returns **401**, and that a student, office staff, and the department head get **403** on `GET /api/admin/reports/summary`. The registrar gets **200** with `total`, `pending`, `rejected`, `completed`, and the pending count for each office, and the admin gets the same numbers. The registrar still gets **403** on `GET /api/admin/offices`.

## Command line

With the API running:

```bash
npx newman run postman/ClearPath.postman_collection.json --folder Auth -e postman/ClearPath.local.postman_environment.json
npx newman run postman/ClearPath.postman_collection.json --folder Security -e postman/ClearPath.local.postman_environment.json
npx newman run postman/ClearPath.postman_collection.json --folder Roles -e postman/ClearPath.local.postman_environment.json
npx newman run postman/ClearPath.postman_collection.json --folder CORS -e postman/ClearPath.local.postman_environment.json
npx newman run postman/ClearPath.postman_collection.json --folder Requests -e postman/ClearPath.local.postman_environment.json
npx newman run postman/ClearPath.postman_collection.json --folder "Office Steps" -e postman/ClearPath.local.postman_environment.json
npx newman run postman/ClearPath.postman_collection.json --folder "Step Recheck" -e postman/ClearPath.local.postman_environment.json
npx newman run postman/ClearPath.postman_collection.json --folder "Step Ownership" -e postman/ClearPath.local.postman_environment.json
npx newman run postman/ClearPath.postman_collection.json --folder "Issue 40 - Certificate Download" -e postman/ClearPath.local.postman_environment.json
npx newman run postman/ClearPath.postman_collection.json --folder "Issue 42 - Notifications" -e postman/ClearPath.local.postman_environment.json
npx newman run postman/ClearPath.postman_collection.json --folder "Issue 56 - Password Reset" -e postman/ClearPath.local.postman_environment.json
npx newman run postman/ClearPath.postman_collection.json --folder "Issue 59 - Cancel Request" -e postman/ClearPath.local.postman_environment.json
npx newman run postman/ClearPath.postman_collection.json --folder "Issue 61 - Office History" -e postman/ClearPath.local.postman_environment.json
npx newman run postman/ClearPath.postman_collection.json --folder "Issue 44 - Verify Certificate" -e postman/ClearPath.local.postman_environment.json
npx newman run postman/ClearPath.postman_collection.json --folder "Issue 46 - Admin Users" -e postman/ClearPath.local.postman_environment.json
npx newman run postman/ClearPath.postman_collection.json --folder "Issue 51 - Report CSV" -e postman/ClearPath.local.postman_environment.json
npx newman run postman/ClearPath.postman_collection.json --folder Reports -e postman/ClearPath.local.postman_environment.json
npx newman run postman/ClearPath.postman_collection.json --folder "Issue 54 - Change Password" -e postman/ClearPath.local.postman_environment.json
npx newman run postman/ClearPath.postman_collection.json --folder "Issue 64 - Add Office" -e postman/ClearPath.local.postman_environment.json
npx newman run postman/ClearPath.postman_collection.json --folder "Issue 52 - Decision Email" -e postman/ClearPath.local.postman_environment.json
```

Add later API requests to this same collection.
