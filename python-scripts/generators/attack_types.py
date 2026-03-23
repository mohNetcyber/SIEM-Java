"""
SIEM Log Generator - Attack Types

Definitions of attack scenarios for SIEM testing.
"""

from typing import Dict, Any

ATTACKS: Dict[str, Dict[str, Any]] = {
    "BRUTE_FORCE": {
        "deviceName": "FIREWALL",
        "srcIP": "45.66.120.8",
        "dstIP": "192.168.1.10",
        "port": 22,
        "action": "FAILED_LOGIN",
        "severity": "HIGH",
        "description": "SSH brute force attack simulation",
    },
    "PORT_SCAN": {
        "deviceName": "ROUTER",
        "srcIP": "102.55.33.6",
        "dstIP": "10.0.0.2",
        "port": 80,
        "action": "PORT_PROBE",
        "severity": "MEDIUM",
        "description": "Network port scanning activity",
    },
    "DDOS": {
        "deviceName": "FIREWALL",
        "srcIP": "197.44.55.2",
        "dstIP": "192.168.1.15",
        "port": 443,
        "action": "DROP",
        "severity": "CRITICAL",
        "description": "Distributed denial of service attack",
    },
    "SQL_INJECTION": {
        "deviceName": "WEB_SERVER",
        "srcIP": "188.20.14.9",
        "dstIP": "192.168.1.20",
        "port": 3306,
        "action": "SQL_INJECTION_ATTEMPT",
        "severity": "HIGH",
        "description": "SQL injection attempt on database",
    },
    "MALWARE_UPLOAD": {
        "deviceName": "WEB_SERVER",
        "srcIP": "154.14.55.21",
        "dstIP": "192.168.1.50",
        "port": 21,
        "action": "MALWARE_DETECTED",
        "severity": "CRITICAL",
        "description": "Malware file upload detection",
    },
    "XSS_ATTACK": {
        "deviceName": "WEB_SERVER",
        "srcIP": "89.123.45.67",
        "dstIP": "192.168.1.20",
        "port": 80,
        "action": "XSS_ATTEMPT",
        "severity": "HIGH",
        "description": "Cross-site scripting attack attempt",
    },
    "PRIVILEGE_ESCALATION": {
        "deviceName": "DATABASE_SERVER",
        "srcIP": "192.168.1.100",
        "dstIP": "192.168.1.1",
        "port": 22,
        "action": "FAILED_LOGIN",
        "severity": "CRITICAL",
        "description": "Privilege escalation attempt",
    },
}


def get_attack(name: str) -> Dict[str, Any]:
    """Get attack definition by name."""
    return ATTACKS.get(name.upper())


def get_attack_names() -> list:
    """Get list of all attack names."""
    return list(ATTACKS.keys())


def get_attacks_by_severity(severity: str) -> Dict[str, Dict[str, Any]]:
    """Get all attacks with a specific severity."""
    return {
        name: attack
        for name, attack in ATTACKS.items()
        if attack["severity"] == severity.upper()
    }