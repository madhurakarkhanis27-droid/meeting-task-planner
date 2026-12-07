
import pandas as pd
from app.database import get_db_connection


def inspect_project_risk_data():

    connection = get_db_connection()

    try:
        query = """
            SELECT
                p.id AS project_id,
                p.name AS project_name,
                p.priority AS project_priority,
                p.status AS project_status,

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

            GROUP BY
                p.id,
                p.name,
                p.priority,
                p.status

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
            df["average_delay_days"],
            errors="coerce"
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
                df[column],
                errors="coerce"
            )

        print("\n========== PROJECT RISK DATA ==========")
        print("Total projects:", len(df))

        print("\nProject risk dataset:")
        print(df.to_string(index=False))

        print("\nMissing values:")
        print(df.isnull().sum())

        print("\nData types:")
        print(df.dtypes)

    finally:
        connection.close()


if __name__ == "__main__":
    inspect_project_risk_data()
