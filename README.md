# Relay Distributed

Model retries and quarantine decisions for background processing pipelines. This independent portfolio application uses synthetic records.

## Run locally

Use Python 3.11 or later. All Python imports are local modules or standard library modules.

~~~sh
python checks.py
python service.py
~~~

Open http://127.0.0.1:8080 and select **Analyze and save**. Enter attempt counts and elapsed seconds since the last attempt. The policy caps retries at five attempts.
The baseline metric is 2. Change the first record using {"attempts": 5}
and run again. The expected metric is 1. Restore either run from history to inspect the difference.

Use JDK 17+ to replay the sample with **java Replay.java example.json**. Identical bytes reuse the same request key.

## Container

~~~sh
docker build -t scenario-lab .
docker run --rm -p 127.0.0.1:8080:8080 -v scenario-data:/data scenario-lab
~~~

## Architecture and API

The dashboard sends a JSON array to POST /api/runs. The service validates every field against
scenario.json, computes a report in engine.py and saves input and result in one SQLite transaction.
Use a unique Idempotency-Key header for each new operation. Replaying the same key and input
returns the original run. A conflicting input returns 409.

~~~sh
curl -H "Content-Type: application/json" -H "Idempotency-Key: example-001" --data-binary @example.json http://127.0.0.1:8080/api/runs
~~~

GET /api/scenario provides the input contract. GET /api/runs returns the latest 20 runs with UTC timestamps.
GET /health is the process probe. Invalid input returns 400, oversized payloads 413 and unsupported media 415.

## Engineering decisions

**How would you prevent synchronized retries?** The simulator uses deterministic delays so each run is reproducible. A deployed worker could add random jitter and persist its next eligible time.

The tests cover baseline and changed inputs, concurrent retries, persistence, invalid payloads, foreign origins and static paths.
CI runs the tests, checks the JavaScript, builds the Docker image and probes its health.

## Operating limits

Use synthetic data on a trusted computer. The API is single-user and has no account system.
Keep the port on loopback. Each run accepts up to 100 rows or 128 KiB. Back up the data directory
with the service stopped. For shared deployment add authentication, TLS, retention controls and a managed database.
