from pathlib import Path
p=Path('tmp/build_sop_report.py'); lines=p.read_text(encoding='utf-8-sig').splitlines()
for i,line in enumerate(lines):
 if line.startswith('a += [tab(') and line.endswith('))'):
  lines[i]=line[:-1]+']'
# remove self-patching block at the end
for i,line in enumerate(lines):
 if line.startswith('# Correct table-of-contents locations'):
  lines=lines[:i]; break
s='\n'.join(lines)+'\n'
for a,b in [("['CHAPTER 4 - RESULTS AND DISCUSSION','7']","['CHAPTER 4 - RESULTS AND DISCUSSION','5']"),("['4.8 Important limitations','9']","['4.8 Important limitations','7']"),("['CHAPTER 5 - CONCLUSION AND RECOMMENDATIONS','9']","['CHAPTER 5 - CONCLUSION AND RECOMMENDATIONS','8']"),("['Appendices A-C - Roles, routes and test limits','10']","['Appendices A-C - Roles, routes and test limits','9']"),("['Appendix D - Requirements and workflow traceability','11']","['Appendix D - Requirements and workflow traceability','10']"),("['Appendix E - Domain model and data dictionary','12']","['Appendix E - Domain model and data dictionary','11']"),("['Appendix F - Authorization test design','13']","['Appendix F - Authorization test design','12']"),("['Appendix G - Deployment readiness','14']","['Appendix G - Deployment readiness','13']"),("['Appendix H - Operational and evaluation plan','15']","['Appendix H - Operational and evaluation plan','14']"),("['Glossary','16']","['Glossary','15']")]:s=s.replace(a,b)
p.write_text(s,encoding='utf-8')
