import os
import re
import shutil
import sys


HUNK_RE = re.compile(r"^@@ -(\d+)(?:,(\d+))? \+(\d+)(?:,(\d+))? @@")


def apply_unified_patch(patch_path, target_src_dir):
    with open(patch_path, "r", encoding="utf-8", newline="") as f:
        lines = f.read().replace("\r\n", "\n").splitlines(True)

    i = 0
    patched_files = 0
    while i < len(lines):
        if not lines[i].startswith("--- a/"):
            i += 1
            continue
        rel = lines[i][6:].strip()
        assert lines[i + 1].startswith("+++ b/"), f"Expected +++ header after {lines[i]}"
        i += 2

        target_path = os.path.join(target_src_dir, *rel.split("/"))
        with open(target_path, "r", encoding="utf-8", newline="") as f:
            orig_lines = f.read().replace("\r\n", "\n").splitlines(True)

        out_lines = []
        orig_idx = 0
        while i < len(lines) and lines[i].startswith("@@ "):
            m = HUNK_RE.match(lines[i])
            assert m, f"Invalid hunk header: {lines[i]}"
            start_orig = int(m.group(1)) - 1
            i += 1

            while orig_idx < start_orig:
                out_lines.append(orig_lines[orig_idx])
                orig_idx += 1

            while i < len(lines) and not lines[i].startswith(("@@ ", "--- a/")):
                line = lines[i]
                if line.startswith("\\ No newline"):
                    i += 1
                    continue
                tag = line[0]
                body = line[1:]
                if tag == " ":
                    assert orig_lines[orig_idx] == body, (
                        f"Context mismatch in {rel} line {orig_idx + 1}:\n"
                        f"  expected: {body!r}\n  actual:   {orig_lines[orig_idx]!r}"
                    )
                    out_lines.append(orig_lines[orig_idx])
                    orig_idx += 1
                elif tag == "-":
                    assert orig_lines[orig_idx] == body, (
                        f"Delete mismatch in {rel} line {orig_idx + 1}:\n"
                        f"  expected: {body!r}\n  actual:   {orig_lines[orig_idx]!r}"
                    )
                    orig_idx += 1
                elif tag == "+":
                    out_lines.append(body)
                else:
                    raise ValueError(f"Unexpected diff prefix {tag!r} in {rel}")
                i += 1

        while orig_idx < len(orig_lines):
            out_lines.append(orig_lines[orig_idx])
            orig_idx += 1

        with open(target_path, "w", encoding="utf-8", newline="\n") as f:
            f.writelines(out_lines)
        patched_files += 1

    return patched_files


def apply_mod(target_src_dir, mappings_path=None):
    # 1. Copy new files
    mod_src_dir = os.path.join("mod", "src")
    copied = 0
    for root, _, files in os.walk(mod_src_dir):
        for fn in files:
            if not fn.endswith(".java"):
                continue
            src = os.path.join(root, fn)
            rel = os.path.relpath(src, mod_src_dir)
            dst = os.path.join(target_src_dir, rel)
            os.makedirs(os.path.dirname(dst), exist_ok=True)
            shutil.copy2(src, dst)
            copied += 1

    # 2. Apply unified diff
    patch_file = os.path.join("mod", "patches", "inbedev.patch")
    patched = apply_unified_patch(patch_file, target_src_dir)

    # 3. Append extra Tiny v2 mappings if not already present
    if mappings_path and os.path.exists(mappings_path):
        extra_path = os.path.join("mod", "patches", "mappings_extra.tiny")
        with open(extra_path, "r", encoding="utf-8") as f:
            extra_lines = [ln.strip() for ln in f if ln.strip()]
        with open(mappings_path, "r", encoding="utf-8") as f:
            existing = f.read()
        added = 0
        with open(mappings_path, "a", encoding="utf-8", newline="\n") as f:
            for ln in extra_lines:
                if ln not in existing:
                    if existing and not existing.endswith("\n") and added == 0:
                        f.write("\n")
                    f.write(ln + "\n")
                    added += 1
        print(f"Mappings updated ({added} added)")

    print(f"Applied {copied} new source files and patched {patched} vanilla files in {target_src_dir}")


def main():
    target_src = sys.argv[1] if len(sys.argv) > 1 else os.path.join("workspace", "minecraft", "src")
    mappings = sys.argv[2] if len(sys.argv) > 2 else os.path.join("workspace", "conf", "mappings.tiny")
    apply_mod(target_src, mappings)


if __name__ == "__main__":
    main()
