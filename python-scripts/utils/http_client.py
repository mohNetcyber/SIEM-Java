"""
SIEM Log Generator - HTTP Client

HTTP client with retry logic and proper error handling.
"""

import time
from typing import Dict, Any, Optional
import requests
from requests.exceptions import RequestException, Timeout, ConnectionError

# Import config safely
try:
    from config import (
        API_LOGS_ENDPOINT,
        API_TIMEOUT,
        HTTP_MAX_RETRIES,
        HTTP_RETRY_DELAY,
        HTTP_BACKOFF_FACTOR,
    )
except ImportError:
    API_LOGS_ENDPOINT = "http://localhost:8081/api/logs"
    API_TIMEOUT = 5
    HTTP_MAX_RETRIES = 3
    HTTP_RETRY_DELAY = 1.0
    HTTP_BACKOFF_FACTOR = 2.0

from .logger import get_logger

logger = get_logger("http_client")


class SIEMHttpClient:
    """
    HTTP client for sending logs to the SIEM API.
    Includes retry logic with exponential backoff.
    """

    def __init__(
        self,
        base_url: str = None,
        timeout: int = None,
        max_retries: int = None,
    ):
        """
        Initialize the HTTP client.

        Args:
            base_url: API endpoint URL
            timeout: Request timeout in seconds
            max_retries: Maximum number of retry attempts
        """
        self.base_url = base_url or API_LOGS_ENDPOINT
        self.timeout = timeout or API_TIMEOUT
        self.max_retries = max_retries or HTTP_MAX_RETRIES
        self.session = requests.Session()
        
        # Statistics
        self.stats = {
            "sent": 0,
            "failed": 0,
            "retries": 0,
        }

    def send_log(self, log_data: Dict[str, Any]) -> bool:
        """
        Send a log entry to the SIEM API.

        Args:
            log_data: Dictionary containing log fields

        Returns:
            True if successful, False otherwise
        """
        return self._post_with_retry(self.base_url, log_data)

    def _post_with_retry(self, url: str, data: Dict[str, Any]) -> bool:
        """
        POST data with retry logic.

        Args:
            url: Target URL
            data: JSON data to send

        Returns:
            True if successful, False otherwise
        """
        last_exception = None
        delay = HTTP_RETRY_DELAY

        for attempt in range(self.max_retries + 1):
            try:
                response = self.session.post(
                    url,
                    json=data,
                    timeout=self.timeout,
                    headers={"Content-Type": "application/json"},
                )

                if response.status_code in (200, 201, 202):
                    self.stats["sent"] += 1
                    return True
                else:
                    logger.warning(
                        f"HTTP {response.status_code}: {response.text[:100]}"
                    )
                    last_exception = Exception(f"HTTP {response.status_code}")

            except Timeout as e:
                logger.warning(f"Timeout on attempt {attempt + 1}: {e}")
                last_exception = e

            except ConnectionError as e:
                logger.warning(f"Connection error on attempt {attempt + 1}: {e}")
                last_exception = e

            except RequestException as e:
                logger.warning(f"Request error on attempt {attempt + 1}: {e}")
                last_exception = e

            # Retry logic
            if attempt < self.max_retries:
                self.stats["retries"] += 1
                logger.debug(f"Retrying in {delay:.1f}s...")
                time.sleep(delay)
                delay *= HTTP_BACKOFF_FACTOR

        # All retries failed
        self.stats["failed"] += 1
        logger.error(f"Failed after {self.max_retries + 1} attempts: {last_exception}")
        return False

    def get_stats(self) -> Dict[str, int]:
        """Get client statistics."""
        return self.stats.copy()

    def reset_stats(self) -> None:
        """Reset statistics counters."""
        self.stats = {"sent": 0, "failed": 0, "retries": 0}

    def close(self) -> None:
        """Close the HTTP session."""
        self.session.close()

    def __enter__(self):
        return self

    def __exit__(self, exc_type, exc_val, exc_tb):
        self.close()


# Singleton instance for simple usage
_default_client: Optional[SIEMHttpClient] = None


def get_client(url: str = None) -> SIEMHttpClient:
    """
    Get the default HTTP client instance.

    Args:
        url: Optional API URL override

    Returns:
        SIEMHttpClient instance
    """
    global _default_client
    
    if _default_client is None or url:
        _default_client = SIEMHttpClient(base_url=url)
    
    return _default_client


def send_log(log_data: Dict[str, Any], url: str = None) -> bool:
    """
    Convenience function to send a log.

    Args:
        log_data: Log data dictionary
        url: Optional API URL override

    Returns:
        True if successful
    """
    client = get_client(url)
    return client.send_log(log_data)
