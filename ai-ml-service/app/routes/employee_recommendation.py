
from fastapi import APIRouter, HTTPException
from pydantic import BaseModel, Field

from app.services.employee_recommendation_service import (
    get_employee_recommendations
)

router = APIRouter(
    prefix="/api/employee-recommendation",
    tags=["Employee Task Recommendation"]
)


class RecommendationInput(BaseModel):
    required_skills: list[str] = Field(min_length=1)


@router.post("/recommend")
def recommend_employees(data: RecommendationInput):

    try:
        required_skills = [
            skill.strip()
            for skill in data.required_skills
            if skill.strip()
        ]

        if not required_skills:
            raise HTTPException(
                status_code=400,
                detail="At least one skill is required."
            )

        recommendations = get_employee_recommendations(
            required_skills
        )

        if not recommendations:
            return {
                "status": "success",
                "message": "No employees found.",
                "recommendations": []
            }

        return {
            "status": "success",
            "total_employees": len(recommendations),
            "required_skills": required_skills,
            "recommendations": recommendations
        }

    except HTTPException:
        raise

    except Exception as error:
        raise HTTPException(
            status_code=500,
            detail=str(error)
        )
