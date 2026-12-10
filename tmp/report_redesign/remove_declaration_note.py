from io import BytesIO
from pathlib import Path
from pypdf import PdfReader, PdfWriter
from reportlab.pdfgen import canvas
from reportlab.lib.pagesizes import A4
path=Path('output/pdf/Student_Management_System_Project_Report.pdf')
r=PdfReader(str(path)); b=BytesIO(); c=canvas.Canvas(b,pagesize=A4); c.setFillColorRGB(1,1,1)
# Cover the note region: page coordinates x=54..541, top=93..163 points.
c.rect(54, A4[1]-163, A4[0]-108, 70, fill=1, stroke=0); c.save(); b.seek(0)
r.pages[1].merge_page(PdfReader(b).pages[0]); w=PdfWriter(); [w.add_page(p) for p in r.pages]
t=path.with_suffix('.fixed.pdf')
with t.open('wb') as f: w.write(f)
t.replace(path); print('Removed declaration note box')
