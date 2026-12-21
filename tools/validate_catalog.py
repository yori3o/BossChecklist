"""Strict, offline validation of the shipped catalog and (optionally) all ten jars."""
from __future__ import annotations

import argparse
import json
import math
from pathlib import Path
import re
import struct
import zipfile

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "src/main/resources"
ASSETS = RES / "assets/boss_checklist"
TARGETS = {f"{v}-{loader}" for v in ("1.21.1", "26.1", "26.2", "26.3", "26.4") for loader in ("fabric", "neoforge")}
ID = re.compile(r"[a-z0-9_.-]+:[a-z0-9/._-]+\Z")
FIELDS = {"id", "drops", "scale", "y_offset", "broken_model", "rotate_y", "additional_info", "position", "wiki_link", "health", "armor", "type", "mod_version", "mod_versions", "legacy_scale", "legacy_y_offset"}


def unique_object(pairs):
    result = {}
    for key, value in pairs:
        if key in result:
            raise ValueError(f"Duplicate JSON property: {key}")
        result[key] = value
    return result


def load(path):
    return json.loads(path.read_text(encoding="utf-8"), object_pairs_hook=unique_object,
                      parse_constant=lambda value: (_ for _ in ()).throw(ValueError(f"Invalid JSON number: {value}")))


def validate():
    bosses = load(ASSETS / "bosses.json")
    server_ids = load(RES / "data/boss_checklist/server_bosses_ids.json")
    languages = {p.stem: load(p) for p in (ASSETS / "lang").glob("*.json")}
    errors = []

    def require(condition, text):
        if not condition:
            errors.append(text)

    ids = [boss.get("id") for boss in bosses]
    require(len(ids) == len(set(ids)), "Duplicate boss IDs")
    require(len(server_ids) == len(set(server_ids)), "Duplicate server boss IDs")
    require(set(server_ids) == set(ids), f"Client/server ID mismatch: {set(ids) ^ set(server_ids)}")
    positions = []
    for boss in bosses:
        entity = boss.get("id", "")
        require(isinstance(entity, str) and bool(ID.fullmatch(entity)), f"Invalid entity ID: {entity}")
        require(not (boss.keys() - FIELDS), f"{entity}: unknown fields {boss.keys() - FIELDS}")
        for field in ("scale", "legacy_scale"):
            if field in boss:
                require(type(boss[field]) is int and 0 < boss[field] <= 200, f"{entity}: invalid {field}")
        for field in ("y_offset", "legacy_y_offset", "rotate_y", "health", "armor"):
            if field in boss:
                require(type(boss[field]) is int, f"{entity}: {field} must be an integer")
        for field in ("broken_model", "additional_info"):
            if field in boss:
                require(type(boss[field]) is bool, f"{entity}: {field} must be a boolean")
        require(boss.get("type", 1) in (1, 2), f"{entity}: invalid boss type")
        position = boss.get("position")
        require(type(position) in (int, float) and math.isfinite(position), f"{entity}: invalid position")
        positions.append(position)
        drops = boss.get("drops")
        require(isinstance(drops, list) and len(drops) == len(set(drops)), f"{entity}: missing or duplicate drops")
        for drop in drops or []:
            parts = drop.split("#")
            require(bool(ID.fullmatch(parts[0])) and len(parts) <= 2, f"{entity}: invalid drop {drop!r}")
            if len(parts) == 2:
                chance = parts[1]
                require(bool(re.fullmatch(r"(?:\d+(?:\.\d+)?)%", chance)) and 0 < float(chance[:-1]) <= 100,
                        f"{entity}: invalid chance {drop!r}")
        versions = boss.get("mod_versions", {})
        require(isinstance(versions, dict) and not (versions.keys() - TARGETS), f"{entity}: invalid version targets")
        require(all(isinstance(v, str) and v.strip() for v in versions.values()), f"{entity}: empty mod version")
        wiki = boss.get("wiki_link", "")
        require(not wiki or wiki.startswith(("https://", "http://")), f"{entity}: invalid wiki URL")
        suffix = entity.replace(":", "_")
        for language, data in languages.items():
            for stem, ending in (("boss", suffix), ("summon", suffix), ("mod", entity.split(":")[0])):
                key = f"boss_checklist.{stem}.{ending}"
                require(bool(data.get(key, "").strip()), f"{language}: missing {key}")
            if boss.get("additional_info"):
                key = f"boss_checklist.info.{suffix}"
                require(bool(data.get(key, "").strip()), f"{language}: missing {key}")
        if boss.get("broken_model"):
            require((ASSETS / f"textures/gui/bosses/{suffix}.png").is_file(), f"{entity}: missing fallback texture")
    require(positions == sorted(positions), "Catalog must be sorted by position")
    require(len(positions) == len(set(positions)), "Duplicate progression positions")
    if errors:
        raise ValueError("\n".join(errors))
    print(f"Catalog OK: {len(bosses)} bosses, {len(set(i.split(':')[0] for i in ids))} namespaces, {len(languages)} languages; client/server IDs match.")


def artifacts(folder):
    jars = sorted(path for path in folder.glob("*.jar") if not path.name.endswith("-sources.jar"))
    if len(jars) != len(TARGETS):
        raise ValueError(f"Expected ten mod jars in {folder}, got {len(jars)}")
    targets = set()
    for jar in jars:
        loader = "neoforge" if "-neoforge-" in jar.name else "fabric"
        game = jar.name.split("+", 1)[1].removesuffix(".jar")
        target = f"{'26.1' if game == '26.1.2' else '26.4' if game == '26.4.1' else game}-{loader}"
        targets.add(target)
        major = 65 if game == "1.21.1" else 69
        forbidden = b"net/fabricmc/" if loader == "neoforge" else b"net/neoforged/"
        with zipfile.ZipFile(jar) as z:
            names = set(z.namelist())
            if any("com/example/" in n or "assets/template/" in n for n in names):
                raise ValueError(f"{jar.name}: leftover template files")
            for name in names:
                if name.endswith(".class"):
                    data = z.read(name)
                    if struct.unpack(">H", data[6:8])[0] != major or forbidden in data:
                        raise ValueError(f"{jar.name}: wrong Java version or loader reference in {name}")
            json.loads(z.read("assets/boss_checklist/bosses.json"), object_pairs_hook=unique_object)
            mixins = json.loads(z.read("boss_checklist.mixins.json"))
            for name in mixins["mixins"] + mixins["client"]:
                path = mixins["package"].replace(".", "/") + "/" + name + ".class"
                if path not in names:
                    raise ValueError(f"{jar.name}: missing mixin {name}")
            if "DeleteWorldMixin" not in mixins["client"]:
                raise ValueError(f"{jar.name}: client-only world deletion mixin on server")
            if loader == "fabric":
                metadata = json.loads(z.read("fabric.mod.json"))
                if metadata["id"] != "boss_checklist" or "META-INF/neoforge.mods.toml" in names:
                    raise ValueError(f"{jar.name}: wrong Fabric metadata")
                if game == "1.21.1" and "boss_checklist.refmap.json" not in names:
                    raise ValueError(f"{jar.name}: missing obfuscation refmap")
            elif "fabric.mod.json" in names or "META-INF/neoforge.mods.toml" not in names:
                raise ValueError(f"{jar.name}: wrong NeoForge metadata")
        print(f"Jar OK: {jar.name}")
    if targets != TARGETS:
        raise ValueError(f"Wrong target matrix: {targets ^ TARGETS}")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--artifacts", type=Path)
    args = parser.parse_args()
    validate()
    if args.artifacts:
        artifacts(args.artifacts)
