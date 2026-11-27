package com.pedrolemos.estoque.auth;

import com.pedrolemos.estoque.dto.auth.LoginRequest;
import com.pedrolemos.estoque.dto.auth.RegistroRequest;
import com.pedrolemos.estoque.dto.auth.TokenResponse;
import com.pedrolemos.estoque.dto.auth.UsuarioResponse;
import com.pedrolemos.estoque.exception.ConflitoException;
import com.pedrolemos.estoque.model.Usuario;
import com.pedrolemos.estoque.repository.UsuarioRepository;
import com.pedrolemos.estoque.security.JwtService;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UsuarioRepository usuarioRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public UsuarioResponse registrar(RegistroRequest request) {
        String email = normalizarEmail(request.email());

        if (usuarioRepository.existsByEmail(email)) {
            throw new ConflitoException("E-mail já cadastrado");
        }

        Usuario usuario = new Usuario(
                request.nome().trim(),
                email,
                passwordEncoder.encode(request.senha()));
        usuarioRepository.save(usuario);

        return new UsuarioResponse(usuario.getId(), usuario.getNome(), usuario.getEmail());
    }

    @Transactional(readOnly = true)
    public TokenResponse login(LoginRequest request) {
        Usuario usuario = usuarioRepository.findByEmail(normalizarEmail(request.email()))
                .filter(u -> passwordEncoder.matches(request.senha(), u.getSenha()))
                .orElseThrow(() -> new BadCredentialsException("Credenciais inválidas"));

        return new TokenResponse(
                jwtService.gerarToken(usuario.getEmail()),
                "Bearer",
                jwtService.getExpirationSeconds());
    }

    private String normalizarEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
