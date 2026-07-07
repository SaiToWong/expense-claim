import json
import sys
import urllib.request
import urllib.error

BASE = 'http://localhost:8080'


def req(method, path, body=None, headers=None, expected_status=None):
    url = BASE + path
    data = None
    final_headers = {'Content-Type': 'application/json'}
    if headers:
        final_headers.update(headers)
    if body is not None:
        data = json.dumps(body).encode('utf-8')
    if body is None and 'Content-Type' in final_headers and method == 'GET':
        final_headers.pop('Content-Type', None)
    request = urllib.request.Request(url, data=data, headers=final_headers, method=method)
    try:
        with urllib.request.urlopen(request) as response:
            status = response.getcode()
            text = response.read().decode('utf-8')
    except urllib.error.HTTPError as e:
        status = e.code
        text = e.read().decode('utf-8')
    payload = json.loads(text) if text else None
    if expected_status is not None and status != expected_status:
        raise AssertionError(f'{method} {path} expected {expected_status}, got {status}: {payload}')
    return status, payload


def assert_true(condition, message):
    if not condition:
        raise AssertionError(message)


def pretty(obj):
    return json.dumps(obj, ensure_ascii=False, indent=2)


# health
status, health = req('GET', '/actuator/health', expected_status=200)
assert_true(health['status'] == 'UP', 'health must be UP')

# bootstrap
_, bootstrap = req('GET', '/api/dev/bootstrap/demo-claim', expected_status=200)
claim_id = bootstrap['claimId']
version = bootstrap['version']
assert_true(bootstrap['status'] == 'DRAFT', 'bootstrap claim should start as DRAFT')
assert_true(bootstrap['validationSummary']['hasErrors'] is True, 'bootstrap validation should show initial errors')

# save valid draft
valid_draft = {
    'applicantName': 'Alice Applicant',
    'applicantEmail': 'alice@example.com',
    'email': 'alice@example.com',
    'payeeName': 'ACME Travel Ltd',
    'invoiceNo': 'INV-2026-001',
    'currency': 'USD',
    'paymentCurrency': 'USD',
    'amount': '123.45',
    'totalAmount': '123.45',
    'claimAmount': '123.45',
    'purpose': 'Client visit taxi expense',
    'description': 'Airport to client office taxi receipt'
}
_, save1 = req('PUT', f'/api/claims/{claim_id}/draft', {'expectedVersion': version, 'draft': valid_draft}, expected_status=200)
version = save1['version']
assert_true(save1['validationSummary']['hasErrors'] is False, 'saved draft should be valid')

# submit first time
_, submit1 = req('POST', f'/api/claims/{claim_id}/submit', {'expectedVersion': version}, expected_status=200)
version = submit1['version']
assert_true(submit1['status'] == 'SUBMITTED', 'claim should be submitted')

# approver queue and detail
_, approver_queue = req('GET', '/api/approver/claims', expected_status=200)
assert_true(any(item['claimId'] == claim_id for item in approver_queue), 'claim should appear in approver queue')
_, approver_detail1 = req('GET', f'/api/approver/claims/{claim_id}', expected_status=200)
assert_true(approver_detail1['snapshotValidation']['hasErrors'] is False, 'submitted snapshot should be valid for approval')
assert_true(approver_detail1['permissions']['approverActionable'] is True, 'approver should be actionable on submitted claim')

# return once to verify return comment and applicant editability
return_reason = 'Please add clearer business purpose before approval.'
_, returned = req('POST', f'/api/approver/claims/{claim_id}/return', {'expectedVersion': version, 'reason': return_reason}, expected_status=200)
version = returned['version']
assert_true(returned['status'] == 'RETURNED', 'claim should be returned')
assert_true(returned['returnComment'] == return_reason, 'return reason should persist')

_, applicant_after_return = req('GET', f'/api/claims/{claim_id}', expected_status=200)
assert_true(applicant_after_return['status'] == 'RETURNED', 'applicant should see RETURNED status')
assert_true(applicant_after_return['returnComment'] == return_reason, 'applicant should see return comment')
assert_true(applicant_after_return['permissions']['applicantEditable'] is True, 'returned claim should be editable by applicant')

# applicant revises and resubmits
revised_draft = dict(valid_draft)
revised_draft['purpose'] = 'Client visit ground transport expense'
revised_draft['description'] = 'Taxi from airport to client office for project workshop'
_, save2 = req('PUT', f'/api/claims/{claim_id}/draft', {'expectedVersion': version, 'draft': revised_draft}, expected_status=200)
version = save2['version']
_, submit2 = req('POST', f'/api/claims/{claim_id}/submit', {'expectedVersion': version}, expected_status=200)
version = submit2['version']

# approve
_, approved = req('POST', f'/api/approver/claims/{claim_id}/approve', {'expectedVersion': version, 'approverComment': 'Looks good now.'}, expected_status=200)
version = approved['version']
assert_true(approved['status'] == 'APPROVED', 'claim should be approved')

# accounts detail before voucher save
_, accounts_queue = req('GET', '/api/accounts/claims', expected_status=200)
assert_true(any(item['claimId'] == claim_id and item['status'] == 'APPROVED' for item in accounts_queue), 'approved claim should appear in accounts queue')
_, accounts_detail1 = req('GET', f'/api/accounts/claims/{claim_id}', expected_status=200)
assert_true(accounts_detail1['permissions']['accountsEditable'] is True, 'accounts should be able to edit approved claim')
assert_true(accounts_detail1['voucherValidation']['hasErrors'] is True, 'default voucher should still require completion')

# save valid voucher
voucher_request = {
    'expectedVersion': version,
    'header': {
        'voucherNo': 'VCH-2026-0001',
        'postingDate': '2026-05-29',
        'companyCode': 'AC002',
        'currency': 'USD',
        'reference': 'INV-2026-001'
    },
    'lines': [
        {
            'accountCode': '610100',
            'costCenter': 'CONSULTING',
            'taxCode': 'N-TX',
            'description': 'Client visit ground transport expense',
            'amount': '123.45'
        }
    ]
}
_, voucher_saved = req('PUT', f'/api/accounts/claims/{claim_id}/voucher', voucher_request, expected_status=200)
version = voucher_saved['version']
assert_true(voucher_saved['validationSummary']['hasErrors'] is False, 'saved voucher should be valid')

# complete
_, completed = req('POST', f'/api/accounts/claims/{claim_id}/complete', {'expectedVersion': version}, expected_status=200)
version = completed['version']
assert_true(completed['status'] == 'COMPLETED', 'claim should be completed')

# verify final locking
_, accounts_detail2 = req('GET', f'/api/accounts/claims/{claim_id}', expected_status=200)
assert_true(accounts_detail2['status'] == 'COMPLETED', 'accounts detail should show completed')
assert_true(accounts_detail2['permissions']['accountsEditable'] is False, 'completed claim should not be editable by accounts')
assert_true(accounts_detail2['permissions']['completedLocked'] is True, 'completed claim should be locked')
assert_true(accounts_detail2['voucherValidation']['hasErrors'] is False, 'completed claim voucher should remain valid')

# verify voucher edit is blocked after completion
status, blocked = req('PUT', f'/api/accounts/claims/{claim_id}/voucher', {'expectedVersion': version, 'header': {'voucherNo': 'SHOULD-NOT-WORK'}, 'lines': []}, expected_status=409)
assert_true('Voucher can only be edited for APPROVED claims' in blocked['message'], 'completed voucher edit should be blocked with correct message')

# verify applicant view final permissions and action history
_, final_claim = req('GET', f'/api/claims/{claim_id}', expected_status=200)
assert_true(final_claim['status'] == 'COMPLETED', 'applicant should see completed status')
assert_true(final_claim['permissions']['applicantEditable'] is False, 'completed claim should not be editable by applicant')
required_actions = {
    'BOOTSTRAP_DEMO_CLAIM',
    'SAVE_DRAFT',
    'SUBMIT',
    'RETURN',
    'APPROVE',
    'SAVE_VOUCHER',
    'COMPLETE'
}
action_types = {item['actionType'] for item in final_claim['actionHistory']}
missing = sorted(required_actions - action_types)
assert_true(not missing, f'missing action history entries: {missing}')

result = {
    'claimId': claim_id,
    'finalStatus': final_claim['status'],
    'finalVersion': version,
    'finalApplicantPermissions': final_claim['permissions'],
    'finalAccountsPermissions': accounts_detail2['permissions'],
    'actionTypes': [item['actionType'] for item in final_claim['actionHistory']],
    'returnCommentVerified': applicant_after_return['returnComment'],
    'voucherValidationFinal': accounts_detail2['voucherValidation']
}
print(pretty(result))
