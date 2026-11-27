package com.pedrolemos.estoque.config;

import com.pedrolemos.estoque.security.JwtAuthenticationFilter;
import com.pedrolemos.estoque.security.JwtService;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   JwtService jwtService,
                                                   @Qualifier("handlerExceptionResolver") HandlerExceptionResolver resolver) throws Exception {
        http
            // API stateless com Bearer token: sem CSRF, sem sessão, sem login de formulário/Basic.
            .csrf(csrf -> csrf.disable())
            .httpBasic(basic -> basic.disable())
            .formLogin(form -> form.disable())
            .sessionManagement(sessao -> sessao.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            // Usa a configuração de CORS já existente (CorsConfig, via WebMvcConfigurer).
            // Preflight (OPTIONS) é tratado antes da autorização, então não recebe 401.
            .cors(Customizer.withDefaults())
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/auth/**", "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                .requestMatchers("/empresas/**", "/fornecedores/**", "/produtos/**", "/pedidos/**", "/painel/**").authenticated()
                .anyRequest().permitAll())
            // Sem token válido, responde 401 (e não o 403 padrão).
            .exceptionHandling(ex -> ex.authenticationEntryPoint(entradaNaoAutenticada(resolver)))
            .addFilterBefore(new JwtAuthenticationFilter(jwtService), UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    private AuthenticationEntryPoint entradaNaoAutenticada(HandlerExceptionResolver resolver) {
        return (request, response, authException) -> {
            if (resolver.resolveException(request, response, null, authException) == null) {
                response.setStatus(HttpStatus.UNAUTHORIZED.value());
            }
        };
    }
}
