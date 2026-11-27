package com.pedrolemos.estoque;

import org.springframework.boot.jdbc.autoconfigure.JdbcConnectionDetails;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.testcontainers.mysql.MySQLContainer;

@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    private static final MySQLContainer MYSQL = new MySQLContainer("mysql:8.4")
            .withDatabaseName("estoque");

    static {
        MYSQL.start();
    }

    @Bean
    JdbcConnectionDetails jdbcConnectionDetails() {
        return new JdbcConnectionDetails() {
            @Override
            public String getUsername() {
                return MYSQL.getUsername();
            }

            @Override
            public String getPassword() {
                return MYSQL.getPassword();
            }

            @Override
            public String getJdbcUrl() {
                return MYSQL.getJdbcUrl();
            }
        };
    }
}
