"""The rule for what users read: what NextBoard does, not how it does it. How is in CONTRIBUTING.md and in the source.

    python3 .github/public_text.py 1.0.0

Reads that version's part of changelog.md, README.md and what root apps and stores show, and names each line that breaks the rule. release.yml stops on it. The list
only catches the plain cases, reading the text is still the real check."""
import os, re, sys

HOW = (r"\bhook|inject|\bdex\b|companion|binder|\bpipes?\b|uiautomat|accessib|screencap|snapshot|reflection|class ?loader|\bjni\b|\bnative\b|ml ?kit|dynamite|"
       r"/data/|/proc/|\bpm grant|app_process|\brust\b|\bjava\b|\bprocess\b|companion|unicode block|\bapi level")
# written by hand: no dashes for commas, no arrows
STYLE = r"[—–→]"


def main(version):
    part = re.search(rf"(?ms)^## v{re.escape(version)}\n(.*?)(?=^## v|\Z)", open("changelog.md").read())
    if not part or not part[1].strip(): return [f"changelog.md has nothing about v{version}"]
    bad = []
    files = ("README.md", "module.yaml", "module/module.prop", "module/common/repo.yaml")
    shown = {f: open(f).read() for f in files}
    # the stores show the same words as the root app, and the same module
    if re.search(r"(?m)^description=(.*)$", shown[files[2]])[1] not in shown[files[1]]: bad.append("module.yaml: the summary is not the description of module/module.prop")
    if re.search(r"(?m)^id=(.*)$", shown[files[2]])[1] != re.search(r"(?m)^id: (.*)$", shown[files[1]])[1]: bad.append("module.yaml: another id than module/module.prop")
    for name, text in [("changelog.md", part[1]), *shown.items()]:
        # a link may lead into the source, and what the other modules are is their own text
        for line in re.sub(r"\]\([^)]*\)", "]", text.split("## Also by me")[0]).split("\n"):
            for what, words in (("says how", HOW), ("dash or arrow", STYLE)):
                if m := re.search(words, line, re.I): bad.append(f"{name}, {what} ({m[0]}): {line.strip()[:150]}")
    for p in set(re.findall(r"art/[\w/.-]+", shown[files[0]] + shown[files[1]] + shown[files[3]])):
        if not os.path.exists(p): bad.append(f"no picture {p}")
    return bad


if __name__ == "__main__":
    bad = main(sys.argv[1])
    for b in bad: print("::error::" + b)
    sys.exit(bool(bad))
