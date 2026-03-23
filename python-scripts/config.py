"""
SIEM Log Generator - Configuration Module

Centralized configuration for all Python scripts.
"""

import os

# =============================================================================
# API Configuration
# =============================================================================

API_BASE_URL = os.environ.get("SIEM_API_URL", "http://localhost:8081")
API_LOGS_ENDPOINT = f"{API_BASE_URL}/api/logs"
API_TIMEOUT = 5  # seconds

# =============================================================================
# HTTP Client Configuration
# =============================================================================

HTTP_MAX_RETRIES = 3
HTTP_RETRY_DELAY = 1.0  # seconds between retries
HTTP_BACKOFF_FACTOR = 2.0  # exponential backoff multiplier

# =============================================================================
# Device Simulator Configuration
# =============================================================================

# Delay ranges (min, max) in seconds between log events per device type
# Increased delays for slower, more realistic log generation
DEVICE_SPEEDS = {
    "FIREWALL": (8.0, 12.0),
    "ROUTER": (15.0, 20.0),
    "SWITCH": (18.0, 25.0),
    "WEB_SERVER": (20.0, 30.0),
    "MAIL_SERVER": (25.0, 35.0),
    "DATABASE_SERVER": (25.0, 35.0),
    "IDS": (10.0, 15.0),
}

# Default speed for unknown device types
DEFAULT_DEVICE_SPEED = (15.0, 25.0)

# =============================================================================
# Attack Simulator Configuration
# =============================================================================

# Delay ranges (min, max) in seconds between attack events
# Increased delays for slower attack simulation
ATTACK_DELAYS = {
    "BRUTE_FORCE": (20.0, 30.0),
    "PORT_SCAN": (18.0, 25.0),
    "DDOS": (15.0, 22.0),
    "SQL_INJECTION": (30.0, 45.0),
    "MALWARE_UPLOAD": (40.0, 60.0),
    "XSS_ATTACK": (25.0, 35.0),
    "PRIVILEGE_ESCALATION": (35.0, 50.0),
}

# Number of events per attack type (min, max)
ATTACK_EVENT_COUNTS = {
    "BRUTE_FORCE": (5, 10),
    "PORT_SCAN": (8, 14),
    "DDOS": (15, 25),
    "SQL_INJECTION": (4, 7),
    "MALWARE_UPLOAD": (3, 6),
    "XSS_ATTACK": (4, 8),
    "PRIVILEGE_ESCALATION": (2, 5),
}

# Default values for unknown attack types
DEFAULT_ATTACK_DELAY = (10.0, 20.0)
DEFAULT_ATTACK_EVENT_COUNT = (3, 8)

# =============================================================================
# Logging Configuration
# =============================================================================

LOG_LEVEL = os.environ.get("SIEM_LOG_LEVEL", "INFO")
LOG_FORMAT = "%(asctime)s | %(levelname)-8s | %(name)-20s | %(message)s"
LOG_DATE_FORMAT = "%Y-%m-%d %H:%M:%S"

# =============================================================================
# IP Generation Configuration
# =============================================================================

# Internal IP ranges (for realistic simulation)
INTERNAL_IP_RANGES = [
    "192.168.1.",
    "192.168.0.",
    "10.0.0.",
    "10.0.1.",
    "172.16.0.",
]

# Probability of generating an internal IP vs external IP
INTERNAL_IP_PROBABILITY = 0.3