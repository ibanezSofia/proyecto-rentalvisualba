import { fireEvent, render, screen, waitFor } from "@testing-library/react"
import { beforeEach, describe, expect, it, vi } from "vitest"
import { SiteHeader } from "@/components/cliente/site-header"

const mocks = vi.hoisted(() => ({
  customerMe: vi.fn(),
  customerLogout: vi.fn(),
  getSession: vi.fn(),
  employeeLogout: vi.fn(),
  replace: vi.fn(),
  refresh: vi.fn(),
  pathname: "/",
}))

vi.mock("next/navigation", () => ({
  usePathname: () => mocks.pathname,
  useRouter: () => ({ replace: mocks.replace, refresh: mocks.refresh }),
}))

vi.mock("next/link", () => ({
  default: ({ href, children, ...props }: React.ComponentProps<"a">) => (
    <a href={href} {...props}>
      {children}
    </a>
  ),
}))

vi.mock("@/lib/customer-auth-api", () => ({
  customerAuthApi: {
    me: mocks.customerMe,
    logout: mocks.customerLogout,
  },
}))

vi.mock("@/lib/auth", () => ({
  getSession: mocks.getSession,
  signOut: mocks.employeeLogout,
}))

describe("SiteHeader", () => {
  beforeEach(() => {
    mocks.customerMe.mockReset()
    mocks.customerLogout.mockReset()
    mocks.getSession.mockReset()
    mocks.employeeLogout.mockReset()
    mocks.replace.mockReset()
    mocks.refresh.mockReset()
    mocks.pathname = "/"
  })

  it("oculta cuenta y Mostrador para visitantes y elimina Mis alquileres", async () => {
    mocks.customerMe.mockRejectedValue(new Error("No hay sesión"))
    mocks.getSession.mockResolvedValue(null)
    render(<SiteHeader />)

    await waitFor(() => {
      expect(mocks.getSession).toHaveBeenCalled()
    })
    expect(
      screen.getByRole("link", { name: "Iniciar sesión o crear cuenta" }),
    ).toHaveClass("inline-flex", "size-10", "items-center", "justify-center")
    expect(screen.queryByRole("link", { name: "Mi cuenta" })).not.toBeInTheDocument()
    expect(screen.queryByRole("link", { name: "Mostrador" })).not.toBeInTheDocument()
    expect(screen.queryByText("Mis alquileres")).not.toBeInTheDocument()
  })

  it("muestra el icono de cuenta a clientes sin exponer Mostrador", async () => {
    mocks.customerMe.mockResolvedValue({
      id: "customer-1",
      clientId: "client-1",
      displayName: "Ada Lovelace",
      email: "ada@example.com",
      expiresAt: "",
    })
    mocks.getSession.mockResolvedValue(null)
    render(<SiteHeader />)

    const accountButton = await screen.findByRole("button", { name: "Mi cuenta" })
    expect(accountButton).toBeInTheDocument()
    expect(accountButton).toHaveClass(
      "inline-flex",
      "size-10",
      "items-center",
      "justify-center",
    )
    expect(accountButton).toHaveAttribute("aria-expanded", "false")
    expect(accountButton.querySelector("svg")).toHaveClass("scale-[1.05]")
    expect(screen.queryByRole("link", { name: "Mostrador" })).not.toBeInTheDocument()
  })

  it("actualiza el icono cuando el cliente inicia sesión y navega sin desmontar la barra", async () => {
    mocks.pathname = "/cuenta"
    mocks.customerMe
      .mockRejectedValueOnce(new Error("No hay sesión"))
      .mockResolvedValue({
        id: "customer-1",
        clientId: "client-1",
        displayName: "Ada Lovelace",
        email: "ada@example.com",
        expiresAt: "",
      })
    mocks.getSession.mockResolvedValue(null)
    const { rerender } = render(<SiteHeader />)

    await waitFor(() => {
      expect(mocks.customerMe).toHaveBeenCalledOnce()
    })
    expect(screen.getByRole("link", { name: "Iniciar sesión o crear cuenta" })).toBeInTheDocument()

    mocks.pathname = "/"
    rerender(<SiteHeader />)

    expect(await screen.findByRole("button", { name: "Mi cuenta" })).toBeInTheDocument()
    expect(mocks.customerMe).toHaveBeenCalledTimes(2)
  })

  it("abre el menú de cliente y cierra la sesión redirigiendo al catálogo", async () => {
    mocks.customerMe.mockResolvedValue({
      id: "customer-1",
      clientId: "client-1",
      displayName: "Ada Lovelace",
      email: "ada@example.com",
      expiresAt: "",
    })
    mocks.getSession.mockResolvedValue(null)
    mocks.customerLogout.mockResolvedValue(undefined)
    render(<SiteHeader />)

    const accountButton = await screen.findByRole("button", { name: "Mi cuenta" })
    fireEvent.click(accountButton)
    expect(await screen.findByRole("menuitem", { name: "Cerrar sesión" })).toBeInTheDocument()
    expect(screen.getByRole("button", { name: "Mi cuenta" })).toBeInTheDocument()

    fireEvent.click(screen.getByRole("menuitem", { name: "Cerrar sesión" }))

    await waitFor(() => {
      expect(mocks.customerLogout).toHaveBeenCalledOnce()
      expect(mocks.replace).toHaveBeenCalledWith("/")
      expect(mocks.refresh).toHaveBeenCalledOnce()
    })
  })

  it("alterna el menú en clics sucesivos sin desactivar el icono", async () => {
    mocks.customerMe.mockResolvedValue({
      id: "customer-1",
      clientId: "client-1",
      displayName: "Ada Lovelace",
      email: "ada@example.com",
      expiresAt: "",
    })
    mocks.getSession.mockResolvedValue(null)
    render(<SiteHeader />)

    const accountButton = await screen.findByRole("button", { name: "Mi cuenta" })
    fireEvent.click(accountButton)
    expect(await screen.findByRole("menuitem", { name: "Cerrar sesión" })).toBeInTheDocument()

    fireEvent.click(accountButton)
    expect(screen.queryByRole("menuitem", { name: "Cerrar sesión" })).not.toBeInTheDocument()
    expect(screen.getByRole("button", { name: "Mi cuenta" })).toHaveAttribute(
      "aria-expanded",
      "false",
    )

    fireEvent.click(accountButton)
    expect(await screen.findByRole("menuitem", { name: "Cerrar sesión" })).toBeInTheDocument()
  })

  it("informa si falla el cierre de sesión", async () => {
    mocks.customerMe.mockResolvedValue({
      id: "customer-1",
      clientId: "client-1",
      displayName: "Ada Lovelace",
      email: "ada@example.com",
      expiresAt: "",
    })
    mocks.getSession.mockResolvedValue(null)
    mocks.customerLogout.mockRejectedValue(new Error("No se pudo cerrar"))
    render(<SiteHeader />)

    fireEvent.click(await screen.findByRole("button", { name: "Mi cuenta" }))
    fireEvent.click(await screen.findByRole("menuitem", { name: "Cerrar sesión" }))

    expect(await screen.findByRole("alert")).toHaveTextContent(
      "No se pudo cerrar",
    )
    expect(mocks.replace).not.toHaveBeenCalled()
  })

  it("muestra Mostrador solo a administradores", async () => {
    mocks.customerMe.mockRejectedValue(new Error("No hay sesión"))
    mocks.getSession.mockResolvedValue({
      id: "employee-1",
      displayName: "Ada Lovelace",
      email: "ada@example.com",
      role: "ADMINISTRADOR",
    })
    render(<SiteHeader />)

    const accountButton = await screen.findByRole("button", { name: "Área de usuario" })
    expect(accountButton.querySelector("svg")).toHaveClass("scale-[1.05]")
    expect(await screen.findByRole("button", { name: "Mostrador" })).toBeInTheDocument()
    fireEvent.click(accountButton)
    expect(await screen.findByRole("menuitem", { name: "Ir al mostrador" })).toHaveAttribute(
      "href",
      "/admin",
    )
    expect(screen.getByRole("menuitem", { name: "Cerrar sesión" })).toBeInTheDocument()
  })

  it("oculta Mostrador a los empleados que no son administradores", async () => {
    mocks.customerMe.mockRejectedValue(new Error("No hay sesión"))
    mocks.getSession.mockResolvedValue({
      id: "employee-2",
      displayName: "Técnico",
      email: "tech@example.com",
      role: "TECNICO",
    })
    render(<SiteHeader />)

    const accountButton = await screen.findByRole("button", { name: "Área de usuario" })
    fireEvent.click(accountButton)
    expect(await screen.findByRole("menuitem", { name: "Ir al mostrador" })).toHaveAttribute(
      "href",
      "/admin/devoluciones",
    )
    expect(screen.queryByRole("link", { name: "Mostrador" })).not.toBeInTheDocument()
  })

  it("permite al personal alternar el menú y cerrar sesión", async () => {
    mocks.customerMe.mockRejectedValue(new Error("No hay sesión"))
    mocks.getSession.mockResolvedValue({
      id: "employee-2",
      displayName: "Recepcionista",
      email: "reception@example.com",
      role: "RECEPCIONISTA",
    })
    mocks.employeeLogout.mockResolvedValue(undefined)
    render(<SiteHeader />)

    const accountButton = await screen.findByRole("button", { name: "Área de usuario" })
    fireEvent.click(accountButton)
    expect(await screen.findByRole("menuitem", { name: "Cerrar sesión" })).toBeInTheDocument()
    fireEvent.click(accountButton)
    expect(screen.queryByRole("menuitem", { name: "Cerrar sesión" })).not.toBeInTheDocument()
    fireEvent.click(accountButton)
    fireEvent.click(await screen.findByRole("menuitem", { name: "Cerrar sesión" }))

    await waitFor(() => {
      expect(mocks.employeeLogout).toHaveBeenCalledOnce()
      expect(mocks.replace).toHaveBeenCalledWith("/")
      expect(mocks.refresh).toHaveBeenCalledOnce()
    })
  })
})
