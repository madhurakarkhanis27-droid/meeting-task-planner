
import os
import joblib
import pandas as pd

from sklearn.compose import ColumnTransformer
from sklearn.preprocessing import OneHotEncoder
from sklearn.pipeline import Pipeline
from sklearn.ensemble import RandomForestClassifier

from app.database import get_db_connection


MODEL_PATH = "app/models/project_risk_model.pkl"


def get_project_risk_data():
    connection = get_db_connection()

    try:
        query = """
            SELECT
                p.id AS project_id,
                p.priority AS project_priority,

                COUNT(t.id) AS total_tasks,

                SUM(CASE WHEN t.status = 'COMPLETED'
                    THEN 1 ELSE 0 END) AS completed_tasks,

                SUM(CASE WHEN t.status = 'IN_PROGRESS'
                    THEN 1 ELSE 0 END) AS in_progress_tasks,

                SUM(CASE WHEN t.status = 'PENDING'
                    THEN 1 ELSE 0 END) AS pending_tasks,

                SUM(CASE WHEN t.status = 'OVERDUE'
                    THEN 1 ELSE 0 END) AS overdue_tasks,

                ROUND(AVG(t.progress), 2) AS average_progress,

                ROUND(AVG(
                    CASE
                        WHEN t.status = 'COMPLETED'
                        AND t.actual_completion_date IS NOT NULL
                        THEN DATEDIFF(
                            t.actual_completion_date,
                            t.deadline
                        )
                        ELSE NULL
                    END
                ), 2) AS average_delay_days

            FROM projects p
            LEFT JOIN tasks t ON t.project_id = p.id

            GROUP BY p.id, p.priority
            ORDER BY p.id
        """

        with connection.cursor() as cursor:
            cursor.execute(query)
            rows = cursor.fetchall()

        df = pd.DataFrame(rows)

        df["has_delay_history"] = (
            df["average_delay_days"].notna().astype(int)
        )

        df["average_delay_days"] = pd.to_numeric(
            df["average_delay_days"], errors="coerce"
        ).fillna(0)

        numeric_columns = [
            "total_tasks",
            "completed_tasks",
            "in_progress_tasks",
            "pending_tasks",
            "overdue_tasks",
            "average_progress",
            "average_delay_days"
        ]

        for column in numeric_columns:
            df[column] = pd.to_numeric(
                df[column], errors="coerce"
            ).fillna(0)

        return df

    finally:
        connection.close()


def assign_demo_risk_labels(df):
    """
    Creates illustrative labels using simple rules.
    These are demonstration labels, not actual historical risk labels.
    """

    risk_labels = []

    for _, row in df.iterrows():

        total_tasks = row["total_tasks"]

        overdue_ratio = (
            row["overdue_tasks"] / total_tasks
            if total_tasks > 0 else 0
        )

        average_delay = row["average_delay_days"]

        if overdue_ratio >= 0.20 or average_delay >= 0.80:
            risk = "HIGH"

        elif overdue_ratio > 0 or average_delay > 0.30:
            risk = "MEDIUM"

        else:
            risk = "LOW"

        risk_labels.append(risk)

    df["risk_level"] = risk_labels

    return df


def train_project_risk_model():

    print("\n========== PROJECT RISK MODEL TRAINING ==========")

    df = get_project_risk_data()

    if df.empty:
        raise ValueError("No project data available for training.")

    df = assign_demo_risk_labels(df)

    print("\nProject risk training data:")
    print(df.to_string(index=False))

    categorical_features = [
        "project_priority"
    ]

    numerical_features = [
        "total_tasks",
        "completed_tasks",
        "in_progress_tasks",
        "pending_tasks",
        "overdue_tasks",
        "average_progress",
        "average_delay_days",
        "has_delay_history"
    ]

    features = categorical_features + numerical_features

    X = df[features]
    y = df["risk_level"]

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

    model = Pipeline(
        steps=[
            ("preprocessor", preprocessor),
            (
                "classifier",
                RandomForestClassifier(
                    n_estimators=100,
                    random_state=42,
                    class_weight="balanced"
                )
            )
        ]
    )

    model.fit(X, y)

    os.makedirs("app/models", exist_ok=True)

    joblib.dump(model, MODEL_PATH)

    print("\nRisk label distribution:")
    print(y.value_counts())

    print("\nModel saved successfully at:", MODEL_PATH)

    return {
        "status": "success",
        "message": "Project risk model trained successfully.",
        "total_projects": len(df),
        "risk_label_distribution": y.value_counts().to_dict(),
        "model_path": MODEL_PATH,
        "note": (
            "This is a learning demonstration. Risk labels are "
            "generated using illustrative rules, not verified "
            "historical risk outcomes."
        )
    }
