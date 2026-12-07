import { render, screen, waitFor } from "@testing-library/react"
import { beforeEach, describe, expect, it, vi } from "vitest"
import { RoleGuard } from "@/components/admin/role-guard"

const mocks = vi.hoisted(() => {
  const replace = vi.fn()
  return {
    role: "ADMINISTRADOR",
    replace,
    router: { replace },
  }
})

vi.mock("next/navigation", () => ({
  useRouter: () => mocks.router,
}))

vi.mock("@/components/admin/auth-guard", () => ({
  useAuthSession: () => ({
    id: "employee-1",
    displayName: "Ada Lovelace",
    email: "ada@rentalvisualba.com",
    role: mocks.role,
  }),
}))

describe("RoleGuard", () => {
  beforeEach(() => {
    mocks.replace.mockReset()
  })

  it("renderiza el contenido cuando el rol está permitido", () => {
    mocks.role = "ADMINISTRADOR"
    render(
      <RoleGuard allow={["ADMINISTRADOR"]}>
        <p>Contenido privado</p>
      </RoleGuard>,
    )

    expect(screen.getByText("Contenido privado")).toBeInTheDocument()
    expect(mocks.replace).not.toHaveBeenCalled()
  })

  it("redirige y no renderiza contenido para roles prohibidos", async () => {
    mocks.role = "RECEPCIONISTA"
    render(
      <RoleGuard allow={["ADMINISTRADOR"]}>
        <p>Contenido privado</p>
      </RoleGuard>,
    )

    expect(screen.queryByText("Contenido privado")).not.toBeInTheDocument()
    await waitFor(() => expect(mocks.replace).toHaveBeenCalledWith("/admin"))
  })

  it("permite definir la sección de destino al denegar el panel al técnico", async () => {
    mocks.role = "TECNICO"
    render(
      <RoleGuard allow={["ADMINISTRADOR", "RECEPCIONISTA"]} redirectTo="/admin/devoluciones">
        <p>Panel de mostrador</p>
      </RoleGuard>,
    )

    expect(screen.queryByText("Panel de mostrador")).not.toBeInTheDocument()
    await waitFor(() =>
      expect(mocks.replace).toHaveBeenCalledWith("/admin/devoluciones"),
    )
  })
})
