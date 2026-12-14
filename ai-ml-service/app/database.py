
import os
from pathlib import Path

import pymysql
from dotenv import load_dotenv

ENV_FILE = Path(__file__).resolve().parent.parent / ".env"
load_dotenv(dotenv_path=ENV_FILE, override=True)

DATABASE_NAME = "meeting_task_planner_db1"


def _database_settings():
    required = ("DB_HOST", "DB_PORT", "DB_USERNAME", "DB_PASSWORD", "DB_NAME")
    missing = [name for name in required if not os.getenv(name)]
    if missing:
        raise RuntimeError(
            f"Missing MySQL settings: {', '.join(missing)}. "
            f"Set them in {ENV_FILE} or the service environment."
        )

    try:
        port = int(os.environ["DB_PORT"])
    except ValueError as error:
        raise RuntimeError("DB_PORT must be a valid integer.") from error

    database = os.environ["DB_NAME"].strip()
    if database != DATABASE_NAME:
        raise RuntimeError(f"DB_NAME must be {DATABASE_NAME}.")

    return {
        "host": os.environ["DB_HOST"].strip(),
        "port": port,
        "user": os.environ["DB_USERNAME"].strip(),
        "password": os.environ["DB_PASSWORD"],
        "database": database,
        "cursorclass": pymysql.cursors.DictCursor,
    }

def get_db_connection():
    return pymysql.connect(**_database_settings())
