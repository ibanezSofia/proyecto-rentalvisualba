import type { CombinedState } from "@/lib/inventory-status"

export type SortKey = "name" | "code" | "price-asc" | "price-desc"

export type InventoryFilters = {
  q: string
  itemType: "" | "EQUIPMENT" | "KIT"
  category: string
  locationZoneId: string
  locationStatus: string
  technicalStatus: string
  combined: "" | CombinedState
  minPrice: string
  maxPrice: string
  sort: SortKey
}

export const emptyFilters: InventoryFilters = {
  q: "",
  itemType: "",
  category: "",
  locationZoneId: "",
  locationStatus: "",
  technicalStatus: "",
  combined: "",
  minPrice: "",
  maxPrice: "",
  sort: "name",
}

const sortParams: Record<SortKey, string> = {
  name: "name,asc",
  code: "code,asc",
  "price-asc": "dailyPrice,asc",
  "price-desc": "dailyPrice,desc",
}

export function countActiveFilters(filters: InventoryFilters) {
  const { sort: _sort, ...rest } = filters
  return Object.values(rest).filter((value) => value !== "").length
}

export function toServerParams(filters: InventoryFilters, page: number, size: number) {
  const params = new URLSearchParams()
  if (filters.q.trim()) params.set("q", filters.q.trim())
  if (filters.itemType) params.set("itemType", filters.itemType)
  if (filters.category) params.set("category", filters.category)
  if (filters.locationZoneId) params.set("locationZoneId", filters.locationZoneId)
  if (filters.locationStatus) params.set("locationStatus", filters.locationStatus)
  if (filters.technicalStatus) params.set("technicalStatus", filters.technicalStatus)
  if (filters.combined) params.set("combinedState", filters.combined)
  if (filters.minPrice) params.set("minPrice", filters.minPrice)
  if (filters.maxPrice) params.set("maxPrice", filters.maxPrice)
  params.set("sort", sortParams[filters.sort])
  params.set("page", String(page))
  params.set("size", String(size))
  return params
}
