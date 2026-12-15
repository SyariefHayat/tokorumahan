import { defineConfig } from "orval";

const input = {
  target: "../../contracts/openapi.yaml",
  parserOptions: {
    externalRefs: {
      allow: [
        "./paths/auth.yaml",
        "./paths/users.yaml",
        "./paths/catalog.yaml",
        "./paths/inventory.yaml",
        "./paths/purchasing.yaml",
        "./paths/credit.yaml",
        "./paths/sales.yaml",
        "./paths/finance.yaml",
        "./paths/operations.yaml",
        "./paths/reporting.yaml",
        "./paths/sync.yaml",
        "./paths/audit.yaml",
        "./paths/notifications.yaml",
        "./paths/settings.yaml",
        "./paths/system.yaml",
        "./schemas/audit.yaml",
        "./schemas/catalog.yaml",
        "./schemas/common.yaml",
        "./schemas/credit.yaml",
        "./schemas/finance.yaml",
        "./schemas/inventory.yaml",
        "./schemas/notifications.yaml",
        "./schemas/operations.yaml",
        "./schemas/purchasing.yaml",
        "./schemas/reporting.yaml",
        "./schemas/sales.yaml",
        "./schemas/settings.yaml",
        "./schemas/sync.yaml",
        "./schemas/users.yaml",
      ],
    },
  },
};

export default defineConfig({
  client: {
    input,
    output: {
      mode: "tags-split",
      target: "src/shared/api/generated/client",
      client: "react-query",
      baseUrl: "/api/v1",
    },
  },
  zod: {
    input,
    output: {
      mode: "tags-split",
      target: "src/shared/api/generated/zod",
      client: "zod",
    },
  },
});
