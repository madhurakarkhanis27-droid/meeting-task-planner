
from app.database import get_db_connection


def get_employee_workload():
    connection = None

    try:
        connection = get_db_connection()

        with connection.cursor() as cursor:
            cursor.execute("""
                SELECT
                    e.user_id,

                    COUNT(tau.id) AS total_assignments,

                    SUM(
                        CASE
                            WHEN tau.status = 'PENDING'
                            THEN 1 ELSE 0
                        END
                    ) AS pending_assignments,

                    SUM(
                        CASE
                            WHEN tau.status = 'IN_PROGRESS'
                            THEN 1 ELSE 0
                        END
                    ) AS in_progress_assignments,

                    SUM(
                        CASE
                            WHEN tau.status IN ('COMPLETED', 'CLOSED')
                            THEN 1 ELSE 0
                        END
                    ) AS completed_assignments,

                    SUM(
                        CASE
                            WHEN t.deadline < CURDATE()
                            AND tau.status NOT IN ('COMPLETED', 'CLOSED')
                            THEN 1 ELSE 0
                        END
                    ) AS overdue_assignments

                FROM employees e

                LEFT JOIN task_user_assignments tau
                    ON e.user_id = tau.user_id

                LEFT JOIN tasks t
                    ON tau.task_id = t.id

                GROUP BY e.user_id

                ORDER BY e.user_id
            """)

            employees = cursor.fetchall()

            results = []

            for employee in employees:

                pending = employee["pending_assignments"] or 0
                in_progress = employee["in_progress_assignments"] or 0
                completed = employee["completed_assignments"] or 0
                overdue = employee["overdue_assignments"] or 0

                active_work = pending + in_progress

                if active_work == 0:
                    workload_level = "NO_ACTIVE_WORK"
                elif active_work <= 2:
                    workload_level = "LIGHT"
                elif active_work <= 4:
                    workload_level = "MODERATE"
                else:
                    workload_level = "HIGH"

                results.append({
                    "user_id": employee["user_id"],
                    "total_assignments": employee["total_assignments"],
                    "pending_assignments": pending,
                    "in_progress_assignments": in_progress,
                    "completed_assignments": completed,
                    "overdue_assignments": overdue,
                    "active_work": active_work,
                    "workload_level": workload_level
                })

            return results

    finally:
        if connection:
            connection.close()
