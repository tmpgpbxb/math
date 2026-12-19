param([string]$Jobs)
Add-Type -AssemblyName System.Speech
$list = Get-Content -Raw -Encoding UTF8 $Jobs | ConvertFrom-Json
$s = New-Object System.Speech.Synthesis.SpeechSynthesizer
$s.SelectVoice('Microsoft Huihui Desktop')
$s.Rate = 3
foreach ($j in $list) {
  $s.SetOutputToWaveFile($j.out)
  $s.Speak($j.text)
  $s.SetOutputToNull()
}
$s.Dispose()
Write-Output "tts done: $($list.Count)"
