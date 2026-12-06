package com.rentalvisualba.kit.entity;

import com.rentalvisualba.equipment.entity.Equipment;
import jakarta.persistence.*;
import java.util.UUID;
import java.util.Objects;

@Entity
@Table(name = "kit_components")
public class KitComponent {
    @EmbeddedId private Id id;
    @ManyToOne(fetch = FetchType.LAZY) @MapsId("kitId")
    @JoinColumn(name = "kit_id", nullable = false) private Kit kit;
    @ManyToOne(fetch = FetchType.LAZY) @MapsId("equipmentId")
    @JoinColumn(name = "equipment_id", nullable = false) private Equipment equipment;
    protected KitComponent() {}
    public KitComponent(Kit kit, Equipment equipment) {
        this.kit = kit; this.equipment = equipment; this.id = new Id(kit.getId(), equipment.getId());
    }
    public Equipment getEquipment() { return equipment; }
    @Embeddable public static class Id implements java.io.Serializable {
        private UUID kitId; private UUID equipmentId;
        protected Id() {} public Id(UUID kitId, UUID equipmentId) { this.kitId = kitId; this.equipmentId = equipmentId; }
        public UUID getKitId() { return kitId; } public UUID getEquipmentId() { return equipmentId; }
        @Override public boolean equals(Object o) { if (!(o instanceof Id other)) return false; return Objects.equals(kitId, other.kitId) && Objects.equals(equipmentId, other.equipmentId); }
        @Override public int hashCode() { return Objects.hash(kitId, equipmentId); }
    }
}
