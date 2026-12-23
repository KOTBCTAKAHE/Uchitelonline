pip install -q pillow >/dev/null 2>&1
python3 - <<'PY'
import glob,io,base64,os
from PIL import Image
for f in sorted(glob.glob('previews/*.png')):
    b=io.BytesIO(); Image.open(f).convert('RGB').save(b,'JPEG',quality=82)
    d=base64.b64encode(b.getvalue()).decode()
    for i in range(0,len(d),3000): print('PEEK',os.path.basename(f)[:-4],i//3000,d[i:i+3000])
PY
