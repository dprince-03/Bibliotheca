from fastapi.testclient import TestClient

from app.main import app


def test_answers_liveness_and_readiness() -> None:
    client = TestClient(app)
    assert client.get("/healthz").status_code == 200
    assert client.get("/readyz").status_code == 200
