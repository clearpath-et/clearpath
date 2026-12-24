package et.clearpath.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DbSettingsTest {

  @Test
  void neonPoolerUrlBecomesJdbcAndTurnsOffPreparedStatements() {
    DbSettings settings = DbSettings.parse(
        "postgresql://neon_user:secret@ep-demo-pooler.us-east-2.aws.neon.tech/neondb"
            + "?sslmode=require&channel_binding=require",
        null,
        null);

    assertEquals("neon_user", settings.user);
    assertEquals("secret", settings.password);
    assertTrue(settings.pooled);
    assertTrue(settings.jdbcUrl.startsWith(
        "jdbc:postgresql://ep-demo-pooler.us-east-2.aws.neon.tech:5432/neondb?"));
    assertTrue(settings.jdbcUrl.contains("sslmode=require"));
    assertTrue(settings.jdbcUrl.contains("channelBinding=require"));
    assertTrue(settings.jdbcUrl.contains("prepareThreshold=0"));
    assertFalse(settings.jdbcUrl.contains("secret"));
  }

  @Test
  void jdbcUrlStillUsesTheSeparateUserAndPassword() {
    DbSettings settings = DbSettings.parse(
        "jdbc:postgresql://ep-demo.us-east-2.aws.neon.tech:5432/neondb?sslmode=require",
        "neon_user",
        "secret");

    assertEquals("neon_user", settings.user);
    assertFalse(settings.pooled);
    assertFalse(settings.jdbcUrl.contains("prepareThreshold=0"));
  }

  @Test
  void quotedNeonUrlIsAccepted() {
    DbSettings settings = DbSettings.parse(
        "\"postgresql://neon_user:secret@ep-demo-pooler.us-east-2.aws.neon.tech/neondb?sslmode=require\"",
        null,
        null);
    assertEquals("neon_user", settings.user);
    assertTrue(settings.pooled);
  }

  @Test
  void mysqlUrlIsRejected() {
    IllegalStateException error = assertThrows(
        IllegalStateException.class,
        () -> DbSettings.parse("jdbc:mysql://127.0.0.1:3306/clearpath", "clearpath", "x"));
    assertTrue(error.getMessage().contains("Neon Postgres"));
  }
}
