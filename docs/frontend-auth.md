# Frontend Authentication Guide

For the Google Identity Services sign-in flow, request/response contract, UI states, and setup checklist, see [Frontend Google Sign-In and Authentication Guide](google-login-frontend.md).

This backend serves the API under `/api/v1`. There is no frontend source tree in this repository, so this guide describes the contract a web or mobile client should follow.

## Authentication model

- Regular users authenticate with a short-lived access JWT (15 minutes by default) and a refresh JWT (7 days by default). Both values are currently returned in the JSON `data` object.
- Admins complete MFA and then authenticate through a server-side HTTP session cookie. The browser must accept and send `JSESSIONID`.
- The backend, not the frontend, verifies tokens, sessions, account status, and endpoint permissions. Client-side route guards only improve navigation; they are not authorization.
- The API currently returns the refresh token in JSON, which makes it readable to JavaScript. Keep tokens in memory only; do not put them in `localStorage`, `sessionStorage`, URLs, analytics, or logs. A page reload may require signing in again. Persistent browser sessions should wait for a backend change that sets the refresh token as a `Secure`, `HttpOnly`, appropriately `SameSite` cookie.

## Client flow

1. Register with `POST /api/v1/auth/register`. Verify the account with the applicable OTP endpoint before attempting login.
2. Before login, call `GET /api/v1/auth/csrf` once per page/session. Keep the returned token in memory for unsafe requests that require CSRF protection.
3. Login with `POST /api/v1/auth/login`. For a regular user, keep `data.accessToken` and `data.refreshToken` in memory. If `data.mfaRequired` is true, keep `data.mfaSessionToken` in memory and complete `POST /api/v1/auth/mfa/verify`; the admin session is carried by the cookie.
4. Use the access token as `Authorization: Bearer <accessToken>` for protected API requests. Use `credentials: "include"` so the admin session cookie and CSRF cookie work when the frontend and API are on different origins.
5. On application startup, call `GET /api/v1/auth/me` once to restore the current profile when a valid token or admin session is available. Keep the result in application memory; do not poll `/auth/me` from every component.
6. When a regular-user request receives `401`, make one refresh request to `POST /api/v1/auth/refresh` with `{ "refreshToken": "..." }`, replace both in-memory tokens, and retry the original request once. Serialize concurrent refresh attempts so many simultaneous `401` responses do not trigger many refresh calls. If refresh fails, clear auth state and require login.
7. On logout, call `POST /api/v1/auth/logout`, then clear all in-memory tokens and profile state. Current logout invalidates the admin HTTP session; it does not revoke a regular user's already-issued refresh JWT. A regular-user refresh token remains usable until expiry, so treat logout as local token removal, not guaranteed server-side revocation.

## Request examples

Login response is wrapped in the standard response envelope. Use `response.data` for the auth payload:

```json
{
  "success": true,
  "status": 200,
  "message": "Login Successfully",
  "data": {
    "userId": "...",
    "accessToken": "...",
    "refreshToken": "...",
    "mfaRequired": false
  }
}
```

A protected request for a regular user:

```ts
const response = await fetch(`${API_BASE}/auth/me`, {
  headers: { Authorization: `Bearer ${accessToken}` },
  credentials: "include",
});
```

For unsafe requests, send the CSRF header returned by `/auth/csrf` (use the returned `headerName`, not a hard-coded name):

```ts
const headers = new Headers({ "Content-Type": "application/json" });
headers.set(csrf.headerName, csrf.token);
if (accessToken) headers.set("Authorization", `Bearer ${accessToken}`);

const response = await fetch(`${API_BASE}/auth/logout`, {
  method: "POST",
  headers,
  credentials: "include",
});
```

Login, registration, refresh, and selected OTP endpoints are configured as CSRF exceptions. For other state-changing endpoints, include the CSRF header. Keep CSRF tokens in memory and refresh them when the server session changes.

## Performance and UX

- Do not call `/auth/me` for every route render. Fetch once during app initialization and update auth state after login, refresh, or logout.
- Do not decode a JWT in the frontend to decide whether access is allowed. A decoded role or expiry is untrusted UI data; the server makes the final decision.
- Centralize API calls in one client module. Attach the bearer token there and handle at most one refresh-and-retry cycle.
- Avoid redirecting on every transient network failure. Clear auth state only when the server confirms the session/token is invalid or refresh fails.

## Production setup and rollout

- Serve the frontend and API over HTTPS. Configure the backend CORS allowlist for exact trusted frontend origins; do not use `*` with credentials.
- Keep signing keys and provider credentials in deployment secrets, never frontend environment variables or source control. Rotate credentials that have ever been committed or shared.
- The backend now distinguishes access and refresh JWTs by token purpose. Tokens minted before this change do not contain that claim; users must sign in again after deploying this change.
- Before relying on persistent regular-user sessions, implement refresh-token rotation/revocation and move refresh tokens to `Secure`, `HttpOnly` cookies. Keep authorization checks on the server regardless of frontend route guards.
