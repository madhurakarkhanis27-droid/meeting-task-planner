
from app.services.workload_service import get_employee_workload


def analyze_workload_risk():
    employees = get_employee_workload()
    results = []

    for employee in employees:
        active = employee["active_work"]
        pending = employee["pending_assignments"]
        overdue = employee["overdue_assignments"]

        risk_score = 0

        # Active workload contribution
        if active >= 5:
            risk_score += 40
        elif active >= 3:
            risk_score += 25
        elif active >= 1:
            risk_score += 10

        # Pending work contribution
        if pending >= 3:
            risk_score += 25
        elif pending >= 1:
            risk_score += 10

        # Overdue work contribution
        if overdue >= 3:
            risk_score += 35
        elif overdue >= 1:
            risk_score += 20

        risk_score = min(risk_score, 100)

        if risk_score >= 70:
            risk_level = "HIGH"
        elif risk_score >= 35:
            risk_level = "MEDIUM"
        else:
            risk_level = "LOW"

        results.append({
            "user_id": employee["user_id"],
            "active_work": active,
            "pending_assignments": pending,
            "overdue_assignments": overdue,
            "risk_score": risk_score,
            "risk_level": risk_level
        })

    return results
