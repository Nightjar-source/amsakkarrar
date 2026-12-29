// v17 (2026-12-29): إصدار 1.3.36 — إصلاح وقت المدينة المختارة على Web/Android/سطح المكتب
// + انتقالات Fade Through بلا شبح + خروج الأوراق/الحوارات بلا تعرّض مزدوج
// + رأس تقويم M3 Expressive منفصل العناصر + قوس شمس/قمر مطابق للمرجع + تباين القمر.
const CACHE = 'amsakiah-karar-v17';
const APP_VERSION = '1.3.36';
const CORE = ['./', 'manifest.webmanifest'];

self.addEventListener('install', (event) => {
  event.waitUntil(
    caches.open(CACHE)
      .then((cache) => cache.addAll(CORE).catch(() => undefined))
      .then(() => self.skipWaiting())
  );
});

self.addEventListener('activate', (event) => {
  event.waitUntil(
    caches.keys()
      .then((keys) => Promise.all(keys.filter((k) => k !== CACHE).map((k) => caches.delete(k))))
      .then(() => self.clients.claim())
  );
});

function putInCache(request, response) {
  if (!response || !response.ok) return;
  const copy = response.clone();
  caches.open(CACHE).then((cache) => cache.put(request, copy)).catch(() => undefined);
}

// شبكة-أولًا: يجلب أحدث نسخة ويكسر أي كاش قديم، ويسقط إلى الكاش عند انقطاع الشبكة.
function networkFirst(request, fallbackUrl) {
  return fetch(request)
    .then((response) => {
      putInCache(request, response);
      return response;
    })
    .catch(() =>
      caches.match(request).then((hit) => hit || (fallbackUrl ? caches.match(fallbackUrl) : undefined))
    );
}

// كاش-أولًا: للأصول الثابتة (wasm/موارد التطبيق) — فتح فوري بلا شبكة.
function cacheFirst(request) {
  return caches.match(request).then((hit) => hit || fetch(request).then((response) => {
    putInCache(request, response);
    return response;
  }));
}

self.addEventListener('fetch', (event) => {
  const request = event.request;
  if (request.method !== 'GET') return;
  const url = new URL(request.url);
  if (url.origin !== self.location.origin) return;

  // صفحة الإقلاع: شبكة-أولًا (لضمان آخر إصدار) مع سقوط إلى الكاش.
  if (request.mode === 'navigate') {
    event.respondWith(networkFirst(request, './'));
    return;
  }

  // ملفات js وsw وwebmanifest: شبكة-أولًا — أسماء غير مُهشَّرة وقد تتغيّر بين الإصدارات.
  if (/\.(js|webmanifest)$/.test(url.pathname)) {
    event.respondWith(networkFirst(request));
    return;
  }

  // wasm: شبكة-أولًا حتى لا يبقى ملف معطوب في الكاش للأبد (سبب الشاشة البيضاء
  // السابق). عند انقطاع الشبكة يسقط إلى الكاش فيعمل التطبيق أوفلاين.
  if (/\.wasm$/.test(url.pathname)) {
    event.respondWith(networkFirst(request));
    return;
  }

  // موارد Compose (أسماؤها مُهشَّرة): كاش-أولًا لفتح فوري.
  if (url.pathname.includes('/composeResources/')) {
    event.respondWith(cacheFirst(request));
  }
});
