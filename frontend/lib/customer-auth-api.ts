import { apiRequest } from "@/lib/api"

export type CustomerProfile = {
  id: string
  clientId: string
  displayName: string
  email: string
  expiresAt: string
}

export type CustomerRegistration = {
  displayName: string
  email: string
  phone: string
  documentNumber: string
  password: string
}

export const customerAuthApi = {
  register: (body: CustomerRegistration) =>
    apiRequest<CustomerProfile>("/api/v1/customer/auth/register", {
      method: "POST",
      body: JSON.stringify(body),
    }),
  login: (email: string, password: string) =>
    apiRequest<CustomerProfile>("/api/v1/customer/auth/login", {
      method: "POST",
      body: JSON.stringify({ email, password }),
    }),
  me: () => apiRequest<CustomerProfile>("/api/v1/customer/auth/me"),
  logout: () =>
    apiRequest<void>("/api/v1/customer/auth/logout", { method: "POST" }),
}
