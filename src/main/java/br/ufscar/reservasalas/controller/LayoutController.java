package br.ufscar.reservasalas.controller;

import br.ufscar.reservasalas.config.UsuarioLogado;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.List;
import java.util.Map;

@ControllerAdvice
public class LayoutController {

    @ModelAttribute
    public void layout(HttpServletRequest request, @AuthenticationPrincipal UsuarioLogado usuario, Model model) {
        model.addAttribute("usuario", usuario);
        var caminho = UriComponentsBuilder.fromPath(request.getRequestURI());
        if ("GET".equals(request.getMethod())) {
            // Mantém a consulta de disponibilidade e os avisos da tela de login.
            for (String campo : List.of("data", "salaId", "erro", "logout", "sessao")) {
                String valor = request.getParameter(campo);
                if (valor != null) {
                    caminho.queryParam(campo, valor);
                }
            }
        }
        model.addAttribute("idiomas", Map.of(
                "pt", caminho.cloneBuilder().queryParam("lang", "pt-BR").build().encode().toUriString(),
                "en", caminho.queryParam("lang", "en").build().encode().toUriString()));
    }
}
