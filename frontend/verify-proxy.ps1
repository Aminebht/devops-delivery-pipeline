param([string]$Image = 'foyer-ui-probe')

$ErrorActionPreference = 'Stop'
$tag = [guid]::NewGuid().ToString('N').Substring(0, 8)
$network = "foyer-ui-$tag"
$backend = "foyer-backend-$tag"
$frontend = "foyer-frontend-$tag"
$fixture = Join-Path $env:TEMP "foyer-backend-$tag.py"
$port = 18080
if (Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue) {
    throw "Local test port $port is already in use."
}

@'
from http.server import BaseHTTPRequestHandler, HTTPServer
class Handler(BaseHTTPRequestHandler):
    def handle_request(self):
        size = int(self.headers.get("Content-Length", "0"))
        body = self.rfile.read(size).decode()
        data = f"{self.command} {self.path} {body}".encode()
        self.send_response(200)
        self.send_header("Content-Type", "text/plain")
        self.send_header("Content-Length", str(len(data)))
        self.end_headers()
        self.wfile.write(data)
    do_GET = handle_request
    do_POST = handle_request
    do_PUT = handle_request
    do_DELETE = handle_request
HTTPServer(("0.0.0.0", 8082), Handler).serve_forever()
'@ | Set-Content -Encoding ascii $fixture

try {
    docker build -t $Image $PSScriptRoot
    if ($LASTEXITCODE -ne 0) { throw 'Docker build failed' }
    docker network create $network | Out-Null
    if ($LASTEXITCODE -ne 0) { throw 'Could not create the isolated test network' }
    docker run -d --name $backend --network $network --network-alias foyer -v "${fixture}:/backend.py:ro" python:3.12-alpine python /backend.py | Out-Null
    if ($LASTEXITCODE -ne 0) { throw 'Could not start the isolated backend fixture' }
    docker run -d --name $frontend --network $network -p "127.0.0.1:${port}:8080" --user 101 --read-only --tmpfs /tmp:rw,noexec,nosuid,size=16m $Image | Out-Null
    if ($LASTEXITCODE -ne 0) { throw 'Could not start the frontend container' }
    Start-Sleep -Seconds 2

    $root = Invoke-WebRequest -Uri "http://127.0.0.1:${port}/"
    if ($root.StatusCode -ne 200 -or $root.Content -notmatch 'Foyer Campus') { throw 'SPA root check failed' }
    $get = Invoke-WebRequest -Uri "http://127.0.0.1:${port}/tpFoyer17/api/foyers/getAll?probe=1"
    if ($get.Content -ne 'GET /tpFoyer17/api/foyers/getAll?probe=1 ') { throw 'GET URI/query forwarding check failed' }
    foreach ($method in @('POST', 'PUT', 'DELETE')) {
        $response = Invoke-WebRequest -Method $method -ContentType 'text/plain' -Body 'probe-body' -Uri "http://127.0.0.1:${port}/tpFoyer17/api/foyers/probe?id=2"
        if ($response.Content -ne "$method /tpFoyer17/api/foyers/probe?id=2 probe-body") { throw "$method URI/body forwarding check failed" }
    }

    foreach ($path in @('/tpFoyer17/swagger-ui/index.html', '/tpFoyer17/actuator/health', '/tpFoyer17/api/foyersExtra/test')) {
        try {
            $null = Invoke-WebRequest -Uri "http://127.0.0.1:${port}$path"
            throw "Expected 404 for $path"
        } catch {
            if ($_.Exception.Response.StatusCode.value__ -ne 404) { throw }
        }
    }
    'PASS: SPA, API URI/query and body forwarding, fail-closed paths; runtime uses UID 101, read-only root, tmpfs /tmp'
} finally {
    docker rm -f $frontend $backend 2>$null | Out-Null
    docker network rm $network 2>$null | Out-Null
    Remove-Item -LiteralPath $fixture -Force -ErrorAction SilentlyContinue
}
