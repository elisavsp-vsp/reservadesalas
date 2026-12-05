package br.ufscar.reservasalas.service;

import br.ufscar.reservasalas.model.TipoUsuario;
import br.ufscar.reservasalas.model.Usuario;
import br.ufscar.reservasalas.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final ApplicationEventPublisher eventos;

    @Autowired
    public UsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder,
                          ApplicationEventPublisher eventos) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.eventos = eventos;
    }

    @Transactional
    public Usuario cadastrarAluno(String nome, String email, String ra, String senha) {
        String raLimpo = ra.trim();
        if (usuarioRepository.existsByRa(raLimpo)) {
            throw new RegraNegocioException("error.ra.duplicate");
        }
        Usuario aluno = new Usuario(nome.trim(), email.trim(), raLimpo,
                passwordEncoder.encode(senha), TipoUsuario.ALUNO);
        try {
            return usuarioRepository.saveAndFlush(aluno);
        } catch (DataIntegrityViolationException e) {
            throw new RegraNegocioException("error.ra.duplicate");
        }
    }

    @Transactional(readOnly = true)
    public Usuario buscarParaLogin(String ra) {
        return usuarioRepository.findByRa(ra.trim())
                .orElseThrow(() -> new UsernameNotFoundException("Credenciais inválidas"));
    }

    @Transactional(readOnly = true)
    public Usuario buscar(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new RegraNegocioException("error.user.notFound"));
    }

    @Transactional
    public void atualizarPerfil(Long id, String nome, String email, String senhaAtual, String novaSenha) {
        Usuario usuario = usuarioRepository.buscarParaAtualizar(id)
                .orElseThrow(() -> new RegraNegocioException("error.user.notFound"));
        if (!Senhas.dentroDoLimite(senhaAtual) || !passwordEncoder.matches(senhaAtual, usuario.getSenhaHash())) {
            throw new RegraNegocioException("error.profile.password");
        }
        String emailLimpo = email.trim();
        if (!usuario.getEmail().equals(emailLimpo)) {
            usuario.encerrarRecuperacao();
        }
        usuario.setNome(nome.trim());
        usuario.setEmail(emailLimpo);
        if (novaSenha != null && !novaSenha.isEmpty()) {
            alterarSenha(usuario, novaSenha);
        }
    }

    void alterarSenha(Usuario usuario, String novaSenha) {
        usuario.setSenhaHash(passwordEncoder.encode(novaSenha));
        usuario.encerrarRecuperacao();
        eventos.publishEvent(new SenhaAlterada(usuario.getRa()));
    }

    @Transactional
    public Usuario criarAdministrador(String nome, String email, String ra, String senha) {
        return usuarioRepository.save(new Usuario(nome, email, ra,
                passwordEncoder.encode(senha), TipoUsuario.ADMINISTRADOR));
    }

    public record SenhaAlterada(String ra) {
    }
}
