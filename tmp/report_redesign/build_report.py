from reportlab.pdfgen import canvas
from reportlab.lib.pagesizes import A4
from reportlab.lib import colors
from reportlab.lib.utils import ImageReader
from reportlab.pdfbase.pdfmetrics import stringWidth
from pypdf import PdfReader, PdfWriter
from io import BytesIO
from pathlib import Path

root=Path('.')
pdf_path=root/'output/pdf/Student_Management_System_Project_Report.pdf'
logo=root/'tmp/report_redesign/tmu-emblem-crop.png'
W,H=A4
ink=colors.HexColor('#17233A'); blue=colors.HexColor('#1D4168'); gold=colors.HexColor('#C78C2E'); pale=colors.HexColor('#F3F6FA'); gray=colors.HexColor('#667085')

def make_page(kind):
    b=BytesIO(); c=canvas.Canvas(b,pagesize=A4)
    if kind=='cover':
        c.setStrokeColor(blue); c.setLineWidth(1.2); c.rect(38,38,W-76,H-76,stroke=1,fill=0)
        c.setStrokeColor(gold); c.setLineWidth(2.5); c.line(58,H-60,W-58,H-60)
        c.setFillColor(blue); c.setFont('Times-Bold',10); c.drawCentredString(W/2,H-88,'TEERTHANKER MAHAVEER UNIVERSITY')
        c.setFillColor(ink); c.setFont('Times-Bold',17)
        for i,s in enumerate(['STUDENT MANAGEMENT SYSTEM:','A FULL-STACK ROLE-BASED ACADEMIC','ADMINISTRATION AND ATTENDANCE PORTAL']): c.drawCentredString(W/2,H-145-i*24,s)
        c.setFont('Times-Roman',10.5); c.setFillColor(gray); c.drawCentredString(W/2,H-245,'PROJECT REPORT')
        c.drawCentredString(W/2,H-276,'Submitted in partial fulfilment of the requirements for the degree of')
        c.setFillColor(ink); c.setFont('Times-Bold',11); c.drawCentredString(W/2,H-296,'Bachelor of Technology (Computer Science & Engineering)')
        c.setFont('Times-Roman',10); c.drawCentredString(W/2,H-328,'Submitted by')
        c.setFont('Times-Bold',12); c.drawCentredString(W/2,H-349,'ABHAY CHOUDHARY')
        c.setFont('Times-Roman',10); c.drawCentredString(W/2,H-367,'Enrollment No. TCA2409003')
        c.setFont('Times-Italic',10); c.drawCentredString(W/2,H-394,'Under the guidance of Mr. Vikas Kumar')
        c.drawImage(str(logo),W/2-57,H-535,width=114,height=114,preserveAspectRatio=True,mask='auto')
        c.setFillColor(ink); c.setFont('Times-Bold',9.5); c.drawCentredString(W/2,H-572,'COLLEGE OF COMPUTING SCIENCES & INFORMATION TECHNOLOGY')
        c.drawCentredString(W/2,H-587,'TEERTHANKER MAHAVEER UNIVERSITY')
        c.setFont('Times-Roman',9.5); c.drawCentredString(W/2,H-606,'MORADABAD - 244001')
        c.drawCentredString(W/2,H-626,'ACADEMIC SESSION 2026-27')
    c.save(); b.seek(0); return PdfReader(b).pages[0]

def draw_boxed(title, rows, page_num, c, subtitle=None):
    c.setFillColor(blue); c.setFont('Times-Bold',16); c.drawString(54,H-57,title)
    if subtitle:
        c.setFillColor(gray); c.setFont('Times-Roman',9); c.drawString(54,H-75,subtitle)
    top=H-94 if subtitle else H-82
    x=52; width=W-104; left=70; right=W-68
    c.setFillColor(pale); c.rect(x,top-25,width,25,fill=1,stroke=0)
    c.setStrokeColor(blue); c.setLineWidth(.8); c.rect(x,top-25,width,25,fill=0,stroke=1)
    c.setFillColor(ink); c.setFont('Times-Bold',9.5); c.drawString(left,top-16,'SECTION')
    c.drawRightString(right,top-16,'PAGE')
    y=top-25
    for label,num,level in rows:
        c.setFont('Times-Bold' if level==0 else 'Times-Roman',9.1 if level==0 else 8.8)
        words=label.split(); maxw=right-left-40-(16 if level else 0); lines=[]; line=''
        for word in words:
            cand=(line+' '+word).strip()
            if stringWidth(cand,'Times-Roman',8.8)>maxw and line: lines.append(line); line=word
            else: line=cand
        if line: lines.append(line)
        rh=max(21, len(lines)*11+8)
        c.setStrokeColor(colors.HexColor('#B9C4D2')); c.setLineWidth(.45); c.rect(x,y-rh,width,rh,fill=0,stroke=1)
        c.setFillColor(ink)
        for j,ln in enumerate(lines): c.drawString(left+(16 if level else 0),y-14-j*11,ln)
        c.drawRightString(right,y-14,str(num))
        y-=rh
    c.setFillColor(gray); c.setFont('Times-Roman',8); c.drawRightString(W-54,28,str(page_num))
    c.showPage()

b=BytesIO(); c=canvas.Canvas(b,pagesize=A4)
# contents two boxed pages
rows=[
('Declaration',1,0),('Certificate',2,0),('Acknowledgement',3,0),('Abstract',4,0),('Table of Contents',5,0),('List of Figures and Tables',7,0),
('Chapter 1 - Introduction',8,0),('1.1 Background',8,1),('1.2 Problem Statement',8,1),('1.3 Aim and Objectives',8,1),('1.4 Scope and Assumptions',9,1),
('Chapter 2 - Literature Review and Technical Context',9,0),('2.1 Academic workflow systems',9,1),('2.2 Role-based access control',9,1),('2.3 Endpoint access and object-level checks',9,1),('2.4 Spring method security and layered services',9,1),('2.5 Auditability and API error handling',9,1),('2.6 Review framework',10,1),
('Chapter 3 - Methodology and System Design',10,0),('3.1 Review and development approach',10,1),('3.2 Requirements',10,1),('3.3 Technology stack',10,1),('3.4 Architecture',11,1),('3.5 Authentication and authorization flow',11,1),('3.6 Data model',12,1),('3.7 API and data boundaries',12,1),('3.8 Deployment configuration observed',12,1),('3.9 Method limitations',13,1),
('Chapter 4 - Results and Discussion',13,0),('4.1 Functional coverage by role',13,1),('4.2 Administrative workflows',13,1),('4.3 Staff and student workflows',13,1),('4.4 Authentication and security controls',14,1),('4.5 Audit and operational visibility',14,1),('4.6 Existing integration-test evidence',14,1),('4.7 Strengths and trade-offs',14,1),('4.8 Important limitations',15,1),('4.9 Discussion',16,1),
('Chapter 5 - Conclusion and Recommendations',16,0),('5.1 Conclusion',16,1),('5.2 Recommendations',16,1),('5.3 Future work',17,1),('Appendix A - Role and Permission Model',17,0),('Appendix B - Representative API Routes',17,0),('Appendix C - Test Evidence and Review Limits',18,0),('Appendix D - Glossary',19,0),('References',19,0)]
# two pages split with balanced row counts
for page,sl in [(5,rows[:24]),(6,rows[24:])]: draw_boxed('TABLE OF CONTENTS',sl,page,c,'Section references use the report page numbers shown in the footer.')
figrows=[('Figure 1. High-level architecture of the Spring application',11,0),('Figure 2. Authentication and authorization flow',11,0),('Figure 3. Simplified entity relationship overview',12,0),('Table 1. Role-based feature coverage',13,0),('Table 2. Saved Maven Surefire suite counts',14,0),('Table 3. Implementation strengths and follow-up actions',14,0)]
draw_boxed('LIST OF FIGURES AND TABLES',figrows,7,c,'Figure and table captions are indexed with their report page numbers.')
c.save(); toc_reader=PdfReader(b)
# compose pages: new cover, original declaration/certificate/ack/abstract, new indexes, original chapters+appendices+refs
source=PdfReader(str(pdf_path)); writer=PdfWriter()
for idx in range(5): writer.add_page(source.pages[idx])
writer.add_page(toc_reader.pages[0]); writer.add_page(toc_reader.pages[1]); writer.add_page(toc_reader.pages[2])
for idx in range(9,len(source.pages)): writer.add_page(source.pages[idx])
# number correction overlay for reused pages; cover has no number
for outidx,p in enumerate(writer.pages):
    # output physical pages 2-5 are original front matter; output pages 9+ body
    if 1<=outidx<=4: newnum=outidx
    elif outidx>=8: newnum=outidx
    else: continue
    ov=BytesIO(); oc=canvas.Canvas(ov,pagesize=A4); oc.setFillColor(colors.white); oc.rect(W-84,18,36,24,fill=1,stroke=0); oc.setFillColor(gray); oc.setFont('Helvetica',8); oc.drawRightString(W-58,28,str(newnum)); oc.save(); ov.seek(0); p.merge_page(PdfReader(ov).pages[0])
# page 1 now cover; write through temp then replace
out=pdf_path.with_name('Student_Management_System_Project_Report.redesign.pdf')
with out.open('wb') as f: writer.write(f)
out.replace(pdf_path)
print('Wrote',pdf_path,'pages',len(writer.pages))




