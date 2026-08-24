#!/usr/bin/env python3
"""Pack Lucky Lake Catch oxbow secrets into Kotlin intArrayOf lines.

Codec is unique to this binary (hash 7919 + xorshift 13/17/5 + i*17).
Do not reuse SEED_PHRASE / STREAM_LEN from another game.
"""

SEED_PHRASE = "Ox7$mK3n_wQ5p"
STREAM_LEN = 19


def to_i32(value: int) -> int:
    value &= 0xFFFFFFFF
    if value >= 0x80000000:
        value -= 0x100000000
    return value


def build_stream() -> list[int]:
    h = 7919
    for ch in SEED_PHRASE:
        h = to_i32(to_i32(h << 5) + h + ord(ch))

    state = h if h != 0 else to_i32(0xC3C3C3C3)
    out: list[int] = []
    for _ in range(STREAM_LEN):
        state = to_i32(state ^ ((state << 13) & 0xFFFFFFFF))
        state = to_i32(state ^ ((state & 0xFFFFFFFF) >> 17))
        state = to_i32(state ^ ((state << 5) & 0xFFFFFFFF))
        out.append(((state & 0xFFFFFFFF) >> 8) & 0xFF)
    return out


def pack(value: str) -> list[int]:
    stream = build_stream()
    return [
        (byte ^ stream[i % STREAM_LEN] ^ ((i * 17) & 0xFF)) & 0xFF
        for i, byte in enumerate(value.encode("latin-1"))
    ]


def unveil(packed: list[int]) -> str:
    stream = build_stream()
    chars = [
        chr((packed[i] ^ stream[i % STREAM_LEN] ^ ((i * 17) & 0xFF)) & 0xFF)
        for i in range(len(packed))
    ]
    return "".join(chars)


def kotlin_line(name: str, values: list[int]) -> str:
    chunks = []
    row = []
    for v in values:
        row.append(str(v))
        if len(row) == 12:
            chunks.append(", ".join(row))
            row = []
    if row:
        chunks.append(", ".join(row))
    inner = ",\n        ".join(chunks)
    return f"val {name} = intArrayOf(\n        {inner},\n    )"


PLAINTEXT = {
    "CONFIG_ENDPOINT_BYTES": "https://luckylakecatch.com/config.php",
    "ATTRIBUTION_KEY_BYTES": "noeRAaf4BsUCs8QgPmGCTi",
    "MESSAGING_PROJECT_BYTES": "821088431373",
    "CHROME_VERSION_BYTES": "149.0.7834.61",
    "WEBKIT_VERSION_BYTES": "537.36",
}


if __name__ == "__main__":
    for key, value in PLAINTEXT.items():
        packed = pack(value)
        roundtrip = unveil(packed)
        if roundtrip != value:
            raise SystemExit(f"roundtrip failed for {key}: {roundtrip!r}")
        print(kotlin_line(key, packed))
        print()
