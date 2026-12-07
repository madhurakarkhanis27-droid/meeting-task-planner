
from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware

from app.routes.workload import router as workload_router
from app.routes.workload_risk import router as workload_risk_router
from app.routes.deadline_prediction import router as deadline_prediction_router
from app.routes.project_risk import router as project_risk_router
from app.routes.employee_recommendation import (
    router as employee_recommendation_router
)
app = FastAPI(
    title="Meeting and Task Planner - AI/ML Service",
    description="AI and Machine Learning services for employee task assignment, workload analysis, deadline prediction and project risk prediction.",
    version="1.0.0"
)

app.include_router(workload_router)
app.include_router(workload_risk_router)
app.include_router(deadline_prediction_router)
app.include_router(project_risk_router)
app.include_router(employee_recommendation_router)
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)


@app.get("/")
def home():
    return {
        "message": "Meeting and Task Planner AI/ML Service is running",
        "status": "success",
        "version": "1.0.0"
    }


@app.get("/health")
def health_check():
    return {
        "status": "healthy",
        "service": "AI/ML Service"
    }
