param(
  [string]$ProjectRoot = 'C:\goupibxb\mathapp',
  [string]$SigningDir = 'C:\goupibxb\signing'
)
$ErrorActionPreference = 'Continue'
$sdk = 'D:\Android\sdk'
$bt = Join-Path $sdk 'build-tools\37.0.0'
$aapt2 = Join-Path $bt 'aapt2.exe'
$r8jar = Join-Path $bt 'lib\d8.jar'
$zipalign = Join-Path $bt 'zipalign.exe'
$apksigner = Join-Path $bt 'apksigner.bat'
$androidJar = Join-Path $sdk 'platforms\android-34\android.jar'
$jdk = 'C:\Program Files\Java\jdk-11.0.32\bin'
$java = Join-Path $jdk 'java.exe'
$keytool = Join-Path $jdk 'keytool.exe'
$jarTool = Join-Path $jdk 'jar.exe'
$javac = Join-Path $jdk 'javac.exe'
$androidDir = Join-Path $ProjectRoot 'android'
$build = Join-Path $ProjectRoot 'build'
$res = Join-Path $androidDir 'res'
$assetsDir = Join-Path $androidDir 'assets'
$nativeDir = Join-Path $androidDir 'native'
$manifest = Join-Path $androidDir 'AndroidManifest.xml'
$src = Join-Path $androidDir 'src'
$gen = Join-Path $build 'gen'
$classes = Join-Path $build 'classes'
$dex = Join-Path $build 'dex'
$libOut = Join-Path $build 'lib'
$compiled = Join-Path $build 'res.zip'
$unsigned = Join-Path $build 'app-unsigned.apk'
$aligned = Join-Path $build 'app-aligned.apk'
$final = Join-Path $build 'gpbxb-math.apk'
$ks = Join-Path $SigningDir 'gpbxb-math.keystore'
$ndk = if ($env:GPBXB_NDK) { $env:GPBXB_NDK } else { 'E:\goupibxb\tools\android-ndk-r26d' }
$clang = Join-Path $ndk 'toolchains\llvm\prebuilt\windows-x86_64\bin\clang.exe'
$sysroot = Join-Path $ndk 'toolchains\llvm\prebuilt\windows-x86_64\sysroot'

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
$secureKeyFile = Join-Path $SigningDir 'auth.key'
$keyHex = if (Test-Path $secureKeyFile) { (Get-Content -Raw -Encoding ASCII $secureKeyFile).Trim() } else { $env:GPBXB_AUTH_KEY }

foreach ($d in @($gen, $classes, $dex, $libOut)) {
  if (Test-Path $d) { Remove-Item $d -Recurse -Force }
  New-Item -ItemType Directory -Force -Path $d | Out-Null
}
foreach ($f in @($unsigned, $aligned, $final, $compiled)) {
  if (Test-Path $f) { Remove-Item $f -Force }
}

# ---------------------------------------------------------------------------
# 1) Generate native AUTH-secret source from signing/auth.key (data master key lives on the key server, NOT here), then build
#    libgpbxbnative.so for arm64-v8a / armeabi-v7a / x86_64.
#    (The generated .c and .so are not part of the open-source repo.)
# ---------------------------------------------------------------------------
Write-Output '== native key (NDK) =='
$ctmpl = Join-Path $nativeDir 'gpbxbnative.c.tmpl'
$cgen = Join-Path $nativeDir 'gpbxbnative.c'
if (-not (Test-Path $ctmpl)) { throw 'native template missing' }
if (-not (Test-Path $clang)) { throw "NDK clang not found: $clang (set GPBXB_NDK)" }
$hexOk = ($keyHex -match '^[0-9a-fA-F]{64}$')
# Split AUTH secret into two random arrays (A ^ B = real secret); volatile reads in C prevent
# the compiler from constant-folding the key back into .rodata.
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rand = New-Object byte[] 32
$rng.GetBytes($rand)
$rng.Dispose()
$obfA = @(); $obfB = @()
for ($i = 0; $i -lt 32; $i++) {
  $kb = if ($hexOk) { [Convert]::ToByte($keyHex.Substring($i * 2, 2), 16) } else { 0 }
  $obfA += ('0x{0:X2}' -f $rand[$i])
  $obfB += ('0x{0:X2}' -f (($kb -bxor $rand[$i]) -band 0xff))
}
$certSha = if ($CERT_SHA256) { $CERT_SHA256.Trim() } else { '' }
$c = (Get-Content -Raw -Encoding UTF8 $ctmpl).Replace('__OBF_A__', ($obfA -join ', ')).Replace('__OBF_B__', ($obfB -join ', ')).Replace('__CERT_SHA256__', $certSha)
[IO.File]::WriteAllText($cgen, $c, (New-Object System.Text.UTF8Encoding($false)))
Write-Output ("   auth secret injected: " + $(if ($hexOk) { 'yes' } else { 'NO (key request disabled)' }))
$abis = @(@('arm64-v8a', 'aarch64-linux-android21'), @('armeabi-v7a', 'armv7a-linux-androideabi21'), @('x86_64', 'x86_64-linux-android21'))
foreach ($a in $abis) {
  $dir = Join-Path $libOut $a[0]
  New-Item -ItemType Directory -Force -Path $dir | Out-Null
  & $clang "--target=$($a[1])" "--sysroot=$sysroot" '-shared' '-fPIC' '-O2' '-s' '-Wl,--build-id=none' '-Wl,-z,max-page-size=16384' '-o' (Join-Path $dir 'libgpbxbnative.so') $cgen 2>&1 | Out-Null
  if ($LASTEXITCODE -ne 0) { throw "native build failed: $($a[0])" }
  Write-Output ("   " + $a[0] + " ok")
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

# ---------------------------------------------------------------------------
# 2) R8: shrink + obfuscate + dex (keeps manifest components and NativeKey).
# ---------------------------------------------------------------------------
Write-Output '== r8 =='
$r8log = Join-Path $build 'r8.log'
$pgconf = Join-Path $androidDir 'proguard-rules.pro'
Push-Location $androidDir
& $java -cp $r8jar com.android.tools.r8.R8 --release --lib $androidJar --min-api 21 --output $dex --pg-conf $pgconf --pg-map-output (Join-Path $build 'mapping.txt') $classesJar 2>&1 | Out-File -Encoding UTF8 $r8log
$r8rc = $LASTEXITCODE
Pop-Location
if ($r8rc -ne 0) { Write-Output (Get-Content $r8log -Encoding UTF8 -Tail 20); throw 'r8 failed' }
$dexFile = Join-Path $dex 'classes.dex'
if (-not (Test-Path $dexFile)) { throw 'r8 produced no classes.dex' }
Write-Output ("   classes.dex: " + [math]::Round((Get-Item $dexFile).Length / 1KB) + " KB (obfuscated)")

Write-Output '== package dex + assets + native libs =='
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [IO.Compression.ZipFile]::Open($unsigned, 'Update')
[IO.Compression.ZipFileExtensions]::CreateEntryFromFile($zip, $dexFile, 'classes.dex', [IO.Compression.CompressionLevel]::Optimal) | Out-Null
if (Test-Path $assetsDir) {
  Get-ChildItem $assetsDir -Recurse -File | ForEach-Object {
    $rel = $_.FullName.Substring($assetsDir.Length + 1).Replace('\', '/')
    $entry = 'assets/' + $rel
    if ($zip.GetEntry($entry)) { $zip.GetEntry($entry).Delete() }
    [IO.Compression.ZipFileExtensions]::CreateEntryFromFile($zip, $_.FullName, $entry, [IO.Compression.CompressionLevel]::Optimal) | Out-Null
  }
}
if (Test-Path $libOut) {
  Get-ChildItem $libOut -Recurse -File | ForEach-Object {
    $rel = $_.FullName.Substring($libOut.Length + 1).Replace('\', '/')
    $entry = 'lib/' + $rel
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
