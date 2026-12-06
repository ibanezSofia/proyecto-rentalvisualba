import { render, screen, waitFor } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { beforeEach, describe, expect, it, vi } from "vitest"
import { RentalCreationForm } from "@/components/admin/rental-creation-form"

const mocks = vi.hoisted(() => ({
  clients: vi.fn(),
  checkAvailability: vi.fn(),
  listAll: vi.fn(),
  create: vi.fn(),
}))

vi.mock("@/lib/clients-api", () => ({
  clientsApi: { list: mocks.clients },
}))

vi.mock("@/lib/inventory-api", () => ({
  inventoryApi: {
    checkAvailability: mocks.checkAvailability,
    listAll: mocks.listAll,
  },
}))

vi.mock("@/lib/rentals-api", () => ({
  rentalsApi: { create: mocks.create },
}))

const client = {
  id: "client-1",
  displayName: "Productora de prueba",
  email: "produccion@example.com",
  phone: "1111111111",
  documentNumber: "DNI-1",
  risk: "VERDE",
  notes: null,
  createdAt: "2026-11-04T12:00:00Z",
  updatedAt: "2026-11-04T12:00:00Z",
}

const equipment = {
  itemType: "EQUIPMENT" as const,
  id: "equipment-1",
  code: "CAM-001",
  name: "Cámara de prueba",
  category: "Cámaras",
  dailyPrice: 10000,
  locationZoneId: "zone-1",
  locationZoneName: "Depósito",
  locationStatus: "IN_DEPOT" as const,
  locationStatusLabel: "En depósito",
  technicalStatus: "OPTIMAL" as const,
  technicalStatusLabel: "Óptimo",
  available: true,
  editable: true,
}

const createdRental = {
  id: "rental-1",
  clientName: client.displayName,
  startDate: "2026-11-04",
  endDate: "2026-11-05",
  totalAmount: 20000,
  lateFeeAmount: 0,
  status: "ACTIVE" as const,
  overdue: false,
  overdueDays: 0,
  equipment: [{ id: equipment.id, code: equipment.code, name: equipment.name }],
}

describe("RentalCreationForm", () => {
  beforeEach(() => {
    mocks.clients.mockReset().mockResolvedValue([client])
    mocks.listAll.mockReset().mockResolvedValue([equipment])
    mocks.checkAvailability.mockReset().mockImplementation(
      async (_startDate: string, _endDate: string, equipmentIds: string[]) => ({
        items: equipmentIds.map((itemId) => ({
          itemId,
          itemType: "EQUIPMENT",
          code: equipment.code,
          name: equipment.name,
          available: true,
          issues: [],
        })),
      }),
    )
    mocks.create.mockReset().mockResolvedValue(createdRental)
  })

  it("creates a rental with the chosen client, dates, and equipment", async () => {
    const user = userEvent.setup()
    render(<RentalCreationForm />)

    await user.selectOptions(await screen.findByLabelText("Cliente"), "client-1")
    const checkbox = await screen.findByRole("checkbox", { name: /Cámara de prueba/i })
    await waitFor(() => expect(checkbox).toBeEnabled())
    await user.click(checkbox)
    await user.click(screen.getByRole("button", { name: "Crear alquiler" }))

    await waitFor(() => expect(mocks.create).toHaveBeenCalledWith(
      expect.objectContaining({
        clientId: "client-1",
        equipmentIds: ["equipment-1"],
      }),
    ))
    expect(await screen.findByText(/Alquiler creado correctamente/i)).toBeInTheDocument()
  })

  it("distinguishes clients that share a display name by email", async () => {
    mocks.clients.mockResolvedValue([
      client,
      { ...client, id: "client-2", email: "otra-produccion@example.com" },
    ])
    render(<RentalCreationForm />)

    expect(await screen.findByRole("option", {
      name: "Productora de prueba · produccion@example.com",
    })).toBeInTheDocument()
    expect(screen.getByRole("option", {
      name: "Productora de prueba · otra-produccion@example.com",
    })).toBeInTheDocument()
  })
})
