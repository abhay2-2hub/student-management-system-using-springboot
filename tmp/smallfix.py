from pathlib import Path
p=Path('tmp/build_sop_report.py'); s=p.read_text(encoding='utf-8-sig').replace("Registrar's Office.","Registrar&#39;s Office.")
p.write_text(s,encoding='utf-8')
