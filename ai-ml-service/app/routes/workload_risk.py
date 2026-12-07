
from fastapi import APIRouter, HTTPException

from app.services.workload_risk_service import analyze_workload_risk

router = APIRouter(
    prefix="/api/workload",
    tags=["Workload Risk Analysis"]
)


@router.get("/risk")
def get_workload_risk():
    try:
        results = analyze_workload_risk()

        return {
            "status": "success",
            "total_employees": len(results),
            "data": results
        }

    except Exception as e:
        raise HTTPException(
            status_code=500,
            detail=str(e)
        )
