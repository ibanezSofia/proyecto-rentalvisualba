import { fireEvent, render, screen, waitFor } from "@testing-library/react"
import { beforeEach, describe, expect, it, vi } from "vitest"
import { CustomerManagement } from "@/components/admin/customer-management"
import { clientsApi } from "@/lib/clients-api"

const mocks = vi.hoisted(() => ({ role: "ADMINISTRADOR" }))

vi.mock("@/components/admin/auth-guard", () => ({
  useAuthSession: () => ({ role: mocks.role }),
}))

vi.mock("@/lib/clients-api", () => ({
  clientsApi: {
    management: vi.fn(),
    create: vi.fn(),
    update: vi.fn(),
    updateStatus: vi.fn(),
  },
}))

const customer = {
  id: "client-1",
  displayName: "Cliente Demo",
  email: "cliente@example.com",
  phone: "1155550000",
  documentNumber: "30111222",
  active: true,
  createdAt: "2026-01-01T00:00:00Z",
  updatedAt: "2026-01-01T00:00:00Z",
}

describe("CustomerManagement", () => {
  beforeEach(() => {
    vi.clearAllMocks()
    vi.mocked(clientsApi.management).mockResolvedValue({
      items: [customer],
      page: 0,
      size: 10,
      totalElements: 1,
      totalPages: 1,
    })
    vi.mocked(clientsApi.updateStatus).mockResolvedValue({ ...customer, active: false })
    mocks.role = "ADMINISTRADOR"
    vi.stubGlobal("confirm", vi.fn(() => true))
  })

  it("muestra los campos del formulario y permite a administradores gestionar el estado", async () => {
    render(<CustomerManagement />)

    expect(screen.getByRole("textbox", { name: "Nombre de visualización" })).toBeInTheDocument()
    expect(screen.getByRole("textbox", { name: "Correo electrónico" })).toBeInTheDocument()
    expect(screen.getByRole("textbox", { name: "Teléfono" })).toBeInTheDocument()
    expect(screen.getByRole("textbox", { name: "Número de documento" })).toBeInTheDocument()
    expect(await screen.findByText("Cliente Demo")).toBeInTheDocument()
    expect(screen.getByRole("combobox", { name: "Estado de clientes" })).toBeInTheDocument()
    expect(screen.getByRole("button", { name: "Inactivar" })).toBeInTheDocument()
  })

  it("muestra paginado desde diez clientes y ofrece tamaños alternativos", async () => {
    vi.mocked(clientsApi.management).mockResolvedValue({
      items: [customer],
      page: 0,
      size: 10,
      totalElements: 13,
      totalPages: 2,
    })
    render(<CustomerManagement />)

    expect(await screen.findByText("Cliente Demo")).toBeInTheDocument()
    expect(screen.getByText("Página 1 de 2")).toBeInTheDocument()
    expect(screen.getByRole("option", { name: "10" })).toBeInTheDocument()
    expect(screen.getByRole("option", { name: "20" })).toBeInTheDocument()
    expect(screen.getByRole("option", { name: "50" })).toBeInTheDocument()
    fireEvent.change(screen.getByRole("combobox", { name: "Cantidad de resultados por página" }), {
      target: { value: "20" },
    })

    await waitFor(() => expect(clientsApi.management).toHaveBeenLastCalledWith({
      page: 0,
      size: 20,
      search: "",
      status: "ACTIVE",
    }))
    expect(screen.getByLabelText("Cantidad de resultados por página")).toBeInTheDocument()
  })

  it("oculta paginado con menos de diez clientes", async () => {
    render(<CustomerManagement />)

    expect(await screen.findByText("Cliente Demo")).toBeInTheDocument()
    expect(screen.queryByLabelText("Cantidad de resultados por página")).not.toBeInTheDocument()
  })

  it("crea clientes con los cuatro campos solicitados", async () => {
    render(<CustomerManagement />)

    fireEvent.change(screen.getByRole("textbox", { name: "Nombre de visualización" }), {
      target: { value: "Cliente Nuevo" },
    })
    fireEvent.change(screen.getByRole("textbox", { name: "Correo electrónico" }), {
      target: { value: "nuevo@example.com" },
    })
    fireEvent.change(screen.getByRole("textbox", { name: "Teléfono" }), {
      target: { value: "1199999999" },
    })
    fireEvent.change(screen.getByRole("textbox", { name: "Número de documento" }), {
      target: { value: "12345678" },
    })
    fireEvent.click(screen.getByRole("button", { name: "Crear cliente" }))

    await waitFor(() => expect(clientsApi.create).toHaveBeenCalledWith({
      displayName: "Cliente Nuevo",
      email: "nuevo@example.com",
      phone: "1199999999",
      documentNumber: "12345678",
    }))
    expect(await screen.findByRole("status")).toHaveTextContent("Cliente creado correctamente.")
  })

  it("actualiza los campos de un cliente seleccionado", async () => {
    render(<CustomerManagement />)
    fireEvent.click(await screen.findByRole("button", { name: "Editar" }))
    fireEvent.change(screen.getByRole("textbox", { name: "Nombre de visualización" }), {
      target: { value: "Cliente Actualizado" },
    })
    fireEvent.click(screen.getByRole("button", { name: "Guardar cambios" }))

    await waitFor(() => expect(clientsApi.update).toHaveBeenCalledWith("client-1", {
      displayName: "Cliente Actualizado",
      email: customer.email,
      phone: customer.phone,
      documentNumber: customer.documentNumber,
    }))
    expect(await screen.findByRole("status")).toHaveTextContent("Cliente actualizado correctamente.")
  })

  it("solicita confirmación antes de inactivar", async () => {
    render(<CustomerManagement />)

    fireEvent.click(await screen.findByRole("button", { name: "Inactivar" }))

    expect(window.confirm).toHaveBeenCalledWith("¿Querés inactivar a Cliente Demo?")
    await waitFor(() => expect(clientsApi.updateStatus).toHaveBeenCalledWith("client-1", false))
  })

  it("no inactiva al cancelar la confirmación", async () => {
    vi.stubGlobal("confirm", vi.fn(() => false))
    render(<CustomerManagement />)

    fireEvent.click(await screen.findByRole("button", { name: "Inactivar" }))

    expect(clientsApi.updateStatus).not.toHaveBeenCalled()
  })

  it("no ofrece controles de ciclo de vida al recepcionista", async () => {
    mocks.role = "RECEPCIONISTA"
    render(<CustomerManagement />)

    expect(await screen.findByText("Cliente Demo")).toBeInTheDocument()
    expect(screen.queryByRole("combobox", { name: "Estado de clientes" })).not.toBeInTheDocument()
    expect(screen.queryByRole("button", { name: "Inactivar" })).not.toBeInTheDocument()
    expect(clientsApi.management).toHaveBeenCalledWith({
      page: 0,
      size: 10,
      search: "",
      status: "ACTIVE",
    })
  })
})
