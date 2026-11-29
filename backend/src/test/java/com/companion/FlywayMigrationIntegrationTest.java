package com.companion;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Sobe o backend num MySQL de verdade, com a configuração de produção: o
 * Flyway cria as tabelas pela V1 e o Hibernate (ddl-auto=validate) confere se
 * elas batem com as entidades. Se alguém mudar uma entidade sem criar a
 * migração, este teste falha.
 *
 * Só roda com a variável MYSQL_TEST_URL apontando para um banco VAZIO, por exemplo:
 *
 *   docker run -d --name companion-mysql-teste -p 3399:3306 -e MYSQL_ROOT_PASSWORD=teste -e MYSQL_DATABASE=companion mysql:8.4
 *   $env:MYSQL_TEST_URL="jdbc:mysql://localhost:3399/companion?allowPublicKeyRetrieval=true&useSSL=false"
 *   $env:MYSQL_TEST_PASSWORD="teste"; .\gradlew.bat test --tests "*FlywayMigrationIntegrationTest"
 */
@EnabledIfEnvironmentVariable(named = "MYSQL_TEST_URL", matches = "jdbc:mysql:.*")
@SpringBootTest(properties = {
        "spring.datasource.url=${MYSQL_TEST_URL}",
        "spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver",
        "spring.datasource.username=${MYSQL_TEST_USER:root}",
        "spring.datasource.password=${MYSQL_TEST_PASSWORD:}",
        // Os testes não leem o application.properties principal (o de
        // src/test/resources o substitui), então repete aqui a configuração dele.
        "spring.flyway.enabled=true",
        "spring.flyway.locations=classpath:db/migration",
        "spring.flyway.table=flyway_structure_history",
        "spring.flyway.baseline-on-migrate=true",
        "spring.flyway.baseline-version=1",
        "spring.jpa.hibernate.ddl-auto=validate"
})
class FlywayMigrationIntegrationTest {

    @Autowired JdbcTemplate jdbcTemplate;

    @Test
    void flywayCreatesTheSchemaThatHibernateValidates() {
        // Chegar aqui já significa que o Hibernate validou todas as entidades.
        Integer applied = jdbcTemplate.queryForObject(
                "select count(*) from flyway_structure_history where version = '1' and success = 1",
                Integer.class);
        assertEquals(1, applied);

        Integer tables = jdbcTemplate.queryForObject(
                "select count(*) from information_schema.tables where table_schema = database()"
                        + " and table_name in ('users', 'posts', 'audit_logs')",
                Integer.class);
        assertTrue(tables != null && tables == 3, "tabelas criadas pela V1: " + tables);
    }
}
