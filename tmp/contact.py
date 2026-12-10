from pathlib import Path
from PIL import Image,ImageOps,ImageDraw
files=sorted(Path('tmp').glob('finalqa-*.jpg'))
thumbs=[]
for f in files:
 im=Image.open(f).convert('RGB'); im.thumbnail((170,240)); canvas=Image.new('RGB',(180,265),'white'); canvas.paste(im,((180-im.width)//2,5)); ImageDraw.Draw(canvas).text((8,245),f.stem,fill='black'); thumbs.append(canvas)
out=Image.new('RGB',(180*5,265*5),(215,220,228))
for i,im in enumerate(thumbs):out.paste(im,((i%5)*180,(i//5)*265))
out.save('tmp/finalqa-contact.jpg',quality=90)
