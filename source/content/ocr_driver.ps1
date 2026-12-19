$py = 'C:\Users\gj\.dsh\dsh-runtimes\dsh-primary-runtime\dependencies\python\python.exe'
foreach ($k in @('7a','7b','8a','8b','9a','9b')) {
  & $py 'C:\goupibxb\mathapp\content\render_book.py' $k
  powershell.exe -NoProfile -ExecutionPolicy Bypass -File 'C:\goupibxb\mathapp\content\winocr_book.ps1' -Key $k
}
