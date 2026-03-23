"""
SIEM Log Generator - Log Types

Log action and severity definitions.
"""

from typing import List, Dict

# Network actions that can be logged
LOG_ACTIONS: List[str] = [
    "ALLOW",
    "DENY",
    "DROP",
    "ACCEPT",
    "REJECT",
    "FAILED_LOGIN",
    "SUCCESS_LOGIN",
    "SSH_ATTEMPT",
    "FTP_ATTEMPT",
    "SQL_INJECTION_ATTEMPT",
    "XSS_ATTEMPT",
    "MALWARE_DETECTED",
    "PORT_PROBE",
    "SCAN_DETECTED",
    "RATE_LIMIT",
    "BLOCK",
]

# Severity levels with weights for random selection
LOG_SEVERITIES: List[str] = [
    "LOW",
    "MEDIUM",
    "HIGH",
    "CRITICAL",
]

# Weights for realistic severity distribution
# Most logs are LOW/MEDIUM, fewer are HIGH/CRITICAL
SEVERITY_WEIGHTS: Dict[str, float] = {
    "LOW": 0.45,
    "MEDIUM": 0.35,
    "HIGH": 0.15,
    "CRITICAL": 0.05,
}

# Actions typically associated with each severity
ACTION_SEVERITY_MAP: Dict[str, str] = {
    "ALLOW": "LOW",
    "ACCEPT": "LOW",
    "SUCCESS_LOGIN": "LOW",
    "DENY": "MEDIUM",
    "DROP": "MEDIUM",
    "REJECT": "MEDIUM",
    "RATE_LIMIT": "MEDIUM",
    "FAILED_LOGIN": "HIGH",
    "SSH_ATTEMPT": "HIGH",
    "FTP_ATTEMPT": "MEDIUM",
    "PORT_PROBE": "HIGH",
    "SCAN_DETECTED": "HIGH",
    "SQL_INJECTION_ATTEMPT": "CRITICAL",
    "XSS_ATTEMPT": "HIGH",
    "MALWARE_DETECTED": "CRITICAL",
    "BLOCK": "HIGH",
}


def get_severity_for_action(action: str) -> str:
    """Get the typical severity for an action."""
    return ACTION_SEVERITY_MAP.get(action, "MEDIUM")


def get_weighted_severity() -> str:
    """Get a random severity based on realistic weights."""
    import random
    
    r = random.random()
    cumulative = 0.0
    
    for severity, weight in SEVERITY_WEIGHTS.items():
        cumulative += weight
        if r <= cumulative:
            return severity
    
    return "LOW"
