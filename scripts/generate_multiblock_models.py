"""Export the assembled Blockbench projects as cell-local Minecraft models.

Run with Python 3 from any directory. Pass machine IDs to export a subset.
The Blockbench projects use face UVs and axis-aligned cuboids.
"""

import argparse
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "src/main/resources/assets/jdte"
MACHINES = {
    "large_greenhouse": ("large_greenhouse_controller", "large_greenhouse_part"),
    "life_synthesis_vat": ("life_synthesis_vat", "life_synthesis_part"),
    "large_mineral_extractor": ("large_mineral_extractor", "large_mineral_extractor_part"),
}

# Elements whose name starts with "<layer>:" are exported to a separate overlay
# model per cell, shown by the blockstate only while the property is true.
OVERLAYS = {"lit": "lit", "spray": "spraying", "run": "running"}


def layer_of(name):
    prefix, sep, _ = name.partition(":")
    return prefix if sep and prefix in OVERLAYS else None


# (face plane, horizontal UV axis, vertical UV axis). The sign gives the
# direction, and the absolute value selects x, y or z.
FACE_AXES = {
    "north": (-3, -1, -2),
    "east": (1, -3, -2),
    "south": (3, 1, -2),
    "west": (-1, 3, -2),
    "up": (2, 1, 3),
    "down": (-2, 1, -3),
}


def read_json(path):
    return json.loads(path.read_text(encoding="utf-8"))


def write_model(kind, name, model, check):
    path = ASSETS / "models" / kind / f"{name}.json"
    if check:
        if read_json(path) != model:
            raise ValueError(f"{path.relative_to(ROOT)} is out of date")
        return

    path.write_text(dump_compact(model), encoding="utf-8")


def dump_compact(data):
    """Write one top-level key per line and one list item per line.

    Models hold hundreds of elements; a fully indented dump turns each one into
    dozens of lines and makes every regeneration a huge diff.
    """
    def compact(value):
        return json.dumps(value, separators=(", ", ": "), ensure_ascii=False)

    lines = []
    for key, value in data.items():
        if isinstance(value, list) and value:
            items = ",\n".join("    " + compact(item) for item in value)
            lines.append(f"  {json.dumps(key)}: [\n{items}\n  ]")
        else:
            lines.append(f"  {json.dumps(key)}: {compact(value)}")
    return "{\n" + ",\n".join(lines) + "\n}\n"


def cell_origin(state):
    lateral = {"left": -16, "center": 0, "right": 16}[state["x_part"]]
    depth = {"front": -16, "middle": 0, "back": 16}[state["depth_part"]]
    height = {"base": 0, "wall": 16, "top": 16}[state["layer_part"]]
    return lateral, height, depth


def model_origins(controller, part):
    yield controller, (0, 0, -16)
    blockstate = read_json(ASSETS / "blockstates" / f"{part}.json")
    for entry in blockstate["multipart"]:
        state = entry["when"]
        if state.get("facing") == "north" and not set(state) & set(OVERLAYS.values()):
            name = entry["apply"]["model"].removeprefix("jdte:block/")
            yield name, cell_origin(state)


def oriented_span(bounds, axis):
    index = abs(axis) - 1
    lower, upper = bounds[0][index], bounds[1][index]
    return (lower, upper) if axis > 0 else (-upper, -lower)


def slice_uv(face, full, clipped, axes, resolution):
    if face.get("rotation", 0):
        raise ValueError("Use unrotated face UVs so that models can be split at cell edges")
    bounds = []
    for index, axis in enumerate(axes):
        lower, upper = oriented_span(full, axis)
        start, end = oriented_span(clipped, axis)
        tex_start, tex_end = face["uv"][index::2]
        pixels_per_unit = (tex_end - tex_start) / (upper - lower)
        factor = 16 / resolution[index]
        bounds.append([
            round((tex_start + (position - lower) * pixels_per_unit) * factor, 7)
            for position in (start, end)
        ])
    return [bounds[0][0], bounds[1][0], bounds[0][1], bounds[1][1]]


def export_element(cube, project, origin=None):
    full = cube["from"], cube["to"]
    if origin is None:
        clipped = full
        coords = [
            [round(8 + (value - center) * 0.3, 5) for value, center in zip(end, (8, 16, 8))]
            for end in clipped
        ]
    else:
        clipped = (
            [max(value, offset) for value, offset in zip(full[0], origin)],
            [min(value, offset + 16) for value, offset in zip(full[1], origin)],
        )
        if any(lower >= upper for lower, upper in zip(*clipped)):
            return None
        coords = [[round(value - offset, 7) for value, offset in zip(end, origin)] for end in clipped]

    faces = {}
    resolution = tuple(project["resolution"][key] for key in ("width", "height"))
    for direction, face in cube["faces"].items():
        if face["texture"] is None:
            continue
        plane, u_axis, v_axis = FACE_AXES[direction]
        if oriented_span(full, plane)[1] != oriented_span(clipped, plane)[1]:
            continue
        faces[direction] = {
            "uv": slice_uv(face, full, clipped, (u_axis, v_axis), resolution),
            "texture": "#" + project["textures"][face["texture"]]["id"],
        }
    if not faces:
        return None
    element = {"name": cube["name"], "from": coords[0], "to": coords[1], "faces": faces}
    if cube.get("light_emission"):
        light = cube["light_emission"]
        element["neoforge_data"] = {"block_light": light, "sky_light": light}
    return element


def build_model(project, origin=None, layer=None):
    elements = []
    for cube in project["elements"]:
        if cube.get("export") is False or layer_of(cube["name"]) != layer:
            continue
        if cube["type"] != "cube" or any(cube.get("rotation", ())) or cube.get("inflate"):
            raise ValueError(f"{cube['name']} must be an axis-aligned cuboid")
        if cube.get("box_uv"):
            raise ValueError(f"{cube['name']} must use face UVs")
        element = export_element(cube, project, origin)
        if element:
            elements.append(element)

    used = {face["texture"][1:] for element in elements for face in element["faces"].values()}
    textures = {}
    for texture in project["textures"]:
        path = f"{texture['namespace']}:{texture['folder']}/{Path(texture['name']).stem}"
        if texture["id"] in used:
            textures[texture["id"]] = path
        if texture.get("particle"):
            textures["particle"] = path

    model = {"parent": project["parent"], "ambientocclusion": False}
    # Texture ids starting with "glass" contain translucent pixels.
    if any(texture.startswith("glass") for texture in used):
        model["render_type"] = "minecraft:translucent"
    model.update(textures=textures, elements=elements)
    if origin is None:
        model.update(gui_light="front", display=project["display"])
    return model


def generate(machine, check=False):
    project = read_json(ROOT / "blockbench" / f"{machine}.bbmodel")
    models = list(model_origins(*MACHINES[machine]))
    cells = {origin for _, origin in models}
    if len(cells) != 18 or len(models) != 18:
        raise ValueError(f"{machine} must have one model per structure cell")
    for cube in project["elements"]:
        if cube.get("export") is False:
            continue
        for lower, upper, minimum in zip(cube["from"], cube["to"], (-16, 0, -16)):
            if not minimum <= lower < upper <= 32:
                raise ValueError(f"{cube['name']} must fit inside the structure")
    controller, part = MACHINES[machine]
    overlays = {}
    for name, origin in models:
        write_model("block", name, build_model(project, origin), check)
        for layer, prop in OVERLAYS.items():
            overlay = build_model(project, origin, layer)
            if not overlay["elements"]:
                continue
            if name == controller:
                raise ValueError(f"{machine}: overlay '{layer}' must stay out of the controller cell")
            write_model("block", f"{name}_{layer}", overlay, check)
            overlays.setdefault(name, []).append((layer, prop))
    write_overlay_states(part, overlays, check)
    write_model("item", machine, build_model(project), check)


def write_overlay_states(part, overlays, check):
    """Add one multipart entry per overlay model, keyed on its blockstate property."""
    path = ASSETS / "blockstates" / f"{part}.json"
    blockstate = read_json(path)
    props = set(OVERLAYS.values())
    entries = [e for e in blockstate["multipart"] if not set(e["when"]) & props]
    result = list(entries)
    for entry in entries:
        name = entry["apply"]["model"].removeprefix("jdte:block/")
        for layer, prop in overlays.get(name, ()):
            result.append({
                "when": {**entry["when"], prop: "true"},
                "apply": {**entry["apply"], "model": f"jdte:block/{name}_{layer}"},
            })
    blockstate["multipart"] = result
    if check:
        if read_json(path) != blockstate:
            raise ValueError(f"{path.relative_to(ROOT)} is out of date")
        return
    path.write_text(json.dumps(blockstate, indent=2) + "\n", encoding="utf-8")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("machines", nargs="*", metavar="MACHINE")
    parser.add_argument("--check", action="store_true")
    options = parser.parse_args()
    for machine in options.machines or MACHINES:
        if machine not in MACHINES:
            parser.error(f"unknown machine {machine}; choose from {', '.join(MACHINES)}")
        generate(machine, options.check)


if __name__ == "__main__":
    main()
