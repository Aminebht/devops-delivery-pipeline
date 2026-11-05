$ErrorActionPreference = 'Stop'
$infra = Join-Path (Split-Path $PSScriptRoot -Parent) 'eks-infra.ps1'
$tokens = $null
$errors = $null
$ast = [Management.Automation.Language.Parser]::ParseFile($infra, [ref]$tokens, [ref]$errors)
if ($errors.Count) { throw 'The EKS infrastructure script has syntax errors.' }
$function = $ast.Find({ param($node)
    $node -is [Management.Automation.Language.FunctionDefinitionAst] -and $node.Name -ceq 'Assert-FrontendNodePortRule'
}, $true)
if (!$function) { throw 'The frontend plan validator is missing.' }
. ([scriptblock]::Create($function.Extent.Text))

function New-TestPlan {
    @{
        resource_changes = @(
            @{address='aws_vpc_security_group_ingress_rule.frontend_nodeport'; change=@{
                actions=@('create')
                after=@{cidr_ipv4='0.0.0.0/0';ip_protocol='tcp';from_port=30080;to_port=30080;security_group_id='sg-expected'}
                after_unknown=@{}
            }},
            @{address='aws_eks_cluster.foyer';change=@{
                actions=@('no-op');after=@{vpc_config=@(@{cluster_security_group_id='sg-expected'})}
            }}
        )
        configuration=@{root_module=@{resources=@(
            @{address='aws_vpc_security_group_ingress_rule.frontend_nodeport';expressions=@{security_group_id=@{references=@('aws_eks_cluster.foyer')}}}
        )}}
    }
}

function Assert-Rejected($Plan, [string]$Reason) {
    $rejected = $false
    try { Assert-FrontendNodePortRule $Plan } catch { $rejected = $true }
    if (!$rejected) { throw "The validator accepted $Reason." }
}

Assert-FrontendNodePortRule (New-TestPlan)
$plan = New-TestPlan
$plan.resource_changes[1].change.actions = @('create')
$plan.resource_changes[1].change.after.vpc_config[0].cluster_security_group_id = $null
$plan.resource_changes[0].change.after.security_group_id = $null
$plan.resource_changes[0].change.after_unknown.security_group_id = $true
Assert-FrontendNodePortRule $plan

foreach ($actions in @('update','delete','delete,create')) {
    $plan = New-TestPlan
    $plan.resource_changes[0].change.actions = $actions.Split(',')
    Assert-Rejected $plan "$actions of the NodePort rule"
}
foreach ($field in @('from_port','to_port')) {
    $plan = New-TestPlan
    $plan.resource_changes[0].change.after[$field] = 22
    Assert-Rejected $plan "an unexpected $field"
}
$plan = New-TestPlan
$plan.resource_changes[0].change.after.security_group_id = 'sg-other'
Assert-Rejected $plan 'a different security group'
$plan = New-TestPlan
$plan.resource_changes[0].change.after.ip_protocol = '-1'
Assert-Rejected $plan 'all IP protocols'
$plan = New-TestPlan
$plan.resource_changes[0].change.after.cidr_ipv6 = '::/0'
Assert-Rejected $plan 'an additional IPv6 range'
$plan = New-TestPlan
$plan.resource_changes[1].change.after.vpc_config[0].cluster_security_group_id = $null
$plan.resource_changes[0].change.after_unknown.security_group_id = $true
Assert-Rejected $plan 'an unknown security group on an existing cluster'
Write-Output 'NodePort plan checks passed for existing/new clusters and rejected unsafe changes.'
