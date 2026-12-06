import { render, screen, waitFor } from "@testing-library/react"
import { act } from "react"
import { beforeEach, describe, expect, it, vi } from "vitest"
import { AuthGuard, useAuthSession } from "@/components/admin/auth-guard"
import { SESSION_EXPIRED_EVENT } from "@/lib/api"

const mocks = vi.hoisted(() => {
  const replace = vi.fn()
  return {
    replace,
    router: { replace },
    getSession: vi.fn(),
  }
})

vi.mock("next/navigation", () => ({
  useRouter: () => mocks.router,
}))

vi.mock("@/lib/auth", async (importOriginal) => {
  const actual = await importOriginal<typeof import("@/lib/auth")>()
  return { ...actual, getSession: mocks.getSession }
})

const profile = {
  id: "employee-1",
  displayName: "Ada Lovelace",
  email: "ada@rentalvisualba.com",
  role: "ADMINISTRADOR" as const,
}

function SessionChild() {
  const session = useAuthSession()
  return <p>Hola {session.displayName}</p>
}

function BrokenChild(): React.ReactNode {
  throw new Error("detalle restringido")
}

describe("AuthGuard", () => {
  beforeEach(() => {
    mocks.replace.mockReset()
    mocks.getSession.mockReset().mockResolvedValue(profile)
  })

  it("expone la sesión a los componentes internos", async () => {
    render(
      <AuthGuard>
        <SessionChild />
      </AuthGuard>,
    )

    expect(await screen.findByText("Hola Ada Lovelace")).toBeInTheDocument()
  })

  it("redirige al login cuando no hay sesión", async () => {
    mocks.getSession.mockResolvedValue(null)
    render(
      <AuthGuard>
        <p>Contenido</p>
      </AuthGuard>,
    )

    await waitFor(() =>
      expect(mocks.replace).toHaveBeenCalledWith("/admin/login"),
    )
    expect(screen.queryByText("Contenido")).not.toBeInTheDocument()
  })

  it("redirige al login cuando la sesión expira durante el uso", async () => {
    render(
      <AuthGuard>
        <SessionChild />
      </AuthGuard>,
    )
    await screen.findByText("Hola Ada Lovelace")

    act(() => {
      window.dispatchEvent(new Event(SESSION_EXPIRED_EVENT))
    })

    await waitFor(() =>
      expect(mocks.replace).toHaveBeenCalledWith("/admin/login?expired=1"),
    )
    await waitFor(() =>
      expect(screen.queryByText("Hola Ada Lovelace")).not.toBeInTheDocument(),
    )
  })

  it("muestra un error genérico sin exponer detalles internos", async () => {
    const consoleError = vi.spyOn(console, "error").mockImplementation(() => {})
    render(
      <AuthGuard>
        <BrokenChild />
      </AuthGuard>,
    )

    expect(
      await screen.findByText("No pudimos mostrar esta sección"),
    ).toBeInTheDocument()
    expect(screen.queryByText(/detalle restringido/i)).not.toBeInTheDocument()
    consoleError.mockRestore()
  })
})
