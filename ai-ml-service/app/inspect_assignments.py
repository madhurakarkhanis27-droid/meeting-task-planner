
from app.database import get_db_connection

connection = None

try:
    connection = get_db_connection()

    with connection.cursor() as cursor:

        print("\n========== ASSIGNMENT TABLE STRUCTURE ==========\n")

        cursor.execute("SHOW COLUMNS FROM task_user_assignments")

        columns = cursor.fetchall()

        for column in columns:
            print(
                column["Field"],
                "| Type:", column["Type"],
                "| Nullable:", column["Null"]
            )

        print("\n========== TOTAL ASSIGNMENTS ==========\n")

        cursor.execute(
            "SELECT COUNT(*) AS total FROM task_user_assignments"
        )

        print("Total assignments:", cursor.fetchone()["total"])

        print("\n========== ASSIGNMENT STATUS DISTRIBUTION ==========\n")

        cursor.execute("""
            SELECT status, COUNT(*) AS total
            FROM task_user_assignments
            GROUP BY status
        """)

        for row in cursor.fetchall():
            print(row["status"], ":", row["total"])

except Exception as e:
    print("Error:", e)

finally:
    if connection:
        connection.close()
