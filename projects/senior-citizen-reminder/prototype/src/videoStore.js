// Store video blobs in IndexedDB, keyed by reminder id. Browser only.

const DB_NAME = 'nseet-videos';
const STORE = 'videos';

function openDb() {
  return new Promise((resolve, reject) => {
    if (typeof indexedDB === 'undefined') {
      reject(new Error('IndexedDB is not available'));
      return;
    }
    const request = indexedDB.open(DB_NAME, 1);
    request.onupgradeneeded = () => {
      if (!request.result.objectStoreNames.contains(STORE)) {
        request.result.createObjectStore(STORE);
      }
    };
    request.onsuccess = () => resolve(request.result);
    request.onerror = () => reject(request.error);
  });
}

async function withStore(mode, fn) {
  const db = await openDb();
  try {
    return await new Promise((resolve, reject) => {
      const tx = db.transaction(STORE, mode);
      const store = tx.objectStore(STORE);
      let result;
      const request = fn(store);
      if (request) request.onsuccess = () => { result = request.result; };
      tx.oncomplete = () => resolve(result);
      tx.onerror = () => reject(tx.error);
      tx.onabort = () => reject(tx.error);
    });
  } finally {
    db.close();
  }
}

export function putVideo(id, blob) {
  return withStore('readwrite', (store) => store.put(blob, id));
}

export function getVideo(id) {
  return withStore('readonly', (store) => store.get(id));
}

export function deleteVideo(id) {
  return withStore('readwrite', (store) => store.delete(id));
}

export function clearVideos() {
  return withStore('readwrite', (store) => store.clear());
}
