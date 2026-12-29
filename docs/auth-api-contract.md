# Auth API contract the Android app expects

The app was written from your backend description, not from your Ktor source, so the exact JSON field names
below are assumptions. **If any differ from your data classes, change them in one place:**
`app/src/main/java/com/remnantbox/app/data/remote/AuthContract.kt` (names the app sends) and, for replies,
`AuthJson.kt` (it already accepts camelCase or snake_case, and values at the top level or inside `data` / `tokens` / `user`).

All bodies are JSON (`Content-Type: application/json`). Tokens go only in `Authorization: Bearer <accessToken>`.

| Call | Method and path | App sends | App expects back |
|---|---|---|---|
| Create account | `POST /auth/register` | `{"username","email","password"}` | any 2xx |
| Verify email | `POST /auth/verify` | `{"token"}` (43 chars) | any 2xx |
| Resend token | `POST /auth/resend-verification` | `{"email"}` | any 2xx (always 200 is fine) |
| Log in | `POST /auth/login` | `{"identifier","password","deviceName"}` | `{"accessToken","refreshToken", ...}`; optional `user` or flat `userId`/`username`/`email` |
| Refresh | `POST /auth/refresh` | `{"refreshToken"}` | `{"accessToken","refreshToken"}` (the rotated pair) |
| Log out | `POST /auth/logout` | `{"refreshToken"}` (+ Bearer header if the app still has one) | any 2xx; failures are ignored |
| Forgot password | `POST /auth/forgot-password` | `{"email"}` | any 2xx |
| Reset password | `POST /auth/reset-password` | `{"token","newPassword"}` | any 2xx |
| Profile | `GET /me` | Bearer header | `{"id"/"userId","username","email"}` |

## Errors
Non-2xx replies are read as `{"error":"CODE","message":"text"}` (also accepted: `"code"`, or `"error":{"code","message"}`).
Codes the app understands: `INVALID_CREDENTIALS`, `EMAIL_NOT_VERIFIED`, `ACCOUNT_INACTIVE`, `INVALID_OR_EXPIRED_TOKEN`,
`TOO_MANY_ATTEMPTS`. Without a code the HTTP status is used: 429 too many attempts, 401 unauthorised, 409 conflict
(for example username taken), other 4xx validation (the `message` is shown to the student), 5xx server problem.

## The user id
The app needs a stable user id to keep each account's study data separate. It takes it from the login reply
(`userId`/`id`) or, if absent, from the access token's `sub` claim (also `userId`, `uid`, `id`).
If the server provides neither, login fails with "Something went wrong on our side".

## Session rules the app follows
- Access token: 15 minutes. The app refreshes it when it has expired, or after a 401, **one refresh at a time**.
  Your server treats a replayed old refresh token as theft and revokes every session, so the app never sends
  two refreshes at once and saves each new pair to disk before using it.
- A refresh rejected with 401/403/400 ends the session ("Your session ended"). Being offline or a 5xx does not.
- Release builds only talk to `https://`. Debug builds may use plain `http://` to the hosts listed in
  `app/src/debug/res/xml/network_security_config.xml`.
