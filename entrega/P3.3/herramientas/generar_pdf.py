"""Genera los PDF del paquete de auditoría a partir de sus Markdown.

Uso: python generar_pdf.py <navegador-chromium> <archivo.md> [...]
Necesita los paquetes markdown y pikepdf. Cada PDF se escribe junto a su
Markdown, con título y autor y sin el nombre de las herramientas en los
metadatos.
"""
import html
import subprocess
import sys
import tempfile
from pathlib import Path

import markdown
import pikepdf

AUTOR = "JADE Salud, Grupo D"

CSS = """
@page { size: A4; margin: 16mm 17mm 16mm 17mm; }
body { font-family: "Helvetica Neue", Helvetica, Arial, sans-serif; font-size: 9.6pt;
       line-height: 1.42; color: #1d1d1f; }
h1 { font-weight: 400; font-size: 19pt; color: #2b5cab; margin: 0 0 6pt; }
h2 { font-weight: 400; font-size: 12.5pt; color: #2b5cab; margin: 13pt 0 4pt; }
p { margin: 0 0 6pt; }
body { counter-reset: paso; }
ol { margin: 0 0 6pt; padding-left: 15pt; list-style: none; }
ol > li { counter-increment: paso; position: relative; }
ol > li::before { content: counter(paso) "."; position: absolute; left: -15pt; }
ol li, ul li { margin-bottom: 4pt; }
ul { margin: 0 0 6pt; padding-left: 13pt; }
code { font-family: Menlo, Consolas, monospace; font-size: 8.3pt; }
pre { background: #f4f5f7; padding: 5pt 7pt; margin: 0 0 6pt; white-space: pre-wrap;
      word-break: break-all; }
pre code { font-size: 8pt; }
table { border-collapse: collapse; width: 100%; font-size: 8.4pt; margin: 4pt 0 6pt; }
th { text-align: left; font-weight: 400; color: #555; background: #eef1f6; }
th, td { padding: 3.5pt 5pt; vertical-align: top; border-bottom: 0.6pt solid #d5d9e0; }
td:first-child { width: 26%; } td:nth-child(2) { width: 18%; }
tr { page-break-inside: avoid; }
h2 { page-break-after: avoid; }
"""


def generar(navegador: str, md: Path) -> Path:
    texto = md.read_text(encoding="utf-8")
    titulo = texto.splitlines()[0].lstrip("# ").strip()
    cuerpo = markdown.markdown(texto, extensions=["tables", "fenced_code"])
    pagina = (
        f'<!doctype html><html lang="es"><head><meta charset="utf-8">'
        f"<title>{html.escape(titulo)}</title><style>{CSS}</style></head>"
        f"<body>{cuerpo}</body></html>"
    )
    destino = md.with_suffix(".pdf")
    with tempfile.TemporaryDirectory() as tmp:
        fuente = Path(tmp) / "doc.html"
        fuente.write_text(pagina, encoding="utf-8")
        bruto = Path(tmp) / "doc.pdf"
        subprocess.run(
            [navegador, "--headless=new", "--disable-gpu", "--no-pdf-header-footer",
             f"--print-to-pdf={bruto}", fuente.as_uri()],
            check=True, capture_output=True,
        )
        with pikepdf.open(bruto) as pdf:
            for clave in list(pdf.docinfo.keys()):
                del pdf.docinfo[clave]
            pdf.docinfo["/Title"] = titulo
            pdf.docinfo["/Author"] = AUTOR
            if "/Metadata" in pdf.Root:
                del pdf.Root["/Metadata"]
            pdf.save(destino, fix_metadata_version=False, deterministic_id=True)
    return destino


if __name__ == "__main__":
    if len(sys.argv) < 3:
        raise SystemExit(__doc__)
    for ruta in sys.argv[2:]:
        print(generar(sys.argv[1], Path(ruta)))
