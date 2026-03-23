"""
SIEM Log Generator - Attack Generator

Generates realistic attack scenarios for SIEM testing.
"""

import random
import time
import threading
from typing import Dict, Any, Optional, List

from .attack_types import ATTACKS
from utils.ip_tools import random_suspect_ip, random_target_ip, get_attack_ips
from utils.http_client import SIEMHttpClient, get_client
from utils.logger import get_logger

# Import suspect IPs for attack-specific sources
try:
    from data.suspect_ips import ATTACK_IP_MAP, get_suspect_ip
    HAS_SUSPECT_IPS = True
except ImportError:
    HAS_SUSPECT_IPS = False

# Import config safely
try:
    from config import ATTACK_DELAYS, ATTACK_EVENT_COUNTS, DEFAULT_ATTACK_DELAY, DEFAULT_ATTACK_EVENT_COUNT
except ImportError:
    ATTACK_DELAYS = {
        "BRUTE_FORCE": (12.2, 14.5),
        "PORT_SCAN": (11.8, 13.8),
        "DDOS": (7.3, 12.6),
        "SQL_INJECTION": (18.5, 25.0),
        "MALWARE_UPLOAD": (25.0, 38.0),
    }
    ATTACK_EVENT_COUNTS = {
        "BRUTE_FORCE": (5, 10),
        "PORT_SCAN": (8, 14),
        "DDOS": (15, 25),
        "SQL_INJECTION": (4, 7),
        "MALWARE_UPLOAD": (3, 6),
    }
    DEFAULT_ATTACK_DELAY = (10.0, 20.0)
    DEFAULT_ATTACK_EVENT_COUNT = (3, 8)

logger = get_logger("attack_generator")


class AttackGenerator:
    """
    Generates attack scenarios with configurable parameters.
    Uses suspect IP database for realistic attack sources.
    """

    def __init__(
        self,
        api_url: str = None,
        use_suspect_ips: bool = True,
    ):
        """
        Initialize the attack generator.

        Args:
            api_url: API endpoint URL
            use_suspect_ips: Whether to use suspect IP database (default: True)
        """
        self.client = get_client(api_url) if api_url else get_client()
        self.use_suspect_ips = use_suspect_ips
        self.running = False
        self._threads: List[threading.Thread] = []

    def _get_source_ip(self, attack_name: str) -> str:
        """Get a source IP for an attack, preferring suspect IPs."""
        if self.use_suspect_ips and HAS_SUSPECT_IPS:
            return get_suspect_ip(attack_name)
        return random_suspect_ip(attack_name)

    def _get_target_ip(self) -> str:
        """Get a target IP (internal server)."""
        return random_target_ip()

    def _build_log(self, attack_name: str, attack: Dict[str, Any]) -> Dict[str, Any]:
        """Build a log entry from attack definition."""
        log = {
            "deviceName": attack["deviceName"],
            "srcIP": self._get_source_ip(attack_name),
            "dstIP": self._get_target_ip(),
            "port": attack["port"],
            "action": attack["action"],
            "severity": attack["severity"],
        }
        return log

    def launch_attack(
        self,
        attack_name: str,
        event_count: int = None,
        callback: callable = None,
    ) -> bool:
        """
        Launch a single attack scenario using suspect IPs.

        Args:
            attack_name: Name of the attack type
            event_count: Override number of events
            callback: Optional callback after each event

        Returns:
            True if attack completed successfully
        """
        attack = ATTACKS.get(attack_name)
        if not attack:
            logger.error(f"Unknown attack type: {attack_name}")
            return False

        # Get event count
        if event_count is None:
            min_events, max_events = ATTACK_EVENT_COUNTS.get(
                attack_name, DEFAULT_ATTACK_EVENT_COUNT
            )
            event_count = random.randint(min_events, max_events)

        # Get delay range
        min_delay, max_delay = ATTACK_DELAYS.get(attack_name, DEFAULT_ATTACK_DELAY)

        # Log attack start with IP info
        if self.use_suspect_ips and HAS_SUSPECT_IPS:
            attack_ips = get_attack_ips(attack_name)
            logger.info(f"Starting attack '{attack_name}' with {event_count} events")
            logger.info(f"  Using {len(attack_ips)} suspect IPs from database")
        else:
            logger.info(f"Starting attack '{attack_name}' with {event_count} events (random IPs)")

        success_count = 0
        for i in range(event_count):
            log = self._build_log(attack_name, attack)

            if self.client.send_log(log):
                success_count += 1
                logger.debug(f"[{attack_name}] Event {i+1}/{event_count}: {log['srcIP']} -> {log['dstIP']}")
            else:
                logger.warning(f"[{attack_name}] Event {i+1}/{event_count} failed")

            if callback:
                callback(attack_name, i + 1, event_count)

            delay = random.uniform(min_delay, max_delay)
            time.sleep(delay)

        logger.info(
            f"Attack '{attack_name}' completed: {success_count}/{event_count} events sent"
        )
        return success_count > 0

    def launch_all(self, parallel: bool = True) -> None:
        """
        Launch all attack scenarios.

        Args:
            parallel: Whether to run attacks in parallel
        """
        self.running = True

        if parallel:
            self._threads = []
            for attack_name in ATTACKS:
                t = threading.Thread(
                    target=self.launch_attack,
                    args=(attack_name,),
                    daemon=True,
                    name=f"Attack-{attack_name}",
                )
                t.start()
                self._threads.append(t)

            logger.info(f"Started {len(self._threads)} attack threads (using suspect IP database)")

            # Wait for all to complete
            for t in self._threads:
                t.join()
        else:
            for attack_name in ATTACKS:
                self.launch_attack(attack_name)

        self.running = False
        logger.info("All attacks completed")

    def stop(self) -> None:
        """Signal to stop all attacks."""
        self.running = False

    def get_available_attacks(self) -> List[str]:
        """Get list of available attack types."""
        return list(ATTACKS.keys())


# Convenience functions
def launch_attack(attack_name: str, api_url: str = None, use_suspect_ips: bool = True) -> bool:
    """Launch a single attack using suspect IPs."""
    generator = AttackGenerator(api_url=api_url, use_suspect_ips=use_suspect_ips)
    return generator.launch_attack(attack_name)


def launch_all_attacks(api_url: str = None, use_suspect_ips: bool = True, parallel: bool = True) -> None:
    """Launch all attacks using suspect IPs."""
    generator = AttackGenerator(api_url=api_url, use_suspect_ips=use_suspect_ips)
    generator.launch_all(parallel=parallel)