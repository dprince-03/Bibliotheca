# syntax=docker/dockerfile:1
# Pin the image tags (and digests in CI) you test with.
FROM ghcr.io/astral-sh/uv:python3.13-bookworm-slim AS build
WORKDIR /app
COPY pyproject.toml uv.lock ./
RUN uv sync --locked --no-dev --no-install-project
COPY app ./app

FROM python:3.13-slim-bookworm AS runtime
WORKDIR /app
RUN useradd --system --uid 10001 app
COPY --from=build /app/.venv /app/.venv
COPY --from=build /app/app ./app
ENV PATH="/app/.venv/bin:$PATH"
USER 10001
EXPOSE 8080
CMD ["uvicorn", "app.main:app", "--host", "0.0.0.0", "--port", "8080"]
