from pathlib import Path
import re
from pypdf import PdfReader
from docx import Document
from docx.shared import Inches, Pt, RGBColor
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.enum.table import WD_TABLE_ALIGNMENT, WD_CELL_VERTICAL_ALIGNMENT
from docx.enum.section import WD_SECTION
from docx.oxml import OxmlElement
from docx.oxml.ns import qn

src=Path('output/pdf/TMU_SOP_Compliant_Student_Management_System_Report.pdf')
out=Path('output/pdf/TMU_SOP_Compliant_Student_Management_System_Report.docx')
reader=PdfReader(str(src)); assert len(reader.pages)==25
pages=[(p.extract_text() or '') for p in reader.pages]
doc=Document(); sec=doc.sections[0]
sec.page_width=Inches(8.27);sec.page_height=Inches(11.69);sec.left_margin=Inches(.72);sec.right_margin=Inches(.72);sec.top_margin=Inches(.68);sec.bottom_margin=Inches(.65)
# Formal academic style, designed to stay close to the supplied 25-page PDF.
normal=doc.styles['Normal'];normal.font.name='Times New Roman';normal.font.size=Pt(9.2);normal.font.color.rgb=RGBColor(30,42,59)
normal.paragraph_format.space_after=Pt(4);normal.paragraph_format.line_spacing=1.0
for name,size in [('Heading 1',14),('Heading 2',11.2),('Heading 3',10)]:
 st=doc.styles[name];st.font.name='Times New Roman';st.font.size=Pt(size);st.font.bold=True;st.font.color.rgb=RGBColor(36,74,112);st.paragraph_format.space_before=Pt(7);st.paragraph_format.space_after=Pt(4);st.paragraph_format.keep_with_next=True

def set_cell_shading(cell,fill):
 tcPr=cell._tc.get_or_add_tcPr();shd=OxmlElement('w:shd');shd.set(qn('w:fill'),fill);tcPr.append(shd)
def repeat_header(row):
 trPr=row._tr.get_or_add_trPr();el=OxmlElement('w:tblHeader');el.set(qn('w:val'),'true');trPr.append(el)
def add_field(p,name):
 r=p.add_run();b=OxmlElement('w:fldChar');b.set(qn('w:fldCharType'),'begin');ins=OxmlElement('w:instrText');ins.set(qn('xml:space'),'preserve');ins.text=name;e=OxmlElement('w:fldChar');e.set(qn('w:fldCharType'),'end');r._r.append(b);r._r.append(ins);r._r.append(e)
def page_numbering(section,fmt,start):
 el=section._sectPr.find(qn('w:pgNumType'))
 if el is None: el=OxmlElement('w:pgNumType');section._sectPr.append(el)
 el.set(qn('w:fmt'),fmt);el.set(qn('w:start'),str(start))
def make_footer(section):
 p=section.footer.paragraphs[0];p.alignment=WD_ALIGN_PARAGRAPH.RIGHT
 r=p.add_run();r.font.name='Times New Roman';r.font.size=Pt(8);add_field(p,'PAGE')
def pagebreak():doc.add_page_break()
def add_title(text,style='Heading 1',center=False):
 p=doc.add_paragraph(style=style);p.alignment=WD_ALIGN_PARAGRAPH.CENTER if center else WD_ALIGN_PARAGRAPH.LEFT;p.add_run(text.strip());return p
def add_body(text,style=None):
 text=text.strip()
 if not text:return
 p=doc.add_paragraph(style=style or 'Normal');p.alignment=WD_ALIGN_PARAGRAPH.JUSTIFY;p.add_run(text);return p

def clean_page(i,text):
 lines=[x.strip() for x in text.replace('\x00','').replace('\ufffd',"'").splitlines()]
 lines=[x for x in lines if x]
 if i>=9 and len(lines)>3:
  lines=lines[3:]
  while lines and re.fullmatch(r'\d{1,3}',lines[0]):lines.pop(0)
 while lines and re.fullmatch(r'\d{1,3}',lines[-1]):lines.pop()
 if i in range(2,9) and lines and lines[0].lower() in {'i','ii','iii','iv','v','vi','vii'}:lines=lines[1:]
 return lines

def add_source_page(i):
 lines=clean_page(i,pages[i])
 # Identify standalone headings, list items and paragraph groups while keeping every extracted text line editable.
 block=[]
 def flush():
  nonlocal block
  if not block:return
  txt=' '.join(block).strip();block=[]
  if not txt:return
  if txt.startswith(('Figure ','Table ')):
   p=doc.add_paragraph();p.alignment=WD_ALIGN_PARAGRAPH.CENTER;r=p.add_run(txt);r.italic=True;r.font.size=Pt(8.5);return
  if len(txt)<100 and (txt.isupper() or re.match(r'^(?:\d+(?:\.\d+)*\s+|APPENDIX\s+[A-Z])',txt)):
   add_title(txt,'Heading 2' if re.match(r'^\d+(?:\.\d+)+',txt) else 'Heading 1');return
  if len(block)>5 and all(len(x)<52 for x in block): txt=' | '.join(block)
  add_body(txt)
 for line in lines:
  if line in {'CHAPTER 1','CHAPTER 2','CHAPTER 3','CHAPTER 4','CHAPTER 5'}:
   flush();add_title(line,'Heading 1',True);continue
  if line in {'INTRODUCTION','LITERATURE REVIEW AND TECHNICAL CONTEXT','METHODOLOGY AND SYSTEM DESIGN','RESULTS AND DISCUSSION','CONCLUSION AND RECOMMENDATIONS'}:
   flush();add_title(line,'Heading 1',True);continue
  if re.match(r'^\d+(?:\.\d+)*\s+[A-Z]',line) and len(line)<110:
   flush();add_title(line,'Heading 2');continue
  if len(line)<90 and line.isupper() and not line.startswith('/API'):
   flush();add_title(line,'Heading 2');continue
  if line.startswith(('- ','• ')) or re.match(r'^\d+\.\s',line):
   flush();p=doc.add_paragraph(style='Normal');p.paragraph_format.left_indent=Inches(.25);p.paragraph_format.first_line_indent=Inches(-.15);p.add_run(line);continue
  block.append(line)
 flush()

# Page 1 cover: editable text with the university mark.
p=doc.add_paragraph();p.alignment=WD_ALIGN_PARAGRAPH.CENTER;p.paragraph_format.space_before=Pt(6)
p.add_run('TEERTHANKER MAHAVEER UNIVERSITY').bold=True
p=doc.add_paragraph();p.alignment=WD_ALIGN_PARAGRAPH.CENTER;p.add_run('(Established under Govt. of U.P. Act No. 30, 2008)').font.size=Pt(9)
logo=Path('tmp/report_redesign/tmu-emblem-crop.png')
if logo.exists():p=doc.add_paragraph();p.alignment=WD_ALIGN_PARAGRAPH.CENTER;p.add_run().add_picture(str(logo),width=Inches(.78))
p=doc.add_paragraph(style='Title');p.alignment=WD_ALIGN_PARAGRAPH.CENTER;p.paragraph_format.space_before=Pt(15);p.paragraph_format.space_after=Pt(10);p.add_run('DESIGN AND IMPLEMENTATION OF A\nROLE-BASED STUDENT MANAGEMENT SYSTEM')
for text in ['INTERNSHIP / DISSERTATION REPORT','Submitted in partial fulfilment of the requirements for the degree of','Bachelor of Technology | Computer Science and Engineering','Submitted by','ABHAY CHOUDHARY | Enrollment No. TCA2409003','Programme: B.Tech | Stream: Computer Science & Engineering','Semester / Section: __________________','Under the guidance of Mr. Vikas Kumar','COLLEGE OF COMPUTING SCIENCES & INFORMATION TECHNOLOGY','TEERTHANKER MAHAVEER UNIVERSITY | MORADABAD - 244001','ACADEMIC SESSION 2026-27 | MONTH AND YEAR: __________________']:
 p=doc.add_paragraph();p.alignment=WD_ALIGN_PARAGRAPH.CENTER;p.paragraph_format.space_after=Pt(4);p.add_run(text)
pagebreak()
# Page 2 title page
for text in ['TITLE OF THE INTERNSHIP / DISSERTATION','DESIGN AND IMPLEMENTATION OF A ROLE-BASED STUDENT MANAGEMENT SYSTEM','Submitted in partial fulfilment of the requirement for the degree of','Bachelor of Technology | Computer Science and Engineering','by','ABHAY CHOUDHARY (Enrollment No. TCA2409003)']:
 p=doc.add_paragraph();p.alignment=WD_ALIGN_PARAGRAPH.CENTER;p.paragraph_format.space_after=Pt(13);p.add_run(text)
if logo.exists():p=doc.add_paragraph();p.alignment=WD_ALIGN_PARAGRAPH.CENTER;p.add_run().add_picture(str(logo),width=Inches(.72))
p=doc.add_paragraph();p.alignment=WD_ALIGN_PARAGRAPH.CENTER;p.add_run('COLLEGE OF COMPUTING SCIENCES & INFORMATION TECHNOLOGY\nTEERTHANKER MAHAVEER UNIVERSITY\nMORADABAD - 244001\nACADEMIC SESSION 2026-27')
# Roman-numbered preliminaries: pages 3-9.
sec2=doc.add_section(WD_SECTION.NEW_PAGE);sec2.page_width=Inches(8.27);sec2.page_height=Inches(11.69);sec2.left_margin=Inches(.72);sec2.right_margin=Inches(.72);sec2.top_margin=Inches(.68);sec2.bottom_margin=Inches(.65);sec2.footer.is_linked_to_previous=False;page_numbering(sec2,'lowerRoman',1);make_footer(sec2)
for i in range(2,9):
 add_source_page(i)
 if i<8:
  if i==8: pass
  pagebreak()
# Arabic numbering restarts at Chapter 1 (physical page 10).
sec3=doc.add_section(WD_SECTION.NEW_PAGE);sec3.page_width=Inches(8.27);sec3.page_height=Inches(11.69);sec3.left_margin=Inches(.72);sec3.right_margin=Inches(.72);sec3.top_margin=Inches(.68);sec3.bottom_margin=Inches(.65);sec3.footer.is_linked_to_previous=False;page_numbering(sec3,'decimal',1);make_footer(sec3)
for i in range(9,25):
 add_source_page(i)
 if i<24:pagebreak()
# Metadata and save.
doc.core_properties.title='Design and Implementation of a Role-Based Student Management System'
doc.core_properties.subject='TMU SOP-9-0 Internship/Dissertation Report'
doc.core_properties.author='Abhay Choudhary'
doc.save(str(out))
print(out,'source pages',len(pages),'sections',len(doc.sections))
