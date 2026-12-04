param(
    [Parameter(Mandatory = $true)]
    [ValidateSet('VerifyAws', 'Terraform', 'Kubeconfig')]
    [string]$Action
)

$ErrorActionPreference = 'Stop'
$region = 'us-east-1'
$clusterName = 'foyer-eks'
$nodeGroupName = 'foyer-eks-nodes'
$privateRoot = Join-Path ([Environment]::GetFolderPath('LocalApplicationData')) 'Foyer-Terraform'
$stateDir = Join-Path $privateRoot 'eks-live'
$inputsPath = Join-Path $privateRoot 'terraform.tfvars.json'
$statePath = Join-Path $stateDir 'terraform.tfstate'
$planPath = Join-Path $stateDir 'foyer-eks.tfplan'
$kubeconfigPath = Join-Path $privateRoot 'kubeconfig'
$tfDataDir = Join-Path $privateRoot 'providers'
$credentialsPath = Join-Path ([Environment]::GetFolderPath('UserProfile')) '.aws\credentials'

function Set-AwsEnvironment {
    Get-ChildItem Env: | Where-Object { $_.Name -like 'AWS_ENDPOINT_URL*' } | ForEach-Object { Remove-Item -LiteralPath "Env:$($_.Name)" -ErrorAction SilentlyContinue }
    foreach ($name in @('AWS_ACCESS_KEY_ID', 'AWS_SECRET_ACCESS_KEY', 'AWS_SESSION_TOKEN', 'AWS_SECURITY_TOKEN', 'AWS_PROFILE', 'AWS_DEFAULT_PROFILE', 'AWS_WEB_IDENTITY_TOKEN_FILE', 'AWS_ROLE_ARN', 'AWS_CONTAINER_CREDENTIALS_RELATIVE_URI', 'AWS_CONTAINER_CREDENTIALS_FULL_URI')) {
        Remove-Item -LiteralPath "Env:$name" -ErrorAction SilentlyContinue
    }
    if (-not (Test-Path -LiteralPath $credentialsPath -PathType Leaf)) { throw 'The private AWS credentials file is missing.' }
    $env:AWS_SHARED_CREDENTIALS_FILE = $credentialsPath
    $env:AWS_CONFIG_FILE = Join-Path (Split-Path $credentialsPath -Parent) 'config'
    $env:AWS_PROFILE = 'default'
    $env:AWS_DEFAULT_REGION = $region
    $env:AWS_EC2_METADATA_DISABLED = 'true'
}

function Get-ExecutablePath([string]$Name, [string]$Fallback) {
    $command = Get-Command $Name -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($command) { return $command.Source }
    if (Test-Path -LiteralPath $Fallback -PathType Leaf) { return $Fallback }
    throw "$Name is not installed at its standard path or on PATH."
}

$aws = Get-ExecutablePath 'aws' (Join-Path $env:ProgramFiles 'Amazon\AWSCLIV2\aws.exe')

function Invoke-AwsJson([string[]]$Arguments) {
    $output = & $aws @Arguments --profile default --region $region --output json --no-cli-pager --cli-connect-timeout 8 --cli-read-timeout 15 2>$null
    if ($LASTEXITCODE -ne 0) { throw "AWS $($Arguments[0]) failed; check the private profile and lab session." }
    try { return ($output -join "`n") | ConvertFrom-Json }
    catch { throw "AWS $($Arguments[0]) returned an invalid response." }
}

function Assert-LabIdentity {
    $identity = Invoke-AwsJson @('sts', 'get-caller-identity')
    if ([string]$identity.Arn -notmatch ':assumed-role/voclabs/') { throw 'The AWS profile is not an active voclabs session.' }
}

function Get-Inputs {
    if (-not (Test-Path -LiteralPath $inputsPath -PathType Leaf)) { throw 'The private Terraform inputs file is missing.' }
    try { $vars = Get-Content -LiteralPath $inputsPath -Raw | ConvertFrom-Json }
    catch { throw 'The private Terraform inputs file is invalid JSON.' }
    if ($vars.aws_region -ne $region -or $vars.kubernetes_version -ne '1.36' -or $vars.cluster_name -and $vars.cluster_name -ne $clusterName) {
        throw 'Terraform inputs do not match the approved region, cluster, or Kubernetes version.'
    }
    if ([string]$vars.operator_cidr -notmatch '^((25[0-5]|2[0-4]\d|1\d\d|[1-9]?\d)(\.(25[0-5]|2[0-4]\d|1\d\d|[1-9]?\d)){3})/32$') {
        throw 'The approved operator allowlist must contain one IPv4 /32 address.'
    }
    return $vars
}

function Get-OperatorCidr {
    try { $ip = ([string](Invoke-RestMethod -Uri 'https://checkip.amazonaws.com/' -TimeoutSec 12)).Trim() }
    catch { throw 'Could not verify the current public operator address.' }
    if ($ip -notmatch '^((25[0-5]|2[0-4]\d|1\d\d|[1-9]?\d)(\.(25[0-5]|2[0-4]\d|1\d\d|[1-9]?\d)){3})$') { throw 'The public operator address check returned invalid data.' }
    return "$ip/32"
}

# The EKS API only accepts the operator's public /32. Follow the address of the machine running the pipeline
# so a new network (home, school, hotspot) does not require editing the private inputs by hand.
function Sync-OperatorCidr {
    $current = Get-OperatorCidr
    if ($current -ceq $script:vars.operator_cidr) { return }
    $script:vars.operator_cidr = $current
    [IO.File]::WriteAllText($inputsPath, ($script:vars | ConvertTo-Json -Depth 5), (New-Object Text.UTF8Encoding $false))
    Write-Output 'Updated the private operator allowlist to the current public address.'
}

# True when the only planned change is the EKS endpoint allowlist moving to $Cidr on the existing cluster.
function Test-AllowlistOnlyUpdate($Plan, [string]$Cidr) {
    if ($Cidr -notmatch '^((25[0-5]|2[0-4]\d|1\d\d|[1-9]?\d)(\.(25[0-5]|2[0-4]\d|1\d\d|[1-9]?\d)){3})/32$') { return $false }
    $changes = @($Plan.resource_changes | Where-Object { $_.mode -eq 'managed' -and ($_.change.actions -join ',') -ne 'no-op' })
    if ($changes.Count -ne 1 -or $changes[0].address -cne 'aws_eks_cluster.foyer' -or ($changes[0].change.actions -join ',') -cne 'update') { return $false }
    $before = $changes[0].change.before | ConvertTo-Json -Depth 30 -Compress | ConvertFrom-Json
    $after = $changes[0].change.after | ConvertTo-Json -Depth 30 -Compress | ConvertFrom-Json
    if ((@($after.vpc_config[0].public_access_cidrs) -join ',') -cne $Cidr) { return $false }
    $before.vpc_config[0].public_access_cidrs = $null
    $after.vpc_config[0].public_access_cidrs = $null
    return (($before | ConvertTo-Json -Depth 30 -Compress) -ceq ($after | ConvertTo-Json -Depth 30 -Compress))
}

function Redact-Line {
    process {
        $line = [string]$_ -replace '(?<!\d)\d{12}(?!\d)', '[account]' -replace '\b(?:\d{1,3}\.){3}\d{1,3}(?:/\d{1,2})?\b', '[ip]' -replace 'voclabs', '[role]' -replace 'arn:aws:[^\s"'']+', '[arn]'
        if ($script:vars) {
            foreach ($value in @($script:vars.cluster_role_name, $script:vars.node_role_name) + @($script:vars.subnet_ids)) {
                if ($value) { $line = $line.Replace([string]$value, '[lab input]') }
            }
        }
        Write-Output $line
    }
}

function Invoke-Terraform([string[]]$Arguments, [int[]]$AcceptedExitCodes = @(0)) {
    & $script:terraform "-chdir=$script:stateDir" @Arguments 2>&1 | Redact-Line | ForEach-Object { Write-Host $_ }
    $code = $LASTEXITCODE
    if ($code -notin $AcceptedExitCodes) { throw "Terraform $($Arguments[0]) failed with exit code $code." }
    return $code
}

function Assert-FrontendNodePortRule($Plan) {
    $rules = @($Plan.resource_changes | Where-Object { $_.address -ceq 'aws_vpc_security_group_ingress_rule.frontend_nodeport' })
    if ($rules.Count -ne 1 -or ($rules[0].change.actions -join ',') -cne 'create') {
        throw 'Expected only creation of the public frontend NodePort rule.'
    }
    $rule = $rules[0].change.after
    if ($rule.cidr_ipv4 -cne '0.0.0.0/0' -or $rule.ip_protocol -cne 'tcp' -or
        $rule.from_port -ne 30080 -or $rule.to_port -ne 30080 -or
        $rule.cidr_ipv6 -or $rule.referenced_security_group_id -or $rule.prefix_list_id) {
        throw 'The public frontend rule must allow only IPv4 TCP port 30080.'
    }
    $cluster = $Plan.resource_changes | Where-Object { $_.address -ceq 'aws_eks_cluster.foyer' }
    $group = $cluster.change.after.vpc_config[0].cluster_security_group_id
    if ($group) {
        if ($rule.security_group_id -cne $group) { throw 'The NodePort rule targets a different security group.' }
    } else {
        $config = $Plan.configuration.root_module.resources | Where-Object { $_.address -ceq 'aws_vpc_security_group_ingress_rule.frontend_nodeport' }
        if (($cluster.change.actions -join ',') -cne 'create' -or
            !$rules[0].change.after_unknown.security_group_id -or
            'aws_eks_cluster.foyer' -cnotin @($config.expressions.security_group_id.references)) {
            throw 'The NodePort rule must reference the approved EKS cluster security group.'
        }
    }
}

Set-AwsEnvironment

switch ($Action) {
    'VerifyAws' {
        Assert-LabIdentity
        Write-Output 'Verified the default AWS profile uses an active voclabs session.'
    }
    'Terraform' {
        $script:terraform = Get-ExecutablePath 'terraform' 'D:\Tools\Terraform\terraform.exe'
        $script:vars = Get-Inputs
        Sync-OperatorCidr
        Assert-LabIdentity
        if (-not (Test-Path -LiteralPath $statePath -PathType Leaf)) { throw 'The existing private Terraform state file is missing; refusing to initialize a new state.' }
        $sourceDir = Join-Path $env:WORKSPACE 'terraform'
        if (-not $env:WORKSPACE -or -not (Test-Path -LiteralPath $sourceDir -PathType Container)) { throw 'The checked-out workspace Terraform directory is missing.' }
        if (-not (Test-Path -LiteralPath $stateDir -PathType Container)) { throw 'The private Terraform state directory is missing.' }
        $configFiles = @('main.tf', 'outputs.tf', 'variables.tf', 'versions.tf', '.terraform.lock.hcl')
        $configPaths = @($configFiles | ForEach-Object { "terraform/$_" })
        & git -C $env:WORKSPACE diff --quiet HEAD -- @configPaths
        if ($LASTEXITCODE -ne 0) { throw 'The workspace Terraform configuration differs from the checked-out commit.' }
        foreach ($file in $configFiles) {
            $source = Join-Path $sourceDir $file
            if (-not (Test-Path -LiteralPath $source -PathType Leaf)) { throw "Tracked Terraform configuration is missing: $file" }
            $tracked = & git -C $env:WORKSPACE ls-files --error-unmatch -- "terraform/$file" 2>$null
            if ($LASTEXITCODE -ne 0 -or -not $tracked) { throw "Terraform configuration is not tracked: $file" }
            Copy-Item -LiteralPath $source -Destination $stateDir -Force
        }
        $env:TF_DATA_DIR = $tfDataDir
        $env:TF_IN_AUTOMATION = '1'
        Invoke-Terraform @('init', '-input=false', '-no-color', '-lockfile=readonly', '-lock-timeout=5m') | Out-Null
        Invoke-Terraform @('validate', '-no-color') | Out-Null

        $cloudClusters = @((Invoke-AwsJson @('eks', 'list-clusters')).clusters)
        $stateList = & $terraform "-chdir=$stateDir" state list 2>$null
        if ($LASTEXITCODE -ne 0) { throw 'Could not inspect the existing Terraform state.' }
        $clusterInState = @($stateList) -contains 'aws_eks_cluster.foyer'
        if ($clusterName -in $cloudClusters -and -not $clusterInState) { throw 'The cluster exists outside the existing Terraform state; refusing to create or import resources automatically.' }

        $planResult = Invoke-Terraform @('plan', '-input=false', '-no-color', '-lock-timeout=5m', '-detailed-exitcode', "-var-file=$inputsPath", "-out=$planPath") @(0, 2)
        $planJson = & $terraform "-chdir=$stateDir" show -json $planPath 2>$null
        if ($LASTEXITCODE -ne 0) { throw 'Could not inspect the saved Terraform plan.' }
        try { $plan = ($planJson -join "`n") | ConvertFrom-Json } catch { throw 'The saved Terraform plan is invalid.' }
        $changes = @($plan.resource_changes | Where-Object { $_.mode -eq 'managed' -and ($_.change.actions -join ',') -ne 'no-op' })
        $creates = @($changes | Where-Object { ($_.change.actions -join ',') -eq 'create' })
        if ($planResult -eq 0) {
            if ($changes.Count -ne 0) { throw 'Terraform reported a no-op but the plan contains managed resource changes.' }
            Write-Output 'Terraform plan is a no-op; the existing cluster and node group are unchanged.'
            break
        }
        if ($cloudClusters -contains $clusterName -and (Test-AllowlistOnlyUpdate $plan $script:vars.operator_cidr)) {
            Invoke-Terraform @('apply', '-input=false', '-no-color', '-lock-timeout=5m', $planPath) | Out-Null
            Write-Output 'Updated the EKS API endpoint allowlist to the current operator address.'
            break
        }
        Assert-FrontendNodePortRule $plan
        if ($cloudClusters -contains $clusterName -and $changes.Count -eq 1 -and $creates.Count -eq 1) {
            Invoke-Terraform @('apply', '-input=false', '-no-color', '-lock-timeout=5m', $planPath) | Out-Null
            Write-Output 'Applied the public frontend TCP 30080 rule to the existing EKS security group.'
            break
        }
        $expectedAddresses = @('aws_eks_cluster.foyer', 'aws_eks_node_group.foyer', 'aws_vpc_security_group_ingress_rule.frontend_nodeport')
        if ($cloudClusters -contains $clusterName -or $changes.Count -ne 3 -or $creates.Count -ne 3 -or (Compare-Object $expectedAddresses @($creates | ForEach-Object { $_.address }))) {
            throw 'The plan is not limited to creating the approved cluster, node group, and NodePort rule; apply was refused.'
        }
        $cluster = ($creates | Where-Object type -eq 'aws_eks_cluster').change.after
        $nodes = ($creates | Where-Object type -eq 'aws_eks_node_group').change.after
        if ($cluster.name -ne $clusterName -or $cluster.version -ne $script:vars.kubernetes_version -or !$cluster.vpc_config[0].endpoint_private_access -or
            !$cluster.vpc_config[0].endpoint_public_access -or $cluster.vpc_config[0].public_access_cidrs[0] -ne $script:vars.operator_cidr -or
            $nodes.node_group_name -ne $nodeGroupName -or $nodes.scaling_config[0].desired_size -ne 1 -or $nodes.instance_types[0] -ne 't3.medium') {
            throw 'The saved plan differs from the approved cluster, endpoint allowlist, or node group settings.'
        }
        if ($env:EKS_APPROVE_CREATE -cne 'true') { throw 'The approved create plan is saved privately; set EKS_APPROVE_CREATE=true only after explicit review.' }
        Invoke-Terraform @('apply', '-input=false', '-no-color', '-lock-timeout=5m', $planPath) | Out-Null
        Write-Output 'Applied the approved EKS creation plan.'
    }
    'Kubeconfig' {
        $env:PATH = (Split-Path $aws -Parent) + ';' + $env:PATH
        $script:kubectl = Get-ExecutablePath 'kubectl' (Join-Path $env:ProgramFiles 'Docker\Docker\resources\bin\kubectl.exe')
        Assert-LabIdentity
        $cluster = (Invoke-AwsJson @('eks', 'describe-cluster', '--name', $clusterName)).cluster
        $group = (Invoke-AwsJson @('eks', 'describe-nodegroup', '--cluster-name', $clusterName, '--nodegroup-name', $nodeGroupName)).nodegroup
        if ($cluster.status -ne 'ACTIVE' -or $group.status -ne 'ACTIVE' -or $group.scalingConfig.desiredSize -ne 1) { throw 'The approved EKS cluster and single-worker node group are not active.' }
        if (-not (Test-Path -LiteralPath $privateRoot -PathType Container)) { New-Item -ItemType Directory -Path $privateRoot | Out-Null }
        & $aws eks update-kubeconfig --name $clusterName --alias foyer-eks --profile default --region $region --kubeconfig $kubeconfigPath --no-cli-pager 2>$null | Redact-Line
        if ($LASTEXITCODE -ne 0 -or -not (Test-Path -LiteralPath $kubeconfigPath -PathType Leaf)) { throw 'Could not update the private EKS kubeconfig.' }
        $server = & $kubectl --kubeconfig $kubeconfigPath --context foyer-eks config view --minify -o 'jsonpath={.clusters[0].cluster.server}' 2>$null
        if ($LASTEXITCODE -ne 0 -or $server -ne $cluster.endpoint) { throw 'The private kubeconfig does not target the active EKS cluster.' }
        $nodesJson = & $kubectl --kubeconfig $kubeconfigPath --context foyer-eks get nodes -o json 2>$null
        if ($LASTEXITCODE -ne 0) { throw 'Could not verify a Ready EKS worker.' }
        try { $nodes = ($nodesJson -join "`n") | ConvertFrom-Json } catch { throw 'kubectl returned invalid node data.' }
        $ready = @($nodes.items | Where-Object { $_.status.conditions | Where-Object { $_.type -eq 'Ready' -and $_.status -eq 'True' } })
        if ($ready.Count -ne 1) { throw 'Expected exactly one Ready EKS worker.' }
        Write-Output 'Verified the private kubeconfig, active EKS node group, and one Ready worker.'
    }
}
