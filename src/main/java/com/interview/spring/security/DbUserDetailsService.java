package com.interview.spring.security;

import com.interview.spring.data.entity.AppUser;
import com.interview.spring.data.repository.AppUserRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * TOPIC: UserDetailsService - how Spring Security loads a user. DaoAuthenticationProvider calls it, then
 * compares the submitted password with the stored hash using the PasswordEncoder.
 * Because this bean exists, Spring Boot does NOT create its default in-memory user ("user" + random password).
 */
@Service
public class DbUserDetailsService implements UserDetailsService {

    private final AppUserRepository users;

    public DbUserDetailsService(AppUserRepository users) {
        this.users = users;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        AppUser user = users.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));
        return User.withUsername(user.getUsername())
                .password(user.getPassword())
                .roles(user.getRoles().split(","))        // adds the ROLE_ prefix
                .disabled(!user.isEnabled())
                .build();
    }
}
