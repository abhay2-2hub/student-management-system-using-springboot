import sys
sys.path.insert(0,r'C:\Program Files\WindowsApps\OpenAI.CodexPrimaryRuntime.v26-1123-915-0_26.1123.915.0_x64__3k8sg7r9htsxt\dependencies\python')
from pypdf import PdfReader
r=PdfReader('output/pdf/Student_Management_System_Project_Report.pdf')
for i,p in enumerate(r.pages):
 t=p.extract_text() or ''; print(i+1, ' | '.join(t.splitlines()[3:7])[:140])
