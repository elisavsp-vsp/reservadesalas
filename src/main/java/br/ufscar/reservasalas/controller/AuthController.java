package br.ufscar.reservasalas.controller;

import br.ufscar.reservasalas.config.UsuarioLogado;
import br.ufscar.reservasalas.service.RegraNegocioException;
import br.ufscar.reservasalas.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AuthController {

    private final UsuarioService usuarioService;

    @Autowired
    public AuthController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping("/")
    public String raiz(@AuthenticationPrincipal UsuarioLogado usuario) {
        if (usuario == null) {
            return "redirect:/login";
        }
        return usuario.isAdministrador() ? "redirect:/admin/reservas" : "redirect:/salas";
    }

    @GetMapping("/login")
    public String loginForm(@AuthenticationPrincipal UsuarioLogado usuario) {
        return usuario == null ? "login" : "redirect:/";
    }

    @GetMapping("/cadastro")
    public String cadastroForm(Model model) {
        model.addAttribute("cadastroForm", new CadastroForm());
        return "cadastro";
    }

    @PostMapping("/cadastro")
    public String cadastrar(@Valid @ModelAttribute CadastroForm cadastroForm,
                            BindingResult resultado, RedirectAttributes flash) {
        if (!resultado.hasErrors()) {
            try {
                usuarioService.cadastrarAluno(cadastroForm.getNome(), cadastroForm.getEmail(),
                        cadastroForm.getRa(), cadastroForm.getSenha());
                flash.addFlashAttribute("sucesso", "feedback.cadastro");
                return "redirect:/login";
            } catch (RegraNegocioException e) {
                resultado.rejectValue("ra", e.getMessage());
            }
        }
        return "cadastro";
    }
}
