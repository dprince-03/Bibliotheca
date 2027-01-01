# auth workflow

Proves who a person is: credentials, sessions, tokens and two-step sign-in.

**Built.** Slice 1. Pupil sign-in comes in slice 10.

## The whole workflow

```mermaid
flowchart LR
  up[Sign up] --> verify[Verify email] --> in[Sign in]
  in -->|Two-step is on| code[Enter a code] --> session[Session]
  in -->|Two-step is off| session
  session --> refresh[Swap the refresh token<br/>every 10 minutes] --> session
  session --> switch[Switch role] --> session
  session --> out[Sign out]
  forgot[Forgot password] --> reset[Reset it<br/>every session ends] --> in
```

## Contents

- [Sign up: POST /v1/accounts](#sign-up-post-v1accounts)
- [Ask for a new verification link: POST /v1/email-verification-links](#ask-for-a-new-verification-link-post-v1email-verification-links)
- [Verify an email: POST /v1/email-verifications](#verify-an-email-post-v1email-verifications)
- [Sign in: POST /v1/sessions](#sign-in-post-v1sessions)
- [Finish with a code: POST /v1/sessions/two-step](#finish-with-a-code-post-v1sessionstwo-step)
- [Stay signed in: POST /v1/tokens](#stay-signed-in-post-v1tokens)
- [List sessions: GET /v1/sessions](#list-sessions-get-v1sessions)
- [Sign out here: DELETE /v1/sessions/current](#sign-out-here-delete-v1sessionscurrent)
- [Sign out one session: DELETE /v1/sessions/{session_id}](#sign-out-one-session-delete-v1sessionssession_id)
- [Sign out everywhere else: POST /v1/sessions/others/removals](#sign-out-everywhere-else-post-v1sessionsothersremovals)
- [Ask for a password reset: POST /v1/password-reset-links](#ask-for-a-password-reset-post-v1password-reset-links)
- [Set a new password: POST /v1/password-resets](#set-a-new-password-post-v1password-resets)
- [See two-step status: GET /v1/mfa](#see-two-step-status-get-v1mfa)
- [Start two-step set-up: POST /v1/mfa/totp](#start-two-step-set-up-post-v1mfatotp)
- [Turn two-step on: POST /v1/mfa/totp/confirmations](#turn-two-step-on-post-v1mfatotpconfirmations)
- [Turn two-step off: POST /v1/mfa/totp/removals](#turn-two-step-off-post-v1mfatotpremovals)
- [Replace backup codes: POST /v1/mfa/backup-codes](#replace-backup-codes-post-v1mfabackup-codes)
- [List my roles: GET /v1/me/roles](#list-my-roles-get-v1meroles)
- [Switch role: PUT /v1/sessions/current/tenant](#switch-role-put-v1sessionscurrenttenant)
- [Get the public keys: GET /v1/jwks](#get-the-public-keys-get-v1jwks)
- [Give a service a token: POST /v1/internal/service-tokens](#give-a-service-a-token-post-v1internalservice-tokens)
- [Give an address: GET /v1/internal/accounts/{account_id}/email-address](#give-an-address-get-v1internalaccountsaccount_idemail-address)
- [When events arrive](#when-events-arrive)

## Sign up: `POST /v1/accounts`

Started by: anyone.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is it a valid email<br/>address?"}
  s0 --> s1
  r1("400 EMAIL_INVALID")
  s1 -->|No| r1
  s2{"Is the password 10 to 128<br/>characters, and in no<br/>known breach?"}
  s1 -->|Yes| s2
  r2("400 PASSWORD_TOO_SHORT,<br/>PASSWORD_TOO_LONG or<br/>PASSWORD_BREACHED")
  s2 -->|No| r2
  s3["Hash the password"]
  s2 -->|Yes| s3
  s4{"Does the address already<br/>have an account?"}
  s3 --> s4
  r4("202, and its owner is told<br/>by email that someone tried")
  s4 -->|Yes| r4
  s5["Save the account and a<br/>24-hour verification link"]
  s4 -->|No| s5
  s6[/"Event:<br/>auth.account.registered.v1,<br/>for users"/]
  s5 --> s6
  s7["After saving, ask<br/>notification to send the<br/>link"]
  s6 --> s7
  s8(["202"])
  s7 --> s8
```

- Its owner is told at most 3 times in 30 minutes.
- Both answers are the same 202, so sign-up never shows who has an account.
- If the breach check can't be reached, it is skipped.

## Ask for a new verification link: `POST /v1/email-verification-links`

Started by: anyone.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"No account, already<br/>verified, or 3 sent in 30<br/>minutes?"}
  s0 --> s1
  r1("202, and nothing is sent")
  s1 -->|Yes| r1
  s2["Replace the old link with<br/>a new one"]
  s1 -->|No| s2
  s3["After saving, ask<br/>notification to send it"]
  s2 --> s3
  s4(["202"])
  s3 --> s4
```

- The 202 is sent first and the rest happens in the background, so the time it takes says nothing.
- Past the limit, the last link keeps working.

## Verify an email: `POST /v1/email-verifications`

Started by: anyone with the link.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is the link known, unused,<br/>newest and under 24 hours<br/>old?"}
  s0 --> s1
  r1("400<br/>VERIFICATION_LINK_INVALID")
  s1 -->|No| r1
  s2["Use up the link and mark<br/>the email verified"]
  s1 -->|Yes| s2
  s3(["204"])
  s2 --> s3
```

## Sign in: `POST /v1/sessions`

Started by: anyone.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is the address free of a<br/>lock?"}
  s0 --> s1
  r1("429 SIGN_IN_LOCKED, with<br/>Retry-After")
  s1 -->|No| r1
  s2{"Are the email and password<br/>right?"}
  s1 -->|Yes| s2
  r2("401 SIGN_IN_FAILED, and the<br/>failure is counted")
  s2 -->|No| r2
  s3["Clear the count of<br/>failures"]
  s2 -->|Yes| s3
  s4{"Is the account not<br/>suspended?"}
  s3 --> s4
  r4("403 ACCOUNT_SUSPENDED")
  s4 -->|No| r4
  s5{"Is two-step sign-in on,<br/>and the device not<br/>remembered?"}
  s4 -->|Yes| s5
  r5("202 with a challenge that<br/>lasts 5 minutes")
  s5 -->|Yes| r5
  s6["Start a session"]
  s5 -->|No| s6
  s7[/"Event:<br/>auth.session.started.v1,<br/>for notification"/]
  s6 --> s7
  s8(["201 with an access token<br/>and a refresh token"])
  s7 --> s8
```

- A device is remembered for 30 days after a code was entered there with "remember this device". The password is still needed.
- Someone with a role in an organisation always needs a code. A session that skipped it can't act for an organisation.
- Ten failures in 15 minutes lock the address for 15 minutes. The owner is told by email.
- An address with no account takes as long and gives the same answer as a wrong password.
- Only a few passwords are checked at once, because each check needs much memory. A request that waits over a second gets 503 TOO_BUSY. Sign-up and password reset share this limit.

## Finish with a code: `POST /v1/sessions/two-step`

Started by: someone with a challenge from sign-in.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is the challenge unused,<br/>under 5 minutes old and<br/>under 5 wrong codes?"}
  s0 --> s1
  r1("401 MFA_CHALLENGE_INVALID,<br/>sign in again")
  s1 -->|No| r1
  s2{"Is the account still<br/>active, with two-step on?"}
  s1 -->|Yes| s2
  r2("401 MFA_CHALLENGE_INVALID")
  s2 -->|No| r2
  s3{"Is the app code or backup<br/>code right?"}
  s2 -->|Yes| s3
  r3("401 MFA_CODE_INVALID, and<br/>the try is counted; 429<br/>MFA_LOCKED after 10")
  s3 -->|No| r3
  s4["Use up the code and the<br/>challenge"]
  s3 -->|Yes| s4
  s5["Start a session"]
  s4 --> s5
  s6[/"Event:<br/>auth.session.started.v1,<br/>for notification"/]
  s5 --> s6
  s7(["201 with an access token<br/>and a refresh token"])
  s6 --> s7
```

- With `remember_device`, the answer also holds a device token for 30 days. Staff get none.
- Ten wrong codes in 15 minutes, here or in the two-step settings, lock codes for that account for 15 minutes.

## Stay signed in: `POST /v1/tokens`

Started by: someone with a refresh token.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is the token known, and<br/>its session still going?"}
  s0 --> s1
  r1("401 REFRESH_TOKEN_INVALID")
  s1 -->|No| r1
  s2{"Is this the token's first<br/>use?"}
  s1 -->|Yes| s2
  r2("401 REFRESH_TOKEN_INVALID,<br/>and the session ends")
  s2 -->|No| r2
  s3{"Is the account still there<br/>and not suspended?"}
  s2 -->|Yes| s3
  r3("401 REFRESH_TOKEN_INVALID")
  s3 -->|No| r3
  s4["Replace the refresh token"]
  s3 -->|Yes| s4
  s5["Read the person's roles<br/>again"]
  s4 --> s5
  s6(["200 with a new access<br/>token and refresh token"])
  s5 --> s6
```

- A second use means someone has a copy, so both copies stop working.
- A session ends after 30 days unused, or 90 days in all.
- If every role in the chosen tenant was taken away, the session goes back to reader.

## List sessions: `GET /v1/sessions`

Started by: a signed-in person.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is there a token?"}
  s0 --> s1
  r1("401 UNAUTHENTICATED")
  s1 -->|No| r1
  s2{"Does the token belong to a<br/>session?"}
  s1 -->|Yes| s2
  r2("400 NOT_A_SESSION_TOKEN")
  s2 -->|No| r2
  s3["Find this person's<br/>sessions, and leave out<br/>the ended ones"]
  s2 -->|Yes| s3
  s4(["200 with up to 100, most<br/>recently used first"])
  s3 --> s4
```

## Sign out here: `DELETE /v1/sessions/current`

Started by: a signed-in person.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Does the token belong to a<br/>session?"}
  s0 --> s1
  r1("400 NOT_A_SESSION_TOKEN")
  s1 -->|No| r1
  s2["End this session, so its<br/>refresh token stops at<br/>once"]
  s1 -->|Yes| s2
  s3(["204"])
  s2 --> s3
```

- An access token already given out works until it expires, at most 10 minutes.

## Sign out one session: `DELETE /v1/sessions/{session_id}`

Started by: a signed-in person.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is it someone else's, or<br/>already ended?"}
  s0 --> s1
  r1("204, and nothing changes")
  s1 -->|Yes| r1
  s2["End that session"]
  s1 -->|No| s2
  s3(["204"])
  s2 --> s3
```

## Sign out everywhere else: `POST /v1/sessions/others/removals`

Started by: a signed-in person.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Does the token belong to a<br/>session?"}
  s0 --> s1
  r1("400 NOT_A_SESSION_TOKEN")
  s1 -->|No| r1
  s2["End every session but<br/>this one, and forget every<br/>remembered device"]
  s1 -->|Yes| s2
  s3(["204"])
  s2 --> s3
```

## Ask for a password reset: `POST /v1/password-reset-links`

Started by: anyone.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"No account, a suspended<br/>one, or 3 sent in 30<br/>minutes?"}
  s0 --> s1
  r1("202, and nothing is sent")
  s1 -->|Yes| r1
  s2["Replace any old link with<br/>a new 30-minute one"]
  s1 -->|No| s2
  s3["After saving, ask<br/>notification to send it"]
  s2 --> s3
  s4(["202"])
  s3 --> s4
```

- The 202 is sent first and the rest happens in the background, so the time it takes says nothing.
- Past the limit, the last link keeps working.

## Set a new password: `POST /v1/password-resets`

Started by: anyone with the link.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is the new password<br/>acceptable?"}
  s0 --> s1
  r1("400 PASSWORD_TOO_SHORT,<br/>PASSWORD_TOO_LONG or<br/>PASSWORD_BREACHED, and the<br/>link still works")
  s1 -->|No| r1
  s2{"Is the link known, unused,<br/>newest and under 30<br/>minutes old?"}
  s1 -->|Yes| s2
  r2("400 RESET_LINK_INVALID")
  s2 -->|No| r2
  s3["Save the password, and<br/>mark the email verified"]
  s2 -->|Yes| s3
  s4["End every session, forget<br/>every remembered device<br/>and lift any lock"]
  s3 --> s4
  s5[/"Event:<br/>audit.action.recorded.v1:<br/>auth.password.reset"/]
  s4 --> s5
  s6["After saving, ask<br/>notification to send<br/>#quot;password changed#quot;"]
  s5 --> s6
  s7(["204"])
  s6 --> s7
```

- Two-step sign-in stays on. A reset proves the mailbox, not the authenticator app.
- The exception is an address nobody had verified. Someone else may have signed up with it, so the reset turns two-step sign-in off.

## See two-step status: `GET /v1/mfa`

Started by: a signed-in person.

```mermaid
flowchart TD
  s0(["Request"])
  s1["Look up the authenticator<br/>app and count the backup<br/>codes left"]
  s0 --> s1
  s2(["200 with on or off, and<br/>the number of codes"])
  s1 --> s2
```

## Start two-step set-up: `POST /v1/mfa/totp`

Started by: a signed-in person.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is two-step sign-in off?"}
  s0 --> s1
  r1("409 MFA_ALREADY_ON")
  s1 -->|No| r1
  s4{"Is the password right?"}
  s1 -->|Yes| s4
  r4("400 PASSWORD_WRONG, and<br/>the try is counted; 429<br/>MFA_LOCKED after 10")
  s4 -->|No| r4
  s2["Make a secret and save it<br/>as not yet confirmed"]
  s4 -->|Yes| s2
  s3(["201 with the secret and<br/>the link for a QR code,<br/>shown once"])
  s2 --> s3
```

- It asks for the password again, so a stolen access token alone can't lock the owner out.

## Turn two-step on: `POST /v1/mfa/totp/confirmations`

Started by: a signed-in person.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Was set-up started?"}
  s0 --> s1
  r1("409 MFA_NOT_ON")
  s1 -->|No| r1
  s2{"Is two-step sign-in still<br/>off?"}
  s1 -->|Yes| s2
  r2("409 MFA_ALREADY_ON")
  s2 -->|No| r2
  s3{"Is the first code from the<br/>app right?"}
  s2 -->|Yes| s3
  r3("400 MFA_CODE_INVALID")
  s3 -->|No| r3
  s4["Turn it on and make ten<br/>backup codes"]
  s3 -->|Yes| s4
  s5[/"Event:<br/>audit.action.recorded.v1:<br/>auth.mfa.enabled"/]
  s4 --> s5
  s6(["200 with the backup<br/>codes, shown once"])
  s5 --> s6
```

## Turn two-step off: `POST /v1/mfa/totp/removals`

Started by: a signed-in person.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is two-step sign-in on?"}
  s0 --> s1
  r1("409 MFA_NOT_ON")
  s1 -->|No| r1
  s2{"Is the app code or backup<br/>code right?"}
  s1 -->|Yes| s2
  r2("400 MFA_CODE_INVALID, and<br/>the try is counted; 429<br/>MFA_LOCKED after 10")
  s2 -->|No| r2
  s3["Remove the app, its backup<br/>codes and every remembered<br/>device"]
  s2 -->|Yes| s3
  s4[/"Event:<br/>audit.action.recorded.v1:<br/>auth.mfa.disabled"/]
  s3 --> s4
  s5(["204"])
  s4 --> s5
```

- Sessions acting for an organisation go back to reader, because staff roles need two-step sign-in.
- It needs a code, so a stolen session alone can't turn it off.

## Replace backup codes: `POST /v1/mfa/backup-codes`

Started by: a signed-in person.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is two-step sign-in on?"}
  s0 --> s1
  r1("409 MFA_NOT_ON")
  s1 -->|No| r1
  s2{"Is the app code or backup<br/>code right?"}
  s1 -->|Yes| s2
  r2("400 MFA_CODE_INVALID, and<br/>the try is counted; 429<br/>MFA_LOCKED after 10")
  s2 -->|No| r2
  s3["Replace the old codes<br/>with ten new ones"]
  s2 -->|Yes| s3
  s4[/"Event:<br/>audit.action.recorded.v1:<br/>auth.backup-codes.replaced"/]
  s3 --> s4
  s5(["200 with the new codes,<br/>shown once"])
  s4 --> s5
```

## List my roles: `GET /v1/me/roles`

Started by: a signed-in person.

```mermaid
flowchart TD
  s0(["Request"])
  s1["Read auth's own copy of<br/>the person's roles"]
  s0 --> s1
  s2(["200 with each tenant and<br/>the roles held there"])
  s1 --> s2
```

- The copy comes from `users.role.granted.v1` and `users.role.revoked.v1`. Each names its grant, so a role that arrives after its own end is not brought back.

## Switch role: `PUT /v1/sessions/current/tenant`

Started by: a signed-in person.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Does the token belong to a<br/>session?"}
  s0 --> s1
  r1("400 NOT_A_SESSION_TOKEN")
  s1 -->|No| r1
  s2{"Is the session still<br/>going, and the account not<br/>suspended?"}
  s1 -->|Yes| s2
  r2("401 SESSION_ENDED")
  s2 -->|No| r2
  s3{"Going back to reader?"}
  s2 -->|Yes| s3
  r3("200 with a reader token")
  s3 -->|Yes| r3
  s4{"Does the person hold a<br/>role in that tenant?"}
  s3 -->|No| s4
  r4("403 NO_ROLE_IN_TENANT")
  s4 -->|No| r4
  s5{"Did this session pass<br/>two-step sign-in?"}
  s4 -->|Yes| s5
  r5("403 TWO_STEP_REQUIRED")
  s5 -->|No| r5
  s6[/"Event:<br/>audit.action.recorded.v1:<br/>auth.staff.signed-in"/]
  s5 -->|Yes| s6
  s7["Remember the choice in<br/>the session"]
  s6 --> s7
  s8(["200 with an access token<br/>for that one tenant"])
  s7 --> s8
```

## Get the public keys: `GET /v1/jwks`

Started by: the gateway and every service.

```mermaid
flowchart TD
  s0(["Request"])
  s1["Collect the keys in use,<br/>the next one and the one<br/>just retired"]
  s0 --> s1
  s2(["200, which may be kept<br/>for 5 minutes"])
  s1 --> s2
```

## Give a service a token: `POST /v1/internal/service-tokens`

Started by: another service, with its own secret (ADR 0024).

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Are the service's name and<br/>secret right?"}
  s0 --> s1
  r1("401 SERVICE_SECRET_INVALID")
  s1 -->|No| r1
  s2{"Is the service it wants to<br/>call on its list?"}
  s1 -->|Yes| s2
  r2("403 AUDIENCE_NOT_ALLOWED")
  s2 -->|No| r2
  s3["Sign a token that opens<br/>only that service"]
  s2 -->|Yes| s3
  s4(["200 with a token that<br/>lasts one minute"])
  s3 --> s4
```

- `notification` may call `auth`, `library` may call `notification` and `files`, and `files` may call `library`.

## Give an address: `GET /v1/internal/accounts/{account_id}/email-address`

Started by: `notification` only (ADR 0023).

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is it a service token from<br/>notification, made for<br/>auth?"}
  s0 --> s1
  r1("401")
  s1 -->|No| r1
  s2{"Does the account exist?"}
  s1 -->|Yes| s2
  r2("404 ACCOUNT_NOT_FOUND")
  s2 -->|No| r2
  s3(["200 with the address and<br/>whether it is verified"])
  s2 -->|Yes| s3
```

## When events arrive

Started by: Kafka, not a client.

```mermaid
flowchart TD
  s0(["Start"])
  s1["Which event is it?"]
  s0 --> s1
  s2["users.role.granted.v1 or<br/>revoked.v1: change auth's<br/>copy of the roles"]
  s1 --> s2
  s3["users.account.suspended.v1:<br/>block the account and end<br/>its sessions"]
  s1 --> s3
  s4["users.account.deleted.v1:<br/>erase credentials,<br/>sessions and roles"]
  s1 --> s4
  s5(["Done. A repeat changes<br/>nothing"])
  s2 --> s5
  s3 --> s5
  s4 --> s5
```

---

[All workflows](README.md) · Service: [`services/auth`](../../services/auth/README.md) · Contract: [`contracts/openapi/auth/v1.yaml`](../../contracts/openapi/auth/v1.yaml)
