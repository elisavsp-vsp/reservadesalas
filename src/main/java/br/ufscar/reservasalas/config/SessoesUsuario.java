package br.ufscar.reservasalas.config;

import br.ufscar.reservasalas.service.UsuarioService.SenhaAlterada;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class SessoesUsuario {

    private final SessionRegistry sessoes;

    @Autowired
    public SessoesUsuario(SessionRegistry sessoes) {
        this.sessoes = sessoes;
    }

    @TransactionalEventListener
    public void encerrarAposAlteracaoDeSenha(SenhaAlterada evento) {
        for (Object principal : sessoes.getAllPrincipals()) {
            if (principal instanceof UsuarioLogado usuario && usuario.getUsername().equals(evento.ra())) {
                sessoes.getAllSessions(principal, false).forEach(SessionInformation::expireNow);
            }
        }
    }
}
