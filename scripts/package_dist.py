import json
import os
import zipfile


def build_mc_patch(version_json_path):
    with open(version_json_path, "r", encoding="utf-8") as f:
        vjson = json.load(f)

    # Filter out LWJGL/JInput libraries since Prism/MultiMC's org.lwjgl component provides them cross-platform
    extra_libs = []
    for lib in vjson.get("libraries", []):
        name = lib.get("name", "")
        if name.startswith(("org.lwjgl.", "net.java.jinput:", "net.java.jutils:")):
            continue
        entry = {"name": name}
        if "downloads" in lib and "artifact" in lib["downloads"]:
            entry["downloads"] = {"artifact": lib["downloads"]["artifact"]}
        if "url" in lib:
            entry["url"] = lib["url"]
        extra_libs.append(entry)

    client_dl = vjson["downloads"]["client"]
    return {
        "assetIndex": vjson["assetIndex"],
        "compatibleJavaMajors": [8],
        "compatibleJavaName": "jre-legacy",
        "formatVersion": 1,
        "libraries": extra_libs,
        "mainClass": vjson["mainClass"],
        "mainJar": {
            "downloads": {
                "artifact": {
                    "sha1": client_dl["sha1"],
                    "size": client_dl["size"],
                    "url": client_dl["url"],
                }
            },
            "name": "com.mojang:minecraft:in-20100223:client",
        },
        "minecraftArguments": (
            "--username ${auth_player_name} --uuid ${auth_uuid} --session ${auth_session} "
            "--version ${version_name} --gameDir ${game_directory} --assetsDir ${assets_root} "
            "--assetIndex ${assets_index_name} --accessToken ${auth_access_token} "
            "--userProperties ${user_properties} --userType ${user_type} --versionType ${version_type}"
        ),
        "name": "Minecraft",
        "releaseTime": vjson["releaseTime"],
        "requires": [
            {
                "suggests": "2.9.4-nightly-20150209",
                "uid": "org.lwjgl",
            }
        ],
        "type": "old_alpha",
        "uid": "net.minecraft",
        "version": "in-20100223",
    }


def build_prism_multimc_zip(mod_jar_path, version_json_path, out_zip_path):
    mc_patch = build_mc_patch(version_json_path)

    jarmod_patch = {
        "formatVersion": 1,
        "jarMods": [
            {
                "MMC-displayname": "inbedev-mod.jar",
                "MMC-filename": "inbedev-mod.jar",
                "MMC-hint": "local",
                "name": "org.multimc.jarmods:inbedev-mod:1.0.0",
            }
        ],
        "name": "Inbedev (jar mod)",
        "uid": "org.multimc.jarmod.inbedev",
        "version": "1.0.0",
    }

    mmc_pack = {
        "components": [
            {
                "cachedName": "LWJGL 2",
                "cachedVersion": "2.9.4-nightly-20150209",
                "cachedVolatile": True,
                "dependencyOnly": True,
                "uid": "org.lwjgl",
                "version": "2.9.4-nightly-20150209",
            },
            {
                "cachedName": "Minecraft",
                "cachedRequires": [
                    {
                        "suggests": "2.9.4-nightly-20150209",
                        "uid": "org.lwjgl",
                    }
                ],
                "cachedVersion": "in-20100223",
                "important": True,
                "uid": "net.minecraft",
                "version": "in-20100223",
            },
            {
                "cachedName": "Inbedev (jar mod)",
                "uid": "org.multimc.jarmod.inbedev",
                "version": "1.0.0",
            },
        ],
        "formatVersion": 1,
    }

    instance_cfg = (
        "[General]\n"
        "ConfigVersion=1.2\n"
        "InstanceType=OneSix\n"
        "iconKey=default\n"
        "name=Minecraft Inbedev (in-20100223)\n"
        "notes=Minecraft Indev 20100223 modded with beds and sleep-only per-world saving (inbedev-saves/). Requires Java 8.\n"
    )

    with open(mod_jar_path, "rb") as f:
        mod_jar_bytes = f.read()

    with zipfile.ZipFile(out_zip_path, "w", zipfile.ZIP_DEFLATED) as zf:
        zf.writestr("instance.cfg", instance_cfg)
        zf.writestr("mmc-pack.json", json.dumps(mmc_pack, indent=4) + "\n")
        zf.writestr("patches/net.minecraft.json", json.dumps(mc_patch, indent=4) + "\n")
        zf.writestr("patches/org.multimc.jarmod.inbedev.json", json.dumps(jarmod_patch, indent=4) + "\n")
        zf.writestr("jarmods/inbedev-mod.jar", mod_jar_bytes)
        zf.writestr(".minecraft/", "")


def build_vanilla_prism_multimc_zip(version_json_path, out_zip_path):
    mc_patch = build_mc_patch(version_json_path)

    mmc_pack = {
        "components": [
            {
                "cachedName": "LWJGL 2",
                "cachedVersion": "2.9.4-nightly-20150209",
                "cachedVolatile": True,
                "dependencyOnly": True,
                "uid": "org.lwjgl",
                "version": "2.9.4-nightly-20150209",
            },
            {
                "cachedName": "Minecraft",
                "cachedRequires": [
                    {
                        "suggests": "2.9.4-nightly-20150209",
                        "uid": "org.lwjgl",
                    }
                ],
                "cachedVersion": "in-20100223",
                "important": True,
                "uid": "net.minecraft",
                "version": "in-20100223",
            },
        ],
        "formatVersion": 1,
    }

    instance_cfg = (
        "[General]\n"
        "ConfigVersion=1.2\n"
        "InstanceType=OneSix\n"
        "iconKey=default\n"
        "name=Minecraft Indev (in-20100223)\n"
        "notes=Unmodded Minecraft Indev 20100223 using LaunchWrapper. Requires Java 8.\n"
    )

    with zipfile.ZipFile(out_zip_path, "w", zipfile.ZIP_DEFLATED) as zf:
        zf.writestr("instance.cfg", instance_cfg)
        zf.writestr("mmc-pack.json", json.dumps(mmc_pack, indent=4) + "\n")
        zf.writestr("patches/net.minecraft.json", json.dumps(mc_patch, indent=4) + "\n")
        zf.writestr(".minecraft/", "")


def main():
    os.makedirs("dist", exist_ok=True)
    reobf_dir = os.path.join("workspace", "minecraft", "reobf")
    orig_jar = os.path.join("workspace", "jars", "minecraft.jar")
    version_json = os.path.join("workspace", "conf", "version.json")
    mod_jar = os.path.join("dist", "inbedev-mod.jar")
    client_jar = os.path.join("dist", "inbedev-client.jar")
    instance_zip = os.path.join("dist", "Inbedev-Prism-MultiMC.zip")
    vanilla_zip = os.path.join("dist", "Indev-20100223-Vanilla-Prism-MultiMC.zip")

    mod_entries = {}
    for root, _, files in os.walk(reobf_dir):
        for fn in files:
            if fn.endswith(".class"):
                full = os.path.join(root, fn)
                arc = os.path.relpath(full, reobf_dir).replace("\\", "/")
                with open(full, "rb") as f:
                    mod_entries[arc] = f.read()

    for res_arc, res_path in [
        ("terrain.png", os.path.join("resources", "terrain.png")),
        ("gui/items.png", os.path.join("resources", "gui", "items.png")),
    ]:
        with open(res_path, "rb") as f:
            mod_entries[res_arc] = f.read()

    # 1. Jar-mod (only modified/new classes + patched textures)
    with zipfile.ZipFile(mod_jar, "w", zipfile.ZIP_DEFLATED) as zf:
        for arc in sorted(mod_entries.keys()):
            zf.writestr(arc, mod_entries[arc])

    # 2. Complete standalone patched client jar (META-INF stripped)
    with zipfile.ZipFile(orig_jar, "r") as zin, zipfile.ZipFile(client_jar, "w", zipfile.ZIP_DEFLATED) as zout:
        written = set()
        for item in zin.infolist():
            name = item.filename
            if name.startswith("META-INF/"):
                continue
            if name in mod_entries:
                zout.writestr(name, mod_entries[name])
                written.add(name)
            else:
                zout.writestr(item, zin.read(name))
                written.add(name)
        for arc in sorted(mod_entries.keys()):
            if arc not in written:
                zout.writestr(arc, mod_entries[arc])

    # 3. EULA-compliant Prism Launcher / MultiMC importable instance zips (Inbedev + Vanilla Indev)
    build_prism_multimc_zip(mod_jar, version_json, instance_zip)
    build_vanilla_prism_multimc_zip(version_json, vanilla_zip)

    print(f"Built {mod_jar} ({len(mod_entries)} entries)")
    print(f"Built {client_jar}")
    print(f"Built {instance_zip}")
    print(f"Built {vanilla_zip}")


if __name__ == "__main__":
    main()
