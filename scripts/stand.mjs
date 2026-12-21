import { spawnSync } from 'node:child_process';
import { randomBytes } from 'node:crypto';
import { existsSync, mkdirSync, readFileSync, readdirSync, statSync, writeFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { setTimeout as sleep } from 'node:timers/promises';
import { resolve } from 'node:path';
import { isDeepStrictEqual } from 'node:util';
import { productCount, verifyFixtures, writeFixtures } from './fixtures.mjs';

const root = fileURLToPath(new URL('../', import.meta.url));
const standDir = resolve(root, '.stand');
const fixturesDir = resolve(standDir, 'fixtures');
const usage = 'node scripts/stand.mjs list | db | reset | verify | switch <generator/attempt/variant> | status | logs | down';
const url = 'http://127.0.0.1:8080/products?page=0&size=1';

function variants(dir = 'backs', depth = 0) {
  if (!existsSync(resolve(root, dir))) return [];
  if (depth === 3) {
    return statSync(resolve(root, dir, 'Dockerfile'), { throwIfNoEntry: false })?.isFile()
      ? [dir.slice('backs/'.length)] : [];
  }
  return readdirSync(resolve(root, dir), { withFileTypes: true })
    .filter(e => e.isDirectory() && /^[a-zA-Z0-9][a-zA-Z0-9._-]*$/.test(e.name))
    .flatMap(e => variants(dir + '/' + e.name, depth + 1)).sort();
}

function docker(args, env) {
  const result = spawnSync('docker', args, { cwd: root, env, stdio: 'inherit' });
  if (result.error?.code === 'ENOENT') throw new Error('Docker CLI не найден. Нужны Docker Engine и Compose v2.');
  if (result.error) throw result.error;
  if (result.status !== 0) throw new Error('Ошибка Docker: ' + args.join(' '));
}

function composeClient(variant) {
  docker(['compose', 'version'], process.env);
  const file = resolve(standDir, 'migrations-credentials.json');
  mkdirSync(standDir, { recursive: true, mode: 0o700 });
  if (!existsSync(file)) {
    const secret = () => randomBytes(24).toString('hex');
    writeFileSync(file, JSON.stringify({ admin: secret(), app: secret(), migrate: secret() }),
      { flag: 'wx', mode: 0o600 });
  }
  const { admin, app, migrate } = JSON.parse(readFileSync(file, 'utf8'));
  const env = {
    ...process.env, STAND_ADMIN_PASSWORD: admin, STAND_APP_PASSWORD: app,
    STAND_MIGRATE_PASSWORD: migrate,
    STAND_CONTEXT: variant ? './backs/' + variant : './backs',
    STAND_TAG: variant ? variant.replaceAll('/', '-').toLowerCase() : 'unselected',
  };
  return (...args) => docker(['compose', '-p', 'app-gens-test', '-f', 'compose.yaml',
    '--profile', 'api', ...args], env);
}

async function waitForApi() {
  const deadline = Date.now() + 120000;
  const expected = {
    items: [{ id: 1, sku: 'TEA-01', name: 'Tea', availableQuantity: 5 }],
    page: 0, size: 1, total: productCount,
  };
  let reason;
  do {
    try {
      const response = await fetch(url, { signal: AbortSignal.timeout(3000), redirect: 'error' });
      if (response.status !== 200) throw new Error('HTTP ' + response.status);
      if (!isDeepStrictEqual(await response.json(), expected)) throw new Error('Страница товаров не соответствует исходным данным');
      return;
    } catch (error) {
      reason = error.message;
      await sleep(1000);
    }
  } while (Date.now() < deadline);
  throw new Error('API не готов: ' + reason + '. Проверьте node scripts/stand.mjs logs');
}

async function main([command, variant, ...extra]) {
  if (!command || command === '--help') return console.log(usage);
  if (extra.length || (command !== 'switch' && variant !== undefined)) throw new Error(usage);
  if (command === 'list') return console.log(variants().join('\n') || 'Нет реализаций в backs/<generator>/<attempt>/<variant>/Dockerfile');
  if (!['db', 'verify', 'reset', 'switch', 'status', 'logs', 'down'].includes(command)) throw new Error(usage);
  if (command === 'switch' && !variants().includes(variant)) {
    throw new Error('Неизвестный вариант. Проверьте node scripts/stand.mjs list');
  }
  const compose = composeClient(variant);
  const sql = name => compose('exec', '-T', 'postgres', 'psql', '-X', '-U', 'postgres',
    '-d', 'postgres', '-v', 'ON_ERROR_STOP=1', '-f', '/bench/db/' + name + '.sql');
  if (command === 'down') return compose('down');
  if (command === 'logs') return compose('logs', '--tail=100');
  if (command === 'status') return compose('ps', '-a');
  if (command === 'verify') {
    sql('verify');
    return verifyFixtures(fixturesDir);
  }

  writeFixtures(fixturesDir);
  // Keep the current server running if the next variant cannot be built.
  if (command === 'switch') compose('build', 'backend');
  if (command !== 'db') compose('rm', '--stop', '--force', 'backend');
  compose('up', '-d', '--wait', '--wait-timeout', '120', 'postgres');
  if (command === 'db') return;
  sql('reset');
  if (command === 'reset') return;
  compose('run', '--rm', '--no-deps', '-T', 'prepare', 'migrate');
  compose('run', '--rm', '--no-deps', '-T', 'prepare', 'seed', '/fixtures');
  sql('grant');
  compose('up', '-d', '--no-deps', '--no-build', 'backend');
  try {
    await waitForApi();
    console.log(variant + ' → http://127.0.0.1:8080');
  } catch (error) {
    compose('stop', 'backend');
    throw error;
  }
}

main(process.argv.slice(2)).catch(error => {
  console.error(error.message);
  process.exitCode = 1;
});
