package br.ufscar.reservasalas;

import br.ufscar.reservasalas.model.Reserva;
import br.ufscar.reservasalas.repository.ReservaRepository;
import br.ufscar.reservasalas.repository.SalaRepository;
import br.ufscar.reservasalas.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:teste-mvc;DB_CLOSE_DELAY=-1")
@ActiveProfiles({"test", "demo"})
@AutoConfigureMockMvc
class FluxoWebTest {

    @Autowired MockMvc mvc;
    @Autowired Clock clock;
    @Autowired SalaRepository salas;
    @Autowired ReservaRepository reservas;
    @Autowired UsuarioRepository usuarios;
    @MockitoBean JavaMailSender mail;

    private MockHttpSession login(String ra, String senha) throws Exception {
        return (MockHttpSession) mvc.perform(post("/login").with(csrf()).param("ra", ra).param("senha", senha))
                .andExpect(redirectedUrl("/"))
                .andReturn().getRequest().getSession(false);
    }

    @Test
    void protegeRotasPorPerfilEExigeCsrf() throws Exception {
        mvc.perform(get("/salas")).andExpect(redirectedUrl("http://localhost/login"));
        mvc.perform(post("/login").param("ra", "100001").param("senha", "errada").with(csrf()))
                .andExpect(redirectedUrl("/login?erro"));
        mvc.perform(get("/login").param("erro", ""))
                .andExpect(content().string(containsString("RA ou senha incorretos.")));
        MockHttpSession aluno = login("100001", "aluno123");
        mvc.perform(get("/admin/salas").session(aluno)).andExpect(status().isForbidden());
        mvc.perform(post("/reservas").session(aluno)).andExpect(status().isForbidden());
        mvc.perform(post("/logout").session(aluno).with(csrf())).andExpect(redirectedUrl("/login?logout"));
        MockHttpSession admin = login("admin", "admin123");
        mvc.perform(get("/minhas-reservas").session(admin)).andExpect(status().isForbidden());
    }

    @Test
    void cadastroValidaCamposERaDuplicadoEmDoisIdiomas() throws Exception {
        var english = mvc.perform(get("/cadastro").param("lang", "en"))
                .andExpect(content().string(containsString("Student registration")))
                .andReturn().getResponse().getCookie("idioma");

        mvc.perform(post("/cadastro").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Informe o nome completo.")));
        mvc.perform(post("/cadastro").with(csrf()).cookie(english))
                .andExpect(content().string(containsString("Enter your full name.")));
        mvc.perform(post("/cadastro").with(csrf()).param("nome", "Fulano").param("email", "teste@example.com")
                        .param("ra", "100001").param("senha", "aluno123"))
                .andExpect(content().string(containsString("Já existe uma conta")));
        cadastrar("700001", "teste@example.com", "aluno123");
    }

    @Test
    void alunoReservaReagendaEAdminCancela() throws Exception {
        MockHttpSession aluno = login("100001", "aluno123");
        MockHttpSession admin = login("admin", "admin123");
        Long sala = salas.findAllByOrderByIdentificacaoAsc().getFirst().getId();
        LocalDate data = LocalDate.now(clock).plusDays(7).with(TemporalAdjusters.next(DayOfWeek.TUESDAY));

        mvc.perform(get("/salas/{id}", sala).param("data", data.toString()).session(aluno))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Reservar")));

        mvc.perform(post("/reservas").param("salaId", sala.toString()).param("data", data.toString())
                        .param("hora", "16:00").with(csrf()).session(aluno))
                .andExpect(redirectedUrl("/salas/" + sala + "?data=" + data))
                .andExpect(flash().attribute("sucesso", "feedback.booking.created"));

        mvc.perform(post("/reservas").param("salaId", sala.toString()).param("data", data.toString())
                        .param("hora", "16:00").with(csrf()).session(aluno))
                .andExpect(flash().attribute("erro", "error.booking.conflict"));

        Reserva reserva = reservas.findBySalaIdAndData(sala, data).getFirst();
        mvc.perform(post("/reservas/{id}/editar", reserva.getId()).param("salaId", sala.toString())
                        .param("data", data.toString()).param("hora", "13:00").with(csrf()).session(aluno))
                .andExpect(redirectedUrl("/reservas/" + reserva.getId() + "/editar?salaId=" + sala + "&data=" + data))
                .andExpect(flash().attribute("erro", "error.booking.hours"));
        mvc.perform(get("/reservas/{id}/editar", reserva.getId()).session(aluno))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Escolher horário")));
        mvc.perform(post("/reservas/{id}/editar", reserva.getId()).param("salaId", sala.toString())
                        .param("data", data.toString()).param("hora", "17:00").with(csrf()).session(aluno))
                .andExpect(redirectedUrl("/minhas-reservas"))
                .andExpect(flash().attribute("sucesso", "feedback.booking.updated"));
        assertThat(reservas.findById(reserva.getId()).orElseThrow().getHoraInicio()).isEqualTo(LocalTime.of(17, 0));

        mvc.perform(get("/minhas-reservas").session(aluno))
                .andExpect(content().string(containsString("17:00")));
        mvc.perform(get("/admin/reservas").session(admin))
                .andExpect(content().string(containsString("100001")));
        mvc.perform(post("/admin/reservas/{id}/cancelar", reserva.getId()).with(csrf()).session(admin))
                .andExpect(flash().attribute("sucesso", "feedback.booking.canceled"));
        assertThat(reservas.existsById(reserva.getId())).isFalse();
    }

    @Test
    void adminCadastraEditaERemoveSala() throws Exception {
        MockHttpSession admin = login("admin", "admin123");
        mvc.perform(post("/admin/salas").with(csrf()).param("capacidade", "0").session(admin))
                .andExpect(content().string(containsString("Informe a identificação da sala.")));
        mvc.perform(post("/admin/salas").with(csrf()).session(admin)
                        .param("identificacao", "Sala Teste").param("localizacao", "Anexo")
                        .param("capacidade", "5").param("situacao", "DISPONIVEL"))
                .andExpect(redirectedUrl("/admin/salas"))
                .andExpect(flash().attribute("sucesso", "feedback.room.created"));
        Long id = salas.findAllByOrderByIdentificacaoAsc().stream()
                .filter(s -> s.getIdentificacao().equals("Sala Teste")).findFirst().orElseThrow().getId();
        mvc.perform(get("/admin/salas/{id}/editar", id).session(admin))
                .andExpect(content().string(containsString("Editar sala")));
        mvc.perform(post("/admin/salas").with(csrf()).session(admin).param("id", id.toString())
                        .param("identificacao", "Sala Teste").param("localizacao", "Anexo")
                        .param("capacidade", "6").param("situacao", "MANUTENCAO"))
                .andExpect(flash().attribute("sucesso", "feedback.room.updated"));
        assertThat(salas.findById(id).orElseThrow().getCapacidade()).isEqualTo(6);
        mvc.perform(post("/admin/salas/{id}/remover", id).with(csrf()).session(admin))
                .andExpect(flash().attribute("sucesso", "feedback.room.removed"));
        assertThat(salas.existsById(id)).isFalse();
    }

    @Test
    void perfilExigeSenhaAtualEPermiteAlterarDados() throws Exception {
        cadastrar("700002", "perfil@example.com", "aluno123");
        MockHttpSession aluno = login("700002", "aluno123");
        mvc.perform(get("/perfil").session(aluno)).andExpect(status().isOk());
        mvc.perform(post("/perfil").session(aluno).with(csrf()).param("nome", "Novo nome")
                        .param("email", "novo@example.com").param("senhaAtual", "errada"))
                .andExpect(content().string(containsString("A senha atual está incorreta.")));
        mvc.perform(post("/perfil").session(aluno).with(csrf()).param("nome", "Novo nome")
                        .param("email", "novo@example.com").param("senhaAtual", "aluno123").param("ra", "admin"))
                .andExpect(redirectedUrl("/perfil"));
        assertThat(usuarios.findByRa("700002").orElseThrow().getEmail()).isEqualTo("novo@example.com");
    }

    @Test
    void recuperacaoEnviaTokenDeUsoUnicoEEncerraSessoes() throws Exception {
        cadastrar("700003", "reset@example.com", "aluno123");
        MockHttpSession autenticada = login("700003", "aluno123");

        mvc.perform(post("/recuperar-senha").with(csrf()).param("ra", "700003").param("email", "outro@example.com"))
                .andExpect(flash().attribute("sucesso", "feedback.reset.request"));
        verifyNoInteractions(mail);
        mvc.perform(post("/recuperar-senha").with(csrf()).param("ra", "700003").param("email", "reset@example.com"))
                .andExpect(flash().attribute("sucesso", "feedback.reset.request"));

        var mensagem = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mail).send(mensagem.capture());
        assertThat(mensagem.getValue().getTo()).containsExactly("reset@example.com");
        var token = Pattern.compile("codigo=([A-Za-z0-9_-]{43})").matcher(mensagem.getValue().getText());
        assertThat(token.find()).isTrue();
        String codigo = token.group(1);

        var sessao = (MockHttpSession) mvc.perform(get("/redefinir-senha").param("codigo", codigo))
                .andExpect(redirectedUrl("/redefinir-senha")).andReturn().getRequest().getSession(false);
        mvc.perform(get("/redefinir-senha").session(sessao))
                .andExpect(content().string(containsString("Confirme a nova senha")));
        mvc.perform(post("/redefinir-senha").session(sessao).with(csrf())
                        .param("senha", "novasenha").param("confirmacao", "diferente"))
                .andExpect(content().string(containsString("As senhas devem ser iguais.")));
        mvc.perform(post("/redefinir-senha").session(sessao).with(csrf())
                        .param("senha", "novasenha").param("confirmacao", "novasenha"))
                .andExpect(redirectedUrl("/login"));
        mvc.perform(get("/salas").session(autenticada))
                .andExpect(redirectedUrl("/login?sessao"));
        mvc.perform(post("/login").with(csrf()).param("ra", "700003").param("senha", "aluno123"))
                .andExpect(redirectedUrl("/login?erro"));
        login("700003", "novasenha");

        mvc.perform(get("/redefinir-senha").param("codigo", codigo).session(sessao))
                .andExpect(redirectedUrl("/redefinir-senha"));
        mvc.perform(get("/redefinir-senha").session(sessao))
                .andExpect(content().string(containsString("já foi usado")));
    }

    private void cadastrar(String ra, String email, String senha) throws Exception {
        mvc.perform(post("/cadastro").with(csrf()).param("nome", "Aluno de teste").param("ra", ra)
                        .param("email", email).param("senha", senha))
                .andExpect(redirectedUrl("/login"));
    }
}
