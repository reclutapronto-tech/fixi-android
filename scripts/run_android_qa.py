#!/usr/bin/env python3
"""Run the existing isolated GitHub QA workflows and collect actual test evidence.

Requires Python 3.10+ and an authenticated GitHub CLI. Never commits, pushes,
installs on a phone, or deploys. Only the selected published ref is tested.
"""
import argparse
import datetime as dt
import json
from pathlib import Path
import subprocess
import sys
import time
import xml.etree.ElementTree as ET

REPO = "serviciosdigitalesmx/fixi-android"
WORKFLOWS = ("android-ci.yml", "integration-tests.yml")
REPORTS = ("android-unit-test-report", "android-lint-report", "integration-test-reports")


def gh(*args):
    result = subprocess.run(["gh", *map(str, args)], capture_output=True, text=True, timeout=120)
    if result.returncode:
        # Do not echo arbitrary command output: keep credentials and raw API bodies out of reports.
        raise RuntimeError(f"GitHub CLI failed ({result.returncode}); command: gh {args[0]}")
    return result.stdout.strip()


def inspect(run_id):
    return json.loads(gh("run", "view", run_id, "-R", REPO, "--json",
                         "databaseId,name,headSha,headBranch,event,status,conclusion,url,jobs"))


def results(folder):
    cases, issues, parse_errors = {}, [], []
    lint_found = False
    for path in folder.rglob("*.xml"):
        try:
            root = ET.parse(path).getroot()
            for case in root.iter("testcase"):
                kind = "instrumented" if "integration-test-reports" in path.parts else "unit"
                key = (kind, case.get("classname", ""), case.get("name", ""))
                status = "failed" if case.find("failure") is not None or case.find("error") is not None else (
                    "skipped" if case.find("skipped") is not None else "passed")
                # Connected-test artifacts may include the same case in several XML copies.
                previous = cases.get(key)
                if previous is None or status == "failed":
                    cases[key] = {"kind": kind, "class": key[1], "name": key[2], "status": status}
            if root.tag == "issues":
                lint_found = True
                issues.extend({"id": i.get("id"), "severity": i.get("severity")}
                              for i in root.findall("issue"))
        except (ET.ParseError, OSError):
            parse_errors.append(str(path.relative_to(folder)))
    backend = []
    for path in folder.rglob("*.trx"):
        try:
            for case in ET.parse(path).getroot().iter():
                if case.tag.split("}")[-1] == "UnitTestResult":
                    backend.append({"name": case.get("testName"), "outcome": case.get("outcome")})
        except (ET.ParseError, OSError):
            parse_errors.append(str(path.relative_to(folder)))
    operations = []
    for path in folder.rglob("qa-operations.jsonl"):
        for line in path.read_text(encoding="utf-8").splitlines():
            try:
                row = json.loads(line)
                verified = any(c["kind"] == "instrumented" and c["name"] == row["scenario"] and c["status"] == "passed" for c in cases.values())
                operations.append({"operation": row["operation"], "scenario": row["scenario"],
                                   "verification": "passed" if verified else "observed_in_unapproved_scenario"})
            except (ValueError, KeyError):
                parse_errors.append(str(path.relative_to(folder)))
    return {"android_cases": list(cases.values()), "backend_cases": backend, "operations": operations,
            "lint_issues": issues, "lint_report_found": lint_found, "unreadable_reports": parse_errors}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--ref", default="main", help="Published branch/tag/commit; local changes are not uploaded")
    parser.add_argument("--runs", nargs=2, type=int, help="Resume the two existing QA runs without launching duplicates")
    parser.add_argument("--timeout-minutes", type=int, default=65)
    parser.add_argument("--output", type=Path)
    args = parser.parse_args()
    if not 1 <= args.timeout_minutes <= 120:
        parser.error("timeout-minutes must be between 1 and 120")
    destination = args.output or Path("artifacts") / ("qa-" + dt.datetime.now(dt.timezone.utc).strftime("%Y%m%d-%H%M%SZ"))
    destination.mkdir(parents=True, exist_ok=False)
    run_ids = args.runs
    if not run_ids:
        expected_sha = gh("api", f"repos/{REPO}/commits/{args.ref}", "--jq", ".sha")
        print(f"Testing published ref {args.ref} at {expected_sha}; local changes are excluded.", flush=True)
        run_ids = []
        for workflow in WORKFLOWS:
            url = gh("workflow", "run", workflow, "-R", REPO, "--ref", args.ref)
            try:
                run_ids.append(int(url.rstrip("/").split("/")[-1]))
            except ValueError as error:
                raise RuntimeError("GitHub did not return a run URL; inspect Actions before retrying to avoid duplicates") from error
    else:
        expected_sha = inspect(run_ids[0])["headSha"]
    (destination / "run-ids.json").write_text(json.dumps(run_ids), encoding="utf-8")
    deadline = time.monotonic() + args.timeout_minutes * 60
    previous = None
    while True:
        runs = [inspect(run_id) for run_id in run_ids]
        if any(run["headSha"] != expected_sha for run in runs):
            raise RuntimeError("The runs have different commits; refusing to combine evidence")
        if {r["name"] for r in runs} != {"Android CI", "RepairShop Integration and Android Emulator"}:
            raise RuntimeError("Expected one Android CI run and one integration/emulator run")
        (destination / "runs.json").write_text(json.dumps(runs, indent=2), encoding="utf-8")
        state = [(r["name"], r["status"], r["conclusion"]) for r in runs]
        if state != previous:
            print(json.dumps(state), flush=True)
            previous = state
        if all(r["status"] == "completed" for r in runs):
            break
        if time.monotonic() >= deadline:
            raise TimeoutError(f"QA still running; resume with --runs {' '.join(map(str, run_ids))}. No run was cancelled.")
        time.sleep(20)
    missing = []
    for run in runs:
        artifacts = json.loads(gh("api", f"repos/{REPO}/actions/runs/{run['databaseId']}/artifacts"))["artifacts"]
        expected = REPORTS[:2] if run["name"] == "Android CI" else REPORTS[2:]
        for name in expected:
            if not any(a["name"] == name and not a["expired"] for a in artifacts):
                missing.append(name)
                continue
            gh("run", "download", run["databaseId"], "-R", REPO, "-n", name,
               "-D", destination / name)
    evidence = results(destination)
    evidence.update(commit=expected_sha, runs=runs, missing_artifacts=missing)
    (destination / "summary.json").write_text(json.dumps(evidence, indent=2), encoding="utf-8")
    android = evidence["android_cases"]
    backend = evidence["backend_cases"]
    missing_results = []
    for kind in ("unit", "instrumented"):
        if not any(c["kind"] == kind for c in android):
            missing_results.append(kind)
    if not evidence["lint_report_found"]:
        missing_results.append("lint XML")
    if not backend:
        missing_results.append("backend TRX")
    evidence["missing_results"] = missing_results
    (destination / "summary.json").write_text(json.dumps(evidence, indent=2), encoding="utf-8")
    lines = ["# Fixi Android — QA automático", "", f"Commit probado: `{expected_sha}`", "",
             "Solo se prueba el código publicado. No se instalaron APK ni se ejecutaron escrituras en producción.", ""]
    lines += [f"- [{r['name']}]({r['url']}): **{r['conclusion']}**" for r in runs]
    lines += ["", f"Android (unitarias + instrumentadas encontradas): {sum(c['status']=='passed' for c in android)} aprobadas, "
              f"{sum(c['status']=='failed' for c in android)} fallidas, {sum(c['status']=='skipped' for c in android)} omitidas.",
              f"Backend: {sum(c['outcome']=='Passed' for c in backend)} aprobadas de {len(backend)} resultados encontrados.",
              f"Lint: {len(evidence['lint_issues'])} incidencias.",
              f"Artefactos ausentes: {', '.join(missing) or 'ninguno'}.", "",
              f"Resultados ausentes: {', '.join(missing_results) or 'ninguno'}.", "",
              "Cobertura porcentual no medida. Una captura es evidencia visual, no una comparación automática de diseño.",
              "La aprobación de este recorrido no demuestra todos los módulos, todos los roles ni comportamiento en Redmi físico."]
    lines += ["", "## Casos Android"] + [f"- {c['kind']} / {c['status']}: `{c['class']}.{c['name']}`" for c in android]
    lines += ["", "## Operaciones observadas en UI"] + [f"- {c['verification']}: `{c['operation']}` ({c['scenario']})" for c in evidence["operations"]]
    (destination / "summary.md").write_text("\n".join(lines) + "\n", encoding="utf-8")
    print(f"Report: {destination.resolve() / 'summary.md'}", flush=True)
    return int(any(r["conclusion"] != "success" for r in runs) or bool(missing)
               or bool(evidence["unreadable_reports"]) or bool(missing_results)
               or any(c["status"] == "failed" for c in android)
               or any(c["outcome"] == "Failed" for c in backend))


if __name__ == "__main__":
    try:
        sys.exit(main())
    except (RuntimeError, TimeoutError, subprocess.TimeoutExpired) as error:
        print(f"QA blocked: {error}", file=sys.stderr)
        sys.exit(2)
