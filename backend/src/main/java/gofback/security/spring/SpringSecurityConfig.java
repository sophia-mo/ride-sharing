package gofback.security.spring;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

import static org.springframework.security.config.Customizer.withDefaults;

@Configuration
@EnableWebSecurity
public class SpringSecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {

        AuthenticationManagerBuilder authBuilder = http.getSharedObject(AuthenticationManagerBuilder.class);
        authBuilder.userDetailsService(userDetailsService())
                .passwordEncoder(passwordEncoder());
        AuthenticationManager authenticationManager = authBuilder.build();

        http
                //.csrf(csrf -> csrf.disable()) //uncomment to disable csrf
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/admin.jsp").hasRole("ADMIN")
                        .requestMatchers("/user.jsp").hasRole("USER")
                        .requestMatchers("/all.jsp").permitAll()
                        .anyRequest().authenticated())
                .formLogin(withDefaults())
                .authenticationManager(authenticationManager)
                .logout(withDefaults());
        return http.build();
    }

    @Bean
    public UserDetailServiceImpl userDetailsService() {
        return new UserDetailServiceImpl();
    }

    @Bean
    public BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

}
