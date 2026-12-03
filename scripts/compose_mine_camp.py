"""Monta o molde da boca da mina com a casa do mineiro (Regra 412, ADR-068).

Lê `structure/mine_arch.nbt` e cada `structure/colony/<estilo>/miner_house.nbt` (e o comum `colony/miner_house.nbt`) e
grava `mine_camp.nbt` ao lado de cada casa:

- o arco nas colunas x 0..7, na fileira z 0, um bloco acima do piso (y 1..5): o chão do arco é o nível da casa;
- a casa girada meia volta, com a porta na fileira z 0 (virada para quem chega, o -z do molde), nas colunas
  x 8..12, o lado oposto ao baú do arco, com o piso em y 0.

Uso:
  python scripts/compose_mine_camp.py            # grava os moldes
  python scripts/compose_mine_camp.py --check    # só confere se os moldes gravados batem com as fontes
"""

import gzip
import io
import struct
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent / "src/main/resources/data/villagecolony/structure"
ARCH = ROOT / "mine_arch.nbt"
ARCH_WIDTH = 8

END, BYTE, SHORT, INT, LONG, FLOAT, DOUBLE, BYTES, STRING, LIST, COMPOUND, INTS, LONGS = range(13)
FORMATS = {BYTE: ">b", SHORT: ">h", INT: ">i", LONG: ">q", FLOAT: ">f", DOUBLE: ">d"}
TURNED = {"north": "south", "south": "north", "east": "west", "west": "east"}


def read_payload(stream, kind):
    if kind in FORMATS:
        fmt = FORMATS[kind]
        return struct.unpack(fmt, stream.read(struct.calcsize(fmt)))[0]
    if kind == BYTES:
        return stream.read(struct.unpack(">i", stream.read(4))[0])
    if kind == STRING:
        return stream.read(struct.unpack(">H", stream.read(2))[0]).decode("utf-8")
    if kind == LIST:
        element = stream.read(1)[0]
        count = struct.unpack(">i", stream.read(4))[0]
        return element, [read_payload(stream, element) for _ in range(count)]
    if kind == COMPOUND:
        tags = {}
        while True:
            tag = stream.read(1)[0]
            if tag == END:
                return tags
            name = read_payload(stream, STRING)
            tags[name] = (tag, read_payload(stream, tag))
    if kind in (INTS, LONGS):
        count = struct.unpack(">i", stream.read(4))[0]
        fmt = ">%d%s" % (count, "i" if kind == INTS else "q")
        return list(struct.unpack(fmt, stream.read(struct.calcsize(fmt))))
    raise ValueError("tag %d" % kind)


def write_payload(stream, kind, value):
    if kind in FORMATS:
        stream.write(struct.pack(FORMATS[kind], value))
    elif kind == BYTES:
        stream.write(struct.pack(">i", len(value)) + value)
    elif kind == STRING:
        data = value.encode("utf-8")
        stream.write(struct.pack(">H", len(data)) + data)
    elif kind == LIST:
        element, items = value
        stream.write(bytes([element if items else END]) + struct.pack(">i", len(items)))
        for item in items:
            write_payload(stream, element, item)
    elif kind == COMPOUND:
        for name, (tag, inner) in value.items():
            stream.write(bytes([tag]))
            write_payload(stream, STRING, name)
            write_payload(stream, tag, inner)
        stream.write(bytes([END]))
    elif kind in (INTS, LONGS):
        stream.write(struct.pack(">i", len(value)))
        stream.write(struct.pack(">%d%s" % (len(value), "i" if kind == INTS else "q"), *value))
    else:
        raise ValueError("tag %d" % kind)


def load(path):
    with gzip.open(path, "rb") as stream:
        assert stream.read(1)[0] == COMPOUND
        read_payload(stream, STRING)
        return read_payload(stream, COMPOUND)


def dump(root):
    buffer = io.BytesIO()
    buffer.write(bytes([COMPOUND]))
    write_payload(buffer, STRING, "")
    write_payload(buffer, COMPOUND, root)
    # mtime fixo: o mesmo molde dá os mesmos bytes.
    return gzip.compress(buffer.getvalue(), mtime=0)


def ints(compound, name):
    kind, value = compound[name]
    return list(value[1]) if kind == LIST else list(value)


def turned_state(state):
    """O estado do bloco depois de meia volta: só a direção muda (os moldes da casa só têm `facing`)."""
    state = dict(state)
    if "Properties" in state:
        props = dict(state["Properties"][1])
        for key in ("facing",):
            if key in props and props[key][1] in TURNED:
                props[key] = (STRING, TURNED[props[key][1]])
        unknown = set(props) - {"facing", "axis", "half", "hinge", "open", "powered", "part", "occupied", "type",
                                "waterlogged", "lit", "hanging"}
        if unknown:
            raise ValueError("propriedade sem giro conhecido: %s" % sorted(unknown))
        state["Properties"] = (COMPOUND, props)
    return state


def key_of(state):
    props = state.get("Properties", (COMPOUND, {}))[1]
    return state["Name"][1], tuple(sorted((k, v[1]) for k, v in props.items()))


def compose(arch, house):
    """O molde: o arco e a casa girada, num só arquivo."""
    hx, hy, hz = ints(house, "size")
    ax, ay, az = ints(arch, "size")
    assert ax == ARCH_WIDTH and az == 1, "o arco mudou de tamanho"
    palette, index, blocks = [], {}, []

    def state_index(state):
        key = key_of(state)
        if key not in index:
            index[key] = len(palette)
            palette.append(state)
        return index[key]

    arch_palette = arch["palette"][1][1]
    for block in arch["blocks"][1][1]:
        x, y, z = ints(block, "pos")
        entry = {"pos": (LIST, (INT, [x, y + 1, z])), "state": (INT, state_index(arch_palette[block["state"][1]]))}
        if "nbt" in block:
            entry["nbt"] = block["nbt"]
        blocks.append(entry)

    house_palette = house["palette"][1][1]
    for block in house["blocks"][1][1]:
        x, y, z = ints(block, "pos")
        entry = {"pos": (LIST, (INT, [ARCH_WIDTH + hx - 1 - x, y, hz - 1 - z])),
                 "state": (INT, state_index(turned_state(house_palette[block["state"][1]])))}
        if "nbt" in block:
            entry["nbt"] = block["nbt"]
        blocks.append(entry)

    return {
        "size": (LIST, (INT, [ARCH_WIDTH + hx, max(ay + 1, hy), max(az, hz)])),
        "entities": (LIST, (COMPOUND, [])),
        "blocks": (LIST, (COMPOUND, blocks)),
        "palette": (LIST, (COMPOUND, palette)),
        "DataVersion": house["DataVersion"],
    }


def main(argv):
    check = "--check" in argv
    arch = load(ARCH)
    stale = []
    houses = sorted(ROOT.glob("colony/**/miner_house.nbt"))
    for house_path in houses:
        camp_path = house_path.with_name("mine_camp.nbt")
        data = dump(compose(arch, load(house_path)))
        if check:
            if not camp_path.exists() or camp_path.read_bytes() != data:
                stale.append(str(camp_path))
        else:
            camp_path.write_bytes(data)
            print("gravado:", camp_path.relative_to(ROOT))
    if stale:
        print("molde desatualizado:", *stale, sep="\n  ")
        return 1
    if check:
        print("%d moldes conferidos" % len(houses))
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
