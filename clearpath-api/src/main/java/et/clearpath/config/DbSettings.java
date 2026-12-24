package et.clearpath.config;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Turns a Neon {@code postgresql://} URL or a {@code jdbc:postgresql://} URL into pool settings.
 * The password is never written to logs.
 */
public final class DbSettings {

  final String jdbcUrl;
  final String user;
  final String password;
  final boolean pooled;

  DbSettings(String jdbcUrl, String user, String password, boolean pooled) {
    this.jdbcUrl = jdbcUrl;
    this.user = user;
    this.password = password;
    this.pooled = pooled;
  }

  static DbSettings fromEnvironment() {
    String raw = firstPresent("CLEARPATH_DB_URL", "DATABASE_URL");
    if (raw == null) {
      throw new IllegalStateException("Missing environment variable CLEARPATH_DB_URL");
    }
    return parse(raw, System.getenv("CLEARPATH_DB_USER"), System.getenv("CLEARPATH_DB_PASSWORD"));
  }

  static DbSettings parse(String raw, String envUser, String envPassword) {
    String value = stripQuotes(raw.trim());
    String lower = value.toLowerCase(Locale.ROOT);
    if (lower.startsWith("jdbc:mysql:") || lower.startsWith("mysql:")) {
      throw new IllegalStateException(
          "ClearPath uses Neon Postgres. Set CLEARPATH_DB_URL to the Neon connection string.");
    }
    if (lower.startsWith("jdbc:postgresql:")) {
      return fromJdbc(value, envUser, envPassword);
    }
    if (lower.startsWith("postgres://") || lower.startsWith("postgresql://")) {
      return fromNeonUri(value, envUser, envPassword);
    }
    throw new IllegalStateException(
        "CLEARPATH_DB_URL must be a Neon postgresql:// URL or a jdbc:postgresql:// URL.");
  }

  private static DbSettings fromJdbc(String jdbcUrl, String envUser, String envPassword) {
    String user = blankToNull(envUser);
    String password = envPassword;
    if (user == null) {
      throw new IllegalStateException("Missing environment variable CLEARPATH_DB_USER");
    }
    if (password == null) {
      throw new IllegalStateException("Missing environment variable CLEARPATH_DB_PASSWORD");
    }
    boolean pooled = jdbcUrl.toLowerCase(Locale.ROOT).contains("-pooler.");
    return new DbSettings(withPoolerSafety(jdbcUrl, pooled), user, password, pooled);
  }

  private static DbSettings fromNeonUri(String raw, String envUser, String envPassword) {
    URI uri;
    try {
      uri = URI.create(raw.replaceFirst("(?i)^postgres://", "postgresql://"));
    } catch (IllegalArgumentException exception) {
      throw new IllegalStateException("CLEARPATH_DB_URL is not a valid Postgres URL.", exception);
    }
    if (uri.getHost() == null || uri.getHost().isBlank()) {
      throw new IllegalStateException("CLEARPATH_DB_URL is missing a host.");
    }

    String database = uri.getPath() == null ? "" : uri.getPath().replaceFirst("^/", "");
    if (database.isBlank()) {
      throw new IllegalStateException("CLEARPATH_DB_URL is missing a database name.");
    }

    String rawUserInfo = uri.getRawUserInfo();
    String user = rawUserInfo == null ? blankToNull(envUser) : decode(userInfoUser(rawUserInfo));
    String password = rawUserInfo != null && rawUserInfo.contains(":")
        ? decode(userInfoPassword(rawUserInfo))
        : envPassword;
    if (user == null || user.isBlank()) {
      throw new IllegalStateException("Missing database user in CLEARPATH_DB_URL or CLEARPATH_DB_USER");
    }
    if (password == null) {
      throw new IllegalStateException("Missing database password in CLEARPATH_DB_URL or CLEARPATH_DB_PASSWORD");
    }

    int port = uri.getPort() > 0 ? uri.getPort() : 5432;
    boolean pooled = uri.getHost().toLowerCase(Locale.ROOT).contains("-pooler.");
    String jdbcUrl = "jdbc:postgresql://" + uri.getHost() + ":" + port + "/" + database;
    String query = jdbcQuery(uri.getRawQuery(), pooled);
    if (!query.isBlank()) {
      jdbcUrl = jdbcUrl + "?" + query;
    }
    return new DbSettings(jdbcUrl, user, password, pooled);
  }

  private static String jdbcQuery(String rawQuery, boolean pooled) {
    List<String> parts = new ArrayList<>();
    boolean ssl = false;
    boolean channel = false;
    boolean prepare = false;
    if (rawQuery != null && !rawQuery.isBlank()) {
      for (String pair : rawQuery.split("&")) {
        if (pair.isBlank()) {
          continue;
        }
        int split = pair.indexOf('=');
        String key = split < 0 ? pair : pair.substring(0, split);
        String value = split < 0 ? "" : pair.substring(split + 1);
        String jdbcKey = jdbcKey(key);
        if (jdbcKey == null) {
          continue;
        }
        if ("sslmode".equals(jdbcKey)) {
          ssl = true;
        }
        if ("channelBinding".equals(jdbcKey)) {
          channel = true;
        }
        if ("prepareThreshold".equals(jdbcKey)) {
          prepare = true;
        }
        parts.add(jdbcKey + "=" + value);
      }
    }
    if (!ssl) {
      parts.add("sslmode=require");
    }
    if (!channel) {
      parts.add("channelBinding=require");
    }
    if (pooled && !prepare) {
      parts.add("prepareThreshold=0");
    }
    if (parts.stream().noneMatch(part -> part.startsWith("connectTimeout="))) {
      parts.add("connectTimeout=20");
    }
    return String.join("&", parts);
  }

  private static String jdbcKey(String key) {
    return switch (key) {
      case "sslmode", "ssl", "channelBinding", "prepareThreshold", "ApplicationName" -> key;
      case "channel_binding" -> "channelBinding";
      case "application_name" -> "ApplicationName";
      default -> null;
    };
  }

  private static String withPoolerSafety(String jdbcUrl, boolean pooled) {
    if (!pooled || jdbcUrl.contains("prepareThreshold=")) {
      return jdbcUrl;
    }
    return jdbcUrl + (jdbcUrl.contains("?") ? "&" : "?") + "prepareThreshold=0";
  }

  private static String userInfoUser(String userInfo) {
    int split = userInfo.indexOf(':');
    return split < 0 ? userInfo : userInfo.substring(0, split);
  }

  private static String userInfoPassword(String userInfo) {
    int split = userInfo.indexOf(':');
    return split < 0 ? "" : userInfo.substring(split + 1);
  }

  private static String decode(String value) {
    return URLDecoder.decode(value.replace("+", "%2B"), StandardCharsets.UTF_8);
  }

  private static String firstPresent(String primary, String fallback) {
    String first = blankToNull(System.getenv(primary));
    return first != null ? first : blankToNull(System.getenv(fallback));
  }

  private static String blankToNull(String value) {
    return value == null || value.isBlank() ? null : value.trim();
  }

  private static String stripQuotes(String value) {
    if (value.length() >= 2) {
      char first = value.charAt(0);
      char last = value.charAt(value.length() - 1);
      if ((first == '"' && last == '"') || (first == '\'' && last == '\'')) {
        return value.substring(1, value.length() - 1);
      }
    }
    return value;
  }
}
