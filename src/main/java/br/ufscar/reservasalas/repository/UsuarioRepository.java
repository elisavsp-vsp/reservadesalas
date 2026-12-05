package br.ufscar.reservasalas.repository;

import br.ufscar.reservasalas.model.Usuario;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByRa(String ra);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from Usuario u where u.id = :id")
    Optional<Usuario> buscarParaAtualizar(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from Usuario u where u.ra = :ra")
    Optional<Usuario> buscarPorRaParaAtualizar(String ra);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from Usuario u where u.recuperacaoHash = :hash")
    Optional<Usuario> buscarPorRecuperacaoParaAtualizar(String hash);

    Optional<Usuario> findByRecuperacaoHash(String hash);

    boolean existsByRa(String ra);
}
