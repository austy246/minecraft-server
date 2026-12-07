"""Vyrobi balicky pro hrace. Obsahuji jen Forge a AutoModpack: ostatni mody si hra
stahne ze serveru pri prvnim pripojeni (a pri kazde zmene na serveru).

  zeme-<verze>.mrpack          modpack pro Modrinth App / Prism Launcher (Forge si stahne sam)
  zeme-minecraft-<verze>.zip   slozka do .minecraft: Forge uz nainstalovany (pro TLauncher, SKlauncher, ...)

Pouziti:
  python -I build_client_packs.py <slozka s mody> <forge installer.jar> <vystupni slozka> [--verze 1.0.0]

Mody ve slozce musi mit stejne SHA-1 jako v mods.txt. Instalace Forge potrebuje java na PATH a internet.
"""
import argparse
import hashlib
import json
import shutil
import struct
import subprocess
import sys
import tempfile
import urllib.request
import zipfile
from pathlib import Path

MINECRAFT = "1.20.1"
FORGE = "47.4.28"
NAME = "Zeme"
SERVER_NAME = "Zeme"
SERVER_ADDRESS = "kitchen-bases.gl.joinmc.link"
MODS_TXT = Path(__file__).with_name("mods.txt")


def client_mods():
    mods = []
    for line in MODS_TXT.read_text(encoding="utf-8").splitlines():
        line = line.strip()
        if not line or line.startswith("#"):
            continue
        url, name, sha1, side = line.split()
        if name.startswith("automodpack-"):
            mods.append({"url": url, "name": name, "sha1": sha1, "side": side})
    return mods


def digest(path, algo):
    h = hashlib.new(algo)
    with open(path, "rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()


def nbt_string(s):
    b = s.encode("utf-8")
    return struct.pack(">H", len(b)) + b


def servers_dat():
    """servers.dat (nekomprimovane NBT) s jednim serverem."""
    entry = (b"\x08" + nbt_string("name") + nbt_string(SERVER_NAME)
             + b"\x08" + nbt_string("ip") + nbt_string(SERVER_ADDRESS)
             + b"\x00")
    servers = b"\x09" + nbt_string("servers") + b"\x0a" + struct.pack(">i", 1) + entry
    return b"\x0a" + nbt_string("") + servers + b"\x00"


def build_mrpack(mods, mods_dir, out, version):
    files = []
    for m in mods:
        jar = mods_dir / m["name"]
        files.append({
            "path": "mods/" + m["name"],
            "hashes": {"sha1": m["sha1"], "sha512": digest(jar, "sha512")},
            "env": {"client": "required", "server": "required" if m["side"] == "oba" else "unsupported"},
            "downloads": [m["url"]],
            "fileSize": jar.stat().st_size,
        })
    index = {
        "formatVersion": 1,
        "game": "minecraft",
        "versionId": version,
        "name": NAME,
        "summary": "Server Zeme: mapa sveta, Create, Alex's Mobs",
        "files": files,
        "dependencies": {"minecraft": MINECRAFT, "forge": FORGE},
    }
    path = out / f"zeme-{version}.mrpack"
    with zipfile.ZipFile(path, "w", zipfile.ZIP_DEFLATED) as z:
        z.writestr("modrinth.index.json", json.dumps(index, indent=2))
        z.writestr("overrides/servers.dat", servers_dat())
    return path


def add_vanilla_json(mc):
    """Forge installer stahne jen 1.20.1.jar, launchery bez internetu k Mojangu potrebuji i 1.20.1.json."""
    def get(url):
        req = urllib.request.Request(url, headers={"User-Agent": "zeme-pack-builder"})
        with urllib.request.urlopen(req, timeout=60) as r:
            return r.read()
    manifest = json.loads(get("https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"))
    url = next(v["url"] for v in manifest["versions"] if v["id"] == MINECRAFT)
    data = get(url)
    jar = mc / "versions" / MINECRAFT / f"{MINECRAFT}.jar"
    if digest(jar, "sha1") != json.loads(data)["downloads"]["client"]["sha1"]:
        sys.exit(f"{jar.name} nesedi s {MINECRAFT}.json od Mojangu")
    (jar.parent / f"{MINECRAFT}.json").write_bytes(data)


def build_minecraft_zip(mods, mods_dir, installer, out, version):
    with tempfile.TemporaryDirectory() as tmp:
        mc = Path(tmp) / "mc"
        mc.mkdir()
        (mc / "launcher_profiles.json").write_text('{"profiles":{}}', encoding="utf-8")
        log = Path(tmp) / "forge-install.log"
        with open(log, "w", encoding="utf-8") as f:
            r = subprocess.run(["java", "-jar", str(installer), "--installClient", str(mc)],
                               cwd=tmp, stdout=f, stderr=subprocess.STDOUT)
        if r.returncode != 0 or not (mc / "versions" / f"{MINECRAFT}-forge-{FORGE}").is_dir():
            sys.exit("Instalace Forge selhala:\n" + log.read_text(encoding="utf-8")[-3000:])
        add_vanilla_json(mc)

        path = out / f"zeme-minecraft-{version}.zip"
        with zipfile.ZipFile(path, "w", zipfile.ZIP_DEFLATED) as z:
            for folder in ("versions", "libraries"):
                for f in sorted((mc / folder).rglob("*")):
                    if f.is_file():
                        z.write(f, f.relative_to(mc).as_posix())
            for m in mods:
                z.write(mods_dir / m["name"], "mods/" + m["name"])
        return path


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("mods_dir", type=Path)
    ap.add_argument("installer", type=Path)
    ap.add_argument("out", type=Path)
    ap.add_argument("--verze", default="1.0.0")
    a = ap.parse_args()
    a.mods_dir, a.installer, a.out = a.mods_dir.resolve(), a.installer.resolve(), a.out.resolve()

    mods = client_mods()
    for m in mods:
        jar = a.mods_dir / m["name"]
        if not jar.is_file():
            sys.exit(f"Chybi {jar}")
        if digest(jar, "sha1") != m["sha1"]:
            sys.exit(f"Spatne SHA-1: {jar}")
    a.out.mkdir(parents=True, exist_ok=True)

    p = build_mrpack(mods, a.mods_dir, a.out, a.verze)
    print(f"{p}  {p.stat().st_size / 1e6:.1f} MB")
    p = build_minecraft_zip(mods, a.mods_dir, a.installer, a.out, a.verze)
    print(f"{p}  {p.stat().st_size / 1e6:.1f} MB")


if __name__ == "__main__":
    main()
