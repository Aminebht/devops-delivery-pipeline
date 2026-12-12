# Local demo

The demo runs the Java API and MySQL in Docker Compose. MySQL stays on the Compose network. The API is bound to localhost and runs as a non-root user.

## Run and verify

From the repository root, start Docker in Linux-container mode and run:

```sh
docker compose up --build --wait
docker compose exec -T api sh /app/smoke.sh
```

Expected smoke check output:

```text
PASS Application health
PASS Database-backed API read
PASS Prometheus metrics
```

The API read can return an empty JSON array. The schema is initialized when the service starts, so the read still verifies that MySQL is reachable. Browse [Swagger](http://localhost:8082/tpFoyer17/swagger-ui/index.html) or the [Prometheus metrics endpoint](http://localhost:8082/tpFoyer17/actuator/prometheus) to inspect the service.

The image build packages the API. The smoke script checks the running stack. The Jenkins pipeline runs the full Maven test suite, including database integration tests, before publishing.

## Troubleshoot and stop

- Check service state with `docker compose ps` and startup logs with `docker compose logs api mysql`.
- If port 8082 is in use, set `DEMO_PORT=18082` in a local `.env` file and rerun Compose. The smoke script runs inside the container and still uses port 8082.
- Run `docker compose down` to stop the demo. Add `--volumes` to delete its local MySQL data.
