"""
UPD scan edit: 19-ДВК от 15.11.2024 → 00ФР-000056 от 02.09.2024 (1C data).
Preserves signatures, stamps, header. Edits header + table rows + totals + shipping date.
"""
import pymupdf
from PIL import Image, ImageDraw, ImageFont
import io, os, sys

HERE = os.path.dirname(os.path.abspath(__file__))
SRC = os.path.join(HERE, 'source.pdf')
OUT = os.path.join(HERE, 'out.pdf')
PREVIEW = os.path.join(HERE, 'out_preview.png')
DPI = 300

d = pymupdf.open(SRC)
p = d[0]; p.set_rotation(90)
pix = p.get_pixmap(dpi=DPI)
img = Image.frombytes('RGB', (pix.width, pix.height), pix.samples)
draw = ImageDraw.Draw(img)

F_REG = '/usr/share/fonts/truetype/liberation/LiberationSans-Regular.ttf'
F_IT  = '/usr/share/fonts/truetype/liberation/LiberationSans-Italic.ttf'
def font(sz, italic=False):
    return ImageFont.truetype(F_IT if italic else F_REG, sz)

BG = (253, 253, 251)
INK = (28, 28, 34)

def wipe(x0, y0, x1, y1):
    draw.rectangle([x0, y0, x1, y1], fill=BG)

def put(text, x, y, sz=28, italic=False, anchor='la'):
    draw.text((x, y), text, font=font(sz, italic), fill=INK, anchor=anchor)

# ============ ШАПКА ============
# "19-ДВК" (x≈750..838, y≈129..154)
wipe(745, 126, 1010, 158)
put('00ФР-000056', 750, 128, sz=28)

# "15 ноября 2024 г." (x≈1225..1595, y≈129..155)
wipe(1220, 126, 1605, 158)
put('02 сентября 2024 г.', 1225, 128, sz=28)

# "№ 19-ДВК от 15.11.2024 г." in otgr row (x=1454..1790, y=500..520)
wipe(1450, 497, 1800, 524)
put('№ 00ФР-000056 от 02.09.2024 г.', 1454, 499, sz=26)

# ============ ТАБЛИЦА — СТРОКА 1 ============
# Row 1 data y: 872..1050 (5 text lines)
# Code col A (x=121..364), name col 1a (x=449..903)
wipe(125, 876, 360, 905)
put('00-00000234', 130, 880, sz=26)

# Name block: wipe all 5 lines
wipe(455, 880, 902, 1050)
put('Гибкий вал 10 м',                              460, 882,  sz=26)
put('Гибкий вал 10 м. Оплата на основании',         460, 920,  sz=22, italic=True)
put('Приложения №5 к Договору №112',                460, 950,  sz=22, italic=True)
put('от 01 сентября 2024г.',                         460, 980,  sz=22, italic=True)

# Col 3 "4,000" → "11,000" (col 1298..1461, right-aligned)
wipe(1303, 876, 1459, 905)
put('11,000', 1456, 880, sz=26, anchor='ra')
# Col 4 "35 733,33" → "18 450,00" (col 1461..1697)
wipe(1465, 876, 1695, 905)
put('18 450,00', 1692, 880, sz=26, anchor='ra')
# Col 5 "142 933,33" → "202 950,00" (col 1697..1956)
wipe(1700, 876, 1954, 905)
put('202 950,00', 1951, 880, sz=26, anchor='ra')
# Col 8 "28 586,67" → "40 590,00" (col 2253..2464)
wipe(2258, 876, 2462, 905)
put('40 590,00', 2459, 880, sz=26, anchor='ra')
# Col 9 "171 520,00" → "243 540,00" (col 2464..2720)
wipe(2468, 876, 2718, 905)
put('243 540,00', 2716, 880, sz=26, anchor='ra')

# ============ ТАБЛИЦА — СТРОКА 2 ============
# Row 2 data y: 1054..1194
wipe(125, 1058, 360, 1087)
put('00-00000235', 130, 1062, sz=26)

wipe(455, 1062, 902, 1194)
put('Гибкий вал 15 м',                              460, 1064, sz=26)
put('Гибкий вал 15 м. Оплата на основании',         460, 1102, sz=22, italic=True)
put('Приложения №5 к Договору №112',                460, 1132, sz=22, italic=True)
put('от 01 сентября 2024г.',                         460, 1162, sz=22, italic=True)

# Col 3 "9,000" → "5,000"
wipe(1303, 1058, 1459, 1087)
put('5,000', 1456, 1062, sz=26, anchor='ra')
# Col 4 "23 483,33" → "23 683,33"
wipe(1465, 1058, 1695, 1087)
put('23 683,33', 1692, 1062, sz=26, anchor='ra')
# Col 5 "211 350,00" → "118 416,67"
wipe(1700, 1058, 1954, 1087)
put('118 416,67', 1951, 1062, sz=26, anchor='ra')
# Col 8 "42 270,00" → "23 683,33"
wipe(2258, 1058, 2462, 1087)
put('23 683,33', 2459, 1062, sz=26, anchor='ra')
# Col 9 "253 620,00" → "142 100,00"
wipe(2468, 1058, 2718, 1087)
put('142 100,00', 2716, 1062, sz=26, anchor='ra')

# ============ ИТОГИ "Всего к оплате" (y=1200..1232) ============
# Col 5 "354 283,33" → "321 366,67"
wipe(1700, 1200, 1954, 1233)
put('321 366,67', 1951, 1204, sz=26, anchor='ra')
# Col 8 "70 856,67" → "64 273,33"
wipe(2258, 1200, 2462, 1233)
put('64 273,33', 2459, 1204, sz=26, anchor='ra')
# Col 9 "425 140,00" → "385 640,00"
wipe(2468, 1200, 2718, 1233)
put('385 640,00', 2716, 1204, sz=26, anchor='ra')

# ============ ДАТА ОТГРУЗКИ (y≈1727..1755) ============
# "15 ноября 2024г." → "02 сентября 2024г."  (x=704..949)
wipe(700, 1725, 960, 1756)
put('02 сентября 2024г.', 705, 1728, sz=26)

# Save preview + PDF
img.save(PREVIEW)
out = pymupdf.open()
pg = out.new_page(width=p.rect.width, height=p.rect.height)
rot = img.rotate(-90, expand=True)
buf = io.BytesIO(); rot.save(buf, format='JPEG', quality=92)
pg.insert_image(pg.rect, stream=buf.getvalue())
out.save(OUT)
print('OUT', OUT)
print('PREVIEW', PREVIEW)
