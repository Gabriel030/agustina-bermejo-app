import json
import os
import subprocess
import tempfile
import unittest

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
SCRIPT = os.path.join(ROOT, 'scripts', 'epic-board.sh')

CONFIG = {
    'board_label': 'cell:epic-board',
    'board_title': 'Tablero de épicas',
    'baseline_date': '2026-11-14',
    'seed_date': '2026-11-24',
    'since': '2026-11-14T00:00:00Z',
    'ignored_head_prefixes': [],
    'epics': [
        {'id': 'E23', 'name': 'Billing', 'total': 10, 'done_at_baseline': 4, 'done_at_seed': 4, 'next_step': 'Cobranzas'},
        {'id': 'E24', 'name': 'E24', 'total': 8, 'done_at_baseline': 0, 'done_at_seed': 0, 'total_estimated': True, 'next_step': ''},
        {'id': 'E30', 'name': 'E30', 'total': None, 'done_at_baseline': None, 'done_at_seed': 0, 'next_step': ''},
    ],
}

NOW = '2026-11-24T12:00:00Z'


def pr(number, labels, title='feat', merged_at='2026-11-20T10:00:00Z'):
    return {'number': number, 'title': title, 'url': f'u{number}', 'merged_at': merged_at, 'labels': labels}


class EpicBoardTest(unittest.TestCase):
    def render(self, merged, config=CONFIG):
        directory = tempfile.mkdtemp()
        with open(os.path.join(directory, 'config.json'), 'w') as handle:
            json.dump(config, handle)
        with open(os.path.join(directory, 'merged.json'), 'w') as handle:
            json.dump(merged, handle)
        result = subprocess.run(
            [SCRIPT, 'render', directory],
            capture_output=True, text=True, env={**os.environ, 'NOW': NOW},
        )
        self.assertEqual(result.returncode, 0, result.stderr)
        return result.stdout

    def row(self, out, prefix):
        return [line for line in out.splitlines() if line.startswith(prefix)][0]

    def test_render_starts_with_hidden_marker(self):
        self.assertTrue(self.render([]).startswith('<!-- epic-board -->'))

    def test_name_already_starting_with_id_is_not_repeated(self):
        config = json.loads(json.dumps(CONFIG))
        config['epics'][0]['name'] = 'E23 Billing #12'
        row = self.row(self.render([], config), '| E23 Billing #12')
        self.assertNotIn('E23 E23', row)

    def test_baseline_only_without_merged_prs(self):
        row = self.row(self.render([]), '| E23 · Billing')
        self.assertIn('| 40 % | 40 % | 4/10 | — | Cobranzas |', row)

    def test_labelled_pr_adds_one_package(self):
        row = self.row(self.render([pr(7, ['epic:E23'])]), '| E23 · Billing')
        self.assertIn('| 40 % | 50 % | 5/10 | [#7](u7) | Cobranzas |', row)

    def test_duplicated_pr_number_counts_once(self):
        row = self.row(self.render([pr(7, ['epic:E23']), pr(7, ['epic:E23'])]), '| E23 · Billing')
        self.assertIn('| 50 % | 5/10 |', row)

    def test_label_match_is_case_insensitive(self):
        row = self.row(self.render([pr(7, ['epic:e23'])]), '| E23 · Billing')
        self.assertIn('5/10', row)

    def test_pr_without_epic_label_is_listed_and_not_counted(self):
        out = self.render([pr(9, ['role:backend-4'], title='a|b')])
        section = out.split('### 2.')[1].split('### 3.')[0]
        self.assertIn('| [#9](u9) | `a\\|b` | — | 2026-11-20T10:00:00Z |', section)
        self.assertIn('PRs sin épica (fuera del mapa)', out)
        self.assertIn('1 PR(s) mergeado(s) no suman a ninguna épica', section)
        self.assertIn('| 40 % | 4/10 |', self.row(out, '| E23 · Billing'))

    def test_without_epic_section_links_referenced_issues(self):
        merged = [dict(pr(9, []), issues=[1782, 1745])]
        section = self.render(merged).split('### 2.')[1].split('### 3.')[0]
        self.assertIn('| [#9](u9) | `feat` | #1782, #1745 | 2026-11-20T10:00:00Z |', section)

    def test_labelled_pr_is_not_in_without_epic_section(self):
        out = self.render([pr(7, ['epic:E23'])])
        section = out.split('### 2.')[1].split('### 3.')[0]
        self.assertIn('_Todos los PRs mergeados tienen épica._', section)

    def test_unknown_epic_is_reported_and_not_counted(self):
        out = self.render([pr(11, ['epic:E99'])])
        section = out.split('### 3.')[1]
        self.assertIn('| [#11](u11) | `epic:E99` | `feat` |', section)
        self.assertIn('| 40 % | 4/10 |', self.row(out, '| E23 · Billing'))
        self.assertIn('_Todos los PRs mergeados tienen épica._', out.split('### 2.')[1].split('### 3.')[0])

    def test_pr_with_two_epics_counts_in_both(self):
        out = self.render([pr(7, ['epic:E23', 'epic:E24'])])
        self.assertIn('5/10', self.row(out, '| E23 · Billing'))
        self.assertIn('1/8 (est.)', self.row(out, '| E24'))

    def test_epic_without_total_shows_dash_and_question_mark(self):
        row = self.row(self.render([pr(7, ['epic:E30'])]), '| E30')
        self.assertIn('| — | — | 1/? | [#7](u7) | — |', row)

    def test_percentage_is_capped_at_one_hundred(self):
        merged = [pr(n, ['epic:E24']) for n in range(1, 12)]
        self.assertIn('| 0 % | 100 % | 11/8 (est.) |', self.row(self.render(merged), '| E24'))

    def test_last_prs_are_three_most_recent_first(self):
        merged = [
            pr(1, ['epic:E24'], merged_at='2026-11-15T00:00:00Z'),
            pr(2, ['epic:E24'], merged_at='2026-11-16T00:00:00Z'),
            pr(3, ['epic:E24'], merged_at='2026-11-17T00:00:00Z'),
            pr(4, ['epic:E24'], merged_at='2026-11-18T00:00:00Z'),
        ]
        self.assertIn('[#4](u4), [#3](u3), [#2](u2) |', self.row(self.render(merged), '| E24'))

    def test_seed_progress_is_the_starting_point_for_today(self):
        config = json.loads(json.dumps(CONFIG))
        config['epics'][0]['done_at_seed'] = 6
        row = self.row(self.render([pr(7, ['epic:E23'])], config), '| E23 · Billing')
        self.assertIn('| 40 % | 70 % | 7/10 |', row)

    def test_unknown_baseline_with_known_total_shows_dash(self):
        config = json.loads(json.dumps(CONFIG))
        config['epics'][0]['done_at_baseline'] = None
        row = self.row(self.render([], config), '| E23 · Billing')
        self.assertIn('| — | 40 % | 4/10 |', row)

    def test_unknown_epic_label_with_backticks_and_mentions_is_neutralised(self):
        out = self.render([pr(12, ['epic:x` @alguien'])])
        row = self.row(out, '| [#12]')
        self.assertIn("| `epic:X' @ALGUIEN` |", row)
        self.assertEqual(row.count('`'), 4)

    def test_title_with_mentions_and_backticks_is_neutralised(self):
        out = self.render([pr(9, [], title='@octocat `bad` ![i](http://e.com/i.png)\nnext')])
        row = self.row(out, '| [#9]')
        self.assertIn("`@octocat 'bad' ![i](http://e.com/i.png) next`", row)
        self.assertEqual(row.count('`'), 2)


INFER_CONFIG = {
    'ignored_head_prefixes': ['backport/', 'release/', 'dependabot/'],
    'epics': [
        {'id': 'E34-B', 'refs': ['e34-b'], 'issues': [1643]},
        {'id': 'E34-C', 'refs': ['e34-c'], 'issues': [1650]},
        {'id': 'E18-S6', 'refs': ['e18-s6'], 'issues': [1696]},
        {'id': 'E23'},
        {'id': 'E2'},
        {'id': 'E4'},
        {'id': 'E26'},
        {'id': 'E36', 'issues': [1724]},
        {'id': 'P1108', 'issues': [1108]},
    ],
}


class InferEpicTest(unittest.TestCase):
    def infer(self, head_ref='feat/x', title='t', body='', labels=(), number=1800, linked=()):
        directory = tempfile.mkdtemp()
        with open(os.path.join(directory, 'config.json'), 'w') as handle:
            json.dump(INFER_CONFIG, handle)
        with open(os.path.join(directory, 'pr.json'), 'w') as handle:
            json.dump({'number': number, 'title': title, 'body': body, 'head_ref': head_ref, 'labels': list(labels), 'linked': list(linked)}, handle)
        result = subprocess.run([SCRIPT, 'infer', directory], capture_output=True, text=True)
        self.assertEqual(result.returncode, 0, result.stderr)
        return result.stdout.strip()

    def test_existing_epic_label_is_kept(self):
        self.assertEqual(self.infer(head_ref='feat/e34-c-f2', labels=['epic:E23']), 'keep')

    def test_branch_segment_selects_epic(self):
        self.assertEqual(self.infer(head_ref='feat/e34-c-f2-courses'), 'label E34-C')

    def test_branch_ref_needs_token_boundary(self):
        self.assertEqual(self.infer(head_ref='feat/e34-cc-x'), 'none')

    def test_branch_wins_over_issue_reference(self):
        self.assertEqual(self.infer(head_ref='fix/e34-b-p3', body='Refs #1650'), 'label E34-B')

    def test_refs_in_body_selects_epic(self):
        self.assertEqual(self.infer(body='Closes #1696'), 'label E18-S6')

    def test_issue_in_title_parentheses_selects_epic(self):
        self.assertEqual(self.infer(title='feat: algo (#1643)'), 'label E34-B')

    def test_issue_number_prefix_does_not_match(self):
        self.assertEqual(self.infer(body='Refs #16430'), 'none')

    def test_own_pr_number_is_not_an_issue(self):
        self.assertEqual(self.infer(title='feat (#1650)', number=1650), 'none')

    def test_two_epics_from_issues_is_ambiguous(self):
        self.assertEqual(self.infer(body='Refs #1643 y Refs #1650'), 'none')

    def test_not_inferable(self):
        self.assertEqual(self.infer(head_ref='feat/misc', body='Refs #999'), 'none')

    def test_ignored_prefixes_are_skipped(self):
        for ref in ('backport/x', 'release/12-rc', 'dependabot/npm/y'):
            self.assertEqual(self.infer(head_ref=ref, body='Refs #1643'), 'ignore')

    def test_linked_issue_with_epic_label_selects_epic(self):
        linked = [{'number': 1589, 'title': 'Relevamiento de menús', 'labels': ['cell', 'epic:E26']}]
        self.assertEqual(self.infer(body='Closes #1589', linked=linked), 'label E26')

    def test_linked_issue_leading_title_token_selects_epic_by_prefix(self):
        linked = [{'number': 1124, 'title': 'E26-B: migración de pantallas', 'labels': ['cell']}]
        self.assertEqual(self.infer(body='Refs #1124', linked=linked), 'label E26')

    def test_linked_issue_title_token_in_the_middle_is_ignored(self):
        linked = [{'number': 1603, 'title': 'Diferidos de épicas: E26 L8, E4 L9', 'labels': ['cell']}]
        self.assertEqual(self.infer(body='Refs #1603', linked=linked), 'none')

    def test_linked_issue_spanish_epic_title_selects_epic(self):
        linked = [{'number': 933, 'title': 'Épica 26 · Comunicación masiva', 'labels': ['cell']}]
        self.assertEqual(self.infer(body='Refs #933', linked=linked), 'label E26')

    def test_linked_issue_cell_label_walks_to_parent_issue(self):
        linked = [
            {'number': 1697, 'title': 'Cobertura de endpoints', 'labels': ['cell', 'cell:1108']},
        ]
        self.assertEqual(self.infer(body='Closes #1697', linked=linked), 'label P1108')

    def test_linked_issue_without_epic_falls_through_to_none(self):
        linked = [{'number': 1346, 'title': 'Flaky: un IT', 'labels': ['cell']}]
        self.assertEqual(self.infer(body='Refs #1346', linked=linked), 'none')

    def test_two_linked_issues_from_different_epics_are_ambiguous(self):
        linked = [
            {'number': 5, 'title': 'E26: a', 'labels': []},
            {'number': 6, 'title': 'E36: b', 'labels': []},
        ]
        self.assertEqual(self.infer(body='Refs #5 y Refs #6', linked=linked), 'none')

    def test_linked_issue_wins_over_slice_marker_in_title(self):
        linked = [{'number': 1336, 'title': 'E2 2.4b: mapa para staff', 'labels': ['cell']}]
        self.assertEqual(self.infer(head_ref='feat/cell-1336-e4-record', title='feat (#1336 E4)', linked=linked), 'label E2')

    def test_branch_token_selects_epic_without_catalog_refs(self):
        self.assertEqual(self.infer(head_ref='feat/e36-c2-data-display'), 'label E36')

    def test_title_token_selects_epic_by_prefix(self):
        self.assertEqual(self.infer(title='feat(front): petróleo como color principal (E36-B)'), 'label E36')

    def test_title_token_needs_boundary(self):
        self.assertEqual(self.infer(title='test(e2e): baselines visuales'), 'none')

    def test_two_title_tokens_are_ambiguous(self):
        self.assertEqual(self.infer(title='E26 y E36 juntas'), 'none')

    def test_own_cell_label_maps_to_catalog_issue(self):
        self.assertEqual(self.infer(labels=['cell:1108', 'role:backend-4']), 'label P1108')

    def test_own_cell_label_walks_to_parent_issue_title(self):
        linked = [{'number': 1124, 'title': 'E26-B: migración', 'labels': []}]
        self.assertEqual(self.infer(labels=['cell:1124'], linked=linked), 'label E26')

    def test_issue_in_parentheses_followed_by_text_selects_epic(self):
        self.assertEqual(self.infer(title='feat: algo (#1724 S2)'), 'label E36')

    def test_title_token_wins_over_own_cell_label(self):
        self.assertEqual(self.infer(title='E26: algo', labels=['cell:1108']), 'label E26')


if __name__ == '__main__':
    unittest.main()
