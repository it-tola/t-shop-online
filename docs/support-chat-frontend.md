# Support chat access for the frontend

Support chat access is per admin account. The backend is the source of truth: hiding the chat page in the frontend is only a user interface choice and does not grant or deny access by itself.

## Determine whether to show the admin chat

After admin login, load `GET /auth/me`. The profile includes:

```json
{
  "data": {
    "id": "<admin-user-id>",
    "role": "ROLE_ADMIN",
    "supportChatEnabled": true
  }
}
```

Render the admin chat navigation and page only when both conditions are true:

```js
const canUseSupportChat =
  profile?.role === 'ROLE_ADMIN' && profile?.supportChatEnabled === true;
```

When false, omit chat queue and ticket requests and do not subscribe to support chat WebSocket topics. Handle HTTP `403` and WebSocket subscription failures by refreshing `/auth/me` and removing the chat UI if access has been disabled during the session.

## Chat API calls

For an admin with access, the existing endpoints remain:

- `GET /chat/admin/queue` — unclaimed customer conversations.
- `GET /chat/admin/my-tickets` — conversations claimed by this admin.
- `GET /chat/conversations/{conversationId}/messages` — a conversation's messages.
- `POST /chat/admin/reply` — reply with `{ "conversationId": "...", "message": "..." }`.

Customers continue to use `POST /chat/messages` and `GET /chat/my-conversation`.

An admin with `supportChatEnabled: false` receives `403` from admin chat endpoints and cannot subscribe to `/topic/support/queue` or `/topic/support/admin/{adminId}`. Customer chat endpoints remain available to customer accounts.

## Change an admin's access

Only a `ROLE_SUPER_ADMIN` can change the setting. From the admin management screen, send:

```http
PATCH /admin/users/{adminUserId}/support-chat-access
Content-Type: application/json
```

```json
{ "enabled": false }
```

Set `enabled` to `true` to grant access. The response is:

```json
{
  "userId": "<admin-user-id>",
  "supportChatEnabled": false
}
```

Refresh the target admin's profile after a change. Their next REST request and any new WebSocket subscription are checked against the updated setting.

Admin requests use the backend's existing admin authentication (session cookie); include credentials and the configured CSRF header for state-changing requests. Do not store an access token in frontend state as a substitute for backend checks.
