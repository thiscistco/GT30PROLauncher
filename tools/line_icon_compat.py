#!/usr/bin/env python3
"""Compatibility helpers for the former dot-matrix icon generators.

The visual source of truth is now ``line-icons.json`` and
``generate_line_icons.py``.  These helpers let older scripts and tests keep
their entry points without ever overwriting the rounded-line assets.
"""
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]


def paths(resource):
    preview = resource.removeprefix("ic_").replace("_", "-") + ".svg"
    return (ROOT / "app/src/main/res/drawable" / (resource + ".xml"),
            ROOT / "preview/assets" / preview)


def outputs(*resources):
    for resource in resources:
        for path in paths(resource):
            yield path, path.read_text(encoding="utf-8")


def write(items):
    for path, content in items:
        path.write_text(content, encoding="utf-8")
