from io import BytesIO
from pathlib import Path
from pypdf import PdfReader, PdfWriter
from reportlab.pdfgen import canvas
from reportlab.lib.pagesizes import A4
path=Path('output/pdf/Student_Management_System_Project_Report.pdf')
reader=PdfReader(str(path))
page=reader.pages[0]
w,h=A4
buf=BytesIO(); c=canvas.Canvas(buf,pagesize=A4)
c.setFillColorRGB(1,1,1)
c.rect(54,h-64,w-108,8,fill=1,stroke=0)
c.save(); buf.seek(0)
page.merge_page(PdfReader(buf).pages[0])
writer=PdfWriter()
for p in reader.pages: writer.add_page(p)
tmp=path.with_suffix('.fixed.pdf')
with tmp.open('wb') as f: writer.write(f)
tmp.replace(path)
print('Removed cover rule; pages:',len(writer.pages))
