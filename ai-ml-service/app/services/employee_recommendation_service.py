
import pandas as pd

from app.database import get_db_connection


def get_employee_recommendations(required_skills):

    connection = get_db_connection()

    try:
        query = """
            SELECT
                u.id AS user_id,
                u.name AS employee_name,
                s.name AS skill_name,
                es.proficiency_level,
                es.years_of_experience,

                COALESCE(workload.active_tasks, 0) AS active_tasks,
                COALESCE(workload.overdue_tasks, 0) AS overdue_tasks,
                COALESCE(workload.completed_tasks, 0) AS completed_tasks

            FROM users u

            JOIN employees e
                ON e.user_id = u.id

            LEFT JOIN employee_skills es
                ON es.employee_id = e.id

            LEFT JOIN skills s
                ON s.id = es.skill_id

            LEFT JOIN (
                SELECT
                    user_id,

                    COUNT(
                        CASE
                            WHEN status IN (
                                'PENDING',
                                'IN_PROGRESS',
                                'OVERDUE'
                            )
                            THEN id
                        END
                    ) AS active_tasks,

                    COUNT(
                        CASE
                            WHEN status = 'OVERDUE'
                            THEN id
                        END
                    ) AS overdue_tasks,

                    COUNT(
                        CASE
                            WHEN status = 'COMPLETED'
                            THEN id
                        END
                    ) AS completed_tasks

                FROM task_user_assignments
                GROUP BY user_id

            ) workload
                ON workload.user_id = u.id

            WHERE u.role = 'EMPLOYEE'

            ORDER BY u.id
        """

        with connection.cursor() as cursor:
            cursor.execute(query)
            rows = cursor.fetchall()

        df = pd.DataFrame(rows)

        if df.empty:
            return []

        required_skills = [
            skill.strip().lower()
            for skill in required_skills
            if skill.strip()
        ]

        recommendations = []

        proficiency_values = {
            "BEGINNER": 1,
            "INTERMEDIATE": 2,
            "ADVANCED": 3
        }

        for user_id, employee_data in df.groupby("user_id"):

            employee_name = employee_data["employee_name"].iloc[0]

            # Collect employee skills
            skill_map = {}

            for _, row in employee_data.iterrows():

                if pd.notna(row["skill_name"]):

                    skill_name = row["skill_name"].strip().lower()

                    skill_map[skill_name] = {
                        "proficiency": str(
                            row["proficiency_level"]
                        ).upper(),

                        "experience": float(
                            row["years_of_experience"] or 0
                        )
                    }

            # Find matched and missing skills
            matched_skills = [
                skill for skill in required_skills
                if skill in skill_map
            ]

            missing_skills = [
                skill for skill in required_skills
                if skill not in skill_map
            ]

            # Exclude employees with no matching skills
            if not matched_skills:
                continue

            # Skill match score
            skill_match_score = (
                len(matched_skills) / len(required_skills)
            ) * 100

            # Proficiency score
            proficiency_score = (
                sum(
                    proficiency_values.get(
                        skill_map[skill]["proficiency"], 1
                    )
                    for skill in matched_skills
                )
                / (len(matched_skills) * 3)
            ) * 100

            # Experience score
            experience_score = (
                sum(
                    min(skill_map[skill]["experience"], 5)
                    for skill in matched_skills
                )
                / (len(matched_skills) * 5)
            ) * 100

            # Workload information
            active_tasks = int(
                employee_data["active_tasks"].iloc[0]
            )

            overdue_tasks = int(
                employee_data["overdue_tasks"].iloc[0]
            )

            completed_tasks = int(
                employee_data["completed_tasks"].iloc[0]
            )

            # Workload score
            workload_score = max(
                0,
                100 - (active_tasks * 15) - (overdue_tasks * 20)
            )

            # Final weighted recommendation score
            recommendation_score = (
                0.50 * skill_match_score
                + 0.20 * proficiency_score
                + 0.10 * experience_score
                + 0.20 * workload_score
            )

            recommendations.append({
                "user_id": int(user_id),
                "employee_name": employee_name,

                "matched_skills": matched_skills,
                "missing_skills": missing_skills,

                "skill_match_score": round(
                    skill_match_score, 2
                ),

                "proficiency_score": round(
                    proficiency_score, 2
                ),

                "experience_score": round(
                    experience_score, 2
                ),

                "workload_score": round(
                    workload_score, 2
                ),

                "active_tasks": active_tasks,
                "overdue_tasks": overdue_tasks,
                "completed_tasks": completed_tasks,

                "recommendation_score": round(
                    recommendation_score, 2
                )
            })

        # Highest recommendation score first
        recommendations.sort(
            key=lambda x: x["recommendation_score"],
            reverse=True
        )

        return recommendations

    finally:
        connection.close()
