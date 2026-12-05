package br.ufscar.reservasalas.service;

import br.ufscar.reservasalas.model.Usuario;
import br.ufscar.reservasalas.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;

@Service
public class RecuperacaoSenhaService {

    private static final Duration VALIDADE = Duration.ofMinutes(30);
    private static final Duration INTERVALO = Duration.ofMinutes(1);
    private final SecureRandom aleatorio = new SecureRandom();
    private final UsuarioRepository usuarios;
    private final UsuarioService usuarioService;
    private final ApplicationEventPublisher eventos;
    private final Clock clock;

    @Autowired
    public RecuperacaoSenhaService(UsuarioRepository usuarios, UsuarioService usuarioService,
                                   ApplicationEventPublisher eventos, Clock clock) {
        this.usuarios = usuarios;
        this.usuarioService = usuarioService;
        this.eventos = eventos;
        this.clock = clock;
    }

    @Transactional
    public void solicitar(String ra, String email, Locale idioma) {
        usuarios.buscarPorRaParaAtualizar(ra.trim())
                .filter(usuario -> usuario.getEmail().equalsIgnoreCase(email.trim()))
                .ifPresent(usuario -> emitir(usuario, idioma));
    }

    @Transactional(readOnly = true)
    public boolean valido(String codigo) {
        return formatoValido(codigo) && usuarios.findByRecuperacaoHash(hash(codigo))
                .filter(this::dentroDaValidade).isPresent();
    }

    @Transactional
    public void redefinir(String codigo, String senha) {
        if (!formatoValido(codigo)) {
            throw new RegraNegocioException("error.reset.invalid");
        }
        Usuario usuario = usuarios.buscarPorRecuperacaoParaAtualizar(hash(codigo))
                .filter(this::dentroDaValidade)
                .orElseThrow(() -> new RegraNegocioException("error.reset.invalid"));
        usuarioService.alterarSenha(usuario, senha);
    }

    private void emitir(Usuario usuario, Locale idioma) {
        Instant agora = clock.instant();
        Instant vencimento = usuario.getRecuperacaoExpiraEm();
        if (vencimento != null && agora.isBefore(vencimento.minus(VALIDADE).plus(INTERVALO))) {
            return;
        }
        byte[] bytes = new byte[32];
        aleatorio.nextBytes(bytes);
        String codigo = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        usuario.iniciarRecuperacao(hash(codigo), agora.plus(VALIDADE));
        eventos.publishEvent(new RecuperacaoSolicitada(usuario.getEmail(), codigo, idioma));
    }

    private boolean dentroDaValidade(Usuario usuario) {
        return usuario.getRecuperacaoExpiraEm() != null
                && clock.instant().isBefore(usuario.getRecuperacaoExpiraEm());
    }

    private boolean formatoValido(String codigo) {
        return codigo != null && codigo.matches("[A-Za-z0-9_-]{43}");
    }

    private String hash(String codigo) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(codigo.getBytes(StandardCharsets.US_ASCII)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public record RecuperacaoSolicitada(String email, String codigo, Locale idioma) {
    }
}
