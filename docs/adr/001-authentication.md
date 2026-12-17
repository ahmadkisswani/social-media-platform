# ADR 001: Authentication and the trust boundary

**Status:** accepted

## Context

Endpoints used to take the acting user from request parameters (`?userId=`, `?followerId=`) and were `permitAll`. Anyone could read any feed or act as anyone. The frontend hard-coded user id 1.

## Decision

1. **Identity comes only from a verified token.** auth-service signs RS256 access tokens with its RSA private key (`iss = social-media-auth`, `userId` claim). Only auth-service has the private key; every other component has the public key.
2. **Defense in depth.**
   - The gateway verifies the token and forwards `X-User-Id` / `X-Username`. Client-sent copies of these headers are stripped on every route first.
   - Each service verifies the token again with Spring Security's OAuth2 resource server and reads the caller from `@AuthenticationPrincipal AuthenticatedUser`. Services never read the identity headers, so a request that bypasses the gateway gains nothing.
3. **Short access tokens plus refresh rotation.**
   - The access token lives 15 minutes.
   - The refresh token is 256 random bits, valid for 14 days. It is stored in Redis only as a SHA-256 hash, and each use consumes it atomically (`GETDEL`) and issues a new one.
   - All refresh tokens from one login form a *family*. Presenting an already-used token (a sign of theft) revokes the whole family.
   - Logout revokes the family.
4. **Tokens never touch JavaScript.**
   - Both tokens are httpOnly cookies.
   - The access cookie is `SameSite=Lax`.
   - The refresh cookie is `SameSite=Strict` and scoped to `/api/auth`.
   - `Secure` is on by default and is turned off only for the local HTTP stack.
   - In docker-compose, nginx serves the app and proxies `/api`, so everything is same-origin.
5. **Rate limits at the gateway** use a Redis token bucket:
   - 5 per minute per IP for login, register and refresh;
   - 60 per minute per user for writes.
6. **Ownership.** Writes act on the caller only. Deleting a post checks the author: 403 for anyone else, 404 if missing.

## Consequences

- A stolen access token works for at most 15 minutes. Revoking access tokens immediately would need a deny-list check on every request; we accept the 15-minute window.
- CSRF protection is off, relying on `SameSite` cookies. If the API is ever called cross-site with cookies, add a CSRF token or require a custom header.
- `GET /api/users/{id}/followers` stays open inside the network for the feed-service fan-out call. Follower lists are public data. A service-to-service token is a later improvement.
- The IP rate-limit key uses the socket address. Behind a load balancer, switch to `XForwardedRemoteAddressResolver` with the trusted proxy count.
