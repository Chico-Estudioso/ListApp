#!/usr/bin/env python3
"""Convierte texto plano en Markdown limpio (títulos, listas, etiquetas y enlaces).

Uso:
    python3 scripts/text_to_markdown.py [entrada.txt] [-o salida.md]
    cat texto.txt | python3 scripts/text_to_markdown.py

Si no se indica archivo de salida, escribe el resultado por la salida estándar.
La lógica es equivalente a `TextToMarkdown.kt` de la app.
"""

from __future__ import annotations

import argparse
import re
import sys
from pathlib import Path

BULLET_RE = re.compile(r"^\s*[•·▪◦*+\-]\s+(.*)$")
NUMBERED_RE = re.compile(r"^\s*(\d+)[.)]\s+(.*)$")
LABEL_RE = re.compile(
    r"^([A-Za-zÁÉÍÓÚÜÑáéíóúüñ][A-Za-zÁÉÍÓÚÜÑáéíóúüñ0-9 /_-]{1,30}):\s+(.+)$"
)
URL_RE = re.compile(
    r"""(?i)(?<![(<])\b((?:https?://|www\.)[^\s<>()\[\]{}"']+)"""
)
HR_RE = re.compile(r"^([-*_])\1{2,}$")
TRAILING = ".,;:!?)]}»\"'"


def linkify_urls(text: str) -> str:
    """Convierte URLs sueltas en enlaces automáticos de Markdown."""

    def replace(match: re.Match[str]) -> str:
        value = match.group(1).rstrip(TRAILING)
        url = f"https://{value}" if value.lower().startswith("www.") else value
        return f"<{url}>"

    return URL_RE.sub(replace, text)


def is_existing_markdown(line: str) -> bool:
    return (
        line.startswith(("#", ">", "|"))
        or HR_RE.match(line) is not None
    )


def is_heading_like(line: str) -> bool:
    if len(line) > 70:
        return False
    if line.endswith((".", ",", ";")):
        return False
    words = [word for word in re.split(r"\s+", line) if word.strip()]
    if not words or len(words) > 10:
        return False
    letters = [char for char in line if char.isalpha()]
    if not letters:
        return False
    uppercase_ratio = sum(1 for char in letters if char.isupper()) / len(letters)
    return line.endswith(":") or (uppercase_ratio >= 0.6 and len(words) <= 8)


def convert(raw: str) -> str:
    normalized = raw.replace("\r\n", "\n").replace("\r", "\n").strip()
    if not normalized:
        return ""

    output: list[str] = []
    paragraph = ""
    in_code_block = False

    def flush_paragraph() -> None:
        nonlocal paragraph
        if paragraph:
            output.append(paragraph.strip())
            paragraph = ""

    for raw_line in normalized.split("\n"):
        line = raw_line.rstrip()
        trimmed = line.strip()

        if trimmed.startswith("```"):
            flush_paragraph()
            output.append(trimmed)
            in_code_block = not in_code_block
        elif in_code_block:
            output.append(line)
        elif not trimmed:
            flush_paragraph()
        elif is_existing_markdown(trimmed):
            flush_paragraph()
            output.append(linkify_urls(trimmed))
        elif (match := BULLET_RE.match(trimmed)) is not None:
            flush_paragraph()
            output.append(f"- {linkify_urls(match.group(1).strip())}")
        elif (match := NUMBERED_RE.match(trimmed)) is not None:
            flush_paragraph()
            output.append(f"{match.group(1)}. {linkify_urls(match.group(2).strip())}")
        elif (match := LABEL_RE.match(trimmed)) is not None:
            flush_paragraph()
            output.append(f"**{match.group(1).strip()}:** {linkify_urls(match.group(2).strip())}")
        elif is_heading_like(trimmed):
            flush_paragraph()
            output.append(f"## {trimmed.rstrip(':').strip()}")
        else:
            if paragraph:
                paragraph += " "
            paragraph += linkify_urls(trimmed)

    flush_paragraph()

    def same_list_type(first: str, second: str) -> bool:
        ordered = re.compile(r"^\d+\. ")
        both_ordered = ordered.match(first) is not None and ordered.match(second) is not None
        both_bullets = first.startswith("- ") and second.startswith("- ")
        return both_ordered or both_bullets

    parts: list[str] = []
    for index, block in enumerate(output):
        if index > 0:
            previous = output[index - 1]
            parts.append("\n" if same_list_type(previous, block) else "\n\n")
        parts.append(block)
    result = "".join(parts).strip()
    return result + "\n" if result else ""


def main() -> int:
    parser = argparse.ArgumentParser(
        description="Convierte texto plano en Markdown ordenado."
    )
    parser.add_argument(
        "input",
        nargs="?",
        help="Archivo de entrada (si se omite, lee de la entrada estándar).",
    )
    parser.add_argument(
        "-o",
        "--output",
        help="Archivo de salida (si se omite, escribe por la salida estándar).",
    )
    args = parser.parse_args()

    if args.input:
        raw = Path(args.input).read_text(encoding="utf-8")
    else:
        if sys.stdin.isatty():
            print("Pega el texto y termina con Ctrl+D:", file=sys.stderr)
        raw = sys.stdin.read()

    markdown = convert(raw)
    if args.output:
        Path(args.output).write_text(markdown, encoding="utf-8")
    else:
        sys.stdout.write(markdown)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
