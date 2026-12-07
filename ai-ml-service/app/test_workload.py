
from app.services.workload_service import get_employee_workload

try:
    results = get_employee_workload()

    print("\n========== EMPLOYEE WORKLOAD ANALYSIS ==========\n")

    for employee in results:
        print(employee)

except Exception as e:
    print("Workload analysis failed:", e)
