$ErrorActionPreference = "Stop"

[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12

$baseUrl = "https://datasets.imdbws.com"
$targetDir = Join-Path $PSScriptRoot "..\src\main\resources\imdb"
if (-not (Test-Path $targetDir)) {
    New-Item -ItemType Directory -Force -Path $targetDir | Out-Null
}
$targetDir = Resolve-Path $targetDir

$files = @(
    "title.basics.tsv.gz",
    "name.basics.tsv.gz",
    "title.crew.tsv.gz",
    "title.ratings.tsv.gz",
    "title.principals.tsv.gz"
)

Write-Host "Downloading IMDb datasets to $targetDir"
Write-Host "Total download size is roughly 1.5-2 GB. This may take a while."
Write-Host ""

function Download-File {
    param(
        [string]$Url,
        [string]$Destination
    )

    if (Get-Command curl.exe -ErrorAction SilentlyContinue) {
        curl.exe --fail --location --silent --show-error --output $Destination $Url
        return
    }

    Invoke-WebRequest -Uri $Url -OutFile $Destination -UseBasicParsing
}

foreach ($file in $files) {
    $destination = Join-Path $targetDir $file
    if (Test-Path $destination) {
        Write-Host "[skip] $file already exists"
        continue
    }

    Write-Host "[download] $file ..."
    Download-File -Url "$baseUrl/$file" -Destination $destination
}

Write-Host ""
Write-Host "Done."
