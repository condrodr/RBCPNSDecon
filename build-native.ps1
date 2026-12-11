
param(
 [Parameter(Mandatory=$true)][string]$ReleaseApk,
 [string]$AndroidSdk=(Join-Path ([Environment]::GetFolderPath('LocalApplicationData')) 'Android\Sdk'),
 [string]$JavaSdk='C:\Program Files\Android\Android Studio\jbr',
 [string]$GradleCache=(Join-Path ([Environment]::GetFolderPath('UserProfile')) '.gradle\caches\modules-2\files-2.1')
)
$ErrorActionPreference='Stop'
$root=$PSScriptRoot
$work=Join-Path $root '.native-build'
$classes=Join-Path $work 'classes'
$res=Join-Path $root 'res'
$tools=Join-Path $AndroidSdk 'build-tools\35.0.0'
$java=Join-Path $JavaSdk 'bin\java.exe'
$android=Join-Path $AndroidSdk 'platforms\android-35\android.jar'
New-Item -ItemType Directory -Path $classes -Force|Out-Null
function Check($name){if($LASTEXITCODE -ne 0){throw "$name gagal ($LASTEXITCODE)"}}
function Cached($group,$artifact,$version){
 $base=Join-Path $GradleCache "$group\$artifact\$version"
 $result=Get-ChildItem -LiteralPath $base -Filter "$artifact-$version.jar" -File -Recurse|Select-Object -First 1
 if(-not $result){throw "$artifact $version tidak tersedia"}
 return $result.FullName
}
$std=Cached 'org.jetbrains.kotlin' 'kotlin-stdlib' '2.1.20'
$compiler=@(
 (Cached 'org.jetbrains.kotlin' 'kotlin-compiler-embeddable' '2.1.20')
 $std
 (Cached 'org.jetbrains.kotlin' 'kotlin-script-runtime' '2.1.20')
 (Cached 'org.jetbrains.kotlin' 'kotlin-daemon-embeddable' '2.1.20')
 (Cached 'org.jetbrains.kotlinx' 'kotlinx-coroutines-core-jvm' '1.8.0')
 (Cached 'org.jetbrains.intellij.deps' 'trove4j' '1.0.20200330')
 (Cached 'org.jetbrains' 'annotations' '23.0.0')
) -join ';'
$manifest=Join-Path $root 'app\AndroidManifest.xml'
$assets=Join-Path $work 'native-assets'
New-Item -ItemType Directory -Path $assets -Force | Out-Null
python (Join-Path $root 'extract-assets.py') (Resolve-Path -LiteralPath $ReleaseApk).Path $assets
Check 'Menyiapkan aset dari APK rilis'
& $java -cp $compiler org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -no-reflect -no-stdlib -jvm-target 1.8 -classpath "$android;$std" -d $classes (Join-Path $root 'native\NativeActivity.kt')
Check 'Kompilasi Kotlin'
& (Join-Path $tools 'aapt2.exe') compile --dir $res -o (Join-Path $work 'resources.zip')
Check 'Kompilasi resource'
$unsigned=Join-Path $work 'unsigned.apk'
$packed=Join-Path $work 'packed.apk'
$aligned=Join-Path $work 'aligned.apk'
& (Join-Path $tools 'aapt2.exe') link -I $android --manifest $manifest -A $assets -o $unsigned (Join-Path $work 'resources.zip')
Check 'Membangun paket resource'
$compiled=@(Get-ChildItem -LiteralPath $classes -Recurse -Filter '*.class' -File|Select-Object -ExpandProperty FullName)
$dex=Join-Path $AndroidSdk 'build-tools\36.1.0\lib\d8.jar'
if(-not (Test-Path -LiteralPath $dex)){$dex=Join-Path $tools 'lib\d8.jar'}
& $java -cp $dex com.android.tools.r8.D8 --release --min-api 26 --lib $android --output $work @compiled $std
Check 'Membangun DEX'
python -c 'import sys,zipfile; src=zipfile.ZipFile(sys.argv[1]); dst=zipfile.ZipFile(sys.argv[2],"w"); [dst.writestr(i.filename,src.read(i),compress_type=i.compress_type) for i in src.infolist()]; dst.write(sys.argv[3],"classes.dex",zipfile.ZIP_DEFLATED); dst.close(); src.close()' $unsigned $packed (Join-Path $work 'classes.dex')
Check 'Memasukkan DEX'
& (Join-Path $tools 'zipalign.exe') -p -f 4 $packed $aligned
Check 'Zipalign'
$apk=Join-Path $work 'RBDecon.apk'
$key=Join-Path $root '.build\rbdecon-debug.jks'
if(-not (Test-Path -LiteralPath $key)){
 New-Item -ItemType Directory -Path (Split-Path $key) -Force | Out-Null
 & (Join-Path $JavaSdk 'bin\keytool.exe') -genkeypair -keystore $key -storepass android -keypass android -alias rbdecon-debug -dname 'CN=RBDecon Local Debug' -keyalg RSA -keysize 2048 -validity 10000
 Check 'Membuat kunci debug lokal'
}
& $java -jar (Join-Path $tools 'lib\apksigner.jar') sign --ks $key --ks-key-alias rbdecon-debug --ks-pass pass:android --key-pass pass:android --out $apk $aligned
Check 'Penandatanganan'
& $java -jar (Join-Path $tools 'lib\apksigner.jar') verify --verbose $apk
Check 'Verifikasi tanda tangan'
& (Join-Path $tools 'aapt2.exe') dump badging $apk|Select-String 'package:|application-label:|sdkVersion'
Get-Item -LiteralPath $apk|Select-Object Name,Length
