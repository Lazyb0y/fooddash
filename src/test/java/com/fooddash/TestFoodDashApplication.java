package com.fooddash;

import org.springframework.boot.SpringApplication;

/**
 * Runs FoodDash with a throwaway MySQL in Docker, so nothing else needs installing: ./mvnw
 * spring-boot:test-run. The data disappears when the app stops.
 */
class TestFoodDashApplication {

  public static void main(String[] args) {
    SpringApplication.from(FoodDashApplication::main)
        .with(TestcontainersConfiguration.class)
        .run(args);
  }
}
