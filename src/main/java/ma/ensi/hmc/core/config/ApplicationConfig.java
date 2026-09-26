package ma.ensi.hmc.core.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import ma.ensi.hmc.modules.users.repository.UserRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Collections;

@Configuration
@RequiredArgsConstructor
public class ApplicationConfig {

    private final UserRepository userRepository;

    @Bean
    public ObjectMapper objectMapper() {
        return new ObjectMapper();
    }

    @Bean
    public UserDetailsService userDetailsService() {
        return identifier -> {
            ma.ensi.hmc.modules.users.model.User user;

            if (identifier.contains("@")) {
                user = userRepository.findByEmail(identifier)
                        .orElseThrow(() -> new UsernameNotFoundException("User not found by email: " + identifier));
            } else {
                try {
                    Long id = Long.valueOf(identifier);
                    user = userRepository.findById(id)
                            .orElseThrow(() -> new UsernameNotFoundException("User not found by ID: " + id));
                } catch (NumberFormatException e) {
                    throw new UsernameNotFoundException("Invalid identifier format: " + identifier);
                }
            }

            return new org.springframework.security.core.userdetails.User(
                    user.getEmail() != null ? user.getEmail() : user.getId().toString(),
                    user.getPassword() != null ? user.getPassword() : "",
                    Collections.singletonList(new SimpleGrantedAuthority(user.getRole().name()))
            );
        };
    }

    @Bean
    public AuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider(userDetailsService());
        authProvider.setPasswordEncoder(passwordEncoder());
        return authProvider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) {
        return config.getAuthenticationManager();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}