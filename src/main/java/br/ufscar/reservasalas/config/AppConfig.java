package br.ufscar.reservasalas.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.i18n.CookieLocaleResolver;
import org.springframework.web.servlet.i18n.LocaleChangeInterceptor;

import java.time.Clock;
import java.time.Duration;
import java.time.ZoneId;
import java.util.Locale;

@Configuration
public class AppConfig implements WebMvcConfigurer {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public Clock clock() {
        return Clock.system(ZoneId.of("America/Sao_Paulo"));
    }

    @Bean
    public LocaleResolver localeResolver() {
        var resolver = new CookieLocaleResolver("idioma");
        resolver.setDefaultLocale(Locale.forLanguageTag("pt-BR"));
        resolver.setCookieMaxAge(Duration.ofDays(365));
        resolver.setCookieSameSite("Lax");
        resolver.setCookieHttpOnly(true);
        return resolver;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        var idioma = new LocaleChangeInterceptor() {
            @Override
            protected Locale parseLocaleValue(String valor) {
                return switch (valor) {
                    case "pt-BR" -> Locale.forLanguageTag("pt-BR");
                    case "en" -> Locale.ENGLISH;
                    default -> throw new IllegalArgumentException("Idioma inválido");
                };
            }
        };
        idioma.setParamName("lang");
        idioma.setHttpMethods("GET");
        idioma.setIgnoreInvalidLocale(true);
        registry.addInterceptor(idioma)
                .excludePathPatterns("/css/**", "/js/**", "/webjars/**");
    }
}
