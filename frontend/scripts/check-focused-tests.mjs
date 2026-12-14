import { readFileSync, readdirSync, statSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { join } from 'node:path';

const ROOT = fileURLToPath(new URL('../src', import.meta.url));
const FOCUSED_TEST_PATTERN = /\b(?:fdescribe|fit|describe\.only|it\.only|test\.only)\s*\(/;
const SOURCE_FILE_PATTERN = /\.(?:[cm]?[jt]sx?)$/;
const ignoredDirectories = new Set(['node_modules', '.angular', 'dist', 'coverage']);

const violations = [];

scanDirectory(ROOT);

if (violations.length > 0) {
  console.error('No se permiten pruebas marcadas para ejecutarse en exclusiva:');

  for (const violation of violations) {
    console.error(`- ${violation}`);
  }

  process.exit(1);
}

function scanDirectory(directoryPath) {
  for (const entry of readdirSync(directoryPath, { withFileTypes: true })) {
    if (entry.isDirectory()) {
      if (!ignoredDirectories.has(entry.name)) {
        scanDirectory(join(directoryPath, entry.name));
      }

      continue;
    }

    if (!SOURCE_FILE_PATTERN.test(entry.name)) {
      continue;
    }

    const filePath = join(directoryPath, entry.name);

    if (!statSync(filePath).isFile()) {
      continue;
    }

    const content = readFileSync(filePath, 'utf8');
    const lines = content.split(/\r?\n/);

    lines.forEach((line, index) => {
      if (FOCUSED_TEST_PATTERN.test(line)) {
        violations.push(`${filePath}:${index + 1}`);
      }
    });
  }
}
