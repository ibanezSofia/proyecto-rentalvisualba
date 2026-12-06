"use client"

import Link from "next/link"
import { usePathname } from "next/navigation"
import {
  LayoutDashboard,
  BarChart3,
  Boxes,
  ClipboardCheck,
  RotateCcw,
  Truck,
  Store,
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
  { href: "/admin/alquileres", label: "Alquileres y mora", icon: Truck },
  { href: "/admin/devoluciones", label: "Recepción de mercadería", icon: RotateCcw },
]

export function AdminSidebar() {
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
    <aside className="fixed inset-y-0 left-0 z-40 hidden h-dvh w-60 shrink-0 flex-col border-r border-sidebar-border bg-sidebar text-sidebar-foreground md:flex">
      <div className="flex h-16 shrink-0 items-center gap-2 border-b border-sidebar-border px-5">
        <span className="grid size-8 place-items-center rounded-lg bg-sidebar-primary text-sidebar-primary-foreground">
          <Store className="size-4" />
        </span>
        <div className="leading-tight">
          <p className="font-display text-sm font-bold">Mostrador</p>
          <p className="text-[11px] text-sidebar-foreground/60">
            Rental Visual BA
          </p>
        </div>
      </div>

      <nav className="flex flex-1 flex-col gap-1 overflow-y-auto p-3">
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
                "flex items-center gap-3 rounded-lg px-3 py-2.5 text-sm font-medium transition-colors",
                active
                  ? "bg-sidebar-accent text-sidebar-accent-foreground"
                  : "text-sidebar-foreground/70 hover:bg-sidebar-accent/50 hover:text-sidebar-foreground",
              )}
            >
              <n.icon className="size-4" />
              {n.label}
            </Link>
          )
        })}
      </nav>

      <div className="shrink-0 border-t border-sidebar-border p-3">
        <AdminAccountControl />
        <Link
          href="/"
          className="flex items-center gap-3 rounded-lg px-3 py-2.5 text-sm font-medium text-sidebar-foreground/70 transition-colors hover:bg-sidebar-accent/50 hover:text-sidebar-foreground"
        >
          <Store className="size-4" />
          Ver portal cliente
        </Link>
      </div>
    </aside>
  )
}
