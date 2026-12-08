# Frontend guide: AI beauty assistant

This guide shows how to connect a browser frontend to the authenticated AI chat API. The endpoints are relative to `/api/v1`. The backend derives the owner from the access token; never send a `userId` or trust a client-supplied owner ID.

## API flow

1. After sign-in, fetch the first history page when the chat view opens.
2. When the user starts a new streamed chat, create a session and retain its `id`.
3. Load the selected session's messages when the user opens a history item.
4. Send the prompt and session ID to `/chat/stream`; append each streamed text chunk to the current assistant message.
5. Refresh the history page after a response, or update the selected row locally.
6. Clear chat messages, session IDs, and history on logout or account change.

Use `POST /chat/ai` for a non-streaming response. Its `sessionId` is optional; if omitted, the backend creates a conversation and returns its ID. For streaming, first call `POST /chat/sessions`; `/chat/stream` requires the returned session ID.

## Response shapes

- `POST /chat/sessions`: `{ id, title, createdAt, lastMessageAt }`
- `GET /chat/history?page=0&size=20`: Spring `Page` JSON with `content`, `totalElements`, `totalPages`, `number`, and `size`. Sessions are ordered by latest activity; size is capped at 100.
- `GET /chat/history/{sessionId}`: `[{ id, role, message, createdAt }]`, in message order. A missing or another user's session returns `404`.
- `POST /chat/ai`: `{ reply, sessionId, title }`
- `POST /chat/stream`: Server-Sent Events. Each event's `data` contains a text chunk. A successful HTTP status only means the stream was opened; display and inspect the event contents too.

The first prompt becomes the title after whitespace normalization, shortened to at most 80 characters. Display titles and messages as text, never as HTML.

## Browser client example (TypeScript)

The API uses bearer authentication and CSRF protection for POST requests. `GET /auth/csrf` returns a standard response envelope; the token is in `data.token` and the header name is in `data.headerName`. Use `credentials: "include"` for the CSRF cookie and cross-origin cookie behavior.

```ts
const API_BASE = "https://your-api.example.com/api/v1";

type Csrf = { token: string; headerName: string };
type SessionSummary = {
  id: string;
  title: string;
  createdAt: string;
  lastMessageAt: string;
};
type ChatMessage = {
  id: string;
  role: "USER" | "AI";
  message: string;
  createdAt: string;
};
type HistoryPage = {
  content: SessionSummary[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
};

async function getCsrf(accessToken: string): Promise<Csrf> {
  const response = await fetch(`${API_BASE}/auth/csrf`, {
    headers: { Authorization: `Bearer ${accessToken}` },
    credentials: "include",
  });
  if (!response.ok) throw new Error(`Could not get CSRF token (${response.status})`);
  const envelope = await response.json();
  if (!envelope.data?.token || !envelope.data?.headerName) {
    throw new Error("The CSRF response did not contain a token");
  }
  return { token: envelope.data.token, headerName: envelope.data.headerName };
}

async function loadHistory(accessToken: string, page = 0): Promise<HistoryPage> {
  const response = await fetch(`${API_BASE}/chat/history?page=${page}&size=20`, {
    headers: { Authorization: `Bearer ${accessToken}` },
    credentials: "include",
  });
  if (!response.ok) throw new Error(`Could not load chat history (${response.status})`);
  return response.json();
}

async function loadMessages(accessToken: string, sessionId: string): Promise<ChatMessage[]> {
  const response = await fetch(`${API_BASE}/chat/history/${sessionId}`, {
    headers: { Authorization: `Bearer ${accessToken}` },
    credentials: "include",
  });
  if (response.status === 404) throw new Error("This conversation is unavailable; refresh chat history.");
  if (!response.ok) throw new Error(`Could not load conversation (${response.status})`);
  return response.json();
}

async function createSession(accessToken: string, csrf: Csrf): Promise<SessionSummary> {
  const response = await fetch(`${API_BASE}/chat/sessions`, {
    method: "POST",
    headers: {
      Authorization: `Bearer ${accessToken}`,
      [csrf.headerName]: csrf.token,
    },
    credentials: "include",
  });
  if (!response.ok) throw new Error(`Could not create chat (${response.status})`);
  return response.json();
}

// Reads Spring's text/event-stream response and calls onChunk as text arrives.
async function streamPrompt(
  accessToken: string,
  csrf: Csrf,
  sessionId: string,
  message: string,
  onChunk: (text: string) => void,
): Promise<void> {
  const response = await fetch(`${API_BASE}/chat/stream`, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      Accept: "text/event-stream",
      Authorization: `Bearer ${accessToken}`,
      [csrf.headerName]: csrf.token,
    },
    credentials: "include",
    body: JSON.stringify({ message, sessionId }),
  });

  if (!response.ok) {
    throw new Error(`AI request failed (${response.status}): ${await response.text()}`);
  }
  if (!response.body) throw new Error("The browser did not provide a response stream");

  const reader = response.body.getReader();
  const decoder = new TextDecoder();
  let pending = "";

  while (true) {
    const { value, done } = await reader.read();
    pending += decoder.decode(value, { stream: !done }).replace(/\r\n/g, "\n");

    let boundary: number;
    while ((boundary = pending.indexOf("\n\n")) !== -1) {
      const event = pending.slice(0, boundary);
      pending = pending.slice(boundary + 2);
      const data = event
        .split("\n")
        .filter((line) => line.startsWith("data:"))
        .map((line) => line.slice(5).replace(/^ /, ""))
        .join("\n");
      if (data) onChunk(data);
    }

    if (done) break;
  }

  // Process a final event even if the server closed without a trailing blank line.
  if (pending.startsWith("data:")) onChunk(pending.slice(5).replace(/^ /, ""));
}
```

Typical UI usage:

```ts
type UiMessage = { role: "USER" | "AI"; message: string };
const [messages, setMessages] = useState<UiMessage[]>([]);

const csrf = await getCsrf(accessToken);
const session = await createSession(accessToken, csrf);
setSelectedSessionId(session.id);
setMessages([]);

// On send: append the user's message and an empty assistant placeholder first.
setMessages((current) => [...current, { role: "USER", message }, { role: "AI", message: "" }]);
await streamPrompt(accessToken, csrf, session.id, message, (chunk) => {
  setMessages((current) => {
    const updated = [...current];
    const last = updated[updated.length - 1];
    updated[updated.length - 1] = { ...last, message: last.message + chunk };
    return updated;
  });
});
```

In a real component, prevent a second send while a stream is active, show a sending/error state, and refresh history after the stream completes. If a selected session returns `404`, clear the selection and refresh history. Native `EventSource` cannot send a POST body or set a bearer header; use `fetch` with a stream reader as shown.

## Non-streaming option

```ts
const csrf = await getCsrf(accessToken);
const response = await fetch(`${API_BASE}/chat/ai`, {
  method: "POST",
  headers: {
    "Content-Type": "application/json",
    Authorization: `Bearer ${accessToken}`,
    [csrf.headerName]: csrf.token,
  },
  credentials: "include",
  body: JSON.stringify({ message, sessionId: selectedSessionId }),
});
if (!response.ok) throw new Error(`AI request failed (${response.status})`);
const result: { reply: string; sessionId: string; title: string } = await response.json();
```

Omit `sessionId` to create a new non-streaming conversation. Save the response's `sessionId` for the next prompt.

## Security and performance

- Backend authentication and session ownership checks are authoritative. Never send `userId` from the browser.
- Treat titles and message text as plain text; do not render them as HTML.
- Keep history paginated and fetch message details only for the selected conversation.
- Do not poll history. Refresh after chat actions or when returning to the chat view.
- Clear messages, selected session, and history on logout or account change.

## Troubleshooting

- A `200` only means the stream started. Read the `data:` events; the stream can carry an AI reply or an availability message.
- If every prompt receives “Our AI beauty assistant is currently unavailable,” check the backend environment: `LLAMA_ENABLED=true`, `LLM_BASE_URL` points to a reachable Ollama server, and that server has the configured `LLM_MODEL` pulled. The default `127.0.0.1` only refers to the backend machine/container itself.
- If POST requests return `403`, fetch a fresh CSRF token from `/auth/csrf`, keep the CSRF cookie via `credentials: "include"`, and send the returned token under the returned header name.
