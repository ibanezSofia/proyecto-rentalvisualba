const API_BASE_URL = process.env.NEXT_PUBLIC_API_URL ?? "http://localhost:8080"

export const SESSION_EXPIRED_EVENT = "rvb:session-expired"

export class ApiError extends Error {
  constructor(
    readonly status: number,
    message: string,
  ) {
    super(message)
    this.name = "ApiError"
  }
}

function readCookie(name: string) {
  return document.cookie
    .split("; ")
    .find((cookie) => cookie.startsWith(`${name}=`))
    ?.split("=")[1]
}

async function getCsrfToken() {
  const response = await fetch(`${API_BASE_URL}/api/v1/auth/csrf`, {
    credentials: "include",
    cache: "no-store",
  })
  if (!response.ok) {
    throw new ApiError(response.status, "No se pudo preparar la sesión segura.")
  }
  const fallbackCookie =
    typeof document === "undefined" ? undefined : readCookie("XSRF-TOKEN")
  const raw = await response.text()
  if (!raw.trim()) {
    return fallbackCookie
  }
  try {
    const body = JSON.parse(raw) as { token?: string }
    return body.token ?? fallbackCookie
  } catch {
    return fallbackCookie
  }
}

function safeDetail(body: unknown) {
  return ["message", "detail", "error"]
    .map((key) => {
      if (typeof body !== "object" || body === null) return undefined
      const value: unknown = Reflect.get(body, key)
      return typeof value === "string" && value.length > 0 ? value : undefined
    })
    .find((value): value is string => value !== undefined)
}

export async function apiRequest<T>(
  path: string,
  init: RequestInit = {},
): Promise<T> {
  const method = init.method?.toUpperCase() ?? "GET"
  let csrfToken: string | undefined
  if (method !== "GET" && method !== "HEAD") {
    csrfToken = await getCsrfToken()
  }
  const response = await fetch(`${API_BASE_URL}${path}`, {
    ...init,
    credentials: "include",
    headers: {
      "Content-Type": "application/json",
      ...(csrfToken ? { "X-XSRF-TOKEN": decodeURIComponent(csrfToken) } : {}),
      ...init.headers,
    },
  })

  if (!response.ok) {
    if (response.status === 401) {
      if (
        typeof window !== "undefined" &&
        !path.startsWith("/api/v1/auth/") &&
        !path.startsWith("/api/v1/customer/")
      ) {
        window.dispatchEvent(new Event(SESSION_EXPIRED_EVENT))
      }
      throw new ApiError(
        response.status,
        "Tu sesión expiró. Ingresá nuevamente.",
      )
    }
    if (response.status === 403) {
      throw new ApiError(
        response.status,
        "No tenés permisos para realizar esta operación.",
      )
    }

    const body: unknown = await response.json().catch(() => null)
    throw new ApiError(
      response.status,
      safeDetail(body) ??
        `No se pudo completar la operación (HTTP ${response.status}).`,
    )
  }

  if (response.status === 204) return undefined as T
  return response.json() as Promise<T>
}
