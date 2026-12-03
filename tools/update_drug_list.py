#!/usr/bin/env python3
"""TİTCK Ruhsatlı Beşeri Tıbbi Ürünler Listesi'ni indirip data/ilac_listesi.tsv dosyasına dönüştürür.
Biçim: barkod \t ürün adı \t etkin madde \t ruhsat sahibi \t ATC kodu (uygulamanın yedek kaynağı)."""
import io, re, sys, urllib.request
import openpyxl

PAGE = "https://titck.gov.tr/dinamikmodul/85"
UA = {"User-Agent": "Mozilla/5.0 ReMeNS-updater"}

def get(url):
    return urllib.request.urlopen(urllib.request.Request(url, headers=UA), timeout=120).read()

def norm(s):
    s = str(s or "").upper()
    for a, b in zip("İŞĞÜÖÇ", "ISGUOC"): s = s.replace(a, b)
    return s.strip()

html = get(PAGE).decode("utf-8", "ignore")
m = re.search(r'href="([^"]+?/storage/[^"]+?\.xlsx)"', html, re.I)
if not m: sys.exit("liste bağlantısı bulunamadı")
url = m.group(1).replace("://www.", "://")
if not url.startswith("http"): url = "https://titck.gov.tr" + url
print("indiriliyor:", url)
wb = openpyxl.load_workbook(io.BytesIO(get(url)), read_only=True, data_only=True)
rows = wb.worksheets[0].iter_rows(values_only=True)
header = None
for r in rows:
    if any("BARKOD" in norm(c) for c in r):
        header = [norm(c) for c in r]; break
if not header: sys.exit("başlık bulunamadı")
idx = lambda f: next((i for i, h in enumerate(header) if f(h)), -1)
bc = idx(lambda h: "BARKOD" in h); nm = idx(lambda h: "ADI" in h); ing = idx(lambda h: "ETKIN" in h or "ETKEN" in h)
co = idx(lambda h: "FIRMA" in h or "RUHSAT SAHIBI" in h); atc = idx(lambda h: h.startswith("ATC KOD"))
cell = lambda r, i: "" if i < 0 or i >= len(r) or r[i] is None else str(r[i]).replace("\t", " ").replace("\n", " ").strip()
out, seen = [], set()
for r in rows:
    b = re.sub(r"\D", "", cell(r, bc).split(".")[0]).lstrip("0")
    name = cell(r, nm)
    if len(b) < 8 or not name or b in seen: continue
    seen.add(b)
    out.append("\t".join([b, name, cell(r, ing), cell(r, co), cell(r, atc)]))
if len(out) < 1000: sys.exit(f"çok az kayıt: {len(out)}")
import os; os.makedirs("data", exist_ok=True)
open("data/ilac_listesi.tsv", "w", encoding="utf-8").write("\n".join(out) + "\n")
print(len(out), "kayıt yazıldı")
