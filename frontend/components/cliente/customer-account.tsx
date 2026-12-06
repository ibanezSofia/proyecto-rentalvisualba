"use client"

import { useEffect, useState, type FormEvent } from "react"
import Link from "next/link"
import { useRouter } from "next/navigation"
import { ArrowRight, UserRound } from "lucide-react"
import { Button } from "@/components/ui/button"
import {
  customerAuthApi,
  type CustomerProfile,
} from "@/lib/customer-auth-api"
import { getSession, loginUser, postLoginPathFor } from "@/lib/auth"

type AccountMode = "login" | "register"

const fieldClass =
  "h-10 w-full rounded-lg border border-border bg-card px-3 text-sm text-foreground outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/40"

export function CustomerAccount() {
  const router = useRouter()
  const [profile, setProfile] = useState<CustomerProfile | null>(null)
  const [mode, setMode] = useState<AccountMode>("login")
  const [loading, setLoading] = useState(true)
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState("")
  const [returnTo, setReturnTo] = useState<string | null>(null)

  useEffect(() => {
    const requestedReturnTo = new URLSearchParams(window.location.search).get("returnTo")
    const safeReturnTo =
      requestedReturnTo?.startsWith("/") &&
      !requestedReturnTo.startsWith("//") &&
      !requestedReturnTo.includes("\\")
        ? requestedReturnTo
        : null
    setReturnTo(safeReturnTo)

    let active = true
    Promise.all([customerAuthApi.me().catch(() => null), getSession().catch(() => null)])
      .then(([customer, employee]) => {
        if (!active) return
        if (customer) {
          setProfile(customer)
          router.replace(
            postLoginPathFor({ type: "customer", returnTo: safeReturnTo }),
          )
          return
        }
        if (employee) {
          router.replace(
            postLoginPathFor({ type: "employee", role: employee.role }),
          )
          return
        }
        setProfile(null)
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => {
      active = false
    }
  }, [router])

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    setSubmitting(true)
    setError("")
    try {
      if (mode === "register") {
        const customer = await customerAuthApi.register({
          displayName: String(form.get("displayName") ?? ""),
          email: String(form.get("email") ?? ""),
          phone: String(form.get("phone") ?? ""),
          documentNumber: String(form.get("documentNumber") ?? ""),
          password: String(form.get("password") ?? ""),
        })
        setProfile(customer)
        router.replace(
          postLoginPathFor({ type: "customer", returnTo }),
        )
        return
      }

      const email = String(form.get("email") ?? "")
      const password = String(form.get("password") ?? "")

      try {
        const customer = await customerAuthApi.login(email, password)
        setProfile(customer)
        router.replace(postLoginPathFor({ type: "customer", returnTo }))
        return
      } catch {
        try {
          const result = await loginUser(email, password)
          if (result.ok) {
            router.replace(
              postLoginPathFor({
                type: "employee",
                role: result.session.employee.role,
              }),
            )
            return
          }
        } catch {
          // ignore
        }
        throw new Error("No se pudo iniciar sesión. Verificá tus credenciales.")
      }
    } catch (cause) {
      setError(
        cause instanceof Error
          ? cause.message
          : "No se pudo completar la operación.",
      )
      setSubmitting(false)
    }
  }

  async function signOut() {
    setError("")
    try {
      await customerAuthApi.logout()
      setProfile(null)
      setMode("login")
    } catch (cause) {
      setError(
        cause instanceof Error ? cause.message : "No se pudo cerrar la sesión.",
      )
    }
  }

  return (
    <div className="mx-auto max-w-4xl px-4 py-10 sm:px-6">
      <header className="flex flex-col gap-1">
        <h1 className="font-display text-3xl font-bold text-foreground">
          Mi cuenta
        </h1>
        <p className="text-sm text-muted-foreground">
          Ingresá a tu cuenta de cliente para continuar.
        </p>
      </header>

      <section className="mx-auto mt-8 max-w-lg rounded-xl border border-border bg-card p-6 shadow-sm">
        {loading ? (
          <p className="py-8 text-center text-sm text-muted-foreground">
            Verificando tu sesión...
          </p>
        ) : profile ? (
          <div className="space-y-5">
            <div className="flex items-center gap-3">
              <span className="grid size-11 place-items-center rounded-full bg-verde/10 text-verde">
                <UserRound className="size-5" />
              </span>
              <div>
                <h2 className="font-display text-lg font-semibold text-foreground">
                  Hola, {profile.displayName}
                </h2>
                <p className="text-sm text-muted-foreground">{profile.email}</p>
              </div>
            </div>
            <p className="rounded-lg border border-border bg-muted/40 px-4 py-3 text-sm text-muted-foreground">
              Tu cuenta está activa. El historial y seguimiento de alquileres
              estará disponible cuando se conecte el portal a esas operaciones.
            </p>
            <Button variant="outline" className="w-full" onClick={() => void signOut()}>
              Cerrar sesión
            </Button>
          </div>
        ) : (
          <>
            <div className="mb-5 grid grid-cols-2 rounded-lg bg-muted p-1">
              <button
                type="button"
                aria-pressed={mode === "login"}
                className={`rounded-md px-3 py-2 text-sm font-medium ${
                  mode === "login"
                    ? "bg-card text-foreground shadow-sm"
                    : "text-muted-foreground"
                }`}
                onClick={() => {
                  setMode("login")
                  setError("")
                }}
              >
                Iniciar sesión
              </button>
              <button
                type="button"
                aria-pressed={mode === "register"}
                className={`rounded-md px-3 py-2 text-sm font-medium ${
                  mode === "register"
                    ? "bg-card text-foreground shadow-sm"
                    : "text-muted-foreground"
                }`}
                onClick={() => {
                  setMode("register")
                  setError("")
                }}
              >
                Crear cuenta
              </button>
            </div>

            {error ? (
              <p role="alert" className="mb-4 rounded-lg border border-destructive/30 bg-destructive/8 px-3 py-2 text-sm text-destructive">
                {error}
              </p>
            ) : null}

            <form className="space-y-4" onSubmit={(event) => void submit(event)}>
              {mode === "register" ? (
                <>
                  <label className="block space-y-1.5 text-sm font-medium text-foreground">
                    Nombre y apellido
                    <input
                      name="displayName"
                      autoComplete="name"
                      required
                      maxLength={200}
                      className={fieldClass}
                    />
                  </label>
                  <label className="block space-y-1.5 text-sm font-medium text-foreground">
                    Teléfono
                    <input
                      name="phone"
                      type="tel"
                      autoComplete="tel"
                      required
                      maxLength={50}
                      className={fieldClass}
                    />
                  </label>
                  <label className="block space-y-1.5 text-sm font-medium text-foreground">
                    Documento
                    <input
                      name="documentNumber"
                      autoComplete="off"
                      required
                      maxLength={100}
                      className={fieldClass}
                    />
                  </label>
                </>
              ) : null}
              <label className="block space-y-1.5 text-sm font-medium text-foreground">
                Correo electrónico
                <input
                  name="email"
                  type="email"
                  autoComplete="email"
                  required
                  maxLength={320}
                  className={fieldClass}
                />
              </label>
              <label className="block space-y-1.5 text-sm font-medium text-foreground">
                Contraseña
                <input
                  name="password"
                  type="password"
                  autoComplete={mode === "register" ? "new-password" : "current-password"}
                  required
                  minLength={mode === "register" ? 12 : 1}
                  maxLength={128}
                  className={fieldClass}
                />
                {mode === "register" ? (
                  <span className="block text-xs font-normal text-muted-foreground">
                    Usá al menos 12 caracteres.
                  </span>
                ) : null}
              </label>
              <Button type="submit" className="w-full" disabled={submitting}>
                {submitting
                  ? "Procesando..."
                  : mode === "register"
                    ? "Crear cuenta"
                    : "Ingresar"}
                {!submitting ? <ArrowRight /> : null}
              </Button>
            </form>

            {mode === "register" ? (
              <p className="mt-4 text-xs text-muted-foreground">
                El registro crea un perfil nuevo. Para acceder a un perfil ya
                existente, contactá al mostrador para verificar tus datos.
              </p>
            ) : null}
          </>
        )}
      </section>

      <div className="mt-8 text-center">
        <Link
          href="/"
          className="inline-flex items-center gap-2 text-sm font-medium text-verde hover:underline"
        >
          Ir al catálogo
          <ArrowRight className="size-4" />
        </Link>
      </div>
    </div>
  )
}
