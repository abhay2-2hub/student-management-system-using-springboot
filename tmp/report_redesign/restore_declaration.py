from io import BytesIO
from pathlib import Path
from pypdf import PdfReader, PdfWriter
from reportlab.pdfgen import canvas
from reportlab.lib.pagesizes import A4
path=Path('output/pdf/Student_Management_System_Project_Report.pdf')
r=PdfReader(str(path)); b=BytesIO(); c=canvas.Canvas(b,pagesize=A4)
# Restore the declaration's two opening lines that were behind the removed note.
def line(parts, baseline):
    t=c.beginText(61.9,baseline); t.setFont('Times-Roman',10.5)
    for font,s in parts: t.setFont(font,10.5); t.textOut(s)
    c.drawText(t)
line([('Times-Roman','I, '),('Times-Bold','Abhay Choudhary'),('Times-Roman',', Enrollment No. '),('Times-Bold','TCA2409003'),('Times-Roman',', declare that this project report entitled '),('Times-Italic','Student Management')],696)
line([('Times-Italic','System: A Full-Stack Role-Based Academic Administration and Attendance Portal'),('Times-Roman',' is an accurate account of my')],682)
c.save(); b.seek(0); r.pages[1].merge_page(PdfReader(b).pages[0]); w=PdfWriter(); [w.add_page(p) for p in r.pages]
tmp=path.with_suffix('.fixed.pdf')
with tmp.open('wb') as f: w.write(f)
tmp.replace(path); print('Restored declaration text; pages:',len(w.pages))
