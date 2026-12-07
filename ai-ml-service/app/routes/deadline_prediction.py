                                                                         
from fastapi import APIRouter, HTTPException                             
from pydantic import BaseModel, Field                                    
import joblib                                                            
import pandas as pd                                                      
import os                                                                
                                                                         
from app.services.deadline_prediction_service import train_deadline_model
                                                                         
                                                                         
router = APIRouter(                                                      
    prefix="/api/deadline",                                              
    tags=["Deadline Prediction"]                                         
)                                                                        
                                                                         
                                                                         
MODEL_PATH = "app/models/deadline_prediction_model.pkl"                  
                                                                         
                                                                         
class DeadlinePredictionInput(BaseModel):                                
                                                                         
    task_priority: str                                                   
    department: str                                                      
    project_priority: str                                                
    planned_duration_days: int = Field(gt=0)                             
                                                                         
                                                                         
@router.post("/train")                                                   
def train_model():                                                       
                                                                         
    try:                                                                 
        return train_deadline_model()                                    
                                                                         
    except Exception as e:                                               
        raise HTTPException(                                             
            status_code=500,                                             
            detail=str(e)                                                
        )                                                                
                                                                         
                                                                         
@router.post("/predict")                                                 
def predict_deadline(data: DeadlinePredictionInput):                     
                                                                         
    try:                                                                 
                                                                         
        if not os.path.exists(MODEL_PATH):                               
            raise HTTPException(                                         
                status_code=400,                                         
                detail="Model not trained. Please train the model first."
            )                                                            
                                                                         
        model = joblib.load(MODEL_PATH)                                  
                                                                         
        input_data = pd.DataFrame([{                                     
            "task_priority": data.task_priority,                         
            "department": data.department,                               
            "project_priority": data.project_priority,                   
            "planned_duration_days": data.planned_duration_days          
        }])                                                              
                                                                         
        prediction = model.predict(input_data)[0]                        
                                                                         
        return {                                                         
            "status": "success",                                         
            "message": "Deadline predicted successfully",                
            "predicted_completion_days": round(float(prediction), 2),    
            "planned_duration_days": data.planned_duration_days          
        }                                                                
                                                                         
    except HTTPException:                                                
        raise                                                            
                                                                         
    except Exception as e:                                               
        raise HTTPException(                                             
            status_code=500,                                             
            detail=str(e)                                                
        )                                                                
                                                                         