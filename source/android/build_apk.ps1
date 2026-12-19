param(
  [string]$ProjectRoot = 'C:\goupibxb\mathapp',
  [string]$SigningDir = 'C:\goupibxb\signing'
)
$ErrorActionPreference = 'Continue'
$sdk = 'D:\Android\sdk'
$bt = Join-Path $sdk 'build-tools\37.0.0'
$aapt2 = Join-Path $bt 'aapt2.exe'
$d8 = Join-Path $bt 'd8.bat'
$zipalign = Join-Path $bt 'zipalign.exe'
$apksigner = Join-Path $bt 'apksigner.bat'
$androidJar = Join-Path $sdk 'platforms\android-34\android.jar'
$jdk = 'C:\Program Files\Java\jdk-11.0.32\bin'
$keytool = Join-Path $jdk 'keytool.exe'
$jarTool = Join-Path $jdk 'jar.exe'
$javac = Join-Path $jdk 'javac.exe'
$androidDir = Join-Path $ProjectRoot 'android'
$build = Join-Path $ProjectRoot 'build'
$res = Join-Path $androidDir 'res'
$assetsDir = Join-Path $androidDir 'assets'
$manifest = Join-Path $androidDir 'AndroidManifest.xml'
$src = Join-Path $androidDir 'src'
$gen = Join-Path $build 'gen'
$classes = Join-Path $build 'classes'
$dex = Join-Path $build 'dex'
$compiled = Join-Path $build 'res.zip'
$unsigned = Join-Path $build 'app-unsigned.apk'
$aligned = Join-Path $build 'app-aligned.apk'
$final = Join-Path $build 'gpbxb-math.apk'
$ks = Join-Path $SigningDir 'gpbxb-math.keystore'

# Signing / encryption secrets are NOT part of the open-source repository.
# They are read from the local signing directory (or environment variables for CI).
$envFile = Join-Path $SigningDir 'signing.env'
if (Test-Path $envFile) {
  Get-Content $envFile -Encoding ASCII | ForEach-Object {
    if ($_ -match '^([A-Z0-9_]+)=(.*)$') { Set-Variable -Name $Matches[1] -Value $Matches[2] }
  }
}
if (-not $KS_PASS) { $KS_PASS = $env:GPBXB_KS_PASS }
if (-not $KEY_PASS) { $KEY_PASS = $env:GPBXB_KEY_PASS }
if (-not $KS_ALIAS) { $KS_ALIAS = 'gpbxb' }
$secureKeyFile = Join-Path $SigningDir 'secure.key'
$keyHex = if (Test-Path $secureKeyFile) { (Get-Content -Raw -Encoding ASCII $secureKeyFile).Trim() } else { $env:GPBXB_SECURE_KEY }

# Inject the release-only decryption key into a generated SecureKey.java (never committed).
$tmpl = Join-Path $src 'com\gpbxbxh\math\SecureKey.java.tmpl'
$genKey = Join-Path $src 'com\gpbxbxh\math\SecureKey.java'
if (Test-Path $tmpl) {
  $t = Get-Content -Raw -Encoding UTF8 $tmpl
  $val = if ($keyHex) { $keyHex } else { '__SECURE_KEY_HEX__' }
  $t = $t.Replace('__SECURE_KEY_HEX__', $val)
  [IO.File]::WriteAllText($genKey, $t, (New-Object System.Text.UTF8Encoding($false)))
  Write-Output ("== secure key injected: " + ($(if ($keyHex) { 'yes' } else { 'NO (decrypt disabled)' })))
}

foreach ($d in @($gen, $classes, $dex)) {
  if (Test-Path $d) { Remove-Item $d -Recurse -Force }
  New-Item -ItemType Directory -Force -Path $d | Out-Null
}
foreach ($f in @($unsigned, $aligned, $final, $compiled)) {
  if (Test-Path $f) { Remove-Item $f -Force }
}

Write-Output '== aapt2 compile =='
& $aapt2 compile --dir $res -o $compiled
if ($LASTEXITCODE -ne 0) { throw 'aapt2 compile failed' }

Write-Output '== aapt2 link =='
& $aapt2 link -o $unsigned -I $androidJar --manifest $manifest -R $compiled --java $gen --min-sdk-version 21 --target-sdk-version 34 --auto-add-overlay
if ($LASTEXITCODE -ne 0) { throw 'aapt2 link failed' }

Write-Output '== javac =='
$files = @()
Get-ChildItem -Path $src, $gen -Recurse -Filter *.java | ForEach-Object { $files += $_.FullName }
& $javac -encoding UTF-8 -source 8 -target 8 -bootclasspath $androidJar -d $classes @files 2>&1 | Out-Null
if ($LASTEXITCODE -ne 0) { throw 'javac failed' }

Write-Output '== jar =='
$classesJar = Join-Path $build 'classes.jar'
if (Test-Path $classesJar) { Remove-Item $classesJar -Force }
& $jarTool cf $classesJar -C $classes .
if ($LASTEXITCODE -ne 0) { throw 'jar failed' }

Write-Output '== d8 =='
& $d8 --lib $androidJar --min-api 21 --release --output $dex $classesJar 2>&1 | Out-Null
if ($LASTEXITCODE -ne 0) { throw 'd8 failed' }

Write-Output '== package dex =='
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [IO.Compression.ZipFile]::Open($unsigned, 'Update')
[IO.Compression.ZipFileExtensions]::CreateEntryFromFile($zip, (Join-Path $dex 'classes.dex'), 'classes.dex', [IO.Compression.CompressionLevel]::Optimal) | Out-Null
# Add assets explicitly with forward-slash entry names (aapt2 on Windows may emit backslashes).
if (Test-Path $assetsDir) {
  Get-ChildItem $assetsDir -Recurse -File | ForEach-Object {
    $rel = $_.FullName.Substring($assetsDir.Length + 1).Replace('\', '/')
    $entry = 'assets/' + $rel
    if ($zip.GetEntry($entry)) { $zip.GetEntry($entry).Delete() }
    [IO.Compression.ZipFileExtensions]::CreateEntryFromFile($zip, $_.FullName, $entry, [IO.Compression.CompressionLevel]::Optimal) | Out-Null
  }
}
$zip.Dispose()

Write-Output '== zipalign =='
& $zipalign -f 4 $unsigned $aligned
if ($LASTEXITCODE -ne 0) { throw 'zipalign failed' }

Write-Output '== sign =='
if (-not (Test-Path $ks)) {
  if (-not $KS_PASS) { throw "keystore missing and no KS_PASS configured" }
  & $keytool -genkeypair -keystore $ks -storepass $KS_PASS -keypass $KEY_PASS -alias $KS_ALIAS -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Goupi Math, OU=Math, O=gpbxbxh, L=Beijing, ST=Beijing, C=CN" 2>&1 | Out-Null
}
& $apksigner sign --ks $ks --ks-pass "pass:$KS_PASS" --key-pass "pass:$KEY_PASS" --ks-key-alias $KS_ALIAS --out $final $aligned 2>&1 | Out-Null
if ($LASTEXITCODE -ne 0) { throw 'apksigner failed' }
& $apksigner verify $final
if ($LASTEXITCODE -ne 0) { throw 'apksigner verify failed' }

Write-Output ("APK: {0}  ({1} KB)" -f $final, [math]::Round((Get-Item $final).Length / 1KB))
