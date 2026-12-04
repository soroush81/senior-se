package com.ega.identity;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/** The authenticated user as stored in the (JDBC) session. Serializable; holds no password after login. */
public final class EgaPrincipal implements UserDetails, CredentialsContainer {

    private final long userId;
    private final UUID publicId;
    private final String email;
    private final Role role;
    private final boolean active;
    private String passwordHash;

    EgaPrincipal(UserAccount account) {
        this.userId = account.id();
        this.publicId = account.publicId();
        this.email = account.email();
        this.role = account.role();
        this.active = account.active();
        this.passwordHash = account.passwordHash();
    }

    public long userId() { return userId; }

    public UUID publicId() { return publicId; }

    public Role role() { return role; }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getPassword() { return passwordHash; }

    @Override
    public String getUsername() { return email; }

    @Override
    public boolean isEnabled() { return active; }

    @Override
    public void eraseCredentials() { passwordHash = null; }
}
