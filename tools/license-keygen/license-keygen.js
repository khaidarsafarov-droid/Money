#!/usr/bin/env node
'use strict';

const crypto = require('crypto');
const fs = require('fs');
const path = require('path');

const PREFIX = 'MONEY1';
const PKCS8_PREFIX = Buffer.from('302e020100300506032b657004220420', 'hex');
const PLANS = new Set(['MONTHLY', 'YEARLY', 'LIFETIME']);

function usage() {
  return `Money offline license tool (Ed25519)

Usage:
  node license-keygen.js keygen [--out-dir DIR]
  node license-keygen.js sign --private KEY.pem --plan LIFETIME|YEARLY|MONTHLY [--expires YYYY-MM-DD|ISO|epochMs] [--lifetime] [--sub LABEL] [--iat epochMs]
  node license-keygen.js verify --key MONEY1.... [--public BASE64_OR_HEX]

The activation key format is exactly:
  MONEY1.<base64url(payload JSON)>.<base64url(Ed25519 signature)>
`;
}

function parseArgs(argv) {
  const args = { _: [] };
  for (let i = 0; i < argv.length; i += 1) {
    const token = argv[i];
    if (token.startsWith('--')) {
      const key = token.slice(2);
      const next = argv[i + 1];
      if (!next || next.startsWith('--')) {
        args[key] = true;
      } else {
        args[key] = next;
        i += 1;
      }
    } else {
      args._.push(token);
    }
  }
  return args;
}

function b64url(buf) {
  return Buffer.from(buf).toString('base64url');
}

function decodePublicKey(value) {
  const trimmed = String(value || '').trim();
  if (/^[0-9a-fA-F]{64}$/.test(trimmed)) {
    return Buffer.from(trimmed, 'hex');
  }
  const raw = Buffer.from(trimmed, 'base64');
  if (raw.length === 32) return raw;
  const url = Buffer.from(trimmed, 'base64url');
  if (url.length === 32) return url;
  throw new Error('Public key must be 32-byte Base64 or 64-char hex');
}

function publicKeyObject(raw32) {
  return crypto.createPublicKey({
    key: {
      kty: 'OKP',
      crv: 'Ed25519',
      x: Buffer.from(raw32).toString('base64url'),
    },
    format: 'jwk',
  });
}

function privateKeyFromPem(pem) {
  return crypto.createPrivateKey(pem);
}

function rawPublicFromPrivate(privateKey) {
  const jwk = crypto.createPublicKey(privateKey).export({ format: 'jwk' });
  return Buffer.from(jwk.x, 'base64url');
}

function parseExpiry(value) {
  if (value == null || value === true || value === '') return null;
  if (/^\d+$/.test(String(value))) return Number(value);
  if (/^\d{4}-\d{2}-\d{2}$/.test(String(value))) {
    return Date.parse(`${value}T23:59:59.999Z`);
  }
  const parsed = Date.parse(String(value));
  if (Number.isNaN(parsed)) throw new Error(`Invalid expiry: ${value}`);
  return parsed;
}

function canonicalPayload(payload) {
  return JSON.stringify(payload);
}

function signPayload(privateKey, payload) {
  const payloadBytes = Buffer.from(canonicalPayload(payload), 'utf8');
  const signature = crypto.sign(null, payloadBytes, privateKey);
  return `${PREFIX}.${b64url(payloadBytes)}.${b64url(signature)}`;
}

function verifyToken(token, publicRaw) {
  const parts = String(token || '').trim().split('.');
  if (parts.length !== 3 || parts[0] !== PREFIX) {
    return { ok: false, reason: 'malformed' };
  }
  let payloadBytes;
  let signature;
  try {
    payloadBytes = Buffer.from(parts[1], 'base64url');
    signature = Buffer.from(parts[2], 'base64url');
  } catch (_error) {
    return { ok: false, reason: 'decode' };
  }
  if (signature.length !== 64) return { ok: false, reason: 'signature' };
  const ok = crypto.verify(null, payloadBytes, publicKeyObject(publicRaw), signature);
  if (!ok) return { ok: false, reason: 'tampered' };
  let payload;
  try {
    payload = JSON.parse(payloadBytes.toString('utf8'));
  } catch (_error) {
    return { ok: false, reason: 'payload' };
  }
  if (!PLANS.has(payload.plan)) return { ok: false, reason: 'plan' };
  if (payload.exp != null && Date.now() > Number(payload.exp)) {
    return { ok: false, reason: 'expired', payload };
  }
  return { ok: true, payload };
}

function cmdKeygen(args) {
  const { publicKey, privateKey } = crypto.generateKeyPairSync('ed25519');
  const publicRaw = Buffer.from(publicKey.export({ format: 'jwk' }).x, 'base64url');
  const privatePem = privateKey.export({ type: 'pkcs8', format: 'pem' });
  const publicPem = publicKey.export({ type: 'spki', format: 'pem' });
  const outDir = args['out-dir'] ? path.resolve(String(args['out-dir'])) : null;
  if (outDir) {
    fs.mkdirSync(outDir, { recursive: true });
    fs.writeFileSync(path.join(outDir, 'money-license-private.pem'), privatePem, { mode: 0o600 });
    fs.writeFileSync(path.join(outDir, 'money-license-public.pem'), publicPem);
    fs.writeFileSync(path.join(outDir, 'money-license-public.b64'), `${publicRaw.toString('base64')}\n`);
    fs.writeFileSync(path.join(outDir, 'money-license-public.hex'), `${publicRaw.toString('hex')}\n`);
  }
  process.stdout.write(
    JSON.stringify(
      {
        publicKeyBase64: publicRaw.toString('base64'),
        publicKeyHex: publicRaw.toString('hex'),
        privateKeyPem: outDir ? path.join(outDir, 'money-license-private.pem') : privatePem,
        publicKeyPem: publicPem,
      },
      null,
      2,
    ) + '\n',
  );
}

function cmdSign(args) {
  if (!args.private) throw new Error('sign requires --private KEY.pem');
  const plan = String(args.plan || '').toUpperCase();
  if (!PLANS.has(plan)) throw new Error('sign requires --plan MONTHLY|YEARLY|LIFETIME');
  const privateKey = privateKeyFromPem(fs.readFileSync(path.resolve(String(args.private)), 'utf8'));
  const payload = {
    v: 1,
    plan,
    iat: args.iat ? Number(args.iat) : Date.now(),
  };
  if (!args.lifetime) {
    const exp = parseExpiry(args.expires);
    if (exp != null) payload.exp = exp;
  }
  if (args.sub) payload.sub = String(args.sub);
  const token = signPayload(privateKey, payload);
  process.stdout.write(`${token}\n`);
}

function cmdVerify(args) {
  if (!args.key) throw new Error('verify requires --key MONEY1....');
  let publicRaw;
  if (args.public) {
    publicRaw = decodePublicKey(args.public);
  } else if (args.private) {
    publicRaw = rawPublicFromPrivate(privateKeyFromPem(fs.readFileSync(path.resolve(String(args.private)), 'utf8')));
  } else {
    throw new Error('verify requires --public BASE64_OR_HEX or --private KEY.pem');
  }
  const result = verifyToken(args.key, publicRaw);
  process.stdout.write(`${JSON.stringify(result, null, 2)}\n`);
  if (!result.ok) process.exitCode = 2;
}

function main() {
  const args = parseArgs(process.argv.slice(2));
  const command = args._[0];
  try {
    if (command === 'keygen') cmdKeygen(args);
    else if (command === 'sign') cmdSign(args);
    else if (command === 'verify') cmdVerify(args);
    else {
      process.stderr.write(usage());
      process.exitCode = 1;
    }
  } catch (error) {
    process.stderr.write(`${error.message}\n`);
    process.exitCode = 1;
  }
}

if (require.main === module) main();

module.exports = {
  PREFIX,
  PKCS8_PREFIX,
  signPayload,
  verifyToken,
  decodePublicKey,
};
