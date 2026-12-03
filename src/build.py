"""Merakit index.html dari file sumber di folder ini.

Tidak ada tambalan: skrip ini hanya menggabungkan file apa adanya.
Ubah fitur langsung di file sumbernya (engine.js, views.js, *.css).

    python3 src/build.py
"""
import datetime, hashlib, os, re

SRC = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(os.path.dirname(SRC), 'index.html')
CSS = ['tokens.css', 'style.css', 'legacy-map.css', 'ui3.css']
JS = ['icons.js', 'appicon.js', 'engine.js', 'views.js']


def read(name):
    with open(os.path.join(SRC, name), encoding='utf-8') as f:
        return f.read().rstrip('\n')


shell = read('shell.html') + '\n'
for marker in ('/*CSS*/', '/*QR*/', '/*JS*/'):
    assert shell.count(marker) == 1, marker

css = '\n'.join(read(f) for f in CSS)
js = "const BUILD='__BUILD__',BUILDT='__BUILDT__';\n" + '\n'.join(read(f) for f in JS)
out = shell.replace('/*CSS*/', css).replace('/*QR*/', read('qrcode.js')).replace('/*JS*/', js)

# Nomor versi: sidik isi. Waktu build hanya berubah bila isinya berubah.
h = hashlib.sha1(out.encode('utf-8')).hexdigest()[:10]
prev = open(OUT, encoding='utf-8').read() if os.path.exists(OUT) else ''
m = re.search(r"const BUILD='(\w+)',BUILDT='([^']*)'", prev)
t = m.group(2) if m and m.group(1) == h else datetime.datetime.now(datetime.timezone.utc).strftime('%Y-%m-%dT%H:%MZ')
out = out.replace("const BUILD='__BUILD__',BUILDT='__BUILDT__';", "const BUILD='%s',BUILDT='%s';" % (h, t), 1)
out = out.replace('<head>', '<head>\n<meta name="build" content="%s">' % h, 1)

with open(OUT, 'w', encoding='utf-8') as f:
    f.write(out)
print('ok', len(out))
