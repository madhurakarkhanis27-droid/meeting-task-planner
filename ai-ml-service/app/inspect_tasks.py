
from app.database import get_db_connection

connection = None

try:
    connection = get_db_connection()

    with connection.cursor() as cursor:

        print("\n========== TASK TABLE STRUCTURE ==========\n")

        cursor.execute("SHOW COLUMNS FROM tasks")
        columns = cursor.fetchall()

        for column in columns:
            print(
                column["Field"],
                "| Type:", column["Type"],
                "| Nullable:", column["Null"]
            )

        print("\n========== TOTAL TASKS ==========\n")

        cursor.execute("SELECT COUNT(*) AS total FROM tasks")
        result = cursor.fetchone()
        print("Total tasks:", result["total"])

        print("\n========== TASK STATUS DISTRIBUTION ==========\n")

        cursor.execute("""
            SELECT status, COUNT(*) AS total
            FROM tasks
            GROUP BY status
        """)

        statuses = cursor.fetchall()

        for status in statuses:
            print(status["status"], ":", status["total"])

except Exception as e:
    print("Error:", e)

finally:
    if connection:
        connection.close()
