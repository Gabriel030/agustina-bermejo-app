require 'minitest/autorun'
load File.expand_path('../ci-metrics.rb', __dir__)

class CiMetricsTest < Minitest::Test
  def job(name, created, started, completed, conclusion = 'success')
    {
      'name' => name,
      'conclusion' => conclusion,
      'created_at' => "2026-01-01T10:#{created}Z",
      'started_at' => "2026-01-01T10:#{started}Z",
      'completed_at' => "2026-01-01T10:#{completed}Z"
    }
  end

  def test_summary_rounds_each_job_up_and_ignores_skipped_jobs
    run = { 'id' => 1, 'head_branch' => 'b', 'run_started_at' => '2026-01-01T10:00:00Z', 'updated_at' => '2026-01-01T10:09:00Z' }
    jobs = [
      job('backend-tests (1)', '00:00', '00:30', '05:31'),
      job('backend-tests (0)', '00:00', '02:00', '03:00'),
      job('demo-seed', '00:00', '00:00', '09:00', 'skipped')
    ]

    summary = CiMetrics.summarize(run, jobs)

    assert_equal 540, summary[:wall]
    assert_equal 7, summary[:billable_minutes]
    assert_equal 120, summary[:max_queue]
    assert_equal [60, 301], summary[:shards]
  end

  def test_log_is_split_between_compilation_and_tests
    log = <<~LOG
      2026-01-01T10:00:00.0000000Z [INFO] Scanning for projects...
      2026-01-01T10:01:00.0000000Z [INFO] --- surefire:3.6.1:test (default-test) @ backend ---
      2026-01-01T10:05:00.0000000Z [INFO] Total time:  05:00 min
    LOG

    assert_equal({ compile: 60, tests: 240 }, CiMetrics.split_log(log))
  end

  def test_incomplete_log_has_no_split
    assert_nil CiMetrics.split_log('nothing here')
  end

  def test_median_of_an_even_list_averages_the_middle_values
    assert_equal 25, CiMetrics.median([40, 10, 20, 30])
  end
end
