# Roteiro de testes

Para preparar o ambiente, siga o [README](../README.md). Execute `mvn clean verify` para os testes automatizados. Eles usam H2 em memória no escopo de testes para que o Maven possa rodar sem Docker. Execute o roteiro de integração abaixo com PostgreSQL, Flyway e Mailpit iniciados.

Use duas janelas ou perfis do navegador para manter contas distintas. Prefira um dia útil futuro e use os horários de demonstração apenas quando indicado. Na primeira execução, a carga inicial ocupa Sala 01 às 10h com Ana e Sala 02 às 15h com Lucas, no próximo dia útil.

## Cenários manuais

| Teste | Passos | Resultado esperado |
|---|---|---|
| Cadastro e autenticação | Tente cadastrar com campos vazios e com e-mail inválido. Cadastre um aluno fictício com RA novo. Repita o cadastro com o mesmo RA. Teste senha incorreta, senha correta e **Sair**. | Campos inválidos geram mensagens, RA repetido é recusado, apenas as credenciais corretas iniciam sessão e o logout protege as rotas privadas. |
| Salas e disponibilidade | Entre como Ana, consulte a Sala 01 no próximo dia útil e repita como Lucas. Consulte também a Sala 04. | A tela exibe identificação, localização, capacidade e situação. O mesmo bloco aparece como **Sua reserva** para Ana e **Reservado** para Lucas. Na Sala 04, blocos livres ficam indisponíveis. |
| Reserva e regras da biblioteca | Consulte um sábado, uma data passada e um dia útil futuro. No dia útil, reserve um bloco disponível. | O sábado exibe aviso, blocos passados ficam encerrados e o dia útil oferece 08h–11h e 14h–19h como horários de início. Após reservar, aparece confirmação e o bloco consta em **Minhas reservas**. |
| Concorrência | Com Ana e Lucas, abra a mesma sala, data e horário livre em duas janelas. Envie os dois formulários sem atualizar a segunda janela. | Uma reserva é confirmada. A outra tentativa informa que o horário ficou indisponível. A lista administrativa mostra um único registro para o período. |
| Edição | Em **Minhas reservas**, escolha **Editar** numa reserva futura, selecione outra sala ou data, consulte e confirme um bloco livre. Repita tentando um horário ocupado após abrir a tela de consulta. | O novo horário fica reservado e o anterior é liberado. Uma tentativa em conflito preserva o último horário confirmado. Reservas passadas não exibem **Editar**. |
| Cancelamento do aluno | Cancele uma reserva própria e consulte o horário novamente. Na outra conta, tente abrir a URL de edição de uma reserva da primeira conta. | O cancelamento é confirmado e libera o bloco. A tentativa de edição da outra conta é recusada. O teste de serviço também verifica a recusa ao cancelar reserva de terceiros. |
| Administração de salas | Entre como `admin`, cadastre uma sala, edite capacidade e situação e depois remova a sala. Acesse `/admin/salas` com um aluno. | O CRUD exibe as confirmações. A tentativa do aluno retorna acesso proibido. |
| Administração de reservas | Como administrador, abra **Todas as reservas**, identifique uma reserva de teste de outro aluno e cancele-a. | A tabela apresenta nome, RA, sala, data e horário. O administrador recebe confirmação e o bloco volta a ficar disponível. |
| Perfil | Altere nome e e-mail com senha atual incorreta. Repita com a senha correta. Opcionalmente, informe uma nova senha e faça login de novo. | A atualização só é aceita com a senha atual. RA permanece o mesmo. A alteração de senha encerra a sessão e exige as novas credenciais. |
| Recuperação | Solicite um link com RA e e-mail cadastrados. Abra a mensagem em **http://localhost:8025**, redefina a senha e tente reutilizar o link. Solicite também com e-mail incorreto. | O primeiro link permite confirmar a nova senha e perde a validade após o uso. A página confirma o pedido também com e-mail incorreto, sem enviar e-mail para ele. |
| Idiomas | Alterne PT/EN em login, disponibilidade, perfil e administração. Gere um erro de cadastro e solicite recuperação em EN. | Menus, datas exibidas, validações e e-mail seguem o idioma escolhido. O seletor mantém sala/data da consulta e a preferência sobrevive ao logout. Dados cadastrados permanecem como digitados. |
| Persistência | Cadastre uma sala de teste, feche a aplicação, pare os serviços com `docker compose down` e inicie-os novamente. | A sala continua no PostgreSQL e a carga inicial não duplica registros. |
| Interface e tempo | Em Chrome, Edge e Firefox, repita a navegação em largura de desktop e celular. Com a caixa Network aberta, meça a listagem e a consulta após a inicialização. | Formulários e tabelas continuam utilizáveis. Em condições locais normais, a listagem e a consulta devem responder em aproximadamente 3 segundos ou menos. |

## Rastreabilidade

| Requisitos | Implementação e verificação |
|---|---|
| RF001–RF006, RN006–RN008 | `AuthController`, `CadastroForm`, `UsuarioService`, restrição única de RA e Spring Security. Testes de cadastro, credenciais e logout. |
| RF007–RF010 | `SalaController`, `ReservaService.horariosDoDia`, páginas de salas. Testes dos estados dos blocos e consulta por data. |
| RF011–RF016, RN001–RN005 e RN009–RN013 | `ReservaController`, `ReservaService`, `HorarioFuncionamento`, restrições de período no PostgreSQL. Testes de conflito, limites, fim de semana, manutenção e reservas passadas. |
| RF017–RF020, RN014–RN015 | `ReservaController` e `ReservaService.cancelarComoAluno`. Testes de listagem e autorização por titular. |
| RF021–RF024 | `AdminSalaController`, `SalaService`. Teste de criação, edição e remoção de sala. |
| RF025–RF027, RN016 | `AdminReservaController`, `ReservaService.cancelarComoAdministrador`. Testes de listagem e cancelamento. |
| RNF001–RNF005 | Páginas responsivas, mensagens Thymeleaf, consultas JPA específicas e índices PostgreSQL. Roteiro de compatibilidade e tempo de resposta. |
| RNF006–RNF008 | Spring Security e BCrypt. Testes de acesso por papel, CSRF e hash de senha. |
| Edição de reserva, gestão da conta e internacionalização | Testes de reagendamento, perfil, recuperação de uso único, encerramento de sessão e mensagens em PT/EN. |
