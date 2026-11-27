"""
UPD scan edit: 19-ДВК от 15.11.2024 → 00ФР-000056 от 02.09.2024.
Печати и подписи сохраняются цветовой маской: после правок
восстанавливаются все «синие» (не нейтральные) пиксели оригинала
в тех клетках, которые мы затёрли под фон.
"""
import pymupdf
from PIL import Image, ImageDraw, ImageFont
import numpy as np
import io, os

HERE = os.path.dirname(os.path.abspath(__file__))
SRC = os.path.join(HERE, 'source.pdf')
OUT = os.path.join(HERE, 'out.pdf')
PREVIEW = os.path.join(HERE, 'out_preview.png')
DPI = 300

d = pymupdf.open(SRC)
p = d[0]; p.set_rotation(90)
pix = p.get_pixmap(dpi=DPI)
img = Image.frombytes('RGB', (pix.width, pix.height), pix.samples)
orig = np.array(img).copy()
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
wipe(745, 126, 1010, 158); put('00ФР-000056', 750, 128, sz=28)
wipe(1220, 126, 1605, 158); put('02 сентября 2024 г.', 1225, 128, sz=28)
wipe(1450, 497, 1800, 524); put('№ 00ФР-000056 от 02.09.2024 г.', 1454, 499, sz=26)

# ============ ТАБЛИЦА — СТРОКА 1 ============
wipe(125, 876, 360, 905); put('00-00000234', 130, 880, sz=26)
wipe(455, 880, 902, 1050)
put('Гибкий вал 10 м',                       460, 882,  sz=26)
put('Гибкий вал 10 м. Оплата на основании',  460, 920,  sz=22, italic=True)
put('Приложения №5 к Договору №112',          460, 950,  sz=22, italic=True)
put('от 01 сентября 2024г.',                  460, 980,  sz=22, italic=True)
wipe(1303, 876, 1459, 905); put('11,000', 1456, 880, sz=26, anchor='ra')
wipe(1465, 876, 1695, 905); put('18 450,00', 1692, 880, sz=26, anchor='ra')
wipe(1700, 876, 1954, 905); put('202 950,00', 1951, 880, sz=26, anchor='ra')
wipe(2258, 876, 2462, 905); put('40 590,00', 2459, 880, sz=26, anchor='ra')
wipe(2468, 876, 2718, 905); put('243 540,00', 2716, 880, sz=26, anchor='ra')

# ============ ТАБЛИЦА — СТРОКА 2 ============
wipe(125, 1058, 360, 1087); put('00-00000235', 130, 1062, sz=26)
wipe(455, 1062, 902, 1194)
put('Гибкий вал 15 м',                       460, 1064, sz=26)
put('Гибкий вал 15 м. Оплата на основании',  460, 1102, sz=22, italic=True)
put('Приложения №5 к Договору №112',          460, 1132, sz=22, italic=True)
put('от 01 сентября 2024г.',                  460, 1162, sz=22, italic=True)
wipe(1303, 1058, 1459, 1087); put('5,000', 1456, 1062, sz=26, anchor='ra')
wipe(1465, 1058, 1695, 1087); put('23 683,33', 1692, 1062, sz=26, anchor='ra')
wipe(1700, 1058, 1954, 1087); put('118 416,67', 1951, 1062, sz=26, anchor='ra')
wipe(2258, 1058, 2462, 1087); put('23 683,33', 2459, 1062, sz=26, anchor='ra')
wipe(2468, 1058, 2718, 1087); put('142 100,00', 2716, 1062, sz=26, anchor='ra')

# ============ ИТОГИ ============
wipe(1700, 1200, 1954, 1233); put('321 366,67', 1951, 1204, sz=26, anchor='ra')
wipe(2258, 1200, 2462, 1233); put('64 273,33', 2459, 1204, sz=26, anchor='ra')
wipe(2468, 1200, 2718, 1233); put('385 640,00', 2716, 1204, sz=26, anchor='ra')

# ============ ДАТА ОТГРУЗКИ ============
wipe(700, 1725, 960, 1756); put('02 сентября 2024г.', 705, 1728, sz=26)

# ===== ВОССТАНОВЛЕНИЕ ПОДПИСЕЙ =====
# Везде, где итоговый пиксель близок к фону BG (мы залили), но
# оригинал в этом месте был «синим» (не нейтральным) — вернуть оригинал.
cur = np.array(img)
r_o = orig[:,:,0].astype(int); g_o = orig[:,:,1].astype(int); b_o = orig[:,:,2].astype(int)
# «Синие» пиксели подписей/печатей: B заметно больше R, или GB > R
is_sig = ((b_o - r_o) >= 8) | ((g_o - r_o) >= 8) & (b_o - r_o >= 4)
# и достаточно тёмные/насыщенные, чтобы отличать от белизны бумаги
sig_val = (r_o + g_o + b_o) / 3
is_sig = is_sig & (sig_val < 240)

# Пиксели, которые мы залили фоном (не трогаем те, что уже перекрыты буквами):
r_c = cur[:,:,0].astype(int); g_c = cur[:,:,1].astype(int); b_c = cur[:,:,2].astype(int)
is_bg = (np.abs(r_c - BG[0]) < 3) & (np.abs(g_c - BG[1]) < 3) & (np.abs(b_c - BG[2]) < 3)

restore = is_sig & is_bg
cur[restore] = orig[restore]
img = Image.fromarray(cur)

# Сохранить
img.save(PREVIEW)
out = pymupdf.open()
pg = out.new_page(width=p.rect.width, height=p.rect.height)
rot = img.rotate(-90, expand=True)
buf = io.BytesIO(); rot.save(buf, format='JPEG', quality=92)
pg.insert_image(pg.rect, stream=buf.getvalue())
out.save(OUT)
print('OUT', OUT); print('PREVIEW', PREVIEW)
