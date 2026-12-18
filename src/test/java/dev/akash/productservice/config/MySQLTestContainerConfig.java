
package dev.akash.productservice.config;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.mysql.MySQLContainer;

@TestConfiguration(proxyBeanMethods = false)
public class MySQLTestContainerConfig {

    @Bean
    @ServiceConnection
    public MySQLContainer mysqlContainer() {

        return new MySQLContainer("mysql:8.4")
                .withDatabaseName("flashcart_integration_test")
                .withUsername("integration_user")
                .withPassword("integration_password");
    }
}
