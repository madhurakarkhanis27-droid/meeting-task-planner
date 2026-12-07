
from app.database import get_db_connection

try:
    connection = get_db_connection()

    print("MySQL connection successful!")

    with connection.cursor() as cursor:
        cursor.execute("SHOW TABLES")
        tables = cursor.fetchall()

        print("\nTables in meeting_task_planner_db1:")

        for table in tables:
            print(list(table.values())[0])

    connection.close()

except Exception as e:
    print("Database connection failed:", e)
