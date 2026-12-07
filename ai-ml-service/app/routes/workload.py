
from fastapi import APIRouter, HTTPException
from app.services.workload_service import get_employee_workload

router = APIRouter(
    prefix="/api/workload",
    tags=["Employee Workload"]
)


@router.get("/employees")
def employee_workload():

    try:
        results = get_employee_workload()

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
