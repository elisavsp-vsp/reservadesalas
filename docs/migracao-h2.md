# Migrar dados já existentes do H2

A distribuição de demonstração inicia um banco novo. Se você usava a versão anterior com um arquivo `data/reservasalas.mv.db`, guarde uma cópia antes de migrar.

1. Pare a aplicação antiga. Faça uma cópia do arquivo H2 e abra essa cópia com a mesma versão do H2 usada pelo projeto anterior, em modo de arquivo.
2. Exporte as tabelas por CSV com cabeçalhos. Use o console H2 ou o `org.h2.tools.Shell` da versão anterior.

   ```sql
   CALL CSVWRITE('usuarios.csv', 'SELECT ID, NOME, EMAIL, RA, SENHA_HASH, TIPO FROM USUARIOS', 'charset=UTF-8');
   CALL CSVWRITE('salas.csv', 'SELECT ID, IDENTIFICACAO, LOCALIZACAO, CAPACIDADE, SITUACAO FROM SALAS', 'charset=UTF-8');
   CALL CSVWRITE('reservas.csv', 'SELECT ID, USUARIO_ID, SALA_ID, DATA, HORA_INICIO, HORA_FIM FROM RESERVAS', 'charset=UTF-8');
   ```

3. Inicie a versão atual em um **PostgreSQL vazio**, sem o perfil `demo`, para que o Flyway crie as tabelas. Pare a aplicação após a inicialização. Conecte-se pelo `psql` na pasta que contém os três CSVs e execute o bloco abaixo. As tabelas `usuarios`, `salas` e `reservas` devem estar vazias.

   ```sql
   \set ON_ERROR_STOP on
   BEGIN;
   \copy usuarios(id, nome, email, ra, senha_hash, tipo) FROM 'usuarios.csv' WITH (FORMAT csv, HEADER true, ENCODING 'UTF8')
   \copy salas(id, identificacao, localizacao, capacidade, situacao) FROM 'salas.csv' WITH (FORMAT csv, HEADER true, ENCODING 'UTF8')
   \copy reservas(id, usuario_id, sala_id, data, hora_inicio, hora_fim) FROM 'reservas.csv' WITH (FORMAT csv, HEADER true, ENCODING 'UTF8')
   SELECT setval(pg_get_serial_sequence('usuarios', 'id'), coalesce(max(id), 1), count(*) > 0) FROM usuarios;
   SELECT setval(pg_get_serial_sequence('salas', 'id'), coalesce(max(id), 1), count(*) > 0) FROM salas;
   SELECT setval(pg_get_serial_sequence('reservas', 'id'), coalesce(max(id), 1), count(*) > 0) FROM reservas;
   COMMIT;
   ```

4. Confira as contagens e teste o login com uma conta migrada. A migração mantém os RAs, os hashes BCrypt e os vínculos de reservas. Elimine as cópias temporárias dos CSVs de acordo com as práticas de tratamento de dados da equipe.
