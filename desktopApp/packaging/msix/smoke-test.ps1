# CI check of the Store MSIX: signs a copy with a throwaway self-signed certificate for the Store
# publisher, installs it, launches the app from its package and checks that it is still running.
# The certificate and its private key exist only in this job. Needs an elevated Windows session.
param([Parameter(Mandatory)][string]$Msix)
$ErrorActionPreference = 'Stop'
# The Appx module does not load in PowerShell 7 directly.
if ($PSVersionTable.PSEdition -eq 'Core') { Import-Module Appx -UseWindowsPowerShell -WarningAction SilentlyContinue }

$publisher = ([xml](Get-Content "$PSScriptRoot/AppxManifest.xml" -Raw -Encoding utf8)).Package.Identity.Publisher
$cert = New-SelfSignedCertificate -Type Custom -Subject $publisher -KeyUsage DigitalSignature `
  -FriendlyName 'Islam Senegal CI test' -CertStoreLocation Cert:\CurrentUser\My `
  -TextExtension @('2.5.29.37={text}1.3.6.1.5.5.7.3.3', '2.5.29.19={text}')
$cer = Join-Path ([IO.Path]::GetTempPath()) 'islam-senegal-test.cer'
Export-Certificate -Cert $cert -FilePath $cer | Out-Null
Import-Certificate -FilePath $cer -CertStoreLocation Cert:\LocalMachine\TrustedPeople | Out-Null

$signed = Join-Path ([IO.Path]::GetTempPath()) 'islam-senegal-test.msix'
Copy-Item $Msix $signed -Force
$signtool = Get-ChildItem "${env:ProgramFiles(x86)}\Windows Kits\10\bin\*\x64\signtool.exe" |
  Sort-Object FullName | Select-Object -Last 1
& $signtool.FullName sign /fd SHA256 /sha1 $cert.Thumbprint /s My $signed
if ($LASTEXITCODE -ne 0) { throw "signtool failed ($LASTEXITCODE)" }

try {
  Add-AppxPackage -Path $signed
  $package = Get-AppxPackage -Name 'Al-FirqaAn-Najiya.IslamSngal'
  if (-not $package) { throw 'The package is not installed' }
  Write-Host "Installed $($package.PackageFullName)"

  Start-Process "shell:AppsFolder\$($package.PackageFamilyName)!IslamSenegal"
  Start-Sleep -Seconds 30
  $process = Get-Process | Where-Object { $_.Path -like "$($package.InstallLocation)\*" }
  if (-not $process) { throw 'The app exited within 30 seconds of launch' }
  Write-Host "Running: $($process.Path -join ', ')"
  $process | Stop-Process -Force
} finally {
  Get-AppxPackage -Name 'Al-FirqaAn-Najiya.IslamSngal' | ForEach-Object { Remove-AppxPackage -Package $_.PackageFullName }
  Remove-Item $cert.PSPath, $cer, $signed -ErrorAction Ignore
  Get-ChildItem Cert:\LocalMachine\TrustedPeople | Where-Object Thumbprint -eq $cert.Thumbprint | Remove-Item
}
