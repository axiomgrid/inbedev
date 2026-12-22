import difflib
import os
import shutil

NEW_FILES = [
    "net/minecraft/client/InbedevSaveManager.java",
    "net/minecraft/client/InbedevTexture.java",
    "net/minecraft/client/InbedevWorldPreloader.java",
    "net/minecraft/client/gui/GuiPastWorlds.java",
    "net/minecraft/client/gui/GuiSleep.java",
    "net/minecraft/game/item/ItemBed.java",
    "net/minecraft/game/level/block/BlockBed.java",
]

EXTRA_MAPPINGS = (
    "c\tnet/minecraft/client/gui/GuiSleep\tnet/minecraft/client/c/GuiSleep\n"
    "c\tnet/minecraft/client/gui/GuiPastWorlds\tnet/minecraft/client/c/GuiPastWorlds\n"
    "c\tnet/minecraft/game/item/ItemBed\tnet/minecraft/a/b/ItemBed\n"
    "c\tnet/minecraft/game/level/block/BlockBed\tnet/minecraft/a/a/b/BlockBed\n"
)


def read_lines_lf(path):
    with open(path, "r", encoding="utf-8", newline="") as f:
        text = f.read().replace("\r\n", "\n")
    return text.splitlines(True)


def main():
    src_dir = os.path.join("workspace", "minecraft", "src")
    orig_dir = os.path.join("workspace", "minecraft", "src_original")
    mod_src_dir = os.path.join("mod", "src")
    patches_dir = os.path.join("mod", "patches")

    os.makedirs(mod_src_dir, exist_ok=True)
    os.makedirs(patches_dir, exist_ok=True)

    # Remove any stale files in mod/src that are no longer in NEW_FILES
    expected = set(os.path.normpath(os.path.join(mod_src_dir, *rel.split("/"))) for rel in NEW_FILES)
    for root, _, files in os.walk(mod_src_dir):
        for fn in files:
            full = os.path.normpath(os.path.join(root, fn))
            if full not in expected:
                os.remove(full)

    # 1. Copy brand-new Java files written from scratch
    for rel in NEW_FILES:
        src_path = os.path.join(src_dir, *rel.split("/"))
        dst_path = os.path.join(mod_src_dir, *rel.split("/"))
        os.makedirs(os.path.dirname(dst_path), exist_ok=True)
        with open(src_path, "r", encoding="utf-8", newline="") as f:
            content = f.read().replace("\r\n", "\n")
        with open(dst_path, "w", encoding="utf-8", newline="\n") as f:
            f.write(content)

    # 2. Generate unified diff for modified vanilla classes
    patch_chunks = []
    modified_count = 0
    for root, _, files in os.walk(orig_dir):
        for fn in sorted(files):
            if not fn.endswith(".java"):
                continue
            orig_path = os.path.join(root, fn)
            rel = os.path.relpath(orig_path, orig_dir).replace("\\", "/")
            mod_path = os.path.join(src_dir, *rel.split("/"))
            if not os.path.exists(mod_path):
                continue
            orig_lines = read_lines_lf(orig_path)
            mod_lines = read_lines_lf(mod_path)
            if orig_lines != mod_lines:
                diff = list(
                    difflib.unified_diff(
                        orig_lines,
                        mod_lines,
                        fromfile="a/" + rel,
                        tofile="b/" + rel,
                        n=3,
                    )
                )
                patch_chunks.extend(diff)
                modified_count += 1

    patch_file = os.path.join(patches_dir, "inbedev.patch")
    with open(patch_file, "w", encoding="utf-8", newline="\n") as f:
        f.writelines(patch_chunks)

    # 3. Write extra Tiny v2 mappings for new classes
    mappings_file = os.path.join(patches_dir, "mappings_extra.tiny")
    with open(mappings_file, "w", encoding="utf-8", newline="\n") as f:
        f.write(EXTRA_MAPPINGS)

    print(f"Exported {len(NEW_FILES)} new source files to {mod_src_dir}")
    print(f"Exported {modified_count} modified class diffs to {patch_file} ({len(patch_chunks)} lines)")
    print(f"Exported extra mappings to {mappings_file}")


if __name__ == "__main__":
    main()
