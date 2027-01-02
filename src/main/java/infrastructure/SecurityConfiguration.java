package infrastructure;

import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.CsrfConfigurer;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;

/**
 * Every route asks for a session, but signing in and asking what is open (ADR 0047). The mechanisms are those of Spring Security; only the
 * answers are statuses, for the screens to act on, instead of its pages and redirections.
 */
@Configuration
@ConditionalOnWebApplication
class SecurityConfiguration {
    private static final String SIGN_IN = "/api/login";
    private static final String[] CLUBS_AND_COMPETITIONS = {
        "/api/clubs/**", "/api/competitions/**", "/api/communes/**", "/api/postcodes/**", "/api/towns/**"};

    @Bean
    SecurityFilterChain api(HttpSecurity http,
            @Value("${chess-manager.clubs-and-competitions:true}") boolean clubsAndCompetitions) {
        return http
                .authorizeHttpRequests(requests -> {
                    // The answer to a refused or invalid request is written by a second dispatch.
                    requests.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                            .requestMatchers(SIGN_IN, "/api/features").permitAll();
                    // Clubs hold names of people and have no owner: a deployment closes them to everyone.
                    if (!clubsAndCompetitions) {
                        requests.requestMatchers(CLUBS_AND_COMPETITIONS).denyAll();
                    }
                    requests.anyRequest().authenticated();
                })
                .formLogin(form -> form
                        .loginPage(SIGN_IN)
                        .successHandler((request, response, authentication) ->
                                response.setStatus(HttpStatus.NO_CONTENT.value()))
                        .failureHandler((request, response, refusal) ->
                                response.setStatus(HttpStatus.UNAUTHORIZED.value())))
                .logout(logout -> logout
                        .logoutUrl("/api/logout")
                        .logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT)))
                .exceptionHandling(refusals -> refusals
                        .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .requestCache(AbstractHttpConfigurer::disable)
                .csrf(CsrfConfigurer::spa)
                .build();
    }
}
