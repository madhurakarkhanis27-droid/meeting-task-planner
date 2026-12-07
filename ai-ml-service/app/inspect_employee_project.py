
from app.database import get_db_connection

connection = None

try:
    connection = get_db_connection()

    with connection.cursor() as cursor:

        for table in ["employees", "projects", "project_members", "employee_skills"]:

            print(f"\n========== {table.upper()} ==========")

            cursor.execute(f"SHOW COLUMNS FROM {table}")

            for column in cursor.fetchall():
                print(column["Field"], "|", column["Type"])

            cursor.execute(f"SELECT COUNT(*) AS total FROM {table}")

            print("Total records:", cursor.fetchone()["total"])

except Exception as e:
    print("Error:", e)

finally:
    if connection:
        connection.close()
