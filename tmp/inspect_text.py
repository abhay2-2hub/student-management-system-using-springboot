from pypdf import PdfReader
r=PdfReader('output/pdf/TMU_SOP_Compliant_Student_Management_System_Report.pdf')
for i in [0,1,2,3,5,6,8,9,10,14,18,19,24]:
 print('\n---',i+1,'---\n',(r.pages[i].extract_text() or '')[:2500])
