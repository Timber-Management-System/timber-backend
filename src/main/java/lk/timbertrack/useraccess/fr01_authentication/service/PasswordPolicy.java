package lk.timbertrack.useraccess.fr01_authentication.service;

import lk.timbertrack.core.error.ApiException;

/**
 * FR-01.11 password policy: 8 to 128 characters with an upper-case letter, a number and a symbol.
 * Used for change, reset, invite and admin temporary passwords. The frontend shows the same rules
 * (schemas/password.ts); the server is the one that enforces them.
 */
public final class PasswordPolicy {

    public static final int MIN_LENGTH = 8;
    public static final int MAX_LENGTH = 128;
    public static final String RULE = "Use at least 8 characters with an upper-case letter, a number and a symbol";

    private PasswordPolicy() {
    }

    public static boolean isValid(String password) {
        if (password == null || password.length() < MIN_LENGTH || password.length() > MAX_LENGTH) {
            return false;
        }
        boolean upper = password.chars().anyMatch(Character::isUpperCase);
        boolean digit = password.chars().anyMatch(Character::isDigit);
        boolean symbol = password.chars().anyMatch(c -> !Character.isLetterOrDigit(c) && !Character.isWhitespace(c));
        return upper && digit && symbol;
    }

    public static void check(String password) {
        if (!isValid(password)) {
            throw new ApiException(AuthErrorCode.PASSWORD_POLICY, RULE);
        }
    }
}
