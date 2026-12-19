# Move the whole workspace content to E: and leave directory junctions at C:\goupibxb
$ErrorActionPreference = 'Stop'
$src = 'C:\goupibxb'
$dst = 'E:\goupibxb'

Write-Output '== stop chrome / python =='
Get-Process chrome -ErrorAction SilentlyContinue | ForEach-Object { try { $_.Kill() } catch {} }
Get-Process python -ErrorAction SilentlyContinue | ForEach-Object { try { $_.Kill() } catch {} }
Start-Sleep -Seconds 3

Write-Output '== remove chrome profiles =='
Get-ChildItem (Join-Path $src 'mathapp\content') -Directory -Filter 'chrome-prof*' -ErrorAction SilentlyContinue | ForEach-Object {
  try { Remove-Item $_.FullName -Recurse -Force } catch {}
}

if (-not (Test-Path $dst)) { New-Item -ItemType Directory -Path $dst | Out-Null }
$children = Get-ChildItem $src -Force | Where-Object { $_.Name -notin @('_migrate.lock') }
foreach ($c in $children) {
  $target = Join-Path $dst $c.Name
  if (Test-Path $target) { Write-Output ("skip existing target: " + $c.Name); continue }
  try {
    Move-Item -LiteralPath $c.FullName -Destination $target -Force
    if ($c.PSIsContainer) {
      New-Item -ItemType Junction -Path $c.FullName -Target $target | Out-Null
      Write-Output ("moved+junction: " + $c.Name)
    } else {
      Write-Output ("moved file: " + $c.Name)
    }
  } catch {
    Write-Output ("FAILED " + $c.Name + " :: " + $_.Exception.Message)
  }
}
Write-Output '== verify =='
Get-ChildItem $src -Force | Select-Object Name, LinkType, Target | Format-Table -AutoSize
Get-PSDrive C, E | Select-Object Name, @{n='FreeGB';e={[math]::Round($_.Free/1GB,1)}} | Format-Table -AutoSize
Get-ChildItem 'C:\goupibxb\mathapp\content\vision\ex\7a' -ErrorAction SilentlyContinue | Measure-Object | ForEach-Object { "junction check vision/ex/7a files: " + $_.Count }
