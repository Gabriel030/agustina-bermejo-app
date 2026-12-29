import json
import os
import shutil
import subprocess
import tempfile
import unittest

SCRIPT = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'detect-changes.sh')

GH_SHIM = r'''#!/usr/bin/env bash
case "$*" in
  *"--event push"*)
    [ "${GH_FAIL_LIST:-}" = "1" ] && exit 1
    echo "${GH_LAST_PUSH_SHA:-}";;
  *"--event pull_request"*)
    echo "${GH_PR_RUN:-}";;
  *"run download"*)
    target="${@: -1}"
    mkdir -p "$target"
    echo "{\"tree\":\"${GH_RECORDED_TREE}\",\"pr\":\"${GH_RECORDED_PR:-7}\",\"backend\":\"${GH_BACKEND:-true}\",\"frontend\":\"${GH_FRONTEND:-true}\"${GH_EXTRA_FIELDS:-}}" > "$target/tested-tree.json";;
esac
'''


def git(cwd, *args):
    return subprocess.run(['git', *args], cwd=cwd, check=True, capture_output=True, text=True).stdout.strip()


def commit_files(cwd, files, message):
    for name, content in files.items():
        path = os.path.join(cwd, name)
        os.makedirs(os.path.dirname(path), exist_ok=True)
        with open(path, 'w', encoding='utf-8') as handle:
            handle.write(content)
    git(cwd, 'add', '-A')
    git(cwd, 'commit', '-qm', message)
    return git(cwd, 'rev-parse', 'HEAD')


class DetectChangesTest(unittest.TestCase):

    def setUp(self):
        self.root = tempfile.mkdtemp()
        self.repo = os.path.join(self.root, 'repo')
        self.bin = os.path.join(self.root, 'bin')
        os.makedirs(self.repo)
        os.makedirs(self.bin)
        git(self.repo, 'init', '-q')
        git(self.repo, 'config', 'user.email', 'ci@example.com')
        git(self.repo, 'config', 'user.name', 'ci')
        git(self.repo, 'checkout', '-q', '-b', 'develop')
        self.base = commit_files(self.repo, {'backend/A.java': 'a', 'frontend/a.js': 'a', 'frontend/package-lock.json': '{}'}, 'base')
        shim = os.path.join(self.bin, 'gh')
        with open(shim, 'w', encoding='utf-8') as handle:
            handle.write(GH_SHIM)
        os.chmod(shim, 0o755)

    def tearDown(self):
        shutil.rmtree(self.root, ignore_errors=True)

    def merge_frontend_pull_request(self):
        git(self.repo, 'checkout', '-q', '-b', 'pr')
        commit_files(self.repo, {'frontend/a.js': 'b'}, 'frontend change')
        git(self.repo, 'checkout', '-q', 'develop')
        commit_files(self.repo, {'docs/x.md': 'x'}, 'docs')
        git(self.repo, 'merge', '-q', '--no-ff', 'pr', '-m', 'Merge pull request #7')
        return git(self.repo, 'rev-parse', 'HEAD^{tree}')

    def run_script(self, **env):
        output = os.path.join(self.root, 'output')
        open(output, 'w').close()
        full = dict(os.environ)
        full.update({
            'PATH': self.bin + os.pathsep + full['PATH'],
            'GITHUB_OUTPUT': output,
            'GITHUB_REPOSITORY': 'owner/repo',
            'RUNNER_TEMP': os.path.join(self.root, 'tmp'),
        })
        full.update(env)
        subprocess.run(['bash', SCRIPT], cwd=self.repo, env=full, check=True, capture_output=True, text=True)
        with open(output, encoding='utf-8') as handle:
            return dict(line.rstrip('\n').split('=', 1) for line in handle if '=' in line)

    def push(self, **env):
        return self.run_script(GITHUB_EVENT_NAME='push', GITHUB_REF='refs/heads/develop', **env)

    def start_pull_request_branch(self):
        subprocess.run(['git', 'checkout', '-q', 'develop'], cwd=self.repo, check=True, capture_output=True)
        subprocess.run(['git', 'branch', '-qD', 'pr-demo'], cwd=self.repo, capture_output=True)
        git(self.repo, 'checkout', '-q', '-b', 'pr-demo')

    def pull_request_changing(self, files):
        self.start_pull_request_branch()
        commit_files(self.repo, files, 'change')
        return self.run_script(GITHUB_EVENT_NAME='pull_request', GITHUB_REF='refs/pull/1/merge', PR_BASE_SHA=self.base, PR_BASE_REF='develop')

    def test_pull_request_with_the_ci_full_label_runs_everything_even_if_only_the_frontend_changed(self):
        self.start_pull_request_branch()
        commit_files(self.repo, {'frontend/src/App.jsx': 'x'}, 'change')
        result = self.run_script(GITHUB_EVENT_NAME='pull_request', GITHUB_REF='refs/pull/1/merge', PR_BASE_SHA=self.base, PR_BASE_REF='develop', CI_FULL='true')
        self.assertEqual(('true', 'true', 'true', 'true', 'true'), (result['relevant'], result['frontend'], result['run_demo_seed'], result['deploy_ops'], result['docs_guard']))

    def test_manual_dispatch_with_ci_full_runs_everything_and_reuses_nothing(self):
        result = self.run_script(GITHUB_EVENT_NAME='workflow_dispatch', GITHUB_REF='refs/heads/feature', CI_FULL='true')
        self.assertEqual(('true', 'true', 'true', 'false', 'false'), (result['relevant'], result['frontend'], result['run_demo_seed'], result['reuse_backend'], result['reuse_frontend']))

    def test_pull_request_touching_the_demo_catalog_does_not_run_the_demo_seed_job_by_itself(self):
        result = self.pull_request_changing({'backend/src/main/java/com/red_escuela/backend/demo/DemoCatalog.java': 'x'})
        self.assertEqual('false', result['run_demo_seed'])

    def test_pull_request_touching_a_migration_does_not_run_the_demo_seed_job_by_itself(self):
        result = self.pull_request_changing({'backend/src/main/resources/db/migration/V999__x.sql': 'x'})
        self.assertEqual('false', result['run_demo_seed'])

    def test_pull_request_with_the_demo_seed_label_runs_the_demo_seed_job(self):
        self.start_pull_request_branch()
        commit_files(self.repo, {'backend/B.java': 'x'}, 'change')
        result = self.run_script(GITHUB_EVENT_NAME='pull_request', GITHUB_REF='refs/pull/1/merge', PR_BASE_SHA=self.base, PR_BASE_REF='develop', DEMO_SEED_REQUESTED='true')
        self.assertEqual('true', result['run_demo_seed'])

    def test_pull_request_touching_other_backend_code_skips_the_demo_seed_job(self):
        result = self.pull_request_changing({'backend/src/main/java/com/red_escuela/backend/billing/Invoice.java': 'x'})
        self.assertEqual('false', result['run_demo_seed'])

    def test_pull_request_touching_the_perf_budgets_runs_the_frontend_checks(self):
        result = self.pull_request_changing({'perf/budget.json': '{}'})
        self.assertEqual('true', result['frontend'])

    def test_pull_request_touching_the_caddyfile_runs_the_deploy_job(self):
        result = self.pull_request_changing({'frontend/Caddyfile': 'x'})
        self.assertEqual('true', result['deploy'])

    def test_pull_request_touching_the_deploy_folder_runs_the_deploy_job(self):
        result = self.pull_request_changing({'deploy/.env.example': 'x'})
        self.assertEqual('true', result['deploy'])

    def test_pull_request_touching_only_application_code_skips_the_deploy_job(self):
        result = self.pull_request_changing({'frontend/a.js': 'b'})
        self.assertEqual('false', result['deploy'])

    def test_pull_request_touching_the_backup_folder_runs_the_ops_checks(self):
        result = self.pull_request_changing({'deploy/backup/verify-restore.sh': 'x'})
        self.assertEqual('true', result['deploy_ops'])

    def test_pull_request_touching_only_application_code_skips_the_ops_checks(self):
        result = self.pull_request_changing({'frontend/a.js': 'b'})
        self.assertEqual('false', result['deploy_ops'])

    def test_pull_request_touching_the_backup_folder_runs_the_ops_checks(self):
        result = self.pull_request_changing({'deploy/backup/verify-restore.sh': 'x'})
        self.assertEqual('true', result['deploy_ops'])

    def test_pull_request_touching_only_application_code_skips_the_ops_checks(self):
        result = self.pull_request_changing({'frontend/a.js': 'b'})
        self.assertEqual('false', result['deploy_ops'])

    def test_pull_request_touching_the_pre_migration_checks_runs_the_ops_checks(self):
        result = self.pull_request_changing({'docs/release/pre-migration-checks.sql': 'x'})
        self.assertEqual('true', result['deploy_ops'])

    def test_pull_request_touching_the_deploy_script_runs_the_ops_checks(self):
        result = self.pull_request_changing({'deploy/deploy.sh': 'x'})
        self.assertEqual('true', result['deploy_ops'])

    def assert_areas(self, files, backend, frontend):
        result = self.pull_request_changing(files)
        self.assertEqual((backend, frontend), (result['relevant'], result['frontend']))

    def test_pull_request_touching_only_the_frontend_skips_the_backend(self):
        self.assert_areas({'frontend/src/App.jsx': 'x'}, 'false', 'true')

    def test_pull_request_touching_only_the_backend_skips_the_frontend(self):
        self.assert_areas({'backend/src/main/java/com/red_escuela/backend/billing/Invoice.java': 'x'}, 'true', 'false')

    def test_pull_request_touching_backend_and_frontend_runs_both(self):
        self.assert_areas({'backend/B.java': 'x', 'frontend/b.js': 'x'}, 'true', 'true')

    def test_pull_request_touching_only_ignored_files_runs_neither(self):
        for path in ['.claude/agents/x.md', '.claude/settings.json', '.gitignore', 'diagrama_entidades.puml']:
            with self.subTest(path=path):
                self.assert_areas({path: 'x'}, 'false', 'false')

    def test_pull_request_touching_only_markdown_documents_runs_the_document_guard_instead_of_the_backend(self):
        for path in ['docs/context/new-doc.md', 'docs/README.md', 'README.md', 'CLAUDE.md', 'docs/api/error-catalog.md']:
            with self.subTest(path=path):
                result = self.pull_request_changing({path: 'x'})
                self.assertEqual(('false', 'true'), (result['relevant'], result['docs_guard']))

    def test_pull_request_mixing_documents_and_claude_markdown_runs_only_the_document_guard(self):
        result = self.pull_request_changing({'docs/x.md': 'x', '.claude/skills/x/SKILL.md': 'x'})
        self.assertEqual(('false', 'false', 'true'), (result['relevant'], result['frontend'], result['docs_guard']))

    def test_pull_request_touching_only_claude_markdown_runs_no_test_group(self):
        result = self.pull_request_changing({'.claude/agents/x.md': 'x'})
        self.assertEqual(('false', 'false', 'false'), (result['relevant'], result['frontend'], result['docs_guard']))

    def test_pull_request_touching_documents_that_are_not_markdown_keeps_the_full_backend(self):
        for path in ['docs/release/pre-migration-checks.sql', 'docs/architecture/modules.puml', 'perf/seed-large.sql']:
            with self.subTest(path=path):
                result = self.pull_request_changing({path: 'x'})
                self.assertEqual(('true', 'false'), (result['relevant'], result['docs_guard']))

    def test_pull_request_touching_markdown_and_code_keeps_the_full_backend(self):
        result = self.pull_request_changing({'docs/x.md': 'x', 'backend/B.java': 'x'})
        self.assertEqual(('true', 'false'), (result['relevant'], result['docs_guard']))

    def test_pull_request_against_master_touching_only_markdown_keeps_the_full_backend(self):
        result = self.pull_request({'docs/x.md': 'x'}, base_ref='master')
        self.assertEqual(('true', 'false'), (result['relevant'], result['docs_guard']))

    def test_pull_request_touching_the_error_catalog_still_runs_the_frontend(self):
        result = self.pull_request_changing({'docs/api/error-catalog.md': 'x'})
        self.assertEqual('true', result['frontend'])

    def test_pull_request_touching_documents_read_by_backend_tests_runs_the_backend_or_its_guard(self):
        for path in ['docs/release/pre-migration-checks.sql', 'docs/architecture/modules.puml', 'perf/seed-large.sql']:
            with self.subTest(path=path):
                result = self.pull_request_changing({path: 'x'})
                self.assertEqual('true', result['relevant'])

    def test_pull_request_touching_documents_read_by_frontend_tests_runs_the_frontend(self):
        for path in ['docs/api/error-catalog.md', 'docs/context/testing.md']:
            with self.subTest(path=path):
                result = self.pull_request_changing({path: 'x'})
                self.assertEqual('true', result['frontend'])

    def test_pull_request_touching_the_audit_action_enum_runs_the_frontend(self):
        self.assert_areas({'backend/src/main/java/com/red_escuela/backend/shared/audit/AuditAction.java': 'x'}, 'true', 'true')

    def test_pull_request_touching_another_audit_class_skips_the_frontend(self):
        self.assert_areas({'backend/src/main/java/com/red_escuela/backend/shared/audit/AuditLog.java': 'x'}, 'true', 'false')

    def test_pull_request_touching_other_documents_skips_the_frontend(self):
        self.assert_areas({'docs/billing/policy-catalog.md': 'x'}, 'false', 'false')

    def test_pull_request_touching_docs_and_the_frontend_runs_both(self):
        self.assert_areas({'docs/x.md': 'x', 'frontend/b.js': 'x'}, 'true', 'true')

    def test_pull_request_touching_only_the_perf_budgets_skips_the_backend(self):
        self.assert_areas({'perf/budget.json': '{}'}, 'false', 'true')

    def test_pull_request_touching_each_shared_file_runs_everything(self):
        for path in ['backend/.mvn/wrapper/maven-wrapper.properties', 'backend/mvnw.cmd', 'frontend/yarn.lock',
                     'frontend/pnpm-lock.yaml', 'backend/pom.xml', 'frontend/package.json']:
            with self.subTest(path=path):
                result = self.pull_request_changing({path: 'x'})
                self.assertEqual(('true', 'true'), (result['relevant'], result['frontend']))

    def test_pull_request_moving_a_backend_file_to_the_frontend_runs_the_backend(self):
        self.start_pull_request_branch()
        git(self.repo, 'mv', 'backend/A.java', 'frontend/A.java')
        git(self.repo, 'commit', '-qm', 'move')
        result = self.run_script(GITHUB_EVENT_NAME='pull_request', GITHUB_REF='refs/pull/1/merge', PR_BASE_SHA=self.base, PR_BASE_REF='develop')
        self.assertEqual(('true', 'true'), (result['relevant'], result['frontend']))

    def test_pull_request_moving_a_backend_file_to_ignored_paths_runs_the_backend(self):
        self.start_pull_request_branch()
        os.makedirs(os.path.join(self.repo, '.claude'))
        git(self.repo, 'mv', 'backend/A.java', '.claude/A.java')
        git(self.repo, 'commit', '-qm', 'move')
        result = self.run_script(GITHUB_EVENT_NAME='pull_request', GITHUB_REF='refs/pull/1/merge', PR_BASE_SHA=self.base, PR_BASE_REF='develop')
        self.assertEqual('true', result['relevant'])

    def test_pull_request_deleting_a_backend_file_runs_the_backend(self):
        self.start_pull_request_branch()
        git(self.repo, 'rm', '-q', 'backend/A.java')
        git(self.repo, 'commit', '-qm', 'delete')
        result = self.run_script(GITHUB_EVENT_NAME='pull_request', GITHUB_REF='refs/pull/1/merge', PR_BASE_SHA=self.base, PR_BASE_REF='develop')
        self.assertEqual(('true', 'false'), (result['relevant'], result['frontend']))

    def test_pull_request_deleting_a_frontend_file_runs_the_frontend(self):
        self.start_pull_request_branch()
        git(self.repo, 'rm', '-q', 'frontend/a.js')
        git(self.repo, 'commit', '-qm', 'delete')
        result = self.run_script(GITHUB_EVENT_NAME='pull_request', GITHUB_REF='refs/pull/1/merge', PR_BASE_SHA=self.base, PR_BASE_REF='develop')
        self.assertEqual(('false', 'true'), (result['relevant'], result['frontend']))

    def test_pull_request_touching_the_workflows_runs_everything(self):
        self.assert_areas({'.github/workflows/ci.yml': 'x'}, 'true', 'true')

    def test_pull_request_touching_other_github_files_runs_everything(self):
        self.assert_areas({'.github/dependabot.yml': 'x'}, 'true', 'true')

    def test_pull_request_touching_the_contracts_runs_everything(self):
        self.assert_areas({'contracts/openapi.json': '{}'}, 'true', 'true')

    def test_pull_request_touching_the_deploy_folder_runs_everything(self):
        self.assert_areas({'deploy/.env.example': 'x'}, 'true', 'true')

    def test_pull_request_touching_the_frontend_lockfile_runs_everything(self):
        self.assert_areas({'frontend/package-lock.json': '{"a":1}'}, 'true', 'true')

    def test_pull_request_touching_the_frontend_package_json_runs_everything(self):
        self.assert_areas({'frontend/package.json': '{}'}, 'true', 'true')

    def test_pull_request_touching_the_backend_pom_runs_everything(self):
        self.assert_areas({'backend/pom.xml': 'x'}, 'true', 'true')

    def test_pull_request_touching_the_maven_wrapper_runs_everything(self):
        self.assert_areas({'backend/mvnw': 'x'}, 'true', 'true')

    def test_pull_request_touching_an_unclassified_root_file_runs_everything(self):
        self.assert_areas({'docker-compose.yml': 'x'}, 'true', 'true')

    def test_pull_request_touching_an_unclassified_folder_with_docs_runs_everything(self):
        self.assert_areas({'e2e/spec.js': 'x', 'docs/x.md': 'x'}, 'true', 'true')

    def test_pull_request_that_runs_everything_for_shared_paths_also_runs_migration(self):
        result = self.pull_request_changing({'contracts/openapi.json': '{}'})
        self.assertEqual('true', result['run_migration'])

    def test_pull_request_touching_only_the_frontend_skips_migration(self):
        result = self.pull_request_changing({'frontend/src/App.jsx': 'x'})
        self.assertEqual('false', result['run_migration'])

    def test_push_with_an_unclassified_root_file_keeps_skipping_the_areas(self):
        commit_files(self.repo, {'docker-compose.yml': 'x'}, 'compose')
        result = self.push(GH_LAST_PUSH_SHA=self.base)
        self.assertEqual(('false', 'false'), (result['relevant'], result['frontend']))

    def test_push_never_runs_the_demo_seed_job(self):
        result = self.push()
        self.assertEqual('false', result['run_demo_seed'])

    def test_push_reuses_the_areas_the_pull_request_ran_when_the_tree_matches(self):
        tree = self.merge_frontend_pull_request()
        result = self.push(GH_LAST_PUSH_SHA=self.base, GH_PR_RUN='4242', GH_RECORDED_TREE=tree, GH_BACKEND='false')
        self.assertEqual('true', result['reuse_frontend'])
        self.assertEqual('false', result['reuse_backend'])
        self.assertEqual('4242', result['reuse_run'])
        self.assertEqual('7', result['reuse_pr'])

    def test_push_runs_everything_when_the_tree_differs(self):
        self.merge_frontend_pull_request()
        result = self.push(GH_LAST_PUSH_SHA=self.base, GH_PR_RUN='4242', GH_RECORDED_TREE='deadbeef')
        self.assertEqual('false', result['reuse_frontend'])
        self.assertEqual('', result['reuse_run'])

    def test_push_rejects_a_record_with_a_non_numeric_pull_request(self):
        tree = self.merge_frontend_pull_request()
        result = self.push(GH_LAST_PUSH_SHA=self.base, GH_PR_RUN='4242', GH_RECORDED_TREE=tree, GH_RECORDED_PR='x; rm -rf')
        self.assertEqual('false', result['reuse_frontend'])

    def test_push_skips_backend_when_only_the_frontend_changed_since_the_last_green_push(self):
        self.merge_frontend_pull_request()
        result = self.push(GH_LAST_PUSH_SHA=self.base)
        self.assertEqual('false', result['relevant'])
        self.assertEqual('true', result['frontend'])
        self.assertEqual('false', result['lockfile'])

    def test_push_runs_everything_when_the_last_green_push_cannot_be_listed(self):
        commit_files(self.repo, {'docs/x.md': 'x'}, 'docs')
        result = self.push(GH_FAIL_LIST='1')
        self.assertEqual('true', result['relevant'])
        self.assertEqual('true', result['frontend'])
        self.assertEqual('true', result['lockfile'])

    def test_push_runs_everything_when_the_last_green_push_is_not_in_the_history(self):
        commit_files(self.repo, {'docs/x.md': 'x'}, 'docs')
        result = self.push(GH_LAST_PUSH_SHA='1' * 40)
        self.assertEqual('true', result['relevant'])

    def test_push_runs_everything_after_a_force_push_that_dropped_the_last_green_commit(self):
        old = commit_files(self.repo, {'backend/B.java': 'b'}, 'dropped')
        git(self.repo, 'reset', '-q', '--hard', self.base)
        git(self.repo, 'reflog', 'expire', '--expire=now', '--all')
        git(self.repo, 'gc', '-q', '--prune=now')
        commit_files(self.repo, {'docs/x.md': 'x'}, 'replacement')
        result = self.push(GH_LAST_PUSH_SHA=old)
        self.assertEqual('true', result['relevant'])

    def test_push_to_master_always_runs_everything(self):
        self.merge_frontend_pull_request()
        result = self.run_script(GITHUB_EVENT_NAME='push', GITHUB_REF='refs/heads/master', GH_LAST_PUSH_SHA=self.base)
        self.assertEqual('true', result['relevant'])
        self.assertEqual('false', result['reuse_backend'])

    def test_pull_request_records_the_tested_tree_and_the_areas_it_runs(self):
        commit_files(self.repo, {'frontend/a.js': 'c'}, 'frontend only')
        out = os.path.join(self.root, 'tested')
        result = self.run_script(GITHUB_EVENT_NAME='pull_request', GITHUB_REF='refs/pull/9/merge', PR_BASE_SHA=self.base, PR_NUMBER='9', TESTED_TREE_DIR=out)
        self.assertEqual('false', result['relevant'])
        with open(os.path.join(out, 'tested-tree.json'), encoding='utf-8') as handle:
            record = json.load(handle)
        self.assertEqual(git(self.repo, 'rev-parse', 'HEAD^{tree}'), record['tree'])
        self.assertEqual('9', record['pr'])
        self.assertEqual('false', record['backend'])
        self.assertEqual('true', record['frontend'])

    def test_a_change_list_above_64_kilobytes_still_detects_the_backend_change(self):
        files = {'backend/Z.java': 'z'}
        for index in range(1500):
            files['docs/' + ('long-directory-name-' * 3) + str(index) + '.md'] = 'x'
        commit_files(self.repo, files, 'many files')
        result = self.run_script(GITHUB_EVENT_NAME='pull_request', GITHUB_REF='refs/pull/9/merge', PR_BASE_SHA=self.base, PR_NUMBER='9')
        self.assertEqual('true', result['relevant'])

    def test_a_change_list_above_64_kilobytes_detects_the_lockfile_and_frontend(self):
        files = {'frontend/package-lock.json': '{"a":1}', 'frontend/b.js': 'b'}
        for index in range(1500):
            files['docs/' + ('long-directory-name-' * 3) + str(index) + '.md'] = 'x'
        commit_files(self.repo, files, 'many files')
        result = self.run_script(GITHUB_EVENT_NAME='pull_request', GITHUB_REF='refs/pull/9/merge', PR_BASE_SHA=self.base, PR_NUMBER='9')
        self.assertEqual('true', result['lockfile'])
        self.assertEqual('true', result['frontend'])

    def pull_request(self, files, base_ref='develop', **env):
        commit_files(self.repo, files, 'change')
        return self.run_script(GITHUB_EVENT_NAME='pull_request', GITHUB_REF='refs/pull/9/merge', PR_BASE_SHA=self.base, PR_BASE_REF=base_ref, PR_NUMBER='9', **env)

    def merge_backend_pull_request(self):
        git(self.repo, 'checkout', '-q', '-b', 'pr')
        commit_files(self.repo, {'backend/A.java': 'b'}, 'backend change')
        git(self.repo, 'checkout', '-q', 'develop')
        commit_files(self.repo, {'docs/x.md': 'x'}, 'docs')
        git(self.repo, 'merge', '-q', '--no-ff', 'pr', '-m', 'Merge pull request #7')
        return git(self.repo, 'rev-parse', 'HEAD^{tree}')

    def test_pull_request_that_only_touches_a_migration_runs_migration(self):
        result = self.pull_request({'backend/src/main/resources/db/migration/V1__x.sql': 'x'})
        self.assertEqual('true', result['run_migration'])
        self.assertEqual('false', result['run_docs'])

    def test_pull_request_that_only_touches_a_migration_test_runs_migration(self):
        result = self.pull_request({'backend/src/test/java/com/red_escuela/backend/billing/PaymentModelMigrationTest.java': 'x'})
        self.assertEqual('true', result['run_migration'])

    def test_pull_request_with_billing_logic_and_no_migration_skips_migration(self):
        result = self.pull_request({
            'backend/src/main/java/com/red_escuela/backend/billing/invoice/domain/Invoice.java': 'x',
            'backend/src/main/java/com/red_escuela/backend/billing/pricing/policy/Rule.java': 'x',
            'backend/src/test/java/com/red_escuela/backend/billing/invoice/domain/InvoiceTest.java': 'x',
        })
        self.assertEqual('true', result['relevant'])
        self.assertEqual('false', result['run_migration'])

    def test_pull_request_that_only_touches_the_workflows_runs_migration(self):
        result = self.pull_request({'.github/workflows/ci.yml': 'x'})
        self.assertEqual('true', result['run_migration'])

    def test_pull_request_that_touches_the_pom_runs_migration(self):
        result = self.pull_request({'backend/pom.xml': 'x'})
        self.assertEqual('true', result['run_migration'])

    def test_pull_request_against_master_runs_every_group_including_docs(self):
        result = self.pull_request({'backend/src/main/java/com/red_escuela/backend/billing/invoice/domain/Invoice.java': 'x'}, base_ref='master')
        self.assertEqual('true', result['run_migration'])
        self.assertEqual('true', result['run_docs'])

    def test_push_to_develop_always_runs_migration_but_not_docs(self):
        commit_files(self.repo, {'backend/src/main/java/com/red_escuela/backend/billing/invoice/domain/Invoice.java': 'x'}, 'billing')
        result = self.push(GH_LAST_PUSH_SHA=self.base)
        self.assertEqual('true', result['run_migration'])
        self.assertEqual('false', result['run_docs'])

    def test_push_to_master_runs_docs(self):
        result = self.run_script(GITHUB_EVENT_NAME='push', GITHUB_REF='refs/heads/master')
        self.assertEqual('true', result['run_docs'])

    def test_pull_request_without_a_diff_base_runs_every_group(self):
        commit_files(self.repo, {'backend/src/main/java/com/red_escuela/backend/billing/invoice/domain/Invoice.java': 'x'}, 'billing')
        result = self.run_script(GITHUB_EVENT_NAME='pull_request', GITHUB_REF='refs/pull/9/merge', PR_BASE_REF='develop', PR_NUMBER='9')
        self.assertEqual('true', result['run_migration'])

    def test_pull_request_records_which_groups_it_ran(self):
        out = os.path.join(self.root, 'tested')
        self.pull_request({'backend/src/main/java/com/red_escuela/backend/billing/invoice/domain/Invoice.java': 'x'}, TESTED_TREE_DIR=out)
        with open(os.path.join(out, 'tested-tree.json'), encoding='utf-8') as handle:
            record = json.load(handle)
        self.assertEqual('false', record['migration'])

    def test_push_that_reuses_a_pull_request_which_skipped_the_groups_runs_them_as_extras(self):
        tree = self.merge_backend_pull_request()
        fields = ',"migration":"false"'
        result = self.push(GH_LAST_PUSH_SHA=self.base, GH_PR_RUN='4242', GH_RECORDED_TREE=tree, GH_FRONTEND='false', GH_EXTRA_FIELDS=fields)
        self.assertEqual('true', result['reuse_backend'])
        self.assertEqual('["migration"]', result['extra_groups'])

    def test_push_that_reuses_a_pull_request_with_a_record_from_before_the_groups_runs_them_as_extras(self):
        tree = self.merge_backend_pull_request()
        result = self.push(GH_LAST_PUSH_SHA=self.base, GH_PR_RUN='4242', GH_RECORDED_TREE=tree, GH_FRONTEND='false')
        self.assertEqual('["migration"]', result['extra_groups'])

    def test_push_that_reuses_a_pull_request_which_ran_the_groups_has_no_extras(self):
        tree = self.merge_backend_pull_request()
        fields = ',"migration":"true"'
        result = self.push(GH_LAST_PUSH_SHA=self.base, GH_PR_RUN='4242', GH_RECORDED_TREE=tree, GH_FRONTEND='false', GH_EXTRA_FIELDS=fields)
        self.assertEqual('true', result['reuse_backend'])
        self.assertEqual('[]', result['extra_groups'])

    def test_push_without_reuse_has_no_extras_because_the_shards_run_every_group(self):
        self.merge_backend_pull_request()
        result = self.push(GH_LAST_PUSH_SHA=self.base, GH_PR_RUN='4242', GH_RECORDED_TREE='deadbeef')
        self.assertEqual('[]', result['extra_groups'])


if __name__ == '__main__':
    unittest.main()
