# Starts the Vailor server. Gets Fabric's server file the first time, from Fabric's own site.
param([string]$Url = 'https://meta.fabricmc.net/v2/versions/loader/{minecraft}/{loader}/{fabric_installer}/server/jar', [string]$Java = '')
$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
$root = Split-Path $PSScriptRoot -Parent
Set-Location -LiteralPath $root
$jar = 'fabric-server-{minecraft}-{loader}.jar'

function Get-JavaVersion($exe) {
    try {
        $info = New-Object Diagnostics.ProcessStartInfo $exe, '-version'
        $info.RedirectStandardError = $true; $info.UseShellExecute = $false; $info.CreateNoWindow = $true
        $run = [Diagnostics.Process]::Start($info); $text = $run.StandardError.ReadToEnd(); $run.WaitForExit()
        if ($text -match 'version "(\d+)') { return [int]$Matches[1] }
    } catch { }
    return 0
}

Write-Host "Vailor Server, {version}" -ForegroundColor Magenta
Write-Host ''
if (-not (Test-Path 'mods\vailor-core-*.jar')) {
    Write-Host 'The mods are not here. Unpack the whole zip file first: right-click it, then Extract All.' -ForegroundColor Yellow
    exit 1
}

if (-not $Java) {
    $places = @()
    $onPath = Get-Command java.exe -ErrorAction SilentlyContinue
    if ($onPath) { $places += $onPath.Source }
    foreach ($folder in "$env:ProgramFiles\Eclipse Adoptium", "$env:ProgramFiles\Java", "$env:ProgramFiles\Microsoft") {
        $places += Get-ChildItem -Path "$folder\*\bin\java.exe" -ErrorAction SilentlyContinue | ForEach-Object { $_.FullName }
    }
    $Java = $places | Where-Object { (Get-JavaVersion $_) -ge 25 } | Select-Object -First 1
}
if (-not $Java) {
    Write-Host 'This PC needs Java 25 first. It is free:' -ForegroundColor Yellow
    Write-Host '  https://adoptium.net/temurin/releases/?version=25'
    Write-Host 'Choose Windows, x64, and the .msi file. Install it, then start this again.'
    exit 1
}

if (-not (Test-Path $jar)) {
    Write-Host 'Getting the server file from Fabric (fabricmc.net)...'
    try {
        [Net.ServicePointManager]::SecurityProtocol = [Net.ServicePointManager]::SecurityProtocol -bor [Net.SecurityProtocolType]::Tls12
        Invoke-WebRequest -Uri $Url -OutFile "$jar.part" -UseBasicParsing
        $start = [IO.File]::ReadAllBytes((Join-Path $root "$jar.part"))
        if ($start.Length -lt 1000 -or $start[0] -ne 0x50 -or $start[1] -ne 0x4B) { throw 'what came is not a server file' }
        Move-Item "$jar.part" $jar
    } catch {
        Remove-Item "$jar.part" -ErrorAction SilentlyContinue
        Write-Host "That did not work: $($_.Exception.Message)" -ForegroundColor Yellow
        Write-Host 'Check the internet connection and start this again.'
        exit 1
    }
}

if (-not ((Test-Path 'eula.txt') -and (Select-String -Path 'eula.txt' -Pattern '^\s*eula\s*=\s*true' -Quiet))) {
    Write-Host ''
    Write-Host "Minecraft's rules (the EULA) are at https://aka.ms/MinecraftEULA"
    $answer = Read-Host 'Read them. Do you accept them? Type yes to accept'
    if ($answer.Trim() -ne 'yes') {
        Write-Host 'Not accepted, so the server does not start.'
        exit 1
    }
    Set-Content -Path 'eula.txt' -Value 'eula=true' -Encoding ascii
}

$gigabytes = [math]::Round((Get-CimInstance Win32_ComputerSystem).TotalPhysicalMemory / 1GB)
$memory = if ($gigabytes -ge 15) { 6 } elseif ($gigabytes -ge 8) { 4 } else { 3 }
if ($gigabytes -lt 8) { Write-Host "This PC has $gigabytes GB of memory. That is little: expect a slow server." -ForegroundColor Yellow }
$port = 25565
if ((Test-Path 'server.properties') -and (Get-Content 'server.properties' -Raw) -match '(?m)^server-port=(\d+)') { $port = $Matches[1] }
$here = Get-NetIPConfiguration -ErrorAction SilentlyContinue | Where-Object { $_.IPv4DefaultGateway } | ForEach-Object { $_.IPv4Address.IPAddress } | Select-Object -First 1

Write-Host ''
Write-Host "Starting with $memory GB of memory. The first start takes a few minutes."
Write-Host 'If Windows asks about the firewall, allow private networks.'
Write-Host "It is ready when a line says Done. Players on your home network then join: $here$(if ($port -ne 25565) { ":$port" })" -ForegroundColor Green
Write-Host 'To stop it, type stop here and press Enter. Do not just close the window.' -ForegroundColor Green
Write-Host ''
& $Java "-Xms2G" "-Xmx${memory}G" -jar $jar nogui
$code = $LASTEXITCODE
Write-Host ''
if ($code -eq 0) { Write-Host 'The server has stopped.' } else { Write-Host "The server stopped with a fault ($code). The reason is in logs\latest.log" -ForegroundColor Yellow }
exit $code
