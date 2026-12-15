# Error codes

All errors return `ApiError { code, message, fieldErrors, traceId }`. The frontend shows `message`
and uses `code` to decide what to do. Messages are written for the end user: short, no technical words,
no stack traces.

## Platform errors (`core/error/PlatformErrorCode`)

| Code | HTTP | When |
| --- | --- | --- |
| `VALIDATION_FAILED` | 400 | A field is missing or wrong (`fieldErrors` lists them), or a bad parameter |
| `UNAUTHENTICATED` | 401 | Not signed in, or the session expired |
| `BAD_CREDENTIALS` | 401 | Wrong e-mail or password |
| `FORBIDDEN` | 403 | Signed in but the role does not have the permission |
| `CSRF_INVALID` | 403 | Missing or wrong `X-XSRF-TOKEN` header |
| `ACCOUNT_DISABLED` | 403 | The user is deactivated |
| `NOT_FOUND` | 404 | No row with that id (or not visible to this user) |
| `METHOD_NOT_ALLOWED` | 405 | Wrong HTTP method |
| `VERSION_CONFLICT` | 409 | Someone saved the row first: reload |
| `DATA_CONFLICT` | 409 | A unique value is taken, or a database rule failed |
| `INVALID_STATUS` | 409 | The action is not allowed in the current status |
| `IDEMPOTENCY_IN_PROGRESS` | 409 | The same Idempotency-Key is still being processed |
| `FILE_TOO_LARGE` | 413 | Upload is bigger than the limit |
| `FILE_TYPE_NOT_ALLOWED` | 415 | Upload type is not allowed (checked on the content, not the name) |
| `IDEMPOTENCY_KEY_REUSED` | 422 | Same Idempotency-Key with a different body |
| `ACCOUNT_LOCKED` | 423 | Too many failed sign-ins or codes (15 minutes) or locked by an admin |
| `RATE_LIMITED` | 429 | Too many requests (sign-in) |
| `INTERNAL_ERROR` | 500 | A bug. The log has the details under the `traceId` |
| `NOT_IMPLEMENTED` | 501 | The endpoint exists but its FR is not finished yet |

## User access errors (`useraccess/fr01_authentication/service/AuthErrorCode`)

FR-01 and FR-02 use the names from the SRS and the frontend. Sign-in no longer returns `BAD_CREDENTIALS` or
`ACCOUNT_DISABLED`: it returns `INVALID_CREDENTIALS` and `ACCOUNT_DEACTIVATED`.

| Code | HTTP | When |
| --- | --- | --- |
| `INVALID_CREDENTIALS` | 401 | Wrong e-mail, employee ID or password (never says which) |
| `ACCOUNT_DEACTIVATED` | 403 | A deactivated user tried to sign in |
| `PASSWORD_CHANGE_REQUIRED` | 403 | The user must change their password before using the rest of the API |
| `INVALID_CODE` | 400 | Wrong, used or expired authenticator, backup or reset code |
| `PASSWORD_POLICY` | 400 | The new password breaks the policy or reuses one of the last 5 |
| `WRONG_CURRENT_PASSWORD` | 400 | Change password: the current password is wrong |
| `EMAIL_TAKEN` | 409 | Another user has this e-mail |
| `EMPLOYEE_ID_TAKEN` | 409 | Another user has this employee ID |
| `ROLE_EXISTS` | 409 | A role with this code exists |
| `LAST_ADMIN` | 409 | The change would leave no active Administrator |
| `OWN_ACCOUNT` | 409 | An admin tried to lock or deactivate their own account |

## Business rule errors (`businessrules/BusinessRuleCode`)

| Code | Rule | HTTP |
| --- | --- | --- |
| `PERMIT_QUOTA_EXCEEDED` | BR-01 | 422 |
| `PROTECTED_SPECIES_BLOCKED` | BR-02 | 422 |
| `TRACE_LINK_REQUIRED` | BR-03 | 422 |
| `TRANSPORT_PERMIT_INVALID` | BR-04 | 422 |
| `STOCK_INSUFFICIENT` | BR-05 | 422 |
| `PERMIT_NOT_VALID` | BR-06 | 422 |
| `SELF_APPROVAL_NOT_ALLOWED` | BR-07 | 403 |
| `CREDIT_HOLD` | BR-08 | 422 |
| `DELETE_NOT_ALLOWED` | BR-09 | 405 |
| `ENTRY_DEADLINE_PASSED` | BR-10 | 422 |
| `EXPORT_DOCS_INCOMPLETE` | BR-12 | 422 |
| `VOLUME_SETTINGS_LOCKED` | BR-13 | 409 |
| `YIELD_WASTAGE_MISMATCH` | BR-14 | 422 |
| `BARK_BASIS_MISMATCH` | BR-15 | 422 |

BR-11 (transport tolerance) does not throw: it returns a result, and a trip outside tolerance gets a variance case.

## How to throw

```java
// a platform error
throw new ApiException(PlatformErrorCode.INVALID_STATUS, "Only an ACTIVE permit can be suspended");

// a business rule: call the rule, it throws BusinessRuleViolation with the right code
StockAvailabilityRule.check(item.getOnHandM3(), item.getReservedM3(), request.quantityM3());

// not found
throw new NotFoundException("sales.customers", id);
```

Need a new code? Business rule codes belong to the admins (`BusinessRuleCode`). Ask in an issue.
