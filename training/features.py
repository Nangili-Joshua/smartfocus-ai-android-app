"""Turns a title into numbers. TitleFeatures.kt does exactly the same; a test compares the two."""
import unicodedata

SIZE = 8192


def words(title: str) -> list[str]:
    kept = (c if unicodedata.category(c)[0] in "LM" or unicodedata.category(c) == "Nd" else " " for c in title.lower())
    return "".join(kept).split()


def slot(text: str) -> int:
    """32-bit FNV-1a hash, reduced to a position in the input."""
    value = 0x811C9DC5
    for byte in text.encode("utf-8"):
        value = ((value ^ byte) * 0x01000193) & 0xFFFFFFFF
    return value % SIZE


def slots(title: str) -> set[int]:
    found = words(title)
    parts = ["w:" + w for w in found] + ["p:" + a + " " + b for a, b in zip(found, found[1:])]
    for word in found:
        padded = "<" + word + ">"
        parts += ["c:" + padded[i:i + 4] for i in range(max(1, len(padded) - 3))]
    return {slot(part) for part in parts}
