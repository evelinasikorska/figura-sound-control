param(
    [string]$PrismRoot = (Join-Path $env:APPDATA 'PrismLauncher'),
    [string]$Instance = '26.3',
    [string]$Jdk = (Join-Path $PrismRoot 'java/java-runtime-epsilon')
)
$ErrorActionPreference = 'Stop'
$mods = Join-Path $PrismRoot "instances/$Instance/minecraft/mods"
$libraries = Join-Path $PrismRoot 'libraries'
$dependencies = @(
    (Join-Path $mods 'nofigura-0.1.6.14+26.3-fabric-mc.jar')
    (Join-Path $mods 'modmenu-21.0.0.jar')
    (Join-Path $libraries 'com/mojang/minecraft/26.3/minecraft-26.3-client.jar')
    (Join-Path $libraries 'net/fabricmc/fabric-loader/0.20.1/fabric-loader-0.20.1.jar')
    (Join-Path $libraries 'net/fabricmc/sponge-mixin/0.17.5+mixin.0.8.7/sponge-mixin-0.17.5+mixin.0.8.7.jar')
    (Join-Path $libraries 'com/google/code/gson/gson/2.14.0/gson-2.14.0.jar')
    (Join-Path $libraries 'com/mojang/brigadier/1.3.11/brigadier-1.3.11.jar')
)
$javac = Join-Path $Jdk 'bin/javac.exe'
$jar = Join-Path $Jdk 'bin/jar.exe'
foreach ($path in ($dependencies + $javac + $jar)) {
    if (!(Test-Path -LiteralPath $path -PathType Leaf)) {
        throw "Missing build input: $path"
    }
}

$build = Join-Path $PSScriptRoot 'build'
$stage = Join-Path $build ([Guid]::NewGuid().ToString('N'))
$classes = Join-Path $stage 'classes'
$resources = Join-Path $PSScriptRoot 'src/main/resources'
$version = (Get-Content -Raw -LiteralPath (Join-Path $resources 'fabric.mod.json') | ConvertFrom-Json).version
$output = Join-Path $build "figura-sound-control-$version+mc26.3.jar"
$sources = (Get-ChildItem -LiteralPath (Join-Path $PSScriptRoot 'src/main/java') -Recurse -Filter '*.java').FullName
New-Item -ItemType Directory -Path $classes | Out-Null
try {
    & $javac --release 25 -encoding UTF-8 -proc:none -cp ($dependencies -join ';') -d $classes @sources
    if ($LASTEXITCODE -ne 0) { throw "javac failed ($LASTEXITCODE)" }
    $stagedJar = Join-Path $stage 'mod.jar'
    & $jar --create --file $stagedJar -C $classes . -C $resources .
    if ($LASTEXITCODE -ne 0) { throw "jar failed ($LASTEXITCODE)" }
    Move-Item -LiteralPath $stagedJar -Destination $output -Force
    Get-Item -LiteralPath $output
} finally {
    $resolvedStage = (Resolve-Path -LiteralPath $stage).Path
    $resolvedBuild = (Resolve-Path -LiteralPath $build).Path + [IO.Path]::DirectorySeparatorChar
    if (!$resolvedStage.StartsWith($resolvedBuild, [StringComparison]::OrdinalIgnoreCase)) {
        throw "Build staging directory is outside the build directory: $resolvedStage"
    }
    Remove-Item -LiteralPath $resolvedStage -Recurse -Force
}
