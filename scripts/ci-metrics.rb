#!/usr/bin/env ruby
require 'json'
require 'open3'
require 'optparse'
require 'time'

module CiMetrics
  SHARD_JOB = /\Abackend-tests \((\d+)\)\z/
  MAVEN_START = /^(\S+Z) \[INFO\] Scanning for projects/
  SUREFIRE_START = /^(\S+Z) \[INFO\] --- surefire:\S+:test /
  MAVEN_END = /^(\S+Z) \[INFO\] Total time:/

  module_function

  def seconds_between(from, to)
    return 0 if from.nil? || to.nil?

    [(Time.parse(to) - Time.parse(from)).round, 0].max
  end

  def executed(jobs)
    jobs.reject { |job| job['conclusion'] == 'skipped' }
  end

  def summarize(run, jobs)
    ran = executed(jobs)
    shards = ran.map do |job|
      shard = job['name'][SHARD_JOB, 1]
      [shard.to_i, seconds_between(job['started_at'], job['completed_at'])] if shard
    end.compact
    {
      id: run['id'],
      branch: run['head_branch'],
      wall: seconds_between(run['run_started_at'], run['updated_at']),
      billable_minutes: ran.sum { |job| (seconds_between(job['started_at'], job['completed_at']) / 60.0).ceil },
      max_queue: ran.map { |job| seconds_between(job['created_at'], job['started_at']) }.max || 0,
      shards: shards.sort.map(&:last)
    }
  end

  def split_log(log)
    start = log[MAVEN_START, 1]
    tests = log[SUREFIRE_START, 1]
    finish = log[MAVEN_END, 1]
    return nil unless start && tests && finish

    { compile: seconds_between(start, tests), tests: seconds_between(tests, finish) }
  end

  def median(values)
    return 0 if values.empty?

    sorted = values.sort
    middle = sorted.size / 2
    sorted.size.odd? ? sorted[middle] : ((sorted[middle - 1] + sorted[middle]) / 2.0).round
  end

  def gh(*args)
    out, err, status = Open3.capture3('gh', 'api', *args)
    abort "gh api failed: #{err.strip}" unless status.success?

    out
  end

  def runs(repo, last)
    path = "repos/#{repo}/actions/workflows/ci.yml/runs?event=pull_request&status=success&per_page=#{last}"
    JSON.parse(gh(path)).fetch('workflow_runs')
  end

  def jobs(repo, run_id)
    JSON.parse(gh("repos/#{repo}/actions/runs/#{run_id}/jobs?per_page=100")).fetch('jobs')
  end

  def job_log(repo, job_id)
    gh('--allow-escape-sequences', "repos/#{repo}/actions/jobs/#{job_id}/logs").scrub
  end

  def shard_splits(repo, jobs)
    executed(jobs).map do |job|
      split_log(job_log(repo, job['id'])) if job['name'].match?(SHARD_JOB)
    end.compact
  end

  def run_cli(argv)
    options = { last: 10, repo: nil, logs: true }
    OptionParser.new do |parser|
      parser.banner = 'Usage: ruby scripts/ci-metrics.rb [--last N] [--repo OWNER/NAME] [--no-logs]'
      parser.on('--last N', Integer) { |value| options[:last] = value }
      parser.on('--repo NAME') { |value| options[:repo] = value }
      parser.on('--no-logs') { options[:logs] = false }
    end.parse!(argv)
    abort '--last must be between 1 and 100' unless (1..100).cover?(options[:last])

    repo = options[:repo] || '{owner}/{repo}'
    summaries = runs(repo, options[:last]).map do |run|
      run_jobs = jobs(repo, run['id'])
      summary = summarize(run, run_jobs)
      summary[:splits] = options[:logs] ? shard_splits(repo, run_jobs) : []
      print_run(summary)
      summary
    end
    print_medians(summaries)
  end

  def print_run(summary)
    shards = summary[:shards].empty? ? '-' : summary[:shards].join(' ')
    line = "#{summary[:id]}  wall #{summary[:wall]}s  billable #{summary[:billable_minutes]}min  " \
           "queue #{summary[:max_queue]}s  shards #{shards}"
    unless summary[:splits].empty?
      line += "  compile #{median(summary[:splits].map { |s| s[:compile] })}s  tests #{median(summary[:splits].map { |s| s[:tests] })}s"
    end
    puts "#{line}  #{summary[:branch]}"
  end

  def print_medians(summaries)
    splits = summaries.flat_map { |summary| summary[:splits] }
    puts "median of #{summaries.size} runs: wall #{median(summaries.map { |s| s[:wall] })}s  " \
         "billable #{median(summaries.map { |s| s[:billable_minutes] })}min  " \
         "queue #{median(summaries.map { |s| s[:max_queue] })}s  " \
         "shard #{median(summaries.flat_map { |s| s[:shards] })}s"
    return if splits.empty?

    puts "per shard: compile #{median(splits.map { |s| s[:compile] })}s  tests #{median(splits.map { |s| s[:tests] })}s"
  end
end

CiMetrics.run_cli(ARGV) if $PROGRAM_NAME == __FILE__
