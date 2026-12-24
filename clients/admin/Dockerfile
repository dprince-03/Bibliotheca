# syntax=docker/dockerfile:1
# Build from clients/ so the shared design-system package is in the context:
#   docker build -f admin/Dockerfile -t bibliotheca/admin:dev .
FROM node:24-alpine AS build
WORKDIR /src
COPY shared ./shared
COPY admin/package.json admin/package-lock.json ./admin/
RUN cd admin && npm ci --ignore-scripts
COPY admin ./admin
ENV NEXT_TELEMETRY_DISABLED=1
RUN cd admin && npm run build

FROM node:24-alpine AS runtime
WORKDIR /app
ENV NODE_ENV=production NEXT_TELEMETRY_DISABLED=1 PORT=3000 HOSTNAME=0.0.0.0
COPY --from=build --chown=node:node /src/admin/.next/standalone ./
COPY --from=build --chown=node:node /src/admin/.next/static ./admin/.next/static
USER node
EXPOSE 3000
CMD ["node", "admin/server.js"]
