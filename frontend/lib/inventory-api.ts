import { apiRequest } from "@/lib/api"
import type {
  InventoryItem,
  InventoryPage,
  KitItem,
  LocationZone,
  LocationStatus,
  TechnicalStatus,
  PublicEquipment,
} from "@/lib/inventory-types"

export type EquipmentAvailability = {
  itemId: string
  itemType: "EQUIPMENT" | "KIT"
  code: string
  name: string
  available: boolean
  issues: { itemId: string; code: string; name: string; reasons: string[] }[]
}

type EquipmentPatch = {
  name: string
  category: string
  dailyPrice: number
  locationZoneId: string
  locationStatus: LocationStatus
  technicalStatus: TechnicalStatus
}
type EquipmentDetail = EquipmentPatch & { id: string; version: number }

export const inventoryApi = {
  publicCatalog: (filters: {
    q?: string
    category?: string
    startDate?: string
    endDate?: string
    availableOnly?: boolean
  } = {}) => {
    const params = new URLSearchParams()
    if (filters.q) params.set("q", filters.q)
    if (filters.category) params.set("category", filters.category)
    if (filters.startDate) params.set("startDate", filters.startDate)
    if (filters.endDate) params.set("endDate", filters.endDate)
    if (filters.availableOnly) params.set("availableOnly", "true")
    const query = params.size > 0 ? `?${params}` : ""
    return apiRequest<PublicEquipment[]>(`/api/v1/public/catalog${query}`)
  },
  checkAvailability: (startDate: string, endDate: string, equipmentIds: string[]) =>
    apiRequest<{ items: EquipmentAvailability[] }>("/api/v1/availability/check", {
      method: "POST",
      body: JSON.stringify({
        startDate,
        endDate,
        items: equipmentIds.map((itemId) => ({ itemType: "EQUIPMENT", itemId })),
      }),
    }),
  list: (params: URLSearchParams = new URLSearchParams()) => apiRequest<InventoryPage>(`/api/v1/inventory?${params}`),
  async listAll(params: URLSearchParams = new URLSearchParams()) {
    const items: InventoryItem[] = []
    let page = 0
    let totalPages = 1
    do {
      const query = new URLSearchParams(params)
      query.set("page", String(page))
      query.set("size", "100")
      const result = await inventoryApi.list(query)
      items.push(...result.items)
      totalPages = result.page.totalPages
      page += 1
    } while (page < totalPages)
    return items
  },
  kits: () => apiRequest<KitItem[]>("/api/v1/kits"),
  locations: () => apiRequest<LocationZone[]>("/api/v1/locations"),
  createEquipment: (body: { name: string; category: string; dailyPrice: number; locationZoneId: string }) => apiRequest<InventoryItem>("/api/v1/equipment", { method: "POST", body: JSON.stringify(body) }),
  createKit: (body: { name: string; dailyPrice: number; componentEquipmentIds: string[] }) => apiRequest<{ id: string; kitCode: string }>("/api/v1/kits", { method: "POST", body: JSON.stringify(body) }),
  getKit: (id: string) => apiRequest<KitItem>(`/api/v1/kits/${id}`),
  updateKit: (
    id: string,
    body: { name: string; dailyPrice: number; componentEquipmentIds: string[]; version: number },
  ) => apiRequest<KitItem>(`/api/v1/kits/${id}`, { method: "PUT", body: JSON.stringify(body) }),
  updateEquipment: (id: string, body: unknown) => apiRequest<InventoryItem>(`/api/v1/equipment/${id}`, { method: "PUT", body: JSON.stringify(body) }),
  getEquipment: (id: string) => apiRequest<EquipmentDetail>(`/api/v1/equipment/${id}`),
  deleteEquipment: (id: string) => apiRequest<void>(`/api/v1/equipment/${id}`, { method: "DELETE" }),
  deleteKit: (id: string) => apiRequest<void>(`/api/v1/kits/${id}`, { method: "DELETE" }),
  async patchEquipment(id: string, patch: Partial<EquipmentPatch>) {
    // El PUT exige el objeto completo y la versión vigente para evitar pisar cambios.
    const current = await inventoryApi.getEquipment(id)
    return inventoryApi.updateEquipment(id, {
      name: current.name,
      category: current.category,
      dailyPrice: current.dailyPrice,
      locationZoneId: current.locationZoneId,
      locationStatus: current.locationStatus,
      technicalStatus: current.technicalStatus,
      version: current.version,
      ...patch,
    })
  },
  createLocation: (name: string) => apiRequest<LocationZone>("/api/v1/locations", { method: "POST", body: JSON.stringify({ name }) }),
}
