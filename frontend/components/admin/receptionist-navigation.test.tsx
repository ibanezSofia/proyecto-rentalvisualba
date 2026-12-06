import { render, screen } from "@testing-library/react"
import { describe, expect, it, vi } from "vitest"
import { AdminSidebar } from "@/components/admin/admin-sidebar"
import { AdminTopbar } from "@/components/admin/admin-topbar"

vi.mock("next/navigation", () => ({
  usePathname: () => "/admin/inventario",
}))

vi.mock("next/link", () => ({
  default: ({ href, children, ...props }: React.ComponentProps<"a">) => (
    <a href={href} {...props}>
      {children}
    </a>
  ),
}))

vi.mock("@/components/admin/auth-guard", () => ({
  useAuthSession: () => ({
    id: "employee-2",
    displayName: "Grace Hopper",
    email: "grace@rentalvisualba.com",
    role: "RECEPCIONISTA",
  }),
}))

vi.mock("@/components/admin/admin-account-control", () => ({
  AdminAccountControl: () => <div>Cuenta</div>,
}))

describe("navegación del recepcionista", () => {
  it("muestra las rutas operativas permitidas en el sidebar", () => {
    render(<AdminSidebar />)

    expect(screen.getByRole("link", { name: "Panel" })).toBeInTheDocument()
    expect(screen.getByRole("link", { name: "Inventario" })).toBeInTheDocument()
    expect(screen.getByRole("link", { name: "Pre-reservas" })).toBeInTheDocument()
    expect(screen.getByRole("link", { name: "Clientes" })).toHaveAttribute("href", "/admin/clientes")
    expect(
      screen.getByRole("link", { name: "Alquileres y mora" }),
    ).toBeInTheDocument()
    expect(screen.queryByRole("link", { name: "Crear cliente" })).not.toBeInTheDocument()
    expect(screen.queryByRole("link", { name: "Crear alquiler" })).not.toBeInTheDocument()
  })

  it("no ofrece rutas prohibidas en el sidebar", () => {
    render(<AdminSidebar />)

    expect(screen.queryByRole("link", { name: "Resumen" })).not.toBeInTheDocument()
    expect(screen.queryByRole("link", { name: "Empleados" })).not.toBeInTheDocument()
    expect(screen.getByRole("link", { name: "Clientes" })).toBeInTheDocument()
    expect(
      screen.queryByRole("link", { name: "Devoluciones" }),
    ).not.toBeInTheDocument()
  })

  it("aplica la misma restricción en la navegación móvil", () => {
    render(<AdminTopbar />)

    expect(screen.getByRole("link", { name: "Panel" })).toBeInTheDocument()
    expect(screen.getByRole("link", { name: "Inventario" })).toBeInTheDocument()
    expect(screen.getByRole("link", { name: "Mora" })).toBeInTheDocument()
    expect(screen.getByRole("link", { name: "Clientes" })).toHaveAttribute(
      "href",
      "/admin/clientes",
    )
    expect(screen.queryByRole("link", { name: "Crear cliente" })).not.toBeInTheDocument()
    expect(screen.queryByRole("link", { name: "Crear alquiler" })).not.toBeInTheDocument()
    expect(screen.queryByRole("link", { name: "Resumen" })).not.toBeInTheDocument()
    expect(screen.queryByRole("link", { name: "Empleados" })).not.toBeInTheDocument()
    expect(
      screen.queryByRole("link", { name: "Devoluciones" }),
    ).not.toBeInTheDocument()
  })
})
