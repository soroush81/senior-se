#!/usr/bin/env python3
"""Render a lesson Markdown file to a standalone RTL HTML page (phone-friendly).

Usage: python3 tools/render_lesson.py curriculum/lessons/m01/w01/d01-jvm-architecture.md
Needs: pip install markdown pyyaml
The web app renders lessons itself (/lessons/<day>); this is only an offline preview.
"""
import re
import sys
from pathlib import Path

import markdown
import yaml

FRONT_MATTER = re.compile(r"\A---\r?\n(.*?)\r?\n---\r?\n", re.S)
STATUS_FA = {"DRAFT": "پیش‌نویس", "VALIDATED": "اعتبارسنجی‌شده", "REVIEWED": "بازبینی‌شده"}

CSS = """
*{box-sizing:border-box}html,body{overflow-x:hidden}
:root{color-scheme:light dark;--bg:#fbfaf7;--fg:#1d1d1f;--mut:#666;--acc:#2b6cb0;--code:#f1efe9;--bd:#ddd}
@media(prefers-color-scheme:dark){:root{--bg:#16171a;--fg:#e9e9ea;--mut:#9a9a9a;--acc:#7fb3ff;--code:#23252a;--bd:#333}}
body{margin:0;background:var(--bg);color:var(--fg);font:17px/1.9 Vazirmatn,"Segoe UI",Tahoma,sans-serif}
main{max-width:820px;margin:auto;padding:20px 16px 60px;min-width:0;overflow-wrap:anywhere}
h1{font-size:1.45em;line-height:1.5}h2{margin-top:2em;border-bottom:1px solid var(--bd);padding-bottom:.2em;font-size:1.2em}
pre,code{direction:ltr;text-align:left;font-family:"JetBrains Mono",Menlo,Consolas,monospace;font-size:.85em}
code{background:var(--code);padding:1px 5px;border-radius:4px;unicode-bidi:isolate;overflow-wrap:anywhere}
pre{max-width:100%;background:var(--code);padding:12px;border-radius:8px;overflow-x:auto;line-height:1.5}
pre code{padding:0;background:none;overflow-wrap:normal}
table{border-collapse:collapse;display:block;max-width:100%;overflow-x:auto;font-size:.92em}
th,td{border:1px solid var(--bd);padding:6px 8px;vertical-align:top}
blockquote{margin:1em 0;padding:.2em 1em;border-inline-start:4px solid var(--acc);color:var(--mut)}
details{background:var(--code);padding:10px 14px;border-radius:8px}summary{cursor:pointer;font-weight:600}
a{color:var(--acc)}.status{background:var(--code);padding:8px 12px;border-radius:8px;font-size:.9em}pre.mermaid{text-align:center;background:transparent;direction:ltr}
"""

MERMAID = ('<script type="module">import m from "https://cdn.jsdelivr.net/npm/mermaid@11/dist/mermaid.esm.min.mjs";'
           'm.initialize({startOnLoad:true,securityLevel:"strict",'
           'theme:matchMedia("(prefers-color-scheme: dark)").matches?"dark":"default"});</script>')

LIST_ITEM = re.compile(r"^\s*(?:[-*]|\d+[.)])\s")


def blank_line_before_lists(text: str) -> str:
    """Python-Markdown needs a blank line before a list; GitHub doesn't. Add it outside code fences."""
    out, in_fence, prev = [], False, ""
    for line in text.splitlines():
        if line.lstrip().startswith("```"):
            in_fence = not in_fence
        if (not in_fence and LIST_ITEM.match(line) and prev.strip()
                and not LIST_ITEM.match(prev) and not prev.lstrip().startswith(("|", ">"))):
            out.append("")
        out.append(line)
        prev = line
    return "\n".join(out)


def render(md_path: Path) -> Path:
    raw = md_path.read_text(encoding="utf-8")
    fm = FRONT_MATTER.match(raw)
    meta = yaml.safe_load(fm.group(1)) if fm else {}
    src = blank_line_before_lists(raw[fm.end():] if fm else raw)
    title = next((l[2:].strip() for l in src.splitlines() if l.startswith("# ")), md_path.stem)
    body = markdown.markdown(src, extensions=["tables", "fenced_code"], output_format="html5")
    body = re.sub(r'<pre><code class="language-mermaid">(.*?)</code></pre>',
                  r'<pre class="mermaid">\1</pre>', body, flags=re.S)
    body = re.sub(r"<details><summary>(.*?)</summary>(.*?)</details>",
                  lambda m: "<details><summary>%s</summary>%s</details>" % (
                      m.group(1), markdown.markdown(blank_line_before_lists(m.group(2)), extensions=["tables"])),
                  body, flags=re.S)
    if meta:
        note = f" — {meta['statusNote']}" if meta.get("statusNote") else ""
        status = (f'<p class="status">وضعیت کیفیت: {STATUS_FA.get(meta.get("status"), meta.get("status"))}{note}'
                  f' · {meta.get("minutes")} دقیقه · سختی {meta.get("difficulty")} از ۵</p>')
        body = re.sub(r"(</h1>)", r"\1" + status.replace("\\", "\\\\"), body, count=1)
    html = (f'<!DOCTYPE html><html lang="fa" dir="rtl"><head><meta charset="utf-8">'
            f'<meta name="viewport" content="width=device-width,initial-scale=1"><title>{title}</title>'
            f'<style>{CSS}</style></head><body><main>{body}</main>{MERMAID}</body></html>')
    out = md_path.with_suffix(".html")
    out.write_text(html, encoding="utf-8")
    return out


if __name__ == "__main__":
    for arg in sys.argv[1:]:
        print(render(Path(arg)))
