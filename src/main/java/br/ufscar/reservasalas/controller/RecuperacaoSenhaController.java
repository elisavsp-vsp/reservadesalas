package br.ufscar.reservasalas.controller;

import br.ufscar.reservasalas.service.RecuperacaoSenhaService;
import br.ufscar.reservasalas.service.RegraNegocioException;
import br.ufscar.reservasalas.service.Senhas;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Locale;

@Controller
public class RecuperacaoSenhaController {

    private static final String CODIGO_SESSAO = "codigoRecuperacao";
    private final RecuperacaoSenhaService recuperacao;

    @Autowired
    public RecuperacaoSenhaController(RecuperacaoSenhaService recuperacao) {
        this.recuperacao = recuperacao;
    }

    @GetMapping("/recuperar-senha")
    public String solicitarForm(Model model) {
        model.addAttribute("solicitacao", new Solicitacao("", ""));
        return "conta/recuperar";
    }

    @PostMapping("/recuperar-senha")
    public String solicitar(@Valid @ModelAttribute("solicitacao") Solicitacao form, BindingResult resultado,
                            Locale idioma, RedirectAttributes flash) {
        if (resultado.hasErrors()) {
            return "conta/recuperar";
        }
        recuperacao.solicitar(form.ra(), form.email(), idioma);
        flash.addFlashAttribute("sucesso", "feedback.reset.request");
        return "redirect:/recuperar-senha";
    }

    @GetMapping("/redefinir-senha")
    public String redefinirForm(@RequestParam(required = false) String codigo, HttpSession sessao, Model model) {
        if (codigo != null) {
            sessao.setAttribute(CODIGO_SESSAO, recuperacao.valido(codigo) ? codigo : null);
            return "redirect:/redefinir-senha";
        }
        model.addAttribute("novaSenha", new NovaSenha("", ""));
        model.addAttribute("codigoValido", recuperacao.valido((String) sessao.getAttribute(CODIGO_SESSAO)));
        return "conta/redefinir";
    }

    @PostMapping("/redefinir-senha")
    public String redefinir(@Valid @ModelAttribute("novaSenha") NovaSenha form, BindingResult resultado,
                            HttpSession sessao, Model model, RedirectAttributes flash) {
        String codigo = (String) sessao.getAttribute(CODIGO_SESSAO);
        if (resultado.hasErrors()) {
            model.addAttribute("codigoValido", recuperacao.valido(codigo));
            return "conta/redefinir";
        }
        try {
            recuperacao.redefinir(codigo, form.senha());
        } catch (RegraNegocioException e) {
            sessao.removeAttribute(CODIGO_SESSAO);
            return "redirect:/redefinir-senha";
        }
        sessao.removeAttribute(CODIGO_SESSAO);
        flash.addFlashAttribute("sucesso", "feedback.reset.done");
        return "redirect:/login";
    }

    public record Solicitacao(
            @NotBlank(message = "{validation.ra.required}")
            @Size(max = 30, message = "{validation.ra.size}") String ra,
            @NotBlank(message = "{validation.email.required}")
            @Email(message = "{validation.email.invalid}")
            @Size(max = 255, message = "{validation.email.size}") String email) {
    }

    public record NovaSenha(
            @NotBlank(message = "{validation.senha.required}")
            @Size(min = 6, message = "{validation.senha.size}") String senha,
            @NotBlank(message = "{validation.senha.confirm.required}") String confirmacao) {

        @AssertTrue(message = "{validation.senha.bytes}")
        public boolean isSenhaDentroDoLimite() {
            return Senhas.dentroDoLimite(senha);
        }

        @AssertTrue(message = "{validation.senha.match}")
        public boolean isSenhasConferem() {
            return java.util.Objects.equals(senha, confirmacao);
        }
    }
}
