package com.ega.identity;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
class EgaUserDetailsService implements UserDetailsService {

    private final UserRepository users;

    EgaUserDetailsService(UserRepository users) {
        this.users = users;
    }

    @Override
    public UserDetails loadUserByUsername(String email) {
        return users.findByEmail(email).map(EgaPrincipal::new)
                .orElseThrow(() -> new UsernameNotFoundException("not found"));
    }
}
