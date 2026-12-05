package br.ufscar.reservasalas.controller;

import br.ufscar.reservasalas.config.UsuarioLogado;
import br.ufscar.reservasalas.model.Reserva;
import br.ufscar.reservasalas.model.Sala;
import br.ufscar.reservasalas.service.HorarioFuncionamento;
import br.ufscar.reservasalas.service.RegraNegocioException;
import br.ufscar.reservasalas.service.ReservaService;
import br.ufscar.reservasalas.service.SalaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalTime;

@Controller
public class ReservaController {

    private final ReservaService reservaService;
    private final SalaService salaService;

    @Autowired
    public ReservaController(ReservaService reservaService, SalaService salaService) {
        this.reservaService = reservaService;
        this.salaService = salaService;
    }

    @PostMapping("/reservas")
    public String reservar(@RequestParam Long salaId,
                           @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data,
                           @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime hora,
                           @AuthenticationPrincipal UsuarioLogado usuario, RedirectAttributes flash) {
        try {
            reservaService.reservar(usuario.getId(), salaId, data, hora);
            flash.addFlashAttribute("sucesso", "feedback.booking.created");
        } catch (RegraNegocioException e) {
            flash.addFlashAttribute("erro", e.getMessage());
        }
        flash.addAttribute("data", data.toString());
        flash.addAttribute("salaId", salaId);
        return "redirect:/salas/{salaId}";
    }

    @GetMapping("/minhas-reservas")
    public String minhasReservas(@AuthenticationPrincipal UsuarioLogado usuario, Model model) {
        var reservas = reservaService.listarDoAluno(usuario.getId());
        model.addAttribute("reservas", reservas);
        model.addAttribute("editaveis", reservas.stream().filter(reservaService::podeEditar)
                .map(Reserva::getId).toList());
        return "reservas/minhas";
    }

    @GetMapping("/reservas/{id}/editar")
    public String editarForm(@PathVariable Long id, @RequestParam(required = false) Long salaId,
                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data,
                             @AuthenticationPrincipal UsuarioLogado usuario, Model model, RedirectAttributes flash) {
        try {
            Reserva reserva = reservaService.buscarParaEdicao(id, usuario.getId());
            Sala sala = salaId == null ? reserva.getSala() : salaService.buscar(salaId);
            LocalDate dataConsulta = data == null ? reserva.getData() : data;
            model.addAttribute("reserva", reserva);
            model.addAttribute("salas", salaService.listar());
            model.addAttribute("sala", sala);
            model.addAttribute("data", dataConsulta);
            model.addAttribute("diaUtil", HorarioFuncionamento.diaUtil(dataConsulta));
            model.addAttribute("horarios", reservaService.horariosDoDia(sala, dataConsulta, usuario.getId()));
            return "reservas/editar";
        } catch (RegraNegocioException e) {
            flash.addFlashAttribute("erro", e.getMessage());
            return "redirect:/minhas-reservas";
        }
    }

    @PostMapping("/reservas/{id}/editar")
    public String editar(@PathVariable Long id, @RequestParam Long salaId,
                         @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data,
                         @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime hora,
                         @AuthenticationPrincipal UsuarioLogado usuario, RedirectAttributes flash) {
        try {
            reservaService.editar(id, usuario.getId(), salaId, data, hora);
            flash.addFlashAttribute("sucesso", "feedback.booking.updated");
            return "redirect:/minhas-reservas";
        } catch (RegraNegocioException e) {
            flash.addFlashAttribute("erro", e.getMessage());
            if (e.getMessage().equals("error.booking.editOwner") || e.getMessage().equals("error.booking.editPast")
                    || e.getMessage().equals("error.booking.notFound") || e.getMessage().equals("error.room.notFound")) {
                return "redirect:/minhas-reservas";
            }
            flash.addAttribute("id", id);
            flash.addAttribute("salaId", salaId);
            flash.addAttribute("data", data.toString());
            return "redirect:/reservas/{id}/editar";
        }
    }

    @PostMapping("/reservas/{id}/cancelar")
    public String cancelar(@PathVariable Long id, @AuthenticationPrincipal UsuarioLogado usuario,
                           RedirectAttributes flash) {
        try {
            reservaService.cancelarComoAluno(id, usuario.getId());
            flash.addFlashAttribute("sucesso", "feedback.booking.canceled");
        } catch (RegraNegocioException e) {
            flash.addFlashAttribute("erro", e.getMessage());
        }
        return "redirect:/minhas-reservas";
    }
}
