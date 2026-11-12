"""Build a visual PDF and a curated Compose source ZIP from real CI captures."""
import argparse, hashlib, json, subprocess, zipfile
from pathlib import Path
from PIL import Image
from reportlab.pdfgen import canvas
from reportlab.lib.pagesizes import A4
from reportlab.lib.utils import ImageReader

p=argparse.ArgumentParser()
p.add_argument('--images',type=Path,required=True)
p.add_argument('--output',type=Path,default=Path('output/pdf'))
p.add_argument('--run-url',required=True)
a=p.parse_args(); a.output.mkdir(parents=True,exist_ok=True)
commit=subprocess.check_output(['git','rev-parse','HEAD'],text=True).strip()
images=[]; hashes=set()
for path in sorted(a.images.rglob('*.png')):
    if path.name.startswith('failure-') or path.name=='android-emulator-screen.png':continue
    digest=hashlib.sha256(path.read_bytes()).hexdigest()
    if digest in hashes:continue
    hashes.add(digest); images.append(path)
if not images:raise SystemExit('No real screenshots found; no PDF produced')
pdf=a.output/'Fixi-Android-UI.pdf'; c=canvas.Canvas(str(pdf),pagesize=A4)
w,h=A4
c.setTitle('Fixi Android - UI visual inventory')
c.setFont('Helvetica-Bold',22); c.drawString(36,h-60,'Fixi Android - UI inventory')
c.setFont('Helvetica',10)
lines=[f'Commit: {commit}',f'Real screenshots: {len(images)}','Android 15 emulator / ephemeral RepairShop API',
       'Captured screens and states from automated integration scenarios.',
       'This packet is not an exhaustive inventory of every possible UI state.',
       'Some forms are taller than the viewport; each image shows the visible region.',
       'Light/dark examples are included when produced by the appearance scenario.',
       'Backend fixtures are test records, not commercial workshop data.',
       'CI evidence:']
for i,line in enumerate(lines):c.drawString(36,h-100-i*19,line)
c.setFont('Helvetica',8); c.drawString(36,h-285,a.run_url)
c.showPage()
manifest=[]
for i,path in enumerate(images,1):
    title=path.stem
    c.setFont('Helvetica-Bold',11); c.drawString(24,h-28,f'{i:03d} / {len(images):03d}')
    c.setFont('Helvetica',7)
    for j in range(0,len(title),105):c.drawString(24,h-42-(j//105)*10,title[j:j+105])
    with Image.open(path) as im:
        iw,ih=im.size; scale=min((w-48)/iw,(h-110)/ih)
        dw,dh=iw*scale,ih*scale
        c.drawImage(ImageReader(im),(w-dw)/2,30,dw,dh)
    c.setFont('Helvetica',7); c.drawString(24,14,f'Fixi Android | {commit[:7]} | page {i+1}')
    c.showPage(); manifest.append({'page':i+1,'file':path.name,'label':title})
c.save()
(a.output/'screens-manifest.json').write_text(json.dumps({'commit':commit,'run':a.run_url,'screens':manifest},indent=2),encoding='utf-8')
root=Path.cwd(); sources=[]
for name in ['Fixi4VApp.kt','WorkshopExperience.kt','WorkshopState.kt','ParityHub.kt','EvidencePreview.kt']:
    sources.append(root/'app/src/main/java/com/techfix/app/fixi'/name)
sources.extend((root/'app/src/main/java/com/techfix/app/core/designsystem').rglob('*.kt'))
with zipfile.ZipFile(a.output/'Fixi-Android-Compose-UI.zip','w',zipfile.ZIP_DEFLATED) as z:
    for source in sources:z.write(source,source.relative_to(root))
    z.writestr('README.txt',f'Fixi Android Compose UI source. Commit {commit}.\nUse together with the PDF to redesign presentation while preserving API behavior.\nImages cover the attached manifest, not every possible application state.\n')
print(pdf); print(f'{len(images)} screenshots; {len(sources)} UI source files')
