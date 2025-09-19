package gofback.security.spring;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.User.UserBuilder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import gofback.security.domain.AppUser;

public class UserDetailServiceImpl implements UserDetailsService {

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        AppUser user = findByUsername(username);

        if (user == null) {
            throw new UsernameNotFoundException("User not found: " + username);
        }

        UserBuilder builder = User.withUsername(user.getUsername())
                .password(user.getPassword())
                .roles(user.getRole());

        return builder.build();
    }

    private AppUser findByUsername(String username) {
        if ("user".equals(username)) {
            String hashedPwd = "$2a$10$uWvTqssAHt/pp0InId9XxOVRZPRshdYpwE4ALQiR9H1NoS1k8YSSW"; // userpwd
            return new AppUser("user", hashedPwd, "USER");
        } else if ("admin".equals(username)) {
            String hashedPwd = "$2a$10$ifuMBrG3tQU3XhqCpY7gn.JcH1bDKs0nvBYqj6I31GmZ9eBlWOEYu"; // adminpwd
            return new AppUser("admin", hashedPwd, "ADMIN");
        }
        return null;
    }
}
