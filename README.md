# Sistema Web para Reserva de Salas de Estudo

Protótipo final da disciplina Tópicos em Engenharia de Software da UFSCar. Alunos podem consultar salas, reservar horários e gerenciar suas reservas. Administradores cadastram, editam e removem salas, consultam todas as reservas e podem cancelá-las. A interface está disponível em português do Brasil e inglês.

[Repositório do projeto](https://github.com/elisavsp-vsp/reservadesalas)

## Executar localmente

Instale o **JDK 21**, o **Maven 3.9 ou superior** e o **Docker com Compose**. A partir da pasta que contém o `pom.xml`, inicie o PostgreSQL e o Mailpit e execute a aplicação com o perfil de demonstração.

```bash
docker compose up -d --wait
mvn -Dspring-boot.run.profiles=demo spring-boot:run
```

Abra **http://localhost:8080**. O PostgreSQL guarda os dados no volume `postgres-data`. O Flyway cria e valida o esquema de forma versionada.

No **IntelliJ IDEA**, abra a pasta como projeto Maven, selecione o JDK 21 e execute o mesmo comando no terminal da IDE. Também é possível rodar `ReservaSalasApplication` pela IDE com `SPRING\_PROFILES\_ACTIVE=demo` nas variáveis de ambiente da configuração de execução. Em ambos os casos, inicie os serviços do Compose antes.

### Contas de demonstração

|Perfil|RA|Senha inicial|E-mail cadastrado|
|-|-|-|-|
|Aluna|`100001`|`aluno123`|`ana@estudante.example`|
|Aluno|`100002`|`aluno123`|`lucas@estudante.example`|
|Administrador|`admin`|`admin123`|`admin@biblioteca.example`|

O perfil `demo` carrega contas fictícias, quatro salas e duas reservas para o próximo dia útil na primeira execução com um banco vazio. A Sala 04 está em manutenção. As alterações feitas durante a demonstração ficam no banco. Use **http://localhost:8025** para receber o e-mail de recuperação no Mailpit.

### Configuração e empacotamento

```bash
mvn clean verify
java -jar target/reserva-salas-2.0.0.jar --spring.profiles.active=demo
```

O Maven produz um JAR executável com as páginas, os estilos e as dependências da aplicação. O PostgreSQL e o SMTP podem ser fornecidos por serviços já instalados em vez do Compose. Configure os valores abaixo no ambiente.

|Variáveis|Uso|
|-|-|
|`DB\_URL`, `DB\_USER`, `DB\_PASSWORD`|Conexão PostgreSQL. Padrão local `jdbc:postgresql://localhost:5432/reservas`, usuário `reservas` e senha `reservas-local`.|
|`DB\_PORT`|Porta local do PostgreSQL no Compose e na URL padrão.|
|`MAIL\_HOST`, `MAIL\_PORT`, `MAIL\_FROM`|Servidor SMTP, porta e remetente. Padrão local `localhost:1025`, com Mailpit.|
|`MAIL\_USER`, `MAIL\_PASSWORD`, `MAIL\_AUTH`, `MAIL\_STARTTLS`|Credenciais e parâmetros de autenticação e STARTTLS do SMTP.|
|`PORT`, `APP\_BASE\_URL`, `SESSION\_COOKIE\_SECURE`|Porta HTTP, URL de origem usada nos links de recuperação e atributo Secure do cookie de sessão.|

O perfil `demo` contém credenciais públicas e é destinado à avaliação local. Para um ambiente compartilhado, use um banco próprio sem o perfil `demo`, credenciais próprias, SMTP com TLS e uma URL HTTPS com `SESSION\_COOKIE\_SECURE=true`. O cadastro pela interface sempre cria alunos. Para provisionar o primeiro administrador em uma base própria, cadastre uma conta dedicada pela interface e, com acesso administrativo ao banco, altere o campo `tipo` de seu RA para `ADMINISTRADOR`. A nova permissão entra em vigor no próximo login.

A versão anterior armazenava os dados em `data/` no H2. Se houver dados locais a preservar, siga o [guia de migração](docs/migracao-h2.md).

## Arquitetura

|Camada|Componentes|
|-|-|
|Visão|Páginas Thymeleaf, fragmentos de navegação/horários, Bootstrap empacotado localmente e catálogos de mensagens em PT-BR e EN.|
|Controle|Controladores Spring MVC. Recebem formulários e parâmetros, validam a entrada e selecionam as páginas.|
|Serviço|Regras de salas, reservas, contas e recuperação de senha. As operações de escrita usam transações.|
|Domínio e persistência|Entidades JPA `Usuario`, `Sala` e `Reserva`, DAOs Spring Data e migrações Flyway para PostgreSQL.|

Os controladores e serviços recebem as dependências por construtor com `@Autowired`, mantendo os campos `final`. A configuração de idiomas usa um seletor na navegação e um cookie de preferência. O Spring Security protege as rotas e os formulários com autenticação, papéis e CSRF. Senhas usam BCrypt. A recuperação usa um código aleatório de uso único, armazenado como hash e válido por 30 minutos. A alteração de senha encerra as sessões da conta.

## Regras de reserva

* Cada bloco dura uma hora. A biblioteca opera em dias úteis, das 08h às 12h e das 14h às 20h, no fuso de São Paulo.
* Alunos podem editar as próprias reservas futuras, inclusive trocar de sala. A atualização mantém o mesmo identificador. Se a alteração falhar, o horário original continua reservado.
* Salas em manutenção ficam visíveis e bloqueiam novas reservas. A remoção de uma sala exclui também suas reservas após confirmação.
* A transação bloqueia a sala durante a alocação. Uma restrição única no banco garante exclusividade de horário mesmo com requisições simultâneas.

Confira o [roteiro de testes e a rastreabilidade](docs/roteiro-de-testes.md).



* Diretrizes utilizadas para acessar conta admim: 

Em Modify Options selecionar Environment variables e adicionar DB\_URL=jdbc:postgresql://127.0.0.1:5432/reservas\_demo e em Program arguments adicionar --spring.profiles.active=demo --spring.datasource.url=jdbc:postgresql://127.0.0.1:5432/reservas\_demo no terminal executar docker compose exec -T postgres psql -U reservas -d reservas\_demo -c "SELECT ra, tipo FROM usuarios ORDER BY ra;" -c "SELECT count(\*) AS total\_salas FROM salas;"



