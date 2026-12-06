package com.rentalvisualba.returnoperation.dto;

import com.rentalvisualba.equipment.entity.Equipment;
import com.rentalvisualba.inventory.entity.LocationStatus;
import com.rentalvisualba.rental.entity.RentalItem;
import com.rentalvisualba.returnoperation.entity.ReturnOperation;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;

public final class ReturnResponses {
    private ReturnResponses() {
    }

    public record Assigned(
            UUID returnId,
            UUID equipmentId,
            String equipmentCode,
            String equipmentName,
            LocalDate rentalEndDate,
            UUID suggestedZoneId,
            String suggestedZoneName) {
        public static Assigned from(RentalItem item) {
            Equipment equipment = item.getEquipment();
            return new Assigned(
                    item.getId(),
                    equipment.getId(),
                    equipment.getEquipmentCode(),
                    equipment.getName(),
                    item.getRental().getEndDate(),
                    equipment.getLocationZone().getId(),
                    equipment.getLocationZone().getName());
        }
    }

    public record CalendarEvent(
            UUID eventId,
            String eventType,
            LocalDate date,
            String rentalId,
            Boolean received,
            String locationStatus,
            String technicalStatus,
            String locationZoneName,
            String observations) {
        public static CalendarEvent due(RentalItem item) {
            return new CalendarEvent(
                    item.getId(), "RETURN_DUE", item.getRental().getEndDate(),
                    item.getRental().getId().toString(), null, null, null, null, null);
        }

        public static CalendarEvent from(ReturnOperation operation) {
            return new CalendarEvent(
                    operation.getId(),
                    operation.isReceived() ? "RETURN_RECEIVED" : "RETURN_NOT_RECEIVED",
                    operation.getRecordedAt().atZone(ZoneId.of("America/Argentina/Buenos_Aires")).toLocalDate(),
                    operation.getRentalItem().getRental().getId().toString(),
                    operation.isReceived(),
                    operation.getDestinationStatus() == null ? null : operation.getDestinationStatus().name(),
                    operation.getTechnicalStatus() == null ? null : operation.getTechnicalStatus().name(),
                    operation.getDestinationZone() == null ? null : operation.getDestinationZone().getName(),
                    operation.getObservations());
        }
    }

    public record CheckInResult(
            UUID returnId,
            UUID equipmentId,
            String equipmentCode,
            String equipmentName,
            boolean received,
            String locationStatus,
            String locationStatusLabel,
            String technicalStatus,
            String technicalStatusLabel,
            String observations,
            Instant completedAt,
            BigDecimal rentalLateFeeAmount,
            boolean lateFeeFinalized) {
        public static CheckInResult from(
                ReturnOperation operation,
                BigDecimal rentalLateFeeAmount,
                boolean lateFeeFinalized) {
            Equipment equipment = operation.getEquipment();
            return new CheckInResult(
                    operation.getRentalItem().getId(),
                    equipment.getId(),
                    equipment.getEquipmentCode(),
                    equipment.getName(),
                    operation.isReceived(),
                    equipment.getLocationStatus().name(),
                    equipment.getLocationStatus().getLabel(),
                    equipment.getTechnicalStatus().name(),
                    equipment.getTechnicalStatus().getLabel(),
                    operation.getObservations(),
                    operation.getRecordedAt(),
                    rentalLateFeeAmount,
                    lateFeeFinalized);
        }
    }
}
