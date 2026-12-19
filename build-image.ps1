param(
    [string]$Tag = "1.0.0"
)

$ErrorActionPreference = "Stop"

$ProjectRoot = $PSScriptRoot
$JarName = "product-service-0.0.1-SNAPSHOT.jar"

$JarPath = Join-Path $ProjectRoot "target\$JarName"
$DockerfilePath = Join-Path $ProjectRoot "Dockerfile"

$BuildContext = Join-Path $ProjectRoot "docker-build"
$BuildTarget = Join-Path $BuildContext "target"

$ImageName = "flashcart-product-service:$Tag"

# Verify required files
if (-not (Test-Path $JarPath -PathType Leaf)) {
    throw "Application JAR not found: $JarPath"
}

if (-not (Test-Path $DockerfilePath -PathType Leaf)) {
    throw "Dockerfile not found: $DockerfilePath"
}

# Prepare isolated build context
New-Item -ItemType Directory `
    -Force `
    -Path $BuildTarget | Out-Null

# Copy latest build artifacts
Copy-Item $DockerfilePath `
    -Destination $BuildContext `
    -Force

Copy-Item $JarPath `
    -Destination $BuildTarget `
    -Force

# Verify copied JAR integrity
$SourceHash = (Get-FileHash $JarPath -Algorithm SHA256).Hash

$CopiedJar = Join-Path $BuildTarget $JarName
$CopiedHash = (Get-FileHash $CopiedJar -Algorithm SHA256).Hash

if ($SourceHash -ne $CopiedHash) {
    throw "JAR integrity verification failed."
}

Write-Host "JAR integrity verified."
Write-Host "Building Docker image: $ImageName"

# Build Docker image
docker build `
    --progress=plain `
    -t $ImageName `
    $BuildContext

if ($LASTEXITCODE -ne 0) {
    throw "Docker image build failed."
}

Write-Host "Docker image built successfully."

docker images flashcart-product-service