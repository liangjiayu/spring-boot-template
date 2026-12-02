package com.example.app.support;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import javax.sql.DataSource;
import org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration(proxyBeanMethods = false)
@Profile("test")
class TestFlywayConfig {
  @Bean
  FlywayMigrationStrategy testFlywayMigrationStrategy() {
    return flyway -> {
      assertDisposableTestDatabase(flyway.getConfiguration().getDataSource());
      flyway.clean();
      flyway.migrate();
    };
  }

  private static void assertDisposableTestDatabase(DataSource dataSource) {
    try (Connection connection = dataSource.getConnection();
        Statement statement = connection.createStatement();
        ResultSet resultSet = statement.executeQuery("SELECT current_database()")) {
      String database = resultSet.next() ? resultSet.getString(1) : null;
      if (!"test".equals(database)
          && (database == null || !database.startsWith("spring_boot_template_test"))) {
        throw new IllegalStateException(
            "Only disposable databases named test or spring_boot_template_test* are permitted, got: "
                + database);
      }
    } catch (SQLException ex) {
      throw new IllegalStateException("Failed to verify test database name", ex);
    }
  }
}
