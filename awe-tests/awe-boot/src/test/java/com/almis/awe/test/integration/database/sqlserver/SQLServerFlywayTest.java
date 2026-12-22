package com.almis.awe.test.integration.database.sqlserver;

import com.almis.awe.test.integration.database.AbstractFlywayMigrationTest;
import com.almis.awe.testing.database.AweDatabaseTest;
import com.almis.awe.testing.database.TestDatabase;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;

import javax.sql.DataSource;
import java.sql.SQLException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("Sqlserver-Flyway")
@AweDatabaseTest(value = TestDatabase.SQLSERVER, flyway = true)
@TestPropertySource(locations = {"classpath:sqlserver.properties", "classpath:test-flyway.properties"})
class SQLServerFlywayTest extends AbstractFlywayMigrationTest {

  @Autowired
  private DataSource dataSource;

  @Override
  protected String dialect() {
    return "sqlserver";
  }

  @Test
  @DisplayName("No audit table has a unique index, so a user can repeat an operation on the same day")
  void testAuditTablesHaveNoUniqueIndex() throws SQLException {
    assertThat(uniqueAuditIndexes()).isEmpty();

    applyAgain("1.6.3");

    assertThat(uniqueAuditIndexes()).isEmpty();
  }

  private List<String> uniqueAuditIndexes() {
    return new JdbcTemplate(dataSource).queryForList("SELECT i.name FROM sys.indexes i "
      + "JOIN sys.tables t ON t.object_id = i.object_id WHERE t.name LIKE 'HIS%' AND i.is_unique = 1", String.class);
  }
}
