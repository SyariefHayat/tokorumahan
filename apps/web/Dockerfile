FROM node:22-alpine AS base
WORKDIR /workspace/apps/web
RUN corepack enable && corepack prepare pnpm@12.29.0 --activate

FROM base AS dependencies
COPY apps/web/package.json apps/web/pnpm-lock.yaml apps/web/pnpm-workspace.yaml ./
RUN pnpm install --frozen-lockfile

FROM dependencies AS development
COPY apps/web/ ./
COPY contracts/ /workspace/contracts/
RUN pnpm gen:api
EXPOSE 5173
CMD ["pnpm", "dev", "--host", "0.0.0.0"]

FROM development AS build
RUN pnpm build

FROM nginx:alpine AS production
COPY --from=build /workspace/apps/web/dist/ /usr/share/nginx/html/
COPY infra/nginx/default.conf /etc/nginx/conf.d/default.conf
EXPOSE 80
