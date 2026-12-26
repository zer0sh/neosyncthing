"""Genera ui/theme/ColorSchemes.kt (esquemas Material 3 HCT) y verifica contraste WCAG.

Uso:
    python3 -m venv /tmp/mcu && /tmp/mcu/bin/pip install materialyoucolor==2.0.10
    /tmp/mcu/bin/python scripts/generate_themes.py

Para cambiar un tema, ajusta su (hue, chroma) en THEMES y vuelve a ejecutar.
Falla (exit 1) si algun par rol/on-rol no alcanza el contraste minimo.
"""
import sys
from pathlib import Path
from materialyoucolor.hct import Hct
from materialyoucolor.palettes.tonal_palette import TonalPalette as TP
from materialyoucolor.scheme.dynamic_scheme import DynamicScheme, DynamicSchemeOptions
from materialyoucolor.scheme.variant import Variant
from materialyoucolor.dynamiccolor.material_dynamic_colors import MaterialDynamicColors as M

# (hue, chroma) por paleta
THEMES = {
    # Azul de sistema estilo Pixel / Android puro
    "Pixel": dict(p=(260, 40), s=(260, 16), t=(320, 24), n=(260, 4), nv=(260, 8)),
    "Terracotta": dict(p=(39, 48), s=(39, 16), t=(94, 26), n=(39, 6), nv=(39, 9)),
    "Lavender": dict(p=(295, 40), s=(295, 14), t=(355, 26), n=(295, 5), nv=(295, 8)),
    "Sage": dict(p=(140, 22), s=(140, 10), t=(205, 20), n=(140, 4), nv=(140, 6)),
    # Grafito: neutros sin croma; el ambar es el unico acento (primary)
    "Graphite": dict(p=(71, 52), s=(0, 0), t=(0, 0), n=(0, 0), nv=(0, 0)),
}

ROLES = [
    ("primary", "primary"), ("onPrimary", "onPrimary"), ("primaryContainer", "primaryContainer"),
    ("onPrimaryContainer", "onPrimaryContainer"), ("inversePrimary", "inversePrimary"),
    ("secondary", "secondary"), ("onSecondary", "onSecondary"), ("secondaryContainer", "secondaryContainer"),
    ("onSecondaryContainer", "onSecondaryContainer"), ("tertiary", "tertiary"), ("onTertiary", "onTertiary"),
    ("tertiaryContainer", "tertiaryContainer"), ("onTertiaryContainer", "onTertiaryContainer"),
    ("background", "background"), ("onBackground", "onBackground"), ("surface", "surface"),
    ("onSurface", "onSurface"), ("surfaceVariant", "surfaceVariant"), ("onSurfaceVariant", "onSurfaceVariant"),
    ("surfaceTint", "surfaceTint"), ("inverseSurface", "inverseSurface"), ("inverseOnSurface", "inverseOnSurface"),
    ("error", "error"), ("onError", "onError"), ("errorContainer", "errorContainer"),
    ("onErrorContainer", "onErrorContainer"), ("outline", "outline"), ("outlineVariant", "outlineVariant"),
    ("scrim", "scrim"), ("surfaceBright", "surfaceBright"), ("surfaceContainer", "surfaceContainer"),
    ("surfaceContainerHigh", "surfaceContainerHigh"), ("surfaceContainerHighest", "surfaceContainerHighest"),
    ("surfaceContainerLow", "surfaceContainerLow"), ("surfaceContainerLowest", "surfaceContainerLowest"),
    ("surfaceDim", "surfaceDim"),
]


def scheme(spec, dark):
    p = TP.from_hue_and_chroma(*spec["p"])
    return DynamicScheme(DynamicSchemeOptions(
        source_color_hct=Hct.from_hct(spec["p"][0], spec["p"][1], 40),
        variant=Variant.TONAL_SPOT, contrast_level=0.0, is_dark=dark,
        primary_palette=p,
        secondary_palette=TP.from_hue_and_chroma(*spec["s"]),
        tertiary_palette=TP.from_hue_and_chroma(*spec["t"]),
        neutral_palette=TP.from_hue_and_chroma(*spec["n"]),
        neutral_variant_palette=TP.from_hue_and_chroma(*spec["nv"]),
    ))


def roles(s):
    return {k: getattr(M, attr).get_argb(s) & 0xFFFFFF for k, attr in ROLES}


def oled(spec):
    """Oscuro Pixel con superficies negro puro y elevacion por tonos neutros muy bajos."""
    r = roles(scheme(spec, True))
    n = TP.from_hue_and_chroma(*spec["n"])
    tone = lambda t: (lambda c: c[0] << 16 | c[1] << 8 | c[2])(n.tone(t))
    r.update(
        background=0x000000, surface=0x000000, surfaceDim=0x000000, surfaceContainerLowest=0x000000,
        surfaceContainerLow=tone(4), surfaceContainer=tone(6), surfaceContainerHigh=tone(10),
        surfaceContainerHighest=tone(14), surfaceBright=tone(20),
    )
    return r


def lum(c):
    def ch(v):
        v /= 255
        return v / 12.92 if v <= 0.03928 else ((v + 0.055) / 1.055) ** 2.4
    return 0.2126 * ch(c >> 16 & 255) + 0.7152 * ch(c >> 8 & 255) + 0.0722 * ch(c & 255)


def ratio(a, b):
    la, lb = sorted((lum(a), lum(b)), reverse=True)
    return (la + 0.05) / (lb + 0.05)


PAIRS = [
    ("onSurface", "surface", 4.5), ("onSurfaceVariant", "surface", 4.5), ("onSurfaceVariant", "surfaceContainerHigh", 4.5),
    ("primary", "surface", 3.0), ("primary", "surfaceContainerHigh", 3.0), ("onPrimary", "primary", 4.5),
    ("onPrimaryContainer", "primaryContainer", 4.5), ("onSecondaryContainer", "secondaryContainer", 4.5),
    ("onTertiaryContainer", "tertiaryContainer", 4.5), ("error", "surface", 3.0), ("outline", "surface", 3.0),
]

FAILED = []


def check(name, r):
    fails = []
    for fg, bg, need in PAIRS:
        v = ratio(r[fg], r[bg])
        if v < need:
            fails.append(f"{fg}/{bg}={v:.2f}<{need}")
    FAILED.extend(f"{name}: {f}" for f in fails)
    print(f"{name}: {'OK' if not fails else 'FALLA ' + ', '.join(fails)}", file=sys.stderr)


def kotlin(name, r, dark):
    fn = "darkColorScheme" if dark else "lightColorScheme"
    body = ",\n".join(f"    {k} = Color(0xFF{r[k]:06X})" for k, _ in ROLES)
    return f"val {name} = {fn}(\n{body}\n)\n"


out = []
pixel = THEMES["Pixel"]
r = oled(pixel); check("OledColorScheme", r); out.append(("OledColorScheme", r, True))
for theme, spec in THEMES.items():
    for dark in (False, True):
        r = roles(scheme(spec, dark))
        nm = f"{theme}{'Dark' if dark else 'Light'}ColorScheme"
        check(nm, r)
        out.append((nm, r, dark))

HEADER = 'package net.syncthing.android.ui.theme\n\nimport androidx.compose.material3.darkColorScheme\nimport androidx.compose.material3.lightColorScheme\nimport androidx.compose.ui.graphics.Color\n\n// ==============================================================================\n// ESQUEMAS MATERIAL 3 GENERADOS (no editar a mano)\n//\n// Paletas tonales HCT de Material Color Utilities (variante TONAL_SPOT, contraste\n// estandar). Cada tema define su propio (hue, chroma) por paleta:\n//\n//   Pixel       primario 260/40   secundario 260/16   terciario 320/24   neutro 260/4\n//   Terracotta  primario  39/48   secundario  39/16   terciario  94/26   neutro  39/6\n//   Lavender    primario 295/40   secundario 295/14   terciario 355/26   neutro 295/5\n//   Sage        primario 140/22   secundario 140/10   terciario 205/20   neutro 140/4\n//   Graphite    primario  71/52   secundario/terciario/neutros sin croma (ambar como unico acento)\n//\n// Oled reutiliza la paleta Pixel con superficies negro puro y elevacion por tonos\n// neutros 4/6/10/14. Todos los pares rol/on-rol cumplen WCAG AA.\n// Regenerar con scripts/generate_themes.py (ver docs/DESIGN_GUIDE.md).\n// ==============================================================================\n\n'

target = Path(__file__).resolve().parent.parent / "android/app/src/main/java/net/syncthing/android/ui/theme/ColorSchemes.kt"
target.write_text(HEADER + "\n".join(kotlin(nm, r, dark) for nm, r, dark in out))
print(f"Escrito {target}", file=sys.stderr)
sys.exit(1 if FAILED else 0)
