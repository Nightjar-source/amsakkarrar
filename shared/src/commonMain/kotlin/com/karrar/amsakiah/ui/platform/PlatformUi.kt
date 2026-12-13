package com.karrar.amsakiah.ui.platform

/**
 * هوية المنصة لاختيار نمط التنقل الأصلي:
 * - أندرويد: M3 Expressive shared-axis + Predictive Back.
 * - iOS: انزلاق Cupertino كامل من الحافة.
 */
expect val isIosUi: Boolean

/**
 * يوضّح أننا نعمل داخل المتصفح (WasmJS) — خيط تنفيذ واحد بلا خيوط حقيقية.
 * تُستخدم لجدولة الأعمال الثقيلة على دفعات بدل تجميد الرسم، ولتأجيل تحميل
 * الملفات الكبيرة جدًا (المصحف) حتى أول فتح فعلي لها.
 */
expect val isWebUi: Boolean
