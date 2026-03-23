"""
SIEM Log Generator - Device Generator

Simulates various network devices generating security logs.
"""

import random
import time
import threading
from typing import Dict, Any, Optional, List

from data.device_types import DEVICE_TYPES
from data.log_types import LOG_ACTIONS, get_weighted_severity
from utils.ip_tools import random_ip
from utils.http_client import get_client
from utils.logger import get_logger

# Import config safely
try:
    from config import DEVICE_SPEEDS, DEFAULT_DEVICE_SPEED
except ImportError:
    DEVICE_SPEEDS = {
        "FIREWALL": (4.4, 6.2),
        "ROUTER": (8.7, 9.5),
        "SWITCH": (10.0, 12.0),
        "WEB_SERVER": (11.5, 15.5),
        "MAIL_SERVER": (12.0, 13.0),
        "DATABASE_SERVER": (12.0, 14.0),
        "IDS": (3.3, 5.8),
    }
    DEFAULT_DEVICE_SPEED = (5.0, 10.0)

logger = get_logger("device_generator")


class DeviceGenerator:
    """
    Simulates a network device generating logs.
    """

    def __init__(
        self,
        device_type: str,
        api_url: str = None,
    ):
        """
        Initialize the device generator.

        Args:
            device_type: Type of device to simulate
            api_url: API endpoint URL
        """
        if device_type not in DEVICE_TYPES:
            raise ValueError(f"Unknown device type: {device_type}")

        self.device_type = device_type
        self.device_info = DEVICE_TYPES[device_type]
        self.device_name = device_type  # Use device type name directly
        self.client = get_client(api_url)
        self.running = False
        self._thread: Optional[threading.Thread] = None

    def _generate_log(self) -> Dict[str, Any]:
        """Generate a realistic log entry for this device."""
        return {
            "deviceName": self.device_name,
            "srcIP": random_ip(),
            "dstIP": random_ip(),
            "port": random.randint(1, 65535),
            "action": random.choice(LOG_ACTIONS),
            "severity": get_weighted_severity(),
        }

    def _run_loop(self) -> None:
        """Main loop for generating logs."""
        min_delay, max_delay = DEVICE_SPEEDS.get(self.device_type, DEFAULT_DEVICE_SPEED)

        logger.info(
            f"Device '{self.device_type}' started - "
            f"delay: {min_delay:.1f}-{max_delay:.1f}s"
        )

        event_count = 0
        while self.running:
            log = self._generate_log()

            if self.client.send_log(log):
                event_count += 1
                logger.debug(f"[{self.device_type}] Log #{event_count} sent")
            else:
                logger.warning(f"[{self.device_type}] Failed to send log")

            delay = random.uniform(min_delay, max_delay)
            time.sleep(delay)

        logger.info(f"Device '{self.device_type}' stopped after {event_count} events")

    def start(self, blocking: bool = False) -> None:
        """
        Start the device simulator.

        Args:
            blocking: If True, run in current thread (blocks)
        """
        self.running = True

        if blocking:
            self._run_loop()
        else:
            self._thread = threading.Thread(
                target=self._run_loop,
                daemon=True,
                name=f"Device-{self.device_type}",
            )
            self._thread.start()

    def stop(self) -> None:
        """Stop the device simulator."""
        self.running = False
        if self._thread and self._thread.is_alive():
            self._thread.join(timeout=5.0)

    def is_running(self) -> bool:
        """Check if device is running."""
        return self.running and (self._thread is None or self._thread.is_alive())


class DeviceFleet:
    """
    Manages multiple device simulators.
    """

    def __init__(self, api_url: str = None):
        """Initialize the device fleet."""
        self.api_url = api_url
        self.devices: Dict[str, DeviceGenerator] = {}
        self.running = False

    def add_device(self, device_type: str) -> DeviceGenerator:
        """Add a device to the fleet."""
        if device_type in self.devices:
            logger.warning(f"Device '{device_type}' already exists")
            return self.devices[device_type]

        device = DeviceGenerator(device_type, api_url=self.api_url)
        self.devices[device_type] = device
        return device

    def add_all_devices(self) -> None:
        """Add all available device types."""
        for device_type in DEVICE_TYPES:
            self.add_device(device_type)

    def start_all(self) -> None:
        """Start all devices."""
        self.running = True
        for device in self.devices.values():
            device.start(blocking=False)
        logger.info(f"Started {len(self.devices)} devices")

    def stop_all(self) -> None:
        """Stop all devices."""
        self.running = False
        for device in self.devices.values():
            device.stop()
        logger.info("All devices stopped")

    def wait(self) -> None:
        """Wait for all devices (blocks forever until interrupted)."""
        try:
            while self.running:
                time.sleep(1.0)
        except KeyboardInterrupt:
            logger.info("Interrupted - stopping devices...")
            self.stop_all()

    def get_status(self) -> Dict[str, bool]:
        """Get running status of all devices."""
        return {name: device.is_running() for name, device in self.devices.items()}


# Convenience functions
def start_device(device_type: str, api_url: str = None, blocking: bool = True) -> DeviceGenerator:
    """Start a single device simulator."""
    device = DeviceGenerator(device_type, api_url=api_url)
    device.start(blocking=blocking)
    return device


def start_all_devices(api_url: str = None) -> DeviceFleet:
    """Start all device simulators."""
    fleet = DeviceFleet(api_url=api_url)
    fleet.add_all_devices()
    fleet.start_all()
    return fleet