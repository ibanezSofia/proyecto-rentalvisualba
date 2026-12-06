package com.rentalvisualba.dashboard.service;

import com.rentalvisualba.dashboard.dto.DashboardKpisResponse;
import com.rentalvisualba.dashboard.dto.DashboardSummaryResponse;
import com.rentalvisualba.dashboard.dto.EquipmentActivityResponse;
import com.rentalvisualba.dashboard.dto.MonthlyRevenueResponse;
import com.rentalvisualba.equipment.repository.EquipmentRepository;
import com.rentalvisualba.rental.entity.RentalStatus;
import com.rentalvisualba.rental.repository.EquipmentActivityProjection;
import com.rentalvisualba.rental.repository.MonthlyRevenueProjection;
import com.rentalvisualba.rental.repository.RentalItemRepository;
import com.rentalvisualba.rental.repository.RentalRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class DashboardSummaryService {
    private static final BigDecimal ZERO_MONEY = BigDecimal.ZERO.setScale(2);
    private static final BigDecimal ZERO_PERCENT = BigDecimal.ZERO.setScale(1);
    private static final BigDecimal ONE_HUNDRED = BigDecimal.valueOf(100);
    private static final DateTimeFormatter MONTH_LABEL =
        DateTimeFormatter.ofPattern("MMM", Locale.forLanguageTag("es-AR"));

    private final RentalRepository rentals;
    private final RentalItemRepository rentalItems;
    private final EquipmentRepository equipment;

    public DashboardSummaryService(
        RentalRepository rentals,
        RentalItemRepository rentalItems,
        EquipmentRepository equipment
    ) {
        this.rentals = rentals;
        this.rentalItems = rentalItems;
        this.equipment = equipment;
    }

    public DashboardSummaryResponse getSummary() {
        YearMonth currentMonth = YearMonth.now();
        YearMonth firstMonth = currentMonth.minusMonths(5);
        Map<String, BigDecimal> amountsByMonth = rentals.findMonthlyRevenue(
                firstMonth.atDay(1),
                currentMonth.plusMonths(1).atDay(1)
            ).stream()
            .collect(Collectors.toMap(
                MonthlyRevenueProjection::getMonth,
                MonthlyRevenueProjection::getAmount,
                BigDecimal::add
            ));

        List<MonthlyRevenueResponse> monthlyRevenue = buildMonthlyRevenue(firstMonth, amountsByMonth);
        BigDecimal currentRevenue = amountsByMonth.getOrDefault(currentMonth.toString(), ZERO_MONEY);
        BigDecimal previousRevenue = amountsByMonth.getOrDefault(currentMonth.minusMonths(1).toString(), ZERO_MONEY);
        long activeRentals = rentals.countByStatusIn(
            List.of(RentalStatus.ACTIVE, RentalStatus.EN_MORA)
        );
        long activeEquipment = rentalItems.countEquipmentInOngoingRentals();
        long totalEquipment = equipment.count();

        DashboardKpisResponse kpis = new DashboardKpisResponse(
            currentRevenue,
            monthlyChange(currentRevenue, previousRevenue),
            activeRentals,
            equipment.countAvailableForRental(),
            totalEquipment,
            percentage(activeEquipment, totalEquipment)
        );

        return new DashboardSummaryResponse(kpis, monthlyRevenue, buildEquipmentActivity());
    }

    private List<MonthlyRevenueResponse> buildMonthlyRevenue(
        YearMonth firstMonth,
        Map<String, BigDecimal> amountsByMonth
    ) {
        return java.util.stream.IntStream.range(0, 6)
            .mapToObj(firstMonth::plusMonths)
            .map(month -> new MonthlyRevenueResponse(
                month.toString(),
                capitalize(month.format(MONTH_LABEL)),
                amountsByMonth.getOrDefault(month.toString(), ZERO_MONEY)
            ))
            .toList();
    }

    private List<EquipmentActivityResponse> buildEquipmentActivity() {
        List<EquipmentActivityProjection> activity = rentalItems.findTopEquipmentActivity();
        long maxOperations = activity.stream()
            .mapToLong(EquipmentActivityProjection::getOperationCount)
            .max()
            .orElse(0);

        return activity.stream()
            .map(item -> new EquipmentActivityResponse(
                item.getEquipmentId(),
                item.getName(),
                item.getOperationCount(),
                maxOperations == 0 ? 0 : (int) Math.round(item.getOperationCount() * 100.0 / maxOperations)
            ))
            .toList();
    }

    private BigDecimal monthlyChange(BigDecimal current, BigDecimal previous) {
        if (previous.signum() == 0) {
            return ZERO_PERCENT;
        }
        return current.subtract(previous)
            .multiply(ONE_HUNDRED)
            .divide(previous, 1, RoundingMode.HALF_UP);
    }

    private BigDecimal percentage(long numerator, long denominator) {
        if (denominator == 0) {
            return ZERO_PERCENT;
        }
        return BigDecimal.valueOf(numerator)
            .multiply(ONE_HUNDRED)
            .divide(BigDecimal.valueOf(denominator), 1, RoundingMode.HALF_UP);
    }

    private String capitalize(String label) {
        return label.substring(0, 1).toUpperCase(Locale.forLanguageTag("es-AR")) + label.substring(1);
    }
}
