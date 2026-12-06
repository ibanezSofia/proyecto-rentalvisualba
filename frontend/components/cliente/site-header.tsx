"use client"

import Link from "next/link"
import { usePathname, useRouter } from "next/navigation"
import { useEffect, useState } from "react"
import { LogOut, Menu, X, LayoutDashboard, UserRound } from "lucide-react"
import { Brand } from "@/components/brand"
import { Button } from "@/components/ui/button"
import { getSession, signOut, type EmployeeRole } from "@/lib/auth"
import { customerAuthApi } from "@/lib/customer-auth-api"
import { cn } from "@/lib/utils"

const links = [
  { href: "/", label: "Catálogo" },
  { href: "/contacto", label: "Contacto" },
  { href: "/sobre-nosotros", label: "Sobre nosotros" },
]

const accountControlClass =
  "inline-flex size-10 shrink-0 items-center justify-center rounded-full border-0 text-primary-foreground shadow-none transition-colors hover:bg-white/10 focus:outline-none focus:ring-0 focus:shadow-none focus-visible:bg-white/10 focus-visible:outline-none focus-visible:ring-0 focus-visible:shadow-none active:outline-none active:ring-0 active:shadow-none"

const accountIconClass = "size-5 scale-[1.05]"

export function SiteHeader() {
  const pathname = usePathname()
  const router = useRouter()
  const [open, setOpen] = useState(false)
  const [accountMenuOpen, setAccountMenuOpen] = useState(false)
  const [loggingOut, setLoggingOut] = useState(false)
  const [logoutError, setLogoutError] = useState("")
  const [customerSignedIn, setCustomerSignedIn] = useState(false)
  const [employeeRole, setEmployeeRole] = useState<EmployeeRole | null>(null)
  const isAdmin = employeeRole === "ADMINISTRADOR"
  const accountHref = customerSignedIn
    ? "/cuenta"
    : employeeRole === "TECNICO"
      ? "/admin/devoluciones"
      : employeeRole
        ? "/admin"
        : "/cuenta"
  const accountLabel = customerSignedIn
    ? "Mi cuenta"
    : employeeRole
      ? "Área de usuario"
      : "Iniciar sesión o crear cuenta"

  async function handleLogout() {
    setLoggingOut(true)
    setLogoutError("")
    try {
      if (customerSignedIn) {
        await customerAuthApi.logout()
      } else {
        await signOut()
      }
      setCustomerSignedIn(false)
      setEmployeeRole(null)
      setAccountMenuOpen(false)
      router.replace("/")
      router.refresh()
    } catch (cause) {
      setLogoutError(
        cause instanceof Error
          ? cause.message
          : "No se pudo cerrar la sesión. Intentá nuevamente.",
      )
    } finally {
      setLoggingOut(false)
    }
  }

  useEffect(() => {
    let active = true
    Promise.all([
      customerAuthApi.me().then(() => true).catch(() => false),
      getSession(),
    ]).then(([customerSession, employeeSession]) => {
      if (!active) return
      setCustomerSignedIn(customerSession)
      setEmployeeRole(employeeSession?.role ?? null)
    })
    return () => {
      active = false
    }
  }, [pathname])

  return (
    <header className="sticky top-0 z-40 border-b border-border bg-marron text-primary-foreground">
      <div className="mx-auto flex h-16 max-w-6xl items-center justify-between gap-4 px-4 sm:px-6">
        <Link
          href="/sobre-nosotros"
          className="shrink-0 rounded-lg focus-visible:outline-2 focus-visible:outline-offset-4 focus-visible:outline-turquesa"
          aria-label="Sobre nosotros - Rental Visual BA"
        >
          <Brand variant="light" />
        </Link>

        <nav className="hidden items-center gap-1 md:flex">
          {links.map((l) => {
            const active = l.href === "/" ? pathname === "/" : pathname.startsWith(l.href)
            return (
              <Link
                key={l.href}
                href={l.href}
                className={cn(
                  "rounded-lg px-3 py-2 text-sm font-medium transition-colors",
                  active
                    ? "bg-white/10 text-primary-foreground"
                    : "text-primary-foreground/75 hover:bg-white/5 hover:text-primary-foreground",
                )}
              >
                {l.label}
              </Link>
            )
          })}
        </nav>

        <div className="flex items-center gap-2">
          {isAdmin ? (
            <div className="hidden md:block">
              <Button
                nativeButton={false}
                render={<Link href="/admin" />}
                className="bg-turquesa text-[#26403e] hover:bg-turquesa/85"
              >
                <LayoutDashboard />
                Mostrador
              </Button>
            </div>
          ) : null}
          <div className="relative">
            {customerSignedIn || employeeRole ? (
              <>
                <button
                  type="button"
                  aria-label={accountLabel}
                  aria-haspopup="menu"
                  aria-expanded={accountMenuOpen}
                  onClick={() => setAccountMenuOpen((isOpen) => !isOpen)}
                  className={accountControlClass}
                >
                  <UserRound aria-hidden="true" className={accountIconClass} />
                </button>
                {accountMenuOpen ? (
                  <div
                    role="menu"
                    aria-label="Menú de cuenta"
                    className="absolute right-0 top-full z-50 mt-2 min-w-48 rounded-lg border border-border bg-card p-1 text-foreground shadow-lg"
                  >
                    {customerSignedIn ? (
                      <Link
                        href="/cuenta"
                        role="menuitem"
                        onClick={() => setAccountMenuOpen(false)}
                        className="flex w-full items-center gap-2 rounded-md px-3 py-2 text-left text-sm font-medium hover:bg-muted"
                      >
                        <UserRound aria-hidden="true" className="size-4" />
                        Mi cuenta
                      </Link>
                    ) : employeeRole ? (
                      <Link
                        href={accountHref}
                        role="menuitem"
                        onClick={() => setAccountMenuOpen(false)}
                        className="flex w-full items-center gap-2 rounded-md px-3 py-2 text-left text-sm font-medium hover:bg-muted"
                      >
                        <LayoutDashboard aria-hidden="true" className="size-4" />
                        Ir al mostrador
                      </Link>
                    ) : null}
                    <button
                      type="button"
                      role="menuitem"
                      disabled={loggingOut}
                      onClick={() => void handleLogout()}
                      className="flex w-full items-center gap-2 rounded-md px-3 py-2 text-left text-sm font-medium hover:bg-muted disabled:opacity-60"
                    >
                      <LogOut aria-hidden="true" className="size-4" />
                      {loggingOut ? "Cerrando sesión..." : "Cerrar sesión"}
                    </button>
                    {logoutError ? (
                      <p role="alert" className="px-3 py-2 text-xs text-destructive">
                        {logoutError}
                      </p>
                    ) : null}
                  </div>
                ) : null}
              </>
            ) : (
              <Link
                href={accountHref}
                aria-label={accountLabel}
                className={accountControlClass}
              >
                <UserRound aria-hidden="true" className={accountIconClass} />
              </Link>
            )}
          </div>
          <button
            type="button"
            className="rounded-lg p-2 text-primary-foreground md:hidden"
            onClick={() => setOpen((v) => !v)}
            aria-label="Abrir menú"
            aria-expanded={open}
          >
            {open ? <X className="size-5" /> : <Menu className="size-5" />}
          </button>
        </div>
      </div>

      {open && (
        <div className="border-t border-white/10 px-4 pb-4 md:hidden">
          <nav className="flex flex-col gap-1 pt-2">
            {links.map((l) => (
              <Link
                key={l.href}
                href={l.href}
                onClick={() => setOpen(false)}
                className="rounded-lg px-3 py-2.5 text-sm font-medium text-primary-foreground/85 hover:bg-white/5"
              >
                {l.label}
              </Link>
            ))}
            {isAdmin ? (
              <Link
                href="/admin"
                onClick={() => setOpen(false)}
                className="mt-1 flex items-center gap-2 rounded-lg bg-turquesa px-3 py-2.5 text-sm font-semibold text-[#26403e]"
              >
                <LayoutDashboard className="size-4" />
                Mostrador
              </Link>
            ) : null}
          </nav>
        </div>
      )}
    </header>
  )
}
