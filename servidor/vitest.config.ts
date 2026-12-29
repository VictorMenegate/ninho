import { defineConfig } from 'vitest/config';

// Um arquivo por vez: todos usam o mesmo emulador do Firestore.
export default defineConfig({ test: { fileParallelism: false, testTimeout: 20_000, include: ['test/**/*.test.ts'] } });
