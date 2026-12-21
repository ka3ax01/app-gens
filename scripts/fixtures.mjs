import { createHash } from 'node:crypto';
import { mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import { join } from 'node:path';

export const productCount = 100_000;
const reservationCount = 30_000;
const expectedHash = '487119c4f50ae297218a5f342ba826bb972b73097e58097afcc863781b632f2c';
const names = ['Coffee', 'Tea', 'Milk', 'Sugar', 'Rice', 'Bread', 'Water'];

function product(id) {
  if (id === 1) return [id, 'TEA-01', 'Tea', 5];
  const sku = 'SKU-' + String(id).padStart(6, '0');
  const name = names[id % names.length] + ' ' + (id % 100);
  if (id === 2) return [id, sku, name, 1];
  if (id === 3 || id % 10 === 0) return [id, sku, name, 0];
  return [id, sku, name, 1000 + (id * 7919 + 42) % 9001];
}

function reservation(id) {
  return [id, id + 3, 1 + id % 5, id <= 25_000 ? 'ACTIVE' : 'CANCELLED', 'seed-' + id];
}

function fixtures() {
  const products = Array.from({ length: productCount }, (_, index) => product(index + 1));
  const reservations = Array.from({ length: reservationCount }, (_, index) => reservation(index + 1));
  const logicalRows = rows => rows.map(row => row.join('|')).join('\n');
  const hash = createHash('sha256').update(logicalRows(products) + '\n--\n' + logicalRows(reservations)).digest('hex');
  if (hash !== expectedHash) throw new Error('Набор данных не совпадает с эталоном: ' + hash);

  // Values generated above contain no commas, quotes or line breaks.
  const csv = (header, rows) => header + '\n' + rows.map(row => row.join(',')).join('\n') + '\n';
  return {
    'products.csv': csv('id,sku,name,available_quantity', products),
    'reservations.csv': csv('id,product_id,quantity,status,idempotency_key', reservations),
  };
}

export function writeFixtures(dir) {
  const files = fixtures();
  mkdirSync(dir, { recursive: true });
  for (const [name, content] of Object.entries(files)) {
    writeFileSync(join(dir, name), content, 'utf8');
  }
}

export function verifyFixtures(dir) {
  for (const [name, content] of Object.entries(fixtures())) {
    if (readFileSync(join(dir, name), 'utf8') !== content) {
      throw new Error('CSV не совпадает с эталоном: ' + name);
    }
  }
  console.log('Набор CSV проверен. SHA-256 логических записей: ' + expectedHash);
}
