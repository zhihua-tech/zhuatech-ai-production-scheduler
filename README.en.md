[简体中文](README.md) | **English**

## Preview and import a review ledger

Open /operations.html and expand the CSV panel after signing in. Columns in this project's template: id, quantity, cycleMinutes, setupMinutes, availableMinutes, yieldPct, dueDate.

Download the empty template or the example. Save UTF-8 CSV with a header (reordering is supported). Keep identifiers and decimals as text; use YYYY-MM-DD dates and the listed option codes. Files are limited to 1 MiB and 100 items after merging. The output report is not the input template.

Append refuses existing IDs. Merge uses a case-insensitive ID to update rows or add new ones, preserving unmentioned records. Replace removes absent rows. Check the insert/update/unchanged/removal preview first. Any error blocks the entire import. Download the issue list and correct the source file before trying again.

Confirm destructive changes explicitly. Evaluation is separate; a pinned baseline survives import. Undo restores the previous rows only before further edits or a date change. Reloading or ending the session clears the preview and undo buffer. Files are parsed locally. Running calculations sends business fields to the authenticated service but never posts a transaction. Protect downloaded files. See [ledger-import.js](frontend/public/ledger-import.js).

## Shift scheduling, frozen operations and releases

Back up MySQL first. An existing installation may apply [V2__plan_run.sql](backend/src/main/resources/db/manual/V2__plan_run.sql) before upgrading. Verify uk_plan_previous on existing tables. This script creates a missing table only. No existing demand, stop or external message is converted to a release.

Under Finite Capacity Scheduling, enter each machine's start and end, family and changeover. Add stops. Import demand numbers and due dates or enter jobs; verify material-ready time, product family, processing minutes and eligible machine codes. Use a single immediate predecessor per order. Work, including setup, must fit one continuous slot. A machine has one window up to 31 days. All times are Shanghai local to the minute.

Trial runs use deterministic priority or due-date heuristics, not an optimality guarantee. Inspect skipped jobs and loads. Freeze a row or freeze through a timestamp; the UI includes prerequisites. Re-run and compare with a loaded baseline. Only an administrator can issue, with no unassigned orders and explicit late acknowledgement. Previous versions are immutable, not silently replaced. If another planner publishes first, inspect the new version and re-apply edits before retrying. Opening a version replaces unsaved inputs. CSV includes all jobs regardless of list filters.

API: POST /api/domain/plans/preview, GET /api/domain/plans?page=1 (20 per page), GET /api/domain/plans/{id}, POST /api/domain/plans. See ShiftPlannerTests. Each release saves the scenario, recomputed sequence, author and reason in the local system only. It does not dispatch to an external MES or change the demand pool. It models one site, shared plan sequence and no job splitting. Optional sample accounts are for isolated development only.

## AI-PRODUCTION-SCHEDULER · Period-to-period exception review

**Shared workstations:** Select **结束本次核算** to clear inputs, baseline, results and credentials from this tab. This does not log out of the main application. Access denial also clears the workspace. Remove any downloaded files separately.

On `/operations.html`, evaluate a batch, pin it, edit the current inputs and evaluate again. Compare by case-insensitive ID and export filtered metric changes as CSV. A missing row is not a resolution. Authenticated POST `/api/operations-review/movement` takes two evaluation inputs (baseline, current), re-evaluates both under the installed rules and never writes business data. Combined limit: 256 KiB, subject to parser limits. Baselines are held only in page memory.

**Input evidence.** Compare matched IDs by normalized input values independently of the decision and computed metrics. Each change includes `inputState` and `inputChanges`. Use ID, input status and decision movement together. CSV labels input vs output and uses current minus baseline for decimal differences. Dates are displayed separately. These are observations, not proof of causation.

## Operational review workspace

This release adds an authenticated, structured batch workspace at `/operations.html`, backed by project-specific deterministic calculations, explicit validation, explainable decisions, and CSV/JSON exports. Decimal values are preserved exactly; no external model call is made.

Results are **read-only decision support**, not approvals or posted transactions. The feature does not send payments, sign contracts, destroy records, or control devices, and does not certify the whole application for production. See [the calculation contract and API guide](docs/OPERATIONS-REVIEW.md).

# ZhuaTech AI Production Scheduling

> A source-available enterprise project by [ZhuaTech](https://www.zhuatech.cn/en.html) for manufacturing planning, execution, quality, and traceability.

ZhuaTech AI Production Scheduling provides a practical, self-hosted foundation for manufacturing planning, execution, quality, and traceability. It is designed for manufacturing planners, production teams, quality teams, and plant managers, with clear business records, controlled workflows, operational visibility, and auditable actions.

This repository is intended for learning, technical evaluation, and non-commercial collaboration. The included implementation, tests, database resources, and container configuration provide a reproducible starting point for further enterprise adaptation.

**Search topics:** enterprise ai production scheduling, self-hosted ai production scheduling, Java Spring Boot enterprise software, digital transformation.

## Enterprise Use

- **Primary users:** Manufacturing planners, production teams, quality teams, and plant managers.
- **Deployment model:** Self-hosted, with container-based local deployment where supported.
- **Governance baseline:** Role-aware operations, validation, approval boundaries, exception handling, and auditability.
- **Production boundary:** Review security, identity, backup, observability, capacity, and compliance controls before production use.

## Core Capabilities

- **Master data and production records** — Manage master data and production records with ownership, validation, and explicit lifecycle states.
- **Planning and execution workflows** — Coordinate planning and execution workflows through controlled workflows and approval gates.
- **Quality gates and exception handling** — Track quality gates and exception handling metrics, exceptions, deadlines, and follow-up actions.
- **Equipment or process traceability** — Preserve equipment or process traceability evidence in searchable, traceable operational history.
- **Operational dashboards and alerts** — Expose operational dashboards and alerts in role-aware user and administration workspaces.
- **Controlled approvals and audit evidence** — Connect controlled approvals and audit evidence to external systems through configurable integration boundaries.

## Architecture and Runtime

**Technology stack:** Java 21 · Spring Boot · Vue 3 · Vite · MySQL 8 · Docker Compose

### Repository Layout

- `backend/` — Java backend, domain services, APIs, validation, and automated tests
- `frontend/` — responsive user and administration interfaces
- `docs/` — architecture, operations, screenshots, and supporting documentation
- `compose.yaml` — local multi-service orchestration

## Quick Start

```bash
docker compose up -d --build
```

- Review `compose.yaml` before changing published ports, storage paths, or production credentials.

## Verification

Run the checks supported by this repository before changing or deploying it:

```bash
cd backend && mvn test
cd frontend && npm ci && npm run build
```

## Interface Preview

### Product Overview

![Product Overview](docs/images/product-overview.svg)

### Workflow

![Workflow](docs/images/workflow.svg)

## Security and Production Readiness

- Never commit real passwords, API keys, tokens, certificates, customer data, or production connection strings.
- Replace all local demonstration credentials and secrets before deployment.
- Apply least privilege, tenant isolation, backup and restore drills, monitoring, rate limiting, and vulnerability management.
- AI-related features must retain human review, provider configuration, traceability, and safe fallback behavior.
- Please report security issues privately through the contact channels below instead of publishing sensitive details.

## Usage and Commercial Licensing

Copyright © 2026 Shanghai Rujing Zhihua Information Technology Co., Ltd.

This project is a publicly available source edition intended solely for personal learning, technical research, and non-commercial communication. Commercial use, paid delivery, resale, hosted commercial services, and commercial derivative distribution require prior written authorization from the copyright holder.

Third-party dependencies remain subject to their respective licenses. Review the repository `LICENSE` and `NOTICE` files before use.

## Commercial Licensing and Enterprise Services

For commercial licensing, private deployment, enterprise customization, software outsourcing, implementation services, FDE outsourcing, OPC technical support, or AI transformation consulting, contact ZhuaTech:

- Email: [han@zhuatech.cn](mailto:han@zhuatech.cn)
- Email: [jack@zhuatech.cn](mailto:jack@zhuatech.cn)
- [WhatsApp: +86 17521234993](https://wa.me/8617521234993)
- Website: [https://www.zhuatech.cn/en.html](https://www.zhuatech.cn/en.html)

## About ZhuaTech

[ZhuaTech](https://www.zhuatech.cn/en.html) is operated by Shanghai Rujing Zhihua Information Technology Co., Ltd. We support small and medium-sized enterprises with digital transformation, AI adoption, enterprise software implementation, custom development, software project outsourcing, FDE services, OPC integration, and long-term technical support.
