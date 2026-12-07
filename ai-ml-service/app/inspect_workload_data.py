
from app.database import get_db_connection

connection = None

try:
    connection = get_db_connection()

    with connection.cursor() as cursor:

        print("\n========== EMPLOYEE ASSIGNMENT SUMMARY ==========\n")

        cursor.execute("""
            SELECT
                e.user_id,
                COUNT(tau.id) AS total_assignments,
                SUM(CASE WHEN tau.status = 'COMPLETED' THEN 1 ELSE 0 END) AS completed,
                SUM(CASE WHEN tau.status = 'PENDING' THEN 1 ELSE 0 END) AS pending,
                SUM(CASE WHEN tau.status = 'IN_PROGRESS' THEN 1 ELSE 0 END) AS in_progress
            FROM employees e
            LEFT JOIN task_user_assignments tau
                ON e.user_id = tau.user_id
            GROUP BY e.user_id
            ORDER BY total_assignments DESC
        """)

        for row in cursor.fetchall():
            print(row)

        print("\n========== ASSIGNMENT AND TASK DETAILS ==========\n")

        cursor.execute("""
            SELECT
                tau.task_id,
                tau.user_id,
                tau.status AS assignment_status,
                tau.progress,
                tau.created_at AS assignment_created_at,
                tau.updated_at AS assignment_updated_at,
                t.deadline,
                t.status AS task_status,
                t.priority,
                t.project_id
            FROM task_user_assignments tau
            JOIN tasks t ON tau.task_id = t.id
            ORDER BY tau.task_id, tau.user_id
        """)

        for row in cursor.fetchall():
            print(row)

except Exception as e:
    print("Error:", e)

finally:
    if connection:
        connection.close()
