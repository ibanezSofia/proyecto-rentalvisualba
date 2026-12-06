import { afterEach, beforeEach, describe, expect, it, vi } from "vitest"
import { apiRequest, SESSION_EXPIRED_EVENT } from "@/lib/api"

function jsonResponse(status: number, body: unknown) {
  return new Response(JSON.stringify(body), {
    status,
    headers: { "Content-Type": "application/json" },
  })
}

describe("apiRequest", () => {
  const fetchMock = vi.fn()

  beforeEach(() => {
    fetchMock.mockReset()
    vi.stubGlobal("fetch", fetchMock)
  })

  afterEach(() => {
    vi.unstubAllGlobals()
  })

  it("expira la sesión y usa un mensaje seguro ante 401", async () => {
    const listener = vi.fn()
    window.addEventListener(SESSION_EXPIRED_EVENT, listener)
    fetchMock.mockResolvedValue(
      jsonResponse(401, { message: "token interno filtrado" }),
    )

    await expect(apiRequest("/api/v1/employees")).rejects.toMatchObject({
      status: 401,
      message: "Tu sesión expiró. Ingresá nuevamente.",
    })
    expect(listener).toHaveBeenCalledTimes(1)
    window.removeEventListener(SESSION_EXPIRED_EVENT, listener)
  })

  it("no expone el detalle del backend ante 403", async () => {
    fetchMock.mockResolvedValue(
      jsonResponse(403, { message: "sueldos y datos financieros" }),
    )

    await expect(apiRequest("/api/v1/dashboard/summary")).rejects.toMatchObject({
      status: 403,
      message: "No tenés permisos para realizar esta operación.",
    })
  })

  it("no dispara expiración para fallos de login", async () => {
    const listener = vi.fn()
    window.addEventListener(SESSION_EXPIRED_EVENT, listener)
    fetchMock
      .mockResolvedValueOnce(jsonResponse(200, { token: "csrf" }))
      .mockResolvedValueOnce(jsonResponse(401, { message: "credenciales" }))

    await expect(
      apiRequest("/api/v1/auth/login", {
        method: "POST",
        body: JSON.stringify({ email: "a@b.com", password: "x" }),
      }),
    ).rejects.toMatchObject({ status: 401 })
    expect(listener).not.toHaveBeenCalled()
    window.removeEventListener(SESSION_EXPIRED_EVENT, listener)
  })

  it("no expira la sesión de empleados ante un cliente sin autenticar", async () => {
    const listener = vi.fn()
    window.addEventListener(SESSION_EXPIRED_EVENT, listener)
    fetchMock.mockResolvedValue(jsonResponse(401, { message: "sin sesión" }))

    await expect(apiRequest("/api/v1/customer/auth/me")).rejects.toMatchObject({
      status: 401,
    })
    expect(listener).not.toHaveBeenCalled()
    window.removeEventListener(SESSION_EXPIRED_EVENT, listener)
  })

  it("conserva mensajes operativos seguros para conflictos", async () => {
    fetchMock
      .mockResolvedValueOnce(jsonResponse(200, { token: "csrf" }))
      .mockResolvedValueOnce(
        jsonResponse(409, { message: "Ya existe un cliente con ese email." }),
      )

    await expect(
      apiRequest("/api/v1/clients", { method: "POST", body: "{}" }),
    ).rejects.toMatchObject({
      status: 409,
      message: "Ya existe un cliente con ese email.",
    })
  })
})
