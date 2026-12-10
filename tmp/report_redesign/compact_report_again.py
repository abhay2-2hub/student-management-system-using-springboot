from io import BytesIO
from pathlib import Path
from pypdf import PdfReader, PdfWriter
from reportlab.lib import colors
from reportlab.lib.pagesizes import A4
from reportlab.pdfbase.pdfmetrics import stringWidth
from reportlab.pdfgen import canvas
path=Path('output/pdf/Student_Management_System_Project_Report.pdf'); source=PdfReader(str(path)); W,H=A4
blue=colors.HexColor('#1D4168'); ink=colors.HexColor('#17233A'); gray=colors.HexColor('#667085'); pale=colors.HexColor('#F3F6FA')
rows=[('Declaration and Certificate',1,0),('Acknowledgement and Abstract',2,0),('Table of Contents',3,0),('List of Figures and Tables',4,0),('Chapter 1 - Introduction',5,0),('1.1 Background',5,1),('1.2 Problem Statement',5,1),('1.3 Aim and Objectives',5,1),('1.4 Scope and Assumptions',6,1),('Chapter 2 - Literature Review and Technical Context',6,0),('2.1 Academic workflow systems',6,1),('2.2 Role-based access control',6,1),('2.3 Endpoint access and object-level checks',6,1),('2.4 Spring method security and layered services',6,1),('2.5 Auditability and API error handling',6,1),('2.6 Review framework',7,1),('Chapter 3 - Methodology and System Design',7,0),('3.1 Review and development approach',7,1),('3.2 Requirements',7,1),('3.3 Technology stack',7,1),('3.4 Architecture',8,1),('3.5 Authentication and authorization flow',8,1),('3.6 Data model',9,1),('3.7 API and data boundaries',9,1),('3.8 Deployment configuration observed',9,1),('3.9 Method limitations',10,1),('Chapter 4 - Results and Discussion',10,0),('4.1 Functional coverage by role',10,1),('4.2 Administrative workflows',10,1),('4.3 Staff and student workflows',10,1),('4.4 Authentication and security controls',11,1),('4.5 Audit and operational visibility',11,1),('4.6 Existing integration-test evidence',11,1),('4.7 Strengths and trade-offs',11,1),('4.8 Important limitations',12,1),('4.9 Discussion',13,1),('Chapter 5 - Conclusion and Recommendations',13,0),('5.1 Conclusion',13,1),('5.2 Recommendations',13,1),('5.3 Future work',13,1),('Appendix A - Role and Permission Model',14,0),('Appendix B - Representative API Routes',14,0),('Appendix C - Test Evidence and Review Limits',14,0),('Appendix D - Glossary',15,0),('References',15,0)]
figs=[('Figure 1. High-level architecture of the Spring application',8,0),('Figure 2. Authentication and authorization flow',8,0),('Figure 3. Simplified entity relationship overview',9,0),('Table 1. Role-based feature coverage',10,0),('Table 2. Saved Maven Surefire suite counts',11,0),('Table 3. Implementation strengths and follow-up actions',11,0)]
def draw_table(c,title,items,top,section=True):
    x=52; width=W-104; left=70; right=W-68
    c.setFillColor(blue); c.setFont('Times-Bold',12 if section else 16)
    c.drawString(54,top-14,title); top-=24
    c.setFillColor(pale); c.rect(x,top-22,width,22,fill=1,stroke=0); c.setStrokeColor(blue); c.setLineWidth(.8); c.rect(x,top-22,width,22,fill=0,stroke=1)
    c.setFillColor(ink); c.setFont('Times-Bold',9.2); c.drawString(left,top-15,'SECTION'); c.drawRightString(right,top-15,'PAGE'); y=top-22
    for label,num,level in items:
        font='Times-Bold' if level==0 else 'Times-Roman'; fs=9 if level==0 else 8.8; maxw=right-left-40-(14 if level else 0); lines=[]; line=''
        for word in label.split():
            cand=(line+' '+word).strip()
            if stringWidth(cand,font,fs)>maxw and line: lines.append(line); line=word
            else: line=cand
        if line: lines.append(line)
        rh=max(21,len(lines)*10.5+8); c.setStrokeColor(colors.HexColor('#B9C4D2')); c.setLineWidth(.45); c.rect(x,y-rh,width,rh,fill=0,stroke=1); c.setFillColor(ink); c.setFont(font,fs)
        for j,ln in enumerate(lines): c.drawString(left+(14 if level else 0),y-14-j*10.5,ln)
        c.drawRightString(right,y-14,str(num)); y-=rh
    return y

def toc_page(items,page,add_index=False):
    b=BytesIO(); c=canvas.Canvas(b,pagesize=A4); c.setFillColor(blue); c.setFont('Times-Bold',16); c.drawString(54,H-56,'TABLE OF CONTENTS'); c.setFillColor(gray); c.setFont('Times-Roman',9); c.drawString(54,H-74,'Page numbers match the revised footer numbering.')
    y=draw_table(c,'',items,H-81,False)
    if add_index:
        y-=15
        y=draw_table(c,'LIST OF FIGURES AND TABLES',figs,y,True)
    c.setFillColor(gray); c.setFont('Times-Roman',8); c.drawRightString(W-54,28,str(page)); c.showPage(); c.save(); b.seek(0); return PdfReader(b).pages[0]
nav=[toc_page(rows[:23],3),toc_page(rows[23:],4,True)]
writer=PdfWriter()
# Existing compact output pages: cover, two front-matter pages, then boxed contents/index, then 11 report pages.
for idx in range(3): writer.add_page(source.pages[idx])
for pg in nav: writer.add_page(pg)
for srcidx in range(6,len(source.pages)):
    p=source.pages[srcidx]
    newnum=srcidx-1
    ov=BytesIO(); oc=canvas.Canvas(ov,pagesize=A4); oc.setFillColor(colors.white); oc.rect(W-86,17,38,26,fill=1,stroke=0); oc.setFillColor(gray); oc.setFont('Helvetica',8); oc.drawRightString(W-58,27,str(newnum)); oc.save(); ov.seek(0); p.merge_page(PdfReader(ov).pages[0]); writer.add_page(p)
out=path.with_suffix('.compact2.pdf')
with out.open('wb') as f: writer.write(f)
out.replace(path)
print('Wrote pages:',len(writer.pages))
