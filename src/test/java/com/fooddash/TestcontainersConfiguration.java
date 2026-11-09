package com.fooddash;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.mysql.MySQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * A throwaway MySQL 8.4 in Docker for the integration tests and for running FoodDash locally
 * without installing MySQL. Spring Boot reads its address, user and password from the container
 * (@ServiceConnection), and Flyway creates the schema and the demo data in it.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

  @Bean
  @ServiceConnection
  MySQLContainer mysql() {
    return new MySQLContainer(DockerImageName.parse("mysql:8.4"));
  }
}
