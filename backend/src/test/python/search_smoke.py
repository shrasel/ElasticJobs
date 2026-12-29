#!/usr/bin/env python3
"""Smoke-test an already running backend populated with the sample jobs.

Usage: python3 src/test/python/search_smoke.py http://localhost:8090 [--opensearch|--elasticsearch|--elasticsearch-basic]
"""
import json
import sys
from urllib.request import Request, urlopen

origin = (sys.argv[1] if len(sys.argv) > 1 else "http://localhost:8090").rstrip("/")
base = origin + "/api/v1/jobs"


def request(path, body=None):
    data = None if body is None else json.dumps(body).encode()
    req = Request(base + path, data=data, headers={"Content-Type": "application/json"})
    with urlopen(req, timeout=20) as response:
        return json.load(response)


with urlopen(origin + "/api/v1/search-engine", timeout=20) as response:
    engine = json.load(response)
assert engine["connected"] and engine["version"] and engine["features"], engine
expected = "Elasticsearch" if any(flag in sys.argv for flag in ("--elasticsearch", "--elasticsearch-basic")) else "OpenSearch" if "--opensearch" in sys.argv else None
assert not expected or engine["name"] == expected, engine
print(f"{engine['name']} {engine['version']}: connected")

modes = ("KEYWORD", "SEMANTIC") if "--elasticsearch-basic" in sys.argv else ("KEYWORD", "SEMANTIC", "HYBRID")
for mode in modes:
    result = request("/search", {"query": "java", "search_mode": mode, "size": 5})
    assert result["jobs"], f"{mode} search returned no jobs"
    assert result["search_mode_used"] == mode, result
    assert "workplace_types" in result["facets"], result
    print(f"{mode}: {len(result['jobs'])} jobs")

result = request("/search", {"query": "", "filters": {"workplace_types": ["REMOTE"], "min_salary": 100000}})
assert result["jobs"] and all(j["workplace_type"] == "REMOTE" and j["salary"]["min"] >= 100000 for j in result["jobs"]), result
assert request("/autocomplete?q=software")["count"] > 0
similar = request("/job-008/similar?limit=3")["similar_jobs"]
assert similar and all(job["id"] != "job-008" for job in similar)
assert request("/match-resume-text?limit=3&min_salary=100000", {"text": "java backend engineer"})["matches_count"] > 0
print("Filters, facets, autocomplete, similar jobs, and resume matching: OK")
