# Frontend Google Sign-In and Authentication Guide

This document describes how a web frontend should add Google sign-in to this Spring Boot API. The repository contains the backend but no frontend source tree, so the UI examples are framework-neutral TypeScript examples rather than edits to a frontend application.

Related guide: [Frontend Authentication Guide](frontend-auth.md).

## 1. What the backend supports

The API endpoint is `POST /api/v1/auth/google`. It accepts a Google OpenID Connect ID token as either `token`, `idToken`, or `credential` in a JSON request body. The backend verifies the token with Google's token verifier and checks its audience against the configured `google.oauth.client-ids` list. Do not send a Google access token or authorization code to this endpoint in place of an ID token.

On successful sign-in, the backend finds the account by email or creates a regular user with the Google profile's email, given name, family name, and picture. New accounts receive provider `GOOGLE`, role `ROLE_USER`, and active status. The response is the standard API envelope containing an `AuthResponse`. For regular users that response includes an application access JWT and refresh JWT. The Google ID token is only an input credential; do not use it to call this application's protected endpoints.

The endpoint is public, is excluded from CSRF enforcement, and is rate limited to five requests per minute per IP. The frontend must still use HTTPS and the API's configured CORS allowlist.

## 2. Configure Google Identity Services

1. In Google Cloud Console, configure an OAuth client of type **Web application**.
2. Add every frontend origin used for local development and production to **Authorized JavaScript origins**. Origins include scheme and host, and may include a port; they do not include a path.
3. Make sure the OAuth client ID is included in the backend's `google.oauth.client-ids` configuration. Configure the backend CORS allowlist separately for the same frontend origins.
4. Load Google's Identity Services JavaScript library from `https://accounts.google.com/gsi/client` and initialize it with the public web client ID.
5. Render the official Google sign-in button, or use Google's documented One Tap UI. In its callback, read the `credential` field. That value is the ID token to exchange with this API.

The client ID is public and may be used in frontend configuration. Never put a Google client secret, JWT signing key, or other backend secret in frontend code. If the app uses multiple Google client IDs, ensure the ID used by the browser is in the backend allowlist.

## 3. Sign-in flow

```mermaid
sequenceDiagram
    participant User
    participant UI as Frontend
    participant GIS as Google Identity Services
    participant API as SkinCareStore API

    User->>UI: Selects Continue with Google
    UI->>GIS: Start Google sign-in
    GIS-->>UI: credential (Google ID token)
    UI->>API: POST /api/v1/auth/google { credential }
    API->>API: Verify signature, expiry, issuer, and audience
    API->>API: Find or create application account
    API-->>UI: Standard envelope with AuthResponse
    UI->>UI: Keep app tokens in memory; set profile
    UI-->>User: Show signed-in state
```

A successful login should update the same central auth state as password login. Navigate only after the API accepts the credential. A Google button callback alone does not mean the user is authenticated to this application.

## 4. Request and response contract

Example request:

```http
POST /api/v1/auth/google
Content-Type: application/json
```

```json
{
  "credential": "<google-id-token>"
}
```

The backend accepts these equivalent request forms as well:

```json
{ "token": "<google-id-token>" }
```

```json
{ "idToken": "<google-id-token>" }
```

Use `credential` when passing Google's Identity Services callback value directly. A successful response follows the standard envelope; the `data` object is the `AuthResponse`:

```json
{
  "success": true,
  "status": 200,
  "message": "signIn with google successfully",
  "data": {
    "id": "<user-uuid>",
    "userId": "<user-uuid>",
    "email": "person@example.com",
    "firstName": "Person",
    "lastName": "Example",
    "avatar": "https://...",
    "provider": "GOOGLE",
    "role": "ROLE_USER",
    "accessToken": "<application-access-jwt>",
    "refreshToken": "<application-refresh-jwt>"
  }
}
```

Fields can be omitted when null. Read `response.data.data` if using a client where the HTTP response itself is named `response.data`; the API's envelope's `data` contains the auth payload. Never assume every profile field is present.

## 5. Framework-neutral TypeScript example

Pass only the Google `credential` to the backend, then place the resulting application tokens/profile into the shared auth store. This example assumes the app has an existing `setAuth` action.

```ts
type ApiEnvelope<T> = {
  success: boolean;
  status: number;
  message: string;
  data: T;
};

type AuthPayload = {
  id?: string;
  userId?: string;
  email?: string;
  firstName?: string;
  lastName?: string;
  avatar?: string;
  provider?: string;
  role?: string;
  accessToken?: string;
  refreshToken?: string;
  mfaRequired?: boolean;
  mfaSessionToken?: string;
};

async function signInWithGoogle(credential: string): Promise<AuthPayload> {
  const response = await fetch(`${API_BASE}/auth/google`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    credentials: "include",
    body: JSON.stringify({ credential }),
  });

  const body = (await response.json()) as ApiEnvelope<AuthPayload>;
  if (!response.ok || !body.success) {
    throw new Error(body.message || "Google sign-in failed");
  }

  const auth = body.data;
  if (!auth.accessToken || !auth.refreshToken) {
    // The current implementation returns tokens for regular users. Treat a
    // missing token as a non-completed regular-user login; do not mark signed in.
    throw new Error("The server did not return application login tokens");
  }

  setAuth({
    accessToken: auth.accessToken,
    refreshToken: auth.refreshToken,
    profile: auth,
  });
  return auth;
}
```

The `credential` should be handled only in the callback and exchange request. Do not save it, log it, place it in a URL, or send it to analytics. Clear it from transient UI state after the exchange completes.

## 6. Application auth state and protected API calls

- Keep the application access and refresh JWTs in memory. The current API returns both in JSON, so browser JavaScript can read them. Do not persist them in `localStorage`, `sessionStorage`, IndexedDB, URLs, logs, or analytics.
- Attach `Authorization: Bearer <accessToken>` to protected API requests.
- Use `credentials: "include"` on API requests so session and CSRF cookies work for other auth modes and endpoints. Configure exact trusted frontend origins in backend CORS; wildcard origins cannot be combined with credentialed requests.
- At application startup, call `GET /api/v1/auth/me` once to restore the profile only if a valid in-memory token or admin session is available. A full reload loses in-memory regular-user tokens; with the current JSON refresh-token contract, the user may need to sign in again.
- On a regular-user `401`, make one serialized `POST /api/v1/auth/refresh` attempt with the in-memory refresh token, update both tokens, and retry the failed request once. If refresh fails, clear auth state and return to sign-in.
- On logout, call `POST /api/v1/auth/logout`, then clear the in-memory tokens and profile regardless of request outcome. Current backend logout invalidates the admin HTTP session; it does not revoke regular-user refresh JWTs. Avoid presenting local token removal as server-side token revocation.
- Do not decode Google or application JWT claims in the browser to grant access. Backend endpoint authorization is authoritative; frontend route guards are for navigation only.

## 7. CSRF and cookies

The backend exempts `/auth/google` from CSRF checks, so the sign-in exchange does not require a CSRF header. The endpoint is also publicly accessible. Other unsafe endpoints may require a CSRF token; use the existing auth guide's `GET /api/v1/auth/csrf` flow and send the returned token using its returned `headerName`. Keep that token in memory and send cookies with `credentials: "include"`.

Do not treat the Google credential or the application bearer JWT as a CSRF token. Google sign-in itself uses a JSON POST and the server verifies the ID token; the Google credential is not an application session cookie.

## 8. UI states and error handling

Provide clear states for:

- **Idle:** show the Google-branded button and any other login options.
- **In progress:** prevent duplicate exchanges and show a busy indicator while the ID token is sent to the API.
- **Success:** store the application auth payload and navigate to the intended post-login destination.
- **User cancelled:** restore the idle state without showing a server error; a user closing Google's dialog is not an API failure.
- **Network/server failure:** show a retry message. Do not mark the user authenticated unless the backend response is successful and contains the expected application auth payload.
- **Invalid or expired Google credential / audience mismatch:** ask the user to retry, and check that the frontend client ID is listed in the backend's `google.oauth.client-ids` configuration.
- **Rate limit:** respect the server response and avoid automatic rapid retries.

Do not reveal raw backend exceptions or token contents to the user. Log only a safe error category and request correlation ID if available.

## 9. Account matching and MFA considerations

The current service looks up an existing account by email. For a new Google account, it creates a regular active user. For an existing email, it reuses that account and then updates device/IP metadata. The implementation does not currently reject an existing account based on its `provider`, nor does it explicitly link identities through a separate account-linking flow. Do not claim that the backend enforces verified-email matching or safe account linking unless that behavior is added and tested server-side.

The service has a special branch for users whose role is `ROLE_USER`; it returns JWTs. Other roles are authenticated through the backend's HTTP session path. The Google service path does not call the password-login MFA flow, so do not assume an admin signing in through Google completes MFA as part of this endpoint. The intended product use should be regular customer sign-in unless the backend's admin Google/MFA behavior is deliberately updated and reviewed.

## 10. Configuration and deployment checklist

- [ ] Google Identity Services is loaded only from Google's official origin.
- [ ] OAuth web client has the correct authorized JavaScript origins for local and production frontend origins.
- [ ] The frontend's client ID is included in backend `google.oauth.client-ids` configuration for each environment.
- [ ] Backend CORS allows the exact frontend origin and allows credentials where needed.
- [ ] Production frontend and API use HTTPS.
- [ ] No Google client secret, signing key, or backend secret is included in frontend assets.
- [ ] Application JWTs and Google ID tokens are not persisted or logged.
- [ ] New sign-in updates the shared auth store; protected requests use the application access JWT.
- [ ] Failure, cancellation, retry, and rate-limit states are handled.
- [ ] Account linking and admin/MFA expectations are confirmed for the product before enabling Google sign-in broadly.

## 11. Known backend limitations relevant to the frontend

The API currently returns a refresh JWT in JSON and has no server-side refresh-token revocation on regular-user logout. This limits persistent browser sessions and means a browser reload can lose the only in-memory copy of the refresh token. A future persistent-session design should move refresh tokens into `Secure`, `HttpOnly`, appropriately `SameSite` cookies and add rotation/revocation. That backend change should be coordinated with the frontend before implementing persistent Google sign-in.
