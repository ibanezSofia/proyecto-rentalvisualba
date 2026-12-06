import { apiRequest } from "@/lib/api"

export type ClientOption = {
  id: string
  displayName: string
  email: string | null
  phone: string | null
  documentNumber: string
  risk: string
  notes: string | null
  createdAt: string
  updatedAt: string
}

export type Client = ClientOption

export type ClientManagementRecord = {
  id: string
  displayName: string
  email: string
  phone: string
  documentNumber: string
  active: boolean
  createdAt: string
  updatedAt: string
}

export type ClientManagementPage = {
  items: ClientManagementRecord[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}

export type ClientStatus = "ACTIVE" | "INACTIVE"

export type ClientManagementQuery = {
  page: number
  size: number
  search: string
  status: ClientStatus
}

export type CreateClientInput = {
  displayName: string
  email: string
  phone: string
  documentNumber: string
  notes?: string
}

export type UpdateClientInput = Omit<CreateClientInput, "notes">

export const clientsApi = {
  list: () => apiRequest<ClientOption[]>("/api/v1/clients"),
  create: (input: CreateClientInput) =>
    apiRequest<ClientOption>("/api/v1/clients", {
      method: "POST",
      body: JSON.stringify(input),
    }),
  management: (query: ClientManagementQuery) => {
    const params = new URLSearchParams({
      page: String(query.page),
      size: String(query.size),
      search: query.search,
      status: query.status,
    })
    return apiRequest<ClientManagementPage>(
      `/api/v1/clients/management?${params.toString()}`,
    )
  },
  update: (id: string, input: UpdateClientInput) =>
    apiRequest<ClientManagementRecord>(`/api/v1/clients/${id}`, {
      method: "PATCH",
      body: JSON.stringify(input),
    }),
  updateStatus: (id: string, active: boolean) =>
    apiRequest<ClientManagementRecord>(`/api/v1/clients/${id}/status`, {
      method: "PATCH",
      body: JSON.stringify({ active }),
    }),
}
