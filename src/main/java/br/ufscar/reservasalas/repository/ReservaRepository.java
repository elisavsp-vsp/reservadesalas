package br.ufscar.reservasalas.repository;

import br.ufscar.reservasalas.model.Reserva;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public interface ReservaRepository extends JpaRepository<Reserva, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Reserva e where e.id = :id")
    Optional<Reserva> buscarParaAtualizar(Long id);

    boolean existsBySalaIdAndDataAndHoraInicio(Long salaId, LocalDate data, LocalTime horaInicio);

    @Query("select r from Reserva r join fetch r.sala where r.id = :id")
    Optional<Reserva> buscarComSala(Long id);

    List<Reserva> findBySalaIdAndData(Long salaId, LocalDate data);

    @Query("select r from Reserva r join fetch r.sala where r.aluno.id = :alunoId "
            + "order by r.data desc, r.horaInicio desc")
    List<Reserva> findDoAluno(@Param("alunoId") Long alunoId);

    @Query("select r from Reserva r join fetch r.sala join fetch r.aluno "
            + "order by r.data desc, r.horaInicio desc")
    List<Reserva> findTodasComDetalhes();
}
