
import os
import joblib
import pandas as pd

from sklearn.compose import ColumnTransformer
from sklearn.preprocessing import OneHotEncoder
from sklearn.ensemble import RandomForestRegressor
from sklearn.pipeline import Pipeline
from sklearn.model_selection import train_test_split
from sklearn.metrics import mean_absolute_error

from app.database import get_db_connection


MODEL_DIR = "app/models"
MODEL_PATH = os.path.join(
    MODEL_DIR,
    "deadline_prediction_model.pkl"
)


def train_deadline_model():

    # Connect to MySQL
    connection = get_db_connection()

    try:
        query = """
            SELECT
                t.priority AS task_priority,
                t.department,
                p.priority AS project_priority,

                DATEDIFF(
                    t.deadline,
                    DATE(t.created_at)
                ) AS planned_duration_days,

                DATEDIFF(
                    t.actual_completion_date,
                    DATE(t.created_at)
                ) AS actual_duration_days

            FROM tasks t

            JOIN projects p
                ON p.id = t.project_id

            WHERE t.status = 'COMPLETED'
              AND t.actual_completion_date IS NOT NULL
              AND t.project_id BETWEEN 4 AND 8
        """

        # Fetch records using PyMySQL cursor
        with connection.cursor() as cursor:
            cursor.execute(query)
            rows = cursor.fetchall()

        # Convert database records into DataFrame
        df = pd.DataFrame(rows)

    finally:
        connection.close()

    # Check whether data was retrieved
    print("\n========== DEADLINE TRAINING DATA ==========")

    print("Total records:", len(df))
    print("Columns:", df.columns.tolist())

    print("\nData types:")
    print(df.dtypes)

    print("\nFirst 10 records:")
    print(df.head(10).to_string())

    if len(df) < 10:
        raise ValueError(
            "Not enough historical task records to train the model."
        )

    # Convert duration columns into numeric values
    df["planned_duration_days"] = pd.to_numeric(
        df["planned_duration_days"],
        errors="coerce"
    )

    df["actual_duration_days"] = pd.to_numeric(
        df["actual_duration_days"],
        errors="coerce"
    )

    # Remove records with missing values
    df = df.dropna()

    print("\nRecords available after cleaning:", len(df))

    if len(df) < 10:
        raise ValueError(
            "Not enough valid records after cleaning the dataset."
        )

    # Input features
    X = df[
        [
            "task_priority",
            "department",
            "project_priority",
            "planned_duration_days"
        ]
    ]

    # Target variable
    y = df["actual_duration_days"]

    # Categorical features
    categorical_features = [
        "task_priority",
        "department",
        "project_priority"
    ]

    # Numerical features
    numerical_features = [
        "planned_duration_days"
    ]

    # Preprocessing
    preprocessor = ColumnTransformer(
        transformers=[
            (
                "categorical",
                OneHotEncoder(handle_unknown="ignore"),
                categorical_features
            ),
            (
                "numerical",
                "passthrough",
                numerical_features
            )
        ]
    )

    # Random Forest Regression model
    model = Pipeline(
        steps=[
            ("preprocessor", preprocessor),
            (
                "regressor",
                RandomForestRegressor(
                    n_estimators=100,
                    random_state=42
                )
            )
        ]
    )

    # Split dataset into training and testing sets
    X_train, X_test, y_train, y_test = train_test_split(
        X,
        y,
        test_size=0.2,
        random_state=42
    )

    # Train model
    model.fit(X_train, y_train)

    # Predict test data
    predictions = model.predict(X_test)

    # Evaluate model
    mae = mean_absolute_error(
        y_test,
        predictions
    )

    # Save trained model
    os.makedirs(MODEL_DIR, exist_ok=True)

    joblib.dump(model, MODEL_PATH)

    return {
        "status": "success",
        "message": "Deadline prediction model trained successfully",
        "total_records": len(df),
        "training_records": len(X_train),
        "testing_records": len(X_test),
        "mean_absolute_error_days": round(float(mae), 2),
        "model_path": MODEL_PATH
    }
