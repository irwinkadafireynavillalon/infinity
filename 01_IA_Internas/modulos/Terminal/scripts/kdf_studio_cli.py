#!/usr/bin/env python3
import os, sys, json, time, urllib.request, urllib.error, subprocess

BASE_DIR = os.path.expanduser("~/.kdf-studio")
ENV_FILE = os.path.join(BASE_DIR, ".env")
SERVER_SCRIPT = os.path.join(BASE_DIR, "bin", "kdf_studio_server.py")
PID_FILE = os.path.join(BASE_DIR, "server.pid")

def load_env():
    env = {"KDF_STUDIO": "localhost:4250", "IA_LUX": "gemma-2-2b"}
    if os.path.exists(ENV_FILE):
        with open(ENV_FILE, "r") as f:
            for line in f:
                if line.strip() and not line.startswith("#") and "=" in line:
                    k, v = line.split("=", 1)
                    env[k.strip()] = v.strip().strip('"').strip("'")
    return env

def get_endpoint():
    target = load_env().get("KDF_STUDIO", "localhost:4250")
    return target if target.startswith("http") else f"http://{target}"

def is_online(url):
    try:
        with urllib.request.urlopen(f"{url}/health", timeout=0.4) as resp:
            return resp.status == 200
    except Exception:
        return False

def ensure_server():
    url = get_endpoint()
    if is_online(url): return url
    p = subprocess.Popen(["python3", SERVER_SCRIPT], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, preexec_fn=os.setpgrp)
    with open(PID_FILE, "w") as f: f.write(str(p.pid))
    for _ in range(15):
        time.sleep(0.3)
        if is_online(url): return url
    return None

def main():
    args = sys.argv[1:]
    if not args: return
    cmd = args[0].lower()
    if cmd == "status":
        print("ONLINE" if is_online(get_endpoint()) else "OFFLINE")
        return
    if cmd == "stop":
        if os.path.exists(PID_FILE):
            try:
                os.kill(int(open(PID_FILE).read().strip()), 15)
            except Exception:
                pass
            os.remove(PID_FILE)
        return
    if cmd == "start":
        ensure_server()
        return
    url = ensure_server()
    if not url:
        print("Error: Desconectado")
        sys.exit(1)
    prompt = " ".join(args[1:]) if cmd in ("ogot", "ia-lux") else " ".join(args)
    payload = json.dumps({"prompt": prompt}).encode("utf-8")
    req = urllib.request.Request(f"{url}/v1/chat/completions", data=payload, headers={"Content-Type": "application/json"})
    try:
        with urllib.request.urlopen(req, timeout=180) as resp:
            data = json.loads(resp.read().decode("utf-8"))
            print(data.get("response", ""))
    except Exception as e:
        print(f"Error: {e}")

if __name__ == "__main__":
    main()
