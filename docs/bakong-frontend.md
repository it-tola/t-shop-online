# Bakong QR payment: frontend guide

The backend creates the KHQR and checks payment with Bakong. The frontend must send the returned QR string to a QR renderer and must never call Bakong's Open API directly or expose the Bakong access token.

## Endpoints

The application context path is `/api/v1`. These endpoints require a signed-in user:

| Action | Method and path |
| --- | --- |
| Create a QR payment | `POST /api/v1/krqr/generateQrcode` |
| Check payment | `POST /api/v1/krqr/checkPayment` |

Unsafe requests use the application's CSRF protection. Fetch `/api/v1/auth/csrf` and send the returned token using its returned `headerName`. Also send `Authorization: Bearer <accessToken>` for a regular user and `credentials: "include"` for session cookies. `POST /krqr/**` is not a CSRF exception.

## 1. Create and display the QR code

Send the order's existing ID and the exact amount/currency due. `transactionId` should be a unique reference for this payment attempt. The server reserves stock when creating the first payment record; do not create a QR until the order is ready for payment.

```http
POST /api/v1/krqr/generateQrcode
Content-Type: application/json
Authorization: Bearer <accessToken>
<csrf-header-name>: <csrf-token>
```

```json
{
  "orderId": "<order UUID>",
  "amount": 19.99,
  "transactionId": "ORDER-123-ATTEMPT-1",
  "email": "buyer@example.com",
  "userName": "Buyer",
  "currency": "USD",
  "payMethod": "BAKONG"
}
```

`email`, `userName`, and `payMethod` are accepted in the request DTO; the QR builder uses the configured merchant details, amount, currency, transaction ID, and order ID. Currency is `USD` or `KHR`; any value other than `USD` currently generates a KHR QR. Use `BAKONG` for `payMethod`.

Successful response (the controller currently returns this map directly, without the usual `data` envelope):

```json
{
  "qr": "000201...",
  "md5": "d60f3db96913029a2af979a1662c1e72",
  "amount": 19.99,
  "transactionId": "ORDER-123-ATTEMPT-1",
  "paymentMethod": "BAKONG"
}
```

Render the `qr` value as a QR image and retain `md5` in memory for payment checking. Do not log or put it in a URL. QR generation failures are currently returned as `{ "error": "..." }`; check for that field before displaying the QR. The generated QR expires after five minutes.

## 2. Poll for payment

After the customer pays, send the MD5 returned from QR creation:

```http
POST /api/v1/krqr/checkPayment
Content-Type: application/json
Authorization: Bearer <accessToken>
<csrf-header-name>: <csrf-token>
```

```json
{ "md5": "d60f3db96913029a2af979a1662c1e72" }
```

The response is Bakong's check-transaction response returned as-is. A successful transaction has `responseCode` equal to `0` and a non-null `data` object. The backend then marks its matching local payment `PAID`, records the paid time, clears the user's active cart items, and marks ordered product barcodes as sold. For a pending or not-found transaction, show that payment is still pending and let the customer retry. Do not treat an HTTP 200 alone as proof of payment: service errors are currently represented as `{ "error": "..." }` in an HTTP 200 response.

Poll every 3–5 seconds while the QR is valid, stop when `data` is present with `responseCode === 0`, when an error needs user action, or after five minutes. Offer a manual retry after network errors; never mark the order paid based only on a frontend timer, QR scan, redirect, or customer claim. Sequential successful checks do not repeat order-completion side effects after the payment is marked paid.

Example polling logic:

```ts
type BakongCheck = {
  responseCode?: number | string;
  data?: unknown;
  error?: string;
};

async function checkBakongPayment(md5: string): Promise<BakongCheck> {
  const response = await fetch(`${API_BASE}/krqr/checkPayment`, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      Authorization: `Bearer ${accessToken}`,
      [csrf.headerName]: csrf.token,
    },
    credentials: "include",
    body: JSON.stringify({ md5 }),
  });

  if (!response.ok) throw new Error(`Payment check failed (${response.status})`);
  return response.json();
}

const result = await checkBakongPayment(md5);
if (result.error) {
  // Show a retryable error; do not report payment success.
} else if (String(result.responseCode) === "0" && result.data) {
  // Show the order confirmation. The backend has verified and recorded payment.
} else {
  // Still pending/not found; continue polling within the QR lifetime.
}
```

`API_BASE` should include the origin and `/api/v1`, for example `https://shop.example.com/api/v1`. The current backend has no Bakong deeplink endpoint; use the returned QR string for the QR payment flow.

## Reference

Bakong's official Open API defines check-by-MD5 as `POST /v1/check_transaction_by_md5` with a required `md5` body parameter and bearer authorization. The backend makes that provider request using its server-side access token: [Bakong Open API documentation](https://bakong.nbc.gov.kh/download/KHQR/integration/Bakong%20Open%20API%20Document.pdf).
