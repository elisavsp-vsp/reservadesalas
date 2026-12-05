package br.ufscar.reservasalas.service;

import br.ufscar.reservasalas.model.Sala;
import br.ufscar.reservasalas.repository.SalaRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SalaService {

    private final SalaRepository salaRepository;

    @Autowired
    public SalaService(SalaRepository salaRepository) {
        this.salaRepository = salaRepository;
    }

    @Transactional(readOnly = true)
    public List<Sala> listar() {
        return salaRepository.findAllByOrderByIdentificacaoAsc();
    }

    @Transactional(readOnly = true)
    public Sala buscar(Long id) {
        return salaRepository.findById(id)
                .orElseThrow(() -> new RegraNegocioException("error.room.notFound"));
    }

    @Transactional
    public Sala salvar(Sala form) {
        String identificacao = form.getIdentificacao().trim();
        Sala sala = form.getId() == null ? new Sala() : bloquear(form.getId());
        boolean duplicada = form.getId() == null
                ? salaRepository.existsByIdentificacaoIgnoreCase(identificacao)
                : salaRepository.existsByIdentificacaoIgnoreCaseAndIdNot(identificacao, form.getId());
        if (duplicada) {
            throw new RegraNegocioException("error.room.duplicate");
        }

        sala.setIdentificacao(identificacao);
        sala.setLocalizacao(form.getLocalizacao().trim());
        sala.setCapacidade(form.getCapacidade());
        sala.setSituacao(form.getSituacao());
        try {
            return salaRepository.saveAndFlush(sala);
        } catch (DataIntegrityViolationException e) {
            throw new RegraNegocioException("error.room.duplicate");
        }
    }

    @Transactional
    public void remover(Long id) {
        salaRepository.delete(bloquear(id));
    }

    private Sala bloquear(Long id) {
        return salaRepository.buscarParaAtualizar(id)
                .orElseThrow(() -> new RegraNegocioException("error.room.notFound"));
    }
}
