package co.com.bancolombia.jpa.calendar;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import javax.sql.DataSource;
import java.lang.reflect.Field;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("MurexCalendarJdbcGateway Tests")
class MurexCalendarJdbcGatewayTest {

    private static final String SQL_SELECT_HOLIDAYS =
            "SELECT M_DATE FROM MUREX.CAL_HOL_DBF " +
                    "WHERE M_DATE >= ? AND M_DATE <= ? AND M_CAL_LABEL = ?";
    private DataSource dataSource;
    private Connection connection;
    private PreparedStatement ps;
    private ResultSet rs;

    private static void injectDataSource (MurexCalendarJdbcGateway gateway, DataSource ds) throws Exception {
        Field f = MurexCalendarJdbcGateway.class.getDeclaredField("dataSource");
        f.setAccessible(true);
        f.set(gateway, ds);
    }

    private static int countBusinessDaysInclusive (LocalDate start, LocalDate end, Set<LocalDate> holidays) {
        int count = 0;
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            DayOfWeek w = d.getDayOfWeek();
            if (w != DayOfWeek.SATURDAY && w != DayOfWeek.SUNDAY && !holidays.contains(d)) {
                count++;
            }
        }
        return count;
    }

    @BeforeEach
    void setup () throws Exception {
        dataSource = mock(DataSource.class);
        connection = mock(Connection.class);
        ps = mock(PreparedStatement.class);
        rs = mock(ResultSet.class);

        when(dataSource.getConnection()).thenReturn(connection);

        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.prepareStatement(SQL_SELECT_HOLIDAYS)).thenReturn(ps);
        ps.setDate(1, Date.valueOf(LocalDate.now().minusDays(7)));
        ps.setDate(2, Date.valueOf(LocalDate.now().plusDays(90)));
        ps.setString(3, "BOB");
        when(ps.executeQuery()).thenReturn(rs);
        when(rs.next()).thenReturn(Boolean.FALSE); // default: no holidays
    }

    @Nested
    @DisplayName("workingDays() happy paths")
    class WorkingDaysHappy {
        @Test
        @DisplayName("Should compute working days with no holidays and cache first load")
        void shouldComputeWorkingDaysNoHolidays () throws Exception {
            LocalDate from = LocalDate.now().with(DayOfWeek.MONDAY);
            LocalDate to = from.plusDays(4); // Mon..Fri

            MurexCalendarJdbcGateway gateway =
                    new MurexCalendarJdbcGateway(dataSource, "BOB", 7, 90);

            injectDataSource(gateway, dataSource);

            int expectedBusiness = countBusinessDaysInclusive(from, to, Set.of());
            int expected = Math.max(0, expectedBusiness - 1);

            int result = gateway.workingDays(from, to, "BOB").block();

            assertThat(result).isEqualTo(expected);

            InOrder order = inOrder(dataSource, connection, ps);
            order.verify(dataSource).getConnection();
            order.verify(connection).prepareStatement("SELECT M_DATE FROM MUREX.CAL_HOL_DBF WHERE M_DATE >= ? AND M_DATE <= ? AND M_CAL_LABEL = ?");
        }

        @Test
        @DisplayName("Should normalize reversed range (from > to)")
        void shouldNormalizeReversedRange () throws Exception {
            LocalDate start = LocalDate.now().with(DayOfWeek.MONDAY);
            LocalDate end = start.plusDays(2);

            MurexCalendarJdbcGateway gateway =
                    new MurexCalendarJdbcGateway(dataSource, "BOB", 7, 90);

            injectDataSource(gateway, dataSource);

            int normal = gateway.workingDays(start, end, "BOB").block();
            int reversed = gateway.workingDays(end, start, "BOB").block();

            assertThat(reversed).isEqualTo(normal);
        }

        @Test
        @DisplayName("Should accept null/blank label (normalized to null)")
        void shouldAcceptBlankLabel () throws Exception {
            LocalDate from = LocalDate.now().with(DayOfWeek.MONDAY);
            LocalDate to = from.plusDays(1);

            MurexCalendarJdbcGateway gateway =
                    new MurexCalendarJdbcGateway(dataSource, "BOB", 7, 90);

            injectDataSource(gateway, dataSource);

            int r1 = gateway.workingDays(from, to, null).block();
            int r2 = gateway.workingDays(from, to, "  ").block();
            assertThat(r1).isEqualTo(r2);
        }

        @Test
        @DisplayName("Should subtract holidays from working days")
        void shouldSubtractHolidays () throws Exception {
            LocalDate from = LocalDate.now().with(DayOfWeek.MONDAY);
            LocalDate to = from.plusDays(4); // Mon..Fri

            // Mock one holiday on Wednesday
            when(rs.next()).thenReturn(Boolean.TRUE, Boolean.FALSE);
            when(rs.getDate(1)).thenReturn(Date.valueOf(from.plusDays(2)));

            MurexCalendarJdbcGateway gateway =
                    new MurexCalendarJdbcGateway(dataSource, "BOB", 7, 90);

            injectDataSource(gateway, dataSource);

            int businessNoHoliday = countBusinessDaysInclusive(from, to, Set.of());
            int businessWithHoliday = countBusinessDaysInclusive(from, to, Set.of(from.plusDays(2)));

            int expected = Math.max(0, businessWithHoliday - 1);
            int result = gateway.workingDays(from, to, "BOB").block();

            assertThat(result).isEqualTo(expected);
            assertThat(businessWithHoliday).isEqualTo(businessNoHoliday - 1);
        }
    }

    @Nested
    @DisplayName("Cache behavior in ensureCoverage()")
    class CacheBehavior {
        @Test
        @DisplayName("Should not reload within same day, range and label")
        void shouldNotReloadWithinSameDayRangeLabel () throws Exception {
            LocalDate from = LocalDate.now().with(DayOfWeek.MONDAY);
            LocalDate to = from.plusDays(1);

            MurexCalendarJdbcGateway gateway =
                    new MurexCalendarJdbcGateway(dataSource, "BOB", 7, 90);

            injectDataSource(gateway, dataSource);

            gateway.workingDays(from, to, "BOB").block();
            gateway.workingDays(from, to, "BOB").block();

            verify(dataSource, times(1)).getConnection();
        }

        @Test
        @DisplayName("Should reload when label changes")
        void shouldReloadWhenLabelChanges () throws Exception {
            LocalDate from = LocalDate.now().with(DayOfWeek.MONDAY);
            LocalDate to = from.plusDays(1);

            MurexCalendarJdbcGateway gateway =
                    new MurexCalendarJdbcGateway(dataSource, "BOB", 7, 90);

            injectDataSource(gateway, dataSource);

            gateway.workingDays(from, to, "BOB").block();
            gateway.workingDays(from, to, "USD").block();

            verify(dataSource, times(2)).getConnection();
        }
    }

    @Nested
    @DisplayName("Error handling")
    class ErrorHandling {
        @Test
        @DisplayName("Should throw on null inputs")
        void shouldThrowOnNullInputs () throws Exception {
            MurexCalendarJdbcGateway gateway =
                    new MurexCalendarJdbcGateway(dataSource, "BOB", 7, 90);

            injectDataSource(gateway, dataSource);

            assertThatThrownBy(() -> gateway.workingDays(null, LocalDate.now(), "BOB").block())
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("from/to requeridos");

            assertThatThrownBy(() -> gateway.workingDays(LocalDate.now(), null, "BOB").block())
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("from/to requeridos");
        }

        @Test
        @DisplayName("Should wrap SQLExceptions in custom runtime exception")
        void shouldWrapSqlExceptions () throws Exception {
            when(dataSource.getConnection()).thenThrow(new SQLException("boom"));

            MurexCalendarJdbcGateway gateway =
                    new MurexCalendarJdbcGateway(dataSource, "BOB", 7, 90);

            injectDataSource(gateway, dataSource);

            LocalDate from = LocalDate.now().with(DayOfWeek.MONDAY);
            LocalDate to = from.plusDays(1);

            assertThatThrownBy(() -> gateway.workingDays(from, to, "BOB").block())
                    .isInstanceOf(MurexCalendarJdbcGateway.MurexCalendarJdbcException.class)
                    .hasMessage("Error querying MUREX.CAL_HOL_DBF");
        }
    }
}
