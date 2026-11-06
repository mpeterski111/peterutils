$ErrorActionPreference = 'Stop'

$projectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
$releaseDir = Join-Path $projectRoot 'releases'
New-Item -ItemType Directory -Force -Path $releaseDir | Out-Null

$targets = @(
    @{
        Minecraft = '26.1.2'
        Fabric = '0.145.4+26.1.2'
        Cloth = '26.1.154'
        ModMenu = '18.0.0'
        Placeholder = '3.0.0+26.1'
    },
    @{
        Minecraft = '26.2'
        Fabric = '0.157.0+26.2'
        Cloth = '26.2.155'
        ModMenu = '20.0.0'
        Placeholder = '3.1.0-beta.1+26.2'
    },
    @{
        Minecraft = '26.3'
        Fabric = '0.161.0+26.3'
        Cloth = '26.3.159'
        ModMenu = '21.0.0'
        Placeholder = '3.2.0+26.3'
    }
)

foreach ($target in $targets) {
    & (Join-Path $projectRoot 'gradlew.bat') clean build `
        -p $projectRoot `
        "-Pminecraft_version=$($target.Minecraft)" `
        "-Pminecraft_dependency=$($target.Minecraft)" `
        "-Pfabric_version=$($target.Fabric)" `
        "-Pcloth_config_version=$($target.Cloth)" `
        "-Pmodmenu_version=$($target.ModMenu)" `
        "-Ptext_placeholder_version=$($target.Placeholder)"

    if ($LASTEXITCODE -ne 0) {
        throw "Minecraft $($target.Minecraft) build failed with exit code $LASTEXITCODE"
    }

    $jars = @(Get-ChildItem -LiteralPath (Join-Path $projectRoot 'build\libs') -File `
        -Filter "peterutils-mc$($target.Minecraft)-*.jar" |
        Where-Object Name -NotLike '*-sources.jar')
    if ($jars.Count -ne 1) {
        throw "Expected one release JAR for Minecraft $($target.Minecraft)"
    }
    Copy-Item -LiteralPath $jars[0].FullName -Destination $releaseDir -Force
}

Write-Host "Built supported releases in $releaseDir"
