"use client"

import { useState } from "react"
import { useRouter } from "next/navigation"
import { LogOut, UserRound } from "lucide-react"
import { useAuthSession } from "@/components/admin/auth-guard"
import { signOut } from "@/lib/auth"

const roleLabels = {
  ADMINISTRADOR: "Administrador",
  RECEPCIONISTA: "Recepcionista",
  TECNICO: "Técnico",
} as const

export function AdminAccountControl({ compact = false }: { compact?: boolean }) {
  const session = useAuthSession()
  const router = useRouter()
  const [error, setError] = useState<string | null>(null)
  const [loggingOut, setLoggingOut] = useState(false)

  async function handleSwitchUser() {
    setError(null)
    setLoggingOut(true)
    try {
      await signOut()
      router.replace("/admin/login")
    } catch {
      setError("No se pudo cerrar la sesión. Intentá nuevamente.")
      setLoggingOut(false)
    }
  }

  return (
    <div
      className={
        compact
          ? "flex min-w-0 flex-1 flex-wrap items-center gap-2"
          : "space-y-2"
      }
    >
      <div
        className={
          compact
            ? "flex min-w-0 flex-1 items-center gap-2 text-primary-foreground"
            : "flex min-w-0 items-center gap-3 rounded-lg bg-sidebar-accent/50 px-3 py-2"
        }
      >
        <UserRound className="size-4 shrink-0" aria-hidden="true" />
        <div className="min-w-0">
          <p className="truncate text-sm font-semibold" title={session.displayName}>
            {session.displayName}
          </p>
          <p
            className={
              compact
                ? "truncate text-xs text-primary-foreground/70"
                : "truncate text-xs text-sidebar-foreground/60"
            }
            title={session.email}
          >
            {session.email} · {roleLabels[session.role]}
          </p>
        </div>
      </div>
      <button
        type="button"
        onClick={() => void handleSwitchUser()}
        disabled={loggingOut}
        className={
          compact
            ? "inline-flex shrink-0 items-center gap-1.5 rounded-lg bg-white/10 px-3 py-1.5 text-xs font-semibold text-primary-foreground transition-colors hover:bg-white/20 disabled:opacity-60"
            : "flex w-full items-center gap-3 rounded-lg px-3 py-2.5 text-left text-sm font-medium text-sidebar-foreground/70 transition-colors hover:bg-sidebar-accent/50 hover:text-sidebar-foreground disabled:opacity-60"
        }
      >
        <LogOut className="size-4 shrink-0" aria-hidden="true" />
        {loggingOut ? "Cerrando…" : "Cambiar usuario"}
      </button>
      {error && (
        <p
          role="alert"
          className={
            compact
              ? "basis-full text-xs text-red-200"
              : "px-3 text-xs text-destructive"
          }
        >
          {error}
        </p>
      )}
    </div>
  )
}
