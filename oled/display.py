#!/usr/bin/env python3
"""CNC Controller OLED display — polls the web API and shows status on the Waveshare 2.23inch OLED HAT."""

import time
import json
import urllib.request
import urllib.error
import base64

from luma.core.interface.serial import spi
from luma.oled.device import ssd1305
from PIL import Image, ImageDraw, ImageFont

# --- Config ---
API_URL = "http://localhost:8080/api/run/status"
API_USER = "zoran"
API_PASS = "yugo45ab"
REFRESH_INTERVAL = 1  # seconds

# --- OLED setup (Waveshare 2.23inch OLED HAT, SPI, 128x32) ---
serial = spi(device=0, port=0, gpio_DC=24, gpio_RST=25)
device = ssd1305(serial, width=128, height=32)

# Use default PIL font (built-in, no ttf file needed)
font_small = ImageFont.load_default()


def fetch_status():
    """Fetch status JSON from the CNC web API."""
    credentials = base64.b64encode(f"{API_USER}:{API_PASS}".encode()).decode()
    req = urllib.request.Request(API_URL)
    req.add_header("Authorization", f"Basic {credentials}")
    with urllib.request.urlopen(req, timeout=3) as resp:
        return json.loads(resp.read())


def draw_status(status):
    """Render status onto the OLED display."""
    img = Image.new("1", (device.width, device.height), 0)
    draw = ImageDraw.Draw(img)

    state = status.get("state", "?")
    workflow = status.get("workflowName", "")
    step = status.get("currentStep", "")
    positions = status.get("positions", {})

    # Status letter: R=Running, P=Paused, S=Stopped, F=Finished
    status_letter = {"RUNNING": "R", "PAUSED": "P", "STOPPED": "S", "FINISHED": "F"}.get(state, "")

    # Line 1: workflow name + status letter in brackets
    wf = workflow if workflow else "No workflow"
    line1 = f"{wf} ({status_letter})" if status_letter else wf

    # Line 2: current step name
    line2 = step if step else ""

    # Line 3: axis positions
    pos_parts = [f"{k[0]}:{v:.0f}" for k, v in positions.items()]
    line3 = " ".join(pos_parts)

    draw.text((0, 0), line1[:21], fill=1, font=font_small)
    draw.text((0, 11), line2[:21], fill=1, font=font_small)
    draw.text((0, 22), line3[:21], fill=1, font=font_small)

    device.display(img)


def draw_message(msg):
    """Show a simple centered message."""
    img = Image.new("1", (device.width, device.height), 0)
    draw = ImageDraw.Draw(img)
    draw.text((0, 10), msg[:21], fill=1, font=font_small)
    device.display(img)


def main():
    print("CNC OLED display started. Ctrl+C to stop.")
    draw_message("CNC Controller")
    time.sleep(1)

    while True:
        try:
            status = fetch_status()
            draw_status(status)
        except urllib.error.URLError:
            draw_message("Server offline")
        except Exception as e:
            draw_message(f"Err: {str(e)[:15]}")
        time.sleep(REFRESH_INTERVAL)


if __name__ == "__main__":
    try:
        main()
    except KeyboardInterrupt:
        device.clear()
        print("\nOLED display stopped.")
