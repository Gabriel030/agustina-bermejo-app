import { execFileSync } from 'node:child_process';
import { existsSync, readFileSync } from 'node:fs';
import { expect } from '@playwright/test';

const VERIFICATION_LINK = /\/verificar-email\?token=([\w-]+)/;

export function mailsTo(recipient) {
  const outbox = process.env.E2E_MAIL_OUTBOX;
  if (!outbox || !existsSync(outbox)) {
    return [];
  }
  return readFileSync(outbox, 'utf8')
    .split('\n')
    .filter(Boolean)
    .map((line) => {
      const [to, body] = line.split('\t');
      return { to, body: Buffer.from(body, 'base64').toString('utf8') };
    })
    .filter((mail) => mail.to === recipient);
}

export async function verificationTokenSentTo(recipient, { previousCount = 0 } = {}) {
  let token = null;
  await expect
    .poll(() => {
      const mails = mailsTo(recipient).filter((mail) => VERIFICATION_LINK.test(mail.body));
      if (mails.length <= previousCount) {
        return null;
      }
      token = mails[mails.length - 1].body.match(VERIFICATION_LINK)[1];
      return token;
    }, { timeout: 15_000 })
    .not.toBeNull();
  return token;
}

export function verificationMailCount(recipient) {
  return mailsTo(recipient).filter((mail) => VERIFICATION_LINK.test(mail.body)).length;
}

export function markEmailAsUnverified(recipient) {
  const connection = readFileSync(process.env.E2E_DATABASE_FILE, 'utf8').trim();
  execFileSync('psql', [connection, '-v', 'ON_ERROR_STOP=1', '-c', `update person set email_verified = false where email = '${recipient}'`]);
}
