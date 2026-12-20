package et.clearpath.dao;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UsersSchemaTest {

  @Test
  void usersTableStoresOnlyAPasswordHash() throws Exception {
    String schema = Files.readString(Path.of("..", "db", "schema.sql"));
    int start = schema.indexOf("CREATE TABLE users (");
    int end = schema.indexOf(") ENGINE=InnoDB", start);
    String usersTable = schema.substring(start, end);

    assertTrue(usersTable.contains("password_hash"));
    assertFalse(usersTable.matches("(?s).*\\n\\s+password\\s+.*"));
  }
}
