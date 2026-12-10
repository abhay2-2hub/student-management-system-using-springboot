from pypdf import PdfReader
r=PdfReader('output/pdf/TMU_SOP_Compliant_Student_Management_System_Report.pdf')
for i,p in enumerate(r.pages):
 t=p.extract_text() or ''
 bad={c for c in t if ord(c) in range(0x2010,0x2016)}
 if bad:print(i+1,[(repr(c),hex(ord(c))) for c in bad])
print('pages',len(r.pages))
