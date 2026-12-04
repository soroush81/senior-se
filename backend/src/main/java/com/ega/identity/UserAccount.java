package com.ega.identity;

import java.util.UUID;

/** A row of identity.users. The password hash never leaves this module. */
record UserAccount(long id, UUID publicId, String email, String passwordHash, String displayName,
                   Role role, boolean active, boolean mustChangePassword) {
}
