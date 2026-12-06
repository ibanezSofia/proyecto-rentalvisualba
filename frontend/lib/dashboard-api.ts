import { apiRequest } from "@/lib/api"

export type DashboardKpis = {
  monthlyRevenue: number
  monthlyRevenueChangePercent: number
  activeRentals: number
  availableEquipment: number
  totalEquipment: number
  occupancyPercent: number
}

export type MonthlyRevenue = {
  month: string
  label: string
  amount: number
}

export type EquipmentActivity = {
  equipmentId: string
  name: string
  operationCount: number
  relativePercent: number
}

export type DashboardSummary = {
  kpis: DashboardKpis
  monthlyRevenue: MonthlyRevenue[]
  equipmentActivity: EquipmentActivity[]
}

export function getDashboardSummary() {
  return apiRequest<DashboardSummary>("/api/v1/dashboard/summary")
}
