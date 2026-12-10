import sys
sys.path.insert(0,r'C:\Program Files\WindowsApps\OpenAI.CodexPrimaryRuntime.v26-1123-915-0_26.1123.915.0_x64__3k8sg7r9htsxt\dependencies\python')
from pypdf import PdfReader
r=PdfReader('output/pdf/Student_Management_System_Project_Report.pdf')
for i in [13,14,15]: print('\n---',i+1,'---\n',r.pages[i].extract_text())
