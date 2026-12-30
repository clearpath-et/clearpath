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
    int start = schema.indexOf("CREATE TABLE IF NOT EXISTS users (");
    int end = schema.indexOf("CREATE INDEX IF NOT EXISTS idx_users_department_id", start);
    String usersTable = schema.substring(start, end);

    assertTrue(usersTable.contains("password_hash"));
    assertFalse(usersTable.matches("(?s).*\\n\\s+password\\s+.*"));
  }

  @Test
  void resetTokensStoreOnlyAHash() throws Exception {
    String schema = Files.readString(Path.of("..", "db", "schema.sql"));
    int start = schema.indexOf("CREATE TABLE IF NOT EXISTS password_reset_tokens (");
    int end = schema.indexOf("CREATE INDEX IF NOT EXISTS idx_password_reset_user_id", start);
    String table = schema.substring(start, end);

    assertTrue(table.contains("token_hash"));
    assertFalse(table.matches("(?s).*\\n\\s+token\\s+.*"));
  }
}
