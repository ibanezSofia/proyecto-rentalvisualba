import { apiRequest } from "@/lib/api"

export type EmployeeRole = "ADMINISTRADOR" | "RECEPCIONISTA" | "TECNICO"

export type EmployeeProfile = {
  id: string
  displayName: string
  email: string
  role: EmployeeRole
}

export function defaultLandingFor(role: EmployeeRole) {
  return role === "TECNICO" ? "/admin/devoluciones" : "/admin"
}

export function postLoginPathFor(
  user:
    | { type: "customer"; returnTo?: string | null }
    | { type: "employee"; role: EmployeeRole },
) {
  if (user.type === "employee") {
    return defaultLandingFor(user.role)
  }

  const returnTo = user.returnTo
  return returnTo?.startsWith("/") &&
    !returnTo.startsWith("//") &&
    !returnTo.includes("\\")
    ? returnTo
    : "/"
}

export type AuthSession = {
  employee: EmployeeProfile
  expiresAt: string
}

export async function loginUser(
  email: string,
  password: string,
): Promise<{ ok: true; session: AuthSession } | { ok: false; error: string }> {
  try {
    const session = await apiRequest<AuthSession>("/api/v1/auth/login", {
      method: "POST",
      body: JSON.stringify({ email, password }),
    })
    return { ok: true, session }
  } catch {
    return {
      ok: false,
      error: "No se pudo iniciar sesión. Verificá tus credenciales.",
    }
  }
}

export async function getSession(): Promise<EmployeeProfile | null> {
  try {
    return await apiRequest<EmployeeProfile>("/api/v1/auth/me")
  } catch {
    return null
  }
}

export async function signOut() {
  await apiRequest<void>("/api/v1/auth/logout", { method: "POST" })
}

export type EmployeeRecord = EmployeeProfile & {
  active: boolean
  createdAt: string
  updatedAt: string
}

export async function listEmployees() {
  return apiRequest<EmployeeRecord[]>("/api/v1/employees")
}

export async function createEmployee(input: {
  email: string
  displayName: string
  role: EmployeeRole
  temporaryPassword: string
}) {
  return apiRequest<EmployeeRecord>("/api/v1/employees", {
    method: "POST",
    body: JSON.stringify(input),
  })
}

export async function updateEmployee(
  id: string,
  input: { displayName: string; role: EmployeeRole; active: boolean },
) {
  return apiRequest<EmployeeRecord>(`/api/v1/employees/${id}`, {
    method: "PATCH",
    body: JSON.stringify(input),
  })
}
