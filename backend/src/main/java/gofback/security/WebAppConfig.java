package gofback.security;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Spring Web MVC configuration for the Gang of Four application.
 * This class configures the Spring context and enables component scanning.
 * TEMPORARILY DISABLED FOR TESTING
 */
//@Configuration
//@EnableWebMvc
//@ComponentScan(basePackages = "gofback")
public class WebAppConfig implements WebMvcConfigurer {
    // Basic configuration for Spring Web MVC
    // Additional configuration can be added here as needed
}