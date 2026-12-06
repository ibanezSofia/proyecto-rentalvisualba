package com.rentalvisualba.dashboard;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.rentalvisualba.dashboard.service.DashboardSummaryService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest
@EnabledIfEnvironmentVariable(named = "DASHBOARD_DB_INTEGRATION", matches = "true")
class DashboardSummaryDatabaseIntegrationTest {
    @Autowired
    private DashboardSummaryService service;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void summaryMatchesIndependentQueriesAgainstPostgres() {
        var summary = service.getSummary();
        YearMonth current = YearMonth.now();

        assertEquals(
            money(revenue(current)),
            money(summary.kpis().monthlyRevenue())
        );
        assertEquals(
            revenueChange(current),
            summary.kpis().monthlyRevenueChangePercent()
        );
        assertEquals(count("SELECT count(*) FROM rentals WHERE status IN ('ACTIVE', 'EN_MORA')"), summary.kpis().activeRentals());
        assertEquals(availableEquipment(), summary.kpis().availableEquipment());
        long totalEquipment = count("SELECT count(*) FROM equipment");
        assertEquals(totalEquipment, summary.kpis().totalEquipment());
        assertEquals(occupancy(totalEquipment), summary.kpis().occupancyPercent());

        assertEquals(6, summary.monthlyRevenue().size());
        for (var month : summary.monthlyRevenue()) {
            assertEquals(money(revenue(YearMonth.parse(month.month()))), money(month.amount()));
        }

        assertEquals(expectedEquipmentActivity(), summary.equipmentActivity().stream()
            .map(item -> new Activity(item.equipmentId(), item.operationCount(), item.relativePercent()))
            .toList());
    }

    private BigDecimal revenue(YearMonth month) {
        return jdbc.queryForObject(
            """
                SELECT COALESCE(SUM(total_amount), 0)
                FROM rentals
                WHERE status <> 'CANCELLED'
                  AND start_date >= ?
                  AND start_date < ?
                """,
            BigDecimal.class,
            month.atDay(1),
            month.plusMonths(1).atDay(1)
        );
    }

    private BigDecimal revenueChange(YearMonth month) {
        BigDecimal previous = revenue(month.minusMonths(1));
        if (previous.signum() == 0) {
            return BigDecimal.ZERO.setScale(1);
        }
        return revenue(month).subtract(previous)
            .multiply(BigDecimal.valueOf(100))
            .divide(previous, 1, RoundingMode.HALF_UP);
    }

    private long availableEquipment() {
        return count("""
            SELECT count(*)
            FROM equipment e
            WHERE e.location_status = 'IN_DEPOT'
              AND e.technical_status = 'OPTIMAL'
              AND NOT EXISTS (
                  SELECT 1
                  FROM rental_items ri
                  JOIN rentals r ON r.id = ri.rental_id
                  WHERE ri.equipment_id = e.id AND r.status IN ('ACTIVE', 'EN_MORA')
              )
            """);
    }

    private BigDecimal occupancy(long totalEquipment) {
        if (totalEquipment == 0) {
            return BigDecimal.ZERO.setScale(1);
        }
        long activeEquipment = count("""
            SELECT count(DISTINCT ri.equipment_id)
            FROM rental_items ri
            JOIN rentals r ON r.id = ri.rental_id
            WHERE r.status IN ('ACTIVE', 'EN_MORA')
            """);
        return BigDecimal.valueOf(activeEquipment)
            .multiply(BigDecimal.valueOf(100))
            .divide(BigDecimal.valueOf(totalEquipment), 1, RoundingMode.HALF_UP);
    }

    private List<Activity> expectedEquipmentActivity() {
        List<ActivityCount> counts = jdbc.query(
            """
                SELECT e.id, count(*) AS operation_count
                FROM rental_items ri
                JOIN rentals r ON r.id = ri.rental_id
                JOIN equipment e ON e.id = ri.equipment_id
                WHERE r.status <> 'CANCELLED'
                GROUP BY e.id, e.name
                ORDER BY operation_count DESC, e.name ASC
                LIMIT 5
                """,
            (resultSet, rowNum) -> new ActivityCount(
                UUID.fromString(resultSet.getString("id")),
                resultSet.getLong("operation_count")
            )
        );
        long max = counts.stream().mapToLong(ActivityCount::count).max().orElse(0);
        return counts.stream()
            .map(item -> new Activity(
                item.equipmentId(),
                item.count(),
                max == 0 ? 0 : (int) Math.round(item.count() * 100.0 / max)
            ))
            .toList();
    }

    private long count(String sql) {
        Long result = jdbc.queryForObject(sql, Long.class);
        return result == null ? 0 : result;
    }

    private BigDecimal money(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP);
    }

    private record ActivityCount(UUID equipmentId, long count) {}

    private record Activity(UUID equipmentId, long operationCount, int relativePercent) {}
}
