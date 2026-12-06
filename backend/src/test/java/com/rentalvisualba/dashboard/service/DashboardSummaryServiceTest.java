package com.rentalvisualba.dashboard.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

import com.rentalvisualba.equipment.repository.EquipmentRepository;
import com.rentalvisualba.rental.entity.RentalStatus;
import com.rentalvisualba.rental.repository.EquipmentActivityProjection;
import com.rentalvisualba.rental.repository.MonthlyRevenueProjection;
import com.rentalvisualba.rental.repository.RentalItemRepository;
import com.rentalvisualba.rental.repository.RentalRepository;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DashboardSummaryServiceTest {
    @Mock
    private RentalRepository rentals;

    @Mock
    private RentalItemRepository rentalItems;

    @Mock
    private EquipmentRepository equipment;

    private DashboardSummaryService service;

    @BeforeEach
    void setUp() {
        service = new DashboardSummaryService(rentals, rentalItems, equipment);
    }

    @Test
    void summarizesRevenueAvailabilityOccupancyAndEquipmentActivity() {
        YearMonth current = YearMonth.now();
        YearMonth previous = current.minusMonths(1);
        when(rentals.findMonthlyRevenue(
            current.minusMonths(5).atDay(1),
            current.plusMonths(1).atDay(1)
        )).thenReturn(List.of(
            new RevenueRow(previous.toString(), new BigDecimal("1000.00")),
            new RevenueRow(current.toString(), new BigDecimal("1500.00"))
        ));
        when(rentals.countByStatusIn(List.of(RentalStatus.ACTIVE, RentalStatus.EN_MORA))).thenReturn(2L);
        when(rentalItems.countEquipmentInOngoingRentals()).thenReturn(3L);
        when(equipment.countAvailableForRental()).thenReturn(4L);
        when(equipment.count()).thenReturn(10L);
        when(rentalItems.findTopEquipmentActivity()).thenReturn(List.of(
            new ActivityRow(UUID.fromString("00000000-0000-0000-0000-000000000001"), "Cámara", 4),
            new ActivityRow(UUID.fromString("00000000-0000-0000-0000-000000000002"), "Óptica", 2)
        ));

        var summary = service.getSummary();

        assertEquals(new BigDecimal("1500.00"), summary.kpis().monthlyRevenue());
        assertEquals(new BigDecimal("50.0"), summary.kpis().monthlyRevenueChangePercent());
        assertEquals(2L, summary.kpis().activeRentals());
        assertEquals(4L, summary.kpis().availableEquipment());
        assertEquals(10L, summary.kpis().totalEquipment());
        assertEquals(new BigDecimal("30.0"), summary.kpis().occupancyPercent());
        assertEquals(6, summary.monthlyRevenue().size());
        assertEquals(current.toString(), summary.monthlyRevenue().get(5).month());
        assertEquals(BigDecimal.ZERO.setScale(2), summary.monthlyRevenue().get(3).amount());
        assertEquals(100, summary.equipmentActivity().get(0).relativePercent());
        assertEquals(50, summary.equipmentActivity().get(1).relativePercent());
    }

    @Test
    void returnsZeroMetricsAndSixMonthsWhenThereIsNoData() {
        YearMonth current = YearMonth.now();
        when(rentals.findMonthlyRevenue(
            current.minusMonths(5).atDay(1),
            current.plusMonths(1).atDay(1)
        )).thenReturn(List.of());
        when(rentals.countByStatusIn(List.of(RentalStatus.ACTIVE, RentalStatus.EN_MORA))).thenReturn(0L);
        when(rentalItems.countEquipmentInOngoingRentals()).thenReturn(0L);
        when(equipment.countAvailableForRental()).thenReturn(0L);
        when(equipment.count()).thenReturn(0L);
        when(rentalItems.findTopEquipmentActivity()).thenReturn(List.of());

        var summary = service.getSummary();

        assertEquals(BigDecimal.ZERO.setScale(2), summary.kpis().monthlyRevenue());
        assertEquals(BigDecimal.ZERO.setScale(1), summary.kpis().monthlyRevenueChangePercent());
        assertEquals(BigDecimal.ZERO.setScale(1), summary.kpis().occupancyPercent());
        assertEquals(6, summary.monthlyRevenue().size());
        assertEquals(List.of(), summary.equipmentActivity());
    }

    private record RevenueRow(String month, BigDecimal amount) implements MonthlyRevenueProjection {
        @Override
        public String getMonth() { return month; }

        @Override
        public BigDecimal getAmount() { return amount; }
    }

    private record ActivityRow(UUID equipmentId, String name, long operationCount)
        implements EquipmentActivityProjection {
        @Override
        public UUID getEquipmentId() { return equipmentId; }

        @Override
        public String getName() { return name; }

        @Override
        public long getOperationCount() { return operationCount; }
    }
}
