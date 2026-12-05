package br.ufscar.reservasalas.repository;

import br.ufscar.reservasalas.model.Sala;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface SalaRepository extends JpaRepository<Sala, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Sala e where e.id = :id")
    Optional<Sala> buscarParaAtualizar(Long id);

    List<Sala> findAllByOrderByIdentificacaoAsc();

    boolean existsByIdentificacaoIgnoreCase(String identificacao);

    boolean existsByIdentificacaoIgnoreCaseAndIdNot(String identificacao, Long id);
}
