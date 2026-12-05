package br.ufscar.reservasalas.controller;

import br.ufscar.reservasalas.config.UsuarioLogado;
import br.ufscar.reservasalas.model.Usuario;
import br.ufscar.reservasalas.service.RegraNegocioException;
import br.ufscar.reservasalas.service.Senhas;
import br.ufscar.reservasalas.service.UsuarioService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class PerfilController {

    private final UsuarioService usuarios;

    @Autowired
    public PerfilController(UsuarioService usuarios) {
        this.usuarios = usuarios;
    }

    @GetMapping("/perfil")
    public String perfil(@AuthenticationPrincipal UsuarioLogado logado, Model model) {
        Usuario usuario = usuarios.buscar(logado.getId());
        model.addAttribute("perfil", new PerfilForm(usuario.getNome(), usuario.getEmail(), "", ""));
        return "conta/perfil";
    }

    @PostMapping("/perfil")
    public String atualizar(@AuthenticationPrincipal UsuarioLogado logado, @Valid @ModelAttribute("perfil") PerfilForm form,
                            BindingResult resultado, RedirectAttributes flash, HttpServletRequest request,
                            HttpServletResponse response) {
        if (resultado.hasErrors()) {
            return "conta/perfil";
        }
        try {
            usuarios.atualizarPerfil(logado.getId(), form.nome(), form.email(), form.senhaAtual(), form.novaSenha());
        } catch (RegraNegocioException e) {
            resultado.rejectValue("senhaAtual", e.getMessage());
            return "conta/perfil";
        }
        if (form.novaSenha() != null && !form.novaSenha().isEmpty()) {
            new SecurityContextLogoutHandler().logout(request, response, null);
            flash.addFlashAttribute("sucesso", "feedback.profile.password");
            return "redirect:/login";
        }
        flash.addFlashAttribute("sucesso", "feedback.profile");
        return "redirect:/perfil";
    }

    public record PerfilForm(
            @NotBlank(message = "{validation.nome.required}")
            @Size(max = 255, message = "{validation.nome.size}") String nome,
            @NotBlank(message = "{validation.email.required}")
            @Email(message = "{validation.email.invalid}")
            @Size(max = 255, message = "{validation.email.size}") String email,
            @NotBlank(message = "{validation.senha.required}") String senhaAtual,
            String novaSenha) {

        @AssertTrue(message = "{validation.senha.new}")
        public boolean isNovaSenhaValida() {
            return novaSenha == null || novaSenha.isEmpty()
                    || (!novaSenha.isBlank() && novaSenha.length() >= 6 && Senhas.dentroDoLimite(novaSenha));
        }
    }
}
