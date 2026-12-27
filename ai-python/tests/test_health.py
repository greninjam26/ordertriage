from fastapi.testclient import TestClient

from app.main import app

client = TestClient(app)


def test_health_works_without_a_login():
    response = client.get("/health")

    assert response.status_code == 200
    assert response.json() == {"status": "UP"}
