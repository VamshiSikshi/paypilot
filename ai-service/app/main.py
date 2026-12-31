from fastapi import FastAPI
from pydantic import BaseModel, Field
from decimal import Decimal

app = FastAPI(
    title="PayPilot AI Service",
    description="AI and agent service for PayPilot",
    version="1.0.0",
)


@app.get("/api/v1/health")
def health():
    return {
        "service": "paypilot-ai",
        "status": "UP",
        "version": "v1",
    }


class AnalyticsMetrics(BaseModel):
    totalPayments: int = Field(ge=0)
    capturedPayments: int = Field(ge=0)
    failedPayments: int = Field(ge=0)
    capturedVolumeInr: Decimal = Field(ge=0)
    completedSyncs: int = Field(ge=0)
    failedSyncs: int = Field(ge=0)


@app.post("/api/v1/analytics/summary")
def analytics_summary(metrics: AnalyticsMetrics):
    if metrics.totalPayments == 0:
        payment_note = "No payments have been synchronized yet."
    else:
        payment_note = (
            f"Of {metrics.totalPayments} payments, {metrics.capturedPayments} were captured "
            f"and {metrics.failedPayments} failed. Captured volume is INR "
            f"{metrics.capturedVolumeInr:.2f}."
        )

    sync_note = (
        f"{metrics.completedSyncs} syncs completed and {metrics.failedSyncs} failed."
    )
    return {"summary": f"{payment_note} {sync_note}"}
