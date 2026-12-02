import json
import os
import subprocess
import tempfile
import unittest

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
SCRIPT = os.path.join(ROOT, 'scripts', 'cell-reconcile.sh')

CONFIG = {
    'board_label': 'cell:epic-board',
    'since': '2026-11-24T21:00:00Z',
    'ignored_head_prefixes': ['backport/'],
    'epics': [
        {'id': 'E26', 'name': 'E26', 'total': 4, 'done_at_seed': 1, 'issues': [1124]},
        {'id': 'E36', 'name': 'E36', 'total': 3, 'done_at_seed': 3, 'issues': [1724]},
        {'id': 'E30', 'name': 'E30', 'total': None, 'done_at_seed': 0},
    ],
}

NOW = '2026-12-02T12:00:00Z'


def pull(number, title='feat', head_ref='feat/x', body='', labels=(), merged_at='2026-12-01T10:00:00Z', draft=False):
    return {'number': number, 'title': title, 'url': f'u{number}', 'merged_at': merged_at, 'head_ref': head_ref,
            'body': body, 'labels': list(labels), 'draft': draft}


def issue(number, title, state='open', labels=()):
    return {'number': number, 'title': title, 'url': f'i{number}', 'state': state, 'labels': list(labels)}


class CellReconcileTest(unittest.TestCase):
    def render(self, merged=(), opened=(), issues=(), config=CONFIG):
        directory = tempfile.mkdtemp()
        for name, data in (('config', config), ('merged', list(merged)), ('open', list(opened)), ('issues', list(issues))):
            with open(os.path.join(directory, f'{name}.json'), 'w') as handle:
                json.dump(data, handle)
        result = subprocess.run(
            [SCRIPT, 'render', directory],
            capture_output=True, text=True, env={**os.environ, 'NOW': NOW, 'REPO': 'o/r'},
        )
        self.assertEqual(result.returncode, 0, result.stderr)
        return result.stdout

    def section(self, out, number):
        parts = out.split('\n## ')
        return [p for p in parts if p.startswith(f'{number}. ')][0]

    def test_report_warns_that_develop_is_not_the_default_branch(self):
        self.assertIn('develop no es la rama por defecto', self.render())

    def test_merged_pr_with_epic_label_is_not_listed(self):
        out = self.render(merged=[pull(7, labels=['epic:E26'])])
        self.assertIn('_Todos los PRs mergeados tienen épica._', self.section(out, 1))

    def test_unlabelled_merged_pr_gets_proposal_from_branch(self):
        out = self.render(merged=[pull(7, head_ref='feat/e26-b-x', body='Refs #55')])
        row = [line for line in self.section(out, 1).splitlines() if line.startswith('| [#7]')][0]
        self.assertIn('| E26 | #55 |', row)

    def test_unlabelled_merged_pr_gets_proposal_from_referenced_issue(self):
        out = self.render(merged=[pull(7, body='Closes #60')], issues=[issue(60, 'E36: algo', 'closed')])
        row = [line for line in self.section(out, 1).splitlines() if line.startswith('| [#7]')][0]
        self.assertIn('| E36 | #60 |', row)

    def test_unlabelled_merged_pr_without_proposal_is_counted(self):
        out = self.render(merged=[pull(7, title='docs(cell): regla')])
        self.assertIn('Con propuesta: 0. Sin propuesta (decide el coordinador): 1.', out)
        row = [line for line in self.section(out, 1).splitlines() if line.startswith('| [#7]')][0]
        self.assertIn('| — | — |', row)

    def test_ignored_prefix_is_not_listed_as_unlabelled(self):
        out = self.render(merged=[pull(7, head_ref='backport/x')])
        self.assertIn('## 1. PRs mergeados sin épica (0)', out)

    def test_closing_keyword_makes_open_issue_closable(self):
        out = self.render(merged=[pull(7, body='Closes #60')], issues=[issue(60, 'Un bug')])
        self.assertIn('| [#60](i60) | `Un bug` | [#7](u7) | cerrar |', self.section(out, 2))

    def test_refs_does_not_make_issue_closable(self):
        out = self.render(merged=[pull(7, body='Refs #60')], issues=[issue(60, 'Un bug')])
        self.assertIn('_Ninguno._', self.section(out, 2))

    def test_closed_issue_is_not_closable(self):
        out = self.render(merged=[pull(7, body='Fixes #60')], issues=[issue(60, 'Un bug', 'closed')])
        self.assertIn('_Ninguno._', self.section(out, 2))

    def test_epic_parent_issue_is_flagged_and_not_in_commands(self):
        out = self.render(merged=[pull(7, body='Closes #1724')], issues=[issue(1724, 'E36: re-styling')])
        self.assertIn('épica: revisar paquetes antes de cerrar', self.section(out, 2))
        self.assertNotIn('issues/1724 -f state=closed', out)

    def test_commands_list_labels_and_closures(self):
        out = self.render(merged=[pull(7, head_ref='feat/e26-x', body='Closes #60')], issues=[issue(60, 'Un bug')])
        commands = self.section(out, 6)
        self.assertIn("gh api repos/o/r/issues/7/labels -f 'labels[]=epic:E26'", commands)
        self.assertIn('gh api -X PATCH repos/o/r/issues/60 -f state=closed -f state_reason=completed', commands)

    def test_unknown_epic_label_is_reported(self):
        out = self.render(merged=[pull(7, labels=['epic:32'])])
        self.assertIn("| [#7](u7) | `feat` | `epic:32` |", self.section(out, 5))

    def test_known_epic_label_is_not_reported_as_unknown(self):
        self.assertIn('_Ninguna._', self.section(self.render(merged=[pull(7, labels=['epic:e26'])]), 5))

    def test_commands_say_nothing_to_apply_when_clean(self):
        self.assertIn('# nada que aplicar', self.render())

    def test_open_pr_without_epic_is_listed_with_proposal(self):
        out = self.render(opened=[pull(9, head_ref='feat/e36-c1', draft=True), pull(10, labels=['epic:E26'])])
        section = self.section(out, 3)
        self.assertIn('| [#9](u9) | `feat` | sí | E36 |', section)
        self.assertNotIn('[#10]', section)

    def test_epic_with_open_issues_beyond_pending_packages_is_flagged(self):
        issues = [issue(70, 'E26: a'), issue(71, 'E26: b'), issue(72, 'E26: c'), issue(73, 'E26: d')]
        out = self.render(issues=issues)
        row = [line for line in self.section(out, 4).splitlines() if line.startswith('| `E26`')][0]
        self.assertIn('#70, #71, #72, #73', row)
        self.assertIn('más Issues abiertos que paquetes pendientes', row)

    def test_completed_epic_with_open_issue_is_flagged(self):
        out = self.render(issues=[issue(80, 'E36: pendiente')])
        row = [line for line in self.section(out, 4).splitlines() if line.startswith('| `E36`')][0]
        self.assertIn('| 3/3 | +0 | #80 | completa por paquetes pero con Issues abiertos |', row)

    def test_epic_own_parent_issue_is_not_counted_as_open_issue(self):
        out = self.render(issues=[issue(1724, 'E36: re-styling')])
        row = [line for line in self.section(out, 4).splitlines() if line.startswith('| `E36`')][0]
        self.assertIn('| — | — |', row)

    def test_epic_without_total_and_open_issues_is_flagged(self):
        out = self.render(issues=[issue(90, 'E30: algo')])
        row = [line for line in self.section(out, 4).splitlines() if line.startswith('| `E30`')][0]
        self.assertIn('sin total en el seed', row)

    def test_board_issue_is_ignored(self):
        out = self.render(issues=[issue(1730, 'E36: tablero', labels=['cell:epic-board'])])
        row = [line for line in self.section(out, 4).splitlines() if line.startswith('| `E36`')][0]
        self.assertIn('| — | — |', row)

    def test_labelled_merged_pr_counts_in_epic_row(self):
        out = self.render(merged=[pull(7, labels=['epic:E26'])])
        row = [line for line in self.section(out, 4).splitlines() if line.startswith('| `E26`')][0]
        self.assertIn('| 2/4 |', row)


if __name__ == '__main__':
    unittest.main()
