import { createBrowserRouter } from "react-router";

const page = (name: string) => <div>{name}</div>;

export const router = createBrowserRouter([
  {
    path: "/",
    element: page("Dashboard"),
  },
  { path: "/login", element: page("Authentication") },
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
