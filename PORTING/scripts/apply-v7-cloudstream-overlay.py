#!/usr/bin/env python3
"""Apply the small, deterministic CloudStream presentation overlay to the pinned V7 source."""

from __future__ import annotations

import argparse
import pathlib
import shutil
import subprocess
import sys

EXPECTED_V7 = "a13ec48cd4a51e7569ea38d2ea9e4e36eb50e575"


def replace_once(text: str, old: str, new: str, label: str) -> str:
    count = text.count(old)
    if count != 1:
        raise RuntimeError(f"{label}: expected exactly one source anchor, found {count}")
    return text.replace(old, new, 1)


def apply(v7: pathlib.Path, root: pathlib.Path) -> None:
    rev = subprocess.check_output(
        ["git", "-C", str(v7), "rev-parse", "HEAD"], text=True
    ).strip()
    if rev != EXPECTED_V7:
        raise RuntimeError(f"V7 source pin mismatch: {rev} != {EXPECTED_V7}")

    source_header = root / "PORTING/native/cloudstream_presentation.h"
    target_header = v7 / "src/app/cloudstream_presentation.h"
    target_header.parent.mkdir(parents=True, exist_ok=True)
    shutil.copyfile(source_header, target_header)

    browse_path = v7 / "src/screens/browse_screen.cpp"
    browse = browse_path.read_text(encoding="utf-8")
    if '#include "../app/cloudstream_presentation.h"' not in browse:
        browse = replace_once(
            browse,
            '#include "../platform/log.h"\n',
            '#include "../platform/log.h"\n#include "../app/cloudstream_presentation.h"\n',
            "browse include",
        )

    replacements = [
        (
            "static const std::string &title(const Item &m) { return m.title; }",
            "static std::string title(const Item &m) { return cloudstream::movieCard(\"\", m).title; }",
            "movie title mapping",
        ),
        (
            "static const std::string &image(const Item &m) { return m.icon; }",
            "static std::string image(const Item &m) { return cloudstream::movieCard(\"\", m).poster; }",
            "movie poster mapping",
        ),
        (
            """        static std::string meta(App &a, const Item &m) {
            std::string s;
            auto add = [&s](const std::string &part) {
                if (!part.empty()) {
                    s += (s.empty() ? "" : "  \\xC2\\xB7  ") + part;
                }
            };
            add(m.year > 0 ? std::to_string(m.year) : "");
            add(fmt::rating(m.rating));""",
            """        static std::string meta(App &a, const Item &m) {
            const auto card = cloudstream::movieCard(a.session().profile.id, m);
            std::string s;
            auto add = [&s](const std::string &part) {
                if (!part.empty()) {
                    s += (s.empty() ? "" : "  \\xC2\\xB7  ") + part;
                }
            };
            add(card.year > 0 ? std::to_string(card.year) : "");
            add(fmt::rating(card.rating));""",
            "movie metadata mapping",
        ),
        (
            "static const std::string &title(const Item &s) { return s.title; }",
            "static std::string title(const Item &s) { return cloudstream::seriesCard(\"\", s).title; }",
            "series title mapping",
        ),
        (
            "static const std::string &image(const Item &s) { return s.cover; }",
            "static std::string image(const Item &s) { return cloudstream::seriesCard(\"\", s).poster; }",
            "series poster mapping",
        ),
        (
            """        static std::string meta(App &, const Item &s) {
            std::string out;
            auto add = [&out](const std::string &part) {
                if (!part.empty()) {
                    out += (out.empty() ? "" : "  \\xC2\\xB7  ") + part;
                }
            };
            add(s.year > 0 ? std::to_string(s.year) : "");
            add(fmt::rating(s.rating));
            add(s.genre);""",
            """        static std::string meta(App &a, const Item &s) {
            const auto card = cloudstream::seriesCard(a.session().profile.id, s);
            std::string out;
            auto add = [&out](const std::string &part) {
                if (!part.empty()) {
                    out += (out.empty() ? "" : "  \\xC2\\xB7  ") + part;
                }
            };
            add(card.year > 0 ? std::to_string(card.year) : "");
            add(fmt::rating(card.rating));
            add(card.genres);""",
            "series metadata mapping",
        ),
    ]

    for old, new, label in replacements:
        if new not in browse:
            browse = replace_once(browse, old, new, label)
    browse_path.write_text(browse, encoding="utf-8", newline="\n")

    # Guard the overlay against accidental partial application on future upstream revisions.
    required = [
        "cloudstream::movieCard(a.session().profile.id, m)",
        "cloudstream::seriesCard(a.session().profile.id, s)",
        "cloudstream::movieCard(\"\", m).poster",
        "cloudstream::seriesCard(\"\", s).poster",
    ]
    for marker in required:
        if marker not in browse:
            raise RuntimeError(f"overlay verification failed: missing {marker}")

    print("CloudStream card mapping applied to V7 Movies and Series browsing.")
    print("V7 stream/profile identifiers and playback paths remain unchanged.")


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--v7-dir", required=True, type=pathlib.Path)
    args = parser.parse_args()
    root = pathlib.Path(__file__).resolve().parents[2]
    try:
        apply(args.v7_dir.resolve(), root)
    except Exception as exc:
        print(f"CloudStream overlay failed: {exc}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
