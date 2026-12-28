package net.disy.oss.log4jdbc.sql.jdbcapi;

import java.sql.CallableStatement;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.Month;
import java.time.OffsetDateTime;
import java.time.OffsetTime;
import java.time.Year;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;

/**
 * Fallback conversion for {@code getObject(..., Class)} calls that a driver
 * cannot perform itself. Some drivers (notably PostgreSQL for
 * {@code TIMESTAMP WITHOUT TIME ZONE} columns) throw
 * {@code conversion to class java.time.Instant from timestamp not supported}
 * even though the value is available via {@code getTimestamp}/{@code getDate}/
 * {@code getTime}. The spies use this only after the driver's own
 * {@code getObject} has failed, so drivers that support the conversion
 * natively are unaffected.
 */
final class JavaTimeConversion {

  private JavaTimeConversion() {
  }

  static boolean isSupported(Class<?> type) {
    return type == Instant.class || type == LocalDateTime.class
        || type == LocalDate.class || type == LocalTime.class
        || type == OffsetDateTime.class || type == ZonedDateTime.class
        || type == OffsetTime.class || type == Year.class
        || type == YearMonth.class || type == Month.class
        || type == DayOfWeek.class;
  }

  @SuppressWarnings("unchecked")
  static <T> T fromTimestamp(Timestamp ts, Class<T> type) throws SQLException {
    if (ts == null) {
      return null;
    }
    if (type == Instant.class) {
      return (T) ts.toInstant();
    }
    if (type == LocalDateTime.class) {
      return (T) ts.toLocalDateTime();
    }
    if (type == ZonedDateTime.class) {
      return (T) ts.toInstant().atZone(ZoneId.systemDefault());
    }
    if (type == OffsetDateTime.class) {
      return (T) ts.toInstant().atOffset(ZoneOffset.UTC);
    }
    throw new SQLException("java.time conversion from timestamp not supported for " + type);
  }

  @SuppressWarnings("unchecked")
  static <T> T fromDate(Date date, Class<T> type) throws SQLException {
    if (date == null) {
      return null;
    }
    LocalDate localDate = date.toLocalDate();
    if (type == LocalDate.class) {
      return (T) localDate;
    }
    if (type == Year.class) {
      return (T) Year.from(localDate);
    }
    if (type == YearMonth.class) {
      return (T) YearMonth.from(localDate);
    }
    if (type == Month.class) {
      return (T) Month.from(localDate);
    }
    if (type == DayOfWeek.class) {
      return (T) DayOfWeek.from(localDate);
    }
    throw new SQLException("java.time conversion from date not supported for " + type);
  }

  @SuppressWarnings("unchecked")
  static <T> T fromTime(Time time, Class<T> type) throws SQLException {
    if (time == null) {
      return null;
    }
    if (type == LocalTime.class) {
      return (T) time.toLocalTime();
    }
    if (type == OffsetTime.class) {
      return (T) time.toLocalTime().atOffset(ZoneOffset.UTC);
    }
    throw new SQLException("java.time conversion from time not supported for " + type);
  }

  private static boolean isTimestampType(Class<?> type) {
    return type == Instant.class || type == LocalDateTime.class
        || type == ZonedDateTime.class || type == OffsetDateTime.class;
  }

  private static boolean isDateType(Class<?> type) {
    return type == LocalDate.class || type == Year.class || type == YearMonth.class
        || type == Month.class || type == DayOfWeek.class;
  }

  static <T> T fromResultSet(ResultSet rs, int columnIndex, Class<T> type)
      throws SQLException {
    if (isTimestampType(type)) {
      return fromTimestamp(rs.getTimestamp(columnIndex), type);
    }
    if (isDateType(type)) {
      return fromDate(rs.getDate(columnIndex), type);
    }
    return fromTime(rs.getTime(columnIndex), type);
  }

  static <T> T fromResultSet(ResultSet rs, String columnLabel, Class<T> type)
      throws SQLException {
    if (isTimestampType(type)) {
      return fromTimestamp(rs.getTimestamp(columnLabel), type);
    }
    if (isDateType(type)) {
      return fromDate(rs.getDate(columnLabel), type);
    }
    return fromTime(rs.getTime(columnLabel), type);
  }

  static <T> T fromCallableStatement(CallableStatement cs, int parameterIndex, Class<T> type)
      throws SQLException {
    if (isTimestampType(type)) {
      return fromTimestamp(cs.getTimestamp(parameterIndex), type);
    }
    if (isDateType(type)) {
      return fromDate(cs.getDate(parameterIndex), type);
    }
    return fromTime(cs.getTime(parameterIndex), type);
  }

  static <T> T fromCallableStatement(CallableStatement cs, String parameterName, Class<T> type)
      throws SQLException {
    if (isTimestampType(type)) {
      return fromTimestamp(cs.getTimestamp(parameterName), type);
    }
    if (isDateType(type)) {
      return fromDate(cs.getDate(parameterName), type);
    }
    return fromTime(cs.getTime(parameterName), type);
  }
}
