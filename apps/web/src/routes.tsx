import { createBrowserRouter } from "react-router";
import { LoginEntryPage } from "@/features/auth/components/LoginEntryPage";
import { BootstrapGate } from "@/features/users/components/BootstrapGate";
import { OwnerBootstrapPage } from "@/features/users/components/OwnerBootstrapPage";

const page = (name: string) => <div>{name}</div>;

export const router = createBrowserRouter([
  {
    path: "/",
    element: <BootstrapGate>{page("Dashboard")}</BootstrapGate>,
  },
  { path: "/setup", element: <OwnerBootstrapPage /> },
  { path: "/login", element: <LoginEntryPage /> },
  { path: "/unlock", element: page("Unlock sesi") },
  { path: "/users", element: page("User") },
  { path: "/master", element: page("Master") },
  { path: "/products", element: page("Product") },
  { path: "/sales", element: page("Sales") },
  { path: "/purchasing", element: page("Purchasing") },
  { path: "/inventory", element: page("Inventory") },
  { path: "/credit", element: page("Credit") },
  { path: "/finance", element: page("Finance") },
  { path: "/operations", element: page("Operations") },
  { path: "/reporting", element: page("Reporting") },
  { path: "/sync", element: page("Sync") },
  { path: "/audit", element: page("Audit") },
  { path: "/notifications", element: page("Notifications") },
  { path: "/settings", element: page("Settings") },
  { path: "*", element: page("Halaman tidak ditemukan") },
]);
