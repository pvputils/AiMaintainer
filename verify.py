"""Check nested Fabric metadata after a root build."""
from io import BytesIO
import json
from pathlib import Path
from zipfile import ZipFile

expected = {"directionhud-fabric", "armorstatushud-fabric",
            "statuseffecthud-fabric", "saturationdisplay",
            "depth_strider_leggings", "autoclutch"}
version = next(line.split("=", 1)[1].strip() for line in
               Path("mods/DirectionHUD-fabric/gradle.properties").read_text().splitlines()
               if line.startswith("minecraft_version="))
with ZipFile(f"mods/bundle/build/libs/AiMaintainer-{version}.jar") as bundle:
    manifest = json.loads(bundle.read("fabric.mod.json"))
    assert manifest["depends"]["minecraft"] == version
    assert len(manifest["jars"]) == len(expected)
    for entry in manifest["jars"]:
        with ZipFile(BytesIO(bundle.read(entry["file"]))) as jar:
            mod = json.loads(jar.read("fabric.mod.json"))
            assert mod["depends"]["minecraft"] == version, mod
            expected.remove(mod["id"])
            assert jar.testzip() is None
            print(mod["id"], mod["version"])
    assert not expected, expected
