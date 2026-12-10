$ErrorActionPreference = 'Stop'
$pdf = (Resolve-Path 'output\pdf\Student_Management_System_Project_Report.pdf').Path
$docx = Join-Path (Resolve-Path 'output\pdf').Path 'Student_Management_System_Project_Report.docx'
$word = New-Object -ComObject Word.Application
$word.Visible = $false
$word.DisplayAlerts = 0
try {
  $doc = $word.Documents.Open($pdf, $false, $true)
  $doc.SaveAs2($docx, 16)
  $doc.Close(0)
  Write-Output $docx
} finally {
  $word.Quit()
}
