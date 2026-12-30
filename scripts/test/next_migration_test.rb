require 'minitest/autorun'
require 'tmpdir'
require 'fileutils'
require 'json'
require 'open3'

class NextMigrationTest < Minitest::Test
  SCRIPT = File.expand_path('../next-migration.sh', __dir__)
  DIRECTORY = 'backend/src/main/resources/db/migration'

  def setup
    @root = Dir.mktmpdir
    @reservations = File.join(Dir.mktmpdir, 'reservations.txt')
    File.write(@reservations, '')
    git('init', '-q', '-b', 'develop')
    migration(5)
    git('add', '.')
    git('-c', 'user.name=t', '-c', 'user.email=t@t', 'commit', '-qm', 'base')
    git('update-ref', 'refs/remotes/origin/develop', 'HEAD')
    git('switch', '-qc', 'feat/a')
  end

  def teardown
    FileUtils.remove_entry(@root)
  end

  def git(*args)
    system('git', '-C', @root, *args, exception: true)
  end

  def migration(number)
    path = File.join(@root, DIRECTORY, "V#{number}__sample.sql")
    FileUtils.mkdir_p(File.dirname(path))
    File.write(path, 'select 1;')
    path
  end

  def run_script(mode, input = '')
    env = { 'NEXT_MIGRATION_ROOT' => @root, 'MIGRATION_RESERVATIONS_FILE' => @reservations }
    _, errors, status = Open3.capture3(env, 'bash', SCRIPT, mode, stdin_data: input)
    [status.exitstatus, errors]
  end

  def test_verify_passes_without_new_migrations
    assert_equal 0, run_script('--verify').first
  end

  def test_verify_rejects_an_unreserved_number
    migration(6)
    status, errors = run_script('--verify')
    assert_equal 1, status
    assert_includes errors, 'no está reservada'
  end

  def test_verify_accepts_a_number_reserved_by_the_branch
    migration(6)
    File.write(@reservations, "RESERVA V6 rama:feat/a\r\n")
    assert_equal 0, run_script('--verify').first
  end

  def test_first_reservation_of_a_number_wins
    migration(6)
    File.write(@reservations, "RESERVA V6 rama:feat/b\nRESERVA V6 rama:feat/a\n")
    status, errors = run_script('--verify')
    assert_equal 1, status
    assert_includes errors, 'feat/b'
  end

  def test_verify_rejects_a_number_not_above_develop
    migration(4)
    File.write(@reservations, "RESERVA V4 rama:feat/a\n")
    assert_equal 1, run_script('--verify').first
  end

  def test_hook_blocks_writing_an_unreserved_migration
    FileUtils.mkdir_p(File.join(@root, DIRECTORY))
    input = JSON.generate(tool_input: { file_path: File.join(@root, DIRECTORY, 'V6__new.sql') })
    assert_equal 2, run_script('--hook', input).first
  end

  def test_hook_ignores_unrelated_commands
    input = JSON.generate(tool_input: { command: 'ls' }, cwd: @root)
    assert_equal 0, run_script('--hook', input).first
  end
end
