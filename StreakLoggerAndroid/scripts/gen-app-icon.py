"""Sinh app icon Streak Logger từ đúng hình học logo web (src/theme/brand.js): cookie 12 cánh + ngọn lửa."""
import math, os, re
import cairosvg

OUT = 'out/icon'
BRAND, CORE, BG = '#7C3AED', '#DDC9FF', '#EADDFF'
FLAME = 'M12 3q1 4 4 6.5t3 5.5a1 1 0 0 1-14 0 5 5 0 0 1 1-3 1 1 0 0 0 5 0c0-2-1.5-3-1.5-5q0-2 2.5-4'
FLAME_CORE = 'M12 21.2a3.4 3.4 0 0 1-3.4-3.4c0-1.9 1.7-2.7 2.4-4.7 1 1.5 4.4 2.8 4.4 4.7a3.4 3.4 0 0 1-3.4 3.4z'

def cookie(cx=256, cy=256, radius=236, amp=15, lobes=12, steps=360):
    pts = []
    for i in range(steps):
        t = i / steps * math.pi * 2
        r = radius + amp * math.cos(lobes * t)
        pts.append(f'{cx + r*math.cos(t - math.pi/2):.2f} {cy + r*math.sin(t - math.pi/2):.2f}')
    return 'M' + 'L'.join(pts) + 'Z'
COOKIE = cookie()

def transform_path(d, k, tx, ty):
    """Phóng to đường path (lệnh tương đối) theo hệ số k và tịnh tiến điểm M đầu tiên; dùng để gộp ngọn lửa vào cùng path với cookie."""
    toks = re.findall(r'[A-Za-z]|-?\d*\.?\d+', d)
    out, i, cmd, first = [], 0, None, True
    argc = {'M':2,'m':2,'L':2,'l':2,'H':1,'h':1,'V':1,'v':1,'Q':4,'q':4,'T':2,'t':2,'C':6,'c':6,'A':7,'a':7}
    while i < len(toks):
        if toks[i].isalpha():
            cmd = toks[i]; out.append(cmd); i += 1; continue
        n = argc[cmd]; args = [float(x) for x in toks[i:i+n]]; i += n
        if cmd in 'Aa':
            args = [args[0]*k, args[1]*k, args[2], args[3], args[4], args[5]*k, args[6]*k]
        else:
            args = [a*k for a in args]
        if cmd == 'M' and first:
            args[0] += tx; args[1] += ty; first = False
        out.append(' '.join(f'{a:g}' for a in args))
    return ''.join(o if o.isalpha() else ' '+o+' ' for o in out).replace('  ',' ').strip()+'Z'
FLAME_BIG = transform_path(FLAME, 14, 88, 86)

S = 66 / 512      # cookie rộng 66dp trong khung 108dp (vùng an toàn của adaptive icon)
OFF = (108 - 66) / 2

fg = f'''<?xml version="1.0" encoding="utf-8"?>
<!-- Lớp trước của icon: khối cookie 12 cánh (Material 3 Expressive) + ngọn lửa, hình học giống logo web. -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <group android:translateX="{OFF}" android:translateY="{OFF}" android:scaleX="{S:.8f}" android:scaleY="{S:.8f}">
        <path android:fillColor="{BRAND}" android:pathData="{COOKIE}" />
        <group android:translateX="88" android:translateY="86" android:scaleX="14" android:scaleY="14">
            <path android:fillColor="#FFFFFF" android:strokeColor="#FFFFFF" android:strokeWidth="1.1"
                android:strokeLineCap="round" android:strokeLineJoin="round" android:pathData="{FLAME}" />
            <path android:fillColor="{CORE}" android:pathData="{FLAME_CORE}" />
        </group>
    </group>
</vector>
'''
# Themed icon (Android 13+): một màu, ngọn lửa là phần khoét trong cookie, lõi lửa tô lại.
mono = f'''<?xml version="1.0" encoding="utf-8"?>
<!-- Biến thể themed icon (Android 13+): chỉ dùng kênh alpha, hệ thống tự phủ màu theo hình nền. -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <group android:translateX="{OFF}" android:translateY="{OFF}" android:scaleX="{S:.8f}" android:scaleY="{S:.8f}">
        <group android:translateX="88" android:translateY="86" android:scaleX="14" android:scaleY="14">
            <path android:fillColor="#FF000000" android:pathData="{FLAME_CORE}" />
        </group>
        <path android:fillColor="#FF000000" android:fillType="evenOdd"
            android:pathData="{COOKIE}{FLAME_BIG}" />
    </group>
</vector>
'''
os.makedirs(OUT + '/drawable', exist_ok=True)
os.makedirs(OUT + '/mipmap-anydpi-v26', exist_ok=True)
os.makedirs(OUT + '/values', exist_ok=True)
open(OUT + '/drawable/ic_launcher_foreground.xml', 'w').write(fg)
open(OUT + '/drawable/ic_launcher_monochrome.xml', 'w').write(mono)
open(OUT + '/values/ic_launcher_background.xml', 'w').write(f'<?xml version="1.0" encoding="utf-8"?>\n<resources>\n    <color name="ic_launcher_background">{BG}</color>\n</resources>\n')
adaptive = '''<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@color/ic_launcher_background" />
    <foreground android:drawable="@drawable/ic_launcher_foreground" />
    <monochrome android:drawable="@drawable/ic_launcher_monochrome" />
</adaptive-icon>
'''
open(OUT + '/mipmap-anydpi-v26/ic_launcher.xml', 'w').write(adaptive)
open(OUT + '/mipmap-anydpi-v26/ic_launcher_round.xml', 'w').write(adaptive)

# ---- Ảnh xem trước (SVG -> PNG) ----
def svg_icon(size, mask):
    flame = f'<g transform="translate({OFF} {OFF}) scale({S})"><path d="{COOKIE}" fill="{BRAND}"/><g transform="translate(88 86) scale(14)"><path d="{FLAME}" fill="#fff" stroke="#fff" stroke-width="1.1" stroke-linejoin="round" stroke-linecap="round"/><path d="{FLAME_CORE}" fill="{CORE}"/></g></g>'
    clip = {'circle': '<circle cx="54" cy="54" r="54"/>', 'squircle': '<rect width="108" height="108" rx="34"/>', 'none': '<rect width="108" height="108"/>'}[mask]
    return f'<svg xmlns="http://www.w3.org/2000/svg" width="{size}" height="{size}" viewBox="0 0 108 108"><defs><clipPath id="m">{clip}</clipPath></defs><g clip-path="url(#m)"><rect width="108" height="108" fill="{BG}"/>{flame}</g></svg>'
cairosvg.svg2png(bytestring=svg_icon(512, 'none').encode(), write_to=OUT + '/ic_launcher-playstore.png')
sheet = f'<svg xmlns="http://www.w3.org/2000/svg" width="1100" height="420" viewBox="0 0 1100 420"><rect width="1100" height="420" fill="#FEF7FF"/>'
for i, (m, label) in enumerate([('circle', 'Tròn'), ('squircle', 'Bo góc'), ('none', 'Vuông')]):
    inner = svg_icon(240, m).replace('<svg xmlns="http://www.w3.org/2000/svg" width="240" height="240" viewBox="0 0 108 108">', '').replace('</svg>', '')
    sheet += f'<g transform="translate({60 + i*260} 50) scale({240/108})"><svg viewBox="0 0 108 108" width="108" height="108">{inner}</svg></g>'
    sheet += f'<text x="{180 + i*260}" y="330" font-family="sans-serif" font-size="20" fill="#1D1A24" text-anchor="middle">{label}</text>'
# bản themed (đơn sắc) mô phỏng
mono_svg = f'<g transform="translate(840 50) scale({240/108})"><rect width="108" height="108" rx="54" fill="#3B2A6B"/><g transform="translate({OFF} {OFF}) scale({S})"><path d="{COOKIE}" fill="#E6D9FF"/><g transform="translate(88 86) scale(14)"><path d="{FLAME}" fill="#3B2A6B" stroke="#3B2A6B" stroke-width="1.1" stroke-linejoin="round"/><path d="{FLAME_CORE}" fill="#E6D9FF"/></g></g></g>'
sheet += mono_svg + '<text x="960" y="330" font-family="sans-serif" font-size="20" fill="#1D1A24" text-anchor="middle">Themed (Android 13+)</text></svg>'
cairosvg.svg2png(bytestring=sheet.encode(), write_to=OUT + '/preview.png')
print('ok')
