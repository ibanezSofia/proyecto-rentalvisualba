"use client"

import {
  Component,
  createContext,
  useContext,
  useEffect,
  useState,
  type ErrorInfo,
  type ReactNode,
} from "react"
import { useRouter } from "next/navigation"
import { getSession, type EmployeeProfile } from "@/lib/auth"
import { SESSION_EXPIRED_EVENT } from "@/lib/api"
import { cn } from "@/lib/utils"

const AuthSessionContext = createContext<EmployeeProfile | null>(null)

export function useAuthSession() {
  const session = useContext(AuthSessionContext)
  if (!session) {
    throw new Error("useAuthSession debe usarse dentro de AuthGuard.")
  }
  return session
}

class AdminErrorBoundary extends Component<
  { children: ReactNode },
  { failed: boolean }
> {
  state = { failed: false }

  static getDerivedStateFromError() {
    return { failed: true }
  }

  componentDidCatch(_error: Error, _info: ErrorInfo) {}

  render() {
    if (this.state.failed) {
      return (
        <div
          role="alert"
          className="mx-auto mt-16 max-w-md rounded-xl border border-destructive/30 bg-card p-6 text-center"
        >
          <h1 className="font-display text-lg font-semibold text-foreground">
            No pudimos mostrar esta sección
          </h1>
          <p className="mt-2 text-sm text-muted-foreground">
            Intentá nuevamente. Si el problema continúa, volvé a iniciar sesión.
          </p>
          <a
            href="/admin/login"
            className="mt-4 inline-flex rounded-lg bg-verde px-4 py-2 text-sm font-semibold text-primary-foreground"
          >
            Ir al acceso
          </a>
        </div>
      )
    }

    return this.props.children
  }
}

export function AuthGuard({ children }: { children: React.ReactNode }) {
  const router = useRouter()
  const [checked, setChecked] = useState(false)
  const [session, setSession] = useState<EmployeeProfile | null>(null)

  useEffect(() => {
    let active = true
    getSession().then((session) => {
      if (!active) return
      if (!session) router.replace("/admin/login")
      else {
        setSession(session)
        setChecked(true)
      }
    })
    return () => {
      active = false
    }
  }, [router])

  useEffect(() => {
    function expireSession() {
      setSession(null)
      setChecked(false)
      router.replace("/admin/login?expired=1")
    }

    window.addEventListener(SESSION_EXPIRED_EVENT, expireSession)
    return () => window.removeEventListener(SESSION_EXPIRED_EVENT, expireSession)
  }, [router])

  if (!checked || !session) {
    return (
      <div className="grid min-h-dvh place-items-center bg-background">
        <span
          className={cn(
            "size-8 animate-spin rounded-full border-2 border-border",
            "border-t-verde",
          )}
        />
      </div>
    )
  }

  return (
    <AdminErrorBoundary>
      <AuthSessionContext.Provider value={session}>
        {children}
      </AuthSessionContext.Provider>
    </AdminErrorBoundary>
  )
}
