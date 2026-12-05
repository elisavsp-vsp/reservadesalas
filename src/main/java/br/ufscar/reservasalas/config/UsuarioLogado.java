package br.ufscar.reservasalas.config;

import br.ufscar.reservasalas.model.Usuario;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;

import java.util.List;

public class UsuarioLogado extends User {

    private final Long id;

    public UsuarioLogado(Usuario usuario) {
        super(usuario.getRa(), usuario.getSenhaHash(),
                List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getTipo().name())));
        this.id = usuario.getId();
    }

    public Long getId() {
        return id;
    }

    public boolean isAdministrador() {
        return getAuthorities().contains(new SimpleGrantedAuthority("ROLE_ADMINISTRADOR"));
    }
}
