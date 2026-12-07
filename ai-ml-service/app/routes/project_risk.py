
from fastapi import APIRouter, HTTPException
from pydantic import BaseModel, Field
import joblib
import pandas as pd
import os

from app.services.project_risk_service import train_project_risk_model

router = APIRouter(
    prefix="/api/project-risk",
    tags=["Project Risk Prediction"]
)

MODEL_PATH = "app/models/project_risk_model.pkl"


class ProjectRiskInput(BaseModel):
    project_priority: str
    total_tasks: int = Field(ge=0)
    completed_tasks: int = Field(ge=0)
    in_progress_tasks: int = Field(ge=0)
    pending_tasks: int = Field(ge=0)
    overdue_tasks: int = Field(ge=0)
    average_progress: float = Field(ge=0, le=100)
    average_delay_days: float
    has_delay_history: int = Field(ge=0, le=1)


@router.post("/train")
def train_model():
    try:
        return train_project_risk_model()
    except Exception as error:
        raise HTTPException(status_code=500, detail=str(error))


@router.post("/predict")
def predict_project_risk(data: ProjectRiskInput):

    try:
        if not os.path.exists(MODEL_PATH):
            raise HTTPException(
                status_code=404,
                detail="Model not found. Train the model first."
            )

        model = joblib.load(MODEL_PATH)

        input_data = pd.DataFrame([data.model_dump()])

        prediction = model.predict(input_data)[0]

        return {
            "status": "success",
            "project_risk": prediction,
            "message": f"Predicted project risk: {prediction}",
            "note": "Demonstration prediction based on illustrative training labels."
        }

    except HTTPException:
        raise

    except Exception as error:
        raise HTTPException(status_code=500, detail=str(error))
