"use client"

import Link from "next/link"
import { usePathname } from "next/navigation"
import {
  BarChart3,
  Boxes,
  ClipboardCheck,
  LayoutDashboard,
  RotateCcw,
  Store,
  Truck,
  Users,
  UsersRound,
} from "lucide-react"
import { cn } from "@/lib/utils"
import { useAuthSession } from "@/components/admin/auth-guard"
import { AdminAccountControl } from "@/components/admin/admin-account-control"

const nav = [
  { href: "/admin", label: "Panel", icon: LayoutDashboard },
  { href: "/admin/resumen", label: "Resumen", icon: BarChart3 },
  { href: "/admin/inventario", label: "Inventario", icon: Boxes },
  { href: "/admin/pre-reservas", label: "Pre-reservas", icon: ClipboardCheck },
  { href: "/admin/alquileres", label: "Mora", icon: Truck },
  { href: "/admin/devoluciones", label: "Devoluciones", icon: RotateCcw },
]

export function AdminTopbar() {
  const pathname = usePathname()
  const session = useAuthSession()
  const isAdmin = session.role === "ADMINISTRADOR"
  const items = [
    ...nav,
    { href: "/admin/clientes", label: "Clientes", icon: UsersRound },
    ...(isAdmin
      ? [{ href: "/admin/empleados", label: "Empleados", icon: Users }]
      : []),
  ].filter((n) => {
    if (session.role === "TECNICO") {
      return n.href === "/admin" || n.href === "/admin/devoluciones"
    }
    if (n.href === "/admin/resumen") return isAdmin
    if (n.href === "/admin/devoluciones") return false
    return true
  })

  return (
    <div className="sticky top-0 z-30 flex flex-wrap items-center gap-x-1.5 gap-y-2 border-b border-border bg-marron px-3 py-2 md:hidden">
      {items.map((n) => {
        const active =
          n.href === "/admin"
            ? pathname === "/admin"
            : pathname.startsWith(n.href)
        return (
          <Link
            key={n.href}
            href={n.href}
            className={cn(
              "inline-flex shrink-0 items-center gap-1.5 rounded-lg px-3 py-1.5 text-xs font-medium transition-colors",
              active
                ? "bg-white/15 text-primary-foreground"
                : "text-primary-foreground/70",
            )}
          >
            <n.icon className="size-3.5" />
            {n.label}
          </Link>
        )
      })}
      <div className="ml-auto flex min-w-0 flex-1 flex-wrap items-center justify-between gap-2">
        <AdminAccountControl compact />
        <Link
          href="/"
          className="inline-flex shrink-0 items-center gap-1.5 rounded-lg bg-turquesa px-3 py-1.5 text-xs font-semibold text-[#26403e] transition-colors hover:bg-turquesa/85"
        >
          <Store className="size-3.5" />
          Ver portal cliente
        </Link>
      </div>
    </div>
  )
}
