#Requires -Version 7.0
# Run both Hammer client phases in a disposable copy of a closed Minecraft world.
[CmdletBinding()]
param(
    [string]$SourceWorld,
    [ValidateSet('hammer','stair-outline','powers','radial','shared-wheels','progression','throw-input')][string]$Scenario = 'hammer',
    [switch]$Offline,
    [switch]$PrepareOnly,
    [ref]$OutputRoot,
    [ValidateSet('1.21.1','26.1.2','26.3','26.4.1')][string]$Target = '1.21.1',
    [ValidateSet('neoforge','fabric')][string]$Loader = 'neoforge',
    [string]$WorkshopJar,
    [string[]]$ExtraModJar = @()
)
$ErrorActionPreference = 'Stop'
$PSNativeCommandUseErrorActionPreference = $false
if ($IsWindows -and !$PrepareOnly -and (
        $env:MINECRAFT_PLAYTEST_INPUT -cne 'hidden' -or $env:ALSOFT_DRIVERS -cne 'null' -or
        $env:JAVA_TOOL_OPTIONS -cnotmatch '(?:^|\s)"-javaagent:[^"]+[\\/]mouse\.jar=hidden"(?:\s|$)')) {
    throw 'Run through workspace/Invoke-MinecraftCheck.ps1 -Kind ScriptedClient with the hidden input and audio guard.'
}
$checkout = Split-Path $PSScriptRoot -Parent
if ($Scenario -eq 'shared-wheels' -and !$WorkshopJar) {
    throw 'The shared-wheels scenario requires -WorkshopJar for the selected Minecraft version and loader.'
}
$mods = foreach ($path in (@($WorkshopJar) + $ExtraModJar)) {
    if (!$path) { continue }
    $file = Get-Item -LiteralPath $path
    if ($file.PSIsContainer -or $file.Extension -ne '.jar') { throw "Expected a mod jar: $path" }
    $file
}
$runId = [guid]::NewGuid().ToString('N')
$runRoot = Join-Path $checkout ".tmp/world-playtests/$runId"
if ($OutputRoot) { $OutputRoot.Value = $runRoot }
if (!$SourceWorld -or [IO.Path]::GetExtension($SourceWorld) -eq '.zip') {
    if ($ExtraModJar.Count) {
        throw 'Pass a closed save directory with -SourceWorld when using -ExtraModJar.'
    }
    $resolver = $null
    for ($directory = Get-Item -LiteralPath $checkout; $directory; $directory = $directory.Parent) {
        $candidate = Join-Path $directory.FullName 'workspace/Resolve-FieldDay.ps1'
        if (Test-Path -LiteralPath $candidate -PathType Leaf) {
            $resolver = $candidate
            break
        }
    }
    if (!$resolver) { throw 'Install minecraft-workspace or pass -SourceWorld with a closed save.' }
    $fieldDayMods = @('hammer')
    if ($WorkshopJar) { $fieldDayMods += 'block_and_brush' }
    $SourceWorld = & $resolver -Target $Target -Loader $Loader -Mods $fieldDayMods `
        -SourceWorld $SourceWorld -Destination (Join-Path $runRoot 'baseline')
    if (!$SourceWorld) {
        throw "No matching Field Day baseline for $Target $Loader. Build one or pass -SourceWorld with a closed save."
    }
}
$world = (Resolve-Path -LiteralPath $SourceWorld).Path
$level = Join-Path $world 'level.dat'
if (!(Test-Path -LiteralPath $level -PathType Leaf)) { throw "Missing level.dat in $world" }
if ($runRoot.StartsWith($world + [IO.Path]::DirectorySeparatorChar, [StringComparison]::OrdinalIgnoreCase)) {
    throw 'The test output cannot be inside the source save.'
}
if ((Get-Item -LiteralPath $world).Attributes.HasFlag([IO.FileAttributes]::ReparsePoint) -or
        (Get-ChildItem -LiteralPath $world -Recurse -Force -Attributes ReparsePoint | Select-Object -First 1)) {
    throw 'Choose a self-contained save without symbolic links or junctions.'
}
$options = @('--console=plain', '-PskipPlaytestSync')
if ($Offline) { $options += '--offline' }
$hash = (Get-FileHash -LiteralPath $level).Hash
Write-Host "Source save: $world"
Write-Host "Test worlds, logs and results: $runRoot"

Push-Location -LiteralPath $checkout
try {
    $lock = $null
    try {
        $lockPath = Join-Path $world 'session.lock'
        if (Test-Path -LiteralPath $lockPath) {
            try { $lock = [IO.File]::Open($lockPath, 'Open', 'Read', 'Read') }
            catch [IO.IOException] { throw "Close the source world before copying it: $world" }
        }
        $gameDir = Join-Path $runRoot 'hammer'
        $copy = Join-Path $gameDir 'saves/playtest'
        [IO.Directory]::CreateDirectory($copy) | Out-Null
        & robocopy $world $copy /E /XJ /XF session.lock /R:0 /W:0 /NFL /NDL /NJH /NJS /NP | Out-Null
        if ($LASTEXITCODE -ge 8) { throw "Could not copy $world into $copy (robocopy exit $LASTEXITCODE)." }
        if ((Get-FileHash -LiteralPath (Join-Path $copy 'level.dat')).Hash -ne $hash) {
            throw 'Source save changed during the copy.'
        }
        Set-Content -LiteralPath (Join-Path $gameDir '.hammer-playtest') -Value $Scenario
        $optionsVersion = switch ($Target) {
            '1.21.1' { 3955 }
            '26.1.2' { 4790 }
            '26.3' { 5023 }
            '26.4.1' { 5141 }
        }
        $gameOptions = @("version:$optionsVersion",'pauseOnLostFocus:false','skipMultiplayerWarning:true','onboardAccessibility:false','tutorialStep:none','autoJump:false','renderDistance:4','simulationDistance:5')
        if ($Scenario -eq 'radial') { $gameOptions += 'key_key.hammer.cycle_mining_mode:key.keyboard.v' }
        $gameOptions | Set-Content -LiteralPath (Join-Path $gameDir 'options.txt')
    } finally { if ($lock) { $lock.Dispose() } }

    if ($mods) {
        $modDir = [IO.Directory]::CreateDirectory((Join-Path $gameDir 'mods'))
        foreach ($mod in $mods) {
            $mod.CopyTo((Join-Path $modDir.FullName $mod.Name)) | Out-Null
            Write-Host "Testing with $($mod.FullName)"
        }
    }

    if ($PrepareOnly) {
        (Join-Path $gameDir "saves/playtest")
        return
    }

    $phases = if ($Scenario -in 'hammer', 'progression') { 1, 2 } else { 1 }
    foreach ($phase in $phases) {
        Write-Host "Launching Hammer phase $phase ..."
        $log = Join-Path $gameDir "phase-$phase.log"
        & .\gradlew.bat @options "-PplaytestId=$runId" "-PplaytestPhase=$phase" "-PplaytestScenario=$Scenario" ":$Target-${Loader}:runWorldPlaytest" *> $log
        $resultPath = Join-Path $gameDir "phase-$phase.result"
        $result = if (Test-Path -LiteralPath $resultPath) { (Get-Content -Raw -LiteralPath $resultPath).Trim() } else { 'Missing client result' }
        if ($LASTEXITCODE -ne 0 -or $result -ne 'PASS') { throw "Hammer phase $phase failed: $result. See $log" }
        Write-Host "Hammer phase $phase passed."
    }
} finally { Pop-Location }
