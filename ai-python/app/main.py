from fastapi import FastAPI

app = FastAPI(title="OrderTriage AI Service")


@app.get("/health")
def health() -> dict[str, str]:
    return {"status": "UP"}
