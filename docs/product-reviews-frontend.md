# Product reviews and replies: frontend guide

The API base path is `/api/v1`. There is no frontend source tree in this repository; use this contract to build the product review UI.

## Product page

Load the rating summary and the first review page independently:

```http
GET /api/v1/products/{productId}/reviews/summary
GET /api/v1/products/{productId}/reviews?page=0&size=10&sort=createdAt,desc
```

The summary contains `averageRating`, `totalReviews`, and `ratingDistribution` (counts for stars 5 through 1). Show the average and star counts above the review list. The review list uses a paginated response: render `content`, and use `number`, `size`, `totalPage`, `totalElements`, `hasNext`, and `hasPrevious` for pagination or a “Load more” button. Reviews include `id`, `productId`, `userDisplayName`, `rating` (1–5), `comment`, `verifiedPurchase`, `helpfulCount`, `createdAt`, and `replies`.

Each reply includes `id`, `reviewId`, `userDisplayName`, `comment`, and `createdAt`. Display replies beneath their parent review in oldest-first order. A review can have multiple replies from different signed-in users.

## Create or update a review

Only signed-in users can submit a review. Send the access JWT as a bearer token and include the CSRF header required by the auth setup for state-changing requests:

```http
POST /api/v1/products/{productId}/reviews
Authorization: Bearer <accessToken>
Content-Type: application/json
```

```json
{ "rating": 5, "comment": "Gentle and moisturizing." }
```

The backend takes `productId` from the URL. A user has one review per product; submitting again updates that user's rating and comment. Require a rating from 1 to 5; the comment may be empty and is limited to 2,000 characters. After saving, refresh the summary and review page so rating counts and ordering stay current.

## Reply to a review

Show a reply action for each review to signed-in users. Submit the comment to that review's reply endpoint:

```http
POST /api/v1/products/{productId}/reviews/{reviewId}/replies
Authorization: Bearer <accessToken>
Content-Type: application/json
```

```json
{ "comment": "Thanks for sharing your experience." }
```

The reply body is required and limited to 2,000 characters. The endpoint returns `201 Created` with the created reply. Append it to that review's `replies` list, or refetch the review page. If the API returns `401`, request sign-in and preserve the draft if practical. Include the CSRF header for this POST when required by the current auth configuration.

## Helpful votes

The existing endpoint accepts one vote per user and review:

```http
POST /api/v1/products/{productId}/reviews/{reviewId}/helpful
Authorization: Bearer <accessToken>
Content-Type: application/json
```

```json
{ "helpful": true }
```

Refresh the review or update the helpful count after success. A repeated vote is rejected; disable the vote control after a successful vote in the current UI session.

## UX and accessibility

- Label star controls with their numeric value (for example, “4 out of 5 stars”) and support keyboard selection.
- Provide a clear empty state when there are no reviews, and show loading, validation, and network error states separately.
- Show the reviewer's name, rating, comment, verified purchase indicator, date, helpful count, and replies without treating user text as HTML.
- Keep review and reply forms disabled while submitting to avoid duplicate requests. Enforce the 2,000-character limit in the UI as well as handling backend validation errors.
- Keep public review browsing available without login. Gate review submission, replies, and helpful voting behind authentication; the server remains authoritative.

## Authentication integration

Use the shared API client described in [frontend-auth.md](frontend-auth.md): keep access tokens in memory, send bearer authentication on protected calls, send credentials for cookies, and attach the current CSRF token on unsafe calls when required. The review listing and summary are public GET requests.
