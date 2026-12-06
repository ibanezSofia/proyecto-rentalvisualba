import { render, screen } from "@testing-library/react"
import { describe, expect, it, vi } from "vitest"
import { AdminSidebar } from "@/components/admin/admin-sidebar"
import { AdminTopbar } from "@/components/admin/admin-topbar"

const mocks = vi.hoisted(() => ({
  role: "ADMINISTRADOR",
  pathname: "/admin",
}))

vi.mock("next/navigation", () => ({
  usePathname: () => mocks.pathname,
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
    id: "employee-1",
    displayName: "Ada Lovelace",
    email: "ada@rentalvisualba.com",
    role: mocks.role,
  }),
}))

vi.mock("@/components/admin/admin-account-control", () => ({
  AdminAccountControl: () => <div>Cuenta</div>,
}))

describe("AdminSidebar", () => {
  it("muestra todas las áreas administrativas al administrador", () => {
    mocks.role = "ADMINISTRADOR"
    render(<AdminSidebar />)

    expect(screen.getByRole("link", { name: "Panel" })).toBeInTheDocument()
    expect(screen.getByRole("link", { name: "Resumen" })).toBeInTheDocument()
    expect(screen.getByRole("link", { name: "Inventario" })).toBeInTheDocument()
    expect(screen.getByRole("link", { name: "Pre-reservas" })).toBeInTheDocument()
    expect(
      screen.getByRole("link", { name: "Alquileres y mora" }),
    ).toBeInTheDocument()
    expect(screen.getByRole("link", { name: "Clientes" })).toHaveAttribute(
      "href",
      "/admin/clientes",
    )
    expect(screen.queryByRole("link", { name: "Crear cliente" })).not.toBeInTheDocument()
    expect(screen.queryByRole("link", { name: "Crear alquiler" })).not.toBeInTheDocument()
    expect(screen.getByRole("link", { name: "Empleados" })).toBeInTheDocument()
    expect(
      screen.queryByRole("link", { name: "Devoluciones" }),
    ).not.toBeInTheDocument()
  })

  it("oculta empleados, finanzas y devoluciones al recepcionista", () => {
    mocks.role = "RECEPCIONISTA"
    render(<AdminSidebar />)

    expect(screen.getByRole("link", { name: "Panel" })).toBeInTheDocument()
    expect(screen.getByRole("link", { name: "Inventario" })).toBeInTheDocument()
    expect(
      screen.getByRole("link", { name: "Alquileres y mora" }),
    ).toBeInTheDocument()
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

  it("limita al técnico a panel y devoluciones", () => {
    mocks.role = "TECNICO"
    render(<AdminSidebar />)

    expect(screen.getByRole("link", { name: "Panel" })).toBeInTheDocument()
    expect(
      screen.getByRole("link", { name: "Recepción de mercadería" }),
    ).toBeInTheDocument()
    expect(screen.queryByRole("link", { name: "Clientes" })).not.toBeInTheDocument()
    expect(screen.queryByRole("link", { name: "Inventario" })).not.toBeInTheDocument()
    expect(
      screen.queryByRole("link", { name: "Alquileres y mora" }),
    ).not.toBeInTheDocument()
  })

  it("muestra Clientes en la navegación móvil del administrador", () => {
    mocks.role = "ADMINISTRADOR"
    render(<AdminTopbar />)

    expect(screen.getByRole("link", { name: "Clientes" })).toHaveAttribute("href", "/admin/clientes")
    expect(screen.queryByRole("link", { name: "Crear cliente" })).not.toBeInTheDocument()
    expect(screen.queryByRole("link", { name: "Crear alquiler" })).not.toBeInTheDocument()
  })
})
