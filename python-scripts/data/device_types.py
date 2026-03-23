"""
SIEM Log Generator - Device Types

Device type definitions with metadata.
"""

from typing import Dict, Any

DEVICE_TYPES: Dict[str, Dict[str, Any]] = {
    "FIREWALL": {
        "id": 1,
        "description": "Main Firewall",
        "category": "security",
        "log_frequency": "high",
    },
    "ROUTER": {
        "id": 2,
        "description": "Backbone Router",
        "category": "network",
        "log_frequency": "medium",
    },
    "SWITCH": {
        "id": 3,
        "description": "Datacenter Switch",
        "category": "network",
        "log_frequency": "low",
    },
    "WEB_SERVER": {
        "id": 4,
        "description": "Apache Web Server",
        "category": "server",
        "log_frequency": "high",
    },
    "MAIL_SERVER": {
        "id": 5,
        "description": "Mail Server (SMTP/IMAP)",
        "category": "server",
        "log_frequency": "medium",
    },
    "DATABASE_SERVER": {
        "id": 6,
        "description": "MySQL Database Server",
        "category": "server",
        "log_frequency": "medium",
    },
    "IDS": {
        "id": 7,
        "description": "Intrusion Detection System",
        "category": "security",
        "log_frequency": "very_high",
    },
}


def get_device_by_id(device_id: int) -> Dict[str, Any]:
    """Get device info by ID."""
    for name, data in DEVICE_TYPES.items():
        if data["id"] == device_id:
            return {"name": name, **data}
    return None


def get_device_ids() -> list:
    """Get list of all device IDs."""
    return [d["id"] for d in DEVICE_TYPES.values()]


def get_device_names() -> list:
    """Get list of all device names."""
    return list(DEVICE_TYPES.keys())
