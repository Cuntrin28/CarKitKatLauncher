from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
import os
import re
import socket
import subprocess
import sys
import urllib.error
import urllib.request

ADB_EXE = os.path.join(
    os.environ.get("LOCALAPPDATA", r"C:\Users\Lenovo\AppData\Local"),
    "Android",
    "Sdk",
    "platform-tools",
    "adb.exe",
)
LOCAL_ADB_PORT = 18080
LAN_LISTEN_PORT = 8888


def find_adb():
    if os.path.isfile(ADB_EXE):
        return ADB_EXE
    return "adb"


def get_online_devices(adb):
    out = subprocess.check_output([adb, "devices"], text=True, stderr=subprocess.STDOUT)
    devs = []
    for line in out.splitlines()[1:]:
        parts = line.split()
        if len(parts) >= 2 and parts[1] == "device":
            devs.append(parts[0])
    return devs


def get_lan_ips():
    wifi_ips = []
    other_ips = []
    try:
        out = subprocess.check_output(["ipconfig"], text=True, errors="ignore")
        in_wifi = False
        in_vmware = False
        for line in out.splitlines():
            if line and not line.startswith(" "):
                low = line.lower()
                in_wifi = ("wi-fi" in low or "wlan" in low or "wireless" in low)
                in_vmware = ("vmware" in low or "virtualbox" in low or "vethernet" in low)
            m = re.search(r"IPv4[^:]*:\s*([0-9]+\.[0-9]+\.[0-9]+\.[0-9]+)", line)
            if m:
                ip = m.group(1)
                if ip.startswith("127.") or in_vmware:
                    continue
                if in_wifi:
                    wifi_ips.append(ip)
                else:
                    other_ips.append(ip)
    except Exception:
        pass
    return wifi_ips if wifi_ips else other_ips


def setup_adb_forward():
    adb = find_adb()
    devs = get_online_devices(adb)
    if not devs:
        subprocess.run([adb, "connect", "127.0.0.1:5555"], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        devs = get_online_devices(adb)

    if not devs:
        print("Chua thay gia lap nao online!")
        print("- Neu dung Android Studio Emulator: hay mo AVD len truoc.")
        print("- Neu dung BlueStacks: vao Settings -> Advanced -> bat Android Debug Bridge (ADB).")
        sys.exit(1)

    serial = devs[0]
    print("Da ket noi gia lap:", serial)

    forwarded_port = None
    for remote_port in (8080, 8081, 8082, 8888):
        subprocess.run([adb, "-s", serial, "forward", "--remove", f"tcp:{LOCAL_ADB_PORT}"],
                       stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        subprocess.run([adb, "-s", serial, "forward", f"tcp:{LOCAL_ADB_PORT}", f"tcp:{remote_port}"],
                       check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        try:
            with urllib.request.urlopen(f"http://127.0.0.1:{LOCAL_ADB_PORT}/api/status", timeout=2) as r:
                if r.status == 200:
                    forwarded_port = remote_port
                    break
        except Exception:
            continue

    if forwarded_port is None:
        subprocess.run([adb, "-s", serial, "forward", f"tcp:{LOCAL_ADB_PORT}", "tcp:8080"],
                       check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        print("Canh bao: Chua thay Car Launcher mo cong 8080 (hay mo app Car Launcher trong gia lap).")
    else:
        print(f"Da bat cau noi voi Car Launcher (cong {forwarded_port} trong gia lap).")


class BridgeHandler(BaseHTTPRequestHandler):
    protocol_version = "HTTP/1.1"

    def _proxy(self, method):
        target = f"http://127.0.0.1:{LOCAL_ADB_PORT}{self.path}"
        length = int(self.headers.get("Content-Length", "0") or "0")
        body = self.rfile.read(length) if length > 0 else None

        req = urllib.request.Request(target, data=body, method=method)
        ct = self.headers.get("Content-Type")
        if ct:
            req.add_header("Content-Type", ct)

        try:
            with urllib.request.urlopen(req, timeout=25) as resp:
                data = resp.read()
                self.send_response(resp.status)
                for k, v in resp.getheaders():
                    kl = k.lower()
                    if kl in ("content-length", "transfer-encoding", "connection"):
                        continue
                    self.send_header(k, v)
                self.send_header("Content-Length", str(len(data)))
                self.send_header("Connection", "close")
                self.end_headers()
                self.wfile.write(data)
        except urllib.error.HTTPError as e:
            data = e.read()
            self.send_response(e.code)
            self.send_header("Content-Type", "text/plain; charset=utf-8")
            self.send_header("Content-Length", str(len(data)))
            self.send_header("Connection", "close")
            self.end_headers()
            self.wfile.write(data)
        except Exception as e:
            msg = f"Loi ket noi gia lap: {e}".encode("utf-8", "ignore")
            self.send_response(502)
            self.send_header("Content-Type", "text/plain; charset=utf-8")
            self.send_header("Content-Length", str(len(msg)))
            self.send_header("Connection", "close")
            self.end_headers()
            self.wfile.write(msg)

    def do_GET(self):
        self._proxy("GET")

    def do_POST(self):
        self._proxy("POST")

    def log_message(self, fmt, *args):
        print(f"[iPhone -> Gia lap] {self.address_string()} {fmt % args}", flush=True)


def main():
    setup_adb_forward()

    ThreadingHTTPServer.allow_reuse_address = False
    srv = None
    bound_port = LAN_LISTEN_PORT
    for candidate_port in (8888, 8889, 8890, 8891, 8090):
        try:
            srv = ThreadingHTTPServer(("0.0.0.0", candidate_port), BridgeHandler)
            bound_port = candidate_port
            break
        except OSError:
            continue

    if srv is None:
        print("Khong mo duoc cong mang tu 8888..8891!")
        sys.exit(1)

    ips = get_lan_ips()
    print("\n====================================================")
    print("Tren iPhone (cung mang Wi-Fi), mo Safari va truy cap:")
    if ips:
        for ip in ips:
            print(f"  -> http://{ip}:{bound_port}")
    else:
        print(f"  -> http://<IP-WiFi-may-tinh>:{bound_port}")
    print("\nQUAN TRONG: Neu Safari quay mai khong vao duoc:")
    print("1) Vao Settings Windows -> Network & internet -> Wi-Fi -> chon mang dang ket noi")
    print("   -> doi Network profile tu Public sang Private (Rieng tu).")
    print("2) Hoac trong hop thoai Windows Firewall, tick ca Public & Private -> Allow access.")
    print("Nhan Ctrl+C de dung cau noi.")
    print("====================================================\n", flush=True)

    try:
        srv.serve_forever()
    except KeyboardInterrupt:
        pass
    finally:
        srv.server_close()


if __name__ == "__main__":
    main()
