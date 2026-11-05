$ErrorActionPreference = 'Stop'
[Console]::InputEncoding = [Text.UTF8Encoding]::new($false)

$workspace = $env:WORKSPACE
$repository = $env:DOCKERHUB_REPOSITORY
$artifactPath = Join-Path $workspace 'target\dockerhub-image.txt'
$frontendArtifactPath = Join-Path $workspace 'target\dockerhub-frontend-image.txt'
$kubeconfig = Join-Path ([Environment]::GetFolderPath('LocalApplicationData')) 'Foyer-Terraform\kubeconfig'
$localKubeconfig = Join-Path ([Environment]::GetFolderPath('LocalApplicationData')) 'Foyer-Kubernetes\kubeconfig'
$namespace = 'foyer-eks'
$context = 'foyer-eks'
$pullSecretName = 'foyer-dockerhub-pull'
$databaseSecretName = 'foyer-mysql'
$port = 18085

if (!$workspace -or !$repository -or $repository -notmatch '^[a-z0-9]+(?:[._-][a-z0-9]+)*/[a-z0-9]+(?:[._-][a-z0-9]+)*$') {
    throw 'WORKSPACE and a Docker Hub DOCKERHUB_REPOSITORY (namespace/repository) are required.'
}
foreach ($path in @($artifactPath, $frontendArtifactPath, $kubeconfig)) {
    if (!(Test-Path -LiteralPath $path -PathType Leaf)) { throw "Required file not found: $path" }
}
$env:AWS_PROFILE = 'default'
$env:AWS_SHARED_CREDENTIALS_FILE = Join-Path ([Environment]::GetFolderPath('UserProfile')) '.aws\credentials'
$env:AWS_CONFIG_FILE = Join-Path (Split-Path $env:AWS_SHARED_CREDENTIALS_FILE -Parent) 'config'
$awsCliDirectories = @('C:\Program Files\Amazon\AWSCLIV2', (Join-Path $env:LOCALAPPDATA 'Programs\Amazon\AWSCLIV2'))
$awsCliDirectory = $awsCliDirectories | Where-Object { Test-Path -LiteralPath (Join-Path $_ 'aws.exe') } | Select-Object -First 1
if ($awsCliDirectory) { $env:PATH = "$awsCliDirectory;$env:PATH" }
$kubectl = (Get-Command kubectl.exe -ErrorAction SilentlyContinue).Source
if (!$kubectl) { $kubectl = Join-Path $env:ProgramFiles 'Docker\Docker\resources\bin\kubectl.exe' }
if (!(Test-Path -LiteralPath $kubectl -PathType Leaf)) { throw 'kubectl.exe is missing from the Jenkins agent.' }
function Read-VerifiedImage([string]$Path) {
    $artifact = (Get-Content -LiteralPath $Path -Raw).Trim()
    if ($artifact -notmatch '@(sha256:[0-9a-f]{64})$') {
        throw 'The image artifact must contain the verified repository@sha256 reference.'
    }
    $digest = [regex]::Match($artifact, '@(sha256:[0-9a-f]{64})$').Groups[1].Value
    $artifactRepository = $artifact -replace '@sha256:[0-9a-f]{64}$', ''
    if ($artifactRepository -cnotin @($repository, "docker.io/$repository", "index.docker.io/$repository")) {
        throw 'The verified image artifact repository does not match DOCKERHUB_REPOSITORY.'
    }
    return "$repository@$digest"
}
$image = Read-VerifiedImage $artifactPath
$digest = ($image -split '@')[1]
$frontendImage = Read-VerifiedImage $frontendArtifactPath

function Invoke-Kubectl {
    param([Parameter(Mandatory)][string[]]$Arguments, [switch]$Local)
    $configPath = if ($Local) { $localKubeconfig } else { $kubeconfig }
    $contextName = if ($Local) { 'kind-foyer-local' } else { $context }
    $output = & $kubectl --kubeconfig $configPath --context $contextName @Arguments
    if ($LASTEXITCODE -ne 0) { throw "kubectl failed: $($Arguments -join ' ')" }
    return $output
}

function Apply-Secret {
    param([Parameter(Mandatory)]$Secret, [Parameter(Mandatory)][string]$Description)
    $json = $Secret | ConvertTo-Json -Depth 8 -Compress
    try {
        $json | & $kubectl --kubeconfig $kubeconfig --context $context -n $namespace apply --server-side --field-manager=foyer-jenkins-eks -f - 2>$null | Out-Null
        if ($LASTEXITCODE -ne 0) { throw "Could not apply $Description." }
    } finally { Remove-Variable json -ErrorAction SilentlyContinue }
}

function New-RandomHex([int]$Bytes = 32) {
    $buffer = New-Object byte[] $Bytes
    $rng = New-Object Security.Cryptography.RNGCryptoServiceProvider
    try { $rng.GetBytes($buffer); return ([BitConverter]::ToString($buffer) -replace '-', '').ToLowerInvariant() }
    finally { $rng.Dispose(); [Array]::Clear($buffer, 0, $buffer.Length) }
}

$resolvedContext = (Invoke-Kubectl @('config', 'current-context') | Select-Object -First 1).Trim()
if ($resolvedContext -cne $context) { throw 'The EKS kubeconfig did not resolve context foyer-eks.' }
$nodes = (Invoke-Kubectl @('get', 'nodes', '-o', 'json') | ConvertFrom-Json).items
$readyWorkers = @($nodes | Where-Object {
    $ready = @($_.status.conditions | Where-Object { $_.type -ceq 'Ready' -and $_.status -ceq 'True' })
    $roles = @($_.metadata.labels.PSObject.Properties.Name | Where-Object { $_ -match '^node-role\.kubernetes\.io/(control-plane|master)$' })
    $ready.Count -gt 0 -and $roles.Count -eq 0
})
if ($readyWorkers.Count -ne 1) { throw "Expected one Ready EKS worker; found $($readyWorkers.Count)." }

if (!(Invoke-Kubectl @('get', 'namespace', $namespace, '--ignore-not-found', '-o', 'name'))) {
    Invoke-Kubectl @('create', 'namespace', $namespace) | Out-Null
}

# Copy only the named read-only registry Secret, directly from the scoped local kind context.
$existingPullSecret = Invoke-Kubectl @('get', 'secret', $pullSecretName, '-n', $namespace, '--ignore-not-found', '-o', 'json')
if (!$existingPullSecret) {
    if (!(Test-Path -LiteralPath $localKubeconfig -PathType Leaf)) { throw 'The local kind kubeconfig is required to seed a missing pull Secret.' }
    $sourceSecret = Invoke-Kubectl @('get', 'secret', $pullSecretName, '-n', 'foyer-local', '-o', 'json') -Local | ConvertFrom-Json
    if ($sourceSecret.type -cne 'kubernetes.io/dockerconfigjson' -or !$sourceSecret.data.PSObject.Properties['.dockerconfigjson'] -or $sourceSecret.data.PSObject.Properties.Name.Count -ne 1) {
        throw 'The local read-only registry Secret is missing or malformed.'
    }
    $pullSecret = @{ apiVersion='v1'; kind='Secret'; metadata=@{ name=$pullSecretName; namespace=$namespace }; type='kubernetes.io/dockerconfigjson'; data=@{ '.dockerconfigjson'=[string]$sourceSecret.data.'.dockerconfigjson' } }
    try { Apply-Secret $pullSecret 'the Docker Hub pull Secret' }
    finally { Remove-Variable sourceSecret, pullSecret -ErrorAction SilentlyContinue }
} else {
    $existing = $existingPullSecret | ConvertFrom-Json
    if ($existing.type -cne 'kubernetes.io/dockerconfigjson' -or !$existing.data.PSObject.Properties['.dockerconfigjson'] -or $existing.data.PSObject.Properties.Name.Count -ne 1) { throw 'Existing Docker Hub pull Secret is malformed.' }
}
Remove-Variable existingPullSecret -ErrorAction SilentlyContinue

$existingDatabaseSecret = Invoke-Kubectl @('get', 'secret', $databaseSecretName, '-n', $namespace, '--ignore-not-found', '-o', 'json')
if (!$existingDatabaseSecret) {
    $fields = @{ MYSQL_DATABASE='tpFoyer17'; MYSQL_USER='foyer'; MYSQL_PASSWORD=(New-RandomHex); MYSQL_ROOT_PASSWORD=(New-RandomHex) }
    $data = @{}
    foreach ($key in $fields.Keys) { $data[$key] = [Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes($fields[$key])) }
    $mysqlSecret = @{ apiVersion='v1'; kind='Secret'; metadata=@{ name=$databaseSecretName; namespace=$namespace }; type='Opaque'; data=$data }
    try { Apply-Secret $mysqlSecret 'the generated MySQL Secret' }
    finally { Remove-Variable mysqlSecret, data, fields -ErrorAction SilentlyContinue }
} else {
    $existing = $existingDatabaseSecret | ConvertFrom-Json
    if ($existing.type -cne 'Opaque') { throw 'Existing MySQL Secret has the wrong type; refusing to replace it.' }
    foreach ($key in @('MYSQL_DATABASE','MYSQL_USER','MYSQL_PASSWORD','MYSQL_ROOT_PASSWORD')) {
        if (!$existing.data.$key) { throw "Existing MySQL Secret is missing $key; refusing to replace database credentials." }
    }
}
Remove-Variable existingDatabaseSecret -ErrorAction SilentlyContinue

$mysqlManifestPath = Join-Path $workspace 'k8s\eks\mysql.yaml'
$foyerManifestPath = Join-Path $workspace 'k8s\local\foyer.yaml'
foreach ($manifest in @($mysqlManifestPath, $foyerManifestPath)) { if (!(Test-Path -LiteralPath $manifest -PathType Leaf)) { throw "Required manifest not found: $manifest" } }
Invoke-Kubectl @('apply', '-n', $namespace, '-f', $mysqlManifestPath)
Invoke-Kubectl @('rollout', 'status', 'deployment/mysql', '-n', $namespace, '--timeout=6m')

$foyerManifest = Get-Content -LiteralPath $foyerManifestPath -Raw
if ($foyerManifest -match '(?im)^\s*type:\s*LoadBalancer\s*$') { throw 'foyer.yaml requests public LoadBalancer exposure.' }
$imageLine = '(?m)^(\s*image:\s*)(?:docker\.io/|index\.docker\.io/)?' + [regex]::Escape($repository) + '@sha256:[0-9a-f]{64}(\s*)$'
$matches = [regex]::Matches($foyerManifest, $imageLine)
if ($matches.Count -ne 1) { throw 'foyer.yaml must contain exactly one image line for DOCKERHUB_REPOSITORY.' }
$foyerManifest = ([regex]::new($imageLine)).Replace($foyerManifest, ('$1' + $image + '$2'), 1)
$foyerManifest | & $kubectl --kubeconfig $kubeconfig --context $context -n $namespace apply -f - | Out-Null
if ($LASTEXITCODE -ne 0) { throw 'Could not apply the digest-pinned Foyer manifest.' }
Invoke-Kubectl @('rollout', 'status', 'deployment/foyer', '-n', $namespace, '--timeout=6m') | Out-Null

$deployment = Invoke-Kubectl @('get', 'deployment', 'foyer', '-n', $namespace, '-o', 'json') | ConvertFrom-Json
$deploymentImage = [string]$deployment.spec.template.spec.containers[0].image
if ($deploymentImage -cne $image) { throw 'Foyer deployment does not use the verified repository digest.' }
$pods = (Invoke-Kubectl @('get', 'pods', '-n', $namespace, '-l', 'app=foyer', '-o', 'json') | ConvertFrom-Json).items
$readyPods = @($pods | Where-Object { !$_.metadata.deletionTimestamp -and $_.status.containerStatuses[0].ready })
if ($readyPods.Count -ne 1) { throw "Expected one Ready Foyer pod; found $($readyPods.Count)." }
$pod = $readyPods[0]
if ([string]$pod.status.containerStatuses[0].imageID -notmatch ('@' + [regex]::Escape($digest) + '$')) { throw 'Running Foyer pod image ID does not match the verified digest.' }
foreach ($service in @('mysql','foyer')) {
    if ((Invoke-Kubectl @('get', 'service', $service, '-n', $namespace, '-o', 'jsonpath={.spec.type}') | Select-Object -First 1).Trim() -cne 'ClusterIP') { throw "Service $service is not private ClusterIP." }
}

$frontendManifestPath = Join-Path $workspace 'k8s\eks\frontend.yaml'
$frontendManifest = Get-Content -LiteralPath $frontendManifestPath -Raw
$frontendImageLine = '(?m)^(\s*image:\s*)' + [regex]::Escape($repository) + ':frontend-candidate\s*$'
if ([regex]::Matches($frontendManifest, $frontendImageLine).Count -ne 1) {
    throw 'frontend.yaml must contain exactly one frontend-candidate image for DOCKERHUB_REPOSITORY.'
}
$frontendManifest = ([regex]::new($frontendImageLine)).Replace($frontendManifest, ('$1' + $frontendImage), 1)
$frontendManifest | & $kubectl --kubeconfig $kubeconfig --context $context -n $namespace apply -f -
if ($LASTEXITCODE -ne 0) { throw 'Could not apply the digest-pinned Angular frontend.' }
Invoke-Kubectl @('rollout', 'status', 'deployment/foyer-ui', '-n', $namespace, '--timeout=6m')
$frontendService = Invoke-Kubectl @('get', 'service', 'foyer-ui', '-n', $namespace, '-o', 'json') | ConvertFrom-Json
$frontendDeployment = Invoke-Kubectl @('get', 'deployment', 'foyer-ui', '-n', $namespace, '-o', 'json') | ConvertFrom-Json
if ($frontendService.spec.type -cne 'NodePort' -or @($frontendService.spec.ports).Count -ne 1 -or
    $frontendService.spec.ports[0].nodePort -ne 30080 -or $frontendService.spec.ports[0].protocol -cne 'TCP' -or
    $frontendDeployment.spec.template.spec.containers[0].image -cne $frontendImage) {
    throw 'The frontend does not use the verified image and expected TCP NodePort 30080.'
}
$publicIp = [string]($readyWorkers[0].status.addresses | Where-Object type -ceq 'ExternalIP' | Select-Object -First 1).address
if (!$publicIp) {
    $instanceId = ([string]$readyWorkers[0].spec.providerID -split '/')[-1]
    if ($instanceId -cnotmatch '^i-[0-9a-f]+$') { throw 'The worker has no valid EC2 instance identity.' }
    $publicIp = (& aws.exe ec2 describe-instances --instance-ids $instanceId --profile default --region us-east-1 --query 'Reservations[0].Instances[0].PublicIpAddress' --output text --no-cli-pager).Trim()
    if ($LASTEXITCODE -ne 0) { throw 'Could not resolve the active worker public IPv4 address.' }
}
$address = $null
if (![Net.IPAddress]::TryParse($publicIp, [ref]$address) -or $address.AddressFamily -ne [Net.Sockets.AddressFamily]::InterNetwork) {
    throw 'The worker has no public IPv4 address for NodePort access.'
}
$publicUrl = "http://${publicIp}:30080"
$frontendResponse = $null
for ($attempt = 0; $attempt -lt 12; $attempt++) {
    try {
        $frontendResponse = Invoke-WebRequest $publicUrl -UseBasicParsing -TimeoutSec 5
        break
    } catch { Start-Sleep -Seconds 3 }
}
if (!$frontendResponse -or $frontendResponse.StatusCode -ne 200 -or $frontendResponse.Content -notmatch 'Foyer Campus') {
    throw 'The Angular NodePort did not return HTTP 200 with the expected application.'
}
$publicApi = Invoke-WebRequest "$publicUrl/tpFoyer17/api/foyers/getAll" -UseBasicParsing -TimeoutSec 15
if ($publicApi.StatusCode -ne 200 -or $publicApi.Content.TrimStart() -notmatch '^\[') {
    throw 'The public Angular endpoint could not reach the internal Foyer API.'
}
Set-Content -LiteralPath (Join-Path $workspace 'target\foyer-public-url.txt') -Value $publicUrl -Encoding ascii
Write-Output "Public Angular URL: $publicUrl"
Write-Output "Verified frontend image: $frontendImage"
Write-Output 'Public frontend and proxied Foyer API returned HTTP 200.'

$listener = New-Object Net.Sockets.TcpListener([Net.IPAddress]::Loopback, $port)
try { $listener.Start() } catch { throw "Local verification port $port is already in use." } finally { $listener.Stop() }
$stdout = Join-Path ([IO.Path]::GetTempPath()) ([guid]::NewGuid().ToString() + '.out')
$stderr = Join-Path ([IO.Path]::GetTempPath()) ([guid]::NewGuid().ToString() + '.err')
$forwardArgs = '--kubeconfig "{0}" --context {1} -n {2} port-forward --address 127.0.0.1 service/foyer {3}:8082' -f $kubeconfig, $context, $namespace, $port
$forward = Start-Process -FilePath $kubectl -ArgumentList $forwardArgs -WindowStyle Hidden -PassThru -RedirectStandardOutput $stdout -RedirectStandardError $stderr
try {
    $baseUrl = "http://127.0.0.1:$port/tpFoyer17"
    $swagger = $null
    for ($attempt = 0; $attempt -lt 30 -and (!$swagger -or $swagger.StatusCode -ne 200); $attempt++) {
        if ($forward.HasExited) { throw 'kubectl port-forward exited before the smoke test.' }
        try { $swagger = Invoke-WebRequest "$baseUrl/swagger-ui/index.html" -UseBasicParsing -TimeoutSec 4 } catch { Start-Sleep -Seconds 1 }
    }
    if (!$swagger -or $swagger.StatusCode -ne 200) { throw 'Swagger did not return HTTP 200.' }
    $api = Invoke-WebRequest "$baseUrl/api/foyers/getAll" -UseBasicParsing -TimeoutSec 15
    if ($api.StatusCode -ne 200) { throw "Foyer API returned HTTP $($api.StatusCode), expected 200." }
    if ($api.Content.TrimStart() -notmatch '^\[') { throw 'The Foyer API did not return a JSON array.' }
    $rows = $api.Content | ConvertFrom-Json
    $services = Invoke-Kubectl @('get', 'deployments,services,pods', '-n', $namespace, '-o', 'wide')
    $services
    Write-Output "Verified image: $image"
    Write-Output "Foyer pod: $($pod.metadata.name) Ready."
    $rowCount = if ($null -eq $rows) { 0 } else { @($rows).Count }
    Write-Output "Smoke tests: Swagger HTTP $($swagger.StatusCode); Foyer API HTTP $($api.StatusCode); rows $rowCount."
} finally {
    if ($forward -and !$forward.HasExited) { Stop-Process -Id $forward.Id -Force }
    Remove-Item -LiteralPath $stdout, $stderr -Force -ErrorAction SilentlyContinue
}
