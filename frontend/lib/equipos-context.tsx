"use client"

import {
  createContext,
  useContext,
  useCallback,
  useEffect,
  useMemo,
  useState,
  type ReactNode,
} from "react"
import type { Equipo } from "@/lib/data"
import { inventoryApi } from "@/lib/inventory-api"
import type { PublicEquipment } from "@/lib/inventory-types"

type EquiposContextValue = {
  equipos: Equipo[]
  loading: boolean
  error: string
  buscarCatalogo: (filters?: {
    q?: string
    category?: string
    startDate?: string
    endDate?: string
    availableOnly?: boolean
  }) => Promise<Equipo[]>
  getEquipo: (id: string) => Equipo | undefined
  actualizarPrecio: (id: string, precioDia: number) => void
}

const EquiposContext = createContext<EquiposContextValue | null>(null)

function imageForCategory(category: string) {
  const normalized = category.toLocaleLowerCase("es")
  if (normalized.includes("cámara") || normalized.includes("camara")) {
    return "/equipos/camara.png"
  }
  if (normalized.includes("óptica") || normalized.includes("optica")) {
    return "/equipos/optica.png"
  }
  if (normalized.includes("sonido") || normalized.includes("audio")) {
    return "/equipos/sonido.png"
  }
  if (normalized.includes("luz") || normalized.includes("iluminación") || normalized.includes("iluminacion")) {
    return "/equipos/iluminacion.png"
  }
  if (normalized.includes("energía") || normalized.includes("energia") || normalized.includes("generador")) {
    return "/equipos/generador.png"
  }
  return "/equipos/camara.png"
}

function toEquipo(record: PublicEquipment): Equipo {
  return {
    id: record.id,
    codigo: record.code,
    nombre: record.name,
    categoria: record.category,
    imagen: imageForCategory(record.category),
    precioDia: record.dailyPrice,
    descripcion: `${record.name} disponible para alquiler en Rental Visual BA.`,
    especificaciones: [],
    ubicacion: record.locationZoneName,
    stock: record.locationStatus,
    operatividad: record.technicalStatus,
    disponibleEnRango: record.startDate ? record.available : undefined,
    motivosDisponibilidad: record.availabilityReasons,
    fechaInicioDisponibilidad: record.startDate,
    fechaFinDisponibilidad: record.endDate,
  }
}

export function EquiposProvider({ children }: { children: ReactNode }) {
  const [equipos, setEquipos] = useState<Equipo[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState("")

  const buscarCatalogo = useCallback(
    async (filters: {
      q?: string
      category?: string
      startDate?: string
      endDate?: string
      availableOnly?: boolean
    } = {}) => {
      const records = await inventoryApi.publicCatalog(filters)
      return records.map(toEquipo)
    },
    [],
  )

  useEffect(() => {
    let active = true
    buscarCatalogo()
      .then((records) => {
        if (active) setEquipos(records)
      })
      .catch((cause: unknown) => {
        if (active) {
          setError(
            cause instanceof Error
              ? cause.message
              : "No se pudo cargar el catálogo de equipos.",
          )
        }
      })
      .finally(() => {
        if (active) setLoading(false)
      })

    return () => {
      active = false
    }
  }, [buscarCatalogo])

  const value = useMemo<EquiposContextValue>(
    () => ({
      equipos,
      loading,
      error,
      buscarCatalogo,
      getEquipo: (id) => equipos.find((e) => e.id === id),
      actualizarPrecio: (id, precioDia) =>
        setEquipos((prev) =>
          prev.map((e) => (e.id === id ? { ...e, precioDia } : e)),
        ),
    }),
    [equipos, loading, error, buscarCatalogo],
  )

  return (
    <EquiposContext.Provider value={value}>{children}</EquiposContext.Provider>
  )
}

export function useEquipos() {
  const ctx = useContext(EquiposContext)
  if (!ctx) {
    throw new Error("useEquipos debe usarse dentro de EquiposProvider")
  }
  return ctx
}
