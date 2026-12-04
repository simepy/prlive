// Cache: one upstream call per key at a time, fresh for `ttlMs`, served stale on errors for `staleMs`.
// Holds at most `maxEntries` keys; the oldest is dropped first. With `file`, entries are saved to disk and
// reloaded on start.

import { mkdirSync, readFileSync, renameSync, writeFileSync } from 'node:fs';
import { dirname } from 'node:path';

export class Cache {
  /** @type {Map<string, {body: Buffer, fetchedAt: number}>} */
  #entries = new Map();
  /** @type {Map<string, Promise<{body: Buffer, fetchedAt: number}>>} */
  #pending = new Map();

  /**
   * @param {() => number} now
   * @param {{maxEntries?: number, file?: string | null, log?: {info(m: string): void, error(m: string): void}}} options
   */
  constructor(now = () => Date.now(), { maxEntries = 500, file = null, log = null } = {}) {
    this.now = now;
    this.maxEntries = maxEntries;
    this.file = file;
    this.log = log;
    if (file) this.#read();
  }

  /**
   * Returns the cached body of `key`, loading it with `load` when older than `ttlMs`.
   * When loading fails, an entry younger than `staleMs` is returned instead.
   * @param {string} key
   * @param {{ttlMs: number, staleMs: number}} ages
   * @param {() => Promise<Buffer>} load
   */
  async get(key, { ttlMs, staleMs }, load) {
    const entry = this.#entries.get(key);
    if (entry && this.now() - entry.fetchedAt < ttlMs) return entry;
    try {
      return await this.#load(key, load);
    } catch (error) {
      if (entry && this.now() - entry.fetchedAt < staleMs) return entry;
      throw error;
    }
  }

  /** "fresh", "pending" (a load is in progress), "stale" or "missing". */
  state(key, ttlMs) {
    if (this.#pending.has(key)) return 'pending';
    const entry = this.#entries.get(key);
    if (!entry) return 'missing';
    return this.now() - entry.fetchedAt < ttlMs ? 'fresh' : 'stale';
  }

  #load(key, load) {
    let pending = this.#pending.get(key);
    if (!pending) {
      pending = load()
        .then((body) => {
          const entry = { body, fetchedAt: this.now() };
          this.#entries.delete(key);
          this.#entries.set(key, entry);
          if (this.#entries.size > this.maxEntries) this.#entries.delete(this.#entries.keys().next().value);
          if (this.file) this.#write();
          return entry;
        })
        .finally(() => this.#pending.delete(key));
      this.#pending.set(key, pending);
    }
    return pending;
  }

  #read() {
    let saved;
    try {
      saved = JSON.parse(readFileSync(this.file, 'utf8'));
    } catch (error) {
      if (error.code !== 'ENOENT') this.log?.error(`cache ${this.file} unreadable, starting empty (${error.message})`);
      return;
    }
    for (const [key, { body, fetchedAt }] of Object.entries(saved.entries ?? {})) {
      this.#entries.set(key, { body: Buffer.from(body), fetchedAt });
    }
    this.log?.info(`cache ${this.file}: ${this.#entries.size} entries loaded`);
  }

  #write() {
    const entries = Object.fromEntries(
      [...this.#entries].map(([key, { body, fetchedAt }]) => [key, { body: body.toString(), fetchedAt }]));
    const temporary = `${this.file}.tmp`;
    try {
      mkdirSync(dirname(this.file), { recursive: true });
      writeFileSync(temporary, JSON.stringify({ entries }));
      renameSync(temporary, this.file);
    } catch (error) {
      this.log?.error(`cache ${this.file} not saved (${error.message})`);
    }
  }
}
