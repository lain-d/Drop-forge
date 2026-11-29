"""Copy the web app into the Android assets so it runs offline, with the fonts bundled."""
import re
import shutil
import sys
from pathlib import Path

src, out_dir = Path(sys.argv[1]), Path(sys.argv[2])
fonts_src = Path(__file__).parent / "fonts"
(out_dir / "fonts").mkdir(parents=True, exist_ok=True)
for f in fonts_src.glob("*.woff2"):
    shutil.copy(f, out_dir / "fonts" / f.name)

css = """@font-face{font-family:"Black Ops One";font-weight:400;font-display:swap;src:url(fonts/black-ops-one-400.woff2) format('woff2')}
@font-face{font-family:"Exo 2";font-weight:400;font-display:swap;src:url(fonts/exo-2-400.woff2) format('woff2')}
@font-face{font-family:"Exo 2";font-weight:600;font-display:swap;src:url(fonts/exo-2-600.woff2) format('woff2')}
@font-face{font-family:"Exo 2";font-weight:800;font-display:swap;src:url(fonts/exo-2-800.woff2) format('woff2')}
@font-face{font-family:"Share Tech Mono";font-weight:400;font-display:swap;src:url(fonts/share-tech-mono-400.woff2) format('woff2')}
"""
(out_dir / "fonts.css").write_text(css)

html = src.read_text(encoding="utf-8")
html = re.sub(r'<link rel="preconnect"[^>]*>\s*', "", html)
html, n = re.subn(r'<link href="https://fonts\.googleapis\.com/[^"]*" rel="stylesheet">', '<link href="fonts.css" rel="stylesheet">', html)
if n != 1:
    sys.exit("expected one Google Fonts link, found %d" % n)
for icon in ("favicon-32.png", "apple-touch-icon.png"):
    p = src.parent / icon
    if p.exists():
        shutil.copy(p, out_dir / icon)
(out_dir / "index.html").write_text(html, encoding="utf-8")
print("assets ready:", out_dir)
