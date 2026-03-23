"""
SIEM Log Generator - IP Tools

Utilities for generating realistic IP addresses.
"""

import random
from typing import List, Optional

# Import config safely
try:
    from config import INTERNAL_IP_RANGES, INTERNAL_IP_PROBABILITY
except ImportError:
    INTERNAL_IP_RANGES = ["192.168.1.", "10.0.0."]
    INTERNAL_IP_PROBABILITY = 0.3

# Import suspect IPs
try:
    from data.suspect_ips import (
        ALL_SUSPECT_IPS,
        INTERNAL_SERVER_IPS,
        get_suspect_ip,
        get_target_ip,
        ATTACK_IP_MAP,
    )
    HAS_SUSPECT_IPS = True
except ImportError:
    HAS_SUSPECT_IPS = False
    ALL_SUSPECT_IPS = []
    INTERNAL_SERVER_IPS = []


# Probability of using suspect IP vs random IP
SUSPECT_IP_PROBABILITY = 0.7  # 70% chance to use suspect IP


def random_ip(use_suspect: bool = True) -> str:
    """
    Generate a random IP address.

    Args:
        use_suspect: If True, prefer suspect IPs from the database

    Returns:
        Random IP address string
    """
    if use_suspect and HAS_SUSPECT_IPS and random.random() < SUSPECT_IP_PROBABILITY:
        return random.choice(ALL_SUSPECT_IPS)

    if random.random() < INTERNAL_IP_PROBABILITY:
        return random_internal_ip()
    return random_external_ip()


def random_suspect_ip(attack_type: str = None) -> str:
    """
    Get a suspect IP from the database.

    Args:
        attack_type: Optional attack type for relevant IPs

    Returns:
        Suspect IP address
    """
    if HAS_SUSPECT_IPS:
        return get_suspect_ip(attack_type)
    return random_external_ip()


def random_target_ip() -> str:
    """
    Get a random internal target IP.

    Returns:
        Internal server IP address
    """
    if HAS_SUSPECT_IPS and INTERNAL_SERVER_IPS:
        return get_target_ip()
    return random_internal_ip()


def get_attack_ips(attack_type: str) -> List[str]:
    """
    Get list of IPs associated with an attack type.

    Args:
        attack_type: Type of attack

    Returns:
        List of suspect IPs for this attack
    """
    if HAS_SUSPECT_IPS and attack_type.upper() in ATTACK_IP_MAP:
        return ATTACK_IP_MAP[attack_type.upper()]
    return [random_external_ip() for _ in range(5)]


def random_internal_ip(ranges: List[str] = None) -> str:
    """
    Generate a random internal IP address.

    Args:
        ranges: Optional list of IP prefixes to use

    Returns:
        Random internal IP address
    """
    # Use known internal servers if available
    if HAS_SUSPECT_IPS and INTERNAL_SERVER_IPS and random.random() < 0.5:
        return random.choice(INTERNAL_SERVER_IPS)

    prefix = random.choice(ranges or INTERNAL_IP_RANGES)
    existing_octets = prefix.count('.')
    remaining = 4 - existing_octets

    suffix = ".".join(str(random.randint(1, 254)) for _ in range(remaining))
    return f"{prefix}{suffix}"


def random_external_ip() -> str:
    """
    Generate a random external (public) IP address.
    Avoids private IP ranges.

    Returns:
        Random external IP address
    """
    while True:
        first_octet = random.randint(1, 254)

        if first_octet == 10:
            continue
        if first_octet == 172:
            second = random.randint(0, 255)
            if 16 <= second <= 31:
                continue
        if first_octet == 192:
            second = random.randint(0, 255)
            if second == 168:
                continue
        if first_octet == 127 or first_octet >= 224:
            continue

        break

    return f"{first_octet}.{random.randint(1, 254)}.{random.randint(1, 254)}.{random.randint(1, 254)}"


def is_internal_ip(ip: str) -> bool:
    """Check if an IP address is internal/private."""
    octets = ip.split('.')
    if len(octets) != 4:
        return False

    try:
        first = int(octets[0])
        second = int(octets[1])

        if first == 10:
            return True
        if first == 172 and 16 <= second <= 31:
            return True
        if first == 192 and second == 168:
            return True

    except ValueError:
        return False

    return False