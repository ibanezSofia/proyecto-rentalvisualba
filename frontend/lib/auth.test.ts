import { describe, expect, it } from "vitest"
import { postLoginPathFor } from "@/lib/auth"

describe("postLoginPathFor", () => {
  it("lleva a los clientes al catálogo por defecto", () => {
    expect(postLoginPathFor({ type: "customer" })).toBe("/")
  })

  it("devuelve al cliente al producto solicitado tras iniciar sesión", () => {
    expect(
      postLoginPathFor({
        type: "customer",
        returnTo: "/equipo/camara-1?startDate=2026-11-10",
      }),
    ).toBe("/equipo/camara-1?startDate=2026-11-10")
  })

  it("rechaza destinos externos para clientes", () => {
    expect(
      postLoginPathFor({ type: "customer", returnTo: "//example.com" }),
    ).toBe("/")
    expect(
      postLoginPathFor({ type: "customer", returnTo: "/\\example.com" }),
    ).toBe("/")
  })

  it.each([
    ["ADMINISTRADOR", "/admin"],
    ["RECEPCIONISTA", "/admin"],
    ["TECNICO", "/admin/devoluciones"],
  ] as const)("dirige al rol %s a su área del mostrador", (role, path) => {
    expect(postLoginPathFor({ type: "employee", role })).toBe(path)
  })
})
