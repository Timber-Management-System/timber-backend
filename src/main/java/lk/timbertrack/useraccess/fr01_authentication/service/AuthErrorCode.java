package lk.timbertrack.useraccess.fr01_authentication.service;

import lk.timbertrack.core.error.ErrorCode;

/**
 * Error codes of FR-01 and FR-02 (user access). The names match the SRS and the frontend
 * (auth.types.ts AuthErrorCode, user.types.ts UserErrorCode), so the screens can show the right message.
 */
public enum AuthErrorCode implements ErrorCode {
    /** FR-01.1 wrong e-mail / employee ID or password, without saying which part was wrong. */
    INVALID_CREDENTIALS(401),
    /** FR-01.3 a deactivated user tried to sign in. */
    ACCOUNT_DEACTIVATED(403),
    /** FR-01.12 the user must change their password before doing anything else. */
    PASSWORD_CHANGE_REQUIRED(403),
    /** Wrong, used or expired authenticator, backup or reset code. */
    INVALID_CODE(400),
    /** FR-01.11 the new password breaks the policy or reuses a recent password. */
    PASSWORD_POLICY(400),
    /** Change password: the current password is wrong. */
    WRONG_CURRENT_PASSWORD(400),
    /** FR-02.2 */
    EMAIL_TAKEN(409),
    /** FR-02.2 */
    EMPLOYEE_ID_TAKEN(409),
    /** FR-01.14 a role with this code already exists. */
    ROLE_EXISTS(409),
    /** FR-01.24 / FR-02.7 the change would leave no active Administrator. */
    LAST_ADMIN(409),
    /** An admin tried to lock, deactivate or strip their own account. */
    OWN_ACCOUNT(409);

    private final int httpStatus;

    AuthErrorCode(int httpStatus) {
        this.httpStatus = httpStatus;
    }

    @Override
    public int httpStatus() {
        return httpStatus;
    }
}
