import json
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent

def load_config():
    with open(ROOT / "config/cyberlab.json") as f:
        return json.load(f)

def main():
    config = load_config()
    print("=" * 45)
    print("       INFINITY CYBERLAB")
    print("=" * 45)
    print("Version:", config["version"])
    print("Plataforma:", config["platform"])
    print("\nSubsistemas:")
    for name, enabled in config["modules"].items():
        print(f"  [{'ON' if enabled else 'OFF'}] {name}")
    print("\nCyberLab inicializado.")

if __name__ == "__main__":
    main()
