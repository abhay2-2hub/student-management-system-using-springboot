from pypdf import PdfReader
from pathlib import Path
r=PdfReader('output/pdf/TMU_SOP_Compliant_Student_Management_System_Report.pdf')
assert len(r.pages)==25
texts=[p.extract_text() or '' for p in r.pages]
assert 'INTRODUCTION' in texts[9] and 'REFERENCES' in texts[24]
assert all(len(t)>300 for t in texts)
print('pages:',len(r.pages),'abstract words:',len(texts[5].split()),'empty/short pages:',[i+1 for i,t in enumerate(texts) if len(t)<300])
print('roman footer:',[next((x for x in t.splitlines() if x.strip() in ['i','ii','iii','iv','v','vi','vii']),'-') for t in texts[2:9]])
print('final page excerpt:',texts[-1][-550:])
