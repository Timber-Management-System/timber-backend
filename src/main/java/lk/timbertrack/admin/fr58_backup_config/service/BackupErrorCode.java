package lk.timbertrack.admin.fr58_backup_config.service;

import lk.timbertrack.core.error.ErrorCode;

/** FR-58 error codes (frontend BACKUP_ERROR_CODES). */
public enum BackupErrorCode implements ErrorCode {
    /** The password typed again for a restore is wrong. */
    INVALID_PASSWORD(422),
    /** The confirmation word is not RESTORE. */
    INVALID_CONFIRMATION(400),
    /** Only a successful backup with a file can be restored. */
    BACKUP_NOT_RESTORABLE(409),
    /** One backup or restore at a time (FR-58.2). */
    OPERATION_IN_PROGRESS(409);

    private final int httpStatus;

    BackupErrorCode(int httpStatus) {
        this.httpStatus = httpStatus;
    }

    @Override
    public int httpStatus() {
        return httpStatus;
    }
}
