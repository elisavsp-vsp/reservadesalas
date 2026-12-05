package br.ufscar.reservasalas.service;

import br.ufscar.reservasalas.service.RecuperacaoSenhaService.RecuperacaoSolicitada;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSource;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.util.UriComponentsBuilder;

@Component
public class EmailRecuperacao {

    private static final Logger LOG = LoggerFactory.getLogger(EmailRecuperacao.class);
    private final JavaMailSender mail;
    private final MessageSource mensagens;
    private final String baseUrl;
    private final String remetente;

    @Autowired
    public EmailRecuperacao(JavaMailSender mail, MessageSource mensagens,
                            @Value("${app.base-url}") String baseUrl,
                            @Value("${app.mail.from}") String remetente) {
        this.mail = mail;
        this.mensagens = mensagens;
        this.baseUrl = baseUrl;
        this.remetente = remetente;
    }

    @TransactionalEventListener
    public void enviar(RecuperacaoSolicitada evento) {
        String link = UriComponentsBuilder.fromUriString(baseUrl).pathSegment("redefinir-senha")
                .queryParam("codigo", evento.codigo()).queryParam("lang", evento.idioma().toLanguageTag())
                .build().encode().toUriString();

        var email = new SimpleMailMessage();
        email.setFrom(remetente);
        email.setTo(evento.email());
        email.setSubject(mensagens.getMessage("mail.reset.subject", null, evento.idioma()));
        email.setText(mensagens.getMessage("mail.reset.body", new Object[]{link}, evento.idioma()));
        try {
            mail.send(email);
        } catch (MailException e) {
            LOG.warn("Não foi possível entregar um e-mail de recuperação ({})", e.getClass().getSimpleName());
        }
    }
}
