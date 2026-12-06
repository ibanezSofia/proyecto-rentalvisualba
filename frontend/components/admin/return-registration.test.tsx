import { render, screen, waitFor } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { beforeEach, describe, expect, it, vi } from "vitest"
import { ReturnRegistration } from "@/components/admin/return-registration"

const mocks = vi.hoisted(() => ({
  assigned: vi.fn(),
  calendar: vi.fn(),
  checkIn: vi.fn(),
  locations: vi.fn(),
}))

vi.mock("@/lib/returns-api", () => ({
  returnsApi: {
    assigned: mocks.assigned,
    calendar: mocks.calendar,
    checkIn: mocks.checkIn,
    locations: mocks.locations,
  },
}))

const assignedReturn = {
  returnId: "return-1",
  equipmentId: "equipment-1",
  equipmentCode: "CAM-001",
  equipmentName: "Cámara Sony FX3",
  rentalEndDate: "2026-11-10",
  suggestedZoneId: "zone-1",
  suggestedZoneName: "Estante A",
}

const checkedResult = {
  returnId: "return-1",
  equipmentId: "equipment-1",
  equipmentCode: "CAM-001",
  equipmentName: "Cámara Sony FX3",
  received: true,
  locationStatus: "EN_TALLER",
  locationStatusLabel: "En taller",
  technicalStatus: "EN_REVISION_TECNICA",
  technicalStatusLabel: "En revisión técnica",
  observations: "Falta tapa.",
  completedAt: "2026-11-02T12:00:00Z",
  rentalLateFeeAmount: 1250,
  lateFeeFinalized: true,
}

const calendarEvent = {
  eventId: "event-1",
  eventType: "RETURN_DUE" as const,
  date: "2026-11-10",
  rentalId: "rental-1",
  received: null,
  locationStatus: null,
  technicalStatus: null,
  locationZoneName: null,
  observations: null,
}

describe("ReturnRegistration", () => {
  beforeEach(() => {
    mocks.assigned.mockReset().mockResolvedValue([assignedReturn])
    mocks.calendar.mockReset().mockResolvedValue([calendarEvent])
    mocks.checkIn.mockReset().mockResolvedValue(checkedResult)
    mocks.locations.mockReset().mockResolvedValue([{ id: "zone-1", name: "Estante A", active: true }])
  })

  it("muestra los equipos asignados y el checklist requerido", async () => {
    const user = userEvent.setup()
    render(<ReturnRegistration />)

    const equipment = await screen.findByRole("button", {
      name: /CAM-001.*Cámara Sony FX3/i,
    })
    await user.click(equipment)

    expect(
      screen.getByLabelText("El equipo funciona correctamente"),
    ).toBeInTheDocument()
    expect(
      screen.getByLabelText("Los accesorios están completos"),
    ).toBeInTheDocument()
    expect(
      screen.getByLabelText("Presenta daños físicos nuevos"),
    ).toBeInTheDocument()
    expect(screen.getByRole("button", { name: "Sí, recibido" })).toHaveAttribute("aria-pressed", "true")
    expect(screen.getByRole("combobox", { name: /zona de guardado/i })).toHaveValue("zone-1")
    expect(await screen.findByText("Devolución prevista")).toBeInTheDocument()
  })

  it("exige observaciones cuando alguna respuesta es negativa", async () => {
    const user = userEvent.setup()
    render(<ReturnRegistration />)

    await user.click(
      await screen.findByRole("button", {
        name: /CAM-001.*Cámara Sony FX3/i,
      }),
    )
    await user.click(screen.getByLabelText("Presenta daños físicos nuevos"))
    await user.click(screen.getByRole("button", { name: /confirmar recepción/i }))

    expect(
      await screen.findByText(
        "Indica el motivo de derivación al taller.",
      ),
    ).toBeInTheDocument()
    expect(mocks.checkIn).not.toHaveBeenCalled()
  })

  it("registra la devolución y muestra el estado resultante", async () => {
    const user = userEvent.setup()
    render(<ReturnRegistration />)

    await user.click(
      await screen.findByRole("button", {
        name: /CAM-001.*Cámara Sony FX3/i,
      }),
    )
    await user.click(screen.getByLabelText("Presenta daños físicos nuevos"))
    await user.type(
      screen.getByLabelText(/observaciones/i),
      "Falta tapa.",
    )
    await user.click(screen.getByRole("button", { name: /confirmar recepción/i }))

    await waitFor(() =>
      expect(mocks.checkIn).toHaveBeenCalledWith("return-1", {
        received: true,
        functioning: true,
        accessoriesComplete: true,
        newPhysicalDamage: true,
        destinationStatus: "IN_WORKSHOP",
        technicalStatus: "UNDER_TECHNICAL_REVIEW",
        observations: "Falta tapa.",
      }),
    )
    expect(
      await screen.findByText(/En taller \/ En revisión técnica/i),
    ).toBeInTheDocument()
    expect(screen.getByText(/Recargo final del alquiler:/i)).toBeInTheDocument()
    expect(screen.getByText(/\$[\s\u00a0]*1\.250/)).toBeInTheDocument()
  })

  it("registra cuando el equipo no fue recibido sin checklist ni destino", async () => {
    const user = userEvent.setup()
    mocks.checkIn.mockResolvedValue({ ...checkedResult, received: false })
    render(<ReturnRegistration />)

    await user.click(await screen.findByRole("button", { name: /CAM-001.*Cámara Sony FX3/i }))
    await user.click(screen.getByRole("button", { name: "No recibido" }))
    await user.type(screen.getByLabelText(/observaciones/i), "El cliente no lo trajo.")
    await user.click(screen.getByRole("button", { name: "Registrar no recibido" }))

    await waitFor(() => expect(mocks.checkIn).toHaveBeenCalledWith("return-1", {
      received: false,
      observations: "El cliente no lo trajo.",
    }))
    expect(await screen.findByText(/El alquiler permanece pendiente/i)).toBeInTheDocument()
    expect(mocks.assigned).toHaveBeenCalledTimes(2)
  })

  it("muestra el estado vacío cuando no hay devoluciones pendientes", async () => {
    mocks.assigned.mockResolvedValue([])
    render(<ReturnRegistration />)

    expect(
      await screen.findByText("No hay mercadería alquilada pendiente de recepción."),
    ).toBeInTheDocument()
  })
})
