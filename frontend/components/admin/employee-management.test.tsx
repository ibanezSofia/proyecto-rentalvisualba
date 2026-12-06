import { fireEvent, render, screen, waitFor } from "@testing-library/react"
import { beforeEach, describe, expect, it, vi } from "vitest"
import { EmployeeManagement } from "@/components/admin/employee-management"
import { listEmployees } from "@/lib/auth"

vi.mock("@/lib/auth", () => ({
  createEmployee: vi.fn(),
  listEmployees: vi.fn(),
  updateEmployee: vi.fn(),
}))

const employees = Array.from({ length: 21 }, (_, index) => ({
  id: `employee-${index + 1}`,
  displayName: `Empleado ${index + 1}`,
  email: `empleado${index + 1}@example.com`,
  role: "RECEPCIONISTA" as const,
  active: true,
  createdAt: "2026-01-01T00:00:00Z",
  updatedAt: "2026-01-01T00:00:00Z",
}))

describe("EmployeeManagement pagination", () => {
  beforeEach(() => {
    vi.clearAllMocks()
    vi.mocked(listEmployees).mockResolvedValue(employees)
  })

  it("shows ten employees per page and uses the shared inventory pagination controls", async () => {
    render(<EmployeeManagement />)

    expect(await screen.findByText("Empleado 1")).toBeInTheDocument()
    expect(screen.getByText("Empleado 10")).toBeInTheDocument()
    expect(screen.queryByText("Empleado 11")).not.toBeInTheDocument()
    expect(screen.getByText("Página 1 de 3")).toBeInTheDocument()

    fireEvent.click(screen.getByRole("button", { name: "Página siguiente" }))

    expect(await screen.findByText("Empleado 11")).toBeInTheDocument()
    expect(screen.queryByText("Empleado 1")).not.toBeInTheDocument()
  })

  it("shows pagination with exactly ten employees", async () => {
    vi.mocked(listEmployees).mockResolvedValue(employees.slice(0, 10))
    render(<EmployeeManagement />)

    expect(await screen.findByText("Empleado 10")).toBeInTheDocument()
    expect(screen.getByText("Página 1 de 1")).toBeInTheDocument()
  })

  it("hides pagination with fewer than ten employees", async () => {
    vi.mocked(listEmployees).mockResolvedValue(employees.slice(0, 9))
    render(<EmployeeManagement />)

    expect(await screen.findByText("Empleado 9")).toBeInTheDocument()
    expect(screen.queryByLabelText("Cantidad de resultados por página")).not.toBeInTheDocument()
  })
})
