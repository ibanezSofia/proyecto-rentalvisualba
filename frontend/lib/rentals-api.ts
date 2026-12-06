import { apiRequest } from "@/lib/api"

export type ActiveRental = {
  id: string
  clientName: string
  startDate: string
  endDate: string
  totalAmount: number
  lateFeeAmount: number
  status: "ACTIVE" | "EN_MORA"
  overdue: boolean
  overdueDays: number
  equipment: { id: string; code: string; name: string }[]
}

export type CreateRentalInput = {
  clientId: string
  startDate: string
  endDate: string
  equipmentIds: string[]
}

export const rentalsApi = {
  listActive: () => apiRequest<ActiveRental[]>("/api/v1/rentals/active"),
  create: (input: CreateRentalInput) =>
    apiRequest<ActiveRental>("/api/v1/rentals", {
      method: "POST",
      body: JSON.stringify(input),
    }),
}
