package br.ufscar.reservasalas.config;

import br.ufscar.reservasalas.service.UsuarioService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;
import org.springframework.security.web.session.HttpSessionEventPublisher;

@Configuration
public class SecurityConfig {

    @Bean
    public UserDetailsService userDetailsService(UsuarioService usuarios) {
        return ra -> new UsuarioLogado(usuarios.buscarParaLogin(ra));
    }

    @Bean
    public SessionRegistry sessionRegistry() {
        return new SessionRegistryImpl();
    }

    @Bean
    public HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, SessionRegistry sessions) throws Exception {
        http.authorizeHttpRequests(auth -> auth
                        .requestMatchers("/", "/login", "/cadastro", "/recuperar-senha",
                                "/redefinir-senha", "/error", "/css/**", "/js/**", "/webjars/**").permitAll()
                        .requestMatchers("/admin/**").hasRole("ADMINISTRADOR")
                        .requestMatchers("/reservas", "/reservas/**", "/minhas-reservas").hasRole("ALUNO")
                        .anyRequest().authenticated())
                .formLogin(login -> login.loginPage("/login").usernameParameter("ra").passwordParameter("senha")
                        .defaultSuccessUrl("/", true).failureUrl("/login?erro"))
                .logout(logout -> logout.logoutSuccessUrl("/login?logout"))
                .sessionManagement(sessao -> sessao.maximumSessions(-1)
                        .sessionRegistry(sessions).expiredUrl("/login?sessao"))
                .headers(headers -> headers
                        .referrerPolicy(policy -> policy.policy(
                                ReferrerPolicy.NO_REFERRER)));

        return http.build();
    }
}
