"""ASGI entrypoint. Configure DATABASE_URL and HECATE_JWT_SECRET first."""
from server.app_factory import build_app

app = build_app()
