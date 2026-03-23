"""
SIEM Log Generator - Data Package

Contains data definitions for devices, log types, and suspect IPs.
"""

from .device_types import DEVICE_TYPES
from .log_types import LOG_ACTIONS, LOG_SEVERITIES, get_weighted_severity
from .suspect_ips import (
    ALL_SUSPECT_IPS,
    MALICIOUS_IPS,
    BRUTE_FORCE_IPS,
    PORT_SCANNER_IPS,
    DDOS_IPS,
    SQL_INJECTION_IPS,
    MALWARE_IPS,
    XSS_ATTACKER_IPS,
    RECON_IPS,
    INTERNAL_SERVER_IPS,
    INTERNAL_SERVERS,
    ATTACK_IP_MAP,
    get_suspect_ip,
    get_suspect_ips,
    get_target_ip,
    is_suspect_ip,
)

__all__ = [
    "DEVICE_TYPES",
    "LOG_ACTIONS",
    "LOG_SEVERITIES",
    "get_weighted_severity",
    "ALL_SUSPECT_IPS",
    "MALICIOUS_IPS",
    "BRUTE_FORCE_IPS",
    "PORT_SCANNER_IPS",
    "DDOS_IPS",
    "SQL_INJECTION_IPS",
    "MALWARE_IPS",
    "XSS_ATTACKER_IPS",
    "RECON_IPS",
    "INTERNAL_SERVER_IPS",
    "INTERNAL_SERVERS",
    "ATTACK_IP_MAP",
    "get_suspect_ip",
    "get_suspect_ips",
    "get_target_ip",
    "is_suspect_ip",
]