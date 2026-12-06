"use client"

import { useCallback, useEffect, useRef, useState } from "react"
import { inventoryApi } from "@/lib/inventory-api"
import type { InventoryItem, LocationZone, PageInfo } from "@/lib/inventory-types"
import {
  emptyFilters,
  toServerParams,
  type InventoryFilters,
} from "@/lib/inventory-filters"

function messageOf(cause: unknown, fallback: string) {
  return cause instanceof Error ? cause.message : fallback
}

const initialPage: PageInfo = { number: 0, size: 10, totalElements: 0, totalPages: 0 }

export function useInventory() {
  const [filters, setFilters] = useState<InventoryFilters>(emptyFilters)
  const [items, setItems] = useState<InventoryItem[]>([])
  const [page, setPage] = useState(0)
  const [size, setSizeState] = useState(10)
  const [pageInfo, setPageInfo] = useState<PageInfo>(initialPage)
  const [zones, setZones] = useState<LocationZone[]>([])
  const [categories, setCategories] = useState<string[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState("")
  const requestId = useRef(0)

  const serverKey = toServerParams(filters, page, size).toString()

  const load = useCallback(async () => {
    const currentRequest = requestId.current + 1
    requestId.current = currentRequest
    setLoading(true)
    setError("")
    try {
      const [result, zoneResult] = await Promise.all([
        inventoryApi.list(new URLSearchParams(serverKey)),
        inventoryApi.locations(),
      ])
      if (currentRequest !== requestId.current) return
      setItems(result.items)
      setPageInfo(result.page)
      setZones(zoneResult)
      const lastPage = Math.max(result.page.totalPages - 1, 0)
      if (page > lastPage) setPage(lastPage)
    } catch (cause) {
      if (currentRequest === requestId.current) {
        setError(messageOf(cause, "No se pudo cargar el inventario."))
      }
    } finally {
      if (currentRequest === requestId.current) setLoading(false)
    }
  }, [serverKey, page])

  const loadCategories = useCallback(async () => {
    try {
      const all = await inventoryApi.listAll(new URLSearchParams({ itemType: "EQUIPMENT" }))
      const names = new Set(all.map((item) => item.category))
      setCategories([...names].sort((a, b) => a.localeCompare(b, "es")))
    } catch {
      /* las categorías son opcionales para filtrar */
    }
  }, [])

  useEffect(() => {
    void load()
  }, [load])

  useEffect(() => {
    void loadCategories()
  }, [loadCategories])

  const updateFilter = useCallback(
    <K extends keyof InventoryFilters>(key: K, value: InventoryFilters[K]) => {
      setFilters((current) => ({ ...current, [key]: value }))
      setPage(0)
    },
    [],
  )

  const clearFilters = useCallback(() => {
    setFilters(emptyFilters)
    setPage(0)
  }, [])

  const setSize = useCallback((nextSize: number) => {
    setSizeState(nextSize)
    setPage(0)
  }, [])

  const refresh = useCallback(async () => {
    await Promise.all([load(), loadCategories()])
  }, [load, loadCategories])

  return {
    items,
    page,
    size,
    totalElements: pageInfo.totalElements,
    totalPages: pageInfo.totalPages,
    zones,
    categories,
    filters,
    loading,
    error,
    setError,
    setPage,
    setSize,
    updateFilter,
    clearFilters,
    refresh,
  }
}
