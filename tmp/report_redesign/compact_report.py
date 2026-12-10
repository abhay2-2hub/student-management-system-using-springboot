from io import BytesIO
from pathlib import Path
from pypdf import PdfReader, PdfWriter
from reportlab.lib import colors
from reportlab.lib.pagesizes import A4
from reportlab.lib.styles import getSampleStyleSheet, ParagraphStyle
from reportlab.lib.enums import TA_JUSTIFY, TA_CENTER
from reportlab.pdfbase.pdfmetrics import stringWidth
from reportlab.pdfgen import canvas
from reportlab.platypus import BaseDocTemplate, Frame, PageTemplate, Paragraph, Spacer, PageBreak, Table, TableStyle, KeepTogether

path=Path('output/pdf/Student_Management_System_Project_Report.pdf')
source=PdfReader(str(path)); W,H=A4
blue=colors.HexColor('#1D4168'); ink=colors.HexColor('#17233A'); gray=colors.HexColor('#667085'); pale=colors.HexColor('#F3F6FA')
# Compact, SOP-aligned front matter: declaration+certificate on p1; acknowledgement+abstract on p2.
frontbuf=BytesIO()
styles=getSampleStyleSheet()
head=ParagraphStyle('FrontHeading',parent=styles['Heading1'],fontName='Times-Bold',fontSize=15,leading=19,textColor=blue,spaceBefore=2,spaceAfter=7,keepWithNext=True)
sub=ParagraphStyle('FrontSub',parent=styles['Heading2'],fontName='Times-Bold',fontSize=12,leading=15,textColor=blue,spaceBefore=5,spaceAfter=5,keepWithNext=True)
body=ParagraphStyle('FrontBody',parent=styles['BodyText'],fontName='Times-Roman',fontSize=9.5,leading=12.4,textColor=ink,alignment=TA_JUSTIFY,spaceAfter=6)
small=ParagraphStyle('FrontSmall',parent=body,fontSize=8.7,leading=11,alignment=0,spaceAfter=2)
kw=ParagraphStyle('Keywords',parent=body,fontSize=9,leading=12,spaceBefore=4)
def chrome(c,doc):
    c.saveState(); c.setFillColor(gray); c.setFont('Times-Roman',7.5)
    c.drawString(54,H-28,'STUDENT MANAGEMENT SYSTEM'); c.drawRightString(W-54,H-28,'PROJECT REPORT  |  2026-27')
    c.setStrokeColor(colors.HexColor('#C8D2DE')); c.setLineWidth(.5); c.line(54,H-34,W-54,H-34); c.line(54,43,W-54,43)
    c.setFont('Times-Roman',7.5); c.drawString(54,30,'ABHAY CHOUDHARY  |  TCA2409003'); c.drawRightString(W-54,30,str(doc.page)); c.restoreState()
doc=BaseDocTemplate(frontbuf,pagesize=A4,leftMargin=54,rightMargin=54,topMargin=49,bottomMargin=53)
doc.addPageTemplates(PageTemplate(id='front',frames=[Frame(54,53,W-108,H-103,leftPadding=0,rightPadding=0,topPadding=0,bottomPadding=0)],onPage=chrome))
story=[]
story += [Paragraph('DECLARATION',head),Paragraph('I, <b>Abhay Choudhary</b>, Enrollment No. <b>TCA2409003</b>, declare that this project report entitled <i>Student Management System: A Full-Stack Role-Based Academic Administration and Attendance Portal</i> is an accurate account of my project work for the Bachelor of Technology programme in Computer Science and Engineering at Teerthanker Mahaveer University. I have reviewed and corrected the report, and all external sources and assistance have been acknowledged in accordance with university requirements.',body),Paragraph('The technical analysis in this report is based on the Java Spring Boot backend in the project repository. The saved test reports cited here were not rerun for report preparation. This report has not been submitted, in whole or in part, for another degree or award.',body)]
sig=Table([[Paragraph('<b>Place:</b> Moradabad<br/><b>Date:</b> ____________________<br/><br/><b>Signature of Student:</b> __________________________<br/><b>Name:</b> Abhay Choudhary<br/><b>Enrollment No.:</b> TCA2409003',small)]],colWidths=[W-108])
sig.setStyle(TableStyle([('BOX',(0,0),(-1,-1),.55,colors.HexColor('#B9C4D2')),('BACKGROUND',(0,0),(-1,-1),pale),('LEFTPADDING',(0,0),(-1,-1),8),('RIGHTPADDING',(0,0),(-1,-1),8),('TOPPADDING',(0,0),(-1,-1),6),('BOTTOMPADDING',(0,0),(-1,-1),6)]))
story += [sig,Spacer(1,8),Paragraph('CERTIFICATE',sub),Paragraph('This is to certify that the project report entitled <i>Student Management System: A Full-Stack Role-Based Academic Administration and Attendance Portal</i>, submitted by Abhay Choudhary (Enrollment No. TCA2409003) in partial fulfilment of the requirements for the Bachelor of Technology degree in Computer Science and Engineering at Teerthanker Mahaveer University, is a record of project work completed under the guidance of the undersigned. The report is submitted for academic evaluation. The statements above require review and signature by the authorised guide and department before formal submission.',body)]
cert=Table([[Paragraph('<b>Project Guide</b><br/><br/>Signature: ____________________<br/>Name: Mr. Vikas Kumar<br/>Date: ____________________',small),Paragraph('<b>Head of Department</b><br/><br/>Signature: ____________________<br/>Name: ______________________<br/>Date: ____________________',small)],[Paragraph('College of Computing Sciences & Information Technology',small),Paragraph('Teerthanker Mahaveer University, Moradabad',small)]],colWidths=[(W-108)/2]*2)
cert.setStyle(TableStyle([('GRID',(0,0),(-1,-1),.55,colors.HexColor('#B9C4D2')),('BACKGROUND',(0,0),(-1,0),pale),('VALIGN',(0,0),(-1,-1),'TOP'),('LEFTPADDING',(0,0),(-1,-1),8),('RIGHTPADDING',(0,0),(-1,-1),8),('TOPPADDING',(0,0),(-1,-1),6),('BOTTOMPADDING',(0,0),(-1,-1),6)]))
story += [cert,PageBreak(),Paragraph('ACKNOWLEDGEMENT',head),Paragraph('I express my gratitude to my project guide, Mr. Vikas Kumar, whose guidance is identified on the supplied project cover, and to the faculty of the College of Computing Sciences & Information Technology, Teerthanker Mahaveer University, for the academic setting in which this work was undertaken.',body),Paragraph('I acknowledge the open-source projects and documentation represented in the backend dependency set, including Spring Boot, Spring Security, Spring Data JPA, H2 and JJWT. This report was prepared with AI-assisted source review and drafting. I will verify its technical claims, revise it to reflect my own work and disclose assistance as required by university policy.',body),Paragraph('<b>Abhay Choudhary</b><br/>Enrollment No. TCA2409003',small),Spacer(1,4),Paragraph('ABSTRACT',head)]
abstract=('This project develops a role-based academic administration and attendance portal supported by a Java Spring Boot REST backend. It addresses the fragmentation of routine academic work across separate records and communication channels by bringing user, course, subject, attendance, result, leave and feedback workflows behind a common API. The repository also contains a browser client and an earlier Django application; the technical analysis in this report is centred on the Spring backend. The backend uses Java 21 and Spring Boot 3.4.3, Spring MVC, Spring Data JPA, Spring Security, Bean Validation, JSON Web Tokens (JWT), AspectJ, and an H2 file database. Its layered design separates HTTP controllers, application services, repositories, domain entities, request/response DTOs and security components. The system maps three principal roles, Head of Department (HOD), staff and student, to permissions checked at endpoint and service boundaries. HOD functions cover user and academic-structure administration, dashboard summaries, attendance review, leave decisions, feedback replies and audit queries. Staff functions cover their assigned student and subject context, attendance, results, leave and feedback. Students can inspect their own academic records and submit leave and feedback. The report describes requirements, architecture, data relationships, request flows and representative API capabilities, then evaluates implementation evidence and deployment constraints. Five existing integration-test report files record 55 tests with no failures, errors or skips across authentication, HOD operations, staff/student workflows, access-control matrices, and audit/logging. These saved results were not rerun for this report. The review also identifies production-readiness actions: replace the configured fallback JWT secret, restrict wildcard CORS and public media exposure, select a managed production database and migration process, and strengthen deployment and object-level authorization checks. The result is a source-grounded project report and a practical roadmap for hardening and extending the system.')
story += [Paragraph(abstract,body),Paragraph('<b>Keywords:</b> Student management system; role-based access control; Spring Boot; REST API; attendance management.',kw)]
doc.build(story)
front=PdfReader(frontbuf)
print('Frontmatter pages:',len(front.pages))
# Boxed, repaginated contents.
def boxed_page(title,rows,pagenum,subtitle=None):
    b=BytesIO(); c=canvas.Canvas(b,pagesize=A4); c.setFillColor(blue); c.setFont('Times-Bold',16); c.drawString(54,H-56,title)
    if subtitle: c.setFillColor(gray); c.setFont('Times-Roman',9); c.drawString(54,H-74,subtitle)
    top=H-91 if subtitle else H-78; x=52; width=W-104; left=70; right=W-68
    c.setFillColor(pale); c.rect(x,top-24,width,24,fill=1,stroke=0); c.setStrokeColor(blue); c.setLineWidth(.8); c.rect(x,top-24,width,24,fill=0,stroke=1)
    c.setFillColor(ink); c.setFont('Times-Bold',9.5); c.drawString(left,top-16,'SECTION'); c.drawRightString(right,top-16,'PAGE')
    y=top-24
    for label,num,level in rows:
        font='Times-Bold' if level==0 else 'Times-Roman'; fs=8.7 if level==0 else 8.5; words=label.split(); maxw=right-left-40-(14 if level else 0); lines=[]; line=''
        for word in words:
            cand=(line+' '+word).strip()
            if stringWidth(cand,font,fs)>maxw and line: lines.append(line); line=word
            else: line=cand
        if line: lines.append(line)
        rh=max(19,len(lines)*10.2+7); c.setStrokeColor(colors.HexColor('#B9C4D2')); c.setLineWidth(.45); c.rect(x,y-rh,width,rh,fill=0,stroke=1); c.setFillColor(ink); c.setFont(font,fs)
        for j,ln in enumerate(lines): c.drawString(left+(14 if level else 0),y-13-j*10.2,ln)
        c.drawRightString(right,y-13,str(num)); y-=rh
    c.setFillColor(gray); c.setFont('Times-Roman',8); c.drawRightString(W-54,28,str(pagenum)); c.showPage(); c.save(); b.seek(0); return PdfReader(b).pages[0]
rows=[
('Declaration and Certificate',1,0),('Acknowledgement and Abstract',2,0),('Table of Contents',3,0),('List of Figures and Tables',5,0),
('Chapter 1 - Introduction',6,0),('1.1 Background',6,1),('1.2 Problem Statement',6,1),('1.3 Aim and Objectives',6,1),('1.4 Scope and Assumptions',7,1),
('Chapter 2 - Literature Review and Technical Context',7,0),('2.1 Academic workflow systems',7,1),('2.2 Role-based access control',7,1),('2.3 Endpoint access and object-level checks',7,1),('2.4 Spring method security and layered services',7,1),('2.5 Auditability and API error handling',7,1),('2.6 Review framework',8,1),
('Chapter 3 - Methodology and System Design',8,0),('3.1 Review and development approach',8,1),('3.2 Requirements',8,1),('3.3 Technology stack',8,1),('3.4 Architecture',9,1),('3.5 Authentication and authorization flow',9,1),('3.6 Data model',10,1),('3.7 API and data boundaries',10,1),('3.8 Deployment configuration observed',10,1),('3.9 Method limitations',11,1),
('Chapter 4 - Results and Discussion',11,0),('4.1 Functional coverage by role',11,1),('4.2 Administrative workflows',11,1),('4.3 Staff and student workflows',11,1),('4.4 Authentication and security controls',12,1),('4.5 Audit and operational visibility',12,1),('4.6 Existing integration-test evidence',12,1),('4.7 Strengths and trade-offs',12,1),('4.8 Important limitations',13,1),('4.9 Discussion',14,1),
('Chapter 5 - Conclusion and Recommendations',14,0),('5.1 Conclusion',14,1),('5.2 Recommendations',14,1),('5.3 Future work',14,1),('Appendix A - Role and Permission Model',15,0),('Appendix B - Representative API Routes',15,0),('Appendix C - Test Evidence and Review Limits',15,0),('Appendix D - Glossary',16,0),('References',16,0)]
tocpages=[boxed_page('TABLE OF CONTENTS',part,pn,'Page numbers match the revised footer numbering.') for pn,part in [(3,rows[:24]),(4,rows[24:])]]
figrows=[('Figure 1. High-level architecture of the Spring application',9,0),('Figure 2. Authentication and authorization flow',9,0),('Figure 3. Simplified entity relationship overview',10,0),('Table 1. Role-based feature coverage',11,0),('Table 2. Saved Maven Surefire suite counts',12,0),('Table 3. Implementation strengths and follow-up actions',12,0)]
tocpages.append(boxed_page('LIST OF FIGURES AND TABLES',figrows,5,'Figure and table captions with revised page references.'))
# Append the references to the otherwise sparse glossary page, allowing the separate references page to be removed.
refbuf=BytesIO(); c=canvas.Canvas(refbuf,pagesize=A4); c.setFillColor(blue); c.setFont('Times-Bold',13); c.drawString(62,H-382,'REFERENCES')
refstyle=ParagraphStyle('Ref',fontName='Times-Roman',fontSize=8.9,leading=11.3,textColor=ink,leftIndent=16,firstLineIndent=-16,spaceAfter=3)
refs=[
'Choudhary, A. (2026). <i>Student Management System: A Full-Stack Role-Based Academic Administration and Attendance Portal</i> [Unpublished source code]. Project repository, Teerthanker Mahaveer University. Java backend source, configuration, frontend client and saved Maven Surefire reports.',
'OWASP Foundation. (2023). <i>OWASP API Security Top 10 - 2023: API1: Broken object level authorization.</i> https://owasp.org/API-Security/editions/2023/en/0xa1-broken-object-level-authorization/',
'Sandhu, R., Ferraiolo, D., &amp; Kuhn, R. (2000). The NIST model for role-based access control: Towards a unified standard. In <i>Proceedings of the Fifth ACM Workshop on Role-Based Access Control</i> (pp. 47-63). Association for Computing Machinery. https://doi.org/10.1145/344287.344301',
'Spring. (n.d.). <i>Method security.</i> Spring Security Reference. Retrieved December 10, 2026, from https://docs.spring.io/spring-security/reference/servlet/authorization/method-security.html',
'Teerthanker Mahaveer University. (2024). <i>Standard Operating Procedure 9.0: Internship/Dissertation Reports</i> (TMU/R.O./2024-25/Adm/09; issued July 12, 2024). Registrar\'s Office.'
]
y=H-397
for txt in refs:
    p=Paragraph(txt,refstyle); _,ph=p.wrap(W-124,H); p.drawOn(c,62,y-ph); y-=ph+3
c.save(); refbuf.seek(0)
# Compose: cover, compact 2-page frontmatter, two boxed TOC pages, boxed index, body through Appendix D+references.
writer=PdfWriter(); writer.add_page(source.pages[0])
for pg in front.pages: writer.add_page(pg)
[writer.add_page(pg) for pg in tocpages]
for srcidx in range(8,19):
    pg=source.pages[srcidx]
    if srcidx==18: pg.merge_page(PdfReader(refbuf).pages[0])
    # old visible labels run 8..18; corrected labels after compressing two frontmatter pages are 6..16.
    newnum=srcidx-2
    ov=BytesIO(); oc=canvas.Canvas(ov,pagesize=A4); oc.setFillColor(colors.white); oc.rect(W-86,17,38,26,fill=1,stroke=0); oc.setFillColor(gray); oc.setFont('Helvetica',8); oc.drawRightString(W-58,27,str(newnum)); oc.save(); ov.seek(0); pg.merge_page(PdfReader(ov).pages[0])
    writer.add_page(pg)
out=path.with_suffix('.compact.pdf')
with out.open('wb') as f: writer.write(f)
out.replace(path)
print('Wrote pages:',len(writer.pages),'frontmatter pages:',len(front.pages),'TOC pages:',3,'reference block bottom:',round(y,1))

