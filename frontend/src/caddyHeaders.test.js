import { readFileSync } from 'node:fs';
import { describe, expect, it } from 'vitest';

const caddyfile = readFileSync('Caddyfile', 'utf8');

function headerBlock() {
  const match = caddyfile.match(/\(security_headers\) \{\s*header \{([\s\S]*?)\n\t\}\n\}/);
  return match[1];
}

function headerValue(name) {
  const line = headerBlock()
    .split('\n')
    .map((entry) => entry.trim())
    .find((entry) => entry.startsWith(`${name} `));
  return line.slice(name.length).trim().replace(/^"|"$/g, '');
}

function cspDirectives(header) {
  return headerValue(header).split(';').map((entry) => entry.trim());
}

function cspDirective(name, header = 'Content-Security-Policy') {
  const directives = cspDirectives(header);
  const directive = directives.find((entry) => entry.startsWith(`${name} `));
  return directive.slice(name.length).trim().split(/\s+/);
}

describe('Caddyfile security headers', () => {
  it('appliesTheSecurityHeadersToTheSiteBlock', () => {
    const siteBlock = caddyfile.slice(caddyfile.indexOf('{$SITE_ADDRESS'));
    expect(siteBlock).toContain('import security_headers');
  });

  it('sendsHstsForAtLeastOneYear', () => {
    const maxAge = Number(headerValue('Strict-Transport-Security').match(/max-age=(\d+)/)[1]);
    expect(maxAge).toBeGreaterThanOrEqual(31536000);
  });

  it('disablesContentTypeSniffingAndReferrers', () => {
    expect(headerValue('X-Content-Type-Options')).toBe('nosniff');
    expect(headerValue('Referrer-Policy')).toBe('no-referrer');
  });

  it('deniesSensitiveBrowserFeatures', () => {
    const policy = headerValue('Permissions-Policy');
    ['camera', 'microphone', 'geolocation', 'payment', 'usb'].forEach((feature) => {
      expect(policy).toContain(`${feature}=()`);
    });
  });

  it('forbidsFramingFromAnyOriginInBothHeaders', () => {
    expect(cspDirective('frame-ancestors')).toEqual(["'none'"]);
    expect(headerValue('X-Frame-Options')).toBe('DENY');
  });

  it('hidesTheServerHeader', () => {
    expect(headerBlock()).toMatch(/^\s*-Server\s*$/m);
  });

  it('startsTheCspFromDefaultSrcSelfAndForbidsPluginsAndBaseHijacking', () => {
    expect(cspDirective('default-src')).toEqual(["'self'"]);
    expect(cspDirective('object-src')).toEqual(["'none'"]);
    expect(cspDirective('base-uri')).toEqual(["'self'"]);
    expect(cspDirective('form-action')).toEqual(["'self'"]);
  });

  it('keepsScriptSrcWithoutInlineOrEval', () => {
    const scriptSrc = cspDirective('script-src');
    expect(scriptSrc).not.toContain("'unsafe-inline'");
    expect(scriptSrc).not.toContain("'unsafe-eval'");
    expect(scriptSrc).toEqual(["'self'", 'https://accounts.google.com/gsi/client']);
  });

  it('allowsUnsafeInlineOnlyInStyleSrcUntilTheNonceMigration', () => {
    const policy = headerValue('Content-Security-Policy');
    expect(policy.match(/unsafe-inline/g)).toHaveLength(1);
    expect(cspDirective('style-src')).toContain("'unsafe-inline'");
  });

  it('reportsTheEnforcedPolicyDirectiveByDirectiveWithoutUnsafeInlineInStyleSrc', () => {
    const enforced = cspDirectives('Content-Security-Policy');
    const reportOnly = cspDirectives('Content-Security-Policy-Report-Only');
    const enforcedWithoutUnsafeInline = enforced.map((directive) =>
      directive.startsWith('style-src ') ? directive.replace(" 'unsafe-inline'", " 'nonce-{http.request.uuid}'") : directive,
    );
    expect(reportOnly).toEqual(enforcedWithoutUnsafeInline);
    expect(cspDirective('style-src', 'Content-Security-Policy-Report-Only')).not.toContain("'unsafe-inline'");
  });

  it('putsAPerRequestNonceInTheReportOnlyStyleSrcAndNotInTheEnforcedPolicy', () => {
    expect(cspDirective('style-src', 'Content-Security-Policy-Report-Only')).toContain("'nonce-{http.request.uuid}'");
    expect(headerValue('Content-Security-Policy')).not.toContain('nonce-');
    expect(cspDirective('style-src')).toEqual(["'self'", "'unsafe-inline'", 'https://accounts.google.com/gsi/style']);
  });

  it('rendersTheTemplatedIndexHtmlOnlyOnTheFallbackHandleAndNotOnAssets', () => {
    const siteBlock = caddyfile.slice(caddyfile.indexOf('{$SITE_ADDRESS'));
    const assetsHandle = siteBlock.match(/handle \/assets\/\* \{[\s\S]*?\n\t\}/)[0];
    const fallbackHandle = siteBlock.slice(siteBlock.lastIndexOf('\thandle {'));
    expect(assetsHandle).not.toContain('templates');
    expect(fallbackHandle).toMatch(/try_files \{path\} \/index\.html\s+templates \{\s+mime text\/html\s+\}/);
  });

  it('keepsConnectSrcWithoutAnyMonitoringProviderHostBecauseTheTunnelIsSameOrigin', () => {
    expect(cspDirective('connect-src')).toEqual(["'self'", 'https://accounts.google.com/gsi/']);
  });

  it('neverAllowsWildcardOrInsecureSources', () => {
    const policy = headerValue('Content-Security-Policy');
    expect(policy).not.toMatch(/(^|\s)\*(\s|;|$)/);
    expect(policy).not.toContain('http:');
    expect(policy).not.toContain('unsafe-eval');
  });
});

describe('Caddyfile maintenance mode', () => {
  const siteBlock = caddyfile.slice(caddyfile.indexOf('{$SITE_ADDRESS'));
  const maintenancePage = readFileSync('maintenance.html', 'utf8');

  function blockOf(name) {
    const start = siteBlock.indexOf(`@${name} {`);
    return siteBlock.slice(start, siteBlock.indexOf('\n\t}', start));
  }

  function handleOf(name) {
    const start = siteBlock.indexOf(`handle @${name} {`);
    return siteBlock.slice(start, siteBlock.indexOf('\n\t}', start));
  }

  it('readsTheOnFlagFromTheMountedFolderOnEveryRequest', () => {
    ['maintenance_api', 'maintenance_page'].forEach((name) => {
      expect(blockOf(name)).toContain('root /srv/maintenance');
      expect(blockOf(name)).toContain('try_files ON');
    });
  });

  it('decidesMaintenanceBeforeAnyOtherRoute', () => {
    const maintenance = siteBlock.indexOf('handle @maintenance_page');
    ['@internal_actuator', 'handle_path /api/*', 'handle /assets/*', '\n\thandle {'].forEach((route) => {
      expect(siteBlock.indexOf(route)).toBeGreaterThan(maintenance);
    });
    expect(siteBlock.indexOf('handle @maintenance_api')).toBeLessThan(maintenance);
  });

  it('alwaysLetsTheHealthChecksThrough', () => {
    expect(blockOf('maintenance_api')).toContain('not path /api/actuator/health /api/actuator/health/*');
    expect(blockOf('maintenance_page')).toContain('not path /healthz /api/actuator/health /api/actuator/health/*');
  });

  it('letsTheVpnAndTheServerThroughByDefaultAndIsConfigurable', () => {
    ['maintenance_api', 'maintenance_page'].forEach((name) => {
      const line = blockOf(name).split('\n').find((entry) => entry.includes('client_ip'));
      expect(line).toContain('{$MAINTENANCE_BYPASS_IPS:100.64.0.0/10 127.0.0.1');
    });
  });

  it('answersTheApiWithA503JsonCarryingTheDomainCode', () => {
    const handle = handleOf('maintenance_api');
    expect(handle).toContain('respond `{"code":"MAINTENANCE_MODE"');
    expect(handle).toMatch(/` 503$/);
    expect(handle).toContain('Content-Type "application/json');
    expect(handle).toContain('Retry-After');
    expect(handle).toContain('Cache-Control "no-store"');
  });

  it('answersThePagesWithANeverCached503StaticPage', () => {
    const handle = handleOf('maintenance_page');
    expect(handle).toContain('status 503');
    expect(handle).toContain('rewrite * /maintenance.html');
    expect(handle).toContain('Retry-After');
    expect(handle).toContain('Cache-Control "no-store"');
  });

  it('keepsTheMaintenancePageFreeOfExternalResourcesAndScripts', () => {
    expect(maintenancePage).not.toMatch(/<script/i);
    expect(maintenancePage).not.toMatch(/https?:\/\//i);
    expect(maintenancePage).not.toMatch(/(src|href)=/i);
    expect(maintenancePage).not.toMatch(/@import|url\(/i);
    expect(maintenancePage).toContain('{{readFile "maintenance/MESSAGE"}}');
  });

  it('shipsThePageOutsideTheDistFolderSoTheServiceWorkerNeverPrecachesIt', () => {
    const dockerfile = readFileSync('Dockerfile', 'utf8');
    expect(dockerfile).toContain('COPY maintenance.html /etc/caddy/maintenance.html');
    expect(maintenancePage).toContain('<html lang="es">');
  });
});
