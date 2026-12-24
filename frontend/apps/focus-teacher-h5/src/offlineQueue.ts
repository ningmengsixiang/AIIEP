export interface QueuedObservation {
  syncKey: string; childId: number | string; childName?: string; scene: string; tags: string[];
  scoreAttention: number; scoreEmotion: number; scorePeer: number; scoreTask: number; scoreRule: number;
  note: string; observedAt: string; mode: string; queuedAt: string;
}
const DB_NAME = 'focus-teacher-queue';
const STORE = 'observations';
export const QUEUE_CHANGED_EVENT = 'teacher-queue-changed';

function notifyChanged() {
  if (typeof window !== 'undefined') window.dispatchEvent(new Event(QUEUE_CHANGED_EVENT));
}

function openDb(): Promise<IDBDatabase> {
  return new Promise((resolve, reject) => {
    if (typeof indexedDB === 'undefined') return reject(new Error('IndexedDB 不可用'));
    const req = indexedDB.open(DB_NAME, 1);
    req.onupgradeneeded = () => { const db = req.result; if (!db.objectStoreNames.contains(STORE)) db.createObjectStore(STORE, { keyPath: 'syncKey' }); };
    req.onsuccess = () => resolve(req.result);
    req.onerror = () => reject(req.error);
  });
}
export async function queueAdd(item: QueuedObservation) {
  const plain = JSON.parse(JSON.stringify(item));
  const db = await openDb();
  await new Promise<void>((resolve, reject) => { const tx = db.transaction(STORE, 'readwrite'); tx.objectStore(STORE).put(plain); tx.oncomplete = () => resolve(); tx.onerror = () => reject(tx.error); });
  notifyChanged();
}
export async function queueAll(): Promise<QueuedObservation[]> {
  try {
    const db = await openDb();
    return await new Promise((resolve, reject) => { const tx = db.transaction(STORE, 'readonly'); const r = tx.objectStore(STORE).getAll(); r.onsuccess = () => resolve(r.result || []); r.onerror = () => reject(r.error); });
  } catch { return []; }
}
export async function queueCount(): Promise<number> {
  return (await queueAll()).length;
}
export async function queueRemove(syncKey: string) {
  const db = await openDb();
  await new Promise<void>((resolve, reject) => { const tx = db.transaction(STORE, 'readwrite'); tx.objectStore(STORE).delete(syncKey); tx.oncomplete = () => resolve(); tx.onerror = () => reject(tx.error); });
  notifyChanged();
}
export async function queueClear() {
  const db = await openDb();
  await new Promise<void>((resolve, reject) => { const tx = db.transaction(STORE, 'readwrite'); tx.objectStore(STORE).clear(); tx.oncomplete = () => resolve(); tx.onerror = () => reject(tx.error); });
  notifyChanged();
}