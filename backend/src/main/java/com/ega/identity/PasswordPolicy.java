package com.ega.identity;

/** Length-based policy (OWASP ASVS 2.1): 12..128 characters, any characters allowed. */
final class PasswordPolicy {

    static final int MIN_LENGTH = 12;
    static final int MAX_LENGTH = 128;

    private PasswordPolicy() {
    }

    static boolean isAcceptable(String password) {
        if (password == null) {
            return false;
        }
        int length = password.codePointCount(0, password.length());
        return length >= MIN_LENGTH && length <= MAX_LENGTH && !password.isBlank();
    }
}
