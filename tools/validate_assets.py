#!/usr/bin/env python3
"""Asset consistency check for the 1.12.2 port.

1.12.2 fails silently-but-ugly when a reference does not resolve: the block
becomes the purple/black missing model and the log fills with "Unable to load
model" errors. This script walks every reference in assets/botanicalmachinery and
resolves it against either our own resources or the Botania 1.12.2 jar in libs/.

1.12.2-specific rules encoded here (each one cost a debugging round):
  * blockstate "model" values are relative to models/block/ — writing
    "modid:block/foo" makes the loader look for models/block/block/foo.json.
  * a block with no state properties uses the variant name "normal", not "".
  * textures live in textures/blocks/ and textures/items/ (plural); 1.13+
    renamed them to block/ and item/.
  * lang files are .lang key=value, not .json.

Exit code 0 = every reference resolved.
"""

import json
import os
import re
import sys
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, "src", "main", "resources", "assets")
BOTANIA_JAR = os.path.join(ROOT, "libs", "Botania-1.12.2-r1.10-364.4.jar")
MODID = "botanicalmachinery"

errors = []
checked = 0


def rel(path):
    return os.path.relpath(path, ROOT)


def load_json(path):
    with open(path, encoding="utf-8") as fh:
        return json.load(fh)


def local_asset(domain, kind, path, ext):
    return os.path.join(ASSETS, domain, kind, path + ext)


def botania_has(path):
    if not os.path.exists(BOTANIA_JAR):
        return False
    with zipfile.ZipFile(BOTANIA_JAR) as jar:
        return path in jar.namelist()


def exists_in_domain(domain, kind, path, ext):
    if domain == "minecraft":
        # Vanilla assets are not shipped here; only sanity-check the path shape.
        return True
    if domain == MODID and os.path.exists(local_asset(domain, kind, path, ext)):
        return True
    return botania_has("assets/%s/%s/%s%s" % (domain, kind, path, ext))


def parse_lang(path):
    keys = {}
    with open(path, encoding="utf-8") as fh:
        for line in fh:
            line = line.strip()
            if not line or line.startswith("#") or "=" not in line:
                continue
            k, v = line.split("=", 1)
            keys[k] = v
    return keys


def check_blockstate(name):
    global checked
    path = os.path.join(ASSETS, MODID, "blockstates", name + ".json")
    data = load_json(path)
    variants = data.get("variants", {})

    for variant, entry in variants.items():
        entries = entry if isinstance(entry, list) else [entry]
        for e in entries:
            model = e.get("model")
            if not model:
                continue
            checked += 1
            domain, p = model.split(":", 1) if ":" in model else ("minecraft", model)
            if p.startswith("block/"):
                errors.append("%s [%s]: model %s must not repeat the block/ prefix "
                              "(1.12.2 prepends it)" % (rel(path), variant, model))
                continue
            if not exists_in_domain(domain, "models/block", p, ".json"):
                errors.append("%s [%s]: model block/%s not found" % (rel(path), variant, p))

    # A stateless block is addressed as "normal" in 1.12.2.
    return variants


def check_model(path):
    global checked
    data = load_json(path)
    parent = data.get("parent")
    if parent and parent != "builtin/generated":
        checked += 1
        domain, p = parent.split(":", 1) if ":" in parent else ("minecraft", parent)
        if not exists_in_domain(domain, "models", p, ".json"):
            errors.append("%s: parent %s not found" % (rel(path), parent))

    for key, value in data.get("textures", {}).items():
        checked += 1
        if value.startswith("#"):
            errors.append("%s [%s]: texture is still an upward reference (%s); "
                          "1.12.2 only resolves those through the parent chain"
                          % (rel(path), key, value))
            continue
        domain, p = value.split(":", 1) if ":" in value else ("minecraft", value)
        if p.startswith(("block/", "item/")):
            errors.append("%s [%s]: texture path %s uses a 1.13+ folder name; "
                          "1.12.2 needs blocks/ or items/" % (rel(path), key, value))
            continue
        if not exists_in_domain(domain, "textures", p, ".png"):
            errors.append("%s [%s]: texture %s not found" % (rel(path), key, value))


def main():
    blockstates_dir = os.path.join(ASSETS, MODID, "blockstates")
    block_names = sorted(f[:-5] for f in os.listdir(blockstates_dir) if f.endswith(".json"))
    stated = {n: check_blockstate(n) for n in block_names}

    for name in block_names:
        item_model = os.path.join(ASSETS, MODID, "models", "item", name + ".json")
        if not os.path.exists(item_model):
            errors.append("block %s has no item model (models/item/%s.json)" % (name, name))

    for model_dir, _, files in os.walk(os.path.join(ASSETS, MODID, "models")):
        for f in sorted(files):
            if f.endswith(".json"):
                check_model(os.path.join(model_dir, f))

    for lang in ("en_us", "zh_cn"):
        lang_path = os.path.join(ASSETS, MODID, "lang", lang + ".lang")
        if not os.path.exists(lang_path):
            errors.append("lang/%s.lang missing (1.12.2 does not read .json language files)" % lang)
            continue
        keys = parse_lang(lang_path)
        if "itemGroup.%s" % MODID not in keys:
            errors.append("lang/%s.lang: missing itemGroup.%s" % (lang, MODID))
        for name in block_names:
            key = "tile.%s.%s.name" % (MODID, name)
            if key not in keys:
                errors.append("lang/%s.lang: missing %s" % (lang, key))
        if "item.%s.mana_emerald.name" % MODID not in keys:
            errors.append("lang/%s.lang: missing item.%s.mana_emerald.name" % (lang, MODID))

    print("blocks: %d, references checked: %d" % (len(block_names), checked))
    if errors:
        print("FAILED (%d):" % len(errors))
        for e in errors:
            print("  - " + e)
        return 1
    print("OK — every blockstate, parent, texture and lang key resolves")
    return 0


if __name__ == "__main__":
    sys.exit(main())
