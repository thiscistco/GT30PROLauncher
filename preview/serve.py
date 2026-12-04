#!/usr/bin/env python3
"""Static server untuk preview — header no-store agar browser/proxy
selalu memuat versi terbaru (tanpa cache 304)."""
import http.server
import os
import socketserver
import subprocess
import sys
import threading
from urllib.parse import urlsplit

THEME_LOCK = threading.Lock()
THEME_SCRIPT = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'tools', 'generate_theme.py')


class NoCacheHandler(http.server.SimpleHTTPRequestHandler):
    def sync_theme(self):
        if urlsplit(self.path).path not in ('/', '/index.html', '/theme-tokens.css'):
            return True
        with THEME_LOCK:
            result = subprocess.run([sys.executable, THEME_SCRIPT], capture_output=True, text=True)
        if result.returncode:
            self.log_error('Shared theme generation failed: %s', result.stderr.strip())
            self.send_error(503, 'Tema bersama tidak valid; periksa design/theme.json')
            return False
        return True

    def do_GET(self):
        if self.sync_theme():
            super().do_GET()

    def do_HEAD(self):
        if self.sync_theme():
            super().do_HEAD()

    def end_headers(self):
        self.send_header("Cache-Control", "no-store, no-cache, must-revalidate, max-age=0")
        self.send_header("Pragma", "no-cache")
        self.send_header("Expires", "0")
        super().end_headers()


if __name__ == "__main__":
    os.chdir(os.path.dirname(os.path.abspath(__file__)))
    socketserver.TCPServer.allow_reuse_address = True
    port = int(os.environ.get("PORT", "8080"))
    with socketserver.ThreadingTCPServer(("0.0.0.0", port), NoCacheHandler) as httpd:
        print(f"Preview siap pada port {port}", flush=True)
        httpd.serve_forever()
