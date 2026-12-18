
package dev.akash.productservice.integration;

import dev.akash.productservice.config.MySQLTestContainerConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.mysql.MySQLContainer;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("integration")
@Import(MySQLTestContainerConfig.class)
class MySQLContainerIntegrationTest {

    @Autowired
    private MySQLContainer mysqlContainer;

    @Autowired
    private DataSource dataSource;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldStartMySQLContainer() {

        assertTrue(mysqlContainer.isRunning());

        System.out.println(
                "Container ID: " + mysqlContainer.getContainerId()
        );

        System.out.println(
                "Mapped port: " + mysqlContainer.getMappedPort(3306)
        );
    }

    @Test
    void shouldEstablishDatabaseConnection() throws SQLException {

        try (Connection connection = dataSource.getConnection()) {

            assertTrue(connection.isValid(5));

            assertEquals(
                    mysqlContainer.getDatabaseName(),
                    connection.getCatalog()
            );
        }
    }

    @Test
    void shouldConnectToCorrectIntegrationDatabase() {

        String databaseName = jdbcTemplate.queryForObject(
                "SELECT DATABASE()",
                String.class
        );

        assertEquals(
                "flashcart_integration_test",
                databaseName
        );
    }

    @Test
    void shouldExecuteAllFlywayMigrations() {

        List<String> versions = jdbcTemplate.queryForList(
                """
                SELECT version
                FROM flyway_schema_history
                WHERE success = TRUE
                ORDER BY installed_rank
                """,
                String.class
        );

        assertEquals(
                List.of("1", "2", "3"),
                versions
        );

        Integer failedMigrations = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM flyway_schema_history
                WHERE success = FALSE
                """,
                Integer.class
        );

        assertEquals(0, failedMigrations);
    }

    @Test
    void shouldCreateProductsTable() {

        Integer count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM information_schema.tables
                WHERE table_schema = DATABASE()
                AND table_name = 'products'
                """,
                Integer.class
        );

        assertEquals(1, count);
    }

    @Test
    void shouldCreateCategoriesTable() {

        Integer count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM information_schema.tables
                WHERE table_schema = DATABASE()
                AND table_name = 'categories'
                """,
                Integer.class
        );

        assertEquals(1, count);
    }

    @Test
    void shouldCreateOptimizedProductIndex() {

        List<String> indexedColumns = jdbcTemplate.queryForList(
                """
                SELECT column_name
                FROM information_schema.statistics
                WHERE table_schema = DATABASE()
                AND table_name = 'products'
                AND index_name = 'idx_products_category_status_price'
                ORDER BY seq_in_index
                """,
                String.class
        );

        assertEquals(
                List.of("category_id", "status", "price"),
                indexedColumns
        );
    }
}
