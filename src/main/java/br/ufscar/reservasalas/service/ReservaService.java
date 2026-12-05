package br.ufscar.reservasalas.service;

import br.ufscar.reservasalas.model.Reserva;
import br.ufscar.reservasalas.model.Sala;
import br.ufscar.reservasalas.model.SituacaoSala;
import br.ufscar.reservasalas.model.Usuario;
import br.ufscar.reservasalas.repository.ReservaRepository;
import br.ufscar.reservasalas.repository.SalaRepository;
import br.ufscar.reservasalas.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ReservaService {

    private final ReservaRepository reservaRepository;
    private final SalaRepository salaRepository;
    private final UsuarioRepository usuarioRepository;
    private final Clock clock;

    @Autowired
    public ReservaService(ReservaRepository reservaRepository, SalaRepository salaRepository,
                          UsuarioRepository usuarioRepository, Clock clock) {
        this.reservaRepository = reservaRepository;
        this.salaRepository = salaRepository;
        this.usuarioRepository = usuarioRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<HorarioView> horariosDoDia(Sala sala, LocalDate data, Long usuarioId) {
        if (!HorarioFuncionamento.diaUtil(data)) {
            return List.of();
        }
        Map<LocalTime, Reserva> reservas = reservaRepository.findBySalaIdAndData(sala.getId(), data).stream()
                .collect(Collectors.toMap(Reserva::getHoraInicio, r -> r));

        LocalDateTime agora = LocalDateTime.now(clock);
        return HorarioFuncionamento.horariosDeInicio().stream().map(inicio -> {
            Reserva reserva = reservas.get(inicio);
            HorarioView.Status status;
            if (reserva != null) {
                status = reserva.getAluno().getId().equals(usuarioId)
                        ? HorarioView.Status.MINHA_RESERVA : HorarioView.Status.RESERVADO;
            } else if (!data.atTime(inicio).isAfter(agora)) {
                status = HorarioView.Status.PASSADO;
            } else if (sala.getSituacao() != SituacaoSala.DISPONIVEL) {
                status = HorarioView.Status.INDISPONIVEL;
            } else {
                status = HorarioView.Status.DISPONIVEL;
            }
            return new HorarioView(inicio, HorarioFuncionamento.fimDoBloco(inicio), status);
        }).toList();
    }

    @Transactional
    public Reserva reservar(Long alunoId, Long salaId, LocalDate data, LocalTime horaInicio) {
        Usuario aluno = usuarioRepository.findById(alunoId)
                .orElseThrow(() -> new RegraNegocioException("error.user.notFound"));
        if (aluno.isAdministrador()) {
            throw new RegraNegocioException("error.booking.student");
        }
        Sala sala = bloquearSala(salaId);
        validarPeriodo(sala, data, horaInicio);
        verificarConflito(salaId, data, horaInicio);
        return gravar(new Reserva(aluno, sala, data, horaInicio, HorarioFuncionamento.fimDoBloco(horaInicio)));
    }

    @Transactional(readOnly = true)
    public Reserva buscarParaEdicao(Long reservaId, Long alunoId) {
        Reserva reserva = reservaRepository.buscarComSala(reservaId)
                .orElseThrow(() -> new RegraNegocioException("error.booking.notFound"));
        validarEdicao(reserva, alunoId);
        return reserva;
    }

    @Transactional
    public Reserva editar(Long reservaId, Long alunoId, Long salaId, LocalDate data, LocalTime horaInicio) {
        // Mesma ordem usada na remoção de sala: primeiro a sala, depois a reserva.
        Sala sala = bloquearSala(salaId);
        Reserva reserva = bloquearReserva(reservaId);
        validarEdicao(reserva, alunoId);
        validarPeriodo(sala, data, horaInicio);
        if (reserva.getSala().getId().equals(salaId) && reserva.getData().equals(data)
                && reserva.getHoraInicio().equals(horaInicio)) {
            return reserva;
        }

        verificarConflito(salaId, data, horaInicio);
        reserva.setSala(sala);
        reserva.setData(data);
        reserva.setHoraInicio(horaInicio);
        reserva.setHoraFim(HorarioFuncionamento.fimDoBloco(horaInicio));
        return gravar(reserva);
    }

    @Transactional(readOnly = true)
    public List<Reserva> listarDoAluno(Long alunoId) {
        return reservaRepository.findDoAluno(alunoId);
    }

    @Transactional(readOnly = true)
    public List<Reserva> listarTodas() {
        return reservaRepository.findTodasComDetalhes();
    }

    @Transactional
    public void cancelarComoAluno(Long reservaId, Long alunoId) {
        Reserva reserva = bloquearReserva(reservaId);
        if (!reserva.getAluno().getId().equals(alunoId)) {
            throw new RegraNegocioException("error.booking.cancelOwner");
        }
        reservaRepository.delete(reserva);
    }

    @Transactional
    public void cancelarComoAdministrador(Long reservaId) {
        reservaRepository.delete(bloquearReserva(reservaId));
    }

    private Sala bloquearSala(Long salaId) {
        return salaRepository.buscarParaAtualizar(salaId)
                .orElseThrow(() -> new RegraNegocioException("error.room.notFound"));
    }

    private Reserva bloquearReserva(Long reservaId) {
        return reservaRepository.buscarParaAtualizar(reservaId)
                .orElseThrow(() -> new RegraNegocioException("error.booking.notFound"));
    }

    private void validarEdicao(Reserva reserva, Long alunoId) {
        if (!reserva.getAluno().getId().equals(alunoId)) {
            throw new RegraNegocioException("error.booking.editOwner");
        }
        if (!podeEditar(reserva)) {
            throw new RegraNegocioException("error.booking.editPast");
        }
    }

    public boolean podeEditar(Reserva reserva) {
        return reserva.getData().atTime(reserva.getHoraInicio()).isAfter(LocalDateTime.now(clock));
    }

    private void validarPeriodo(Sala sala, LocalDate data, LocalTime horaInicio) {
        if (data == null || horaInicio == null) {
            throw new RegraNegocioException("error.booking.periodRequired");
        }
        if (!HorarioFuncionamento.diaUtil(data)) {
            throw new RegraNegocioException("error.booking.weekend");
        }
        if (!HorarioFuncionamento.horarioValido(horaInicio)) {
            throw new RegraNegocioException("error.booking.hours");
        }
        if (!data.atTime(horaInicio).isAfter(LocalDateTime.now(clock))) {
            throw new RegraNegocioException("error.booking.past");
        }
        if (sala.getSituacao() != SituacaoSala.DISPONIVEL) {
            throw new RegraNegocioException("error.room.unavailable");
        }
    }

    private void verificarConflito(Long salaId, LocalDate data, LocalTime horaInicio) {
        if (reservaRepository.existsBySalaIdAndDataAndHoraInicio(salaId, data, horaInicio)) {
            throw new RegraNegocioException("error.booking.conflict");
        }
    }

    private Reserva gravar(Reserva reserva) {
        try {
            return reservaRepository.saveAndFlush(reserva);
        } catch (DataIntegrityViolationException e) {
            throw new RegraNegocioException("error.booking.conflict");
        }
    }
}
