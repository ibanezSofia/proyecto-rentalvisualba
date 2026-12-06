import { render, screen, waitFor } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { beforeEach, describe, expect, it, vi } from "vitest"
import { CustomerAccount } from "@/components/cliente/customer-account"

const mocks = vi.hoisted(() => ({
  replace: vi.fn(),
  customerMe: vi.fn(),
  customerLogin: vi.fn(),
  customerRegister: vi.fn(),
  customerLogout: vi.fn(),
  getSession: vi.fn(),
  loginUser: vi.fn(),
}))

vi.mock("next/navigation", () => ({
  useRouter: () => ({ replace: mocks.replace }),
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
    login: mocks.customerLogin,
    register: mocks.customerRegister,
    logout: mocks.customerLogout,
  },
}))

vi.mock("@/lib/auth", async (importOriginal) => {
  const actual = await importOriginal<typeof import("@/lib/auth")>()
  return {
    ...actual,
    getSession: mocks.getSession,
    loginUser: mocks.loginUser,
  }
})

const customer = {
  id: "customer-1",
  clientId: "client-1",
  displayName: "Ada Lovelace",
  email: "ada@example.com",
  expiresAt: "2026-11-05T00:00:00Z",
}

const employee = {
  id: "employee-1",
  displayName: "Ada Lovelace",
  email: "ada@example.com",
  role: "RECEPCIONISTA" as const,
}

async function submitLogin() {
  const user = userEvent.setup()
  await user.type(
    await screen.findByLabelText("Correo electrónico"),
    "ada@example.com",
  )
  await user.type(await screen.findByLabelText("Contraseña"), "test-password")
  await user.click(screen.getByRole("button", { name: "Ingresar" }))
}

describe("CustomerAccount login redirects", () => {
  beforeEach(() => {
    mocks.replace.mockReset()
    mocks.customerMe.mockRejectedValue(new Error("Sin sesión"))
    mocks.customerLogin.mockReset()
    mocks.customerRegister.mockReset()
    mocks.customerLogout.mockReset()
    mocks.getSession.mockReset().mockResolvedValue(null)
    mocks.loginUser.mockReset()
    window.history.replaceState({}, "", "/cuenta")
  })

  it("redirige al cliente al producto solicitado después del login", async () => {
    window.history.replaceState(
      {},
      "",
      "/cuenta?returnTo=%2Fequipo%2Fcamara-1%3FstartDate%3D2026-11-10",
    )
    mocks.customerLogin.mockResolvedValue(customer)
    render(<CustomerAccount />)

    await submitLogin()

    await waitFor(() =>
      expect(mocks.replace).toHaveBeenCalledWith(
        "/equipo/camara-1?startDate=2026-11-10",
      ),
    )
  })

  it("redirige al catálogo si el cliente no tiene un producto previo", async () => {
    mocks.customerLogin.mockResolvedValue(customer)
    render(<CustomerAccount />)

    await submitLogin()

    await waitFor(() => expect(mocks.replace).toHaveBeenCalledWith("/"))
  })

  it("redirige al personal operativo al mostrador", async () => {
    mocks.customerLogin.mockRejectedValue(new Error("No es cuenta de cliente"))
    mocks.loginUser.mockResolvedValue({
      ok: true,
      session: { employee, expiresAt: "2026-11-05T00:00:00Z" },
    })
    render(<CustomerAccount />)

    await submitLogin()

    await waitFor(() => expect(mocks.replace).toHaveBeenCalledWith("/admin"))
  })
})
