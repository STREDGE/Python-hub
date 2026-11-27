"""
UPD scan edit: 19-ДВК → 5ДВК, дата и строки таблицы под данные 1С.
Текст рендерится в супер-семплинге с лёгким блюром под JPEG-шум скана,
фон заливается не плоским прямоугольником, а шумом с теми же параметрами,
что в оригинале. Печати и подписи сохраняются цветовой маской.
"""
import pymupdf
from PIL import Image, ImageDraw, ImageFont, ImageFilter
import numpy as np
import io, os, random

HERE = os.path.dirname(os.path.abspath(__file__))
SRC = os.path.join(HERE, 'source.pdf')
OUT = os.path.join(HERE, 'out.pdf')
PREVIEW = os.path.join(HERE, 'out_preview.png')
DPI = 300
SS = 3  # supersampling for text rendering

d = pymupdf.open(SRC)
p = d[0]; p.set_rotation(90)
pix = p.get_pixmap(dpi=DPI)
img = Image.frombytes('RGB', (pix.width, pix.height), pix.samples)
orig = np.array(img).copy()
rng = np.random.default_rng(42)

F_REG = '/usr/share/fonts/truetype/liberation/LiberationSans-Regular.ttf'
F_IT  = '/usr/share/fonts/truetype/liberation/LiberationSans-Italic.ttf'
def font(sz, italic=False):
    return ImageFont.truetype(F_IT if italic else F_REG, sz)

# Фон и чернила подобраны под скан (замерено по пустым клеткам / чёрным глифам).
BG_MEAN = np.array([253, 253, 251], dtype=np.int16)
BG_STD  = 4.0
INK = (30, 30, 30)

arr = np.array(img)  # работаем на numpy, PIL draw только для рендера глифов
# маска пикселей нового текста — чтобы восстановление подписей не лезло в буквы
text_mask = np.zeros(arr.shape[:2], dtype=bool)

def noisy_bg(h, w):
    base = np.tile(BG_MEAN, (h, w, 1)).astype(np.float32)
    base += rng.normal(0, BG_STD, base.shape)
    return np.clip(base, 0, 255).astype(np.uint8)

def wipe(x0, y0, x1, y1):
    h, w = y0-y0+y1-y0, x1-x0
    arr[y0:y1, x0:x1] = noisy_bg(y1-y0, x1-x0)

def put(text, x, y, sz=28, italic=False, anchor='la'):
    """Супер-семплинг + лёгкий блюр → как в скане."""
    f = font(sz*SS, italic)
    # оцениваем размер глифов
    tmp = Image.new('L', (10,10), 0)
    bbox = ImageDraw.Draw(tmp).textbbox((0,0), text, font=f, anchor=anchor)
    pad = sz*SS
    W = bbox[2]-bbox[0] + 2*pad
    H = bbox[3]-bbox[1] + 2*pad
    canvas = Image.new('L', (W, H), 0)
    dc = ImageDraw.Draw(canvas)
    ox = pad - bbox[0]; oy = pad - bbox[1]
    # stroke_width=SS даёт +0.3..0.5 к весу на выходе — так же, как JPEG «толстит»
    dc.text((ox, oy), text, font=f, fill=255, anchor=anchor,
            stroke_width=max(1, SS//3), stroke_fill=255)
    canvas = canvas.resize((W//SS, H//SS), Image.LANCZOS)
    canvas = canvas.filter(ImageFilter.GaussianBlur(radius=0.5))
    alpha = np.array(canvas).astype(np.float32) / 255.0
    # координаты вставки: (x,y) в исходных коодинатах — куда попал bbox[0]/bbox[1]
    # в супер-семпл. координатах левый-верх canvas находится в (x - pad/SS + bbox[0]/SS, ...)
    px = x - pad//SS + bbox[0]//SS
    py = y - pad//SS + bbox[1]//SS
    h, w = alpha.shape
    x0 = px; y0 = py; x1 = px+w; y1 = py+h
    if x0<0 or y0<0 or x1>arr.shape[1] or y1>arr.shape[0]:
        # обрезаем
        cx0=max(0,-x0); cy0=max(0,-y0)
        cx1=w-max(0,x1-arr.shape[1]); cy1=h-max(0,y1-arr.shape[0])
        alpha = alpha[cy0:cy1, cx0:cx1]
        x0=max(0,x0); y0=max(0,y0); x1=x0+alpha.shape[1]; y1=y0+alpha.shape[0]
    region = arr[y0:y1, x0:x1].astype(np.float32)
    ink = np.array(INK, dtype=np.float32)
    a3 = alpha[..., None]
    region = region * (1 - a3) + ink * a3
    arr[y0:y1, x0:x1] = np.clip(region, 0, 255).astype(np.uint8)
    # отмечаем, где лежит новый текст (с запасом) — для защиты от restore подписей
    text_mask[y0:y1, x0:x1] |= alpha > 0.08

# ============ ШАПКА ============
wipe(745, 126, 1010, 158); put('5ДВК', 750, 128, sz=28)
wipe(1220, 126, 1605, 158); put('02 сентября 2024 г.', 1225, 128, sz=28)
wipe(1450, 497, 1800, 524); put('№ 5ДВК от 02.09.2024 г.', 1454, 499, sz=27)

# ============ ТАБЛИЦА — СТРОКА 1 ============
wipe(125, 876, 360, 905); put('00-00000234', 130, 880, sz=27)
wipe(455, 880, 902, 1050)
put('Гибкий вал 10 м',                       460, 882,  sz=27)
put('Гибкий вал 10 м. Оплата на основании',  460, 918,  sz=24, italic=True)
put('Приложения №5 к Договору №112',          460, 948,  sz=24, italic=True)
put('от 01 сентября 2024г.',                  460, 978,  sz=24, italic=True)
wipe(1303, 876, 1459, 905); put('11,000', 1456, 880, sz=28, anchor='ra')
wipe(1465, 876, 1695, 905); put('18 450,00', 1692, 880, sz=28, anchor='ra')
wipe(1700, 876, 1954, 905); put('202 950,00', 1951, 880, sz=28, anchor='ra')
wipe(2258, 876, 2462, 905); put('40 590,00', 2459, 880, sz=28, anchor='ra')
wipe(2468, 876, 2718, 905); put('243 540,00', 2716, 880, sz=28, anchor='ra')

# ============ ТАБЛИЦА — СТРОКА 2 ============
wipe(125, 1058, 360, 1087); put('00-00000235', 130, 1062, sz=27)
wipe(455, 1062, 902, 1194)
put('Гибкий вал 15 м',                       460, 1064, sz=27)
put('Гибкий вал 15 м. Оплата на основании',  460, 1100, sz=24, italic=True)
put('Приложения №5 к Договору №112',          460, 1130, sz=24, italic=True)
put('от 01 сентября 2024г.',                  460, 1160, sz=24, italic=True)
wipe(1303, 1058, 1459, 1087); put('5,000', 1456, 1062, sz=28, anchor='ra')
wipe(1465, 1058, 1695, 1087); put('23 683,33', 1692, 1062, sz=28, anchor='ra')
wipe(1700, 1058, 1954, 1087); put('118 416,67', 1951, 1062, sz=28, anchor='ra')
wipe(2258, 1058, 2462, 1087); put('23 683,33', 2459, 1062, sz=28, anchor='ra')
wipe(2468, 1058, 2718, 1087); put('142 100,00', 2716, 1062, sz=28, anchor='ra')

# ============ ИТОГИ ============
wipe(1700, 1200, 1954, 1233); put('321 366,67', 1951, 1204, sz=28, anchor='ra')
wipe(2258, 1200, 2462, 1233); put('64 273,33', 2459, 1204, sz=28, anchor='ra')
wipe(2468, 1200, 2718, 1233); put('385 640,00', 2716, 1204, sz=28, anchor='ra')

# ============ ДАТА ОТГРУЗКИ ============
wipe(700, 1725, 960, 1756); put('02 сентября 2024г.', 705, 1728, sz=27)

# ===== ВОССТАНОВЛЕНИЕ ПОДПИСЕЙ =====
cur = arr
r_o = orig[:,:,0].astype(int); g_o = orig[:,:,1].astype(int); b_o = orig[:,:,2].astype(int)
is_sig = ((b_o - r_o) >= 8) | ((g_o - r_o) >= 8) & ((b_o - r_o) >= 4)
sig_val = (r_o + g_o + b_o) / 3
is_sig = is_sig & (sig_val < 240)
# Пиксели, где сейчас фон (не затронуты глифами)
r_c = cur[:,:,0].astype(int); g_c = cur[:,:,1].astype(int); b_c = cur[:,:,2].astype(int)
is_bg = (np.abs(r_c - BG_MEAN[0]) < 12) & (np.abs(g_c - BG_MEAN[1]) < 12) & (np.abs(b_c - BG_MEAN[2]) < 12)
# расширяем маску текста на 2 пикселя, чтобы restore не лез вплотную к буквам
from scipy.ndimage import binary_dilation
try:
    text_guard = binary_dilation(text_mask, iterations=2)
except Exception:
    text_guard = text_mask
restore = is_sig & is_bg & (~text_guard)
cur[restore] = orig[restore]

img = Image.fromarray(cur)
img.save(PREVIEW)
out = pymupdf.open()
pg = out.new_page(width=p.rect.width, height=p.rect.height)
rot = img.rotate(-90, expand=True)
buf = io.BytesIO(); rot.save(buf, format='JPEG', quality=88)
pg.insert_image(pg.rect, stream=buf.getvalue())
out.save(OUT)
print('OUT', OUT); print('PREVIEW', PREVIEW)
