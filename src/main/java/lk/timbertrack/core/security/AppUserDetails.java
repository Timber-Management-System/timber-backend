package lk.timbertrack.core.security;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/** The signed-in user, stored in the session. Read it with {@link CurrentUser}. */
public class AppUserDetails implements UserDetails, CredentialsContainer {

    private static final long serialVersionUID = 1L;

    private final Long id;
    private final String email;
    private final String fullName;
    private final String status;
    private final Instant lockedUntil;
    private final Long customerId;
    private final List<GrantedAuthority> authorities;
    private String passwordHash;

    public AppUserDetails(Long id, String email, String fullName, String passwordHash, String status, Instant lockedUntil,
            Long customerId, List<GrantedAuthority> authorities) {
        this.id = id;
        this.email = email;
        this.fullName = fullName;
        this.passwordHash = passwordHash;
        this.status = status;
        this.lockedUntil = lockedUntil;
        this.customerId = customerId;
        this.authorities = List.copyOf(authorities);
    }

    public Long getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getFullName() {
        return fullName;
    }

    public Long getCustomerId() {
        return customerId;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isAccountNonLocked() {
        return !"LOCKED".equals(status) && (lockedUntil == null || lockedUntil.isBefore(Instant.now()));
    }

    @Override
    public boolean isEnabled() {
        return !"DEACTIVATED".equals(status);
    }

    @Override
    public void eraseCredentials() {
        this.passwordHash = null;
    }
}
