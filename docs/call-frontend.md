# Browser audio and video calls

The call signaling handler is registered as a plain WebSocket endpoint at `/api/v1/call` (the application context path is `/api/v1`). The existing `/api/v1/ws` endpoint in `WebSocketConfig` is a separate STOMP/SockJS endpoint for chat. The frontend should not try to use STOMP on `/ws` for calls.

Calls use two pieces:

1. A WebSocket carries call setup messages (offer, answer, ICE candidates, hangup).
2. Browser WebRTC carries the actual audio/video media between callers.

Before opening the socket, the frontend must call the authenticated `POST /api/v1/call/ticket` endpoint. It returns a single-use ticket that expires after 30 seconds. Use the returned ticket in the WebSocket URL. The ticket endpoint accepts the application's normal bearer JWT or authenticated session and honors the normal CSRF requirements for cookie-authenticated requests. The backend consumes the ticket during the handshake and uses its bound username as the socket principal.

## Backend work required

The backend handler is registered in `CallWebSocketConfig` at `/api/v1/call` and implements message forwarding and connection cleanup. Keep this registration outside `/ws/**`, which belongs to the SockJS endpoint.

The handler's outbound messages should be JSON with these shapes. The backend should overwrite `from` from the authenticated principal and forward the remaining call fields to `to`.

```json
{ "type": "offer", "to": "recipient-login", "callId": "uuid", "description": { "type": "offer", "sdp": "..." } }
{ "type": "answer", "to": "caller-login", "callId": "uuid", "description": { "type": "answer", "sdp": "..." } }
{ "type": "ice-candidate", "to": "other-login", "callId": "uuid", "candidate": { "candidate": "...", "sdpMid": "0", "sdpMLineIndex": 0 } }
{ "type": "hangup", "to": "other-login", "callId": "uuid" }
```

Server responses should include `{ "type": "unavailable", "from": "recipient-login", "callId": "uuid" }` when the recipient is offline, and may include `busy` when they are already in a call. Use a single stable identity format for `to` (for example, the account login) and use that exact value in the UI.

Also do the following before exposing calls to users:

- Configure `app.cors.allowed-origins` with the frontend origin. The call endpoint uses that allowlist and ignores wildcard entries.
- Check that the caller is allowed to call the recipient. A client-supplied `to` must not enable arbitrary user-to-user signaling.
- Validate message JSON, `type`, recipient, and `callId`; reject unknown or oversized messages.
- Keep the existing one-session-per-user behavior in mind: a second tab replaces the first. For multiple app instances, the in-memory `online` map cannot route calls; use shared signaling infrastructure.
- Deploy with HTTPS/WSS and provide STUN plus TURN servers. TURN is needed for many mobile, corporate, or restrictive networks.

## Frontend flow

1. Request a ticket with `POST /api/v1/call/ticket`, including the usual bearer token or session cookie and CSRF header if required. Then open `wss://your-host/api/v1/call?ticket=...`. Use `ws://localhost:8080/api/v1/call?ticket=...` for local development.
2. Request microphone/camera permission with `getUserMedia` when the user starts or accepts a call.
3. The caller creates an `RTCPeerConnection`, adds local tracks, creates and sets an offer, then sends the offer over the socket.
4. The recipient accepts, creates an `RTCPeerConnection`, adds local tracks, applies the offer, creates and sets an answer, and sends the answer.
5. Both sides exchange ICE candidates as they arrive. Attach the remote stream from `ontrack` to a video element.
6. On hangup, send `hangup`, close the peer connection, stop local tracks, and clear the UI. Also clean up when the socket closes or the component unmounts.

## Minimal browser example

This is framework-neutral JavaScript; put the lifecycle in a React hook/component or the equivalent for your frontend. It assumes the backend implements the message contract above and `currentLogin`/`peerLogin` match backend user identities.

```js
const ticketResponse = await fetch('/api/v1/call/ticket', {
  method: 'POST',
  credentials: 'include',
  headers: {
    Authorization: `Bearer ${accessToken}`, // omit for authenticated session-cookie clients
    'X-XSRF-TOKEN': csrfToken,              // send the app's CSRF header when required
  },
});
if (!ticketResponse.ok) throw new Error('Could not authorize the call connection');
const { ticket } = await ticketResponse.json();
const ws = new WebSocket(
  `${location.protocol === 'https:' ? 'wss' : 'ws'}://${location.host}/api/v1/call?ticket=${encodeURIComponent(ticket)}`
);
let callId = crypto.randomUUID();
let pc;
let localStream;

function send(message) {
  if (ws.readyState !== WebSocket.OPEN) throw new Error('Call socket is not connected');
  ws.send(JSON.stringify({ ...message, callId }));
}

async function createPeer(remoteLogin) {
  pc = new RTCPeerConnection({
    iceServers: [
      { urls: 'stun:stun.example.net:3478' },
      // Add your authenticated TURN service here for production.
    ],
  });
  localStream = await navigator.mediaDevices.getUserMedia({ audio: true, video: true });
  localStream.getTracks().forEach(track => pc.addTrack(track, localStream));
  pc.ontrack = event => { remoteVideo.srcObject = event.streams[0]; };
  pc.onicecandidate = event => {
    if (event.candidate) send({ type: 'ice-candidate', to: remoteLogin, candidate: event.candidate });
  };
}

async function startCall(peerLogin) {
  await createPeer(peerLogin);
  const offer = await pc.createOffer();
  await pc.setLocalDescription(offer);
  send({ type: 'offer', to: peerLogin, description: pc.localDescription });
}

ws.onmessage = async event => {
  const message = JSON.parse(event.data);
  if (message.type === 'offer') {
    // Show an incoming-call UI first. Run this after the user accepts.
    callId = message.callId;
    await createPeer(message.from);
    await pc.setRemoteDescription(message.description);
    const answer = await pc.createAnswer();
    await pc.setLocalDescription(answer);
    send({ type: 'answer', to: message.from, description: pc.localDescription });
  } else if (message.type === 'answer' && pc) {
    await pc.setRemoteDescription(message.description);
  } else if (message.type === 'ice-candidate' && pc && message.candidate) {
    await pc.addIceCandidate(message.candidate);
  } else if (message.type === 'unavailable' || message.type === 'busy') {
    endCall();
    showCallError(message.type);
  } else if (message.type === 'hangup') {
    endCall();
  }
};

function endCall(peerLogin) {
  if (peerLogin && ws.readyState === WebSocket.OPEN) send({ type: 'hangup', to: peerLogin });
  pc?.close();
  pc = undefined;
  localStream?.getTracks().forEach(track => track.stop());
  localStream = undefined;
  remoteVideo.srcObject = null;
}
```

Define `remoteVideo` as a `<video autoplay playsinline>` element. Set the caller's local video element to `localStream` after `getUserMedia`. In production, add an incoming-call accept/decline UI, call timeouts, microphone/camera toggles, reconnect behavior, and error handling for denied permissions and failed ICE negotiation. Keep WebSocket creation, peer connection, and media cleanup in one component/hook so they are not duplicated on re-render.

## Browser constraints

`getUserMedia` requires a secure context: HTTPS in production (localhost is allowed for development). Users must grant microphone/camera permission. A successful WebSocket connection only means signaling is available; it does not prove that WebRTC media can connect. Test with at least two devices and networks, and configure TURN for real-world connectivity.
