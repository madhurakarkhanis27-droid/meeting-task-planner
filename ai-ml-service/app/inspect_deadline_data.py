
from app.database import get_db_connection


def inspect_deadline_data():
    connection = get_db_connection()

    try:
        with connection.cursor() as cursor:
            cursor.execute("""
                SELECT
                    id, priority, status, deadline,
                    created_at, updated_at, progress,
                    project_id, department
                FROM tasks
                ORDER BY id
            """)

            tasks = cursor.fetchall()

            print("\n========== TASK DEADLINE DATA ==========\n")
            print("Total tasks:", len(tasks))

            for task in tasks:
                print(task)

            cursor.execute("""
                SELECT status, COUNT(*) AS total
                FROM tasks
                GROUP BY status
            """)

            print("\n========== TASK STATUS DISTRIBUTION ==========\n")

            for row in cursor.fetchall():
                print(row)

    finally:
        connection.close()


if __name__ == "__main__":
    inspect_deadline_data()
