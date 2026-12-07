# Packs the Compose Desktop app image into an unsigned x64 MSIX for Microsoft Store submission
# (the Store signs it). Run after `gradlew :desktopApp:createDistributable` on Windows:
#   pwsh desktopApp/packaging/msix/build-msix.ps1 -Out islam-senegal-1.0.0-windows-x64.msix
param([Parameter(Mandatory)][string]$Out)
$ErrorActionPreference = 'Stop'

$root = Resolve-Path "$PSScriptRoot/../../.."
$version = (Select-String -Path "$root/desktopApp/src/main/resources/desktop.properties" -Pattern '^version=(.+)$').Matches[0].Groups[1].Value
$image = "$root/desktopApp/build/compose/binaries/main/app/Islam Senegal"
if (-not (Test-Path "$image/Islam Senegal.exe")) { throw "No app image at $image; run :desktopApp:createDistributable first" }
if (-not (Test-Path "$image/runtime/bin/java.dll")) { throw "The app image has no bundled Java runtime" }

$stage = Join-Path ([IO.Path]::GetTempPath()) "islam-senegal-msix"
Remove-Item $stage -Recurse -Force -ErrorAction Ignore
Copy-Item $image $stage -Recurse
Copy-Item "$PSScriptRoot/Assets" "$stage/Assets" -Recurse
# The Store wants a four-part version whose last part is 0.
(Get-Content "$PSScriptRoot/AppxManifest.xml" -Raw -Encoding utf8).Replace('@VERSION@', "$version.0") |
  Set-Content "$stage/AppxManifest.xml" -Encoding utf8 -NoNewline

$makeappx = Get-ChildItem "${env:ProgramFiles(x86)}\Windows Kits\10\bin\*\x64\makeappx.exe" |
  Sort-Object FullName | Select-Object -Last 1
if (-not $makeappx) { throw 'makeappx.exe not found; install the Windows 10/11 SDK' }
# pack validates the manifest against the schema and checks that the files it names exist.
& $makeappx.FullName pack /d $stage /p $Out /o
if ($LASTEXITCODE -ne 0) { throw "makeappx failed ($LASTEXITCODE)" }
Write-Host "Packed $Out ($version.0)"
