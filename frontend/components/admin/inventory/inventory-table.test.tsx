import { render, screen } from "@testing-library/react"
import { describe, expect, it, vi } from "vitest"
import type { InventoryItem } from "@/lib/inventory-types"
import { InventoryTable } from "@/components/admin/inventory/inventory-table"

const item: InventoryItem = {
  itemType: "EQUIPMENT",
  id: "equipment-1",
  code: "EQ-001",
  name: "Cámara de prueba",
  category: "Cámaras",
  dailyPrice: 12000,
  locationZoneId: "zone-1",
  locationZoneName: "Estante A1",
  locationStatus: "IN_DEPOT",
  locationStatusLabel: "En depósito",
  technicalStatus: "OPTIMAL",
  technicalStatusLabel: "Óptimo",
  available: true,
  editable: true,
}

describe("InventoryTable", () => {
  it("mantiene la vista de inventario de recepción en modo solo lectura", () => {
    render(
      <InventoryTable
        items={[item]}
        zones={[{ id: "zone-1", name: "Estante A1", active: true }]}
        onPatch={vi.fn()}
      />,
    )

    expect(
      screen.queryByRole("combobox", { name: "Zona de Cámara de prueba" }),
    ).not.toBeInTheDocument()
    expect(
      screen.queryByRole("combobox", {
        name: "Cambiar ubicación de Cámara de prueba",
      }),
    ).not.toBeInTheDocument()
    expect(
      screen.queryByRole("combobox", {
        name: "Cambiar estado técnico de Cámara de prueba",
      }),
    ).not.toBeInTheDocument()
    const priceInputs = screen.getAllByRole("textbox", {
      name: "Cambiar precio de Cámara de prueba",
    })
    expect(priceInputs).toHaveLength(2)
    priceInputs.forEach((input) => expect(input).toBeDisabled())
    expect(screen.getAllByText("Estante A1").length).toBeGreaterThan(0)
    expect(screen.getAllByText("En Depósito").length).toBeGreaterThan(0)
    expect(screen.getAllByText("Óptimo").length).toBeGreaterThan(0)
  })
})
