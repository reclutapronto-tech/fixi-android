#!/usr/bin/env python3
"""Check that advanced Android catalog actions match real RepairShop routes and policies."""
from __future__ import annotations

import argparse
import re
from pathlib import Path

HTTP = re.compile(r'\[Http(Get|Post|Put|Delete|Patch)(?:\("([^"]*)"\))?\]', re.I)
ROUTE = re.compile(r'\[Route\("([^"]+)"\)\]')
POLICY = re.compile(r'\[Authorize\(Policy\s*=\s*Policies\.(\w+)\)\]')
SIGNATURE = re.compile(r'public\s+(?:async\s+)?(.+?)\s+(\w+)\s*\((.*?)\)', re.S)
ANDROID_OP_START = re.compile(r'ParityOperation\(')
POLICIES = {
    'AdminOnly': 'admin', 'OrdersManage': 'orders.manage', 'OrdersWork': 'orders.work',
    'Sales': 'sales', 'InventoryManage': 'inventory.manage', 'Reports': 'reports',
}
METHODS = {'DOWNLOAD': 'GET', 'UPLOAD': 'POST'}


def norm(path: str) -> str:
    path = re.sub(r'\{[^}]+\}', '{id}', path.strip('/').lower())
    return re.sub(r'^api/v\d+/', '', path)


def operation_blocks(text: str):
    for start_match in ANDROID_OP_START.finditer(text):
        start = start_match.end()
        depth = 1
        quoted = False
        escaped = False
        for end in range(start, len(text)):
            char = text[end]
            if quoted:
                if escaped:
                    escaped = False
                elif char == '\\':
                    escaped = True
                elif char == '"':
                    quoted = False
                continue
            if char == '"':
                quoted = True
            elif char == '(':
                depth += 1
            elif char == ')':
                depth -= 1
                if depth == 0:
                    yield text[start:end]
                    break


def android_catalog(path: Path):
    text = path.read_text(encoding='utf-8')
    ops = []
    for block in operation_blocks(text):
        values = {}
        for key in ('id', 'path', 'permission'):
            match = re.search(rf'{key}\s*=\s*"([^"]+)"', block)
            if match:
                values[key] = match.group(1)
        method = re.search(r'method\s*=\s*ParityHttpMethod\.(\w+)', block)
        if 'id' not in values or 'path' not in values or not method:
            continue
        idempotent = re.search(r'idempotent\s*=\s*(true|false)', block, re.I)
        values['verb'] = METHODS.get(method.group(1), method.group(1))
        values['key'] = (values['verb'], norm(values['path']))
        values['permission'] = values.get('permission')
        values['idempotent'] = bool(idempotent and idempotent.group(1).lower() == 'true')
        ops.append(values)
    return ops


def backend_routes(root: Path):
    routes = {}
    controller_dir = root / 'backend/src/RepairShop.Api/Controllers'
    for file in controller_dir.glob('*.cs'):
        text = file.read_text(encoding='utf-8-sig', errors='replace')
        controller = ROUTE.search(text)
        if not controller:
            continue
        class_prefix = text[:HTTP.search(text).start()] if HTTP.search(text) else text
        class_policy_match = POLICY.search(class_prefix)
        class_policy = POLICIES.get(class_policy_match.group(1)) if class_policy_match else None
        for annotation in HTTP.finditer(text):
            method = SIGNATURE.search(text[annotation.start():annotation.start() + 6000])
            if not method:
                continue
            suffix = annotation.group(2) or ''
            path = '/'.join(part.strip('/') for part in (controller.group(1), suffix) if part.strip('/'))
            method_start = annotation.start() + method.start()
            attributes = text[annotation.start():method_start]
            policy_match = POLICY.search(attributes)
            policy = POLICIES.get(policy_match.group(1)) if policy_match else class_policy
            verb = annotation.group(1).upper()
            key = (verb, norm(path))
            routes[key] = {'path': path, 'policy': policy, 'idempotent': '[Idempotent]' in attributes, 'source': f'{file.name}:{text.count(chr(10), 0, annotation.start()) + 1}'}
    return routes


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--android-root', type=Path, default=Path(__file__).resolve().parents[1])
    parser.add_argument('--backend-root', type=Path, required=True, help='RepairShop repository root (contains backend/src/RepairShop.Api/Controllers).')
    args = parser.parse_args()
    catalog_path = args.android_root / 'app/src/main/java/com/techfix/app/fixi/ParityCatalog.kt'
    if not catalog_path.is_file():
        parser.error(f'Parity catalog not found: {catalog_path}')
    if not (args.backend_root / 'backend/src/RepairShop.Api/Controllers').is_dir():
        parser.error(f'RepairShop controllers not found under: {args.backend_root}')

    ops = android_catalog(catalog_path)
    routes = backend_routes(args.backend_root)
    failures = []
    seen_ids = set()
    for operation in ops:
        if operation['id'] in seen_ids:
            failures.append(f"Duplicate Android operation id: {operation['id']}")
        seen_ids.add(operation['id'])
        route = routes.get(operation['key'])
        if route is None:
            failures.append(f"No RepairShop action for {operation['verb']} /{operation['path']} ({operation['id']})")
            continue
        required = route['policy']
        actual = operation['permission']
        if required and actual != required:
            failures.append(f"Permission mismatch {operation['id']}: RepairShop={required}, Android={actual or 'none'} ({route['source']})")
        if route['idempotent'] and operation['verb'] in {'POST', 'PUT', 'DELETE'} and operation['idempotent'] is False:
            failures.append(f"Missing idempotency metadata for {operation['id']} ({route['source']})")

    if failures:
        print(f'Parity catalog check failed: {len(failures)} issue(s) across {len(ops)} catalog operations.')
        for failure in failures:
            print(f'::error::{failure}')
        raise SystemExit(1)
    print(f'Parity catalog verified: {len(ops)} operations match a real RepairShop route; permissions and server idempotency metadata are consistent.')


if __name__ == '__main__':
    main()
