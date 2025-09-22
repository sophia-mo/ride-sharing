package gofback.security;

import gofback.datasource.UserDataMapper;
import gofback.domain.User;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Collection;

/**
 * Custom UserDetailsService implementation for Spring Security.
 * Loads user details from the database for authentication.
 */
@Service
public class UserDetailServiceImpl implements UserDetailsService {

    private final UserDataMapper userDataMapper;

    public UserDetailServiceImpl() {
        this.userDataMapper = new UserDataMapper();
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        User user = userDataMapper.findByEmail(email);

        if (user == null) {
            throw new UsernameNotFoundException("User not found with email: " + email);
        }

        return new CustomUserPrincipal(user);
    }

    /**
     * Custom UserDetails implementation that wraps our User domain object
     */
    public static class CustomUserPrincipal implements UserDetails {
        private final User user;

        public CustomUserPrincipal(User user) {
            this.user = user;
        }

        @Override
        public Collection<SimpleGrantedAuthority> getAuthorities() {
            // Convert role to Spring Security authority format
            return Arrays.asList(new SimpleGrantedAuthority("ROLE_" + user.getRole()));
        }

        @Override
        public String getPassword() {
            return user.getPassword();
        }

        @Override
        public String getUsername() {
            return user.getEmail(); // Use email as username
        }

        @Override
        public boolean isAccountNonExpired() {
            return true;
        }

        @Override
        public boolean isAccountNonLocked() {
            return true;
        }

        @Override
        public boolean isCredentialsNonExpired() {
            return true;
        }

        @Override
        public boolean isEnabled() {
            return true;
        }

        // Getter to access the wrapped User object
        public User getUser() {
            return user;
        }

        public String getUserId() {
            return user.getId();
        }

        public String getName() {
            return user.getName();
        }

        public String getEmail() {
            return user.getEmail();
        }

        public String getRole() {
            return user.getRole();
        }
    }
}