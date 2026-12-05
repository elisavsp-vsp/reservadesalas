package br.ufscar.reservasalas.config;

import br.ufscar.reservasalas.model.Sala;
import br.ufscar.reservasalas.model.SituacaoSala;
import br.ufscar.reservasalas.repository.SalaRepository;
import br.ufscar.reservasalas.repository.UsuarioRepository;
import br.ufscar.reservasalas.service.HorarioFuncionamento;
import br.ufscar.reservasalas.service.ReservaService;
import br.ufscar.reservasalas.service.SalaService;
import br.ufscar.reservasalas.service.UsuarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;

@Component
@Profile("demo")
public class CargaInicial implements CommandLineRunner {

    private final UsuarioRepository usuarios;
    private final SalaRepository salas;
    private final UsuarioService usuarioService;
    private final SalaService salaService;
    private final ReservaService reservaService;
    private final Clock clock;

    @Autowired
    public CargaInicial(UsuarioRepository usuarios, SalaRepository salas, UsuarioService usuarioService,
                        SalaService salaService, ReservaService reservaService, Clock clock) {
        this.usuarios = usuarios;
        this.salas = salas;
        this.usuarioService = usuarioService;
        this.salaService = salaService;
        this.reservaService = reservaService;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (usuarios.count() != 0 || salas.count() != 0) {
            return;
        }
        usuarioService.criarAdministrador("Administrador da Biblioteca", "admin@biblioteca.example",
                "admin", "admin123");
        var aluno = usuarioService.cadastrarAluno("Ana Souza", "ana@estudante.example", "100001", "aluno123");
        var outroAluno = usuarioService.cadastrarAluno("Lucas Lima", "lucas@estudante.example", "100002", "aluno123");

        Sala primeira = salaService.salvar(sala("Sala 01", "Térreo – Bloco A", 4, SituacaoSala.DISPONIVEL));
        Sala segunda = salaService.salvar(sala("Sala 02", "Térreo – Bloco A", 6, SituacaoSala.DISPONIVEL));
        salaService.salvar(sala("Sala 03", "1º andar – Bloco B", 8, SituacaoSala.DISPONIVEL));
        salaService.salvar(sala("Sala 04", "1º andar – Bloco B", 10, SituacaoSala.MANUTENCAO));

        LocalDate data = LocalDate.now(clock).plusDays(1);
        while (!HorarioFuncionamento.diaUtil(data)) {
            data = data.plusDays(1);
        }
        reservaService.reservar(aluno.getId(), primeira.getId(), data, LocalTime.of(10, 0));
        reservaService.reservar(outroAluno.getId(), segunda.getId(), data, LocalTime.of(15, 0));
    }

    private Sala sala(String identificacao, String localizacao, int capacidade, SituacaoSala situacao) {
        Sala sala = new Sala();
        sala.setIdentificacao(identificacao);
        sala.setLocalizacao(localizacao);
        sala.setCapacidade(capacidade);
        sala.setSituacao(situacao);
        return sala;
    }
}
