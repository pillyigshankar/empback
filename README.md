# Employee Leave Management API

A Java 17 / Spring Boot 3 REST API for a React + Axios employee leave-management client.
MySQL 8+ is used for persistence; access tokens are signed JWTs and passwords are BCrypt encoded.

## Run locally

1. Create (or allow the application to create) the MySQL database `leave_management_db`.
2. Set `DB_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, and `JWT_SECRET`. `JWT_SECRET` must contain at least
   32 UTF-8 bytes.
3. Start the API:

   ```sh
   mvn spring-boot:run
   ```

`DB_URL` defaults to `jdbc:mysql://localhost:3306/leave_management_db`. `DDL_AUTO` defaults to `update`;
set it to `validate` when using a managed schema in production. CORS allows `http://localhost:3000`
and `http://localhost:5173` by default; override with comma-separated `CORS_ALLOWED_ORIGINS`.

On first startup, the application seeds the admin account:

```text
employeeId: aatmia
password:   aatmia@chennai
```

Change this credential after initial setup. The seeded account is `ROLE_ADMIN` and `ACTIVE`.
Employees must be created by an administrator. All authenticated endpoints require a JWT in the
Authorization header using the bearer-token scheme. Tokens expire after 24 hours by default
(`JWT_EXPIRATION_MS`).

## API conventions

- Dates use ISO `YYYY-MM-DD`; `durationDays` supports fractional days.
- `PENDING`, `APPROVED`, and `DECLINED` requests count in dashboard summaries. Approved leave duration
  is distributed across the calendar days/months covered by a multi-day request.
- Requests cannot overlap another `PENDING` or `APPROVED` request for the same employee.
- A request duration cannot exceed the inclusive number of calendar days in its date range.
- The error shape is `{ "timestamp": "...", "status": 400, "error": "Bad Request", "message": "..." }`.
- Invalid input returns 400, duplicate values/overlaps return 409, unauthenticated requests return 401,
  forbidden requests return 403, and unknown records return 404.

## Endpoints and Axios payload examples

All examples use `http://localhost:8080`. Response fields shown below match the API DTOs.

### Authentication

#### `POST /api/auth/login` (public)

Request:

```json
{ "employeeId": "aatmia", "password": "aatmia@chennai" }
```

Response `200`:

```json
{
  "token": "<signed-jwt>",
  "employeeId": "aatmia",
  "fullName": "Main Administrator",
  "role": "ROLE_ADMIN"
}
```

The login response for an employee returns `"role": "ROLE_EMPLOYEE"`. Invalid credentials return 401;
valid credentials for `ON_HOLD` or `DELETED` accounts return 403 with a clear message.

### Employee endpoints (require `ROLE_EMPLOYEE`)

#### `GET /api/employee/dashboard?year=2026&month=12`

Response `200`:

```json
{
  "totalLeavesQuota": 24.0,
  "leavesRemaining": 20.0,
  "leavesTakenThisMonth": 2.0,
  "pendingCount": 1,
  "approvedCount": 2,
  "declinedCount": 0,
  "monthlyBreakdown": [
    { "month": 1, "approvedDays": 0.0 },
    { "month": 2, "approvedDays": 0.0 },
    { "month": 3, "approvedDays": 0.0 },
    { "month": 4, "approvedDays": 0.0 },
    { "month": 5, "approvedDays": 0.0 },
    { "month": 6, "approvedDays": 0.0 },
    { "month": 7, "approvedDays": 0.0 },
    { "month": 8, "approvedDays": 0.0 },
    { "month": 9, "approvedDays": 0.0 },
    { "month": 10, "approvedDays": 0.0 },
    { "month": 11, "approvedDays": 2.0 },
    { "month": 12, "approvedDays": 2.0 }
  ]
}
```

#### `GET /api/employee/heatmap?year=2026&month=12`

Response `200`:

```json
[
  { "date": "2026-12-08", "durationDays": 1.0, "status": "APPROVED", "requestType": "LEAVE" },
  { "date": "2026-12-09", "durationDays": 1.0, "status": "APPROVED", "requestType": "LEAVE" }
]
```

#### `POST /api/employee/leaves`

Request:

```json
{
  "startDate": "2026-12-08",
  "endDate": "2026-12-09",
  "durationDays": 2.0,
  "requestType": "LEAVE",
  "reason": "Family event"
}
```

For a partial-day permission, use `"requestType": "PERMISSION"` and a fractional `durationDays`.
Response `200`:

```json
{
  "id": 31,
  "employeeId": "emp-104",
  "fullName": "Jordan Lee",
  "startDate": "2026-12-08",
  "endDate": "2026-12-09",
  "durationDays": 2.0,
  "requestType": "LEAVE",
  "reason": "Family event",
  "status": "PENDING",
  "adminRemark": null,
  "reviewedBy": null,
  "createdAt": "2026-11-20T10:15:30"
}
```

#### `GET /api/employee/leaves`

Response `200` (newest first; each item has the same shape as the submission response):

```json
[
  {
    "id": 31,
    "employeeId": "emp-104",
    "fullName": "Jordan Lee",
    "startDate": "2026-12-08",
    "endDate": "2026-12-09",
    "durationDays": 2.0,
    "requestType": "LEAVE",
    "reason": "Family event",
    "status": "PENDING",
    "adminRemark": null,
    "reviewedBy": null,
    "createdAt": "2026-11-20T10:15:30"
  }
]
```

### Admin endpoints (require `ROLE_ADMIN`)

#### `GET /api/admin/statistics`

Response `200`:

```json
{
  "totalEmployees": 25,
  "activeEmployees": 23,
  "onHoldEmployees": 2,
  "totalPendingRequests": 4,
  "totalApprovedLeaves": 18,
  "totalDeclinedLeaves": 3
}
```

#### `GET /api/admin/employees`

Response `200` (deleted employees are excluded):

```json
[
  {
    "employeeId": "emp-104",
    "fullName": "Jordan Lee",
    "email": "jordan@example.com",
    "department": "Engineering",
    "accountStatus": "ACTIVE",
    "totalLeavesQuota": 24.0,
    "leavesRemaining": 20.0,
    "pendingCount": 1,
    "approvedCount": 2,
    "declinedCount": 0
  }
]
```

#### `POST /api/admin/employees`

Request:

```json
{
  "employeeId": "emp-104",
  "password": "safe-password-123",
  "fullName": "Jordan Lee",
  "email": "jordan@example.com",
  "department": "Engineering",
  "totalLeavesQuota": 24.0
}
```

Response `201`:

```json
{
  "employeeId": "emp-104",
  "fullName": "Jordan Lee",
  "email": "jordan@example.com",
  "department": "Engineering",
  "accountStatus": "ACTIVE",
  "totalLeavesQuota": 24.0,
  "leavesRemaining": 24.0,
  "pendingCount": 0,
  "approvedCount": 0,
  "declinedCount": 0
}
```

The password is never included in responses.

#### `PATCH /api/admin/employees/{employeeId}/status`

Request (only `ACTIVE` and `ON_HOLD` are accepted; use DELETE to soft-delete):

```json
{ "status": "ON_HOLD" }
```

Response `200`:

```json
{
  "employeeId": "emp-104",
  "fullName": "Jordan Lee",
  "email": "jordan@example.com",
  "department": "Engineering",
  "accountStatus": "ON_HOLD",
  "totalLeavesQuota": 24.0,
  "leavesRemaining": 20.0,
  "pendingCount": 1,
  "approvedCount": 2,
  "declinedCount": 0
}
```

#### `DELETE /api/admin/employees/{employeeId}`

No request body. Response `204 No Content`; the account is soft-deleted and historic requests remain.

#### `GET /api/admin/leaves?status=PENDING`

Omit `status` to list requests of every status. Response `200` (each item includes employee details):

```json
[
  {
    "id": 31,
    "employeeId": "emp-104",
    "fullName": "Jordan Lee",
    "startDate": "2026-12-08",
    "endDate": "2026-12-09",
    "durationDays": 2.0,
    "requestType": "LEAVE",
    "reason": "Family event",
    "status": "PENDING",
    "adminRemark": null,
    "reviewedBy": null,
    "createdAt": "2026-11-20T10:15:30"
  }
]
```

#### `PATCH /api/admin/leaves/{leaveId}/decision`

Approval request:

```json
{ "status": "APPROVED", "adminRemark": "Approved" }
```

Decline request:

```json
{ "status": "DECLINED", "adminRemark": "Insufficient coverage" }
```

Response `200` for the approval example:

```json
{
  "id": 31,
  "employeeId": "emp-104",
  "fullName": "Jordan Lee",
  "startDate": "2026-12-08",
  "endDate": "2026-12-09",
  "durationDays": 2.0,
  "requestType": "LEAVE",
  "reason": "Family event",
  "status": "APPROVED",
  "adminRemark": "Approved",
  "reviewedBy": "aatmia",
  "createdAt": "2026-11-20T10:15:30"
}
```

The decline response has `"status": "DECLINED"` and its supplied remark. Approval locks the employee
balance in the transaction, checks the remaining quota, and deducts the request duration exactly once.

For authenticated requests, set the Axios `Authorization` header to the JWT bearer scheme followed
by a space and the token returned by the login endpoint.
