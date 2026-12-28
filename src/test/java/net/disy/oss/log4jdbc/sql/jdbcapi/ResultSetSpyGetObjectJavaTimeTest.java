package net.disy.oss.log4jdbc.sql.jdbcapi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import net.disy.oss.log4jdbc.log.SpyLogDelegator;
import org.junit.jupiter.api.Test;

/**
 * Regression test for issue #5: some drivers (e.g. PostgreSQL for a
 * {@code TIMESTAMP WITHOUT TIME ZONE} column) throw
 * {@code conversion to class java.time.Instant from timestamp not supported}
 * from {@code ResultSet.getObject(int, Class)}. The spy must fall back to
 * {@code getTimestamp}/{@code getDate}/{@code getTime} and convert.
 */
class ResultSetSpyGetObjectJavaTimeTest {

  private static final Instant INSTANT = Instant.parse("2022-03-23T12:10:58.123456789Z");
  private static final Timestamp TIMESTAMP = Timestamp.from(INSTANT);
  private static final Date DATE = new Date(INSTANT.toEpochMilli());
  private static final Time TIME = new Time(INSTANT.toEpochMilli());

  private static SpyLogDelegator silentDelegator() {
    return (SpyLogDelegator) Proxy.newProxyInstance(
        ResultSetSpyGetObjectJavaTimeTest.class.getClassLoader(),
        new Class<?>[] {SpyLogDelegator.class},
        (proxy, method, args) -> {
          Class<?> rt = method.getReturnType();
          if (rt == boolean.class) return false;
          if (rt == int.class || rt == short.class || rt == byte.class) return 0;
          if (rt == long.class) return 0L;
          return null;
        });
  }

  /** Fake driver ResultSet: getObject(Class) always fails like PostgreSQL. */
  private static ResultSet failingGetObjectResultSet() {
    InvocationHandler handler = (proxy, method, args) -> {
      switch (method.getName()) {
        case "getObject":
          if (args != null && args.length == 2 && args[1] instanceof Class) {
            throw new SQLException(
                "conversion to class " + args[1] + " from timestamp not supported");
          }
          return null;
        case "getTimestamp":
          return TIMESTAMP;
        case "getDate":
          return DATE;
        case "getTime":
          return TIME;
        case "getWasNull":
          return false;
        default:
          Class<?> rt = method.getReturnType();
          if (rt == boolean.class) return false;
          if (rt == int.class || rt == short.class || rt == byte.class) return 0;
          if (rt == long.class) return 0L;
          if (rt == double.class) return 0.0;
          return null;
      }
    };
    return (ResultSet) Proxy.newProxyInstance(
        ResultSetSpyGetObjectJavaTimeTest.class.getClassLoader(),
        new Class<?>[] {ResultSet.class}, handler);
  }

  private ResultSetSpy spy() {
    return new ResultSetSpy(null, failingGetObjectResultSet(), silentDelegator());
  }

  @Test
  void getObjectByIndexFallsBackForInstant() throws SQLException {
    assertEquals(INSTANT, spy().getObject(2, Instant.class));
  }

  @Test
  void getObjectByLabelFallsBackForInstant() throws SQLException {
    assertEquals(INSTANT, spy().getObject("created_time", Instant.class));
  }

  @Test
  void getObjectFallsBackForLocalDateTime() throws SQLException {
    assertEquals(TIMESTAMP.toLocalDateTime(), spy().getObject(1, LocalDateTime.class));
  }

  @Test
  void getObjectFallsBackForLocalDate() throws SQLException {
    assertEquals(DATE.toLocalDate(), spy().getObject(1, LocalDate.class));
  }

  @Test
  void getObjectFallsBackForLocalTime() throws SQLException {
    assertEquals(TIME.toLocalTime(), spy().getObject(1, LocalTime.class));
  }

  @Test
  void getObjectFallsBackForZonedDateTime() throws SQLException {
    assertEquals(INSTANT.atZone(ZoneId.systemDefault()), spy().getObject(1, ZonedDateTime.class));
  }

  @Test
  void nonJavaTimeTypeStillPropagatesDriverException() {
    assertThrows(SQLException.class, () -> spy().getObject(1, String.class));
  }
}
