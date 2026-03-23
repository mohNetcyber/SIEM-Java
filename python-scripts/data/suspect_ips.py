"""
SIEM Log Generator - Suspect IPs Database

Contains lists of known malicious/suspect IP addresses for realistic simulation.
These IPs are commonly associated with attack scenarios in security testing.
"""

from typing import List, Dict, Any
import random

# =============================================================================
# SUSPECT IP CATEGORIES
# =============================================================================

# Known malicious IPs (simulated threat intelligence)
MALICIOUS_IPS: List[str] = [
    # Eastern Europe threat actors
    "185.220.101.34",
    "185.220.101.45",
    "185.56.80.65",
    "91.219.236.174",
    "91.219.236.222",
    "89.248.167.131",
    "89.248.165.65",
    
    # Asia-Pacific threat actors
    "103.75.201.45",
    "103.75.201.78",
    "103.152.220.44",
    "103.152.220.56",
    "116.105.212.176",
    "45.227.252.54",
    
    # Known botnets
    "194.26.192.64",
    "194.26.192.77",
    "194.26.192.128",
    "45.155.205.233",
    "45.155.205.189",
    
    # Tor exit nodes (simulated)
    "185.220.100.240",
    "185.220.100.241",
    "185.220.100.242",
    "185.220.100.243",
    "185.220.100.244",
    
    # VPN/Proxy abuse
    "104.244.76.13",
    "104.244.76.44",
    "104.244.76.127",
    "198.98.51.189",
    "198.98.57.208",
]

# Brute force attackers
BRUTE_FORCE_IPS: List[str] = [
    "45.66.120.8",
    "45.66.120.15",
    "45.66.120.22",
    "185.161.248.12",
    "185.161.248.33",
    "185.161.248.45",
    "92.118.160.5",
    "92.118.160.17",
    "92.118.160.28",
    "141.98.10.56",
    "141.98.10.78",
    "141.98.10.112",
]

# Port scanners
PORT_SCANNER_IPS: List[str] = [
    "102.55.33.6",
    "102.55.33.18",
    "102.55.33.45",
    "71.6.135.131",
    "71.6.146.185",
    "71.6.146.186",
    "162.142.125.10",
    "162.142.125.20",
    "162.142.125.30",
    "167.248.133.45",
    "167.248.133.56",
]

# DDoS sources
DDOS_IPS: List[str] = [
    "197.44.55.2",
    "197.44.55.14",
    "197.44.55.28",
    "197.44.55.45",
    "197.44.55.67",
    "23.129.64.130",
    "23.129.64.131",
    "23.129.64.132",
    "23.129.64.133",
    "23.129.64.134",
    "209.141.33.45",
    "209.141.33.67",
    "209.141.33.89",
]

# SQL Injection attackers
SQL_INJECTION_IPS: List[str] = [
    "188.20.14.9",
    "188.20.14.22",
    "188.20.14.35",
    "5.188.206.14",
    "5.188.206.26",
    "5.188.206.38",
    "45.129.56.200",
    "45.129.56.212",
]

# Malware distributors
MALWARE_IPS: List[str] = [
    "154.14.55.21",
    "154.14.55.34",
    "154.14.55.47",
    "195.54.160.121",
    "195.54.160.134",
    "195.54.160.147",
    "91.92.240.36",
    "91.92.240.48",
    "91.92.240.60",
]

# XSS attackers
XSS_ATTACKER_IPS: List[str] = [
    "89.123.45.67",
    "89.123.45.78",
    "89.123.45.89",
    "178.62.206.130",
    "178.62.206.141",
    "178.62.206.152",
]

# Reconnaissance IPs
RECON_IPS: List[str] = [
    "193.32.162.10",
    "193.32.162.22",
    "193.32.162.34",
    "80.82.77.33",
    "80.82.77.44",
    "80.82.77.55",
    "66.240.192.138",
    "66.240.192.149",
]

# =============================================================================
# TARGET INTERNAL IPS (Your network)
# =============================================================================

INTERNAL_SERVERS: Dict[str, str] = {
    "192.168.1.1": "Gateway/Router",
    "192.168.1.10": "SSH Server",
    "192.168.1.15": "Web Server (Primary)",
    "192.168.1.20": "Web Server (Secondary)",
    "192.168.1.25": "Mail Server",
    "192.168.1.30": "DNS Server",
    "192.168.1.50": "FTP Server",
    "192.168.1.100": "Database Server (MySQL)",
    "192.168.1.101": "Database Server (PostgreSQL)",
    "192.168.1.150": "File Server",
    "192.168.1.200": "Domain Controller",
    "10.0.0.1": "Core Router",
    "10.0.0.2": "Backup Server",
    "10.0.0.10": "Application Server",
    "10.0.0.50": "Development Server",
    "10.0.1.100": "Workstation Admin",
    "10.0.1.101": "Workstation User1",
    "10.0.1.102": "Workstation User2",
}

INTERNAL_SERVER_IPS: List[str] = list(INTERNAL_SERVERS.keys())

# =============================================================================
# COMBINED LISTS
# =============================================================================

# All suspect IPs combined
ALL_SUSPECT_IPS: List[str] = (
    MALICIOUS_IPS +
    BRUTE_FORCE_IPS +
    PORT_SCANNER_IPS +
    DDOS_IPS +
    SQL_INJECTION_IPS +
    MALWARE_IPS +
    XSS_ATTACKER_IPS +
    RECON_IPS
)

# Attack type to IP mapping
ATTACK_IP_MAP: Dict[str, List[str]] = {
    "BRUTE_FORCE": BRUTE_FORCE_IPS,
    "PORT_SCAN": PORT_SCANNER_IPS,
    "DDOS": DDOS_IPS,
    "SQL_INJECTION": SQL_INJECTION_IPS,
    "MALWARE_UPLOAD": MALWARE_IPS,
    "XSS_ATTACK": XSS_ATTACKER_IPS,
    "PRIVILEGE_ESCALATION": MALICIOUS_IPS,
    "RECON": RECON_IPS,
}

# =============================================================================
# HELPER FUNCTIONS
# =============================================================================

def get_suspect_ip(attack_type: str = None) -> str:
    """
    Get a random suspect IP, optionally filtered by attack type.
    
    Args:
        attack_type: Optional attack type to get relevant IPs
        
    Returns:
        Random suspect IP address
    """
    if attack_type and attack_type.upper() in ATTACK_IP_MAP:
        ip_list = ATTACK_IP_MAP[attack_type.upper()]
    else:
        ip_list = ALL_SUSPECT_IPS
    
    return random.choice(ip_list)


def get_suspect_ips(attack_type: str = None, count: int = 5) -> List[str]:
    """
    Get multiple random suspect IPs.
    
    Args:
        attack_type: Optional attack type filter
        count: Number of IPs to return
        
    Returns:
        List of suspect IP addresses
    """
    if attack_type and attack_type.upper() in ATTACK_IP_MAP:
        ip_list = ATTACK_IP_MAP[attack_type.upper()]
    else:
        ip_list = ALL_SUSPECT_IPS
    
    # Return up to count IPs (or all if less available)
    count = min(count, len(ip_list))
    return random.sample(ip_list, count)


def get_target_ip() -> str:
    """Get a random internal server IP as attack target."""
    return random.choice(INTERNAL_SERVER_IPS)


def get_target_info(ip: str) -> str:
    """Get description for an internal server IP."""
    return INTERNAL_SERVERS.get(ip, "Unknown Server")


def is_suspect_ip(ip: str) -> bool:
    """
    Check if an IP address is in the suspect database.
    
    Args:
        ip: IP address to check
        
    Returns:
        True if the IP is in the suspect database
    """
    return ip in ALL_SUSPECT_IPS


def get_ip_threat_category(ip: str) -> str:
    """
    Get the threat category for a suspect IP.
    
    Returns:
        Category name or 'UNKNOWN'
    """
    for category, ip_list in ATTACK_IP_MAP.items():
        if ip in ip_list:
            return category
    
    if ip in MALICIOUS_IPS:
        return "MALICIOUS"
    
    return "UNKNOWN"


# =============================================================================
# IP REPUTATION SCORES (for advanced simulation)
# =============================================================================

def get_ip_reputation(ip: str) -> Dict[str, Any]:
    """
    Get simulated reputation data for an IP.
    
    Returns:
        Dictionary with reputation info
    """
    if ip in ALL_SUSPECT_IPS:
        category = get_ip_threat_category(ip)
        
        # Severity based on category
        severity_map = {
            "DDOS": 95,
            "MALWARE_UPLOAD": 98,
            "SQL_INJECTION": 90,
            "BRUTE_FORCE": 85,
            "XSS_ATTACK": 80,
            "PORT_SCAN": 60,
            "RECON": 50,
            "MALICIOUS": 88,
        }
        
        return {
            "ip": ip,
            "is_malicious": True,
            "threat_score": severity_map.get(category, 75),
            "category": category,
            "first_seen": "2024-01-15",
            "last_seen": "2025-06-14",
            "reports": random.randint(50, 500),
        }
    else:
        return {
            "ip": ip,
            "is_malicious": False,
            "threat_score": random.randint(0, 20),
            "category": "CLEAN",
            "first_seen": None,
            "last_seen": None,
            "reports": 0,
        }