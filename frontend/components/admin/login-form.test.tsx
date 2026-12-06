import { render, screen, waitFor } from "@testing-library/react"
import userEvent from "@testing-library/user-event"
import { beforeEach, describe, expect, it, vi } from "vitest"
import { LoginForm } from "@/components/admin/login-form"

const mocks = vi.hoisted(() => {
  const replace = vi.fn()
  return {
    replace,
    router: { replace },
    getSession: vi.fn(),
    loginUser: vi.fn(),
  }
})

vi.mock("next/navigation", () => ({
  useRouter: () => mocks.router,
}))

vi.mock("next/link", () => ({
  default: ({ href, children, ...props }: React.ComponentProps<"a">) => (
    <a href={href} {...props}>
      {children}
    </a>
  ),
}))

vi.mock("@/lib/auth", async (importOriginal) => {
  const actual = await importOriginal<typeof import("@/lib/auth")>()
  return {
    ...actual,
    getSession: mocks.getSession,
    loginUser: mocks.loginUser,
  }
})

const profile = {
  id: "employee-1",
  displayName: "Ada Lovelace",
  email: "ada@rentalvisualba.com",
}

function renderForm() {
  return render(<LoginForm />)
}

async function completeCredentials() {
  const user = userEvent.setup()
  await user.type(screen.getByLabelText("Mail"), "ada@rentalvisualba.com")
  await user.type(screen.getByLabelText("Contraseña"), "secreto")
  return user
}

describe("LoginForm", () => {
  beforeEach(() => {
    mocks.replace.mockReset()
    mocks.getSession.mockReset().mockResolvedValue(null)
    mocks.loginUser.mockReset()
  })

  it("solo permite entrar con mail y contraseña", async () => {
    const user = userEvent.setup()
    renderForm()

    await user.click(screen.getByRole("button", { name: /entrar/i }))

    expect(screen.getByText("Completá tu mail y tu contraseña.")).toBeInTheDocument()
    expect(mocks.loginUser).not.toHaveBeenCalled()
  })

  it("muestra el estado de carga mientras procesa el login", async () => {
    mocks.loginUser.mockReturnValue(new Promise(() => {}))
    renderForm()
    const user = await completeCredentials()

    await user.click(screen.getByRole("button", { name: /entrar/i }))

    expect(screen.getByRole("button", { name: /procesando/i })).toBeDisabled()
  })

  it("muestra un error seguro cuando las credenciales son inválidas", async () => {
    mocks.loginUser.mockResolvedValue({
      ok: false,
      error: "No se pudo iniciar sesión. Verificá tus credenciales.",
    })
    renderForm()
    const user = await completeCredentials()

    await user.click(screen.getByRole("button", { name: /entrar/i }))

    expect(
      await screen.findByText(
        "No se pudo iniciar sesión. Verificá tus credenciales.",
      ),
    ).toBeInTheDocument()
    expect(mocks.replace).not.toHaveBeenCalled()
  })

  it("redirige a recepción al mostrador después de un login exitoso", async () => {
    mocks.loginUser.mockResolvedValue({
      ok: true,
      session: {
        employee: { ...profile, role: "RECEPCIONISTA" },
        expiresAt: "2026-11-02T12:00:00Z",
      },
    })
    renderForm()
    const user = await completeCredentials()

    await user.click(screen.getByRole("button", { name: /entrar/i }))

    await waitFor(() => expect(mocks.replace).toHaveBeenCalledWith("/admin"))
    expect(await screen.findByText(/sesión iniciada/i)).toBeInTheDocument()
  })

  it("redirige al técnico a devoluciones", async () => {
    mocks.loginUser.mockResolvedValue({
      ok: true,
      session: {
        employee: { ...profile, role: "TECNICO" },
        expiresAt: "2026-11-02T12:00:00Z",
      },
    })
    renderForm()
    const user = await completeCredentials()

    await user.click(screen.getByRole("button", { name: /entrar/i }))

    await waitFor(() =>
      expect(mocks.replace).toHaveBeenCalledWith("/admin/devoluciones"),
    )
  })

  it("redirige una sesión existente según el rol", async () => {
    mocks.getSession.mockResolvedValue({ ...profile, role: "TECNICO" })

    renderForm()

    await waitFor(() =>
      expect(mocks.replace).toHaveBeenCalledWith("/admin/devoluciones"),
    )
  })
})
