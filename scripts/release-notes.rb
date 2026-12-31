#!/usr/bin/env ruby
require 'date'
require 'yaml'
require 'open3'
require 'fileutils'
require 'optparse'

module ReleaseNotes
  BASE = 'frontend/src/features/release-notes'.freeze
  FRAGMENTS = "#{BASE}/fragments".freeze
  RELEASES = "#{BASE}/releases".freeze
  MANUAL = 'frontend/src/features/help/content'.freeze
  ROLES = %w[docente preceptor administrativo subdirector director].freeze
  TYPES = %w[new fix].freeze
  TYPE_ORDER = { 'new' => 0, 'fix' => 1 }.freeze
  NO_NEWS_LABEL = 'sin-novedad'.freeze
  TITLE_MAX = 60
  BODY_MAX = 160
  BODY_LINES_MAX = 2
  ITEMS_SOFT_MAX = 8
  JARGON = [/\bPR\b/, /\bAPI\b/, /endpoint/i, /\bV\d+\b/, /#\d+/, /`/, /[A-Z_]{4,}/].freeze
  USER_FACING_PATHS = [%r{\Afrontend/src/}, %r{\Abackend/src/main/}].freeze
  EXEMPT_PATHS = [%r{\Afrontend/src/features/release-notes/}, %r{\.test\.[jt]sx?\z}, %r{\Afrontend/src/test/}, %r{/__fixtures__/}].freeze

  class Failure < StandardError; end

  Document = Struct.new(:meta, :body)

  def self.parse(path)
    text = File.read(path)
    match = text.match(/\A---\n(.*?)\n---\n?(.*)\z/m)
    return nil unless match
    meta = YAML.safe_load(match[1], permitted_classes: [Date]) || {}
    Document.new(meta.is_a?(Hash) ? meta : {}, match[2].strip)
  rescue Psych::SyntaxError
    nil
  end

  class Validator
    def initialize(root)
      @root = root
    end

    def violations(path)
      document = ReleaseNotes.parse(path)
      return ['front-matter: falta o no es YAML válido'] if document.nil?
      meta = document.meta
      [type_rule(meta), title_rule(meta), body_rule(document.body), jargon_rule(meta, document.body), roles_rule(meta), epic_rule(meta), manual_rule(meta)].flatten.compact
    end

    def report(paths)
      paths.flat_map do |path|
        violations(path).map { |violation| "#{path}: #{violation}" }
      end
    end

    private

    def type_rule(meta)
      "type: debe ser #{TYPES.join(' o ')}" unless TYPES.include?(meta['type'])
    end

    def title_rule(meta)
      title = meta['title'].to_s
      "title: obligatorio y de hasta #{TITLE_MAX} caracteres" if title.strip.empty? || title.length > TITLE_MAX
    end

    def body_rule(body)
      lines = body.split("\n").reject { |line| line.strip.empty? }
      return 'body: obligatorio' if lines.empty?
      return "body: hasta #{BODY_LINES_MAX} líneas" if lines.size > BODY_LINES_MAX
      "body: hasta #{BODY_MAX} caracteres" if body.length > BODY_MAX
    end

    def jargon_rule(meta, body)
      text = "#{meta['title']}\n#{body}"
      hit = JARGON.find { |pattern| text.match?(pattern) }
      "jargon: el texto contiene #{hit.source} (sin siglas, números de PR ni términos técnicos)" if hit
    end

    def roles_rule(meta)
      roles = meta['roles']
      valid = roles.is_a?(Array) && !roles.empty? && roles.all? { |role| ROLES.include?(role) }
      "roles: lista no vacía con valores de #{ROLES.join(', ')}" unless valid
    end

    def epic_rule(meta)
      'epic: obligatorio, con forma E<número>' unless meta['epic'].to_s.match?(/\AE\d+\z/)
    end

    def manual_rule(meta)
      return nil unless meta.key?('manual')
      article = File.join(@root, MANUAL, "#{meta['manual']}.md")
      return "manual: no existe #{MANUAL}/#{meta['manual']}.md" unless File.file?(article)
      status = ReleaseNotes.parse(article)&.meta&.fetch('status', nil)
      "manual: el artículo #{meta['manual']} no está publicado" unless status == 'publicado'
    end
  end

  class PrCheck
    def initialize(title:, labels:, changes:)
      @title = title
      @labels = labels
      @changes = changes
    end

    def failure
      return nil unless @title.match?(/\(E\d+[^)]*\)/)
      return nil if @labels.include?(NO_NEWS_LABEL)
      return nil unless user_facing_change?
      return nil if fragment_added?
      "Este PR cambia código de la app y no deja novedad. Elegí una salida: (1) agregá un archivo nuevo en #{FRAGMENTS}/ " \
        "con la novedad para el personal (formato en docs/context/release-notes.md), o (2) si el usuario no ve nada distinto, " \
        "ponele la etiqueta #{NO_NEWS_LABEL}."
    end

    private

    def user_facing_change?
      @changes.any? { |_status, path| ReleaseNotes.user_facing?(path) }
    end

    def fragment_added?
      @changes.any? { |status, path| status == 'A' && path.start_with?("#{FRAGMENTS}/") && path.end_with?('.md') }
    end
  end

  def self.user_facing?(path)
    USER_FACING_PATHS.any? { |pattern| path.match?(pattern) } && EXEMPT_PATHS.none? { |pattern| path.match?(pattern) }
  end

  Result = Struct.new(:messages)

  class Compiler
    def initialize(root)
      @root = root
    end

    def compile(release, date)
      paths = Dir.glob(File.join(@root, FRAGMENTS, '*.md')).sort
      return Result.new(["No hay novedades en #{FRAGMENTS}: no se crea la carpeta del release #{release}."]) if paths.empty?
      target = File.join(@root, RELEASES, release.to_s)
      raise Failure, "Ya existe #{RELEASES}/#{release}" if Dir.exist?(target)
      errors = Validator.new(@root).report(paths)
      raise Failure, errors.join("\n") unless errors.empty?
      FileUtils.mkdir_p(target)
      paths.each { |path| git('mv', path, File.join(target, File.basename(path))) }
      slugs = ordered_slugs(target)
      File.write(File.join(target, 'index.md'), index(release, date, slugs))
      Result.new(messages(release, slugs))
    end

    private

    def ordered_slugs(target)
      entries = Dir.glob(File.join(target, '*.md')).map do |path|
        meta = ReleaseNotes.parse(path).meta
        [File.basename(path, '.md'), meta['type'], meta['epic']]
      end
      entries.sort_by { |slug, type, epic| [TYPE_ORDER.fetch(type), epic.delete('E').to_i, slug] }.map(&:first)
    end

    def index(release, date, slugs)
      "---\nrelease: #{release}\ndate: \"#{date}\"\nitems: [#{slugs.join(', ')}]\n---\n"
    end

    def messages(release, slugs)
      lines = ["Release #{release}: #{slugs.size} novedades movidas a #{RELEASES}/#{release}."]
      lines << "Aviso: hay #{slugs.size} novedades; curá hasta #{ITEMS_SOFT_MAX} (fusioná las de una misma épica, borrá las redundantes)." if slugs.size > ITEMS_SOFT_MAX
      lines
    end

    def git(*args)
      output, status = Open3.capture2e('git', *args, chdir: @root)
      raise Failure, "git #{args.join(' ')}: #{output}" unless status.success?
    end
  end

  class Missing
    Commit = Struct.new(:sha, :subject, :files)

    def initialize(commits, labels_of)
      @commits = commits
      @labels_of = labels_of
    end

    def list
      @commits.select { |commit| lacks_news?(commit) }
    end

    private

    def lacks_news?(commit)
      changes = commit.files.map { |path| ['M', path] }
      return false unless commit.subject.match?(/\(E\d+[^)]*\)/)
      return false unless changes.any? { |_status, path| ReleaseNotes.user_facing?(path) }
      return false if commit.files.any? { |path| path.start_with?("#{FRAGMENTS}/") || path.start_with?("#{RELEASES}/") }
      !@labels_of.call(pr_number(commit.subject)).include?(NO_NEWS_LABEL)
    end

    def pr_number(subject)
      match = subject.match(/\(#(\d+)\)\s*\z/)
      match ? match[1].to_i : nil
    end
  end

  class Cli
    def initialize(root)
      @root = root
    end

    def run(argv)
      command = argv.shift
      case command
      when 'check' then check(argv)
      when 'compile' then compile(argv)
      when 'compiled' then compiled
      when 'missing' then missing(argv)
      when 'pr-check' then pr_check(argv)
      else usage
      end
    rescue Failure => error
      warn error.message
      1
    end

    private

    def usage
      warn "uso: scripts/release-notes.rb check [archivos] | compile <n> --date AAAA-MM-DD | compiled | missing --since <sha> [--until <ref>] | pr-check --title T --labels a,b --changes archivo"
      2
    end

    def check(argv)
      paths = argv.empty? ? Dir.glob(File.join(@root, FRAGMENTS, '*.md')).sort : argv
      errors = Validator.new(@root).report(paths)
      errors.each { |error| warn error }
      puts "#{paths.size} novedades revisadas, #{errors.size} problemas."
      errors.empty? ? 0 : 1
    end

    def compile(argv)
      release = argv.shift
      date = nil
      OptionParser.new { |options| options.on('--date DATE') { |value| date = value } }.parse!(argv)
      raise Failure, 'compile necesita <n> y --date AAAA-MM-DD' unless release.to_s.match?(/\A\d+\z/) && date.to_s.match?(/\A\d{4}-\d{2}-\d{2}\z/)
      Compiler.new(@root).compile(release.to_i, date).messages.each { |line| puts line }
      0
    end

    def compiled
      pending = Dir.glob(File.join(@root, FRAGMENTS, '*.md')).map { |path| File.basename(path) }.sort
      return 0 if pending.empty?
      warn "Quedan #{pending.size} novedades sin compilar: #{pending.join(', ')}. " \
        "Corré scripts/release-notes.rb compile <n> --date AAAA-MM-DD en develop y actualizá el release."
      1
    end

    def missing(argv)
      since = nil
      upto = 'origin/develop'
      OptionParser.new do |options|
        options.on('--since SHA') { |value| since = value }
        options.on('--until REF') { |value| upto = value }
      end.parse!(argv)
      raise Failure, 'missing necesita --since <sha>' if since.nil?
      commits = commits_between(since, upto)
      found = Missing.new(commits, method(:labels_of)).list
      found.each { |commit| puts "#{commit.sha[0, 9]} #{commit.subject}" }
      puts "Sin novedad ni etiqueta #{NO_NEWS_LABEL}: #{found.size}."
      found.empty? ? 0 : 1
    end

    def pr_check(argv)
      title = ''
      labels = []
      changes_file = nil
      OptionParser.new do |options|
        options.on('--title TITLE') { |value| title = value }
        options.on('--labels LIST') { |value| labels = value.split(',').map(&:strip) }
        options.on('--changes FILE') { |value| changes_file = value }
      end.parse!(argv)
      changes = File.readlines(changes_file).map { |line| line.chomp.split("\t", 2) }
      message = PrCheck.new(title: title, labels: labels, changes: changes).failure
      return 0 if message.nil?
      warn message
      1
    end

    def commits_between(since, upto)
      log = capture('git', 'log', '--first-parent', '--format=%H%x09%s', "#{since}..#{upto}")
      log.lines.map do |line|
        sha, subject = line.chomp.split("\t", 2)
        files = capture('git', 'show', '--name-only', '--format=', sha).lines.map(&:chomp).reject(&:empty?)
        Missing::Commit.new(sha, subject, files)
      end
    end

    def labels_of(number)
      return [] if number.nil?
      command = ENV.fetch('RELEASE_NOTES_GH', 'gh').split
      output = capture(*command, 'pr', 'view', number.to_s, '--json', 'labels', '-q', '.labels[].name')
      output.lines.map(&:chomp)
    end

    def capture(*command)
      output, status = Open3.capture2e(*command, chdir: @root)
      raise Failure, "#{command.join(' ')}: #{output}" unless status.success?
      output
    end
  end
end

exit(ReleaseNotes::Cli.new(Dir.pwd).run(ARGV)) if $PROGRAM_NAME == __FILE__
