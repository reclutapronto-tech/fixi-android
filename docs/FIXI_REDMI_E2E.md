# Redmi physical E2E — 2026-11-12

## Latest verified result

After installing the corrected QA application and test APK, all 11 existing
instrumented scenarios passed on the physical Redmi against production QA tenants.
No failures or skips. Elapsed wall time: 270.9 seconds; instrumentation reported
`OK (11 tests)` and test execution time 267.174 seconds. Report:
`artifacts/redmi-installed-20261112-042802/results.json`; raw runner output:
`artifacts/redmi-installed-20261112-042802/instrumentation.log`.
The session restoration defect below is now verified corrected on-device.

For the already installed QA APKs, repeat without Gradle compilation/install:

```powershell
python scripts/run_redmi_installed_e2e.py --serial '<current adb serial>'
```

This command creates new isolated QA tenants and test records on production again.
It runs the complete authored instrumentation suite; it is not exhaustive proof of
all possible workflows, permissions, states or external payment providers.

The user explicitly authorized testing the production API. The opt-in
`productionQa` build uses package `mx.serviciosdigitalesmx.fixi.productionqa`.
The normal installed release and its session are separate. Default debug and
integration builds still reject production hosts.

```powershell
$env:ANDROID_HOME = 'D:\Android\Sdk'
python scripts/run_redmi_full_e2e.py --serial <adb-serial> --production-qa
```

The command runs all existing instrumented cases sequentially on the selected
device with its visible UI. Each scenario signs up a distinct QA account/shop.
Financial ledger records and deletes affect those QA tenants. These are production
test records, not an ephemeral database. Providers for actual external payments,
fiscal certification and real message delivery are not verified by this suite.

## First physical run

Device: Redmi, model 23100RN82L, Android 15. Source baseline: `9e318f3` plus
uncommitted opt-in QA configuration. Report:
`artifacts/redmi-full-20261112-034538/results.json`.

All 11 instrumented cases executed. Ten passed; one failed. About 360 seconds
of individual test execution, excluding build/install overhead.

Passed groups: cash/POS/refund/document/closing; branch stock transfer/cancel;
parameterless reads and spreadsheet exports; inventory/supplier/purchase;
required fields and tenant denial; quote/approval/quality/payment/delivery/warranty
documents; customer/device edit/cancel/delete of owned QA fixtures; appearance and
navigation targets; users/branches/settings/templates; Android regex regression.

The reception/persistence/session/isolation case failed at session restoration.
Earlier reception assertions in that case do not make the whole scenario pass.

## Confirmed session defect and correction under validation

Production signup returned HTTP 200 with refresh cookie path `/api/v1/auth` while
the request path was `/fixi4/api/v1/auth/signup`. No cookie/token value was logged.
The old Android cookie jar rejected that path mismatch and had no refresh cookie
to restore after recreation. Android now rebases that exact auth cookie path into
the configured proxy prefix, retaining domain/host-only, secure, HttpOnly and
expiry constraints. It does not widen cookie scope to other API routes or origins.

Three unit regressions cover proxy auth path, origin/domain isolation and an API
without a mount prefix. All 27 Android unit tests passed after the correction
(`artifacts/redmi-cookie-unit.log`). HyperOS initially rejected update attempts
with `INSTALL_FAILED_USER_RESTRICTED: Install canceled by user`; those attempts
executed zero instrumented tests. The user subsequently accepted both APK installs
and the latest complete run above passed, including restoration and tenant isolation.

Reports and screenshots under `artifacts/` can contain private QA session data;
they must not be committed or published without sanitizing. No push or merge was
performed for these local changes. This suite is coverage of the existing authored
scenarios, not proof of every possible application behavior or role combination.
