# Cash payment: frontend guide

Cash payment records the amount collected at checkout, validates it against the order total, computes change, and marks the order payment as paid. The cashier/customer-facing frontend should only show confirmation after the API returns success.

## Endpoint

`POST /api/v1/krqr/cash`

The endpoint is part of `BaKongController` and uses the application's `/api/v1` context path. It requires an authenticated user and CSRF protection, as do the other payment endpoints. Obtain a CSRF token from `GET /api/v1/auth/csrf`, then send the token using the returned `headerName`. Include `Authorization: Bearer <accessToken>` for bearer authentication and `credentials: "include"` when using session cookies.

## Request

Send the order ID and the amount physically received. Use a decimal number with at most two currency decimal places. `cashReceived` must be positive and at least the order total.

```http
POST /api/v1/krqr/cash
Content-Type: application/json
Authorization: Bearer <accessToken>
<csrf-header-name>: <csrf-token>
```

```json
{
  "orderId": "<order UUID>",
  "cashReceived": 25.00
}
```

The backend calculates the payable total from the stored order; do not send or trust a frontend-calculated total. `currency` and `gatewayTransactionId` exist in the request DTO but are not currently used by cash payment. The amount and change use the order's currency/scale as stored; no currency conversion is performed.

## Success response

The server returns HTTP `201 Created` in the standard `SingleResponse` envelope:

```json
{
  "message": "Cash payment successful",
  "data": {
    "paymentId": "<payment UUID>",
    "orderId": "<order UUID>",
    "orderNumber": "ORD-123",
    "total": 19.99,
    "cashReceived": 25.00,
    "changeReturned": 5.01,
    "status": "PAID",
    "paidDate": "2026-12-20T10:15:30",
    "paymentMethod": "CASH"
  }
}
```

Read the payment result from `response.data`. Show the order number, amount received, and `changeReturned` to the cashier/customer. The backend records payment and clears the user's active cart and marks available item barcodes sold.

## Errors and frontend behavior

- `400 Bad Request`: missing/invalid fields or cash received is less than the current order total. Explain the shortage and allow the cashier to enter a new amount.
- `404 Not Found`: the order does not exist. Return the user to order selection or refresh the order.
- `409 Conflict`: a payment record already exists for this order. Do not submit cash payment again; reload the order/payment state and handle the existing payment.

```ts
type CashPaymentResult = {
  paymentId: string;
  orderId: string;
  orderNumber: string;
  total: number;
  cashReceived: number;
  changeReturned: number;
  status: "PAID";
  paidDate: string;
  paymentMethod: "CASH";
};

async function payByCash(
  orderId: string,
  cashReceived: number,
  accessToken: string,
  csrf: { headerName: string; token: string },
): Promise<CashPaymentResult> {
  const response = await fetch(`${API_BASE}/krqr/cash`, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      Authorization: `Bearer ${accessToken}`,
      [csrf.headerName]: csrf.token,
    },
    credentials: "include",
    body: JSON.stringify({ orderId, cashReceived }),
  });

  const body = await response.json();
  if (!response.ok) {
    throw new Error(body.message ?? `Cash payment failed (${response.status})`);
  }
  return body.data as CashPaymentResult;
}
```

`API_BASE` includes the API origin and `/api/v1`, such as `https://shop.example.com/api/v1`. Never show a successful payment state before the server responds with a successful HTTP status and `data.status === "PAID"`.
