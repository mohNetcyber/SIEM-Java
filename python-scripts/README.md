# SIEM Log Generator - Python Scripts

This directory contains Python scripts for generating simulated security logs and attack scenarios for the SIEM dashboard.

## Requirements

- Python 3.8+
- Dependencies listed in `requirements.txt`

## Installation

```bash
cd python-scripts
pip install -r requirements.txt
```

## Usage

### Run All Simulators (Recommended)
```bash
python main.py --all
```

### Run Only Device Simulators
```bash
python main.py --devices
```

### Run Only Attack Scenarios
```bash
python main.py --attacks
```

### Run Specific Attack
```bash
python main.py --attack BRUTE_FORCE
python main.py --attack DDOS --randomize-ips
```

### Run Specific Device
```bash
python main.py --device FIREWALL
python main.py --device IDS
```

### Custom API URL
```bash
python main.py --all --api-url http://localhost:8081/api/logs
```

### Verbose Mode
```bash
python main.py --all -v
```

## Project Structure

```
python-scripts/
├── main.py                 # Main entry point with CLI
├── config.py               # Centralized configuration
├── requirements.txt        # Python dependencies
├── README.md              # This file
├── generators/
│   ├── __init__.py
│   ├── attack_types.py    # Attack definitions
│   ├── attack_generator.py # Attack scenario logic
│   └── device_generator.py # Device simulation logic
├── utils/
│   ├── __init__.py
│   ├── ip_tools.py        # IP generation utilities
│   ├── http_client.py     # HTTP client with retry logic
│   └── logger.py          # Logging configuration
└── data/
    ├── __init__.py
    ├── device_types.py    # Device type definitions
    └── log_types.py       # Log action/severity definitions
```

## Available Attacks

| Attack Type     | Severity | Description                    |
|-----------------|----------|--------------------------------|
| BRUTE_FORCE     | HIGH     | SSH brute force attempts       |
| PORT_SCAN       | MEDIUM   | Network port scanning          |
| DDOS            | CRITICAL | Distributed denial of service  |
| SQL_INJECTION   | HIGH     | SQL injection attempts         |
| MALWARE_UPLOAD  | CRITICAL | Malware file upload detection  |

## Available Devices

| Device Type     | ID | Description                    |
|-----------------|----|--------------------------------|
| FIREWALL        | 1  | Main firewall                  |
| ROUTER          | 2  | Backbone router                |
| SWITCH          | 3  | Datacenter switch              |
| WEB_SERVER      | 4  | Apache web server              |
| MAIL_SERVER     | 5  | Mail server                    |
| DATABASE_SERVER | 6  | MySQL database server          |
| IDS             | 7  | Intrusion Detection System     |

## Configuration

Edit `config.py` to customize:
- API endpoint URL
- Timing delays
- Log levels
- Device behavior

## Anciens Files
The old files (attack_scenarios.py, device_simulator.py, DEVICE_TYPES.py, log_types.py, http_client.py) still exist for backward compatibility, but you can remove them once you've verified the new structure works for your needs.

## License

MIT License - Part of SIEM Project
