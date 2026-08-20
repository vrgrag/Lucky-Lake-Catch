#!/usr/bin/env python3
"""Encode gray-flow secrets for InletPacked.kt.

Must stay in sync with InletCodec (seed, stream length, mix, xorshift taps).
Run from the project root:

    python tools/pack_secrets.py

Paste the printed intArrayOf lines into InletPacked.kt.
"""

from __future__ import annotations

SEED_PHRASE = "kT3#vL9qm_s7"
STREAM_LEN = 37
MIX_MUL = 17
MIX_ADD = 91
HASH_INIT = 0x9E3779B9
HASH_MUL = 0x85EBCA6B
STATE_FALLBACK = 0xC2B2AE35


PLAINTEXT = {
    "CONFIG_ENDPOINT_BYTES": "https://luckylakecatch.com/config.php",
    "ATTRIBUTION_KEY_BYTES": "noeRAaf4BsUCs8QgPmGCTi",
    "MESSAGING_PROJECT_BYTES": "821088431373",
    "CHROME_VERSION_BYTES": "147.0.7727.137",
    "WEBKIT_VERSION_BYTES": "537.36",
}


def u32(x: int) -> int:
    return x & 0xFFFFFFFF


def stream() -> list[int]:
    h = HASH_INIT
    for c in SEED_PHRASE:
        h = u32(h ^ ord(c))
        h = u32(h * HASH_MUL)
    state = h if h else STATE_FALLBACK
    out: list[int] = []
    for _ in range(STREAM_LEN):
        state = u32(state ^ u32(state << 7))
        state = u32(state ^ (state >> 9))
        state = u32(state ^ u32(state << 8))
        out.append((state >> 16) & 0xFF)
    return out


def mix(i: int) -> int:
    return ((i * MIX_MUL) + MIX_ADD) & 0xFF


def pack(plaintext: str) -> list[int]:
    s = stream()
    return [(ord(ch) ^ s[i % STREAM_LEN] ^ mix(i)) & 0xFF for i, ch in enumerate(plaintext)]


def main() -> None:
    ks = stream()
    print(f"seed={SEED_PHRASE!r}  stream_len={STREAM_LEN}")
    for name, plain in PLAINTEXT.items():
        encoded = pack(plain)
        joined = ", ".join(str(b) for b in encoded)
        print(f"\n# length={len(plain)}")
        print(f"val {name} = intArrayOf({joined})")
        decoded = "".join(
            chr((b ^ ks[i % STREAM_LEN] ^ mix(i)) & 0xFF) for i, b in enumerate(encoded)
        )
        assert decoded == plain, f"round-trip failed for {name}: {decoded!r}"


if __name__ == "__main__":
    main()
