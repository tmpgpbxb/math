param([string]$Key)
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Runtime.WindowsRuntime
$null = [Windows.Storage.StorageFile, Windows.Storage, ContentType=WindowsRuntime]
$null = [Windows.Media.Ocr.OcrEngine, Windows.Foundation, ContentType=WindowsRuntime]
$null = [Windows.Graphics.Imaging.BitmapDecoder, Windows.Graphics.Imaging, ContentType=WindowsRuntime]
$exts = [System.WindowsRuntimeSystemExtensions].GetMethods()
$asTaskGeneric = ($exts | Where-Object { $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]
function Await($t, $type) {
  $m = $asTaskGeneric.MakeGenericMethod($type)
  $nt = $m.Invoke($null, @($t))
  $nt.Wait(-1) | Out-Null
  $nt.Result
}
$engine = [Windows.Media.Ocr.OcrEngine]::TryCreateFromUserProfileLanguages()
$dir = 'C:\goupibxb\mathapp\content\tbooks\' + $Key
$files = Get-ChildItem $dir -Filter *.jpg | Sort-Object Name
$pages = New-Object System.Collections.ArrayList
$sw = [System.Diagnostics.Stopwatch]::StartNew()
foreach ($f in $files) {
  try {
    $file = Await ([Windows.Storage.StorageFile]::GetFileFromPathAsync($f.FullName)) ([Windows.Storage.StorageFile])
    $stream = Await ($file.OpenAsync([Windows.Storage.FileAccessMode]::Read)) ([Windows.Storage.Streams.IRandomAccessStream])
    $decoder = Await ([Windows.Graphics.Imaging.BitmapDecoder]::CreateAsync($stream)) ([Windows.Graphics.Imaging.BitmapDecoder])
    $bitmap = Await ($decoder.GetSoftwareBitmapAsync()) ([Windows.Graphics.Imaging.SoftwareBitmap])
    $res = Await ($engine.RecognizeAsync($bitmap)) ([Windows.Media.Ocr.OcrResult])
    $txt = $res.Text
    if ($null -eq $txt) { $txt = '' }
    $txt = [regex]::Replace($txt, '(?<=[\u4e00-\u9fff])\s+(?=[\u4e00-\u9fff])', '')
    [void]$pages.Add($txt)
    $stream.Dispose()
  } catch {
    [void]$pages.Add('')
  }
}
$sw.Stop()
$json = ConvertTo-Json @{ key = $Key; pages = @($pages) } -Depth 4
$out = 'C:\goupibxb\mathapp\content\tocr\book_' + $Key + '.json'
[IO.File]::WriteAllText($out, $json, (New-Object System.Text.UTF8Encoding($false)))
Write-Output ("tocr " + $Key + " pages=" + $pages.Count + " ms=" + $sw.ElapsedMilliseconds)
