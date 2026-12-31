import os
import re
import sys

EXEMPT_LABEL = "sin-cambio-de-diseño"
DESIGN_REPO = "Gabriel030/agustina-bermejo-design"
DESIGN_LINK = re.compile(
    r"(?:https://github\.com/" + DESIGN_REPO + r"/pull/|" + DESIGN_REPO + r"#)\d+"
)
HTML_COMMENT = re.compile(r"<!--.*?-->", re.DOTALL)
NOT_SCREEN = re.compile(r"(\.(test|spec)\.|/(__tests__|__mocks__|test|tests|mocks)/|/release-notes/fragments/)")


def is_screen_file(path):
    if not path.startswith("frontend/src/") or NOT_SCREEN.search(path):
        return False
    return path.endswith((".jsx", ".tsx", ".css"))


def screen_files(paths):
    return sorted({path for path in paths if is_screen_file(path)})


def check(paths, body, labels):
    screens = screen_files(paths)
    if not screens or EXEMPT_LABEL in labels:
        return None
    if DESIGN_LINK.search(HTML_COMMENT.sub("", body or "")):
        return None
    listed = "\n".join("  - " + path for path in screens[:15])
    return (
        "Este PR cambia pantallas y no dice qué pasó con el diseño:\n"
        + listed
        + "\n\nCon la pantalla aprobada, actualizá los casos de uso de cada rol en "
        + DESIGN_REPO
        + " y agregá en la descripción:\n  Diseño: "
        + DESIGN_REPO
        + "#<número>\nSi el cambio no altera pantallas, botones ni casos de uso, poné la etiqueta "
        + EXEMPT_LABEL
        + "."
    )


def main():
    with open(sys.argv[1], encoding="utf-8") as changes:
        paths = [line for line in changes.read().splitlines() if line]
    message = check(paths, os.environ.get("PR_BODY", ""), os.environ.get("PR_LABELS", "").split(","))
    if message:
        print(message)
        return 1
    print("Diseño al día o sin cambios de pantalla.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
