"""Kamera benzeri EAN-13 test kareleri üretir: build/kareler/*.y (ham luma) + .txt (beklenen).

Kare 1280x720 (sensör yatay). Telefon dik tutulduğunda barkod sensörde dikey durur;
bu yüzden karelerin çoğu 90° döndürülmüş barkod içerir.
"""
import io, random, sys
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter

L = ["0001101", "0011001", "0010011", "0111101", "0100011", "0110001", "0101111", "0111011", "0110111", "0001011"]
G = ["0100111", "0110011", "0011011", "0100001", "0011101", "0111001", "0000101", "0010001", "0001001", "0010111"]
R = ["1110010", "1100110", "1101100", "1000010", "1011100", "1001110", "1010000", "1000100", "1001000", "1110100"]
PAR = ["LLLLLL", "LLGLGG", "LLGGLG", "LLGGGL", "LGLLGG", "LGGLLG", "LGGGLL", "LGLGLG", "LGLGGL", "LGGLGL"]


def moduller(kod):
    p = PAR[int(kod[0])]
    s = "101" + "".join((L if p[i] == "L" else G)[int(kod[1 + i])] for i in range(6)) + "01010"
    s += "".join(R[int(c)] for c in kod[7:]) + "101"
    return s


def barkod(kod, modul):
    m = moduller(kod)
    u = 10  # önce modül başına 10 px çiz, sonra kesirli ölçeğe küçült
    w, h = (len(m) + 22) * u, 60 * u
    im = Image.new("L", (w, h), 235)
    d = ImageDraw.Draw(im)
    for i, b in enumerate(m):
        if b == "1":
            d.rectangle([(11 + i) * u, 0, (12 + i) * u - 1, h], fill=25)
    return im.resize((round(w * modul / u), round(h * modul / u)), Image.LANCZOS)


def kare(kod, modul, aci, bulanik, kontrast, jpeg, tohum):
    rnd = random.Random(tohum)
    zemin = Image.new("L", (1280, 720), 140)
    zd = ImageDraw.Draw(zemin)
    for _ in range(40):  # dağınık arka plan
        x, y = rnd.randrange(1280), rnd.randrange(720)
        zd.rectangle([x, y, x + rnd.randrange(20, 200), y + rnd.randrange(20, 200)], fill=rnd.randrange(60, 220))
    b = barkod(kod, modul).rotate(aci, expand=True, fillcolor=235, resample=Image.BICUBIC)
    zemin.paste(b, ((1280 - b.width) // 2 + rnd.randrange(-40, 40), (720 - b.height) // 2 + rnd.randrange(-30, 30)))
    if bulanik:
        zemin = zemin.filter(ImageFilter.GaussianBlur(bulanik))
    zemin = zemin.point(lambda v: int(128 + (v - 128) * kontrast))
    tampon = io.BytesIO()
    zemin.save(tampon, "JPEG", quality=jpeg)
    zemin = Image.open(io.BytesIO(tampon.getvalue())).convert("L")
    gur = bytes(max(0, min(255, v + rnd.randint(-8, 8))) for v in zemin.tobytes())
    return gur


def main(cikti):
    cikti = Path(cikti)
    cikti.mkdir(parents=True, exist_ok=True)
    durumlar = [
        ("9780140449136", 4.0, 90, 0, 1.0, 90),
        ("9780140449136", 3.0, 92, 1.0, 0.8, 75),
        ("9786053609896", 2.6, 87, 1.2, 0.6, 70),
        ("9789750719387", 3.5, 95, 1.5, 0.7, 65),
        ("9780307387899", 3.2, 268, 1.0, 0.8, 75),  # ters tutulmuş
        ("9780141439518", 4.5, 3, 1.0, 0.8, 75),    # yatay tutulmuş
        ("9786254087059", 2.2, 89, 0.8, 0.9, 80),   # küçük
        ("9780140449136", 3.0, 80, 1.0, 0.8, 75),   # 10° eğik
        # Zor kareler: gerçek telefonda sık görülen eğiklik, odak kaçması, loş ışık.
        ("9789750719387", 3.0, 72, 1.0, 0.8, 75),   # 18° eğik
        ("9786053609896", 3.2, 113, 1.0, 0.8, 75),  # 23° eğik
        ("9780141439518", 3.5, 90, 2.2, 0.8, 70),   # odak kaçmış
        ("9786254087059", 3.0, 91, 1.2, 0.35, 70),  # loş, düşük kontrast
        ("9780307387899", 2.0, 88, 0.9, 0.7, 70),   # uzak, küçük
        ("9789750719387", 2.6, 76, 1.6, 0.5, 60),   # eğik + bulanık + loş
    ]
    for n, (kod, modul, aci, bul, kon, jp) in enumerate(durumlar):
        (cikti / f"k{n}.y").write_bytes(kare(kod, modul, aci, bul, kon, jp, n))
        (cikti / f"k{n}.txt").write_text(kod)
    print(len(durumlar), "kare yazıldı:", cikti)


if __name__ == "__main__":
    main(sys.argv[1] if len(sys.argv) > 1 else "build/kareler")
