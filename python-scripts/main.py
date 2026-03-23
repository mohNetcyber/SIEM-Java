#!/usr/bin/env python3
"""
SIEM Log Generator - Main Entry Point

Unified CLI for running device simulators and attack scenarios.
Now uses a curated database of suspect IPs instead of random IPs.
"""

import argparse
import signal
import sys
import time
from typing import Optional

# Add current directory to path for imports
sys.path.insert(0, '.')

from config import API_LOGS_ENDPOINT
from generators.attack_generator import AttackGenerator, ATTACKS
from generators.device_generator import DeviceFleet, DeviceGenerator, DEVICE_TYPES
from utils.logger import get_logger, set_global_level

# Import suspect IPs
from data.suspect_ips import (
    ALL_SUSPECT_IPS,
    BRUTE_FORCE_IPS,
    PORT_SCANNER_IPS,
    DDOS_IPS,
    SQL_INJECTION_IPS,
    MALWARE_IPS,
    XSS_ATTACKER_IPS,
    INTERNAL_SERVER_IPS,
    INTERNAL_SERVERS,
    ATTACK_IP_MAP,
)

logger = get_logger("main")

# Global reference for signal handling
_fleet: Optional[DeviceFleet] = None
_attack_generator: Optional[AttackGenerator] = None


def signal_handler(signum, frame):
    """Handle interrupt signals gracefully."""
    logger.info("\nShutdown signal received...")
    
    if _fleet:
        _fleet.stop_all()
    if _attack_generator:
        _attack_generator.stop()
    
    sys.exit(0)


def run_devices(api_url: str, device_type: str = None) -> None:
    """Run device simulators."""
    global _fleet
    
    if device_type:
        if device_type not in DEVICE_TYPES:
            logger.error(f"Unknown device: {device_type}")
            logger.info(f"Available devices: {', '.join(DEVICE_TYPES.keys())}")
            return
        
        logger.info(f"Starting device: {device_type}")
        device = DeviceGenerator(device_type, api_url=api_url)
        device.start(blocking=True)
    else:
        logger.info("Starting all device simulators...")
        _fleet = DeviceFleet(api_url=api_url)
        _fleet.add_all_devices()
        _fleet.start_all()
        _fleet.wait()


def run_attacks(api_url: str, attack_type: str = None, use_suspect_ips: bool = True) -> None:
    """Run attack scenarios using suspect IP database."""
    global _attack_generator
    
    _attack_generator = AttackGenerator(api_url=api_url, use_suspect_ips=use_suspect_ips)
    
    if attack_type:
        if attack_type not in ATTACKS:
            logger.error(f"Unknown attack: {attack_type}")
            logger.info(f"Available attacks: {', '.join(ATTACKS.keys())}")
            return
        
        logger.info(f"Launching attack: {attack_type}")
        _attack_generator.launch_attack(attack_type)
    else:
        logger.info("Launching all attack scenarios...")
        _attack_generator.launch_all(parallel=True)


def run_all(api_url: str, use_suspect_ips: bool = True) -> None:
    """Run both devices and attacks."""
    global _fleet, _attack_generator
    
    logger.info("=" * 60)
    logger.info("SIEM Log Generator - Starting All Simulators")
    logger.info("=" * 60)
    logger.info(f"API URL: {api_url}")
    logger.info(f"Using Suspect IP Database: {use_suspect_ips}")
    logger.info(f"Total Suspect IPs: {len(ALL_SUSPECT_IPS)}")
    logger.info(f"Target Servers: {len(INTERNAL_SERVER_IPS)}")
    logger.info("=" * 60)
    
    # Start devices in background
    _fleet = DeviceFleet(api_url=api_url)
    _fleet.add_all_devices()
    _fleet.start_all()
    
    # Start attacks in background
    _attack_generator = AttackGenerator(api_url=api_url, use_suspect_ips=use_suspect_ips)
    
    import threading
    attack_thread = threading.Thread(
        target=_attack_generator.launch_all,
        kwargs={"parallel": True},
        daemon=True,
        name="AttackManager",
    )
    attack_thread.start()
    
    try:
        _fleet.wait()
    except KeyboardInterrupt:
        pass


def list_available() -> None:
    """List all available devices and attacks."""
    print("\n" + "=" * 60)
    print("AVAILABLE DEVICES")
    print("=" * 60)
    for name, info in DEVICE_TYPES.items():
        print(f"  {name:20} - {info['description']} (id={info['id']})")
    
    print("\n" + "=" * 60)
    print("AVAILABLE ATTACKS")
    print("=" * 60)
    for name, info in ATTACKS.items():
        ip_count = len(ATTACK_IP_MAP.get(name, []))
        print(f"  {name:20} - {info['severity']:8} | {ip_count} suspect IPs")
    print()


def list_suspect_ips() -> None:
    """List all suspect IPs in the database."""
    print("\n" + "=" * 60)
    print("SUSPECT IP DATABASE")
    print("=" * 60)
    print(f"Total suspect IPs: {len(ALL_SUSPECT_IPS)}")
    print()
    
    categories = [
        ("BRUTE_FORCE", BRUTE_FORCE_IPS),
        ("PORT_SCAN", PORT_SCANNER_IPS),
        ("DDOS", DDOS_IPS),
        ("SQL_INJECTION", SQL_INJECTION_IPS),
        ("MALWARE", MALWARE_IPS),
        ("XSS_ATTACK", XSS_ATTACKER_IPS),
    ]
    
    for category, ips in categories:
        print(f"\n{category} ({len(ips)} IPs):")
        for ip in ips[:5]:  # Show first 5
            print(f"  • {ip}")
        if len(ips) > 5:
            print(f"  ... and {len(ips) - 5} more")
    
    print("\n" + "=" * 60)
    print("INTERNAL TARGET SERVERS")
    print("=" * 60)
    for ip, desc in list(INTERNAL_SERVERS.items())[:10]:
        print(f"  {ip:18} - {desc}")
    print()


def main():
    """Main entry point."""
    parser = argparse.ArgumentParser(
        description="SIEM Log Generator - Simulate security logs using suspect IP database",
        formatter_class=argparse.RawDescriptionHelpFormatter,
        epilog="""
Examples:
  python main.py --all                     Run all simulators with suspect IPs
  python main.py --devices                 Run device simulators only
  python main.py --attacks                 Run attack scenarios
  python main.py --attack DDOS             Run specific attack
  python main.py --list                    List available options
  python main.py --list-ips                List suspect IP database
        """,
    )
    
    # Mode selection
    mode_group = parser.add_mutually_exclusive_group()
    mode_group.add_argument(
        "--all", "-a",
        action="store_true",
        help="Run all device simulators and attack scenarios",
    )
    mode_group.add_argument(
        "--devices", "-d",
        action="store_true",
        help="Run all device simulators",
    )
    mode_group.add_argument(
        "--attacks", "-t",
        action="store_true",
        help="Run all attack scenarios",
    )
    mode_group.add_argument(
        "--device",
        type=str,
        metavar="TYPE",
        help="Run a specific device simulator",
    )
    mode_group.add_argument(
        "--attack",
        type=str,
        metavar="TYPE",
        help="Run a specific attack scenario",
    )
    mode_group.add_argument(
        "--list", "-l",
        action="store_true",
        help="List all available devices and attacks",
    )
    mode_group.add_argument(
        "--list-ips",
        action="store_true",
        help="List all suspect IPs in the database",
    )
    
    # Options
    parser.add_argument(
        "--api-url",
        type=str,
        default=API_LOGS_ENDPOINT,
        help=f"API endpoint URL (default: {API_LOGS_ENDPOINT})",
    )
    parser.add_argument(
        "--random-ips",
        action="store_true",
        help="Use random IPs instead of suspect IP database",
    )
    parser.add_argument(
        "--verbose", "-v",
        action="store_true",
        help="Enable verbose (DEBUG) logging",
    )
    
    args = parser.parse_args()
    
    # Set log level
    if args.verbose:
        set_global_level("DEBUG")
    
    # Setup signal handlers
    signal.signal(signal.SIGINT, signal_handler)
    signal.signal(signal.SIGTERM, signal_handler)
    
    # Use suspect IPs by default (unless --random-ips is specified)
    use_suspect_ips = not args.random_ips
    
    # Execute based on mode
    if args.list:
        list_available()
    elif args.list_ips:
        list_suspect_ips()
    elif args.all:
        run_all(args.api_url, use_suspect_ips)
    elif args.devices:
        run_devices(args.api_url)
    elif args.attacks:
        run_attacks(args.api_url, use_suspect_ips=use_suspect_ips)
    elif args.device:
        run_devices(args.api_url, args.device.upper())
    elif args.attack:
        run_attacks(args.api_url, args.attack.upper(), use_suspect_ips)
    else:
        parser.print_help()
        print("\n💡 Tip: Use --list-ips to see the suspect IP database")


if __name__ == "__main__":
    main()