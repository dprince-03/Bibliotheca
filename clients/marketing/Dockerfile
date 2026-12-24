# syntax=docker/dockerfile:1
# Build from clients/ so the shared design-system package is in the context:
#   docker build -f marketing/Dockerfile -t bibliotheca/marketing:dev .
FROM node:24-alpine AS build
WORKDIR /src
COPY shared ./shared
COPY marketing/package.json marketing/package-lock.json ./marketing/
RUN cd marketing && npm ci --ignore-scripts
COPY marketing ./marketing
ENV NEXT_TELEMETRY_DISABLED=1
RUN cd marketing && npm run build

FROM node:24-alpine AS runtime
WORKDIR /app
ENV NODE_ENV=production NEXT_TELEMETRY_DISABLED=1 PORT=3000 HOSTNAME=0.0.0.0
COPY --from=build --chown=node:node /src/marketing/.next/standalone ./
COPY --from=build --chown=node:node /src/marketing/.next/static ./marketing/.next/static
USER node
EXPOSE 3000
CMD ["node", "marketing/server.js"]
