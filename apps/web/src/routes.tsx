import { createBrowserRouter } from "react-router";
import { LoginEntryPage } from "@/features/auth/components/LoginEntryPage";
import { RequireAuth } from "@/features/auth/components/RequireAuth";
import { UnlockSessionPage } from "@/features/auth/components/UnlockSessionPage";
import { CreditPage } from "@/features/credit/components/CreditPage";
import { FinancePage } from "@/features/finance/components/FinancePage";
import { InventoryPage } from "@/features/inventory/components/InventoryPage";
import { MasterPage } from "@/features/master/components/MasterPage";
import { OperationsPage } from "@/features/operations/components/OperationsPage";
import { ProductsPage } from "@/features/products/components/ProductsPage";
import { PurchasingPage } from "@/features/purchasing/components/PurchasingPage";
import { SalesPage } from "@/features/sales/components/SalesPage";
import { OwnerBootstrapPage } from "@/features/users/components/OwnerBootstrapPage";

const page = (name: string) => <div>{name}</div>;

export const router = createBrowserRouter([
  {
    path: "/",
    element: <RequireAuth>{page("Dashboard")}</RequireAuth>,
  },
  { path: "/setup", element: <OwnerBootstrapPage /> },
  { path: "/login", element: <LoginEntryPage /> },
  { path: "/unlock", element: <UnlockSessionPage /> },
  { path: "/users", element: page("User") },
  {
    path: "/master",
    element: (
      <RequireAuth>
        <MasterPage />
      </RequireAuth>
    ),
  },
  {
    path: "/products",
    element: (
      <RequireAuth>
        <ProductsPage />
      </RequireAuth>
    ),
  },
  {
    path: "/sales",
    element: (
      <RequireAuth>
        <SalesPage />
      </RequireAuth>
    ),
  },
  {
    path: "/purchasing",
    element: (
      <RequireAuth>
        <PurchasingPage />
      </RequireAuth>
    ),
  },
  {
    path: "/inventory",
    element: (
      <RequireAuth>
        <InventoryPage />
      </RequireAuth>
    ),
  },
  {
    path: "/credit",
    element: (
      <RequireAuth>
        <CreditPage />
      </RequireAuth>
    ),
  },
  {
    path: "/finance",
    element: (
      <RequireAuth>
        <FinancePage />
      </RequireAuth>
    ),
  },
  {
    path: "/operations",
    element: (
      <RequireAuth>
        <OperationsPage />
      </RequireAuth>
    ),
  },
  { path: "/reporting", element: page("Reporting") },
  { path: "/sync", element: page("Sync") },
  { path: "/audit", element: page("Audit") },
  { path: "/notifications", element: page("Notifications") },
  { path: "/settings", element: page("Settings") },
  { path: "*", element: page("Halaman tidak ditemukan") },
]);
