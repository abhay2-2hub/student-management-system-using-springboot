import sys
sys.path.insert(0, r'C:\Program Files\WindowsApps\OpenAI.CodexPrimaryRuntime.v26-1123-915-0_26.1123.915.0_x64__3k8sg7r9htsxt\dependencies\python')
from pypdf import PdfReader
for f in [r'D:\Download\TMU_SOP-9-0_Internship.pdf',r'D:\django-student-management-system\output\pdf\Student_Management_System_Project_Report.pdf']:
 r=PdfReader(f); print('\n###',f,'PAGES',len(r.pages))
 for i,p in enumerate(r.pages):
  if i<12 or 'SOP-9' in f: print(f'\n--- PAGE {i+1} ---\n{(p.extract_text() or "")[:3500]}')
