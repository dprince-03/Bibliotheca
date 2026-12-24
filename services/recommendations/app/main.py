"""HTTP entry point. For now it only serves the probes Kubernetes uses."""

from fastapi import FastAPI, Response

app = FastAPI(title="recommendations", docs_url=None, redoc_url=None)


@app.get("/healthz")
def healthz() -> Response:
    """Liveness: the process is up."""
    return Response(status_code=200)


@app.get("/readyz")
def readyz() -> Response:
    """Readiness: add checks for the database and brokers once they are used."""
    return Response(status_code=200)
