require 'minitest/autorun'
require 'tmpdir'
require 'fileutils'
require 'open3'
require_relative '../release-notes'

class ReleaseNotesTest < Minitest::Test
  VALID = <<~MD
    ---
    type: new
    title: Proyección de ingresos con historial
    roles: [director, subdirector]
    epic: E3
    ---
    Ahora podés guardar una foto de la proyección y compararla con lo cobrado.
  MD

  def setup
    @root = Dir.mktmpdir
    FileUtils.mkdir_p(File.join(@root, ReleaseNotes::FRAGMENTS))
    FileUtils.mkdir_p(File.join(@root, ReleaseNotes::MANUAL))
    File.write(File.join(@root, ReleaseNotes::MANUAL, 'published.md'), "---\nstatus: publicado\n---\n")
    File.write(File.join(@root, ReleaseNotes::MANUAL, 'draft.md'), "---\nstatus: borrador\n---\n")
  end

  def teardown
    FileUtils.remove_entry(@root)
  end

  def fragment(slug, content)
    path = File.join(@root, ReleaseNotes::FRAGMENTS, "#{slug}.md")
    File.write(path, content)
    path
  end

  def violations(content)
    ReleaseNotes::Validator.new(@root).violations(fragment('sample', content))
  end

  def test_compiled_fails_while_fragments_remain
    fragment('pending', VALID)
    status = nil
    _, errors = capture_io { status = ReleaseNotes::Cli.new(@root).run(['compiled']) }
    assert_equal 1, status
    assert_includes errors, 'pending.md'
  end

  def test_compiled_passes_without_fragments
    assert_equal 0, ReleaseNotes::Cli.new(@root).run(['compiled'])
  end

  def test_valid_fragment_has_no_violations
    assert_empty violations(VALID)
  end

  def test_type_outside_new_or_fix_is_rejected
    assert_includes violations(VALID.sub('type: new', 'type: feature')).join, 'type'
  end

  def test_title_over_sixty_characters_is_rejected
    assert_includes violations(VALID.sub('Proyección de ingresos con historial', 'x' * 61)).join, 'title'
  end

  def test_body_over_one_hundred_sixty_characters_is_rejected
    assert_includes violations(VALID.sub(/Ahora.*/, 'x' * 161)).join, 'body'
  end

  def test_body_over_two_lines_is_rejected
    assert_includes violations(VALID.sub(/Ahora.*/, "uno\ndos\ntres")).join, 'body'
  end

  def test_jargon_is_rejected
    ['El PR agrega algo', 'Nuevo endpoint', 'Cambia la API', 'Migración V700', 'Ver #2901', 'Usa `foo`', 'Falla FEED_BACK'].each do |text|
      assert_includes violations(VALID.sub(/Ahora.*/, text)).join, 'jargon', text
    end
  end

  def test_role_outside_manual_values_is_rejected
    assert_includes violations(VALID.sub('[director, subdirector]', '[alumno]')).join, 'roles'
  end

  def test_missing_epic_is_rejected
    assert_includes violations(VALID.sub("epic: E3\n", '')).join, 'epic'
  end

  def test_manual_that_does_not_exist_is_rejected
    assert_includes violations(VALID.sub('epic: E3', "epic: E3\nmanual: nowhere")).join, 'manual'
  end

  def test_manual_in_draft_is_rejected
    assert_includes violations(VALID.sub('epic: E3', "epic: E3\nmanual: draft")).join, 'manual'
  end

  def test_manual_published_is_accepted
    assert_empty violations(VALID.sub('epic: E3', "epic: E3\nmanual: published"))
  end

  def test_missing_front_matter_is_rejected
    assert_includes violations("solo texto\n").join, 'front-matter'
  end

  def test_check_reports_file_and_rule
    path = fragment('bad', VALID.sub('type: new', 'type: x'))
    output = ReleaseNotes::Validator.new(@root).report([path])
    assert_match(/bad\.md.*type/, output.first)
  end

  def pr_check(title:, labels: [], files: [])
    ReleaseNotes::PrCheck.new(title: title, labels: labels, changes: files).failure
  end

  def test_pr_with_epic_touching_frontend_without_fragment_fails
    message = pr_check(title: '(E3 S1) feat: algo', files: [['M', 'frontend/src/pages/A.jsx']])
    assert_includes message, 'sin-novedad'
    assert_includes message, 'fragments'
  end

  def test_pr_touching_backend_main_without_fragment_fails
    refute_nil pr_check(title: '(E3) feat: algo', files: [['M', 'backend/src/main/java/A.java']])
  end

  def test_pr_with_added_fragment_passes
    files = [['M', 'frontend/src/pages/A.jsx'], ['A', "#{ReleaseNotes::FRAGMENTS}/x.md"]]
    assert_nil pr_check(title: '(E3) feat: algo', files: files)
  end

  def test_pr_with_modified_fragment_does_not_count
    files = [['M', 'frontend/src/pages/A.jsx'], ['M', "#{ReleaseNotes::FRAGMENTS}/x.md"]]
    refute_nil pr_check(title: '(E3) feat: algo', files: files)
  end

  def test_pr_with_label_passes
    assert_nil pr_check(title: '(E3) feat: algo', labels: ['sin-novedad'], files: [['M', 'frontend/src/pages/A.jsx']])
  end

  def test_pr_only_docs_or_tests_is_not_checked
    files = [['M', 'docs/a.md'], ['M', 'backend/src/test/java/ATest.java'], ['M', 'frontend/src/pages/A.test.jsx']]
    assert_nil pr_check(title: '(E3) test: algo', files: files)
  end

  def test_pr_without_epic_in_title_is_not_checked
    assert_nil pr_check(title: 'chore: algo', files: [['M', 'frontend/src/pages/A.jsx']])
  end

  def test_release_notes_content_alone_is_not_checked
    assert_nil pr_check(title: '(E73) docs: novedades', files: [['A', 'frontend/src/features/release-notes/releases/56/x.md']])
  end

  def git(*args)
    out, status = Open3.capture2e('git', *args, chdir: @root)
    raise out unless status.success?
    out
  end

  def committed_repo
    git('init', '-q')
    git('config', 'user.email', 't@example.com')
    git('config', 'user.name', 't')
  end

  def compile(release, date = '2026-12-26')
    ReleaseNotes::Compiler.new(@root).compile(release, date)
  end

  def test_compile_with_zero_fragments_creates_no_folder
    committed_repo
    result = compile(56)
    refute Dir.exist?(File.join(@root, ReleaseNotes::RELEASES, '56'))
    assert_match(/no hay novedades/i, result.messages.join)
  end

  def test_compile_moves_fragments_and_writes_index_with_new_before_fix_grouped_by_epic
    committed_repo
    fragment('b-fix-e1', VALID.sub('type: new', 'type: fix').sub('epic: E3', 'epic: E1'))
    fragment('a-new-e5', VALID.sub('epic: E3', 'epic: E5'))
    fragment('c-new-e3', VALID)
    git('add', '-A')
    git('commit', '-qm', 'x')
    compile(56)
    folder = File.join(@root, ReleaseNotes::RELEASES, '56')
    assert_equal %w[a-new-e5.md b-fix-e1.md c-new-e3.md index.md], Dir.children(folder).sort
    assert_empty Dir.children(File.join(@root, ReleaseNotes::FRAGMENTS))
    index = File.read(File.join(folder, 'index.md'))
    assert_match(/release: 56/, index)
    assert_match(/date: "2026-12-26"/, index)
    assert_match(/items: \[c-new-e3, a-new-e5, b-fix-e1\]/, index)
  end

  def test_compile_warns_over_eight_items
    committed_repo
    9.times { |i| fragment("n#{i}", VALID) }
    git('add', '-A')
    git('commit', '-qm', 'x')
    assert_match(/9 novedades/, compile(56).messages.join)
  end

  def test_compile_refuses_an_existing_release_folder
    committed_repo
    FileUtils.mkdir_p(File.join(@root, ReleaseNotes::RELEASES, '56'))
    fragment('a', VALID)
    assert_raises(ReleaseNotes::Failure) { compile(56) }
  end

  def test_compile_refuses_invalid_fragments
    committed_repo
    fragment('bad', VALID.sub('type: new', 'type: x'))
    assert_raises(ReleaseNotes::Failure) { compile(56) }
  end

  def test_missing_lists_epic_commits_without_fragment_or_label
    commits = [
      ReleaseNotes::Missing::Commit.new('1', '(E3 S1) feat: a (#10)', ['frontend/src/A.jsx']),
      ReleaseNotes::Missing::Commit.new('2', '(E3 S2) feat: b (#11)', ['frontend/src/B.jsx', "#{ReleaseNotes::FRAGMENTS}/b.md"]),
      ReleaseNotes::Missing::Commit.new('3', '(E3 S3) feat: c (#12)', ['frontend/src/C.jsx']),
      ReleaseNotes::Missing::Commit.new('4', '(E3 S4) docs: d (#13)', ['docs/d.md']),
      ReleaseNotes::Missing::Commit.new('5', 'chore: e (#14)', ['frontend/src/E.jsx'])
    ]
    labelled = ->(number) { number == 12 ? ['sin-novedad'] : [] }
    missing = ReleaseNotes::Missing.new(commits, labelled).list
    assert_equal ['(E3 S1) feat: a (#10)'], missing.map(&:subject)
  end
end
