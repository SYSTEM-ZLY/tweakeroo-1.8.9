# -*- coding: utf-8 -*-
"""Split the reobfuscated build output into two installable Forge 1.8.9 mods."""
import json
import os
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "build", "libs", "tweakeroo189-2.0.0.jar")
OUT = os.path.join(ROOT, "build", "dist")

MALILIB_INFO = [{
    "modid": "malilib189",
    "name": "MaLiLib 1.8.9 Rewrite",
    "description": "Lightweight from-scratch MaLiLib replacement for the Tweakeroo 1.8.9 rewrite.",
    "version": "2.0.0",
    "mcversion": "1.8.9",
    "url": "",
    "updateUrl": "",
    "authorList": ["rewrite"],
    "credits": "Original MaLiLib by masa (LGPL-3.0)",
    "logoFile": "",
    "screenshots": [],
    "dependencies": []
}]

TWEAKEROO_INFO = [{
    "modid": "tweakeroo189",
    "name": "Tweakeroo 1.8.9 Rewrite",
    "description": "Source-rewrite of Tweakeroo client tweaks for Minecraft 1.8.9.",
    "version": "2.0.0",
    "mcversion": "1.8.9",
    "url": "",
    "updateUrl": "",
    "authorList": ["rewrite"],
    "credits": "Original Tweakeroo by masa (LGPL-3.0)",
    "logoFile": "",
    "screenshots": [],
    "dependencies": ["malilib189"]
}]


def write_jar(path, entries, info, mixin_configs=None):
    manifest = "Manifest-Version: 1.0\r\n"
    if mixin_configs:
        # Sponge Mixin's Tweaker also reads MixinConfigs from the manifest.
        manifest += "MixinConfigs: %s\r\n" % mixin_configs
    manifest += "\r\n"
    with zipfile.ZipFile(path, "w", zipfile.ZIP_DEFLATED) as out:
        out.writestr("META-INF/MANIFEST.MF", manifest)
        out.writestr("mcmod.info", json.dumps(info, indent=2))
        for name, data in entries:
            out.writestr(name, data)


def main():
    if not os.path.isfile(SRC):
        raise SystemExit("Build output not found: " + SRC)
    if not os.path.isdir(OUT):
        os.makedirs(OUT)

    mali, tweak = [], []
    mixin_resources = ("mixins.tweakeroo189.json", "mixins.tweakeroo189.refmap.json")
    with zipfile.ZipFile(SRC, "r") as src:
        for item in src.infolist():
            name = item.filename
            if name.startswith("fi/dy/masa/malilib/"):
                mali.append((name, src.read(name)))
            elif name.startswith("fi/dy/masa/tweakeroo/"):
                tweak.append((name, src.read(name)))
            elif name in mixin_resources:
                # Mixin config + refmap must ship inside the tweakeroo jar.
                tweak.append((name, src.read(name)))

    mali_path = os.path.join(OUT, "malilib189-1.8.9-2.0.0.jar")
    tweak_path = os.path.join(OUT, "tweakeroo189-1.8.9-2.0.0.jar")
    write_jar(mali_path, mali, MALILIB_INFO)
    write_jar(tweak_path, tweak, TWEAKEROO_INFO, "mixins.tweakeroo189.json")

    for path, entries in ((mali_path, mali), (tweak_path, tweak)):
        print("%s : %d classes, %d bytes" % (path, len(entries), os.path.getsize(path)))


if __name__ == "__main__":
    main()
